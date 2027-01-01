package com.example.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.settings.COLOR_UNSPECIFIED_ARG
import com.example.data.settings.LocalGeetSettings
import com.example.data.settings.argbIntToColor
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.components.GlassStyle
import com.example.ui.components.LocalGlassEffectConfig
import com.example.ui.components.bounceClick
import com.example.ui.components.glassContentColorFor
import com.example.ui.components.miniPlayerGlass
import com.example.ui.components.mornyeGlassRim
import com.example.ui.components.normalizeGlassAccentTint
import com.example.ui.rememberArtworkPalette
import com.example.ui.theme.AppTheme
import com.example.ui.theme.ThemePreferences
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Exact Pear Music floating Liquid Glass capsule MiniPlayer adapted to Geet's
 * [TrackViewModel] and [PlayerSheetState]:
 * - Slide out/snap opposite/spring back horizontal swipe skip animation (60dp threshold).
 * - Swipe up (< -10f) or tap expands the full Now Playing sheet.
 * - Inline [compact] mode (on downward scroll): 40dp circle artwork, title only, Play/Pause.
 * - Isolated Canvas progress hairline along the bottom rim.
 */
@Composable
fun FloatingMiniPlayer(
    trackViewModel: TrackViewModel,
    onExpandPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: PlayerSheetState? = null,
    compact: Boolean = false,
    backdropFrozen: () -> Boolean = { false },
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialMiniPlayer(
            trackViewModel = trackViewModel,
            onExpandPlayer = onExpandPlayer,
            modifier = modifier,
            sheetState = sheetState,
            compact = compact,
        )
        return
    }
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val track = currentTrack ?: return

    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val swipeThreshold = with(density) { 60.dp.toPx() }
    val nextSwipeOutPx = with(density) { 104.dp.toPx() }
    val nextSwipeInPx = with(density) { 68.dp.toPx() }
    val screenTravelPx = remember(context) {
        context.resources.displayMetrics.heightPixels.toFloat().coerceAtLeast(600f)
    }
    val swipe = remember { Animatable(0f) }
    val registry = LocalPlayerLayoutRegistry.current
    androidx.compose.runtime.DisposableEffect(registry) {
        onDispose { registry?.clearMiniBounds() }
    }

    val themePrefs = remember(context) { ThemePreferences.getInstance(context) }
    val useDynamicColors by themePrefs.playerArtworkColors.collectAsStateWithLifecycle()
    val reduceBlurPref by themePrefs.reduceBlur.collectAsStateWithLifecycle()
    val glassConfig = LocalGlassEffectConfig.current
    val reduceBlur = glassConfig.style == GlassStyle.TRANSPARENT || reduceBlurPref

    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val behindColor = MaterialTheme.colorScheme.background
    val c = AppTheme.colors

    val artworkPalette = rememberArtworkPalette(
        context = context,
        imageUrl = track.coverUrl,
        defaultColor = c.accent,
    )
    val animatedTint by animateColorAsState(
        targetValue = if (useDynamicColors) artworkPalette.dominant else Color.Transparent,
        animationSpec = Motion.appear(),
        label = "floatingMiniTint",
    )
    val accentProgressColor by animateColorAsState(
        targetValue = if (useDynamicColors) artworkPalette.vibrant else c.accent,
        animationSpec = Motion.appear(),
        label = "floatingMiniAccent",
    )

    val geetSettings = LocalGeetSettings.current
    val effectiveCompact = compact || geetSettings.compactMiniPlayer
    val pillHeight = if (effectiveCompact) 52.dp else 58.dp
    val pillCorner = pillHeight * 0.5f
    val artSize = if (effectiveCompact) 38.dp else 42.dp
    val artCorner = if (effectiveCompact) 19.dp else 10.dp

    val surfaceTint = remember(animatedTint, isDark, useDynamicColors, geetSettings.mornyeStyleEnabled) {
        val raw = normalizeGlassAccentTint(if (useDynamicColors) animatedTint else null, isDark)
        if (isDark && geetSettings.mornyeStyleEnabled) {
            raw.copy(alpha = 0.68f).compositeOver(Color.Black.copy(alpha = 0.38f)).copy(alpha = 1f)
        } else {
            raw
        }
    }
    val primaryTextColor = remember(
        behindColor,
        surfaceTint,
        isDark,
        geetSettings.glassAdaptiveContrast,
        geetSettings.glassTextArgb,
    ) {
        if (!geetSettings.glassAdaptiveContrast && geetSettings.glassTextArgb != COLOR_UNSPECIFIED_ARG) {
            argbIntToColor(geetSettings.glassTextArgb)
        } else {
            glassContentColorFor(
                behind = behindColor,
                tint = surfaceTint,
                opacity = if (isDark) 0.62f else 0.66f,
            )
        }
    }
    val secondaryTextColor = primaryTextColor.copy(alpha = if (isDark) 0.68f else 0.62f)
    val pillInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .registerMiniPillBounds(cornerRadius = pillCorner)
            .graphicsLayer {
                val mp = sheetState?.progress ?: 0f
                val pillAlpha = 1f - Motion.smoothStep(Motion.subProgress(mp, 0.06f, 0.30f))
                alpha = pillAlpha
                shadowElevation = (24f * pillAlpha).dp.toPx()
                shape = CircleShape
                ambientShadowColor = Color.Black.copy(alpha = 0.28f * pillAlpha)
                spotShadowColor = Color.Black.copy(alpha = 0.34f * pillAlpha)
            }
            .clip(CircleShape)
            .pointerInput(track.id, reduceMotion) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        val dx = swipe.value
                        scope.launch {
                            when {
                                dx < -swipeThreshold -> {
                                    runCatching {
                                        view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                    }
                                    if (!reduceMotion) {
                                        swipe.animateTo(-size.width.toFloat() * 0.6f, tween(140))
                                    }
                                    trackViewModel.playNext()
                                    if (!reduceMotion) {
                                        swipe.snapTo(size.width.toFloat() * 0.4f)
                                    }
                                }
                                dx > swipeThreshold -> {
                                    runCatching {
                                        view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                    }
                                    if (!reduceMotion) {
                                        swipe.animateTo(size.width.toFloat() * 0.6f, tween(140))
                                    }
                                    trackViewModel.playPrevious()
                                    if (!reduceMotion) {
                                        swipe.snapTo(-size.width.toFloat() * 0.4f)
                                    }
                                }
                            }
                            if (reduceMotion) {
                                swipe.snapTo(0f)
                            } else {
                                swipe.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f))
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            if (reduceMotion) swipe.snapTo(0f)
                            else swipe.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f))
                        }
                    },
                ) { change, dragAmount ->
                    change.consume()
                    scope.launch { swipe.snapTo(swipe.value + dragAmount) }
                }
            }
            .then(
                if (sheetState != null) {
                    Modifier.pointerInput(sheetState, screenTravelPx) {
                        val velocityTracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                        detectVerticalDragGestures(
                            onDragStart = {
                                velocityTracker.resetTracking()
                            },
                            onDragEnd = {
                                val vy = velocityTracker.calculateVelocity().y
                                velocityTracker.resetTracking()
                                sheetState.onDragEnd(
                                    velocityY = vy,
                                    startedExpanded = false,
                                    onSettledExpanded = { trackViewModel.showPlayerBottomSheet() },
                                    onSettledCollapsed = { trackViewModel.dismissPlayerBottomSheet() },
                                )
                            },
                            onDragCancel = {
                                velocityTracker.resetTracking()
                                sheetState.collapseSoft(onFinished = { trackViewModel.dismissPlayerBottomSheet() })
                            },
                            onVerticalDrag = { change, dragAmount ->
                                if (dragAmount < 0f || sheetState.progress > 0f) {
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    sheetState.onDragDelta(dragAmount, totalTravelPx = screenTravelPx)
                                }
                            },
                        )
                    }
                } else {
                    Modifier.pointerInput(Unit) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (dragAmount < -10f) onExpandPlayer()
                        }
                    }
                }
            )
            .miniPlayerGlass(
                dynamicTintColor = if (useDynamicColors) animatedTint else null,
                isDark = isDark,
                isReducedTransparency = reduceBlur,
                frozen = backdropFrozen,
            )
            .mornyeGlassRim(
                isDark = isDark,
                cornerRadius = pillCorner,
                enabled = geetSettings.mornyeGlassOutlines,
            )
            .semantics {
                contentDescription = "Now playing ${track.title} by ${track.artist}. Tap or swipe up to open full player."
            }
            .testTag("mini_player_container")
            .clickable(
                interactionSource = pillInteraction,
                indication = null,
                onClick = onExpandPlayer,
            ),
    ) {
        // Isolated Canvas progress hairline along bottom rim
        MiniPlayerProgressHairline(
            trackViewModel = trackViewModel,
            trackColor = primaryTextColor.copy(alpha = 0.14f),
            progressColor = accentProgressColor,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 2.dp)
                .height(2.5.dp)
                .graphicsLayer {
                    alpha = PlayerMorphMath.miniContentAlpha(sheetState?.progress ?: 0f)
                },
        )

        // Exact Pear Music swipe row: translates & fades out on swipe, snaps opposite side, springs back in
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 9.dp, end = 6.dp)
                .graphicsLayer {
                    val contentAlpha = PlayerMorphMath.miniContentAlpha(sheetState?.progress ?: 0f)
                    translationX = swipe.value
                    val w = size.width.coerceAtLeast(1f)
                    alpha = contentAlpha * (1f - (abs(swipe.value) / w).coerceIn(0f, 0.7f))
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(artSize)
                    .registerMiniArtworkBounds(cornerRadius = artCorner)
                    .graphicsLayer {
                        val mp = sheetState?.progress ?: 0f
                        alpha = (1f - PlayerMorphMath.morphOverlayAlpha(mp)).coerceIn(0f, 1f)
                    }
                    .clip(RoundedCornerShape(artCorner))
                    .border(
                        width = 0.5.dp,
                        color = Color.White.copy(alpha = if (isDark) 0.24f else 0.50f),
                        shape = RoundedCornerShape(artCorner),
                    ),
            ) {
                AnimatedContent(
                    targetState = track.coverUrl,
                    transitionSpec = {
                        val dur = if (reduceMotion) Motion.ReducedMotionFadeMs else Motion.AppearDurationMs
                        fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                    },
                    label = "miniArtCrossfade",
                ) { cover ->
                    TrackCover(
                        coverUrl = cover,
                        contentDescription = "${track.title} album art",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = AppTheme.type.subhead.copy(fontWeight = FontWeight.SemiBold),
                    color = primaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!effectiveCompact) {
                    Text(
                        text = track.artist,
                        style = AppTheme.type.footnote,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            PearMiniButton(
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                description = if (isPlaying) "Pause" else "Play",
                iconSize = 32.dp,
                tint = primaryTextColor,
                modifier = Modifier.testTag("mini_player_play_pause"),
            ) {
                runCatching {
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                }
                trackViewModel.togglePlayPause()
            }

            if (!effectiveCompact) {
                PearMiniButton(
                    icon = Icons.Rounded.FastForward,
                    description = "Next track",
                    iconSize = 30.dp,
                    tint = primaryTextColor,
                    modifier = Modifier.testTag("mini_player_next"),
                ) {
                    runCatching {
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                    }
                    scope.launch {
                        if (!reduceMotion) swipe.animateTo(-nextSwipeOutPx, tween(110))
                        trackViewModel.playNext()
                        if (!reduceMotion) {
                            swipe.snapTo(nextSwipeInPx)
                            swipe.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PearMiniButton(
    icon: ImageVector,
    description: String,
    iconSize: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .size(44.dp)
            .bounceClick(pressedScale = 0.80f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun MiniPlayerProgressHairline(
    trackViewModel: TrackViewModel,
    trackColor: Color,
    progressColor: Color,
    modifier: Modifier = Modifier,
) {
    val progress by trackViewModel.progress.collectAsStateWithLifecycle()
    Canvas(modifier = modifier) {
        val radius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = radius,
        )
        val fillW = size.width * progress.coerceIn(0f, 1f)
        if (fillW > 0.5f) {
            drawRoundRect(
                color = progressColor,
                size = Size(fillW, size.height),
                cornerRadius = radius,
            )
        }
    }
}
