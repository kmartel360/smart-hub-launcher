package com.smarthub.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smarthub.launcher.data.model.DashboardPage
import com.smarthub.launcher.data.model.DefaultDashboardPages
import com.smarthub.launcher.data.model.HubWidgetType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.dashboardPagesStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hub_pages")

/**
 * Pure encoding/decoding & page manipulation helpers (unit-testable on JVM).
 */
object DashboardPagesLogic {
    fun encodePages(pages: List<DashboardPage>): String {
        val arr = JSONArray()
        for (page in pages) {
            val wArr = JSONArray()
            page.widgets.forEach { wArr.put(it.name) }
            arr.put(
                JSONObject().apply {
                    put("id", page.id)
                    put("title", page.title)
                    put("widgets", wArr)
                },
            )
        }
        return arr.toString()
    }

    fun decodePages(raw: String): List<DashboardPage> {
        if (raw.isBlank()) return DefaultDashboardPages.createDefaults()
        return runCatching {
            val arr = JSONArray(raw)
            val result = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val wArr = obj.optJSONArray("widgets") ?: JSONArray()
                    val widgets = buildList {
                        for (j in 0 until wArr.length()) {
                            val name = wArr.optString(j)
                            HubWidgetType.entries.firstOrNull { it.name == name }?.let { add(it) }
                        }
                    }
                    add(
                        DashboardPage(
                            id = obj.optString("id").ifBlank { "page_$i" },
                            title = obj.optString("title").ifBlank { "Page ${i + 1}" },
                            widgets = widgets.ifEmpty { listOf(HubWidgetType.CLOCK_HERO) },
                        ),
                    )
                }
            }
            result.ifEmpty { DefaultDashboardPages.createDefaults() }
        }.getOrElse { DefaultDashboardPages.createDefaults() }
    }

    fun toggleWidget(page: DashboardPage, widget: HubWidgetType): DashboardPage {
        val next = if (widget in page.widgets) {
            if (page.widgets.size <= 1) page.widgets else page.widgets.filterNot { it == widget }
        } else {
            page.widgets + widget
        }
        return page.copy(widgets = next)
    }

    fun moveWidget(page: DashboardPage, widget: HubWidgetType, delta: Int): DashboardPage {
        val idx = page.widgets.indexOf(widget)
        if (idx == -1) return page
        val target = (idx + delta).coerceIn(0, page.widgets.lastIndex)
        if (target == idx) return page
        val list = page.widgets.toMutableList()
        val item = list.removeAt(idx)
        list.add(target, item)
        return page.copy(widgets = list)
    }
}

class DashboardPagesRepository(private val context: Context) {
    private val pagesJsonKey = stringPreferencesKey("dashboard_pages_v3")

    val pages: Flow<List<DashboardPage>> = context.dashboardPagesStore.data.map { prefs ->
        DashboardPagesLogic.decodePages(prefs[pagesJsonKey].orEmpty())
    }

    suspend fun updatePage(updated: DashboardPage) {
        context.dashboardPagesStore.edit { editable ->
            val current = DashboardPagesLogic.decodePages(editable[pagesJsonKey].orEmpty())
            val next = current.map { if (it.id == updated.id) updated else it }
            editable[pagesJsonKey] = DashboardPagesLogic.encodePages(next)
        }
    }

    /**
     * Keeps the primary Home page (`page_home`) in sync with Settings widget toggles
     * (Weather, Calendar, Tasks, Now Playing).
     */
    suspend fun setHomePageWidgetEnabled(widget: HubWidgetType, enabled: Boolean) {
        context.dashboardPagesStore.edit { editable ->
            val current = DashboardPagesLogic.decodePages(editable[pagesJsonKey].orEmpty())
            val next = current.mapIndexed { idx, page ->
                if (page.id == "page_home" || idx == 0) {
                    val base = if (HubWidgetType.CLOCK_HERO in page.widgets) {
                        page.widgets
                    } else {
                        listOf(HubWidgetType.CLOCK_HERO) + page.widgets
                    }
                    val updatedWidgets = if (enabled) {
                        if (widget in base) base else base + widget
                    } else {
                        base.filterNot { it == widget }.ifEmpty { listOf(HubWidgetType.CLOCK_HERO) }
                    }
                    page.copy(widgets = updatedWidgets)
                } else {
                    page
                }
            }
            editable[pagesJsonKey] = DashboardPagesLogic.encodePages(next)
        }
    }

    /**
     * Switches the primary Home page to Pure Clock-Only (centered hero clock).
     */
    suspend fun setHomePageClockOnly() {
        context.dashboardPagesStore.edit { editable ->
            val current = DashboardPagesLogic.decodePages(editable[pagesJsonKey].orEmpty())
            val next = current.mapIndexed { idx, page ->
                if (page.id == "page_home" || idx == 0) {
                    page.copy(widgets = listOf(HubWidgetType.CLOCK_HERO))
                } else {
                    page
                }
            }
            editable[pagesJsonKey] = DashboardPagesLogic.encodePages(next)
        }
    }

    /**
     * Restores the primary Home page to the default Clock + Weather + Calendar layout.
     */
    suspend fun restoreHomePageDefaultWidgets() {
        context.dashboardPagesStore.edit { editable ->
            val current = DashboardPagesLogic.decodePages(editable[pagesJsonKey].orEmpty())
            val next = current.mapIndexed { idx, page ->
                if (page.id == "page_home" || idx == 0) {
                    page.copy(
                        widgets = listOf(
                            HubWidgetType.CLOCK_HERO,
                            HubWidgetType.WEATHER,
                            HubWidgetType.NOW_PLAYING_COMPACT,
                            HubWidgetType.GOOGLE_CALENDAR,
                        ),
                    )
                } else {
                    page
                }
            }
            editable[pagesJsonKey] = DashboardPagesLogic.encodePages(next)
        }
    }

    suspend fun addPage(title: String, initialWidgets: List<HubWidgetType>): DashboardPage {
        val created = DashboardPage(
            id = "page_${UUID.randomUUID().toString().take(8)}",
            title = title.trim().ifEmpty { "Custom" },
            widgets = initialWidgets.ifEmpty {
                listOf(HubWidgetType.NOW_PLAYING_COMPACT, HubWidgetType.SMART_HOME_TILES)
            },
        )
        context.dashboardPagesStore.edit { editable ->
            val current = DashboardPagesLogic.decodePages(editable[pagesJsonKey].orEmpty())
            editable[pagesJsonKey] = DashboardPagesLogic.encodePages(current + created)
        }
        return created
    }

    suspend fun deletePage(pageId: String) {
        context.dashboardPagesStore.edit { editable ->
            val current = DashboardPagesLogic.decodePages(editable[pagesJsonKey].orEmpty())
            if (current.size <= 1) return@edit
            val next = current.filterNot { it.id == pageId }
            editable[pagesJsonKey] = DashboardPagesLogic.encodePages(next)
        }
    }

    suspend fun resetDefaults() {
        context.dashboardPagesStore.edit { editable ->
            editable[pagesJsonKey] = DashboardPagesLogic.encodePages(DefaultDashboardPages.createDefaults())
        }
    }
}
