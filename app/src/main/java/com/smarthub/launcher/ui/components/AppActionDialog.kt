package com.smarthub.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.smarthub.launcher.data.model.InstalledApp
import com.smarthub.launcher.ui.theme.HubAccentCyan
import com.smarthub.launcher.ui.theme.HubBorderSubtle
import com.smarthub.launcher.ui.theme.HubSurfaceElevated
import com.smarthub.launcher.ui.theme.HubTextMuted
import com.smarthub.launcher.ui.theme.HubTextPrimary
import com.smarthub.launcher.ui.theme.HubTextSecondary

@Composable
fun AppActionDialog(
    app: InstalledApp,
    isPinned: Boolean,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = HubSurfaceElevated,
            border = BorderStroke(1.dp, HubBorderSubtle),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconImage(
                        drawable = app.icon,
                        label = app.label,
                        cacheKey = app.componentKey,
                        size = 48.dp,
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleLarge,
                            color = HubTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = HubTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DialogActionRow(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        label = "Open App",
                        onClick = onLaunch,
                    )
                    DialogActionRow(
                        icon = Icons.Rounded.PushPin,
                        label = if (isPinned) "Remove from Quick Apps" else "Add to Quick Apps",
                        highlighted = true,
                        onClick = onTogglePin,
                    )
                    if (isPinned) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DialogActionRow(
                                icon = Icons.Rounded.ChevronLeft,
                                label = "Move Up",
                                onClick = onMoveLeft,
                                modifier = Modifier.weight(1f),
                            )
                            DialogActionRow(
                                icon = Icons.Rounded.ChevronRight,
                                label = "Move Down",
                                onClick = onMoveRight,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    DialogActionRow(
                        icon = Icons.Rounded.Info,
                        label = "App Info",
                        onClick = onOpenAppInfo,
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) HubAccentCyan.copy(alpha = 0.14f) else HubTextPrimary.copy(alpha = 0.06f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) HubAccentCyan else HubTextSecondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) HubAccentCyan else HubTextPrimary,
            )
        }
    }
}
