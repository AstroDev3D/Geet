package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.settings.LocalGeetSettings
import com.example.ui.theme.AppTheme
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.MornyeMotion
import com.example.ui.utils.Motion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

private val MornyeBarHeight = 64.dp
private val MornyeCompactSize = 52.dp
private val MornyeMiniHeight = 58.dp
private val MornyeChromeGap = 8.dp
private const val MornyeFoldedThreshold = 0.995f
private const val MornyeLandingDistance = 0.18f
private val PearTapUp = Any()

/**
 * Scroll controller mirroring Mornye's `MornyeChromeController`:
 * - Only deliberate vertical user drags (`>= 28px` down) minimize the floating chrome.
 * - Deliberate upward drag or returning near top expands it cleanly.
 * - Horizontal row drags and programmatic scrolls never collapse the bar.
 */
@Stable
class FloatingTabBarScrollConnection : NestedScrollConnection {
    var isScrollingDown by mutableStateOf(false)
        private set

    private var accumulatedDelta = 0f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        val dy = available.y
        if (abs(dy) < 1f || abs(available.x) > abs(dy) * 1.4f) return Offset.Zero
        if (dy < 0f) {
            accumulatedDelta = if (accumulatedDelta < 0f) accumulatedDelta + dy else dy
            if (accumulatedDelta <= -28f) {
                isScrollingDown = true
                accumulatedDelta = 0f
            }
        } else {
            accumulatedDelta = if (accumulatedDelta > 0f) accumulatedDelta + dy else dy
            if (accumulatedDelta >= 22f) {
                isScrollingDown = false
                accumulatedDelta = 0f
            }
        }
        return Offset.Zero
    }

    fun reset() {
        accumulatedDelta = 0f
        isScrollingDown = false
    }
}

@Composable
fun rememberFloatingTabBarScrollConnection(): FloatingTabBarScrollConnection =
    remember { FloatingTabBarScrollConnection() }

/**
 * Unified Mornye smoked-glass floating bottom chrome matching the reference screenshot:
 * - At rest: TWO stacked full-width smoked-glass stadium pills with a tight 8dp gap:
 *   - Top pill: `FloatingMiniPlayer` (58dp)
 *   - Bottom pill: unified capsule (64dp) housing ALL destinations INCLUDING `Search`
 *     (`Home | Library | Playlists | Search`) — no detached search island at rest!
 * - Active selection pill: dark smoked well (`Black 0.44f`) on dark / crisp white on light,
 *   accent icon & label, pure white inactive icons & labels.
 * - On downward scroll (`isMinimized`): folds smoothly on `MornyeMotion.glassMorphSpring`
 *   into a 52dp leading active-tab circle + inline 52dp mini-player + 52dp trailing Search circle.
 */
