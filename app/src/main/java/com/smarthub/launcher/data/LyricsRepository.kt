package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.LyricsState
import com.smarthub.launcher.data.model.MediaSessionInfo
import com.smarthub.launcher.data.model.SyncedLyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure LRC timestamp parser & active-line finder for synced lyrics.
 */
object LrcParser {
    private val timeTagRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")

    fun parse(rawLrc: String): List<SyncedLyricLine> {
        if (rawLrc.isBlank()) return emptyList()
        val parsed = mutableListOf<SyncedLyricLine>()

        for (rawLine in rawLrc.lines()) {
            val matches = timeTagRegex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val lyricText = rawLine.replace(timeTagRegex, "").trim()
            if (lyricText.isEmpty()) continue

            for (m in matches) {
                val mins = m.groupValues[1].toLongOrNull() ?: continue
                val secs = m.groupValues[2].toLongOrNull() ?: continue
                val fracRaw = m.groupValues[3]
                val millisPart = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val totalMillis = mins * 60_000L + secs * 1_000L + millisPart
                parsed.add(SyncedLyricLine(timeMillis = totalMillis, text = lyricText))
            }
        }

        return parsed.sortedBy { it.timeMillis }
    }

    fun activeLineIndex(lines: List<SyncedLyricLine>, positionMillis: Long): Int {
        if (lines.isEmpty()) return -1
        var active = -1
        for (i in lines.indices) {
            if (lines[i].timeMillis <= positionMillis + 250L) {
                active = i
            } else {
                break
            }
        }
        return active
    }
}

/**
 * Fetches time-synced LRC (and plain fallback) lyrics from LRCLIB (free, no API key required)
 * with in-memory caching per track.
 */
class LyricsRepository {

    private val _lyricsState = MutableStateFlow<LyricsState>(LyricsState.Idle)
    val lyricsState: StateFlow<LyricsState> = _lyricsState.asStateFlow()

    private val cache = ConcurrentHashMap<String, LyricsState>()

    suspend fun loadLyricsFor(session: MediaSessionInfo, forceRefresh: Boolean = false) {
        val key = session.trackKey
        if (session.title.isBlank()) {
            _lyricsState.value = LyricsState.Idle
            return
        }

        if (!forceRefresh) {
            cache[key]?.let { cached ->
                _lyricsState.value = cached
                return
            }
        }

        _lyricsState.value = LyricsState.Loading(key)

        val fetched = withContext(Dispatchers.IO) {
            runCatching { fetchFromLrcLib(session, key) }
                .getOrElse { LyricsState.NotFound(key, "Unable to reach lyrics service") }
        }

        cache[key] = fetched
        _lyricsState.value = fetched
    }

    private fun fetchFromLrcLib(session: MediaSessionInfo, trackKey: String): LyricsState {
        // 1. Try exact match endpoint first
        val exactObj = queryGetEndpoint(session)
        if (exactObj != null) {
            parseLrcLibObject(exactObj, trackKey)?.let { return it }
        }

        // 2. Fallback to fuzzy search endpoint
        val searchResult = querySearchEndpoint(session)
        if (searchResult != null) {
            parseLrcLibObject(searchResult, trackKey)?.let { return it }
        }

        return LyricsState.NotFound(trackKey, "No lyrics found for \"${session.title}\"")
    }

    private fun queryGetEndpoint(session: MediaSessionInfo): JSONObject? {
        val params = buildList {
            add("track_name=${encode(session.title)}")
            if (session.artist.isNotBlank()) add("artist_name=${encode(session.artist)}")
            if (session.album.isNotBlank()) add("album_name=${encode(session.album)}")
            if (session.durationMillis > 0L) add("duration=${session.durationMillis / 1000L}")
        }.joinToString("&")

        val body = httpGetOrNull("https://lrclib.net/api/get?$params") ?: return null
        return runCatching { JSONObject(body) }.getOrNull()
    }

    private fun querySearchEndpoint(session: MediaSessionInfo): JSONObject? {
        val query = listOf(session.artist, session.title).filter { it.isNotBlank() }.joinToString(" ")
        val body = httpGetOrNull("https://lrclib.net/api/search?q=${encode(query)}") ?: return null
        val array = runCatching { JSONArray(body) }.getOrNull() ?: return null
        if (array.length() == 0) return null

        // Prefer first item that has syncedLyrics
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (obj.optString("syncedLyrics").isNotBlank()) return obj
        }
        return array.optJSONObject(0)
    }

    private fun parseLrcLibObject(obj: JSONObject, trackKey: String): LyricsState? {
        val syncedRaw = obj.optString("syncedLyrics").trim()
        if (syncedRaw.isNotEmpty() && syncedRaw != "null") {
            val lines = LrcParser.parse(syncedRaw)
            if (lines.isNotEmpty()) {
                return LyricsState.Synced(trackKey, lines)
            }
        }

        val plainRaw = obj.optString("plainLyrics").trim()
        if (plainRaw.isNotEmpty() && plainRaw != "null") {
            val lines = plainRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isNotEmpty()) {
                return LyricsState.Plain(trackKey, lines)
            }
        }
        return null
    }

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun httpGetOrNull(urlString: String): String? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7_000
            readTimeout = 7_000
            setRequestProperty("User-Agent", "SmartHubLauncher/0.4 (Android Tablet)")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }
}
