package com.smarthub.launcher.data.model

enum class HubThemePreset(val displayName: String, val subtitle: String) {
    GLASS_HORIZON("Glass Horizon", "Atmospheric twilight backdrop with frosted glass"),
    NIGHT_DIM("Night Auto-Dim", "Low-glare warm red nightstand clock"),
}

enum class DefaultMusicService(
    val displayName: String,
    val sourceApp: MediaSourceApp,
) {
    SPOTIFY("Spotify", MediaSourceApp.SPOTIFY),
    YOUTUBE_MUSIC("YouTube Music", MediaSourceApp.YOUTUBE_MUSIC);

    val packageName: String
        get() = sourceApp.packageName

    val brandColorArgb: Long
        get() = sourceApp.brandColorArgb
}

data class HubSettings(
    val defaultMusicService: DefaultMusicService = DefaultMusicService.SPOTIFY,
    val showWeatherWidget: Boolean = true,
    val showCalendarWidget: Boolean = true,
    val showTasksWidget: Boolean = true,
    val showMediaWidget: Boolean = true,
    val showTimerAlarmPill: Boolean = true,
    val useFahrenheit: Boolean = true,
    val use24HourOverride: Boolean? = null, // null = follow system
    val autoNightDimEnabled: Boolean = true,
    val nightDimLuxThreshold: Float = 8f,
    val ambientIdleTimeoutSeconds: Int = 120, // 0 = off
    val cityName: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
)
