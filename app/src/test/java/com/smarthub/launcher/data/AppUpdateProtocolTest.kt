package com.smarthub.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateProtocolTest {

    @Test
    fun normalizeRepoSlug_stripsHttpsAndGitSuffix() {
        assertEquals(
            "kmartel360/smart-hub-launcher",
            AppUpdateProtocol.normalizeRepoSlug("https://github.com/kmartel360/smart-hub-launcher.git"),
        )
        assertEquals(
            "kmartel360/smart-hub-launcher",
            AppUpdateProtocol.normalizeRepoSlug("  kmartel360/smart-hub-launcher/ "),
        )
    }

    @Test
    fun isRemoteNewer_comparesSemVerTriplesIgnoringSuffixes() {
        assertTrue(AppUpdateProtocol.isRemoteNewer("0.7.0-music-handoff", "v0.8.0"))
        assertTrue(AppUpdateProtocol.isRemoteNewer("0.8.0-github-updater", "v0.8.1"))
        assertTrue(AppUpdateProtocol.isRemoteNewer("0.9.9", "v1.0.0"))
        assertFalse(AppUpdateProtocol.isRemoteNewer("0.8.0-github-updater", "v0.8.0"))
        assertFalse(AppUpdateProtocol.isRemoteNewer("0.8.0-github-updater", "v0.7.5"))
    }

    @Test
    fun parseReleaseJson_extractsApkAssetApiAndDownloadUrls() {
        val sample = """
            {
              "tag_name": "v0.8.0",
              "name": "Smart Hub v0.8.0",
              "body": "Added GitHub OTA updater and Spotify Connect handoff.",
              "published_at": "2026-11-30T23:55:00Z",
              "html_url": "https://github.com/kmartel360/smart-hub-launcher/releases/tag/v0.8.0",
              "assets": [
                {
                  "name": "checksums.txt",
                  "url": "https://api.github.com/repos/kmartel360/smart-hub-launcher/releases/assets/10",
                  "browser_download_url": "https://github.com/.../checksums.txt",
                  "size": 128
                },
                {
                  "name": "smart-hub-launcher-debug.apk",
                  "url": "https://api.github.com/repos/kmartel360/smart-hub-launcher/releases/assets/11",
                  "browser_download_url": "https://github.com/kmartel360/smart-hub-launcher/releases/download/v0.8.0/smart-hub-launcher-debug.apk",
                  "size": 70123456
                }
              ]
            }
        """.trimIndent()

        val release = AppUpdateProtocol.parseReleaseJson(sample)
        assertNotNull(release)
        assertEquals("v0.8.0", release!!.tagName)
        assertEquals("smart-hub-launcher-debug.apk", release.apkAssetName)
        assertEquals(
            "https://api.github.com/repos/kmartel360/smart-hub-launcher/releases/assets/11",
            release.apkAssetApiUrl,
        )
        assertEquals(70123456L, release.apkSizeBytes)
    }
}
