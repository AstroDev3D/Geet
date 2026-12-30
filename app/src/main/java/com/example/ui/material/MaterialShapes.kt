package com.example.ui.material

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.utils.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin/Compose recreation of Mornye's `SoftShape` 96-point polar silhouettes
 * (`screens/onboarding/onboarding_shapes.dart`). Zero Glass/Pear/Solar dependencies.
 */
enum class SoftShape(val sizeScale: Float = 1f) {
    CIRCLE(1.0f),
    COOKIE4(1.02f),
    COOKIE6(1.0f),
    COOKIE7(1.0f),
    COOKIE9(1.0f),
    COOKIE12(1.0f),
    CLOVER(1.04f),
    FLOWER(1.02f),
    PUFF(1.0f),
    BURST(1.04f),
    SUN(1.02f),
    STAR(1.04f),
    HEART(1.0f),
    ROUND_SQUARE(0.98f);

    fun sampleRadii(points: Int = POINTS): FloatArray {
        val out = FloatArray(points)
        val step = (2.0 * PI) / points
        for (i in 0 until points) {
            val angle = i * step
            out[i] = radiusAt(angle)
        }
        return out
    }

    private fun radiusAt(angle: Double): Float {
        return when (this) {
            CIRCLE -> 1.0f
            COOKIE4 -> scallop(angle, 4, 0.085f)
            COOKIE6 -> scallop(angle, 6, 0.075f)
            COOKIE7 -> scallop(angle, 7, 0.068f)
            COOKIE9 -> scallop(angle, 9, 0.062f)
            COOKIE12 -> scallop(angle, 12, 0.055f)
            CLOVER -> smoothUnionCircles(angle, count = 4, distance = 0.50f, radius = 0.50f, start = PI / 4.0, power = 14.0)
            FLOWER -> maxOf(0.72f, smoothUnionCircles(angle, count = 8, distance = 0.68f, radius = 0.33f, start = 0.0, power = 12.0))
            PUFF -> maxOf(0.60f, smoothUnionCircles(angle, count = 6, distance = 0.56f, radius = 0.44f, start = 0.0, power = 12.0))
            BURST -> spike(angle, 12, 0.17f)
            SUN -> spike(angle, 8, 0.13f)
            STAR -> spike(angle, 5, 0.24f, start = -PI / 2.0)
            HEART -> heartRadius(angle)
            ROUND_SQUARE -> superellipse(angle, 4.2)
        }.coerceIn(0.15f, 1.15f)
    }

    companion object {
        const val POINTS = 96

        private fun scallop(angle: Double, lobes: Int, depth: Float): Float =
            1f - depth + depth * cos(lobes * angle).toFloat()

        private fun spike(angle: Double, spikes: Int, depth: Float, start: Double = 0.0): Float {
            val phase = cos(spikes * (angle - start))
            val sharp = (phase * 0.5 + 0.5).pow(1.65)
            return (1f - depth + depth * sharp.toFloat())
        }

        private fun superellipse(angle: Double, n: Double): Float {
            val c = kotlin.math.abs(cos(angle)).pow(n)
            val s = kotlin.math.abs(sin(angle)).pow(n)
            val denom = (c + s).pow(1.0 / n)
            return if (denom > 1e-4) (1.0 / denom).toFloat() else 1f
        }

        private fun smoothUnionCircles(
            angle: Double,
            count: Int,
            distance: Float,
            radius: Float,
            start: Double,
            power: Double,
        ): Float {
            var acc = 0.0
            for (k in 0 until count) {
                val centerAngle = start + (2.0 * PI * k) / count
                val diff = cos(angle - centerAngle)
                val proj = distance * diff
                val perpSq = (distance * distance) * (1.0 - diff * diff)
                val inside = (radius * radius) - perpSq
                val r = if (inside > 0.0) (proj + sqrt(inside)).coerceAtLeast(0.0) else 0.0
                acc += r.pow(power)
            }
            return acc.pow(1.0 / power).toFloat()
        }

        private fun heartRadius(angle: Double): Float {
            // Upright heart in screen coordinates (-PI/2 is top)
            val rotated = angle + PI / 2.0
            val s = sin(rotated)
            val c = cos(rotated)
            val num = s * sqrt(kotlin.math.abs(c).coerceAtLeast(0.0))
            val r = 0.80 - 0.14 * s + 0.18 * (if (c.isFinite()) (num / (s + 1.45)) else 0.0)
            return r.toFloat().coerceIn(0.45f, 1.0f)
        }
    }
}

