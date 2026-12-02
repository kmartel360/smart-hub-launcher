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
}
