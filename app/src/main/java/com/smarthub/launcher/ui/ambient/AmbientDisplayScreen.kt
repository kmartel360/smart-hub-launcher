package com.smarthub.launcher.ui.ambient

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.WeatherMapper
import com.smarthub.launcher.data.model.ActiveTimerItem
import com.smarthub.launcher.data.model.CalendarEventItem
import com.smarthub.launcher.data.model.ChargeSource
import com.smarthub.launcher.data.model.HubTaskItem
import com.smarthub.launcher.data.model.HubThemePreset
import com.smarthub.launcher.data.model.SystemStatus
import com.smarthub.launcher.data.model.WeatherCondition
import com.smarthub.launcher.data.model.WeatherSnapshot
import com.smarthub.launcher.ui.GlanceDataState
import com.smarthub.launcher.ui.components.AmbientMediaCard
import com.smarthub.launcher.ui.components.HomeMediaPlayerCard
import com.smarthub.launcher.ui.components.MusicSplitStage
import com.smarthub.launcher.ui.components.PersistentGeminiBottomBar
import com.smarthub.launcher.ui.theme.HubVisualStyle
import com.smarthub.launcher.ui.theme.resolveHubVisualStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AmbientDisplayScreen(
    status: SystemStatus,
    glance: GlanceDataState,
    showMusicLyrics: Boolean,
    onWake: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    onOpenGeminiOverlay: () -> Unit,
    onLaunchVoiceAssist: () -> Unit,
    onToggleTask: (String) -> Unit,
    onToggleMusicLyrics: () -> Unit,
    onSelectMusicUpNext: () -> Unit,
    onSelectMusicLyrics: () -> Unit,
    onRetryLyrics: () -> Unit,
    onToggleMediaPlayPause: () -> Unit,
    onSkipMediaPrevious: () -> Unit,
    onSkipMediaNext: () -> Unit,
    onSeekMediaTo: (Long) -> Unit,
    onSkipToQueueItem: (Long) -> Unit,
    onSwitchMediaSession: () -> Unit,
    onMediaVolumeChange: (Int) -> Unit,
    onOpenActiveMediaApp: () -> Unit,
    onLaunchSpotify: () -> Unit,
    onLaunchYouTubeMusic: () -> Unit,
    onGrantNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = glance.settings
    val style = resolveHubVisualStyle(
        settings = settings,
        weatherCondition = glance.weather?.condition,
        ambientLux = glance.ambientLux,
        allowAutoNightDim = true,
    )

    // Subtle burn-in pixel shift every 60 seconds
    var shiftStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            shiftStep = (shiftStep + 1) % 8
        }
    }
    val pixelShift = remember(shiftStep) {
        val offsets = listOf(
            IntOffset(0, 0), IntOffset(4, 2), IntOffset(6, -2), IntOffset(2, -4),
            IntOffset(-3, -3), IntOffset(-6, 1), IntOffset(-4, 4), IntOffset(1, 3),
        )
        offsets[shiftStep]
    }

    val (clockText, amPmText) = status.displayTime(settings.use24HourOverride)

    val activeMediaSession = if (settings.showMediaWidget) glance.media.activeSession else null
    val isMusicPlaying = settings.showMediaWidget && glance.media.activeSession?.isPlaying == true
    val activeSideWidgetCount = listOf(
        settings.showWeatherWidget,
        settings.showCalendarWidget,
        settings.showTasksWidget,
        activeMediaSession != null,
    ).count { it }

    val pagerState = rememberPagerState(
        initialPage = if (isMusicPlaying) 1 else 0,
        pageCount = { 2 },
    )
    val coroutineScope = rememberCoroutineScope()

    // Smoothly auto-scroll to the Music page when playback starts, while still letting
    // the user swipe back and forth freely between Page 0 (Ambient Clock) and Page 1 (Music).
    var wasPlaying by remember { mutableStateOf(isMusicPlaying) }
    LaunchedEffect(isMusicPlaying) {
        if (isMusicPlaying && !wasPlaying && pagerState.currentPage != 1) {
            pagerState.animateScrollToPage(1)
        }
        wasPlaying = isMusicPlaying
    }

    var swipeY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(style.backgroundBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onWake,
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { swipeY = 0f },
                    onDragEnd = {
                        if (swipeY < -90f) onWake()
                        swipeY = 0f
                    },
                    onVerticalDrag = { _, drag -> swipeY += drag },
                )
            },
    ) {
        // Optional subtle radial glow (disabled automatically on Pure Black & Night Dim)
        if (style.glowPrimary != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(style.glowPrimary, Color.Transparent),
                            center = Offset(320f, 220f),
                            radius = 900f,
                        ),
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(style.glowSecondary, Color.Transparent),
                            center = Offset(1700f, 950f),
                            radius = 950f,
                        ),
                    ),
            )
        }

        // Animated rain streaks when Sky Reactive + Rain/Thunderstorm
        if (style.effectiveTheme == HubThemePreset.SKY_REACTIVE &&
            (glance.weather?.condition == WeatherCondition.RAIN ||
                glance.weather?.condition == WeatherCondition.THUNDERSTORM)
        ) {
            AmbientRainOverlay()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .offset { pixelShift }
                .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Minimal Ambient Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(style.accent, shape = style.pillShape),
                    )
                    val modeText = if (style.isAutoNightDimmed) {
                        "NIGHT AUTO-DIM"
                    } else {
                        "AMBIENT · ${style.effectiveTheme.displayName.uppercase()}"
                    }
                    Text(
                        text = modeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = style.textSecondary,
                        letterSpacing = 1.2.sp,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val chargeText = when {
                        status.isCharging && status.chargeSource == ChargeSource.DOCK -> "${status.batteryPercent}% · Docked"
                        status.isCharging -> "${status.batteryPercent}% · Charging"
                        else -> "${status.batteryPercent}%"
                    }
                    Surface(
                        shape = style.pillShape,
                        color = style.chipBackground,
                        border = if (style.isFlatSquare) BorderStroke(1.dp, style.cardBorder) else null,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = null,
                                tint = if (status.isCharging) style.accentCharging else style.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = chargeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (status.isCharging) style.accentCharging else style.textPrimary,
                            )
                        }
                    }

                    Icon(
                        imageVector = if (status.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = style.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )

                    if (onOpenSettings != null) {
                        Surface(
                            onClick = onOpenSettings,
                            shape = style.controlShape,
                            color = style.chipBackground,
                            border = BorderStroke(1.dp, style.cardBorder),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Customize Ambient Display",
                                tint = style.textPrimary,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp),
                            )
                        }
                    }
                }
            }

            // Horizontal Swipeable Pages:
            // Page 0: Default Ambient Clock / Glance Screen
            // Page 1: Dedicated Music Stage (Left Hero Music Widget + Right Up Next / Synced Lyrics)
            HorizontalPager(
                state = pagerState,
                pageSpacing = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 12.dp),
            ) { page ->
                if (page == 1) {
                    val session = glance.media.activeSession
                    if (session != null) {
                        MusicSplitStage(
                            status = status,
                            use24HourOverride = settings.use24HourOverride,
                            media = glance.media,
                            session = session,
                            nowElapsedMillis = glance.nowElapsedMillis,
                            lyricsState = glance.lyrics,
                            showLyrics = showMusicLyrics,
                            weather = glance.weather,
                            useFahrenheit = settings.useFahrenheit,
                            calendarEvents = glance.calendarEvents,
                            style = style,
                            onToggleShowLyrics = onToggleMusicLyrics,
                            onSelectUpNext = onSelectMusicUpNext,
                            onSelectLyrics = onSelectMusicLyrics,
                            onRetryLyrics = onRetryLyrics,
                            onTogglePlayPause = onToggleMediaPlayPause,
                            onSkipPrevious = onSkipMediaPrevious,
                            onSkipNext = onSkipMediaNext,
                            onSeekTo = onSeekMediaTo,
                            onSkipToQueueItem = onSkipToQueueItem,
                            onSwitchSession = onSwitchMediaSession,
                            onVolumeChange = onMediaVolumeChange,
                            onOpenActiveApp = onOpenActiveMediaApp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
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
                                    .fillMaxWidth(0.65f)
                                    .height(220.dp),
                            )
                        }
                    }
                } else if (activeSideWidgetCount == 0) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = clockText.ifEmpty { "--:--" },
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 132.sp,
                                    lineHeight = 136.sp,
                                    fontWeight = FontWeight.ExtraLight,
                                    letterSpacing = (-4).sp,
                                ),
                                color = style.textPrimary,
                            )
                            if (amPmText.isNotEmpty()) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = amPmText,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Light,
                                    ),
                                    color = style.textSecondary,
                                    modifier = Modifier.padding(bottom = 20.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = status.dateText,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Normal),
                            color = style.textSecondary,
                        )

                        if (settings.showTimerAlarmPill) {
                            Spacer(modifier = Modifier.height(20.dp))
                            TimerAlarmPillsRow(
                                nextAlarmText = glance.nextAlarmText,
                                activeTimers = glance.activeTimers,
                                nowElapsedMillis = glance.nowElapsedMillis,
                                style = style,
                                centered = true,
                            )
                        }
                    }
                } else {
                    val compact = activeSideWidgetCount >= 2
                    val ultraCompact = activeSideWidgetCount >= 3

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Left Hero Clock Column (lower-left Pixel-Hub anchor in Glass Horizon, centered otherwise)
                        Column(
                            modifier = Modifier
                                .weight(0.52f)
                                .fillMaxSize()
                                .padding(
                                    start = if (style.isGlassHorizon) 10.dp else 0.dp,
                                    bottom = if (style.isGlassHorizon) 16.dp else 0.dp,
                                ),
                            verticalArrangement = if (style.isGlassHorizon) Arrangement.Bottom else Arrangement.Center,
                        ) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = clockText.ifEmpty { "--:--" },
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 104.sp,
                                        lineHeight = 108.sp,
                                        fontWeight = FontWeight.Light,
                                        letterSpacing = (-3).sp,
                                    ),
                                    color = style.textPrimary,
                                )
                                if (amPmText.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = amPmText,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light),
                                        color = style.textSecondary,
                                        modifier = Modifier.padding(bottom = 16.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = status.dateText,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Normal),
                                color = style.textSecondary,
                            )

                            if (settings.showTimerAlarmPill) {
                                Spacer(modifier = Modifier.height(18.dp))
                                TimerAlarmPillsRow(
                                    nextAlarmText = glance.nextAlarmText,
                                    activeTimers = glance.activeTimers,
                                    nowElapsedMillis = glance.nowElapsedMillis,
                                    style = style,
                                    centered = false,
                                )
                            }
                        }

                        // Right Modular Glance Widgets Stack
                        Column(
                            modifier = Modifier.weight(0.48f),
                            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                        ) {
                            if (settings.showWeatherWidget) {
                                AmbientWeatherCard(
                                    weather = glance.weather,
                                    weatherError = glance.weatherError,
                                    useFahrenheit = settings.useFahrenheit,
                                    style = style,
                                    compact = compact,
                                    ultraCompact = ultraCompact,
                                    onConfigureClick = onOpenSettings,
                                )
                            }
                            if (settings.showCalendarWidget) {
                                AmbientCalendarCard(
                                    events = glance.calendarEvents,
                                    hasPermission = glance.hasCalendarPermission,
                                    style = style,
                                    ultraCompact = ultraCompact,
                                    onConfigureClick = onOpenSettings,
                                )
                            }
                            if (settings.showTasksWidget) {
                                AmbientTasksCard(
                                    tasks = glance.tasks,
                                    style = style,
                                    ultraCompact = ultraCompact,
                                    onToggleTask = onToggleTask,
                                    onConfigureClick = onOpenSettings,
                                )
                            }
                            if (activeMediaSession != null) {
                                AmbientMediaCard(
                                    session = activeMediaSession,
                                    nowElapsedMillis = glance.nowElapsedMillis,
                                    style = style,
                                    ultraCompact = ultraCompact,
                                    onTogglePlayPause = onToggleMediaPlayPause,
                                    onSkipPrevious = onSkipMediaPrevious,
                                    onSkipNext = onSkipMediaNext,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Persistent Bottom Gemini Bar + Page Switcher embedded cleanly inside Column (zero overlap!)
            PersistentGeminiBottomBar(
                currentPage = pagerState.currentPage,
                isMusicPlaying = isMusicPlaying,
                style = style,
                subtleMode = true,
                gemini = glance.gemini,
                activeWakePhrase = glance.wakeWord.takeIf { it.isListening }?.wakePhrase,
                embeddedInColumn = true,
                onSelectPage = { target ->
                    coroutineScope.launch { pagerState.animateScrollToPage(target) }
                },
                onOpenGeminiOverlay = onOpenGeminiOverlay,
                onStartVoiceMic = onLaunchVoiceAssist,
            )
        }
    }
}

