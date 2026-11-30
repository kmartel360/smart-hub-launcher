package com.smarthub.launcher.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.WeatherMapper
import com.smarthub.launcher.data.model.DashboardPage
import com.smarthub.launcher.data.model.HubWidgetType
import com.smarthub.launcher.data.model.SmartHomeDevice
import com.smarthub.launcher.data.model.SystemStatus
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
    val onSkipToQueueItem: (Long) -> Unit,
    val onSwitchMediaSession: () -> Unit,
    val onMediaVolumeChange: (Int) -> Unit,
    val onOpenActiveMediaApp: () -> Unit,
    val onOpenMusicPage: () -> Unit,
    val onReturnHomePage: () -> Unit,
    val onLaunchSpotify: () -> Unit,
    val onLaunchYouTubeMusic: () -> Unit,
    val onGrantNotificationAccess: () -> Unit,
    val onToggleMusicLyrics: () -> Unit,
    val onSelectMusicUpNext: () -> Unit,
    val onSelectMusicLyrics: () -> Unit,
    val onRetryLyrics: () -> Unit,
    val onToggleSmartDevice: (SmartHomeDevice) -> Unit,
    val onSetSmartBrightness: (SmartHomeDevice, Int) -> Unit,
    val onAdjustSmartClimate: (SmartHomeDevice, Int) -> Unit,
    val onRefreshSmartHome: () -> Unit,
    val onOpenGoogleHomeApp: () -> Unit,
)

