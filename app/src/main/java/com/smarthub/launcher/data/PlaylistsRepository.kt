package com.smarthub.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.HubPlaylistItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.playlistsStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hub_playlists")

/**
 * Pure JVM-testable encoding/decoding and URL normalization helpers for user-pinned playlists.
 */
object PlaylistsLogic {

    fun encodePlaylists(playlists: List<HubPlaylistItem>): String {
        val arr = JSONArray()
        for (item in playlists) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("subtitle", item.subtitle)
                    put("service", item.service.name)
                    put("uri_or_url", item.uriOrUrl.orEmpty())
                    put("track_count", item.trackCount)
                },
            )
        }
        return arr.toString()
    }

    fun decodePlaylists(raw: String): List<HubPlaylistItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    if (name.isEmpty()) continue
                    val serviceName = obj.optString("service").trim()
                    val service = DefaultMusicService.entries.firstOrNull { it.name == serviceName }
                        ?: DefaultMusicService.YOUTUBE_MUSIC
                    add(
                        HubPlaylistItem(
                            id = obj.optString("id").ifBlank { "pl_$i" },
                            name = name,
                            subtitle = obj.optString("subtitle").trim(),
                            service = service,
                            uriOrUrl = obj.optString("uri_or_url").trim().takeIf { it.isNotEmpty() },
                            trackCount = obj.optInt("track_count", 0).coerceAtLeast(0),
                            isSyncedFromSpotify = false,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Auto-detects service if the user pasted a Spotify or YouTube Music share URL.
     */
    fun inferServiceFromUrl(rawUrl: String?, fallback: DefaultMusicService): DefaultMusicService {
        val lower = rawUrl?.trim()?.lowercase().orEmpty()
        return when {
            lower.contains("music.youtube.com") || lower.contains("youtube.com/playlist") || lower.contains("youtu.be") ->
                DefaultMusicService.YOUTUBE_MUSIC
            lower.contains("open.spotify.com") || lower.startsWith("spotify:") ->
                DefaultMusicService.SPOTIFY
            else -> fallback
        }
    }

    /**
     * Converts a Spotify share URL (`https://open.spotify.com/playlist/37i9dQZF1DX...`)
     * into a `spotify:playlist:...` URI when possible so Spotify Connect can play it in-app.
     */
    fun extractSpotifyPlaylistUri(rawUrl: String?): String? {
        val clean = rawUrl?.trim().orEmpty()
        if (clean.startsWith("spotify:playlist:", ignoreCase = true)) {
            return clean
        }
        val marker = "/playlist/"
        val idx = clean.indexOf(marker, ignoreCase = true)
        if (idx >= 0 && clean.contains("spotify.com", ignoreCase = true)) {
            val tail = clean.substring(idx + marker.length)
                .substringBefore('?')
                .substringBefore('/')
                .trim()
            if (tail.isNotEmpty()) return "spotify:playlist:$tail"
        }
        return null
    }
}

class PlaylistsRepository(private val context: Context) {
    private val customPlaylistsKey = stringPreferencesKey("custom_playlists_v1")

    val customPlaylists: Flow<List<HubPlaylistItem>> = context.playlistsStore.data.map { prefs ->
        PlaylistsLogic.decodePlaylists(prefs[customPlaylistsKey].orEmpty())
    }

    suspend fun addPlaylist(
        name: String,
        service: DefaultMusicService,
        uriOrUrl: String?,
    ): HubPlaylistItem? {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return null
        val cleanUrl = uriOrUrl?.trim()?.takeIf { it.isNotEmpty() }
        val resolvedService = PlaylistsLogic.inferServiceFromUrl(cleanUrl, service)
        val item = HubPlaylistItem(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            subtitle = if (cleanUrl != null) "Saved link · ${resolvedService.displayName}" else "My Playlist · ${resolvedService.displayName}",
            service = resolvedService,
            uriOrUrl = cleanUrl,
            isSyncedFromSpotify = false,
        )
        context.playlistsStore.edit { editable ->
            val current = PlaylistsLogic.decodePlaylists(editable[customPlaylistsKey].orEmpty())
            editable[customPlaylistsKey] = PlaylistsLogic.encodePlaylists(listOf(item) + current)
        }
        return item
    }

    suspend fun removePlaylist(playlistId: String) {
        context.playlistsStore.edit { editable ->
            val current = PlaylistsLogic.decodePlaylists(editable[customPlaylistsKey].orEmpty())
            val next = current.filterNot { it.id == playlistId }
            editable[customPlaylistsKey] = PlaylistsLogic.encodePlaylists(next)
        }
    }
}