@Composable
private fun TimerAlarmPillsRow(
    nextAlarmText: String?,
    activeTimers: List<ActiveTimerItem>,
    nowElapsedMillis: Long,
    style: HubVisualStyle,
    centered: Boolean,
) {
    if (nextAlarmText == null && activeTimers.isEmpty()) return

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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = style.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = nextAlarmText,
                        style = MaterialTheme.typography.labelLarge,
                        color = style.textPrimary,
                    )
                }
            }
        }

        activeTimers.take(2).forEach { timer ->
            val remainingSec = ((timer.endElapsedMillis - nowElapsedMillis) / 1000L).coerceAtLeast(0L)
            val mins = remainingSec / 60L
            val secs = remainingSec % 60L
            val formatted = String.format(Locale.getDefault(), "%02d:%02d", mins, secs)

            Surface(
                shape = style.pillShape,
                color = style.accentWarm.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, style.accentWarm.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = style.accentWarm,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${timer.label} · $formatted",
                        style = MaterialTheme.typography.labelLarge,
                        color = style.accentWarm,
                    )
                }
            }
        }
    }
}

@Composable
private fun AmbientWeatherCard(
    weather: WeatherSnapshot?,
    weatherError: String?,
    useFahrenheit: Boolean,
    style: HubVisualStyle,
    compact: Boolean,
    ultraCompact: Boolean,
    onConfigureClick: (() -> Unit)?,
) {
    Surface(
        onClick = { onConfigureClick?.invoke() },
        enabled = onConfigureClick != null,
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (weather == null) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "WEATHER",
                    style = MaterialTheme.typography.labelMedium,
                    color = style.textMuted,
                    letterSpacing = 1.sp,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = weatherError ?: "Tap to choose city or allow location",
                    style = MaterialTheme.typography.bodyLarge,
                    color = style.textSecondary,
                )
            }
        } else {
            val tempText = WeatherMapper.formatTemperature(weather.tempF, useFahrenheit)
            val hiText = WeatherMapper.formatTemperature(weather.highF, useFahrenheit)
            val loText = WeatherMapper.formatTemperature(weather.lowF, useFahrenheit)
            val icon = weatherConditionIcon(weather.condition)
            val iconTint = if (style.effectiveTheme == HubThemePreset.NIGHT_DIM) {
                style.textPrimary
            } else {
                weatherConditionTint(weather.condition)
            }

            if (ultraCompact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(28.dp))
                        Text(
                            text = tempText,
                            style = MaterialTheme.typography.headlineMedium,
                            color = style.textPrimary,
                        )
                        Text(
                            text = weather.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = style.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "H:$hiText L:$loText",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.textMuted,
                    )
                }
            } else if (compact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = tempText,
                                style = MaterialTheme.typography.displayMedium.copy(fontSize = 42.sp, lineHeight = 44.sp),
                                color = style.textPrimary,
                            )
                            Text(
                                text = weather.description,
                                style = MaterialTheme.typography.titleMedium,
                                color = style.textSecondary,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${weather.locationName} · H:$hiText L:$loText",
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(44.dp))
                }
            } else {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = tempText,
                                style = MaterialTheme.typography.displayMedium,
                                color = style.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = weather.description,
                                style = MaterialTheme.typography.titleMedium,
                                color = style.textPrimary,
                            )
                            Text(
                                text = "${weather.locationName} · H: $hiText  L: $loText",
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(56.dp))
                    }

                    if (weather.hourly.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = style.cardBorder)
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                        ) {
                            weather.hourly.take(3).forEach { hr ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = hr.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textSecondary,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = WeatherMapper.formatTemperature(hr.tempF, useFahrenheit),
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
}

@Composable
private fun AmbientCalendarCard(
    events: List<CalendarEventItem>,
    hasPermission: Boolean,
    style: HubVisualStyle,
    ultraCompact: Boolean,
    onConfigureClick: (() -> Unit)?,
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()) }

    Surface(
        onClick = { onConfigureClick?.invoke() },
        enabled = onConfigureClick != null,
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = if (ultraCompact) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "UP NEXT · GOOGLE CALENDAR",
                    style = MaterialTheme.typography.labelMedium,
                    color = style.textMuted,
                    letterSpacing = 1.sp,
                )
                events.firstOrNull()?.let { first ->
                    val minsUntil = ((first.startMillis - System.currentTimeMillis()) / 60_000L)
                    val rel = when {
                        first.isAllDay -> "All day"
                        minsUntil <= 0 -> "Now"
                        minsUntil < 60 -> "in ${minsUntil}m"
                        else -> "in ${minsUntil / 60}h"
                    }
                    Text(
                        text = rel,
                        style = MaterialTheme.typography.labelMedium,
                        color = style.accent,
                    )
                }
            }

            if (!hasPermission) {
                Text(
                    text = "Tap Settings to connect your device Google Calendar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.textSecondary,
                )
            } else if (events.isEmpty()) {
                Text(
                    text = "No upcoming events in the next 48 hours",
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.textSecondary,
                )
            } else {
                val displayEvents = if (ultraCompact) events.take(1) else events.take(2)
                displayEvents.forEach { event ->
                    val dotColor = if (style.effectiveTheme == HubThemePreset.NIGHT_DIM) {
                        style.textPrimary
                    } else if (event.colorArgb != 0) {
                        Color(event.colorArgb)
                    } else {
                        style.accent
                    }
                    val timeLabel = if (event.isAllDay) {
                        "All day"
                    } else {
                        Instant.ofEpochMilli(event.startMillis)
                            .atZone(ZoneId.systemDefault())
                            .format(timeFormatter)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(dotColor, shape = style.pillShape),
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
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AmbientTasksCard(
    tasks: List<HubTaskItem>,
    style: HubVisualStyle,
    ultraCompact: Boolean,
    onToggleTask: (String) -> Unit,
    onConfigureClick: (() -> Unit)?,
) {
    Surface(
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = if (ultraCompact) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "TASKS & REMINDERS",
                    style = MaterialTheme.typography.labelMedium,
                    color = style.textMuted,
                    letterSpacing = 1.sp,
                )
                if (onConfigureClick != null) {
                    Text(
                        text = "+ Manage",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.accent,
                        modifier = Modifier.clickable(onClick = onConfigureClick),
                    )
                }
            }

            if (tasks.isEmpty()) {
                Text(
                    text = "No tasks yet — add quick reminders in Smart Hub Settings",
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.textSecondary,
                )
            } else {
                val visible = if (ultraCompact) tasks.take(2) else tasks.take(3)
                visible.forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleTask(task.id) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(18.dp)
                                .background(
                                    if (task.isDone) style.accent else Color.Transparent,
                                    shape = style.controlShape,
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (task.isDone) style.accent else style.cardBorder,
                                    shape = style.controlShape,
                                ),
                        ) {
                            if (task.isDone) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(13.dp),
                                )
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
    }
}

@Composable
private fun AmbientRainOverlay() {
    val transition = rememberInfiniteTransition(label = "ambient_rain")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rain_progress",
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val dropCount = 28
        for (i in 0 until dropCount) {
            val xFraction = ((i * 37) % 100) / 100f
            val phase = ((i * 19) % 100) / 100f
            val yFraction = (progress + phase) % 1f
            val x = size.width * xFraction
            val y = size.height * yFraction
            drawLine(
                color = Color(0x407DD3FC),
                start = Offset(x, y),
                end = Offset(x - 6f, y + 26f),
                strokeWidth = 2f,
                cap = StrokeCap.Round,
            )
        }
    }
}

