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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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

private val QuickGeminiSuggestions = listOf(
    "How many tsp in a cup?",
    "Recipe for chicken piccata",
    "What's the latest news?",
    "Show lyrics",
    "Set a 10 minute timer",
)

/**
 * Unified, calm 44dp Smart Hub bottom dock:
 * - Left gap aligns cleanly beside the 104dp Quick Access Apps button
 * - Center Ask Gemini bar supports live streaming voice transcript, inline typing right in place,
 *   and inline Stop Speaking without throwing a modal popup
 * - Right editorial underline tab switcher (Home · Music · Smart Home)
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
    gemini: GeminiUiState = GeminiUiState(),
    isTyping: Boolean = false,
    onCloseTyping: () -> Unit = {},
    onSubmitQuery: (String) -> Unit = {},
    onStopSpeaking: () -> Unit = {},
    pageLabels: List<String> = listOf("Home", if (isMusicPlaying) "Playing" else "Music"),
    activeWakePhrase: String? = null,
    embeddedInColumn: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isNightDim = style.effectiveTheme == HubThemePreset.NIGHT_DIM
    val textFieldState = rememberTextFieldState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isTyping) {
        if (isTyping) {
            runCatching { focusRequester.requestFocus() }
        } else {
            textFieldState.clearText()
        }
    }

    val barModifier = if (embeddedInColumn) {
        modifier
            .fillMaxWidth()
            .padding(start = 120.dp)
    } else {
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 144.dp, end = 24.dp, bottom = 16.dp)
    }

    Column(
        modifier = barModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Gentle quick-suggestion chips floating directly above the bottom bar while typing
        if (isTyping && textFieldState.text.isBlank()) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickGeminiSuggestions.forEach { suggestion ->
                    Surface(
                        onClick = { onSubmitQuery(suggestion) },
                        shape = style.controlShape,
                        color = style.cardBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelMedium,
                            color = style.textSecondary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val isBarActive = gemini.isListening || isTyping
            val borderColor = when {
                gemini.isListening -> Color(0xFF8AB4F8)
                isTyping -> style.cardBorderActive
                else -> style.cardBorder
            }

            // Center Ask Gemini Bar (in-place voice transcript & typing — zero popup!)
            Surface(
                onClick = { if (!isTyping) onOpenGeminiOverlay() },
                shape = style.controlShape,
                color = if (subtleMode && !isBarActive) style.cardBackground.copy(alpha = 0.72f) else style.cardBackground,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = if (isTyping) 560.dp else 440.dp)
                    .height(44.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Gemini",
                            tint = if (isNightDim) style.textPrimary else Color(0xFF8AB4F8),
                            modifier = Modifier.size(16.dp),
                        )

                        if (isTyping) {
                            BasicTextField(
                                state = textFieldState,
                                lineLimits = TextFieldLineLimits.SingleLine,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = style.textPrimary),
                                cursorBrush = SolidColor(style.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                onKeyboardAction = {
                                    val q = textFieldState.text.toString().trim()
                                    if (q.isNotEmpty()) {
                                        textFieldState.clearText()
                                        onSubmitQuery(q)
                                    }
                                },
                                decorator = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (textFieldState.text.isEmpty()) {
                                            Text(
                                                text = "Ask Gemini anything...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = style.textMuted,
                                                maxLines = 1,
                                            )
                                        }
                                        inner()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester),
                            )
                        } else if (gemini.isListening) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(Color(0xFF8AB4F8), shape = style.pillShape),
                            )
                            Text(
                                text = gemini.partialTranscript.ifBlank { "Listening..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            if (!activeWakePhrase.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(Color(0xFF1DB954), shape = style.pillShape),
                                )
                            }
                            Text(
                                text = if (!activeWakePhrase.isNullOrBlank()) {
                                    "Say \"$activeWakePhrase\" or ask Gemini..."
                                } else {
                                    "Ask Gemini..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (gemini.isSpeaking) {
                            IconButton(
                                onClick = onStopSpeaking,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "Stop speaking",
                                    tint = style.accentWarm,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        if (isTyping) {
                            if (textFieldState.text.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        val q = textFieldState.text.toString().trim()
                                        textFieldState.clearText()
                                        onSubmitQuery(q)
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send",
                                        tint = style.accent,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = onCloseTyping,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close typing",
                                    tint = style.textMuted,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }

                        IconButton(
                            onClick = onStartVoiceMic,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = if (gemini.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (gemini.isListening) "Stop listening" else "Speak to Gemini",
                                tint = when {
                                    gemini.isListening -> Color(0xFF8AB4F8)
                                    isNightDim -> style.textPrimary
                                    else -> style.textSecondary
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(20.dp))

            // Right-aligned Minimal Editorial Page Switcher (clean underline tabs, no bulky box)
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                pageLabels.forEachIndexed { index, rawLabel ->
                    val display = if (rawLabel.equals("Music", ignoreCase = true) && isMusicPlaying) {
                        "Playing"
                    } else {
                        rawLabel
                    }
                    val selected = currentPage == index
                    Column(
                        modifier = Modifier
                            .clickable { onSelectPage(index) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = display,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                letterSpacing = 0.4.sp,
                            ),
                            color = if (selected) style.textPrimary else style.textMuted,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .width(if (selected) 20.dp else 0.dp)
                                .height(2.dp)
                                .background(if (selected) style.accent else Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Native Smart-Display Inline Answer Card (Nest Hub / Lenovo Smart Display aesthetic).
 * Renders seamlessly inside the Home right-hand pane beside your centered clock, or rises
 * cleanly above the bottom bar on Music / Smart Home / Ambient — zero modal popup box!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineGeminiAnswerCard(
    gemini: GeminiUiState,
    isPinned: Boolean,
    style: HubVisualStyle,
    onStopSpeaking: () -> Unit,
    onTogglePin: () -> Unit,
    onExpandFullCanvas: () -> Unit,
    onOpenSettingsForApiKey: () -> Unit,
    onDismiss: () -> Unit,
    compactStrip: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lastUser = gemini.messages.lastOrNull { it.isUser }
    val lastAssistant = gemini.messages.lastOrNull { !it.isUser }
    val isShortAnswer = (lastAssistant?.text?.length ?: 0) in 1..150

    // Match the exact Glass Horizon frosted dashboard surface — never a bright floating popup box!
    Surface(
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compactStrip) 20.dp else 22.dp,
                    vertical = if (compactStrip) 12.dp else 18.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (compactStrip) 8.dp else 12.dp),
        ) {
            // Calm Integrated Header Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val isActiveNow = gemini.isListening || gemini.isThinking || gemini.isSpeaking
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(
                                if (isActiveNow) style.accent else style.textMuted.copy(alpha = 0.6f),
                                shape = style.pillShape,
                            ),
                    )
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = style.accent,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = when {
                            gemini.isListening -> "GEMINI · LISTENING"
                            gemini.isThinking -> "GEMINI · THINKING"
                            gemini.isSpeaking -> "GEMINI · SPEAKING"
                            else -> "GEMINI"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = style.textMuted,
                        letterSpacing = 1.1.sp,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (gemini.isSpeaking) {
                        Surface(
                            onClick = onStopSpeaking,
                            shape = style.controlShape,
                            color = style.accentWarm.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, style.accentWarm.copy(alpha = 0.5f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Stop, null, tint = style.accentWarm, modifier = Modifier.size(13.dp))
                                Text("Stop", style = MaterialTheme.typography.labelSmall, color = style.accentWarm)
                            }
                        }
                    }

                    IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (isPinned) "Unpin answer" else "Pin answer on screen",
                            tint = if (isPinned) style.accent else style.textMuted,
                            modifier = Modifier.size(15.dp),
                        )
                    }

                    if (gemini.messages.isNotEmpty()) {
                        IconButton(onClick = onExpandFullCanvas, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Expand full view",
                                tint = style.textSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = style.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Live Listening / Thinking / Answer / Error Body
            when {
                gemini.isListening -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = style.accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = gemini.partialTranscript.ifBlank { "Speak now — ask a question, control music, or set a timer..." },
                            style = if (gemini.partialTranscript.isNotBlank()) {
                                MaterialTheme.typography.titleMedium
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            color = if (gemini.partialTranscript.isNotBlank()) style.textPrimary else style.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                gemini.isThinking -> {
                    if (lastUser != null) {
                        Text(
                            text = "\"${lastUser.text}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(17.dp),
                            strokeWidth = 2.dp,
                            color = style.accent,
                        )
                        Text(
                            text = "Thinking...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = style.textPrimary,
                        )
                    }
                }

                !gemini.errorMessage.isNullOrBlank() -> {
                    Text(
                        text = gemini.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.accentWarm,
                    )
                    if (gemini.config.apiKey.isBlank()) {
                        Surface(
                            onClick = onOpenSettingsForApiKey,
                            shape = style.controlShape,
                            color = style.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, style.cardBorderActive),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Key, null, tint = style.accent, modifier = Modifier.size(15.dp))
                                Text("Add Free Gemini Key", style = MaterialTheme.typography.labelMedium, color = style.accent)
                            }
                        }
                    }
                }

                lastAssistant != null -> {
                    if (lastUser != null) {
                        Text(
                            text = "\"${lastUser.text}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (compactStrip) 130.dp else 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = lastAssistant.text,
                            style = if (isShortAnswer && !compactStrip) {
                                MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 22.sp,
                                    lineHeight = 30.sp,
                                    fontWeight = FontWeight.Light,
                                )
                            } else {
                                MaterialTheme.typography.bodyLarge.copy(
                                    lineHeight = 22.sp,
                                )
                            },
                            color = style.textPrimary,
                        )

                        if (lastAssistant.toolBadges.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                lastAssistant.toolBadges.forEach { badge ->
                                    Surface(
                                        shape = style.controlShape,
                                        color = style.accent.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, style.cardBorderActive),
                                    ) {
                                        Text(
                                            text = badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (!compactStrip && lastAssistant.citations.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                lastAssistant.citations.take(3).forEach { cite ->
                                    Surface(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(cite.url))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                                )
                                            }
                                        },
                                        shape = style.controlShape,
                                        color = style.chipBackground,
                                        border = BorderStroke(1.dp, style.cardBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = style.textMuted, modifier = Modifier.size(11.dp))
                                            Text(
                                                text = cite.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!isShortAnswer && !compactStrip) {
                        Text(
                            text = "Tap Expand for full-screen reading or Pin to keep while cooking",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.textMuted,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full edge-to-edge native Smart Hub Gemini canvas (NO modal popup dialog!)
 * Used when the user taps "Expand" on a long recipe, news briefing, or multi-turn conversation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiFullCanvasScreen(
    gemini: GeminiUiState,
    style: HubVisualStyle,
    onSubmitQuery: (String) -> Unit,
    onToggleMic: () -> Unit,
    onToggleSpeakResponses: (Boolean) -> Unit,
    onStopSpeaking: () -> Unit,
    onResetChat: () -> Unit,
    onCollapseToInline: () -> Unit,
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
            .background(style.backgroundBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 28.dp, end = 28.dp, top = 18.dp, bottom = 18.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Native Top Header (matches StatusHeader calm tone)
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
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "GEMINI · ${gemini.config.model.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.textSecondary,
                        letterSpacing = 1.2.sp,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (gemini.isSpeaking) {
                        Surface(
                            onClick = onStopSpeaking,
                            shape = style.controlShape,
                            color = style.accentWarm.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, style.accentWarm),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.Stop, null, tint = style.accentWarm, modifier = Modifier.size(15.dp))
                                Text("Stop Speaking", style = MaterialTheme.typography.labelMedium, color = style.accentWarm)
                            }
                        }
                    }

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
                                contentDescription = "Clear conversation",
                                tint = style.textSecondary,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = onCollapseToInline,
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloseFullscreen,
                            contentDescription = "Return to side card beside clock",
                            tint = style.textSecondary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(18.dp),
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
                            contentDescription = "Back to Home",
                            tint = style.textPrimary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = style.cardBorder)
            Spacer(modifier = Modifier.height(16.dp))

            // Centered Reading Column (great for recipes & multi-turn threads)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 860.dp)
                        .fillMaxSize(),
                ) {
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.Key, null, tint = style.accent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Add your free Gemini API key in Settings for recipes, news, and conversational Q&A.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = style.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(gemini.messages, key = { it.id }) { msg ->
                            FullCanvasMessageBlock(
                                message = msg,
                                style = style,
                                onOpenUrl = { url ->
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                },
                            )
                        }

                        if (gemini.isListening) {
                            item(key = "full_listening") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 8.dp),
                                ) {
                                    Icon(Icons.Rounded.Mic, null, tint = Color(0xFF8AB4F8), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = gemini.partialTranscript.ifBlank { "Listening..." },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = style.textPrimary,
                                    )
                                }
                            }
                        }

                        if (gemini.isThinking) {
                            item(key = "full_thinking") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 8.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF8AB4F8),
                                    )
                                    Text("Thinking...", style = MaterialTheme.typography.bodyLarge, color = style.textSecondary)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bottom Follow-Up Input Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = onToggleMic,
                            shape = style.controlShape,
                            color = if (gemini.isListening) Color(0xFF8AB4F8) else style.cardBackground,
                            border = BorderStroke(
                                1.dp,
                                if (gemini.isListening) Color(0xFF8AB4F8) else style.cardBorder,
                            ),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (gemini.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = "Speak follow-up",
                                    tint = if (gemini.isListening) Color.Black else style.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = {
                                Text(
                                    text = "Ask a follow-up (e.g. \"Set a 12m timer\", \"Double for 6 people\")...",
                                    color = style.textMuted,
                                )
                            },
                            singleLine = true,
                            shape = style.controlShape,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (query.isNotBlank()) {
                                        val q = query
                                        query = ""
                                        onSubmitQuery(q)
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
                            onClick = {
                                if (query.isNotBlank()) {
                                    val q = query
                                    query = ""
                                    onSubmitQuery(q)
                                }
                            },
                            shape = style.controlShape,
                            color = if (query.isNotBlank()) style.accent else style.cardBackground,
                            border = BorderStroke(1.dp, if (query.isNotBlank()) style.accent else style.cardBorder),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send",
                                    tint = if (query.isNotBlank()) Color.Black else style.textMuted,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullCanvasMessageBlock(
    message: GeminiMessage,
    style: HubVisualStyle,
    onOpenUrl: (String) -> Unit,
) {
    if (message.isUser) {
        Text(
            text = message.text,
            style = MaterialTheme.typography.titleMedium,
            color = style.textSecondary,
            modifier = Modifier.padding(top = 6.dp),
        )
    } else {
        Surface(
            shape = style.cardShape,
            color = style.cardBackground,
            border = BorderStroke(1.dp, style.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = style.textPrimary,
                )

                if (message.toolBadges.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        message.toolBadges.forEach { badge ->
                            Surface(
                                shape = style.controlShape,
                                color = style.accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, style.cardBorderActive),
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.accent,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                if (message.citations.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        message.citations.take(4).forEach { cite ->
                            Surface(
                                onClick = { onOpenUrl(cite.url) },
                                shape = style.controlShape,
                                color = style.chipBackground,
                                border = BorderStroke(1.dp, style.cardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = style.textMuted, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = cite.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = style.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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
