package com.smarthub.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.LrcParser
import com.smarthub.launcher.data.WeatherMapper
import com.smarthub.launcher.data.model.CalendarEventItem
import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.GoogleAccountState
import com.smarthub.launcher.data.model.HubPlaylistItem
import com.smarthub.launcher.data.model.HubThemePreset
import com.smarthub.launcher.data.model.LastPlayedLocalTrack
import com.smarthub.launcher.data.model.LyricsState
import com.smarthub.launcher.data.model.MediaFormatting
import com.smarthub.launcher.data.model.MediaPlaybackState
import com.smarthub.launcher.data.model.MediaRepeatMode
import com.smarthub.launcher.data.model.MediaSessionInfo
import com.smarthub.launcher.data.model.SpotifyConnectState
import com.smarthub.launcher.data.model.SystemStatus
import com.smarthub.launcher.data.model.WeatherSnapshot
import com.smarthub.launcher.data.model.YouTubePlaylistTrack
import com.smarthub.launcher.ui.ambient.weatherConditionIcon
import com.smarthub.launcher.ui.ambient.weatherConditionTint
import com.smarthub.launcher.ui.theme.HubVisualStyle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Full landscape split-screen stage shown when music is playing:
 * - Left side: Hero Music Widget (compact clock, big album art, track info, scrub bar,
 *   transport controls, JBL volume bar, and a toggleable Lyrics button).
 * - Right side: Defaults to "Up Next" (live queue + agenda/weather context) and switches
 *   to live time-synced auto-scrolling Lyrics when the Lyrics button is tapped.
 */
