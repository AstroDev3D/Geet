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
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val swipeThreshold = with(LocalDensity.current) { 60.dp.toPx() }
    val swipe = remember { Animatable(0f) }

    val themePrefs = remember { ThemePreferences(context) }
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

    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = MaterialTheme.colorScheme
    val geetSettings = LocalGeetSettings.current
    val effectiveCompact = compact || geetSettings.compactMiniPlayer
    val pillHeight = if (effectiveCompact) 52.dp else if (isMaterial) 60.dp else 58.dp
    val pillCorner = if (isMaterial) 20.dp else pillHeight * 0.5f
    val artSize = if (effectiveCompact) 38.dp else if (isMaterial) 44.dp else 42.dp
    val artCorner = if (isMaterial) 10.dp else if (effectiveCompact) 19.dp else 10.dp

    val surfaceTint = remember(animatedTint, isDark, useDynamicColors, geetSettings.mornyeStyleEnabled) {
        val raw = normalizeGlassAccentTint(if (useDynamicColors) animatedTint else null, isDark)
        if (isDark && geetSettings.mornyeStyleEnabled) {
            raw.copy(alpha = 0.68f).compositeOver(Color.Black.copy(alpha = 0.38f)).copy(alpha = 1f)
        } else {
            raw
        }
    }
    val primaryTextColor = if (isMaterial) {
        matScheme.onSurface
    } else {
        remember(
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
    }
    val secondaryTextColor = if (isMaterial) {
        matScheme.onSurfaceVariant
    } else {
        primaryTextColor.copy(alpha = if (isDark) 0.68f else 0.62f)
    }

    val morphProgress = sheetState?.progress ?: 0f
    val hideInlineThumb = morphProgress > 0.03f && morphProgress < 0.44f
    val pillAlpha = 1f - Motion.smoothStep(Motion.subProgress(morphProgress, 0.06f, 0.30f))
    val pillContentAlpha = PlayerMorphMath.miniContentAlpha(morphProgress)
    val pillInteraction = remember { MutableInteractionSource() }

    val pillShape = if (isMaterial) RoundedCornerShape(pillCorner) else CircleShape
    Box(
        modifier = modifier
            .fillMaxSize()
            .registerMiniPillBounds(cornerRadius = pillCorner)
            .graphicsLayer {
                alpha = pillAlpha
                shadowElevation = ((if (isMaterial) 8f else 24f) * pillAlpha).dp.toPx()
                shape = pillShape
                ambientShadowColor = Color.Black.copy(alpha = (if (isMaterial) 0.16f else 0.28f) * pillAlpha)
                spotShadowColor = Color.Black.copy(alpha = (if (isMaterial) 0.20f else 0.34f) * pillAlpha)
            }
            .clip(pillShape)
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
                    Modifier.pointerInput(sheetState) {
                        var accumulatedVelocity = 0f
                        detectVerticalDragGestures(
                            onDragEnd = {
                                sheetState.onDragEnd(
                                    velocityY = accumulatedVelocity,
                                    startedExpanded = false,
                                    onSettledExpanded = { trackViewModel.showPlayerBottomSheet() },
                                    onSettledCollapsed = { trackViewModel.dismissPlayerBottomSheet() },
                                )
                                accumulatedVelocity = 0f
                            },
                            onDragCancel = {
                                sheetState.collapseSoft()
                                accumulatedVelocity = 0f
                            },
                            onVerticalDrag = { change, dragAmount ->
                                if (dragAmount < -10f && sheetState.progress == 0f) {
                                    change.consume()
                                    accumulatedVelocity = dragAmount * 45f
                                    sheetState.onDragDelta(dragAmount, totalTravelPx = 1400f)
                                } else if (dragAmount < 0f || sheetState.progress > 0f) {
                                    change.consume()
                                    accumulatedVelocity = dragAmount * 45f
                                    sheetState.onDragDelta(dragAmount, totalTravelPx = 1400f)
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
            .then(
                if (isMaterial) {
                    Modifier
                        .border(0.75.dp, matScheme.outlineVariant.copy(alpha = 0.45f), pillShape)
                        .background(
                            color = if (reduceBlur) matScheme.surfaceContainerHigh else matScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                            shape = pillShape,
                        )
                } else {
                    Modifier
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
                }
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
            trackColor = if (isMaterial) matScheme.secondaryContainer else primaryTextColor.copy(alpha = 0.14f),
            progressColor = if (isMaterial) matScheme.primary else accentProgressColor,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = if (isMaterial) 16.dp else 24.dp, vertical = 2.dp)
                .height(2.5.dp)
                .graphicsLayer { alpha = pillContentAlpha },
        )

        // Exact Pear Music swipe row: translates & fades out on swipe, snaps opposite side, springs back in
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 9.dp, end = if (isMaterial) 8.dp else 6.dp)
                .graphicsLayer {
                    translationX = swipe.value
                    val w = size.width.coerceAtLeast(1f)
                    alpha = pillContentAlpha * (1f - (abs(swipe.value) / w).coerceIn(0f, 0.7f))
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(artSize)
                    .registerMiniArtworkBounds(cornerRadius = artCorner)
                    .graphicsLayer { alpha = if (hideInlineThumb) 0f else 1f }
                    .clip(RoundedCornerShape(artCorner))
                    .then(
                        if (!isMaterial) {
                            Modifier.border(
                                width = 0.5.dp,
                                color = Color.White.copy(alpha = if (isDark) 0.24f else 0.50f),
                                shape = RoundedCornerShape(artCorner),
                            )
                        } else {
                            Modifier
                        }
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
                    style = if (isMaterial) MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    else AppTheme.type.subhead.copy(fontWeight = FontWeight.SemiBold),
                    color = primaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!effectiveCompact) {
                    Text(
                        text = track.artist,
                        style = if (isMaterial) MaterialTheme.typography.bodySmall else AppTheme.type.footnote,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (isMaterial) {
                // Mornye Material 3 Expressive mini transport pair: primary play pill + secondaryContainer next
                androidx.compose.material3.Surface(
                    onClick = {
                        runCatching {
                            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                        }
                        trackViewModel.togglePlayPause()
                    },
                    shape = if (isPlaying) RoundedCornerShape(14.dp) else CircleShape,
                    color = matScheme.primary,
                    contentColor = matScheme.onPrimary,
                    modifier = Modifier
                        .size(width = if (effectiveCompact) 42.dp else 46.dp, height = 38.dp)
                        .testTag("mini_player_play_pause"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                if (!effectiveCompact) {
                    Spacer(Modifier.width(6.dp))
                    androidx.compose.material3.Surface(
                        onClick = {
                            runCatching {
                                view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                            }
                            scope.launch {
                                if (!reduceMotion) swipe.animateTo(-280f, tween(110))
                                trackViewModel.playNext()
                                if (!reduceMotion) {
                                    swipe.snapTo(180f)
                                    swipe.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f))
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = matScheme.secondaryContainer,
                        contentColor = matScheme.onSecondaryContainer,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("mini_player_next"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FastForward,
                                contentDescription = "Next track",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            } else {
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
                            if (!reduceMotion) swipe.animateTo(-280f, tween(110))
                            trackViewModel.playNext()
                            if (!reduceMotion) {
                                swipe.snapTo(180f)
                                swipe.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f))
                            }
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
