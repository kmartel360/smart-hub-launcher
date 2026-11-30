package com.smarthub.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SmartHubDarkScheme = darkColorScheme(
    primary = HubAccentCyan,
    onPrimary = HubMidnight,
    secondary = HubAccentAmber,
    onSecondary = HubMidnight,
    tertiary = HubAccentEmerald,
    background = HubMidnight,
    onBackground = HubTextPrimary,
    surface = HubSlateDeep,
    onSurface = HubTextPrimary,
    surfaceVariant = HubSurfaceElevated,
    onSurfaceVariant = HubTextSecondary,
    outline = HubBorderSubtle,
)

@Composable
fun SmartHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SmartHubDarkScheme,
        typography = SmartHubTypography,
        content = content,
    )
}
