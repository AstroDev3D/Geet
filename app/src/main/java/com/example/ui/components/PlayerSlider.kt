package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.draw.clip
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
import com.example.ui.utils.Motion
import kotlin.math.roundToInt

/**
 * BeatWave Liquid Glass scrubbing slider for the full music player.
 *
 * Features Apple Music / BeatWave elastic expansion when touched or scrubbed:
 * - Rests as a sleek 6.dp frosted glass channel with a luminous white fill.
 * - Expands fluidly to 13.dp on touch/drag with a glowing specular pill thumb
 *   so seeking feels direct, tactile, and completely jitter-free.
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

    val clampedValue = value.coerceIn(0f, 1f)

    val trackHeight by animateDpAsState(
        targetValue = if (isScrubbing) 13.dp else 6.5.dp,
        animationSpec = Motion.puckSpring(),
        label = "playerSliderHeight",
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0f,
        animationSpec = Motion.pressSpring(),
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
        // Frosted glass track channel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            trackTint.copy(alpha = if (isScrubbing) 0.24f else 0.19f),
                            trackTint.copy(alpha = if (isScrubbing) 0.14f else 0.11f),
                        )
                    )
                )
                .border(
                    width = 0.6.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isScrubbing) 0.36f else 0.22f),
                            Color.White.copy(alpha = 0.06f),
                        )
                    ),
                    shape = CircleShape,
                )
        ) {
            // Active luminous glass fill
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clampedValue)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                activeColor.copy(alpha = if (isScrubbing) 0.92f else 0.80f),
                                if (isScrubbing) accentGlowColor else activeColor.copy(alpha = 0.95f),
                            )
                        )
                    )
            )
        }

        // Specular glass thumb that emerges cleanly while scrubbing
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
