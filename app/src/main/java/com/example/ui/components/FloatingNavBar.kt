package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppTheme
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import kotlin.math.abs
import kotlin.math.roundToInt

private val PearBarHeight = 66.dp
private val PearCompactHeight = 56.dp
private val PearMiniHeight = 60.dp
private val PearChromeGap = 10.dp
private val PearTapUp = Any()

@Stable
class FloatingTabBarScrollConnection : NestedScrollConnection {
    var isScrollingDown by mutableStateOf(false)
        private set

    private var accumulatedDelta = 0f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val dy = available.y
        if (dy < -1f) {
            accumulatedDelta = if (accumulatedDelta < 0f) accumulatedDelta + dy else dy
            if (accumulatedDelta < -36f) isScrollingDown = true
        } else if (dy > 1f) {
            accumulatedDelta = if (accumulatedDelta > 0f) accumulatedDelta + dy else dy
            if (accumulatedDelta > 24f) isScrollingDown = false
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
 * Exact Pear Music BottomChrome with unified, non-overlapping collapse choreography,
 * magnifying lift-lens tab bar tied live to [pagerState], and detached Search circle.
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
    val effectiveMinimized = showNavigationBar && showPlayerAccessory && isMinimized && !reduceMotion

    val collapseProgress by animateFloatAsState(
        targetValue = if (effectiveMinimized) 1f else 0f,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 420f),
        label = "pearCollapseProgress",
    )
    // Phase-separated curves guarantee tab bar shrinks BEFORE mini player drops inline (zero overlap!)
    val tabShrinkT = Motion.smoothStep(Motion.subProgress(collapseProgress, 0.00f, 0.62f))
    val miniDropT = Motion.smoothStep(Motion.subProgress(collapseProgress, 0.28f, 1.00f))
    val fullTabAlpha = 1f - Motion.smoothStep(Motion.subProgress(collapseProgress, 0.00f, 0.34f))
    val compactIconAlpha = Motion.smoothStep(Motion.subProgress(collapseProgress, 0.44f, 0.88f))
    val isMiniCompact = collapseProgress > 0.55f

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = maxWidth
        val trailingSize = if (onSearchClick != null) PearBarHeight else 0.dp
        val trailingGap = if (onSearchClick != null) PearChromeGap else 0.dp
        val totalHeight = (if (showNavigationBar) PearBarHeight else 0.dp) +
            (if (showPlayerAccessory) PearMiniHeight + (if (showNavigationBar) PearChromeGap else 0.dp) else 0.dp)

        val rowHeight = PearBarHeight + (PearCompactHeight - PearBarHeight) * tabShrinkT
        val expandedTabWidth = (width - trailingSize - trailingGap).coerceAtLeast(120.dp)
        val tabWidth = expandedTabWidth + (PearCompactHeight - expandedTabWidth) * tabShrinkT
        val compactMiniWidth = (width - (PearCompactHeight + PearChromeGap) * (if (onSearchClick != null) 2 else 1)).coerceAtLeast(120.dp)
        val miniX = (PearCompactHeight + PearChromeGap) * miniDropT
        val miniW = width + (compactMiniWidth - width) * miniDropT
        val miniH = PearMiniHeight + (PearCompactHeight - PearMiniHeight) * miniDropT
        val miniY = ((totalHeight - PearCompactHeight).coerceAtLeast(0.dp)) * miniDropT

        Box(Modifier.fillMaxWidth().height(totalHeight.coerceAtLeast(0.dp))) {
            AnimatedVisibility(
                visible = showPlayerAccessory,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
                exit = fadeOut() + scaleOut(targetScale = 0.92f),
                modifier = Modifier
                    .offset(x = miniX, y = miniY)
                    .width(miniW)
                    .height(miniH),
            ) {
                playerAccessory(isMiniCompact)
            }

            if (showNavigationBar) {
                PearGlassTabBar(
                    items = items,
                    pagerState = pagerState,
                    compact = isMiniCompact,
                    fullTabAlpha = fullTabAlpha,
                    compactIconAlpha = compactIconAlpha,
                    isOnSubRoute = isOnSubRoute,
                    highlightTabIndex = highlightTabIndex,
                    isReducedTransparency = isReducedTransparency,
                    backdropFrozen = backdropFrozen,
                    onSelect = onSelect,
                    onPreview = onPreview,
                    onExpand = onExpandBar,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .width(tabWidth)
                        .height(rowHeight),
                )

                if (onSearchClick != null) {
                    DetachedSearchCircle(
                        onClick = onSearchClick,
                        isReducedTransparency = isReducedTransparency,
                        backdropFrozen = backdropFrozen,
                        sizeDp = rowHeight.value.roundToInt(),
                        modifier = Modifier.align(Alignment.BottomEnd),
                    )
                }
            }
        }
    }
}

