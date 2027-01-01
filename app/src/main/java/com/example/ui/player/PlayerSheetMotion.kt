package com.example.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Pure, deterministic morph curve math shared across container morph, artwork flight,
 * background reveal, and unit tests.
 */
object PlayerMorphMath {
    const val MORPH_ACTIVE_MIN = 0.005f
    const val MORPH_ACTIVE_MAX = 0.995f

    const val HAND_OVER = 0.18f

    fun isMorphInFlight(progress: Float): Boolean =
        progress > MORPH_ACTIVE_MIN && progress < MORPH_ACTIVE_MAX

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
     * Mornye `player_morph.dart` artwork curve: bottom edge stays compact until `grown^3`
     * near landing so the cover never awkwardly slices through the gliding title.
     */
    fun lerpArtworkRect(source: Rect, target: Rect, progress: Float): Rect {
        val p = progress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        val t = Motion.smoothStep(p)
        val grown = ((p - HAND_OVER) / (1f - HAND_OVER)).coerceIn(0f, 1f)
        val bottomT = grown * grown * grown
        val top = Motion.lerp(source.top, target.top, t)
        val baseBottom = Motion.lerp(source.bottom, target.bottom, t)
        val preLandingBottom = if (source.bottom > target.bottom) {
            minOf(baseBottom, (target.bottom - 18f).coerceAtLeast(target.top + 1f))
        } else {
            baseBottom
        }
        val delayedBottom = Motion.lerp(preLandingBottom, target.bottom, bottomT)
        val bottom = Motion.lerp(source.bottom, delayedBottom, t.coerceAtLeast(grown))
            .coerceAtLeast(top + 1f)
        val left = Motion.lerp(source.left, target.left, t)
        val right = Motion.lerp(source.right, target.right, t).coerceAtLeast(left + 1f)
        return Rect(
            left = left,
            top = top,
            right = right,
            bottom = bottom,
        )
    }

    fun backgroundRecedeScale(progress: Float): Float =
        Motion.lerp(1f, 0.94f, Motion.smoothStep(progress.coerceIn(0f, 1f)))

    fun containerProgress(progress: Float): Float =
        Motion.smoothStep(Motion.subProgress(progress, 0.0f, 0.88f))

    fun containerCornerRadiusPx(
        miniRadiusPx: Float,
        screenRadiusPx: Float,
        progress: Float,
    ): Float {
        val t = containerProgress(progress)
        return Motion.lerp(miniRadiusPx, screenRadiusPx, t).coerceAtLeast(0f)
    }

    fun miniContentAlpha(progress: Float): Float =
        1f - Motion.smoothStep(Motion.subProgress(progress, 0.04f, HAND_OVER + 0.08f))

    fun containerAlpha(progress: Float): Float =
        Motion.smoothStep(Motion.subProgress(progress, 0.04f, 0.36f))

    fun fullBackdropAlpha(progress: Float): Float =
        Motion.smoothStep(Motion.subProgress(progress, 0.06f, 0.72f))

    fun fullChromeAlpha(progress: Float): Float =
        Motion.smoothStep(Motion.subProgress(progress, 0.40f, 0.92f))

    fun morphOverlayAlpha(progress: Float): Float {
        val fadeInFromMini = Motion.smoothStep(Motion.subProgress(progress, 0.01f, 0.09f))
        val fadeOutIntoFull = 1f - Motion.smoothStep(Motion.subProgress(progress, 0.24f, 0.46f))
        return (fadeInFromMini * fadeOutIntoFull).coerceIn(0f, 1f)
    }

    fun fullChromeTranslationY(progress: Float, maxTravelPx: Float): Float {
        val t = fullChromeAlpha(progress)
        return (1f - t) * maxTravelPx
    }

    fun backgroundScrimAlpha(progress: Float): Float =
        0.52f * Motion.smoothStep(Motion.subProgress(progress, 0.0f, 0.72f))

    fun artworkCornerRadiusPx(
        miniRadiusPx: Float,
        fullRadiusPx: Float,
        progress: Float,
    ): Float = Motion.lerp(miniRadiusPx, fullRadiusPx, Motion.smoothStep(progress)).coerceAtLeast(0f)

    fun shouldSettleExpanded(
        currentProgress: Float,
        velocityY: Float,
        currentlyExpanded: Boolean,
    ): Boolean {
        if (velocityY < -750f) return true
        if (velocityY > 750f) return false
        val threshold = if (currentlyExpanded) 0.72f else 0.24f
        return currentProgress >= threshold
    }
}