@Composable
fun MusicSplitStage(
    status: SystemStatus,
    use24HourOverride: Boolean?,
    media: MediaPlaybackState,
    session: MediaSessionInfo,
    nowElapsedMillis: Long,
    lyricsState: LyricsState,
    showLyrics: Boolean,
    weather: WeatherSnapshot?,
    useFahrenheit: Boolean,
    calendarEvents: List<CalendarEventItem>,
    style: HubVisualStyle,
    onToggleShowLyrics: () -> Unit,
    onSelectUpNext: () -> Unit,
    onSelectLyrics: () -> Unit,
    onRetryLyrics: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onTriggerCustomAction: (String) -> Unit = {},
    onSkipToQueueItem: (Long) -> Unit,
    onSwitchSession: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenActiveApp: () -> Unit,
    onPlayRecentTrack: (LastPlayedLocalTrack) -> Unit = {},
    defaultMusicService: DefaultMusicService = DefaultMusicService.SPOTIFY,
    spotifyConnect: SpotifyConnectState = SpotifyConnectState(),
    googleAccount: GoogleAccountState = GoogleAccountState(),
    customPlaylists: List<HubPlaylistItem> = emptyList(),
    onPlayPlaylist: (HubPlaylistItem) -> Unit = {},
    onPlayYouTubeTrack: (YouTubePlaylistTrack) -> Unit = {},
    onLoadYouTubePlaylistTracks: (String) -> Unit = {},
    onAddCustomPlaylist: (name: String, service: DefaultMusicService, uriOrUrl: String?) -> Unit = { _, _, _ -> },
    onRemoveCustomPlaylist: (String) -> Unit = {},
    onConnectGoogleAccount: () -> Unit = {},
    onSyncGoogleAccount: () -> Unit = {},
    onRefreshSpotify: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenMusicSources: (() -> Unit)? = null,
    onReturnToClockView: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isNightDim = style.effectiveTheme == HubThemePreset.NIGHT_DIM
    val (clockText, amPmText) = status.displayTime(use24HourOverride)
    val currentPosMillis = session.interpolatedPositionMillis(nowElapsedMillis)
    var showPlaylistsTab by remember { mutableStateOf(false) }

    LaunchedEffect(showLyrics) {
        if (showLyrics) showPlaylistsTab = false
    }

    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // LEFT COLUMN (47%): Hero Music Widget
        Surface(
            shape = style.cardShape,
            color = style.cardBackground,
            border = BorderStroke(1.dp, style.cardBorder),
            modifier = Modifier
                .weight(0.47f)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Row: Compact Clock + Source Badge / Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = clockText.ifEmpty { "--:--" },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Light,
                                fontFeatureSettings = "tnum",
                            ),
                            color = style.textPrimary,
                        )
                        if (amPmText.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = amPmText,
                                style = MaterialTheme.typography.labelMedium,
                                color = style.textSecondary,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val brandColor = if (isNightDim) style.textPrimary else Color(session.sourceApp.brandColorArgb)
                        Surface(
                            onClick = onOpenActiveApp,
                            shape = style.pillShape,
                            color = brandColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, brandColor.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(brandColor, shape = style.pillShape),
                                )
                                Text(
                                    text = session.sourceLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.textPrimary,
                                )
                            }
                        }

                        if (media.sessions.size > 1) {
                            Surface(
                                onClick = onSwitchSession,
                                shape = style.controlShape,
                                color = style.chipBackground,
                                border = BorderStroke(1.dp, style.cardBorder),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Switch media app",
                                    tint = style.accent,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(16.dp),
                                )
                            }
                        }
                    }
                }

                // Middle Row: Large Album Art + Track Details
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenActiveApp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    val artBitmap = remember(session.sessionTokenHash, session.albumArt) {
                        session.albumArt?.asImageBitmap()
                    }
                    if (artBitmap != null && !isNightDim) {
                        Image(
                            bitmap = artBitmap,
                            contentDescription = session.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(132.dp)
                                .clip(style.controlShape),
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(132.dp)
                                .clip(style.controlShape)
                                .background(style.chipBackground),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = if (isNightDim) style.textPrimary else Color(session.sourceApp.brandColorArgb),
                                modifier = Modifier.size(56.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 23.sp, lineHeight = 28.sp),
                            color = style.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (session.artist.isNotBlank()) {
                            Text(
                                text = session.artist,
                                style = MaterialTheme.typography.titleMedium,
                                color = style.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (session.album.isNotBlank()) {
                            Text(
                                text = session.album,
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Progress / Seek Bar + Transport Controls + Lyrics Button + JBL Volume
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (session.durationMillis > 0L) {
                        val fraction = (currentPosMillis.toFloat() / session.durationMillis.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            InteractiveLinearBar(
                                fraction = fraction,
                                enabled = session.canSeek,
                                activeColor = style.accent,
                                trackColor = style.cardBorder,
                                shape = style.pillShape,
                                onFractionChange = { f ->
                                    if (session.canSeek) onSeekTo((f * session.durationMillis).toLong())
                                },
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = MediaFormatting.formatDuration(currentPosMillis),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.textMuted,
                                )
                                Text(
                                    text = MediaFormatting.formatDuration(session.durationMillis),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.textMuted,
                                )
                            }
                        }
                    }

                    // Transport Controls (Shuffle · Prev · Play/Pause · Next · Repeat) + Like/Dislike + Lyrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StageModeToggleButton(
                                icon = Icons.Rounded.Shuffle,
                                contentDescription = if (session.isShuffleEnabled) "Shuffle On" else "Shuffle Off",
                                active = session.isShuffleEnabled,
                                activeTint = style.accent,
                                size = 36.dp,
                                style = style,
                                onClick = onToggleShuffle,
                            )
                            StageTransportButton(
                                icon = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous",
                                highlighted = false,
                                size = 42.dp,
                                style = style,
                                onClick = onSkipPrevious,
                            )
                            StageTransportButton(
                                icon = if (session.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (session.isPlaying) "Pause" else "Play",
                                highlighted = true,
                                size = 52.dp,
                                style = style,
                                onClick = onTogglePlayPause,
                            )
                            StageTransportButton(
                                icon = Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                highlighted = false,
                                size = 42.dp,
                                style = style,
                                onClick = onSkipNext,
                            )
                            StageModeToggleButton(
                                icon = if (session.repeatMode == MediaRepeatMode.ONE) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    Icons.Rounded.Repeat
                                },
                                contentDescription = when (session.repeatMode) {
                                    MediaRepeatMode.OFF -> "Repeat Off"
                                    MediaRepeatMode.ALL -> "Repeat All"
                                    MediaRepeatMode.ONE -> "Repeat One"
                                },
                                active = session.repeatMode != MediaRepeatMode.OFF,
                                activeTint = style.accent,
                                size = 36.dp,
                                style = style,
                                onClick = onCycleRepeat,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            session.likeAction?.let { like ->
                                StageModeToggleButton(
                                    icon = Icons.Rounded.ThumbUp,
                                    contentDescription = like.label,
                                    active = like.isActive,
                                    activeTint = style.accent,
                                    size = 38.dp,
                                    style = style,
                                    onClick = { onTriggerCustomAction(like.actionId) },
                                )
                            }
                            session.dislikeAction?.let { dislike ->
                                StageModeToggleButton(
                                    icon = Icons.Rounded.ThumbDown,
                                    contentDescription = dislike.label,
                                    active = dislike.isActive,
                                    activeTint = style.accentWarm,
                                    size = 38.dp,
                                    style = style,
                                    onClick = { onTriggerCustomAction(dislike.actionId) },
                                )
                            }

                            // Dedicated Lyrics Toggle Button
                            Surface(
                                onClick = onToggleShowLyrics,
                                shape = style.controlShape,
                                color = if (showLyrics) style.accent else style.chipBackground,
                                border = BorderStroke(1.dp, if (showLyrics) style.accent else style.cardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lyrics,
                                        contentDescription = "Toggle Lyrics",
                                        tint = if (showLyrics) Color.Black else style.textPrimary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = "Lyrics",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (showLyrics) Color.Black else style.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // Compact JBL Speaker Volume Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Speaker volume",
                            tint = style.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        InteractiveLinearBar(
                            fraction = media.mediaVolumePercent / 100f,
                            enabled = true,
                            activeColor = style.textSecondary,
                            trackColor = style.cardBorder,
                            shape = style.pillShape,
                            onFractionChange = { f -> onVolumeChange((f * 100f).toInt()) },
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${media.mediaVolumePercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.textMuted,
                        )
                    }
                }
            }
        }

        // RIGHT COLUMN (53%): Up Next (Default) <-> Live Synced Lyrics
        Surface(
            shape = style.cardShape,
            color = style.cardBackground,
            border = BorderStroke(1.dp, style.cardBorder),
            modifier = Modifier
                .weight(0.53f)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
            ) {
                // Header Tabs: Up Next (Default) | Lyrics | optional Clock View
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RightTabChip(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            label = "Up Next",
                            selected = !showLyrics && !showPlaylistsTab,
                            style = style,
                            onClick = {
                                showPlaylistsTab = false
                                onSelectUpNext()
                            },
                        )
                        RightTabChip(
                            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            label = "Playlists",
                            selected = !showLyrics && showPlaylistsTab,
                            style = style,
                            onClick = {
                                if (showLyrics) onSelectUpNext()
                                showPlaylistsTab = true
                            },
                        )
                        RightTabChip(
                            icon = Icons.Rounded.Lyrics,
                            label = "Lyrics",
                            selected = showLyrics,
                            style = style,
                            onClick = {
                                showPlaylistsTab = false
                                onSelectLyrics()
                            },
                        )
                    }

                    if (onReturnToClockView != null) {
                        Surface(
                            onClick = onReturnToClockView,
                            shape = style.controlShape,
                            color = style.chipBackground,
                            border = BorderStroke(1.dp, style.cardBorder),
                        ) {
                            Text(
                                text = "Dashboard",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.textSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = style.cardBorder)
                Spacer(modifier = Modifier.height(14.dp))

                when {
                    showLyrics -> {
                        LyricsPanelContent(
                            lyricsState = lyricsState,
                            currentPositionMillis = currentPosMillis,
                            canSeek = session.canSeek,
                            style = style,
                            onSeekTo = onSeekTo,
                            onRetry = onRetryLyrics,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }

                    showPlaylistsTab -> {
                        PlaylistsBrowserPanel(
                            defaultService = defaultMusicService,
                            spotifyConnect = spotifyConnect,
                            googleAccount = googleAccount,
                            customPlaylists = customPlaylists,
                            style = style,
                            onPlayPlaylist = onPlayPlaylist,
                            onPlayYouTubeTrack = onPlayYouTubeTrack,
                            onLoadYouTubePlaylistTracks = onLoadYouTubePlaylistTracks,
                            onAddCustomPlaylist = onAddCustomPlaylist,
                            onRemoveCustomPlaylist = onRemoveCustomPlaylist,
                            onConnectGoogleAccount = onConnectGoogleAccount,
                            onSyncGoogleAccount = onSyncGoogleAccount,
                            onRefreshSpotify = onRefreshSpotify,
                            onOpenSettings = onOpenSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }

                    else -> {
                        UpNextPanelContent(
                            session = session,
                            recentTracks = media.recentLocalTracks,
                            weather = weather,
                            useFahrenheit = useFahrenheit,
                            calendarEvents = calendarEvents,
                            style = style,
                            onSkipToQueueItem = onSkipToQueueItem,
                            onPlayRecentTrack = onPlayRecentTrack,
                            onOpenActiveApp = onOpenActiveApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpNextPanelContent(
    session: MediaSessionInfo,
    recentTracks: List<LastPlayedLocalTrack>,
    weather: WeatherSnapshot?,
    useFahrenheit: Boolean,
    calendarEvents: List<CalendarEventItem>,
    style: HubVisualStyle,
    onSkipToQueueItem: (Long) -> Unit,
    onPlayRecentTrack: (LastPlayedLocalTrack) -> Unit,
    onOpenActiveApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()) }
    val currentKey = "${session.title.trim().lowercase()}|${session.artist.trim().lowercase()}"
    val previouslyPlayed = remember(recentTracks, currentKey) {
        recentTracks.filterNot {
            "${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}" == currentKey
        }.take(6)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            if (session.queueItems.isNotEmpty()) {
                item(key = "hdr_up_next") {
                    Text(
                        text = "UP NEXT",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.textMuted,
                        letterSpacing = 1.sp,
                    )
                }
                itemsIndexed(session.queueItems, key = { idx, item -> "q_${item.queueId}_$idx" }) { index, track ->
                    Surface(
                        onClick = { onSkipToQueueItem(track.queueId) },
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = String.format(Locale.getDefault(), "%02d", index + 1),
                                style = MaterialTheme.typography.labelMedium,
                                color = style.accent,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = style.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (track.subtitle.isNotBlank()) {
                                    Text(
                                        text = track.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = style.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "queue_open_shortcut") {
                    Surface(
                        onClick = onOpenActiveApp,
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${session.sourceLabel} Queue",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = style.textPrimary,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${session.sourceLabel} keeps its upcoming queue inside the app. Tap to open.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.textSecondary,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open ${session.sourceLabel}",
                                tint = style.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // PREVIOUSLY PLAYED section (always visible inside Up Next whenever history exists)
            if (previouslyPlayed.isNotEmpty()) {
                item(key = "hdr_prev_played") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = style.textMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "PREVIOUSLY PLAYED",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.textMuted,
                            letterSpacing = 1.sp,
                        )
                    }
                }
                items(
                    items = previouslyPlayed,
                    key = { t -> "prev_${t.title}_${t.artist}_${t.playedAtMillis}" },
                ) { prev ->
                    Surface(
                        onClick = { onPlayRecentTrack(prev) },
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Replay ${prev.title}",
                                tint = Color(prev.sourceApp.brandColorArgb),
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prev.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = style.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sub = listOf(prev.artist, prev.sourceLabel)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = style.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Upcoming Google Calendar Agenda when queue is empty
            if (session.queueItems.isEmpty() && calendarEvents.isNotEmpty()) {
                item(key = "hdr_schedule") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "UP NEXT ON YOUR SCHEDULE",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.textMuted,
                        letterSpacing = 1.sp,
                    )
                }
                items(calendarEvents.take(3), key = { ev -> "cal_${ev.id}_${ev.startMillis}" }) { event ->
                    val timeStr = if (event.isAllDay) {
                        "All day"
                    } else {
                        Instant.ofEpochMilli(event.startMillis)
                            .atZone(ZoneId.systemDefault())
                            .format(timeFormatter)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(style.chipBackground, style.controlShape)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        if (event.colorArgb != 0) Color(event.colorArgb) else style.accent,
                                        shape = style.pillShape,
                                    ),
                            )
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = style.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.labelMedium,
                            color = style.textSecondary,
                        )
                    }
                }
            }
        }

        // Compact Weather Footer Strip inside Up Next when available
        if (weather != null) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = style.cardBorder)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = weatherConditionIcon(weather.condition),
                        contentDescription = null,
                        tint = if (style.effectiveTheme == HubThemePreset.NIGHT_DIM) {
                            style.textPrimary
                        } else {
                            weatherConditionTint(weather.condition)
                        },
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "${WeatherMapper.formatTemperature(weather.tempF, useFahrenheit)} · ${weather.description}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.textPrimary,
                    )
                }
                Text(
                    text = weather.locationName,
                    style = MaterialTheme.typography.labelMedium,
                    color = style.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun LyricsPanelContent(
    lyricsState: LyricsState,
    currentPositionMillis: Long,
    canSeek: Boolean,
    style: HubVisualStyle,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (lyricsState) {
        is LyricsState.Idle, is LyricsState.Loading -> {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        color = style.accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = "Loading lyrics...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = style.textSecondary,
                    )
                }
            }
        }

        is LyricsState.NotFound -> {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = lyricsState.message,
                        style = MaterialTheme.typography.titleMedium,
                        color = style.textSecondary,
                    )
                    Surface(
                        onClick = onRetry,
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = style.accent, modifier = Modifier.size(16.dp))
                            Text("Retry", style = MaterialTheme.typography.labelLarge, color = style.textPrimary)
                        }
                    }
                }
            }
        }

        is LyricsState.Synced -> {
            val listState = rememberLazyListState()
            val activeIndex = LrcParser.activeLineIndex(lyricsState.lines, currentPositionMillis)

            LaunchedEffect(activeIndex) {
                if (activeIndex >= 0) {
                    val target = (activeIndex - 2).coerceAtLeast(0)
                    listState.animateScrollToItem(target)
                }
            }

            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = modifier,
            ) {
                itemsIndexed(lyricsState.lines) { index, line ->
                    val isCurrent = index == activeIndex
                    val isPast = activeIndex >= 0 && index < activeIndex
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (isCurrent) 23.sp else 18.sp,
                            lineHeight = if (isCurrent) 30.sp else 25.sp,
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = when {
                            isCurrent -> style.textPrimary
                            isPast -> style.textMuted.copy(alpha = 0.65f)
                            else -> style.textSecondary.copy(alpha = 0.72f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = canSeek) { onSeekTo(line.timeMillis) }
                            .padding(vertical = 2.dp),
                    )
                }
            }
        }

        is LyricsState.Plain -> {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = modifier,
            ) {
                itemsIndexed(lyricsState.lines) { _, line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            lineHeight = 26.sp,
                        ),
                        color = style.textPrimary.copy(alpha = 0.88f),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun RightTabChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    style: HubVisualStyle,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = style.controlShape,
        color = if (selected) style.accent else style.chipBackground,
        border = BorderStroke(1.dp, if (selected) style.accent else style.cardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.Black else style.textSecondary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.Black else style.textPrimary,
            )
        }
    }
}

