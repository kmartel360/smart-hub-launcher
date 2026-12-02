package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.MediaCustomActionClassifier
import com.smarthub.launcher.data.model.MediaCustomActionKind
import com.smarthub.launcher.data.model.MediaFormatting
import com.smarthub.launcher.data.model.MediaRepeatMode
import com.smarthub.launcher.data.model.MediaSessionInfo
import com.smarthub.launcher.data.model.MediaSourceApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaPlaybackLogicTest {

    @Test
    fun sourceApp_detectsSpotifyAndYouTubeMusicPackages() {
        assertEquals(MediaSourceApp.SPOTIFY, MediaSourceApp.fromPackage("com.spotify.music"))
        assertEquals(MediaSourceApp.YOUTUBE_MUSIC, MediaSourceApp.fromPackage("com.google.android.apps.youtube.music"))
        assertEquals(MediaSourceApp.YOUTUBE, MediaSourceApp.fromPackage("com.google.android.youtube"))
        assertEquals(MediaSourceApp.OTHER, MediaSourceApp.fromPackage("com.example.podcast"))
    }

    @Test
    fun interpolatedPosition_advancesWhilePlayingAndClampsToDuration() {
        val playing = MediaSessionInfo(
            sessionTokenHash = 1,
            packageName = "com.spotify.music",
            sourceApp = MediaSourceApp.SPOTIFY,
            sourceLabel = "Spotify",
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up, We're Dreaming",
            albumArt = null,
            isPlaying = true,
            positionMillis = 30_000L,
            durationMillis = 60_000L,
            lastPositionUpdateElapsedMillis = 100_000L,
            playbackSpeed = 1f,
            canSkipNext = true,
            canSkipPrevious = true,
            canSeek = true,
        )

        assertEquals(45_000L, playing.interpolatedPositionMillis(115_000L))
        assertEquals(60_000L, playing.interpolatedPositionMillis(200_000L))

        val paused = playing.copy(isPlaying = false)
        assertEquals(30_000L, paused.interpolatedPositionMillis(150_000L))
    }

    @Test
    fun formatDuration_formatsMinutesAndHoursCleanly() {
        assertEquals("0:00", MediaFormatting.formatDuration(0L))
        assertEquals("3:45", MediaFormatting.formatDuration(225_000L))
        assertEquals("1:02:05", MediaFormatting.formatDuration(3_725_000L))
    }

    @Test
    fun lrcParser_parsesTimestampsAndFindsActiveLine() {
        val sample = """
            [00:10.50] Waiting in a car
            [00:15.00][01:05.25] Waiting for a ride in the dark
            [00:20.00]
            [00:25.75] The night city grows
        """.trimIndent()

        val lines = LrcParser.parse(sample)
        assertEquals(4, lines.size)
        assertEquals(10_500L, lines[0].timeMillis)
        assertEquals("Waiting in a car", lines[0].text)
        assertEquals(15_000L, lines[1].timeMillis)
        assertEquals(25_750L, lines[2].timeMillis)
        assertEquals(65_250L, lines[3].timeMillis)

        assertEquals(-1, LrcParser.activeLineIndex(lines, 5_000L))
        assertEquals(0, LrcParser.activeLineIndex(lines, 12_000L))
        assertEquals(1, LrcParser.activeLineIndex(lines, 20_000L))
        assertEquals(3, LrcParser.activeLineIndex(lines, 70_000L))
    }

    @Test
    fun repeatMode_cyclesOffAllOneOff() {
        assertEquals(MediaRepeatMode.ALL, MediaRepeatMode.OFF.next())
        assertEquals(MediaRepeatMode.ONE, MediaRepeatMode.ALL.next())
        assertEquals(MediaRepeatMode.OFF, MediaRepeatMode.ONE.next())
    }

    @Test
    fun customActionClassifier_detectsYouTubeMusicAndSpotifyActions() {
        val ytLike = MediaCustomActionClassifier.classify("ACTION_THUMBS_UP", "Thumbs up")
        assertEquals(MediaCustomActionKind.LIKE, ytLike.kind)
        assertFalse(ytLike.isActive)

        val ytLiked = MediaCustomActionClassifier.classify("ACTION_REMOVE_THUMBS_UP", "Remove thumbs up")
        assertEquals(MediaCustomActionKind.LIKE, ytLiked.kind)
        assertTrue(ytLiked.isActive)

        val ytDislike = MediaCustomActionClassifier.classify("ACTION_THUMBS_DOWN", "Thumbs down")
        assertEquals(MediaCustomActionKind.DISLIKE, ytDislike.kind)

        val spShuffle = MediaCustomActionClassifier.classify("TURN_OFF_SHUFFLE", "Shuffle")
        assertEquals(MediaCustomActionKind.SHUFFLE, spShuffle.kind)
        assertTrue(spShuffle.isActive)

        val repeatOne = MediaCustomActionClassifier.classify("REPEAT_ONE", "Repeat one")
        assertEquals(MediaCustomActionKind.REPEAT, repeatOne.kind)
        assertTrue(repeatOne.isActive)
    }
}
