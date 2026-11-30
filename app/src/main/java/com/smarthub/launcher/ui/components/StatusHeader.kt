package com.smarthub.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.NightlightRound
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.model.ChargeSource
import com.smarthub.launcher.data.model.SystemStatus
import com.smarthub.launcher.ui.theme.HubVisualStyle

/**
 * Calm, minimal top status strip matching the Smart Hub mockup:
 * - Left: Accent indicator + Page & Theme label
 * - Right: Battery/Docked chip, Wi-Fi icon, and subtle icon controls for Edit Page / Ambient / Settings
 */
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
        // Left: Clean mockup-style status label
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(style.accent, shape = style.pillShape),
            )
            Text(
                text = "${currentPageTitle.uppercase()} · ${style.effectiveTheme.displayName.uppercase()}",
                style = MaterialTheme.typography.labelMedium,
                color = style.textSecondary,
                letterSpacing = 1.2.sp,
            )
        }

        // Right: Battery/Docked pill + Wi-Fi + minimal icon actions
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val chargeLabel = when {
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
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = chargeLabel,
                        tint = if (status.isCharging) style.accentCharging else style.textSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = chargeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (status.isCharging) style.accentCharging else style.textPrimary,
                    )
                }
            }

            Icon(
                imageVector = if (status.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = if (status.isWifiConnected) "Wi-Fi connected" else "Offline",
                tint = if (status.isWifiConnected) style.textSecondary else style.textMuted,
                modifier = Modifier.size(18.dp),
            )

            HeaderIconAction(
                icon = Icons.Rounded.DashboardCustomize,
                contentDescription = "Edit Page Widgets",
                style = style,
                onClick = onEditPageClick,
            )
            HeaderIconAction(
                icon = Icons.Rounded.NightlightRound,
                contentDescription = "Ambient Mode",
                style = style,
                onClick = onOpenAmbientClick,
            )
            HeaderIconAction(
                icon = Icons.Rounded.Tune,
                contentDescription = "Smart Hub Settings",
                style = style,
                onClick = onOpenHubSettingsClick,
            )
        }
    }
}

@Composable
private fun HeaderIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    style: HubVisualStyle,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = style.controlShape,
        color = style.chipBackground,
        border = BorderStroke(1.dp, style.cardBorder),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = style.textSecondary,
            modifier = Modifier
                .padding(7.dp)
                .size(16.dp),
        )
    }
}
