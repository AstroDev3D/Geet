package com.example.ui.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.utils.LocalReduceMotion
import kotlinx.coroutines.flow.first
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Superellipse pill shape adapted directly from BitChord's `SquirclePillShape`.
 */
class SquirclePillShape(val exponent: Float = SQUIRCLE_PILL_EXPONENT) :
    CornerBasedShape(CornerSize(50), CornerSize(50), CornerSize(50), CornerSize(50)) {

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ): CornerBasedShape = SquirclePillShape(exponent)

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ): Outline {
        val r = size.minDimension / 2f
        if (r <= 0f) return Outline.Rectangle(size.toRect())
        val w = size.width
        val h = size.height
        val path = Path()
        path.moveTo(r, 0f)
        path.lineTo(w - r, 0f)
        path.quarter(w - r, r, 1f, -1f, r, towardEdge = false)
        path.lineTo(w, h - r)
        path.quarter(w - r, h - r, 1f, 1f, r, towardEdge = true)
        path.lineTo(r, h)
        path.quarter(r, h - r, -1f, 1f, r, towardEdge = false)
        path.lineTo(0f, r)
        path.quarter(r, r, -1f, -1f, r, towardEdge = true)
        path.close()
        return Outline.Generic(path)
    }

    private fun Path.quarter(cx: Float, cy: Float, sx: Float, sy: Float, r: Float, towardEdge: Boolean) {
        val power = 2f / exponent
        for (i in 1..QUARTER_STEPS) {
            val step = if (towardEdge) i else QUARTER_STEPS - i
            val t = step * (Math.PI / 2) / QUARTER_STEPS
            val x = cos(t).toFloat().coerceAtLeast(0f).pow(power)
            val y = sin(t).toFloat().coerceAtLeast(0f).pow(power)
            lineTo(cx + sx * r * x, cy + sy * r * y)
        }
    }

    override fun equals(other: Any?): Boolean = other is SquirclePillShape && other.exponent == exponent
    override fun hashCode(): Int = exponent.hashCode()
    override fun toString(): String = "SquirclePillShape(exponent = $exponent)"
}

const val SQUIRCLE_PILL_EXPONENT = 2.1f
private const val QUARTER_STEPS = 32

/**
 * Animated sliding squircle segmented control ported directly from BitChord's `PillSegmentedControl`:
 * - Segments share evenly when labels fit, split leftover space naturally, or scroll with edge fades.
 * - Selected pill slides with `spring(0.8f, StiffnessMediumLow)` in the layout phase (zero recomposition!).
 * - Respects [LocalReduceMotion] and fires subtle `TextHandleMove` haptic ticks.
 */
