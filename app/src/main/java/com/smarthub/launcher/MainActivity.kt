package com.smarthub.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.smarthub.launcher.ui.LauncherViewModel
import com.smarthub.launcher.ui.SmartHubLauncherScreen
import com.smarthub.launcher.ui.theme.SmartHubTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels {
        val app = application as SmartHubApplication
        LauncherViewModel.Factory(
            appsRepository = app.appsRepository,
            dockPreferencesRepository = app.dockPreferencesRepository,
            hubSettingsRepository = app.hubSettingsRepository,
            systemStatusMonitor = app.systemStatusMonitor,
            weatherRepository = app.weatherRepository,
            calendarRepository = app.calendarRepository,
            tasksStore = app.tasksStore,
            timerAlarmRepository = app.timerAlarmRepository,
            ambientLightMonitor = app.ambientLightMonitor,
            mediaRepository = app.mediaRepository,
            lyricsRepository = app.lyricsRepository,
            spotifyConnectRepository = app.spotifyConnectRepository,
            googleAccountRepository = app.googleAccountRepository,
            playlistsRepository = app.playlistsRepository,
            smartHomeRepository = app.smartHomeRepository,
            dashboardPagesRepository = app.dashboardPagesRepository,
            geminiAssistantRepository = app.geminiAssistantRepository,
            appUpdateRepository = app.appUpdateRepository,
            voiceEngine = app.voiceEngine,
            wakeWordEngine = app.wakeWordEngine,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as SmartHubApplication).smartHomeRepository.attachGoogleHomeRegistry(activityResultRegistry)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        handleLaunchIntent(intent)

        setContent {
            SmartHubTheme {
                SmartHubLauncherScreen(viewModel = viewModel)
            }
        }
    }

    override fun onDestroy() {
        (application as SmartHubApplication).smartHomeRepository.detachGoogleHomeRegistry(activityResultRegistry)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val dataUri = intent?.data
        if (dataUri != null && dataUri.scheme == "smarthub" && dataUri.host == "spotify-callback") {
            viewModel.handleSpotifyAuthCallback(dataUri)
            intent.data = null
            return
        }
        if (intent?.getBooleanExtra(EXTRA_OPEN_DRAWER, false) == true) {
            viewModel.openDrawer()
            intent.removeExtra(EXTRA_OPEN_DRAWER)
        }
        if (intent?.getBooleanExtra(EXTRA_OPEN_GEMINI, false) == true) {
            viewModel.openGeminiOverlay()
            intent.removeExtra(EXTRA_OPEN_GEMINI)
        }
        if (intent?.getBooleanExtra(EXTRA_OPEN_MUSIC, false) == true) {
            viewModel.requestMusicPage()
            intent.removeExtra(EXTRA_OPEN_MUSIC)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumed()
    }

    override fun onPause() {
        viewModel.onPaused()
        super.onPause()
    }

    companion object {
        const val EXTRA_OPEN_DRAWER = "com.smarthub.launcher.EXTRA_OPEN_DRAWER"
        const val EXTRA_OPEN_GEMINI = "com.smarthub.launcher.EXTRA_OPEN_GEMINI"
        const val EXTRA_OPEN_MUSIC = "com.smarthub.launcher.EXTRA_OPEN_MUSIC"
    }
}