@Composable
private fun StageModeToggleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    activeTint: Color,
    size: androidx.compose.ui.unit.Dp,
    style: HubVisualStyle,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = style.pillShape,
        color = if (active) activeTint.copy(alpha = 0.22f) else style.chipBackground,
        border = BorderStroke(1.dp, if (active) activeTint.copy(alpha = 0.7f) else style.cardBorder),
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) activeTint else style.textSecondary,
                modifier = Modifier.size(size * 0.52f),
            )
        }
    }
}

@Composable
private fun StageTransportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    highlighted: Boolean,
    size: androidx.compose.ui.unit.Dp,
    style: HubVisualStyle,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = style.pillShape,
        color = if (highlighted) style.accent else style.chipBackground,
        border = BorderStroke(1.dp, if (highlighted) style.accent else style.cardBorder),
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) Color.Black else style.textPrimary,
                modifier = Modifier.size(size * 0.52f),
            )
        }
    }
}

@Composable
internal fun InteractiveLinearBar(
    fraction: Float,
    enabled: Boolean,
    activeColor: Color,
    trackColor: Color,
    shape: androidx.compose.ui.graphics.Shape,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onFractionChange((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        onFractionChange((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(shape)
                .background(trackColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .background(activeColor),
            )
        }
    }
}