@Composable
fun PearBottomChrome(
    items: List<NavItemData>,
    pagerState: PagerState,
    showNavigationBar: Boolean,
    showPlayerAccessory: Boolean,
    isMinimized: Boolean,
    isReducedTransparency: Boolean,
    onSelect: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    onExpandBar: () -> Unit,
    onSearchClick: (() -> Unit)?,
    backdropFrozen: () -> Boolean,
    playerAccessory: @Composable (compact: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isOnSubRoute: Boolean = false,
    highlightTabIndex: Int? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val geetSettings = LocalGeetSettings.current
    val effectiveMinimized = showNavigationBar && showPlayerAccessory && isMinimized && !reduceMotion

    val barItems = remember(items, onSearchClick != null) {
        if (onSearchClick != null) {
            items + NavItemData(
                label = "Search",
                route = "search",
                selectedIconRes = SolarIcons.Search,
                unselectedIconRes = SolarIcons.Search,
            )
        } else {
            items
        }
    }
    val searchSlotIndex = if (onSearchClick != null) barItems.lastIndex else -1

    val collapseAnim = remember { Animatable(if (effectiveMinimized) 1f else 0f) }
    LaunchedEffect(effectiveMinimized, reduceMotion, animSpeed) {
        val target = if (effectiveMinimized) 1f else 0f
        if (reduceMotion) {
            collapseAnim.snapTo(target)
        } else {
            collapseAnim.animateTo(
                targetValue = target,
                animationSpec = MornyeMotion.glassMorphSpring(animSpeed),
            )
        }
    }

    val rawFold = collapseAnim.value
    val clamped = rawFold.coerceIn(0f, 1f)
    val amount = when {
        clamped > MornyeFoldedThreshold -> 1f
        clamped < 0.005f -> 0f
        else -> clamped
    }
    // Velocity-driven elastic capsule stretch mirroring Mornye's `_stretchCapsule`
    val capsuleGrown = clamped.pow(0.6f) * (1f + abs(rawFold - clamped) * 2f)
    val stretch = (abs(collapseAnim.velocity) * 0.045f).coerceIn(0f, 0.28f)
    val sideScaleX = if (amount >= 1f) (capsuleGrown * (1f + stretch)).coerceAtLeast(0.85f) else 1f
    val sideScaleY = if (amount >= 1f) (capsuleGrown * (1f - stretch * 0.6f)).coerceAtLeast(0.85f) else 1f

    // Tab foreground leaves early so labels never squish as the unified capsule narrows
    val fullTabAlpha = (1f - amount / 0.45f).coerceIn(0f, 1f)
    val compactIconAlpha = Motion.smoothStep(Motion.subProgress(amount, 0.36f, 0.85f))
    val isMiniCompact = amount > 0.5f

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val totalWidth = maxWidth
        val searchEnabled = onSearchClick != null
        val totalHeight = (if (showNavigationBar) MornyeBarHeight else 0.dp) +
            (if (showPlayerAccessory) MornyeMiniHeight + (if (showNavigationBar) MornyeChromeGap else 0.dp) else 0.dp)

        // Expanded unified capsule spans full width -> folds to 52dp leading circle
        val rowHeight = MornyeBarHeight + (MornyeCompactSize - MornyeBarHeight) * amount
        val tabWidth = totalWidth + (MornyeCompactSize - totalWidth) * amount

        // Single surviving mini-player morphs smoothly inline using Mornye's 60dp side insets
        val sideInset = 60.dp * amount
        val trailingInset = if (searchEnabled) 60.dp * amount else 0.dp
        val miniW = (totalWidth - sideInset - trailingInset).coerceAtLeast(88.dp)
        val miniH = MornyeMiniHeight + (MornyeCompactSize - MornyeMiniHeight) * amount
        val miniY = ((totalHeight - MornyeCompactSize).coerceAtLeast(0.dp)) * amount

        val barCount = barItems.size.coerceAtLeast(1)
        val activeTabIdx = (highlightTabIndex ?: pagerState.currentPage)
            .coerceIn(0, (items.size - 1).coerceAtLeast(0))
        val activeItem = items.getOrNull(activeTabIdx) ?: items.firstOrNull()
        val tabInnerInset = 6.dp
        val fullIconCenterX = tabInnerInset + (totalWidth - tabInnerInset * 2) / barCount * (activeTabIdx + 0.5f)
        val leadingCircleX = ((fullIconCenterX - MornyeCompactSize * 0.5f) * (1f - amount)).coerceAtLeast(0.dp)
        val fullSearchCenterX = if (searchSlotIndex >= 0) {
            tabInnerInset + (totalWidth - tabInnerInset * 2) / barCount * (searchSlotIndex + 0.5f)
        } else {
            totalWidth - MornyeCompactSize * 0.5f
        }
        val searchCircleEndOffset = (((totalWidth - fullSearchCenterX) - MornyeCompactSize * 0.5f) * (1f - amount)).coerceAtLeast(0.dp)

        val handleSelect: (Int) -> Unit = { idx ->
            if (idx == searchSlotIndex && onSearchClick != null) {
                onSearchClick()
            } else {
                onSelect(idx.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
            }
        }
        val handlePreview: (Int) -> Unit = { idx ->
            if (idx != searchSlotIndex) {
                onPreview(idx.coerceIn(0, (items.size - 1).coerceAtLeast(0)))
            }
        }

        Box(Modifier.fillMaxWidth().height(totalHeight.coerceAtLeast(0.dp))) {
            // 1. Unified full-width Mornye smoked-glass tab bar capsule (Home | Library | Playlists | Search)
            if (showNavigationBar && amount < 1f) {
                MornyeGlassTabBar(
                    items = barItems,
                    pagerState = pagerState,
                    isReducedTransparency = isReducedTransparency,
                    showOutlines = geetSettings.mornyeGlassOutlines,
                    backdropFrozen = backdropFrozen,
                    onSelect = handleSelect,
                    onPreview = handlePreview,
                    fullTabAlpha = fullTabAlpha,
                    isOnSubRoute = isOnSubRoute,
                    highlightTabIndex = highlightTabIndex,
                    nonPagerSlotIndex = searchSlotIndex,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .width(tabWidth)
                        .height(rowHeight),
                )
            }

            // 2. Leading 52dp active-tab circle (appears seamlessly when scrolling down)
            if (showNavigationBar && amount > 0.01f) {
                val c = AppTheme.colors
                val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                val effectiveConfig = rememberNavGlassConfig(LocalGlassEffectConfig.current, isDark, isReducedTransparency)
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = leadingCircleX)
                        .size(MornyeCompactSize)
                        .graphicsLayer {
                            alpha = compactIconAlpha
                            scaleX = sideScaleX
                            scaleY = sideScaleY
                            shadowElevation = 20.dp.toPx() * compactIconAlpha
                            shape = CircleShape
                            ambientShadowColor = Color.Black.copy(alpha = 0.28f)
                            spotShadowColor = Color.Black.copy(alpha = 0.36f)
                        }
                        .then(
                            if (compactIconAlpha > 0.05f) {
                                Modifier.bounceClick(pressedScale = 0.86f, onClick = onExpandBar)
                            } else {
                                Modifier
                            }
                        )
                        .liquidGlass(
                            config = effectiveConfig,
                            shape = CircleShape,
                            applyEdgeEffects = geetSettings.mornyeFullLiquidGlass,
                            blurRadiusDp = effectiveConfig.blurRadius,
                            highlightAlpha = if (isDark) 0.36f else 0.78f,
                            backdropScale = 0.5f,
                            frozen = backdropFrozen,
                            drawShadow = false,
                        )
                        .mornyeGlassRim(
                            isDark = isDark,
                            cornerRadius = 26.dp,
                            enabled = geetSettings.mornyeGlassOutlines,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val iconRes = activeItem?.selectedIconRes ?: activeItem?.unselectedIconRes
                    if (iconRes != null) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = activeItem?.label,
                            tint = c.accent,
                            modifier = Modifier.size(25.dp),
                        )
                    }
                }
            }

            // 3. Single surviving Mini-Player capsule (identical width above tab bar, morphs inline on scroll)
            AnimatedVisibility(
                visible = showPlayerAccessory,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f),
                modifier = Modifier
                    .offset(x = sideInset, y = miniY)
                    .width(miniW)
                    .height(miniH),
            ) {
                playerAccessory(isMiniCompact)
            }

            // 4. Trailing 52dp Search circle (slides out from the Search slot on downward scroll)
            if (showNavigationBar && searchEnabled && amount > 0.01f) {
                DetachedSearchCircle(
                    onClick = onSearchClick!!,
                    isReducedTransparency = isReducedTransparency,
                    showOutlines = geetSettings.mornyeGlassOutlines,
                    fullLiquidGlass = geetSettings.mornyeFullLiquidGlass,
                    backdropFrozen = backdropFrozen,
                    sizeDp = MornyeCompactSize.value.roundToInt(),
                    alpha = compactIconAlpha,
                    scaleX = if (amount >= 1f) sideScaleX else 1f,
                    scaleY = if (amount >= 1f) sideScaleY else 1f,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = -searchCircleEndOffset),
                )
            }
        }
    }
}

