package com.smarthub.launcher.data.model

enum class WeatherCondition {
    SUNNY,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    THUNDERSTORM,
    CLEAR_NIGHT,
}

data class HourlyForecastPoint(
    val label: String,
    val tempF: Double,
    val condition: WeatherCondition,
)

data class WeatherSnapshot(
    val locationName: String,
    val tempF: Double,
    val highF: Double,
    val lowF: Double,
    val description: String,
    val condition: WeatherCondition,
    val isDay: Boolean,
    val hourly: List<HourlyForecastPoint>,
    val updatedAtMillis: Long,
)

data class CitySearchResult(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
) {
    val displayLabel: String
        get() = listOf(name, region, country).filter { it.isNotBlank() }.joinToString(", ")
}

data class CalendarEventItem(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val isAllDay: Boolean,
    val location: String,
    val colorArgb: Int,
)

data class HubTaskItem(
    val id: String,
    val title: String,
    val isDone: Boolean,
    val createdAtMillis: Long,
)

data class ActiveTimerItem(
    val id: String,
    val label: String,
    val endElapsedMillis: Long,
    val durationMillis: Long,
)
