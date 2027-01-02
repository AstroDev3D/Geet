package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.MornyeMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Port of Mornye v5.6.7 `lib/theme/mornye_touch_ink.dart`:
 * - Instant on-down wash (`onSurface @ 0.10` dark / `0.07` light).
 * - On tap confirm: holds full tint for 18% of 500ms (90ms), then eases out over remaining 82% (410ms).
 * - On cancel: fades linearly over 120ms.
 * - Optional [retained] flag keeps the row softly highlighted under a pushed page and clears on pop.
 *
 * Non-consuming pointer listener so downstream `clickable` handlers fire unaltered.
 */
fun Modifier.cupertinoTouchInk(
    enabled: Boolean = true,
    retained: Boolean = false,
    tintColor: Color? = null,
): Modifier = composed {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val baseColor = tintColor ?: scheme.onSurface.copy(alpha = if (isDark) 0.10f else 0.07f)
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val scope = rememberCoroutineScope()
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(retained, reduceMotion, animSpeed) {
        if (retained) {
            alphaAnim.snapTo(1f)
        } else if (alphaAnim.value > 0f && !alphaAnim.isRunning) {
            if (reduceMotion) {
                alphaAnim.snapTo(0f)
            } else {
                alphaAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = MornyeMotion.scaledDurationMs(120, animSpeed),
                        easing = LinearEasing,
                    ),
                )
            }
        }
    }

    this
        .pointerInput(enabled, retained, reduceMotion, animSpeed) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                scope.launch { alphaAnim.snapTo(1f) }
                val up = waitForUpOrCancellation()
                if (retained) return@awaitEachGesture
                scope.launch {
                    if (reduceMotion) {
                        alphaAnim.snapTo(0f)
                    } else if (up != null) {
                        val totalMs = MornyeMotion.scaledDurationMs(500, animSpeed)
                        val holdMs = (totalMs * 0.18f).toLong().coerceAtLeast(16L)
                        val fadeMs = (totalMs - holdMs.toInt()).coerceAtLeast(40)
                        delay(holdMs)
                        alphaAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = fadeMs, easing = EaseOut),
                        )
                    } else {
                        alphaAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(
                                durationMillis = MornyeMotion.scaledDurationMs(120, animSpeed),
                                easing = LinearEasing,
                            ),
                        )
                    }
                }
            }
        }
        .drawWithContent {
            val a = alphaAnim.value.coerceIn(0f, 1f)
            if (a > 0.002f) {
                drawRect(color = baseColor.copy(alpha = baseColor.alpha * a))
            }
            drawContent()
        }
}
