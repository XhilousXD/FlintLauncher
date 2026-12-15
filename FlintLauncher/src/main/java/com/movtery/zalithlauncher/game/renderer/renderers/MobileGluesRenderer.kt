/*
 * Flint Launcher (based on Zalith Launcher 2)
 * Built-in MobileGlues Renderer Integration
 */

package com.movtery.zalithlauncher.game.renderer.renderers

import android.os.Environment
import com.movtery.zalithlauncher.game.renderer.RendererInterface
import com.movtery.zalithlauncher.path.PathManager
import java.io.File

object MobileGluesRenderer : RendererInterface {
    override fun getRendererId(): String = "opengles3"

    override fun getUniqueIdentifier(): String = "fcl-builtin-mobileglues-renderer"

    override fun getRendererName(): String = "MobileGlues (Inbuilt)"

    override fun getRendererSummary(): String = "Built-in MobileGlues: High-performance OpenGL ES 3.x -> OpenGL 4.x wrapper. Supports Sodium, Iris & Shaders without needing external APK."

    override fun getMinMCVersion(): String = "1.17"

    override fun getDisplayMinMCVersion(): String = "1.17"

    override fun getRendererEnv(): Lazy<Map<String, String>> = lazy {
        val externalMgDir = File(Environment.getExternalStorageDirectory(), "MG")
        val canUseExternal = runCatching {
            (externalMgDir.exists() || externalMgDir.mkdirs()) && externalMgDir.canWrite()
        }.getOrDefault(false)
        val mgDir = if (canUseExternal) {
            externalMgDir
        } else {
            File(PathManager.DIR_FILES_EXTERNAL, "MG").apply {
                runCatching { mkdirs() }
            }
        }
        ensureDefaultConfig(mgDir)
        buildMap {
            put("LIBGL_ES", "3")
            put("POJAV_RENDERER", "opengles3")
            put("POJAVEXEC_EGL", "libmobileglues.so")
            put("LIBGL_EGL", "libmobileglues.so")
            put("MG_COUNT_LAUNCH", "1")
            put("MG_DIR_PATH", mgDir.absolutePath)
        }
    }

    override fun getDlopenLibrary(): Lazy<List<String>> = lazy { emptyList() }

    override fun getRendererLibrary(): String = "libmobileglues.so"

    override fun getRendererEGL(): String = "libmobileglues.so"

    private fun ensureDefaultConfig(mgDir: File) {
        val configFile = File(mgDir, "config.json")
        if (configFile.exists()) return
        runCatching {
            mgDir.mkdirs()
            configFile.writeText(
                """
                {
                  "enableANGLE": 0,
                  "enableNoError": 0,
                  "enableExtGL43": 0,
                  "enableExtComputeShader": 0,
                  "maxGlslCacheSize": 32,
                  "multidrawMode": 0,
                  "angleDepthClearFixMode": 0,
                  "fsr1Setting": 0,
                  "customGLVersion": 0
                }
                """.trimIndent()
            )
        }
    }
}
