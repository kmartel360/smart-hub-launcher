package com.smarthub.launcher.data

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import com.smarthub.launcher.data.model.InstalledApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Android 15+ launcher repository powered by [LauncherApps] (multi-profile aware)
 * and [RoleManager] (`ROLE_HOME`).
 */
class AppsRepository(
    private val context: Context,
    private val appScope: CoroutineScope,
) {
    private val launcherApps: LauncherApps = context.getSystemService(LauncherApps::class.java)
    private val roleManager: RoleManager = context.getSystemService(RoleManager::class.java)

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private val _isDefaultHome = MutableStateFlow(false)
    val isDefaultHome: StateFlow<Boolean> = _isDefaultHome.asStateFlow()

    private val launcherAppsCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackageAdded(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackageChanged(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            refreshApps()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            refreshApps()
    }

    init {
        launcherApps.registerCallback(launcherAppsCallback, Handler(Looper.getMainLooper()))
        refreshApps()
        refreshDefaultHomeStatus()
    }

    fun refreshApps() {
        appScope.launch {
            val loaded = withContext(Dispatchers.IO) { queryLauncherApps() }
            _apps.value = loaded
        }
    }

    fun refreshDefaultHomeStatus() {
        _isDefaultHome.value = roleManager.isRoleHeld(RoleManager.ROLE_HOME)
    }

    /**
     * Returns an intent to request [RoleManager.ROLE_HOME] directly on Android 15+,
     * falling back to system Home settings if the role prompt is unavailable.
     */
    fun createRequestHomeRoleIntent(): Intent {
        return if (roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
        ) {
            roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
        } else {
            Intent(Settings.ACTION_HOME_SETTINGS)
        }
    }

    private fun queryLauncherApps(): List<InstalledApp> {
        val selfPackage = context.packageName
        val profiles = launcherApps.profiles.ifEmpty { listOf(Process.myUserHandle()) }
        val results = mutableListOf<InstalledApp>()

        for (profile in profiles) {
            val activityList = runCatching { launcherApps.getActivityList(null, profile) }
                .getOrDefault(emptyList())

            for (info in activityList) {
                val component = info.componentName
                if (component.packageName == selfPackage) continue

                results.add(
                    InstalledApp(
                        packageName = component.packageName,
                        activityName = component.className,
                        label = info.label?.toString()?.trim()?.ifEmpty { component.packageName }
                            ?: component.packageName,
                        icon = runCatching { info.getBadgedIcon(0) }.getOrNull(),
                        userHandle = info.user,
                    ),
                )
            }
        }

        return results
            .distinctBy { it.componentKey }
            .sortedBy { it.label.lowercase() }
    }

    fun launchApp(app: InstalledApp): Boolean {
        val component = ComponentName(app.packageName, app.activityName)
        val user = app.userHandle ?: Process.myUserHandle()
        return runCatching {
            launcherApps.startMainActivity(component, user, null, null)
            true
        }.getOrElse {
            val fallback = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (fallback != null) {
                runCatching {
                    context.startActivity(fallback)
                    true
                }.getOrDefault(false)
            } else {
                false
            }
        }
    }

    fun openAppInfo(app: InstalledApp) {
        val component = ComponentName(app.packageName, app.activityName)
        val user = app.userHandle ?: Process.myUserHandle()
        runCatching {
            launcherApps.startAppDetailsActivity(component, user, null, null)
        }.onFailure {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", app.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun openSystemSettings() {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * Opens Android App Info for Smart Hub Launcher itself so sideloaded Android 15 users can
     * tap the top-right menu (⋮) -> "Allow restricted settings" to unlock Notification Access.
     */
    fun openOwnAppInfo() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun launchCustomIntent(intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchGeminiApp(): Boolean {
        val candidates = listOf(
            "com.google.android.apps.bard",
            "com.google.android.googlequicksearchbox",
        )
        for (pkg in candidates) {
            val launch = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launch != null && runCatching { context.startActivity(launch); true }.getOrDefault(false)) {
                return true
            }
        }
        return launchVoiceAssist()
    }

    fun launchVoiceAssist(): Boolean {
        val voiceIntent = Intent(Intent.ACTION_VOICE_COMMAND).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(voiceIntent); true }.getOrDefault(false)) {
            return true
        }
        val assistIntent = Intent(Intent.ACTION_ASSIST).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(assistIntent); true }.getOrDefault(false)
    }
}
