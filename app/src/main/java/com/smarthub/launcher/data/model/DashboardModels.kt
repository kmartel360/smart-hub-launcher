package com.smarthub.launcher.data.model

enum class HubWidgetType(
    val displayName: String,
    val description: String,
) {
    CLOCK_HERO("Clock & Date", "Frameless giant clock, date & alarm/timer pills"),
    WEATHER("Live Weather", "Current conditions, high/low & 3-step hourly forecast"),
    GOOGLE_CALENDAR("Google Calendar", "Up Next events synced from Android Calendar"),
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
        // Glass Horizon Home: Lower-left Hero Clock + Right glass stack (Weather, Now Playing, Up Next Calendar)
        DashboardPage(
            id = "page_home",
            title = "Home",
            widgets = listOf(
                HubWidgetType.CLOCK_HERO,
                HubWidgetType.WEATHER,
                HubWidgetType.NOW_PLAYING_COMPACT,
                HubWidgetType.GOOGLE_CALENDAR,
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
