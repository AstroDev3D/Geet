package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import kotlin.math.roundToInt

/**
 * Zero-relayout, draw-phase scrubbing slider for the full music player.
 *
 * Adapted from BitChord's `ThinSlider` recomposition-isolation pattern:
 * - Track height stays fixed in layout; elastic expansion on touch runs exclusively in
 *   the GPU draw phase (`Canvas`), eliminating per-frame measure/layout jitter at 120fps.
 * - Active fill renders directly inside `Canvas` (no `fillMaxWidth(fraction)` relayouts).
 */
@Composable
fun PlayerSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White,
    accentGlowColor: Color = Color.White,
    trackTint: Color = Color.White,
) {
    var widthPx by remember { mutableFloatStateOf(0f) }
    var isScrubbing by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current

    val clampedValue = value.coerceIn(0f, 1f)

    // Animate 0..1 expansion factor purely in draw phase — zero relayouts!
    val expandFactor by animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0f,
        animationSpec = if (reduceMotion) tween(Motion.ReducedMotionFadeMs) else Motion.puckSpring(),
        label = "playerSliderExpand",
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0f,
        animationSpec = if (reduceMotion) tween(Motion.ReducedMotionFadeMs) else Motion.pressSpring(),
        label = "playerSliderThumbScale",
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .fillMaxWidth()
            .semantics {
                contentDescription = "Playback progress ${(clampedValue * 100).roundToInt()} percent"
                progressBarRangeInfo = ProgressBarRangeInfo(clampedValue, 0f..1f)
            }
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        isScrubbing = true
                        if (widthPx > 0f) {
                            onValueChange((offset.x / widthPx).coerceIn(0f, 1f))
                        }
                        tryAwaitRelease()
                        isScrubbing = false
                        onValueChangeFinished()
                    }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isScrubbing = true
                        if (widthPx > 0f) {
                            onValueChange((offset.x / widthPx).coerceIn(0f, 1f))
                        }
                    },
                    onDragEnd = {
                        isScrubbing = false
                        onValueChangeFinished()
                    },
                    onDragCancel = {
                        isScrubbing = false
                        onValueChangeFinished()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        if (widthPx > 0f) {
                            onValueChange((change.position.x / widthPx).coerceIn(0f, 1f))
                        }
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Pure draw-phase channel + active fill (zero layout invalidation per tick)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            val restH = 6.dp.toPx()
            val activeH = 12.dp.toPx()
            val h = restH + (activeH - restH) * expandFactor
            val top = (size.height - h) * 0.5f
            val corner = CornerRadius(h * 0.5f, h * 0.5f)

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        trackTint.copy(alpha = 0.19f + 0.05f * expandFactor),
                        trackTint.copy(alpha = 0.11f + 0.03f * expandFactor),
                    ),
                    startY = top,
                    endY = top + h,
                ),
                topLeft = Offset(0f, top),
                size = Size(size.width, h),
                cornerRadius = corner,
            )

            val fillWidth = (size.width * clampedValue).coerceIn(0f, size.width)
            if (fillWidth > 0.5f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            activeColor.copy(alpha = 0.82f + 0.12f * expandFactor),
                            if (expandFactor > 0.15f) accentGlowColor else activeColor.copy(alpha = 0.95f),
                        ),
                        startX = 0f,
                        endX = fillWidth.coerceAtLeast(1f),
                    ),
                    topLeft = Offset(0f, top),
                    size = Size(fillWidth, h),
                    cornerRadius = corner,
                )
            }
        }

        // Specular glass thumb rendered purely in graphicsLayer
        if (thumbScale > 0.01f && widthPx > 0f) {
            val thumbSizePx = with(density) { 18.dp.toPx() }
            val thumbX = (clampedValue * widthPx - thumbSizePx * 0.5f)
                .coerceIn(0f, (widthPx - thumbSizePx).coerceAtLeast(0f))
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbX.roundToInt(), 0) }
                    .size(18.dp)
                    .graphicsLayer {
                        scaleX = thumbScale
                        scaleY = thumbScale
                        alpha = thumbScale
                        shadowElevation = 8.dp.toPx()
                        shape = CircleShape
                        clip = true
                    }
                    .background(Color.White, CircleShape)
                    .border(1.dp, accentGlowColor.copy(alpha = 0.5f), CircleShape)
            )
        }
    }
}
