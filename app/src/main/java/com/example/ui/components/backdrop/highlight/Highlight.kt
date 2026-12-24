package com.example.ui.components.backdrop.highlight

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Specular rim highlight drawn along the inside perimeter of a liquid glass surface.
 * [blurRadius] expands the subtle outer sheen halo; [HighlightStyle.Default.angle]
 * supports dynamic shifting during interactive pointer presses or drags.
 */
@Immutable
data class Highlight(
    val width: Dp = 0.8.dp,
    val blurRadius: Dp = 0.dp,
    val alpha: Float = 1f,
    val style: HighlightStyle = HighlightStyle.Default(),
) {
    companion object {
        val Default = Highlight(
            width = 0.8.dp,
            blurRadius = 1.2.dp,
            style = HighlightStyle.Default(),
        )
    }
}

@Immutable
sealed interface HighlightStyle {
    fun DrawScope.drawHighlight(
        outline: Outline,
        strokeWidthPx: Float,
        alphaMultiplier: Float,
    )

    /**
     * Directional liquid-glass specular rim: catches light at [angle] degrees (default 45°
     * top-left) with a softer counter-reflection at the opposite corner and near-clear
     * mid-edges so the pill reads like curved optical glass rather than a flat outline.
     */
    @Immutable
    data class Default(
        val color: Color = Color.White.copy(alpha = 0.55f),
        val angle: Float = 45f,
    ) : HighlightStyle {
        override fun DrawScope.drawHighlight(
            outline: Outline,
            strokeWidthPx: Float,
            alphaMultiplier: Float,
        ) {
            val baseAlpha = (color.alpha * alphaMultiplier).coerceIn(0f, 1f)
            if (baseAlpha <= 0.004f || strokeWidthPx <= 0f) return

            val rad = angle * (PI.toFloat() / 180f)
            val dx = cos(rad)
            val dy = sin(rad)
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val reachX = size.width * 0.55f
            val reachY = size.height * 0.55f

            val start = Offset(cx - dx * reachX, cy - dy * reachY)
            val end = Offset(cx + dx * reachX, cy + dy * reachY)

            val rimBrush = Brush.linearGradient(
                0.00f to color.copy(alpha = baseAlpha),
                0.28f to color.copy(alpha = baseAlpha * 0.36f),
                0.52f to color.copy(alpha = baseAlpha * 0.08f),
                0.78f to color.copy(alpha = baseAlpha * 0.24f),
                1.00f to color.copy(alpha = baseAlpha * 0.52f),
                start = start,
                end = end,
            )

            // Primary specular rim stroke
            drawOutline(
                outline = outline,
                brush = rimBrush,
                style = Stroke(width = strokeWidthPx * 2f),
                blendMode = BlendMode.SrcOver,
            )

            // Subtle upper-edge catchlight wash for physical glass thickness
            val topWashBrush = Brush.verticalGradient(
                0.0f to color.copy(alpha = baseAlpha * 0.14f),
                0.22f to Color.Transparent,
                1.0f to Color.Transparent,
            )
            drawOutline(
                outline = outline,
                brush = topWashBrush,
                blendMode = BlendMode.SrcOver,
            )
        }
    }
}

internal fun Outline.toClipPath(): Path = Path().apply {
    when (this@toClipPath) {
        is Outline.Rectangle -> addRect(rect)
        is Outline.Rounded -> addRoundRect(roundRect)
        is Outline.Generic -> addPath(path)
    }
}
