package com.smarthub.launcher.data.model

import android.graphics.Bitmap

data class SpotifyConnectDevice(
    val id: String,
    val name: String,
    val type: String,
    val isActive: Boolean,
    val volumePercent: Int?,
)

data class SpotifyRemoteTrack(
    val trackUri: String,
    val contextUri: String?,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val artworkBitmap: Bitmap? = null,
    val deviceName: String?,
    val deviceType: String?,
    val isCurrentlyPlaying: Boolean,
    val isRemoteSessionActive: Boolean,
    val progressMillis: Long = 0L,
    val durationMillis: Long = 0L,
    val playedAtIso: String? = null,
)

data class SpotifyConnectState(
    val clientId: String = "",
    val isConnected: Boolean = false,
    val userDisplayName: String = "",
    val isLoading: Boolean = false,
    val isTransferring: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val currentOrRecentTrack: SpotifyRemoteTrack? = null,
    val recentTracks: List<SpotifyRemoteTrack> = emptyList(),
    val playlists: List<HubPlaylistItem> = emptyList(),
    val availableDevices: List<SpotifyConnectDevice> = emptyList(),
    val lastSyncedAtMillis: Long = 0L,
)
