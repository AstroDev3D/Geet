package com.example.ui.material

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.Coil
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.Track
import com.example.ui.SortMode
import com.example.ui.TrackCover
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.connectedRowShape
import com.example.ui.theme.materialGroupColor
import com.example.ui.theme.rememberArtworkCardColors
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import com.example.ui.utils.materialPressGive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

// ──────────────────────────────────────────────────────────────────────────────
// Pure Formatting & Artwork Helpers (zero Regular / Pear / Glass / Solar imports)
// ──────────────────────────────────────────────────────────────────────────────

fun formatMaterialMs(ms: Long): String {
    val totalSecs = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSecs / 3600L
    val mins = (totalSecs % 3600L) / 60L
    val secs = totalSecs % 60L
    return if (hrs > 0L) {
        String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(java.util.Locale.ROOT, "%d:%02d", mins, secs)
    }
}

fun formatMaterialLibraryStats(list: List<Track>): String {
    val totalMin = list.sumOf { it.durationMs.coerceAtLeast(0L) } / 60_000L
    val hours = totalMin / 60L
    val mins = totalMin % 60L
    return when {
        list.isEmpty() -> "No songs yet"
        hours > 0L -> "${list.size} ${if (list.size == 1) "song" else "songs"} • ${hours}h ${mins}m"
        else -> "${list.size} ${if (list.size == 1) "song" else "songs"} • ${mins}m"
    }
}

fun materialSortLabel(mode: SortMode): String = when (mode) {
    SortMode.DATE_NEWEST -> "Date · Newest"
    SortMode.DATE_OLDEST -> "Date · Oldest"
    SortMode.NAME_AZ -> "A–Z"
    SortMode.NAME_ZA -> "Z–A"
}

fun resolveMaterialPlaylistCovers(customArtworkUri: String?, tracks: List<Track>): List<String> {
    val custom = customArtworkUri?.trim()?.takeIf { it.isNotEmpty() }
    if (custom != null) return listOf(custom)
    return tracks.mapNotNull { it.coverUrl.trim().takeIf(String::isNotEmpty) }.distinct().take(4)
}

// ──────────────────────────────────────────────────────────────────────────────
// Mornye Connected Settings & Track Groups (2dp gap, 20dp outer / 4dp inner)
// ──────────────────────────────────────────────────────────────────────────────

@Composable
fun MaterialSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = scheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Exact Mornye `SettingsGroup(connected = true)` container:
 * - Section title in `primary` (`titleSmall`, semi-bold).
 * - Child rows rendered with `2.dp` vertical gap between individual `20.dp`/`4.dp` rounded tiles.
 * - Zero hairline dividers.
 */
@Composable
fun MaterialConnectedGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.primary,
                modifier = Modifier.padding(start = 14.dp, bottom = 8.dp, top = 4.dp),
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
            content = content,
        )
        if (!footer.isNullOrBlank()) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp),
            )
        }
    }
}

@Composable
fun MaterialConnectedRow(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    onSheet: Boolean = false,
    enabled: Boolean = true,
    backgroundColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = connectedRowShape(index = index, count = count)
    val fill = backgroundColor ?: materialGroupColor(scheme, onSheet = onSheet)
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.materialPressGive(interactionSource, pressedScale = 0.98f, enabled = enabled)
                else Modifier
            )
            .alpha(if (enabled) 1f else 0.45f),
        shape = shape,
        color = fill,
    ) {
        Box(
            modifier = if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    enabled = enabled,
                    onClick = onClick,
                )
            } else {
                Modifier
            },
        ) {
            content()
        }
    }
}