@Composable
internal fun MornyeGlassTabBar(
    items: List<NavItemData>,
    pagerState: PagerState,
    isReducedTransparency: Boolean,
    showOutlines: Boolean,
    backdropFrozen: () -> Boolean,
    onSelect: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    modifier: Modifier,
    fullTabAlpha: Float = 1f,
    isOnSubRoute: Boolean = false,
    highlightTabIndex: Int? = null,
    nonPagerSlotIndex: Int = -1,
) {
    val geetSettings = LocalGeetSettings.current
    val glassConfig = LocalGlassEffectConfig.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val effectiveConfig = rememberNavGlassConfig(glassConfig, isDark, isReducedTransparency)
    var lift by remember { mutableFloatStateOf(0f) }

    Box(
        modifier
            .graphicsLayer {
                scaleX = 1f + 0.025f * lift
                scaleY = 1f + 0.060f * lift
                shadowElevation = 24.dp.toPx()
                shape = CircleShape
                ambientShadowColor = Color.Black.copy(alpha = 0.30f)
                spotShadowColor = Color.Black.copy(alpha = 0.38f)
            }
            .liquidGlass(
                config = effectiveConfig,
                shape = CircleShape,
                applyEdgeEffects = geetSettings.mornyeFullLiquidGlass,
                blurRadiusDp = effectiveConfig.blurRadius,
                highlightAlpha = if (isDark) (0.34f + 0.22f * lift) else 0.78f,
                backdropScale = 0.5f,
                frozen = backdropFrozen,
                drawShadow = false,
            )
            .mornyeGlassRim(
                isDark = isDark,
                cornerRadius = 32.dp,
                enabled = showOutlines,
                skipContactWhenLens = geetSettings.mornyeFullLiquidGlass,
            )
            .testTag("bottom_navigation_bar"),
    ) {
        if (fullTabAlpha > 0.01f) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = fullTabAlpha }) {
                MornyeTabRow(
                    items = items,
                    pagerState = pagerState,
                    isOnSubRoute = isOnSubRoute,
                    highlightTabIndex = highlightTabIndex,
                    nonPagerSlotIndex = nonPagerSlotIndex,
                    onSelect = onSelect,
                    onPreview = onPreview,
                    onLift = { lift = it },
                )
            }
        }
    }
}

