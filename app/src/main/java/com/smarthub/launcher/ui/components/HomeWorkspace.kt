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
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.window.core.layout.WindowSizeClass
import com.smarthub.launcher.data.WeatherMapper
import com.smarthub.launcher.data.model.SystemStatus
import com.smarthub.launcher.ui.GlanceDataState
import com.smarthub.launcher.ui.ambient.weatherConditionIcon
import com.smarthub.launcher.ui.ambient.weatherConditionTint
import com.smarthub.launcher.ui.theme.HubVisualStyle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeWorkspace(
    status: SystemStatus,
    glance: GlanceDataState,
    style: HubVisualStyle,
    installedAppCount: Int,
    dockAppCount: Int,
    isEditingDock: Boolean,
    onOpenDrawer: () -> Unit,
    onToggleEditDock: () -> Unit,
    onOpenAmbientMode: () -> Unit,
    onOpenHubSettings: () -> Unit,
    onOpenCalendarShortcut: () -> Unit,
    onToggleTask: (String) -> Unit,
    onStartQuickTimer: (String, Int) -> Unit,
    onCancelTimer: (String) -> Unit,
    onToggleMediaPlayPause: () -> Unit,
    onSkipMediaPrevious: () -> Unit,
    onSkipMediaNext: () -> Unit,
    onSeekMediaTo: (Long) -> Unit,
    onSwitchMediaSession: () -> Unit,
    onMediaVolumeChange: (Int) -> Unit,
    onOpenActiveMediaApp: () -> Unit,
    onLaunchSpotify: () -> Unit,
    onLaunchYouTubeMusic: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val isWideLayout = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

    if (isWideLayout) {
        Row(
            modifier = modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AmbientClockHeroCard(
                status = status,
                glance = glance,
                style = style,
                installedAppCount = installedAppCount,
                dockAppCount = dockAppCount,
                isEditingDock = isEditingDock,
                onOpenDrawer = onOpenDrawer,
                onToggleEditDock = onToggleEditDock,
                onOpenAmbientMode = onOpenAmbientMode,
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight(),
            )

            LiveGlanceGrid(
                glance = glance,
                style = style,
                onOpenHubSettings = onOpenHubSettings,
                onOpenCalendarShortcut = onOpenCalendarShortcut,
                onToggleTask = onToggleTask,
                onStartQuickTimer = onStartQuickTimer,
                onCancelTimer = onCancelTimer,
                onToggleMediaPlayPause = onToggleMediaPlayPause,
                onSkipMediaPrevious = onSkipMediaPrevious,
                onSkipMediaNext = onSkipMediaNext,
                onSeekMediaTo = onSeekMediaTo,
                onSwitchMediaSession = onSwitchMediaSession,
                onMediaVolumeChange = onMediaVolumeChange,
                onOpenActiveMediaApp = onOpenActiveMediaApp,
                onLaunchSpotify = onLaunchSpotify,
                onLaunchYouTubeMusic = onLaunchYouTubeMusic,
                onGrantNotificationAccess = onGrantNotificationAccess,
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight(),
            )
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AmbientClockHeroCard(
                status = status,
                glance = glance,
                style = style,
                installedAppCount = installedAppCount,
                dockAppCount = dockAppCount,
                isEditingDock = isEditingDock,
                onOpenDrawer = onOpenDrawer,
                onToggleEditDock = onToggleEditDock,
                onOpenAmbientMode = onOpenAmbientMode,
                modifier = Modifier.fillMaxWidth(),
            )
            LiveGlanceGrid(
                glance = glance,
                style = style,
                onOpenHubSettings = onOpenHubSettings,
                onOpenCalendarShortcut = onOpenCalendarShortcut,
                onToggleTask = onToggleTask,
                onStartQuickTimer = onStartQuickTimer,
                onCancelTimer = onCancelTimer,
                onToggleMediaPlayPause = onToggleMediaPlayPause,
                onSkipMediaPrevious = onSkipMediaPrevious,
                onSkipMediaNext = onSkipMediaNext,
                onSeekMediaTo = onSeekMediaTo,
                onSwitchMediaSession = onSwitchMediaSession,
                onMediaVolumeChange = onMediaVolumeChange,
                onOpenActiveMediaApp = onOpenActiveMediaApp,
                onLaunchSpotify = onLaunchSpotify,
                onLaunchYouTubeMusic = onLaunchYouTubeMusic,
                onGrantNotificationAccess = onGrantNotificationAccess,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AmbientClockHeroCard(
    status: SystemStatus,
    glance: GlanceDataState,
    style: HubVisualStyle,
    installedAppCount: Int,
    dockAppCount: Int,
    isEditingDock: Boolean,
    onOpenDrawer: () -> Unit,
    onToggleEditDock: () -> Unit,
    onOpenAmbientMode: () -> Unit,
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
                .padding(28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = style.accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (status.isCharging) "DOCK STANDBY READY" else "SMART HUB DISPLAY",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (status.isCharging) style.accentCharging else style.accent,
                    letterSpacing = 1.sp,
                )
            }

            Column(modifier = Modifier.padding(vertical = 8.dp)) {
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
                Text(
                    text = status.dateText,
                    style = MaterialTheme.typography.headlineMedium,
                    color = style.textSecondary,
                )

                glance.nextAlarmText?.let { alarm ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Alarm, null, tint = style.textMuted, modifier = Modifier.size(15.dp))
                        Text(
                            text = "Next alarm · $alarm",
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textMuted,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$installedAppCount apps • $dockAppCount quick apps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.textMuted,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickActionChip(
                    icon = Icons.Rounded.Apps,
                    label = "All Apps",
                    highlighted = false,
                    style = style,
                    onClick = onOpenDrawer,
                )
                QuickActionChip(
                    icon = Icons.Rounded.NightlightRound,
                    label = "Ambient",
                    highlighted = false,
                    style = style,
                    onClick = onOpenAmbientMode,
                )
                QuickActionChip(
                    icon = Icons.Rounded.Edit,
                    label = "Pick 5",
                    highlighted = isEditingDock,
                    style = style,
                    onClick = onToggleEditDock,
                )
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    style: HubVisualStyle,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = style.pillShape,
        color = if (highlighted) style.accent.copy(alpha = 0.22f) else style.chipBackground,
        border = BorderStroke(1.dp, if (highlighted) style.cardBorderActive else style.cardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) style.accent else style.textPrimary,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) style.accent else style.textPrimary,
            )
        }
    }
}

@Composable
private fun LiveGlanceGrid(
    glance: GlanceDataState,
    style: HubVisualStyle,
    onOpenHubSettings: () -> Unit,
    onOpenCalendarShortcut: () -> Unit,
    onToggleTask: (String) -> Unit,
    onStartQuickTimer: (String, Int) -> Unit,
    onCancelTimer: (String) -> Unit,
    onToggleMediaPlayPause: () -> Unit,
    onSkipMediaPrevious: () -> Unit,
    onSkipMediaNext: () -> Unit,
    onSeekMediaTo: (Long) -> Unit,
    onSwitchMediaSession: () -> Unit,
    onMediaVolumeChange: (Int) -> Unit,
    onOpenActiveMediaApp: () -> Unit,
    onLaunchSpotify: () -> Unit,
    onLaunchYouTubeMusic: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top Row: Live Weather + Google Calendar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Live Weather Card
            Surface(
                onClick = onOpenHubSettings,
                shape = style.cardShape,
                color = style.cardBackground,
                border = BorderStroke(1.dp, style.cardBorder),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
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
                                text = glance.weatherError ?: "Tap to pick city or use GPS",
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textSecondary,
                            )
                        }
                    } else {
                        val useF = glance.settings.useFahrenheit
                        Column {
                            Text(
                                text = WeatherMapper.formatTemperature(w.tempF, useF),
                                style = MaterialTheme.typography.displayMedium.copy(fontSize = 44.sp, lineHeight = 46.sp),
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

            // Live Google Calendar Card
            Surface(
                onClick = if (glance.hasCalendarPermission) onOpenCalendarShortcut else onOpenHubSettings,
                shape = style.cardShape,
                color = style.cardBackground,
                border = BorderStroke(1.dp, style.cardBorder),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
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
                            Text(
                                text = "Tap to allow access to your synced Google Calendar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textSecondary,
                            )
                        }
                    } else if (glance.calendarEvents.isEmpty()) {
                        Column {
                            Text("Clear Schedule", style = MaterialTheme.typography.titleLarge, color = style.textPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "No upcoming events in the next 48 hours.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textSecondary,
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            glance.calendarEvents.take(3).forEach { event ->
                                val timeStr = if (event.isAllDay) {
                                    "All day"
                                } else {
                                    Instant.ofEpochMilli(event.startMillis)
                                        .atZone(ZoneId.systemDefault())
                                        .format(timeFormatter)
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

        // Bottom Row: Now Playing (Spotify / YouTube Music) + Tasks & Quick Timers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HomeMediaPlayerCard(
                media = glance.media,
                nowElapsedMillis = glance.nowElapsedMillis,
                style = style,
                onTogglePlayPause = onToggleMediaPlayPause,
                onSkipPrevious = onSkipMediaPrevious,
                onSkipNext = onSkipMediaNext,
                onSeekTo = onSeekMediaTo,
                onSwitchSession = onSwitchMediaSession,
                onVolumeChange = onMediaVolumeChange,
                onOpenActiveApp = onOpenActiveMediaApp,
                onLaunchSpotify = onLaunchSpotify,
                onLaunchYouTubeMusic = onLaunchYouTubeMusic,
                onGrantNotificationAccess = onGrantNotificationAccess,
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight(),
            )

            // Tasks & Quick Timers Combined Card
            Surface(
                shape = style.cardShape,
                color = style.cardBackground,
                border = BorderStroke(1.dp, style.cardBorder),
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight(),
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
                            modifier = Modifier.clickable(onClick = onOpenHubSettings),
                        )
                    }

                    // Tasks List
                    if (glance.tasks.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.clickable(onClick = onOpenHubSettings),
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
                                            .background(
                                                if (task.isDone) style.accent else Color.Transparent,
                                                shape = style.controlShape,
                                            )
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

                    // Active Timer OR Quick Timer Buttons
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
    }
}