/**
 * Dynamically renders ANY user-customized [DashboardPage] and its chosen [HubWidgetType] list.
 * Adapts cleanly for:
 * - Full Music & Lyrics pages
 * - Classic Home Glance pages (Hero Clock + 2x2 Grid)
 * - Smart Home + Small Now Playing (or any companion widgets) pages
 * - Arbitrary user-composed custom pages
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
    modifier: Modifier = Modifier,
) {
    val widgets = page.widgets

    // Case 1: Dedicated Full Music & Lyrics Stage page
    if (widgets.size == 1 && widgets.first() == HubWidgetType.MUSIC_LYRICS_STAGE) {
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
                onSkipToQueueItem = actions.onSkipToQueueItem,
                onSwitchSession = actions.onSwitchMediaSession,
                onVolumeChange = actions.onMediaVolumeChange,
                onOpenActiveApp = actions.onOpenActiveMediaApp,
                onReturnToClockView = actions.onReturnHomePage,
                modifier = modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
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
                    onOpenActiveApp = actions.onOpenActiveMediaApp,
                    onLaunchSpotify = actions.onLaunchSpotify,
                    onLaunchYouTubeMusic = actions.onLaunchYouTubeMusic,
                    onGrantNotificationAccess = actions.onGrantNotificationAccess,
                    modifier = Modifier
                        .fillMaxWidth(0.65f)
                        .height(220.dp),
                )
            }
        }
        return
    }

    // Case 2: Smart Home Dominant Layout (e.g., Small Now Playing + Smart Home Controls + optional extras)
    if (HubWidgetType.SMART_HOME_TILES in widgets && widgets.size >= 2) {
        val companions = widgets.filterNot { it == HubWidgetType.SMART_HOME_TILES }
        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                companions.forEach { widgetType ->
                    RenderSingleWidget(
                        type = widgetType,
                        status = status,
                        glance = glance,
                        showMusicLyrics = showMusicLyrics,
                        installedAppCount = installedAppCount,
                        quickAppCount = quickAppCount,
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
                modifier = Modifier
                    .weight(0.64f)
                    .fillMaxHeight(),
            )
        }
        return
    }

    // Case 3: Hero Clock + Companion Glance Grid (Classic Lenovo Smart Hub Default Home Layout)
    if (HubWidgetType.CLOCK_HERO in widgets && widgets.size >= 2) {
        val companions = widgets.filterNot { it == HubWidgetType.CLOCK_HERO }
        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            RenderSingleWidget(
                type = HubWidgetType.CLOCK_HERO,
                status = status,
                glance = glance,
                showMusicLyrics = showMusicLyrics,
                installedAppCount = installedAppCount,
                quickAppCount = quickAppCount,
                style = style,
                actions = actions,
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxHeight(),
            )

            // 2x2 or stacked right column
            val rows = companions.chunked(2)
            Column(
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                rows.forEach { rowWidgets ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        rowWidgets.forEach { widgetType ->
                            RenderSingleWidget(
                                type = widgetType,
                                status = status,
                                glance = glance,
                                showMusicLyrics = showMusicLyrics,
                                installedAppCount = installedAppCount,
                                quickAppCount = quickAppCount,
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
        return
    }

    // Case 4: Single widget or general custom 2-column grid
    if (widgets.size == 1) {
        RenderSingleWidget(
            type = widgets.first(),
            status = status,
            glance = glance,
            showMusicLyrics = showMusicLyrics,
            installedAppCount = installedAppCount,
            quickAppCount = quickAppCount,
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
                            installedAppCount = installedAppCount,
                            quickAppCount = quickAppCount,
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
private fun RenderSingleWidget(
    type: HubWidgetType,
    status: SystemStatus,
    glance: GlanceDataState,
    showMusicLyrics: Boolean,
    installedAppCount: Int,
    quickAppCount: Int,
    style: HubVisualStyle,
    actions: DashboardActions,
    modifier: Modifier = Modifier,
) {
    when (type) {
        HubWidgetType.CLOCK_HERO -> ClockHeroWidgetCard(
            status = status,
            glance = glance,
            installedAppCount = installedAppCount,
            quickAppCount = quickAppCount,
            style = style,
            onOpenDrawer = actions.onOpenDrawer,
            onOpenAmbient = actions.onOpenAmbientMode,
            onPickQuickApps = actions.onOpenQuickAppsPicker,
            modifier = modifier,
        )

        HubWidgetType.WEATHER -> WeatherWidgetCard(
            glance = glance,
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
            onOpenActiveApp = {
                if (glance.media.activeSession != null) actions.onOpenMusicPage()
                else actions.onOpenActiveMediaApp()
            },
            onLaunchSpotify = actions.onLaunchSpotify,
            onLaunchYouTubeMusic = actions.onLaunchYouTubeMusic,
            onGrantNotificationAccess = actions.onGrantNotificationAccess,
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
                    onSkipToQueueItem = actions.onSkipToQueueItem,
                    onSwitchSession = actions.onSwitchMediaSession,
                    onVolumeChange = actions.onMediaVolumeChange,
                    onOpenActiveApp = actions.onOpenActiveMediaApp,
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
                    onOpenActiveApp = actions.onOpenActiveMediaApp,
                    onLaunchSpotify = actions.onLaunchSpotify,
                    onLaunchYouTubeMusic = actions.onLaunchYouTubeMusic,
                    onGrantNotificationAccess = actions.onGrantNotificationAccess,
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
            modifier = modifier,
        )
    }
}

@Composable
private fun ClockHeroWidgetCard(
    status: SystemStatus,
    glance: GlanceDataState,
    installedAppCount: Int,
    quickAppCount: Int,
    style: HubVisualStyle,
    onOpenDrawer: () -> Unit,
    onOpenAmbient: () -> Unit,
    onPickQuickApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (timeText, amPmText) = status.displayTime(glance.settings.use24HourOverride)

    Surface(
        modifier = modifier,
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(26.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Schedule, null, tint = style.accent, modifier = Modifier.size(18.dp))
                Text(
                    text = if (status.isCharging) "DOCK STANDBY READY" else "SMART HUB DISPLAY",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (status.isCharging) style.accentCharging else style.accent,
                    letterSpacing = 1.sp,
                )
            }

            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText.ifEmpty { "--:--" },
                        style = MaterialTheme.typography.displayLarge,
                        color = style.textPrimary,
                    )
                    if (amPmText.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = amPmText,
                            style = MaterialTheme.typography.headlineMedium,
                            color = style.textSecondary,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(status.dateText, style = MaterialTheme.typography.headlineMedium, color = style.textSecondary)

                glance.nextAlarmText?.let { alarm ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Alarm, null, tint = style.textMuted, modifier = Modifier.size(15.dp))
                        Text("Next alarm · $alarm", style = MaterialTheme.typography.bodyMedium, color = style.textMuted)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$installedAppCount apps • $quickAppCount quick apps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.textMuted,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniActionChip(Icons.Rounded.Apps, "All Apps", style, onOpenDrawer)
                MiniActionChip(Icons.Rounded.NightlightRound, "Ambient", style, onOpenAmbient)
                MiniActionChip(Icons.Rounded.Edit, "Pick 5", style, onPickQuickApps)
            }
        }
    }
}

@Composable
private fun MiniActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    style: HubVisualStyle,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = style.pillShape,
        color = style.chipBackground,
        border = BorderStroke(1.dp, style.cardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, label, tint = style.textPrimary, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = style.textPrimary)
        }
    }
}

@Composable
private fun WeatherWidgetCard(
    glance: GlanceDataState,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("WEATHER", style = MaterialTheme.typography.labelMedium, color = style.textMuted, letterSpacing = 1.sp)
                val icon = glance.weather?.let { weatherConditionIcon(it.condition) } ?: Icons.Rounded.WbSunny
                val tint = glance.weather?.let { weatherConditionTint(it.condition) } ?: style.accentWarm
                Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp))
            }

            val w = glance.weather
            if (w == null) {
                Column {
                    Text("Set Location", style = MaterialTheme.typography.titleLarge, color = style.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = glance.weatherError ?: "Tap to pick city or enable GPS",
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.textSecondary,
                    )
                }
            } else {
                val useF = glance.settings.useFahrenheit
                Column {
                    Text(
                        text = WeatherMapper.formatTemperature(w.tempF, useF),
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 42.sp, lineHeight = 44.sp),
                        color = style.textPrimary,
                    )
                    Text(w.description, style = MaterialTheme.typography.titleMedium, color = style.textPrimary)
                    Text(
                        text = "${w.locationName} · H:${WeatherMapper.formatTemperature(w.highF, useF)} L:${WeatherMapper.formatTemperature(w.lowF, useF)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("GOOGLE CALENDAR", style = MaterialTheme.typography.labelMedium, color = style.textMuted, letterSpacing = 1.sp)
                Icon(Icons.Rounded.CalendarMonth, null, tint = style.accent, modifier = Modifier.size(20.dp))
            }

            if (!glance.hasCalendarPermission) {
                Column {
                    Text("Connect Calendar", style = MaterialTheme.typography.titleLarge, color = style.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Tap to sync your Google Calendar.", style = MaterialTheme.typography.bodyMedium, color = style.textSecondary)
                }
            } else if (glance.calendarEvents.isEmpty()) {
                Column {
                    Text("Clear Schedule", style = MaterialTheme.typography.titleLarge, color = style.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("No upcoming events in 48 hours.", style = MaterialTheme.typography.bodyMedium, color = style.textSecondary)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    glance.calendarEvents.take(3).forEach { event ->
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(
                                            if (event.colorArgb != 0) Color(event.colorArgb) else style.accent,
                                            shape = style.pillShape,
                                        ),
                                )
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = style.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(timeStr, style = MaterialTheme.typography.labelMedium, color = style.textSecondary)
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
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    glance.tasks.take(2).forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleTask(task.id) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(if (task.isDone) style.accent else Color.Transparent, shape = style.controlShape)
                                    .border(1.dp, if (task.isDone) style.accent else style.cardBorder, style.controlShape),
                            ) {
                                if (task.isDone) {
                                    Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(11.dp))
                                }
                            }
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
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
                        Text(formatted, style = MaterialTheme.typography.titleLarge, color = style.accentWarm)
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                Text("${mins}m", style = MaterialTheme.typography.labelMedium, color = style.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