@Composable
fun BitChordSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabled: Set<Int> = emptySet(),
    tagForIndex: ((Int) -> String)? = null,
) {
    if (options.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
    val measurer = rememberTextMeasurer()
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val scheme = MaterialTheme.colorScheme
    val light = scheme.surface.luminance() > 0.5f
    val trackColor = if (isMaterial) scheme.surfaceContainerHigh else TRACK_FILL.copy(alpha = if (light) LIGHT_TRACK_ALPHA else DARK_TRACK_ALPHA)
    val pillColor = if (isMaterial) scheme.secondaryContainer else if (light) Color.White else DARK_PILL
    val labelColor = if (isMaterial) scheme.onSecondaryContainer else if (light) Color.Black else Color.White
    val reduceMotion = LocalReduceMotion.current
    val selected = selectedIndex.takeIf { it in options.indices }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(TrackShape)
            .background(trackColor),
    ) {
        val inset = with(density) { TRACK_PADDING.toPx() }
        val labelPadding = with(density) { LABEL_PADDING.toPx() }
        val viewport = constraints.maxWidth.toFloat()
        val room = (viewport - inset * 2f).coerceAtLeast(1f)
        val natural = remember(options, style, measurer, density) {
            options.map { label ->
                measurer.measure(label, style, maxLines = 1, softWrap = false).size.width + labelPadding * 2f
            }
        }
        val needed = natural.sum()
        val scrolls = needed > room
        val widths = when {
            scrolls -> natural
            natural.max() * options.size <= room -> List(options.size) { room / options.size }
            else -> natural.map { it + (room - needed) / options.size }
        }
        val starts = widths.runningFold(inset) { start, width -> start + width }
        val contentWidth = if (scrolls) needed + inset * 2f else viewport

        val motion: AnimationSpec<Float> = if (reduceMotion) snap() else spring(PILL_DAMPING, Spring.StiffnessMediumLow)
        val pillStart by animateFloatAsState(selected?.let(starts::get) ?: 0f, motion, label = "bcSegStart")
        val pillWidth by animateFloatAsState(selected?.let(widths::get) ?: 0f, motion, label = "bcSegWidth")

        val scroll = rememberScrollState()
        val placed = remember { booleanArrayOf(false) }
        LaunchedEffect(selected, natural, viewport) {
            if (!scrolls || selected == null) return@LaunchedEffect
            val max = kotlinx.coroutines.withTimeoutOrNull(300L) {
                snapshotFlow { scroll.maxValue }.first { it > 0 }
            } ?: return@LaunchedEffect
            val centred = (starts[selected] + widths[selected] / 2f - viewport / 2f).roundToInt().coerceIn(0, max)
            if (placed[0] && !reduceMotion) scroll.animateScrollTo(centred) else scroll.scrollTo(centred)
            placed[0] = true
        }

        Box(
            Modifier
                .fillMaxWidth()
                .then(
                    if (scrolls) {
                        val fadePx = with(density) { EDGE_FADE.toPx() }
                        Modifier
                            .horizontalEdgeFades(
                                edge = EDGE_FADE,
                                startFraction = { (scroll.value / fadePx).coerceIn(0f, 1f) },
                                endFraction = { ((scroll.maxValue - scroll.value) / fadePx).coerceIn(0f, 1f) },
                            )
                            .horizontalScroll(scroll)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Box(
                Modifier
                    .width(with(density) { contentWidth.toDp() })
                    .padding(vertical = TRACK_PADDING),
            ) {
                if (selected != null) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .layout { measurable, constraints ->
                                val width = pillWidth.roundToInt().coerceAtLeast(0)
                                val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                                layout(constraints.maxWidth, constraints.maxHeight) {
                                    placeable.place(pillStart.roundToInt(), 0)
                                }
                            }
                            .clip(PillShape)
                            .background(pillColor),
                    )
                }
                options.forEachIndexed { index, label ->
                    val segTag = tagForIndex?.invoke(index)
                    Box(
                        modifier = Modifier
                            .atX(starts[index])
                            .width(with(density) { widths[index].toDp() })
                            .then(if (segTag != null) Modifier.testTag(segTag) else Modifier)
                            .clickable(
                                enabled = enabled && index !in disabled,
                                interactionSource = null,
                                indication = null,
                            ) {
                                if (index != selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            }
                            .padding(vertical = LABEL_VERTICAL_PADDING),
                        contentAlignment = Alignment.Center,
                    ) {
                        val targetAlpha = when {
                            index in disabled -> DISABLED_LABEL_ALPHA
                            index == selected -> 1f
                            else -> 0.68f
                        }
                        val labelAlpha by animateFloatAsState(
                            targetValue = targetAlpha,
                            animationSpec = if (reduceMotion) snap() else spring(PILL_DAMPING, Spring.StiffnessMediumLow),
                            label = "bcSegAlpha",
                        )
                        Text(
                            text = label,
                            style = style,
                            color = labelColor.copy(alpha = labelAlpha),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.atX(x: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) { placeable.place(IntOffset(x.roundToInt(), 0)) }
}

private fun Modifier.horizontalEdgeFades(
    edge: Dp,
    startFraction: () -> Float,
    endFraction: () -> Float,
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val fadePx = edge.toPx()
        val sf = startFraction()
        if (sf > 0.01f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                    startX = 0f,
                    endX = fadePx * sf,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
        val ef = endFraction()
        if (ef > 0.01f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startX = size.width - fadePx * ef,
                    endX = size.width,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    }

private val TrackShape = SquirclePillShape()
private val PillShape = SquirclePillShape()
private val TRACK_FILL = Color(0xFF767680)
private const val DARK_TRACK_ALPHA = 0.24f
private const val LIGHT_TRACK_ALPHA = 0.12f
private val DARK_PILL = Color(0xFF636366)
private val TRACK_PADDING = 4.dp
private val LABEL_PADDING = 16.dp
private val LABEL_VERTICAL_PADDING = 9.dp
private val EDGE_FADE = 28.dp
private const val PILL_DAMPING = 0.8f
private const val DISABLED_LABEL_ALPHA = 0.3f
