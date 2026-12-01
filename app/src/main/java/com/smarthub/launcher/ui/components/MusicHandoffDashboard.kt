package com.smarthub.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.MediaPlaybackState
import com.smarthub.launcher.data.model.SpotifyConnectState
import com.smarthub.launcher.data.model.SpotifyRemoteTrack
import com.smarthub.launcher.ui.theme.HubVisualStyle

private val QuickPlayPresets = listOf(
    "Liked Songs",
    "Chill Lo-Fi",
    "Morning Jazz",
    "Discover Mix",
    "Top Hits",
    "Focus Instrumental",
)

/**
 * Full landscape Music Dashboard displayed when no local playback session is currently active.
 * Tailors itself to the user's chosen [DefaultMusicService] (Spotify or YouTube Music):
 * - Spotify: Shows live / recently played car-or-phone track via Spotify Connect PKCE with 1-tap
 *   "Continue on Tablet" transfer + recent history queue.
 * - YouTube Music: Shows last played tablet track, 1-tap "Resume YouTube Music", and quick mixes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicHandoffDashboard(
    defaultService: DefaultMusicService,
    media: MediaPlaybackState,
    spotifyConnect: SpotifyConnectState,
    style: HubVisualStyle,
    onSelectDefaultService: (DefaultMusicService) -> Unit,
    onContinueSpotifyOnTablet: (SpotifyRemoteTrack?) -> Unit,
    onRefreshSpotify: () -> Unit,
    onResumeDefaultMusic: () -> Unit,
    onPlayQuickQuery: (String) -> Unit,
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

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top Default Service Switcher Strip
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
                    text = "DEFAULT MUSIC",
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
                        color = if (selected) dotColor.copy(alpha = 0.18f) else style.chipBackground,
                        border = BorderStroke(
                            1.dp,
                            if (selected) dotColor.copy(alpha = 0.65f) else style.cardBorder,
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
                        color = style.accent.copy(alpha = 0.16f),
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
                if (defaultService == DefaultMusicService.SPOTIFY && spotifyConnect.isConnected) {
                    Surface(
                        onClick = onRefreshSpotify,
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (spotifyConnect.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 1.5.dp,
                                    color = brandColor,
                                )
                            } else {
                                Icon(Icons.Rounded.Refresh, null, tint = style.textSecondary, modifier = Modifier.size(15.dp))
                            }
                            Text(
                                text = spotifyConnect.userDisplayName.ifBlank { "Sync Car" },
                                style = MaterialTheme.typography.labelMedium,
                                color = style.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Main Split Stage: Left Hero Handoff Card + Right Recent / Quick Play & Volume
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // LEFT HERO (54%): Continue from Car / Default Service Hero
            Surface(
                shape = style.cardShape,
                color = style.cardBackground,
                border = BorderStroke(1.dp, style.cardBorder),
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
            ) {
                when (defaultService) {
                    DefaultMusicService.SPOTIFY -> SpotifyHeroPanel(
                        media = media,
                        spotify = spotifyConnect,
                        brandColor = brandColor,
                        style = style,
                        onContinueOnTablet = { onContinueSpotifyOnTablet(null) },
                        onResumeSpotify = onResumeDefaultMusic,
                        onOpenSpotify = onLaunchSpotify,
                        onOpenSettings = onOpenSettings,
                    )

                    DefaultMusicService.YOUTUBE_MUSIC -> YouTubeMusicHeroPanel(
                        media = media,
                        brandColor = brandColor,
                        style = style,
                        onResumeYouTubeMusic = onResumeDefaultMusic,
                        onOpenYouTubeMusic = onLaunchYouTubeMusic,
                    )
                }
            }

            // RIGHT PANEL (46%): Recent Car Tracks OR Quick Play + Notification Access + JBL Volume
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Top Right Card: Spotify Recently Played OR Default Quick Play
                Surface(
                    shape = style.cardShape,
                    color = style.cardBackground,
                    border = BorderStroke(1.dp, style.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    if (defaultService == DefaultMusicService.SPOTIFY &&
                        spotifyConnect.isConnected &&
                        spotifyConnect.recentTracks.isNotEmpty()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.History, null, tint = brandColor, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "RECENTLY PLAYED · CAR & PHONE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.textMuted,
                                    letterSpacing = 1.2.sp,
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(spotifyConnect.recentTracks.take(5), key = { it.trackUri }) { track ->
                                    Surface(
                                        onClick = { onContinueSpotifyOnTablet(track) },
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
                                                tint = brandColor,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = track.title,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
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
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "QUICK PLAY · ${defaultService.displayName.uppercase()}",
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
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = brandColor,
                                                    modifier = Modifier.size(15.dp),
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
                                text = "Tip: Ask Gemini \"Play chill acoustic\" — it automatically uses ${defaultService.displayName}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.textMuted,
                            )
                        }
                    }
                }

                // Bottom Right: Notification Access Helper (if not granted) + JBL Volume
                Surface(
                    shape = style.cardShape,
                    color = style.cardBackground,
                    border = BorderStroke(1.dp, style.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (!media.hasNotificationAccess) {
                            Text(
                                text = "ENABLE LIVE CONTROLS & LYRICS",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.accentWarm,
                                letterSpacing = 1.sp,
                            )
                            Text(
                                text = "Android 15: tap 1. App Info -> ⋮ (top-right) -> Allow restricted settings, then tap 2. Allow Smart Hub.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.textSecondary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    onClick = onOpenOwnAppInfo,
                                    shape = style.controlShape,
                                    color = style.accentWarm.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, style.accentWarm.copy(alpha = 0.45f)),
                                ) {
                                    Text(
                                        text = "1. App Info (⋮ Unlock)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.accentWarm,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    )
                                }
                                Surface(
                                    onClick = onGrantNotificationAccess,
                                    shape = style.controlShape,
                                    color = style.accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, style.cardBorderActive),
                                ) {
                                    Text(
                                        text = "2. Allow Smart Hub",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.accent,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    )
                                }
                            }
                            HorizontalDivider(color = style.cardBorder)
                        }

                        VolumeBarRow(
                            volumePercent = media.mediaVolumePercent,
                            style = style,
                            onVolumeChange = onVolumeChange,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyHeroPanel(
    media: MediaPlaybackState,
    spotify: SpotifyConnectState,
    brandColor: Color,
    style: HubVisualStyle,
    onContinueOnTablet: () -> Unit,
    onResumeSpotify: () -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val remote = spotify.currentOrRecentTrack

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Header Badge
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
                    imageVector = if (remote != null) Icons.Rounded.DirectionsCar else Icons.Rounded.CastConnected,
                    contentDescription = null,
                    tint = brandColor,
                    modifier = Modifier.size(18.dp),
                )
                val badgeText = when {
                    remote?.isCurrentlyPlaying == true && !remote.deviceName.isNullOrBlank() ->
                        "PLAYING ON ${remote.deviceName.uppercase()}"
                    remote?.isRemoteSessionActive == true && !remote.deviceName.isNullOrBlank() ->
                        "PAUSED ON ${remote.deviceName.uppercase()}"
                    remote != null ->
                        "CONTINUE FROM CAR / PHONE"
                    spotify.isConnected ->
                        "SPOTIFY CONNECT READY"
                    else ->
                        "SPOTIFY · DEFAULT MUSIC"
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = brandColor,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Center Track / Prompt Content
        if (spotify.isConnected && remote != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(style.controlShape)
                        .background(brandColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = remote.artworkBitmap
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
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = remote.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                        color = style.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (remote.artist.isNotBlank()) {
                        Text(
                            text = remote.artist,
                            style = MaterialTheme.typography.titleMedium,
                            color = style.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (remote.album.isNotBlank()) {
                        Text(
                            text = remote.album,
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (spotify.isConnected) {
                        "Ready to Play on JBL Speakers"
                    } else {
                        "Continue Your Car Music Here"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                    color = style.textPrimary,
                )
                Text(
                    text = if (spotify.isConnected) {
                        spotify.errorMessage
                            ?: spotify.statusMessage
                            ?: "Start playing on your phone or car and tap Sync to hand off here."
                    } else {
                        "Connect your Spotify account (free PKCE sign-in in Settings) so Smart Hub automatically shows what was playing in your car and transfers it to this tablet with 1 tap."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.textSecondary,
                )
                media.lastLocalTrack?.takeIf { it.sourceApp.packageName == DefaultMusicService.SPOTIFY.packageName }?.let { last ->
                    Text(
                        text = "Last played on tablet: ${last.title}${if (last.artist.isNotBlank()) " — ${last.artist}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Action Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (spotify.isConnected) {
                Surface(
                    onClick = onContinueOnTablet,
                    shape = style.controlShape,
                    color = brandColor.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, brandColor.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (spotify.isTransferring) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = brandColor,
                            )
                        } else {
                            Icon(Icons.Rounded.PlayArrow, null, tint = brandColor, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = if (remote?.isCurrentlyPlaying == true) {
                                "Transfer to Tablet"
                            } else {
                                "Continue on Tablet"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = style.textPrimary,
                        )
                    }
                }
            } else {
                Surface(
                    onClick = onOpenSettings,
                    shape = style.controlShape,
                    color = brandColor.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, brandColor.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Settings, null, tint = brandColor, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Connect Spotify (Car Handoff)",
                            style = MaterialTheme.typography.labelLarge,
                            color = style.textPrimary,
                        )
                    }
                }
                Surface(
                    onClick = onResumeSpotify,
                    shape = style.controlShape,
                    color = style.chipBackground,
                    border = BorderStroke(1.dp, style.cardBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = style.textPrimary, modifier = Modifier.size(18.dp))
                        Text("Resume", style = MaterialTheme.typography.labelLarge, color = style.textPrimary)
                    }
                }
            }

            Surface(
                onClick = onOpenSpotify,
                shape = style.controlShape,
                color = style.chipBackground,
                border = BorderStroke(1.dp, style.cardBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = style.textSecondary, modifier = Modifier.size(16.dp))
                    Text("Open Spotify", style = MaterialTheme.typography.labelLarge, color = style.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun YouTubeMusicHeroPanel(
    media: MediaPlaybackState,
    brandColor: Color,
    style: HubVisualStyle,
    onResumeYouTubeMusic: () -> Unit,
    onOpenYouTubeMusic: () -> Unit,
) {
    val lastLocal = media.lastLocalTrack?.takeIf {
        it.sourceApp.packageName == DefaultMusicService.YOUTUBE_MUSIC.packageName
    } ?: media.lastLocalTrack

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(brandColor, shape = style.pillShape),
            )
            Text(
                text = "YOUTUBE MUSIC · DEFAULT MUSIC",
                style = MaterialTheme.typography.labelMedium,
                color = brandColor,
                letterSpacing = 1.2.sp,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (lastLocal != null) {
                Text(
                    text = "LAST PLAYED ON TABLET",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.textMuted,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = lastLocal.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                    color = style.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (lastLocal.artist.isNotBlank()) {
                    Text(
                        text = lastLocal.artist,
                        style = MaterialTheme.typography.titleMedium,
                        color = style.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Text(
                    text = "Ready for YouTube Music",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                    color = style.textPrimary,
                )
            }

            Text(
                text = "Google doesn't expose a YouTube Music car-to-tablet handoff API. Tap Resume to pick up on this tablet, pick a Quick Play mix on the right, or stream from your phone via Lenovo Bluetooth Speaker Mode.",
                style = MaterialTheme.typography.bodySmall,
                color = style.textMuted,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onResumeYouTubeMusic,
                shape = style.controlShape,
                color = brandColor.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, brandColor.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = brandColor, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Resume YouTube Music",
                        style = MaterialTheme.typography.labelLarge,
                        color = style.textPrimary,
                    )
                }
            }

            Surface(
                onClick = onOpenYouTubeMusic,
                shape = style.controlShape,
                color = style.chipBackground,
                border = BorderStroke(1.dp, style.cardBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = style.textSecondary, modifier = Modifier.size(16.dp))
                    Text("Open App", style = MaterialTheme.typography.labelLarge, color = style.textSecondary)
                }
            }
        }
    }
}