@Composable
internal fun PearGlassTabBar(
    items: List<NavItemData>,
    pagerState: PagerState,
    compact: Boolean,
    isReducedTransparency: Boolean,
    backdropFrozen: () -> Boolean,
    onSelect: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier,
    fullTabAlpha: Float = if (compact) 0f else 1f,
    compactIconAlpha: Float = if (compact) 1f else 0f,
    isOnSubRoute: Boolean = false,
    highlightTabIndex: Int? = null,
) {
    val c = AppTheme.colors
    val glassConfig = LocalGlassEffectConfig.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val effectiveConfig = rememberNavGlassConfig(glassConfig, isDark, isReducedTransparency)
    var lift by remember { mutableFloatStateOf(0f) }

    Box(
        modifier
            .graphicsLayer {
                val s = 1f + 0.035f * lift
                scaleX = s
                scaleY = s
                shadowElevation = 24.dp.toPx()
                shape = CircleShape
                ambientShadowColor = Color.Black.copy(alpha = 0.30f)
                spotShadowColor = Color.Black.copy(alpha = 0.35f)
            }
            .liquidGlass(
                config = effectiveConfig,
                shape = CircleShape,
                applyEdgeEffects = true,
                highlightAlpha = if (isDark) (if (lift > 0.1f) 0.56f else 0.42f) else 0.72f,
                backdropScale = 0.5f,
                frozen = backdropFrozen,
            )
            .testTag("bottom_navigation_bar"),
    ) {
        if (fullTabAlpha > 0.01f) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = fullTabAlpha }) {
                PearTabRow(
                    items = items,
                    pagerState = pagerState,
                    isOnSubRoute = isOnSubRoute,
                    highlightTabIndex = highlightTabIndex,
                    onSelect = onSelect,
                    onPreview = onPreview,
                    onLift = { lift = it },
                )
            }
        }
        if (compactIconAlpha > 0.01f) {
            val activeIdx = (highlightTabIndex ?: pagerState.currentPage).coerceIn(0, (items.size - 1).coerceAtLeast(0))
            val item = items.getOrNull(activeIdx) ?: items.firstOrNull()
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = compactIconAlpha }
                    .bounceClick(pressedScale = 0.88f, onClick = onExpand),
                contentAlignment = Alignment.Center,
            ) {
                val iconRes = item?.selectedIconRes ?: item?.unselectedIconRes
                if (iconRes != null) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = item?.label,
                        tint = c.accent,
                        modifier = Modifier.size(25.dp),
                    )
                }
            }
        }
    }
}

/**
 * Exact Pear Music TabRow with the iOS 26/27 lens:
 * - Selection indicator rides `pagerState.currentPage + pagerState.currentPageOffsetFraction` live
 *   (or locks to [highlightTabIndex] while viewing a sub-route like Liked Songs).
 * - On sub-routes, taps commit immediately with zero swallowed gestures or hidden pager churn.
 * - On primary tabs, press-and-hold (220ms) or horizontal drag lifts the magnifying glass lens.
 */
