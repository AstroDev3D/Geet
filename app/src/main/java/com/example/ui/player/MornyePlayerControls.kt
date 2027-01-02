package com.example.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.formatPearMs
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.MornyeMotion
import com.example.ui.utils.Motion
import kotlinx.coroutines.launch

/**
 * Replicates Mornye's `MornyePlaybackButton` (`mornye_playback_button.dart`):
 * - Soft circular press highlight disc (`color * 0.14f`) entering on `effectsFastSpring`
 *   and lingering out on `effectsSpring`.
 * - Icon scales to `0.95f` and dims to `0.72f` while pressed.
 * - Optional animated triple-triangle skip advance (`skipDirection != 0`) where one
 *   triangle enters from the trailing edge while the leading one shrinks away.
 * - Respects both [LocalReduceMotion] and [LocalAnimationSpeed].
 */
@Composable
fun MornyePlaybackButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    iconSize: Dp = 40.dp,
    touchSize: Dp = iconSize + 24.dp,
    skipDirection: Int = 0, // -1 backward, 0 normal, +1 forward
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val scope = rememberCoroutineScope()
    val latestOnClick by rememberUpdatedState(onClick)

    var pressed by remember { mutableStateOf(false) }
    val pressHighlight = remember { Animatable(0f) }
    val skipAnim = remember { Animatable(0f) }
    val stretchAnim = remember { Animatable(0f) }
    var skipQueued by remember { mutableStateOf(false) }

    val iconScale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.90f else 1f,
        animationSpec = if (reduceMotion) tween(0) else MornyeMotion.fastSpring(animSpeed),
        label = "mornyePbScale",
    )
    val iconAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.72f else 1f,
        animationSpec = MornyeMotion.effectsFastSpring(animSpeed),
        label = "mornyePbAlpha",
    )

    fun triggerSkip() {
        if (reduceMotion || skipDirection == 0) return
        if (skipAnim.isRunning) {
            skipQueued = true
            return
        }
        scope.launch {
            launch {
                stretchAnim.snapTo(0f)
                stretchAnim.animateTo(1f, tween(MornyeMotion.scaledDurationMs(370, animSpeed)))
                stretchAnim.snapTo(0f)
            }
            do {
                skipQueued = false
                skipAnim.snapTo(0f)
                skipAnim.animateTo(1f, MornyeMotion.fastSpring(animSpeed))
            } while (skipQueued)
            skipAnim.snapTo(0f)
        }
    }

    fun skipStretchFactor(t: Float): Float {
        if (t <= 0f || t >= 1f) return 1f
        val amount = if (t < 0.18f) 0.78f + 0.22f * (t / 0.18f) else 1f - (t - 0.18f) / 0.82f
        return 1f + 0.079f * amount.coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .size(touchSize)
            .clip(CircleShape)
            .drawBehind {
                drawCircle(color.copy(alpha = 0.14f * pressHighlight.value.coerceIn(0f, 1f)))
            }
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
                this.onClick(label = contentDescription) {
                    triggerSkip()
                    latestOnClick()
                    true
                }
            }
            .pointerInput(skipDirection, reduceMotion, animSpeed) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        scope.launch {
                            pressHighlight.animateTo(1f, tween(MornyeMotion.scaledDurationMs(230, animSpeed)))
                        }
                        val released = try {
                            tryAwaitRelease()
                        } finally {
                            pressed = false
                            scope.launch {
                                pressHighlight.animateTo(0f, tween(MornyeMotion.scaledDurationMs(500, animSpeed)))
                            }
                        }
                        if (released) {
                            triggerSkip()
                            latestOnClick()
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (skipDirection != 0) {
            MornyeSkipGlyph(
                progressProvider = { if (reduceMotion) 0f else skipAnim.value },
                forward = skipDirection > 0,
                color = color,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale * skipStretchFactor(stretchAnim.value)
                        alpha = iconAlpha
                    },
            )
        } else {
            AnimatedContent(
                targetState = icon,
                transitionSpec = {
                    (fadeIn(MornyeMotion.cupertinoEffects(animSpeed)) +
                        androidx.compose.animation.scaleIn(MornyeMotion.cupertinoReplace(animSpeed), initialScale = 0.82f)) togetherWith
                        (fadeOut(MornyeMotion.cupertinoEffectsFast(animSpeed)) +
                            androidx.compose.animation.scaleOut(MornyeMotion.cupertinoFast(animSpeed), targetScale = 0.82f))
                },
                label = "mornyePbIconSwap",
            ) { targetIcon ->
                Icon(
                    imageVector = targetIcon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                            alpha = iconAlpha
                        },
                )
            }
        }
    }
}

/**
 * Exact Canvas port of Mornye's `_skipGlyph`:
 * Three rounded play triangles — trailing grows in, center advances 0.5x, leading shrinks out.
 */
@Composable
private fun MornyeSkipGlyph(
    progressProvider: () -> Float,
    forward: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val trianglePath = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = progressProvider().coerceIn(0f, 1f)
        val triW = w * 0.44f
        val triH = h * 0.62f

        fun drawTriangle(centerXFrac: Float, scale: Float) {
            if (scale <= 0.01f) return
            val cx = (if (forward) centerXFrac else 1f - centerXFrac) * w
            val cy = h * 0.5f
            val hw = triW * 0.5f * scale
            val hh = triH * 0.5f * scale
            val dir = if (forward) 1f else -1f
            trianglePath.reset()
            trianglePath.moveTo(cx - hw * dir, cy - hh)
            trianglePath.lineTo(cx + hw * dir, cy)
            trianglePath.lineTo(cx - hw * dir, cy + hh)
            trianglePath.close()
            drawPath(path = trianglePath, color = color)
        }

        if (p <= 0.001f || p >= 0.999f) {
            drawTriangle(0.30f, 1f)
            drawTriangle(0.70f, 1f)
        } else {
            drawTriangle(0.30f, p)
            drawTriangle(0.30f + p * 0.40f, 1f)
            drawTriangle(0.70f, 1f - p)
        }
    }
}

