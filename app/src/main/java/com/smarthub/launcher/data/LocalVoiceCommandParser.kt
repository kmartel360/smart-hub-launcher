package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.MediaSourceApp

sealed interface LocalVoiceCommand {
    /**
     * When true, executes instantaneously (<50ms) locally even if a Gemini API key is configured.
     * When false, acts as the no-API-key fallback (while Gemini handles richer phrasing if a key is set).
     */
    val isInstantLocal: Boolean

    data object ShowLyrics : LocalVoiceCommand { override val isInstantLocal = true }
    data object ShowUpNext : LocalVoiceCommand { override val isInstantLocal = true }
    data class SwitchMusicService(val service: DefaultMusicService) : LocalVoiceCommand { override val isInstantLocal = true }
    data object OpenMusicDashboard : LocalVoiceCommand { override val isInstantLocal = true }

    data object PauseMedia : LocalVoiceCommand { override val isInstantLocal = true }
    data object ResumeMedia : LocalVoiceCommand { override val isInstantLocal = true }
    data object NextTrack : LocalVoiceCommand { override val isInstantLocal = true }
    data object PreviousTrack : LocalVoiceCommand { override val isInstantLocal = true }

    data object VolumeUp : LocalVoiceCommand { override val isInstantLocal = true }
    data object VolumeDown : LocalVoiceCommand { override val isInstantLocal = true }
    data object MuteVolume : LocalVoiceCommand { override val isInstantLocal = true }
    data class SetVolume(val percent: Int) : LocalVoiceCommand { override val isInstantLocal = true }

    data object AskWeather : LocalVoiceCommand { override val isInstantLocal = true }
    data object AskTime : LocalVoiceCommand { override val isInstantLocal = true }
    data object AskNowPlaying : LocalVoiceCommand { override val isInstantLocal = true }
    data object AskSchedule : LocalVoiceCommand { override val isInstantLocal = true }

    data class SetTimer(val minutes: Int, val label: String) : LocalVoiceCommand { override val isInstantLocal = true }
    data object EnterAmbientMode : LocalVoiceCommand { override val isInstantLocal = true }

    data class PlayMusic(val query: String, val explicitPackage: String?) : LocalVoiceCommand {
        override val isInstantLocal = false
    }
    data class ControlSmartHome(val deviceQuery: String, val action: String) : LocalVoiceCommand {
        override val isInstantLocal = false
    }
    data class AddTask(val title: String) : LocalVoiceCommand { override val isInstantLocal = false }
    data class OpenApp(val appQuery: String) : LocalVoiceCommand { override val isInstantLocal = false }
}

/**
 * Pure-Kotlin natural offline command parser for Smart Hub Launcher.
 * Enables instant voice/text hub controls with zero Gemini API key.
 */
