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
import kotlin.math.PI
import kotlin.math.roundToInt

/**
 * Global accessibility motion preference combining GEET's in-app `reduceAnimations`
 * setting with Android's `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`.
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * Global animation speed multiplier (Mornye `MotionPace`), adjustable in
 * Settings → Appearance → Animation Speed (0.5x slower .. 2.0x faster).
 */
val LocalAnimationSpeed = staticCompositionLocalOf { 1.0f }

/**
 * Mornye spring language converted from SwiftUI / Flutter `SpringDescription.withDurationAndBounce`
 * (`mass = 1f`, `omega = 2π / durationSec`, `stiffness = omega²`, `dampingRatio = 1 - bounce`).
 * Every preset scales seamlessly with [LocalAnimationSpeed] (`speed²` on stiffness).
 */
object MornyeMotion {
    const val MinAnimationSpeed = 0.5f
    const val MaxAnimationSpeed = 2.0f

    fun durationBounceToStiffness(durationMs: Int, speed: Float = 1f): Float {
        val safeSpeed = speed.coerceIn(MinAnimationSpeed, MaxAnimationSpeed)
        val durationSec = (durationMs / 1000.0) / safeSpeed
        val omega = (2.0 * PI) / durationSec
        return (omega * omega).toFloat()
    }

    fun dampingFromBounce(bounce: Float): Float =
        (1f - bounce).coerceIn(0.05f, 1.5f)

    /** Pure `(stiffness, dampingRatio)` conversion for deterministic unit testing. */
    fun springParams(durationMs: Int, bounce: Float = 0f, speed: Float = 1f): Pair<Float, Float> =
        durationBounceToStiffness(durationMs, speed) to dampingFromBounce(bounce)

    /** Mirrors Mornye's flipped exit curve (`1 - curve(1 - t)`). */
    fun leavingCurve(curve: androidx.compose.animation.core.Easing): androidx.compose.animation.core.Easing =
        androidx.compose.animation.core.Easing { t -> 1f - curve.transform(1f - t.coerceIn(0f, 1f)) }

    fun <T> springMs(durationMs: Int, bounce: Float = 0f, speed: Float = 1f): SpringSpec<T> =
        spring(
            dampingRatio = dampingFromBounce(bounce),
            stiffness = durationBounceToStiffness(durationMs, speed),
        )

    /** 250ms critically damped spring — fast controls, press lens lift, badge scale. */
    fun <T> fastSpring(speed: Float = 1f): SpringSpec<T> = springMs(250, 0f, speed)

    /** 350ms critically damped spring — general state transitions. */
    fun <T> standardSpring(speed: Float = 1f): SpringSpec<T> = springMs(350, 0f, speed)

    /** 500ms critically damped spring — broad spatial transitions. */
    fun <T> slowSpring(speed: Float = 1f): SpringSpec<T> = springMs(500, 0f, speed)

    /** 350ms, 15% bounce — snappy UI snaps. */
    fun <T> snappySpring(speed: Float = 1f): SpringSpec<T> = springMs(350, 0.15f, speed)

    /** 480ms, 15% bounce — navigation pill & segmented control carry spring. */
    fun <T> carrySpring(speed: Float = 1f): SpringSpec<T> = springMs(480, 0.15f, speed)

    /** 500ms, 22% bounce — settle/landing springs. */
    fun <T> landingSpring(speed: Float = 1f): SpringSpec<T> = springMs(500, 0.22f, speed)

    /** 480ms, 38% bounce — Mornye v5.6.7 glyph replace spring. */
    fun <T> replaceSpring(speed: Float = 1f): SpringSpec<T> = springMs(480, 0.38f, speed)

    /** 560ms, 35% bounce — Mornye v5.6.7 forward artwork/step motion spring. */
    fun <T> stepForwardSpring(speed: Float = 1f): SpringSpec<T> = springMs(560, 0.35f, speed)

    /** 300ms, 25% bounce — slider thumb & glass lens press swell. */
    fun <T> glassPressSpring(speed: Float = 1f): SpringSpec<T> = springMs(300, 0.25f, speed)

