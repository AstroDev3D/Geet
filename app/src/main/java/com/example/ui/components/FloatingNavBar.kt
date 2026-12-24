package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.utils.Motion
import com.example.ui.utils.springPop
import kotlin.math.roundToInt

/**
 * Scroll connection for BeatWave's floating tab bar, tracking subtle scroll direction
 * so the bar remains lightweight and responsive during vertical library scrolling.
 */
@Stable
class FloatingTabBarScrollConnection : NestedScrollConnection {
    var isScrollingDown by mutableStateOf(false)
        private set

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y < -6f) {
            isScrollingDown = true
        } else if (available.y > 6f) {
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
 * BeatWave's `AppFloatingNavBar` adapted for GEET's 5 primary destinations.
 *
 * Hosts the docked floating Mini Player accessory directly above the floating Liquid Glass
 * tab capsule as one cohesive floating chrome assembly (matching BeatWave's `MainActivity.kt`
 * `AppFloatingNavBar(showPlayerAccessory = ...)` architecture).
 *
 * Critically, when the full-screen player begins morphing open (`playerAboveBars = true`),
 * this bar holds STILL so the morphing container expands cleanly out of the docked pill's
 * measured rect without the source bounds sliding out from underneath!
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
    backdropFrozen: () -> Boolean = { false },
) {
    Column(
        modifier = modifier
            .widthIn(max = 500.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(
            visible = showPlayerAccessory,
            enter = fadeIn(Motion.appear()) + slideInVertically(
                animationSpec = Motion.puckSpring(),
                initialOffsetY = { it / 2 },
            ),
            exit = fadeOut(Motion.appear()) + slideOutVertically(
                animationSpec = Motion.appear(),
                targetOffsetY = { it / 2 },
            ),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                playerAccessory()
                if (showNavigationBar) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        AnimatedVisibility(
            visible = showNavigationBar,
            enter = fadeIn(Motion.appear()) + slideInVertically(
                animationSpec = Motion.puckSpring(),
                initialOffsetY = { it / 2 },
            ),
            exit = fadeOut(Motion.appear()) + slideOutVertically(
                animationSpec = Motion.appear(),
                targetOffsetY = { it / 2 },
            ),
        ) {
            FloatingTabBar(
                items = items,
                currentRoute = currentRoute,
                onNavigate = onNavigate,
                isReducedTransparency = isReducedTransparency,
                backdropFrozen = backdropFrozen,
            )
        }
    }
}

/**
 * BeatWave's `FloatingTabBar` with real Liquid Glass backdrop capture, AGSL lens refraction
 * (API 33+), specular rim highlights, and an interactive spring-driven glass selection puck
 * that physically glides AND supports direct horizontal finger-scrubbing across tabs!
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

    var totalWidthPx by remember { mutableFloatStateOf(0f) }
    var totalHeightPx by remember { mutableFloatStateOf(0f) }

    val horizontalInsetPx = with(density) { 4.dp.toPx() }
    val verticalInsetPx = with(density) { 4.dp.toPx() }
    val usableWidthPx = (totalWidthPx - horizontalInsetPx * 2f).coerceAtLeast(0f)
    val slotWidthPx = if (items.isNotEmpty()) usableWidthPx / items.size else 0f

    val selectedIndex = items.indexOfFirst { it.route == currentRoute }
    val hasSelection = selectedIndex >= 0
    val safeSelectedIndex = selectedIndex.coerceAtLeast(0)

    // Interactive horizontal drag-scrubbing state for BeatWave's liquid-glass puck
    var isDraggingPuck by remember { mutableStateOf(false) }
    var dragPuckCenterX by remember { mutableFloatStateOf(0f) }
    var lastHoveredDragIndex by remember { mutableStateOf(-1) }

    val targetOffsetPx = if (isDraggingPuck && slotWidthPx > 0f) {
        (dragPuckCenterX - slotWidthPx * 0.5f)
            .coerceIn(horizontalInsetPx, (totalWidthPx - horizontalInsetPx - slotWidthPx).coerceAtLeast(horizontalInsetPx))
    } else {
        horizontalInsetPx + safeSelectedIndex * slotWidthPx
    }

    val puckOffsetPx by animateFloatAsState(
        targetValue = targetOffsetPx,
        animationSpec = if (isDraggingPuck) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        } else {
            Motion.puckSpring()
        },
        label = "floatingTabPuckOffset",
    )
    val puckAlpha by animateFloatAsState(
        targetValue = if (hasSelection || isDraggingPuck) 1f else 0f,
        animationSpec = Motion.appear(),
        label = "floatingTabPuckAlpha",
    )
    val puckScaleX by animateFloatAsState(
        targetValue = if (isDraggingPuck) 1.07f else 1f,
        animationSpec = Motion.pressSpring(),
        label = "floatingTabPuckScaleX",
    )
    val puckScaleY by animateFloatAsState(
        targetValue = if (isDraggingPuck) 1.06f else 1f,
        animationSpec = Motion.pressSpring(),
        label = "floatingTabPuckScaleY",
    )
    // BeatWave detail: puck wash eases toward clearer glass while actively dragged/pressed
    val puckWashFraction by animateFloatAsState(
        targetValue = if (isDraggingPuck) 0.48f else glassConfig.puckOpacity.coerceIn(0.25f, 1f),
        animationSpec = Motion.appear(),
        label = "floatingTabPuckWash",
    )

    val navGlassEnabled = glassConfig.isEnabledFor(GlassComponent.NAV_BAR)
    val effectiveConfig = remember(glassConfig, isDark, isReducedTransparency, navGlassEnabled) {
        val resolvedStyle = when {
            !navGlassEnabled || isReducedTransparency -> GlassStyle.TRANSPARENT
            else -> glassConfig.style
        }
        glassConfig.copy(
            style = resolvedStyle,
            surfaceTintColor = if (glassConfig.surfaceTintColor.isSpecified) {
                glassConfig.surfaceTintColor
            } else if (isDark) {
                Color(0xFF1A1A22)
            } else {
                Color(0xFFF6F6FA)
            },
            surfaceOpacity = if (!navGlassEnabled) {
                0.92f
            } else {
                glassConfig.surfaceOpacity.coerceIn(0.15f, 0.92f)
            },
        )
    }

    val activeVisualIndex = if (isDraggingPuck && lastHoveredDragIndex in items.indices) {
        lastHoveredDragIndex
    } else {
        selectedIndex
    }

    Box(
        modifier = modifier
            .widthIn(max = 500.dp)
            .fillMaxWidth()
            .height(68.dp)
            .testTag("bottom_navigation_bar")
            .onSizeChanged {
                totalWidthPx = it.width.toFloat()
                totalHeightPx = it.height.toFloat()
            }
            .pointerInput(items, slotWidthPx, horizontalInsetPx) {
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
                        if (targetIdx in items.indices) {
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
                            onNavigate(items[idx].route)
                        }
                    },
                )
            },
    ) {
        // 1. BeatWave Liquid Glass outer capsule sampling live backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlass(
                    config = effectiveConfig,
                    shape = capsuleShape,
                    applyEdgeEffects = true,
                    highlightAlpha = if (isDark) 0.44f else 0.66f,
                    frozen = backdropFrozen,
                )
        )

        // 2. BeatWave interactive Liquid Glass selection puck
        if ((hasSelection || isDraggingPuck) && totalWidthPx > 0f && totalHeightPx > 0f && slotWidthPx > 4f) {
            val puckWidthDp = with(density) { (slotWidthPx - 2f).coerceAtLeast(0f).toDp() }
            val puckHeightDp = with(density) { (totalHeightPx - verticalInsetPx * 2f).coerceAtLeast(0f).toDp() }

            val customPuckBase = if (glassConfig.puckColor.isSpecified) {
                glassConfig.puckColor
            } else if (isDark) {
                Color.White
            } else {
                Color.White
            }

            val puckTopColor = if (isDark) {
                primaryColor.copy(alpha = 0.24f * puckWashFraction * puckAlpha)
            } else {
                customPuckBase.copy(alpha = 0.94f * puckWashFraction * puckAlpha)
            }
            val puckBottomColor = if (isDark) {
                customPuckBase.copy(alpha = 0.10f * puckWashFraction * puckAlpha)
            } else {
                primaryColor.copy(alpha = 0.14f * puckWashFraction * puckAlpha)
            }
            val puckRimTop = Color.White.copy(alpha = (if (isDraggingPuck) 0.58f else 0.36f) * puckAlpha)
            val puckRimBottom = (if (isDark) primaryColor else primaryColor).copy(alpha = 0.18f * puckAlpha)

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
                        Brush.verticalGradient(colors = listOf(puckTopColor, puckBottomColor)),
                        capsuleShape,
                    )
                    .border(
                        width = if (isDraggingPuck) 1.1.dp else 0.85.dp,
                        brush = Brush.verticalGradient(colors = listOf(puckRimTop, puckRimBottom)),
                        shape = capsuleShape,
                    )
            )
        }

        // 3. Tab items row with crisp icon scale + color transition
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = item.route == currentRoute
                val isVisuallyHighlighted = index == activeVisualIndex

                val targetColor = if (isVisuallyHighlighted) {
                    primaryColor
                } else {
                    onBase.copy(alpha = if (isDark) 0.72f else 0.66f)
                }
                val itemColor by animateColorAsState(
                    targetValue = targetColor,
                    animationSpec = Motion.appear(),
                    label = "floatingTabColor_${item.route}",
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isVisuallyHighlighted) 1.08f else 0.96f,
                    animationSpec = Motion.pressSpring(),
                    label = "floatingTabIconScale_${item.route}",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(capsuleShape)
                        .semantics { selected = isSelected }
                        .testTag("bottom_nav_${item.route}")
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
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
                    val iconRes = if (isVisuallyHighlighted) {
                        item.selectedIconRes ?: item.unselectedIconRes
                    } else {
                        item.unselectedIconRes ?: item.selectedIconRes
                    }
                    val iconModifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                        .springPop(active = isSelected && !isDraggingPuck, peakScale = 1.16f)

                    if (iconRes != null) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = item.label,
                            tint = itemColor,
                            modifier = iconModifier,
                        )
                    } else {
                        val fallbackVector = if (isVisuallyHighlighted) {
                            item.selectedIcon ?: item.unselectedIcon
                        } else {
                            item.unselectedIcon ?: item.selectedIcon
                        }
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
                            fontSize = if (items.size >= 5) 10.sp else 11.sp,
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
