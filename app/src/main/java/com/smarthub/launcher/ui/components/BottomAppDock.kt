package com.smarthub.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smarthub.launcher.data.LauncherLogic
import com.smarthub.launcher.data.model.InstalledApp
import com.smarthub.launcher.ui.theme.HubAccentCyan
import com.smarthub.launcher.ui.theme.HubBorderActive
import com.smarthub.launcher.ui.theme.HubBorderSubtle
import com.smarthub.launcher.ui.theme.HubSurfaceElevated
import com.smarthub.launcher.ui.theme.HubSurfaceGlass
import com.smarthub.launcher.ui.theme.HubTextPrimary
import com.smarthub.launcher.ui.theme.HubTextSecondary

import com.smarthub.launcher.ui.theme.HubVisualStyle

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BottomAppDock(
    dockApps: List<InstalledApp>,
    style: HubVisualStyle,
    isEditing: Boolean,
    onOpenDrawer: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onUnpinApp: (InstalledApp) -> Unit,
    onMoveApp: (InstalledApp, Int) -> Unit,
    onFinishEditing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, if (isEditing) style.cardBorderActive else style.cardBorder),
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // App Drawer Launcher Button
            Surface(
                onClick = onOpenDrawer,
                shape = style.controlShape,
                color = style.accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, style.cardBorderActive),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(56.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = "Open App Drawer",
                        tint = style.accent,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            // Divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(36.dp)
                    .background(HubBorderSubtle),
            )

            // Pinned Apps
            if (dockApps.isEmpty()) {
                Text(
                    text = "Long-press apps in drawer to pin here",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HubTextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            } else {
                dockApps.forEachIndexed { index, app ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .combinedClickable(
                                onClick = {
                                    if (isEditing) onLongPressApp(app) else onLaunchApp(app)
                                },
                                onLongClick = { onLongPressApp(app) },
                            )
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            AppIconImage(
                                drawable = app.icon,
                                label = app.label,
                                cacheKey = app.componentKey,
                                size = 54.dp,
                            )

                            if (isEditing) {
                                Surface(
                                    onClick = { onUnpinApp(app) },
                                    shape = CircleShape,
                                    color = Color(0xFFEF4444),
                                    modifier = Modifier.size(22.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove ${app.label}",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = isEditing) {
                            Row(
                                modifier = Modifier.padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    onClick = { onMoveApp(app, -1) },
                                    enabled = index > 0,
                                    shape = CircleShape,
                                    color = HubSurfaceElevated,
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronLeft,
                                            contentDescription = "Move left",
                                            tint = if (index > 0) HubTextPrimary else HubTextSecondary.copy(alpha = 0.3f),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onMoveApp(app, +1) },
                                    enabled = index < dockApps.lastIndex,
                                    shape = CircleShape,
                                    color = HubSurfaceElevated,
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = "Move right",
                                            tint = if (index < dockApps.lastIndex) HubTextPrimary else HubTextSecondary.copy(alpha = 0.3f),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (!isEditing) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = HubTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(64.dp),
                            )
                        }
                    }
                }
            }

            if (isEditing && dockApps.size < LauncherLogic.MAX_QUICK_APPS) {
                Surface(
                    onClick = onOpenDrawer,
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, HubBorderSubtle),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add app to dock",
                            tint = HubTextPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            if (isEditing) {
                Surface(
                    onClick = onFinishEditing,
                    shape = RoundedCornerShape(50),
                    color = HubAccentCyan,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Done editing dock",
                            tint = Color(0xFF070B14),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF070B14),
                        )
                    }
                }
            }
        }
    }
}
