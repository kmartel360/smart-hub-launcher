package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.DefaultDashboardPages
import com.smarthub.launcher.data.model.HubWidgetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartHomeAndPagesTest {

    @Test
    fun homeAssistant_normalizesBaseUrlsCleanly() {
        assertEquals("http://homeassistant.local:8123", HomeAssistantParser.normalizeBaseUrl("homeassistant.local:8123/"))
        assertEquals("https://ha.example.com", HomeAssistantParser.normalizeBaseUrl("  https://ha.example.com/// "))
        assertEquals("", HomeAssistantParser.normalizeBaseUrl("   "))
    }

    @Test
    fun defaultPages_includeHomeMusicAndSmartHomeWithCompactNowPlaying() {
        val defaults = DefaultDashboardPages.createDefaults()
        assertEquals(3, defaults.size)
        assertEquals(listOf("Home", "Music", "Smart Home"), defaults.map { it.title })
        assertTrue(HubWidgetType.NOW_PLAYING_COMPACT in defaults[0].widgets)
        assertTrue(HubWidgetType.MUSIC_LYRICS_STAGE in defaults[1].widgets)
        assertEquals(
            listOf(HubWidgetType.NOW_PLAYING_COMPACT, HubWidgetType.SMART_HOME_TILES),
            defaults[2].widgets,
        )
    }

    @Test
    fun dashboardPagesLogic_togglesAndReordersWidgetsWithoutAllowingEmptyPage() {
        val page = DefaultDashboardPages.createDefaults()[2] // NOW_PLAYING_COMPACT, SMART_HOME_TILES

        val addedWeather = DashboardPagesLogic.toggleWidget(page, HubWidgetType.WEATHER)
        assertEquals(
            listOf(HubWidgetType.NOW_PLAYING_COMPACT, HubWidgetType.SMART_HOME_TILES, HubWidgetType.WEATHER),
            addedWeather.widgets,
        )

        val movedUp = DashboardPagesLogic.moveWidget(addedWeather, HubWidgetType.WEATHER, -1)
        assertEquals(
            listOf(HubWidgetType.NOW_PLAYING_COMPACT, HubWidgetType.WEATHER, HubWidgetType.SMART_HOME_TILES),
            movedUp.widgets,
        )

        // Cannot remove the last remaining widget on a page
        val singleWidgetPage = page.copy(widgets = listOf(HubWidgetType.SMART_HOME_TILES))
        val afterAttemptedRemove = DashboardPagesLogic.toggleWidget(singleWidgetPage, HubWidgetType.SMART_HOME_TILES)
        assertEquals(listOf(HubWidgetType.SMART_HOME_TILES), afterAttemptedRemove.widgets)
    }

    @Test
    fun googleHomeUnits_convertsMatterLevelsAndTemperatures() {
        assertEquals(0, GoogleHomeUnits.matterLevelToPercent(0))
        assertEquals(50, GoogleHomeUnits.matterLevelToPercent(127))
        assertEquals(100, GoogleHomeUnits.matterLevelToPercent(254))
        assertEquals(127, GoogleHomeUnits.percentToMatterLevel(50))
        assertEquals(254, GoogleHomeUnits.percentToMatterLevel(100))

        // 21.00 C = 69.8 F -> 70 F
        assertEquals(70, GoogleHomeUnits.hundredthsCelsiusToFahrenheit(2100))
        // +2 F ~= +11 tenths C
        assertEquals(11, GoogleHomeUnits.deltaFahrenheitToTenthsCelsius(+2))
        assertEquals(-11, GoogleHomeUnits.deltaFahrenheitToTenthsCelsius(-2))
    }

    @Test
    fun crashLogStore_formatsCrashAndNonFatalCleanly() {
        val fatal = CrashLogStore.formatThrowable("main", IllegalStateException("boom"), nonFatal = false)
        assertTrue(fatal.startsWith("[Crash · main] IllegalStateException: boom"))
        assertTrue(fatal.contains("IllegalStateException"))

        val nonFatal = CrashLogStore.formatThrowable("GoogleHomeSDK", RuntimeException("module missing"), nonFatal = true)
        assertTrue(nonFatal.startsWith("[Non-Fatal · GoogleHomeSDK] RuntimeException: module missing"))
    }
}