    /** 480ms, 22% bounce — bottom bar collapse/expand morph (~2% visual overshoot). */
    fun <T> glassMorphSpring(speed: Float = 1f): SpringSpec<T> = springMs(480, 0.22f, speed)

    /** 150ms critically damped spring — crossfades, discrete slider glides, tab changes. */
    fun <T> effectsFastSpring(speed: Float = 1f): SpringSpec<T> = springMs(150, 0f, speed)

    /** 250ms critically damped spring — opacity & color effects. */
    fun <T> effectsSpring(speed: Float = 1f): SpringSpec<T> = springMs(250, 0f, speed)

    // Cupertino semantic aliases (Mornye v5.6.7 renamed "Mornye" style -> "Cupertino").
    fun <T> cupertinoFast(speed: Float = 1f): SpringSpec<T> = fastSpring(speed)
    fun <T> cupertinoStandard(speed: Float = 1f): SpringSpec<T> = standardSpring(speed)
    fun <T> cupertinoSlow(speed: Float = 1f): SpringSpec<T> = slowSpring(speed)
    fun <T> cupertinoSnappy(speed: Float = 1f): SpringSpec<T> = snappySpring(speed)
    fun <T> cupertinoCarry(speed: Float = 1f): SpringSpec<T> = carrySpring(speed)
    fun <T> cupertinoLanding(speed: Float = 1f): SpringSpec<T> = landingSpring(speed)
    fun <T> cupertinoReplace(speed: Float = 1f): SpringSpec<T> = replaceSpring(speed)
    fun <T> cupertinoStepForward(speed: Float = 1f): SpringSpec<T> = stepForwardSpring(speed)
    fun <T> cupertinoGlassPress(speed: Float = 1f): SpringSpec<T> = glassPressSpring(speed)
    fun <T> cupertinoGlassMorph(speed: Float = 1f): SpringSpec<T> = glassMorphSpring(speed)
    fun <T> cupertinoEffectsFast(speed: Float = 1f): SpringSpec<T> = effectsFastSpring(speed)
    fun <T> cupertinoEffects(speed: Float = 1f): SpringSpec<T> = effectsSpring(speed)

    /** Duration helper scaled by [speed] for tween fallbacks. */
    fun scaledDurationMs(baseMs: Int, speed: Float): Int =
        (baseMs / speed.coerceIn(MinAnimationSpeed, MaxAnimationSpeed)).roundToInt().coerceAtLeast(16)
}

/**
 * Unified 60fps/120fps iOS + Mornye motion language for GEET.
 *
 * Preserves all existing Pear Music transition helpers while routing core springs through
 * [MornyeMotion] physics and respecting both [LocalReduceMotion] and [LocalAnimationSpeed].
 */
object Motion {
    /** Rapid 150ms crossfade duration used when Reduce Motion is active. */
    const val ReducedMotionFadeMs: Int = 150

    /** Exact damping ratio & stiffness driving Pear Music / Mornye navigation page transitions. */
    const val PearPageDamping: Float = 0.85f
    const val PearPageStiffness: Float = 260f
    const val PearPageScale: Float = 0.92f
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

    /** Exact spring matching the floating navigation bar HorizontalPager transitions (Mornye carry). */
    fun <T> pearTabSpring(speed: Float = 1f): SpringSpec<T> = MornyeMotion.carrySpring(speed)

