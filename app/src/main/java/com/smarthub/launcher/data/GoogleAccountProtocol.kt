package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.GmailSummaryItem
import com.smarthub.launcher.data.model.HubPlaylistItem
import com.smarthub.launcher.data.model.HubTaskItem
import com.smarthub.launcher.data.model.YouTubePlaylistTrack
import org.json.JSONObject
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Pure-Kotlin Google APIs constants & JSON parsers (100% JVM unit-testable).
 * Powers:
 * - YouTube Data API v3 (`youtube.readonly`) -> YouTube Music created playlists & tracks
 * - Google Tasks API (`tasks`) -> Two-way Tasks & Reminders sync
 * - Google Calendar API (`calendar.events`) -> Voice event creation via Gemini
 * - Gmail API (`gmail.readonly`) -> Unread inbox briefing via Gemini
 */
object GoogleAccountProtocol {
    const val SCOPE_YOUTUBE_READONLY = "https://www.googleapis.com/auth/youtube.readonly"
    const val SCOPE_TASKS = "https://www.googleapis.com/auth/tasks"
    const val SCOPE_CALENDAR_EVENTS = "https://www.googleapis.com/auth/calendar.events"
    const val SCOPE_GMAIL_READONLY = "https://www.googleapis.com/auth/gmail.readonly"

    val ALL_SCOPES = listOf(
        SCOPE_YOUTUBE_READONLY,
        SCOPE_TASKS,
        SCOPE_CALENDAR_EVENTS,
        SCOPE_GMAIL_READONLY,
    )

    const val YOUTUBE_API_BASE = "https://www.googleapis.com/youtube/v3"
    const val TASKS_API_BASE = "https://tasks.googleapis.com/tasks/v1"
    const val CALENDAR_API_BASE = "https://www.googleapis.com/calendar/v3"
    const val GMAIL_API_BASE = "https://gmail.googleapis.com/gmail/v1"

    const val APP_PACKAGE_NAME = "com.smarthub.launcher"
    const val DEBUG_SHA1_FINGERPRINT = "C0:77:35:BB:56:4F:EC:3A:0B:90:E4:54:4C:FA:A4:D1:0C:60:6C:D6"

    fun parseChannelDisplayName(jsonString: String): String {
        if (jsonString.isBlank()) return ""
        return runCatching {
            val items = JSONObject(jsonString).optJSONArray("items") ?: return ""
            items.optJSONObject(0)
                ?.optJSONObject("snippet")
                ?.optString("title")
                ?.trim()
                .orEmpty()
        }.getOrDefault("")
    }

