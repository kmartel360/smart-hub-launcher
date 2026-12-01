package com.smarthub.launcher.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.model.GeminiMessage
import com.smarthub.launcher.data.model.GeminiUiState
import com.smarthub.launcher.data.model.HubThemePreset
import com.smarthub.launcher.ui.theme.HubVisualStyle

/**
 * Persistent bottom Gemini bar + dynamic page switcher aligned cleanly beside the
 * bottom-left Quick Access Apps button across every screen.
 */
@Composable
fun PersistentGeminiBottomBar(
    currentPage: Int,
    isMusicPlaying: Boolean,
    style: HubVisualStyle,
    subtleMode: Boolean,
    onSelectPage: (Int) -> Unit,
    onOpenGeminiOverlay: () -> Unit,
    onStartVoiceMic: () -> Unit,
    pageLabels: List<String> = listOf("Home", if (isMusicPlaying) "Playing" else "Music"),
    activeWakePhrase: String? = null,
    embeddedInColumn: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isNightDim = style.effectiveTheme == HubThemePreset.NIGHT_DIM
    val geminiGradient = if (isNightDim) {
        Brush.horizontalGradient(listOf(style.textPrimary, style.textSecondary))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF4285F4), Color(0xFF9B72CB), Color(0xFFD96570)))
    }

    val barModifier = if (embeddedInColumn) {
        // Parent column already applies 24dp horizontal safe-drawing padding; reserve 128dp on left for the 114dp Apps button + 14dp gap
        modifier
            .fillMaxWidth()
            .padding(start = 128.dp)
    } else {
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 152.dp, end = 24.dp, bottom = 16.dp)
    }

    Row(
        modifier = barModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Center Gemini Assistant Bar (46dp baseline aligned with Apps button & Page Switcher)
        Surface(
            onClick = onOpenGeminiOverlay,
            shape = style.pillShape,
            color = if (subtleMode) style.cardBackground.copy(alpha = 0.78f) else style.cardElevated,
            border = BorderStroke(
                width = 1.dp,
                brush = if (subtleMode || isNightDim) {
                    Brush.horizontalGradient(listOf(style.cardBorder, style.cardBorder))
                } else {
                    geminiGradient
                },
            ),
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 520.dp)
                .height(46.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Gemini",
                        tint = if (isNightDim) style.textPrimary else Color(0xFF8AB4F8),
                        modifier = Modifier.size(19.dp),
                    )
                    if (!activeWakePhrase.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(Color(0xFF1DB954), shape = style.pillShape),
                        )
                    }
                    Text(
                        text = if (!activeWakePhrase.isNullOrBlank()) {
                            "Say \"$activeWakePhrase\" or ask Gemini..."
                        } else {
                            "Ask Gemini anything..."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = style.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Direct Hands-Free Mic Trigger inside Gemini Bar
                Surface(
                    onClick = onStartVoiceMic,
                    shape = style.pillShape,
                    color = style.chipBackground,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Speak to Gemini",
                        tint = if (isNightDim) style.textPrimary else style.accent,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .size(18.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Right-aligned Dynamic Page Switcher (46dp baseline match)
        Surface(
            shape = style.controlShape,
            color = if (subtleMode) style.cardBackground.copy(alpha = 0.72f) else style.cardElevated,
            border = BorderStroke(1.dp, style.cardBorder),
            modifier = Modifier.height(46.dp),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                pageLabels.forEachIndexed { index, rawLabel ->
                    val display = if (rawLabel.equals("Music", ignoreCase = true) && isMusicPlaying) {
                        "Playing"
                    } else {
                        rawLabel
                    }
                    val icon = when {
                        rawLabel.equals("Music", ignoreCase = true) || rawLabel.equals("Playing", ignoreCase = true) ->
                            Icons.Rounded.MusicNote
                        else -> Icons.Rounded.Home
                    }
                    PagePill(
                        icon = icon,
                        label = display,
                        selected = currentPage == index,
                        style = style,
                        onClick = { onSelectPage(index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PagePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    style: HubVisualStyle,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = style.controlShape,
        color = if (selected) style.accent else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.Black else style.textSecondary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.Black else style.textSecondary,
            )
        }
    }
}

/**
 * Lenovo Smart Display–style Gemini Assistant Overlay:
 * - Real-time voice input (live partial transcript) + spoken vocal feedback (TTS) + readable text cards
 * - Powered by Gemini 4 Hydrogen (`v1` Interactions API) with Google Search grounding (news/facts)
 *   and live Smart Hub function calling (music, volume, timers, smart home, tasks, calendar, apps)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiAssistantOverlay(
    gemini: GeminiUiState,
    style: HubVisualStyle,
    onSubmitQuery: (String) -> Unit,
    onToggleMic: () -> Unit,
    onToggleSpeakResponses: (Boolean) -> Unit,
    onStopSpeaking: () -> Unit,
    onResetChat: () -> Unit,
    onOpenSettingsForApiKey: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val context = LocalContext.current

    LaunchedEffect(gemini.messages.size, gemini.isThinking) {
        if (gemini.messages.isNotEmpty()) {
            listState.animateScrollToItem(gemini.messages.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 32.dp, vertical = 22.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = style.cardShape,
            color = style.cardElevated,
            border = BorderStroke(1.dp, style.cardBorderActive),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .heightIn(max = 580.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF8AB4F8),
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(
                                text = "Gemini Smart Hub",
                                style = MaterialTheme.typography.titleLarge,
                                color = style.textPrimary,
                            )
                            Text(
                                text = "${gemini.config.model.displayName} · Search & Hub Tools",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.textMuted,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (gemini.isSpeaking) {
                            Surface(
                                onClick = onStopSpeaking,
                                shape = style.controlShape,
                                color = style.accentWarm.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, style.accentWarm),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Rounded.Stop, null, tint = style.accentWarm, modifier = Modifier.size(15.dp))
                                    Text("Stop", style = MaterialTheme.typography.labelMedium, color = style.accentWarm)
                                }
                            }
                        }

                        // Voice Reply Toggle
                        Surface(
                            onClick = { onToggleSpeakResponses(!gemini.config.speakResponses) },
                            shape = style.controlShape,
                            color = style.chipBackground,
                            border = BorderStroke(1.dp, style.cardBorder),
                        ) {
                            Icon(
                                imageVector = if (gemini.config.speakResponses) {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                },
                                contentDescription = "Toggle voice reply",
                                tint = if (gemini.config.speakResponses) style.accent else style.textMuted,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp),
                            )
                        }

                        if (gemini.messages.isNotEmpty()) {
                            Surface(
                                onClick = onResetChat,
                                shape = style.controlShape,
                                color = style.chipBackground,
                                border = BorderStroke(1.dp, style.cardBorder),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = "New conversation",
                                    tint = style.textSecondary,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(18.dp),
                                )
                            }
                        }

                        Surface(
                            onClick = onDismiss,
                            shape = style.controlShape,
                            color = style.chipBackground,
                            border = BorderStroke(1.dp, style.cardBorder),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Gemini",
                                tint = style.textPrimary,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = style.cardBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // API Key Setup Prompt Banner if not yet configured
                if (gemini.config.apiKey.isBlank()) {
                    Surface(
                        onClick = onOpenSettingsForApiKey,
                        shape = style.controlShape,
                        color = style.accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, style.cardBorderActive),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Key, null, tint = style.accent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Add your free Gemini API key in Settings for live answers, news & voice replies (local timers/music/home still work now).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = style.textPrimary,
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Add Key", style = MaterialTheme.typography.labelLarge, color = style.accent)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Conversation History or Quick Starters
                if (gemini.messages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "TRY ASKING BY VOICE OR TEXT",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.textMuted,
                            letterSpacing = 1.sp,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                "How many teaspoons in a cup?",
                                "What's the top news today?",
                                "What's on my schedule today?",
                                "Play chill acoustic on Spotify",
                                "Set a 10 minute timer",
                                "Turn off living room lights",
                            ).forEach { prompt ->
                                Surface(
                                    onClick = { onSubmitQuery(prompt) },
                                    shape = style.controlShape,
                                    color = style.chipBackground,
                                    border = BorderStroke(1.dp, style.cardBorder),
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = style.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        items(gemini.messages, key = { it.id }) { msg ->
                            GeminiMessageCard(
                                message = msg,
                                style = style,
                                onOpenCitation = { url ->
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                            )
                        }

                        if (gemini.isThinking) {
                            item(key = "thinking_row") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 6.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = style.accent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Thinking...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = style.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Listening Bar or Error Message
                if (gemini.isListening) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = style.controlShape,
                        color = style.accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, style.accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.Mic, null, tint = style.accent, modifier = Modifier.size(18.dp))
                            Text(
                                text = gemini.partialTranscript.ifBlank { "Listening... speak now" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = style.textPrimary,
                            )
                        }
                    }
                } else if (!gemini.errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = gemini.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.accentWarm,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Input Row: Text field + Big Mic Button + Send Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                text = "Ask a question, news, music, timer, or smart home...",
                                color = style.textMuted,
                            )
                        },
                        singleLine = true,
                        shape = style.controlShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (query.isNotBlank()) {
                                    onSubmitQuery(query)
                                    query = ""
                                }
                            },
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = style.cardBackground,
                            unfocusedContainerColor = style.cardBackground,
                            focusedBorderColor = style.cardBorderActive,
                            unfocusedBorderColor = style.cardBorder,
                            focusedTextColor = style.textPrimary,
                            unfocusedTextColor = style.textPrimary,
                        ),
                        modifier = Modifier.weight(1f),
                    )

                    Surface(
                        onClick = onToggleMic,
                        shape = style.controlShape,
                        color = if (gemini.isListening) Color(0xFFEF4444) else style.chipBackground,
                        border = BorderStroke(
                            1.dp,
                            if (gemini.isListening) Color(0xFFEF4444) else style.cardBorderActive,
                        ),
                    ) {
                        Icon(
                            imageVector = if (gemini.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (gemini.isListening) "Stop listening" else "Speak to Gemini",
                            tint = if (gemini.isListening) Color.White else style.accent,
                            modifier = Modifier
                                .padding(14.dp)
                                .size(22.dp),
                        )
                    }

                    Surface(
                        onClick = {
                            if (query.isNotBlank()) {
                                onSubmitQuery(query)
                                query = ""
                            }
                        },
                        shape = style.controlShape,
                        color = style.accent,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = Color.Black,
                            modifier = Modifier
                                .padding(14.dp)
                                .size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeminiMessageCard(
    message: GeminiMessage,
    style: HubVisualStyle,
    onOpenCitation: (String) -> Unit,
) {
    if (message.isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Surface(
                shape = style.controlShape,
                color = style.accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, style.cardBorderActive),
                modifier = Modifier.widthIn(max = 560.dp),
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = style.textPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    } else {
        Surface(
            shape = style.controlShape,
            color = style.cardBackground,
            border = BorderStroke(1.dp, style.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (message.toolBadges.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        message.toolBadges.forEach { badge ->
                            Surface(
                                shape = style.pillShape,
                                color = style.accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, style.cardBorderActive),
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = style.textPrimary,
                )

                if (message.citations.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        message.citations.forEach { cite ->
                            Surface(
                                onClick = { onOpenCitation(cite.url) },
                                shape = style.controlShape,
                                color = style.chipBackground,
                                border = BorderStroke(1.dp, style.cardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = cite.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 180.dp),
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = style.accent,
                                        modifier = Modifier.size(12.dp),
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
