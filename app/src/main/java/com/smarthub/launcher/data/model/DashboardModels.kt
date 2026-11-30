package com.smarthub.launcher.data.model

enum class HubWidgetType(
    val displayName: String,
    val description: String,
) {
    CLOCK_HERO("Clock & Date", "Large hero clock, date, next alarm & quick actions"),
    WEATHER("Live Weather", "Current conditions, high/low & hourly forecast"),
    GOOGLE_CALENDAR("Google Calendar", "Upcoming events synced from Android Calendar"),
    TASKS_TIMERS("Tasks & Timers", "Checkable reminders and 5/10/15m quick timers"),
    NOW_PLAYING_COMPACT("Small Now Playing", "Compact Spotify / YouTube Music & JBL volume card"),
    MUSIC_LYRICS_STAGE("Full Music & Lyrics", "Split hero music player + Up Next & Synced Lyrics"),
    SMART_HOME_TILES("Smart Home Controls", "Interactive Home Assistant / Google Home tile grid"),
}

data class DashboardPage(
    val id: String,
    val title: String,
    val widgets: List<HubWidgetType>,
)

object DefaultDashboardPages {
    fun createDefaults(): List<DashboardPage> = listOf(
        DashboardPage(
            id = "page_home",
            title = "Home",
            widgets = listOf(
                HubWidgetType.CLOCK_HERO,
                HubWidgetType.WEATHER,
                HubWidgetType.GOOGLE_CALENDAR,
                HubWidgetType.NOW_PLAYING_COMPACT,
                HubWidgetType.TASKS_TIMERS,
            ),
        ),
        DashboardPage(
            id = "page_music",
            title = "Music",
            widgets = listOf(
                HubWidgetType.MUSIC_LYRICS_STAGE,
            ),
        ),
        DashboardPage(
            id = "page_smarthome",
            title = "Smart Home",
            widgets = listOf(
                HubWidgetType.NOW_PLAYING_COMPACT,
                HubWidgetType.SMART_HOME_TILES,
            ),
        ),
    )
}
