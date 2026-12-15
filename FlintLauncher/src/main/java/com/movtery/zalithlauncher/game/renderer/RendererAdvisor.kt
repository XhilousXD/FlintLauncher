/*
 * Flint Launcher
 * Hardware-aware auto-configuration and version-aware renderer recommendation engine.
 */

package com.movtery.zalithlauncher.game.renderer

import android.content.Context
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.os.Build
import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.plugin.driver.Driver
import com.movtery.zalithlauncher.game.plugin.driver.DriverPluginManager
import com.movtery.zalithlauncher.game.renderer.renderers.FreedrenoRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.GL4ESRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.KopperZinkRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.NGGL4ESRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.PanfrostRenderer
import com.movtery.zalithlauncher.game.version.installed.GraphicsApi
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.utils.isBiggerOrEqualVer
import com.movtery.zalithlauncher.game.version.installed.utils.isBiggerVer
import com.movtery.zalithlauncher.game.version.installed.utils.isLowerVer
import com.movtery.zalithlauncher.setting.AllSettings
import com.movtery.zalithlauncher.utils.device.checkVulkanSupport
import com.movtery.zalithlauncher.utils.logging.Logger
import com.movtery.zalithlauncher.utils.platform.bytesToMB
import com.movtery.zalithlauncher.utils.platform.getTotalMemory
import java.util.concurrent.atomic.AtomicReference

private const val TAG = "RendererAdvisor"

enum class GpuVendor(val displayName: String) {
    ADRENO("Qualcomm Adreno"),
    MALI("ARM Mali"),
    POWERVR("Imagination PowerVR"),
    XCLIPSE("Samsung Xclipse"),
    EMULATOR("Software / Virtual GPU"),
    UNKNOWN("Mobile GPU")
}

data class DeviceHardwareProfile(
    val gpuVendor: GpuVendor,
    val gpuName: String,
    val socName: String,
    val hasVulkanSupport: Boolean,
    val totalRamMb: Int,
    val androidSdk: Int
) {
    val isAdreno: Boolean get() = gpuVendor == GpuVendor.ADRENO
    val isLowRam: Boolean get() = totalRamMb in 1..2560

    val shortGpuLabel: String
        get() = when {
            gpuName.isNotBlank() && !gpuName.equals("Unknown", ignoreCase = true) -> gpuName
            socName.isNotBlank() -> "${gpuVendor.displayName} ($socName)"
            else -> gpuVendor.displayName
        }
}

enum class VersionReleaseCategory(val label: String) {
    LEGACY_ALPHA_BETA("Alpha / Beta / Legacy (< 1.13)"),
    MID_ERA_GL("Classic Release (1.13 – 1.16.5)"),
    MODERN_GL("Modern Release / Snapshot (1.17+)"),
    NEXT_GEN_VULKAN("Next-Gen / Vulkan Ready (26.2+)")
}

data class HardwareDefaultsResult(
    val profile: DeviceHardwareProfile,
    val selectedRenderer: RendererInterface?,
    val selectedDriver: Driver?,
    val zinkPreferSystemDriver: Boolean,
    val summaryReason: String
)

data class RendererRecommendation(
    val renderer: RendererInterface,
    val category: VersionReleaseCategory,
    val suggestedGraphicsApi: GraphicsApi?,
    val headline: String,
    val reason: String,
    val isCurrentIncompatible: Boolean = false
)

object RendererAdvisor {
    private val cachedProfile = AtomicReference<DeviceHardwareProfile?>(null)
    private val snapshotRegex = Regex("""^(\d{2})w(\d{2})[a-z].*$""", RegexOption.IGNORE_CASE)
    private val legacyPrefixRegex = Regex("""^(a\d|b\d|c\d|rd-|in-|inf-|alpha|beta|classic).*""", RegexOption.IGNORE_CASE)

