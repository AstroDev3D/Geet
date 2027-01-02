package com.example.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * Nested-glass scope matching Mornye v5.6.7 `_GlassBackdropScope`.
 * When `true`, nested glass surfaces skip redundant backdrop reads.
 */
val LocalInsideGlass = staticCompositionLocalOf { false }

/**
 * Exact Mornye v5.6.7 glass optics constants (`lib/widgets/mornye_chrome.dart`
 * & `lib/widgets/mornye_liquid_backdrop.dart`).
 */
object CupertinoGlassConstants {
    val QuantizedSigmas = floatArrayOf(2f, 3f, 6f, 16f)
    const val TintedLensBlur = 6f
    const val ClearLensBlur = 3f
    const val ClearVeil = 0.6f
    const val DarkBodyShade = 0.55f
    const val DefaultClarity = 0.75f
    const val FrostedBlurThreshold = 0.5f
    const val LiquidBlurThreshold = 0.2f

    fun quantizeSigma(sigma: Float): Float {
        var best = QuantizedSigmas[0]
        var bestDiff = kotlin.math.abs(sigma - best)
        for (i in 1 until QuantizedSigmas.size) {
            val candidate = QuantizedSigmas[i]
            val diff = kotlin.math.abs(sigma - candidate)
            if (diff < bestDiff) {
                best = candidate
                bestDiff = diff
            }
        }
        return best
    }

    fun shouldBlur(clarity: Float, liquid: Boolean): Boolean =
        clarity > if (liquid) LiquidBlurThreshold else FrostedBlurThreshold

    fun effectiveTintStrength(clarity: Float): Float {
        val c = clarity.coerceIn(0f, 1f)
        return (1f - c) * (1f - c)
    }

    fun lensBlurSigma(baseBlur: Float, tinted: Float, cleared: Float): Float =
        when {
            tinted > 0f -> baseBlur + (TintedLensBlur - baseBlur) * tinted.coerceIn(0f, 1f)
            else -> baseBlur + (ClearLensBlur - baseBlur) * cleared.coerceIn(0f, 1f)
        }

    /** Exact Mornye v5.6.7 base alpha calculation before composition. */
    fun baseTintAlpha(opacity: Float, isDark: Boolean): Float =
        if (isDark) (opacity * 0.82f).coerceIn(0f, 1f)
        else (opacity * 0.88f).coerceIn(0.50f, 1f)
}

/**
 * Port of Mornye v5.6.7 `MornyeSquircleBorder` (`lib/widgets/mornye_squircle_border.dart`):
 * Continuous-curvature superellipse corners matching iOS / Apple Music glass geometry,
 * backed by a bounded 64-entry LRU [Path] cache so per-frame clip/rim drawing never allocates.
 */
@Stable
data class CupertinoSquircleShape(val radius: Dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val r = with(density) { radius.toPx() }.coerceAtLeast(0f)
        if (size.width <= 0f || size.height <= 0f) return Outline.Rectangle(Rect.Zero)
        val path = buildCachedSquirclePath(size.width, size.height, r)
        return Outline.Generic(path)
    }

    companion object {
        private const val MAX_CACHE_ENTRIES = 64
        private val pathCache = object : LinkedHashMap<Triple<Int, Int, Int>, Path>(MAX_CACHE_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Triple<Int, Int, Int>, Path>?): Boolean =
                size > MAX_CACHE_ENTRIES
        }

        @Synchronized
        fun buildCachedSquirclePath(width: Float, height: Float, rawRadius: Float): Path {
            val wKey = (width * 2f).toInt()
            val hKey = (height * 2f).toInt()
            val rKey = (rawRadius * 2f).toInt()
            val key = Triple(wKey, hKey, rKey)
            pathCache[key]?.let { return it }

            val path = createContinuousRoundRectPath(width, height, rawRadius)
            pathCache[key] = path
            return path
        }

        /**
         * Generates an Apple continuous-corner (smooth superellipse) outline using exact
         * cubic Bezier segments calibrated to the Figma/iOS 60% corner smoothing ratio.
         */
        fun createContinuousRoundRectPath(width: Float, height: Float, rawRadius: Float): Path {
            val maxR = min(width, height) * 0.5f
            val r = rawRadius.coerceIn(0f, maxR)
            val path = Path()
            if (r <= 0.5f) {
                path.addRect(Rect(0f, 0f, width, height))
                return path
            }
            // Symmetric G2 continuous corners calibrated for iOS squircle smoothness
            val ext = min(r * 1.28f, maxR)
            val cp1 = ext * 0.48f
            val cp2 = r * 0.14f

            // Top -> Top-Right
            path.moveTo(ext, 0f)
            path.lineTo(width - ext, 0f)
            path.cubicTo(width - cp1, 0f, width - cp2, 0f, width - r * 0.26f, r * 0.26f)
            path.cubicTo(width, cp2, width, cp1, width, ext)
            // Right -> Bottom-Right
            path.lineTo(width, height - ext)
            path.cubicTo(width, height - cp1, width, height - cp2, width - r * 0.26f, height - r * 0.26f)
            path.cubicTo(width - cp2, height, width - cp1, height, width - ext, height)
            // Bottom -> Bottom-Left
            path.lineTo(ext, height)
            path.cubicTo(cp1, height, cp2, height, r * 0.26f, height - r * 0.26f)
            path.cubicTo(0f, height - cp2, 0f, height - cp1, 0f, height - ext)
            // Left -> Top-Left
            path.lineTo(0f, ext)
            path.cubicTo(0f, cp1, 0f, cp2, r * 0.26f, r * 0.26f)
            path.cubicTo(cp2, 0f, cp1, 0f, ext, 0f)
            path.close()
            return path
        }
    }
}
