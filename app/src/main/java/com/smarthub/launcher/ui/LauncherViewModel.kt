package com.smarthub.launcher.ui

import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smarthub.launcher.data.AmbientLightMonitor
import com.smarthub.launcher.data.AppUpdateRepository
import com.smarthub.launcher.data.AppsRepository
import com.smarthub.launcher.data.CalendarRepository
import com.smarthub.launcher.data.DashboardPagesRepository
import com.smarthub.launcher.data.DockPreferencesRepository
import com.smarthub.launcher.data.GeminiAssistantRepository
import com.smarthub.launcher.data.GeminiProtocol
import com.smarthub.launcher.data.GoogleAccountRepository
import com.smarthub.launcher.data.GoogleAuthBeginResult
import com.smarthub.launcher.data.HubSettingsRepository
import com.smarthub.launcher.data.LauncherLogic
import com.smarthub.launcher.data.LocalVoiceCommand
import com.smarthub.launcher.data.LocalVoiceCommandParser
import com.smarthub.launcher.data.LyricsRepository
import com.smarthub.launcher.data.MediaRepository
import com.smarthub.launcher.data.PlaylistsLogic
import com.smarthub.launcher.data.PlaylistsRepository
import com.smarthub.launcher.data.SmartHomeRepository
import com.smarthub.launcher.data.SmartHubToolExecutor
import com.smarthub.launcher.data.SpotifyConnectRepository
import com.smarthub.launcher.data.SystemStatusMonitor
import com.smarthub.launcher.data.TasksStore
import com.smarthub.launcher.data.TimerAlarmRepository
import com.smarthub.launcher.data.WeatherMapper
import com.smarthub.launcher.data.WeatherRepository
import com.smarthub.launcher.data.model.ActiveTimerItem
import com.smarthub.launcher.data.model.AppUpdateState
import com.smarthub.launcher.data.model.CalendarEventItem
import com.smarthub.launcher.data.model.CitySearchResult
import com.smarthub.launcher.data.model.DashboardPage
import com.smarthub.launcher.data.model.DefaultDashboardPages
import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.GeminiModelOption
import com.smarthub.launcher.data.model.GeminiUiState
import com.smarthub.launcher.data.model.GoogleAccountState
import com.smarthub.launcher.data.model.HubPlaylistItem
import com.smarthub.launcher.data.model.HubSettings
import com.smarthub.launcher.data.model.HubTaskItem
import com.smarthub.launcher.data.model.HubWidgetType
import com.smarthub.launcher.data.model.InstalledApp
import com.smarthub.launcher.data.model.LastPlayedLocalTrack
import com.smarthub.launcher.data.model.LyricsState
import com.smarthub.launcher.data.model.MediaPlaybackState
import com.smarthub.launcher.data.model.MediaSourceApp
import com.smarthub.launcher.data.model.SmartHomeDevice
import com.smarthub.launcher.data.model.SmartHomeProvider
import com.smarthub.launcher.data.model.SmartHomeState
import com.smarthub.launcher.data.model.SpotifyConnectState
import com.smarthub.launcher.data.model.SpotifyRemoteTrack
import com.smarthub.launcher.data.model.SystemStatus
import com.smarthub.launcher.data.model.WakeWordState
import com.smarthub.launcher.data.model.WeatherSnapshot
import com.smarthub.launcher.data.model.YouTubePlaylistTrack
import com.smarthub.launcher.voice.SmartHubVoiceEngine
import com.smarthub.launcher.voice.WakeWordEngine
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GlanceDataState(
    val settings: HubSettings = HubSettings(),
    val weather: WeatherSnapshot? = null,
    val weatherLoading: Boolean = false,
    val weatherError: String? = null,
    val calendarEvents: List<CalendarEventItem> = emptyList(),
    val hasCalendarPermission: Boolean = false,
    val tasks: List<HubTaskItem> = emptyList(),
    val nextAlarmText: String? = null,
    val activeTimers: List<ActiveTimerItem> = emptyList(),
    val nowElapsedMillis: Long = 0L,
    val ambientLux: Float? = null,
    val media: MediaPlaybackState = MediaPlaybackState(),
    val lyrics: LyricsState = LyricsState.Idle,
    val spotifyConnect: SpotifyConnectState = SpotifyConnectState(),
    val googleAccount: GoogleAccountState = GoogleAccountState(),
    val customPlaylists: List<HubPlaylistItem> = emptyList(),
    val smartHome: SmartHomeState = SmartHomeState(),
    val gemini: GeminiUiState = GeminiUiState(),
    val appUpdate: AppUpdateState = AppUpdateState(),
    val wakeWord: WakeWordState = WakeWordState(),
)

enum class GeminiDisplayMode {
    HIDDEN,
    INLINE,
    FULL_CANVAS,
}

data class LauncherUiState(
    val systemStatus: SystemStatus = SystemStatus(),
    val pages: List<DashboardPage> = DefaultDashboardPages.createDefaults(),
    val editingPageId: String? = null,
    val allApps: List<InstalledApp> = emptyList(),
    val filteredApps: List<InstalledApp> = emptyList(),
    val dockApps: List<InstalledApp> = emptyList(),
    val pinnedKeyOrder: List<String> = emptyList(),
    val pinnedKeys: Set<String> = emptySet(),
    val isDefaultHome: Boolean = false,
    val isDrawerOpen: Boolean = false,
    val isEditingDock: Boolean = false,
    val isQuickAppsMenuOpen: Boolean = false,
    val isQuickAppsPickerOpen: Boolean = false,
    val isAmbientModeOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isGeminiOverlayOpen: Boolean = false,
    val geminiDisplayMode: GeminiDisplayMode = GeminiDisplayMode.HIDDEN,
    val isGeminiPinned: Boolean = false,
    val isGeminiTyping: Boolean = false,
    val showMusicLyrics: Boolean = false,
    val showMusicSourcesDashboard: Boolean = false,
    val showHomeDashboardWhilePlaying: Boolean = false,
    val requestedMusicPageTick: Int = 0,
    val searchQuery: String = "",
    val citySearchQuery: String = "",
    val citySearchResults: List<CitySearchResult> = emptyList(),
    val isSearchingCities: Boolean = false,
    val selectedApp: InstalledApp? = null,
    val feedbackMessage: String? = null,
    val glance: GlanceDataState = GlanceDataState(),
)

private data class LocalInteractionState(
    val editingPageId: String? = null,
    val isDrawerOpen: Boolean = false,
    val isEditingDock: Boolean = false,
    val isQuickAppsMenuOpen: Boolean = false,
    val isQuickAppsPickerOpen: Boolean = false,
    val isAmbientModeOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val geminiDisplayMode: GeminiDisplayMode = GeminiDisplayMode.HIDDEN,
    val isGeminiPinned: Boolean = false,
    val isGeminiTyping: Boolean = false,
    val showMusicLyrics: Boolean = false,
    val showMusicSourcesDashboard: Boolean = false,
    val showHomeDashboardWhilePlaying: Boolean = false,
    val requestedMusicPageTick: Int = 0,
    val searchQuery: String = "",
    val citySearchQuery: String = "",
    val citySearchResults: List<CitySearchResult> = emptyList(),
    val isSearchingCities: Boolean = false,
    val selectedApp: InstalledApp? = null,
    val feedbackMessage: String? = null,
)

