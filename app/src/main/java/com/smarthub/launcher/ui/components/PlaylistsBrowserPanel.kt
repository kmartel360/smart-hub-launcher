package com.smarthub.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.GoogleAccountState
import com.smarthub.launcher.data.model.HubPlaylistItem
import com.smarthub.launcher.data.model.SpotifyConnectState
import com.smarthub.launcher.data.model.YouTubePlaylistTrack
import com.smarthub.launcher.ui.theme.HubVisualStyle

/**
 * Displays the user's created/saved playlists across:
 * - YouTube Music (auto-synced via Google Account / YouTube Data API v3, with expandable track browsing!)
 * - Spotify (auto-synced via Spotify Connect PKCE)
 * - Custom manually pinned playlists (`+ Add Playlist`)
 */
@Composable
fun PlaylistsBrowserPanel(
    defaultService: DefaultMusicService,
    spotifyConnect: SpotifyConnectState,
    googleAccount: GoogleAccountState,
    customPlaylists: List<HubPlaylistItem>,
    style: HubVisualStyle,
    onPlayPlaylist: (HubPlaylistItem) -> Unit,
    onPlayYouTubeTrack: (YouTubePlaylistTrack) -> Unit,
    onLoadYouTubePlaylistTracks: (String) -> Unit,
    onAddCustomPlaylist: (name: String, service: DefaultMusicService, uriOrUrl: String?) -> Unit,
    onRemoveCustomPlaylist: (String) -> Unit,
    onConnectGoogleAccount: () -> Unit,
    onSyncGoogleAccount: () -> Unit,
    onRefreshSpotify: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var expandedYouTubePlaylistId by remember { mutableStateOf<String?>(null) }

    val combinedPlaylists = remember(defaultService, customPlaylists, googleAccount.youtubePlaylists, spotifyConnect.playlists) {
        val primaryCustom = customPlaylists.filter { it.service == defaultService }
        val otherCustom = customPlaylists.filterNot { it.service == defaultService }
        when (defaultService) {
            DefaultMusicService.YOUTUBE_MUSIC ->
                googleAccount.youtubePlaylists + primaryCustom + spotifyConnect.playlists + otherCustom
            DefaultMusicService.SPOTIFY ->
                spotifyConnect.playlists + primaryCustom + googleAccount.youtubePlaylists + otherCustom
        }
    }

    val needsGoogleForYt = defaultService == DefaultMusicService.YOUTUBE_MUSIC && !googleAccount.isConnected
    val needsSpotifyForSp = defaultService == DefaultMusicService.SPOTIFY && !spotifyConnect.isConnected

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header strip with Sync + "+ Add" buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (combinedPlaylists.isEmpty()) "YOUR PLAYLISTS" else "YOUR PLAYLISTS (${combinedPlaylists.size})",
                style = MaterialTheme.typography.labelMedium,
                color = style.textMuted,
                letterSpacing = 1.1.sp,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if ((defaultService == DefaultMusicService.YOUTUBE_MUSIC && googleAccount.isConnected) ||
                    (defaultService == DefaultMusicService.SPOTIFY && spotifyConnect.isConnected)
                ) {
                    val busy = if (defaultService == DefaultMusicService.YOUTUBE_MUSIC) {
                        googleAccount.isSyncing
                    } else {
                        spotifyConnect.isLoading
                    }
                    Surface(
                        onClick = {
                            if (defaultService == DefaultMusicService.YOUTUBE_MUSIC) onSyncGoogleAccount()
                            else onRefreshSpotify()
                        },
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 1.5.dp,
                                    color = style.accent,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh playlists",
                                    tint = style.textSecondary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
                Surface(
                    onClick = { showAddDialog = true },
                    shape = style.controlShape,
                    color = style.accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, style.cardBorderActive),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add playlist",
                            tint = style.accent,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.accent,
                        )
                    }
                }
            }
        }

        // Inline subtle banner when YouTube Music is selected but Google Account isn't connected yet
        if (needsGoogleForYt && combinedPlaylists.isNotEmpty()) {
            ConnectServiceMiniBanner(
                text = "Connect your Google Account to sync all created YouTube Music playlists",
                buttonLabel = "Connect Google",
                accentColor = Color(DefaultMusicService.YOUTUBE_MUSIC.brandColorArgb),
                style = style,
                onClick = onConnectGoogleAccount,
            )
        }

        if (combinedPlaylists.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = style.textMuted,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = when {
                            needsGoogleForYt -> "Sync Your YouTube Music Playlists"
                            needsSpotifyForSp -> "Sync Your Spotify Playlists"
                            else -> "No Created Playlists Found Yet"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = style.textPrimary,
                    )
                    Text(
                        text = when {
                            needsGoogleForYt -> "Connect your Google Account to automatically pull all your created YouTube Music playlists, cover art, and track lists."
                            needsSpotifyForSp -> "Connect Spotify in Settings to sync your playlists, or tap Add to pin any playlist manually."
                            defaultService == DefaultMusicService.YOUTUBE_MUSIC -> googleAccount.errorMessage
                                ?: "Playlists you create inside YouTube Music sync automatically here. Tap Refresh or Add to pin a link."
                            else -> "Tap Refresh (or reconnect Spotify in Settings) to sync your library, or tap Add to pin a playlist."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = style.textSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (needsGoogleForYt) {
                            val ytRed = Color(DefaultMusicService.YOUTUBE_MUSIC.brandColorArgb)
                            Surface(
                                onClick = onConnectGoogleAccount,
                                shape = style.controlShape,
                                color = ytRed.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, ytRed.copy(alpha = 0.7f)),
                            ) {
                                Text(
                                    text = if (googleAccount.isAuthorizing) "Connecting..." else "Connect Google Account",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = style.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                )
                            }
                        } else if (needsSpotifyForSp) {
                            Surface(
                                onClick = onOpenSettings,
                                shape = style.controlShape,
                                color = Color(DefaultMusicService.SPOTIFY.brandColorArgb).copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color(DefaultMusicService.SPOTIFY.brandColorArgb).copy(alpha = 0.7f)),
                            ) {
                                Text(
                                    text = "Connect Spotify",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = style.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                )
                            }
                        }
                        Surface(
                            onClick = { showAddDialog = true },
                            shape = style.controlShape,
                            color = style.chipBackground,
                            border = BorderStroke(1.dp, style.cardBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = style.accent, modifier = Modifier.size(16.dp))
                                Text("Add Manually", style = MaterialTheme.typography.labelLarge, color = style.textSecondary)
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 6.dp),
            ) {
                items(combinedPlaylists, key = { it.id }) { playlist ->
                    val ytId = playlist.youtubePlaylistId
                    val isExpanded = ytId != null && expandedYouTubePlaylistId == ytId
                    val tracks = if (ytId != null) googleAccount.playlistTracksCache[ytId].orEmpty() else emptyList()
                    val isLoadingTracks = ytId != null && googleAccount.loadingPlaylistId == ytId

                    PlaylistRowItem(
                        playlist = playlist,
                        style = style,
                        canExpandTracks = ytId != null,
                        isExpanded = isExpanded,
                        isLoadingTracks = isLoadingTracks,
                        tracks = tracks,
                        onPlay = { onPlayPlaylist(playlist) },
                        onToggleExpand = if (ytId != null) {
                            {
                                if (isExpanded) {
                                    expandedYouTubePlaylistId = null
                                } else {
                                    expandedYouTubePlaylistId = ytId
                                    onLoadYouTubePlaylistTracks(ytId)
                                }
                            }
                        } else {
                            null
                        },
                        onPlayTrack = onPlayYouTubeTrack,
                        onDelete = if (!playlist.isSyncedFromSpotify && !playlist.isSyncedFromYouTube) {
                            { onRemoveCustomPlaylist(playlist.id) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddPlaylistDialog(
            initialService = defaultService,
            style = style,
            onDismiss = { showAddDialog = false },
            onSave = { name, service, url ->
                onAddCustomPlaylist(name, service, url)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun ConnectServiceMiniBanner(
    text: String,
    buttonLabel: String,
    accentColor: Color,
    style: HubVisualStyle,
    onClick: () -> Unit,
) {
    Surface(
        shape = style.controlShape,
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = style.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Surface(
                onClick = onClick,
                shape = style.controlShape,
                color = accentColor.copy(alpha = 0.28f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.textPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun PlaylistRowItem(
    playlist: HubPlaylistItem,
    style: HubVisualStyle,
    canExpandTracks: Boolean,
    isExpanded: Boolean,
    isLoadingTracks: Boolean,
    tracks: List<YouTubePlaylistTrack>,
    onPlay: () -> Unit,
    onToggleExpand: (() -> Unit)?,
    onPlayTrack: (YouTubePlaylistTrack) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val brandColor = Color(playlist.service.brandColorArgb)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            onClick = onPlay,
            shape = style.controlShape,
            color = style.chipBackground,
            border = BorderStroke(1.dp, if (isExpanded) style.cardBorderActive else style.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(style.controlShape)
                        .background(brandColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = playlist.artworkBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = playlist.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            contentDescription = null,
                            tint = brandColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = style.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitleText = playlist.subtitle.ifBlank { playlist.service.displayName }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (canExpandTracks && onToggleExpand != null) {
                    Surface(
                        onClick = onToggleExpand,
                        shape = style.controlShape,
                        color = style.cardElevated,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "Songs",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.textSecondary,
                            )
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (isExpanded) "Hide songs" else "Show songs",
                                tint = style.textSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove playlist",
                            tint = style.textMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Surface(
                    shape = style.pillShape,
                    color = brandColor.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, brandColor.copy(alpha = 0.55f)),
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${playlist.name}",
                            tint = brandColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Expandable YouTube Music Track List right inside Glass Horizon!
        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                when {
                    isLoadingTracks -> {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 1.5.dp,
                                color = style.accent,
                            )
                            Text(
                                text = "Loading songs...",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.textSecondary,
                            )
                        }
                    }

                    tracks.isEmpty() -> {
                        Text(
                            text = "No playable songs returned in this playlist.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.textMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }

                    else -> {
                        tracks.take(15).forEach { track ->
                            Surface(
                                onClick = { onPlayTrack(track) },
                                shape = style.controlShape,
                                color = style.cardElevated.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, style.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = brandColor,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = style.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (track.artistOrChannel.isNotBlank()) {
                                            Text(
                                                text = track.artistOrChannel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play ${track.title}",
                                        tint = style.textSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddPlaylistDialog(
    initialService: DefaultMusicService,
    style: HubVisualStyle,
    onDismiss: () -> Unit,
    onSave: (name: String, service: DefaultMusicService, uriOrUrl: String?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var selectedService by remember { mutableStateOf(initialService) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141E33),
        titleContentColor = style.textPrimary,
        textContentColor = style.textSecondary,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Add Created Playlist",
                    style = MaterialTheme.typography.titleLarge,
                    color = style.textPrimary,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = style.textSecondary)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Pin any YouTube Music or Spotify playlist for 1-tap playback right inside Glass Horizon.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.textSecondary,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DefaultMusicService.entries.forEach { svc ->
                        val active = svc == selectedService
                        val color = Color(svc.brandColorArgb)
                        Surface(
                            onClick = { selectedService = svc },
                            shape = style.controlShape,
                            color = if (active) color.copy(alpha = 0.22f) else style.chipBackground,
                            border = BorderStroke(1.dp, if (active) color else style.cardBorder),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = svc.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) style.textPrimary else style.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    placeholder = { Text("e.g. Morning Coffee, Road Trip Mix") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = style.textPrimary,
                        unfocusedTextColor = style.textPrimary,
                        focusedBorderColor = style.accent,
                        unfocusedBorderColor = style.cardBorder,
                        focusedLabelColor = style.accent,
                        unfocusedLabelColor = style.textMuted,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Share Link (Optional)") },
                    placeholder = { Text("https://music.youtube.com/playlist?list=...") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = style.textPrimary,
                        unfocusedTextColor = style.textPrimary,
                        focusedBorderColor = style.accent,
                        unfocusedBorderColor = style.cardBorder,
                        focusedLabelColor = style.accent,
                        unfocusedLabelColor = style.textMuted,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Surface(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), selectedService, url.trim().ifBlank { null })
                    }
                },
                shape = style.controlShape,
                color = if (name.isNotBlank()) style.accent else style.chipBackground,
            ) {
                Text(
                    text = "Save Playlist",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (name.isNotBlank()) Color.Black else style.textMuted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = style.textSecondary)
            }
        },
    )
}
