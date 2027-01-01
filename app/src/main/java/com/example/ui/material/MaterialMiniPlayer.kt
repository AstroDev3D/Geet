package com.example.ui.material

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import com.example.ui.components.LocalAppBackdrop
import com.example.ui.components.backdrop.drawBackdrop
import com.example.ui.components.backdrop.effects.blur
import com.example.ui.components.backdrop.effects.colorControls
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
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Pure Mornye Material 3 Expressive floating mini-player matching `lib/widgets/mini_player.dart`,
 * `lib/widgets/expressive_playback_transport.dart` (mini pair), and `lib/widgets/holiday_snow.dart`
 * (`SnowLedge`):
 * - `20.dp` floating card (`60.dp` height) with artwork-tinted `surfaceContainerHigh`.
 * - Unclipped `SnowLedge` snowbank resting along the top rim, brushing off on horizontal drag
 *   and dropping clumps on upward expand swipe.
 * - `44.dp` artwork (`10.dp` radius), bold single-line title, scrolling marquee artist subtitle.
 * - Morphing `56x44.dp` Play/Pause primary button (`14.dp` playing <-> `22.dp` paused) with
 *   `MaterialGlyphSwap` and expressive press squish against `44x44.dp` Next tonal button.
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
    val animSpeed = com.example.ui.utils.LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val swipeThreshold = with(density) { 60.dp.toPx() }
    val nextSwipeOutPx = with(density) { 96.dp.toPx() }
    val nextSwipeInPx = with(density) { 64.dp.toPx() }
    val swipe = remember { Animatable(0f) }

    val themePrefs = remember(context) { ThemePreferences.getInstance(context) }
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
    // Use un-animated cover/seed key so animated primary transitions never rebuild the color scheme every frame
    val cardScheme = remember(track.id, track.coverUrl, useDynamicColors, artworkPalette.dominant, isDark, baseScheme) {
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

    val appBackdrop = LocalAppBackdrop.current
    val useFrostedGlass = appBackdrop != null &&
        !reduceBlurPref &&
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

    val containerBg by animateColorAsState(
        targetValue = when {
            useFrostedGlass -> cardScheme.surfaceContainerHigh.copy(alpha = 0.56f)
            reduceBlurPref -> cardScheme.surfaceContainerHigh
            else -> cardScheme.surfaceContainerHigh.copy(alpha = 0.94f)
        },
        animationSpec = if (reduceMotion) snap() else tween((280f / animSpeed).toInt().coerceAtLeast(80)),
        label = "matMiniBg",
    )
    val rimColor = if (useFrostedGlass) {
        Color.White.copy(alpha = if (isDark) 0.16f else 0.58f)
    } else {
        cardScheme.outlineVariant.copy(alpha = 0.40f)
    }
    val playRadius by animateDpAsState(
        targetValue = if (isPlaying) 14.dp else 22.dp,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 400f * animSpeed),
        label = "matMiniPlayRad",
    )

    val morphProgressState = androidx.compose.runtime.remember {
        androidx.compose.runtime.derivedStateOf { sheetState?.progress ?: 0f }
    }
    val morphProgress = morphProgressState.value
    val hideInlineThumb = morphProgress > 0.03f && morphProgress < 0.44f
    val pillAlpha = 1f - Motion.smoothStep(Motion.subProgress(morphProgress, 0.06f, 0.30f))
    val pillContentAlpha = PlayerMorphMath.miniContentAlpha(morphProgress)
    val cardInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val playPressed by playInteraction.collectIsPressedAsState()
    val nextPressed by nextInteraction.collectIsPressedAsState()
    val latestTrackViewModel by androidx.compose.runtime.rememberUpdatedState(trackViewModel)
    val latestOnExpand by androidx.compose.runtime.rememberUpdatedState(onExpandPlayer)
    val latestSheetState by androidx.compose.runtime.rememberUpdatedState(sheetState)
    val screenHeightPx = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.toPx() }.coerceAtLeast(600f)

    val layoutRegistry = com.example.ui.player.LocalPlayerLayoutRegistry.current
    androidx.compose.runtime.DisposableEffect(layoutRegistry) {
        onDispose {
            layoutRegistry?.clearMiniBounds()
        }
    }

    val basePlayW = if (effectiveCompact) 44.dp else 56.dp
    val baseNextW = 44.dp
    val btnH = if (effectiveCompact) 38.dp else 44.dp
    val squishDp = 7.dp
    val playWidthTarget = when {
        effectiveCompact || reduceMotion -> basePlayW
        playPressed -> basePlayW + squishDp
        nextPressed -> basePlayW - squishDp
        else -> basePlayW
    }
    val nextWidthTarget = when {
        effectiveCompact || reduceMotion -> baseNextW
        nextPressed -> baseNextW + squishDp
        playPressed -> baseNextW - squishDp
        else -> baseNextW
    }
    val playW by animateDpAsState(playWidthTarget, if (reduceMotion) snap() else spring(0.75f, 520f * animSpeed), label = "miniPlayW")
    val nextW by animateDpAsState(nextWidthTarget, if (reduceMotion) snap() else spring(0.75f, 520f * animSpeed), label = "miniNextW")

    // SnowLedge wraps outside clip(cardShape) so the undulating bank sits above the top rim unclipped
    SnowLedge(
        cornerRadius = cardCorner,
        open = morphProgress < 0.04f && !effectiveCompact,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = pillAlpha },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (morphProgress < 0.02f) Modifier.registerMiniPillBounds(cornerRadius = cardCorner)
                    else Modifier
                )
                .graphicsLayer {
                    shadowElevation = (8f * pillAlpha).dp.toPx()
                    shape = cardShape
                    ambientShadowColor = Color.Black.copy(alpha = 0.16f * pillAlpha)
                    spotShadowColor = Color.Black.copy(alpha = 0.22f * pillAlpha)
                }
                .let { base ->
                    if (useFrostedGlass) {
                        base.drawBackdrop(
                            backdrop = appBackdrop,
                            shape = { cardShape },
                            effects = {
                                colorControls(saturation = 1.25f)
                                blur(24.dp.toPx())
                            },
                            onDrawSurface = {
                                drawRect(color = containerBg, size = size)
                            },
                            backdropScale = 0.5f,
                        )
                    } else {
                        base
                            .clip(cardShape)
                            .background(containerBg, cardShape)
                    }
                }
                .border(0.75.dp, rimColor, cardShape)
                .pointerInput(reduceMotion) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val dx = swipe.value
                            scope.launch {
                                when {
                                    dx < -swipeThreshold -> {
                                        runCatching {
                                            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                        }
                                        if (!reduceMotion) swipe.animateTo(-size.width.toFloat() * 0.6f, tween((140f / animSpeed).toInt().coerceAtLeast(60)))
                                        latestTrackViewModel.playNext()
                                        if (!reduceMotion) swipe.snapTo(size.width.toFloat() * 0.4f)
                                    }
                                    dx > swipeThreshold -> {
                                        runCatching {
                                            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                                        }
                                        if (!reduceMotion) swipe.animateTo(size.width.toFloat() * 0.6f, tween((140f / animSpeed).toInt().coerceAtLeast(60)))
                                        latestTrackViewModel.playPrevious()
                                        if (!reduceMotion) swipe.snapTo(-size.width.toFloat() * 0.4f)
                                    }
                                }
                                if (reduceMotion) swipe.snapTo(0f)
                                else swipe.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f * animSpeed))
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                if (reduceMotion) swipe.snapTo(0f)
                                else swipe.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f * animSpeed))
                            }
                        },
                    ) { change, dragAmount ->
                        change.consume()
                        scope.launch { swipe.snapTo(swipe.value + dragAmount) }
                    }
                }
                .then(
                    if (sheetState != null) {
                        Modifier.pointerInput(sheetState, screenHeightPx) {
                            val velocityTracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                            detectVerticalDragGestures(
                                onDragStart = { velocityTracker.resetTracking() },
                                onDragEnd = {
                                    val velocityY = velocityTracker.calculateVelocity().y
                                    latestSheetState?.onDragEnd(
                                        velocityY = velocityY,
                                        startedExpanded = false,
                                        onSettledExpanded = { latestTrackViewModel.showPlayerBottomSheet() },
                                        onSettledCollapsed = { latestTrackViewModel.dismissPlayerBottomSheet() },
                                    )
                                },
                                onDragCancel = {
                                    latestSheetState?.collapseSoft()
                                    latestTrackViewModel.dismissPlayerBottomSheet()
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    val ss = latestSheetState ?: return@detectVerticalDragGestures
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    if (dragAmount < -6f && ss.progress == 0f) {
                                        change.consume()
                                        ss.onDragDelta(dragAmount, totalTravelPx = screenHeightPx)
                                    } else if (dragAmount < 0f || ss.progress > 0f) {
                                        change.consume()
                                        ss.onDragDelta(dragAmount, totalTravelPx = screenHeightPx)
                                    }
                                },
                            )
                        }
                    } else {
                        Modifier.pointerInput(Unit) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (dragAmount < -10f) latestOnExpand()
                            }
                        }
                    }
                )
                .semantics {
                    val stateLabel = if (isPlaying) "Playing" else "Paused"
                    contentDescription = "$stateLabel ${track.title} by ${track.artist.ifBlank { "Local Audio" }}. Tap or swipe up to open full player."
                }
                .testTag("mini_player_container")
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null,
                    enabled = morphProgress < 0.08f,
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
                        .then(
                            if (morphProgress < 0.02f) Modifier.registerMiniArtworkBounds(cornerRadius = artCorner)
                            else Modifier
                        )
                        .graphicsLayer { alpha = if (hideInlineThumb) 0f else 1f }
                        .clip(RoundedCornerShape(artCorner))
                        .background(cardScheme.surfaceContainerHighest),
                ) {
                    AnimatedContent(
                        targetState = track.id to track.coverUrl,
                        transitionSpec = {
                            val dur = if (reduceMotion) Motion.ReducedMotionFadeMs else (Motion.AppearDurationMs / animSpeed).toInt().coerceAtLeast(60)
                            fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                        },
                        label = "matMiniArtCrossfade",
                    ) { (_, cover) ->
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
                            overflow = if (reduceMotion) TextOverflow.Ellipsis else TextOverflow.Clip,
                            modifier = if (reduceMotion) Modifier else Modifier.basicMarquee(),
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                // ExpressivePlaybackTransport(mini = true): 56x44 primary Play/Pause + 44x44 Next with squish + GlyphSwap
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
                        .testTag("mini_player_play_pause"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        MaterialGlyphSwap(targetState = isPlaying) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                modifier = Modifier.size(24.dp),
                            )
                        }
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
                                if (!reduceMotion) swipe.animateTo(-nextSwipeOutPx, tween((110f / animSpeed).toInt().coerceAtLeast(50)))
                                trackViewModel.playNext()
                                if (!reduceMotion) {
                                    swipe.snapTo(nextSwipeInPx)
                                    swipe.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f * animSpeed))
                                }
                            }
                        },
                        interactionSource = nextInteraction,
                        shape = RoundedCornerShape(14.dp),
                        color = cardScheme.secondaryContainer,
                        contentColor = cardScheme.onSecondaryContainer,
                        modifier = Modifier
                            .size(width = nextW, height = btnH)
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
}

@Composable
private fun MaterialMiniProgressHairline(
    trackViewModel: TrackViewModel,
    trackColor: Color,
    progressColor: Color,
    modifier: Modifier = Modifier,
) {
    val progressState = trackViewModel.progress.collectAsStateWithLifecycle()
    Canvas(modifier = modifier) {
        val radius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
        drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
        val fillW = size.width * progressState.value.coerceIn(0f, 1f)
        if (fillW > 0.5f) {
            drawRoundRect(color = progressColor, size = Size(fillW, size.height), cornerRadius = radius)
        }
    }
}
