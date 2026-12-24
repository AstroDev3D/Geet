package com.example.ui.components

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.dp

/**
 * Compatibility adapters routing all GEET glass surface calls through the single
 * BeatWave [Modifier.liquidGlass] + [com.example.ui.components.backdrop.drawBackdrop] system,
 * dynamically honoring every user setting configured in Liquid Glass Studio.
 */
@Composable
fun Modifier.miniPlayerGlass(
    dynamicTintColor: Color?,
    isDark: Boolean = true,
    isReducedTransparency: Boolean = false,
    frozen: () -> Boolean = { false },
): Modifier {
    val baseConfig = LocalGlassEffectConfig.current
    val miniGlassEnabled = baseConfig.isEnabledFor(GlassComponent.MINI_PLAYER)
    val resolvedTint = if (baseConfig.surfaceTintColor.isSpecified) {
        baseConfig.surfaceTintColor
    } else {
        normalizeGlassAccentTint(dynamicTintColor, isDark)
    }
    val effectiveStyle = when {
        !miniGlassEnabled || isReducedTransparency -> GlassStyle.TRANSPARENT
        else -> baseConfig.style
    }
    val effectiveConfig = baseConfig.copy(
        style = effectiveStyle,
        surfaceTintColor = resolvedTint,
        surfaceOpacity = if (!miniGlassEnabled) {
            0.92f
        } else {
            baseConfig.surfaceOpacity.coerceIn(0.15f, 0.92f)
        },
    )
    return this.liquidGlass(
        config = effectiveConfig,
        shape = RoundedCornerShape(26.dp),
        applyEdgeEffects = true,
        highlightAlpha = baseConfig.highlightOpacity.coerceIn(0.05f, 0.95f),
        frozen = frozen,
    )
}

@Composable
fun Modifier.playerGlassPill(
    isSelected: Boolean = false,
    accentColor: Color? = null,
    shape: CornerBasedShape = RoundedCornerShape(percent = 50),
    isDark: Boolean = true,
    isReducedTransparency: Boolean = false,
): Modifier = this.glassDepthSurface(
    shape = shape,
    selected = isSelected,
    accentColor = accentColor,
)

@Composable
fun Modifier.playerGlassPanel(
    shape: CornerBasedShape = RoundedCornerShape(24.dp),
    accentColor: Color? = null,
    isDark: Boolean = true,
    isReducedTransparency: Boolean = false,
): Modifier {
    val baseConfig = LocalGlassEffectConfig.current
    val playerGlassEnabled = baseConfig.isEnabledFor(GlassComponent.PLAYER)
    val effectiveStyle = when {
        !playerGlassEnabled || isReducedTransparency -> GlassStyle.TRANSPARENT
        else -> baseConfig.style
    }
    val effectiveConfig = baseConfig.copy(
        style = effectiveStyle,
        surfaceTintColor = if (baseConfig.surfaceTintColor.isSpecified) {
            baseConfig.surfaceTintColor
        } else {
            normalizeGlassAccentTint(accentColor, isDark)
        },
        surfaceOpacity = if (!playerGlassEnabled) {
            0.92f
        } else {
            (baseConfig.surfaceOpacity + 0.18f).coerceIn(0.35f, 0.92f)
        },
        blurRadius = (baseConfig.blurRadius * 1.4f).coerceIn(0f, 12f),
    )
    return this.liquidGlass(
        config = effectiveConfig,
        shape = shape,
        applyEdgeEffects = true,
        highlightAlpha = baseConfig.highlightOpacity.coerceIn(0.05f, 0.85f),
    )
}
