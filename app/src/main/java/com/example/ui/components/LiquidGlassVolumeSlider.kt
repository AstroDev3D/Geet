package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Liquid Glass interactive volume bar that expands smoothly on touch/drag with a
 * specular glass track, luminous progress fill, and accessible semantics.
 */
@Composable
fun LiquidGlassVolumeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White,
    trackTint: Color = Color.White
) {
    var widthPx by remember { mutableFloatStateOf(0f) }
    var isInteracting by remember { mutableStateOf(false) }

    val animatedBarHeight by animateDpAsState(
        targetValue = if (isInteracting) 13.dp else 7.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "volumeBarHeight"
    )

    val clampedValue = value.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(48.dp)
            .fillMaxWidth()
            .testTag("player_volume_slider")
            .semantics {
                contentDescription = "Volume ${(clampedValue * 100).toInt()} percent"
                progressBarRangeInfo = ProgressBarRangeInfo(clampedValue, 0f..1f)
            }
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        isInteracting = true
                        if (widthPx > 0f) {
                            onValueChange((offset.x / widthPx).coerceIn(0f, 1f))
                        }
                        tryAwaitRelease()
                        isInteracting = false
                    }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isInteracting = true
                        if (widthPx > 0f) {
                            onValueChange((offset.x / widthPx).coerceIn(0f, 1f))
                        }
                    },
                    onDragEnd = { isInteracting = false },
                    onDragCancel = { isInteracting = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        if (widthPx > 0f) {
                            onValueChange((change.position.x / widthPx).coerceIn(0f, 1f))
                        }
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Glass capsule track with specular top highlight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedBarHeight)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            trackTint.copy(alpha = 0.22f),
                            trackTint.copy(alpha = 0.12f)
                        )
                    )
                )
                .border(
                    width = 0.6.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = CircleShape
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
                                activeColor.copy(alpha = if (isInteracting) 0.90f else 0.78f),
                                activeColor.copy(alpha = if (isInteracting) 1.0f else 0.92f)
                            )
                        )
                    )
            )
        }
    }
}
