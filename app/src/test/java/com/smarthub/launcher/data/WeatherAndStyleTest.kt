package com.smarthub.launcher.data

import androidx.compose.ui.unit.dp
import com.smarthub.launcher.data.model.HubSettings
import com.smarthub.launcher.data.model.HubThemePreset
import com.smarthub.launcher.data.model.WeatherCondition
import com.smarthub.launcher.ui.theme.resolveHubVisualStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherAndStyleTest {

    @Test
    fun weatherMapper_mapsWmoCodesAndDayNight() {
        assertEquals(WeatherCondition.SUNNY to "Clear", WeatherMapper.mapWmoCode(0, isDay = true))
        assertEquals(WeatherCondition.CLEAR_NIGHT to "Clear Night", WeatherMapper.mapWmoCode(0, isDay = false))
        assertEquals(WeatherCondition.RAIN to "Rain", WeatherMapper.mapWmoCode(63, isDay = true))
        assertEquals(WeatherCondition.SNOW to "Snow", WeatherMapper.mapWmoCode(73, isDay = false))
        assertEquals(WeatherCondition.THUNDERSTORM to "Thunderstorm", WeatherMapper.mapWmoCode(95, isDay = true))
    }

    @Test
    fun weatherMapper_formatsFahrenheitAndCelsius() {
        assertEquals("72°", WeatherMapper.formatTemperature(72.2, useFahrenheit = true))
        assertEquals("22°", WeatherMapper.formatTemperature(71.6, useFahrenheit = false))
        assertEquals("0°", WeatherMapper.formatTemperature(32.0, useFahrenheit = false))
    }

    @Test
    fun visualStyle_usesGlassHorizonAndAutoNightDimsBelowLux() {
        val settings = HubSettings(
            autoNightDimEnabled = true,
            nightDimLuxThreshold = 8f,
        )

        val dayStyle = resolveHubVisualStyle(settings, WeatherCondition.SUNNY, ambientLux = 120f)
        assertEquals(HubThemePreset.GLASS_HORIZON, dayStyle.effectiveTheme)
        assertFalse(dayStyle.isAutoNightDimmed)
        assertEquals(20.dp, dayStyle.cardRadius)
        assertEquals(50.dp, dayStyle.controlRadius)
        assertEquals(50.dp, dayStyle.pillRadius)

        val darkRoomStyle = resolveHubVisualStyle(settings, WeatherCondition.SUNNY, ambientLux = 2f)
        assertEquals(HubThemePreset.NIGHT_DIM, darkRoomStyle.effectiveTheme)
        assertTrue(darkRoomStyle.isAutoNightDimmed)
    }
}