fun weatherConditionIcon(condition: WeatherCondition): ImageVector = when (condition) {
    WeatherCondition.SUNNY -> Icons.Rounded.WbSunny
    WeatherCondition.PARTLY_CLOUDY -> Icons.Rounded.WbCloudy
    WeatherCondition.CLOUDY -> Icons.Rounded.Cloud
    WeatherCondition.FOG -> Icons.Rounded.Grain
    WeatherCondition.RAIN -> Icons.Rounded.WaterDrop
    WeatherCondition.SNOW -> Icons.Rounded.AcUnit
    WeatherCondition.THUNDERSTORM -> Icons.Rounded.Thunderstorm
    WeatherCondition.CLEAR_NIGHT -> Icons.Rounded.NightsStay
}

fun weatherConditionTint(condition: WeatherCondition): Color = when (condition) {
    WeatherCondition.SUNNY -> Color(0xFFFBBF24)
    WeatherCondition.PARTLY_CLOUDY -> Color(0xFFFDE68A)
    WeatherCondition.CLOUDY, WeatherCondition.FOG -> Color(0xFFCBD5E1)
    WeatherCondition.RAIN -> Color(0xFF38BDF8)
    WeatherCondition.SNOW -> Color(0xFFE0F2FE)
    WeatherCondition.THUNDERSTORM -> Color(0xFFA78BFA)
    WeatherCondition.CLEAR_NIGHT -> Color(0xFFC7D2FE)
}
