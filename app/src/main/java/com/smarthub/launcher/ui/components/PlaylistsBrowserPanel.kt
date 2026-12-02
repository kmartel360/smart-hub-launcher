package com.smarthub.launcher.ui.components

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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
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
import com.smarthub.launcher.data.model.HubPlaylistItem
import com.smarthub.launcher.data.model.SpotifyConnectState
import com.smarthub.launcher.ui.theme.HubVisualStyle

/**
 * Displays the user's created/saved playlists across Spotify (auto-synced via Spotify Connect)
 * and YouTube Music / custom pinned playlists, with a 1-tap "+ Add Playlist" dialog.
 */
@Composable
fun PlaylistsBrowserPanel(
    defaultService: DefaultMusicService,
    spotifyConnect: SpotifyConnectState,
    customPlaylists: List<HubPlaylistItem>,
    style: HubVisualStyle,
    onPlayPlaylist: (HubPlaylistItem) -> Unit,
    onAddCustomPlaylist: (name: String, service: DefaultMusicService, uriOrUrl: String?) -> Unit,
    onRemoveCustomPlaylist: (String) -> Unit,
    onRefreshSpotify: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    val combinedPlaylists = remember(customPlaylists, spotifyConnect.playlists) {
        customPlaylists + spotifyConnect.playlists
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header strip with "+ Add Playlist" & optional Spotify Sync button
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
                if (spotifyConnect.isConnected) {
                    Surface(
                        onClick = onRefreshSpotify,
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh Spotify playlists",
                            tint = style.textSecondary,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(15.dp),
                        )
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
                            text = "Add Playlist",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.accent,
                        )
                    }
                }
            }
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
                        text = "Pin Your Created Playlists",
                        style = MaterialTheme.typography.titleMedium,
                        color = style.textPrimary,
                    )
                    Text(
                        text = if (spotifyConnect.isConnected) {
                            "Tap Refresh (or reconnect Spotify in Settings to grant playlist read permission), or tap Add Playlist to pin your YouTube Music playlists."
                        } else {
                            "Add your YouTube Music or Spotify playlists here for 1-tap playback, or connect Spotify in Settings to sync your Spotify library automatically."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = style.textSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = { showAddDialog = true },
                            shape = style.controlShape,
                            color = style.accent.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, style.cardBorderActive),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = style.accent, modifier = Modifier.size(16.dp))
                                Text("Add Playlist", style = MaterialTheme.typography.labelLarge, color = style.textPrimary)
                            }
                        }
                        if (!spotifyConnect.isConnected) {
                            Surface(
                                onClick = onOpenSettings,
                                shape = style.controlShape,
                                color = style.chipBackground,
                                border = BorderStroke(1.dp, style.cardBorder),
                            ) {
                                Text(
                                    text = "Sync Spotify",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = style.textSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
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
                    PlaylistRowItem(
                        playlist = playlist,
                        style = style,
                        onPlay = { onPlayPlaylist(playlist) },
                        onDelete = if (!playlist.isSyncedFromSpotify) {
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
private fun PlaylistRowItem(
    playlist: HubPlaylistItem,
    style: HubVisualStyle,
    onPlay: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val brandColor = Color(playlist.service.brandColorArgb)

    Surface(
        onClick = onPlay,
        shape = style.controlShape,
        color = style.chipBackground,
        border = BorderStroke(1.dp, style.cardBorder),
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

            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove playlist",
                        tint = style.textMuted,
                        modifier = Modifier.size(17.dp),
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

                // Service Selector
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
