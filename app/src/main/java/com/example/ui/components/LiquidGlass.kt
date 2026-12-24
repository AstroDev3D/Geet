package com.example.ui.components

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Unified Liquid Glass background helper delegating directly to BeatWave's
 * [Modifier.liquidGlass] so no competing glass implementation exists in GEET.
 */
@Composable
fun Modifier.liquidGlassBackground(
    isDark: Boolean,
    shape: Shape,
    accentColor: Color? = null,
    wobbleAmount: Float = 0f,
    isReducedTransparency: Boolean = false,
    frozen: () -> Boolean = { false },
): Modifier {
    val baseConfig = LocalGlassEffectConfig.current
    val cornerShape = shape as? CornerBasedShape ?: RoundedCornerShape(percent = 50)
    val effectiveTint = if (accentColor != null) {
        normalizeGlassAccentTint(accentColor, isDark)
    } else if (isDark) {
        Color(0xFF1A1A20)
    } else {
        Color(0xFFF6F6FA)
    }
    return this.liquidGlass(
        config = baseConfig.copy(
            style = if (isReducedTransparency) GlassStyle.TRANSPARENT else baseConfig.style,
            surfaceTintColor = effectiveTint,
            surfaceOpacity = if (isDark) 0.52f else 0.58f,
            blurRadius = 3f,
        ),
        shape = cornerShape,
        applyEdgeEffects = true,
        highlightAlpha = if (isDark) 0.46f else 0.65f,
        frozen = frozen,
    )
}
