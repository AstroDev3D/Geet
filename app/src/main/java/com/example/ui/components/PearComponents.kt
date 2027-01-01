package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.Track
import com.example.ui.TrackCover
import com.example.ui.glass.GlassBackdrop
import com.example.ui.glass.glassChip
import com.example.ui.glass.glassSource
import com.example.ui.glass.pearLiquidGlass
import com.example.ui.glass.rememberGlassBackdrop
import com.example.ui.glass.scrollEdge
import com.example.ui.theme.AppTheme
import com.example.ui.theme.buttonGlass
import com.example.ui.utils.LocalReduceMotion
import kotlinx.coroutines.delay

/** Standard horizontal margin matching Pear Music / iOS readable content inset. */
val PearGutter = 20.dp

/** Height of a compact navigation bar below the status bar. */
val PearNavBarHeight = 52.dp

val PearPhoneWidth = 430.dp

@Composable
fun isPearLandscape(): Boolean {
    val config = LocalConfiguration.current
    return config.screenWidthDp > config.screenHeightDp
}

fun pearPhoneWidth(width: Dp): Dp = when {
    width > 600.dp -> 370.dp
    width > PearPhoneWidth -> PearPhoneWidth
    else -> width
}

fun formatPearMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        String.format(java.util.Locale.ROOT, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(java.util.Locale.ROOT, "%d:%02d", m, s)
    }
}

/** Press-to-shrink feedback instead of Material ripples, matching Pear Music / UIKit. */
fun Modifier.bounceClick(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion && enabled) pressedScale else 1f,
        animationSpec = com.example.ui.utils.Motion.pressSpring(),
        label = "pearBounce",
    )
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            onClick = onClick,
        )
}

/**
 * First-appearance animation from Pear Music: content fades in and rises 18dp, staggered
 * by [index]. Runs once per item (`rememberSaveable`), respects `LocalReduceMotion`.
 */
fun Modifier.pearAppear(index: Int = 0): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    var shown by rememberSaveable { mutableStateOf(reduceMotion) }
    val progress = remember { Animatable(if (shown || reduceMotion) 1f else 0f) }
    val rise = with(LocalDensity.current) { 18.dp.toPx() }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
            shown = true
        } else if (!shown) {
            delay((index.coerceAtMost(6) * 45).toLong())
            progress.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = 260f))
            shown = true
        }
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * rise
    }
}

/**
 * Pear Music ScreenScaffold:
 * Large iOS title that collapses into a centered InlineTitleBar over a frosted scroll edge
 * (`BlendMode.DstIn` blur fade) once you scroll past 50dp. Optional floating back button
 * and optional blurred [backdropUrl] (`TintedBackdrop` with glow mode).
 */
@Composable
fun PearScreenScaffold(
    title: String,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    state: LazyListState = rememberLazyListState(),
    backdropUrl: Any? = null,
    backdropGlow: Boolean = false,
    content: LazyListScope.() -> Unit,
) {
    val backdrop = rememberGlassBackdrop()
    val threshold = with(LocalDensity.current) { 50.dp.toPx() }
    val titleIndex = if (onBack != null) 1 else 0
    val collapsed by remember {
        derivedStateOf {
            state.firstVisibleItemIndex > titleIndex ||
                (state.firstVisibleItemIndex == titleIndex && state.firstVisibleItemScrollOffset > threshold)
        }
    }
    val scrolled by remember {
        derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 4 }
    }
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val bg = if (isMaterial) matScheme.background else AppTheme.colors.background
    val tinted = !isMaterial && backdropUrl != null

    Box(modifier.fillMaxSize().background(bg)) {
        Box(
            if (isMaterial) Modifier.fillMaxSize()
            else Modifier.fillMaxSize().glassSource(backdrop, bg),
        ) {
            if (tinted) {
                TintedBackdrop(backdropUrl, glow = backdropGlow) {
                    if (state.firstVisibleItemIndex == 0) state.firstVisibleItemScrollOffset.toFloat() else 2000f
                }
            }
            LazyColumn(
                state = state,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding),
            ) {
                if (onBack != null) {
                    item(key = "nav-space") {
                        Spacer(Modifier.statusBarsPadding().height(PearNavBarHeight - 8.dp))
                    }
                }
                item(key = "large-title") {
                    PearLargeTitle(title, withStatusBar = onBack == null, trailing = trailing)
                }
                content()
            }
        }
        PearInlineTitleBar(
            title = title,
            visible = collapsed,
            backdrop = backdrop,
            scrolled = scrolled,
            tint = if (tinted) AppTheme.colors.background.copy(alpha = 0.30f) else null,
        )
        if (onBack != null) {
            PearGlassIconButton(
                backdrop = backdrop,
                icon = Icons.Rounded.ChevronLeft,
                description = "Back",
                onClick = onBack,
                modifier = Modifier.statusBarsPadding().padding(start = 14.dp, top = 5.dp),
            )
        }
    }
}

