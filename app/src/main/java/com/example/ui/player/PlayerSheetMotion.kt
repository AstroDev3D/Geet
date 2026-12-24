package com.example.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import com.example.ui.utils.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Pure, deterministic morph curve math shared across container morph, artwork flight,
 * background reveal, and unit tests.
 */
object PlayerMorphMath {
    /** Progress window where the single flying artwork layer replaces inline mini & full art. */
    const val MORPH_ACTIVE_MIN = 0.005f
    const val MORPH_ACTIVE_MAX = 0.995f

    fun isMorphInFlight(progress: Float): Boolean =
        progress > MORPH_ACTIVE_MIN && progress < MORPH_ACTIVE_MAX

    /** Smoothly interpolates a rectangle between [source] (mini) and [target] (full). */
    fun lerpRect(source: Rect, target: Rect, progress: Float): Rect {
        val t = Motion.smoothStep(progress)
        return Rect(
            left = Motion.lerp(source.left, target.left, t),
            top = Motion.lerp(source.top, target.top, t),
            right = Motion.lerp(source.right, target.right, t),
            bottom = Motion.lerp(source.bottom, target.bottom, t),
        )
    }

    /**
     * Container bounds expand slightly faster than artwork lands so the full player's
     * deep-blurred canvas opens underneath the flying album cover.
     */
    fun containerProgress(progress: Float): Float =
        Motion.smoothStep(Motion.subProgress(progress, 0.0f, 0.88f))

    /** Corner radius morphs from pill radius (26.dp) to device bezel corner radius. */
    fun containerCornerRadiusPx(
        miniRadiusPx: Float,
        screenRadiusPx: Float,
        progress: Float,
    ): Float {
        val t = containerProgress(progress)
        return Motion.lerp(miniRadiusPx, screenRadiusPx, t).coerceAtLeast(0f)
    }

    /** Mini-player text/controls fade cleanly out in the first 28% of expansion. */
    fun miniContentAlpha(progress: Float): Float =
        1f - Motion.smoothStep(Motion.subProgress(progress, 0.0f, 0.28f))

    /** Full-player ambient backdrop crossfades in across 8%..68% of expansion. */
    fun fullBackdropAlpha(progress: Float): Float =
        Motion.smoothStep(Motion.subProgress(progress, 0.08f, 0.68f))

    /** Full-player title, scrubber, and transport controls settle smoothly in 42%..94%. */
    fun fullChromeAlpha(progress: Float): Float =
        Motion.smoothStep(Motion.subProgress(progress, 0.42f, 0.94f))

    /** Subtle upward entrance translation (in px) for full-player controls as they settle. */
    fun fullChromeTranslationY(progress: Float, maxTravelPx: Float): Float {
        val t = fullChromeAlpha(progress)
        return (1f - t) * maxTravelPx
    }

    /** Scrim alpha dimming the underlying library screen behind the expanding container. */
    fun backgroundScrimAlpha(progress: Float): Float =
        0.52f * Motion.smoothStep(Motion.subProgress(progress, 0.0f, 0.72f))

    /** Artwork corner radius morphs continuously from 13.dp (mini) to 24.dp (full). */
    fun artworkCornerRadiusPx(
        miniRadiusPx: Float,
        fullRadiusPx: Float,
        progress: Float,
    ): Float = Motion.lerp(miniRadiusPx, fullRadiusPx, Motion.smoothStep(progress)).coerceAtLeast(0f)

    /** Determines whether a released vertical drag should snap expanded or collapsed. */
    fun shouldSettleExpanded(
        currentProgress: Float,
        velocityY: Float,
        currentlyExpanded: Boolean,
    ): Boolean {
        // Negative velocityY = swiping upward (expand); positive = swiping downward (collapse)
        if (velocityY < -750f) return true
        if (velocityY > 750f) return false
        val threshold = if (currentlyExpanded) 0.72f else 0.24f
        return currentProgress >= threshold
    }
}

/**
 * BeatWave-style gesture-driven player sheet state controlling the continuous `0f..1f`
 * morph progress between the docked Mini Player (`0f`) and the Full Screen Player (`1f`).
 */
@Stable
class PlayerSheetState(
    private val scope: CoroutineScope,
    initialExpanded: Boolean = false,
) {
    private val progressAnim = Animatable(if (initialExpanded) 1f else 0f)

    /** True while the user's finger is actively scrubbing the expand/collapse gesture. */
    var isDragging by mutableStateOf(false)
        private set

    /** Master morph progress in `[0f..1f]` (0f = docked Mini Player, 1f = Full Player). */
    val progress: Float
        get() = progressAnim.value.coerceIn(0f, 1f)

    val isExpanded: Boolean by derivedStateOf { progressAnim.value >= 0.995f }
    val isCollapsed: Boolean by derivedStateOf { progressAnim.value <= 0.005f }
    val isMorphing: Boolean by derivedStateOf { PlayerMorphMath.isMorphInFlight(progressAnim.value) }

    /** True whenever the full player container should be mounted above the floating nav bar. */
    val isPlayerAboveBars: Boolean by derivedStateOf { progressAnim.value > 0.001f }

    fun expandSoft(onFinished: (() -> Unit)? = null) {
        isDragging = false
        scope.launch {
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = Motion.playerMorphSpring(),
            )
            onFinished?.invoke()
        }
    }

    fun collapseSoft(onFinished: (() -> Unit)? = null) {
        isDragging = false
        scope.launch {
            progressAnim.animateTo(
                targetValue = 0f,
                animationSpec = Motion.playerMorphSpring(),
            )
            onFinished?.invoke()
        }
    }

    fun snapExpanded() {
        isDragging = false
        scope.launch { progressAnim.snapTo(1f) }
    }

    fun snapCollapsed() {
        isDragging = false
        scope.launch { progressAnim.snapTo(0f) }
    }

    /**
     * Scrubs morph progress directly from vertical pointer delta (negative deltaY = up = expand,
     * positive deltaY = down = collapse).
     */
    fun onDragDelta(deltaY: Float, totalTravelPx: Float) {
        if (totalTravelPx <= 1f) return
        isDragging = true
        val deltaProgress = -deltaY / totalTravelPx
        val next = (progressAnim.value + deltaProgress).coerceIn(0f, 1f)
        scope.launch { progressAnim.snapTo(next) }
    }

    /** Settles the sheet cleanly with spring physics after a vertical drag ends. */
    fun onDragEnd(
        velocityY: Float,
        startedExpanded: Boolean,
        onSettledExpanded: () -> Unit,
        onSettledCollapsed: () -> Unit,
    ) {
        isDragging = false
        val expand = PlayerMorphMath.shouldSettleExpanded(
            currentProgress = progressAnim.value,
            velocityY = velocityY,
            currentlyExpanded = startedExpanded,
        )
        if (expand) {
            expandSoft(onFinished = onSettledExpanded)
        } else {
            collapseSoft(onFinished = onSettledCollapsed)
        }
    }
}

@Composable
fun rememberPlayerSheetState(initialExpanded: Boolean = false): PlayerSheetState {
    val scope = rememberCoroutineScope()
    return remember(scope) {
        PlayerSheetState(scope = scope, initialExpanded = initialExpanded)
    }
}
