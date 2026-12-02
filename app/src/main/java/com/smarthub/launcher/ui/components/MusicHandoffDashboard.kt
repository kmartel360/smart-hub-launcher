package com.smarthub.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.GoogleAccountState
import com.smarthub.launcher.data.model.HubPlaylistItem
import com.smarthub.launcher.data.model.LastPlayedLocalTrack
import com.smarthub.launcher.data.model.MediaPlaybackState
import com.smarthub.launcher.data.model.SpotifyConnectState
import com.smarthub.launcher.data.model.SpotifyRemoteTrack
import com.smarthub.launcher.data.model.YouTubePlaylistTrack
import com.smarthub.launcher.ui.theme.HubVisualStyle

private val QuickPlayPresets = listOf(
    "Liked Songs",
    "Chill Lo-Fi",
    "Morning Jazz",
    "Discover Mix",
    "Top Hits",
    "Focus Instrumental",
)

private enum class MusicDeckRightTab(val label: String) {
    PLAYLISTS("Playlists"),
    RECENT("Recent"),
    QUICK_MIX("Quick Mix"),
}

/**
 * Glass Horizon Music Console displayed when no live playback session is active (or when
 * browsing sources/playlists):
 * - Left pane: Real Now Playing & Transport Deck (Prev / Play / Next working in-place via
 *   hardware media keys or Spotify Connect — never throws you out into YouTube Music!) + JBL volume.
 * - Right pane: Segmented Playlists (default!) | Recent | Quick Mix browser with 1-tap play.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicHandoffDashboard(
    defaultService: DefaultMusicService,
    media: MediaPlaybackState,
    spotifyConnect: SpotifyConnectState,
    googleAccount: GoogleAccountState,
    customPlaylists: List<HubPlaylistItem>,
    style: HubVisualStyle,
    onSelectDefaultService: (DefaultMusicService) -> Unit,
    onContinueSpotifyOnTablet: (SpotifyRemoteTrack?) -> Unit,
    onRefreshSpotify: () -> Unit,
    onConnectGoogleAccount: () -> Unit,
    onSyncGoogleAccount: () -> Unit,
    onRefreshSessions: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onPlayQuickQuery: (String) -> Unit,
    onPlayRecentTrack: (LastPlayedLocalTrack) -> Unit,
    onPlayPlaylist: (HubPlaylistItem) -> Unit,
    onPlayYouTubeTrack: (YouTubePlaylistTrack) -> Unit,
    onLoadYouTubePlaylistTracks: (String) -> Unit,
    onAddCustomPlaylist: (name: String, service: DefaultMusicService, uriOrUrl: String?) -> Unit,
    onRemoveCustomPlaylist: (String) -> Unit,
    onLaunchSpotify: () -> Unit,
    onLaunchYouTubeMusic: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOwnAppInfo: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onReturnToActiveSession: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val brandColor = Color(defaultService.brandColorArgb)
    var selectedRightTab by remember { mutableStateOf(MusicDeckRightTab.PLAYLISTS) }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top Service Switcher & Session Sync Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "MUSIC SOURCE",
                    style = MaterialTheme.typography.labelMedium,
                    color = style.textMuted,
                    letterSpacing = 1.4.sp,
                )
                DefaultMusicService.entries.forEach { service ->
                    val selected = service == defaultService
                    val dotColor = Color(service.brandColorArgb)
                    Surface(
                        onClick = { onSelectDefaultService(service) },
                        shape = style.controlShape,
                        color = if (selected) dotColor.copy(alpha = 0.2f) else style.chipBackground,
                        border = BorderStroke(
                            1.dp,
                            if (selected) dotColor.copy(alpha = 0.7f) else style.cardBorder,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(dotColor, shape = style.pillShape),
                            )
                            Text(
                                text = service.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) style.textPrimary else style.textSecondary,
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onReturnToActiveSession != null) {
                    Surface(
                        onClick = onReturnToActiveSession,
                        shape = style.controlShape,
                        color = style.accent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, style.cardBorderActive),
                    ) {
                        Text(
                            text = "Back to Now Playing",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }

                Surface(
                    onClick = onRefreshSessions,
                    shape = style.controlShape,
                    color = style.chipBackground,
                    border = BorderStroke(1.dp, style.cardBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (spotifyConnect.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 1.5.dp,
                                color = style.accent,
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, null, tint = style.textSecondary, modifier = Modifier.size(15.dp))
                        }
                        Text(
                            text = "Sync",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.textSecondary,
                        )
                    }
                }

                Surface(
                    onClick = {
                        if (defaultService == DefaultMusicService.SPOTIFY) onLaunchSpotify()
                        else onLaunchYouTubeMusic()
                    },
                    shape = style.controlShape,
                    color = style.chipBackground,
                    border = BorderStroke(1.dp, style.cardBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open ${defaultService.displayName}",
                            tint = style.textSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Open App",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.textSecondary,
                        )
                    }
                }
            }
        }

        // Main Split Stage: Left Now Playing Control Deck (50%) + Right Playlists / Recent / Quick Mix (50%)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // LEFT DECK (50%): Actual Now Playing Controls + Car Handoff + JBL Volume
            Surface(
                shape = style.cardShape,
                color = style.cardBackground,
                border = BorderStroke(1.dp, style.cardBorder),
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxHeight(),
            ) {
                NowPlayingIdleControlDeck(
                    defaultService = defaultService,
                    media = media,
                    spotify = spotifyConnect,
                    brandColor = brandColor,
                    style = style,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onContinueSpotifyOnTablet = { onContinueSpotifyOnTablet(null) },
                    onVolumeChange = onVolumeChange,
                    onOpenOwnAppInfo = onOpenOwnAppInfo,
                    onGrantNotificationAccess = onGrantNotificationAccess,
                )
            }

            // RIGHT DECK (50%): Playlists (Default) | Recent | Quick Mix
            Surface(
                shape = style.cardShape,
                color = style.cardBackground,
                border = BorderStroke(1.dp, style.cardBorder),
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                ) {
                    // Segmented Right Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MusicDeckTabChip(
                            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            label = MusicDeckRightTab.PLAYLISTS.label,
                            selected = selectedRightTab == MusicDeckRightTab.PLAYLISTS,
                            style = style,
                            onClick = { selectedRightTab = MusicDeckRightTab.PLAYLISTS },
                        )
                        MusicDeckTabChip(
                            icon = Icons.Rounded.History,
                            label = MusicDeckRightTab.RECENT.label,
                            selected = selectedRightTab == MusicDeckRightTab.RECENT,
                            style = style,
                            onClick = { selectedRightTab = MusicDeckRightTab.RECENT },
                        )
                        MusicDeckTabChip(
                            icon = Icons.Rounded.Tune,
                            label = MusicDeckRightTab.QUICK_MIX.label,
                            selected = selectedRightTab == MusicDeckRightTab.QUICK_MIX,
                            style = style,
                            onClick = { selectedRightTab = MusicDeckRightTab.QUICK_MIX },
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = style.cardBorder)
                    Spacer(modifier = Modifier.height(12.dp))

                    when (selectedRightTab) {
                        MusicDeckRightTab.PLAYLISTS -> {
                            PlaylistsBrowserPanel(
                                defaultService = defaultService,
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

                        MusicDeckRightTab.RECENT -> {
                            RecentTracksPanel(
                                defaultService = defaultService,
                                spotifyConnect = spotifyConnect,
                                localRecent = media.recentLocalTracks,
                                style = style,
                                onContinueSpotifyTrack = onContinueSpotifyOnTablet,
                                onPlayLocalTrack = onPlayRecentTrack,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            )
                        }

                        MusicDeckRightTab.QUICK_MIX -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "INSTANT MIXES · ${defaultService.displayName.uppercase()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textMuted,
                                        letterSpacing = 1.2.sp,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        QuickPlayPresets.forEach { preset ->
                                            Surface(
                                                onClick = { onPlayQuickQuery(preset) },
                                                shape = style.controlShape,
                                                color = style.chipBackground,
                                                border = BorderStroke(1.dp, style.cardBorder),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PlayArrow,
                                                        contentDescription = null,
                                                        tint = brandColor,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Text(
                                                        text = preset,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = style.textPrimary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "Tip: Say \"Play acoustic jazz\" to Gemini to start playing immediately.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.textMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingIdleControlDeck(
    defaultService: DefaultMusicService,
    media: MediaPlaybackState,
    spotify: SpotifyConnectState,
    brandColor: Color,
    style: HubVisualStyle,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onContinueSpotifyOnTablet: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenOwnAppInfo: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
) {
    val remote = if (defaultService == DefaultMusicService.SPOTIFY && spotify.isConnected) {
        spotify.currentOrRecentTrack
    } else {
        null
    }
    val lastLocal = media.lastLocalTrack

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(22.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Status Eyebrow
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = when {
                        remote != null -> Icons.Rounded.DirectionsCar
                        spotify.isConnected && defaultService == DefaultMusicService.SPOTIFY -> Icons.Rounded.CastConnected
                        else -> Icons.Rounded.MusicNote
                    },
                    contentDescription = null,
                    tint = brandColor,
                    modifier = Modifier.size(17.dp),
                )
                val eyebrow = when {
                    remote?.isCurrentlyPlaying == true && !remote.deviceName.isNullOrBlank() ->
                        "PLAYING ON ${remote.deviceName.uppercase()}"
                    remote != null ->
                        "READY TO CONTINUE · SPOTIFY"
                    lastLocal != null ->
                        "LAST PLAYED · ${lastLocal.sourceLabel.uppercase()}"
                    else ->
                        "NOW PLAYING · ${defaultService.displayName.uppercase()}"
                }
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelMedium,
                    color = brandColor,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Center Artwork + Track Title + Artist
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(style.controlShape)
                    .background(brandColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = remote?.artworkBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = remote.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = brandColor,
                        modifier = Modifier.size(48.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                val displayTitle = remote?.title
                    ?: lastLocal?.title
                    ?: "Ready on JBL Speakers"
                val displayArtist = remote?.artist
                    ?: lastLocal?.artist?.ifBlank { lastLocal.sourceLabel }
                    ?: "Tap Play to resume or choose a playlist"
                val displaySub = remote?.album?.takeIf { it.isNotBlank() }
                    ?: if (!media.hasNotificationAccess) "Unlock Notification Access below for live art & lyrics" else null

                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                    color = style.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = displayArtist,
                    style = MaterialTheme.typography.titleMedium,
                    color = style.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!displaySub.isNullOrBlank()) {
                    Text(
                        text = displaySub,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Bottom Controls: Real In-App Transport Deck + Optional Car Handoff / Access Strip + JBL Volume
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Real Prev / Play / Next Controls (stays inside Glass Horizon!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IdleTransportButton(
                        icon = Icons.Rounded.SkipPrevious,
                        description = "Previous",
                        highlighted = false,
                        size = 44.dp,
                        style = style,
                        onClick = onSkipPrevious,
                    )
                    IdleTransportButton(
                        icon = Icons.Rounded.PlayArrow,
                        description = "Play / Resume",
                        highlighted = true,
                        size = 54.dp,
                        style = style,
                        onClick = {
                            if (remote != null && defaultService == DefaultMusicService.SPOTIFY && spotify.isConnected) {
                                onContinueSpotifyOnTablet()
                            } else {
                                onTogglePlayPause()
                            }
                        },
                    )
                    IdleTransportButton(
                        icon = Icons.Rounded.SkipNext,
                        description = "Next",
                        highlighted = false,
                        size = 44.dp,
                        style = style,
                        onClick = onSkipNext,
                    )
                }

                // Secondary contextual pill: Car Transfer OR Notification Access Unlock
                if (remote != null && defaultService == DefaultMusicService.SPOTIFY && spotify.isConnected) {
                    Surface(
                        onClick = onContinueSpotifyOnTablet,
                        shape = style.controlShape,
                        color = brandColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, brandColor.copy(alpha = 0.65f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (spotify.isTransferring) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = brandColor,
                                )
                            } else {
                                Icon(Icons.Rounded.DirectionsCar, null, tint = brandColor, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = "Transfer Here",
                                style = MaterialTheme.typography.labelLarge,
                                color = style.textPrimary,
                            )
                        }
                    }
                } else if (!media.hasNotificationAccess) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = onOpenOwnAppInfo,
                            shape = style.controlShape,
                            color = style.accentWarm.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, style.accentWarm.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = "1. Unlock",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.accentWarm,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                        Surface(
                            onClick = onGrantNotificationAccess,
                            shape = style.controlShape,
                            color = style.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, style.cardBorderActive),
                        ) {
                            Text(
                                text = "2. Allow Access",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            VolumeBarRow(
                volumePercent = media.mediaVolumePercent,
                style = style,
                onVolumeChange = onVolumeChange,
            )
        }
    }
}

@Composable
private fun RecentTracksPanel(
    defaultService: DefaultMusicService,
    spotifyConnect: SpotifyConnectState,
    localRecent: List<LastPlayedLocalTrack>,
    style: HubVisualStyle,
    onContinueSpotifyTrack: (SpotifyRemoteTrack) -> Unit,
    onPlayLocalTrack: (LastPlayedLocalTrack) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasSpotifyRecent = defaultService == DefaultMusicService.SPOTIFY &&
        spotifyConnect.isConnected &&
        spotifyConnect.recentTracks.isNotEmpty()
    if (!hasSpotifyRecent && localRecent.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "Recently played songs on this tablet or in your car will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = style.textMuted,
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 6.dp),
    ) {
        if (hasSpotifyRecent) {
            item(key = "hdr_spotify_recent") {
                Text(
                    text = "CAR & PHONE · SPOTIFY",
                    style = MaterialTheme.typography.labelMedium,
                    color = style.textMuted,
                    letterSpacing = 1.1.sp,
                )
            }
            items(spotifyConnect.recentTracks.take(5), key = { "sp_rec_${it.trackUri}" }) { track ->
                Surface(
                    onClick = { onContinueSpotifyTrack(track) },
                    shape = style.controlShape,
                    color = style.chipBackground,
                    border = BorderStroke(1.dp, style.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play",
                            tint = Color(DefaultMusicService.SPOTIFY.brandColorArgb),
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = style.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (track.artist.isNotBlank()) {
                                Text(
                                    text = track.artist,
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

        if (localRecent.isNotEmpty()) {
            item(key = "hdr_local_recent") {
                if (hasSpotifyRecent) Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "RECENT ON THIS TABLET",
                    style = MaterialTheme.typography.labelMedium,
                    color = style.textMuted,
                    letterSpacing = 1.1.sp,
                )
            }
            items(localRecent.take(8), key = { "loc_${it.title}_${it.artist}_${it.playedAtMillis}" }) { track ->
                Surface(
                    onClick = { onPlayLocalTrack(track) },
                    shape = style.controlShape,
                    color = style.chipBackground,
                    border = BorderStroke(1.dp, style.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Replay",
                            tint = Color(track.sourceApp.brandColorArgb),
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = style.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = listOf(track.artist, track.sourceLabel)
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
    }
}

@Composable
private fun MusicDeckTabChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    style: HubVisualStyle,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = style.controlShape,
        color = if (selected) style.accent.copy(alpha = 0.2f) else style.chipBackground,
        border = BorderStroke(1.dp, if (selected) style.cardBorderActive else style.cardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) style.accent else style.textSecondary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) style.textPrimary else style.textSecondary,
            )
        }
    }
}

@Composable
private fun IdleTransportButton(
    icon: ImageVector,
    description: String,
    highlighted: Boolean,
    size: Dp,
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
                contentDescription = description,
                tint = if (highlighted) Color.Black else style.textPrimary,
                modifier = Modifier.size(size * 0.54f),
            )
        }
    }
}
