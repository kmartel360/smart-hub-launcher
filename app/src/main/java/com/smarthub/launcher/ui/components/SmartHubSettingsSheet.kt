package com.smarthub.launcher.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.AppUpdateProtocol
import com.smarthub.launcher.data.CrashLogStore
import com.smarthub.launcher.data.GoogleAccountProtocol
import com.smarthub.launcher.data.SpotifyConnectProtocol
import com.smarthub.launcher.data.model.CitySearchResult
import com.smarthub.launcher.data.model.DefaultMusicService
import com.smarthub.launcher.data.model.GeminiModelOption
import com.smarthub.launcher.data.model.SmartHomeProvider
import com.smarthub.launcher.ui.GlanceDataState
import com.smarthub.launcher.ui.theme.HubVisualStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartHubSettingsSheet(
    glance: GlanceDataState,
    style: HubVisualStyle,
    cityQuery: String,
    cityResults: List<CitySearchResult>,
    isSearchingCities: Boolean,
    onSetShowWeather: (Boolean) -> Unit,
    onSetShowCalendar: (Boolean) -> Unit,
    onSetShowTasks: (Boolean) -> Unit,
    onSetShowMedia: (Boolean) -> Unit,
    onSetShowTimerPill: (Boolean) -> Unit,
    onClockOnlyPreset: () -> Unit,
    onSetUseFahrenheit: (Boolean) -> Unit,
    onSetTimeFormat: (Boolean?) -> Unit,
    onSetAutoNightDim: (Boolean) -> Unit,
    onSetIdleTimeout: (Int) -> Unit,
    onCityQueryChange: (String) -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onOpenOwnAppInfo: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onSetDefaultMusicService: (DefaultMusicService) -> Unit,
    onSaveSpotifyClientId: (String) -> Unit,
    onBeginSpotifySignIn: (String) -> Unit,
    onRefreshSpotifyConnect: () -> Unit,
    onDisconnectSpotify: () -> Unit,
    onConnectGoogleAccount: () -> Unit,
    onSyncGoogleAccount: () -> Unit,
    onDisconnectGoogleAccount: () -> Unit,
    onSetDefaultHomeClick: () -> Unit,
    onOpenDreamSettings: () -> Unit,
    onSetSmartHomeProvider: (SmartHomeProvider) -> Unit,
    onSaveHomeAssistant: (String, String) -> Unit,
    onOpenGoogleHomeApp: () -> Unit,
    onConnectGoogleHome: () -> Unit = {},
    onSaveGeminiApiKey: (String) -> Unit,
    onSetGeminiModel: (GeminiModelOption) -> Unit,
    onSetGeminiSpeakResponses: (Boolean) -> Unit,
    onSetGeminiGoogleSearch: (Boolean) -> Unit,
    onDownloadWakeWordModel: () -> Unit,
    onSetWakeWordEnabled: (Boolean) -> Unit,
    onSetWakeWordOnlyWhenCharging: (Boolean) -> Unit,
    onSaveWakeWordPhrase: (String) -> Unit,
    onStartTeachingWakeWord: () -> Unit,
    onCancelTeachingWakeWord: () -> Unit,
    onClearLearnedWakeAliases: () -> Unit,
    onSaveUpdateConfig: (String, String) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onAddTask: (String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onStartQuickTimer: (String, Int) -> Unit,
    onPreviewAmbient: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = glance.settings
    var newTaskText by remember { mutableStateOf("") }
    var haUrlDraft by remember(glance.smartHome.config.haBaseUrl) {
        mutableStateOf(glance.smartHome.config.haBaseUrl)
    }
    var haTokenDraft by remember(glance.smartHome.config.haAccessToken) {
        mutableStateOf(glance.smartHome.config.haAccessToken)
    }
    var geminiKeyDraft by remember(glance.gemini.config.apiKey) {
        mutableStateOf(glance.gemini.config.apiKey)
    }
    var spotifyClientIdDraft by remember(glance.spotifyConnect.clientId) {
        mutableStateOf(glance.spotifyConnect.clientId)
    }
    var updateRepoDraft by remember(glance.appUpdate.repoSlug) {
        mutableStateOf(glance.appUpdate.repoSlug)
    }
    var updateTokenDraft by remember(glance.appUpdate.githubToken) {
        mutableStateOf(glance.appUpdate.githubToken)
    }
    var wakePhraseDraft by remember(glance.wakeWord.wakePhrase) {
        mutableStateOf(glance.wakeWord.wakePhrase)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xEB0B1224))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 32.dp, vertical = 20.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "Smart Hub Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = style.textPrimary,
                    )
                    Surface(
                        onClick = onPreviewAmbient,
                        shape = style.pillShape,
                        color = style.accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, style.cardBorderActive),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NightlightRound,
                                contentDescription = null,
                                tint = style.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Preview Ambient",
                                style = MaterialTheme.typography.labelLarge,
                                color = style.accent,
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            if (glance.appUpdate.isUpdateAvailable && !glance.appUpdate.isDownloading) {
                                onDownloadAndInstallUpdate()
                            } else {
                                onCheckForUpdates()
                            }
                        },
                        shape = style.pillShape,
                        color = if (glance.appUpdate.isUpdateAvailable) {
                            Color(0xFF1DB954).copy(alpha = 0.22f)
                        } else {
                            style.chipBackground
                        },
                        border = BorderStroke(
                            1.dp,
                            if (glance.appUpdate.isUpdateAvailable) Color(0xFF1DB954).copy(alpha = 0.7f) else style.cardBorder,
                        ),
                    ) {
                        Text(
                            text = when {
                                glance.appUpdate.isDownloading -> "Downloading ${(glance.appUpdate.downloadProgress * 100).toInt()}%"
                                glance.appUpdate.isUpdateAvailable -> "Update to ${glance.appUpdate.latestRelease?.tagName ?: "Latest"}"
                                glance.appUpdate.isChecking -> "Checking GitHub..."
                                else -> "v${glance.appUpdate.currentVersionName} · Check GitHub"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = style.textPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                Surface(
                    onClick = onClose,
                    shape = style.controlShape,
                    color = style.cardElevated,
                    border = BorderStroke(1.dp, style.cardBorder),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Settings",
                        tint = style.textPrimary,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Two-column scrollable content on tablet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // LEFT COLUMN: Widgets & Ambient Triggers
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    SettingsSectionCard(title = "HOME & AMBIENT WIDGETS", style = style) {
                        val isPureClockOnly = !settings.showWeatherWidget &&
                            !settings.showCalendarWidget &&
                            !settings.showTasksWidget &&
                            !settings.showMediaWidget
                        ToggleRow("Weather Card", settings.showWeatherWidget, style, onSetShowWeather)
                        ToggleRow("Now Playing (Compact Card)", settings.showMediaWidget, style, onSetShowMedia)
                        ToggleRow("Google Calendar (Up Next)", settings.showCalendarWidget, style, onSetShowCalendar)
                        ToggleRow("Tasks & Reminders", settings.showTasksWidget, style, onSetShowTasks)
                        ToggleRow("Next Alarm & Active Timer Pills", settings.showTimerAlarmPill, style, onSetShowTimerPill)

                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                onClick = onClockOnlyPreset,
                                shape = style.controlShape,
                                color = if (isPureClockOnly) style.accent else style.chipBackground,
                                border = BorderStroke(1.dp, if (isPureClockOnly) style.accent else style.cardBorder),
                            ) {
                                Text(
                                    text = if (isPureClockOnly) "Pure Clock-Only (Active)" else "Pure Clock-Only (Centered)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isPureClockOnly) Color.Black else style.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                            if (isPureClockOnly) {
                                Surface(
                                    onClick = {
                                        onSetShowWeather(true)
                                        onSetShowMedia(true)
                                        onSetShowCalendar(true)
                                    },
                                    shape = style.controlShape,
                                    color = style.chipBackground,
                                    border = BorderStroke(1.dp, style.cardBorder),
                                ) {
                                    Text(
                                        text = "Restore Default Home Widgets",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = style.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }

                    SettingsSectionCard(title = "CLOCK, SENSORS & SCREEN SAVER", style = style) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Clock Format", style = MaterialTheme.typography.bodyLarge, color = style.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SelectableChip("Auto", settings.use24HourOverride == null, style) { onSetTimeFormat(null) }
                                SelectableChip("12h", settings.use24HourOverride == false, style) { onSetTimeFormat(false) }
                                SelectableChip("24h", settings.use24HourOverride == true, style) { onSetTimeFormat(true) }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        ToggleRow(
                            label = "Auto Night-Dim (Light Sensor)",
                            checked = settings.autoNightDimEnabled,
                            style = style,
                            onCheckedChange = onSetAutoNightDim,
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("In-App Idle Ambient", style = MaterialTheme.typography.bodyLarge, color = style.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "Off", 60 to "1m", 120 to "2m", 300 to "5m").forEach { (sec, label) ->
                                    SelectableChip(label, settings.ambientIdleTimeoutSeconds == sec, style) {
                                        onSetIdleTimeout(sec)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = onSetDefaultHomeClick,
                                shape = style.controlShape,
                                color = style.chipBackground,
                                border = BorderStroke(1.dp, style.cardBorder),
                            ) {
                                Text(
                                    text = "Set Default Home",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = style.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                            Surface(
                                onClick = onOpenDreamSettings,
                                shape = style.controlShape,
                                color = style.accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, style.cardBorderActive),
                            ) {
                                Text(
                                    text = "Android Screen Saver",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = style.accent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(72.dp))
                }

                // RIGHT COLUMN: Live Weather, Google Calendar, Quick Tasks & Timers
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    SettingsSectionCard(title = "LIVE WEATHER (OPEN-METEO)", style = style) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = settings.cityName.ifBlank { "Location not set" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = style.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SelectableChip("°F", settings.useFahrenheit, style) { onSetUseFahrenheit(true) }
                                SelectableChip("°C", !settings.useFahrenheit, style) { onSetUseFahrenheit(false) }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            onClick = onRequestLocationPermission,
                            shape = style.controlShape,
                            color = style.chipBackground,
                            border = BorderStroke(1.dp, style.cardBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.MyLocation, null, tint = style.accent, modifier = Modifier.size(16.dp))
                                Text("Use Tablet Coarse Location", style = MaterialTheme.typography.labelLarge, color = style.textPrimary)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = cityQuery,
                            onValueChange = onCityQueryChange,
                            placeholder = { Text("Search city (e.g., Austin, London)...", color = style.textMuted) },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = style.accent) },
                            singleLine = true,
                            shape = style.controlShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = style.cardElevated,
                                unfocusedContainerColor = style.cardBackground,
                                focusedBorderColor = style.cardBorderActive,
                                unfocusedBorderColor = style.cardBorder,
                                focusedTextColor = style.textPrimary,
                                unfocusedTextColor = style.textPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (isSearchingCities) {
                            Text(
                                text = "Searching cities...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textMuted,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        } else if (cityResults.isNotEmpty()) {
                            Column(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                cityResults.forEach { city ->
                                    Surface(
                                        onClick = { onSelectCity(city) },
                                        shape = style.controlShape,
                                        color = style.cardElevated,
                                        border = BorderStroke(1.dp, style.cardBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = city.displayLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = style.textPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsSectionCard(title = "GOOGLE ACCOUNT HUB (YT MUSIC · TASKS · CALENDAR · GMAIL)", style = style) {
                        val google = glance.googleAccount
                        val uriHandler = LocalUriHandler.current
                        Text(
                            text = if (google.isConnected) {
                                val who = google.accountLabel.ifBlank { "Google Account" }
                                "Connected ($who) · ${google.statusMessage ?: "Synced"}"
                            } else {
                                "1-tap tablet sign-in unlocks created YouTube Music playlists & tracks, two-way Google Tasks sync, voice Calendar event creation, and Gmail unread briefings."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (google.isConnected) style.accent else style.textSecondary,
                        )
                        if (!google.errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = google.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.accentWarm,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (google.isConnected) {
                                Surface(
                                    onClick = onSyncGoogleAccount,
                                    shape = style.controlShape,
                                    color = style.accent.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, style.cardBorderActive),
                                ) {
                                    Text(
                                        text = if (google.isSyncing) "Syncing..." else "Sync Now",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = style.accent,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    )
                                }
                                Surface(
                                    onClick = onConnectGoogleAccount,
                                    shape = style.controlShape,
                                    color = style.chipBackground,
                                    border = BorderStroke(1.dp, style.cardBorder),
                                ) {
                                    Text(
                                        text = "Reconnect",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = style.textSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                                Surface(
                                    onClick = onDisconnectGoogleAccount,
                                    shape = style.controlShape,
                                    color = style.chipBackground,
                                    border = BorderStroke(1.dp, style.cardBorder),
                                ) {
                                    Text(
                                        text = "Disconnect",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = style.textMuted,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                            } else {
                                Surface(
                                    onClick = onConnectGoogleAccount,
                                    shape = style.controlShape,
                                    color = style.accent,
                                ) {
                                    Text(
                                        text = if (google.isAuthorizing) "Connecting..." else "Connect Google Account",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.Black,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    )
                                }
                                Surface(
                                    onClick = {
                                        runCatching { uriHandler.openUri("https://console.cloud.google.com/apis/credentials") }
                                    },
                                    shape = style.controlShape,
                                    color = style.chipBackground,
                                    border = BorderStroke(1.dp, style.cardBorder),
                                ) {
                                    Text(
                                        text = "Google Cloud Console",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        }
                        if (!google.isConnected) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "One-time Google Cloud setup (free, personal Testing mode):\n" +
                                    "1) Enable YouTube Data API v3, Google Tasks API, Google Calendar API & Gmail API.\n" +
                                    "2) OAuth consent screen -> External -> add your Gmail as a Test User.\n" +
                                    "3) Create Android OAuth Client ID -> Package: ${GoogleAccountProtocol.APP_PACKAGE_NAME} · SHA-1: ${GoogleAccountProtocol.DEBUG_SHA1_FINGERPRINT}",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.textMuted,
                            )
                        }
                    }

                    SettingsSectionCard(title = "GEMINI AI ASSISTANT (VOICE, NEWS & HUB TOOLS)", style = style) {
                        val uriHandler = LocalUriHandler.current
                        val hasGeminiKey = glance.gemini.config.apiKey.isNotBlank()
                        Text(
                            text = if (hasGeminiKey) {
                                "Status: Connected — full Gemini voice Q&A, live news, and smart-hub tools enabled."
                            } else {
                                "No key needed for offline voice commands (Play/Pause/Skip music, Volume up/down/%, Show lyrics, Weather, Time, Calendar, Timers, Smart Home, Tasks, Open apps). A free Gemini API key adds general Q&A (e.g. \"How many tsp in a cup?\") and live news/web search."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasGeminiKey) style.accent else style.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "How to add a free key: 1) Tap \"Get Free API Key\" below -> sign in with Google -> Create API key. 2) Copy the key (starts with AIza...). 3) Paste it below and tap Save Key.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.textMuted,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            onClick = {
                                runCatching { uriHandler.openUri("https://aistudio.google.com/apikey") }
                            },
                            shape = style.controlShape,
                            color = style.accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, style.cardBorderActive),
                        ) {
                            Text(
                                text = "Get Free API Key (aistudio.google.com/apikey)",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.accent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = geminiKeyDraft,
                            onValueChange = { geminiKeyDraft = it },
                            placeholder = { Text("Paste Gemini API Key (AIza...)", color = style.textMuted) },
                            label = {
                                Text(
                                    text = if (hasGeminiKey) "Gemini API Key (Saved)" else "Gemini API Key",
                                    color = style.textMuted,
                                )
                            },
                            singleLine = true,
                            shape = style.controlShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = style.cardElevated,
                                unfocusedContainerColor = style.cardBackground,
                                focusedBorderColor = style.cardBorderActive,
                                unfocusedBorderColor = style.cardBorder,
                                focusedTextColor = style.textPrimary,
                                unfocusedTextColor = style.textPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                GeminiModelOption.entries.forEach { opt ->
                                    SelectableChip(
                                        label = if (opt == GeminiModelOption.HYDROGEN) "4 Hydrogen" else "4 Argon",
                                        selected = glance.gemini.config.model == opt,
                                        style = style,
                                        onClick = { onSetGeminiModel(opt) },
                                    )
                                }
                            }
                            Surface(
                                onClick = { onSaveGeminiApiKey(geminiKeyDraft) },
                                shape = style.controlShape,
                                color = style.accent,
                            ) {
                                Text(
                                    text = "Save Key",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        ToggleRow(
                            label = "Vocal Feedback (Read Answers Aloud)",
                            checked = glance.gemini.config.speakResponses,
                            style = style,
                            onCheckedChange = onSetGeminiSpeakResponses,
                        )
                        ToggleRow(
                            label = "Google Search Grounding (News & Facts)",
                            checked = glance.gemini.config.enableGoogleSearch,
                            style = style,
                            onCheckedChange = onSetGeminiGoogleSearch,
                        )
                    }

                    SettingsSectionCard(title = "HANDS-FREE WAKE WORD (CUSTOM & TEACHABLE)", style = style) {
                        val wake = glance.wakeWord
                        Text(
                            text = "Say a custom phrase (like \"hey hub\") so this tablet answers directly without your phone in your pocket hijacking \"Hey Google\". 100% offline, zero API keys.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.textSecondary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (!wake.isModelDownloaded) {
                            Text(
                                text = "One-time setup: download the ~40 MB offline English voice model into tablet storage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.textMuted,
                            )
                            if (wake.isDownloadingModel) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { wake.modelDownloadProgress.coerceIn(0f, 1f) },
                                    color = style.accent,
                                    trackColor = style.cardBorder,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (!wake.errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = wake.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.accentWarm,
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                onClick = { if (!wake.isDownloadingModel) onDownloadWakeWordModel() },
                                shape = style.controlShape,
                                color = style.accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, style.cardBorderActive),
                            ) {
                                Text(
                                    text = if (wake.isDownloadingModel) {
                                        "Downloading Model ${(wake.modelDownloadProgress * 100).toInt()}%..."
                                    } else {
                                        "1-Tap Setup: Download & Enable (~40 MB)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.accent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                )
                            }
                        } else {
                            // Live Status Strip + Real-Time Mic Level Bar
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val dotColor = when {
                                    wake.isTeaching -> style.accentWarm
                                    wake.isListening -> Color(0xFF1DB954)
                                    wake.enabled -> style.accent
                                    else -> style.textMuted
                                }
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(dotColor, shape = style.pillShape),
                                )
                                Text(
                                    text = wake.statusMessage ?: if (wake.isListening) {
                                        "Listening for \"${wake.wakePhrase}\"..."
                                    } else {
                                        "Ready"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (wake.isListening || wake.isTeaching) style.textPrimary else style.textSecondary,
                                )
                            }

                            if (wake.isListening) {
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { wake.micLevel.coerceIn(0.03f, 1f) },
                                    color = Color(0xFF1DB954),
                                    trackColor = style.cardBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp),
                                )
                            }

                            if (!wake.errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = wake.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.accentWarm,
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            ToggleRow(
                                label = "Enable Hands-Free Wake Word",
                                checked = wake.enabled,
                                style = style,
                                onCheckedChange = onSetWakeWordEnabled,
                            )
                            ToggleRow(
                                label = "Only Listen While Charging / Docked",
                                checked = wake.onlyWhenCharging,
                                style = style,
                                onCheckedChange = onSetWakeWordOnlyWhenCharging,
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "WAKE PHRASE (USE \"HEY HUB\" SO YOUR PHONE IGNORES IT, OR \"HEY GOOGLE\" IF SYSTEM HOTWORD IS OFF)",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.textMuted,
                                letterSpacing = 0.6.sp,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf("hey hub", "hey google", "hey lenovo", "hey jarvis", "computer").forEach { preset ->
                                    SelectableChip(
                                        label = preset,
                                        selected = wake.wakePhrase.equals(preset, ignoreCase = true),
                                        style = style,
                                        onClick = {
                                            wakePhraseDraft = preset
                                            onSaveWakeWordPhrase(preset)
                                        },
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = wakePhraseDraft,
                                    onValueChange = { wakePhraseDraft = it },
                                    singleLine = true,
                                    label = { Text("Wake Phrase") },
                                    placeholder = { Text("e.g. hey hub") },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = style.textPrimary,
                                        unfocusedTextColor = style.textPrimary,
                                        focusedBorderColor = style.cardBorderActive,
                                        unfocusedBorderColor = style.cardBorder,
                                        focusedLabelColor = style.accent,
                                        unfocusedLabelColor = style.textMuted,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    onClick = { onSaveWakeWordPhrase(wakePhraseDraft) },
                                    shape = style.controlShape,
                                    color = style.accent,
                                ) {
                                    Text(
                                        text = "Save",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.Black,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    onClick = {
                                        if (wake.isTeaching) onCancelTeachingWakeWord()
                                        else onStartTeachingWakeWord()
                                    },
                                    shape = style.controlShape,
                                    color = if (wake.isTeaching) {
                                        style.accentWarm.copy(alpha = 0.2f)
                                    } else {
                                        Color(0xFF1DB954).copy(alpha = 0.18f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (wake.isTeaching) style.accentWarm.copy(alpha = 0.65f) else Color(0xFF1DB954).copy(alpha = 0.65f),
                                    ),
                                ) {
                                    Text(
                                        text = if (wake.isTeaching) {
                                            "Cancel Teaching (${wake.teachStep}/3)"
                                        } else {
                                            "Teach My Voice (Say \"${wake.wakePhrase}\" 3×)"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                                if (wake.learnedAliases.isNotEmpty()) {
                                    Surface(
                                        onClick = onClearLearnedWakeAliases,
                                        shape = style.controlShape,
                                        color = style.chipBackground,
                                        border = BorderStroke(1.dp, style.cardBorder),
                                    ) {
                                        Text(
                                            text = "Clear ${wake.learnedAliases.size} Learned",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = style.textMuted,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        )
                                    }
                                }
                            }
                            if (wake.learnedAliases.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Learned voice variants: ${wake.learnedAliases.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.textMuted,
                                )
                            }
                        }
                    }

                    SettingsSectionCard(title = "SMART HOME PROVIDER (HOME ASSISTANT / GOOGLE HOME)", style = style) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SmartHomeProvider.entries.forEach { provider ->
                                SelectableChip(
                                    label = provider.displayName,
                                    selected = glance.smartHome.config.provider == provider,
                                    style = style,
                                    onClick = { onSetSmartHomeProvider(provider) },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        when (glance.smartHome.config.provider) {
                            SmartHomeProvider.HOME_ASSISTANT -> {
                                OutlinedTextField(
                                    value = haUrlDraft,
                                    onValueChange = { haUrlDraft = it },
                                    placeholder = { Text("http://homeassistant.local:8123", color = style.textMuted) },
                                    label = { Text("Home Assistant URL", color = style.textMuted) },
                                    singleLine = true,
                                    shape = style.controlShape,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = style.cardElevated,
                                        unfocusedContainerColor = style.cardBackground,
                                        focusedBorderColor = style.cardBorderActive,
                                        unfocusedBorderColor = style.cardBorder,
                                        focusedTextColor = style.textPrimary,
                                        unfocusedTextColor = style.textPrimary,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = haTokenDraft,
                                    onValueChange = { haTokenDraft = it },
                                    placeholder = { Text("Paste Long-Lived Access Token...", color = style.textMuted) },
                                    label = { Text("Long-Lived Access Token", color = style.textMuted) },
                                    singleLine = true,
                                    shape = style.controlShape,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = style.cardElevated,
                                        unfocusedContainerColor = style.cardBackground,
                                        focusedBorderColor = style.cardBorderActive,
                                        unfocusedBorderColor = style.cardBorder,
                                        focusedTextColor = style.textPrimary,
                                        unfocusedTextColor = style.textPrimary,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = glance.smartHome.statusMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = style.textSecondary,
                                        maxLines = 2,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Surface(
                                        onClick = { onSaveHomeAssistant(haUrlDraft, haTokenDraft) },
                                        shape = style.controlShape,
                                        color = style.accent,
                                    ) {
                                        Text(
                                            text = "Connect",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.Black,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        )
                                    }
                                }
                            }

                            SmartHomeProvider.GOOGLE_HOME -> {
                                Text(
                                    text = glance.smartHome.statusMessage
                                        ?: "Native Google Home APIs SDK is active. Tap Connect Google Home to authorize and load your lights, switches, thermostats, and locks.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (glance.smartHome.isConnected) style.accent else style.textSecondary,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        onClick = onConnectGoogleHome,
                                        shape = style.controlShape,
                                        color = style.accent,
                                    ) {
                                        Text(
                                            text = if (glance.smartHome.isConnected) "Reconnect Google Home" else "Connect Google Home",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.Black,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        )
                                    }
                                    Surface(
                                        onClick = onOpenGoogleHomeApp,
                                        shape = style.controlShape,
                                        color = style.chipBackground,
                                        border = BorderStroke(1.dp, style.cardBorder),
                                    ) {
                                        Text(
                                            text = "Open App",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = style.textPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        )
                                    }
                                }
                            }

                            SmartHomeProvider.DEMO -> {
                                Text(
                                    text = "Interactive demo smart home devices are active on the Smart Home page. Switch to Home Assistant above anytime for real local devices.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = style.textSecondary,
                                )
                            }
                        }
                    }

                    SettingsSectionCard(title = "MEDIA (SPOTIFY & YOUTUBE MUSIC)", style = style) {
                        Text(
                            text = "DEFAULT MUSIC SERVICE",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.textMuted,
                            letterSpacing = 1.sp,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DefaultMusicService.entries.forEach { service ->
                                val selected = settings.defaultMusicService == service
                                val brandColor = Color(service.brandColorArgb)
                                Surface(
                                    onClick = { onSetDefaultMusicService(service) },
                                    shape = style.controlShape,
                                    color = if (selected) brandColor.copy(alpha = 0.2f) else style.chipBackground,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) brandColor.copy(alpha = 0.7f) else style.cardBorder,
                                    ),
                                ) {
                                    Text(
                                        text = service.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) style.textPrimary else style.textSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = style.cardBorder)
                        Spacer(modifier = Modifier.height(14.dp))

                        // Spotify Connect PKCE (Car -> Tablet Handoff)
                        val sp = glance.spotifyConnect
                        Text(
                            text = "SPOTIFY CONNECT (CAR → TABLET HANDOFF)",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(DefaultMusicService.SPOTIFY.brandColorArgb),
                            letterSpacing = 1.sp,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (sp.isConnected) {
                                "Connected as ${sp.userDisplayName.ifBlank { "Spotify User" }}" +
                                    (sp.statusMessage?.let { " · $it" } ?: "")
                            } else {
                                "Optional: Paste your free Spotify Developer Client ID (Dev Mode supports up to 5 personal users) and add Redirect URI: ${SpotifyConnectProtocol.REDIRECT_URI}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = style.textSecondary,
                        )
                        if (!sp.errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = sp.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.accentWarm,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = spotifyClientIdDraft,
                            onValueChange = { spotifyClientIdDraft = it },
                            singleLine = true,
                            label = { Text("Spotify Client ID") },
                            placeholder = { Text("Paste Client ID from developer.spotify.com") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = style.textPrimary,
                                unfocusedTextColor = style.textPrimary,
                                focusedBorderColor = Color(DefaultMusicService.SPOTIFY.brandColorArgb),
                                unfocusedBorderColor = style.cardBorder,
                                focusedLabelColor = Color(DefaultMusicService.SPOTIFY.brandColorArgb),
                                unfocusedLabelColor = style.textMuted,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                onClick = { onBeginSpotifySignIn(spotifyClientIdDraft) },
                                shape = style.controlShape,
                                color = Color(DefaultMusicService.SPOTIFY.brandColorArgb).copy(alpha = 0.2f),
                                border = BorderStroke(
                                    1.dp,
                                    Color(DefaultMusicService.SPOTIFY.brandColorArgb).copy(alpha = 0.7f),
                                ),
                            ) {
                                Text(
                                    text = if (sp.isConnected) "Reconnect Spotify" else "Sign in with Spotify",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                )
                            }
                            if (spotifyClientIdDraft.isNotBlank() && spotifyClientIdDraft != sp.clientId) {
                                Surface(
                                    onClick = { onSaveSpotifyClientId(spotifyClientIdDraft) },
                                    shape = style.controlShape,
                                    color = style.chipBackground,
                                    border = BorderStroke(1.dp, style.cardBorder),
                                ) {
                                    Text(
                                        text = "Save Client ID",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                            }
                            if (sp.isConnected) {
                                Surface(
                                    onClick = onRefreshSpotifyConnect,
                                    shape = style.controlShape,
                                    color = style.chipBackground,
                                    border = BorderStroke(1.dp, style.cardBorder),
                                ) {
                                    Text(
                                        text = "Sync Now",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                                Surface(
                                    onClick = onDisconnectSpotify,
                                    shape = style.controlShape,
                                    color = style.chipBackground,
                                    border = BorderStroke(1.dp, style.cardBorder),
                                ) {
                                    Text(
                                        text = "Disconnect",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textMuted,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = style.cardBorder)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = if (glance.media.hasNotificationAccess) {
                                "Notification Access: Connected (${glance.media.sessions.size} active session${if (glance.media.sessions.size == 1) "" else "s"})"
                            } else {
                                "Notification Access required for live Now Playing & Lyrics"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = style.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Android 15 sideload note: If blocked as a Restricted Setting, tap 1. App Info → tap ⋮ (top right) → Allow restricted settings, then tap 2. Allow Smart Hub.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textMuted,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = onOpenOwnAppInfo,
                                shape = style.controlShape,
                                color = style.chipBackground,
                                border = BorderStroke(1.dp, style.cardBorder),
                            ) {
                                Text(
                                    text = "1. App Info (⋮ Unlock)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                )
                            }
                            Surface(
                                onClick = onOpenNotificationAccessSettings,
                                shape = style.controlShape,
                                color = style.accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, style.cardBorderActive),
                            ) {
                                Text(
                                    text = if (glance.media.hasNotificationAccess) "2. Manage Access" else "2. Allow Smart Hub",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.accent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }

                    SettingsSectionCard(title = "GOOGLE CALENDAR SYNC", style = style) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (glance.hasCalendarPermission) {
                                        "Connected (${glance.calendarEvents.size} upcoming events)"
                                    } else {
                                        "Reads synced Google Calendars from Android"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = style.textPrimary,
                                )
                                Text(
                                    text = "No extra Google login required — uses your tablet's synced account.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = style.textMuted,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            if (!glance.hasCalendarPermission) {
                                Surface(
                                    onClick = onRequestCalendarPermission,
                                    shape = style.controlShape,
                                    color = style.accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, style.cardBorderActive),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Rounded.CalendarMonth, null, tint = style.accent, modifier = Modifier.size(16.dp))
                                        Text("Allow", style = MaterialTheme.typography.labelLarge, color = style.accent)
                                    }
                                }
                            }
                        }
                    }

                    SettingsSectionCard(title = "QUICK TASKS & TIMERS", style = style) {
                        // Quick timer presets
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Timer, null, tint = style.accentWarm, modifier = Modifier.size(18.dp))
                            listOf(5, 10, 15, 30).forEach { mins ->
                                SelectableChip(
                                    label = "+${mins}m",
                                    selected = false,
                                    style = style,
                                    onClick = { onStartQuickTimer("${mins}m Timer", mins) },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = style.cardBorder)
                        Spacer(modifier = Modifier.height(14.dp))

                        // Add Task field
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = newTaskText,
                                onValueChange = { newTaskText = it },
                                placeholder = { Text("Add reminder...", color = style.textMuted) },
                                singleLine = true,
                                shape = style.controlShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = style.cardElevated,
                                    unfocusedContainerColor = style.cardBackground,
                                    focusedBorderColor = style.cardBorderActive,
                                    unfocusedBorderColor = style.cardBorder,
                                    focusedTextColor = style.textPrimary,
                                    unfocusedTextColor = style.textPrimary,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                onClick = {
                                    if (newTaskText.isNotBlank()) {
                                        onAddTask(newTaskText)
                                        newTaskText = ""
                                    }
                                },
                                shape = style.controlShape,
                                color = style.accent,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add task",
                                    tint = Color.Black,
                                    modifier = Modifier
                                        .padding(14.dp)
                                        .size(20.dp),
                                )
                            }
                        }

                        if (glance.tasks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                glance.tasks.take(6).forEach { task ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onToggleTask(task.id) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = if (task.isDone) style.accent else style.textMuted,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (task.isDone) style.textMuted else style.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteTask(task.id) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Delete task",
                                                tint = style.textMuted,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSectionCard(title = "APP UPDATES · GITHUB RELEASES", style = style) {
                        val upd = glance.appUpdate
                        Text(
                            text = "Installed: v${upd.currentVersionName} (build ${upd.currentVersionCode})",
                            style = MaterialTheme.typography.bodyLarge,
                            color = style.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Checks GitHub Releases and installs updates in-place over Wi-Fi. While the repo is private, paste a read-only GitHub token (Contents: Read-only); leave blank if public.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.textMuted,
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = updateRepoDraft,
                            onValueChange = { updateRepoDraft = it },
                            singleLine = true,
                            label = { Text("GitHub Repo (owner/repo)") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = style.textPrimary,
                                unfocusedTextColor = style.textPrimary,
                                focusedBorderColor = style.cardBorderActive,
                                unfocusedBorderColor = style.cardBorder,
                                focusedLabelColor = style.accent,
                                unfocusedLabelColor = style.textMuted,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = updateTokenDraft,
                            onValueChange = { updateTokenDraft = it },
                            singleLine = true,
                            label = { Text("GitHub Token (Private Repo Read-Only PAT)") },
                            placeholder = { Text("github_pat_... (optional if public)") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = style.textPrimary,
                                unfocusedTextColor = style.textPrimary,
                                focusedBorderColor = style.cardBorderActive,
                                unfocusedBorderColor = style.cardBorder,
                                focusedLabelColor = style.accent,
                                unfocusedLabelColor = style.textMuted,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (!upd.statusMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = upd.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (upd.isUpdateAvailable) style.accent else style.textSecondary,
                            )
                        }
                        if (!upd.errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = upd.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.accentWarm,
                            )
                        }
                        if (upd.isDownloading) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { upd.downloadProgress.coerceIn(0f, 1f) },
                                color = style.accent,
                                trackColor = style.cardBorder,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        upd.latestRelease?.let { rel ->
                            if (rel.bodyNotes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = rel.bodyNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.textSecondary,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (updateRepoDraft != upd.repoSlug || updateTokenDraft != upd.githubToken) {
                                Surface(
                                    onClick = { onSaveUpdateConfig(updateRepoDraft, updateTokenDraft) },
                                    shape = style.controlShape,
                                    color = style.chipBackground,
                                    border = BorderStroke(1.dp, style.cardBorder),
                                ) {
                                    Text(
                                        text = "Save Config",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    if (updateRepoDraft != upd.repoSlug || updateTokenDraft != upd.githubToken) {
                                        onSaveUpdateConfig(updateRepoDraft, updateTokenDraft)
                                    }
                                    onCheckForUpdates()
                                },
                                shape = style.controlShape,
                                color = style.accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, style.cardBorderActive),
                            ) {
                                Text(
                                    text = if (upd.isChecking) "Checking..." else "Check for Updates",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.accent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                )
                            }
                            upd.latestRelease?.let { rel ->
                                val sizeStr = AppUpdateProtocol.formatBytes(rel.apkSizeBytes)
                                val label = when {
                                    upd.isDownloading -> "Downloading ${(upd.downloadProgress * 100).toInt()}%"
                                    upd.isUpdateAvailable -> "Download & Install ${rel.tagName}" +
                                        if (sizeStr.isNotBlank()) " ($sizeStr)" else ""
                                    else -> "Reinstall ${rel.tagName}"
                                }
                                Surface(
                                    onClick = { if (!upd.isDownloading) onDownloadAndInstallUpdate() },
                                    shape = style.controlShape,
                                    color = if (upd.isUpdateAvailable) {
                                        Color(0xFF1DB954).copy(alpha = 0.22f)
                                    } else {
                                        style.chipBackground
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (upd.isUpdateAvailable) Color(0xFF1DB954).copy(alpha = 0.7f) else style.cardBorder,
                                    ),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        }
                    }

                    val settingsContext = LocalContext.current
                    var lastCrashEntry by remember { mutableStateOf(CrashLogStore.readLastCrash(settingsContext)) }
                    var copiedCrash by remember { mutableStateOf(false) }
                    lastCrashEntry?.let { (crashTime, crashTrace) ->
                        SettingsSectionCard(title = "DIAGNOSTICS · LAST ERROR LOG", style = style) {
                            Text(
                                text = if (crashTime.isNotBlank()) "Recorded at $crashTime" else "Last recorded error",
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textSecondary,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = style.controlShape,
                                color = Color.Black.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, style.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = crashTrace.take(1200),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                    ),
                                    color = style.textSecondary,
                                    maxLines = 16,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    onClick = {
                                        val cm = settingsContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Smart Hub Crash Log", crashTrace))
                                        copiedCrash = true
                                    },
                                    shape = style.controlShape,
                                    color = style.accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, style.cardBorderActive),
                                ) {
                                    Text(
                                        text = if (copiedCrash) "Copied!" else "Copy Trace",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.accent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                                Surface(
                                    onClick = {
                                        CrashLogStore.clear(settingsContext)
                                        lastCrashEntry = null
                                        copiedCrash = false
                                    },
                                    shape = style.controlShape,
                                    color = style.chipBackground,
                                    border = BorderStroke(1.dp, style.cardBorder),
                                ) {
                                    Text(
                                        text = "Clear Log",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textMuted,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    style: HubVisualStyle,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = style.textMuted,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    style: HubVisualStyle,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = style.controlShape,
        color = if (selected) style.accent else style.chipBackground,
        border = BorderStroke(1.dp, if (selected) style.accent else style.cardBorder),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.Black else style.textPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    style: HubVisualStyle,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = style.textPrimary,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
