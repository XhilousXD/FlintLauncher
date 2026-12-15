package com.movtery.zalithlauncher.game.renderer

import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.plugin.driver.Driver
import com.movtery.zalithlauncher.game.renderer.renderers.FreedrenoRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.GL4ESRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.KopperZinkRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.NGGL4ESRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.PanfrostRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.VirGLRenderer
import com.movtery.zalithlauncher.game.version.installed.GraphicsApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RendererAdvisorTest {

    private val builtInRenderers: List<RendererInterface> = listOf(
        MobileGluesRenderer,
        NGGL4ESRenderer,
        GL4ESRenderer,
        KopperZinkRenderer,
        VirGLRenderer,
        FreedrenoRenderer,
        PanfrostRenderer
    )

    private val sampleDrivers: List<Driver> = listOf(
        Driver(id = "default turnip", appName = "", appVersion = "", name = "Turnip", path = "", isLauncher = true),
        Driver(id = "com.fcl.driver.system", appName = "System Vulkan", appVersion = "1.0", name = "System Driver", path = "", isLauncher = false)
    )

    @Test
    fun `classifyGpuVendor recognizes major mobile GPUs`() {
        assertEquals(GpuVendor.ADRENO, RendererAdvisor.classifyGpuVendor("Qualcomm", "Adreno (TM) 740"))
        assertEquals(GpuVendor.MALI, RendererAdvisor.classifyGpuVendor("ARM", "Mali-G78"))
        assertEquals(GpuVendor.POWERVR, RendererAdvisor.classifyGpuVendor("Imagination Technologies", "PowerVR Rogue GE8320"))
        assertEquals(GpuVendor.XCLIPSE, RendererAdvisor.classifyGpuVendor("Samsung Electronics", "Samsung Xclipse 940"))
        assertEquals(GpuVendor.EMULATOR, RendererAdvisor.classifyGpuVendor("Google", "Android Emulator OpenGL ES Translator (SwiftShader)"))
    }

    @Test
    fun `selectDefaultsForDevice picks MobileGlues and Turnip for modern Adreno phone`() {
        val profile = DeviceHardwareProfile(
            gpuVendor = GpuVendor.ADRENO,
            gpuName = "Adreno (TM) 730",
            socName = "SM8450",
            hasVulkanSupport = true,
            totalRamMb = 8192,
            androidSdk = 34
        )

        val result = RendererAdvisor.selectDefaultsForDevice(profile, builtInRenderers, sampleDrivers)
        assertEquals(MobileGluesRenderer.getUniqueIdentifier(), result.selectedRenderer?.getUniqueIdentifier())
        assertEquals("default turnip", result.selectedDriver?.id)
        assertFalse(result.zinkPreferSystemDriver)
    }

    @Test
    fun `selectDefaultsForDevice picks Krypton and non-Turnip driver for mid-range Mali phone`() {
        val profile = DeviceHardwareProfile(
            gpuVendor = GpuVendor.MALI,
            gpuName = "Mali-G57 MC2",
            socName = "MT6833",
            hasVulkanSupport = true,
            totalRamMb = 2048,
            androidSdk = 31
        )

        val result = RendererAdvisor.selectDefaultsForDevice(profile, builtInRenderers, sampleDrivers)
        assertEquals(NGGL4ESRenderer.getUniqueIdentifier(), result.selectedRenderer?.getUniqueIdentifier())
        assertEquals("com.fcl.driver.system", result.selectedDriver?.id)
        assertTrue(result.zinkPreferSystemDriver)
    }

    @Test
    fun `recommendForVersion suggests GL4ES for Alpha Beta and 1_8_9 and flags MobileGlues incompatible`() {
        val adrenoProfile = DeviceHardwareProfile(
            gpuVendor = GpuVendor.ADRENO,
            gpuName = "Adreno (TM) 740",
            socName = "SM8550",
            hasVulkanSupport = true,
            totalRamMb = 12288,
            androidSdk = 35
        )

        for (ver in listOf("a1.2.6", "b1.7.3", "1.8.9", "1.12.2")) {
            val rec = RendererAdvisor.recommendForVersion(
                mcVersion = ver,
                currentEffectiveRendererId = MobileGluesRenderer.getUniqueIdentifier(),
                profile = adrenoProfile,
                availableRenderers = builtInRenderers
            )
            assertNotNull(rec)
            assertEquals(VersionReleaseCategory.LEGACY_ALPHA_BETA, rec!!.category)
            assertEquals(GL4ESRenderer.getUniqueIdentifier(), rec.renderer.getUniqueIdentifier())
            assertTrue("Expected $ver to flag MobileGlues incompatible", rec.isCurrentIncompatible)
        }
    }

    @Test
    fun `recommendForVersion suggests GL4ES for 1_16_5 and MobileGlues for 1_21_4 Fabric`() {
        val adrenoProfile = DeviceHardwareProfile(
            gpuVendor = GpuVendor.ADRENO,
            gpuName = "Adreno (TM) 740",
            socName = "SM8550",
            hasVulkanSupport = true,
            totalRamMb = 8192,
            androidSdk = 35
        )

        val midRec = RendererAdvisor.recommendForVersion(
            mcVersion = "1.16.5",
            currentEffectiveRendererId = MobileGluesRenderer.getUniqueIdentifier(),
            profile = adrenoProfile,
            availableRenderers = builtInRenderers
        )
        assertNotNull(midRec)
        assertEquals(VersionReleaseCategory.MID_ERA_GL, midRec!!.category)
        assertEquals(GL4ESRenderer.getUniqueIdentifier(), midRec.renderer.getUniqueIdentifier())
        assertTrue(midRec.isCurrentIncompatible)

        val modernRec = RendererAdvisor.recommendForVersion(
            mcVersion = "1.21.4",
            loaders = listOf(ModLoader.FABRIC),
            currentEffectiveRendererId = GL4ESRenderer.getUniqueIdentifier(),
            profile = adrenoProfile,
            availableRenderers = builtInRenderers
        )
        assertNotNull(modernRec)
        assertEquals(VersionReleaseCategory.MODERN_GL, modernRec!!.category)
        assertEquals(MobileGluesRenderer.getUniqueIdentifier(), modernRec.renderer.getUniqueIdentifier())
        assertFalse(modernRec.isCurrentIncompatible)
    }

    @Test
    fun `recommendForVersion classifies snapshots and 26_2 Vulkan accurately`() {
        val adrenoProfile = DeviceHardwareProfile(
            gpuVendor = GpuVendor.ADRENO,
            gpuName = "Adreno (TM) 750",
            socName = "SM8650",
            hasVulkanSupport = true,
            totalRamMb = 12288,
            androidSdk = 36
        )

        val snapRec = RendererAdvisor.recommendForVersion(
            mcVersion = "24w14a",
            profile = adrenoProfile,
            availableRenderers = builtInRenderers
        )
        assertEquals(VersionReleaseCategory.MODERN_GL, snapRec!!.category)
        assertEquals(MobileGluesRenderer.getUniqueIdentifier(), snapRec.renderer.getUniqueIdentifier())

        val vulkanRec = RendererAdvisor.recommendForVersion(
            mcVersion = "26.2",
            hasVulkanBackend = true,
            profile = adrenoProfile,
            availableRenderers = builtInRenderers
        )
        assertEquals(VersionReleaseCategory.NEXT_GEN_VULKAN, vulkanRec!!.category)
        assertEquals(GraphicsApi.VULKAN, vulkanRec.suggestedGraphicsApi)

        val olderMaliProfile = DeviceHardwareProfile(
            gpuVendor = GpuVendor.MALI,
            gpuName = "Mali-G57 MC2",
            socName = "MT6833",
            hasVulkanSupport = true,
            totalRamMb = 4096,
            androidSdk = 31
        )
        val mc263Rec = RendererAdvisor.recommendForVersion(
            mcVersion = "26.3",
            hasVulkanBackend = true,
            currentEffectiveRendererId = NGGL4ESRenderer.getUniqueIdentifier(),
            profile = olderMaliProfile,
            availableRenderers = builtInRenderers
        )
        assertEquals(VersionReleaseCategory.NEXT_GEN_VULKAN, mc263Rec!!.category)
        assertEquals(GraphicsApi.DEFAULT_OPENGL, mc263Rec.suggestedGraphicsApi)
        assertEquals(MobileGluesRenderer.getUniqueIdentifier(), mc263Rec.renderer.getUniqueIdentifier())
        assertTrue(mc263Rec.isCurrentIncompatible)
    }
}
