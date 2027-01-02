package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.example.ui.theme.isMaterialAppearance
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.MornyeMotion
import com.example.ui.utils.Motion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Port of Mornye v5.6.7 `AppSwitch` / `_MornyeSwitch` (`lib/widgets/app_switch.dart`):
 * - Thumb `37×24dp`, travel `22dp`, track `63×28dp` inside a `48dp` tall touch target.
 * - `200ms` lift delay keeps quick taps crisp white while holds/drags swell the thumb into
 *   a `58×38.33dp` (`+21 × +14.33dp`) transparent refractive glass lens (`1.38` index feel).
 * - Lift runs on `cupertinoEffectsFast`, settle on `cupertinoFast`, slide on `cupertinoSnappy`
 *   with release velocity handoff and haptic tick on crossing `0.5f`.
 * - Preserves Material 3 Expressive [Switch] with checkmark untouched in Material mode.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    checkedTrackColor: Color = MaterialTheme.colorScheme.primary,
) {
    val haptics = LocalHapticFeedback.current
    if (isMaterialAppearance) {
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            },
            enabled = enabled,
            thumbContent = if (checked) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize),
                    )
                }
            } else {
                null
            },
            modifier = modifier,
        )
        return
    }

    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val scope = rememberCoroutineScope()
    val latestChecked by rememberUpdatedState(checked)
    val latestOnChange by rememberUpdatedState(onCheckedChange)

    val thumbAnim = remember { Animatable(if (checked) 1f else 0f) }
    val liftAnim = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var liftJob by remember { mutableStateOf<Job?>(null) }
    val shadowPath = remember { Path() }

    LaunchedEffect(checked, reduceMotion, animSpeed, isDragging) {
        if (isDragging) return@LaunchedEffect
        val target = if (checked) 1f else 0f
        if (reduceMotion) {
            thumbAnim.snapTo(target)
        } else {
            thumbAnim.animateTo(
                targetValue = target,
                animationSpec = MornyeMotion.cupertinoSnappy(animSpeed),
            )
        }
    }

    val trackColor by animateColorAsState(
        targetValue = if (checked || thumbAnim.value >= 0.5f) checkedTrackColor else Color(0x52787880),
        animationSpec = if (reduceMotion) snap() else tween(Motion.AppearDurationMs),
        label = "cupertinoSwitchTrack",
    )

    Box(
        modifier = modifier
            .size(width = 63.dp, height = 48.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .semantics {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .pointerInput(enabled, reduceMotion, animSpeed) {
                if (!enabled) return@pointerInput
                val travelPx = 22.dp.toPx().coerceAtLeast(1f)
                val slopPx = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    val startValue = if (latestChecked) 1f else 0f
                    var crossedHalf = startValue >= 0.5f
                    var movedPastSlop = false
                    var cancelled = false

                    liftJob?.cancel()
                    if (!reduceMotion) {
                        liftJob = scope.launch {
                            delay(200L)
                            liftAnim.animateTo(1f, MornyeMotion.cupertinoEffectsFast(animSpeed))
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            tracker.addPosition(change.uptimeMillis, change.position)
                            val dx = change.position.x - down.position.x
                            if (!movedPastSlop && abs(dx) > slopPx) {
                                movedPastSlop = true
                                isDragging = true
                                liftJob?.cancel()
                                if (!reduceMotion) {
                                    scope.launch {
                                        liftAnim.animateTo(1f, MornyeMotion.cupertinoEffectsFast(animSpeed))
                                    }
                                }
                            }
                            if (movedPastSlop) {
                                change.consume()
                                val next = (startValue + dx / travelPx).coerceIn(0f, 1f)
                                val nowHalf = next >= 0.5f
                                if (nowHalf != crossedHalf) {
                                    crossedHalf = nowHalf
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                scope.launch { thumbAnim.snapTo(next) }
                            }
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                        }
                    } catch (_: Throwable) {
                        cancelled = true
                    } finally {
                        liftJob?.cancel()
                        isDragging = false
                        if (!reduceMotion) {
                            scope.launch {
                                liftAnim.animateTo(0f, MornyeMotion.cupertinoFast(animSpeed))
                            }
                        } else {
                            scope.launch { liftAnim.snapTo(0f) }
                        }
                    }

                    if (cancelled) return@awaitEachGesture
                    val velocity = (tracker.calculateVelocity().x / travelPx).coerceIn(-12f, 12f)
                    val targetChecked = if (movedPastSlop) thumbAnim.value >= 0.5f else !latestChecked
                    if (!movedPastSlop) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    latestOnChange(targetChecked)
                    if (!reduceMotion) {
                        scope.launch {
                            thumbAnim.animateTo(
                                targetValue = if (targetChecked) 1f else 0f,
                                initialVelocity = if (movedPastSlop) velocity else 0f,
                                animationSpec = MornyeMotion.cupertinoSnappy(animSpeed),
                            )
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 63.dp, height = 28.dp)
                .background(trackColor, CircleShape),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height * 0.5f
            val baseW = 37.dp.toPx()
            val baseH = 24.dp.toPx()
            val travelPx = 22.dp.toPx()
            val lift = liftAnim.value.coerceIn(0f, 1.25f)
            val liftClamped = lift.coerceIn(0f, 1f)

            // Exact Mornye v5.6.7 held size: 58 x 38.33dp (+21 x +43/3) around 37 x 24dp
            val w = baseW + 21.dp.toPx() * lift
            val h = baseH + (43f / 3f).dp.toPx() * lift
            val baseStartX = 2.dp.toPx() + travelPx * thumbAnim.value.coerceIn(-0.08f, 1.08f)
            val cx = baseStartX + baseW * 0.5f
            val left = cx - w * 0.5f
            val top = cy - h * 0.5f
            val r = h * 0.5f
            val rr = RoundRect(left, top, left + w, top + h, CornerRadius(r, r))

            val fillAlpha = (1f - liftClamped * 1.28f).coerceIn(0f, 1f)
            val restShadowAlpha = (1f - liftClamped) * fillAlpha * 0.18f
            if (restShadowAlpha > 0.005f) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = restShadowAlpha),
                    topLeft = Offset(left, top + 1.5.dp.toPx()),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(r, r),
                )
            }
            if (liftClamped > 0.02f) {
                shadowPath.reset()
                shadowPath.fillType = PathFillType.EvenOdd
                shadowPath.addRect(Rect(left - 18.dp.toPx(), top - 18.dp.toPx(), left + w + 18.dp.toPx(), top + h + 18.dp.toPx()))
                shadowPath.addRoundRect(rr)
                clipPath(shadowPath) {
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.10f * liftClamped),
                        topLeft = Offset(left, top + 4.dp.toPx()),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(r + 1.dp.toPx(), r + 1.dp.toPx()),
                    )
                }
                // High-index (1.38) refractive glass thumb body + specular catchlight
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f * liftClamped),
                            Color.White.copy(alpha = 0.06f * liftClamped),
                            Color.White.copy(alpha = 0.24f * liftClamped),
                        ),
                        startY = top,
                        endY = top + h,
                    ),
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(r, r),
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.85f * liftClamped),
                        0.5f to Color.White.copy(alpha = 0.12f * liftClamped),
                        1f to Color.White.copy(alpha = 0.55f * liftClamped),
                    ),
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            if (fillAlpha > 0.005f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = fillAlpha),
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(r, r),
                )
            }
        }
    }
}
