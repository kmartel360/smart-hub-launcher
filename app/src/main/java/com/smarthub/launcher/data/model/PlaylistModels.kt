package com.smarthub.launcher.data.model

import android.graphics.Bitmap

/**
 * Represents a user-created or saved playlist shown in the Music tab's Playlists view.
 * - Spotify playlists are synced automatically via `GET /v1/me/playlists` when Spotify Connect is linked.
 * - YouTube Music (or additional Spotify) playlists can be pinned/added by the user in `My Playlists`.
 */
data class HubPlaylistItem(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val service: DefaultMusicService,
    val uriOrUrl: String? = null,
    val artworkUrl: String? = null,
    val artworkBitmap: Bitmap? = null,
    val trackCount: Int = 0,
    val isSyncedFromSpotify: Boolean = false,
)
