package com.example.ui.utils

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/**
 * Global accessibility motion preference combining GEET's in-app `reduceAnimations`
 * setting with Android's `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`.
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * Unified 60fps iOS-inspired motion language for GEET.
 *
 * Informed by Apple Music / iOS 26 interaction patterns cataloged on https://60fps.design/apps
 * (critically damped springs, playful micro-bounces, staggered card reveals, and tightly coupled
 * parallax navigation curves) while keeping all animations strictly GPU-composited.
 */
object Motion {
    /** Rapid 150ms crossfade duration used when Reduce Motion is active. */
    const val ReducedMotionFadeMs: Int = 150

    /** Exact damping ratio & stiffness driving Pear Music's navigation bar page transitions. */
    const val PearPageDamping: Float = 0.94f
    const val PearPageStiffness: Float = 340f
    const val PearPageScale: Float = 0.93f
    const val PearPageAlpha: Float = 0.6f

    /** Emulates iOS / Apple Music fluid deceleration curve for push & appear transitions. */
    val FluidEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

    /** Snappy settle curve for quick interactive feedback and dismiss fades. */
    val QuickEasing = CubicBezierEasing(0.20f, 0.0f, 0.0f, 1.0f)

    /** Apple-like ease-out curve for staggered content reveals. */
    val RevealEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)

    /** Target alpha for the outgoing screen during a parallax push transition. */
    const val PushDimAlpha: Float = 0.72f

    /** Standard duration for screen push transitions. */
    const val PushDurationMs: Int = 340

    /** Standard duration for lightweight overlay appearances (fades/scrims). */
    const val AppearDurationMs: Int = 220

    /** Standard duration for artwork and color palette transitions. */
    const val ArtworkTransitionMs: Int = 360

    /** Standard duration for staggered list/bento reveals. */
    const val RevealDurationMs: Int = 380

    /** Exact spring matching the floating navigation bar HorizontalPager transitions. */
    fun <T> pearTabSpring(): SpringSpec<T> = spring(
        dampingRatio = PearPageDamping,
        stiffness = PearPageStiffness,
    )

    /** Enter transition matching the navigation bar pager (slide + 0.93f scale + 0.6f alpha). */
    fun pearPageEnter(forward: Boolean, reduceMotion: Boolean): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(ReducedMotionFadeMs))
        } else {
            slideInHorizontally(pearTabSpring()) { width -> if (forward) width else -width } +
                scaleIn(animationSpec = pearTabSpring(), initialScale = PearPageScale) +
                fadeIn(animationSpec = pearTabSpring(), initialAlpha = PearPageAlpha)
        }

    /** Exit transition matching the navigation bar pager (slide + 0.93f scale + 0.6f alpha). */
    fun pearPageExit(forward: Boolean, reduceMotion: Boolean): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(ReducedMotionFadeMs))
        } else {
            slideOutHorizontally(pearTabSpring()) { width -> if (forward) -width else width } +
                scaleOut(animationSpec = pearTabSpring(), targetScale = PearPageScale) +
                fadeOut(animationSpec = pearTabSpring(), targetAlpha = PearPageAlpha)
        }

    /** Combined ContentTransform for AnimatedContent page transitions across the app. */
    fun pearPageTransform(forward: Boolean, reduceMotion: Boolean): ContentTransform =
        pearPageEnter(forward, reduceMotion) togetherWith pearPageExit(forward, reduceMotion)

    /** Subtle scale+fade transform for in-place panel switches (e.g., Now Playing Artwork/Lyrics/Queue). */
    fun pearPanelTransform(reduceMotion: Boolean): ContentTransform =
        if (reduceMotion) {
            fadeIn(tween(ReducedMotionFadeMs)) togetherWith fadeOut(tween(ReducedMotionFadeMs))
        } else {
            (fadeIn(pearTabSpring()) + scaleIn(pearTabSpring(), initialScale = 0.95f)) togetherWith
                (fadeOut(pearTabSpring()) + scaleOut(pearTabSpring(), targetScale = 0.95f))
        }

    /**
     * Parallax push transition spec shared between incoming and outgoing screens so
     * their velocity curves stay tightly locked together.
     */
    fun <T> push(): SpringSpec<T> = spring(
        dampingRatio = 1f,
        stiffness = 380f,
    )

    /** Smooth entrance/exit curve for overlays, scrims, and labels. */
    fun <T> appear(): TweenSpec<T> = tween(
        durationMillis = AppearDurationMs,
        easing = FluidEasing,
    )

    /** Quick tactile spring for buttons, icons, and press-scale feedback. */
    fun <T> pressSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.70f,
        stiffness = 460f,
    )

    /** Playful micro-bounce spring for active tab icons, heart likes, and badges (60fps.design). */
    fun <T> iosBouncySpring(): SpringSpec<T> = spring(
        dampingRatio = 0.56f,
        stiffness = 420f,
    )

    /** Crisp iOS segmented-control thumb slide spring. */
    fun <T> iosSegmentedSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.78f,
        stiffness = 440f,
    )

    /** Smooth iOS sheet / modal settle spring with zero overshoot jitter. */
    fun <T> iosSheetSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.86f,
        stiffness = 320f,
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

    /** Bounded per-item stagger delay in ms so long lists stay crisp and snappy. */
    fun staggerDelayMs(index: Int, stepMs: Int = 36, maxSteps: Int = 8): Int =
        (index.coerceIn(0, maxSteps)) * stepMs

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
