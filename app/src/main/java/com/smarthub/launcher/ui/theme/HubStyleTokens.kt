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
import com.smarthub.launcher.data.model.SurfaceStyle
import com.smarthub.launcher.data.model.WeatherCondition

@Immutable
data class HubVisualStyle(
    val effectiveTheme: HubThemePreset,
    val isAutoNightDimmed: Boolean,
    val isFlatSquare: Boolean,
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
    val isGlassHorizon: Boolean get() = effectiveTheme == HubThemePreset.GLASS_HORIZON
}

fun resolveHubVisualStyle(
    settings: HubSettings,
    weatherCondition: WeatherCondition?,
    ambientLux: Float?,
    allowAutoNightDim: Boolean = true,
): HubVisualStyle {
    val autoDim = allowAutoNightDim &&
        settings.autoNightDimEnabled &&
        ambientLux != null &&
        ambientLux < settings.nightDimLuxThreshold

    val effectiveTheme = if (autoDim) HubThemePreset.NIGHT_DIM else settings.theme
    val isFlat = settings.surfaceStyle == SurfaceStyle.FLAT_SQUARE
    val cardRadius = when {
        isFlat -> 0.dp
        effectiveTheme == HubThemePreset.GLASS_HORIZON -> 20.dp
        else -> 24.dp
    }
    val controlRadius = when {
        isFlat -> 0.dp
        effectiveTheme == HubThemePreset.GLASS_HORIZON -> 50.dp
        else -> 16.dp
    }
    val pillRadius = if (isFlat) 0.dp else 50.dp

    return when (effectiveTheme) {
        HubThemePreset.GLASS_HORIZON -> HubVisualStyle(
            effectiveTheme = effectiveTheme,
            isAutoNightDimmed = autoDim,
            isFlatSquare = isFlat,
            // Exact Direction D diagonal atmospheric twilight gradient (#0B162C -> #1B2845 -> #372549 -> #5E344B)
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
            cardBackground = if (isFlat) Color(0xB80C101C) else Color(0x7A0C101C),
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
            cardRadius = cardRadius,
            controlRadius = controlRadius,
            pillRadius = pillRadius,
        )

        HubThemePreset.PURE_BLACK -> HubVisualStyle(
            effectiveTheme = effectiveTheme,
            isAutoNightDimmed = autoDim,
            isFlatSquare = isFlat,
            backgroundBrush = Brush.verticalGradient(listOf(Color.Black, Color.Black)),
            glowPrimary = Color.Transparent,
            glowSecondary = Color.Transparent,
            cardBackground = if (isFlat) Color(0xFF0A0A0A) else Color(0xE8121212),
            cardElevated = Color(0xFF141414),
            cardBorder = Color(0x26FFFFFF),
            cardBorderActive = Color(0x99FFFFFF),
            textPrimary = Color.White,
            textSecondary = Color(0xFFA3A3A3),
            textMuted = Color(0xFF737373),
            accent = Color.White,
            accentWarm = Color(0xFFFBBF24),
            accentCharging = Color(0xFF34D399),
            chipBackground = Color(0x16FFFFFF),
            cardRadius = cardRadius,
            controlRadius = controlRadius,
            pillRadius = pillRadius,
        )

        HubThemePreset.OBSIDIAN_FROST -> HubVisualStyle(
            effectiveTheme = effectiveTheme,
            isAutoNightDimmed = autoDim,
            isFlatSquare = isFlat,
            backgroundBrush = Brush.linearGradient(
                listOf(Color(0xFF070B14), Color(0xFF0E1729), Color(0xFF070B14)),
            ),
            glowPrimary = Color(0x2838BDF8),
            glowSecondary = Color(0x1EA78BFA),
            cardBackground = if (isFlat) Color(0xF0111A2C) else Color(0xB8152036),
            cardElevated = Color(0xE61B2944),
            cardBorder = Color(0x20FFFFFF),
            cardBorderActive = Color(0x7038BDF8),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFF94A3B8),
            textMuted = Color(0xFF64748B),
            accent = Color(0xFF38BDF8),
            accentWarm = Color(0xFFFBBF24),
            accentCharging = Color(0xFF34D399),
            chipBackground = Color(0x18FFFFFF),
            cardRadius = cardRadius,
            controlRadius = controlRadius,
            pillRadius = pillRadius,
        )

        HubThemePreset.WARM_DUSK -> HubVisualStyle(
            effectiveTheme = effectiveTheme,
            isAutoNightDimmed = autoDim,
            isFlatSquare = isFlat,
            backgroundBrush = Brush.linearGradient(
                listOf(Color(0xFF160D0B), Color(0xFF2B1711), Color(0xFF120B14)),
            ),
            glowPrimary = Color(0x36FB923C),
            glowSecondary = Color(0x20F43F5E),
            cardBackground = if (isFlat) Color(0xF0241511) else Color(0xAA301C16),
            cardElevated = Color(0xE63D241C),
            cardBorder = Color(0x26FED7AA),
            cardBorderActive = Color(0x88FBBF24),
            textPrimary = Color(0xFFFFF7ED),
            textSecondary = Color(0xFFD6B8A5),
            textMuted = Color(0xFF9C7E6C),
            accent = Color(0xFFFBBF24),
            accentWarm = Color(0xFFFB923C),
            accentCharging = Color(0xFF34D399),
            chipBackground = Color(0x20FBBF24),
            cardRadius = cardRadius,
            controlRadius = controlRadius,
            pillRadius = pillRadius,
        )

        HubThemePreset.SKY_REACTIVE -> {
            val (bgColors, glowA, glowB) = when (weatherCondition) {
                WeatherCondition.SUNNY -> Triple(
                    listOf(Color(0xFF0F2747), Color(0xFF1D4E89), Color(0xFF92400E)),
                    Color(0x3DFBBF24),
                    Color(0x2838BDF8),
                )
                WeatherCondition.RAIN, WeatherCondition.THUNDERSTORM -> Triple(
                    listOf(Color(0xFF080D18), Color(0xFF172554), Color(0xFF1E293B)),
                    Color(0x3038BDF8),
                    Color(0x2A6366F1),
                )
                WeatherCondition.SNOW -> Triple(
                    listOf(Color(0xFF0F172A), Color(0xFF1E3A5F), Color(0xFF475569)),
                    Color(0x30E0F2FE),
                    Color(0x2493C5FD),
                )
                WeatherCondition.CLEAR_NIGHT -> Triple(
                    listOf(Color(0xFF040711), Color(0xFF0F172A), Color(0xFF1E1B4B)),
                    Color(0x28818CF8),
                    Color(0x2038BDF8),
                )
                else -> Triple(
                    listOf(Color(0xFF0F172A), Color(0xFF1E3A5F), Color(0xFF334155)),
                    Color(0x24FBBF24),
                    Color(0x2494A3B8),
                )
            }
            HubVisualStyle(
                effectiveTheme = effectiveTheme,
                isAutoNightDimmed = autoDim,
                isFlatSquare = isFlat,
                backgroundBrush = Brush.linearGradient(bgColors),
                glowPrimary = glowA,
                glowSecondary = glowB,
                cardBackground = if (isFlat) Color(0xCC0D1729) else Color(0x780F172A),
                cardElevated = Color(0xCC16233C),
                cardBorder = Color(0x2EFFFFFF),
                cardBorderActive = Color(0x887DD3FC),
                textPrimary = Color(0xFFF8FAFC),
                textSecondary = Color(0xFFCBD5E1),
                textMuted = Color(0xFF94A3B8),
                accent = Color(0xFF7DD3FC),
                accentWarm = Color(0xFFFDE68A),
                accentCharging = Color(0xFF34D399),
                chipBackground = Color(0x24FFFFFF),
                cardRadius = cardRadius,
                controlRadius = controlRadius,
                pillRadius = pillRadius,
            )
        }

        HubThemePreset.NIGHT_DIM -> HubVisualStyle(
            effectiveTheme = effectiveTheme,
            isAutoNightDimmed = autoDim,
            isFlatSquare = isFlat,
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
            cardRadius = cardRadius,
            controlRadius = controlRadius,
            pillRadius = pillRadius,
        )
    }
}
