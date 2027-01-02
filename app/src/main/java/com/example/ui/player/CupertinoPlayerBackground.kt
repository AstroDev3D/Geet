package com.example.ui.player

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs

/**
 * Pure Kotlin port of Mornye v5.6.7 `lib/widgets/mornye_player_background.dart`:
 * - `mornyeEase(t)` cubic smoothstep eliminating gradient band corners.
 * - `mornyePlayerGradient(sourceColor)` calibrated HSL tone derivation so bright covers
 *   stay rich and near-black covers fall smoothly toward pure black instead of flat gray.
 * - `mornyeArtworkHeightPx(...)` matching full-bleed artwork geometry.
 * - `mornyeControlsDimBrush(...)` providing >= 4.5:1 readability behind white title text.
 */
data class MornyeGradientColors(
    val top: Color,
    val bottom: Color,
)

/** Smooth cubic ease (`t^2 * (3 - 2t)`) clamped to `[0, 1]`. */
fun mornyeEase(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/**
 * Exact Mornye v5.6.7 `mornyePlayerGradient`:
 * - Neutral fallback `#808080` when artwork color is absent.
 * - HSL saturation clamped to `0..0.34`.
 * - `depth = lerp(0.10, 1.0, (L / 0.35).coerceIn(0, 1))`.
 * - Top lightness = `(0.28 + L * 0.24) * depth`.
 * - Bottom lightness = `(0.14 + L * 0.20) * depth`.
 */
fun mornyePlayerGradient(sourceColor: Color?): MornyeGradientColors {
    val src = sourceColor ?: Color(0xFF808080)
    val hsl = rgbToHsl(src.red, src.green, src.blue)
    val h = hsl[0]
    val s = hsl[1].coerceIn(0f, 0.34f)
    val l = hsl[2]
    val depth = 0.10f + (1f - 0.10f) * (l / 0.35f).coerceIn(0f, 1f)
    val topL = ((0.28f + l * 0.24f) * depth).coerceIn(0f, 1f)
    val bottomL = ((0.14f + l * 0.20f) * depth).coerceIn(0f, 1f)
    return MornyeGradientColors(
        top = hslToColor(h, s, topL),
        bottom = hslToColor(h, s, bottomL),
    )
}

/** Generates a 12-step eased vertical gradient brush matching Mornye's `mornyeEasedGradient`. */
fun mornyeEasedGradientBrush(
    from: Color,
    to: Color,
    start: Float = 0f,
    end: Float = 1f,
    steps: Int = 12,
): Brush {
    val safeSteps = steps.coerceAtLeast(2)
    val stops = Array(safeSteps + 1) { i ->
        val frac = i.toFloat() / safeSteps.toFloat()
        val pos = start + (end - start) * frac
        pos to lerp(from, to, mornyeEase(frac))
    }
    return Brush.verticalGradient(colorStops = stops)
}

/** Exact Mornye v5.6.7 `mornyeControlsDimAlpha = 0.40`. */
const val MornyeControlsDimAlpha = 0.40f

/** Readability gradient behind full-bleed player controls matching `MornyeControlsDim`. */
fun mornyeControlsDimBrush(alpha: Float = 1f, start: Float = 0f, end: Float = 1f): Brush =
    mornyeEasedGradientBrush(
        from = Color.Transparent,
        to = Color.Black.copy(alpha = MornyeControlsDimAlpha * alpha.coerceIn(0f, 1f)),
        start = start,
        end = end,
    )

/** Exact Mornye v5.6.7 `mornyeArtworkHeight` helper. */
fun mornyeArtworkHeightPx(
    widthPx: Float,
    heightPx: Float,
    squareArtwork: Boolean = true,
    aspectRatio: Float? = null,
    immersion: Float = 0f,
): Float {
    val base = when {
        aspectRatio != null && aspectRatio > 0f -> (widthPx / aspectRatio).coerceIn(0f, heightPx * 0.75f)
        squareArtwork -> widthPx
        else -> heightPx * 0.66f
    }
    return if (immersion <= 0f) base else base + (heightPx - base) * immersion.coerceIn(0f, 1f)
}

internal fun rgbToHsl(r: Float, g: Float, b: Float): FloatArray {
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val l = (max + min) * 0.5f
    val d = max - min
    if (d <= 1e-6f) return floatArrayOf(0f, 0f, l)
    val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
    val h = when (max) {
        r -> ((g - b) / d + (if (g < b) 6f else 0f)) * 60f
        g -> ((b - r) / d + 2f) * 60f
        else -> ((r - g) / d + 4f) * 60f
    }
    return floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

internal fun hslToColor(hDeg: Float, s: Float, l: Float): Color {
    val c = (1f - abs(2f * l - 1f)) * s
    val hPrime = ((hDeg % 360f) + 360f) % 360f / 60f
    val x = c * (1f - abs(hPrime % 2f - 1f))
    val (r1, g1, b1) = when {
        hPrime < 1f -> Triple(c, x, 0f)
        hPrime < 2f -> Triple(x, c, 0f)
        hPrime < 3f -> Triple(0f, c, x)
        hPrime < 4f -> Triple(0f, x, c)
        hPrime < 5f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val m = l - c * 0.5f
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f,
    )
}
