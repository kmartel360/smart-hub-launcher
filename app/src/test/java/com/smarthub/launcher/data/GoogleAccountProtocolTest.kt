package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.DefaultMusicService
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleAccountProtocolTest {

    @Test
    fun parseYouTubePlaylists_extractsCreatedYouTubeMusicPlaylists() {
        val sample = """
            {
              "items": [
                {
                  "id": "PLxyz123",
                  "snippet": {
                    "title": "Kitchen Cooking Mix",
                    "thumbnails": {
                      "medium": {"url": "https://i.ytimg.com/vi/abc/mqdefault.jpg"}
                    }
                  },
                  "contentDetails": {"itemCount": 27}
                }
              ]
            }
        """.trimIndent()

        val playlists = GoogleAccountProtocol.parseYouTubePlaylists(sample)
        assertEquals(1, playlists.size)
        val pl = playlists[0]
        assertEquals("yt_PLxyz123", pl.id)
        assertEquals("Kitchen Cooking Mix", pl.name)
        assertEquals(DefaultMusicService.YOUTUBE_MUSIC, pl.service)
        assertEquals("https://music.youtube.com/playlist?list=PLxyz123", pl.uriOrUrl)
        assertEquals(27, pl.trackCount)
        assertTrue(pl.isSyncedFromYouTube)
        assertEquals("PLxyz123", pl.youtubePlaylistId)
    }

    @Test
    fun parseYouTubePlaylistItems_cleansTopicSuffixAndBuildsWatchUrl() {
        val sample = """
            {
              "items": [
                {
                  "snippet": {
                    "title": "Midnight City",
                    "videoOwnerChannelTitle": "M83 - Topic",
                    "resourceId": {"videoId": "dX3k_QDnzHE"}
                  },
                  "contentDetails": {"videoId": "dX3k_QDnzHE"}
                },
                {
                  "snippet": {
                    "title": "Deleted video",
                    "resourceId": {"videoId": "gone123"}
                  }
                }
              ]
            }
        """.trimIndent()

        val tracks = GoogleAccountProtocol.parseYouTubePlaylistItems(sample, "PLxyz123")
        assertEquals(1, tracks.size)
        assertEquals("Midnight City", tracks[0].title)
        assertEquals("M83", tracks[0].artistOrChannel)
        assertEquals("https://music.youtube.com/watch?v=dX3k_QDnzHE&list=PLxyz123", tracks[0].watchUrl)
    }

    @Test
    fun parseGoogleTasks_sortsOpenTasksAheadOfCompleted() {
        val sample = """
            {
              "items": [
                {"id": "t1", "title": "Buy milk", "status": "completed"},
                {"id": "t2", "title": "Call dentist", "status": "needsAction"},
                {"id": "t3", "title": "Hidden item", "status": "needsAction", "deleted": true}
              ]
            }
        """.trimIndent()

        val tasks = GoogleAccountProtocol.parseGoogleTasks(sample)
        assertEquals(2, tasks.size)
        assertEquals("Call dentist", tasks[0].title)
        assertFalse(tasks[0].isDone)
        assertEquals("Buy milk", tasks[1].title)
        assertTrue(tasks[1].isDone)
    }

    @Test
    fun parseGmailMessageSummary_extractsSenderSubjectAndImportantFlag() {
        val sample = """
            {
              "id": "msg_99",
              "snippet": "Your flight is confirmed for 9:15 AM.",
              "labelIds": ["UNREAD", "IMPORTANT", "INBOX"],
              "payload": {
                "headers": [
                  {"name": "From", "value": "\"Delta Air Lines\" <no-reply@delta.com>"},
                  {"name": "Subject", "value": "Flight Check-In Open"}
                ]
              }
            }
        """.trimIndent()

        val item = GoogleAccountProtocol.parseGmailMessageSummary(sample)
        assertNotNull(item)
        assertEquals("Delta Air Lines", item!!.sender)
        assertEquals("Flight Check-In Open", item.subject)
        assertTrue(item.isImportant)
    }

    @Test
    fun buildCalendarEventJson_producesValidStartAndEndOffsets() {
        val jsonStr = GoogleAccountProtocol.buildCalendarEventJson(
            title = "Dentist Appointment",
            startIso = "2026-12-03T14:00:00-05:00",
            durationMinutes = 45,
            description = "Downtown clinic",
        )
        assertNotNull(jsonStr)
        val obj = JSONObject(jsonStr!!)
        assertEquals("Dentist Appointment", obj.getString("summary"))
        assertEquals("2026-12-03T14:00:00-05:00", obj.getJSONObject("start").getString("dateTime"))
        assertEquals("2026-12-03T14:45:00-05:00", obj.getJSONObject("end").getString("dateTime"))
    }

    @Test
    fun geminiTools_includeCalendarCreationAndGmailCheck() {
        val tools = GeminiProtocol.buildToolsJson(enableGoogleSearch = false).toString()
        assertTrue(tools.contains("create_calendar_event"))
        assertTrue(tools.contains("check_emails"))
    }
}
