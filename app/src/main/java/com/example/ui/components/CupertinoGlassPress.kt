package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.MornyeMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min

/**
 * Port of Mornye v5.6.7 `lib/widgets/mornye_glass_press.dart`:
 * Passive pointer listener (zero consumption) driving:
 * - Swell: `(min(w, h) * 0.10).coerceIn(2dp, 5dp) * press` on `cupertinoGlassPress` spring.
 * - Drag lean: delta / 40dp clamped `-1..1` -> translate `3dp`, scale `±5% / ∓2.5%`.
 * - Radial spotlight: `White @ 0.20 * strength` fading out over `max(w, h).coerceIn(40dp, 180dp)`.
 *
 * Strictly paint-only (`graphicsLayer` + `drawWithContent`) with zero relayouts.
 */
fun Modifier.cupertinoGlassPress(
    radius: Dp = 24.dp,
    enabled: Boolean = true,
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val scope = rememberCoroutineScope()

    val press = remember { Animatable(0f) }
    val leanX = remember { Animatable(0f) }
    val leanY = remember { Animatable(0f) }
    var pointerLocal by remember { mutableStateOf<Offset?>(null) }

    this
        .pointerInput(enabled, reduceMotion, animSpeed) {
            if (!enabled) return@pointerInput
            val leanSpanPx = 40.dp.toPx().coerceAtLeast(1f)
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                pointerLocal = down.position
                if (!reduceMotion) {
                    scope.launch { press.animateTo(1f, MornyeMotion.cupertinoGlassPress(animSpeed)) }
                }
                val startPos = down.position
                val pointerId = down.id
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break
                        pointerLocal = change.position
                        if (!reduceMotion) {
                            val dx = ((change.position.x - startPos.x) / leanSpanPx).coerceIn(-1f, 1f)
                            val dy = ((change.position.y - startPos.y) / leanSpanPx).coerceIn(-1f, 1f)
                            scope.launch { leanX.snapTo(dx) }
                            scope.launch { leanY.snapTo(dy) }
                        }
                    }
                } finally {
                    if (!reduceMotion) {
                        scope.launch { press.animateTo(0f, MornyeMotion.cupertinoGlassPress(animSpeed)) }
                        scope.launch { leanX.animateTo(0f, MornyeMotion.cupertinoFast(animSpeed)) }
                        scope.launch { leanY.animateTo(0f, MornyeMotion.cupertinoFast(animSpeed)) }
                    } else {
                        scope.launch {
                            press.snapTo(0f)
                            leanX.snapTo(0f)
                            leanY.snapTo(0f)
                        }
                    }
                }
            }
        }
        .graphicsLayer {
            if (reduceMotion) return@graphicsLayer
            val p = press.value.coerceIn(0f, 1.35f)
            val lx = leanX.value.coerceIn(-1f, 1f)
            val ly = leanY.value.coerceIn(-1f, 1f)
            if (size.width > 1f && size.height > 1f && (p > 0.001f || abs(lx) > 0.001f || abs(ly) > 0.001f)) {
                val swellPx = (min(size.width, size.height) * 0.10f)
                    .coerceIn(2.dp.toPx(), 5.dp.toPx()) * p
                translationX = lx * 3.dp.toPx()
                translationY = ly * 3.dp.toPx()
                scaleX = 1f + swellPx / size.width + abs(lx) * 0.05f - abs(ly) * 0.025f
                scaleY = 1f + swellPx / size.height + abs(ly) * 0.05f - abs(lx) * 0.025f
            }
        }
        .drawWithContent {
            drawContent()
            if (reduceMotion) return@drawWithContent
            val strength = press.value.coerceIn(0f, 1f)
            if (strength <= 0.005f || size.width <= 1f || size.height <= 1f) return@drawWithContent
            val focus = pointerLocal ?: Offset(size.width * 0.5f, size.height * 0.5f)
            val reach = maxOf(size.width, size.height).coerceIn(40.dp.toPx(), 180.dp.toPx())
            val r = radius.toPx().coerceAtMost(min(size.width, size.height) * 0.5f)
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.20f * strength),
                        Color.Transparent,
                    ),
                    center = focus,
                    radius = reach,
                ),
                cornerRadius = CornerRadius(r, r),
            )
        }
}
