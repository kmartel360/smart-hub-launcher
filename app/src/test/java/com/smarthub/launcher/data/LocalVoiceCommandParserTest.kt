package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.MediaSourceApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalVoiceCommandParserTest {

    @Test
    fun parse_mediaTransportAndLyricsCommands() {
        assertEquals(LocalVoiceCommand.ShowLyrics, LocalVoiceCommandParser.parse("Show lyrics!"))
        assertEquals(LocalVoiceCommand.ShowUpNext, LocalVoiceCommandParser.parse("hide lyrics"))
        assertEquals(LocalVoiceCommand.PauseMedia, LocalVoiceCommandParser.parse("Pause music"))
        assertEquals(LocalVoiceCommand.ResumeMedia, LocalVoiceCommandParser.parse("Continue music"))
        assertEquals(LocalVoiceCommand.NextTrack, LocalVoiceCommandParser.parse("skip song"))
        assertEquals(LocalVoiceCommand.PreviousTrack, LocalVoiceCommandParser.parse("previous track"))
    }

    @Test
    fun parse_volumeCommandsAndPercentScaling() {
        assertEquals(LocalVoiceCommand.VolumeUp, LocalVoiceCommandParser.parse("turn it up"))
        assertEquals(LocalVoiceCommand.VolumeDown, LocalVoiceCommandParser.parse("volume down"))
        assertEquals(LocalVoiceCommand.MuteVolume, LocalVoiceCommandParser.parse("mute"))
        assertEquals(LocalVoiceCommand.SetVolume(65), LocalVoiceCommandParser.parse("set volume to 65%"))
        assertEquals(LocalVoiceCommand.SetVolume(40), LocalVoiceCommandParser.parse("volume 4"))
        assertEquals(LocalVoiceCommand.SetVolume(100), LocalVoiceCommandParser.parse("volume 120%"))
    }

    @Test
    fun parse_liveHubQueriesAndTimers() {
        assertEquals(LocalVoiceCommand.AskWeather, LocalVoiceCommandParser.parse("What's the weather?"))
        assertEquals(LocalVoiceCommand.AskTime, LocalVoiceCommandParser.parse("what time is it?"))
        assertEquals(LocalVoiceCommand.AskNowPlaying, LocalVoiceCommandParser.parse("What song is this?"))
        assertEquals(LocalVoiceCommand.AskSchedule, LocalVoiceCommandParser.parse("What's on my calendar?"))
        assertEquals(LocalVoiceCommand.SetTimer(12, "12m Timer"), LocalVoiceCommandParser.parse("set a 12 minute timer"))
        assertEquals(LocalVoiceCommand.EnterAmbientMode, LocalVoiceCommandParser.parse("clock mode"))
    }

    @Test
    fun parse_playMusicAndSmartHomeFallbacks() {
        val playDefault = LocalVoiceCommandParser.parse("Play chill lo-fi beats")
        assertEquals(LocalVoiceCommand.PlayMusic("chill lo-fi beats", null), playDefault)

        val playSpotify = LocalVoiceCommandParser.parse("Play Daft Punk on Spotify")
        assertEquals(
            LocalVoiceCommand.PlayMusic("Daft Punk", MediaSourceApp.SPOTIFY.packageName),
            playSpotify,
        )

        val playYtm = LocalVoiceCommandParser.parse("Play Jazz on YouTube Music")
        assertEquals(
            LocalVoiceCommand.PlayMusic("Jazz", MediaSourceApp.YOUTUBE_MUSIC.packageName),
            playYtm,
        )

        val smartHome = LocalVoiceCommandParser.parse("Turn off Living Room Lights")
        assertEquals(LocalVoiceCommand.ControlSmartHome("Living Room Lights", "off"), smartHome)

        val task = LocalVoiceCommandParser.parse("Remind me to buy coffee")
        assertEquals(LocalVoiceCommand.AddTask("buy coffee"), task)

        assertTrue(LocalVoiceCommand.AskWeather.isInstantLocal)
        assertNull(LocalVoiceCommandParser.parse("How many teaspoons in a cup?"))
    }
}
