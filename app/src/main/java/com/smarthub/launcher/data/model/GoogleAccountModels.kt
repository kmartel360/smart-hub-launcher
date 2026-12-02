package com.smarthub.launcher.data.model

data class YouTubePlaylistTrack(
    val videoId: String,
    val playlistId: String,
    val title: String,
    val artistOrChannel: String,
    val thumbnailUrl: String? = null,
) {
    val watchUrl: String
        get() = "https://music.youtube.com/watch?v=$videoId&list=$playlistId"
}

data class GmailSummaryItem(
    val id: String,
    val subject: String,
    val sender: String,
    val snippet: String,
    val isImportant: Boolean = false,
)

data class GoogleAccountState(
    val isConnected: Boolean = false,
    val isAuthorizing: Boolean = false,
    val isSyncing: Boolean = false,
    val accountLabel: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val youtubePlaylists: List<HubPlaylistItem> = emptyList(),
    val playlistTracksCache: Map<String, List<YouTubePlaylistTrack>> = emptyMap(),
    val loadingPlaylistId: String? = null,
    val googleTasksListId: String? = null,
    val googleTasks: List<HubTaskItem> = emptyList(),
    val unreadEmailCount: Int = 0,
    val recentUnreadEmails: List<GmailSummaryItem> = emptyList(),
    val lastSyncedAtMillis: Long = 0L,
)