object LocalVoiceCommandParser {
    private val VOLUME_SET_REGEX = Regex(
        """(?:set\s+)?(?:the\s+)?volume\s+(?:to\s+|at\s+)?(\d{1,3})\s*%?""",
        RegexOption.IGNORE_CASE,
    )
    private val TIMER_REGEX = Regex(
        """(\d{1,3})\s*(?:m|min|mins|minute|minutes)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val PLAY_SERVICE_SUFFIX_REGEX = Regex(
        """\s+on\s+(spotify|youtube\s+music|yt\s+music|youtube)$""",
        RegexOption.IGNORE_CASE,
    )

    fun parse(rawInput: String): LocalVoiceCommand? {
        val cleaned = rawInput.trim().trimEnd('?', '.', '!')
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase()

        // 1. Lyrics, Up Next & Music Source Switching
        if (lower in setOf("lyrics", "show lyrics", "show the lyrics", "open lyrics", "display lyrics", "song lyrics")) {
            return LocalVoiceCommand.ShowLyrics
        }
        if (lower in setOf("hide lyrics", "close lyrics", "show up next", "up next", "show queue")) {
            return LocalVoiceCommand.ShowUpNext
        }
        if (lower in setOf("switch to youtube music", "use youtube music", "switch to yt music", "youtube music")) {
            return LocalVoiceCommand.SwitchMusicService(DefaultMusicService.YOUTUBE_MUSIC)
        }
        if (lower in setOf("switch to spotify", "use spotify", "spotify")) {
            return LocalVoiceCommand.SwitchMusicService(DefaultMusicService.SPOTIFY)
        }
        if (lower in setOf("music dashboard", "music sources", "switch music", "change music app")) {
            return LocalVoiceCommand.OpenMusicDashboard
        }

        // 2. Media Transport Controls
        if (lower in setOf("pause", "pause music", "pause the music", "pause song", "stop music", "stop playing", "stop the music")) {
            return LocalVoiceCommand.PauseMedia
        }
        if (lower in setOf(
                "resume", "resume music", "resume the music", "continue", "continue music",
                "continue my music", "continue playing", "unpause", "play music",
            )
        ) {
            return LocalVoiceCommand.ResumeMedia
        }
        if (lower in setOf("next", "next song", "next track", "skip", "skip song", "skip track", "skip this song")) {
            return LocalVoiceCommand.NextTrack
        }
        if (lower in setOf("previous", "previous song", "previous track", "last song", "go back", "back a song")) {
            return LocalVoiceCommand.PreviousTrack
        }

        // 3. Volume Controls
        if (lower in setOf("mute", "mute volume", "mute speakers", "silence")) {
            return LocalVoiceCommand.MuteVolume
        }
        VOLUME_SET_REGEX.find(lower)?.let { match ->
            val rawNum = match.groupValues[1].toIntOrNull()
            if (rawNum != null) {
                val pct = if (rawNum in 1..10 && !lower.contains("%")) rawNum * 10 else rawNum.coerceIn(0, 100)
                return LocalVoiceCommand.SetVolume(pct)
            }
        }
        if (lower in setOf("volume up", "turn up", "turn it up", "turn up the volume", "turn volume up", "louder", "raise volume")) {
            return LocalVoiceCommand.VolumeUp
        }
        if (lower in setOf("volume down", "turn down", "turn it down", "turn down the volume", "turn volume down", "quieter", "softer", "lower volume")) {
            return LocalVoiceCommand.VolumeDown
        }

        // 4. Live Hub Info (Weather, Time, Now Playing, Calendar)
        if (lower in setOf(
                "weather", "what's the weather", "whats the weather", "what is the weather",
                "how's the weather", "hows the weather", "weather today", "temperature",
                "what's the temperature", "how hot is it", "how cold is it", "is it raining",
            )
        ) {
            return LocalVoiceCommand.AskWeather
        }
        if (lower in setOf("what time is it", "what's the time", "whats the time", "time", "current time")) {
            return LocalVoiceCommand.AskTime
        }
        if (lower in setOf("what's playing", "whats playing", "what is playing", "what song is this", "what's this song", "who sings this")) {
            return LocalVoiceCommand.AskNowPlaying
        }
        if (lower in setOf("what's on my calendar", "whats on my calendar", "my schedule", "what's next on my calendar", "next event", "calendar")) {
            return LocalVoiceCommand.AskSchedule
        }

        // 5. Timers & Ambient Mode
        if (lower.contains("timer")) {
            TIMER_REGEX.find(lower)?.let { match ->
                val mins = (match.groupValues[1].toIntOrNull() ?: 5).coerceIn(1, 180)
                return LocalVoiceCommand.SetTimer(minutes = mins, label = "${mins}m Timer")
            }
        }
        if (lower in setOf("ambient", "ambient mode", "clock mode", "standby", "screen saver", "enter ambient mode")) {
            return LocalVoiceCommand.EnterAmbientMode
        }

        // 6. No-API-key fallback commands (Play music, Smart Home, Tasks, Open app)
        if (lower.startsWith("play ")) {
            val explicitPkg = when {
                lower.contains("on spotify") -> MediaSourceApp.SPOTIFY.packageName
                lower.contains("on youtube music") || lower.contains("on yt music") || lower.contains("on youtube") ->
                    MediaSourceApp.YOUTUBE_MUSIC.packageName
                else -> null
            }
            val query = cleaned.substring(5)
                .replace(PLAY_SERVICE_SUFFIX_REGEX, "")
                .trim()
            if (query.isNotEmpty()) {
                return LocalVoiceCommand.PlayMusic(query = query, explicitPackage = explicitPkg)
            }
        }

        if (lower.startsWith("turn on ") || lower.startsWith("turn off ") || lower.startsWith("toggle ")) {
            val (action, prefixLen) = when {
                lower.startsWith("turn on ") -> "on" to 8
                lower.startsWith("turn off ") -> "off" to 9
                else -> "toggle" to 7
            }
            val device = cleaned.substring(prefixLen).trim()
            if (device.isNotEmpty()) {
                return LocalVoiceCommand.ControlSmartHome(deviceQuery = device, action = action)
            }
        }

        if (lower.startsWith("remind me to ") || lower.startsWith("add task ")) {
            val title = if (lower.startsWith("remind me to ")) {
                cleaned.substring(13).trim()
            } else {
                cleaned.substring(9).trim()
            }
            if (title.isNotEmpty()) {
                return LocalVoiceCommand.AddTask(title = title)
            }
        }

        if (lower.startsWith("open ")) {
            val appName = cleaned.substring(5).trim()
            if (appName.isNotEmpty()) {
                return LocalVoiceCommand.OpenApp(appQuery = appName)
            }
        }

        return null
    }
}
