package com.example.ui.material

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.settings.LocalGeetSettings
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.player.PlayerMorphMath
import com.example.ui.player.PlayerSheetState
import com.example.ui.player.registerMiniArtworkBounds
import com.example.ui.player.registerMiniPillBounds
import com.example.ui.rememberArtworkPalette
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.buildSeededMaterialColorScheme
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import com.example.ui.utils.materialPressGive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Pure Mornye Material 3 Expressive floating mini-player matching `lib/widgets/mini_player.dart`
 * and `lib/widgets/expressive_playback_transport.dart` (mini pair):
 * - Zero Liquid Glass / Pear / iOS / SolarIcons dependencies.
 * - `20.dp` floating card on tonal `surfaceContainerHigh`, `44.dp` artwork (`10.dp` radius).
 * - Morphing `60×44.dp` Play/Pause `primary` button (round paused ↔ rounded-square playing)
 *   paired with `44×44.dp` `secondaryContainer` Next button.
 * - Horizontal swipe skips tracks; tap or swipe-up expands into the full player morph.
 */
@Composable
fun MaterialMiniPlayer(
    trackViewModel: TrackViewModel,
    onExpandPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: PlayerSheetState? = null,
    compact: Boolean = false,
) {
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
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()

    val baseScheme = MaterialTheme.colorScheme
    val isDark = baseScheme.surface.luminance() < 0.5f
    val artworkPalette = rememberArtworkPalette(
        context = context,
        imageUrl = track.coverUrl,
        defaultColor = baseScheme.primary,
    )
    val cardScheme = remember(useDynamicColors, artworkPalette.dominant, isDark, baseScheme) {
        if (useDynamicColors && track.coverUrl.isNotBlank() && artworkPalette.dominant != baseScheme.primary) {
            buildSeededMaterialColorScheme(artworkPalette.dominant, darkTheme = isDark)
        } else {
            baseScheme
        }
    }

    val geetSettings = LocalGeetSettings.current
    val effectiveCompact = compact || geetSettings.compactMiniPlayer
    val cardCorner = if (effectiveCompact) 26.dp else MaterialTokens.floatingCardRadius
    val artSize = if (effectiveCompact) 38.dp else MaterialTokens.coverMini
    val artCorner = if (effectiveCompact) 19.dp else MaterialTokens.floatingCoverRadius
    val cardShape = RoundedCornerShape(cardCorner)

    val containerBg by animateColorAsState(
        targetValue = if (reduceBlurPref) {
            cardScheme.surfaceContainerHigh
        } else {
            cardScheme.surfaceContainerHigh.copy(alpha = 0.94f)
        },
        animationSpec = tween(260),
        label = "matMiniBg",
    )
    val playRadius by animateDpAsState(
        targetValue = if (isPlaying) 14.dp else 22.dp,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else spring(0.72f, 400f),
        label = "matMiniPlayRad",
    )

    val morphProgress = sheetState?.progress ?: 0f
    val hideInlineThumb = morphProgress > 0.03f && morphProgress < 0.44f
    val pillAlpha = 1f - Motion.smoothStep(Motion.subProgress(morphProgress, 0.06f, 0.30f))
    val pillContentAlpha = PlayerMorphMath.miniContentAlpha(morphProgress)
    val cardInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .registerMiniPillBounds(cornerRadius = cardCorner)
            .graphicsLayer {
                alpha = pillAlpha
                shadowElevation = (8f * pillAlpha).dp.toPx()
                shape = cardShape
                ambientShadowColor = Color.Black.copy(alpha = 0.16f * pillAlpha)
                spotShadowColor = Color.Black.copy(alpha = 0.22f * pillAlpha)
            }
            .clip(cardShape)
            .background(containerBg, cardShape)
            .border(0.75.dp, cardScheme.outlineVariant.copy(alpha = 0.40f), cardShape)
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
                                    if (!reduceMotion) swipe.animateTo(-size.width.toFloat() * 0.6f, tween(140))
                                    trackViewModel.playNext()
                                    if (!reduceMotion) swipe.snapTo(size.width.toFloat() * 0.4f)
                                }
                                dx > swipeThreshold -> {
                                    runCatching {
                                        view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                    }
                                    if (!reduceMotion) swipe.animateTo(size.width.toFloat() * 0.6f, tween(140))
                                    trackViewModel.playPrevious()
                                    if (!reduceMotion) swipe.snapTo(-size.width.toFloat() * 0.4f)
                                }
                            }
                            if (reduceMotion) swipe.snapTo(0f)
                            else swipe.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f))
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
            .semantics {
                contentDescription = "Now playing ${track.title} by ${track.artist}. Tap or swipe up to open full player."
            }
            .testTag("mini_player_container")
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = onExpandPlayer,
            ),
    ) {
        MaterialMiniProgressHairline(
            trackViewModel = trackViewModel,
            trackColor = cardScheme.secondaryContainer,
            progressColor = cardScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp)
                .height(2.5.dp)
                .graphicsLayer { alpha = pillContentAlpha },
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp, end = 8.dp)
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
                    .background(cardScheme.surfaceContainerHighest),
            ) {
                AnimatedContent(
                    targetState = track.coverUrl,
                    transitionSpec = {
                        val dur = if (reduceMotion) Motion.ReducedMotionFadeMs else Motion.AppearDurationMs
                        fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                    },
                    label = "matMiniArtCrossfade",
                ) { cover ->
                    TrackCover(
                        coverUrl = cover,
                        contentDescription = "${track.title} album art",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cardScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!effectiveCompact) {
                    Text(
                        text = track.artist.ifBlank { "Local Audio" },
                        style = MaterialTheme.typography.bodySmall,
                        color = cardScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Mornye ExpressivePlaybackTransport(mini = true): 60×44 primary play + 44×44 next
            val playW = if (effectiveCompact) 44.dp else 56.dp
            val btnH = if (effectiveCompact) 38.dp else 44.dp
            Surface(
                onClick = {
                    runCatching {
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                    }
                    trackViewModel.togglePlayPause()
                },
                interactionSource = playInteraction,
                shape = RoundedCornerShape(playRadius),
                color = cardScheme.primary,
                contentColor = cardScheme.onPrimary,
                modifier = Modifier
                    .size(width = playW, height = btnH)
                    .materialPressGive(playInteraction, pressedScale = 0.94f)
                    .testTag("mini_player_play_pause"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            if (!effectiveCompact) {
                Spacer(Modifier.width(6.dp))
                Surface(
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
                    interactionSource = nextInteraction,
                    shape = RoundedCornerShape(14.dp),
                    color = cardScheme.secondaryContainer,
                    contentColor = cardScheme.onSecondaryContainer,
                    modifier = Modifier
                        .size(width = 44.dp, height = btnH)
                        .materialPressGive(nextInteraction, pressedScale = 0.92f)
                        .testTag("mini_player_next"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MaterialMiniProgressHairline(
    trackViewModel: TrackViewModel,
    trackColor: Color,
    progressColor: Color,
    modifier: Modifier = Modifier,
) {
    val progress by trackViewModel.progress.collectAsStateWithLifecycle()
    Canvas(modifier = modifier) {
        val radius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
        drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
        val fillW = size.width * progress.coerceIn(0f, 1f)
        if (fillW > 0.5f) {
            drawRoundRect(color = progressColor, size = Size(fillW, size.height), cornerRadius = radius)
        }
    }
}
