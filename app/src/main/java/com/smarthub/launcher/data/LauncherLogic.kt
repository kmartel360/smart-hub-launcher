package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.InstalledApp

/**
 * Pure business logic for the 5-app Quick Access list and App Drawer filtering.
 */
object LauncherLogic {
    const val MAX_QUICK_APPS = 5

    private val preferredDefaultPackages = listOf(
        "com.android.chrome",
        "com.google.android.youtube",
        "com.spotify.music",
        "com.google.android.apps.youtube.music",
        "com.google.android.calendar",
        "com.google.android.deskclock",
        "com.android.deskclock",
        "com.android.settings",
    )

    fun selectDefaultQuickAppKeys(apps: List<InstalledApp>, maxCount: Int = MAX_QUICK_APPS): List<String> {
        if (apps.isEmpty()) return emptyList()
        val selected = mutableListOf<String>()
        val byPackage = apps.associateBy { it.packageName }

        for (pkg in preferredDefaultPackages) {
            if (selected.size >= maxCount) break
            byPackage[pkg]?.let { selected.add(it.componentKey) }
        }

        if (selected.size < maxCount) {
            for (app in apps) {
                if (selected.size >= maxCount) break
                if (app.componentKey !in selected) {
                    selected.add(app.componentKey)
                }
            }
        }
        return selected
    }

    fun pinApp(
        currentKeys: List<String>,
        componentKey: String,
        maxCount: Int = MAX_QUICK_APPS,
    ): List<String> {
        if (componentKey in currentKeys) return currentKeys
        if (currentKeys.size >= maxCount) return currentKeys
        return currentKeys + componentKey
    }

    fun unpinApp(currentKeys: List<String>, componentKey: String): List<String> {
        return currentKeys.filterNot { it == componentKey }
    }

    fun moveApp(currentKeys: List<String>, componentKey: String, delta: Int): List<String> {
        val index = currentKeys.indexOf(componentKey)
        if (index == -1) return currentKeys
        val targetIndex = (index + delta).coerceIn(0, currentKeys.lastIndex)
        if (targetIndex == index) return currentKeys
        val mutable = currentKeys.toMutableList()
        val item = mutable.removeAt(index)
        mutable.add(targetIndex, item)
        return mutable
    }

    fun filterApps(apps: List<InstalledApp>, query: String): List<InstalledApp> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return apps
        return apps.filter { app ->
            app.label.contains(normalized, ignoreCase = true) ||
                app.packageName.contains(normalized, ignoreCase = true)
        }
    }
}
