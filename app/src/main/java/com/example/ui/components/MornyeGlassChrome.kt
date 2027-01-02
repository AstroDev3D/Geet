package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.MornyeMotion
import com.example.ui.utils.Motion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Small tonal Beta tag matching Mornye's `BetaBadge` (6dp radius, 4.5:1+ contrast).
 */
@Composable
fun BetaBadge(
    label: String = "Beta",
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/**
 * Dual-stroke optical glass rim ported verbatim from Mornye v5.6.7 `_MornyeGlassRim`:
 * - Outer `0.5dp` contact edge inset `0.25dp` (`Black @ 0.50` dark / `0.16` light).
 * - Inner vertical 5-stop specular catchlight inset `0.8dp` (`0.6dp` normal, `1.0dp` emphasized),
 *   stops `[0, 0.14, 0.5, 0.86, 1]` scaled by [intensity].
 * - Set [skipContactWhenLens] when an optical lens already renders its own rim to avoid double strokes.
 */
fun Modifier.mornyeGlassRim(
    isDark: Boolean,
    cornerRadius: Dp = 28.dp,
    enabled: Boolean = true,
    intensity: Float = 1f,
    firstInGroup: Boolean = true,
    lastInGroup: Boolean = true,
    illuminated: Boolean = true,
    emphasized: Boolean = false,
    skipContactWhenLens: Boolean = false,
): Modifier = if (!enabled || intensity <= 0.005f) {
    this
} else {
    this.drawWithContent {
        drawContent()
        if (size.width <= 1f || size.height <= 1f) return@drawWithContent
        val r = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f)
        val topExpand = if (firstInGroup) 0f else -2.dp.toPx()
        val bottomExpand = if (lastInGroup) 0f else 2.dp.toPx()

        if (!skipContactWhenLens) {
            val contactInset = 0.25.dp.toPx()
            val contactW = 0.5.dp.toPx()
            drawRoundRect(
                color = Color.Black.copy(alpha = (if (isDark) 0.50f else 0.16f) * intensity.coerceIn(0f, 1f)),
                topLeft = Offset(contactInset, topExpand + contactInset),
                size = Size(
                    (size.width - contactInset * 2f).coerceAtLeast(0f),
                    (size.height - topExpand + bottomExpand - contactInset * 2f).coerceAtLeast(0f),
                ),
                cornerRadius = CornerRadius((r - contactInset).coerceAtLeast(0f)),
                style = Stroke(width = contactW),
            )
        }

        if (illuminated) {
            val innerInset = 0.8.dp.toPx()
            val innerW = (if (emphasized) 1.0.dp else 0.6.dp).toPx()
            val topColor = if (firstInGroup) Color(if (emphasized) 0x88FFFFFF.toInt() else 0x40FFFFFF) else Color.Transparent
            val upperColor = Color(if (emphasized) 0x26FFFFFF else 0x0DFFFFFF)
            val midColor = Color(0x0A000000)
            val lowerColor = Color(if (emphasized) 0x20FFFFFF else 0x0DFFFFFF)
            val bottomColor = if (lastInGroup) Color(if (emphasized) 0x55FFFFFF else 0x26FFFFFF) else Color.Transparent
            val s = intensity.coerceIn(0f, 1f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0f to topColor.copy(alpha = topColor.alpha * s),
                    0.14f to upperColor.copy(alpha = upperColor.alpha * s),
                    0.50f to midColor.copy(alpha = midColor.alpha * s),
                    0.86f to lowerColor.copy(alpha = lowerColor.alpha * s),
                    1.0f to bottomColor.copy(alpha = bottomColor.alpha * s),
                ),
                topLeft = Offset(innerInset, topExpand + innerInset),
                size = Size(
                    (size.width - innerInset * 2f).coerceAtLeast(0f),
                    (size.height - topExpand + bottomExpand - innerInset * 2f).coerceAtLeast(0f),
                ),
                cornerRadius = CornerRadius((r - innerInset).coerceAtLeast(0f)),
                style = Stroke(width = innerW),
            )
        }
    }
}

/**
 * Port of Mornye v5.6.7 `MornyeFilterChip` (`lib/widgets/mornye_chrome.dart`):
 * capsule chip with `cupertinoControlFill` at rest, `primary @ 0.12` when selected, and `cupertinoGlassPress`.
 */
@Composable
fun CupertinoFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val bg = if (selected) {
        scheme.primary.copy(alpha = 0.12f)
    } else {
        com.example.ui.theme.cupertinoControlFill(scheme.onSurface, isDark, enabled)
    }
    androidx.compose.foundation.layout.Row(
        modifier = modifier
            .cupertinoGlassPress(radius = 24.dp, enabled = enabled)
            .clip(CircleShape)
            .background(bg)
            .cupertinoTouchInk(enabled = enabled)
            .let { mod ->
                if (enabled) {
                    mod.then(
                        Modifier.pointerInput(onClick) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val up = waitForUpOrCancellation()
                                if (up != null && up.id == down.id) onClick()
                            }
                        }
                    )
                } else mod
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) scheme.primary else scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Mornye velocity-carrying segmented control replicating `MornyeSelectionPill`:
 * - `carrySpring` (480ms, 15% bounce) with release velocity handoff.
 * - Lens stays lifted during press, drag, AND travel until within 0.18 slots of target.
 * - Swells `+28% W / +34% H` while held (`fastSpring`).
 */
