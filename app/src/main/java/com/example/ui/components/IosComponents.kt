package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.utils.Motion
import com.example.ui.utils.pressScale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Reusable iOS 26-inspired UI primitives for GEET, combining crisp hairline surfaces,
 * Solar iconography (https://icons.d2studio.dev/icons), and 60fps spring-driven motion
 * patterns inspired by https://60fps.design/apps.
 */

/**
 * Translucent circular icon button with iOS hairline specular border and tactile spring press.
 */
@Composable
fun IosCircularIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    active: Boolean = false,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor = when {
        active -> MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.14f)
        isDark -> Color.White.copy(alpha = 0.09f)
        else -> Color.Black.copy(alpha = 0.055f)
    }
    val rimTop = Color.White.copy(alpha = if (isDark) 0.22f else 0.85f)
    val rimBottom = Color.White.copy(alpha = if (isDark) 0.05f else 0.25f)

    Box(
        modifier = modifier
            .size(48.dp)
            .pressScale(interactionSource = interactionSource, pressedScale = 0.90f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(bgColor, CircleShape)
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(listOf(rimTop, rimBottom)),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = if (active) MaterialTheme.colorScheme.primary else tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Spring-animated iOS segmented pill control (matching Apple Music / iOS Settings switchers).
 * Features a physical elevated capsule thumb that glides smoothly between segments with haptics.
 */
@Composable
fun IosSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val density = LocalDensity.current
    val view = LocalView.current

    var widthPx by remember { mutableFloatStateOf(0f) }
    val insetPx = with(density) { 3.dp.toPx() }
    val usablePx = (widthPx - insetPx * 2f).coerceAtLeast(0f)
    val segmentWidthPx = usablePx / items.size
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)

    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
    val thumbOffsetPx by animateFloatAsState(
        targetValue = insetPx + safeIndex * segmentWidthPx,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else Motion.iosSegmentedSpring(),
        label = "iosSegmentThumbOffset",
    )

    val trackBg = if (isDark) {
        Color(0xFF1C1C1E)
    } else {
        Color(0xFFE3E3E8)
    }
    val thumbBg = if (isDark) {
        Color(0xFF3A3A3C)
    } else {
        Color.White
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(trackBg)
                .onSizeChanged { widthPx = it.width.toFloat() }
                .padding(3.dp),
        ) {
            if (segmentWidthPx > 0f) {
                val thumbWidthDp = with(density) { segmentWidthPx.toDp() }
                Box(
                    modifier = Modifier
                        .offset { IntOffset((thumbOffsetPx - insetPx).roundToInt(), 0) }
                        .size(width = thumbWidthDp, height = 34.dp)
                        .then(
                            if (!isDark) {
                                Modifier.shadow(
                                    elevation = 2.dp,
                                    shape = RoundedCornerShape(9.dp),
                                    ambientColor = Color.Black.copy(alpha = 0.08f),
                                    spotColor = Color.Black.copy(alpha = 0.12f),
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clip(RoundedCornerShape(9.dp))
                        .background(thumbBg)
                        .border(
                            width = 0.5.dp,
                            color = Color.White.copy(alpha = if (isDark) 0.12f else 0.7f),
                            shape = RoundedCornerShape(9.dp),
                        )
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, label ->
                val isSelected = index == safeIndex
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                if (!isSelected) {
                                    runCatching {
                                        view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    onItemSelected(index)
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = (-0.1).sp,
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * 60fps Apple Music / Spotify-inspired live audio level bars for currently playing items.
 * When paused, smoothly rests as compact rounded dots without running an idle animation loop.
 */
@Composable
fun SoundWaveEqualizer(
    isPlaying: Boolean,
    color: Color = Color.White,
    modifier: Modifier = Modifier,
    barCount: Int = 3,
    height: Dp = 14.dp,
    barWidth: Dp = 3.dp,
) {
    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
    val animateBars = isPlaying && !reduceMotion
    val phase = if (animateBars) {
        val transition = rememberInfiniteTransition(label = "soundWave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "soundWavePhase",
        )
    } else {
        null
    }

    // Phase is read only in the draw phase: no per-frame recomposition or relayout.
    androidx.compose.foundation.Canvas(
        modifier = modifier.size(width = barWidth * barCount + 2.dp * (barCount - 1), height = height),
    ) {
        val barPx = barWidth.toPx()
        repeat(barCount) { index ->
            val fraction = when {
                phase != null -> 0.28f + 0.72f * abs(sin((phase.value + index * 1.15f).toDouble())).toFloat()
                isPlaying -> if (index % 2 == 1) 0.78f else 0.48f
                else -> 0.24f
            }
            val barHeight = (size.height * fraction).coerceAtLeast(barPx)
            drawRoundRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(index * (barPx + 2.dp.toPx()), size.height - barHeight),
                size = androidx.compose.ui.geometry.Size(barPx, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barPx / 2f),
            )
        }
    }
}
