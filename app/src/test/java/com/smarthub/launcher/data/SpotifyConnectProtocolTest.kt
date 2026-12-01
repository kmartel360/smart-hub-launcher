package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.HubSettings
import com.smarthub.launcher.data.model.SpotifyConnectDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyConnectProtocolTest {

    @Test
    fun pkceChallenge_matchesRfc7636Vector() {
        // Official RFC 7636 Appendix B test vector
        val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        val challenge = SpotifyConnectProtocol.generateCodeChallengeS256(verifier)
        assertEquals("E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM", challenge)
    }

    @Test
    fun buildAuthorizeUrl_containsRequiredPkceParams() {
        val url = SpotifyConnectProtocol.buildAuthorizeUrl(
            clientId = "abc123client",
            codeChallenge = "test_challenge",
            state = "state_xyz",
        )
        assertTrue(url.startsWith("https://accounts.spotify.com/authorize?"))
        assertTrue(url.contains("client_id=abc123client"))
        assertTrue(url.contains("code_challenge_method=S256"))
        assertTrue(url.contains("code_challenge=test_challenge"))
        assertTrue(url.contains("state=state_xyz"))
        assertTrue(url.contains("smarthub%3A%2F%2Fspotify-callback"))
    }

    @Test
    fun parsePlayerState_extractsActiveCarOrPhoneTrack() {
        val sample = """
            {
              "is_playing": true,
              "progress_ms": 62000,
              "device": {
                "id": "phone-1",
                "name": "Kevin's Pixel (Car)",
                "type": "Smartphone"
              },
              "context": {
                "uri": "spotify:playlist:37i9dQZF1DXcBWIGoYBM5M"
              },
              "item": {
                "uri": "spotify:track:4cOdK2wGLETKBW3PvgPWqT",
                "name": "Midnight City",
                "duration_ms": 243000,
                "artists": [{"name": "M83"}],
                "album": {
                  "name": "Hurry Up, We're Dreaming",
                  "images": [{"width": 300, "url": "https://i.scdn.co/image/test300"}]
                }
              }
            }
        """.trimIndent()

        val parsed = SpotifyConnectProtocol.parsePlayerState(sample)
        assertNotNull(parsed)
        assertEquals("Midnight City", parsed!!.title)
        assertEquals("M83", parsed.artist)
        assertEquals("Kevin's Pixel (Car)", parsed.deviceName)
        assertTrue(parsed.isCurrentlyPlaying)
        assertTrue(parsed.isRemoteSessionActive)
        assertEquals("https://i.scdn.co/image/test300", parsed.artworkUrl)
        assertEquals("spotify:playlist:37i9dQZF1DXcBWIGoYBM5M", parsed.contextUri)
    }

    @Test
    fun parseRecentlyPlayed_deduplicatesAndPreservesOrder() {
        val sample = """
            {
              "items": [
                {
                  "played_at": "2026-11-30T22:15:00Z",
                  "context": {"uri": "spotify:album:abc"},
                  "track": {
                    "uri": "spotify:track:1",
                    "name": "Track One",
                    "duration_ms": 200000,
                    "artists": [{"name": "Artist A"}],
                    "album": {"name": "Album 1", "images": []}
                  }
                },
                {
                  "played_at": "2026-11-30T22:10:00Z",
                  "track": {
                    "uri": "spotify:track:1",
                    "name": "Track One",
                    "duration_ms": 200000,
                    "artists": [{"name": "Artist A"}],
                    "album": {"name": "Album 1", "images": []}
                  }
                },
                {
                  "played_at": "2026-11-30T22:05:00Z",
                  "track": {
                    "uri": "spotify:track:2",
                    "name": "Track Two",
                    "duration_ms": 180000,
                    "artists": [{"name": "Artist B"}, {"name": "Artist C"}],
                    "album": {"name": "Album 2", "images": []}
                  }
                }
              ]
            }
        """.trimIndent()

        val tracks = SpotifyConnectProtocol.parseRecentlyPlayed(sample)
        assertEquals(2, tracks.size)
        assertEquals("Track One", tracks[0].title)
        assertFalse(tracks[0].isRemoteSessionActive)
        assertEquals("Artist B, Artist C", tracks[1].artist)
    }

    @Test
    fun findTabletDevice_prefersLenovoTabPlusModelOverPhone() {
        val devices = listOf(
            SpotifyConnectDevice("d1", "Kevin's Pixel", "Smartphone", true, 80),
            SpotifyConnectDevice("d2", "Lenovo Tab Plus", "Tablet", false, 55),
            SpotifyConnectDevice("d3", "Living Room TV", "TV", false, 40),
        )
        val match = SpotifyConnectProtocol.findTabletDevice(
            devices = devices,
            deviceModel = "TB351FU",
            deviceBrand = "Lenovo",
        )
        assertNotNull(match)
        assertEquals("d2", match!!.id)
    }

    @Test
    fun hubSettings_defaultsToSpotifyAndSupportsYouTubeMusic() {
        val defaults = HubSettings()
        assertEquals(DefaultMusicService.SPOTIFY, defaults.defaultMusicService)
        assertEquals("com.google.android.apps.youtube.music", DefaultMusicService.YOUTUBE_MUSIC.packageName)
    }

    @Test
    fun geminiControlMediaTool_exposesShowLyricsAction() {
        val tools = GeminiProtocol.buildToolsJson(enableGoogleSearch = false).toString()
        assertTrue(tools.contains("show_lyrics"))
        assertTrue(tools.contains("show_up_next"))
    }
}
