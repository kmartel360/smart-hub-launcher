package com.smarthub.launcher.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smarthub.launcher.data.model.HubWidgetType
import com.smarthub.launcher.ui.ambient.AmbientDisplayScreen
import com.smarthub.launcher.ui.components.AppActionDialog
import com.smarthub.launcher.ui.components.AppDrawerSheet
import com.smarthub.launcher.ui.components.DashboardActions
import com.smarthub.launcher.ui.components.DashboardPageCanvas
import com.smarthub.launcher.ui.components.GeminiFullCanvasScreen
import com.smarthub.launcher.ui.components.InlineGeminiAnswerCard
import com.smarthub.launcher.ui.components.PageCustomizerDialog
import com.smarthub.launcher.ui.components.PersistentGeminiBottomBar
import com.smarthub.launcher.ui.components.QuickAppsCornerOverlay
import com.smarthub.launcher.ui.components.QuickAppsPickerDialog
import com.smarthub.launcher.ui.components.SmartHubSettingsSheet
import com.smarthub.launcher.ui.components.StatusHeader
import com.smarthub.launcher.ui.theme.resolveHubVisualStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SmartHubLauncherScreen(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val homeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onResumed()
    }

    val dreamSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { }

    val notificationAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onResumed()
    }

    val googleAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.handleGoogleAuthResult(result.data)
    }

    val triggerConnectGoogleAccount: () -> Unit = {
        viewModel.beginConnectGoogleAccount { intentSender ->
            googleAuthLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.onPermissionsChanged()
    }

    val context = LocalContext.current
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.toggleVoiceListening()
        } else {
            viewModel.openGeminiOverlay()
        }
    }

    val triggerMicListening: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.toggleVoiceListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeFeedbackMessage()
    }

    val pages = state.pages
    val isMusicPlaying = state.glance.media.activeSession?.isPlaying == true
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pages.size.coerceAtLeast(1) })

    val musicPageIndex = remember(pages) {
        pages.indexOfFirst { HubWidgetType.MUSIC_LYRICS_STAGE in it.widgets }
    }

    // Smoothly auto-focus the Music page when playback starts, while letting the user
    // swipe freely between Home, Music, Smart Home, and any custom pages.
    var wasPlaying by remember { mutableStateOf(isMusicPlaying) }
    LaunchedEffect(isMusicPlaying, musicPageIndex) {
        if (isMusicPlaying && !wasPlaying && musicPageIndex >= 0 && pagerState.currentPage != musicPageIndex) {
            pagerState.animateScrollToPage(musicPageIndex)
        }
        wasPlaying = isMusicPlaying
    }

    // Navigate directly to Music page when Gemini executes "show lyrics" / "show up next"
    LaunchedEffect(state.requestedMusicPageTick) {
        if (state.requestedMusicPageTick > 0 && musicPageIndex >= 0 && pagerState.currentPage != musicPageIndex) {
            pagerState.animateScrollToPage(musicPageIndex)
        }
    }

    // Track last user interaction for optional in-app auto-idle Ambient Mode
    var lastInteractionMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val idleTimeoutSec = state.glance.settings.ambientIdleTimeoutSeconds
    val canAutoEnterAmbient = idleTimeoutSec > 0 &&
        !state.isAmbientModeOpen &&
        !state.isDrawerOpen &&
        !state.isSettingsOpen &&
        !state.isGeminiOverlayOpen &&
        !state.isQuickAppsMenuOpen &&
        !state.isQuickAppsPickerOpen &&
        state.editingPageId == null &&
        state.selectedApp == null

    LaunchedEffect(lastInteractionMillis, idleTimeoutSec, canAutoEnterAmbient) {
        if (!canAutoEnterAmbient) return@LaunchedEffect
        delay(idleTimeoutSec * 1000L)
        viewModel.openAmbientMode()
    }

    val homeStyle = resolveHubVisualStyle(
        settings = state.glance.settings,
        weatherCondition = state.glance.weather?.condition,
        ambientLux = state.glance.ambientLux,
        allowAutoNightDim = false,
    )

    val ambientStyle = resolveHubVisualStyle(
        settings = state.glance.settings,
        weatherCondition = state.glance.weather?.condition,
        ambientLux = state.glance.ambientLux,
        allowAutoNightDim = true,
    )

    val activeCornerStyle = if (state.isAmbientModeOpen) ambientStyle else homeStyle
    val currentPageObj = pages.getOrNull(pagerState.currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))

    val geminiState = state.glance.gemini
    val hasInlineGeminiContent = state.geminiDisplayMode == GeminiDisplayMode.INLINE &&
        (geminiState.isListening || geminiState.isThinking || geminiState.isSpeaking || !geminiState.errorMessage.isNullOrBlank() || geminiState.messages.isNotEmpty())
    val currentPageSupportsPaneGemini = !state.isAmbientModeOpen &&
        currentPageObj != null &&
        HubWidgetType.CLOCK_HERO in currentPageObj.widgets &&
        HubWidgetType.SMART_HOME_TILES !in currentPageObj.widgets &&
        HubWidgetType.MUSIC_LYRICS_STAGE !in currentPageObj.widgets

    // Gentle 14s auto-dismiss of unpinned inline Gemini answers after speaking finishes
    LaunchedEffect(
        state.geminiDisplayMode,
        state.isGeminiPinned,
        state.isGeminiTyping,
        geminiState.isListening,
        geminiState.isThinking,
        geminiState.isSpeaking,
        geminiState.messages.size,
    ) {
        val shouldAutoHide = state.geminiDisplayMode == GeminiDisplayMode.INLINE &&
            !state.isGeminiPinned &&
            !state.isGeminiTyping &&
            !geminiState.isListening &&
            !geminiState.isThinking &&
            !geminiState.isSpeaking &&
            (geminiState.messages.isNotEmpty() || !geminiState.errorMessage.isNullOrBlank())
        if (shouldAutoHide) {
            delay(14_000L)
            viewModel.closeGeminiOverlay()
        }
    }

    val hasActiveOverlay = state.selectedApp != null ||
        state.editingPageId != null ||
        state.isGeminiOverlayOpen ||
        state.isGeminiTyping ||
        hasInlineGeminiContent ||
        state.isQuickAppsPickerOpen ||
        state.isQuickAppsMenuOpen ||
        state.isSettingsOpen ||
        state.isDrawerOpen ||
        state.isAmbientModeOpen

    BackHandler(enabled = hasActiveOverlay || state.isDefaultHome) {
        when {
            state.selectedApp != null -> viewModel.dismissAppActions()
            state.editingPageId != null -> viewModel.closePageCustomizer()
            state.isGeminiOverlayOpen -> viewModel.closeGeminiOverlay()
            state.isGeminiTyping -> viewModel.closeGeminiTyping()
            hasInlineGeminiContent -> viewModel.closeGeminiOverlay()
            state.isQuickAppsPickerOpen -> viewModel.closeQuickAppsPicker()
            state.isQuickAppsMenuOpen -> viewModel.closeQuickAppsMenu()
            state.isSettingsOpen -> viewModel.closeSettings()
            state.isDrawerOpen -> viewModel.closeDrawer()
            state.isAmbientModeOpen -> viewModel.exitAmbientMode()
            pagerState.currentPage != 0 -> coroutineScope.launch { pagerState.animateScrollToPage(0) }
        }
    }

    val dashboardActions = remember(musicPageIndex) {
        DashboardActions(
            onOpenDrawer = viewModel::openDrawer,
            onOpenQuickAppsPicker = viewModel::openQuickAppsPicker,
            onOpenAmbientMode = viewModel::openAmbientMode,
            onOpenHubSettings = viewModel::openSettings,
            onOpenCalendarShortcut = {
                viewModel.launchFirstMatchingPackage(
                    candidatePackages = listOf("com.google.android.calendar", "com.android.calendar"),
                    fallbackName = "Calendar",
                )
            },
            onToggleTask = viewModel::toggleTask,
            onStartQuickTimer = viewModel::startQuickTimer,
            onCancelTimer = viewModel::cancelTimer,
            onToggleMediaPlayPause = viewModel::toggleMediaPlayPause,
            onSkipMediaPrevious = viewModel::skipMediaPrevious,
            onSkipMediaNext = viewModel::skipMediaNext,
            onSeekMediaTo = viewModel::seekMediaTo,
            onToggleMediaShuffle = viewModel::toggleMediaShuffle,
            onCycleMediaRepeat = viewModel::cycleMediaRepeat,
            onTriggerMediaCustomAction = viewModel::triggerMediaCustomAction,
            onSkipToQueueItem = viewModel::skipToQueueItem,
            onSwitchMediaSession = viewModel::switchMediaSession,
            onMediaVolumeChange = viewModel::setMediaVolume,
            onOpenActiveMediaApp = viewModel::openActiveMediaApp,
            onOpenMusicPage = {
                if (musicPageIndex >= 0) {
                    coroutineScope.launch { pagerState.animateScrollToPage(musicPageIndex) }
                } else {
                    viewModel.openActiveMediaApp()
                }
            },
            onReturnHomePage = {
                coroutineScope.launch { pagerState.animateScrollToPage(0) }
            },
            onLaunchSpotify = viewModel::launchSpotify,
            onLaunchYouTubeMusic = viewModel::launchYouTubeMusic,
            onSelectDefaultMusicService = viewModel::setDefaultMusicService,
            onContinueSpotifyOnTablet = viewModel::continueSpotifyOnTablet,
            onRefreshSpotifyConnect = viewModel::refreshSpotifyConnect,
            onResumeDefaultMusic = viewModel::resumeDefaultMusic,
            onPlayQuickMusicQuery = viewModel::playQueryOnDefaultMusic,
            onPlayRecentTrack = viewModel::playLocalHistoryTrack,
            onGrantNotificationAccess = {
                notificationAccessLauncher.launch(viewModel.createNotificationAccessIntent())
            },
            onOpenOwnAppInfo = viewModel::openOwnAppInfo,
            onToggleMusicLyrics = viewModel::toggleMusicLyrics,
            onSelectMusicUpNext = viewModel::selectMusicUpNext,
            onSelectMusicLyrics = viewModel::selectMusicLyrics,
            onRetryLyrics = viewModel::retryLyrics,
            onToggleSmartDevice = viewModel::toggleSmartDevice,
            onSetSmartBrightness = viewModel::setSmartBrightness,
            onAdjustSmartClimate = viewModel::adjustSmartClimate,
            onRefreshSmartHome = viewModel::refreshSmartHome,
            onOpenGoogleHomeApp = viewModel::openGoogleHomeApp,
            onConnectGoogleHome = viewModel::connectGoogleHome,
            onStopGeminiSpeaking = viewModel::stopGeminiSpeaking,
            onToggleGeminiPin = viewModel::toggleGeminiPinned,
            onExpandGeminiFullCanvas = viewModel::expandGeminiFullCanvas,
            onDismissGeminiInline = viewModel::closeGeminiOverlay,
            onOpenMusicSources = viewModel::openMusicSources,
            onReturnToActiveMusicSession = viewModel::returnToActiveMusicSession,
            onRefreshMediaSessions = viewModel::refreshMediaSessions,
            onPlayPlaylist = viewModel::playPlaylist,
            onPlayYouTubeTrack = viewModel::playYouTubeTrack,
            onLoadYouTubePlaylistTracks = viewModel::loadYouTubePlaylistTracks,
            onConnectGoogleAccount = triggerConnectGoogleAccount,
            onSyncGoogleAccount = viewModel::syncGoogleAccount,
            onAddCustomPlaylist = viewModel::addCustomPlaylist,
            onRemoveCustomPlaylist = viewModel::removeCustomPlaylist,
        )
    }

    var accumulatedSwipeY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(homeStyle.backgroundBrush)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(pass = PointerEventPass.Initial)
                        lastInteractionMillis = System.currentTimeMillis()
                    }
                }
            }
            .pointerInput(
                state.isDrawerOpen,
                state.isAmbientModeOpen,
                state.isSettingsOpen,
                state.isQuickAppsMenuOpen,
                state.isGeminiOverlayOpen,
                state.editingPageId,
            ) {
                if (!state.isDrawerOpen && !state.isAmbientModeOpen && !state.isSettingsOpen &&
                    !state.isQuickAppsMenuOpen && !state.isGeminiOverlayOpen && state.editingPageId == null
                ) {
                    detectVerticalDragGestures(
                        onDragStart = { accumulatedSwipeY = 0f },
                        onDragEnd = {
                            if (accumulatedSwipeY < -110f) {
                                viewModel.openDrawer()
                            }
                            accumulatedSwipeY = 0f
                        },
                        onVerticalDrag = { _, dragAmount ->
                            accumulatedSwipeY += dragAmount
                        },
                    )
                }
            },
    ) {
        // Subtle ambient glow when enabled by theme (off on Pure Black)
        if (homeStyle.glowPrimary != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(homeStyle.glowPrimary, Color.Transparent),
                            center = Offset(300f, 220f),
                            radius = 900f,
                        ),
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(homeStyle.glowSecondary, Color.Transparent),
                            center = Offset(1700f, 950f),
                            radius = 950f,
                        ),
                    ),
            )
        }

        // Main Customizable Multi-Page Dashboard (Default: Home | Music | Smart Home)
        // Bottom Gemini bar is embedded cleanly inside this Column so page content NEVER overlaps it.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StatusHeader(
                status = state.systemStatus,
                style = homeStyle,
                currentPageTitle = currentPageObj?.title ?: "Smart Hub",
                isDefaultHome = state.isDefaultHome,
                onSetDefaultHomeClick = {
                    homeRoleLauncher.launch(viewModel.createRequestHomeRoleIntent())
                },
                onEditPageClick = {
                    currentPageObj?.let { viewModel.openPageCustomizer(it.id) }
                },
                onOpenAmbientClick = viewModel::openAmbientMode,
                onOpenHubSettingsClick = viewModel::openSettings,
                onSystemSettingsClick = viewModel::openSystemSettings,
            )

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalPager(
                state = pagerState,
                pageSpacing = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { pageIdx ->
                val page = pages.getOrNull(pageIdx) ?: return@HorizontalPager
                DashboardPageCanvas(
                    page = page,
                    status = state.systemStatus,
                    glance = state.glance,
                    showMusicLyrics = state.showMusicLyrics,
                    installedAppCount = state.allApps.size,
                    quickAppCount = state.dockApps.size,
                    style = homeStyle,
                    actions = dashboardActions,
                    showInlineGeminiInPane = hasInlineGeminiContent && pageIdx == pagerState.currentPage,
                    isGeminiPinned = state.isGeminiPinned,
                    showMusicSourcesDashboard = state.showMusicSourcesDashboard,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Integrated Glass Horizon Gemini panel inside the dashboard Column on Music / Smart Home pages
            // (On Home, Gemini morphs natively inside the right frosted-glass column — zero floating popup box!)
            AnimatedVisibility(
                visible = hasInlineGeminiContent &&
                    !currentPageSupportsPaneGemini &&
                    !state.isAmbientModeOpen &&
                    !state.isSettingsOpen &&
                    !state.isDrawerOpen,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    InlineGeminiAnswerCard(
                        gemini = state.glance.gemini,
                        isPinned = state.isGeminiPinned,
                        style = homeStyle,
                        compactStrip = true,
                        onStopSpeaking = viewModel::stopGeminiSpeaking,
                        onTogglePin = viewModel::toggleGeminiPinned,
                        onExpandFullCanvas = viewModel::expandGeminiFullCanvas,
                        onOpenSettingsForApiKey = {
                            viewModel.closeGeminiOverlay()
                            viewModel.openSettings()
                        },
                        onDismiss = viewModel::closeGeminiOverlay,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            PersistentGeminiBottomBar(
                currentPage = pagerState.currentPage,
                isMusicPlaying = isMusicPlaying,
                style = homeStyle,
                subtleMode = false,
                gemini = state.glance.gemini,
                isTyping = state.isGeminiTyping,
                pageLabels = pages.map { it.title },
                activeWakePhrase = state.glance.wakeWord.takeIf { it.isListening }?.wakePhrase,
                embeddedInColumn = true,
                onSelectPage = { target ->
                    coroutineScope.launch { pagerState.animateScrollToPage(target) }
                },
                onOpenGeminiOverlay = viewModel::openGeminiTyping,
                onCloseTyping = viewModel::closeGeminiTyping,
                onSubmitQuery = viewModel::handleGeminiCommand,
                onStartVoiceMic = triggerMicListening,
                onStopSpeaking = viewModel::stopGeminiSpeaking,
            )
        }

        // Full-screen Ambient Display Overlay
        AnimatedVisibility(
            visible = state.isAmbientModeOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            AmbientDisplayScreen(
                status = state.systemStatus,
                glance = state.glance,
                showMusicLyrics = state.showMusicLyrics,
                onWake = viewModel::exitAmbientMode,
                onOpenSettings = {
                    viewModel.exitAmbientMode()
                    viewModel.openSettings()
                },
                onOpenGeminiOverlay = viewModel::openGeminiOverlay,
                onLaunchVoiceAssist = triggerMicListening,
                onToggleTask = viewModel::toggleTask,
                onToggleMusicLyrics = viewModel::toggleMusicLyrics,
                onSelectMusicUpNext = viewModel::selectMusicUpNext,
                onSelectMusicLyrics = viewModel::selectMusicLyrics,
                onRetryLyrics = viewModel::retryLyrics,
                onToggleMediaPlayPause = viewModel::toggleMediaPlayPause,
                onSkipMediaPrevious = viewModel::skipMediaPrevious,
                onSkipMediaNext = viewModel::skipMediaNext,
                onSeekMediaTo = viewModel::seekMediaTo,
                onSkipToQueueItem = viewModel::skipToQueueItem,
                onSwitchMediaSession = viewModel::switchMediaSession,
                onMediaVolumeChange = viewModel::setMediaVolume,
                onOpenActiveMediaApp = viewModel::openActiveMediaApp,
                onLaunchSpotify = viewModel::launchSpotify,
                onLaunchYouTubeMusic = viewModel::launchYouTubeMusic,
                onGrantNotificationAccess = {
                    notificationAccessLauncher.launch(viewModel.createNotificationAccessIntent())
                },
            )
        }

        // Smart Hub Settings Overlay
        AnimatedVisibility(
            visible = state.isSettingsOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SmartHubSettingsSheet(
                glance = state.glance,
                style = homeStyle,
                cityQuery = state.citySearchQuery,
                cityResults = state.citySearchResults,
                isSearchingCities = state.isSearchingCities,
                onSetShowWeather = viewModel::setShowWeather,
                onSetShowCalendar = viewModel::setShowCalendar,
                onSetShowTasks = viewModel::setShowTasks,
                onSetShowMedia = viewModel::setShowMedia,
                onSetShowTimerPill = viewModel::setShowTimerAlarmPill,
                onClockOnlyPreset = viewModel::setClockOnly,
                onSetUseFahrenheit = viewModel::setUseFahrenheit,
                onSetTimeFormat = viewModel::setTimeFormatOverride,
                onSetAutoNightDim = viewModel::setAutoNightDim,
                onSetIdleTimeout = viewModel::setIdleTimeoutSeconds,
                onCityQueryChange = viewModel::updateCitySearchQuery,
                onSelectCity = viewModel::selectCity,
                onRequestLocationPermission = {
                    permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION))
                },
                onRequestCalendarPermission = {
                    permissionLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR))
                },
                onOpenOwnAppInfo = viewModel::openOwnAppInfo,
                onOpenNotificationAccessSettings = {
                    notificationAccessLauncher.launch(viewModel.createNotificationAccessIntent())
                },
                onSetDefaultMusicService = viewModel::setDefaultMusicService,
                onSaveSpotifyClientId = viewModel::saveSpotifyClientId,
                onBeginSpotifySignIn = viewModel::beginSpotifySignIn,
                onRefreshSpotifyConnect = viewModel::refreshSpotifyConnect,
                onDisconnectSpotify = viewModel::disconnectSpotify,
                onConnectGoogleAccount = triggerConnectGoogleAccount,
                onSyncGoogleAccount = viewModel::syncGoogleAccount,
                onDisconnectGoogleAccount = viewModel::disconnectGoogleAccount,
                onSetDefaultHomeClick = {
                    homeRoleLauncher.launch(viewModel.createRequestHomeRoleIntent())
                },
                onOpenDreamSettings = {
                    dreamSettingsLauncher.launch(viewModel.createDreamSettingsIntent())
                },
                onSetSmartHomeProvider = viewModel::setSmartHomeProvider,
                onSaveHomeAssistant = viewModel::saveHomeAssistantCredentials,
                onOpenGoogleHomeApp = viewModel::openGoogleHomeApp,
                onConnectGoogleHome = viewModel::connectGoogleHome,
                onSaveGeminiApiKey = viewModel::saveGeminiApiKey,
                onSetGeminiModel = viewModel::setGeminiModel,
                onSetGeminiSpeakResponses = viewModel::setGeminiSpeakResponses,
                onSetGeminiGoogleSearch = viewModel::setGeminiGoogleSearch,
                onDownloadWakeWordModel = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                    }
                    viewModel.downloadWakeWordModel()
                },
                onSetWakeWordEnabled = { enable ->
                    if (enable && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                    }
                    viewModel.setWakeWordEnabled(enable)
                },
                onSetWakeWordOnlyWhenCharging = viewModel::setWakeWordOnlyWhenCharging,
                onSaveWakeWordPhrase = viewModel::saveWakeWordPhrase,
                onStartTeachingWakeWord = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                    } else {
                        viewModel.startTeachingWakeWord()
                    }
                },
                onCancelTeachingWakeWord = viewModel::cancelTeachingWakeWord,
                onClearLearnedWakeAliases = viewModel::clearLearnedWakeAliases,
                onSaveUpdateConfig = viewModel::saveAppUpdateConfig,
                onCheckForUpdates = viewModel::checkForAppUpdates,
                onDownloadAndInstallUpdate = viewModel::downloadAndInstallUpdate,
                onAddTask = viewModel::addTask,
                onToggleTask = viewModel::toggleTask,
                onDeleteTask = viewModel::deleteTask,
                onStartQuickTimer = viewModel::startQuickTimer,
                onPreviewAmbient = viewModel::openAmbientMode,
                onClose = viewModel::closeSettings,
            )
        }

        // Persistent Bottom-Left Quick Access Apps Button + 5-App Menu + More Apps
        // Visible on EVERY page (Home, Music, Smart Home, Custom Pages, Ambient Mode, and Settings)
        if (!state.isDrawerOpen && !state.isGeminiOverlayOpen) {
            QuickAppsCornerOverlay(
                quickApps = state.dockApps,
                totalAppCount = state.allApps.size,
                isMenuOpen = state.isQuickAppsMenuOpen,
                style = activeCornerStyle,
                subtleTrigger = state.isAmbientModeOpen,
                onToggleMenu = viewModel::toggleQuickAppsMenu,
                onDismissMenu = viewModel::closeQuickAppsMenu,
                onLaunchApp = viewModel::launchApp,
                onLongPressApp = viewModel::selectAppForActions,
                onOpenMoreApps = viewModel::openDrawer,
                onOpenPicker = viewModel::openQuickAppsPicker,
            )
        }

        // Edge-to-Edge Full Canvas Gemini View (only when user taps Expand for long recipes / threads)
        AnimatedVisibility(
            visible = state.geminiDisplayMode == GeminiDisplayMode.FULL_CANVAS,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            GeminiFullCanvasScreen(
                gemini = state.glance.gemini,
                style = activeCornerStyle,
                onSubmitQuery = viewModel::handleGeminiCommand,
                onToggleMic = triggerMicListening,
                onToggleSpeakResponses = viewModel::setGeminiSpeakResponses,
                onStopSpeaking = viewModel::stopGeminiSpeaking,
                onResetChat = viewModel::resetGeminiChat,
                onCollapseToInline = viewModel::collapseGeminiToInline,
                onOpenSettingsForApiKey = {
                    viewModel.closeGeminiOverlay()
                    viewModel.openSettings()
                },
                onDismiss = viewModel::closeGeminiOverlay,
            )
        }

        // Full Scrollable App Drawer Overlay
        AnimatedVisibility(
            visible = state.isDrawerOpen,
            enter = slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut(),
        ) {
            AppDrawerSheet(
                apps = state.filteredApps,
                totalAppCount = state.allApps.size,
                pinnedKeys = state.pinnedKeys,
                searchQuery = state.searchQuery,
                style = homeStyle,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onLaunchApp = viewModel::launchApp,
                onLongPressApp = viewModel::selectAppForActions,
                onClose = viewModel::closeDrawer,
            )
        }

        // Per-Page Widget Customizer Dialog
        state.editingPageId?.let { editId ->
            pages.firstOrNull { it.id == editId }?.let { pageToEdit ->
                PageCustomizerDialog(
                    page = pageToEdit,
                    totalPages = pages.size,
                    style = homeStyle,
                    onSavePage = viewModel::savePage,
                    onAddNewPage = { title ->
                        viewModel.addNewPage(title)
                        coroutineScope.launch {
                            delay(150L)
                            pagerState.animateScrollToPage(pages.size)
                        }
                    },
                    onDeletePage = viewModel::deletePage,
                    onResetDefaultPages = viewModel::resetDefaultPages,
                    onDismiss = viewModel::closePageCustomizer,
                )
            }
        }

        // 5-App Quick Access Picker Dialog
        if (state.isQuickAppsPickerOpen) {
            QuickAppsPickerDialog(
                allApps = state.allApps,
                selectedKeys = state.pinnedKeyOrder,
                style = homeStyle,
                onSaveSelection = viewModel::saveQuickAppsSelection,
                onDismiss = viewModel::closeQuickAppsPicker,
            )
        }

        // App Action Dialog
        state.selectedApp?.let { app ->
            AppActionDialog(
                app = app,
                isPinned = app.componentKey in state.pinnedKeys,
                onLaunch = { viewModel.launchApp(app) },
                onTogglePin = { viewModel.togglePinApp(app) },
                onMoveLeft = { viewModel.moveDockApp(app, -1) },
                onMoveRight = { viewModel.moveDockApp(app, +1) },
                onOpenAppInfo = { viewModel.openAppInfo(app) },
                onDismiss = viewModel::dismissAppActions,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 84.dp),
        )
    }
}
