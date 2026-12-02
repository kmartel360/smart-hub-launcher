package com.smarthub.launcher

import android.app.Application
import com.smarthub.launcher.data.AmbientLightMonitor
import com.smarthub.launcher.data.AppUpdateRepository
import com.smarthub.launcher.data.AppsRepository
import com.smarthub.launcher.data.CalendarRepository
import com.smarthub.launcher.data.CrashLogStore
import com.smarthub.launcher.data.DashboardPagesRepository
import com.smarthub.launcher.data.DockPreferencesRepository
import com.smarthub.launcher.data.GeminiAssistantRepository
import com.smarthub.launcher.data.GoogleAccountRepository
import com.smarthub.launcher.data.HubSettingsRepository
import com.smarthub.launcher.data.LocalTasksRepository
import com.smarthub.launcher.data.LyricsRepository
import com.smarthub.launcher.data.MediaRepository
import com.smarthub.launcher.data.PlaylistsRepository
import com.smarthub.launcher.data.SmartHomeRepository
import com.smarthub.launcher.data.SpotifyConnectRepository
import com.smarthub.launcher.data.SystemStatusMonitor
import com.smarthub.launcher.data.TasksStore
import com.smarthub.launcher.data.TimerAlarmRepository
import com.smarthub.launcher.data.WeatherRepository
import com.smarthub.launcher.voice.SmartHubVoiceEngine
import com.smarthub.launcher.voice.WakeWordEngine
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SmartHubApplication : Application() {
    private val appExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        CrashLogStore.recordNonFatal(this, "AppScope", throwable)
    }

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + appExceptionHandler)

    lateinit var appsRepository: AppsRepository
        private set

    lateinit var dockPreferencesRepository: DockPreferencesRepository
        private set

    lateinit var hubSettingsRepository: HubSettingsRepository
        private set

    lateinit var systemStatusMonitor: SystemStatusMonitor
        private set

    lateinit var weatherRepository: WeatherRepository
        private set

    lateinit var calendarRepository: CalendarRepository
        private set

    lateinit var tasksStore: TasksStore
        private set

    lateinit var timerAlarmRepository: TimerAlarmRepository
        private set

    lateinit var ambientLightMonitor: AmbientLightMonitor
        private set

    lateinit var mediaRepository: MediaRepository
        private set

    lateinit var lyricsRepository: LyricsRepository
        private set

    lateinit var spotifyConnectRepository: SpotifyConnectRepository
        private set

    lateinit var googleAccountRepository: GoogleAccountRepository
        private set

    lateinit var playlistsRepository: PlaylistsRepository
        private set

    lateinit var smartHomeRepository: SmartHomeRepository
        private set

    lateinit var dashboardPagesRepository: DashboardPagesRepository
        private set

    lateinit var geminiAssistantRepository: GeminiAssistantRepository
        private set

    lateinit var appUpdateRepository: AppUpdateRepository
        private set

    lateinit var voiceEngine: SmartHubVoiceEngine
        private set

    lateinit var wakeWordEngine: WakeWordEngine
        private set

    override fun onCreate() {
        super.onCreate()
        CrashLogStore.install(this)
        appsRepository = AppsRepository(applicationContext, applicationScope)
        dockPreferencesRepository = DockPreferencesRepository(applicationContext)
        hubSettingsRepository = HubSettingsRepository(applicationContext)
        systemStatusMonitor = SystemStatusMonitor(applicationContext, applicationScope)
        weatherRepository = WeatherRepository(applicationContext)
        calendarRepository = CalendarRepository(applicationContext)
        tasksStore = LocalTasksRepository(applicationContext)
        timerAlarmRepository = TimerAlarmRepository(applicationContext, applicationScope)
        ambientLightMonitor = AmbientLightMonitor(applicationContext)
        mediaRepository = MediaRepository(applicationContext)
        lyricsRepository = LyricsRepository()
        spotifyConnectRepository = SpotifyConnectRepository(applicationContext)
        googleAccountRepository = GoogleAccountRepository(applicationContext)
        playlistsRepository = PlaylistsRepository(applicationContext)
        smartHomeRepository = SmartHomeRepository(applicationContext)
        dashboardPagesRepository = DashboardPagesRepository(applicationContext)
        geminiAssistantRepository = GeminiAssistantRepository(applicationContext)
        appUpdateRepository = AppUpdateRepository(applicationContext)
        voiceEngine = SmartHubVoiceEngine(applicationContext).apply {
            setSpeakingListener { speaking -> geminiAssistantRepository.updateSpeakingStatus(speaking) }
        }
        wakeWordEngine = WakeWordEngine(applicationContext, applicationScope)

        applicationScope.launch { smartHomeRepository.initializeAndRefresh() }
        applicationScope.launch { spotifyConnectRepository.initializeAndRefresh() }
        applicationScope.launch { googleAccountRepository.initializeAndSyncIfConnected() }
        applicationScope.launch { geminiAssistantRepository.initialize() }
        applicationScope.launch { appUpdateRepository.initialize() }
        applicationScope.launch { wakeWordEngine.initialize() }
        startBackgroundRefreshLoops()
    }

    private fun startBackgroundRefreshLoops() {
        // Periodic weather refresh (every 20 minutes)
        applicationScope.launch {
            while (isActive) {
                val settings = hubSettingsRepository.settings.first()
                weatherRepository.refreshWeather(
                    latitude = settings.latitude,
                    longitude = settings.longitude,
                    locationLabel = settings.cityName,
                )
                delay(20L * 60L * 1000L)
            }
        }

        // Periodic Google Calendar, Google Account Hub & system alarm refresh (every 5 minutes)
        applicationScope.launch {
            while (isActive) {
                calendarRepository.refreshUpcomingEvents()
                timerAlarmRepository.refreshNextAlarm()
                if (googleAccountRepository.state.value.isConnected) {
                    googleAccountRepository.syncAll()
                }
                delay(5L * 60L * 1000L)
            }
        }

        // Periodic Spotify Connect refresh (every 60s when signed in) so car playback appears automatically
        applicationScope.launch {
            while (isActive) {
                delay(60L * 1000L)
                if (spotifyConnectRepository.state.value.isConnected) {
                    spotifyConnectRepository.refreshRemoteState()
                }
            }
        }
    }
}
