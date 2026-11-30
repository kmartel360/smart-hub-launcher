package com.smarthub.launcher.ambient

import android.content.Intent
import android.service.dreams.DreamService
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.smarthub.launcher.MainActivity
import com.smarthub.launcher.SmartHubApplication
import com.smarthub.launcher.data.model.HubSettings
import com.smarthub.launcher.ui.GlanceDataState
import com.smarthub.launcher.ui.ambient.AmbientDisplayScreen
import com.smarthub.launcher.ui.components.QuickAppsCornerOverlay
import com.smarthub.launcher.ui.theme.SmartHubTheme
import com.smarthub.launcher.ui.theme.resolveHubVisualStyle
import kotlinx.coroutines.launch

/**
 * Native Android 15 interactive Screen Saver (DreamService) so Smart Hub Ambient Mode
 * automatically launches when the Lenovo Tab Plus is docked or charging, while keeping the
 * bottom-left Quick Access Apps button + More Apps drawer accessible at all times.
 */
class SmartHubDreamService : DreamService() {

    private var lifecycleOwner: DreamComposeLifecycleOwner? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        isScreenBright = true

        val app = application as SmartHubApplication
        val owner = DreamComposeLifecycleOwner().also {
            it.performRestore()
            it.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        }
        lifecycleOwner = owner

