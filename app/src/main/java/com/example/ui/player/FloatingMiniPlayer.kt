package com.example.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.settings.COLOR_UNSPECIFIED_ARG
import com.example.data.settings.LocalGeetSettings
import com.example.data.settings.argbIntToColor
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.components.GlassStyle
import com.example.ui.components.Hicon
import com.example.ui.components.LocalGlassEffectConfig
import com.example.ui.components.glassContentColorFor
import com.example.ui.components.miniPlayerGlass
import com.example.ui.components.normalizeGlassAccentTint
import com.example.ui.rememberArtworkPalette
import com.example.ui.theme.ThemePreferences
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import com.example.ui.utils.pressScale
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Floating/docked liquid-glass now-playing pill with zero-recomposition drag & progress.
 *
 * Anti-jank upgrades adapted from BitChord's `NowPlayingScreen` & `PlayerControls`:
 * - Horizontal swipe uses a conflated `Channel<Float>` + `Animatable` read strictly inside
 *   `graphicsLayer { translationX = ... }` — zero recompositions per pointer move.
 * - Playback progress hairline is isolated in [MiniPlayerProgressHairline] and drawn via
 *   `Canvas`, so progress ticks never recompose artwork, text, buttons, or Liquid Glass.
 */
@Composable
fun FloatingMiniPlayer(
    trackViewModel: TrackViewModel,
    onExpandPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: PlayerSheetState? = null,
    backdropFrozen: () -> Boolean = { false },
) {
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val track = currentTrack ?: return

    val context = LocalContext.current
    val view = LocalView.current
    val reduceMotion = LocalReduceMotion.current
    val themePrefs = remember { ThemePreferences(context) }
    val useDynamicColors by themePrefs.playerArtworkColors.collectAsStateWithLifecycle()
    val reduceBlurPref by themePrefs.reduceBlur.collectAsStateWithLifecycle()
    val glassConfig = LocalGlassEffectConfig.current
    val reduceBlur = glassConfig.style == GlassStyle.TRANSPARENT || reduceBlurPref

    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val behindColor = MaterialTheme.colorScheme.background

    val artworkPalette = rememberArtworkPalette(
        context = context,
        imageUrl = track.coverUrl,
        defaultColor = MaterialTheme.colorScheme.primary,
    )
    val animatedTint by animateColorAsState(
        targetValue = if (useDynamicColors) artworkPalette.dominant else Color.Transparent,
        animationSpec = Motion.appear(),
        label = "floatingMiniTint",
    )
    val accentProgressColor by animateColorAsState(
        targetValue = if (useDynamicColors) artworkPalette.vibrant else MaterialTheme.colorScheme.primary,
        animationSpec = Motion.appear(),
        label = "floatingMiniAccent",
    )

    val geetSettings = LocalGeetSettings.current
    val compactMini = geetSettings.compactMiniPlayer
    val pillHeight = if (compactMini) 56.dp else 60.dp
    val artSize = if (compactMini) 40.dp else 44.dp

    val surfaceTint = remember(animatedTint, isDark, useDynamicColors) {
        normalizeGlassAccentTint(if (useDynamicColors) animatedTint else null, isDark)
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
                opacity = if (isDark) 0.56f else 0.62f,
            )
        }
    }
    val secondaryTextColor = primaryTextColor.copy(alpha = if (isDark) 0.68f else 0.62f)

    // Conflated drag pipeline: zero recompositions during horizontal skip swipe
    val swipeSettle = remember { Animatable(0f) }
    val swipeTargets = remember { Channel<Float>(Channel.CONFLATED) }
    LaunchedEffect(swipeTargets, reduceMotion) {
        for (target in swipeTargets) {
            val newest = swipeTargets.tryReceive().getOrNull() ?: target
            launch {
                if (newest != swipeSettle.targetValue) {
                    val spec = if (reduceMotion) tween<Float>(Motion.ReducedMotionFadeMs) else spring(stiffness = Spring.StiffnessMediumLow)
                    swipeSettle.animateTo(newest, spec)
                }
            }
        }
    }

    val morphProgress = sheetState?.progress ?: 0f
    val isMorphing = PlayerMorphMath.isMorphInFlight(morphProgress)
    val pillContentAlpha = PlayerMorphMath.miniContentAlpha(morphProgress)
    val pillInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(pillHeight)
            .registerMiniPillBounds(cornerRadius = 30.dp)
            .graphicsLayer {
                translationX = swipeSettle.value
                alpha = if (morphProgress > 0.04f) (1f - (morphProgress / 0.14f)).coerceIn(0f, 1f) else 1f
                shadowElevation = 24.dp.toPx()
                shape = CircleShape
                ambientShadowColor = Color.Black.copy(alpha = 0.30f)
                spotShadowColor = Color.Black.copy(alpha = 0.35f)
            }
            .pressScale(interactionSource = pillInteraction, pressedScale = 0.97f)
            .pointerInput(track.id) {
                var offsetX = 0f
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (offsetX < -92f) {
                            runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
                            trackViewModel.playNext()
                        } else if (offsetX > 92f) {
                            runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
                            trackViewModel.playPrevious()
                        }
                        offsetX = 0f
                        swipeTargets.trySend(0f)
                    },
                    onDragCancel = {
                        offsetX = 0f
                        swipeTargets.trySend(0f)
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        offsetX = (offsetX + dragAmount * 0.72f).coerceIn(-170f, 170f)
                        swipeTargets.trySend(offsetX)
                    },
                )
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
                                if (dragAmount < 0f || sheetState.progress > 0f) {
                                    change.consume()
                                    accumulatedVelocity = dragAmount * 45f
                                    sheetState.onDragDelta(dragAmount, totalTravelPx = 1400f)
                                }
                            },
                        )
                    }
                } else {
                    Modifier
                }
            )
            .miniPlayerGlass(
                dynamicTintColor = if (useDynamicColors) animatedTint else null,
                isDark = isDark,
                isReducedTransparency = reduceBlur,
                frozen = backdropFrozen,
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
        // Recomposition-isolated Canvas progress hairline
        MiniPlayerProgressHairline(
            trackViewModel = trackViewModel,
            trackColor = primaryTextColor.copy(alpha = 0.14f),
            progressColor = accentProgressColor,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 2.dp)
                .height(2.5.dp)
                .graphicsLayer { alpha = pillContentAlpha },
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(artSize)
                    .registerMiniArtworkBounds(cornerRadius = 13.dp)
                    .graphicsLayer {
                        alpha = if (isMorphing) 0f else 1f
                    }
                    .clip(RoundedCornerShape(13.dp))
                    .border(
                        width = 0.65.dp,
                        color = Color.White.copy(alpha = if (isDark) 0.26f else 0.50f),
                        shape = RoundedCornerShape(13.dp),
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

            Spacer(modifier = Modifier.width(12.dp))

            AnimatedContent(
                targetState = track.id to (track.title to track.artist),
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(Motion.ReducedMotionFadeMs)) togetherWith fadeOut(tween(Motion.ReducedMotionFadeMs))
                    } else {
                        (fadeIn(Motion.appear()) + slideInVertically(Motion.appear()) { it / 3 }) togetherWith
                            (fadeOut(Motion.appear()) + slideOutVertically(Motion.appear()) { -it / 3 })
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { alpha = pillContentAlpha },
                label = "miniMetadataTransition",
            ) { (_, meta) ->
                Column(verticalArrangement = Arrangement.Center) {
                    Text(
                        text = meta.first,
                        color = primaryTextColor,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = meta.second,
                        color = secondaryTextColor,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(2.dp))

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer { alpha = pillContentAlpha }
                    .pressScale(playInteraction, pressedScale = 0.86f)
                    .clip(CircleShape)
                    .testTag("mini_player_play_pause")
                    .clickable(
                        interactionSource = playInteraction,
                        indication = null,
                        role = Role.Button,
                    ) {
                        runCatching {
                            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                        }
                        trackViewModel.togglePlayPause()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(if (isPlaying) Hicon.Pause else Hicon.Play),
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = primaryTextColor,
                    modifier = Modifier.size(25.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer { alpha = pillContentAlpha }
                    .pressScale(nextInteraction, pressedScale = 0.86f)
                    .clip(CircleShape)
                    .testTag("mini_player_next")
                    .clickable(
                        interactionSource = nextInteraction,
                        indication = null,
                        role = Role.Button,
                    ) {
                        runCatching {
                            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                        }
                        trackViewModel.playNext()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(Hicon.Next),
                    contentDescription = "Next track",
                    tint = primaryTextColor,
                    modifier = Modifier.size(23.dp),
                )
            }
        }
    }
}

/**
 * Isolated progress hairline so playback ticks only redraw this tiny Canvas instead of
 * recomposing the entire [FloatingMiniPlayer] and its Liquid Glass shader surface.
 */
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