@Composable
fun MaterialListActionRow(
    title: String,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    trailingText: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
    isDestructive: Boolean = false,
    enabled: Boolean = true,
    onSheet: Boolean = false,
    testTag: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val titleColor = if (isDestructive) scheme.error else scheme.onSurface
    val iconColor = if (isDestructive) scheme.error else scheme.onSurfaceVariant
    MaterialConnectedRow(
        index = index,
        count = count,
        onSheet = onSheet,
        enabled = enabled,
        onClick = onClick,
        modifier = modifier.let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(16.dp))
            } else if (icon != null) {
                Box(
                    modifier = Modifier.size(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            } else {
                if (!trailingText.isNullOrBlank()) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (showChevron && onClick != null) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// Mornye M3 Expressive Controls (Switch, Wavy Seek Track, Standard Slider)
// ──────────────────────────────────────────────────────────────────────────────

@Composable
fun MaterialSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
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
}

/**
 * Exact Mornye `GlyphSwap` (`lib/widgets/motion/glyph_swap.dart`):
 * Old glyph shrinks and fades out while new glyph pops in from `0.6f -> 1.0f`
 * on a fast damped spring (`stiffness = 600f`, `dampingRatio = 0.85f`).
 * Instantly snaps under `LocalReduceMotion`.
 */
@Composable
fun <T> MaterialGlyphSwap(
    targetState: T,
    modifier: Modifier = Modifier,
    isLove: Boolean = false,
    content: @Composable (T) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val springSpec = if (isLove) {
        spring<Float>(dampingRatio = 0.50f, stiffness = 600f * animSpeed.coerceIn(0.5f, 2f))
    } else {
        spring<Float>(dampingRatio = 0.85f, stiffness = 600f * animSpeed.coerceIn(0.5f, 2f))
    }
    val fadeMs = (140f / animSpeed.coerceIn(0.5f, 2f)).toInt().coerceAtLeast(60)
    val startScale = if (isLove) 0.40f else 0.60f

    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else {
                (scaleIn(initialScale = startScale, animationSpec = springSpec) + fadeIn(tween(fadeMs))) togetherWith
                    (scaleOut(targetScale = 0.60f, animationSpec = tween(fadeMs)) + fadeOut(tween((fadeMs * 0.8f).toInt().coerceAtLeast(50))))
            }
        },
        label = "matGlyphSwap",
        content = { state -> content(state) },
    )
}

/**
 * Port of Mornye's `TurnOnChange` (`lib/widgets/motion/turn_on_change.dart`):
 * rotates [content] once smoothly (`0 -> 360°`, allowing slight spring overshoot past upright)
 * on `spring(dampingRatio = 0.8f, stiffness = 150f)` whenever [value] changes and [whenChange] returns true.
 * Skips initial composition and respects `LocalReduceMotion` + `LocalAnimationSpeed`.
 */