/**
 * Replicates Mornye's `MornyePlayerFavoriteButton` (`mornye_player_favorite_button.dart`):
 * bare star glyph inside a Mornye circular press highlight disc.
 */
@Composable
fun MornyePlayerFavoriteButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    iconSize: Dp = 24.dp,
) {
    MornyePlaybackButton(
        icon = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
        color = color,
        iconSize = iconSize,
        touchSize = 44.dp,
        onClick = onClick,
        modifier = modifier,
    )
}

/**
 * Replicates Mornye's `MornyePlayerSlider` (`mornye_player_slider.dart`):
 * - Continuous thumb-free capsule track (`6dp` resting -> expands smoothly to `11dp` while dragged).
 * - Crisp white active span + subtle translucent inactive span (`White 0.22f`).
 * - Pure draw-phase animation with zero layout shifts during scrubbing.
 */
@Composable
fun MornyePlayerSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.22f),
    restHeight: Dp = 6.dp,
    activeHeight: Dp = 11.dp,
    contentDescriptionLabel: String? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    var widthPx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(value.coerceIn(0f, 1f)) }
    val latestChange by rememberUpdatedState(onValueChange)
    val latestFinish by rememberUpdatedState(onValueChangeFinished)

    val shown = if (dragging) dragValue else value.coerceIn(0f, 1f)
    val expandState = animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = if (reduceMotion) tween(Motion.ReducedMotionFadeMs) else MornyeMotion.glassPressSpring(animSpeed),
        label = "mornyeTrackExpand",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .semantics {
                contentDescription = contentDescriptionLabel ?: "Progress ${(shown * 100).toInt()} percent"
                progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f)
                setProgress { target ->
                    val clamped = target.coerceIn(0f, 1f)
                    dragValue = clamped
                    latestChange(clamped)
                    latestFinish(clamped)
                    true
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        val w = widthPx.coerceAtLeast(1f)
                        dragValue = (offset.x / w).coerceIn(0f, 1f)
                        latestChange(dragValue)
                    },
                    onDragEnd = {
                        dragging = false
                        latestFinish(dragValue)
                    },
                    onDragCancel = {
                        dragging = false
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val w = widthPx.coerceAtLeast(1f)
                        dragValue = (change.position.x / w).coerceIn(0f, 1f)
                        latestChange(dragValue)
                    },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = widthPx.coerceAtLeast(1f)
                    val v = (offset.x / w).coerceIn(0f, 1f)
                    dragValue = v
                    latestChange(v)
                    latestFinish(v)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val restPx = restHeight.toPx()
            val activePx = activeHeight.toPx()
            val trackH = restPx + (activePx - restPx) * expandState.value.coerceIn(0f, 1.3f)
            val top = (size.height - trackH) * 0.5f
            val r = CornerRadius(trackH * 0.5f, trackH * 0.5f)

            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(0f, top),
                size = Size(size.width, trackH),
                cornerRadius = r,
            )
            val fillW = size.width * shown
            if (fillW > 0.5f) {
                drawRoundRect(
                    color = if (dragging) Color.White else activeColor,
                    topLeft = Offset(0f, top),
                    size = Size(fillW, trackH),
                    cornerRadius = r,
                )
            }
        }
    }
}

private val MornyeClockEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Replicates Mornye's `MornyePlaybackTime` (`mornye_playback_time.dart`):
 * - Tabular numerals keep label width rock-steady.
 * - Individual digits roll vertically (`280ms` scaled by `LocalAnimationSpeed`)
 *   keyed from the seconds place so `9:59 -> 10:00` transitions cleanly.
 */
@Composable
fun MornyePlaybackTime(
    timeMs: Long,
    style: TextStyle,
    color: Color,
    remaining: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val safeMs = timeMs.coerceAtLeast(0L)
    val label = remember(safeMs, remaining) {
        val core = formatPearMs(safeMs)
        if (remaining) "-$core" else core
    }
    val tabularStyle = remember(style) {
        style.copy(fontFeatureSettings = "tnum")
    }

    if (reduceMotion) {
        Text(text = label, style = tabularStyle, color = color, modifier = modifier)
        return
    }

    val rollMs = MornyeMotion.scaledDurationMs(280, animSpeed)
    Row(
        modifier = modifier.clipToBounds(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        label.forEachIndexed { idx, ch ->
            // Key each slot from the right (seconds end) so widths stay anchored across 9:59 -> 10:00
            val slotKey = label.length - idx
            key(slotKey) {
                if (ch == ':' || ch == '-') {
                    Text(text = ch.toString(), style = tabularStyle, color = color)
                } else {
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            val up = !remaining
                            val enterOffset = if (up) 0.7f else -0.7f
                            val exitOffset = -enterOffset
                            (androidx.compose.animation.slideInVertically(
                                animationSpec = tween(rollMs, easing = MornyeClockEasing),
                                initialOffsetY = { (it * enterOffset).toInt() },
                            ) + fadeIn(tween(rollMs))) togetherWith
                                (androidx.compose.animation.slideOutVertically(
                                    animationSpec = tween(rollMs, easing = MornyeClockEasing),
                                    targetOffsetY = { (it * exitOffset).toInt() },
                                ) + fadeOut(tween(rollMs)))
                        },
                        label = "mornyeClockDigit_$slotKey",
                    ) { digit ->
                        Text(text = digit.toString(), style = tabularStyle, color = color)
                    }
                }
            }
        }
    }
}
