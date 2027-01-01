package com.example.ui.material

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.materialGroupColor
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

val SleepFlowerMiddle = Color(0xFFFFCF5C)
val SleepFlowerOnMiddle = Color(0xFF2B1F4A)
private const val SLEEP_PETALS = 12
private const val SLEEP_FULL = 1.10f
private const val SLEEP_REACH = 1.14f
private const val SLEEP_BUD_LENGTH = 0.56f
private const val SLEEP_BUD_WIDTH = 0.24f
private const val SLEEP_OPEN_WIDTH = 0.47f
private const val SLEEP_SECOND_WIDTH = 0.36f
private const val SLEEP_FOOT = 0.28f
const val SLEEP_MAX_MINUTES = 120

/**
 * Pixel-faithful Kotlin/Compose port of Mornye `SleepFlower` (`lib/widgets/sleep_timer/sleep_flower.dart`):
 * - 12 uniform closed buds at `0 / off` (`0.56` length, `0.24` width).
 * - Front tier (5–60 min) blooms clockwise from 12 o'clock alternating pale `onPrimaryContainer`
 *   and vivid `primary` in dark mode (or `primary` / blended container in light mode).
 * - Back tier (65–120 min) peeks cleanly in valleys at `(i + 1.0) * 30 deg` in `tertiary` (`1.14x` reach).
 * - Crisp `surfaceContainerHigh` rim ring separating petals from the warm `#FFCF5C` center disk.
 */