@Composable
fun <T> TurnOnChange(
    value: T,
    modifier: Modifier = Modifier,
    whenChange: (from: T, to: T) -> Boolean = { _, _ -> true },
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val rotation = remember { androidx.compose.animation.core.Animatable(0f) }
    var previous by remember { mutableStateOf(value) }
    var initialized by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(value, reduceMotion) {
        if (!initialized) {
            initialized = true
            previous = value
            return@LaunchedEffect
        }
        val from = previous
        previous = value
        if (from == value) return@LaunchedEffect
        if (reduceMotion || !whenChange(from, value)) {
            rotation.snapTo(0f)
            return@LaunchedEffect
        }
        rotation.snapTo(0f)
        rotation.animateTo(
            targetValue = 360f,
            animationSpec = spring(
                dampingRatio = 0.8f,
                stiffness = 150f * animSpeed.coerceIn(0.6f, 1.8f),
            ),
        )
        rotation.snapTo(0f)
    }

    Box(
        modifier = modifier.graphicsLayer {
            rotationZ = rotation.value
        },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Exact Mornye `ExpressiveSeekTrack` implemented natively in Compose Canvas:
 * - Resting track height `4.dp`, thickens to `8.dp` while dragging.
 * - Vertical bar handle `4×24.dp` grows to `4×32.dp` while dragging.
 * - `6.dp` gap separating active/inactive track ends from handle with `2.dp` inner corners.
 * - Animated sine wave (`waveAmplitude = 3.dp`, `wavelength = 40.dp`, `1800ms` cycle)
 *   on the active segment while playing, smoothly flattening in `250ms` cubic when paused.
 * - Full Reduce Motion support (static flat track when disabled).
 */
@Composable
fun MaterialWavySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentDescriptionLabel: String = "Playback progress",
    onValueChangeCancelled: () -> Unit = onValueChangeFinished,
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    var widthPx by remember { mutableFloatStateOf(0f) }
    var isHeld by remember { mutableStateOf(false) }
    val wavePath = remember { Path() }

    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)
    val latestOnCancelled by rememberUpdatedState(onValueChangeCancelled)

    val wavePhaseState = if (isPlaying && !reduceMotion) {
        val phaseTransition = rememberInfiniteTransition(label = "matWavePhase")
        phaseTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = (1800f / animSpeed).toInt().coerceAtLeast(450), easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "matWavePhaseVal",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val ampFactorState = animateFloatAsState(
        targetValue = if (isPlaying && !reduceMotion) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(
            durationMillis = (250f / animSpeed).toInt().coerceAtLeast(80),
            easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f),
        ),
        label = "matWaveAmp",
    )
    val holdFactorState = animateFloatAsState(
        targetValue = if (isHeld && enabled) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 420f * animSpeed),
        label = "matWaveHold",
    )

    val frac = value.coerceIn(0f, 1f)
    val pct = (frac * 100f).roundToInt()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .semantics {
                contentDescription = "$contentDescriptionLabel $pct percent"
                progressBarRangeInfo = ProgressBarRangeInfo(frac, 0f..1f)
                if (enabled) {
                    setProgress { target ->
                        val clamped = target.coerceIn(0f, 1f)
                        latestOnChange(clamped)
                        latestOnFinished()
                        true
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val activeId = down.id
                    var releasedCleanly = false
                    isHeld = true
                    try {
                        if (widthPx > 0f) {
                            latestOnChange((down.position.x / widthPx).coerceIn(0f, 1f))
                        }
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == activeId } ?: break
                            if (!change.pressed) {
                                releasedCleanly = !change.isConsumed
                                change.consume()
                                break
                            }
                            change.consume()
                            if (widthPx > 0f) {
                                latestOnChange((change.position.x / widthPx).coerceIn(0f, 1f))
                            }
                        }
                    } finally {
                        isHeld = false
                        if (releasedCleanly) {
                            latestOnFinished()
                        } else {
                            latestOnCancelled()
                        }
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val wavePhase = wavePhaseState.value
            val ampFactor = ampFactorState.value
            val holdFactor = holdFactorState.value
            val w = size.width
            val cy = size.height * 0.5f
            val trackH = (4f + 4f * holdFactor).dp.toPx()
            val handleW = 4.dp.toPx()
            val handleH = (24f + 8f * holdFactor).dp.toPx()
            val handleGap = 6.dp.toPx()
            val edgeInset = 2.dp.toPx()
            val usableW = (w - edgeInset * 2f).coerceAtLeast(1f)
            val handleX = edgeInset + frac * usableW

            // 1. Active track segment (wavy when playing, smoothly flattens when paused)
            val activeEnd = (handleX - handleW * 0.5f - handleGap).coerceAtLeast(edgeInset)
            if (activeEnd > edgeInset + 2f) {
                val effectiveAmp = 3.dp.toPx() * ampFactor * (1f - 0.35f * holdFactor)
                if (effectiveAmp > 0.25f) {
                    val wavelength = 40.dp.toPx()
                    val step = 3.dp.toPx().coerceAtLeast(2f)
                    val edgeFadePx = 14.dp.toPx()
                    wavePath.reset()
                    var x = edgeInset
                    var first = true
                    while (x <= activeEnd) {
                        val fadeInEdge = ((x - edgeInset) / edgeFadePx).coerceIn(0f, 1f)
                        val fadeOutEdge = ((activeEnd - x) / edgeFadePx).coerceIn(0f, 1f)
                        val env = minOf(fadeInEdge, fadeOutEdge)
                        val y = cy + sin((x / wavelength) * (2.0 * PI) - wavePhase).toFloat() * effectiveAmp * env
                        if (first) {
                            wavePath.moveTo(x, y)
                            first = false
                        } else {
                            wavePath.lineTo(x, y)
                        }
                        x += step
                    }
                    wavePath.lineTo(activeEnd, cy)
                    drawPath(
                        path = wavePath,
                        color = activeColor,
                        style = Stroke(width = trackH, cap = StrokeCap.Round),
                    )
                } else {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(edgeInset, cy - trackH * 0.5f),
                        size = Size(activeEnd - edgeInset, trackH),
                        cornerRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f),
                    )
                }
            }

            // 2. Inactive track segment + end stop dot (matching M3ESliderTrackPainter)
            val inactiveStart = (handleX + handleW * 0.5f + handleGap).coerceAtMost(w - edgeInset)
            if (w - edgeInset - inactiveStart > 2f) {
                drawRoundRect(
                    color = inactiveColor,
                    topLeft = Offset(inactiveStart, cy - trackH * 0.5f),
                    size = Size(w - edgeInset - inactiveStart, trackH),
                    cornerRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f),
                )
                drawCircle(
                    color = activeColor.copy(alpha = 0.72f),
                    radius = 2.dp.toPx(),
                    center = Offset(w - edgeInset - 4.dp.toPx(), cy),
                )
            }

            // 3. Vertical capsule handle bar (4×24dp -> 4×32dp held)
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(handleX - handleW * 0.5f, cy - handleH * 0.5f),
                size = Size(handleW, handleH),
                cornerRadius = CornerRadius(handleW * 0.5f, handleW * 0.5f),
            )
        }
    }
}

