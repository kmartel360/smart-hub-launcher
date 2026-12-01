package com.smarthub.launcher.data

import androidx.compose.ui.unit.dp
import com.smarthub.launcher.data.model.HubSettings
import com.smarthub.launcher.data.model.HubThemePreset
import com.smarthub.launcher.data.model.SurfaceStyle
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
    fun visualStyle_flatSquareUsesZeroCornersAndAutoNightDimTriggersBelowLux() {
        val flatSettings = HubSettings(
            theme = HubThemePreset.PURE_BLACK,
            surfaceStyle = SurfaceStyle.FLAT_SQUARE,
            autoNightDimEnabled = true,
            nightDimLuxThreshold = 8f,
        )

        val dayStyle = resolveHubVisualStyle(flatSettings, WeatherCondition.SUNNY, ambientLux = 120f)
        assertEquals(HubThemePreset.PURE_BLACK, dayStyle.effectiveTheme)
        assertFalse(dayStyle.isAutoNightDimmed)
        assertEquals(0.dp, dayStyle.cardRadius)
        assertEquals(0.dp, dayStyle.pillRadius)

        val darkRoomStyle = resolveHubVisualStyle(flatSettings, WeatherCondition.SUNNY, ambientLux = 2f)
        assertEquals(HubThemePreset.NIGHT_DIM, darkRoomStyle.effectiveTheme)
        assertTrue(darkRoomStyle.isAutoNightDimmed)

        val roundedSettings = flatSettings.copy(surfaceStyle = SurfaceStyle.ROUNDED_GLASS)
        val roundedStyle = resolveHubVisualStyle(roundedSettings, WeatherCondition.SUNNY, ambientLux = 120f)
        assertEquals(24.dp, roundedStyle.cardRadius)

        val glassDefaults = HubSettings()
        val glassStyle = resolveHubVisualStyle(glassDefaults, WeatherCondition.SUNNY, ambientLux = 120f)
        assertEquals(HubThemePreset.GLASS_HORIZON, glassStyle.effectiveTheme)
        assertTrue(glassStyle.isGlassHorizon)
        assertEquals(20.dp, glassStyle.cardRadius)
        assertEquals(50.dp, glassStyle.controlRadius)
    }
}