    /** Enter transition synced with the Mornye navigation bar & page push physics. */
    fun pearPageEnter(
        forward: Boolean,
        reduceMotion: Boolean,
        speed: Float = 1f,
    ): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(ReducedMotionFadeMs))
        } else {
            val specInt = MornyeMotion.standardSpring<IntOffset>(speed)
            val specFloat = MornyeMotion.standardSpring<Float>(speed)
            slideInHorizontally(specInt) { width -> if (forward) (width * 0.28f).roundToInt() else -(width * 0.16f).roundToInt() } +
                scaleIn(animationSpec = specFloat, initialScale = PearPageScale) +
                fadeIn(animationSpec = MornyeMotion.effectsSpring(speed), initialAlpha = PearPageAlpha)
        }

    /** Exit transition synced with the Mornye navigation bar & page push physics. */
    fun pearPageExit(
        forward: Boolean,
        reduceMotion: Boolean,
        speed: Float = 1f,
    ): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(ReducedMotionFadeMs))
        } else {
            val specInt = MornyeMotion.standardSpring<IntOffset>(speed)
            val specFloat = MornyeMotion.standardSpring<Float>(speed)
            slideOutHorizontally(specInt) { width -> if (forward) -(width * 0.16f).roundToInt() else (width * 0.28f).roundToInt() } +
                scaleOut(animationSpec = specFloat, targetScale = PearPageScale) +
                fadeOut(animationSpec = MornyeMotion.effectsFastSpring(speed), targetAlpha = 0f)
        }

    /** Combined ContentTransform for AnimatedContent page transitions across the app. */
    fun pearPageTransform(
        forward: Boolean,
        reduceMotion: Boolean,
        speed: Float = 1f,
    ): ContentTransform =
        pearPageEnter(forward, reduceMotion, speed) togetherWith pearPageExit(forward, reduceMotion, speed)

    /** Brief Mornye phone tab crossfade + subtle scale (150ms effectsFast) so glass settles cleanly. */
    fun mornyeTabTransform(reduceMotion: Boolean, speed: Float = 1f): ContentTransform =
        if (reduceMotion) {
            fadeIn(tween(ReducedMotionFadeMs)) togetherWith fadeOut(tween(ReducedMotionFadeMs))
        } else {
            (fadeIn(MornyeMotion.effectsFastSpring(speed)) + scaleIn(MornyeMotion.fastSpring(speed), initialScale = 0.96f)) togetherWith
                fadeOut(MornyeMotion.effectsFastSpring(speed))
        }

    /** Subtle scale+fade transform for in-place panel switches (e.g., Now Playing Artwork/Lyrics/Queue). */
    fun pearPanelTransform(reduceMotion: Boolean, speed: Float = 1f): ContentTransform =
        if (reduceMotion) {
            fadeIn(tween(ReducedMotionFadeMs)) togetherWith fadeOut(tween(ReducedMotionFadeMs))
        } else {
            (fadeIn(MornyeMotion.effectsSpring(speed)) + scaleIn(MornyeMotion.fastSpring(speed), initialScale = 0.95f)) togetherWith
                (fadeOut(MornyeMotion.effectsFastSpring(speed)) + scaleOut(MornyeMotion.fastSpring(speed), targetScale = 0.95f))
        }

    // --- Material 3 Expressive Transitions (Mornye page_transitions.dart) ---

    /** Standard Material 3 Expressive easing curve for spatial pushes & settles. */
    val MaterialEmphasizedDecel = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val MaterialEmphasizedAccel = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    /** Spatial spring driving Material 3 Expressive navigation pill & tab settles. */
    fun <T> materialTabSpring(speed: Float = 1f): SpringSpec<T> =
        spring(dampingRatio = 0.88f, stiffness = 420f * speed.coerceIn(0.5f, 2.0f) * speed.coerceIn(0.5f, 2.0f))

    /**
     * Push/Pop enter transition matching Mornye's Material 3 Expressive motion:
     * - Push: enters from +1/3 width (capped gracefully) with early fade-in.
     * - Pop: underlying page clears back from -1/4 parallax shift and soft veil fade.
     */
    fun materialPageEnter(
        forward: Boolean,
        reduceMotion: Boolean,
        speed: Float = 1f,
    ): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(ReducedMotionFadeMs))
        } else {
            val dur = MornyeMotion.scaledDurationMs(if (forward) 340 else 300, speed)
            val maxPx = 420 // ~140-160dp cap on phone screens
            slideInHorizontally(tween(dur, easing = MaterialEmphasizedDecel)) { width ->
                if (forward) (width / 3f).roundToInt().coerceAtMost(maxPx)
                else -(width / 4f).roundToInt().coerceAtMost(320)
            } + fadeIn(tween(MornyeMotion.scaledDurationMs(if (forward) 140 else 220, speed), easing = QuickEasing), initialAlpha = if (forward) 0.08f else 0.40f)
        }

    /**
     * Push/Pop exit transition matching Mornye's Material 3 Expressive motion:
     * - Push: outgoing page shifts -1/4 width and dims cleanly.
     * - Pop: outgoing page scales down softly (`0.88f`) and slides right.
     */
    fun materialPageExit(
        forward: Boolean,
        reduceMotion: Boolean,
        speed: Float = 1f,
    ): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(ReducedMotionFadeMs))
        } else {
            val dur = MornyeMotion.scaledDurationMs(if (forward) 320 else 260, speed)
            if (forward) {
                slideOutHorizontally(tween(dur, easing = MaterialEmphasizedDecel)) { width ->
                    -(width / 4f).roundToInt().coerceAtMost(320)
                } + fadeOut(tween(dur, easing = MaterialEmphasizedAccel), targetAlpha = 0.40f)
            } else {
                slideOutHorizontally(tween(dur, easing = MaterialEmphasizedAccel)) { width ->
                    (width * 0.36f).roundToInt().coerceAtMost(480)
                } + scaleOut(tween(dur, easing = MaterialEmphasizedAccel), targetScale = 0.88f) +
                    fadeOut(tween(MornyeMotion.scaledDurationMs(220, speed), easing = MaterialEmphasizedAccel), targetAlpha = 0f)
            }
        }

    fun materialPageTransform(
        forward: Boolean,
        reduceMotion: Boolean,
        speed: Float = 1f,
    ): ContentTransform =
        materialPageEnter(forward, reduceMotion, speed) togetherWith materialPageExit(forward, reduceMotion, speed)

    /** Tab switch transform for Material mode: subtle 0.92 -> 1.0 zoom-fade. */
    fun materialTabTransform(reduceMotion: Boolean, speed: Float = 1f): ContentTransform =
        if (reduceMotion) {
            fadeIn(tween(ReducedMotionFadeMs)) togetherWith fadeOut(tween(ReducedMotionFadeMs))
        } else {
            val dur = MornyeMotion.scaledDurationMs(260, speed)
            (fadeIn(tween(dur, easing = MaterialEmphasizedDecel)) +
                scaleIn(tween(dur, easing = MaterialEmphasizedDecel), initialScale = 0.92f)) togetherWith
                (fadeOut(tween(MornyeMotion.scaledDurationMs(160, speed), easing = MaterialEmphasizedAccel)) +
                    scaleOut(tween(MornyeMotion.scaledDurationMs(160, speed), easing = MaterialEmphasizedAccel), targetScale = 0.96f))
        }

    /** Expressive panel swap for Material Player Artwork / Lyrics / Queue. */
    fun materialPanelTransform(reduceMotion: Boolean, speed: Float = 1f): ContentTransform =
        if (reduceMotion) {
            fadeIn(tween(ReducedMotionFadeMs)) togetherWith fadeOut(tween(ReducedMotionFadeMs))
        } else {
            val dur = MornyeMotion.scaledDurationMs(280, speed)
            (fadeIn(tween(dur, easing = MaterialEmphasizedDecel)) +
                scaleIn(tween(dur, easing = MaterialEmphasizedDecel), initialScale = 0.93f)) togetherWith
                fadeOut(tween(MornyeMotion.scaledDurationMs(150, speed), easing = MaterialEmphasizedAccel))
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
    fun <T> pressSpring(): SpringSpec<T> = MornyeMotion.fastSpring()

    /** Playful micro-bounce spring for active tab icons, heart likes, and badges. */
    fun <T> iosBouncySpring(): SpringSpec<T> = MornyeMotion.glassPressSpring()

    /** Crisp iOS / Mornye segmented-control thumb slide spring. */
    fun <T> iosSegmentedSpring(): SpringSpec<T> = MornyeMotion.carrySpring()

    /** Smooth iOS sheet / modal settle spring with zero overshoot jitter. */
    fun <T> iosSheetSpring(): SpringSpec<T> = MornyeMotion.standardSpring()

    /** Floating navigation bar liquid-glass selection puck spring. */
    fun <T> puckSpring(): SpringSpec<T> = MornyeMotion.carrySpring()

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