class LauncherViewModel(
    private val appsRepository: AppsRepository,
    private val dockPreferencesRepository: DockPreferencesRepository,
    private val hubSettingsRepository: HubSettingsRepository,
    systemStatusMonitor: SystemStatusMonitor,
    private val weatherRepository: WeatherRepository,
    private val calendarRepository: CalendarRepository,
    private val tasksStore: TasksStore,
    private val timerAlarmRepository: TimerAlarmRepository,
    private val ambientLightMonitor: AmbientLightMonitor,
    private val mediaRepository: MediaRepository,
    private val lyricsRepository: LyricsRepository,
    private val spotifyConnectRepository: SpotifyConnectRepository,
    private val googleAccountRepository: GoogleAccountRepository,
    private val playlistsRepository: PlaylistsRepository,
    private val smartHomeRepository: SmartHomeRepository,
    private val dashboardPagesRepository: DashboardPagesRepository,
    private val geminiAssistantRepository: GeminiAssistantRepository,
    private val appUpdateRepository: AppUpdateRepository,
    private val voiceEngine: SmartHubVoiceEngine,
    private val wakeWordEngine: WakeWordEngine,
) : ViewModel() {

    private val localState = MutableStateFlow(LocalInteractionState())
    private val isForegrounded = MutableStateFlow(false)
    private val permissionRefreshTick = MutableStateFlow(0)

    private val weatherCalendarFlow = combine(
        hubSettingsRepository.settings,
        weatherRepository.weather,
        weatherRepository.isLoading,
        weatherRepository.errorMessage,
        calendarRepository.events,
    ) { settings, weather, loading, error, events ->
        GlanceDataState(
            settings = settings,
            weather = weather,
            weatherLoading = loading,
            weatherError = error,
            calendarEvents = events,
        )
    }

    private val glanceStateFlow: StateFlow<GlanceDataState> = combine(
        weatherCalendarFlow,
        calendarRepository.hasPermission,
        tasksStore.tasks,
        combine(
            timerAlarmRepository.nextAlarmText,
            timerAlarmRepository.activeTimers,
            timerAlarmRepository.nowElapsedMillis,
            ambientLightMonitor.lux,
        ) { alarm, timers, nowElapsed, lux ->
            Quad(alarm, timers, nowElapsed, lux)
        },
        combine(
            mediaRepository.state,
            lyricsRepository.lyricsState,
            spotifyConnectRepository.state,
            smartHomeRepository.state,
            combine(
                geminiAssistantRepository.state,
                appUpdateRepository.state,
                wakeWordEngine.state,
                playlistsRepository.customPlaylists,
                googleAccountRepository.state,
            ) { geminiState, updateState, wakeState, customPlaylists, googleState ->
                Quint(geminiState, updateState, wakeState, customPlaylists, googleState)
            },
        ) { mediaState, lyricsState, spotifyState, smartHomeState, extrasQuint ->
            Quint(mediaState, lyricsState, spotifyState, smartHomeState, extrasQuint)
        },
    ) { base, hasCalPerm, localTasks, timing, mediaExtras ->
        val googleState = mediaExtras.fifth.fifth
        val resolvedTasks = if (googleState.isConnected && googleState.googleTasksListId != null) {
            googleState.googleTasks
        } else {
            localTasks
        }
        base.copy(
            hasCalendarPermission = hasCalPerm,
            tasks = resolvedTasks,
            nextAlarmText = timing.first,
            activeTimers = timing.second,
            nowElapsedMillis = timing.third,
            ambientLux = timing.fourth,
            media = mediaExtras.first,
            lyrics = mediaExtras.second,
            spotifyConnect = mediaExtras.third,
            smartHome = mediaExtras.fourth,
            gemini = mediaExtras.fifth.first,
            appUpdate = mediaExtras.fifth.second,
            wakeWord = mediaExtras.fifth.third,
            customPlaylists = mediaExtras.fifth.fourth,
            googleAccount = googleState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = GlanceDataState(),
    )

    val uiState: StateFlow<LauncherUiState> = combine(
        combine(
            systemStatusMonitor.status,
            appsRepository.apps,
            dockPreferencesRepository.pinnedComponentKeys,
            appsRepository.isDefaultHome,
        ) { status, apps, pinnedKeys, isDefaultHome ->
            Quad(status, apps, pinnedKeys, isDefaultHome)
        },
        localState,
        glanceStateFlow,
        dashboardPagesRepository.pages,
    ) { core, interaction, glance, pages ->
        val (status, apps, pinnedKeys, isDefaultHome) = core
        val appByKey = apps.associateBy { it.componentKey }
        val dockApps = pinnedKeys.mapNotNull { appByKey[it] }
        val filtered = LauncherLogic.filterApps(apps, interaction.searchQuery)

        LauncherUiState(
            systemStatus = status,
            pages = pages,
            editingPageId = interaction.editingPageId,
            allApps = apps,
            filteredApps = filtered,
            dockApps = dockApps,
            pinnedKeyOrder = pinnedKeys,
            pinnedKeys = pinnedKeys.toSet(),
            isDefaultHome = isDefaultHome,
            isDrawerOpen = interaction.isDrawerOpen,
            isEditingDock = interaction.isEditingDock,
            isQuickAppsMenuOpen = interaction.isQuickAppsMenuOpen,
            isQuickAppsPickerOpen = interaction.isQuickAppsPickerOpen,
            isAmbientModeOpen = interaction.isAmbientModeOpen,
            isSettingsOpen = interaction.isSettingsOpen,
            isGeminiOverlayOpen = interaction.geminiDisplayMode == GeminiDisplayMode.FULL_CANVAS,
            geminiDisplayMode = interaction.geminiDisplayMode,
            isGeminiPinned = interaction.isGeminiPinned,
            isGeminiTyping = interaction.isGeminiTyping,
            showMusicLyrics = interaction.showMusicLyrics,
            showMusicSourcesDashboard = interaction.showMusicSourcesDashboard,
            showHomeDashboardWhilePlaying = interaction.showHomeDashboardWhilePlaying,
            requestedMusicPageTick = interaction.requestedMusicPageTick,
            searchQuery = interaction.searchQuery,
            citySearchQuery = interaction.citySearchQuery,
            citySearchResults = interaction.citySearchResults,
            isSearchingCities = interaction.isSearchingCities,
            selectedApp = interaction.selectedApp,
            feedbackMessage = interaction.feedbackMessage,
            glance = glance,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = LauncherUiState(),
    )

    init {
        viewModelScope.launch {
            appsRepository.apps.collect { installed ->
                if (installed.isNotEmpty()) {
                    dockPreferencesRepository.initializeDefaultsIfNeeded(installed)
                }
            }
        }

        // Automatically fetch lyrics when track changes while Lyrics view is open
        viewModelScope.launch {
            combine(
                mediaRepository.state,
                localState,
            ) { media, interaction ->
                media.activeSession to interaction.showMusicLyrics
            }.collect { (session, showLyrics) ->
                if (session == null) {
                    localState.update { it.copy(showHomeDashboardWhilePlaying = false) }
                } else if (showLyrics) {
                    lyricsRepository.loadLyricsFor(session)
                }
            }
        }

        // Trigger Smart Hub voice mic automatically whenever the custom wake word is heard
        wakeWordEngine.setOnWakeDetectedListener {
            toggleVoiceListening()
        }

        // Reactive Wake Word coordinator: auto-starts when foregrounded & docked (or always-on),
        // and yields microphone cleanly whenever command mic, TTS speech, or Teaching is active.
        viewModelScope.launch {
            combine(
                isForegrounded,
                systemStatusMonitor.status,
                wakeWordEngine.state,
                geminiAssistantRepository.state,
                permissionRefreshTick,
            ) { foreground, status, wake, gemini, _ ->
                Quad(foreground, status, wake, gemini)
            }.collect { (foreground, status, wake, gemini) ->
                val chargingOk = !wake.onlyWhenCharging || status.isCharging
                val shouldListen = foreground &&
                    wake.enabled &&
                    wake.isModelDownloaded &&
                    chargingOk &&
                    !wake.isTeaching &&
                    !gemini.isListening &&
                    !gemini.isSpeaking &&
                    !gemini.isThinking &&
                    wakeWordEngine.hasAudioPermission()

                if (shouldListen && !wake.isListening) {
                    wakeWordEngine.startListening()
                } else if (!shouldListen && wake.isListening) {
                    val hint = when {
                        !wake.enabled -> "Wake word disabled"
                        !chargingOk -> "Paused (connect charger or disable charging-only)"
                        else -> null
                    }
                    wakeWordEngine.stopListening(hint)
                }
            }
        }
    }

    fun onResumed() {
        isForegrounded.value = true
        permissionRefreshTick.value += 1
        appsRepository.refreshDefaultHomeStatus()
        timerAlarmRepository.refreshNextAlarm()
        mediaRepository.refreshAccessAndSessions()
        ambientLightMonitor.start()
        viewModelScope.launch {
            calendarRepository.refreshUpcomingEvents()
            if (spotifyConnectRepository.state.value.isConnected) {
                spotifyConnectRepository.refreshRemoteState()
            }
            if (googleAccountRepository.state.value.isConnected) {
                googleAccountRepository.syncAll()
            }
        }
    }

    fun onPaused() {
        isForegrounded.value = false
        wakeWordEngine.stopListening()
        ambientLightMonitor.stop()
    }

    fun onPermissionsChanged() {
        permissionRefreshTick.value += 1
        viewModelScope.launch {
            calendarRepository.refreshUpcomingEvents()
            refreshWeatherNow()
        }
    }

    fun openDrawer() {
        localState.update {
            it.copy(
                isDrawerOpen = true,
                isEditingDock = false,
                isQuickAppsMenuOpen = false,
                isQuickAppsPickerOpen = false,
                isAmbientModeOpen = false,
                isSettingsOpen = false,
            )
        }
    }

    fun closeDrawer() {
        localState.update { it.copy(isDrawerOpen = false, searchQuery = "") }
    }

    fun toggleQuickAppsMenu() {
        localState.update { it.copy(isQuickAppsMenuOpen = !it.isQuickAppsMenuOpen) }
    }

    fun closeQuickAppsMenu() {
        localState.update { it.copy(isQuickAppsMenuOpen = false) }
    }

    fun openQuickAppsPicker() {
        localState.update {
            it.copy(
                isQuickAppsPickerOpen = true,
                isQuickAppsMenuOpen = false,
            )
        }
    }

    fun closeQuickAppsPicker() {
        localState.update { it.copy(isQuickAppsPickerOpen = false) }
    }

    fun saveQuickAppsSelection(keys: List<String>) {
        viewModelScope.launch {
            dockPreferencesRepository.replaceQuickApps(keys)
            showFeedback("Updated Quick Apps (${keys.size}/${LauncherLogic.MAX_QUICK_APPS})")
        }
    }

    fun openAmbientMode() {
        localState.update {
            it.copy(
                isAmbientModeOpen = true,
                isDrawerOpen = false,
                isEditingDock = false,
                isQuickAppsMenuOpen = false,
                isQuickAppsPickerOpen = false,
                isSettingsOpen = false,
                selectedApp = null,
            )
        }
    }

    fun exitAmbientMode() {
        localState.update { it.copy(isAmbientModeOpen = false) }
    }

    fun openSettings() {
        localState.update {
            it.copy(
                isSettingsOpen = true,
                isDrawerOpen = false,
                isEditingDock = false,
            )
        }
    }

    fun closeSettings() {
        localState.update {
            it.copy(
                isSettingsOpen = false,
                citySearchQuery = "",
                citySearchResults = emptyList(),
            )
        }
    }

    fun openGeminiOverlay() {
        openGeminiTyping()
    }

    fun openGeminiTyping() {
        localState.update {
            it.copy(
                geminiDisplayMode = if (it.geminiDisplayMode == GeminiDisplayMode.FULL_CANVAS) {
                    GeminiDisplayMode.FULL_CANVAS
                } else {
                    GeminiDisplayMode.INLINE
                },
                isGeminiTyping = true,
                isAmbientModeOpen = false,
                isQuickAppsMenuOpen = false,
                isDrawerOpen = false,
            )
        }
    }

    fun closeGeminiTyping() {
        val g = geminiAssistantRepository.state.value
        val keepInline = g.isListening || g.isThinking || g.isSpeaking || g.messages.isNotEmpty()
        localState.update {
            it.copy(
                isGeminiTyping = false,
                geminiDisplayMode = when {
                    it.geminiDisplayMode == GeminiDisplayMode.FULL_CANVAS -> GeminiDisplayMode.FULL_CANVAS
                    keepInline -> GeminiDisplayMode.INLINE
                    else -> GeminiDisplayMode.HIDDEN
                },
            )
        }
    }

    fun expandGeminiFullCanvas() {
        localState.update {
            it.copy(
                geminiDisplayMode = GeminiDisplayMode.FULL_CANVAS,
                isGeminiPinned = true,
                isGeminiTyping = false,
                isAmbientModeOpen = false,
                isQuickAppsMenuOpen = false,
                isDrawerOpen = false,
            )
        }
    }

    fun collapseGeminiToInline() {
        localState.update {
            it.copy(
                geminiDisplayMode = GeminiDisplayMode.INLINE,
                isGeminiPinned = false,
            )
        }
    }

    fun toggleGeminiPinned() {
        localState.update { it.copy(isGeminiPinned = !it.isGeminiPinned) }
    }

    fun closeGeminiOverlay() {
        voiceEngine.stopListening()
        localState.update {
            it.copy(
                geminiDisplayMode = GeminiDisplayMode.HIDDEN,
                isGeminiPinned = false,
                isGeminiTyping = false,
            )
        }
    }

    fun saveGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            geminiAssistantRepository.saveApiKey(apiKey)
            showFeedback(if (apiKey.isBlank()) "Cleared Gemini API key" else "Saved Gemini API key")
        }
    }

    fun setGeminiModel(model: GeminiModelOption) {
        viewModelScope.launch { geminiAssistantRepository.setModel(model) }
    }

    fun setGeminiSpeakResponses(enabled: Boolean) {
        viewModelScope.launch {
            geminiAssistantRepository.setSpeakResponses(enabled)
            if (!enabled) voiceEngine.stopSpeaking()
        }
    }

    fun setGeminiGoogleSearch(enabled: Boolean) {
        viewModelScope.launch { geminiAssistantRepository.setGoogleSearchEnabled(enabled) }
    }

    fun stopGeminiSpeaking() {
        voiceEngine.stopSpeaking()
    }

    fun resetGeminiChat() {
        voiceEngine.stopSpeaking()
        geminiAssistantRepository.resetConversation()
        localState.update {
            it.copy(
                isGeminiPinned = false,
                geminiDisplayMode = if (it.geminiDisplayMode == GeminiDisplayMode.FULL_CANVAS) {
                    GeminiDisplayMode.FULL_CANVAS
                } else {
                    GeminiDisplayMode.HIDDEN
                },
            )
        }
    }

    fun toggleVoiceListening() {
        if (geminiAssistantRepository.state.value.isListening) {
            voiceEngine.stopListening()
            geminiAssistantRepository.updateVoiceStatus(isListening = false)
            return
        }
        wakeWordEngine.stopListening()
        // Keep everything inline right on the live Smart Hub screen (no modal popup!)
        localState.update {
            it.copy(
                geminiDisplayMode = if (it.geminiDisplayMode == GeminiDisplayMode.FULL_CANVAS) {
                    GeminiDisplayMode.FULL_CANVAS
                } else {
                    GeminiDisplayMode.INLINE
                },
                isGeminiTyping = false,
                isAmbientModeOpen = false,
                isQuickAppsMenuOpen = false,
                isDrawerOpen = false,
            )
        }
        voiceEngine.startListening(
            onPartial = { partial ->
                geminiAssistantRepository.updateVoiceStatus(isListening = true, partial = partial)
            },
            onFinal = { finalText ->
                geminiAssistantRepository.updateVoiceStatus(isListening = false, partial = "")
                handleGeminiCommand(finalText)
            },
            onStateChanged = { listening ->
                geminiAssistantRepository.updateVoiceStatus(
                    isListening = listening,
                    partial = if (listening) geminiAssistantRepository.state.value.partialTranscript else "",
                )
            },
            onError = { msg ->
                showFeedback(msg)
            },
        )
    }

    fun launchGeminiApp() {
        closeGeminiOverlay()
        if (!appsRepository.launchGeminiApp()) {
            showFeedback("Gemini app not installed — install Google Gemini from Play Store")
        }
    }

    fun launchVoiceAssist() {
        toggleVoiceListening()
    }

    private val hubToolExecutor = object : SmartHubToolExecutor {
        override suspend fun executeTool(name: String, args: JSONObject): Pair<String, String> {
            return when (name) {
                "play_music" -> {
                    val query = args.optString("query").trim()
                    val service = args.optString("service", "any").lowercase()
                    val defaultService = uiState.value.glance.settings.defaultMusicService
                    val pkg = when {
                        service.contains("spotify") -> MediaSourceApp.SPOTIFY.packageName
                        service.contains("youtube") -> MediaSourceApp.YOUTUBE_MUSIC.packageName
                        else -> defaultService.packageName
                    }
                    val (ok, label) = playMusicSmartly(query, pkg)
                    JSONObject().put("ok", ok).put("query", query).put("service", label).toString() to
                        "Playing \"$query\" on $label"
                }

                "control_media" -> {
                    val action = args.optString("action").lowercase()
                    when (action) {
                        "play" -> {
                            val snap = uiState.value.glance
                            if (snap.media.activeSession != null) {
                                mediaRepository.togglePlayPause()
                            } else if (snap.settings.defaultMusicService == DefaultMusicService.SPOTIFY &&
                                snap.spotifyConnect.isConnected
                            ) {
                                spotifyConnectRepository.continueOnTablet(
                                    onWakeLocalSpotify = { uri -> mediaRepository.openSpotifyUri(uri) },
                                )
                            } else {
                                mediaRepository.resumeDefaultService(snap.settings.defaultMusicService)
                            }
                        }
                        "pause", "toggle" -> mediaRepository.togglePlayPause()
                        "next" -> mediaRepository.skipNext()
                        "previous" -> mediaRepository.skipPrevious()
                        "volume_up" -> mediaRepository.setMediaVolumePercent(
                            (mediaRepository.state.value.mediaVolumePercent + 12).coerceAtMost(100),
                        )
                        "volume_down" -> mediaRepository.setMediaVolumePercent(
                            (mediaRepository.state.value.mediaVolumePercent - 12).coerceAtLeast(0),
                        )
                        "set_volume" -> {
                            val vol = args.optInt("volume_percent", 50)
                            mediaRepository.setMediaVolumePercent(vol)
                        }
                        "show_lyrics", "lyrics" -> {
                            showLyricsOnMusicPage()
                            return JSONObject().put("ok", true).put("action", "show_lyrics").toString() to
                                "Showing Live Lyrics"
                        }
                        "show_up_next", "hide_lyrics", "up_next" -> {
                            showUpNextOnMusicPage()
                            return JSONObject().put("ok", true).put("action", "show_up_next").toString() to
                                "Showing Up Next"
                        }
                    }
                    JSONObject().put("ok", true).put("action", action).toString() to "Media: $action"
                }

                "set_timer" -> {
                    val mins = args.optInt("minutes", 5).coerceIn(1, 180)
                    val label = args.optString("label").ifBlank { "${mins}m Timer" }
                    timerAlarmRepository.startQuickTimer(label, mins)
                    JSONObject().put("ok", true).put("minutes", mins).put("label", label).toString() to
                        "Timer: ${mins}m ($label)"
                }

                "control_smart_home" -> {
                    val targetName = args.optString("device_name").trim()
                    val action = args.optString("action", "toggle").lowercase()
                    val devices = smartHomeRepository.state.value.devices
                    val match = devices.firstOrNull { it.name.contains(targetName, ignoreCase = true) }
                    if (match == null) {
                        JSONObject().put("ok", false).put("error", "Device '$targetName' not found").toString() to ""
                    } else {
                        when (action) {
                            "set_brightness" -> smartHomeRepository.setLightBrightness(
                                match,
                                args.optInt("brightness_percent", 70),
                            )
                            "warmer" -> smartHomeRepository.adjustClimateTemp(match, +2)
                            "cooler" -> smartHomeRepository.adjustClimateTemp(match, -2)
                            "on" -> if (!match.isOn) smartHomeRepository.toggleDevice(match)
                            "off" -> if (match.isOn) smartHomeRepository.toggleDevice(match)
                            else -> smartHomeRepository.toggleDevice(match)
                        }
                        JSONObject().put("ok", true).put("device", match.name).put("action", action).toString() to
                            "${match.name}: $action"
                    }
                }

                "add_task" -> {
                    val title = args.optString("title").trim()
                    var syncedCloud = false
                    if (title.isNotEmpty()) {
                        if (googleAccountRepository.state.value.isConnected) {
                            syncedCloud = googleAccountRepository.addGoogleTask(title)
                        }
                        if (!syncedCloud) {
                            tasksStore.addTask(title)
                        }
                    }
                    JSONObject()
                        .put("ok", title.isNotEmpty())
                        .put("title", title)
                        .put("synced_to_google_tasks", syncedCloud)
                        .toString() to if (syncedCloud) "Google Tasks: $title" else "Added task: $title"
                }

                "create_calendar_event" -> {
                    val title = args.optString("title").trim()
                    val startIso = args.optString("start_iso").trim()
                    val durationMins = args.optInt("duration_minutes", 60)
                    val description = args.optString("description").trim().takeIf { it.isNotEmpty() }
                    val (ok, msg) = googleAccountRepository.createCalendarEvent(
                        title = title,
                        startIso = startIso,
                        durationMinutes = durationMins,
                        description = description,
                    )
                    if (ok) {
                        calendarRepository.refreshUpcomingEvents()
                    }
                    JSONObject()
                        .put("ok", ok)
                        .put("message", msg)
                        .put("title", title)
                        .put("start_iso", startIso)
                        .toString() to if (ok) "Calendar: $title" else ""
                }

                "check_emails" -> {
                    val query = args.optString("query").ifBlank { "is:unread in:inbox" }
                    val maxResults = args.optInt("max_results", 5).coerceIn(1, 8)
                    if (!googleAccountRepository.state.value.isConnected) {
                        JSONObject()
                            .put("ok", false)
                            .put("error", "Google Account not connected in Smart Hub Settings")
                            .toString() to ""
                    } else {
                        val (ok, emails) = googleAccountRepository.fetchUnreadEmails(maxResults, query)
                        val arr = JSONArray()
                        emails.forEach { email ->
                            arr.put(
                                JSONObject()
                                    .put("sender", email.sender)
                                    .put("subject", email.subject)
                                    .put("snippet", email.snippet)
                                    .put("important", email.isImportant),
                            )
                        }
                        JSONObject()
                            .put("ok", ok)
                            .put("unread_count", googleAccountRepository.state.value.unreadEmailCount)
                            .put("emails", arr)
                            .toString() to "Checked Gmail (${emails.size})"
                    }
                }

                "get_hub_snapshot" -> {
                    val snap = uiState.value.glance
                    val obj = JSONObject()
                    snap.weather?.let { w ->
                        obj.put(
                            "weather",
                            JSONObject()
                                .put("location", w.locationName)
                                .put("temp", WeatherMapper.formatTemperature(w.tempF, snap.settings.useFahrenheit))
                                .put("description", w.description),
                        )
                    }
                    val calArr = JSONArray()
                    snap.calendarEvents.take(5).forEach { ev ->
                        calArr.put(JSONObject().put("title", ev.title).put("all_day", ev.isAllDay))
                    }
                    obj.put("upcoming_calendar_events", calArr)
                    val taskArr = JSONArray()
                    snap.tasks.take(6).forEach { t ->
                        taskArr.put(JSONObject().put("title", t.title).put("done", t.isDone))
                    }
                    obj.put("tasks", taskArr)
                    obj.put("default_music_service", snap.settings.defaultMusicService.displayName)
                    obj.put("google_account_connected", snap.googleAccount.isConnected)
                    obj.put("unread_email_count", snap.googleAccount.unreadEmailCount)
                    val ytPlArr = JSONArray()
                    snap.googleAccount.youtubePlaylists.take(12).forEach { ytPlArr.put(it.name) }
                    obj.put("youtube_music_playlists", ytPlArr)
                    snap.media.activeSession?.let { m ->
                        obj.put(
                            "now_playing",
                            JSONObject()
                                .put("title", m.title)
                                .put("artist", m.artist)
                                .put("source", m.sourceLabel)
                                .put("is_playing", m.isPlaying),
                        )
                    }
                    snap.spotifyConnect.currentOrRecentTrack?.let { remote ->
                        obj.put(
                            "spotify_remote_or_recent",
                            JSONObject()
                                .put("title", remote.title)
                                .put("artist", remote.artist)
                                .put("device", remote.deviceName ?: "Recent history")
                                .put("is_currently_playing", remote.isCurrentlyPlaying),
                        )
                    }
                    val devArr = JSONArray()
                    snap.smartHome.devices.take(10).forEach { d ->
                        devArr.put(JSONObject().put("name", d.name).put("state", d.stateLabel))
                    }
                    obj.put("smart_home_devices", devArr)
                    obj.toString() to "Read Hub Status"
                }

                "open_app" -> {
                    val appName = args.optString("app_name").trim()
                    val match = uiState.value.allApps.firstOrNull {
                        it.label.contains(appName, ignoreCase = true)
                    }
                    val ok = if (match != null) appsRepository.launchApp(match) else false
                    JSONObject().put("ok", ok).put("app", match?.label ?: appName).toString() to
                        if (ok) "Opened ${match?.label}" else ""
                }

                "enter_ambient_mode" -> {
                    openAmbientMode()
                    JSONObject().put("ok", true).toString() to "Ambient Mode"
                }

                else -> JSONObject().put("ok", false).put("error", "Unknown tool: $name").toString() to ""
            }
        }
    }

    fun handleGeminiCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return

        localState.update { it.copy(isGeminiTyping = false) }
        val parsedLocal = LocalVoiceCommandParser.parse(cmd)
        val hasApiKey = geminiAssistantRepository.state.value.config.apiKey.isNotBlank()

        // 1. Instant local commands execute in <50ms both with and without a Gemini API key
        if (parsedLocal != null && parsedLocal.isInstantLocal) {
            if (executeLocalVoiceCommand(cmd, parsedLocal)) return
        }

        // 2. When a Gemini API key is configured, route general & conversational queries to Gemini 4
        if (hasApiKey) {
            localState.update {
                it.copy(
                    geminiDisplayMode = if (it.geminiDisplayMode == GeminiDisplayMode.FULL_CANVAS) {
                        GeminiDisplayMode.FULL_CANVAS
                    } else {
                        GeminiDisplayMode.INLINE
                    },
                )
            }
            viewModelScope.launch {
                val replyText = geminiAssistantRepository.askGemini(cmd, hubToolExecutor)
                if (!replyText.isNullOrBlank() && geminiAssistantRepository.state.value.config.speakResponses) {
                    voiceEngine.speak(GeminiProtocol.stripMarkdownForSpeech(replyText))
                }
            }
            return
        }

        // 3. No-API-key local command fallback (play music, smart home, tasks, open app)
        if (parsedLocal != null && executeLocalVoiceCommand(cmd, parsedLocal)) {
            return
        }

        // 4. General Q&A requires a free Gemini API key — show helpful inline message
        localState.update {
            it.copy(
                geminiDisplayMode = if (it.geminiDisplayMode == GeminiDisplayMode.FULL_CANVAS) {
                    GeminiDisplayMode.FULL_CANVAS
                } else {
                    GeminiDisplayMode.INLINE
                },
            )
        }
        viewModelScope.launch {
            geminiAssistantRepository.askGemini(cmd, hubToolExecutor)
        }
    }

    private fun executeLocalVoiceCommand(rawCommand: String, command: LocalVoiceCommand): Boolean {
        val stateNow = uiState.value
        val snap = stateNow.glance

        return when (command) {
            LocalVoiceCommand.ShowLyrics -> {
                showLyricsOnMusicPage()
                true
            }

            LocalVoiceCommand.ShowUpNext -> {
                showUpNextOnMusicPage()
                true
            }

            is LocalVoiceCommand.SwitchMusicService -> {
                setDefaultMusicService(command.service)
                openMusicSources()
                respondLocally(
                    rawCommand,
                    "Switched music dashboard to ${command.service.displayName}.",
                    badge = command.service.displayName,
                    speak = false,
                )
                true
            }

            LocalVoiceCommand.OpenMusicDashboard -> {
                openMusicSources()
                respondLocally(
                    rawCommand,
                    "Opened Music Sources.",
                    badge = "Music",
                    speak = false,
                )
                true
            }

            LocalVoiceCommand.PauseMedia -> {
                mediaRepository.pause()
                respondLocally(rawCommand, "Paused playback.", badge = "Media · Paused", speak = false)
                true
            }

            LocalVoiceCommand.ResumeMedia -> {
                if (snap.media.activeSession != null) {
                    mediaRepository.play()
                    respondLocally(rawCommand, "Resumed playback.", badge = "Media · Playing", speak = false)
                } else if (snap.settings.defaultMusicService == DefaultMusicService.SPOTIFY &&
                    snap.spotifyConnect.isConnected
                ) {
                    continueSpotifyOnTablet()
                    respondLocally(rawCommand, "Continuing Spotify on this tablet.", badge = "Spotify Connect")
                } else {
                    resumeDefaultMusic()
                    respondLocally(
                        rawCommand,
                        "Resuming ${snap.settings.defaultMusicService.displayName}.",
                        badge = snap.settings.defaultMusicService.displayName,
                        speak = false,
                    )
                }
                true
            }

            LocalVoiceCommand.NextTrack -> {
                mediaRepository.skipNext()
                respondLocally(rawCommand, "Skipped to the next track.", badge = "Media · Next", speak = false)
                true
            }

            LocalVoiceCommand.PreviousTrack -> {
                mediaRepository.skipPrevious()
                respondLocally(rawCommand, "Went back to the previous track.", badge = "Media · Previous", speak = false)
                true
            }

            LocalVoiceCommand.VolumeUp -> {
                val target = (snap.media.mediaVolumePercent + 15).coerceAtMost(100)
                mediaRepository.setMediaVolumePercent(target)
                respondLocally(rawCommand, "Volume set to $target%.", badge = "Volume · $target%", speak = false)
                true
            }

            LocalVoiceCommand.VolumeDown -> {
                val target = (snap.media.mediaVolumePercent - 15).coerceAtLeast(0)
                mediaRepository.setMediaVolumePercent(target)
                respondLocally(rawCommand, "Volume set to $target%.", badge = "Volume · $target%", speak = false)
                true
            }

            LocalVoiceCommand.MuteVolume -> {
                mediaRepository.setMediaVolumePercent(0)
                respondLocally(rawCommand, "Speakers muted.", badge = "Volume · Muted", speak = false)
                true
            }

            is LocalVoiceCommand.SetVolume -> {
                mediaRepository.setMediaVolumePercent(command.percent)
                respondLocally(
                    rawCommand,
                    "Volume set to ${command.percent}%.",
                    badge = "Volume · ${command.percent}%",
                    speak = false,
                )
                true
            }

            LocalVoiceCommand.AskWeather -> {
                val weather = snap.weather
                val reply = if (weather != null) {
                    val unitF = snap.settings.useFahrenheit
                    val nowTemp = WeatherMapper.formatTemperature(weather.tempF, unitF)
                    val hi = WeatherMapper.formatTemperature(weather.highF, unitF)
                    val lo = WeatherMapper.formatTemperature(weather.lowF, unitF)
                    val loc = weather.locationName.takeIf { it.isNotBlank() }?.let { " in $it" }.orEmpty()
                    "It's currently $nowTemp and ${weather.description.lowercase()}$loc, with a high of $hi and a low of $lo."
                } else {
                    "Weather isn't loaded yet — set your city or allow Location in Smart Hub Settings."
                }
                respondLocally(rawCommand, reply, badge = "Weather", keepOverlayOpen = true)
                true
            }

            LocalVoiceCommand.AskTime -> {
                val (timeText, amPm) = stateNow.systemStatus.displayTime(snap.settings.use24HourOverride)
                val fullTime = listOf(timeText, amPm).filter { it.isNotBlank() }.joinToString(" ")
                val reply = "It's $fullTime on ${stateNow.systemStatus.dateText}."
                respondLocally(rawCommand, reply, badge = "Clock", keepOverlayOpen = true)
                true
            }

            LocalVoiceCommand.AskNowPlaying -> {
                val active = snap.media.activeSession
                val remote = snap.spotifyConnect.currentOrRecentTrack
                val reply = when {
                    active != null -> {
                        val artistPart = active.artist.takeIf { it.isNotBlank() }?.let { " by $it" }.orEmpty()
                        "Now playing ${active.title}$artistPart on ${active.sourceLabel}."
                    }
                    remote != null -> {
                        val artistPart = remote.artist.takeIf { it.isNotBlank() }?.let { " by $it" }.orEmpty()
                        val where = remote.deviceName?.let { " on $it" } ?: " recently on Spotify"
                        "Last heard ${remote.title}$artistPart$where."
                    }
                    else -> "Nothing is playing right now."
                }
                respondLocally(rawCommand, reply, badge = "Now Playing", keepOverlayOpen = true)
                true
            }

            LocalVoiceCommand.AskSchedule -> {
                val upcoming = snap.calendarEvents.firstOrNull()
                val reply = if (upcoming != null) {
                    val timeStr = if (upcoming.isAllDay) {
                        "all day"
                    } else {
                        val fmt = java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.getDefault())
                        "at " + java.time.Instant.ofEpochMilli(upcoming.startMillis)
                            .atZone(java.time.ZoneId.systemDefault())
                            .format(fmt)
                    }
                    "Next up on your calendar is ${upcoming.title} $timeStr."
                } else if (!snap.hasCalendarPermission) {
                    "Grant Calendar permission in Smart Hub Settings so I can read your schedule."
                } else {
                    "Your calendar is clear for the next 48 hours."
                }
                respondLocally(rawCommand, reply, badge = "Calendar", keepOverlayOpen = true)
                true
            }

            is LocalVoiceCommand.SetTimer -> {
                startQuickTimer(command.label, command.minutes)
                respondLocally(
                    rawCommand,
                    "Started a ${command.minutes}-minute timer.",
                    badge = "Timer · ${command.minutes}m",
                )
                true
            }

            LocalVoiceCommand.EnterAmbientMode -> {
                closeGeminiOverlay()
                openAmbientMode()
                true
            }

            is LocalVoiceCommand.PlayMusic -> {
                val defaultService = snap.settings.defaultMusicService
                val targetPkg = command.explicitPackage ?: defaultService.packageName
                val serviceName = when (targetPkg) {
                    MediaSourceApp.SPOTIFY.packageName -> "Spotify"
                    MediaSourceApp.YOUTUBE_MUSIC.packageName -> "YouTube Music"
                    else -> defaultService.displayName
                }
                viewModelScope.launch {
                    val (ok, label) = playMusicSmartly(command.query, targetPkg)
                    if (ok) {
                        respondLocally(
                            rawCommand,
                            "Playing \"${command.query}\" on $label.",
                            badge = "Play · $label",
                            speak = false,
                        )
                    } else {
                        showFeedback("Unable to play on $serviceName")
                    }
                }
                true
            }

            is LocalVoiceCommand.ControlSmartHome -> {
                val device = snap.smartHome.devices.firstOrNull {
                    it.name.contains(command.deviceQuery, ignoreCase = true)
                } ?: return false
                when (command.action) {
                    "on" -> if (!device.isOn) toggleSmartDevice(device)
                    "off" -> if (device.isOn) toggleSmartDevice(device)
                    else -> toggleSmartDevice(device)
                }
                val verb = when (command.action) {
                    "on" -> "Turned on"
                    "off" -> "Turned off"
                    else -> "Toggled"
                }
                respondLocally(rawCommand, "$verb ${device.name}.", badge = "Smart Home")
                true
            }

            is LocalVoiceCommand.AddTask -> {
                addTask(command.title)
                respondLocally(rawCommand, "Added \"${command.title}\" to your tasks.", badge = "Tasks")
                true
            }

            is LocalVoiceCommand.OpenApp -> {
                val match = stateNow.allApps.firstOrNull {
                    it.label.contains(command.appQuery, ignoreCase = true)
                } ?: return false
                closeGeminiOverlay()
                launchApp(match)
                true
            }
        }
    }

    private fun respondLocally(
        userPrompt: String,
        replyText: String,
        badge: String? = null,
        speak: Boolean = true,
        keepOverlayOpen: Boolean = false,
    ) {
        geminiAssistantRepository.recordLocalExchange(
            userPrompt = userPrompt,
            replyText = replyText,
            actionBadges = listOfNotNull(badge),
        )
        showFeedback(replyText)
        if (keepOverlayOpen) {
            localState.update {
                it.copy(
                    geminiDisplayMode = if (it.geminiDisplayMode == GeminiDisplayMode.FULL_CANVAS) {
                        GeminiDisplayMode.FULL_CANVAS
                    } else {
                        GeminiDisplayMode.INLINE
                    },
                )
            }
        } else {
            // Action-only commands (pause, volume, next song) gently hide the inline card
            localState.update {
                if (it.geminiDisplayMode == GeminiDisplayMode.INLINE && !it.isGeminiPinned) {
                    it.copy(geminiDisplayMode = GeminiDisplayMode.HIDDEN)
                } else {
                    it
                }
            }
        }
        if (speak && geminiAssistantRepository.state.value.config.speakResponses) {
            voiceEngine.speak(replyText)
        }
    }

    fun updateSearchQuery(query: String) {
        localState.update { it.copy(searchQuery = query) }
    }

    fun toggleEditDock() {
        localState.update { it.copy(isEditingDock = !it.isEditingDock) }
    }

    fun exitEditDock() {
        localState.update { it.copy(isEditingDock = false) }
    }

    fun selectAppForActions(app: InstalledApp) {
        localState.update { it.copy(selectedApp = app) }
    }

    fun dismissAppActions() {
        localState.update { it.copy(selectedApp = null) }
    }

    fun consumeFeedbackMessage() {
        localState.update { it.copy(feedbackMessage = null) }
    }

    // Settings Mutations
    fun setDefaultMusicService(service: DefaultMusicService) {
        viewModelScope.launch {
            hubSettingsRepository.setDefaultMusicService(service)
            showFeedback("Default music set to ${service.displayName}")
            if (service == DefaultMusicService.SPOTIFY && spotifyConnectRepository.state.value.isConnected) {
                spotifyConnectRepository.refreshRemoteState()
            }
        }
    }

    fun setShowWeather(show: Boolean) {
        viewModelScope.launch {
            hubSettingsRepository.setShowWeather(show)
            dashboardPagesRepository.setHomePageWidgetEnabled(HubWidgetType.WEATHER, show)
        }
    }

    fun setShowCalendar(show: Boolean) {
        viewModelScope.launch {
            hubSettingsRepository.setShowCalendar(show)
            dashboardPagesRepository.setHomePageWidgetEnabled(HubWidgetType.GOOGLE_CALENDAR, show)
        }
    }

    fun setShowTasks(show: Boolean) {
        viewModelScope.launch {
            hubSettingsRepository.setShowTasks(show)
            dashboardPagesRepository.setHomePageWidgetEnabled(HubWidgetType.TASKS_TIMERS, show)
        }
    }

    fun setShowMedia(show: Boolean) {
        viewModelScope.launch {
            hubSettingsRepository.setShowMedia(show)
            dashboardPagesRepository.setHomePageWidgetEnabled(HubWidgetType.NOW_PLAYING_COMPACT, show)
        }
    }

    fun setShowTimerAlarmPill(show: Boolean) {
        viewModelScope.launch { hubSettingsRepository.setShowTimerAlarmPill(show) }
    }

    fun setClockOnly() {
        viewModelScope.launch {
            hubSettingsRepository.setClockOnly()
            dashboardPagesRepository.setHomePageClockOnly()
            showFeedback("Switched Home & Ambient to Pure Clock-Only")
        }
    }

    fun restoreHomeDefaultWidgets() {
        viewModelScope.launch {
            hubSettingsRepository.setShowWeather(true)
            hubSettingsRepository.setShowCalendar(true)
            hubSettingsRepository.setShowTasks(false)
            hubSettingsRepository.setShowMedia(false)
            dashboardPagesRepository.restoreHomePageDefaultWidgets()
            showFeedback("Restored Clock + Weather + Calendar on Home")
        }
    }

    fun setUseFahrenheit(useFahrenheit: Boolean) {
        viewModelScope.launch { hubSettingsRepository.setUseFahrenheit(useFahrenheit) }
    }

    fun setTimeFormatOverride(use24Hour: Boolean?) {
        viewModelScope.launch { hubSettingsRepository.setTimeFormatOverride(use24Hour) }
    }

    fun setAutoNightDim(enabled: Boolean) {
        viewModelScope.launch { hubSettingsRepository.setAutoNightDim(enabled) }
    }

    fun setIdleTimeoutSeconds(seconds: Int) {
        viewModelScope.launch { hubSettingsRepository.setIdleTimeoutSeconds(seconds) }
    }

    // Weather & City Search
    fun updateCitySearchQuery(query: String) {
        localState.update { it.copy(citySearchQuery = query) }
        if (query.trim().length < 2) {
            localState.update { it.copy(citySearchResults = emptyList(), isSearchingCities = false) }
            return
        }
        viewModelScope.launch {
            localState.update { it.copy(isSearchingCities = true) }
            val results = weatherRepository.searchCities(query)
            localState.update { it.copy(citySearchResults = results, isSearchingCities = false) }
        }
    }

    fun selectCity(city: CitySearchResult) {
        viewModelScope.launch {
            hubSettingsRepository.setLocation(city.displayLabel, city.latitude, city.longitude)
            localState.update {
                it.copy(
                    citySearchQuery = "",
                    citySearchResults = emptyList(),
                )
            }
            weatherRepository.refreshWeather(city.latitude, city.longitude, city.displayLabel)
            showFeedback("Weather set to ${city.name}")
        }
    }

    fun refreshWeatherNow() {
        viewModelScope.launch {
            val s = hubSettingsRepository.settings.first()
            weatherRepository.refreshWeather(s.latitude, s.longitude, s.cityName)
        }
    }

    // Tasks & Quick Timers (two-way Google Tasks sync when connected; local fallback otherwise)
    fun addTask(title: String) {
        viewModelScope.launch {
            if (googleAccountRepository.state.value.isConnected) {
                val synced = googleAccountRepository.addGoogleTask(title)
                if (synced) {
                    showFeedback("Added \"$title\" to Google Tasks")
                    return@launch
                }
            }
            tasksStore.addTask(title)
        }
    }

    fun toggleTask(id: String) {
        viewModelScope.launch {
            if (googleAccountRepository.state.value.isConnected &&
                googleAccountRepository.state.value.googleTasksListId != null
            ) {
                googleAccountRepository.toggleGoogleTask(id)
            } else {
                tasksStore.toggleTask(id)
            }
        }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch {
            if (googleAccountRepository.state.value.isConnected &&
                googleAccountRepository.state.value.googleTasksListId != null
            ) {
                googleAccountRepository.deleteGoogleTask(id)
            } else {
                tasksStore.deleteTask(id)
            }
        }
    }

    fun startQuickTimer(label: String, minutes: Int) {
        timerAlarmRepository.startQuickTimer(label, minutes)
        showFeedback("Started ${minutes}m timer")
    }

    fun cancelTimer(id: String) {
        timerAlarmRepository.cancelTimer(id)
    }

    // Media Controls (Spotify, YouTube Music, system Now Playing, Queue & Lyrics)
    fun toggleMediaPlayPause() = mediaRepository.togglePlayPause()
    fun skipMediaNext() = mediaRepository.skipNext()
    fun skipMediaPrevious() = mediaRepository.skipPrevious()
    fun seekMediaTo(positionMillis: Long) = mediaRepository.seekTo(positionMillis)
    fun toggleMediaShuffle() = mediaRepository.toggleShuffle()
    fun cycleMediaRepeat() = mediaRepository.cycleRepeatMode()
    fun triggerMediaCustomAction(actionId: String) = mediaRepository.triggerCustomAction(actionId)
    fun skipToQueueItem(queueId: Long) = mediaRepository.skipToQueueItem(queueId)
    fun switchMediaSession() = mediaRepository.selectNextSession()
    fun setMediaVolume(percent: Int) = mediaRepository.setMediaVolumePercent(percent)

    fun toggleMusicLyrics() {
        val nextShow = !localState.value.showMusicLyrics
        localState.update { it.copy(showMusicLyrics = nextShow) }
        if (nextShow) {
            mediaRepository.state.value.activeSession?.let { session ->
                viewModelScope.launch { lyricsRepository.loadLyricsFor(session) }
            }
        }
    }

    fun selectMusicUpNext() {
        localState.update { it.copy(showMusicLyrics = false) }
    }

    fun selectMusicLyrics() {
        localState.update { it.copy(showMusicLyrics = true) }
        mediaRepository.state.value.activeSession?.let { session ->
            viewModelScope.launch { lyricsRepository.loadLyricsFor(session) }
        }
    }

    fun retryLyrics() {
        mediaRepository.state.value.activeSession?.let { session ->
            viewModelScope.launch { lyricsRepository.loadLyricsFor(session, forceRefresh = true) }
        }
    }

    fun showDashboardWhilePlaying() {
        localState.update { it.copy(showHomeDashboardWhilePlaying = true) }
    }

    fun showMusicStage() {
        localState.update { it.copy(showHomeDashboardWhilePlaying = false) }
    }

    fun openActiveMediaApp() {
        if (!mediaRepository.openActiveMediaApp()) {
            showFeedback("No active media app to open")
        }
    }

    fun launchSpotify() {
        if (!mediaRepository.launchSpotify()) {
            showFeedback("Spotify is not installed on this tablet")
        }
    }

    fun launchYouTubeMusic() {
        if (!mediaRepository.launchYouTubeMusic()) {
            showFeedback("YouTube Music is not installed on this tablet")
        }
    }

    fun createNotificationAccessIntent(): Intent = mediaRepository.createNotificationAccessIntent()

    fun resumeDefaultMusic() {
        val defaultService = uiState.value.glance.settings.defaultMusicService
        if (!mediaRepository.resumeDefaultService(defaultService)) {
            showFeedback("${defaultService.displayName} is not installed on this tablet")
        }
    }

    fun playQueryOnDefaultMusic(query: String) {
        val defaultService = uiState.value.glance.settings.defaultMusicService
        viewModelScope.launch {
            val (ok, label) = playMusicSmartly(query, defaultService.packageName)
            if (ok) {
                showFeedback("Playing \"$query\" on $label")
            } else {
                showFeedback("${defaultService.displayName} is not installed on this tablet")
            }
        }
    }

    /**
     * Plays a song/artist smartly:
     * - If targeting Spotify and Spotify Connect is signed in, searches & starts playback
     *   directly via the Spotify Web API WITHOUT ever leaving Smart Hub's front end!
     * - Otherwise launches Android's PLAY_FROM_SEARCH intent (needed by YouTube Music) and
     *   automatically brings Smart Hub back to the Music Split Stage once playback starts.
     */
    private suspend fun playMusicSmartly(query: String, targetPackage: String?): Pair<Boolean, String> {
        val defaultService = uiState.value.glance.settings.defaultMusicService
        val resolvedPkg = targetPackage ?: defaultService.packageName
        val label = when (resolvedPkg) {
            MediaSourceApp.SPOTIFY.packageName -> "Spotify"
            MediaSourceApp.YOUTUBE_MUSIC.packageName -> "YouTube Music"
            else -> defaultService.displayName
        }

        localState.update { it.copy(showMusicSourcesDashboard = false) }

        // 1. Try silent in-background MediaController playback first (never leaves Glass Horizon!)
        if (mediaRepository.playInBackgroundViaController(targetPackage = resolvedPkg, query = query)) {
            requestMusicPage()
            return true to label
        }

        // 2. If Spotify Connect is signed in, play directly on tablet via Web API
        if (resolvedPkg == MediaSourceApp.SPOTIFY.packageName &&
            spotifyConnectRepository.state.value.isConnected
        ) {
            val (ok, _) = spotifyConnectRepository.searchAndPlayOnTablet(
                query = query,
                onWakeLocalSpotify = { uri -> mediaRepository.openSpotifyUri(uri) },
            )
            if (ok) {
                requestMusicPage()
                return true to "Spotify"
            }
        }

        // 3. Cold-start fallback when the music service has no active session yet
        val launched = mediaRepository.playFromSearch(query, resolvedPkg)
        if (launched) {
            viewModelScope.launch {
                kotlinx.coroutines.delay(2_200L)
                mediaRepository.returnToSmartHubMusicStage()
                mediaRepository.refreshAccessAndSessions()
            }
        }
        return launched to label
    }

    fun openMusicSources() {
        localState.update {
            it.copy(
                showMusicSourcesDashboard = true,
                requestedMusicPageTick = it.requestedMusicPageTick + 1,
            )
        }
    }

    fun returnToActiveMusicSession() {
        localState.update { it.copy(showMusicSourcesDashboard = false) }
    }

    fun requestMusicPage() {
        localState.update {
            it.copy(
                showMusicSourcesDashboard = false,
                requestedMusicPageTick = it.requestedMusicPageTick + 1,
            )
        }
    }

    fun playLocalHistoryTrack(track: LastPlayedLocalTrack) {
        val query = listOf(track.title, track.artist).filter { it.isNotBlank() }.joinToString(" ")
        val pkg = track.sourceApp.packageName.ifBlank {
            uiState.value.glance.settings.defaultMusicService.packageName
        }
        viewModelScope.launch {
            val (ok, label) = playMusicSmartly(query, pkg)
            if (ok) {
                showFeedback("Playing \"${track.title}\" on $label")
            } else {
                showFeedback("Unable to replay \"${track.title}\"")
            }
        }
    }

    fun showLyricsOnMusicPage() {
        val session = mediaRepository.state.value.activeSession
        localState.update {
            it.copy(
                showMusicLyrics = true,
                geminiDisplayMode = GeminiDisplayMode.HIDDEN,
                isGeminiPinned = false,
                isGeminiTyping = false,
                isAmbientModeOpen = false,
                isSettingsOpen = false,
                isDrawerOpen = false,
                requestedMusicPageTick = it.requestedMusicPageTick + 1,
            )
        }
        if (session != null) {
            viewModelScope.launch { lyricsRepository.loadLyricsFor(session) }
            showFeedback("Showing lyrics for ${session.title}")
        } else {
            showFeedback("Start playing a song to view live synced lyrics")
        }
    }

    fun showUpNextOnMusicPage() {
        localState.update {
            it.copy(
                showMusicLyrics = false,
                geminiDisplayMode = GeminiDisplayMode.HIDDEN,
                isGeminiPinned = false,
                isGeminiTyping = false,
                isAmbientModeOpen = false,
                requestedMusicPageTick = it.requestedMusicPageTick + 1,
            )
        }
    }

    // Spotify Connect (PKCE OAuth & Car-to-Tablet Handoff)
    fun saveSpotifyClientId(clientId: String) {
        viewModelScope.launch {
            spotifyConnectRepository.saveClientId(clientId)
            showFeedback("Saved Spotify Client ID")
        }
    }

    fun beginSpotifySignIn(clientId: String) {
        viewModelScope.launch {
            val (_, msg) = spotifyConnectRepository.beginPkceSignIn(clientId)
            showFeedback(msg)
        }
    }

    fun handleSpotifyAuthCallback(uri: Uri) {
        viewModelScope.launch {
            val (_, msg) = spotifyConnectRepository.handleAuthCallback(uri)
            showFeedback(msg)
        }
    }

    fun disconnectSpotify() {
        viewModelScope.launch {
            spotifyConnectRepository.disconnect()
            showFeedback("Disconnected Spotify")
        }
    }

    fun refreshSpotifyConnect() {
        viewModelScope.launch {
            if (spotifyConnectRepository.state.value.isConnected) {
                spotifyConnectRepository.refreshRemoteState()
            } else {
                showFeedback("Sign in to Spotify in Settings for car handoff")
            }
        }
    }

    fun continueSpotifyOnTablet(track: SpotifyRemoteTrack? = null) {
        viewModelScope.launch {
            val (_, msg) = spotifyConnectRepository.continueOnTablet(
                specificTrack = track,
                onWakeLocalSpotify = { uri -> mediaRepository.openSpotifyUri(uri) },
            )
            showFeedback(msg)
            mediaRepository.refreshAccessAndSessions()
        }
    }

    fun refreshMediaSessions() {
        mediaRepository.refreshAccessAndSessions()
        if (spotifyConnectRepository.state.value.isConnected) {
            viewModelScope.launch { spotifyConnectRepository.refreshRemoteState() }
        }
    }

    fun playPlaylist(playlist: HubPlaylistItem) {
        viewModelScope.launch {
            localState.update { it.copy(showMusicSourcesDashboard = false) }
            val spotifyUri = PlaylistsLogic.extractSpotifyPlaylistUri(playlist.uriOrUrl)
                ?: playlist.uriOrUrl?.takeIf { it.startsWith("spotify:") }

            if (playlist.service == DefaultMusicService.SPOTIFY &&
                spotifyUri != null &&
                spotifyConnectRepository.state.value.isConnected
            ) {
                val (ok, msg) = spotifyConnectRepository.playPlaylistOnTablet(
                    playlistName = playlist.name,
                    playlistUri = spotifyUri,
                    onWakeLocalSpotify = { uri -> mediaRepository.openSpotifyUri(uri) },
                )
                showFeedback(msg)
                if (ok) {
                    mediaRepository.refreshAccessAndSessions()
                    return@launch
                }
            }

            // For synced YouTube Music playlists, resolve the first track's watch?v=...&list=... URL
            // so YouTube Music actually starts playing instead of sitting on a static playlist screen!
            var playableUri = playlist.uriOrUrl
            if (playlist.service == DefaultMusicService.YOUTUBE_MUSIC && playlist.youtubePlaylistId != null) {
                val tracks = googleAccountRepository.loadTracksForPlaylist(playlist.youtubePlaylistId)
                tracks.firstOrNull()?.watchUrl?.let { playableUri = it }
            }

            // Try silent background MediaController playback first (stays 100% inside Glass Horizon!)
            if (mediaRepository.playInBackgroundViaController(
                    targetPackage = playlist.service.packageName,
                    query = playlist.name,
                    uri = playableUri,
                    isPlaylist = true,
                )
            ) {
                showFeedback("Playing \"${playlist.name}\" on ${playlist.service.displayName}")
                return@launch
            }

            // Cold-start fallback when YouTube Music / Spotify doesn't have an active session yet
            val resolvedWatchUri = playableUri
            val opened = if (playlist.service == DefaultMusicService.YOUTUBE_MUSIC &&
                resolvedWatchUri != null &&
                resolvedWatchUri.contains("/watch?v=")
            ) {
                mediaRepository.openYouTubeMusicTrack(resolvedWatchUri, playlist.name)
            } else {
                mediaRepository.openPlaylist(
                    name = playlist.name,
                    uriOrUrl = playableUri,
                    service = playlist.service,
                )
            }
            if (opened) {
                showFeedback("Starting \"${playlist.name}\" on ${playlist.service.displayName}")
                kotlinx.coroutines.delay(2_200L)
                mediaRepository.returnToSmartHubMusicStage()
                mediaRepository.refreshAccessAndSessions()
            } else {
                showFeedback("${playlist.service.displayName} is not installed on this tablet")
            }
        }
    }

    fun addCustomPlaylist(name: String, service: DefaultMusicService, uriOrUrl: String?) {
        viewModelScope.launch {
            val created = playlistsRepository.addPlaylist(name = name, service = service, uriOrUrl = uriOrUrl)
            if (created != null) {
                showFeedback("Saved playlist \"${created.name}\"")
            } else {
                showFeedback("Enter a playlist name first")
            }
        }
    }

    fun removeCustomPlaylist(playlistId: String) {
        viewModelScope.launch {
            playlistsRepository.removePlaylist(playlistId)
            showFeedback("Removed playlist")
        }
    }

    // Native Google Account Hub (YouTube Music Playlists, Two-Way Tasks, Calendar Events, Gmail)
    fun beginConnectGoogleAccount(onNeedsConsent: (IntentSender) -> Unit) {
        viewModelScope.launch {
            when (val res = googleAccountRepository.beginConnect()) {
                is GoogleAuthBeginResult.NeedsConsent -> onNeedsConsent(res.intentSender)
                is GoogleAuthBeginResult.Connected -> showFeedback(res.message)
                is GoogleAuthBeginResult.Failed -> showFeedback(res.message)
            }
        }
    }

    fun handleGoogleAuthResult(data: Intent?) {
        viewModelScope.launch {
            val (_, msg) = googleAccountRepository.handleAuthActivityResult(data)
            showFeedback(msg)
        }
    }

    fun syncGoogleAccount() {
        viewModelScope.launch {
            if (googleAccountRepository.state.value.isConnected) {
                googleAccountRepository.syncAll()
                showFeedback("Synced Google Account")
            } else {
                showFeedback("Connect your Google Account in Settings first")
            }
        }
    }

    fun disconnectGoogleAccount() {
        viewModelScope.launch {
            googleAccountRepository.disconnect()
            showFeedback("Disconnected Google Account")
        }
    }

    fun loadYouTubePlaylistTracks(playlistId: String) {
        viewModelScope.launch {
            googleAccountRepository.loadTracksForPlaylist(playlistId)
        }
    }

    fun playYouTubeTrack(track: YouTubePlaylistTrack) {
        val searchQuery = listOf(track.title, track.artistOrChannel).filter { it.isNotBlank() }.joinToString(" ")
        if (mediaRepository.playInBackgroundViaController(
                targetPackage = MediaSourceApp.YOUTUBE_MUSIC.packageName,
                query = searchQuery,
                uri = track.watchUrl,
                isPlaylist = false,
            )
        ) {
            showFeedback("Playing \"${track.title}\" on YouTube Music")
            return
        }

        val opened = mediaRepository.openYouTubeMusicTrack(track.watchUrl, track.title)
        if (opened) {
            showFeedback("Starting \"${track.title}\" on YouTube Music")
            viewModelScope.launch {
                kotlinx.coroutines.delay(2_200L)
                mediaRepository.returnToSmartHubMusicStage()
                mediaRepository.refreshAccessAndSessions()
            }
        } else {
            showFeedback("YouTube Music is not installed on this tablet")
        }
    }

    // Smart Home Controls (Home Assistant / Google Home / Demo)
    fun setSmartHomeProvider(provider: SmartHomeProvider) {
        viewModelScope.launch { smartHomeRepository.setProvider(provider) }
    }

    fun saveHomeAssistantCredentials(url: String, token: String) {
        viewModelScope.launch {
            smartHomeRepository.saveHomeAssistantCredentials(url, token)
            showFeedback("Connecting to Home Assistant...")
        }
    }

    fun refreshSmartHome() {
        viewModelScope.launch { smartHomeRepository.refreshDevices() }
    }

    fun toggleSmartDevice(device: SmartHomeDevice) {
        viewModelScope.launch { smartHomeRepository.toggleDevice(device) }
    }

    fun setSmartBrightness(device: SmartHomeDevice, brightnessPercent: Int) {
        viewModelScope.launch { smartHomeRepository.setLightBrightness(device, brightnessPercent) }
    }

    fun adjustSmartClimate(device: SmartHomeDevice, deltaF: Int) {
        viewModelScope.launch { smartHomeRepository.adjustClimateTemp(device, deltaF) }
    }

    fun openGoogleHomeApp() {
        if (!smartHomeRepository.openGoogleHomeApp()) {
            showFeedback("Google Home app is not installed on this tablet")
        }
    }

    fun connectGoogleHome() {
        viewModelScope.launch {
            val (_, msg) = smartHomeRepository.requestGoogleHomePermissions()
            showFeedback(msg)
        }
    }

    // Customizable Multi-Page Dashboard
    fun openPageCustomizer(pageId: String) {
        localState.update { it.copy(editingPageId = pageId, isQuickAppsMenuOpen = false) }
    }

    fun closePageCustomizer() {
        localState.update { it.copy(editingPageId = null) }
    }

    fun savePage(page: DashboardPage) {
        viewModelScope.launch {
            dashboardPagesRepository.updatePage(page)
            if (page.id == "page_home") {
                hubSettingsRepository.setShowWeather(HubWidgetType.WEATHER in page.widgets)
                hubSettingsRepository.setShowCalendar(HubWidgetType.GOOGLE_CALENDAR in page.widgets)
                hubSettingsRepository.setShowTasks(HubWidgetType.TASKS_TIMERS in page.widgets)
                hubSettingsRepository.setShowMedia(HubWidgetType.NOW_PLAYING_COMPACT in page.widgets)
            }
            showFeedback("Saved \"${page.title}\" layout")
        }
    }

    fun addNewPage(title: String) {
        viewModelScope.launch {
            dashboardPagesRepository.addPage(
                title = title,
                initialWidgets = listOf(HubWidgetType.NOW_PLAYING_COMPACT, HubWidgetType.SMART_HOME_TILES),
            )
            showFeedback("Added page \"$title\"")
        }
    }

    fun deletePage(pageId: String) {
        viewModelScope.launch {
            dashboardPagesRepository.deletePage(pageId)
            showFeedback("Removed page")
        }
    }

    fun resetDefaultPages() {
        viewModelScope.launch {
            dashboardPagesRepository.resetDefaults()
            hubSettingsRepository.setShowWeather(true)
            hubSettingsRepository.setShowCalendar(true)
            hubSettingsRepository.setShowTasks(false)
            hubSettingsRepository.setShowMedia(true)
            showFeedback("Restored Home, Music & Smart Home default pages")
        }
    }

    // App Launching & Dock
    fun launchApp(app: InstalledApp) {
        val launched = appsRepository.launchApp(app)
        if (launched) {
            localState.update {
                it.copy(
                    isDrawerOpen = false,
                    isEditingDock = false,
                    isQuickAppsMenuOpen = false,
                    isQuickAppsPickerOpen = false,
                    isAmbientModeOpen = false,
                    searchQuery = "",
                    selectedApp = null,
                )
            }
        } else {
            showFeedback("Unable to open ${app.label}")
        }
    }

    fun launchFirstMatchingPackage(candidatePackages: List<String>, fallbackName: String) {
        val apps = uiState.value.allApps
        val match = candidatePackages.firstNotNullOfOrNull { pkg ->
            apps.firstOrNull { it.packageName == pkg }
        }
        if (match != null) {
            launchApp(match)
        } else {
            showFeedback("$fallbackName app not installed")
        }
    }

    fun togglePinApp(app: InstalledApp) {
        val currentState = uiState.value
        val isPinned = app.componentKey in currentState.pinnedKeys
        viewModelScope.launch {
            if (isPinned) {
                dockPreferencesRepository.unpinApp(app.componentKey)
                showFeedback("Removed ${app.label} from Quick Apps")
            } else if (currentState.dockApps.size >= LauncherLogic.MAX_QUICK_APPS) {
                showFeedback("Quick Apps is full (max ${LauncherLogic.MAX_QUICK_APPS} apps)")
            } else {
                dockPreferencesRepository.pinApp(app.componentKey)
                showFeedback("Added ${app.label} to Quick Apps")
            }
        }
        dismissAppActions()
    }

    fun moveDockApp(app: InstalledApp, delta: Int) {
        viewModelScope.launch {
            dockPreferencesRepository.moveApp(app.componentKey, delta)
        }
    }

    fun openAppInfo(app: InstalledApp) {
        dismissAppActions()
        appsRepository.openAppInfo(app)
    }

    fun createRequestHomeRoleIntent(): Intent = appsRepository.createRequestHomeRoleIntent()

    fun createDreamSettingsIntent(): Intent = Intent(Settings.ACTION_DREAM_SETTINGS)

    fun openSystemSettings() {
        appsRepository.openSystemSettings()
    }

    fun openOwnAppInfo() {
        appsRepository.openOwnAppInfo()
    }

    // In-App GitHub Releases OTA Updater
    fun saveAppUpdateConfig(repoSlug: String, githubToken: String) {
        viewModelScope.launch {
            appUpdateRepository.saveConfig(repoSlug, githubToken)
            showFeedback("Saved GitHub update settings")
        }
    }

    fun checkForAppUpdates() {
        viewModelScope.launch {
            val (_, msg) = appUpdateRepository.checkForUpdates()
            showFeedback(msg)
        }
    }

    fun downloadAndInstallUpdate() {
        if (!appUpdateRepository.canRequestPackageInstalls()) {
            showFeedback("Allow \"Install unknown apps\" for Smart Hub, then tap Install again")
            appsRepository.launchCustomIntent(appUpdateRepository.createUnknownAppSourcesIntent())
            return
        }
        viewModelScope.launch {
            val (apkFile, msg) = appUpdateRepository.downloadLatestApk()
            if (apkFile != null) {
                val launched = appUpdateRepository.launchApkInstaller(apkFile)
                showFeedback(if (launched) "Opening Android installer..." else "Unable to launch APK installer")
            } else {
                showFeedback(msg)
            }
        }
    }

    // Custom & Teachable Offline Wake Word (Vosk)
    fun downloadWakeWordModel() {
        viewModelScope.launch {
            val (_, msg) = wakeWordEngine.downloadOfflineModel()
            showFeedback(msg)
        }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch {
            wakeWordEngine.setEnabled(enabled)
            if (enabled) {
                showFeedback("Hands-free wake word enabled")
            } else {
                showFeedback("Hands-free wake word disabled")
            }
        }
    }

    fun setWakeWordOnlyWhenCharging(onlyWhenCharging: Boolean) {
        viewModelScope.launch { wakeWordEngine.setOnlyWhenCharging(onlyWhenCharging) }
    }

    fun saveWakeWordPhrase(phrase: String) {
        viewModelScope.launch {
            val (_, msg) = wakeWordEngine.saveWakePhrase(phrase)
            showFeedback(msg)
        }
    }

    fun startTeachingWakeWord() {
        wakeWordEngine.startTeachingWakeWord { resultMsg ->
            showFeedback(resultMsg)
        }
    }

    fun cancelTeachingWakeWord() {
        wakeWordEngine.cancelTeaching()
    }

    fun clearLearnedWakeAliases() {
        viewModelScope.launch {
            wakeWordEngine.clearLearnedAliases()
            showFeedback("Cleared learned voice variants")
        }
    }

    private fun showFeedback(message: String) {
        localState.update { it.copy(feedbackMessage = message) }
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
    )

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E,
    )

    class Factory(
        private val appsRepository: AppsRepository,
        private val dockPreferencesRepository: DockPreferencesRepository,
        private val hubSettingsRepository: HubSettingsRepository,
        private val systemStatusMonitor: SystemStatusMonitor,
        private val weatherRepository: WeatherRepository,
        private val calendarRepository: CalendarRepository,
        private val tasksStore: TasksStore,
        private val timerAlarmRepository: TimerAlarmRepository,
        private val ambientLightMonitor: AmbientLightMonitor,
        private val mediaRepository: MediaRepository,
        private val lyricsRepository: LyricsRepository,
        private val spotifyConnectRepository: SpotifyConnectRepository,
        private val googleAccountRepository: GoogleAccountRepository,
        private val playlistsRepository: PlaylistsRepository,
        private val smartHomeRepository: SmartHomeRepository,
        private val dashboardPagesRepository: DashboardPagesRepository,
        private val geminiAssistantRepository: GeminiAssistantRepository,
        private val appUpdateRepository: AppUpdateRepository,
        private val voiceEngine: SmartHubVoiceEngine,
        private val wakeWordEngine: WakeWordEngine,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(
                appsRepository = appsRepository,
                dockPreferencesRepository = dockPreferencesRepository,
                hubSettingsRepository = hubSettingsRepository,
                systemStatusMonitor = systemStatusMonitor,
                weatherRepository = weatherRepository,
                calendarRepository = calendarRepository,
                tasksStore = tasksStore,
                timerAlarmRepository = timerAlarmRepository,
                ambientLightMonitor = ambientLightMonitor,
                mediaRepository = mediaRepository,
                lyricsRepository = lyricsRepository,
                spotifyConnectRepository = spotifyConnectRepository,
                googleAccountRepository = googleAccountRepository,
                playlistsRepository = playlistsRepository,
                smartHomeRepository = smartHomeRepository,
                dashboardPagesRepository = dashboardPagesRepository,
                geminiAssistantRepository = geminiAssistantRepository,
                appUpdateRepository = appUpdateRepository,
                voiceEngine = voiceEngine,
                wakeWordEngine = wakeWordEngine,
            ) as T
        }
    }
}