/**
 * Gesture-driven player sheet state controlling the continuous `0f..1f` morph progress
 * between the docked Mini Player (`0f`) and the Full Screen Player (`1f`).
 *
 * Uses a single conflated [Channel] for drag updates (adapted from BitChord's
 * `NowPlayingScreen` gesture pipeline) so pointer moves never allocate coroutines
 * per frame or cause mid-drag jitter.
 */
@Stable
class PlayerSheetState(
    private val scope: CoroutineScope,
    initialExpanded: Boolean = false,
) {
    private val progressAnim = Animatable(if (initialExpanded) 1f else 0f)
    private val dragTargets = Channel<Float>(Channel.CONFLATED)

    @Volatile
    private var pendingProgress: Float = if (initialExpanded) 1f else 0f

    @Volatile
    internal var reduceMotion: Boolean = false

    private val dragPumpJob = scope.launch {
        for (target in dragTargets) {
            val newest = dragTargets.tryReceive().getOrNull() ?: target
            if (isDragging) {
                progressAnim.snapTo(newest.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f)
            }
        }
    }

    var isDragging by mutableStateOf(false)
        private set

    val progress: Float
        get() = progressAnim.value.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f

    val isExpanded: Boolean by derivedStateOf { progressAnim.value >= 0.995f }
    val isCollapsed: Boolean by derivedStateOf { progressAnim.value <= 0.005f }
    val isMorphing: Boolean by derivedStateOf { PlayerMorphMath.isMorphInFlight(progressAnim.value) }
    val isPlayerAboveBars: Boolean by derivedStateOf { progressAnim.value > 0.001f }

    private fun drainDragQueue() {
        while (dragTargets.tryReceive().isSuccess) {
            // discard queued drag snapshots before settling animation
        }
    }

    fun expandSoft(onFinished: (() -> Unit)? = null) {
        isDragging = false
        drainDragQueue()
        pendingProgress = 1f
        scope.launch {
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = if (reduceMotion) tween(Motion.ReducedMotionFadeMs)
                else androidx.compose.animation.core.spring(dampingRatio = 0.88f, stiffness = 150f),
            )
            pendingProgress = progressAnim.value
            onFinished?.invoke()
        }
    }

    fun collapseSoft(onFinished: (() -> Unit)? = null) {
        isDragging = false
        drainDragQueue()
        pendingProgress = 0f
        scope.launch {
            progressAnim.animateTo(
                targetValue = 0f,
                animationSpec = if (reduceMotion) tween(Motion.ReducedMotionFadeMs)
                else androidx.compose.animation.core.spring(dampingRatio = 1.0f, stiffness = 210f),
            )
            pendingProgress = progressAnim.value
            onFinished?.invoke()
        }
    }

    fun snapExpanded() {
        isDragging = false
        drainDragQueue()
        pendingProgress = 1f
        scope.launch { progressAnim.snapTo(1f) }
    }

    fun snapCollapsed() {
        isDragging = false
        drainDragQueue()
        pendingProgress = 0f
        scope.launch { progressAnim.snapTo(0f) }
    }

    fun onDragDelta(deltaY: Float, totalTravelPx: Float) {
        if (!deltaY.isFinite() || !totalTravelPx.isFinite() || totalTravelPx <= 1f) return
        if (!isDragging) {
            pendingProgress = progress
        }
        isDragging = true
        val deltaProgress = -deltaY / totalTravelPx
        val next = (pendingProgress + deltaProgress).coerceIn(0f, 1f)
        pendingProgress = next
        dragTargets.trySend(next)
    }

    fun onDragEnd(
        velocityY: Float,
        startedExpanded: Boolean,
        onSettledExpanded: () -> Unit,
        onSettledCollapsed: () -> Unit,
    ) {
        val settledFrom = if (isDragging) pendingProgress else progress
        val safeVel = if (velocityY.isFinite()) velocityY else 0f
        isDragging = false
        drainDragQueue()
        val expand = PlayerMorphMath.shouldSettleExpanded(
            currentProgress = settledFrom,
            velocityY = safeVel,
            currentlyExpanded = startedExpanded,
        )
        if (expand) {
            expandSoft(onFinished = onSettledExpanded)
        } else {
            collapseSoft(onFinished = onSettledCollapsed)
        }
    }

    fun close() {
        dragTargets.close()
        dragPumpJob.cancel()
    }
}

@Composable
fun rememberPlayerSheetState(initialExpanded: Boolean = false): PlayerSheetState {
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val state = remember(scope) {
        PlayerSheetState(scope = scope, initialExpanded = initialExpanded)
    }
    LaunchedEffect(state, reduceMotion) {
        state.reduceMotion = reduceMotion
    }
    DisposableEffect(state) {
        onDispose { state.close() }
    }
    return state
}