@Composable
fun PearInlineTitleBar(
    title: String,
    visible: Boolean,
    backdrop: GlassBackdrop,
    scrolled: Boolean = visible,
    tint: Color? = null,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val c = AppTheme.colors
    val edge by animateFloatAsState(if (scrolled || visible) 1f else 0f, tween(220), label = "pearEdge")
    val text by animateFloatAsState(if (visible) 1f else 0f, tween(200), label = "pearTitle")
    if (edge == 0f && text == 0f) return
    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = edge }
            .then(
                if (isMaterial) {
                    Modifier.background(matScheme.surfaceContainer.copy(alpha = 0.96f))
                } else {
                    Modifier.scrollEdge(
                        backdrop = backdrop,
                        tint = tint ?: c.background.copy(alpha = if (c.isDark) 0.62f else 0.72f),
                        blur = 24.dp,
                        fade = 26.dp,
                    )
                }
            )
            .statusBarsPadding()
            .padding(bottom = if (isMaterial) 0.dp else 26.dp)
            .height(PearNavBarHeight),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            style = if (isMaterial) androidx.compose.material3.MaterialTheme.typography.titleLarge.copy(
                fontSize = com.example.ui.theme.MaterialTokens.headerCollapsedTitleSize,
                fontWeight = FontWeight.Bold,
            ) else AppTheme.type.headline.copy(fontWeight = FontWeight.SemiBold),
            color = if (isMaterial) matScheme.onSurface else c.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .graphicsLayer {
                    alpha = text
                    translationY = (1f - text) * 6.dp.toPx()
                },
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun PearGlassIconButton(
    backdrop: GlassBackdrop,
    icon: ImageVector,
    description: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    tint: Color = AppTheme.colors.label,
    size: Dp = 44.dp,
    iconSize: Dp = 26.dp,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val c = AppTheme.colors
    if (isMaterial) {
        Box(
            modifier
                .size(size.coerceAtLeast(com.example.ui.theme.MaterialTokens.minTouchTarget))
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .clip(CircleShape)
                .background(matScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, description, tint = matScheme.onSurface, modifier = Modifier.size(iconSize))
        }
        return
    }
    Box(
        modifier
            .size(size)
            .then(if (onClick != null) Modifier.bounceClick(pressedScale = 0.86f, onClick = onClick) else Modifier)
            .shadow(10.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.22f))
            .pearLiquidGlass(backdrop, buttonGlass(c.isDark)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun PearBackRow(label: String = "Back", onBack: () -> Unit) {
    val c = AppTheme.colors
    Box(
        Modifier
            .statusBarsPadding()
            .padding(start = 14.dp, top = 5.dp)
            .size(44.dp)
            .bounceClick(pressedScale = 0.86f, onClick = onBack)
            .clip(CircleShape)
            .background(if (c.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.ChevronLeft, label, tint = c.label, modifier = Modifier.size(30.dp))
    }
}

@Composable
fun PearLargeTitle(
    text: String,
    modifier: Modifier = Modifier,
    withStatusBar: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (withStatusBar) Modifier.statusBarsPadding() else Modifier)
            .padding(start = PearGutter, end = PearGutter, top = 16.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = text,
            style = AppTheme.type.largeTitle,
            color = AppTheme.colors.label,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun PearSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = PearGutter, end = PearGutter, top = 26.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = AppTheme.type.title2, color = AppTheme.colors.label)
        if (onClick != null) {
            Icon(
                Icons.Rounded.ChevronRight,
                null,
                tint = AppTheme.colors.secondaryLabel,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
fun PearArtwork(
    coverUrl: String?,
    modifier: Modifier = Modifier,
    corner: Dp = 8.dp,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val c = AppTheme.colors
    val shape = RoundedCornerShape(if (isMaterial && corner < 12.dp) com.example.ui.theme.MaterialTokens.radiusCover else corner)
    Box(
        modifier
            .clip(shape)
            .background(if (isMaterial) matScheme.surfaceContainerHigh else c.elevated)
            .then(if (isMaterial) Modifier else Modifier.border(0.5.dp, c.separator.copy(alpha = 0.35f), shape)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.MusicNote,
            null,
            tint = if (isMaterial) matScheme.onSurfaceVariant.copy(alpha = 0.55f) else c.tertiaryLabel,
            modifier = Modifier.fillMaxSize(0.38f),
        )
        if (!coverUrl.isNullOrBlank()) {
            TrackCover(
                coverUrl = coverUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** iOS 26/27 filter capsules (Regular) or Material 3 Expressive tonal stadium pills (Material). */
@Composable
fun <T> PearFilterChips(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    edge: Dp = PearGutter,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val state = rememberLazyListState()
    val index = options.indexOf(selected).coerceAtLeast(0)
    LaunchedEffect(index) { state.animateScrollToItem((index - 1).coerceAtLeast(0)) }
    LazyRow(
        state = state,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = edge),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(options) { _, option ->
            val isSelected = option == selected
            val c = AppTheme.colors
            val bg by animateColorAsState(
                when {
                    isMaterial && isSelected -> matScheme.secondaryContainer
                    isMaterial -> matScheme.surfaceContainerLow
                    isSelected -> c.label
                    c.isDark -> Color.White.copy(alpha = 0.10f)
                    else -> Color.Black.copy(alpha = 0.06f)
                },
                tween(180),
                label = "pearChipBg",
            )
            val fg by animateColorAsState(
                when {
                    isMaterial && isSelected -> matScheme.onSecondaryContainer
                    isMaterial -> matScheme.onSurfaceVariant
                    isSelected -> c.background
                    else -> c.label
                },
                tween(180),
                label = "pearChipFg",
            )
            Box(
                Modifier
                    .height(if (isMaterial) 36.dp else 34.dp)
                    .bounceClick(pressedScale = 0.92f) {
                        if (!isSelected) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(option)
                        }
                    }
                    .clip(CircleShape)
                    .background(bg)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option),
                    style = if (isMaterial) androidx.compose.material3.MaterialTheme.typography.labelLarge
                    else AppTheme.type.subhead.copy(fontWeight = FontWeight.SemiBold),
                    color = fg,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Pill search field matching Pear Music (Regular) or borderless M3 `surfaceContainerHigh` 28dp pill (Material). */
@Composable
fun PearSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val c = AppTheme.colors
    val height = if (isMaterial) 48.dp else 44.dp
    val corner = if (isMaterial) com.example.ui.theme.MaterialTokens.radiusSheet else 22.dp
    Row(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(corner))
            .background(
                if (isMaterial) matScheme.surfaceContainerHigh
                else if (c.isDark) Color.White.copy(alpha = 0.10f)
                else Color.Black.copy(alpha = 0.055f)
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Rounded.Search,
            null,
            tint = if (isMaterial) matScheme.onSurfaceVariant else c.secondaryLabel,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    placeholder,
                    style = if (isMaterial) androidx.compose.material3.MaterialTheme.typography.bodyLarge else AppTheme.type.body,
                    color = if (isMaterial) matScheme.onSurfaceVariant else c.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = (if (isMaterial) androidx.compose.material3.MaterialTheme.typography.bodyLarge else AppTheme.type.body)
                    .copy(color = if (isMaterial) matScheme.onSurface else c.label),
                cursorBrush = SolidColor(if (isMaterial) matScheme.primary else c.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                Icons.Rounded.Cancel,
                contentDescription = "Clear",
                tint = if (isMaterial) matScheme.onSurfaceVariant else c.secondaryLabel,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onValueChange("") },
            )
        }
    }
}

fun pearGlassCardTint(dark: Boolean) = if (dark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.55f)

@Composable
fun PearGlassGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val c = AppTheme.colors
    if (isMaterial) {
        Column(
            modifier
                .padding(horizontal = PearGutter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(com.example.ui.theme.MaterialTokens.radiusCard))
                .background(matScheme.surfaceContainerLow),
        ) { content() }
        return
    }
    Column(
        modifier
            .padding(horizontal = PearGutter)
            .fillMaxWidth()
            .glassChip(tint = pearGlassCardTint(c.isDark), corner = 22.dp, rim = if (c.isDark) 0.3f else 0.8f),
    ) { content() }
}

/** Play / Shuffle dual pill row matching Pear Music (Regular) or M3 Expressive primary/secondaryContainer (Material). */
@Composable
fun PearPlayShuffleButtons(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = PearGutter),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PearActionPill(Icons.Rounded.PlayArrow, "Play", onPlay, Modifier.weight(1f), primary = true)
        PearActionPill(Icons.Rounded.Shuffle, "Shuffle", onShuffle, Modifier.weight(1f), primary = false)
    }
}

@Composable
private fun PearActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    primary: Boolean,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val c = AppTheme.colors
    val bg = when {
        isMaterial && primary -> matScheme.primary
        isMaterial -> matScheme.secondaryContainer
        primary -> c.accent
        c.isDark -> Color.White.copy(alpha = 0.11f)
        else -> Color.Black.copy(alpha = 0.055f)
    }
    val fg = when {
        isMaterial && primary -> matScheme.onPrimary
        isMaterial -> matScheme.onSecondaryContainer
        primary -> Color.White
        else -> c.accent
    }
    Row(
        modifier
            .height(48.dp)
            .bounceClick(onClick = onClick)
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = if (isMaterial) androidx.compose.material3.MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            else AppTheme.type.headline,
            color = fg,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PearEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: Pair<String, () -> Unit>? = null,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val c = AppTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isMaterial) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(matScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = matScheme.onPrimaryContainer, modifier = Modifier.size(34.dp))
            }
        } else {
            Icon(icon, null, tint = c.tertiaryLabel, modifier = Modifier.size(56.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            title,
            style = if (isMaterial) androidx.compose.material3.MaterialTheme.typography.titleLarge else AppTheme.type.title3,
            color = if (isMaterial) matScheme.onSurface else c.label,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            message,
            style = if (isMaterial) androidx.compose.material3.MaterialTheme.typography.bodyMedium else AppTheme.type.subhead,
            color = if (isMaterial) matScheme.onSurfaceVariant else c.secondaryLabel,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            if (isMaterial) {
                androidx.compose.material3.FilledTonalButton(onClick = action.second) {
                    Text(action.first)
                }
            } else {
                Text(
                    action.first,
                    style = AppTheme.type.headline,
                    color = c.accent,
                    modifier = Modifier.clickable(onClick = action.second).padding(8.dp),
                )
            }
        }
    }
}

/** Accent circle badge with live equalizer bars over the playing track's artwork. */
@Composable
fun PearNowPlayingBadge(
    isCurrent: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!isCurrent) return
    Box(
        modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(AppTheme.colors.accent),
        contentAlignment = Alignment.Center,
    ) {
        SoundWaveEqualizer(
            isPlaying = isPlaying,
            color = Color.White,
            barCount = 3,
            height = 11.dp,
            barWidth = 2.5.dp,
        )
    }
}

/**
 * Shared playlist artwork resolution used consistently across Home, Playlists, and PlaylistDetail:
 * 1. Custom playlist artwork (verifies `file://` or absolute path still exists on disk).
 * 2. Distinct non-blank track artwork belonging to this playlist (up to 4 for 2×2 collage).
 */
fun resolvePlaylistCovers(
    customArtworkUri: String?,
    tracks: List<Track>,
): List<String> {
    val custom = customArtworkUri?.trim()?.takeIf { it.isNotEmpty() }
    val customReadable = custom?.let { raw ->
        when {
            raw.startsWith("file://") -> {
                val decoded = runCatching { android.net.Uri.parse(raw).path }.getOrNull()
                    ?: raw.removePrefix("file://")
                java.io.File(decoded).exists()
            }
            raw.startsWith("/") -> java.io.File(raw).exists()
            else -> true
        }
    } == true
    return if (customReadable) {
        listOf(custom)
    } else {
        tracks.mapNotNull { it.coverUrl.trim().takeIf(String::isNotEmpty) }.distinct().take(4)
    }
}

/** 2×2 collage of up to 4 covers (or single cover / gradient icon fallback). */
@Composable
fun BoxScope.PearCollageArt(
    covers: List<String>,
    icon: ImageVector,
    iconSize: Dp = 52.dp,
    fallbackCovers: List<String> = emptyList(),
) {
    val primarySingle = covers.singleOrNull()
    var primaryFailed by remember(primarySingle) { mutableStateOf(false) }
    val effectiveCovers = if (primaryFailed && fallbackCovers.isNotEmpty()) fallbackCovers else covers
    when {
        effectiveCovers.size >= 4 -> Column(Modifier.fillMaxSize()) {
            effectiveCovers.take(4).chunked(2).forEach { pair ->
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    pair.forEach { url ->
                        TrackCover(
                            coverUrl = url,
                            contentDescription = null,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                        )
                    }
                }
            }
        }
        effectiveCovers.size == 3 -> Row(Modifier.fillMaxSize()) {
            TrackCover(
                coverUrl = effectiveCovers[0],
                contentDescription = null,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            Column(Modifier.weight(1f).fillMaxHeight()) {
                TrackCover(
                    coverUrl = effectiveCovers[1],
                    contentDescription = null,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                TrackCover(
                    coverUrl = effectiveCovers[2],
                    contentDescription = null,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
        effectiveCovers.size == 2 -> Row(Modifier.fillMaxSize()) {
            TrackCover(
                coverUrl = effectiveCovers[0],
                contentDescription = null,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            TrackCover(
                coverUrl = effectiveCovers[1],
                contentDescription = null,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        effectiveCovers.isNotEmpty() -> TrackCover(
            coverUrl = effectiveCovers.first(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            onLoadFailed = if (effectiveCovers === covers && fallbackCovers.isNotEmpty()) {
                { failed -> primaryFailed = failed }
            } else {
                null
            },
        )
        else -> Icon(
            icon,
            null,
            tint = Color.White.copy(alpha = 0.90f),
            modifier = Modifier.align(Alignment.Center).size(iconSize),
        )
    }
}

/** Pear Music square song card for horizontal shelves (~2.2 visible). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PearTrackCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val c = AppTheme.colors
    Column(
        modifier.combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
            onLongClick = onLongClick,
        ),
    ) {
        Box {
            PearArtwork(track.coverUrl, Modifier.fillMaxWidth().aspectRatio(1f), corner = 10.dp)
            PearNowPlayingBadge(
                isCurrent = isCurrent,
                isPlaying = isPlaying,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            track.title,
            style = AppTheme.type.footnote.copy(fontWeight = FontWeight.Medium),
            color = if (isCurrent) c.accent else c.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            track.artist.ifBlank { "Local Audio" },
            style = AppTheme.type.footnote,
            color = c.secondaryLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Pear Music horizontal song shelf with snap fling (~2.2 cards visible). */
@Composable
fun PearTrackShelf(
    title: String,
    tracks: List<Track>,
    currentTrackId: Int?,
    isPlaying: Boolean,
    onHeaderClick: (() -> Unit)? = null,
    onPlay: (List<Track>, Int) -> Unit,
    onLongClick: ((Track) -> Unit)? = null,
) {
    if (tracks.isEmpty()) return
    Column {
        PearSectionHeader(title, onClick = onHeaderClick)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cardWidth = (pearPhoneWidth(maxWidth) - PearGutter - 12.dp * 2) / 2.2f
            val state = rememberLazyListState()
            LazyRow(
                state = state,
                contentPadding = PaddingValues(horizontal = PearGutter),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Start),
            ) {
                itemsIndexed(tracks, key = { _, t -> "shelf-${t.id}" }) { i, track ->
                    PearTrackCard(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying,
                        modifier = Modifier.width(cardWidth),
                        onLongClick = onLongClick?.let { cb -> { cb(track) } },
                        onClick = { onPlay(tracks, i) },
                    )
                }
            }
        }
    }
}

/** Pear Music 4-row paged Quick Picks shelf. */
@Composable
fun PearQuickPicksShelf(
    title: String,
    tracks: List<Track>,
    currentTrackId: Int?,
    onHeaderClick: (() -> Unit)? = null,
    onPlay: (List<Track>, Int) -> Unit,
    onMore: (Track) -> Unit,
    onMoreAt: ((Track, androidx.compose.ui.geometry.Offset) -> Unit)? = null,
) {
    if (tracks.isEmpty()) return
    val c = AppTheme.colors
    val rows = tracks.size.coerceAtMost(4)
    Column {
        PearSectionHeader(title, onClick = onHeaderClick)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val itemWidth = pearPhoneWidth(maxWidth) - PearGutter * 2 - 28.dp
            val state = rememberLazyGridState()
            LazyHorizontalGrid(
                rows = GridCells.Fixed(rows),
                state = state,
                modifier = Modifier.height(64.dp * rows),
                contentPadding = PaddingValues(horizontal = PearGutter),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(tracks, key = { _, t -> "qp-${t.id}" }) { i, track ->
                    val isCurrent = track.id == currentTrackId
                    var moreCoords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
                    Row(
                        Modifier
                            .width(itemWidth)
                            .height(64.dp)
                            .clickable { onPlay(tracks, i) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PearArtwork(track.coverUrl, Modifier.size(50.dp), corner = 7.dp)
                        Spacer(Modifier.width(12.dp))
                        Box(Modifier.weight(1f).height(64.dp), contentAlignment = Alignment.CenterStart) {
                            Column {
                                Text(
                                    track.title,
                                    style = AppTheme.type.callout,
                                    color = if (isCurrent) c.accent else c.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    track.artist.ifBlank { "Local Audio" },
                                    style = AppTheme.type.footnote,
                                    color = c.secondaryLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            HorizontalDivider(
                                Modifier.align(Alignment.BottomStart),
                                thickness = 0.5.dp,
                                color = c.separator.copy(alpha = if (c.isDark) 0.55f else 0.7f),
                            )
                        }
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .onGloballyPositioned { moreCoords = it }
                                .clickable {
                                    val coords = moreCoords
                                    if (onMoreAt != null && coords != null && coords.isAttached) {
                                        onMoreAt(
                                            track,
                                            coords.localToRoot(
                                                androidx.compose.ui.geometry.Offset(
                                                    coords.size.width * 0.5f,
                                                    coords.size.height * 0.5f,
                                                ),
                                            ),
                                        )
                                    } else {
                                        onMore(track)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.MoreHoriz,
                                contentDescription = "More",
                                tint = c.secondaryLabel,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pear Music's signature tall "Top Picks" card: square cover melts into a blurred
 * lower caption band using `SoftBlurTransformation` + `BlendMode.DstIn`.
 */
@Composable
fun PearTopPickCard(
    label: String,
    title: String,
    coverUrl: String?,
    fallbackGradient: List<Color>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .aspectRatio(0.74f)
            .bounceClick(pressedScale = 0.96f, onClick = onClick)
            .clip(shape)
            .background(Brush.linearGradient(fallbackGradient)),
    ) {
        if (!coverUrl.isNullOrBlank()) {
            TrackCover(
                coverUrl = coverUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            )
            PearBlurredImage(
                coverData = coverUrl,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.52f to Color.Transparent,
                                0.72f to Color.Black,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.48f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.56f),
                    )
                ),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(
                label.uppercase(java.util.Locale.ROOT),
                style = AppTheme.type.caption.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
                color = Color.White.copy(alpha = 0.76f),
                maxLines = 1,
            )
            Text(
                title,
                style = AppTheme.type.title3,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Big featured hero card with artwork + bottom scrim (Pear Music HeroCard). */
@Composable
fun PearHeroTrackCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .aspectRatio(1f)
            .bounceClick(pressedScale = 0.97f, onClick = onClick)
            .clip(shape)
            .background(AppTheme.colors.elevated),
    ) {
        if (track.coverUrl.isNotBlank()) {
            TrackCover(
                coverUrl = track.coverUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))),
        )
        PearNowPlayingBadge(
            isCurrent = isCurrent,
            isPlaying = isPlaying,
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(
                track.title,
                style = AppTheme.type.title3,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                track.artist.ifBlank { "Local Audio" },
                style = AppTheme.type.subhead,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Apple Music-style library menu row: accent symbol, large label, chevron, inset hairline. */
@Composable
fun PearLibraryMenuRow(
    icon: ImageVector,
    label: String,
    count: Int? = null,
    showDivider: Boolean = true,
    onClick: () -> Unit,
) {
    val c = AppTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = PearGutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(16.dp))
        Box(Modifier.weight(1f).height(54.dp)) {
            Row(
                Modifier.fillMaxWidth().align(Alignment.CenterStart).padding(end = PearGutter - 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    style = AppTheme.type.title3.copy(fontWeight = FontWeight.Normal),
                    color = c.label,
                    modifier = Modifier.weight(1f),
                )
                if (count != null && count > 0) {
                    Text(
                        "$count",
                        style = AppTheme.type.body,
                        color = c.secondaryLabel,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = c.tertiaryLabel, modifier = Modifier.size(24.dp))
            }
            if (showDivider) {
                HorizontalDivider(
                    Modifier.align(Alignment.BottomStart),
                    thickness = 0.5.dp,
                    color = c.separator.copy(alpha = if (c.isDark) 0.55f else 0.7f),
                )
            }
        }
    }
}

/** Pinned collage card for LibraryScreen matching Pear Music's PinnedCard. */
@Composable
fun PearPinnedCard(
    title: String,
    subtitle: String,
    covers: List<String>,
    icon: ImageVector,
    gradient: List<Color>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .aspectRatio(1f)
            .bounceClick(pressedScale = 0.96f, onClick = onClick)
            .clip(shape)
            .background(Brush.linearGradient(gradient)),
    ) {
        PearCollageArt(covers = covers, icon = icon, iconSize = 52.dp)
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.72f))),
        )
        if (covers.isNotEmpty()) {
            Box(
                Modifier
                    .padding(10.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(gradient)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(17.dp))
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 12.dp, vertical = 11.dp)) {
            Text(
                title,
                style = AppTheme.type.subhead.copy(fontWeight = FontWeight.Bold, lineHeight = 17.sp),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = AppTheme.type.caption,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Collection list row (album, playlist, artist) matching Pear Music's CollectionRow. */
@Composable
fun PearCollectionRow(
    title: String,
    subtitle: String?,
    coverUrl: String?,
    isArtist: Boolean = false,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = AppTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = PearGutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PearArtwork(
            coverUrl = coverUrl,
            modifier = Modifier.size(if (isArtist) 50.dp else 58.dp),
            corner = if (isArtist) 25.dp else 7.dp,
        )
        Spacer(Modifier.width(14.dp))
        Box(Modifier.weight(1f).height(if (isArtist) 64.dp else 74.dp)) {
            Row(
                Modifier.fillMaxWidth().align(Alignment.CenterStart).padding(end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = AppTheme.type.callout.copy(fontSize = 17.sp),
                        color = c.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    subtitle?.let {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            it,
                            style = AppTheme.type.subhead.copy(fontSize = 14.sp),
                            color = c.secondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = c.tertiaryLabel, modifier = Modifier.size(22.dp))
            }
            if (showDivider) {
                HorizontalDivider(
                    Modifier.align(Alignment.BottomStart),
                    thickness = 0.5.dp,
                    color = c.separator.copy(alpha = if (c.isDark) 0.55f else 0.7f),
                )
            }
        }
    }
}

/** Big centered list cover header for Liked / Recent / Playlists matching Pear Music's ListCover. */
@Composable
fun PearListCover(
    covers: List<String>,
    icon: ImageVector,
    gradient: List<Color>,
    subtitle: String,
) {
    val c = AppTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val shape = RoundedCornerShape(18.dp)
        Box(
            Modifier
                .size(if (isPearLandscape()) 150.dp else 210.dp)
                .shadow(28.dp, shape, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.5f))
                .clip(shape)
                .background(Brush.linearGradient(gradient)),
        ) {
            PearCollageArt(covers = covers, icon = icon, iconSize = 84.dp)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            subtitle.uppercase(java.util.Locale.ROOT),
            style = AppTheme.type.caption.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
            color = c.secondaryLabel,
        )
    }
}