        window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(owner)
            decor.setViewTreeViewModelStoreOwner(owner)
            decor.setViewTreeSavedStateRegistryOwner(owner)
        }

        val composeView = ComposeView(this).apply {
            setContent {
                val status by app.systemStatusMonitor.status.collectAsState()
                val settings by app.hubSettingsRepository.settings.collectAsState(initial = HubSettings())
                val weather by app.weatherRepository.weather.collectAsState()
                val weatherError by app.weatherRepository.errorMessage.collectAsState()
                val calendarEvents by app.calendarRepository.events.collectAsState()
                val hasCalPerm by app.calendarRepository.hasPermission.collectAsState()
                val tasks by app.tasksStore.tasks.collectAsState(initial = emptyList())
                val nextAlarm by app.timerAlarmRepository.nextAlarmText.collectAsState()
                val activeTimers by app.timerAlarmRepository.activeTimers.collectAsState()
                val nowElapsed by app.timerAlarmRepository.nowElapsedMillis.collectAsState()
                val lux by app.ambientLightMonitor.lux.collectAsState()
                val media by app.mediaRepository.state.collectAsState()
                val lyrics by app.lyricsRepository.lyricsState.collectAsState()
                val allApps by app.appsRepository.apps.collectAsState()
                val pinnedKeys by app.dockPreferencesRepository.pinnedComponentKeys.collectAsState(initial = emptyList())

                val quickApps = remember(allApps, pinnedKeys) {
                    val byKey = allApps.associateBy { it.componentKey }
                    pinnedKeys.mapNotNull { byKey[it] }
                }

                var isQuickMenuOpen by remember { mutableStateOf(false) }
                var showLyrics by remember { mutableStateOf(false) }

                val activeSession = media.activeSession
                androidx.compose.runtime.LaunchedEffect(activeSession?.trackKey, showLyrics) {
                    if (showLyrics && activeSession != null) {
                        app.lyricsRepository.loadLyricsFor(activeSession)
                    }
                }

                val glance = GlanceDataState(
                    settings = settings,
                    weather = weather,
                    weatherError = weatherError,
                    calendarEvents = calendarEvents,
                    hasCalendarPermission = hasCalPerm,
                    tasks = tasks,
                    nextAlarmText = nextAlarm,
                    activeTimers = activeTimers,
                    nowElapsedMillis = nowElapsed,
                    ambientLux = lux,
                    media = media,
                    lyrics = lyrics,
                )

                val style = resolveHubVisualStyle(
                    settings = settings,
                    weatherCondition = weather?.condition,
                    ambientLux = lux,
                    allowAutoNightDim = true,
                )

                SmartHubTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AmbientDisplayScreen(
                            status = status,
                            glance = glance,
                            showMusicLyrics = showLyrics,
                            onWake = { finish() },
                            onOpenSettings = null,
                            onOpenGeminiOverlay = {
                                val geminiIntent = Intent(this@SmartHubDreamService, MainActivity::class.java).apply {
                                    putExtra(MainActivity.EXTRA_OPEN_GEMINI, true)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                startActivity(geminiIntent)
                                finish()
                            },
                            onLaunchVoiceAssist = {
                                app.appsRepository.launchVoiceAssist()
                                finish()
                            },
                            onToggleTask = { id ->
                                app.applicationScope.launch { app.tasksStore.toggleTask(id) }
                            },
                            onToggleMusicLyrics = { showLyrics = !showLyrics },
                            onSelectMusicUpNext = { showLyrics = false },
                            onSelectMusicLyrics = { showLyrics = true },
                            onRetryLyrics = {
                                activeSession?.let { s ->
                                    app.applicationScope.launch { app.lyricsRepository.loadLyricsFor(s, forceRefresh = true) }
                                }
                            },
                            onToggleMediaPlayPause = app.mediaRepository::togglePlayPause,
                            onSkipMediaPrevious = app.mediaRepository::skipPrevious,
                            onSkipMediaNext = app.mediaRepository::skipNext,
                            onSeekMediaTo = app.mediaRepository::seekTo,
                            onSkipToQueueItem = app.mediaRepository::skipToQueueItem,
                            onSwitchMediaSession = app.mediaRepository::selectNextSession,
                            onMediaVolumeChange = app.mediaRepository::setMediaVolumePercent,
                            onOpenActiveMediaApp = {
                                app.mediaRepository.openActiveMediaApp()
                                finish()
                            },
                            onLaunchSpotify = {
                                app.mediaRepository.launchSpotify()
                                finish()
                            },
                            onLaunchYouTubeMusic = {
                                app.mediaRepository.launchYouTubeMusic()
                                finish()
                            },
                            onGrantNotificationAccess = {
                                startActivity(
                                    app.mediaRepository.createNotificationAccessIntent()
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                                finish()
                            },
                        )

                        QuickAppsCornerOverlay(
                            quickApps = quickApps,
                            totalAppCount = allApps.size,
                            isMenuOpen = isQuickMenuOpen,
                            style = style,
                            subtleTrigger = true,
                            onToggleMenu = { isQuickMenuOpen = !isQuickMenuOpen },
                            onDismissMenu = { isQuickMenuOpen = false },
                            onLaunchApp = { selected ->
                                isQuickMenuOpen = false
                                app.appsRepository.launchApp(selected)
                                finish()
                            },
                            onLongPressApp = null,
                            onOpenMoreApps = {
                                isQuickMenuOpen = false
                                val drawerIntent = Intent(this@SmartHubDreamService, MainActivity::class.java).apply {
                                    putExtra(MainActivity.EXTRA_OPEN_DRAWER, true)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                startActivity(drawerIntent)
                                finish()
                            },
                            onOpenPicker = null,
                        )
                    }
                }
            }
        }
        setContentView(composeView)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        val app = application as SmartHubApplication
        app.ambientLightMonitor.start()
        app.timerAlarmRepository.refreshNextAlarm()
        app.mediaRepository.refreshAccessAndSessions()
        app.applicationScope.launch { app.calendarRepository.refreshUpcomingEvents() }
        lifecycleOwner?.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleOwner?.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onDreamingStopped() {
        lifecycleOwner?.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleOwner?.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        (application as SmartHubApplication).ambientLightMonitor.stop()
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        lifecycleOwner?.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        lifecycleOwner?.clear()
        lifecycleOwner = null
        super.onDetachedFromWindow()
    }

    private class DreamComposeLifecycleOwner :
        LifecycleOwner,
        ViewModelStoreOwner,
        SavedStateRegistryOwner {

        private val lifecycleRegistry = LifecycleRegistry(this)
        private val store = ViewModelStore()
        private val savedStateController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val viewModelStore: ViewModelStore get() = store
        override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

        fun performRestore() {
            savedStateController.performRestore(null)
        }

        fun handleLifecycleEvent(event: Lifecycle.Event) {
            lifecycleRegistry.handleLifecycleEvent(event)
        }

        fun clear() {
            store.clear()
        }
    }
}