    fun detectDeviceProfile(context: Context, forceRefresh: Boolean = false): DeviceHardwareProfile {
        if (!forceRefresh) {
            cachedProfile.get()?.let { return it }
        }

        val (eglVendor, eglRenderer) = probeEglGpuStrings()
        val socName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }.orEmpty()
        } else {
            ""
        }.ifBlank { Build.HARDWARE.orEmpty() }

        val gpuVendor = classifyGpuVendor(eglVendor, eglRenderer, socName, Build.BOARD.orEmpty())
        val hasVulkan = runCatching { checkVulkanSupport(context.packageManager) }.getOrDefault(false)
        val totalRamMb = runCatching { getTotalMemory(context).bytesToMB().toInt() }.getOrDefault(4096)

        val profile = DeviceHardwareProfile(
            gpuVendor = gpuVendor,
            gpuName = eglRenderer.ifBlank { gpuVendor.displayName },
            socName = socName,
            hasVulkanSupport = hasVulkan,
            totalRamMb = totalRamMb,
            androidSdk = Build.VERSION.SDK_INT
        )
        cachedProfile.set(profile)
        return profile
    }

    internal fun classifyGpuVendor(
        eglVendor: String,
        eglRenderer: String,
        socName: String = "",
        board: String = ""
    ): GpuVendor {
        val combined = "$eglVendor $eglRenderer $socName $board".lowercase()
        return when {
            "adreno" in combined || "qualcomm" in combined || "freedreno" in combined || "qcom" in combined -> GpuVendor.ADRENO
            "xclipse" in combined || "samsung" in combined || "exynos" in combined -> GpuVendor.XCLIPSE
            "mali" in combined || "panfrost" in combined || "dimensity" in combined || "helio" in combined || "mt6" in combined -> GpuVendor.MALI
            "powervr" in combined || "imagination" in combined || "rogue" in combined -> GpuVendor.POWERVR
            "swiftshader" in combined || "llvmpipe" in combined || "goldfish" in combined || "ranchu" in combined -> GpuVendor.EMULATOR
            else -> GpuVendor.UNKNOWN
        }
    }

    /**
     * Automatically selects the optimal Global Renderer and Vulkan Driver on first install / launch
     * (or whenever the user has not chosen custom settings yet).
     */
    fun applyAutoSetupOnInstall(context: Context, force: Boolean = false): HardwareDefaultsResult? {
        val renderers = Renderers.getRenderers()
        if (renderers.isEmpty()) return null

        val drivers = DriverPluginManager.getDriverList()
        val profile = detectDeviceProfile(context, forceRefresh = force)
        val alreadyConfigured = AllSettings.hardwareAutoConfigured.getValue()
        val currentRendererId = AllSettings.renderer.getValue()
        val currentDriverId = AllSettings.vulkanDriver.getValue()

        val result = selectDefaultsForDevice(
            profile = profile,
            availableRenderers = renderers,
            availableDrivers = drivers
        )

        var updated = false
        if (force || !alreadyConfigured || currentRendererId.isBlank() ||
            renderers.none { it.getUniqueIdentifier() == currentRendererId }
        ) {
            result.selectedRenderer?.let { chosen ->
                AllSettings.renderer.save(chosen.getUniqueIdentifier())
                Renderers.setCurrentRenderer(chosen.getUniqueIdentifier())
                updated = true
            }
        }

        if (force || !alreadyConfigured || currentDriverId.isBlank() ||
            drivers.none { it.id == currentDriverId }
        ) {
            result.selectedDriver?.let { chosenDriver ->
                AllSettings.vulkanDriver.save(chosenDriver.id)
                updated = true
            }
            AllSettings.zinkPreferSystemDriver.save(result.zinkPreferSystemDriver)
        }

        if (!alreadyConfigured || force) {
            AllSettings.hardwareAutoConfigured.save(true)
        }

        if (updated) {
            Logger.info(
                TAG,
                "Hardware auto-config applied for ${profile.shortGpuLabel} (Vulkan=${profile.hasVulkanSupport}, RAM=${profile.totalRamMb}MB): " +
                    "renderer=${result.selectedRenderer?.getRendererName()}, driver=${result.selectedDriver?.name}, zinkSystem=${result.zinkPreferSystemDriver}"
            )
        }

        return result
    }

    /**
     * Pure selection logic for hardware-aware default renderer and Vulkan driver.
     */
    fun selectDefaultsForDevice(
        profile: DeviceHardwareProfile,
        availableRenderers: List<RendererInterface>,
        availableDrivers: List<Driver>
    ): HardwareDefaultsResult {
        val mobileGlues = findByIdOrUnique(availableRenderers, MobileGluesRenderer.getUniqueIdentifier())
        val krypton = findByIdOrUnique(availableRenderers, NGGL4ESRenderer.getUniqueIdentifier())
        val gl4es = findByIdOrUnique(availableRenderers, GL4ESRenderer.getUniqueIdentifier())
        val freedreno = findByIdOrUnique(availableRenderers, FreedrenoRenderer.getUniqueIdentifier())
        val panfrost = findByIdOrUnique(availableRenderers, PanfrostRenderer.getUniqueIdentifier())

        val selectedRenderer = when (profile.gpuVendor) {
            GpuVendor.ADRENO -> when {
                !profile.isLowRam -> mobileGlues ?: krypton ?: freedreno ?: gl4es
                else -> gl4es ?: freedreno ?: mobileGlues ?: krypton
            }
            GpuVendor.XCLIPSE -> when {
                profile.totalRamMb >= 3000 && profile.androidSdk >= 29 -> mobileGlues ?: krypton ?: gl4es
                else -> krypton ?: gl4es ?: mobileGlues
            }
            GpuVendor.MALI -> when {
                profile.totalRamMb >= 3000 && profile.androidSdk >= 29 -> mobileGlues ?: krypton ?: panfrost ?: gl4es
                else -> krypton ?: gl4es ?: panfrost ?: mobileGlues
            }
            GpuVendor.POWERVR -> krypton ?: gl4es ?: mobileGlues
            GpuVendor.EMULATOR -> gl4es ?: krypton ?: mobileGlues
            GpuVendor.UNKNOWN -> when {
                profile.isLowRam -> gl4es ?: krypton ?: mobileGlues
                else -> mobileGlues ?: krypton ?: gl4es
            }
        } ?: availableRenderers.firstOrNull()

        val turnipDriver = availableDrivers.firstOrNull {
            it.id == "default turnip" || it.name.contains("turnip", ignoreCase = true)
        }
        val nonTurnipPluginDriver = availableDrivers.firstOrNull {
            !it.isLauncher && !it.name.contains("turnip", ignoreCase = true)
        }

        val preferSystemZink = !profile.isAdreno && profile.hasVulkanSupport
        val selectedDriver = when {
            profile.isAdreno && profile.hasVulkanSupport -> turnipDriver ?: availableDrivers.firstOrNull()
            !profile.isAdreno -> nonTurnipPluginDriver ?: availableDrivers.firstOrNull()
            else -> availableDrivers.firstOrNull()
        }

        val reason = buildString {
            append("Detected ${profile.shortGpuLabel}")
            append(" • ${profile.totalRamMb} MB RAM")
            append(if (profile.hasVulkanSupport) " • Vulkan Ready" else " • OpenGL ES")
            if (selectedRenderer != null) {
                append(" → Default: ${selectedRenderer.getRendererName()}")
            }
        }

        return HardwareDefaultsResult(
            profile = profile,
            selectedRenderer = selectedRenderer,
            selectedDriver = selectedDriver,
            zinkPreferSystemDriver = preferSystemZink,
            summaryReason = reason
        )
    }

    /**
     * Classifies a Minecraft version string (Release, Snapshot, Alpha, Beta, Classic, or 26.2+).
     */
    fun classifyMinecraftVersion(
        mcVersion: String,
        versionNameHint: String = "",
        hasVulkanBackend: Boolean = false
    ): VersionReleaseCategory {
        val raw = mcVersion.trim()
        val combinedHint = "$raw $versionNameHint".trim()

        if (raw.isBlank() && legacyPrefixRegex.matches(combinedHint)) {
            return VersionReleaseCategory.LEGACY_ALPHA_BETA
        }
        if (legacyPrefixRegex.matches(raw) || combinedHint.contains("alpha", ignoreCase = true) ||
            combinedHint.contains("beta", ignoreCase = true)
        ) {
            return VersionReleaseCategory.LEGACY_ALPHA_BETA
        }

        val snapMatch = snapshotRegex.matchEntire(raw)
        if (snapMatch != null) {
            val year = snapMatch.groupValues[1].toIntOrNull() ?: 24
            return when {
                year < 17 -> VersionReleaseCategory.LEGACY_ALPHA_BETA
                year in 17..19 -> VersionReleaseCategory.MID_ERA_GL
                hasVulkanBackend || year >= 26 -> VersionReleaseCategory.NEXT_GEN_VULKAN
                else -> VersionReleaseCategory.MODERN_GL
            }
        }

        val semver = parseNumericVersion(raw)
        if (semver != null) {
            val (major, minor, _) = semver
            return when {
                hasVulkanBackend || major > 26 || (major == 26 && minor >= 2) -> VersionReleaseCategory.NEXT_GEN_VULKAN
                major == 1 && minor < 13 -> VersionReleaseCategory.LEGACY_ALPHA_BETA
                major == 1 && minor < 17 -> VersionReleaseCategory.MID_ERA_GL
                else -> VersionReleaseCategory.MODERN_GL
            }
        }

        return runCatching {
            when {
                hasVulkanBackend || raw.isBiggerOrEqualVer("26.2") -> VersionReleaseCategory.NEXT_GEN_VULKAN
                raw.isLowerVer("1.13") -> VersionReleaseCategory.LEGACY_ALPHA_BETA
                raw.isLowerVer("1.17") -> VersionReleaseCategory.MID_ERA_GL
                else -> VersionReleaseCategory.MODERN_GL
            }
        }.getOrDefault(VersionReleaseCategory.MODERN_GL)
    }

    private fun parseNumericVersion(ver: String): Triple<Int, Int, Int>? {
        val clean = ver.trim().substringBefore('-').substringBefore(' ')
        val parts = clean.split('.')
        if (parts.size < 2) return null
        val major = parts[0].toIntOrNull() ?: return null
        val minor = parts[1].toIntOrNull() ?: return null
        val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
        return Triple(major, minor, patch)
    }

    private fun compareVersionStrings(a: String, b: String): Int {
        val pa = parseNumericVersion(a)
        val pb = parseNumericVersion(b)
        if (pa != null && pb != null) {
            if (pa.first != pb.first) return pa.first.compareTo(pb.first)
            if (pa.second != pb.second) return pa.second.compareTo(pb.second)
            if (pa.third != pb.third) return pa.third.compareTo(pb.third)
            return preReleaseRank(a).compareTo(preReleaseRank(b))
        }
        return runCatching {
            when {
                a.isLowerVer(b) -> -1
                a.isBiggerVer(b) -> 1
                else -> 0
            }
        }.getOrDefault(0)
    }

    private fun preReleaseRank(ver: String): Int {
        val suffix = ver.trim().substringAfter('-', "")
        if (suffix.isEmpty()) return Int.MAX_VALUE // Final release > any snapshot/pre/rc
        val num = suffix.substringAfterLast('-', "0").toIntOrNull() ?: 0
        val stageOffset = when {
            suffix.startsWith("snapshot", ignoreCase = true) -> 0
            suffix.startsWith("pre", ignoreCase = true) -> 10_000
            suffix.startsWith("rc", ignoreCase = true) -> 20_000
            else -> 30_000
        }
        return stageOffset + num
    }

    private fun isVersionSupportedByRenderer(
        mcVersion: String,
        versionNameHint: String,
        renderer: RendererInterface
    ): Boolean {
        val cat = classifyMinecraftVersion(mcVersion, versionNameHint)
        val minVer = renderer.getMinMCVersion()
        val maxVer = renderer.getMaxMCVersion()

        if (cat == VersionReleaseCategory.LEGACY_ALPHA_BETA) {
            if (minVer != null) return false
        }
        val lowerOk = minVer?.let { compareVersionStrings(mcVersion, it) >= 0 } ?: true
        val upperOk = maxVer?.let { compareVersionStrings(mcVersion, it) <= 0 } ?: true
        return lowerOk && upperOk
    }

    /**
     * Recommends the best renderer (and graphics API hint) for a specific downloaded Minecraft version
     * combined with the user's phone hardware profile.
     */
    fun recommendForVersion(
        mcVersion: String,
        versionNameHint: String = "",
        loaders: List<ModLoader> = emptyList(),
        hasVulkanBackend: Boolean = false,
        currentEffectiveRendererId: String = "",
        profile: DeviceHardwareProfile,
        availableRenderers: List<RendererInterface>
    ): RendererRecommendation? {
        if (availableRenderers.isEmpty()) return null

        val category = classifyMinecraftVersion(
            mcVersion = mcVersion,
            versionNameHint = versionNameHint,
            hasVulkanBackend = hasVulkanBackend
        )

        val mobileGlues = findByIdOrUnique(availableRenderers, MobileGluesRenderer.getUniqueIdentifier())
        val gl4es = findByIdOrUnique(availableRenderers, GL4ESRenderer.getUniqueIdentifier())
        val krypton = findByIdOrUnique(availableRenderers, NGGL4ESRenderer.getUniqueIdentifier())
        val kopperZink = findByIdOrUnique(availableRenderers, KopperZinkRenderer.getUniqueIdentifier())

        val hasOptiFineOnly = loaders.size == 1 && loaders.first() == ModLoader.OPTIFINE
        val hasModLoader = loaders.any { it != ModLoader.OPTIFINE }

        val recommended: RendererInterface
        val suggestedApi: GraphicsApi?
        val headline: String
        val reason: String

        when (category) {
            VersionReleaseCategory.LEGACY_ALPHA_BETA -> {
                recommended = gl4es ?: krypton ?: firstCompatibleRenderer(availableRenderers, mcVersion)
                suggestedApi = null
                headline = "Use ${recommended.getRendererName()} for Legacy / Alpha / Beta"
                reason = "Minecraft ${mcVersion.ifBlank { versionNameHint }} uses fixed-function OpenGL 1.x–2.x. ${recommended.getRendererName()} avoids black screens and MobileGlues crashes."
            }
            VersionReleaseCategory.MID_ERA_GL -> {
                recommended = when {
                    profile.isAdreno && !hasOptiFineOnly && hasModLoader && krypton != null -> gl4es ?: krypton
                    else -> gl4es ?: krypton ?: firstCompatibleRenderer(availableRenderers, mcVersion)
                }
                suggestedApi = null
                headline = "Use ${recommended.getRendererName()} for MC $mcVersion"
                reason = "Minecraft 1.13–1.16.5 runs best on ${recommended.getRendererName()} for high FPS and stability (MobileGlues targets 1.17+)."
            }
            VersionReleaseCategory.MODERN_GL -> {
                recommended = when {
                    profile.gpuVendor == GpuVendor.POWERVR && profile.isLowRam -> krypton ?: mobileGlues ?: gl4es
                    profile.isLowRam && !hasModLoader -> krypton ?: mobileGlues ?: gl4es
                    else -> mobileGlues ?: kopperZink?.takeIf { profile.isAdreno && profile.hasVulkanSupport } ?: krypton ?: gl4es
                } ?: availableRenderers.first()
                suggestedApi = null
                val loaderNote = if (hasModLoader) " and modloaders" else ""
                headline = "Recommended: ${recommended.getRendererName()}"
                reason = "Minecraft $mcVersion$loaderNote uses modern OpenGL core profiles; ${recommended.getRendererName()} gives top performance on ${profile.shortGpuLabel}."
            }
            VersionReleaseCategory.NEXT_GEN_VULKAN -> {
                recommended = mobileGlues ?: kopperZink ?: krypton ?: availableRenderers.first()
                // Only auto-suggest Vulkan on Android 13+ / modern Adreno where Vulkan 1.2+ extensions are typically available;
                // otherwise prefer OpenGL (DEFAULT_OPENGL) to prevent "No Vulkan capable devices" startup failures.
                val likelyVulkan12Capable = profile.hasVulkanSupport && (profile.androidSdk >= 33 || profile.isAdreno)
                val targetApi = if (likelyVulkan12Capable) GraphicsApi.VULKAN else GraphicsApi.DEFAULT_OPENGL
                suggestedApi = targetApi
                headline = "Recommended: ${recommended.getRendererName()}"
                reason = "Minecraft $mcVersion supports Vulkan rendering. ${recommended.getRendererName()} with ${targetApi.displayName} fits ${profile.shortGpuLabel}."
            }
        }

        val currentRenderer = findByIdOrUnique(availableRenderers, currentEffectiveRendererId)
        val isIncompatible = if (currentRenderer != null && (category != VersionReleaseCategory.NEXT_GEN_VULKAN || suggestedApi != GraphicsApi.VULKAN)) {
            !isVersionSupportedByRenderer(mcVersion, versionNameHint, currentRenderer)
        } else {
            false
        }

        return RendererRecommendation(
            renderer = recommended,
            category = category,
            suggestedGraphicsApi = suggestedApi,
            headline = headline,
            reason = reason,
            isCurrentIncompatible = isIncompatible
        )
    }

    fun recommendForInstalledVersion(
        context: Context,
        version: Version,
        hasVulkanBackend: Boolean = false
    ): RendererRecommendation? {
        val info = version.getVersionInfo()
        val mcVer = info?.minecraftVersion ?: version.getVersionName()
        val loaders = info?.loaderInfos?.map { it.loader }.orEmpty()
        val profile = detectDeviceProfile(context)
        return recommendForVersion(
            mcVersion = mcVer,
            versionNameHint = version.getVersionName(),
            loaders = loaders,
            hasVulkanBackend = hasVulkanBackend,
            currentEffectiveRendererId = version.getRenderer(),
            profile = profile,
            availableRenderers = Renderers.getRenderers()
        )
    }

    private fun findByIdOrUnique(list: List<RendererInterface>, id: String): RendererInterface? {
        if (id.isBlank()) return null
        return list.firstOrNull { it.getUniqueIdentifier() == id || it.getRendererId() == id }
    }

    private fun firstCompatibleRenderer(list: List<RendererInterface>, mcVersion: String): RendererInterface {
        return list.firstOrNull { r ->
            isVersionSupportedByRenderer(mcVersion, "", r)
        } ?: list.first()
    }

    private fun probeEglGpuStrings(): Pair<String, String> {
        return runCatching {
            val eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (eglDisplay == EGL14.EGL_NO_DISPLAY) return@runCatching "" to ""
            if (!EGL14.eglInitialize(eglDisplay, null, 0, null, 0)) return@runCatching "" to ""

            val eglAttributes = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(eglDisplay, eglAttributes, 0, configs, 0, 1, numConfigs, 0) ||
                numConfigs[0] == 0
            ) {
                EGL14.eglTerminate(eglDisplay)
                return@runCatching "" to ""
            }

            val contextAttributes = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val context = EGL14.eglCreateContext(eglDisplay, configs[0]!!, EGL14.EGL_NO_CONTEXT, contextAttributes, 0)
            if (context == EGL14.EGL_NO_CONTEXT) {
                EGL14.eglTerminate(eglDisplay)
                return@runCatching "" to ""
            }

            val madeCurrent = EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, context)
            val vendor = if (madeCurrent) GLES20.glGetString(GLES20.GL_VENDOR).orEmpty() else ""
            val renderer = if (madeCurrent) GLES20.glGetString(GLES20.GL_RENDERER).orEmpty() else ""

            EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroyContext(eglDisplay, context)
            EGL14.eglTerminate(eglDisplay)
            vendor to renderer
        }.getOrDefault("" to "")
    }
}
