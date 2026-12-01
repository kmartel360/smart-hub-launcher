package com.smarthub.launcher.data.model

import android.graphics.Bitmap
import java.util.Locale

enum class MediaSourceApp(
    val displayName: String,
    val packageName: String,
    val brandColorArgb: Long,
) {
    SPOTIFY("Spotify", "com.spotify.music", 0xFF1DB954),
    YOUTUBE_MUSIC("YouTube Music", "com.google.android.apps.youtube.music", 0xFFFF0033),
    YOUTUBE("YouTube", "com.google.android.youtube", 0xFFFF0000),
    OTHER("Media", "", 0xFF38BDF8);

    companion object {
        fun fromPackage(pkg: String): MediaSourceApp = when (pkg) {
            SPOTIFY.packageName, "com.spotify.lite" -> SPOTIFY
            YOUTUBE_MUSIC.packageName -> YOUTUBE_MUSIC
            YOUTUBE.packageName -> YOUTUBE
            else -> OTHER
        }
    }
}

data class MediaQueueTrack(
    val queueId: Long,
    val title: String,
    val subtitle: String,
)

data class SyncedLyricLine(
    val timeMillis: Long,
    val text: String,
)

sealed interface LyricsState {
    data object Idle : LyricsState
    data class Loading(val trackKey: String) : LyricsState
    data class Synced(val trackKey: String, val lines: List<SyncedLyricLine>) : LyricsState
    data class Plain(val trackKey: String, val lines: List<String>) : LyricsState
    data class NotFound(val trackKey: String, val message: String) : LyricsState
}

data class MediaSessionInfo(
    val sessionTokenHash: Int,
    val packageName: String,
    val sourceApp: MediaSourceApp,
    val sourceLabel: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumArt: Bitmap?,
    val isPlaying: Boolean,
    val positionMillis: Long,
    val durationMillis: Long,
    val lastPositionUpdateElapsedMillis: Long,
    val playbackSpeed: Float,
    val canSkipNext: Boolean,
    val canSkipPrevious: Boolean,
    val canSeek: Boolean,
    val queueItems: List<MediaQueueTrack> = emptyList(),
) {
    val trackKey: String
        get() = "${artist.trim().lowercase()}|${title.trim().lowercase()}"

    fun interpolatedPositionMillis(nowElapsedMillis: Long): Long {
        val raw = if (isPlaying && lastPositionUpdateElapsedMillis > 0L) {
            val delta = (nowElapsedMillis - lastPositionUpdateElapsedMillis).coerceAtLeast(0L)
            positionMillis + (delta * playbackSpeed).toLong()
        } else {
            positionMillis
        }
        return if (durationMillis > 0L) {
            raw.coerceIn(0L, durationMillis)
        } else {
            raw.coerceAtLeast(0L)
        }
    }
}

data class LastPlayedLocalTrack(
    val title: String,
    val artist: String,
    val sourceApp: MediaSourceApp,
    val sourceLabel: String,
    val playedAtMillis: Long,
)

data class MediaPlaybackState(
    val hasNotificationAccess: Boolean = false,
    val sessions: List<MediaSessionInfo> = emptyList(),
    val selectedIndex: Int = 0,
    val mediaVolumePercent: Int = 50,
    val lastLocalTrack: LastPlayedLocalTrack? = null,
    val recentLocalTracks: List<LastPlayedLocalTrack> = emptyList(),
) {
    val activeSession: MediaSessionInfo?
        get() = sessions.getOrNull(selectedIndex.coerceIn(0, (sessions.size - 1).coerceAtLeast(0)))
}

object MediaFormatting {
    fun formatDuration(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
        }
    }
}
