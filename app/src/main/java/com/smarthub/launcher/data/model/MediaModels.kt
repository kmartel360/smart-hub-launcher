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

enum class MediaRepeatMode {
    OFF,
    ALL,
    ONE;

    fun next(): MediaRepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

enum class MediaCustomActionKind {
    SHUFFLE,
    REPEAT,
    LIKE,
    DISLIKE,
    OTHER,
}

data class MediaCustomActionItem(
    val actionId: String,
    val label: String,
    val kind: MediaCustomActionKind,
    val isActive: Boolean = false,
)

/**
 * Pure JVM-testable classifier for `PlaybackState.CustomAction` entries published by
 * YouTube Music, Spotify, and Android Media3 sessions.
 */
object MediaCustomActionClassifier {
    fun classify(actionId: String, label: String): MediaCustomActionItem {
        val raw = "${actionId.lowercase()} ${label.lowercase()}".trim()

        val kind = when {
            raw.contains("shuffle") -> MediaCustomActionKind.SHUFFLE
            raw.contains("repeat") || raw.contains("loop") -> MediaCustomActionKind.REPEAT
            raw.contains("thumb_down") ||
                raw.contains("thumbs_down") ||
                raw.contains("dislike") ||
                raw.contains("unlike_down") -> MediaCustomActionKind.DISLIKE
            raw.contains("thumb_up") ||
                raw.contains("thumbs_up") ||
                raw.contains("like") ||
                raw.contains("heart") ||
                raw.contains("favorite") ||
                raw.contains("favourite") ||
                raw.contains("collection") ||
                raw.contains("love") -> MediaCustomActionKind.LIKE
            else -> MediaCustomActionKind.OTHER
        }

        val isActive = when (kind) {
            MediaCustomActionKind.SHUFFLE ->
                raw.contains("turn_off") ||
                    raw.contains("disable") ||
                    raw.contains("unshuffle") ||
                    raw.contains("shuffle_on") ||
                    raw.contains("shuffle_all") ||
                    raw.contains("selected")
            MediaCustomActionKind.REPEAT ->
                raw.contains("repeat_one") ||
                    raw.contains("repeat_all") ||
                    raw.contains("repeat_on") ||
                    raw.contains("turn_off") ||
                    raw.contains("disable") ||
                    raw.contains("selected")
            MediaCustomActionKind.LIKE ->
                raw.contains("remove") ||
                    raw.contains("unlike") ||
                    raw.contains("unfavorite") ||
                    raw.contains("unlove") ||
                    raw.contains("undo") ||
                    raw.contains("filled") ||
                    raw.contains("selected") ||
                    raw.contains("liked")
            MediaCustomActionKind.DISLIKE ->
                raw.contains("remove") ||
                    raw.contains("undo") ||
                    raw.contains("filled") ||
                    raw.contains("selected") ||
                    raw.contains("disliked")
            MediaCustomActionKind.OTHER -> false
        }

        return MediaCustomActionItem(
            actionId = actionId,
            label = label.ifBlank { actionId },
            kind = kind,
            isActive = isActive,
        )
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
    val isShuffleEnabled: Boolean = false,
    val repeatMode: MediaRepeatMode = MediaRepeatMode.OFF,
    val customActions: List<MediaCustomActionItem> = emptyList(),
    val queueItems: List<MediaQueueTrack> = emptyList(),
) {
    val trackKey: String
        get() = "${artist.trim().lowercase()}|${title.trim().lowercase()}"

    val shuffleCustomAction: MediaCustomActionItem?
        get() = customActions.firstOrNull { it.kind == MediaCustomActionKind.SHUFFLE }

    val repeatCustomAction: MediaCustomActionItem?
        get() = customActions.firstOrNull { it.kind == MediaCustomActionKind.REPEAT }

    val likeAction: MediaCustomActionItem?
        get() = customActions.firstOrNull { it.kind == MediaCustomActionKind.LIKE }

    val dislikeAction: MediaCustomActionItem?
        get() = customActions.firstOrNull { it.kind == MediaCustomActionKind.DISLIKE }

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
