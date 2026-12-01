package com.smarthub.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.model.HubThemePreset
import com.smarthub.launcher.data.model.MediaFormatting
import com.smarthub.launcher.data.model.MediaPlaybackState
import com.smarthub.launcher.data.model.MediaSessionInfo
import com.smarthub.launcher.data.model.MediaSourceApp
import com.smarthub.launcher.ui.theme.HubVisualStyle

@Composable
fun HomeMediaPlayerCard(
    media: MediaPlaybackState,
    nowElapsedMillis: Long,
    style: HubVisualStyle,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSwitchSession: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenActiveApp: () -> Unit,
    onLaunchSpotify: () -> Unit,
    onLaunchYouTubeMusic: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    onOpenAppInfo: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val session = media.activeSession

    Surface(
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top Row: Source badge + Session switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val dotColor = session?.let { Color(it.sourceApp.brandColorArgb) } ?: style.accent
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(dotColor, shape = style.pillShape),
                    )
                    Text(
                        text = session?.sourceLabel?.uppercase() ?: "MEDIA · SPOTIFY / YT MUSIC",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.textMuted,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (media.sessions.size > 1) {
                    Surface(
                        onClick = onSwitchSession,
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, null, tint = style.accent, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${media.selectedIndex + 1}/${media.sessions.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.textPrimary,
                            )
                        }
                    }
                }
            }

            if (!media.hasNotificationAccess) {
                // Two-step Android 15 Restricted Settings + Notification Access setup
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Connect Now Playing",
                        style = MaterialTheme.typography.titleMedium,
                        color = style.textPrimary,
                    )
                    Text(
                        text = "Android 15 blocks Notification Access for sideloaded APKs until unlocked: tap 1. App Info -> menu (⋮ top-right) -> Allow restricted settings, then tap 2. Notification Access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.textSecondary,
                        maxLines = 3,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onOpenAppInfo != null) {
                            Surface(
                                onClick = onOpenAppInfo,
                                shape = style.controlShape,
                                color = style.accentWarm.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, style.accentWarm.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = "1. App Info (⋮ Unlock)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.accentWarm,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                        Surface(
                            onClick = onGrantNotificationAccess,
                            shape = style.controlShape,
                            color = style.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, style.cardBorderActive),
                        ) {
                            Text(
                                text = if (onOpenAppInfo != null) "2. Notification Access" else "Enable Now Playing",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.accent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                        QuickSourceChip("Spotify", Color(MediaSourceApp.SPOTIFY.brandColorArgb), style, onLaunchSpotify)
                        QuickSourceChip("YT Music", Color(MediaSourceApp.YOUTUBE_MUSIC.brandColorArgb), style, onLaunchYouTubeMusic)
                    }
                }
            } else if (session == null) {
                // Idle: Ready with one-tap Spotify & YouTube Music + JBL Volume
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Nothing playing",
                        style = MaterialTheme.typography.titleMedium,
                        color = style.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickSourceChip(
                            label = "Spotify",
                            brandColor = Color(MediaSourceApp.SPOTIFY.brandColorArgb),
                            style = style,
                            onClick = onLaunchSpotify,
                            modifier = Modifier.weight(1f),
                        )
                        QuickSourceChip(
                            label = "YouTube Music",
                            brandColor = Color(MediaSourceApp.YOUTUBE_MUSIC.brandColorArgb),
                            style = style,
                            onClick = onLaunchYouTubeMusic,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    VolumeBarRow(
                        volumePercent = media.mediaVolumePercent,
                        style = style,
                        onVolumeChange = onVolumeChange,
                    )
                }
            } else {
                // Active Session: Album art + Track + Transport + Scrub + JBL Volume
                val currentPos = session.interpolatedPositionMillis(nowElapsedMillis)
                val duration = session.durationMillis

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenActiveApp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AlbumArtBox(
                        session = session,
                        style = style,
                        size = 48.dp,
                        isNightDim = false,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = style.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (session.artist.isNotBlank()) {
                            Text(
                                text = session.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Compact Transport Buttons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TransportButton(
                            icon = Icons.Rounded.SkipPrevious,
                            description = "Previous",
                            style = style,
                            highlighted = false,
                            size = 34.dp,
                            onClick = onSkipPrevious,
                        )
                        TransportButton(
                            icon = if (session.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            description = if (session.isPlaying) "Pause" else "Play",
                            style = style,
                            highlighted = true,
                            size = 38.dp,
                            onClick = onTogglePlayPause,
                        )
                        TransportButton(
                            icon = Icons.Rounded.SkipNext,
                            description = "Next",
                            style = style,
                            highlighted = false,
                            size = 34.dp,
                            onClick = onSkipNext,
                        )
                    }
                }

                // Progress scrub bar (when duration is known) + JBL Volume bar
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (duration > 0L) {
                        val fraction = (currentPos.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = MediaFormatting.formatDuration(currentPos),
                                style = MaterialTheme.typography.labelMedium,
                                color = style.textMuted,
                            )
                            InteractiveLinearBar(
                                fraction = fraction,
                                enabled = session.canSeek,
                                activeColor = style.accent,
                                trackColor = style.cardBorder,
                                shape = style.pillShape,
                                onFractionChange = { f ->
                                    if (session.canSeek) {
                                        onSeekTo((f * duration).toLong())
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = MediaFormatting.formatDuration(duration),
                                style = MaterialTheme.typography.labelMedium,
                                color = style.textMuted,
                            )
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
    }
}

@Composable
fun AmbientMediaCard(
    session: MediaSessionInfo,
    nowElapsedMillis: Long,
    style: HubVisualStyle,
    ultraCompact: Boolean,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isNightDim = style.effectiveTheme == HubThemePreset.NIGHT_DIM
    val currentPos = session.interpolatedPositionMillis(nowElapsedMillis)
    val progress = if (session.durationMillis > 0L) {
        (currentPos.toFloat() / session.durationMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        null
    }

    Surface(
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 20.dp,
                vertical = if (ultraCompact) 12.dp else 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AlbumArtBox(
                    session = session,
                    style = style,
                    size = if (ultraCompact) 38.dp else 46.dp,
                    isNightDim = isNightDim,
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = style.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = listOf(session.artist, session.sourceLabel)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TransportButton(
                        icon = Icons.Rounded.SkipPrevious,
                        description = "Previous",
                        style = style,
                        highlighted = false,
                        size = 34.dp,
                        onClick = onSkipPrevious,
                    )
                    TransportButton(
                        icon = if (session.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        description = if (session.isPlaying) "Pause" else "Play",
                        style = style,
                        highlighted = true,
                        size = 38.dp,
                        onClick = onTogglePlayPause,
                    )
                    TransportButton(
                        icon = Icons.Rounded.SkipNext,
                        description = "Next",
                        style = style,
                        highlighted = false,
                        size = 34.dp,
                        onClick = onSkipNext,
                    )
                }
            }

            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (isNightDim) style.textPrimary else style.accent,
                    trackColor = style.cardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                )
            }
        }
    }
}

@Composable
private fun AlbumArtBox(
    session: MediaSessionInfo,
    style: HubVisualStyle,
    size: Dp,
    isNightDim: Boolean,
) {
    val bitmap = remember(session.sessionTokenHash, session.albumArt) {
        session.albumArt?.asImageBitmap()
    }
    if (bitmap != null && !isNightDim) {
        Image(
            bitmap = bitmap,
            contentDescription = session.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(style.controlShape),
        )
    } else {
        val badgeColor = if (isNightDim) {
            style.chipBackground
        } else {
            Color(session.sourceApp.brandColorArgb).copy(alpha = 0.24f)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(style.controlShape)
                .background(badgeColor),
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = if (isNightDim) style.textPrimary else Color(session.sourceApp.brandColorArgb),
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

@Composable
private fun TransportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    style: HubVisualStyle,
    highlighted: Boolean,
    size: Dp,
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

@Composable
internal fun VolumeBarRow(
    volumePercent: Int,
    style: HubVisualStyle,
    onVolumeChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = "Speaker volume",
            tint = style.textSecondary,
            modifier = Modifier.size(16.dp),
        )
        InteractiveLinearBar(
            fraction = volumePercent / 100f,
            enabled = true,
            activeColor = style.textSecondary,
            trackColor = style.cardBorder,
            shape = style.pillShape,
            onFractionChange = { onVolumeChange((it * 100f).toInt()) },
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "$volumePercent%",
            style = MaterialTheme.typography.labelMedium,
            color = style.textMuted,
        )
    }
}

@Composable
private fun QuickSourceChip(
    label: String,
    brandColor: Color,
    style: HubVisualStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = style.controlShape,
        color = style.chipBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(brandColor, shape = style.pillShape),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = style.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
