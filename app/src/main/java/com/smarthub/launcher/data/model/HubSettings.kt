package com.smarthub.launcher.data.model

enum class HubThemePreset(val displayName: String, val subtitle: String) {
    PURE_BLACK("Pure Black", "True #000000 canvas with crisp white clock"),
    OBSIDIAN_FROST("Obsidian Frost", "Deep slate midnight with cyan glow"),
    WARM_DUSK("Warm Dusk", "Cozy amber & terracotta living-room tone"),
    SKY_REACTIVE("Sky Reactive", "Backdrop adapts to live weather"),
    NIGHT_DIM("Night Auto-Dim", "Low-glare warm red nightstand clock"),
}

enum class SurfaceStyle(val displayName: String) {
    FLAT_SQUARE("Flat Square"),
    ROUNDED_GLASS("Rounded Glass"),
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
    val theme: HubThemePreset = HubThemePreset.PURE_BLACK,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.FLAT_SQUARE,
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
