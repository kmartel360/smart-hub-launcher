package com.smarthub.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Blinds
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WindPower
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarthub.launcher.data.model.SmartDeviceType
import com.smarthub.launcher.data.model.SmartHomeDevice
import com.smarthub.launcher.data.model.SmartHomeProvider
import com.smarthub.launcher.data.model.SmartHomeState
import com.smarthub.launcher.ui.theme.HubVisualStyle

@Composable
fun SmartHomeTilesCard(
    smartHome: SmartHomeState,
    style: HubVisualStyle,
    onToggleDevice: (SmartHomeDevice) -> Unit,
    onSetBrightness: (SmartHomeDevice, Int) -> Unit,
    onAdjustClimate: (SmartHomeDevice, Int) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGoogleHomeApp: () -> Unit,
    onConnectGoogleHome: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = style.cardShape,
        color = style.cardBackground,
        border = BorderStroke(1.dp, style.cardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
        ) {
            // Header Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SMART HOME · ${smartHome.config.provider.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.textMuted,
                        letterSpacing = 1.sp,
                    )
                    smartHome.statusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onRefresh,
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh devices",
                            tint = style.textPrimary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(17.dp),
                        )
                    }
                    Surface(
                        onClick = onOpenSettings,
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.Tune, null, tint = style.accent, modifier = Modifier.size(16.dp))
                            Text("Provider", style = MaterialTheme.typography.labelMedium, color = style.textPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (smartHome.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = style.accent, strokeWidth = 2.5.dp)
                }
            } else if (smartHome.config.provider == SmartHomeProvider.GOOGLE_HOME &&
                (smartHome.needsGoogleHomeConsent || !smartHome.isConnected)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(Icons.Rounded.Home, null, tint = style.accent, modifier = Modifier.size(38.dp))
                        Text(
                            text = "Connect Google Home",
                            style = MaterialTheme.typography.titleLarge,
                            color = style.textPrimary,
                        )
                        Text(
                            text = smartHome.statusMessage
                                ?: "Grant access to your Google Home so lights, switches, thermostats, and locks appear right here in Glass Horizon.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                onClick = onConnectGoogleHome,
                                shape = style.controlShape,
                                color = style.accent,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Home, null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                    Text("Connect Google Home", style = MaterialTheme.typography.labelLarge, color = Color.Black)
                                }
                            }
                            Surface(
                                onClick = onOpenGoogleHomeApp,
                                shape = style.controlShape,
                                color = style.chipBackground,
                                border = BorderStroke(1.dp, style.cardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = style.textSecondary, modifier = Modifier.size(15.dp))
                                    Text("Open App", style = MaterialTheme.typography.labelLarge, color = style.textPrimary)
                                }
                            }
                        }
                    }
                }
            } else if (smartHome.devices.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "No Smart Home Devices Found",
                            style = MaterialTheme.typography.titleMedium,
                            color = style.textPrimary,
                        )
                        Text(
                            text = "Configure Home Assistant URL & Token in Smart Hub Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.textSecondary,
                        )
                        Surface(
                            onClick = onOpenSettings,
                            shape = style.controlShape,
                            color = style.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, style.cardBorderActive),
                        ) {
                            Text(
                                text = "Configure Smart Home",
                                style = MaterialTheme.typography.labelLarge,
                                color = style.accent,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 176.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    items(smartHome.devices, key = { it.entityId }) { device ->
                        SmartDeviceTile(
                            device = device,
                            style = style,
                            onToggle = { onToggleDevice(device) },
                            onSetBrightness = { pct -> onSetBrightness(device, pct) },
                            onAdjustClimate = { delta -> onAdjustClimate(device, delta) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartDeviceTile(
    device: SmartHomeDevice,
    style: HubVisualStyle,
    onToggle: () -> Unit,
    onSetBrightness: (Int) -> Unit,
    onAdjustClimate: (Int) -> Unit,
) {
    val activeAccent = when (device.type) {
        SmartDeviceType.LIGHT -> style.accentWarm
        SmartDeviceType.CLIMATE -> style.accent
        SmartDeviceType.LOCK -> style.accentCharging
        else -> style.accent
    }

    val tileBg = if (device.isOn) activeAccent.copy(alpha = 0.14f) else style.cardElevated
    val tileBorder = if (device.isOn) activeAccent.copy(alpha = 0.55f) else style.cardBorder

    Surface(
        onClick = onToggle,
        shape = style.controlShape,
        color = tileBg,
        border = BorderStroke(1.dp, tileBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(if (device.supportsBrightness || device.type == SmartDeviceType.CLIMATE) 128.dp else 104.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = deviceIcon(device),
                    contentDescription = device.name,
                    tint = if (device.isOn) activeAccent else style.textSecondary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = device.stateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (device.isOn) activeAccent else style.textMuted,
                    maxLines = 1,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = style.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (device.supportsBrightness) {
                    val pct = device.brightnessPercent ?: if (device.isOn) 100 else 0
                    InteractiveLinearBar(
                        fraction = pct / 100f,
                        enabled = true,
                        activeColor = activeAccent,
                        trackColor = style.cardBorder,
                        shape = style.pillShape,
                        onFractionChange = { f -> onSetBrightness((f * 100f).toInt()) },
                    )
                } else if (device.type == SmartDeviceType.CLIMATE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            onClick = { onAdjustClimate(-1) },
                            shape = style.controlShape,
                            color = style.chipBackground,
                            border = BorderStroke(1.dp, style.cardBorder),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 4.dp),
                            ) {
                                Icon(Icons.Rounded.Remove, "Cooler", tint = style.textPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Surface(
                            onClick = { onAdjustClimate(+1) },
                            shape = style.controlShape,
                            color = style.chipBackground,
                            border = BorderStroke(1.dp, style.cardBorder),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 4.dp),
                            ) {
                                Icon(Icons.Rounded.Add, "Warmer", tint = style.textPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun deviceIcon(device: SmartHomeDevice): ImageVector = when (device.type) {
    SmartDeviceType.LIGHT -> Icons.Rounded.Lightbulb
    SmartDeviceType.SWITCH -> Icons.Rounded.PowerSettingsNew
    SmartDeviceType.FAN -> Icons.Rounded.WindPower
    SmartDeviceType.CLIMATE -> Icons.Rounded.Thermostat
    SmartDeviceType.SCENE -> Icons.Rounded.AutoAwesome
    SmartDeviceType.LOCK -> if (device.isOn) Icons.Rounded.Lock else Icons.Rounded.LockOpen
    SmartDeviceType.COVER -> Icons.Rounded.Blinds
    SmartDeviceType.SENSOR -> Icons.Rounded.Sensors
}
