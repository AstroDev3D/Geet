package com.example.ui.utils

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay

/**
 * Tactile press-scale modifier driven by an existing [InteractionSource].
 * Applies scale exclusively in the draw phase via [graphicsLayer] to avoid relayouts.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.94f,
    enabled: Boolean = true,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = Motion.pressSpring(),
        label = "pressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Self-contained tactile press-bounce modifier for controls without an external InteractionSource.
 * Observes pointer press/release without consuming clicks so downstream `clickable` still fires.
 */
fun Modifier.liquidPressFeedback(
    pressedScale: Float = 0.95f,
    enabled: Boolean = true,
): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = Motion.pressSpring(),
        label = "liquidPressScale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            pressed = false
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
}

/**
 * 60fps.design-inspired staggered fade + gentle upward settle entrance.
 * Uses GPU-only [graphicsLayer] transforms so list scrolling stays locked at 60/120fps.
 */
fun Modifier.staggeredAppear(
    index: Int,
    offsetYDp: Float = 18f,
    stepDelayMs: Int = 38,
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    var played by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (played || reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion, animSpeed) {
        if (reduceMotion) {
            played = true
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        if (played) return@LaunchedEffect
        val waitMs = (Motion.staggerDelayMs(index, stepMs = stepDelayMs) / animSpeed).toLong()
        if (waitMs > 0) delay(waitMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = (Motion.RevealDurationMs / animSpeed).toInt().coerceAtLeast(80),
                easing = Motion.RevealEasing,
            ),
        )
        played = true
    }
    this.graphicsLayer {
        val p = if (reduceMotion) 1f else progress.value
        alpha = p
        translationY = (1f - p) * offsetYDp * density
    }
}

/**
 * Single crisp SF Symbols-style spring pop triggered once when [active] transitions to true
 * (e.g. liking a song or selecting a tab). Settles cleanly at 1.0f.
 */
fun Modifier.springPop(
    active: Boolean,
    peakScale: Float = 1.12f,
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    val scale = remember { Animatable(1f) }
    var previous by remember { mutableStateOf(active) }
    LaunchedEffect(active, reduceMotion, animSpeed) {
        val justActivated = active && !previous
        previous = active
        if (reduceMotion || !justActivated) {
            scale.snapTo(1f)
        } else {
            scale.snapTo(0.92f)
            scale.animateTo(peakScale, animationSpec = tween(durationMillis = (85f / animSpeed).toInt().coerceAtLeast(40)))
            scale.animateTo(1f, animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.62f, stiffness = 420f * animSpeed))
        }
    }
    this.graphicsLayer {
        val s = if (reduceMotion) 1f else scale.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Subtle tactile press give modeled on Mornye's `ExpressivePressable.defaultPressedGive`
 * and `ConnectedRowPress`. Uses draw-phase `graphicsLayer` scale with zero relayouts
 * and snaps cleanly when Reduce Motion is enabled.
 */
fun Modifier.materialPressGive(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.975f,
    enabled: Boolean = true,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed && !reduceMotion) pressedScale else 1f,
        animationSpec = if (reduceMotion) {
            androidx.compose.animation.core.snap()
        } else {
            androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 560f)
        },
        label = "materialPressGive",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

