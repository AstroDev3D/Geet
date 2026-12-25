package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import com.example.ui.utils.pressScale
import com.example.ui.utils.springPop
import kotlin.math.roundToInt

/**
 * Scroll connection driving iOS 26's `tabBarMinimizeBehavior(.onScrollDown)`:
 * collapses the floating tab bar to a leading compact pill and docks the Mini Player
 * inline during downward scroll, restoring the full stacked assembly on upward scroll.
 */
@Stable
class FloatingTabBarScrollConnection : NestedScrollConnection {
    var isScrollingDown by mutableStateOf(false)
        private set

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y < -8f) {
            isScrollingDown = true
        } else if (available.y > 8f) {
            isScrollingDown = false
        }
        return Offset.Zero
    }

    fun reset() {
        isScrollingDown = false
    }
}

@Composable
fun rememberFloatingTabBarScrollConnection(): FloatingTabBarScrollConnection =
    remember { FloatingTabBarScrollConnection() }

/**
 * iOS 26-inspired floating navigation assembly:
 * - Expanded state: docked [FloatingMiniPlayer] above the split Liquid Glass tab capsule +
 *   detached circular Search island.
 * - Minimized state (on scroll down when player accessory is visible): compact circular
 *   active-tab pill on the leading edge + inline Mini Player in a single 56.dp row!
 *   Tapping the compact pill expands back to the full tab capsule.
 */
