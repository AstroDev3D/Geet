package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.MornyeMotion
import com.example.ui.utils.Motion
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Exact Mornye / iOS 27 horizontal slider replicated in Jetpack Compose:
 * - Track height `6dp`, thumb `37×24dp` pill, touch band `48dp`.
 * - While pressed or dragged, thumb swells smoothly on `MornyeMotion.glassPressSpring`
 *   (`heldGrowth = 0.55f`) and its white fill clears faster (`1 - lift * 1.35f`) to reveal
 *   a transparent refractive glass lens with exterior-only lift shadow and specular rim.
 * - Discrete sliders (`steps > 0`) draw stop dots (`1.5dp` radius when spaced cleanly)
 *   and glide between steps on `MornyeMotion.effectsFastSpring`.
 * - Zero relayouts during drag: 100% GPU draw-phase rendering.
 */
@Composable
fun MornyeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color? = null,
    centered: Boolean = false,
    contentDescriptionLabel: String? = null,
    showRestingThumb: Boolean = true,
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        val scheme = MaterialTheme.colorScheme
        androidx.compose.material3.Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = activeColor,
                activeTrackColor = activeColor,
                inactiveTrackColor = inactiveColor ?: scheme.secondaryContainer,
            ),
            modifier = modifier
                .fillMaxWidth()
                .semantics {
                    if (contentDescriptionLabel != null) contentDescription = contentDescriptionLabel
                },
        )
        return
    }
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val resolvedInactive = inactiveColor ?: if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.11f)
    }
    val activeStopColor = Color.White.copy(alpha = 0.6f)
    val inactiveStopColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)

    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val targetFraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val divisions = if (steps > 0) steps + 1 else 0
    val discrete = divisions > 0

    var widthPx by remember { mutableFloatStateOf(0f) }
    var isHeld by remember { mutableStateOf(false) }

    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)
    val latestRange by rememberUpdatedState(valueRange)
    val latestSpan by rememberUpdatedState(span)
    val latestDivisions by rememberUpdatedState(divisions)

    val posAnim = remember { Animatable(targetFraction) }
    LaunchedEffect(targetFraction, discrete, reduceMotion, animSpeed, isHeld) {
        if (discrete && !reduceMotion && !isHeld) {
            posAnim.animateTo(
                targetValue = targetFraction,
                animationSpec = MornyeMotion.effectsFastSpring(animSpeed),
            )
        } else {
            posAnim.snapTo(targetFraction)
        }
    }

    val holdLift by animateFloatAsState(
        targetValue = if (isHeld && enabled) 1f else 0f,
        animationSpec = if (reduceMotion) tween(Motion.ReducedMotionFadeMs) else MornyeMotion.glassPressSpring(animSpeed),
        label = "mornyeSliderLift",
    )

    fun fractionToValue(fraction: Float): Float {
        val f = fraction.coerceIn(0f, 1f)
        val snapped = if (latestDivisions > 0) {
            (f * latestDivisions).roundToInt().toFloat() / latestDivisions.toFloat()
        } else {
            f
        }
        return (latestRange.start + snapped * latestSpan).coerceIn(latestRange.start, latestRange.endInclusive)
    }

    fun xToFraction(x: Float, w: Float, insetPx: Float): Float {
        val usable = (w - 2f * insetPx).coerceAtLeast(1f)
        return ((x - insetPx) / usable).coerceIn(0f, 1f)
    }

    val thumbHalfBaseDp = 18.5.dp // thumbLength (37dp) / 2

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .semantics {
                val pct = (targetFraction * 100f).roundToInt()
                contentDescription = contentDescriptionLabel ?: "Slider $pct percent"
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    range = valueRange,
                    steps = steps.coerceAtLeast(0),
                )
            }
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(Unit) {
                            val insetPx = thumbHalfBaseDp.toPx()
                            detectTapGestures(
                                onPress = { offset ->
                                    isHeld = true
                                    if (widthPx > 0f) {
                                        val frac = xToFraction(offset.x, widthPx, insetPx)
                                        latestOnChange(fractionToValue(frac))
                                    }
                                    tryAwaitRelease()
                                    isHeld = false
                                    latestOnFinished?.invoke()
                                },
                            )
                        }
                        .pointerInput(Unit) {
                            val insetPx = thumbHalfBaseDp.toPx()
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    isHeld = true
                                    if (widthPx > 0f) {
                                        val frac = xToFraction(offset.x, widthPx, insetPx)
                                        latestOnChange(fractionToValue(frac))
                                    }
                                },
                                onDragEnd = {
                                    isHeld = false
                                    latestOnFinished?.invoke()
                                },
                                onDragCancel = {
                                    isHeld = false
                                    latestOnFinished?.invoke()
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    if (widthPx > 0f) {
                                        val frac = xToFraction(change.position.x, widthPx, insetPx)
                                        latestOnChange(fractionToValue(frac))
                                    }
                                },
                            )
                        }
                } else {
                    Modifier
                }
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cy = h * 0.5f

            val trackH = 6.dp.toPx()
            val trackTop = cy - trackH * 0.5f
            val trackRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f)
            val baseThumbW = 37.dp.toPx()
            val baseThumbH = 24.dp.toPx()
            val inset = if (showRestingThumb) baseThumbW * 0.5f else trackH * 0.5f
            val usableW = (w - 2f * inset).coerceAtLeast(1f)
            val stopOffset = if (discrete) trackH * 0.5f else 0f
            val effectiveUsable = (usableW - 2f * stopOffset).coerceAtLeast(1f)

            fun centerFor(frac: Float): Float = inset + stopOffset + frac.coerceIn(0f, 1f) * effectiveUsable

            val displayFrac = if (isHeld) targetFraction else posAnim.value
            val thumbCx = centerFor(displayFrac)

            // 1. Inactive track
            val trackGrow = if (!showRestingThumb) 1f + 0.85f * holdLift.coerceIn(0f, 1.2f) else 1f
            val drawTrackH = trackH * trackGrow
            val drawTrackTop = cy - drawTrackH * 0.5f
            val drawTrackRadius = CornerRadius(drawTrackH * 0.5f, drawTrackH * 0.5f)

            drawRoundRect(
                color = resolvedInactive,
                topLeft = Offset(0f, drawTrackTop),
                size = Size(w, drawTrackH),
                cornerRadius = drawTrackRadius,
            )

            // 2. Active track span
            val startX = if (centered) centerFor(0.5f) else 0f
            val lowX = minOf(startX, thumbCx)
            val highX = maxOf(startX, thumbCx)
            if (highX - lowX > 0.5f) {
                drawRoundRect(
                    color = if (enabled) activeColor else Color.Gray.copy(alpha = 0.55f),
                    topLeft = Offset(lowX, drawTrackTop),
                    size = Size(highX - lowX, drawTrackH),
                    cornerRadius = drawTrackRadius,
                )
            }

            // 3. Discrete stop indicators (Mornye rule: hide if tighter than 6 * stopRadius)
            if (discrete) {
                val stopRadius = trackH * 0.25f
                if (effectiveUsable / divisions >= 6f * stopRadius) {
                    for (i in 0..divisions) {
                        val sx = centerFor(i.toFloat() / divisions.toFloat())
                        drawCircle(
                            color = if (sx in lowX..highX) activeStopColor else inactiveStopColor,
                            radius = stopRadius,
                            center = Offset(sx, cy),
                        )
                    }
                }
            }

            // 4. Mornye liquid-glass thumb (white capsule -> swollen clear refractive lens when held)
            if (showRestingThumb || holdLift > 0.01f) {
                val liftClamped = holdLift.coerceIn(0f, 1f)
                val swell = 1f + 0.55f * holdLift.coerceAtLeast(0f)
                val baseScale = if (showRestingThumb) 1f else holdLift.coerceIn(0f, 1f)
                val tw = baseThumbW * swell * baseScale
                val th = baseThumbH * swell * baseScale
                val left = (thumbCx - tw * 0.5f).coerceIn(
                    -tw * 0.14f,
                    (w - tw * 0.86f).coerceAtLeast(0f),
                )
                val top = cy - th * 0.5f
                val cornerPx = th * 0.5f
                val thumbRR = RoundRect(
                    left = left,
                    top = top,
                    right = left + tw,
                    bottom = top + th,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )

                // White fill clears faster than the lens forms (1 - lift * 1.35)
                val fillAlpha = (1f - liftClamped * 1.35f).coerceIn(0f, 1f)
                val restingShadowAlpha = ((1f - liftClamped) * fillAlpha * 0.18f).coerceIn(0f, 0.18f)

                if (restingShadowAlpha > 0.005f) {
                    drawRoundRect(
                        color = Color.Black.copy(alpha = restingShadowAlpha),
                        topLeft = Offset(left, top + 2.dp.toPx()),
                        size = Size(tw, th),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                }

                // Exterior-only lifted glass shadow (Mornye even-odd mask)
                if (liftClamped > 0.02f) {
                    val shadowPath = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(left - 24.dp.toPx(), top - 24.dp.toPx(), left + tw + 24.dp.toPx(), top + th + 24.dp.toPx()))
                        addRoundRect(thumbRR)
                    }
                    clipPath(shadowPath) {
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.09f * liftClamped),
                            topLeft = Offset(left, top + 5.dp.toPx()),
                            size = Size(tw, th),
                            cornerRadius = CornerRadius(cornerPx + 1.dp.toPx(), cornerPx + 1.dp.toPx()),
                        )
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.05f * liftClamped),
                            topLeft = Offset(left, top + 8.dp.toPx()),
                            size = Size(tw, th),
                            cornerRadius = CornerRadius(cornerPx + 3.dp.toPx(), cornerPx + 3.dp.toPx()),
                        )
                    }
                }

                // Subtle transparent refractive sheen inside lifted lens
                if (liftClamped > 0.02f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.28f * liftClamped),
                                Color.White.copy(alpha = 0.05f * liftClamped),
                                Color.White.copy(alpha = 0.18f * liftClamped),
                            ),
                            startY = top,
                            endY = top + th,
                        ),
                        topLeft = Offset(left, top),
                        size = Size(tw, th),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                    // Magnification band accent glint over track center
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.20f * liftClamped),
                                Color.Transparent,
                            ),
                            startX = left,
                            endX = left + tw,
                        ),
                        topLeft = Offset(left, top + 1.dp.toPx()),
                        size = Size(tw, (th - 2.dp.toPx()).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                }

                // Resting opaque white fill
                if (fillAlpha > 0.005f) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = fillAlpha),
                        topLeft = Offset(left, top),
                        size = Size(tw, th),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                    )
                }

                // Dual specular glass rim when lifted (contact edge + inner specular catchlight)
                if (liftClamped > 0.02f) {
                    drawRoundRect(
                        color = Color.Black.copy(alpha = (if (isDark) 0.42f else 0.14f) * liftClamped),
                        topLeft = Offset(left, top),
                        size = Size(tw, th),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = 0.6.dp.toPx()),
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.85f * liftClamped),
                                Color.White.copy(alpha = 0.16f * liftClamped),
                                Color.White.copy(alpha = 0.56f * liftClamped),
                            ),
                            startY = top,
                            endY = top + th,
                        ),
                        topLeft = Offset(left + 0.8.dp.toPx(), top + 0.8.dp.toPx()),
                        size = Size((tw - 1.6.dp.toPx()).coerceAtLeast(1f), (th - 1.6.dp.toPx()).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius((cornerPx - 0.8.dp.toPx()).coerceAtLeast(0f)),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
        }
    }
}