@Composable
private fun PearTabRow(
    items: List<NavItemData>,
    pagerState: PagerState,
    isOnSubRoute: Boolean,
    highlightTabIndex: Int?,
    onSelect: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    onLift: (Float) -> Unit,
) {
    val c = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    val select by rememberUpdatedState(onSelect)
    val preview by rememberUpdatedState(onPreview)
    val onSubRouteState by rememberUpdatedState(isOnSubRoute)

    BoxWithConstraints(Modifier.fillMaxSize().padding(4.dp)) {
        val count = items.size.coerceAtLeast(1)
        val itemWidth = maxWidth / count
        val itemPx = with(density) { itemWidth.toPx() }
        val widthPx = itemPx * count

        var dragging by remember { mutableStateOf(false) }
        var dragX by remember { mutableFloatStateOf(0f) }
        var hovered by remember { mutableIntStateOf(-1) }

        val lift by animateFloatAsState(
            targetValue = if (dragging && !reduceMotion) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f),
            label = "pearLensLift",
        )
        LaunchedEffect(lift) { onLift(lift) }

        val pagePos = highlightTabIndex?.toFloat()
            ?: (pagerState.currentPage + pagerState.currentPageOffsetFraction)
        val restCenter = (pagePos.coerceIn(0f, (count - 1).toFloat()) + 0.5f) * itemPx
        val center = if (dragging) dragX else restCenter

        fun indexAt(x: Float) = (x / itemPx).toInt().coerceIn(0, count - 1)

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(count, itemPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val tapped = indexAt(down.position.x)
                        if (onSubRouteState) {
                            val up = waitForUpOrCancellation()
                            if (up != null) {
                                up.consume()
                                select(indexAt(up.position.x))
                            }
                            return@awaitEachGesture
                        }

                        val outcome = withTimeoutOrNull(220L) {
                            awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() } ?: PearTapUp
                        }
                        if (outcome === PearTapUp) {
                            select(tapped)
                            return@awaitEachGesture
                        }
                        // Guard against pointer lifting at the exact timeout boundary
                        val stillPressed = currentEvent.changes.any { it.id == down.id && it.pressed }
                        if (!stillPressed) {
                            select(tapped)
                            return@awaitEachGesture
                        }

                        dragging = true
                        dragX = down.position.x.coerceIn(itemPx / 2, widthPx - itemPx / 2)
                        hovered = tapped
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        drag(down.id) { change ->
                            change.consume()
                            dragX = change.position.x.coerceIn(itemPx / 2, widthPx - itemPx / 2)
                            val idx = indexAt(change.position.x)
                            if (idx != hovered) {
                                hovered = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                preview(idx)
                            }
                        }
                        val target = hovered.coerceIn(0, count - 1)
                        dragging = false
                        hovered = -1
                        select(target)
                    }
                },
        ) {
            // Magnifying glass lens / selection pill
            Box(
                Modifier
                    .offset { IntOffset((center - itemPx / 2).roundToInt(), 0) }
                    .width(itemWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = 1f + 0.22f * lift
                        scaleY = 1f + 0.32f * lift
                    }
                    .shadow(
                        (10 * lift).dp,
                        CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.30f),
                        spotColor = Color.Black.copy(alpha = 0.30f),
                    )
                    .clip(CircleShape)
                    .background(
                        if (c.isDark) Color.White.copy(alpha = 0.16f + 0.08f * lift)
                        else Color.Black.copy(alpha = 0.08f - 0.04f * lift)
                    )
                    .border((0.8f * lift).dp, Color.White.copy(alpha = 0.6f * lift), CircleShape),
            )

            Row(Modifier.fillMaxSize()) {
                items.forEachIndexed { i, item ->
                    val itemCenter = (i + 0.5f) * itemPx
                    val closeness = (1f - abs(center - itemCenter) / itemPx).coerceIn(0f, 1f)
                    val selected = if (dragging) i == hovered else abs(pagePos - i) < 0.5f
                    val targetTint = if (selected) c.accent else c.label
                    val tint by animateColorAsState(targetTint, tween(160), label = "pearTabTint")
                    val magnify = 1f + 0.28f * lift * closeness

                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("bottom_nav_${item.route}")
                            .graphicsLayer {
                                scaleX = magnify
                                scaleY = magnify
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        val iconRes = item.selectedIconRes ?: item.unselectedIconRes
                        if (iconRes != null) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(24.dp),
                            )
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
    backdropFrozen: () -> Boolean,
    sizeDp: Int = 66,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val glassConfig = LocalGlassEffectConfig.current
    val effectiveConfig = rememberNavGlassConfig(glassConfig, isDark, isReducedTransparency)

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .shadow(24.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.30f), spotColor = Color.Black.copy(alpha = 0.35f))
            .bounceClick(pressedScale = 0.86f, onClick = onClick)
            .liquidGlass(
                config = effectiveConfig,
                shape = CircleShape,
                applyEdgeEffects = true,
                highlightAlpha = if (isDark) 0.44f else 0.72f,
                backdropScale = 0.5f,
                frozen = backdropFrozen,
            )
            .testTag("bottom_nav_search_island")
            .semantics { contentDescription = "Search library" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(SolarIcons.Search),
            contentDescription = "Search",
            tint = AppTheme.colors.label,
            modifier = Modifier.size(25.dp),
        )
    }
}

@Composable
private fun rememberNavGlassConfig(
    glassConfig: GlassEffectConfig,
    isDark: Boolean,
    isReducedTransparency: Boolean,
): GlassEffectConfig {
    val navGlassEnabled = glassConfig.isEnabledFor(GlassComponent.NAV_BAR)
    return remember(glassConfig, isDark, isReducedTransparency, navGlassEnabled) {
        val resolvedStyle = when {
            !navGlassEnabled || isReducedTransparency -> GlassStyle.TRANSPARENT
            else -> glassConfig.style
        }
        glassConfig.copy(
            style = resolvedStyle,
            surfaceTintColor = if (glassConfig.surfaceTintColor.isSpecified) {
                glassConfig.surfaceTintColor
            } else if (isDark) {
                Color(0xFF222226)
            } else {
                Color(0xFFFBFBFD)
            },
            surfaceOpacity = if (!navGlassEnabled) {
                0.94f
            } else if (isDark) {
                glassConfig.surfaceOpacity.coerceIn(0.60f, 0.82f)
            } else {
                glassConfig.surfaceOpacity.coerceIn(0.74f, 0.90f)
            },
        )
    }
}