@Composable
fun MaterialSleepFlowerDial(
    minutes: Int,
    onMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 248.dp,
    endOfSongActive: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current.coerceIn(0.5f, 2f)

    var lastAngle by remember { mutableFloatStateOf(0f) }
    var accumulatedMinutes by remember { mutableFloatStateOf(minutes.toFloat()) }
    var lastHapticStep by remember { mutableIntStateOf(minutes / 5) }
    val latestMinutes by rememberUpdatedState(minutes)
    val latestEndOfSong by rememberUpdatedState(endOfSongActive)
    val latestOnMinutesChange by rememberUpdatedState(onMinutesChange)
    val petalPath = remember { Path() }

    LaunchedEffect(minutes) {
        if (abs(accumulatedMinutes - minutes) > 2.5f) {
            accumulatedMinutes = minutes.toFloat()
            lastHapticStep = minutes / 5
        }
    }

    val bumpState = animateFloatAsState(
        targetValue = if (minutes > 0 && minutes % 5 == 0) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = 420f * animSpeed, dampingRatio = 0.40f),
        label = "flowerBump",
    )

    val turnDegState = animateFloatAsState(
        targetValue = (minutes.toFloat() / 60f) * 360f,
        animationSpec = if (reduceMotion) snap() else spring(stiffness = 65f * animSpeed, dampingRatio = 0.85f),
        label = "flowerTurn",
    )

    val frontPetals = List(SLEEP_PETALS) { idx ->
        val raw = if (idx == 0) {
            when {
                minutes <= 0 -> 0f
                minutes < 1 -> minutes * 0.5f
                else -> (0.375f + minutes / 8f).coerceIn(0f, 1f)
            }
        } else {
            ((minutes / 5f) - idx).coerceIn(0f, 1f)
        }
        animateFloatAsState(
            targetValue = raw,
            animationSpec = if (reduceMotion) snap() else spring(stiffness = 190f * animSpeed, dampingRatio = 0.52f),
            label = "frontPetal$idx",
        )
    }

    val backPetals = List(SLEEP_PETALS) { idx ->
        val raw = ((minutes / 5f) - SLEEP_PETALS - idx).coerceIn(0f, 1f)
        animateFloatAsState(
            targetValue = raw,
            animationSpec = if (reduceMotion) snap() else spring(stiffness = 190f * animSpeed, dampingRatio = 0.55f),
            label = "backPetal$idx",
        )
    }

    // Exact Mornye color derivation
    val closedColor = lerp(scheme.primaryContainer, scheme.primary, if (isDark) 0.16f else 0.10f)
    val openEvenColor = if (isDark) scheme.onPrimaryContainer else scheme.primary
    val openOddColor = if (isDark) scheme.primary else lerp(scheme.primary, scheme.primaryContainer, 0.34f)
    val secondTierColor = scheme.tertiary
    val rimColor = scheme.surfaceContainerHigh

    Box(
        modifier = modifier
            .size(size)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                    val dx = pos.x - c.x
                    val dy = pos.y - c.y
                    val dist = hypot(dx, dy)
                    val maxR = minOf(c.x, c.y)
                    val curMinutes = latestMinutes
                    if (dist < maxR * 0.34f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val next = if (curMinutes > 0 || latestEndOfSong) 0 else 15
                        accumulatedMinutes = next.toFloat()
                        lastHapticStep = next / 5
                        latestOnMinutesChange(next)
                    } else {
                        var ang = atan2(dx, -dy)
                        if (ang < 0f) ang += (2f * PI.toFloat())
                        val step = ((ang / (2f * PI.toFloat())) * 12f).roundToInt().coerceIn(1, 12)
                        val target = (if (curMinutes > 60) 60 else 0) + step * 5
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        accumulatedMinutes = target.toFloat()
                        lastHapticStep = target / 5
                        latestOnMinutesChange(target.coerceIn(5, SLEEP_MAX_MINUTES))
                    }
                }
            }
            .pointerInput(Unit) {
                var tracking = false
                detectDragGestures(
                    onDragStart = { start ->
                        val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                        val dx = start.x - c.x
                        val dy = start.y - c.y
                        tracking = hypot(dx, dy) >= minOf(c.x, c.y) * 0.16f
                        if (tracking) {
                            lastAngle = atan2(dy, dx)
                        }
                    },
                    onDragEnd = { tracking = false },
                    onDragCancel = { tracking = false },
                    onDrag = { change, _ ->
                        change.consume()
                        val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                        val dx = change.position.x - c.x
                        val dy = change.position.y - c.y
                        if (hypot(dx, dy) < minOf(c.x, c.y) * 0.16f) return@detectDragGestures
                        val angle = atan2(dy, dx)
                        if (!tracking) {
                            tracking = true
                            lastAngle = angle
                            return@detectDragGestures
                        }
                        var delta = angle - lastAngle
                        while (delta > PI.toFloat()) delta -= (2f * PI.toFloat())
                        while (delta < -PI.toFloat()) delta += (2f * PI.toFloat())
                        lastAngle = angle
                        val deltaMin = (delta / (2f * PI.toFloat())) * 60f
                        val nextFloat = (accumulatedMinutes + deltaMin).coerceIn(0f, SLEEP_MAX_MINUTES.toFloat())
                        accumulatedMinutes = nextFloat
                        val snapped = if (nextFloat < 2.5f) 0 else ((nextFloat / 5f).roundToInt() * 5).coerceIn(5, SLEEP_MAX_MINUTES)
                        if (snapped / 5 != lastHapticStep) {
                            lastHapticStep = snapped / 5
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnMinutesChange(snapped)
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val radius = (minOf(this.size.width, this.size.height) * 0.5f) / (SLEEP_FULL * SLEEP_REACH)
            val turnDeg = turnDegState.value
            val bump = bumpState.value

            // 1. Back row FIRST (65..120 min) at (i + 1.0) * 30 deg in tertiary
            for (i in 0 until SLEEP_PETALS) {
                val back = backPetals[i].value
                if (back > 0.01f) {
                    val length = SLEEP_FULL * lerpFloat(0.40f, SLEEP_REACH, back)
                    if (length >= 0.30f) {
                        val deg = (i + 1.0f) * (360f / SLEEP_PETALS) + turnDeg * 0.1f
                        mornyePetalPathInto(petalPath, center, radius, SLEEP_FOOT, length, SLEEP_SECOND_WIDTH)
                        rotate(degrees = deg, pivot = center) {
                            drawPath(path = petalPath, color = secondTierColor)
                        }
                    }
                }
            }

            // 2. Front row SECOND (uniform buds at 0 -> alternating two-tone open petals clockwise from 12 o'clock)
            for (i in 0 until SLEEP_PETALS) {
                val front = frontPetals[i].value
                val length = SLEEP_FULL * lerpFloat(SLEEP_BUD_LENGTH, 1.0f, front)
                val width = lerpFloat(SLEEP_BUD_WIDTH, SLEEP_OPEN_WIDTH, front)
                val color = lerp(closedColor, if (i % 2 == 0) openEvenColor else openOddColor, front.coerceIn(0f, 1f))
                val deg = (i + 0.5f) * (360f / SLEEP_PETALS) + turnDeg * 0.1f
                mornyePetalPathInto(petalPath, center, radius, SLEEP_FOOT, length, width)
                rotate(degrees = deg, pivot = center) {
                    drawPath(path = petalPath, color = color)
                }
            }

            // 3. Crisp rim ring drawn BEFORE golden center disk
            val middleR = radius * 0.44f * (1f + bump * 0.05f)
            drawCircle(
                color = rimColor,
                radius = middleR + radius * 0.035f,
                center = center,
            )
            // 4. Golden center disk (#FFCF5C)
            drawCircle(
                color = SleepFlowerMiddle,
                radius = middleR,
                center = center,
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = when {
                    endOfSongActive -> "End"
                    minutes <= 0 -> "0"
                    else -> "$minutes"
                },
                fontSize = 32.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                color = SleepFlowerOnMiddle,
            )
            Text(
                text = when {
                    endOfSongActive -> "of song"
                    minutes <= 0 -> "off"
                    else -> "minutes"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = SleepFlowerOnMiddle.copy(alpha = 0.80f),
            )
        }
    }
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/**
 * Exact Mornye `_petal(foot, tip, width)` Bezier contour pointing straight UP (`-y`) from `center`.
 */
private fun mornyePetalPathInto(
    out: Path,
    center: Offset,
    radius: Float,
    foot: Float,
    tip: Float,
    width: Float,
): Path {
    val belly = lerpFloat(foot, tip, 0.62f)
    val shoulder = -lerpFloat(belly, tip, 0.45f)
    val waist = -lerpFloat(foot, belly, 0.50f)
    fun px(x: Float) = center.x + x * radius
    fun py(y: Float) = center.y + y * radius
    out.reset()
    out.moveTo(px(-width * 0.20f), py(-foot))
    out.cubicTo(
        px(-width * 0.34f), py(waist),
        px(-width * 0.56f), py(-belly * 0.90f),
        px(-width * 0.50f), py(shoulder),
    )
    out.cubicTo(
        px(-width * 0.44f), py(-tip),
        px(width * 0.44f), py(-tip),
        px(width * 0.50f), py(shoulder),
    )
    out.cubicTo(
        px(width * 0.56f), py(-belly * 0.90f),
        px(width * 0.34f), py(waist),
        px(width * 0.20f), py(-foot),
    )
    out.close()
    return out
}

/**
 * Full Mornye Sleep Timer sheet face matching all 4 visual states (`0 / off`, `20`, `60`, `120`):
 * - Row 1: 4 connected quick presets (`15 / 30 / 45 / 60 min`, `3dp` gap, `20dp` outer / `6dp` inner).
 * - Row 2 (`4dp` below): single full-width `End of song` pill when off, splitting into connected
 *   `End of song | Turn off` buttons when a timer is active.
 */
@Composable
fun MaterialSleepTimerContent(
    minutesLeft: Int?,
    stopsAtMs: Long?,
    endOfSongActive: Boolean,
    onStartMinutes: (Int) -> Unit,
    onStartEndOfSong: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    val displayMinutes = minutesLeft ?: 0
    val anyActive = displayMinutes > 0 || endOfSongActive
    val is24h = remember(context) { DateFormat.is24HourFormat(context) }

    val statusText = remember(minutesLeft, stopsAtMs, endOfSongActive, is24h) {
        when {
            endOfSongActive -> "Music stops after this song"
            minutesLeft != null && minutesLeft > 0 -> {
                val target = stopsAtMs ?: (System.currentTimeMillis() + minutesLeft * 60_000L)
                val fmt = SimpleDateFormat(if (is24h) "HH:mm" else "h:mm a", Locale.getDefault())
                "Music stops at ${fmt.format(Date(target))}"
            }
            else -> "Turn the flower, or pick a time"
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MaterialSleepFlowerDial(
            minutes = displayMinutes,
            endOfSongActive = endOfSongActive,
            onMinutesChange = { m ->
                if (m <= 0) onCancel() else onStartMinutes(m)
            },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))

        // Row 1: Connected 4 quick presets (15, 30, 45, 60 min)
        val presets = listOf(15, 30, 45, 60)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            presets.forEachIndexed { idx, mins ->
                val selected = !endOfSongActive && minutesLeft == mins
                val bg by animateColorAsState(
                    targetValue = if (selected) scheme.primary else materialGroupColor(scheme, onSheet = true),
                    animationSpec = if (reduceMotion) snap() else tween((180f / animSpeed).toInt().coerceAtLeast(60)),
                    label = "presetBg$mins",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) scheme.onPrimary else scheme.onSurface,
                    animationSpec = if (reduceMotion) snap() else tween((180f / animSpeed).toInt().coerceAtLeast(60)),
                    label = "presetFg$mins",
                )
                val shape = when {
                    selected -> CircleShape
                    idx == 0 -> RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                    idx == presets.lastIndex -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp)
                    else -> RoundedCornerShape(6.dp)
                }
                Surface(
                    onClick = { onStartMinutes(mins) },
                    shape = shape,
                    color = bg,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "$mins min",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = fg,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))

        // Row 2: Full-width End of song pill when off, splitting into End of song | Turn off when active
        AnimatedContent(
            targetState = anyActive,
            transitionSpec = {
                if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                else fadeIn(tween((180f / animSpeed).toInt().coerceAtLeast(60))) togetherWith fadeOut(tween((140f / animSpeed).toInt().coerceAtLeast(50)))
            },
            label = "sleepBottomRow",
            modifier = Modifier.fillMaxWidth(),
        ) { active ->
            if (!active) {
                Surface(
                    onClick = onStartEndOfSong,
                    shape = CircleShape,
                    color = materialGroupColor(scheme, onSheet = true),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = scheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "End of song",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onSurface,
                        )
                    }
                }
            } else {
                val endRad by animateDpAsState(
                    targetValue = if (endOfSongActive) 24.dp else 20.dp,
                    animationSpec = if (reduceMotion) snap() else tween((180f / animSpeed).toInt().coerceAtLeast(60)),
                    label = "endRad",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Surface(
                        onClick = onStartEndOfSong,
                        shape = if (endOfSongActive) CircleShape else RoundedCornerShape(
                            topStart = endRad,
                            bottomStart = endRad,
                            topEnd = 6.dp,
                            bottomEnd = 6.dp,
                        ),
                        color = if (endOfSongActive) scheme.primary else materialGroupColor(scheme, onSheet = true),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = if (endOfSongActive) scheme.onPrimary else scheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "End of song",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (endOfSongActive) scheme.onPrimary else scheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                    Surface(
                        onClick = onCancel,
                        shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp),
                        color = materialGroupColor(scheme, onSheet = true),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = scheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Turn off",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Mornye `SleepPillLook.inBar` pill shown in the top-center of the Full Player header
 * whenever a sleep timer is active (`[mini flower] 5 min` or `End of song`).
 */
@Composable
fun MaterialSleepTimerPill(
    minutesLeft: Int?,
    endOfSongActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    val active = (minutesLeft != null && minutesLeft > 0) || endOfSongActive
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    val cookiePath = remember { Path() }

    AnimatedVisibility(
        visible = active,
        enter = if (reduceMotion) fadeIn(snap()) else slideInVertically(tween((220f / animSpeed).toInt().coerceAtLeast(80))) { -44 } + fadeIn(tween((220f / animSpeed).toInt().coerceAtLeast(80))),
        exit = if (reduceMotion) fadeOut(snap()) else slideOutVertically(tween((180f / animSpeed).toInt().coerceAtLeast(70))) { -44 } + fadeOut(tween((180f / animSpeed).toInt().coerceAtLeast(70))),
        modifier = modifier,
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor.copy(alpha = 0.92f),
            modifier = Modifier.height(34.dp),
        ) {
            Row(
                modifier = Modifier.padding(start = 7.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    buildSoftShapePathInto(cookiePath, center, size.minDimension * 0.46f, SoftShape.COOKIE12)
                    drawPath(cookiePath, contentColor.copy(alpha = 0.25f))
                    drawCircle(SleepFlowerMiddle, radius = size.minDimension * 0.22f, center = center)
                }
                Text(
                    text = if (endOfSongActive) "End of song" else "${minutesLeft ?: 0} min",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                )
            }
        }
    }
}
