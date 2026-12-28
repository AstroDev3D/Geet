package com.example.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.data.settings.LocalGeetSettings

/**
 * Compatibility adapters routing all GEET glass surface calls through the single
 * BeatWave [Modifier.liquidGlass] + [com.example.ui.components.backdrop.drawBackdrop] system,
 * tuned with Mornye's exact smoked-glass opacity, richer blur, and clarity scaling.
 */
@Composable
fun Modifier.miniPlayerGlass(
    dynamicTintColor: Color?,
    isDark: Boolean = true,
    isReducedTransparency: Boolean = false,
    frozen: () -> Boolean = { false },
): Modifier {
    val baseConfig = LocalGlassEffectConfig.current
    val geetSettings = LocalGeetSettings.current
    val miniGlassEnabled = baseConfig.isEnabledFor(GlassComponent.MINI_PLAYER)
    val clarity = geetSettings.mornyeGlassClarity.coerceIn(0f, 1f)
    val fullGlass = geetSettings.mornyeFullLiquidGlass

    // Mornye smoked dark glass: blend neutral/artwork tint into a black 0.35 base veil
    val rawTint = if (baseConfig.surfaceTintColor.isSpecified) {
        baseConfig.surfaceTintColor
    } else if (geetSettings.mornyeStyleEnabled) {
        val neutral = if (isDark) Color(0xFF1C1C22) else Color(0xFFF6F6FA)
        if (dynamicTintColor != null && dynamicTintColor.isSpecified && dynamicTintColor.alpha > 0.05f) {
            lerp(neutral, dynamicTintColor.copy(alpha = 1f), if (isDark) 0.18f else 0.10f)
        } else {
            neutral
        }
    } else {
        normalizeGlassAccentTint(dynamicTintColor, isDark)
    }

    val resolvedTint = if (isDark && geetSettings.mornyeStyleEnabled) {
        rawTint.copy(alpha = 0.68f).compositeOver(Color.Black.copy(alpha = 0.38f)).copy(alpha = 1f)
    } else {
        rawTint
    }

    val effectiveStyle = when {
        !miniGlassEnabled || isReducedTransparency -> GlassStyle.TRANSPARENT
        geetSettings.mornyeStyleEnabled && !fullGlass -> GlassStyle.BLUR
        else -> baseConfig.style
    }

    val mornyeOpacity = if (isDark) {
        (0.76f - clarity * 0.38f).coerceIn(0.38f, 0.80f)
    } else {
        (0.84f - clarity * 0.32f).coerceIn(0.48f, 0.88f)
    }
    val mornyeBlurDp = (14f - clarity * 7f).coerceIn(5f, 14f)

    val effectiveConfig = baseConfig.copy(
        style = effectiveStyle,
        surfaceTintColor = resolvedTint,
        blurRadius = if (geetSettings.mornyeStyleEnabled) mornyeBlurDp else baseConfig.blurRadius,
        vibrancy = if (geetSettings.mornyeStyleEnabled) 1.35f else baseConfig.vibrancy,
        surfaceOpacity = if (!miniGlassEnabled) {
            0.92f
        } else if (geetSettings.mornyeStyleEnabled) {
            mornyeOpacity
        } else {
            baseConfig.surfaceOpacity.coerceIn(0.15f, 0.92f)
        },
        lensHeight = if (geetSettings.mornyeStyleEnabled) 0.30f else baseConfig.lensHeight,
        lensAmount = if (geetSettings.mornyeStyleEnabled) 0.42f else baseConfig.lensAmount,
    )
    return this.liquidGlass(
        config = effectiveConfig,
        shape = CircleShape,
        applyEdgeEffects = true,
        blurRadiusDp = effectiveConfig.blurRadius,
        highlightAlpha = if (geetSettings.mornyeStyleEnabled) (if (isDark) 0.36f else 0.72f) else baseConfig.highlightOpacity.coerceIn(0.05f, 0.95f),
        backdropScale = 0.5f,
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
