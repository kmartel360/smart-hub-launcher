package com.smarthub.launcher.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.WeatherMapper
import com.smarthub.launcher.data.model.ActiveTimerItem
import com.smarthub.launcher.data.model.DashboardPage
import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.HubPlaylistItem
import com.smarthub.launcher.data.model.HubWidgetType
import com.smarthub.launcher.data.model.LastPlayedLocalTrack
import com.smarthub.launcher.data.model.SmartHomeDevice
import com.smarthub.launcher.data.model.SpotifyRemoteTrack
import com.smarthub.launcher.data.model.SystemStatus
import com.smarthub.launcher.data.model.YouTubePlaylistTrack
import com.smarthub.launcher.ui.GlanceDataState
import com.smarthub.launcher.ui.ambient.weatherConditionIcon
import com.smarthub.launcher.ui.ambient.weatherConditionTint
import com.smarthub.launcher.ui.theme.HubVisualStyle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DashboardActions(
    val onOpenDrawer: () -> Unit,
    val onOpenQuickAppsPicker: () -> Unit,
    val onOpenAmbientMode: () -> Unit,
    val onOpenHubSettings: () -> Unit,
    val onOpenCalendarShortcut: () -> Unit,
    val onToggleTask: (String) -> Unit,
    val onStartQuickTimer: (String, Int) -> Unit,
    val onCancelTimer: (String) -> Unit,
    val onToggleMediaPlayPause: () -> Unit,
    val onSkipMediaPrevious: () -> Unit,
    val onSkipMediaNext: () -> Unit,
    val onSeekMediaTo: (Long) -> Unit,
    val onToggleMediaShuffle: () -> Unit = {},
    val onCycleMediaRepeat: () -> Unit = {},
    val onTriggerMediaCustomAction: (String) -> Unit = {},
    val onSkipToQueueItem: (Long) -> Unit,
    val onSwitchMediaSession: () -> Unit,
    val onMediaVolumeChange: (Int) -> Unit,
    val onOpenActiveMediaApp: () -> Unit,
    val onOpenMusicPage: () -> Unit,
    val onReturnHomePage: () -> Unit,
    val onLaunchSpotify: () -> Unit,
    val onLaunchYouTubeMusic: () -> Unit,
    val onSelectDefaultMusicService: (DefaultMusicService) -> Unit,
    val onContinueSpotifyOnTablet: (SpotifyRemoteTrack?) -> Unit,
    val onRefreshSpotifyConnect: () -> Unit,
    val onResumeDefaultMusic: () -> Unit,
    val onPlayQuickMusicQuery: (String) -> Unit,
    val onPlayRecentTrack: (LastPlayedLocalTrack) -> Unit,
    val onGrantNotificationAccess: () -> Unit,
    val onOpenOwnAppInfo: () -> Unit,
    val onToggleMusicLyrics: () -> Unit,
    val onSelectMusicUpNext: () -> Unit,
    val onSelectMusicLyrics: () -> Unit,
    val onRetryLyrics: () -> Unit,
    val onToggleSmartDevice: (SmartHomeDevice) -> Unit,
    val onSetSmartBrightness: (SmartHomeDevice, Int) -> Unit,
    val onAdjustSmartClimate: (SmartHomeDevice, Int) -> Unit,
    val onRefreshSmartHome: () -> Unit,
    val onOpenGoogleHomeApp: () -> Unit,
    val onConnectGoogleHome: () -> Unit = {},
    val onStopGeminiSpeaking: () -> Unit = {},
    val onToggleGeminiPin: () -> Unit = {},
    val onExpandGeminiFullCanvas: () -> Unit = {},
    val onDismissGeminiInline: () -> Unit = {},
    val onOpenMusicSources: () -> Unit = {},
    val onReturnToActiveMusicSession: () -> Unit = {},
    val onRefreshMediaSessions: () -> Unit = {},
    val onPlayPlaylist: (HubPlaylistItem) -> Unit = {},
    val onPlayYouTubeTrack: (YouTubePlaylistTrack) -> Unit = {},
    val onLoadYouTubePlaylistTracks: (String) -> Unit = {},
    val onConnectGoogleAccount: () -> Unit = {},
    val onSyncGoogleAccount: () -> Unit = {},
    val onAddCustomPlaylist: (name: String, service: DefaultMusicService, uriOrUrl: String?) -> Unit = { _, _, _ -> },
    val onRemoveCustomPlaylist: (String) -> Unit = {},
)