@Composable
fun MornyeSegmentedControl(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
    enabled: Boolean = true,
) {
    if (labels.isEmpty()) return
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val count = labels.size
    val safeSelected = selectedIndex.coerceIn(0, count - 1)
    val latestOnSelected by rememberUpdatedState(onSelected)

    val slotAnim = remember { Animatable(safeSelected.toFloat()) }
    var isPressed by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var hoveredIndex by remember { mutableIntStateOf(safeSelected) }
    var landed by remember { mutableStateOf(true) }

    LaunchedEffect(safeSelected, reduceMotion, animSpeed, isDragging) {
        if (!isDragging) {
            if (reduceMotion) {
                slotAnim.snapTo(safeSelected.toFloat())
                landed = true
            } else {
                landed = false
                slotAnim.animateTo(
                    targetValue = safeSelected.toFloat(),
                    animationSpec = MornyeMotion.carrySpring(animSpeed),
                ) {
                    if (abs(value - safeSelected.toFloat()) <= 0.18f) landed = true
                }
                landed = true
            }
        }
    }

    val lifted = (isPressed || isDragging || !landed) && !reduceMotion && enabled
    val lensLift by animateFloatAsState(
        targetValue = if (lifted) 1f else 0f,
        animationSpec = if (reduceMotion) tween(Motion.ReducedMotionFadeMs) else MornyeMotion.fastSpring(animSpeed),
        label = "mornyeSegmentLift",
    )

    val trackBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.07f)
    val pillBg = if (isDark) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f) else Color.White

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                val p = lensLift.coerceIn(0f, 1.15f)
                scaleX = 1f + 0.015f * p
                scaleY = 1f + 0.035f * p
            }
            .clip(CircleShape)
            .background(trackBg)
            .padding(3.dp),
    ) {
        val itemWidth = maxWidth / count
        val itemPx = with(density) { itemWidth.toPx() }.coerceAtLeast(1f)
        val totalPx = itemPx * count

        fun idxAt(x: Float) = (x / itemPx).toInt().coerceIn(0, count - 1)

        Box(
            Modifier
                .fillMaxSize()
                .then(
                    if (enabled) {
                        Modifier.pointerInput(count, itemPx) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                try {
                                    isPressed = true
                                    val startIdx = idxAt(down.position.x)
                                    hoveredIndex = startIdx
                                    val tracker = VelocityTracker()
                                    tracker.addPosition(down.uptimeMillis, down.position)

                                    val slop = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                                        change.consume()
                                    }
                                    if (slop == null) {
                                        val release = currentEvent.changes.firstOrNull { it.id == down.id }
                                        if (release != null && !release.pressed && !release.isConsumed) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            latestOnSelected(startIdx)
                                        }
                                        return@awaitEachGesture
                                    }
                                    isDragging = true
                                    drag(down.id) { change ->
                                        change.consume()
                                        tracker.addPosition(change.uptimeMillis, change.position)
                                        val x = change.position.x.coerceIn(itemPx * 0.5f, totalPx - itemPx * 0.5f)
                                        val slot = ((x / itemPx) - 0.5f).coerceIn(0f, (count - 1).toFloat())
                                        scope.launch { slotAnim.snapTo(slot) }
                                        val idx = idxAt(x)
                                        if (idx != hoveredIndex) {
                                            hoveredIndex = idx
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    val vxSlotsPerSec = (tracker.calculateVelocity().x / itemPx).coerceIn(-8f, 8f)
                                    val target = hoveredIndex.coerceIn(0, count - 1)
                                    isDragging = false
                                    isPressed = false
                                    latestOnSelected(target)
                                    if (!reduceMotion) {
                                        scope.launch {
                                            landed = false
                                            slotAnim.animateTo(
                                                targetValue = target.toFloat(),
                                                initialVelocity = vxSlotsPerSec,
                                                animationSpec = MornyeMotion.carrySpring(animSpeed),
                                            ) {
                                                if (abs(value - target.toFloat()) <= 0.18f) landed = true
                                            }
                                            landed = true
                                        }
                                    }
                                } finally {
                                    isDragging = false
                                    isPressed = false
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                ),
        ) {
            // Sliding pill (swells +28% W / +34% H into a refractive glass lens during press/drag/carry)
            val pillX = (slotAnim.value.coerceIn(0f, (count - 1).toFloat()) * itemPx).roundToInt()
            Box(
                Modifier
                    .offset { IntOffset(pillX, 0) }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = 1f + 0.28f * lensLift
                        scaleY = 1f + 0.34f * lensLift
                    }
                    .shadow(
                        elevation = (if (isDark) 6f else 4f).dp * (0.5f + 0.5f * lensLift),
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.22f),
                        spotColor = Color.Black.copy(alpha = 0.22f),
                    )
                    .clip(CircleShape)
                    .background(pillBg.copy(alpha = if (isDark) (0.12f + 0.14f * lensLift) else (1f - 0.12f * lensLift)))
                    .border(
                        width = (0.5f + 0.4f * lensLift).dp,
                        color = Color.White.copy(alpha = if (isDark) 0.25f + 0.35f * lensLift else 0.7f),
                        shape = CircleShape,
                    ),
            )

            Row(Modifier.fillMaxSize()) {
                labels.forEachIndexed { idx, label ->
                    val dist = abs(slotAnim.value - idx)
                    val activeWeight = (1f - dist).coerceIn(0f, 1f)
                    val textColor = androidx.compose.ui.graphics.lerp(
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        MaterialTheme.colorScheme.onSurface,
                        activeWeight,
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = if (activeWeight > 0.5f) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
