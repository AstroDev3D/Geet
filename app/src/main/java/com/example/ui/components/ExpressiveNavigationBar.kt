package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.components.backdrop.drawBackdrop
import com.example.ui.components.backdrop.effects.blur
import com.example.ui.components.backdrop.effects.colorControls
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.materialNavPillColors
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion

/**
 * Floating Material 3 Expressive navigation bar and inline mini-player host modeled on Mornye's
 * `ExpressiveNavigationBar` + `NavigationPill`:
 *
 * - Floating `64.dp` stadium capsule on tonal `surfaceContainerHigh` with soft elevation.
 * - Selected destination expands inside a `48.dp` stadium pill showing **filled icon + label**;
 *   unselected destinations show **icon only** with full TalkBack semantics.
 * - Leading and trailing edges of the active pill travel on staggered spatial springs so the
 *   pill gracefully stretches across destinations without jitter (snaps under Reduce Motion).
 * - When scrolled down with a track loaded, transitions cleanly without overlap into
 *   `[active-tab circle] [compact mini-player] [Search circle]`.
 */
@Composable
fun ExpressiveNavigationBar(
    items: List<NavItemData>,
    pagerState: PagerState,
    showNavigationBar: Boolean,
    showPlayerAccessory: Boolean,
    isMinimized: Boolean,
    isReducedTransparency: Boolean,
    onSelect: (Int) -> Unit,
    onExpandBar: () -> Unit,
    onSearchClick: (() -> Unit)?,
    playerAccessory: @Composable (compact: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isOnSubRoute: Boolean = false,
    highlightTabIndex: Int? = null,
    backdropFrozen: () -> Boolean = { false },
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val haptics = LocalHapticFeedback.current
    val appBackdrop = LocalAppBackdrop.current
    val effectiveMinimized = showNavigationBar && showPlayerAccessory && isMinimized && !reduceMotion

    val activeIdx = (highlightTabIndex ?: pagerState.currentPage).coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val useFrostedGlass = appBackdrop != null &&
        !isReducedTransparency &&
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
    val barBg = if (useFrostedGlass) {
        scheme.surfaceContainerHigh.copy(alpha = 0.56f)
    } else if (isReducedTransparency) {
        scheme.surfaceContainerHigh
    } else {
        scheme.surfaceContainerHigh.copy(alpha = 0.94f)
    }
    val (pillBg, pillFg) = remember(scheme) { materialNavPillColors(scheme) }

    val rimColor = if (useFrostedGlass) {
        Color.White.copy(alpha = if (scheme.surface.luminance() < 0.5f) 0.16f else 0.58f)
    } else {
        scheme.outlineVariant.copy(alpha = 0.45f)
    }

    val capsuleModifier = Modifier
        .shadow(
            elevation = 8.dp,
            shape = CircleShape,
            ambientColor = Color.Black.copy(alpha = 0.14f),
            spotColor = Color.Black.copy(alpha = 0.18f),
        )
        .let { base ->
            if (useFrostedGlass) {
                base.drawBackdrop(
                    backdrop = appBackdrop,
                    shape = { CircleShape },
                    effects = {
                        colorControls(saturation = 1.25f)
                        blur(12.dp.toPx())
                    },
                    onDrawSurface = {
                        drawRect(color = barBg, size = size)
                    },
                    backdropScale = 0.5f,
                    frozen = backdropFrozen,
                )
            } else {
                base
                    .clip(CircleShape)
                    .background(barBg, CircleShape)
            }
        }
        .border(0.75.dp, rimColor, CircleShape)

    val safeSpeed = animSpeed.coerceIn(0.5f, 2f)
    AnimatedContent(
        targetState = effectiveMinimized,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(Motion.ReducedMotionFadeMs)) togetherWith fadeOut(tween(Motion.ReducedMotionFadeMs))
            } else {
                fadeIn(tween((200f / safeSpeed).toInt().coerceAtLeast(1), easing = Motion.MaterialEmphasizedDecel)) togetherWith
                    fadeOut(tween((140f / safeSpeed).toInt().coerceAtLeast(1), easing = Motion.MaterialEmphasizedAccel))
            }
        },
        modifier = modifier.fillMaxWidth(),
        label = "expressiveChromeState",
    ) { minimized ->
        if (minimized) {
            // Compact scroll-minimized inline row: [Active Tab] [Mini Player] [Search]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(MaterialTokens.miniBarHeight - 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTokens.gapSm),
            ) {
                val activeItem = items.getOrNull(activeIdx)
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .then(capsuleModifier)
                        .semantics {
                            contentDescription = "Expand navigation bar (${activeItem?.label ?: "Tabs"})"
                            role = Role.Button
                        }
                        .testTag("expressive_nav_expand_button")
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onExpandBar()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = materialNavIcon(activeItem?.route, selected = true),
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    playerAccessory(true)
                }

                if (onSearchClick != null) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .then(capsuleModifier)
                            .semantics {
                                contentDescription = "Search library"
                                role = Role.Button
                            }
                            .testTag("expressive_nav_search_compact")
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSearchClick()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = scheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(MaterialTokens.miniBarGap),
            ) {
                if (showPlayerAccessory) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(MaterialTokens.miniBarHeight),
                    ) {
                        playerAccessory(false)
                    }
                }

                if (showNavigationBar) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MaterialTokens.gapSm),
                    ) {
                        ExpressiveTabCapsule(
                            items = items,
                            activeIndex = activeIdx,
                            isOnSubRoute = isOnSubRoute,
                            barModifier = capsuleModifier,
                            pillBg = pillBg,
                            pillFg = pillFg,
                            reduceMotion = reduceMotion,
                            animSpeed = animSpeed,
                            onSelect = { idx ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(idx)
                            },
                            modifier = Modifier.weight(1f),
                        )

                        if (onSearchClick != null) {
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSearchClick()
                                },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(MaterialTokens.navBarHeight)
                                    .then(capsuleModifier)
                                    .semantics {
                                        contentDescription = "Search library"
                                        role = Role.Button
                                    }
                                    .testTag("expressive_nav_search_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = scheme.onSurface,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveTabCapsule(
    items: List<NavItemData>,
    activeIndex: Int,
    isOnSubRoute: Boolean,
    barModifier: Modifier,
    pillBg: Color,
    pillFg: Color,
    reduceMotion: Boolean,
    animSpeed: Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val count = items.size.coerceAtLeast(1)
    val outerPad = 8.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .height(MaterialTokens.navBarHeight)
            .then(barModifier)
            .padding(horizontal = outerPad),
        contentAlignment = Alignment.CenterStart,
    ) {
        val innerW = maxWidth
        // Selected slot gets extra horizontal room so icon + label sit comfortably without clipping
        val activeSlotFraction = if (count >= 3) 0.44f else 0.56f
        val inactiveSlotFraction = if (count > 1) (1f - activeSlotFraction) / (count - 1) else 0f

        val slotWidths = List(count) { i ->
            if (i == activeIndex) innerW * activeSlotFraction else innerW * inactiveSlotFraction
        }
        val slotStarts = slotWidths.runningFold(0.dp) { acc, w -> acc + w }

        val targetStart = slotStarts.getOrElse(activeIndex) { 0.dp }
        val targetEnd = targetStart + slotWidths.getOrElse(activeIndex) { 0.dp }

        // Track direction across selections so the leading edge springs ahead on both left & right moves
        var prevIndex by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(activeIndex) }
        val movingRight = activeIndex >= prevIndex
        androidx.compose.runtime.SideEffect { prevIndex = activeIndex }

        // Staggered leading/trailing edge springs create Mornye's elastic pill carry motion
        val leadSpec = if (reduceMotion) snap<Dp>() else Motion.materialTabSpring(animSpeed)
        val trailSpec = if (reduceMotion) snap<Dp>() else spring(
            dampingRatio = 0.84f,
            stiffness = 280f * animSpeed.coerceIn(0.5f, 2f) * animSpeed.coerceIn(0.5f, 2f),
        )
        val animStart by animateDpAsState(
            targetValue = targetStart,
            animationSpec = if (movingRight) trailSpec else leadSpec,
            label = "expressivePillStart",
        )
        val animEnd by animateDpAsState(
            targetValue = targetEnd,
            animationSpec = if (movingRight) leadSpec else trailSpec,
            label = "expressivePillEnd",
        )
        val pillWidth = (animEnd - animStart).coerceAtLeast(MaterialTokens.navPillHeight)

        // Sliding active pill backdrop
        Box(
            modifier = Modifier
                .offset { IntOffset(with(density) { animStart.roundToPx() }, 0) }
                .width(pillWidth)
                .height(MaterialTokens.navPillHeight)
                .clip(CircleShape)
                .background(if (isOnSubRoute) pillBg.copy(alpha = 0.72f) else pillBg, CircleShape),
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val safeSpeed = animSpeed.coerceIn(0.5f, 2f)
            items.forEachIndexed { idx, item ->
                val isSelected = idx == activeIndex
                val fg by animateColorAsState(
                    targetValue = if (isSelected) pillFg else scheme.onSurfaceVariant,
                    animationSpec = if (reduceMotion) snap() else tween((MaterialTokens.motionFastMs / safeSpeed).toInt().coerceAtLeast(1)),
                    label = "expressiveTabFg",
                )
                val interaction = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .width(slotWidths[idx])
                        .fillMaxHeight()
                        .semantics {
                            contentDescription = item.label
                            selected = isSelected
                            role = Role.Tab
                        }
                        .testTag("expressive_nav_tab_${item.route}")
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                        ) { onSelect(idx) },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected || reduceMotion) 1.0f else 0.94f,
                            animationSpec = if (reduceMotion) snap() else Motion.materialTabSpring(animSpeed),
                            label = "expressiveIconScale",
                        )
                        Icon(
                            imageVector = materialNavIcon(item.route, selected = isSelected),
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier
                                .size(if (isSelected) 22.dp else 24.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = if (reduceMotion) fadeIn(tween(Motion.ReducedMotionFadeMs))
                            else fadeIn(tween((150f / safeSpeed).toInt().coerceAtLeast(1))) + expandHorizontally(expandFrom = Alignment.Start),
                            exit = if (reduceMotion) fadeOut(tween(Motion.ReducedMotionFadeMs))
                            else fadeOut(tween((100f / safeSpeed).toInt().coerceAtLeast(1))) + shrinkHorizontally(shrinkTowards = Alignment.Start),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = fg,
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
    }
}

private fun materialNavIcon(route: String?, selected: Boolean): ImageVector = when (route) {
    "home" -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    "downloaded" -> if (selected) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
    "playlists" -> if (selected) Icons.AutoMirrored.Rounded.QueueMusic else Icons.AutoMirrored.Outlined.QueueMusic
    else -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
}
