package com.smarthub.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.HubSettings
import com.smarthub.launcher.data.model.HubThemePreset
import com.smarthub.launcher.data.model.SurfaceStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hubSettingsStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hub_settings")

class HubSettingsRepository(private val context: Context) {
    private object Keys {
        // v2 keys cleanly migrate existing installs to the new Glass Horizon + Rounded Glass default
        val THEME = stringPreferencesKey("theme_preset_v2")
        val SURFACE_STYLE = stringPreferencesKey("surface_style_v2")
        val DEFAULT_MUSIC_SERVICE = stringPreferencesKey("default_music_service")
        val SHOW_WEATHER = booleanPreferencesKey("show_weather_widget")
        val SHOW_CALENDAR = booleanPreferencesKey("show_calendar_widget")
        val SHOW_TASKS = booleanPreferencesKey("show_tasks_widget")
        val SHOW_MEDIA = booleanPreferencesKey("show_media_widget")
        val SHOW_TIMER_PILL = booleanPreferencesKey("show_timer_alarm_pill")
        val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
        val TIME_FORMAT_MODE = intPreferencesKey("time_format_mode") // 0 = system, 1 = 12h, 2 = 24h
        val AUTO_NIGHT_DIM = booleanPreferencesKey("auto_night_dim")
        val NIGHT_DIM_LUX = floatPreferencesKey("night_dim_lux")
        val IDLE_TIMEOUT_SEC = intPreferencesKey("ambient_idle_timeout_sec")
        val CITY_NAME = stringPreferencesKey("weather_city_name")
        val LATITUDE = doublePreferencesKey("weather_lat")
        val LONGITUDE = doublePreferencesKey("weather_lon")
    }

    val settings: Flow<HubSettings> = context.hubSettingsStore.data.map { prefs ->
        val theme = prefs[Keys.THEME]?.let { name ->
            HubThemePreset.entries.firstOrNull { it.name == name }
        } ?: HubThemePreset.GLASS_HORIZON

        val surface = prefs[Keys.SURFACE_STYLE]?.let { name ->
            SurfaceStyle.entries.firstOrNull { it.name == name }
        } ?: SurfaceStyle.ROUNDED_GLASS

        val defaultMusic = prefs[Keys.DEFAULT_MUSIC_SERVICE]?.let { name ->
            DefaultMusicService.entries.firstOrNull { it.name == name }
        } ?: DefaultMusicService.SPOTIFY

        val timeOverride = when (prefs[Keys.TIME_FORMAT_MODE] ?: 0) {
            1 -> false
            2 -> true
            else -> null
        }

        HubSettings(
            theme = theme,
            surfaceStyle = surface,
            defaultMusicService = defaultMusic,
            showWeatherWidget = prefs[Keys.SHOW_WEATHER] ?: true,
            showCalendarWidget = prefs[Keys.SHOW_CALENDAR] ?: true,
            showTasksWidget = prefs[Keys.SHOW_TASKS] ?: false,
            showMediaWidget = prefs[Keys.SHOW_MEDIA] ?: false,
            showTimerAlarmPill = prefs[Keys.SHOW_TIMER_PILL] ?: true,
            useFahrenheit = prefs[Keys.USE_FAHRENHEIT] ?: true,
            use24HourOverride = timeOverride,
            autoNightDimEnabled = prefs[Keys.AUTO_NIGHT_DIM] ?: true,
            nightDimLuxThreshold = prefs[Keys.NIGHT_DIM_LUX] ?: 8f,
            ambientIdleTimeoutSeconds = prefs[Keys.IDLE_TIMEOUT_SEC] ?: 120,
            cityName = prefs[Keys.CITY_NAME].orEmpty(),
            latitude = prefs[Keys.LATITUDE],
            longitude = prefs[Keys.LONGITUDE],
        )
    }

    suspend fun setTheme(theme: HubThemePreset) {
        context.hubSettingsStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setSurfaceStyle(style: SurfaceStyle) {
        context.hubSettingsStore.edit { it[Keys.SURFACE_STYLE] = style.name }
    }

    suspend fun setDefaultMusicService(service: DefaultMusicService) {
        context.hubSettingsStore.edit { it[Keys.DEFAULT_MUSIC_SERVICE] = service.name }
    }

    suspend fun setShowWeather(show: Boolean) {
        context.hubSettingsStore.edit { it[Keys.SHOW_WEATHER] = show }
    }

    suspend fun setShowCalendar(show: Boolean) {
        context.hubSettingsStore.edit { it[Keys.SHOW_CALENDAR] = show }
    }

    suspend fun setShowTasks(show: Boolean) {
        context.hubSettingsStore.edit { it[Keys.SHOW_TASKS] = show }
    }

    suspend fun setShowMedia(show: Boolean) {
        context.hubSettingsStore.edit { it[Keys.SHOW_MEDIA] = show }
    }

    suspend fun setShowTimerAlarmPill(show: Boolean) {
        context.hubSettingsStore.edit { it[Keys.SHOW_TIMER_PILL] = show }
    }

    suspend fun setClockOnly() {
        context.hubSettingsStore.edit {
            it[Keys.SHOW_WEATHER] = false
            it[Keys.SHOW_CALENDAR] = false
            it[Keys.SHOW_TASKS] = false
            it[Keys.SHOW_MEDIA] = false
        }
    }

    suspend fun setUseFahrenheit(useFahrenheit: Boolean) {
        context.hubSettingsStore.edit { it[Keys.USE_FAHRENHEIT] = useFahrenheit }
    }

    suspend fun setTimeFormatOverride(use24Hour: Boolean?) {
        val code = when (use24Hour) {
            null -> 0
            false -> 1
            true -> 2
        }
        context.hubSettingsStore.edit { it[Keys.TIME_FORMAT_MODE] = code }
    }

    suspend fun setAutoNightDim(enabled: Boolean) {
        context.hubSettingsStore.edit { it[Keys.AUTO_NIGHT_DIM] = enabled }
    }

    suspend fun setIdleTimeoutSeconds(seconds: Int) {
        context.hubSettingsStore.edit { it[Keys.IDLE_TIMEOUT_SEC] = seconds.coerceAtLeast(0) }
    }

    suspend fun setLocation(cityName: String, latitude: Double, longitude: Double) {
        context.hubSettingsStore.edit {
            it[Keys.CITY_NAME] = cityName
            it[Keys.LATITUDE] = latitude
            it[Keys.LONGITUDE] = longitude
        }
    }
}
