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
 * Dual-stroke optical glass rim adapted from Mornye's `_MornyeGlassRim`:
 * outer 0.5dp contact edge (dark in both themes) + inner 0.6dp vertical specular catchlight.
 */
fun Modifier.mornyeGlassRim(
    isDark: Boolean,
    cornerRadius: Dp = 28.dp,
    enabled: Boolean = true,
    intensity: Float = 1f,
): Modifier = if (!enabled) {
    this
} else {
    this.drawWithContent {
        drawContent()
        val r = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) * 0.5f)
        val outerStroke = 0.5.dp.toPx()
        val innerStroke = 0.7.dp.toPx()
        val inset = outerStroke + innerStroke * 0.5f

        // Outer contact edge
        drawRoundRect(
            color = Color.Black.copy(alpha = (if (isDark) 0.50f else 0.16f) * intensity),
            topLeft = Offset(outerStroke * 0.5f, outerStroke * 0.5f),
            size = Size(
                (size.width - outerStroke).coerceAtLeast(0f),
                (size.height - outerStroke).coerceAtLeast(0f),
            ),
            cornerRadius = CornerRadius((r - outerStroke * 0.5f).coerceAtLeast(0f)),
            style = Stroke(width = outerStroke),
        )
        // Inner vertical specular rim
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = (if (isDark) 0.30f else 0.85f) * intensity),
                    Color.Black.copy(alpha = (if (isDark) 0.04f else 0.03f) * intensity),
                    Color.White.copy(alpha = (if (isDark) 0.18f else 0.55f) * intensity),
                ),
            ),
            topLeft = Offset(inset, inset),
            size = Size(
                (size.width - inset * 2f).coerceAtLeast(0f),
                (size.height - inset * 2f).coerceAtLeast(0f),
            ),
            cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
            style = Stroke(width = innerStroke),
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
    val pillBg = if (isDark) Color.White.copy(alpha = 0.22f) else Color.White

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
            // Sliding pill (swells into a refractive glass lens during press/drag/carry)
            val pillX = (slotAnim.value.coerceIn(0f, (count - 1).toFloat()) * itemPx).roundToInt()
            Box(
                Modifier
                    .offset { IntOffset(pillX, 0) }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = 1f + 0.10f * lensLift
                        scaleY = 1f + 0.14f * lensLift
                    }
                    .shadow(
                        elevation = (if (isDark) 6f else 4f).dp * (0.5f + 0.5f * lensLift),
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.22f),
                        spotColor = Color.Black.copy(alpha = 0.22f),
                    )
                    .clip(CircleShape)
                    .background(pillBg.copy(alpha = if (isDark) 0.24f + 0.08f * lensLift else 1f - 0.12f * lensLift))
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
