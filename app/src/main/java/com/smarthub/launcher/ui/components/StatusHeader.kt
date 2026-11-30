package com.smarthub.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.smarthub.launcher.data.model.ChargeSource
import com.smarthub.launcher.data.model.SystemStatus
import com.smarthub.launcher.ui.theme.HubVisualStyle

@Composable
fun StatusHeader(
    status: SystemStatus,
    style: HubVisualStyle,
    currentPageTitle: String,
    isDefaultHome: Boolean,
    onSetDefaultHomeClick: () -> Unit,
    onEditPageClick: () -> Unit,
    onOpenAmbientClick: () -> Unit,
    onOpenHubSettingsClick: () -> Unit,
    onSystemSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = currentPageTitle,
                style = MaterialTheme.typography.titleMedium,
                color = style.accent,
            )
            Text(
                text = "•",
                style = MaterialTheme.typography.titleMedium,
                color = style.textMuted,
            )
            Text(
                text = status.greeting,
                style = MaterialTheme.typography.titleMedium,
                color = style.textPrimary,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!isDefaultHome) {
                Surface(
                    onClick = onSetDefaultHomeClick,
                    shape = style.pillShape,
                    color = style.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, style.cardBorderActive),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = "Set as default launcher",
                            tint = style.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Set Default Home",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.accent,
                        )
                    }
                }
            }

            // Customize Current Page & Widgets Button
            Surface(
                onClick = onEditPageClick,
                shape = style.pillShape,
                color = style.cardBackground,
                border = BorderStroke(1.dp, style.cardBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DashboardCustomize,
                        contentDescription = "Edit Page Widgets",
                        tint = style.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Edit Page",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.textPrimary,
                    )
                }
            }

            // Instant Ambient Mode Button
            Surface(
                onClick = onOpenAmbientClick,
                shape = style.pillShape,
                color = style.cardBackground,
                border = BorderStroke(1.dp, style.cardBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightlightRound,
                        contentDescription = "Enter Ambient Mode",
                        tint = style.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ambient",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.textPrimary,
                    )
                }
            }

            // Wi-Fi Pill
            StatusPill(
                icon = if (status.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                iconTint = if (status.isWifiConnected) style.textPrimary else style.textSecondary,
                label = if (status.isWifiConnected) "Wi-Fi" else "Offline",
                style = style,
            )

            // Battery / Charging Pill
            val chargeLabel = when {
                status.isCharging && status.chargeSource == ChargeSource.DOCK -> "${status.batteryPercent}% Docked"
                status.isCharging -> "${status.batteryPercent}% Charging"
                else -> "${status.batteryPercent}%"
            }
            StatusPill(
                icon = if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                iconTint = if (status.isCharging) style.accentCharging else style.textPrimary,
                label = chargeLabel,
                style = style,
                borderColor = if (status.isCharging) style.accentCharging.copy(alpha = 0.45f) else style.cardBorder,
            )

            // Smart Hub Settings Button
            Surface(
                onClick = onOpenHubSettingsClick,
                shape = style.controlShape,
                color = style.cardBackground,
                border = BorderStroke(1.dp, style.cardBorder),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Smart Hub Settings",
                    tint = style.textPrimary,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(18.dp),
                )
            }

            // Android System Settings Button
            Surface(
                onClick = onSystemSettingsClick,
                shape = style.controlShape,
                color = style.cardBackground,
                border = BorderStroke(1.dp, style.cardBorder),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Android Settings",
                    tint = style.textSecondary,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun StatusPill(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    style: HubVisualStyle,
    borderColor: Color = style.cardBorder,
) {
    Surface(
        shape = style.pillShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = style.textPrimary,
            )
        }
    }
}
