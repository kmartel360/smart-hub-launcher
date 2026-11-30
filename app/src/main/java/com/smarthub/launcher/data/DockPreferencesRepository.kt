package com.smarthub.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smarthub.launcher.data.model.InstalledApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dockDataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_hub_dock_prefs")

class DockPreferencesRepository(private val context: Context) {
    private val dockKeysPref = stringPreferencesKey("dock_pinned_component_keys")
    private val dockInitializedPref = booleanPreferencesKey("dock_initialized")

    val pinnedComponentKeys: Flow<List<String>> = context.dockDataStore.data.map { prefs ->
        decodeKeys(prefs[dockKeysPref].orEmpty()).take(LauncherLogic.MAX_QUICK_APPS)
    }

    suspend fun initializeDefaultsIfNeeded(installedApps: List<InstalledApp>) {
        if (installedApps.isEmpty()) return
        val prefs = context.dockDataStore.data.first()
        if (prefs[dockInitializedPref] == true) return

        val defaults = LauncherLogic.selectDefaultQuickAppKeys(installedApps)
        context.dockDataStore.edit { editable ->
            editable[dockKeysPref] = encodeKeys(defaults)
            editable[dockInitializedPref] = true
        }
    }

    suspend fun pinApp(componentKey: String) {
        context.dockDataStore.edit { editable ->
            val current = decodeKeys(editable[dockKeysPref].orEmpty()).take(LauncherLogic.MAX_QUICK_APPS)
            val updated = LauncherLogic.pinApp(current, componentKey, LauncherLogic.MAX_QUICK_APPS)
            editable[dockKeysPref] = encodeKeys(updated)
            editable[dockInitializedPref] = true
        }
    }

    suspend fun unpinApp(componentKey: String) {
        context.dockDataStore.edit { editable ->
            val current = decodeKeys(editable[dockKeysPref].orEmpty()).take(LauncherLogic.MAX_QUICK_APPS)
            val updated = LauncherLogic.unpinApp(current, componentKey)
            editable[dockKeysPref] = encodeKeys(updated)
            editable[dockInitializedPref] = true
        }
    }

    suspend fun moveApp(componentKey: String, delta: Int) {
        context.dockDataStore.edit { editable ->
            val current = decodeKeys(editable[dockKeysPref].orEmpty()).take(LauncherLogic.MAX_QUICK_APPS)
            val updated = LauncherLogic.moveApp(current, componentKey, delta)
            editable[dockKeysPref] = encodeKeys(updated)
            editable[dockInitializedPref] = true
        }
    }

    suspend fun replaceQuickApps(keys: List<String>) {
        val trimmed = keys.distinct().take(LauncherLogic.MAX_QUICK_APPS)
        context.dockDataStore.edit { editable ->
            editable[dockKeysPref] = encodeKeys(trimmed)
            editable[dockInitializedPref] = true
        }
    }

    private fun encodeKeys(keys: List<String>): String = keys.joinToString(separator = "|")

    private fun decodeKeys(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.split("|").filter { it.isNotBlank() }
    }
}
