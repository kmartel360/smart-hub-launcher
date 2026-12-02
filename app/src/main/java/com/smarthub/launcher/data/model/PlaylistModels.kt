package com.smarthub.launcher.data.model

import android.graphics.Bitmap

/**
 * Represents a user-created or saved playlist shown in the Music tab's Playlists view.
 * - YouTube Music playlists are synced automatically via YouTube Data API v3 (`playlists.list?mine=true`).
 * - Spotify playlists are synced automatically via `GET /v1/me/playlists` when Spotify Connect is linked.
 * - Custom playlists can also be manually pinned/added by the user.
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
    val isSyncedFromYouTube: Boolean = false,
    val youtubePlaylistId: String? = null,
)
