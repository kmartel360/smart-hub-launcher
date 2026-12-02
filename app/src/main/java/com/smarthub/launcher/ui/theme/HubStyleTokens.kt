package com.smarthub.launcher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smarthub.launcher.data.model.HubSettings
import com.smarthub.launcher.data.model.HubThemePreset
import com.smarthub.launcher.data.model.WeatherCondition

@Immutable
data class HubVisualStyle(
    val effectiveTheme: HubThemePreset,
    val isAutoNightDimmed: Boolean,
    val backgroundBrush: Brush,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val cardBackground: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val cardBorderActive: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentWarm: Color,
    val accentCharging: Color,
    val chipBackground: Color,
    val cardRadius: Dp,
    val controlRadius: Dp,
    val pillRadius: Dp,
) {
    val cardShape: Shape get() = RoundedCornerShape(cardRadius)
    val controlShape: Shape get() = RoundedCornerShape(controlRadius)
    val pillShape: Shape get() = RoundedCornerShape(pillRadius)
}

/**
 * Resolves the unified **Glass Horizon** visual design tokens (with optional automatic
 * low-glare Night Auto-Dim for dark-room Ambient display).
 */
fun resolveHubVisualStyle(
    settings: HubSettings,
    @Suppress("UNUSED_PARAMETER") weatherCondition: WeatherCondition?,
    ambientLux: Float?,
    allowAutoNightDim: Boolean = true,
): HubVisualStyle {
    val autoDim = allowAutoNightDim &&
        settings.autoNightDimEnabled &&
        ambientLux != null &&
        ambientLux < settings.nightDimLuxThreshold

    return if (autoDim) {
        HubVisualStyle(
            effectiveTheme = HubThemePreset.NIGHT_DIM,
            isAutoNightDimmed = true,
            backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF040101), Color(0xFF0A0202))),
            glowPrimary = Color.Transparent,
            glowSecondary = Color.Transparent,
            cardBackground = Color(0xB8180606),
            cardElevated = Color(0xE0220909),
            cardBorder = Color(0x36D9534F),
            cardBorderActive = Color(0x70D9534F),
            textPrimary = Color(0xFFD9534F),
            textSecondary = Color(0xFFA63E3B),
            textMuted = Color(0xFF7A2D2A),
            accent = Color(0xFFD9534F),
            accentWarm = Color(0xFFD9534F),
            accentCharging = Color(0xFFD9534F),
            chipBackground = Color(0x22D9534F),
            cardRadius = 20.dp,
            controlRadius = 50.dp,
            pillRadius = 50.dp,
        )
    } else {
        HubVisualStyle(
            effectiveTheme = HubThemePreset.GLASS_HORIZON,
            isAutoNightDimmed = false,
            backgroundBrush = Brush.linearGradient(
                listOf(
                    Color(0xFF0B162C),
                    Color(0xFF1B2845),
                    Color(0xFF372549),
                    Color(0xFF5E344B),
                ),
            ),
            glowPrimary = Color(0x3093C5FD),
            glowSecondary = Color(0x2CF472B6),
            cardBackground = Color(0x7A0C101C),
            cardElevated = Color(0x9E161C2C),
            cardBorder = Color(0x28FFFFFF),
            cardBorderActive = Color(0x66FFFFFF),
            textPrimary = Color.White,
            textSecondary = Color(0xC7FFFFFF),
            textMuted = Color(0x80FFFFFF),
            accent = Color(0xFF93C5FD),
            accentWarm = Color(0xFFFCD34D),
            accentCharging = Color(0xFF4ADE80),
            chipBackground = Color(0x52161C2C),
            cardRadius = 20.dp,
            controlRadius = 50.dp,
            pillRadius = 50.dp,
        )
    }
}
