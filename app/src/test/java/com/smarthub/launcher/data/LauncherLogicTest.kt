package com.smarthub.launcher.data

import com.smarthub.launcher.data.model.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherLogicTest {

    private fun app(pkg: String, label: String) = InstalledApp(
        packageName = pkg,
        activityName = "$pkg.MainActivity",
        label = label,
        icon = null,
    )

    @Test
    fun selectDefaultQuickAppKeys_prefersKnownAppsAndFillsRemaining() {
        val installed = listOf(
            app("com.example.alpha", "Alpha"),
            app("com.android.chrome", "Chrome"),
            app("com.spotify.music", "Spotify"),
            app("com.example.beta", "Beta"),
        )

        val selected = LauncherLogic.selectDefaultQuickAppKeys(installed, maxCount = 3)
        assertEquals(
            listOf(
                "com.android.chrome/com.android.chrome.MainActivity",
                "com.spotify.music/com.spotify.music.MainActivity",
                "com.example.alpha/com.example.alpha.MainActivity",
            ),
            selected,
        )
        assertEquals(5, LauncherLogic.MAX_QUICK_APPS)
    }

    @Test
    fun pinAndUnpin_respectsDeduplicationAndMaxCap() {
        val initial = listOf("a/A", "b/B")
        assertEquals(listOf("a/A", "b/B"), LauncherLogic.pinApp(initial, "a/A", maxCount = 3))
        assertEquals(listOf("a/A", "b/B", "c/C"), LauncherLogic.pinApp(initial, "c/C", maxCount = 3))
        assertEquals(
            listOf("a/A", "b/B", "c/C"),
            LauncherLogic.pinApp(listOf("a/A", "b/B", "c/C"), "d/D", maxCount = 3),
        )
        assertEquals(listOf("a/A", "c/C"), LauncherLogic.unpinApp(listOf("a/A", "b/B", "c/C"), "b/B"))
    }

    @Test
    fun moveApp_reordersWithinBounds() {
        val keys = listOf("a/A", "b/B", "c/C")
        assertEquals(listOf("b/B", "a/A", "c/C"), LauncherLogic.moveApp(keys, "b/B", -1))
        assertEquals(listOf("a/A", "c/C", "b/B"), LauncherLogic.moveApp(keys, "b/B", +1))
        assertEquals(keys, LauncherLogic.moveApp(keys, "a/A", -1))
        assertEquals(keys, LauncherLogic.moveApp(keys, "c/C", +1))
    }

    @Test
    fun filterApps_matchesLabelAndPackageCaseInsensitively() {
        val apps = listOf(
            app("com.spotify.music", "Spotify"),
            app("com.google.android.youtube", "YouTube"),
            app("com.android.settings", "Settings"),
        )
        assertEquals(listOf("Spotify"), LauncherLogic.filterApps(apps, "spot").map { it.label })
        assertEquals(listOf("YouTube"), LauncherLogic.filterApps(apps, "GOOGLE").map { it.label })
        assertEquals(3, LauncherLogic.filterApps(apps, "   ").size)
    }
}