/**
 * Reusable static preview tab bar used in Settings → Appearance's Mornye ThemePreviewCard.
 */
@Composable
fun MornyePreviewTabBar(
    items: List<Pair<Int, String>>,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
) {
    val c = AppTheme.colors
    val isDark = c.isDark
    val capsuleBg = if (isDark) Color(0xFF141418).copy(alpha = 0.86f) else Color(0xFFFBFBFD).copy(alpha = 0.94f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .shadow(10.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.22f), spotColor = Color.Black.copy(alpha = 0.28f))
            .clip(CircleShape)
            .background(capsuleBg)
            .mornyeGlassRim(isDark = isDark, cornerRadius = 30.dp, enabled = true)
            .padding(horizontal = 6.dp, vertical = 5.dp),
    ) {
        Row(Modifier.fillMaxSize()) {
            items.forEachIndexed { i, (iconRes, label) ->
                val active = i == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            if (active) {
                                if (isDark) Color.Black.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.88f)
                            } else {
                                Color.Transparent
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = label,
                            tint = if (active) c.accent else if (isDark) Color.White else c.label,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = AppTheme.type.caption2.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                            color = if (active) c.accent else if (isDark) Color.White else c.label,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * MornyeSelectionPill-powered TabRow matching `photo-20261228-232511-4e8fok.jpg`:
 * - Dark smoked well (`Black 0.44f`) behind the active tab icon & accent label.
 * - Velocity-carrying spring (`carrySpring`) glides between slots with release velocity handoff.
 * - Lens swells (`+22% W / +26% H` + subtle rim catchlight) while pressed/dragged/carrying.
 */
@Composable
private fun MornyeTabRow(
    items: List<NavItemData>,
    pagerState: PagerState,
    isOnSubRoute: Boolean,
    highlightTabIndex: Int?,
    nonPagerSlotIndex: Int,
    onSelect: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    onLift: (Float) -> Unit,
) {
    val c = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val scope = rememberCoroutineScope()
    val select by rememberUpdatedState(onSelect)
    val onSubRouteState by rememberUpdatedState(isOnSubRoute)

    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 5.dp)) {
        val count = items.size.coerceAtLeast(1)
        val pagerMax = (if (nonPagerSlotIndex >= 0) count - 2 else count - 1).coerceAtLeast(0)
        val itemWidth = maxWidth / count
        val itemPx = with(density) { itemWidth.toPx() }.coerceAtLeast(1f)
        val widthPx = itemPx * count

        val rawPagePos = highlightTabIndex?.toFloat()
            ?: (pagerState.currentPage + pagerState.currentPageOffsetFraction)
        val targetSlot = rawPagePos.coerceIn(0f, pagerMax.toFloat())

        val slideAnim = remember { Animatable(targetSlot) }
        var dragging by remember { mutableStateOf(false) }
        var pressed by remember { mutableStateOf(false) }
        var hovered by remember { mutableIntStateOf(-1) }
        var landed by remember { mutableStateOf(true) }

        LaunchedEffect(targetSlot, dragging, reduceMotion, animSpeed) {
            if (!dragging) {
                if (reduceMotion) {
                    slideAnim.snapTo(targetSlot)
                    landed = true
                } else if (pagerState.isScrollInProgress && highlightTabIndex == null) {
                    slideAnim.snapTo(targetSlot)
                    landed = true
                } else {
                    landed = false
                    slideAnim.animateTo(
                        targetValue = targetSlot,
                        animationSpec = MornyeMotion.carrySpring(animSpeed),
                    ) {
                        if (abs(value - targetSlot) <= MornyeLandingDistance) landed = true
                    }
                    landed = true
                }
            }
        }

        val lifted = (pressed || dragging || !landed) && !reduceMotion
        val lift by animateFloatAsState(
            targetValue = if (lifted) 1f else 0f,
            animationSpec = if (reduceMotion) tween(Motion.ReducedMotionFadeMs) else MornyeMotion.fastSpring(animSpeed),
            label = "mornyeLensLift",
        )
        LaunchedEffect(lift) { onLift(lift) }

        val slotPos = slideAnim.value.coerceIn(0f, (count - 1).toFloat())
        val centerPx = (slotPos + 0.5f) * itemPx

        fun indexAt(x: Float) = (x / itemPx).toInt().coerceIn(0, count - 1)

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(count, itemPx, nonPagerSlotIndex) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val tapped = indexAt(down.position.x)
                        if (onSubRouteState) {
                            pressed = true
                            val up = waitForUpOrCancellation()
                            pressed = false
                            if (up != null) {
                                up.consume()
                                select(indexAt(up.position.x))
                            }
                            return@awaitEachGesture
                        }

                        try {
                            pressed = true
                            val tracker = VelocityTracker()
                            tracker.addPosition(down.uptimeMillis, down.position)
                            val outcome = withTimeoutOrNull(180L) {
                                awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: PearTapUp
                            }
                            if (outcome === PearTapUp) {
                                val release = currentEvent.changes.firstOrNull { it.id == down.id }
                                if (release != null && !release.pressed && !release.isConsumed) {
                                    select(tapped)
                                }
                                return@awaitEachGesture
                            }
                            val downChange = currentEvent.changes.firstOrNull { it.id == down.id }
                            if (downChange == null || !downChange.pressed) {
                                if (downChange != null && !downChange.isConsumed) {
                                    select(tapped)
                                }
                                return@awaitEachGesture
                            }

                            dragging = true
                            hovered = tapped
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val startSlot = ((down.position.x.coerceIn(itemPx * 0.5f, widthPx - itemPx * 0.5f) / itemPx) - 0.5f)
                                .coerceIn(0f, (count - 1).toFloat())
                            scope.launch { slideAnim.snapTo(startSlot) }

                            drag(down.id) { change ->
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                val clampedX = change.position.x.coerceIn(itemPx * 0.5f, widthPx - itemPx * 0.5f)
                                val nextSlot = ((clampedX / itemPx) - 0.5f).coerceIn(0f, (count - 1).toFloat())
                                scope.launch { slideAnim.snapTo(nextSlot) }
                                val idx = indexAt(clampedX)
                                if (idx != hovered) {
                                    hovered = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            val vxSlotsPerSec = (tracker.calculateVelocity().x / itemPx).coerceIn(-8f, 8f)
                            val target = hovered.coerceIn(0, count - 1)
                            dragging = false
                            pressed = false
                            hovered = -1
                            select(target)
                            if (!reduceMotion && target != nonPagerSlotIndex) {
                                val settleSlot = target.toFloat()
                                scope.launch {
                                    landed = false
                                    try {
                                        slideAnim.animateTo(
                                            targetValue = settleSlot,
                                            initialVelocity = vxSlotsPerSec,
                                            animationSpec = MornyeMotion.carrySpring(animSpeed),
                                        ) {
                                            if (abs(value - settleSlot) <= MornyeLandingDistance) landed = true
                                        }
                                    } finally {
                                        landed = true
                                    }
                                }
                            }
                        } finally {
                            dragging = false
                            pressed = false
                            hovered = -1
                        }
                    }
                },
        ) {
            // Active dark smoked well (`Black 0.42f` matching Mornye v5.6.7 mornye_chrome.dart:861)
            val restPillColor = if (c.isDark) {
                Color.Black.copy(alpha = 0.42f - 0.14f * lift)
            } else {
                Color.White.copy(alpha = 0.88f - 0.18f * lift)
            }
            Box(
                Modifier
                    .offset { IntOffset((centerPx - itemPx * 0.5f).roundToInt(), 0) }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = 1f + 0.28f * lift
                        scaleY = 1f + 0.34f * lift
                    }
                    .shadow(
                        elevation = (10f * lift).dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.28f),
                        spotColor = Color.Black.copy(alpha = 0.34f),
                    )
                    .clip(CircleShape)
                    .background(restPillColor)
                    .border(
                        width = (0.5f + 0.5f * lift).dp,
                        color = if (c.isDark) {
                            Color.White.copy(alpha = 0.06f + 0.48f * lift)
                        } else {
                            Color.Black.copy(alpha = 0.06f).let { if (lift > 0.1f) Color.White.copy(alpha = 0.7f * lift) else it }
                        },
                        shape = CircleShape,
                    ),
            )

            // Foreground icons & labels (crisp white unselected / accent selected)
            val unselectedColor = if (c.isDark) Color.White else Color.Black.copy(alpha = 0.88f)
            Row(Modifier.fillMaxSize()) {
                items.forEachIndexed { i, item ->
                    val itemCenter = (i + 0.5f) * itemPx
                    val closeness = (1f - abs(centerPx - itemCenter) / itemPx).coerceIn(0f, 1f)
                    val tint = lerp(unselectedColor, c.accent, closeness)
                    val magnify = 1f + 0.14f * lift * closeness
                    val tag = if (i == nonPagerSlotIndex) "bottom_nav_search_island" else "bottom_nav_${item.route}"

                    val isSelected = (highlightTabIndex ?: pagerState.currentPage) == i && !isOnSubRoute

                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag(tag)
                            .semantics { selected = isSelected }
                            .graphicsLayer {
                                scaleX = magnify
                                scaleY = magnify
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val iconRes = if (isSelected) (item.selectedIconRes ?: item.unselectedIconRes) else (item.unselectedIconRes ?: item.selectedIconRes)
                        if (iconRes != null) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(25.dp),
                            )
                        } else {
                            val vec = if (isSelected) (item.selectedIcon ?: item.unselectedIcon) else (item.unselectedIcon ?: item.selectedIcon)
                            if (vec != null) {
                                Icon(
                                    imageVector = vec,
                                    contentDescription = item.label,
                                    tint = tint,
                                    modifier = Modifier.size(25.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            item.label,
                            style = AppTheme.type.caption2.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = tint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetachedSearchCircle(
    onClick: () -> Unit,
    isReducedTransparency: Boolean,
    showOutlines: Boolean,
    fullLiquidGlass: Boolean,
    backdropFrozen: () -> Boolean,
    sizeDp: Int = 52,
    alpha: Float = 1f,
    scaleX: Float = 1f,
    scaleY: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val glassConfig = LocalGlassEffectConfig.current
    val effectiveConfig = rememberNavGlassConfig(glassConfig, isDark, isReducedTransparency)

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .graphicsLayer {
                this.alpha = alpha
                this.scaleX = scaleX
                this.scaleY = scaleY
                shadowElevation = 20.dp.toPx() * alpha
                shape = CircleShape
                ambientShadowColor = Color.Black.copy(alpha = 0.28f)
                spotShadowColor = Color.Black.copy(alpha = 0.36f)
            }
            .bounceClick(pressedScale = 0.86f, onClick = onClick)
            .liquidGlass(
                config = effectiveConfig,
                shape = CircleShape,
                applyEdgeEffects = fullLiquidGlass,
                blurRadiusDp = effectiveConfig.blurRadius,
                highlightAlpha = if (isDark) 0.36f else 0.78f,
                backdropScale = 0.5f,
                frozen = backdropFrozen,
            )
            .mornyeGlassRim(
                isDark = isDark,
                cornerRadius = (sizeDp * 0.5f).dp,
                enabled = showOutlines,
            )
            .semantics { contentDescription = "Search library" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(SolarIcons.Search),
            contentDescription = "Search",
            tint = if (isDark) Color.White else AppTheme.colors.label,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun rememberNavGlassConfig(
    glassConfig: GlassEffectConfig,
    isDark: Boolean,
    isReducedTransparency: Boolean,
): GlassEffectConfig {
    val geetSettings = LocalGeetSettings.current
    val navGlassEnabled = glassConfig.isEnabledFor(GlassComponent.NAV_BAR)
    val clarity = geetSettings.mornyeGlassClarity.coerceIn(0f, 1f)
    val fullGlass = geetSettings.mornyeFullLiquidGlass
    return remember(glassConfig, isDark, isReducedTransparency, navGlassEnabled, clarity, fullGlass) {
        val resolvedStyle = when {
            !navGlassEnabled || isReducedTransparency -> GlassStyle.TRANSPARENT
            !fullGlass -> GlassStyle.BLUR
            else -> glassConfig.style
        }
        // Mornye smoked dark glass matching mornye_chrome.dart:363-379 + screenshot
        val rawTint = if (glassConfig.surfaceTintColor.isSpecified) {
            glassConfig.surfaceTintColor
        } else if (isDark) {
            Color(0xFF1C1C22)
        } else {
            Color(0xFFFBFBFD)
        }
        val smokedTint = if (isDark) {
            rawTint.copy(alpha = 0.68f).compositeOver(Color.Black.copy(alpha = 0.38f)).copy(alpha = 1f)
        } else {
            rawTint
        }
        val clarity = geetSettings.mornyeGlassClarity.coerceIn(0f, 1f)
        val shouldBlur = CupertinoGlassConstants.shouldBlur(clarity, liquid = resolvedStyle == GlassStyle.LIQUID)
        val baseDarkOpacity = CupertinoGlassConstants.baseTintAlpha((0.76f - clarity * 0.36f).coerceIn(0.36f, 0.80f), isDark = true)
        val baseLightOpacity = CupertinoGlassConstants.baseTintAlpha((0.86f - clarity * 0.32f).coerceIn(0.50f, 0.90f), isDark = false)
        val rawBlurDp = (16f - clarity * 13f).coerceIn(2f, 16f)
        val blurDp = if (!shouldBlur) 0f else CupertinoGlassConstants.quantizeSigma(rawBlurDp)
        glassConfig.copy(
            style = resolvedStyle,
            surfaceTintColor = smokedTint,
            blurRadius = blurDp,
            vibrancy = 1.35f,
            lensHeight = 0.30f,
            lensAmount = 0.42f,
            surfaceOpacity = if (!navGlassEnabled) {
                0.94f
            } else if (isDark) {
                baseDarkOpacity
            } else {
                baseLightOpacity
            },
        )
    }
}