/**
 * Dynamically renders ANY user-customized [DashboardPage], matching the clean Pure Black
 * Flat Square Smart Hub mockup:
 * - Frameless giant Clock & Date directly on the canvas (centered when Clock-Only,
 *   centered in left pane when paired with clean stacked cards or an inline Gemini answer on the right)
 * - Full Music & Live Synced Lyrics split stage on Music page
 * - Compact Now Playing + Smart Home Control Tile Grid on Smart Home page
 */
@Composable
fun DashboardPageCanvas(
    page: DashboardPage,
    status: SystemStatus,
    glance: GlanceDataState,
    showMusicLyrics: Boolean,
    installedAppCount: Int,
    quickAppCount: Int,
    style: HubVisualStyle,
    actions: DashboardActions,
    showInlineGeminiInPane: Boolean = false,
    isGeminiPinned: Boolean = false,
    showMusicSourcesDashboard: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val widgets = page.widgets

    // Case 1: Dedicated Full Music & Lyrics Stage page
    if (widgets.size == 1 && widgets.first() == HubWidgetType.MUSIC_LYRICS_STAGE) {
        val session = glance.media.activeSession
        if (session != null && !showMusicSourcesDashboard) {
            MusicSplitStage(
                status = status,
                use24HourOverride = glance.settings.use24HourOverride,
                media = glance.media,
                session = session,
                nowElapsedMillis = glance.nowElapsedMillis,
                lyricsState = glance.lyrics,
                showLyrics = showMusicLyrics,
                weather = glance.weather,
                useFahrenheit = glance.settings.useFahrenheit,
                calendarEvents = glance.calendarEvents,
                style = style,
                onToggleShowLyrics = actions.onToggleMusicLyrics,
                onSelectUpNext = actions.onSelectMusicUpNext,
                onSelectLyrics = actions.onSelectMusicLyrics,
                onRetryLyrics = actions.onRetryLyrics,
                onTogglePlayPause = actions.onToggleMediaPlayPause,
                onSkipPrevious = actions.onSkipMediaPrevious,
                onSkipNext = actions.onSkipMediaNext,
                onSeekTo = actions.onSeekMediaTo,
                onToggleShuffle = actions.onToggleMediaShuffle,
                onCycleRepeat = actions.onCycleMediaRepeat,
                onTriggerCustomAction = actions.onTriggerMediaCustomAction,
                onSkipToQueueItem = actions.onSkipToQueueItem,
                onSwitchSession = actions.onSwitchMediaSession,
                onVolumeChange = actions.onMediaVolumeChange,
                onOpenActiveApp = actions.onOpenActiveMediaApp,
                onPlayRecentTrack = actions.onPlayRecentTrack,
                defaultMusicService = glance.settings.defaultMusicService,
                spotifyConnect = glance.spotifyConnect,
                googleAccount = glance.googleAccount,
                customPlaylists = glance.customPlaylists,
                onPlayPlaylist = actions.onPlayPlaylist,
                onPlayYouTubeTrack = actions.onPlayYouTubeTrack,
                onLoadYouTubePlaylistTracks = actions.onLoadYouTubePlaylistTracks,
                onAddCustomPlaylist = actions.onAddCustomPlaylist,
                onRemoveCustomPlaylist = actions.onRemoveCustomPlaylist,
                onConnectGoogleAccount = actions.onConnectGoogleAccount,
                onSyncGoogleAccount = actions.onSyncGoogleAccount,
                onRefreshSpotify = actions.onRefreshSpotifyConnect,
                onOpenSettings = actions.onOpenHubSettings,
                onOpenMusicSources = actions.onOpenMusicSources,
                onReturnToClockView = actions.onReturnHomePage,
                modifier = modifier.fillMaxSize(),
            )
        } else {
            MusicHandoffDashboard(
                defaultService = glance.settings.defaultMusicService,
                media = glance.media,
                spotifyConnect = glance.spotifyConnect,
                googleAccount = glance.googleAccount,
                customPlaylists = glance.customPlaylists,
                style = style,
                onContinueSpotifyOnTablet = actions.onContinueSpotifyOnTablet,
                onRefreshSpotify = actions.onRefreshSpotifyConnect,
                onConnectGoogleAccount = actions.onConnectGoogleAccount,
                onSyncGoogleAccount = actions.onSyncGoogleAccount,
                onRefreshSessions = actions.onRefreshMediaSessions,
                onTogglePlayPause = actions.onToggleMediaPlayPause,
                onSkipPrevious = actions.onSkipMediaPrevious,
                onSkipNext = actions.onSkipMediaNext,
                onPlayQuickQuery = actions.onPlayQuickMusicQuery,
                onPlayRecentTrack = actions.onPlayRecentTrack,
                onPlayPlaylist = actions.onPlayPlaylist,
                onPlayYouTubeTrack = actions.onPlayYouTubeTrack,
                onLoadYouTubePlaylistTracks = actions.onLoadYouTubePlaylistTracks,
                onAddCustomPlaylist = actions.onAddCustomPlaylist,
                onRemoveCustomPlaylist = actions.onRemoveCustomPlaylist,
                onLaunchSpotify = actions.onLaunchSpotify,
                onLaunchYouTubeMusic = actions.onLaunchYouTubeMusic,
                onOpenSettings = actions.onOpenHubSettings,
                onOpenOwnAppInfo = actions.onOpenOwnAppInfo,
                onGrantNotificationAccess = actions.onGrantNotificationAccess,
                onVolumeChange = actions.onMediaVolumeChange,
                onReturnToActiveSession = if (session != null) actions.onReturnToActiveMusicSession else null,
                modifier = modifier.fillMaxSize(),
            )
        }
        return
    }

    // Case 2: Pure Clock-Only Centered Layout (or Clock + Inline Gemini Answer side-by-side!)
    if (widgets.size == 1 && widgets.first() == HubWidgetType.CLOCK_HERO) {
        if (showInlineGeminiInPane) {
            Row(
                modifier = modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FramelessHeroClock(
                    status = status,
                    glance = glance,
                    style = style,
                    centered = true,
                    soloFullscreen = false,
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight(),
                )
                Box(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    InlineGeminiAnswerCard(
                        gemini = glance.gemini,
                        isPinned = isGeminiPinned,
                        style = style,
                        onStopSpeaking = actions.onStopGeminiSpeaking,
                        onTogglePin = actions.onToggleGeminiPin,
                        onExpandFullCanvas = actions.onExpandGeminiFullCanvas,
                        onOpenSettingsForApiKey = actions.onOpenHubSettings,
                        onDismiss = actions.onDismissGeminiInline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 480.dp),
                    )
                }
            }
        } else {
            FramelessHeroClock(
                status = status,
                glance = glance,
                style = style,
                centered = true,
                soloFullscreen = true,
                modifier = modifier.fillMaxSize(),
            )
        }
        return
    }

    // Case 3: Smart Home Dominant Layout (e.g., Small Now Playing + Smart Home Controls)
    if (HubWidgetType.SMART_HOME_TILES in widgets && widgets.size >= 2) {
        val companions = widgets.filterNot { it == HubWidgetType.SMART_HOME_TILES }
        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                companions.forEach { widgetType ->
                    RenderSingleWidget(
                        type = widgetType,
                        status = status,
                        glance = glance,
                        showMusicLyrics = showMusicLyrics,
                        compact = companions.size >= 2,
                        style = style,
                        actions = actions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
            SmartHomeTilesCard(
                smartHome = glance.smartHome,
                style = style,
                onToggleDevice = actions.onToggleSmartDevice,
                onSetBrightness = actions.onSetSmartBrightness,
                onAdjustClimate = actions.onAdjustSmartClimate,
                onRefresh = actions.onRefreshSmartHome,
                onOpenSettings = actions.onOpenHubSettings,
                onOpenGoogleHomeApp = actions.onOpenGoogleHomeApp,
                onConnectGoogleHome = actions.onConnectGoogleHome,
                modifier = Modifier
                    .weight(0.64f)
                    .fillMaxHeight(),
            )
        }
        return
    }

    // Case 4: Classic Mockup Split — Centered Left-Pane Hero Clock + Framed Right Glance Stack
    if (HubWidgetType.CLOCK_HERO in widgets && widgets.size >= 2) {
        val companions = widgets.filterNot { it == HubWidgetType.CLOCK_HERO }
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Pane (54%): Glass Horizon lower-left Pixel-Hub / StandBy hero clock
            FramelessHeroClock(
                status = status,
                glance = glance,
                style = style,
                centered = false,
                soloFullscreen = false,
                bottomAnchored = true,
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight()
                    .padding(start = 12.dp, bottom = 20.dp),
            )

            // Right Pane (46%): Clean, consistent, framed Glass Horizon card stack
            // Morphs smoothly into the integrated Gemini dashboard pane when talking/asking!
            val orderedCompanions = companions.sortedBy { widget ->
                when (widget) {
                    HubWidgetType.WEATHER -> 0
                    HubWidgetType.NOW_PLAYING_COMPACT -> 1
                    HubWidgetType.GOOGLE_CALENDAR -> 2
                    HubWidgetType.TASKS_TIMERS -> 3
                    else -> 4
                }
            }
            Box(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = showInlineGeminiInPane,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "home_right_pane_gemini_transition",
                ) { showingGemini ->
                    if (showingGemini) {
                        InlineGeminiAnswerCard(
                            gemini = glance.gemini,
                            isPinned = isGeminiPinned,
                            style = style,
                            onStopSpeaking = actions.onStopGeminiSpeaking,
                            onTogglePin = actions.onToggleGeminiPin,
                            onExpandFullCanvas = actions.onExpandGeminiFullCanvas,
                            onOpenSettingsForApiKey = actions.onOpenHubSettings,
                            onDismiss = actions.onDismissGeminiInline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp),
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        ) {
                            orderedCompanions.forEach { widgetType ->
                                RenderSingleWidget(
                                    type = widgetType,
                                    status = status,
                                    glance = glance,
                                    showMusicLyrics = showMusicLyrics,
                                    compact = orderedCompanions.size >= 2,
                                    style = style,
                                    actions = actions,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Case 5: Single non-clock widget or arbitrary custom grid
    if (widgets.size == 1) {
        RenderSingleWidget(
            type = widgets.first(),
            status = status,
            glance = glance,
            showMusicLyrics = showMusicLyrics,
            compact = false,
            style = style,
            actions = actions,
            modifier = modifier.fillMaxSize(),
        )
    } else {
        val rows = widgets.chunked(2)
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            rows.forEach { rowWidgets ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    rowWidgets.forEach { widgetType ->
                        RenderSingleWidget(
                            type = widgetType,
                            status = status,
                            glance = glance,
                            showMusicLyrics = showMusicLyrics,
                            compact = true,
                            style = style,
                            actions = actions,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FramelessHeroClock(
    status: SystemStatus,
    glance: GlanceDataState,
    style: HubVisualStyle,
    centered: Boolean,
    soloFullscreen: Boolean = centered,
    bottomAnchored: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val (timeText, amPmText) = status.displayTime(glance.settings.use24HourOverride)

    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = if (bottomAnchored) Arrangement.Bottom else Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = timeText.ifEmpty { "--:--" },
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (soloFullscreen) 142.sp else 116.sp,
                    lineHeight = if (soloFullscreen) 146.sp else 120.sp,
                    fontWeight = if (soloFullscreen) FontWeight.ExtraLight else FontWeight.Light,
                    letterSpacing = if (soloFullscreen) (-4).sp else (-3).sp,
                ),
                color = style.textPrimary,
            )
            if (amPmText.isNotEmpty()) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = amPmText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = if (soloFullscreen) 34.sp else 26.sp,
                        fontWeight = FontWeight.Light,
                    ),
                    color = style.textSecondary,
                    modifier = Modifier.padding(bottom = if (soloFullscreen) 22.dp else 18.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = status.dateText,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = if (soloFullscreen) 28.sp else 23.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = style.textSecondary,
        )

        if (glance.settings.showTimerAlarmPill &&
            (glance.nextAlarmText != null || glance.activeTimers.isNotEmpty())
        ) {
            Spacer(modifier = Modifier.height(18.dp))
            HomeTimerAlarmPills(
                nextAlarmText = glance.nextAlarmText,
                activeTimers = glance.activeTimers,
                nowElapsedMillis = glance.nowElapsedMillis,
                style = style,
                centered = centered,
            )
        }
    }
}

@Composable
private fun HomeTimerAlarmPills(
    nextAlarmText: String?,
    activeTimers: List<ActiveTimerItem>,
    nowElapsedMillis: Long,
    style: HubVisualStyle,
    centered: Boolean,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (nextAlarmText != null) {
            Surface(
                shape = style.pillShape,
                color = style.chipBackground,
                border = BorderStroke(1.dp, style.cardBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(Icons.Rounded.Alarm, null, tint = style.textSecondary, modifier = Modifier.size(16.dp))
                    Text(nextAlarmText, style = MaterialTheme.typography.labelLarge, color = style.textPrimary)
                }
            }
        }

        activeTimers.take(2).forEach { timer ->
            val remSec = ((timer.endElapsedMillis - nowElapsedMillis) / 1000L).coerceAtLeast(0L)
            val fmt = String.format(Locale.getDefault(), "%02d:%02d", remSec / 60L, remSec % 60L)
            Surface(
                shape = style.pillShape,
                color = style.accentWarm.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, style.accentWarm.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(Icons.Rounded.Timer, null, tint = style.accentWarm, modifier = Modifier.size(16.dp))
                    Text("${timer.label} · $fmt", style = MaterialTheme.typography.labelLarge, color = style.accentWarm)
                }
            }
        }
    }
}

@Composable
private fun RenderSingleWidget(
    type: HubWidgetType,
    status: SystemStatus,
    glance: GlanceDataState,
    showMusicLyrics: Boolean,
    compact: Boolean,
    style: HubVisualStyle,
    actions: DashboardActions,
    modifier: Modifier = Modifier,
) {
    when (type) {
        HubWidgetType.CLOCK_HERO -> FramelessHeroClock(
            status = status,
            glance = glance,
            style = style,
            centered = false,
            modifier = modifier,
        )

        HubWidgetType.WEATHER -> WeatherWidgetCard(
            glance = glance,
            compact = compact,
            style = style,
            onClick = actions.onOpenHubSettings,
            modifier = modifier,
        )

        HubWidgetType.GOOGLE_CALENDAR -> CalendarWidgetCard(
            glance = glance,
            style = style,
            onClick = if (glance.hasCalendarPermission) actions.onOpenCalendarShortcut else actions.onOpenHubSettings,
            modifier = modifier,
        )

        HubWidgetType.TASKS_TIMERS -> TasksTimersWidgetCard(
            glance = glance,
            style = style,
            onManage = actions.onOpenHubSettings,
            onToggleTask = actions.onToggleTask,
            onStartQuickTimer = actions.onStartQuickTimer,
            onCancelTimer = actions.onCancelTimer,
            modifier = modifier,
        )

        HubWidgetType.NOW_PLAYING_COMPACT -> HomeMediaPlayerCard(
            media = glance.media,
            nowElapsedMillis = glance.nowElapsedMillis,
            style = style,
            onTogglePlayPause = actions.onToggleMediaPlayPause,
            onSkipPrevious = actions.onSkipMediaPrevious,
            onSkipNext = actions.onSkipMediaNext,
            onSeekTo = actions.onSeekMediaTo,
            onSwitchSession = actions.onSwitchMediaSession,
            onVolumeChange = actions.onMediaVolumeChange,
            onOpenActiveApp = actions.onOpenMusicPage,
            onLaunchSpotify = actions.onLaunchSpotify,
            onLaunchYouTubeMusic = actions.onLaunchYouTubeMusic,
            onGrantNotificationAccess = actions.onGrantNotificationAccess,
            onOpenAppInfo = actions.onOpenOwnAppInfo,
            onToggleShuffle = actions.onToggleMediaShuffle,
            onCycleRepeat = actions.onCycleMediaRepeat,
            onTriggerCustomAction = actions.onTriggerMediaCustomAction,
            defaultService = glance.settings.defaultMusicService,
            compactHomeMode = compact,
            modifier = modifier,
        )

        HubWidgetType.MUSIC_LYRICS_STAGE -> {
            val session = glance.media.activeSession
            if (session != null) {
                MusicSplitStage(
                    status = status,
                    use24HourOverride = glance.settings.use24HourOverride,
                    media = glance.media,
                    session = session,
                    nowElapsedMillis = glance.nowElapsedMillis,
                    lyricsState = glance.lyrics,
                    showLyrics = showMusicLyrics,
                    weather = glance.weather,
                    useFahrenheit = glance.settings.useFahrenheit,
                    calendarEvents = glance.calendarEvents,
                    style = style,
                    onToggleShowLyrics = actions.onToggleMusicLyrics,
                    onSelectUpNext = actions.onSelectMusicUpNext,
                    onSelectLyrics = actions.onSelectMusicLyrics,
                    onRetryLyrics = actions.onRetryLyrics,
                    onTogglePlayPause = actions.onToggleMediaPlayPause,
                    onSkipPrevious = actions.onSkipMediaPrevious,
                    onSkipNext = actions.onSkipMediaNext,
                    onSeekTo = actions.onSeekMediaTo,
                    onToggleShuffle = actions.onToggleMediaShuffle,
                    onCycleRepeat = actions.onCycleMediaRepeat,
                    onTriggerCustomAction = actions.onTriggerMediaCustomAction,
                    onSkipToQueueItem = actions.onSkipToQueueItem,
                    onSwitchSession = actions.onSwitchMediaSession,
                    onVolumeChange = actions.onMediaVolumeChange,
                    onOpenActiveApp = actions.onOpenActiveMediaApp,
                    onPlayRecentTrack = actions.onPlayRecentTrack,
                    defaultMusicService = glance.settings.defaultMusicService,
                    spotifyConnect = glance.spotifyConnect,
                    googleAccount = glance.googleAccount,
                    customPlaylists = glance.customPlaylists,
                    onPlayPlaylist = actions.onPlayPlaylist,
                    onPlayYouTubeTrack = actions.onPlayYouTubeTrack,
                    onLoadYouTubePlaylistTracks = actions.onLoadYouTubePlaylistTracks,
                    onAddCustomPlaylist = actions.onAddCustomPlaylist,
                    onRemoveCustomPlaylist = actions.onRemoveCustomPlaylist,
                    onConnectGoogleAccount = actions.onConnectGoogleAccount,
                    onSyncGoogleAccount = actions.onSyncGoogleAccount,
                    onRefreshSpotify = actions.onRefreshSpotifyConnect,
                    onOpenSettings = actions.onOpenHubSettings,
                    modifier = modifier,
                )
            } else {
                HomeMediaPlayerCard(
                    media = glance.media,
                    nowElapsedMillis = glance.nowElapsedMillis,
                    style = style,
                    onTogglePlayPause = actions.onToggleMediaPlayPause,
                    onSkipPrevious = actions.onSkipMediaPrevious,
                    onSkipNext = actions.onSkipMediaNext,
                    onSeekTo = actions.onSeekMediaTo,
                    onSwitchSession = actions.onSwitchMediaSession,
                    onVolumeChange = actions.onMediaVolumeChange,
                    onOpenActiveApp = actions.onOpenMusicPage,
                    onLaunchSpotify = actions.onLaunchSpotify,
                    onLaunchYouTubeMusic = actions.onLaunchYouTubeMusic,
                    onGrantNotificationAccess = actions.onGrantNotificationAccess,
                    onOpenAppInfo = actions.onOpenOwnAppInfo,
                    defaultService = glance.settings.defaultMusicService,
                    modifier = modifier,
                )
            }
        }

        HubWidgetType.SMART_HOME_TILES -> SmartHomeTilesCard(
            smartHome = glance.smartHome,
            style = style,
            onToggleDevice = actions.onToggleSmartDevice,
            onSetBrightness = actions.onSetSmartBrightness,
            onAdjustClimate = actions.onAdjustSmartClimate,
            onRefresh = actions.onRefreshSmartHome,
            onOpenSettings = actions.onOpenHubSettings,
            onOpenGoogleHomeApp = actions.onOpenGoogleHomeApp,
            onConnectGoogleHome = actions.onConnectGoogleHome,
            modifier = modifier,
        )
    }
}

@Composable
private fun WeatherWidgetCard(
    glance: GlanceDataState,
    compact: Boolean,
    style: HubVisualStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = modifier,
    ) {
        val w = glance.weather
        if (w == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("WEATHER", style = MaterialTheme.typography.labelMedium, color = style.textMuted, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Set your city in Settings", style = MaterialTheme.typography.titleMedium, color = style.textPrimary)
                    Text(
                        text = glance.weatherError ?: "Tap to search city or use tablet location",
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.textSecondary,
                    )
                }
                Icon(Icons.Rounded.WbSunny, null, tint = style.accentWarm, modifier = Modifier.size(36.dp))
            }
        } else {
            val useF = glance.settings.useFahrenheit
            val tempStr = WeatherMapper.formatTemperature(w.tempF, useF)
            val hiStr = WeatherMapper.formatTemperature(w.highF, useF)
            val loStr = WeatherMapper.formatTemperature(w.lowF, useF)
            val icon = weatherConditionIcon(w.condition)
            val tint = weatherConditionTint(w.condition)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = if (compact) 14.dp else 22.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = tempStr,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = if (compact) 42.sp else 54.sp,
                                    lineHeight = if (compact) 44.sp else 56.sp,
                                    fontWeight = FontWeight.Light,
                                ),
                                color = style.textPrimary,
                            )
                            Text(
                                text = w.description,
                                style = MaterialTheme.typography.titleMedium,
                                color = style.textPrimary,
                                modifier = Modifier.padding(bottom = 5.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${w.locationName}  ·  H: $hiStr  L: $loStr",
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(icon, null, tint = tint, modifier = Modifier.size(if (compact) 42.dp else 56.dp))
                }

                if (w.hourly.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(if (compact) 10.dp else 14.dp))
                    HorizontalDivider(color = style.cardBorder)
                    Spacer(modifier = Modifier.height(if (compact) 8.dp else 12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                        w.hourly.take(3).forEach { hr ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(hr.label, style = MaterialTheme.typography.labelMedium, color = style.textMuted)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = WeatherMapper.formatTemperature(hr.tempF, useF),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = style.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarWidgetCard(
    glance: GlanceDataState,
    style: HubVisualStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()) }

    Surface(
        onClick = onClick,
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("UP NEXT", style = MaterialTheme.typography.labelMedium, color = style.textMuted, letterSpacing = 1.sp)
                val first = glance.calendarEvents.firstOrNull()
                if (first != null) {
                    val minsUntil = (first.startMillis - System.currentTimeMillis()) / 60_000L
                    val rel = when {
                        first.isAllDay -> "All day"
                        minsUntil <= 0 -> "Now"
                        minsUntil < 60 -> "in ${minsUntil}m"
                        else -> "in ${minsUntil / 60}h"
                    }
                    Text(rel, style = MaterialTheme.typography.labelMedium, color = style.accent)
                } else {
                    Icon(Icons.Rounded.CalendarMonth, null, tint = style.textMuted, modifier = Modifier.size(18.dp))
                }
            }

            if (!glance.hasCalendarPermission) {
                Text("Tap to connect your synced Google Calendar", style = MaterialTheme.typography.bodyLarge, color = style.textSecondary)
            } else if (glance.calendarEvents.isEmpty()) {
                Text("No upcoming events in the next 48 hours", style = MaterialTheme.typography.bodyLarge, color = style.textSecondary)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    glance.calendarEvents.take(2).forEach { event ->
                        val timeStr = if (event.isAllDay) {
                            "All day"
                        } else {
                            Instant.ofEpochMilli(event.startMillis).atZone(ZoneId.systemDefault()).format(timeFormatter)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(22.dp)
                                        .background(
                                            if (event.colorArgb != 0) Color(event.colorArgb) else style.accent,
                                            shape = style.controlShape,
                                        ),
                                )
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = style.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(timeStr, style = MaterialTheme.typography.bodyMedium, color = style.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TasksTimersWidgetCard(
    glance: GlanceDataState,
    style: HubVisualStyle,
    onManage: () -> Unit,
    onToggleTask: (String) -> Unit,
    onStartQuickTimer: (String, Int) -> Unit,
    onCancelTimer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("TASKS & TIMERS", style = MaterialTheme.typography.labelMedium, color = style.textMuted, letterSpacing = 1.sp)
                Text(
                    text = "+ Manage",
                    style = MaterialTheme.typography.labelMedium,
                    color = style.accent,
                    modifier = Modifier.clickable(onClick = onManage),
                )
            }

            if (glance.tasks.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable(onClick = onManage),
                ) {
                    Icon(Icons.Rounded.CheckCircleOutline, null, tint = style.textMuted, modifier = Modifier.size(18.dp))
                    Text("No reminders yet", style = MaterialTheme.typography.bodyMedium, color = style.textSecondary)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    glance.tasks.take(3).forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleTask(task.id) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(18.dp)
                                    .background(if (task.isDone) style.accent else Color.Transparent, shape = style.controlShape)
                                    .border(1.dp, if (task.isDone) style.accent else style.cardBorder, style.controlShape),
                            ) {
                                if (task.isDone) {
                                    Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(12.dp))
                                }
                            }
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                ),
                                color = if (task.isDone) style.textMuted else style.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (glance.activeTimers.isNotEmpty()) {
                val timer = glance.activeTimers.first()
                val remainingSec = ((timer.endElapsedMillis - glance.nowElapsedMillis) / 1000L).coerceAtLeast(0L)
                val formatted = String.format(Locale.getDefault(), "%02d:%02d", remainingSec / 60L, remainingSec % 60L)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Timer, null, tint = style.accentWarm, modifier = Modifier.size(18.dp))
                        Text("${timer.label} · $formatted", style = MaterialTheme.typography.titleMedium, color = style.accentWarm)
                    }
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.accent,
                        modifier = Modifier.clickable { onCancelTimer(timer.id) },
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(5, 10, 15).forEach { mins ->
                        Surface(
                            onClick = { onStartQuickTimer("${mins}m", mins) },
                            shape = style.controlShape,
                            color = style.chipBackground,
                            border = BorderStroke(1.dp, style.cardBorder),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 8.dp),
                            ) {
                                Text("+${mins}m", style = MaterialTheme.typography.labelMedium, color = style.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