@Composable
fun MaterialStandardSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentDescriptionLabel: String? = null,
) {
    Slider(
        value = value.coerceIn(valueRange.start, valueRange.endInclusive),
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        steps = steps,
        enabled = enabled,
        colors = SliderDefaults.colors(
            thumbColor = activeColor,
            activeTrackColor = activeColor,
            inactiveTrackColor = inactiveColor,
            activeTickColor = Color.White.copy(alpha = 0.65f),
            inactiveTickColor = activeColor.copy(alpha = 0.45f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (contentDescriptionLabel != null) contentDescription = contentDescriptionLabel
            },
    )
}

// ──────────────────────────────────────────────────────────────────────────────
// Collapsing M3 Expressive Scaffold, Search Pill, Chips, Segmented Bar
// ──────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialCollapsingScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    bottomPadding: Dp = 0.dp,
    listState: LazyListState = rememberLazyListState(),
    listModifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = scheme.surface,
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.6).sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        FilledTonalIconButton(
                            onClick = onBack,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHigh,
                                contentColor = scheme.onSurface,
                            ),
                            modifier = Modifier.padding(start = 8.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    Row(
                        modifier = Modifier.padding(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        actions()
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = scheme.surface,
                    scrolledContainerColor = scheme.surfaceContainer,
                    titleContentColor = scheme.onSurface,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            SnowBackdrop()
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding() + 4.dp,
                    bottom = innerPadding.calculateBottomPadding() + bottomPadding + 24.dp,
                ),
                modifier = listModifier.fillMaxSize(),
                content = content,
            )
        }
    }
}

/**
 * Exact Mornye `AppSearchField`: borderless `28.dp` pill (`surfaceContainerHigh`),
 * leading search glyph, trailing clear icon, `2.dp` focused primary ring.
 */