@Composable
fun AppFloatingNavBar(
    items: List<NavItemData>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    showNavigationBar: Boolean,
    showPlayerAccessory: Boolean,
    playerAccessory: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isReducedTransparency: Boolean = false,
    isMinimized: Boolean = false,
    onExpandBar: () -> Unit = {},
    onSearchClick: (() -> Unit)? = null,
    backdropFrozen: () -> Boolean = { false },
) {
    val reduceMotion = LocalReduceMotion.current
    val effectiveMinimized = showNavigationBar && isMinimized && !reduceMotion

    Column(
        modifier = modifier
            .widthIn(max = 500.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = effectiveMinimized,
            transitionSpec = {
                fadeIn(tween(if (reduceMotion) Motion.ReducedMotionFadeMs else 200)) togetherWith
                    fadeOut(tween(if (reduceMotion) Motion.ReducedMotionFadeMs else 160))
            },
            label = "floatingNavMinimize",
        ) { minimized ->
            if (minimized && showPlayerAccessory) {
                // iOS 26 minimized inline row: compact active-tab circle + inline Mini Player
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val activeItem = items.firstOrNull { it.route == currentRoute } ?: items.firstOrNull()
                    if (activeItem != null) {
                        CompactTabCircle(
                            item = activeItem,
                            onClick = onExpandBar,
                            isReducedTransparency = isReducedTransparency,
                            backdropFrozen = backdropFrozen,
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        playerAccessory()
                    }
                    if (onSearchClick != null) {
                        DetachedSearchCircle(
                            onClick = onSearchClick,
                            isReducedTransparency = isReducedTransparency,
                            backdropFrozen = backdropFrozen,
                            sizeDp = 56,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(
                        visible = showPlayerAccessory,
                        enter = if (reduceMotion) {
                            fadeIn(tween(Motion.ReducedMotionFadeMs))
                        } else {
                            fadeIn(Motion.appear()) + slideInVertically(
                                animationSpec = Motion.puckSpring(),
                                initialOffsetY = { it / 2 },
                            )
                        },
                        exit = if (reduceMotion) {
                            fadeOut(tween(Motion.ReducedMotionFadeMs))
                        } else {
                            fadeOut(Motion.appear()) + slideOutVertically(
                                animationSpec = Motion.appear(),
                                targetOffsetY = { it / 2 },
                            )
                        },
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            playerAccessory()
                            if (showNavigationBar) {
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showNavigationBar,
                        enter = if (reduceMotion) {
                            fadeIn(tween(Motion.ReducedMotionFadeMs))
                        } else {
                            fadeIn(Motion.appear()) + slideInVertically(
                                animationSpec = Motion.puckSpring(),
                                initialOffsetY = { it / 2 },
                            )
                        },
                        exit = if (reduceMotion) {
                            fadeOut(tween(Motion.ReducedMotionFadeMs))
                        } else {
                            fadeOut(Motion.appear()) + slideOutVertically(
                                animationSpec = Motion.appear(),
                                targetOffsetY = { it / 2 },
                            )
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FloatingTabBar(
                                items = items,
                                currentRoute = currentRoute,
                                onNavigate = onNavigate,
                                isReducedTransparency = isReducedTransparency,
                                backdropFrozen = backdropFrozen,
                                modifier = Modifier.weight(1f),
                            )
                            if (onSearchClick != null) {
                                DetachedSearchCircle(
                                    onClick = onSearchClick,
                                    isReducedTransparency = isReducedTransparency,
                                    backdropFrozen = backdropFrozen,
                                    sizeDp = 66,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactTabCircle(
    item: NavItemData,
    onClick: () -> Unit,
    isReducedTransparency: Boolean,
    backdropFrozen: () -> Boolean,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val glassConfig = LocalGlassEffectConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val effectiveConfig = rememberNavGlassConfig(glassConfig, isDark, isReducedTransparency)

    Box(
        modifier = Modifier
            .size(56.dp)
            .pressScale(interactionSource = interactionSource, pressedScale = 0.92f)
            .liquidGlass(
                config = effectiveConfig,
                shape = CircleShape,
                applyEdgeEffects = true,
                highlightAlpha = if (isDark) 0.44f else 0.72f,
                backdropScale = 0.5f,
                frozen = backdropFrozen,
            )
            .semantics { contentDescription = "Expand navigation bar (${item.label})" }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val iconRes = item.selectedIconRes ?: item.unselectedIconRes
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = item.label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun DetachedSearchCircle(
    onClick: () -> Unit,
    isReducedTransparency: Boolean,
    backdropFrozen: () -> Boolean,
    sizeDp: Int = 60,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val glassConfig = LocalGlassEffectConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val effectiveConfig = rememberNavGlassConfig(glassConfig, isDark, isReducedTransparency)
    val iconColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .pressScale(interactionSource = interactionSource, pressedScale = 0.92f)
            .liquidGlass(
                config = effectiveConfig,
                shape = CircleShape,
                applyEdgeEffects = true,
                highlightAlpha = if (isDark) 0.44f else 0.72f,
                backdropScale = 0.5f,
                frozen = backdropFrozen,
            )
            .testTag("bottom_nav_search_island")
            .semantics { contentDescription = "Search library" }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(SolarIcons.Search),
            contentDescription = "Search",
            tint = iconColor,
            modifier = Modifier.size(22.dp),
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
                Color(0xFF1C1C22)
            } else {
                Color(0xFFF7F7FB)
            },
            surfaceOpacity = if (!navGlassEnabled) {
                0.92f
            } else if (isDark) {
                glassConfig.surfaceOpacity.coerceIn(0.28f, 0.72f)
            } else {
                glassConfig.surfaceOpacity.coerceIn(0.45f, 0.80f)
            },
        )
    }
}

/**
 * iOS 26 Liquid Glass tab capsule:
 * - Lean 60.dp capsule height with concentric 4.dp puck inset.
 * - Scrub-preview horizontal dragging: hovering moves the luminous glass lens + fires
 *   `CLOCK_TICK` haptics, committing `onNavigate()` **strictly once on release (`onDragEnd`)**.
 * - High-contrast neutral glass selection puck in both Dark and Light modes.
 * - Single SF Symbols-style bounce per tab icon (no compound double-spring overshoot).
 */
@Composable
fun FloatingTabBar(
    items: List<NavItemData>,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
    isReducedTransparency: Boolean = false,
    backdropFrozen: () -> Boolean = { false },
) {
    val capsuleShape = CircleShape
    val glassConfig = LocalGlassEffectConfig.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val onBase = MaterialTheme.colorScheme.onSurface
    val primaryColor = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current

    var totalWidthPx by remember { mutableFloatStateOf(0f) }
    var totalHeightPx by remember { mutableFloatStateOf(0f) }

    val horizontalInsetPx = with(density) { 4.dp.toPx() }
    val verticalInsetPx = with(density) { 4.dp.toPx() }
    val usableWidthPx = (totalWidthPx - horizontalInsetPx * 2f).coerceAtLeast(0f)
    val slotWidthPx = if (items.isNotEmpty()) usableWidthPx / items.size else 0f

    val selectedIndex = items.indexOfFirst { it.route == currentRoute }
    val hasSelection = selectedIndex >= 0
    val safeSelectedIndex = selectedIndex.coerceAtLeast(0)

    // Decoupled scrub-preview state — navigation commits only on release
    var isDraggingPuck by remember { mutableStateOf(false) }
    var dragPuckCenterX by remember { mutableFloatStateOf(0f) }
    var lastHoveredDragIndex by remember { mutableIntStateOf(-1) }

    val targetOffsetPx = if (isDraggingPuck && slotWidthPx > 0f) {
        (dragPuckCenterX - slotWidthPx * 0.5f)
            .coerceIn(
                horizontalInsetPx,
                (totalWidthPx - horizontalInsetPx - slotWidthPx).coerceAtLeast(horizontalInsetPx),
            )
    } else {
        horizontalInsetPx + safeSelectedIndex * slotWidthPx
    }

    val puckOffsetPx by animateFloatAsState(
        targetValue = targetOffsetPx,
        animationSpec = when {
            reduceMotion -> tween(Motion.ReducedMotionFadeMs)
            isDraggingPuck -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
            else -> Motion.puckSpring()
        },
        label = "floatingTabPuckOffset",
    )
    val puckAlpha by animateFloatAsState(
        targetValue = if (hasSelection || isDraggingPuck) 1f else 0f,
        animationSpec = Motion.appear(),
        label = "floatingTabPuckAlpha",
    )
    // Keep vertical scale <= 1.02f so the puck maintains concentric clearance inside the rim
    val puckScaleX by animateFloatAsState(
        targetValue = if (isDraggingPuck && !reduceMotion) 1.03f else 1f,
        animationSpec = Motion.pressSpring(),
        label = "floatingTabPuckScaleX",
    )
    val puckScaleY by animateFloatAsState(
        targetValue = if (isDraggingPuck && !reduceMotion) 1.015f else 1f,
        animationSpec = Motion.pressSpring(),
        label = "floatingTabPuckScaleY",
    )
    val effectiveConfig = rememberNavGlassConfig(glassConfig, isDark, isReducedTransparency)

    val activeVisualIndex = if (isDraggingPuck && lastHoveredDragIndex in items.indices) {
        lastHoveredDragIndex
    } else {
        selectedIndex
    }

    val barLift by animateFloatAsState(
        targetValue = if (isDraggingPuck && !reduceMotion) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f),
        label = "floatingTabBarLift",
    )

    Box(
        modifier = modifier
            .height(66.dp)
            .graphicsLayer {
                val s = 1f + 0.035f * barLift
                scaleX = s
                scaleY = s
                shadowElevation = 24.dp.toPx()
                shape = capsuleShape
                ambientShadowColor = Color.Black.copy(alpha = 0.30f)
                spotShadowColor = Color.Black.copy(alpha = 0.35f)
            }
            .testTag("bottom_navigation_bar")
            .onSizeChanged {
                totalWidthPx = it.width.toFloat()
                totalHeightPx = it.height.toFloat()
            }
            .pointerInput(items, slotWidthPx, horizontalInsetPx, selectedIndex) {
                if (items.isEmpty() || slotWidthPx <= 0f) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isDraggingPuck = true
                        dragPuckCenterX = startOffset.x
                        val idx = ((startOffset.x - horizontalInsetPx) / slotWidthPx)
                            .toInt()
                            .coerceIn(0, items.lastIndex)
                        lastHoveredDragIndex = idx
                    },
                    onDragEnd = {
                        val targetIdx = lastHoveredDragIndex
                        isDraggingPuck = false
                        lastHoveredDragIndex = -1
                        // Commit strictly once on release — eliminates mid-drag route thrashing
                        if (targetIdx in items.indices && targetIdx != selectedIndex) {
                            onNavigate(items[targetIdx].route)
                        }
                    },
                    onDragCancel = {
                        isDraggingPuck = false
                        lastHoveredDragIndex = -1
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragPuckCenterX = change.position.x
                        val idx = ((change.position.x - horizontalInsetPx) / slotWidthPx)
                            .toInt()
                            .coerceIn(0, items.lastIndex)
                        if (idx != lastHoveredDragIndex) {
                            lastHoveredDragIndex = idx
                            runCatching {
                                view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    },
                )
            },
    ) {
        // 1. Live Liquid Glass outer capsule
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlass(
                    config = effectiveConfig,
                    shape = capsuleShape,
                    applyEdgeEffects = true,
                    highlightAlpha = if (isDark) (if (isDraggingPuck) 0.56f else 0.42f) else 0.72f,
                    backdropScale = 0.5f,
                    frozen = backdropFrozen,
                )
        )

        // 2. Neutral luminous glass selection puck (high foreground contrast in both themes)
        if ((hasSelection || isDraggingPuck) && totalWidthPx > 0f && totalHeightPx > 0f && slotWidthPx > 4f) {
            val puckWidthDp = with(density) { (slotWidthPx - 2f).coerceAtLeast(0f).toDp() }
            val puckHeightDp = with(density) { (totalHeightPx - verticalInsetPx * 2f).coerceAtLeast(0f).toDp() }

            val puckFillTop = if (isDark) {
                Color.White.copy(alpha = (if (isDraggingPuck) 0.22f else 0.16f) * puckAlpha)
            } else {
                Color.White.copy(alpha = (if (isDraggingPuck) 0.96f else 0.90f) * puckAlpha)
            }
            val puckFillBottom = if (isDark) {
                Color.White.copy(alpha = (if (isDraggingPuck) 0.12f else 0.08f) * puckAlpha)
            } else {
                Color(0xFFF2F2F7).copy(alpha = 0.86f * puckAlpha)
            }
            val puckRimTop = Color.White.copy(alpha = (if (isDraggingPuck) 0.62f else 0.30f) * puckAlpha)
            val puckRimBottom = if (isDark) {
                Color.White.copy(alpha = (if (isDraggingPuck) 0.28f else 0.08f) * puckAlpha)
            } else {
                Color.Black.copy(alpha = 0.07f * puckAlpha)
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(puckOffsetPx.roundToInt(), verticalInsetPx.roundToInt()) }
                    .size(width = puckWidthDp, height = puckHeightDp)
                    .graphicsLayer {
                        scaleX = puckScaleX
                        scaleY = puckScaleY
                        alpha = puckAlpha
                    }
                    .clip(capsuleShape)
                    .background(
                        Brush.verticalGradient(colors = listOf(puckFillTop, puckFillBottom)),
                        capsuleShape,
                    )
                    .border(
                        width = if (isDraggingPuck) 0.9.dp else 0.75.dp,
                        brush = Brush.verticalGradient(colors = listOf(puckRimTop, puckRimBottom)),
                        shape = capsuleShape,
                    )
            )
        }

        // 3. Tab items row — single crisp spring bounce + Pear Music lens closeness magnification
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = item.route == currentRoute
                val isVisuallyHighlighted = index == activeVisualIndex
                val interactionSource = remember { MutableInteractionSource() }
                val itemCenterX = horizontalInsetPx + (index + 0.5f) * slotWidthPx
                val closeness = if (isDraggingPuck && slotWidthPx > 0f) {
                    (1f - kotlin.math.abs(dragPuckCenterX - itemCenterX) / slotWidthPx).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val lensMagnify = 1f + 0.16f * barLift * closeness

                val targetColor = if (isVisuallyHighlighted) {
                    primaryColor
                } else {
                    onBase.copy(alpha = if (isDark) 0.72f else 0.62f)
                }
                val itemColor by animateColorAsState(
                    targetValue = targetColor,
                    animationSpec = Motion.appear(),
                    label = "floatingTabColor_${item.route}",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = lensMagnify
                            scaleY = lensMagnify
                        }
                        .pressScale(interactionSource = interactionSource, pressedScale = 0.94f)
                        .clip(capsuleShape)
                        .semantics { selected = isSelected }
                        .testTag("bottom_nav_${item.route}")
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                runCatching {
                                    view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                }
                                onNavigate(item.route)
                            },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val iconRes = item.selectedIconRes ?: item.unselectedIconRes
                    val iconModifier = Modifier
                        .size(23.dp)
                        .springPop(active = isSelected && !isDraggingPuck, peakScale = 1.12f)

                    if (iconRes != null) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = item.label,
                            tint = itemColor,
                            modifier = iconModifier,
                        )
                    } else {
                        val fallbackVector = item.selectedIcon ?: item.unselectedIcon
                        if (fallbackVector != null) {
                            Icon(
                                imageVector = fallbackVector,
                                contentDescription = item.label,
                                tint = itemColor,
                                modifier = iconModifier,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        color = itemColor,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = if (isVisuallyHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = (-0.1).sp,
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