private val softShapeCache: Map<SoftShape, FloatArray> =
    SoftShape.entries.associateWith { it.sampleRadii(SoftShape.POINTS) }

/**
 * Builds a closed smooth polar [Path] interpolating between [from] and [to] at [fraction].
 */
fun buildSoftShapePath(
    center: Offset,
    radius: Float,
    from: SoftShape,
    to: SoftShape = from,
    fraction: Float = 0f,
    rotationRad: Float = 0f,
): Path {
    val a = softShapeCache[from] ?: from.sampleRadii()
    val b = softShapeCache[to] ?: to.sampleRadii()
    val t = fraction.coerceIn(0f, 1f)
    val n = a.size
    val step = (2.0 * PI) / n
    val xs = FloatArray(n)
    val ys = FloatArray(n)
    for (i in 0 until n) {
        val r = radius * (a[i] + (b[i] - a[i]) * t)
        val ang = i * step + rotationRad
        xs[i] = center.x + (r * cos(ang)).toFloat()
        ys[i] = center.y + (r * sin(ang)).toFloat()
    }
    return Path().apply {
        val startX = (xs[n - 1] + xs[0]) * 0.5f
        val startY = (ys[n - 1] + ys[0]) * 0.5f
        moveTo(startX, startY)
        for (i in 0 until n) {
            val next = (i + 1) % n
            val midX = (xs[i] + xs[next]) * 0.5f
            val midY = (ys[i] + ys[next]) * 0.5f
            quadraticTo(xs[i], ys[i], midX, midY)
        }
        close()
    }
}

/**
 * Compose [Shape] backed by Mornye's 96-point polar [SoftShape].
 */
class SoftShapeOutline(
    private val shape: SoftShape,
    private val toShape: SoftShape = shape,
    private val morphFraction: Float = 0f,
    private val rotationRad: Float = 0f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = minOf(size.width, size.height) * 0.5f
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val path = buildSoftShapePath(center, r, shape, toShape, morphFraction, rotationRad)
        return Outline.Generic(path)
    }
}

/**
 * Material 3 Expressive scalloped loading indicator morphing softly between `cookie12`,
 * `clover`, and `flower` silhouettes with continuous rotation.
 */
@Composable
fun MaterialScallopedLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "scallopedLoader")
    val spin by if (reduceMotion) {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "scallopedSpin",
        )
    }
    val phase by if (reduceMotion) {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2700, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "scallopedMorph",
        )
    }
    val cycle = listOf(SoftShape.COOKIE12, SoftShape.CLOVER, SoftShape.FLOWER)
    val idx = phase.toInt().coerceIn(0, 2)
    val next = (idx + 1) % 3
    val frac = phase - phase.toInt()
    val smooth = frac * frac * (3f - 2f * frac)

    Canvas(modifier = modifier.size(size)) {
        val r = minOf(this.size.width, this.size.height) * 0.44f
        val path = buildSoftShapePath(
            center = center,
            radius = r,
            from = cycle[idx],
            to = cycle[next],
            fraction = smooth,
        )
        rotate(degrees = spin, pivot = center) {
            drawPath(path = path, color = color)
        }
    }
}

/**
 * Convenience bounds helper for `SoftShape` canvas fills inside a [Rect].
 */
fun drawSoftShapeInRect(
    scope: androidx.compose.ui.graphics.drawscope.DrawScope,
    rect: Rect,
    shape: SoftShape,
    color: Color,
    rotationRad: Float = 0f,
) {
    val r = minOf(rect.width, rect.height) * 0.5f
    val path = buildSoftShapePath(rect.center, r, shape, shape, 0f, rotationRad)
    scope.drawPath(path, color)
}
