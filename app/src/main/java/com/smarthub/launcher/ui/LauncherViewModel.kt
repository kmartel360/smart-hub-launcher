package com.smarthub.launcher.ui

import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smarthub.launcher.data.AmbientLightMonitor
import com.smarthub.launcher.data.AppsRepository
import com.smarthub.launcher.data.CalendarRepository
import com.smarthub.launcher.data.DashboardPagesRepository
import com.smarthub.launcher.data.DockPreferencesRepository
import com.smarthub.launcher.data.HubSettingsRepository
import com.smarthub.launcher.data.LauncherLogic
import com.smarthub.launcher.data.LyricsRepository
import com.smarthub.launcher.data.MediaRepository
import com.smarthub.launcher.data.SmartHomeRepository
import com.smarthub.launcher.data.SystemStatusMonitor
import com.smarthub.launcher.data.TasksStore
import com.smarthub.launcher.data.TimerAlarmRepository
import com.smarthub.launcher.data.WeatherRepository
import com.smarthub.launcher.data.model.ActiveTimerItem
import com.smarthub.launcher.data.model.CalendarEventItem
import com.smarthub.launcher.data.model.CitySearchResult
import com.smarthub.launcher.data.model.DashboardPage
import com.smarthub.launcher.data.model.DefaultDashboardPages
import com.smarthub.launcher.data.model.HubSettings
import com.smarthub.launcher.data.model.HubTaskItem
import com.smarthub.launcher.data.model.HubThemePreset
import com.smarthub.launcher.data.model.HubWidgetType
import com.smarthub.launcher.data.model.InstalledApp
import com.smarthub.launcher.data.model.LyricsState
import com.smarthub.launcher.data.model.MediaPlaybackState
import com.smarthub.launcher.data.model.SmartHomeDevice
import com.smarthub.launcher.data.model.SmartHomeProvider
import com.smarthub.launcher.data.model.SmartHomeState
import com.smarthub.launcher.data.model.SurfaceStyle
import com.smarthub.launcher.data.model.SystemStatus
import com.smarthub.launcher.data.model.WeatherSnapshot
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
    val smartHome: SmartHomeState = SmartHomeState(),
)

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
    val showMusicLyrics: Boolean = false,
    val showHomeDashboardWhilePlaying: Boolean = false,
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
    val isGeminiOverlayOpen: Boolean = false,
    val showMusicLyrics: Boolean = false,
    val showHomeDashboardWhilePlaying: Boolean = false,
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
    private val smartHomeRepository: SmartHomeRepository,
    private val dashboardPagesRepository: DashboardPagesRepository,
) : ViewModel() {

    private val localState = MutableStateFlow(LocalInteractionState())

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
            smartHomeRepository.state,
        ) { mediaState, lyricsState, smartHomeState -> Triple(mediaState, lyricsState, smartHomeState) },
    ) { base, hasCalPerm, tasks, timing, mediaExtras ->
        base.copy(
            hasCalendarPermission = hasCalPerm,
            tasks = tasks,
            nextAlarmText = timing.first,
            activeTimers = timing.second,
            nowElapsedMillis = timing.third,
            ambientLux = timing.fourth,
            media = mediaExtras.first,
            lyrics = mediaExtras.second,
            smartHome = mediaExtras.third,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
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
            isGeminiOverlayOpen = interaction.isGeminiOverlayOpen,
            showMusicLyrics = interaction.showMusicLyrics,
            showHomeDashboardWhilePlaying = interaction.showHomeDashboardWhilePlaying,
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
        started = SharingStarted.WhileSubscribed(5_000),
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
    }

    fun onResumed() {
        appsRepository.refreshDefaultHomeStatus()
        timerAlarmRepository.refreshNextAlarm()
        mediaRepository.refreshAccessAndSessions()
        ambientLightMonitor.start()
        viewModelScope.launch {
            calendarRepository.refreshUpcomingEvents()
        }
    }

    fun onPaused() {
        ambientLightMonitor.stop()
    }

    fun onPermissionsChanged() {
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
        localState.update {
            it.copy(
                isGeminiOverlayOpen = true,
                isQuickAppsMenuOpen = false,
                isDrawerOpen = false,
            )
        }
    }

    fun closeGeminiOverlay() {
        localState.update { it.copy(isGeminiOverlayOpen = false) }
    }

    fun launchGeminiApp() {
        closeGeminiOverlay()
        if (!appsRepository.launchGeminiApp()) {
            showFeedback("Gemini app not installed — install Google Gemini from Play Store")
        }
    }

    fun launchVoiceAssist() {
        closeGeminiOverlay()
        if (!appsRepository.launchVoiceAssist()) {
            showFeedback("No voice assistant configured")
        }
    }

    fun handleGeminiCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return
        val lower = cmd.lowercase()
        closeGeminiOverlay()

        // 1. Timer command ("set 10m timer", "timer 5 minutes")
        val timerMatch = Regex("""(\d{1,3})\s*(?:m|min|minute|minutes)""").find(lower)
        if (lower.contains("timer") && timerMatch != null) {
            val mins = timerMatch.groupValues[1].toIntOrNull() ?: 5
            startQuickTimer("${mins}m Timer", mins)
            return
        }

        // 2. Ambient mode command
        if (lower.contains("ambient") || lower.contains("clock mode") || lower.contains("standby")) {
            openAmbientMode()
            return
        }

        // 3. Play music on Spotify / YouTube Music
        if (lower.startsWith("play ")) {
            val targetPkg = when {
                lower.contains("spotify") -> com.smarthub.launcher.data.model.MediaSourceApp.SPOTIFY.packageName
                lower.contains("youtube") -> com.smarthub.launcher.data.model.MediaSourceApp.YOUTUBE_MUSIC.packageName
                else -> null
            }
            val cleanedQuery = cmd
                .removePrefix("play ")
                .removePrefix("Play ")
                .replace(Regex("""\s+on\s+(spotify|youtube music|youtube)$""", RegexOption.IGNORE_CASE), "")
                .trim()
            if (mediaRepository.playFromSearch(cleanedQuery, targetPkg)) {
                showFeedback("Playing \"$cleanedQuery\"")
                return
            }
        }

        // 4. Smart Home device control ("turn on living room lights", "toggle desk lamp")
        if (lower.startsWith("turn on ") || lower.startsWith("turn off ") || lower.startsWith("toggle ")) {
            val targetName = lower
                .removePrefix("turn on ")
                .removePrefix("turn off ")
                .removePrefix("toggle ")
                .trim()
            val device = uiState.value.glance.smartHome.devices.firstOrNull {
                it.name.contains(targetName, ignoreCase = true)
            }
            if (device != null) {
                toggleSmartDevice(device)
                showFeedback("Updated ${device.name}")
                return
            }
        }

        // 5. Open installed app by name ("open Chrome", "open YouTube")
        if (lower.startsWith("open ")) {
            val appQuery = lower.removePrefix("open ").trim()
            val match = uiState.value.allApps.firstOrNull {
                it.label.contains(appQuery, ignoreCase = true)
            }
            if (match != null) {
                launchApp(match)
                return
            }
        }

        // 5. Fallback -> hand off to Google Gemini app
        launchGeminiApp()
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
    fun setTheme(theme: HubThemePreset) {
        viewModelScope.launch { hubSettingsRepository.setTheme(theme) }
    }

    fun setSurfaceStyle(style: SurfaceStyle) {
        viewModelScope.launch { hubSettingsRepository.setSurfaceStyle(style) }
    }

    fun setShowWeather(show: Boolean) {
        viewModelScope.launch { hubSettingsRepository.setShowWeather(show) }
    }

    fun setShowCalendar(show: Boolean) {
        viewModelScope.launch { hubSettingsRepository.setShowCalendar(show) }
    }

    fun setShowTasks(show: Boolean) {
        viewModelScope.launch { hubSettingsRepository.setShowTasks(show) }
    }

    fun setShowMedia(show: Boolean) {
        viewModelScope.launch { hubSettingsRepository.setShowMedia(show) }
    }

    fun setShowTimerAlarmPill(show: Boolean) {
        viewModelScope.launch { hubSettingsRepository.setShowTimerAlarmPill(show) }
    }

    fun setClockOnly() {
        viewModelScope.launch { hubSettingsRepository.setClockOnly() }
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

    // Tasks & Quick Timers
    fun addTask(title: String) {
        viewModelScope.launch { tasksStore.addTask(title) }
    }

    fun toggleTask(id: String) {
        viewModelScope.launch { tasksStore.toggleTask(id) }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch { tasksStore.deleteTask(id) }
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

    private fun showFeedback(message: String) {
        localState.update { it.copy(feedbackMessage = message) }
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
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
        private val smartHomeRepository: SmartHomeRepository,
        private val dashboardPagesRepository: DashboardPagesRepository,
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
                smartHomeRepository = smartHomeRepository,
                dashboardPagesRepository = dashboardPagesRepository,
            ) as T
        }
    }
}