@Composable
fun MaterialSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(MaterialTokens.radiusSheet),
        color = scheme.surfaceContainerHigh,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                    cursorBrush = SolidColor(scheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Exact Mornye `ChipThemeData`: stadium pill, `surfaceContainerLow` unselected,
 * `secondaryContainer` selected, zero border, zero checkmark.
 */
@Composable
fun <T> MaterialFilterChips(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) scheme.secondaryContainer else scheme.surfaceContainerLow,
                animationSpec = tween(160),
                label = "matChipBg",
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                animationSpec = tween(160),
                label = "matChipFg",
            )
            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(option)
                },
                shape = CircleShape,
                color = bg,
                modifier = Modifier.height(36.dp),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = fg,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * Material 3 Expressive segmented category selector with fluid sliding stadium indicator.
 */
@Composable
fun MaterialSegmentedBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val count = labels.size.coerceAtLeast(1)
    val safeIndex = selectedIndex.coerceIn(0, count - 1)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(CircleShape)
            .background(scheme.surfaceContainerHigh)
            .padding(4.dp)
            .alpha(if (enabled) 1f else 0.45f),
    ) {
        val slotW = maxWidth / count
        val targetOffset = slotW * safeIndex
        val animOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = if (reduceMotion) snap() else Motion.materialTabSpring(animSpeed),
            label = "matSegOffset",
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(with(density) { animOffset.roundToPx() }, 0) }
                .width(slotW)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(scheme.secondaryContainer),
        )
        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            labels.forEachIndexed { idx, text ->
                val isSelected = idx == safeIndex
                val fg by animateColorAsState(
                    targetValue = if (isSelected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                    animationSpec = tween(140),
                    label = "matSegFg",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(enabled = enabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelected(idx)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = fg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
            }
        }
    }
}

/**
 * Adaptive non-wrapping Play / Shuffle / Sort capsule bar for Library, Playlists & Collections.
 * Guarantees ZERO mid-word wrapping of "Shuffle" even on narrow 320dp phones.
 */
@Composable
fun MaterialPlayShuffleSortBar(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    sortMode: SortMode? = null,
    onSortSelected: ((SortMode) -> Unit)? = null,
    playEnabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    var sortExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onPlay,
            enabled = playEnabled,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Play",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        }

        FilledTonalButton(
            onClick = onShuffle,
            enabled = playEnabled,
            shape = CircleShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            modifier = Modifier
                .weight(1.1f)
                .height(48.dp),
        ) {
            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Shuffle",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        }

        if (sortMode != null && onSortSelected != null) {
            Box {
                FilledTonalIconButton(
                    onClick = { sortExpanded = true },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurface,
                    ),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = "Sort: ${materialSortLabel(sortMode)}",
                        modifier = Modifier.size(22.dp),
                    )
                }
                DropdownMenu(
                    expanded = sortExpanded,
                    onDismissRequest = { sortExpanded = false },
                    containerColor = scheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    SortMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = materialSortLabel(mode),
                                    fontWeight = if (mode == sortMode) FontWeight.Bold else FontWeight.Normal,
                                    color = if (mode == sortMode) scheme.primary else scheme.onSurface,
                                )
                            },
                            trailingIcon = if (mode == sortMode) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp)) }
                            } else null,
                            onClick = {
                                sortExpanded = false
                                onSortSelected(mode)
                            },
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// Track Row, Collage Artwork, Genre Card, Blurred Backdrop, Fast Scroller
// ──────────────────────────────────────────────────────────────────────────────

