package com.smarthub.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.smarthub.launcher.data.LauncherLogic
import com.smarthub.launcher.data.model.InstalledApp
import com.smarthub.launcher.ui.theme.HubVisualStyle

/**
 * Persistent bottom-left Quick Access Apps button + 5-app flyout menu + "More Apps" drawer trigger.
 * Rendered across every screen (Home, Ambient Mode, Settings, DreamService) so the tablet
 * always retains immediate app-switching functionality.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickAppsCornerOverlay(
    quickApps: List<InstalledApp>,
    totalAppCount: Int,
    isMenuOpen: Boolean,
    style: HubVisualStyle,
    subtleTrigger: Boolean,
    onToggleMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: ((InstalledApp) -> Unit)?,
    onOpenMoreApps: () -> Unit,
    onOpenPicker: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Tap-outside scrim when flyout menu is open
        if (isMenuOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissMenu,
                    ),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 24.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Animated 5-App Quick Access Flyout + More Apps button
            AnimatedVisibility(
                visible = isMenuOpen,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
            ) {
                Surface(
                    shape = style.cardShape,
                    color = style.cardElevated,
                    border = BorderStroke(1.dp, style.cardBorderActive),
                    modifier = Modifier.width(296.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // Flyout Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "QUICK APPS (${quickApps.size}/${LauncherLogic.MAX_QUICK_APPS})",
                                style = MaterialTheme.typography.labelMedium,
                                color = style.textMuted,
                                letterSpacing = 1.sp,
                            )
                            if (onOpenPicker != null) {
                                Surface(
                                    onClick = {
                                        onDismissMenu()
                                        onOpenPicker()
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
                                        Icon(Icons.Rounded.Edit, null, tint = style.accent, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "Edit 5",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = style.accent,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 5 Selected Quick Access Apps
                        if (quickApps.isEmpty()) {
                            Text(
                                text = "No quick apps selected yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textSecondary,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                quickApps.take(LauncherLogic.MAX_QUICK_APPS).forEach { app ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = { onLaunchApp(app) },
                                                onLongClick = { onLongPressApp?.invoke(app) },
                                            )
                                            .padding(horizontal = 8.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        AppIconImage(
                                            drawable = app.icon,
                                            label = app.label,
                                            cacheKey = app.componentKey,
                                            size = 36.dp,
                                        )
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = style.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = style.cardBorder)
                        Spacer(modifier = Modifier.height(10.dp))

                        // "More Apps" -> Full Scrollable App Drawer
                        Surface(
                            onClick = {
                                onDismissMenu()
                                onOpenMoreApps()
                            },
                            shape = style.controlShape,
                            color = style.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, style.cardBorderActive),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Apps,
                                        contentDescription = null,
                                        tint = style.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (totalAppCount > 0) "More Apps ($totalAppCount)" else "More Apps",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = style.accent,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = style.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Bottom-Left Quick Access Trigger Button (exact 46dp baseline match with Gemini bar)
            Surface(
                onClick = onToggleMenu,
                shape = style.controlShape,
                color = if (isMenuOpen) {
                    style.accent
                } else if (subtleTrigger) {
                    style.cardBackground.copy(alpha = 0.72f)
                } else {
                    style.cardElevated
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isMenuOpen) style.accent else style.cardBorder,
                ),
                modifier = Modifier
                    .height(46.dp)
                    .width(114.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = if (isMenuOpen) Icons.Rounded.Close else Icons.Rounded.Apps,
                        contentDescription = if (isMenuOpen) "Close Quick Apps" else "Quick Access Apps",
                        tint = if (isMenuOpen) Color.Black else style.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isMenuOpen) "Close" else "Apps",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isMenuOpen) Color.Black else style.textPrimary,
                    )
                }
            }
        }
    }
}

/**
 * Interactive 5-App Quick Access picker dialog so users can choose exactly which 5 apps
 * appear in the bottom-left Quick Access menu.
 */
@Composable
fun QuickAppsPickerDialog(
    allApps: List<InstalledApp>,
    selectedKeys: List<String>,
    style: HubVisualStyle,
    onSaveSelection: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var draftKeys by remember(selectedKeys) { mutableStateOf(selectedKeys.take(LauncherLogic.MAX_QUICK_APPS)) }
    var filterQuery by remember { mutableStateOf("") }
    val filtered = remember(allApps, filterQuery) { LauncherLogic.filterApps(allApps, filterQuery) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = style.cardShape,
            color = style.cardElevated,
            border = BorderStroke(1.dp, style.cardBorderActive),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Select ${LauncherLogic.MAX_QUICK_APPS} Quick Apps",
                            style = MaterialTheme.typography.titleLarge,
                            color = style.textPrimary,
                        )
                        Text(
                            text = "${draftKeys.size} of ${LauncherLogic.MAX_QUICK_APPS} selected",
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.accent,
                        )
                    }
                    Surface(
                        onClick = {
                            onSaveSelection(draftKeys)
                            onDismiss()
                        },
                        shape = style.controlShape,
                        color = style.accent,
                    ) {
                        Text(
                            text = "Save",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Search installed apps...", color = style.textMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = style.accent) },
                    singleLine = true,
                    shape = style.controlShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = style.cardBackground,
                        unfocusedContainerColor = style.cardBackground,
                        focusedBorderColor = style.cardBorderActive,
                        unfocusedBorderColor = style.cardBorder,
                        focusedTextColor = style.textPrimary,
                        unfocusedTextColor = style.textPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    items(filtered, key = { it.componentKey }) { app ->
                        val isSelected = app.componentKey in draftKeys
                        val canSelectMore = draftKeys.size < LauncherLogic.MAX_QUICK_APPS

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    draftKeys = if (isSelected) {
                                        draftKeys.filterNot { it == app.componentKey }
                                    } else if (canSelectMore) {
                                        draftKeys + app.componentKey
                                    } else {
                                        draftKeys
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(
                                        if (isSelected) style.accent else Color.Transparent,
                                        shape = style.controlShape,
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) style.accent else style.cardBorder,
                                        style.controlShape,
                                    ),
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                }
                            }

                            AppIconImage(
                                drawable = app.icon,
                                label = app.label,
                                cacheKey = app.componentKey,
                                size = 34.dp,
                            )

                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected || canSelectMore) style.textPrimary else style.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}
