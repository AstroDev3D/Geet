package com.example.ui.utils

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/**
 * BeatWave unified motion language adapted for GEET.
 *
 * Centralizes spring physics, transition curves, and parallax math so navigation,
 * the floating liquid-glass puck, mini-to-full player morphing, artwork transitions,
 * and sheets move with one cohesive, responsive cadence.
 */
object Motion {
    /** Emulates iOS / Apple Music fluid deceleration curve for push & appear transitions. */
    val FluidEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

    /** Snappy settle curve for quick interactive feedback and dismiss fades. */
    val QuickEasing = CubicBezierEasing(0.20f, 0.0f, 0.0f, 1.0f)

    /** Target alpha for the outgoing screen during a parallax push transition. */
    const val PushDimAlpha: Float = 0.72f

    /** Standard duration for screen push transitions. */
    const val PushDurationMs: Int = 340

    /** Standard duration for lightweight overlay appearances (fades/scrims). */
    const val AppearDurationMs: Int = 220

    /** Standard duration for artwork and color palette transitions. */
    const val ArtworkTransitionMs: Int = 360

    /**
     * Parallax push transition spec shared between incoming and outgoing screens so
     * their velocity curves stay tightly locked together.
     */
    fun <T> push(): TweenSpec<T> = tween(
        durationMillis = PushDurationMs,
        easing = FluidEasing,
    )

    /** Smooth entrance/exit curve for overlays, scrims, and labels. */
    fun <T> appear(): TweenSpec<T> = tween(
        durationMillis = AppearDurationMs,
        easing = FluidEasing,
    )

    /** Quick tactile spring for buttons, icons, and press-scale feedback. */
    fun <T> pressSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium,
    )

    /** Floating navigation bar liquid-glass selection puck spring. */
    fun <T> puckSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.76f,
        stiffness = 380f,
    )

    /**
     * Primary player expand/collapse morph spring: crisp initial acceleration with a
     * smooth, critically-damped landing so artwork never overshoots or jitters.
     */
    fun <T> playerMorphSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.88f,
        stiffness = 340f,
    )

    /** Slightly bouncier spring for playing-state artwork lift and pill micro-motion. */
    fun <T> artworkSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessLow,
    )

    /** Outgoing screen parallax offset during a horizontal push (-1/3 of viewport width). */
    fun parallaxOffset(fullWidthPx: Int): Int = -(fullWidthPx / 3f).roundToInt()

    /** Standard smooth linear interpolation helper for Float values. */
    fun lerp(start: Float, stop: Float, fraction: Float): Float =
        start + (stop - start) * fraction.coerceIn(0f, 1f)

    /** Maps a master progress value in [0..1] onto a sub-range [start..end] clamped to [0..1]. */
    fun subProgress(progress: Float, start: Float, end: Float): Float {
        if (end <= start) return if (progress >= end) 1f else 0f
        return ((progress - start) / (end - start)).coerceIn(0f, 1f)
    }

    /** Smoothstep easing for sub-progress curves (zero derivative at 0 and 1). */
    fun smoothStep(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    fun intOffsetPush(): FiniteAnimationSpec<IntOffset> = push()
    fun dpSpring(): FiniteAnimationSpec<Dp> = puckSpring()
}
