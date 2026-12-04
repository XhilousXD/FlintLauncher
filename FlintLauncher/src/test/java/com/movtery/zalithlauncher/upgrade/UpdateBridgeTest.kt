package com.movtery.zalithlauncher.upgrade

import com.movtery.zalithlauncher.game.download.assets.platform.IS_CURSEFORGE_ENABLED
import com.movtery.zalithlauncher.game.download.assets.platform.Platform
import com.movtery.zalithlauncher.game.download.assets.platform.enabledPlatforms
import com.movtery.zalithlauncher.game.download.assets.platform.resolveActivePlatform
import com.movtery.zalithlauncher.path.GLOBAL_JSON
import com.movtery.zalithlauncher.path.URL_NETLIFY_LATEST_API
import com.movtery.zalithlauncher.path.URL_NETLIFY_LATEST_MANIFEST
import com.movtery.zalithlauncher.path.URL_SUPABASE_LATEST_RPC
import com.movtery.zalithlauncher.path.URL_UPDATE_EMULATOR
import com.movtery.zalithlauncher.path.URL_UPDATE_FALLBACK_MANIFEST
import com.movtery.zalithlauncher.path.URL_UPDATE_LOCAL_ADB
import com.movtery.zalithlauncher.path.normalizeUpdateFeedUrl
import com.movtery.zalithlauncher.path.resolveUpdateFeedUrls
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateBridgeTest {

    @Test
    fun `normalizeUpdateFeedUrl normalizes host, base url, and json url`() {
        assertEquals("", normalizeUpdateFeedUrl("   "))
        assertEquals("http://192.168.1.4:3456/api/v1/latest", normalizeUpdateFeedUrl("192.168.1.4:3456"))
        assertEquals("http://192.168.1.4:3456/api/v1/latest", normalizeUpdateFeedUrl("http://192.168.1.4:3456/"))
        assertEquals("https://flintlauncher.netlify.app/api/v1/latest", normalizeUpdateFeedUrl("flintlauncher.netlify.app"))
        assertEquals("https://flint.example.com/api/v1/latest", normalizeUpdateFeedUrl("https://flint.example.com/api/v1/latest"))
        assertEquals("https://example.com/releases/latest.json", normalizeUpdateFeedUrl("https://example.com/releases/latest.json"))
    }

    @Test
    fun `resolveUpdateFeedUrls uses defaults when blank and custom url when set`() {
        val defaults = resolveUpdateFeedUrls("")
        assertEquals(
            listOf(
                URL_SUPABASE_LATEST_RPC,
                URL_UPDATE_FALLBACK_MANIFEST,
                URL_NETLIFY_LATEST_API,
                URL_NETLIFY_LATEST_MANIFEST,
                "$URL_UPDATE_LOCAL_ADB/api/v1/latest",
                "$URL_UPDATE_EMULATOR/api/v1/latest"
            ),
            defaults
        )

        val custom = resolveUpdateFeedUrls("http://192.168.0.20:3456")
        assertEquals(listOf("http://192.168.0.20:3456/api/v1/latest"), custom)
    }

    @Test
    fun `GLOBAL_JSON decodes flint web server RemoteData payload`() {
        val payload = """
            {
              "code": 200047,
              "version": "2.8.0",
              "created_at": "2026-12-03T06:20:00.000Z",
              "default_cloud_drive": null,
              "cloud_drives": [],
              "files": [
                {
                  "file_name": "FlintLauncher-Debug-2.8.0.apk",
                  "uri": "http://192.168.1.4:3456/downloads/FlintLauncher-Debug-2.8.0.apk",
                  "arch": "all",
                  "size": 412363671,
                  "sha256": "3B78E270191BD5FF06F44B6916725507C003C8AC8AD4B2DE0D9D8A64848C59A3"
                }
              ],
              "default_body": {
                "language": "en",
                "markdown": "### Release v2.8.0\n- New bridge update"
              },
              "bodies": [
                {
                  "language": "en",
                  "markdown": "### Release v2.8.0\n- New bridge update"
                }
              ]
            }
        """.trimIndent()

        val remote = GLOBAL_JSON.decodeFromString(RemoteData.serializer(), payload)
        assertEquals(200047, remote.code)
        assertEquals("2.8.0", remote.version)
        assertEquals(1, remote.files.size)
        assertEquals(RemoteData.RemoteFile.Arch.ALL, remote.files[0].arch)
        assertEquals("FlintLauncher-Debug-2.8.0.apk", remote.files[0].fileName)
        assertEquals("3B78E270191BD5FF06F44B6916725507C003C8AC8AD4B2DE0D9D8A64848C59A3", remote.files[0].sha256)
    }

    @Test
    fun `assets platform defaults to Modrinth with CurseForge disabled`() {
        assertEquals(false, IS_CURSEFORGE_ENABLED)
        assertEquals(listOf(Platform.MODRINTH), enabledPlatforms)
        assertEquals(Platform.MODRINTH, Platform.CURSEFORGE.resolveActivePlatform())
        assertEquals(Platform.MODRINTH, Platform.MODRINTH.resolveActivePlatform())
    }
}