@Composable
fun MaterialTrackRow(
    track: Track,
    index: Int,
    count: Int,
    isPlaying: Boolean,
    isCurrentTrack: Boolean,
    onClick: () -> Unit,
    onLikeToggle: () -> Unit,
    onShowOptions: () -> Unit,
    modifier: Modifier = Modifier,
    showLikeButton: Boolean = true,
    onSheet: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val codecText = track.codec ?: track.mimeType?.substringAfter("audio/")?.uppercase(java.util.Locale.ROOT)
    val isLossless = codecText?.contains("FLAC", ignoreCase = true) == true ||
        codecText?.contains("ALAC", ignoreCase = true) == true ||
        codecText?.contains("WAV", ignoreCase = true) == true
    val durStr = formatMaterialMs(track.durationMs)
    val rowBg = if (isCurrentTrack) scheme.primaryContainer.copy(alpha = 0.72f) else null

    MaterialConnectedRow(
        index = index,
        count = count,
        onSheet = onSheet,
        backgroundColor = rowBg,
        onClick = onClick,
        modifier = modifier
            .padding(horizontal = 16.dp)
            .testTag("track_item_${track.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(MaterialTokens.materialRowCoverSize)
                    .clip(RoundedCornerShape(MaterialTokens.rowCoverRadius))
                    .background(scheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                TrackCover(
                    coverUrl = track.coverUrl,
                    contentDescription = "${track.title} cover",
                    modifier = Modifier.fillMaxSize(),
                )
                if (isCurrentTrack) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.50f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        MaterialSoundBars(
                            isPlaying = isPlaying,
                            color = Color.White,
                        )
                    }
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isCurrentTrack) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = if (isCurrentTrack) scheme.onPrimaryContainer else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isLossless) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(MaterialTokens.radiusBadge))
                                .background(
                                    if (isCurrentTrack) scheme.primary.copy(alpha = 0.22f)
                                    else scheme.secondaryContainer
                                )
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "LOSSLESS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (isCurrentTrack) scheme.primary else scheme.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = track.artist.ifBlank { "Local Audio" },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCurrentTrack) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (track.durationMs > 0L) {
                        Text(
                            text = " · $durStr",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isCurrentTrack) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            if (trailingContent != null) {
                trailingContent()
            } else {
                if (showLikeButton) {
                    IconButton(
                        onClick = onLikeToggle,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (track.isFavorite) "Remove from liked" else "Like track",
                            tint = if (track.isFavorite) scheme.primary else scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onShowOptions,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Track options",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun MaterialSoundBars(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    val bars = if (isPlaying && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "matBars")
        val b0 = transition.animateFloat(
            0.28f,
            1.0f,
            infiniteRepeatable(tween((460f / animSpeed).toInt().coerceAtLeast(180)), RepeatMode.Reverse),
            label = "mb0",
        )
        val b1 = transition.animateFloat(
            0.95f,
            0.32f,
            infiniteRepeatable(tween((380f / animSpeed).toInt().coerceAtLeast(150)), RepeatMode.Reverse),
            label = "mb1",
        )
        val b2 = transition.animateFloat(
            0.35f,
            0.88f,
            infiniteRepeatable(tween((520f / animSpeed).toInt().coerceAtLeast(200)), RepeatMode.Reverse),
            label = "mb2",
        )
        remember(b0, b1, b2) { listOf(b0, b1, b2) }
    } else {
        remember { listOf(mutableFloatStateOf(0.45f), mutableFloatStateOf(0.75f), mutableFloatStateOf(0.35f)) }
    }
    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEach { fracState ->
            Box(
                Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                        scaleY = fracState.value.coerceIn(0.2f, 1f)
                    }
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
fun MaterialCollageArt(
    covers: List<String>,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector = Icons.Rounded.LibraryMusic,
    iconSize: Dp = 36.dp,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    val valid = remember(covers) { covers.filter { it.isNotBlank() }.distinct().take(4) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        when {
            valid.isEmpty() -> {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize),
                )
            }
            valid.size == 1 -> {
                TrackCover(coverUrl = valid[0], contentDescription = null, modifier = Modifier.fillMaxSize())
            }
            else -> {
                val tiles = List(4) { idx -> valid[idx % valid.size] }
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        TrackCover(coverUrl = tiles[0], contentDescription = null, modifier = Modifier.weight(1f).fillMaxHeight())
                        TrackCover(coverUrl = tiles[1], contentDescription = null, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        TrackCover(coverUrl = tiles[2], contentDescription = null, modifier = Modifier.weight(1f).fillMaxHeight())
                        TrackCover(coverUrl = tiles[3], contentDescription = null, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

/**
 * Exact Mornye `GenreCard`: `26.dp` radius card tinted from its first cover color
 * with overlapping `58.dp` covers (`16.dp` radius) anchored along the bottom edge.
 */
@Composable
fun MaterialGenreCard(
    name: String,
    subtitle: String,
    coverUrls: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val (bg, fg, sub) = rememberArtworkCardColors(
        url = coverUrls.firstOrNull(),
        fallbackContainer = scheme.secondaryContainer,
        fallbackContent = scheme.onSecondaryContainer,
        isDark = isDark,
    )
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(MaterialTokens.genreCardRadius)

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = shape,
        color = bg,
        modifier = modifier
            .fillMaxWidth()
            .height(144.dp)
            .materialPressGive(interaction, pressedScale = 0.96f),
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = sub,
                    maxLines = 1,
                )
            }
            Row(
                modifier = Modifier.align(Alignment.BottomStart),
                horizontalArrangement = Arrangement.spacedBy((-18).dp),
            ) {
                val shown = coverUrls.filter { it.isNotBlank() }.distinct().take(3)
                if (shown.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(MaterialTokens.tileCoverRadius))
                            .background(fg.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
                    }
                } else {
                    shown.forEach { url ->
                        TrackCover(
                            coverUrl = url,
                            contentDescription = null,
                            modifier = Modifier
                                .size(56.dp)
                                .shadow(4.dp, RoundedCornerShape(MaterialTokens.tileCoverRadius))
                                .clip(RoundedCornerShape(MaterialTokens.tileCoverRadius)),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pure Material blurred cover backdrop modeled on Mornye's `_BlurredCover`:
 * renders a low-res downsampled cover with blur (API 31+ `Modifier.blur` or CPU box blur fallback),
 * leaving the surface wash live so scheme transitions never re-blur.
 */
@Composable
fun MaterialBlurredBackdrop(
    imageData: String?,
    surfaceColor: Color,
    modifier: Modifier = Modifier,
    surfaceTintAlpha: Float = 0.72f,
) {
    val context = LocalContext.current
    val blurredBitmap by produceState<Bitmap?>(null, imageData) {
        if (imageData.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            runCatching {
                val req = ImageRequest.Builder(context)
                    .data(imageData)
                    .size(64)
                    .allowHardware(false)
                    .build()
                val res = Coil.imageLoader(context).execute(req) as? SuccessResult ?: return@runCatching null
                val src = (res.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
                val scaled = Bitmap.createScaledBitmap(src, 48, 48, true)
                try {
                    fastBoxBlur(scaled, radius = 6)
                } finally {
                    if (scaled !== src) scaled.recycle()
                }
            }.getOrNull()
        }
    }

    Box(modifier = modifier.background(surfaceColor)) {
        val bmp = blurredBitmap
        if (bmp != null) {
            androidx.compose.foundation.Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.2f
                        scaleY = 1.2f
                    }
                    .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(36.dp) else Modifier),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(surfaceColor.copy(alpha = surfaceTintAlpha)),
        )
    }
}

private fun fastBoxBlur(source: Bitmap, radius: Int): Bitmap {
    val w = source.width
    val h = source.height
    val result = source.copy(Bitmap.Config.ARGB_8888, true)
    val pix = IntArray(w * h)
    result.getPixels(pix, 0, w, 0, 0, w, h)
    val out = IntArray(w * h)
    val div = (radius * 2 + 1)
    for (pass in 0..1) {
        val src = if (pass == 0) pix else out
        val dst = if (pass == 0) out else pix
        for (y in 0 until h) {
            var rSum = 0; var gSum = 0; var bSum = 0
            for (x in -radius..radius) {
                val p = src[y * w + x.coerceIn(0, w - 1)]
                rSum += (p shr 16) and 0xFF
                gSum += (p shr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (x in 0 until w) {
                dst[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val pOut = src[y * w + (x - radius).coerceIn(0, w - 1)]
                val pIn = src[y * w + (x + radius + 1).coerceIn(0, w - 1)]
                rSum += ((pIn shr 16) and 0xFF) - ((pOut shr 16) and 0xFF)
                gSum += ((pIn shr 8) and 0xFF) - ((pOut shr 8) and 0xFF)
                bSum += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
        for (x in 0 until w) {
            var rSum = 0; var gSum = 0; var bSum = 0
            for (y in -radius..radius) {
                val p = dst[y.coerceIn(0, h - 1) * w + x]
                rSum += (p shr 16) and 0xFF
                gSum += (p shr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (y in 0 until h) {
                src[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
                val pOut = dst[(y - radius).coerceIn(0, h - 1) * w + x]
                val pIn = dst[(y + radius + 1).coerceIn(0, h - 1) * w + x]
                rSum += ((pIn shr 16) and 0xFF) - ((pOut shr 16) and 0xFF)
                gSum += ((pIn shr 8) and 0xFF) - ((pOut shr 8) and 0xFF)
                bSum += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
    }
    result.setPixels(pix, 0, w, 0, 0, w, h)
    return result
}

@Composable
fun MaterialFastScroller(
    listState: LazyListState,
    itemCount: Int,
    headerOffset: Int,
    sectionLabelForIndex: (Int) -> String,
    modifier: Modifier = Modifier,
) {
    if (itemCount < 18) return
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val listFraction by remember(itemCount, headerOffset) {
        derivedStateOf {
            val idx = (listState.firstVisibleItemIndex - headerOffset).coerceIn(0, (itemCount - 1).coerceAtLeast(0))
            if (itemCount <= 1) 0f else idx.toFloat() / (itemCount - 1).toFloat()
        }
    }
    val latestListFraction by rememberUpdatedState(listFraction)
    val fraction = if (dragging) dragFraction else listFraction
    val shownIdx = (fraction * (itemCount - 1)).roundToInt().coerceIn(0, (itemCount - 1).coerceAtLeast(0))
    val bubbleLabel = sectionLabelForIndex(shownIdx)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(36.dp)
            .padding(vertical = 8.dp),
    ) {
        val trackH = (maxHeight - 40.dp).coerceAtLeast(1.dp)
        val latestTrackH by rememberUpdatedState(trackH)
        val thumbY = trackH * fraction

        if (dragging && bubbleLabel.isNotBlank()) {
            Surface(
                shape = CircleShape,
                color = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-42).dp, y = thumbY - 2.dp),
            ) {
                Text(
                    text = bubbleLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = thumbY)
                .size(width = 24.dp, height = 40.dp)
                .pointerInput(itemCount, headerOffset) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            dragFraction = latestListFraction
                            dragging = true
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val parentH = latestTrackH.toPx().coerceAtLeast(1f)
                            val f = (dragFraction + dragAmount / parentH).coerceIn(0f, 1f)
                            dragFraction = f
                            val target = headerOffset + (f * (itemCount - 1)).roundToInt()
                            scope.launch { listState.scrollToItem(target.coerceAtLeast(0)) }
                        },
                    )
                },
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = Modifier
                    .width(if (dragging) 6.dp else 4.dp)
                    .height(if (dragging) 36.dp else 28.dp)
                    .clip(CircleShape)
                    .background(if (dragging) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.45f)),
            )
        }
    }
}

@Composable
fun MaterialEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = scheme.secondaryContainer,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = scheme.onSecondaryContainer,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = scheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onAction,
                shape = CircleShape,
            ) {
                Text(actionLabel)
            }
        }
    }
}
