package com.smarthub.launcher.ui.components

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smarthub.launcher.data.model.HubThemePreset
import com.smarthub.launcher.ui.theme.HubVisualStyle

/**
 * Persistent bottom Gemini bar + page switcher dots aligned cleanly beside the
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
    onLaunchVoiceAssist: () -> Unit,
    pageLabels: List<String> = listOf("Home", if (isMusicPlaying) "Playing" else "Music"),
    modifier: Modifier = Modifier,
) {
    val isNightDim = style.effectiveTheme == HubThemePreset.NIGHT_DIM
    val geminiGradient = if (isNightDim) {
        Brush.horizontalGradient(listOf(style.textPrimary, style.textSecondary))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF4285F4), Color(0xFF9B72CB), Color(0xFFD96570)))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            // Leave room on the left for the persistent Quick Access Apps button
            .padding(start = 136.dp, end = 24.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Center Gemini Assistant Bar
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
                .widthIn(max = 520.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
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
                    Text(
                        text = "Ask Gemini...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = style.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Quick Voice Trigger inside Gemini Bar
                Surface(
                    onClick = onLaunchVoiceAssist,
                    shape = style.pillShape,
                    color = style.chipBackground,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice Gemini",
                        tint = if (isNightDim) style.textPrimary else style.accent,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .size(18.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Right-aligned Dynamic Page Switcher (Home | Music | Smart Home | Custom Pages)
        Surface(
            shape = style.controlShape,
            color = if (subtleMode) style.cardBackground.copy(alpha = 0.72f) else style.cardElevated,
            border = BorderStroke(1.dp, style.cardBorder),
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
 * Interactive Gemini Assistant Overlay triggered by the persistent bottom Gemini bar.
 * Handles local Smart Hub commands (timers, Spotify/YT Music search playback, app launch,
 * Ambient mode) immediately AND launches Google Gemini / Voice Assist, ready for Gemini Live API.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiAssistantOverlay(
    style: HubVisualStyle,
    onSubmitCommand: (String) -> Unit,
    onLaunchGeminiApp: () -> Unit,
    onLaunchVoiceAssist: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 32.dp, vertical = 24.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = style.cardShape,
            color = style.cardElevated,
            border = BorderStroke(1.dp, style.cardBorderActive),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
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
                        Text(
                            text = "Gemini Smart Hub",
                            style = MaterialTheme.typography.titleLarge,
                            color = style.textPrimary,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            onClick = onLaunchGeminiApp,
                            shape = style.controlShape,
                            color = style.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, style.cardBorderActive),
                        ) {
                            Text(
                                text = "Open Gemini App",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.accent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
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
                                    .padding(7.dp)
                                    .size(18.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Suggested Actions
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "Set 10m timer",
                        "Play chill lo-fi on Spotify",
                        "Play focus music on YouTube Music",
                        "Enter Ambient Mode",
                    ).forEach { suggestion ->
                        Surface(
                            onClick = { onSubmitCommand(suggestion) },
                            shape = style.controlShape,
                            color = style.chipBackground,
                            border = BorderStroke(1.dp, style.cardBorder),
                        ) {
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.labelMedium,
                                color = style.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                text = "Try \"timer 5m\", \"play jazz on Spotify\", \"open Chrome\"...",
                                color = style.textMuted,
                            )
                        },
                        singleLine = true,
                        shape = style.controlShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (query.isNotBlank()) {
                                    onSubmitCommand(query)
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
                        onClick = onLaunchVoiceAssist,
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice Assistant",
                            tint = style.accent,
                            modifier = Modifier
                                .padding(14.dp)
                                .size(22.dp),
                        )
                    }

                    Surface(
                        onClick = {
                            if (query.isNotBlank()) {
                                onSubmitCommand(query)
                                query = ""
                            } else {
                                onLaunchGeminiApp()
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
