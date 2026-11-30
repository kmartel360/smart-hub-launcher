package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.WeatherCondition
import kotlin.math.roundToInt

/**
 * Pure WMO weather code & formatting helpers for Open-Meteo responses.
 */
object WeatherMapper {

    fun mapWmoCode(code: Int, isDay: Boolean): Pair<WeatherCondition, String> = when (code) {
        0 -> if (isDay) WeatherCondition.SUNNY to "Clear" else WeatherCondition.CLEAR_NIGHT to "Clear Night"
        1 -> if (isDay) WeatherCondition.SUNNY to "Mostly Clear" else WeatherCondition.CLEAR_NIGHT to "Mostly Clear"
        2 -> WeatherCondition.PARTLY_CLOUDY to "Partly Cloudy"
        3 -> WeatherCondition.CLOUDY to "Overcast"
        45, 48 -> WeatherCondition.FOG to "Foggy"
        51, 53, 55, 56, 57 -> WeatherCondition.RAIN to "Drizzle"
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN to "Rain"
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW to "Snow"
        95, 96, 99 -> WeatherCondition.THUNDERSTORM to "Thunderstorm"
        else -> if (isDay) WeatherCondition.PARTLY_CLOUDY to "Cloudy" else WeatherCondition.CLEAR_NIGHT to "Night"
    }

    fun formatTemperature(tempF: Double, useFahrenheit: Boolean): String {
        val value = if (useFahrenheit) tempF else (tempF - 32.0) * 5.0 / 9.0
        return "${value.roundToInt()}°"
    }
}