    fun parseYouTubePlaylists(jsonString: String): List<HubPlaylistItem> {
        if (jsonString.isBlank()) return emptyList()
        val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return emptyList()
        val items = root.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<HubPlaylistItem>()
        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            val playlistId = obj.optString("id").trim()
            val snippet = obj.optJSONObject("snippet") ?: continue
            val title = snippet.optString("title").trim()
            if (playlistId.isEmpty() || title.isEmpty()) continue

            val itemCount = obj.optJSONObject("contentDetails")?.optInt("itemCount", 0)?.coerceAtLeast(0) ?: 0
            val thumbnails = snippet.optJSONObject("thumbnails")
            val artUrl = thumbnails?.optJSONObject("medium")?.optString("url")?.takeIf { it.isNotBlank() }
                ?: thumbnails?.optJSONObject("high")?.optString("url")?.takeIf { it.isNotBlank() }
                ?: thumbnails?.optJSONObject("default")?.optString("url")?.takeIf { it.isNotBlank() }

            val subtitle = if (itemCount > 0) {
                "$itemCount tracks · YouTube Music"
            } else {
                "YouTube Music Playlist"
            }

            out.add(
                HubPlaylistItem(
                    id = "yt_$playlistId",
                    name = title,
                    subtitle = subtitle,
                    service = DefaultMusicService.YOUTUBE_MUSIC,
                    uriOrUrl = "https://music.youtube.com/playlist?list=$playlistId",
                    artworkUrl = artUrl,
                    trackCount = itemCount,
                    isSyncedFromSpotify = false,
                    isSyncedFromYouTube = true,
                    youtubePlaylistId = playlistId,
                ),
            )
        }
        return out
    }

    fun parseYouTubePlaylistItems(jsonString: String, playlistId: String): List<YouTubePlaylistTrack> {
        if (jsonString.isBlank()) return emptyList()
        val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return emptyList()
        val items = root.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<YouTubePlaylistTrack>()
        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            val snippet = obj.optJSONObject("snippet") ?: continue
            val title = snippet.optString("title").trim()
            if (title.isEmpty() || title.equals("Deleted video", ignoreCase = true) || title.equals("Private video", ignoreCase = true)) {
                continue
            }
            val videoId = obj.optJSONObject("contentDetails")?.optString("videoId")?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: snippet.optJSONObject("resourceId")?.optString("videoId")?.trim()
                ?: continue

            val rawArtist = snippet.optString("videoOwnerChannelTitle").trim()
                .ifBlank { snippet.optString("channelTitle").trim() }
            val cleanArtist = cleanYouTubeMusicArtist(rawArtist)

            val thumbnails = snippet.optJSONObject("thumbnails")
            val thumbUrl = thumbnails?.optJSONObject("medium")?.optString("url")?.takeIf { it.isNotBlank() }
                ?: thumbnails?.optJSONObject("default")?.optString("url")?.takeIf { it.isNotBlank() }

            out.add(
                YouTubePlaylistTrack(
                    videoId = videoId,
                    playlistId = playlistId,
                    title = title,
                    artistOrChannel = cleanArtist,
                    thumbnailUrl = thumbUrl,
                ),
            )
        }
        return out
    }

    fun cleanYouTubeMusicArtist(rawChannelTitle: String): String {
        return rawChannelTitle
            .removeSuffix(" - Topic")
            .removeSuffix(" - topic")
            .trim()
    }

    fun parseDefaultTaskListId(jsonString: String): String? {
        if (jsonString.isBlank()) return null
        val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return null
        val items = root.optJSONArray("items") ?: return null
        return items.optJSONObject(0)?.optString("id")?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun parseGoogleTasks(jsonString: String): List<HubTaskItem> {
        if (jsonString.isBlank()) return emptyList()
        val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return emptyList()
        val items = root.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<HubTaskItem>()
        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            if (obj.optBoolean("deleted", false) || obj.optBoolean("hidden", false)) continue
            val id = obj.optString("id").trim()
            val title = obj.optString("title").trim()
            if (id.isEmpty() || title.isEmpty()) continue
            val status = obj.optString("status", "needsAction")
            out.add(
                HubTaskItem(
                    id = id,
                    title = title,
                    isDone = status.equals("completed", ignoreCase = true),
                    createdAtMillis = i.toLong(),
                ),
            )
        }
        // Keep active (unfinished) tasks at top
        return out.sortedBy { it.isDone }
    }

    fun parseGmailMessageIds(jsonString: String): Pair<Int, List<String>> {
        if (jsonString.isBlank()) return 0 to emptyList()
        val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return 0 to emptyList()
        val estimate = root.optInt("resultSizeEstimate", 0).coerceAtLeast(0)
        val arr = root.optJSONArray("messages") ?: return estimate to emptyList()
        val ids = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val id = arr.optJSONObject(i)?.optString("id")?.trim().orEmpty()
            if (id.isNotEmpty()) ids.add(id)
        }
        return maxOf(estimate, ids.size) to ids
    }

    fun parseGmailMessageSummary(jsonString: String): GmailSummaryItem? {
        if (jsonString.isBlank()) return null
        val root = runCatching { JSONObject(jsonString) }.getOrNull() ?: return null
        val id = root.optString("id").trim()
        if (id.isEmpty()) return null
        val snippet = root.optString("snippet").trim()
        val headers = root.optJSONObject("payload")?.optJSONArray("headers")
        var subject = "(No subject)"
        var sender = "Unknown sender"
        if (headers != null) {
            for (i in 0 until headers.length()) {
                val h = headers.optJSONObject(i) ?: continue
                when (h.optString("name").lowercase()) {
                    "subject" -> subject = h.optString("value").trim().ifBlank { subject }
                    "from" -> sender = cleanEmailSender(h.optString("value"))
                }
            }
        }
        val labels = root.optJSONArray("labelIds")
        var important = false
        if (labels != null) {
            for (i in 0 until labels.length()) {
                if (labels.optString(i).equals("IMPORTANT", ignoreCase = true)) {
                    important = true
                    break
                }
            }
        }
        return GmailSummaryItem(
            id = id,
            subject = subject,
            sender = sender,
            snippet = snippet,
            isImportant = important,
        )
    }

    fun cleanEmailSender(rawFrom: String): String {
        val clean = rawFrom.trim()
        val angleIdx = clean.indexOf('<')
        val display = if (angleIdx > 0) {
            clean.substring(0, angleIdx).trim().trim('"')
        } else {
            clean
        }
        return display.ifBlank { "Unknown sender" }
    }

    /**
     * Builds a Google Calendar Events insert payload from an ISO-8601 start timestamp + duration.
     */
    fun buildCalendarEventJson(
        title: String,
        startIso: String,
        durationMinutes: Int = 60,
        description: String? = null,
    ): String? {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return null
        val parsedStart = runCatching { ZonedDateTime.parse(startIso.trim()) }.getOrNull() ?: return null
        val safeMins = durationMinutes.coerceIn(5, 720)
        val parsedEnd = parsedStart.plusMinutes(safeMins.toLong())
        val formatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME

        return JSONObject().apply {
            put("summary", cleanTitle)
            if (!description.isNullOrBlank()) {
                put("description", description.trim())
            }
            put(
                "start",
                JSONObject()
                    .put("dateTime", parsedStart.format(formatter))
                    .put("timeZone", parsedStart.zone.id),
            )
            put(
                "end",
                JSONObject()
                    .put("dateTime", parsedEnd.format(formatter))
                    .put("timeZone", parsedEnd.zone.id),
            )
        }.toString()
    }
}
