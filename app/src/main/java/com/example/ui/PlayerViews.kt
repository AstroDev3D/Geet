package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.Track
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.Hicon
import com.example.ui.components.LiquidGlassVolumeSlider
import com.example.ui.components.PlayerSlider
import com.example.ui.components.glassDepthSurface
import com.example.ui.player.PlayerMorphMath
import com.example.ui.player.registerFullArtworkBounds
import com.example.ui.utils.Motion
import com.example.ui.utils.pressScale
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun NowPlayingView(
    currentTrack: Track?,
    isPlaying: Boolean,
    trackViewModel: TrackViewModel,
    triggerHaptic: () -> Unit,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    accentColor: Color,
    controlBgColor: Color,
    currentVolume: Float,
    onVolumeChange: (Float) -> Unit,
    onQueueClick: () -> Unit,
    onLyricsClick: () -> Unit,
    morphProgress: Float = 1f,
) {
    val progress by trackViewModel.progress.collectAsStateWithLifecycle(initialValue = 0f)
    val positionMs by trackViewModel.playbackPositionMs.collectAsStateWithLifecycle(initialValue = 0L)
    val playbackSpeed by trackViewModel.playbackSpeed.collectAsStateWithLifecycle(initialValue = 1f)
    val sleepTimerMinutes by trackViewModel.sleepTimerMinutesLeft.collectAsStateWithLifecycle(initialValue = null)
    val density = LocalDensity.current

    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekFraction by remember { mutableFloatStateOf(0f) }
    val displayedProgress = if (isDraggingSeek) dragSeekFraction else progress.coerceIn(0f, 1f)

    val isMorphing = PlayerMorphMath.isMorphInFlight(morphProgress)
    val chromeAlpha = PlayerMorphMath.fullChromeAlpha(morphProgress)
    val chromeTranslateY = PlayerMorphMath.fullChromeTranslationY(
        progress = morphProgress,
        maxTravelPx = with(density) { 26.dp.toPx() },
    )

    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Conflated swipe pipeline (zero recompositions per pointer move during track skip)
        val swipeSettle = remember { androidx.compose.animation.core.Animatable(0f) }
        val swipeTargets = remember { kotlinx.coroutines.channels.Channel<Float>(kotlinx.coroutines.channels.Channel.CONFLATED) }
        LaunchedEffect(swipeTargets, reduceMotion) {
            for (target in swipeTargets) {
                val newest = swipeTargets.tryReceive().getOrNull() ?: target
                if (newest != swipeSettle.targetValue) {
                    val spec = if (reduceMotion) {
                        androidx.compose.animation.core.tween<Float>(Motion.ReducedMotionFadeMs)
                    } else {
                        androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow)
                    }
                    swipeSettle.animateTo(newest, spec)
                }
            }
        }

        val artScale by animateFloatAsState(
            targetValue = if (isPlaying) 1f else 0.88f,
            animationSpec = if (reduceMotion) {
                androidx.compose.animation.core.tween(Motion.ReducedMotionFadeMs)
            } else {
                Motion.artworkSpring()
            },
            label = "artScale",
        )
        val artElevationDp by animateFloatAsState(
            targetValue = if (isPlaying) 28f else 10f,
            animationSpec = if (reduceMotion) {
                androidx.compose.animation.core.tween(Motion.ReducedMotionFadeMs)
            } else {
                Motion.artworkSpring()
            },
            label = "artElevation",
        )

        val artShape = RoundedCornerShape(24.dp)

        // Elevated Artwork Stage registered as morph destination rect
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .aspectRatio(1f)
                .registerFullArtworkBounds(cornerRadius = 24.dp)
                .pointerInput(currentTrack?.id) {
                    var dragX = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragX < -96f) {
                                triggerHaptic()
                                trackViewModel.playNext()
                            } else if (dragX > 96f) {
                                triggerHaptic()
                                trackViewModel.playPrevious()
                            }
                            dragX = 0f
                            swipeTargets.trySend(0f)
                        },
                        onDragCancel = {
                            dragX = 0f
                            swipeTargets.trySend(0f)
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            dragX = (dragX + dragAmount * 0.8f).coerceIn(-220f, 220f)
                            swipeTargets.trySend(dragX)
                        },
                    )
                }
                .graphicsLayer {
                    translationX = swipeSettle.value
                    scaleX = artScale
                    scaleY = artScale
                    alpha = if (isMorphing) 0f else 1f
                    shape = artShape
                    clip = true
                    shadowElevation = artElevationDp.dp.toPx()
                    ambientShadowColor = Color.Black.copy(alpha = 0.48f)
                    spotShadowColor = Color.Black.copy(alpha = 0.68f)
                }
                .background(Color(0xFF1F1F26))
                .border(0.8.dp, Color.White.copy(alpha = 0.22f), artShape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = currentTrack?.coverUrl,
                transitionSpec = {
                    val dur = if (reduceMotion) Motion.ReducedMotionFadeMs else Motion.AppearDurationMs
                    fadeIn(androidx.compose.animation.core.tween(dur)) togetherWith
                        fadeOut(androidx.compose.animation.core.tween(dur))
                },
                label = "playerArtCrossfade",
            ) { coverUrl ->
                TrackCover(
                    coverUrl = coverUrl,
                    contentDescription = "Album Art",
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Lower player chrome uses ModulateAlpha so fading never double-blends/flashes on last frame
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = chromeAlpha
                    translationY = chromeTranslateY
                    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Track Title, Artist & GlassCircleButton Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = currentTrack?.id to ((currentTrack?.title ?: "No Track Playing") to (currentTrack?.artist ?: "Select a track from your library")),
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(androidx.compose.animation.core.tween(Motion.ReducedMotionFadeMs)) togetherWith
                                fadeOut(androidx.compose.animation.core.tween(Motion.ReducedMotionFadeMs))
                        } else {
                            (fadeIn(Motion.appear()) + slideInVertically(Motion.appear()) { it / 4 }) togetherWith
                                (fadeOut(Motion.appear()) + slideOutVertically(Motion.appear()) { -it / 4 })
                        }
                    },
                    modifier = Modifier.weight(1f),
                    label = "playerTitleMetaTransition",
                ) { (_, meta) ->
                    Column {
                        Text(
                            text = meta.first,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            letterSpacing = (-0.3).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = meta.second,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                val isFav = currentTrack?.isFavorite == true
                GlassCircleButton(
                    onClick = {
                        triggerHaptic()
                        currentTrack?.let { trackViewModel.toggleFavorite(it) }
                    },
                    size = 42.dp,
                    selected = isFav,
                    accentColor = accentColor,
                    modifier = Modifier.testTag("player_favorite_button"),
                ) {
                    Icon(
                        painter = painterResource(if (isFav) Hicon.LikeFilled else Hicon.Like),
                        contentDescription = if (isFav) "Remove from liked" else "Add to liked",
                        modifier = Modifier.size(20.dp),
                        tint = if (isFav) accentColor else primaryTextColor.copy(alpha = 0.90f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // BeatWave Liquid Glass Scrubbing Slider
            PlayerSlider(
                value = displayedProgress,
                onValueChange = { fraction ->
                    isDraggingSeek = true
                    dragSeekFraction = fraction.coerceIn(0f, 1f)
                },
                onValueChangeFinished = {
                    trackViewModel.updateProgress(dragSeekFraction)
                    isDraggingSeek = false
                },
                activeColor = Color.White,
                accentGlowColor = accentColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_seek_slider"),
            )

            // Elapsed Time, Audio Quality / Status Badges, Total Time
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val totalDurationMs = (currentTrack?.durationMs ?: 0L).coerceAtLeast(0L)
                val displayPosMs = if (isDraggingSeek && totalDurationMs > 0L) {
                    (dragSeekFraction * totalDurationMs).toLong()
                } else {
                    positionMs
                }
                val totalSeconds = totalDurationMs / 1000
                val currentSeconds = displayPosMs / 1000
                Text(
                    text = String.format(java.util.Locale.ROOT, "%02d:%02d", currentSeconds / 60, currentSeconds % 60),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = secondaryTextColor,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val rawCodec = currentTrack?.codec ?: currentTrack?.mimeType?.substringAfter("audio/")?.uppercase(java.util.Locale.ROOT)
                    val isLossless = rawCodec?.contains("FLAC", ignoreCase = true) == true ||
                        rawCodec?.contains("ALAC", ignoreCase = true) == true ||
                        rawCodec?.contains("WAV", ignoreCase = true) == true ||
                        rawCodec?.contains("AIFF", ignoreCase = true) == true
                    val isOpus = rawCodec?.contains("OPUS", ignoreCase = true) == true
                    val displayCodec = when {
                        isLossless -> "LOSSLESS"
                        isOpus -> "OPUS"
                        else -> rawCodec ?: ""
                    }
                    if (displayCodec.isNotBlank()) {
                        PlayerInfoChip(
                            text = displayCodec,
                            tint = if (isLossless) accentColor else primaryTextColor.copy(alpha = 0.88f),
                        )
                    }
                    if (playbackSpeed != 1f) {
                        PlayerInfoChip(
                            text = "${playbackSpeed}x",
                            tint = accentColor,
                        )
                    }
                    if (sleepTimerMinutes != null) {
                        PlayerInfoChip(
                            text = "${sleepTimerMinutes}m",
                            tint = accentColor,
                        )
                    }
                }

                Text(
                    text = String.format(java.util.Locale.ROOT, "%02d:%02d", totalSeconds / 60, totalSeconds % 60),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = secondaryTextColor,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val isShuffle by trackViewModel.isShuffleEnabled.collectAsStateWithLifecycle(initialValue = false)
            val repeatMode by trackViewModel.repeatMode.collectAsStateWithLifecycle(initialValue = RepeatMode.OFF)
            val playInteraction = remember { MutableInteractionSource() }
            val prevInteraction = remember { MutableInteractionSource() }
            val nextInteraction = remember { MutableInteractionSource() }
            var lastShuffleTapMs by remember { androidx.compose.runtime.mutableLongStateOf(0L) }

            // 5-Button Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassCircleButton(
                    onClick = {
                        // 400ms debounce guard from PlayerControls.kt prevents live-queue jitter
                        val now = android.os.SystemClock.uptimeMillis()
                        if (now - lastShuffleTapMs >= 400L) {
                            lastShuffleTapMs = now
                            triggerHaptic()
                            trackViewModel.toggleShuffle()
                        }
                    },
                    size = 42.dp,
                    selected = isShuffle,
                    accentColor = accentColor,
                    isOnDarkSurface = true,
                    modifier = Modifier.testTag("player_shuffle_button"),
                ) {
                    Icon(
                        painter = painterResource(
                            if (isShuffle) com.example.ui.components.SolarIcons.ShuffleBold else com.example.ui.components.SolarIcons.Shuffle
                        ),
                        contentDescription = if (isShuffle) "Shuffle on" else "Shuffle off",
                        modifier = Modifier.size(20.dp),
                        tint = if (isShuffle) accentColor else secondaryTextColor,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .pressScale(prevInteraction, pressedScale = 0.86f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = prevInteraction,
                            indication = null,
                            role = Role.Button,
                        ) {
                            triggerHaptic()
                            trackViewModel.playPrevious()
                        }
                        .testTag("player_previous_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(Hicon.Previous),
                        contentDescription = "Previous track",
                        modifier = Modifier.size(32.dp),
                        tint = primaryTextColor,
                    )
                }

                // Hero Play/Pause Circle with tactile press spring
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .pressScale(playInteraction, pressedScale = 0.90f)
                        .graphicsLayer {
                            shape = CircleShape
                            clip = true
                            shadowElevation = 14.dp.toPx()
                            ambientShadowColor = Color.Black.copy(alpha = 0.35f)
                            spotShadowColor = Color.Black.copy(alpha = 0.52f)
                        }
                        .clip(CircleShape)
                        .background(primaryTextColor)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = null,
                            role = Role.Button,
                        ) {
                            triggerHaptic()
                            trackViewModel.togglePlayPause()
                        }
                        .testTag("player_play_pause_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = if (isPlaying) painterResource(Hicon.Pause) else painterResource(Hicon.Play),
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color(0xFF0E0E12),
                        modifier = Modifier.size(34.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .pressScale(nextInteraction, pressedScale = 0.86f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = nextInteraction,
                            indication = null,
                            role = Role.Button,
                        ) {
                            triggerHaptic()
                            trackViewModel.playNext()
                        }
                        .testTag("player_next_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(Hicon.Next),
                        contentDescription = "Next track",
                        modifier = Modifier.size(32.dp),
                        tint = primaryTextColor,
                    )
                }

                GlassCircleButton(
                    onClick = {
                        triggerHaptic()
                        trackViewModel.cycleRepeatMode()
                    },
                    size = 42.dp,
                    selected = repeatMode != RepeatMode.OFF,
                    accentColor = accentColor,
                    isOnDarkSurface = true,
                    modifier = Modifier.testTag("player_repeat_button"),
                ) {
                    val repeatIcon = when (repeatMode) {
                        RepeatMode.ONE -> com.example.ui.components.SolarIcons.RepeatOneBold
                        RepeatMode.ALL -> com.example.ui.components.SolarIcons.RepeatBold
                        RepeatMode.OFF -> com.example.ui.components.SolarIcons.Repeat
                    }
                    Icon(
                        painter = painterResource(repeatIcon),
                        contentDescription = "Repeat mode ${repeatMode.name}",
                        modifier = Modifier.size(20.dp),
                        tint = if (repeatMode != RepeatMode.OFF) accentColor else secondaryTextColor,
                    )
                }
            }

            val hideVolumeBar = com.example.data.settings.LocalGeetSettings.current.hidePlayerVolumeBar
            if (!hideVolumeBar) {
                Spacer(modifier = Modifier.height(6.dp))

                // Liquid Glass Volume Slider with unified Solar volume triad
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(
                            if (currentVolume <= 0.01f) com.example.ui.components.SolarIcons.VolumeMute
                            else com.example.ui.components.SolarIcons.VolumeLow
                        ),
                        contentDescription = "Volume Down",
                        tint = secondaryTextColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    LiquidGlassVolumeSlider(
                        value = currentVolume,
                        onValueChange = onVolumeChange,
                        modifier = Modifier.weight(1f),
                        activeColor = Color.White,
                        trackTint = Color.White,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        painter = painterResource(com.example.ui.components.SolarIcons.Volume),
                        contentDescription = "Volume Up",
                        tint = secondaryTextColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom BeatWave Glass Action Pills: Lyrics & Up Next Queue
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BottomPlayerActionPill(
                    iconRes = Hicon.Lyrics,
                    label = "Lyrics",
                    contentDescription = "Lyrics",
                    testTag = "player_lyrics_button",
                    accentColor = accentColor,
                    onClick = onLyricsClick,
                )
                BottomPlayerActionPill(
                    iconRes = Hicon.Queue,
                    label = "Up Next",
                    contentDescription = "Queue",
                    testTag = "player_queue_button",
                    accentColor = accentColor,
                    onClick = onQueueClick,
                )
            }
        }
    }
}

@Composable
private fun PlayerInfoChip(text: String, tint: Color) {
    Box(
        modifier = Modifier
            .glassDepthSurface(
                shape = RoundedCornerShape(7.dp),
                borderWidth = 0.6.dp,
            )
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            letterSpacing = 0.6.sp,
            color = tint,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun BottomPlayerActionPill(
    iconRes: Int,
    label: String,
    contentDescription: String,
    testTag: String,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .height(48.dp)
            .pressScale(interactionSource, pressedScale = 0.94f)
            .glassDepthSurface(
                shape = CircleShape,
                selected = false,
                accentColor = accentColor,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 22.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun QueueView(queueListState: LazyListState, trackViewModel: TrackViewModel, currentTrack: Track?) {
    val queue by trackViewModel.queue.collectAsStateWithLifecycle()
    val lockedKeys by trackViewModel.lockedQueueItems.collectAsStateWithLifecycle()

    var showTrackMenuIndex by remember { mutableStateOf<Int?>(null) }
    var showTrackDetails by remember { mutableStateOf<Track?>(null) }
    var showAddToPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    val keys = remember(queue) {
        val occurrences = mutableMapOf<Int, Int>()
        queue.map { track ->
            val count = (occurrences[track.id] ?: 0) + 1
            occurrences[track.id] = count
            "queue_${track.id}_$count"
        }
    }

    if (showTrackMenuIndex != null && showTrackMenuIndex!! in queue.indices) {
        val track = queue[showTrackMenuIndex!!]
        val key = keys.getOrNull(showTrackMenuIndex!!)
        val isLocked = lockedKeys.contains(key)
        com.example.ui.components.SongActionMenu(
            track = track,
            trackViewModel = trackViewModel,
            onDismiss = { showTrackMenuIndex = null },
            showSpeedDial = false,
            showLibrary = false,
            onDetails = { showTrackDetails = it },
            onAddToPlaylist = { showAddToPlaylistTrack = it },
            onRemoveFromQueue = { trackViewModel.removeFromQueueAt(showTrackMenuIndex!!) },
            isLocked = isLocked,
            onToggleLock = { if (key != null) trackViewModel.toggleQueueItemLock(key) }
        )
    }

    if (showTrackDetails != null) {
        com.example.ui.components.TrackDetailsDialog(
            track = showTrackDetails!!,
            onDismiss = { showTrackDetails = null }
        )
    }

    if (showAddToPlaylistTrack != null) {
        AddToPlaylistDialog(
            track = showAddToPlaylistTrack!!,
            trackViewModel = trackViewModel,
            onDismissRequest = { showAddToPlaylistTrack = null }
        )
    }

    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var draggedOffset by remember { mutableFloatStateOf(0f) }
    var autoScrollDelta by remember { mutableFloatStateOf(0f) }

    val density = LocalDensity.current
    val maxAutoScrollPx = with(density) { 15.dp.toPx() }
    val edgeDistance = with(density) { 96.dp.toPx() }

    LaunchedEffect(autoScrollDelta, draggedIndex) {
        if (draggedIndex != null && autoScrollDelta != 0f) {
            while (true) {
                if ((autoScrollDelta < 0f && queueListState.canScrollBackward) ||
                    (autoScrollDelta > 0f && queueListState.canScrollForward)
                ) {
                    queueListState.scrollBy(autoScrollDelta)
                }
                delay(16)
            }
        }
    }

    if (queue.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Your Up Next queue is empty",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${queue.size} ${if (queue.size == 1) "track" else "tracks"} in queue",
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            LazyColumn(
                state = queueListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(queue, key = { index, _ -> keys.getOrNull(index) ?: index.toString() }) { index, track ->
                    val isDragging = draggedIndex == index
                    val isLocked = lockedKeys.contains(keys.getOrNull(index))
                    val isCurrent = track.id == currentTrack?.id

                    val zIndex = if (isDragging) 1f else 0f
                    val offset = if (isDragging) draggedOffset else 0f
                    val rowShape = RoundedCornerShape(16.dp)
                    val rowBgColor = when {
                        isDragging -> Color.White.copy(alpha = 0.24f)
                        isCurrent -> Color.White.copy(alpha = 0.16f)
                        else -> Color.White.copy(alpha = 0.07f)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(zIndex)
                            .offset { IntOffset(0, offset.roundToInt()) }
                            .clip(rowShape)
                            .background(rowBgColor)
                            .border(
                                width = 0.6.dp,
                                color = Color.White.copy(alpha = if (isCurrent) 0.30f else 0.12f),
                                shape = rowShape
                            )
                            .clickable { trackViewModel.playTrack(track) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = track.coverUrl,
                            contentDescription = "${track.title} cover",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color.White
                            )
                            Text(
                                text = track.artist,
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(onClick = { showTrackMenuIndex = index }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = Color.White.copy(alpha = 0.74f)
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = "Drag to reorder",
                            tint = if (isLocked) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier
                                .padding(8.dp)
                                .pointerInput(index, isLocked) {
                                    if (isLocked) return@pointerInput
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            draggedIndex = index
                                            draggedOffset = 0f
                                        },
                                        onDragEnd = {
                                            draggedIndex = null
                                            draggedOffset = 0f
                                            autoScrollDelta = 0f
                                        },
                                        onDragCancel = {
                                            draggedIndex = null
                                            draggedOffset = 0f
                                            autoScrollDelta = 0f
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            if (draggedIndex != null) {
                                                draggedOffset += dragAmount

                                                val currentIdx = draggedIndex!!
                                                val visibleItems = queueListState.layoutInfo.visibleItemsInfo
                                                val draggedItemInfo = visibleItems.find { it.index == currentIdx }

                                                if (draggedItemInfo != null) {
                                                    val draggedCenter =
                                                        draggedItemInfo.offset + (draggedItemInfo.size / 2f) + draggedOffset

                                                    var targetIdx: Int? = null
                                                    var targetItemInfo: LazyListItemInfo? = null

                                                    if (dragAmount > 0) {
                                                        var nextIdx = currentIdx + 1
                                                        while (nextIdx < queue.size && lockedKeys.contains(keys.getOrNull(nextIdx))) {
                                                            nextIdx++
                                                        }
                                                        if (nextIdx < queue.size) {
                                                            targetItemInfo = visibleItems.find { it.index == nextIdx }
                                                            targetIdx = nextIdx
                                                        }
                                                    } else if (dragAmount < 0) {
                                                        var prevIdx = currentIdx - 1
                                                        while (prevIdx >= 0 && lockedKeys.contains(keys.getOrNull(prevIdx))) {
                                                            prevIdx--
                                                        }
                                                        if (prevIdx >= 0) {
                                                            targetItemInfo = visibleItems.find { it.index == prevIdx }
                                                            targetIdx = prevIdx
                                                        }
                                                    }

                                                    if (targetIdx != null && targetItemInfo != null) {
                                                        val targetCenter =
                                                            targetItemInfo.offset + (targetItemInfo.size / 2f)
                                                        val shouldSwap =
                                                            if (dragAmount > 0) draggedCenter > targetCenter else draggedCenter < targetCenter

                                                        if (shouldSwap) {
                                                            trackViewModel.swapQueueItems(currentIdx, targetIdx)
                                                            draggedIndex = targetIdx
                                                            val offsetDiff =
                                                                targetItemInfo.offset - draggedItemInfo.offset
                                                            draggedOffset -= offsetDiff
                                                        }
                                                    }

                                                    val viewportStart =
                                                        queueListState.layoutInfo.viewportStartOffset.toFloat()
                                                    val viewportEnd =
                                                        queueListState.layoutInfo.viewportEndOffset.toFloat()
                                                    val draggedTop = draggedItemInfo.offset + draggedOffset
                                                    val draggedBottom = draggedTop + draggedItemInfo.size

                                                    val distTop = draggedTop - viewportStart
                                                    val distBot = viewportEnd - draggedBottom

                                                    if (distTop < edgeDistance) {
                                                        val intensity =
                                                            ((edgeDistance - distTop) / edgeDistance).coerceIn(0f, 1f)
                                                        autoScrollDelta = -maxAutoScrollPx * intensity
                                                    } else if (distBot < edgeDistance) {
                                                        val intensity =
                                                            ((edgeDistance - distBot) / edgeDistance).coerceIn(0f, 1f)
                                                        autoScrollDelta = maxAutoScrollPx * intensity
                                                    } else {
                                                        autoScrollDelta = 0f
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                        )
                    }
                }
            }
        }
    }
}

data class LyricWord(val text: String, val startTimeMs: Long, val endTimeMs: Long?)

data class SyncedLyricLine(
    val startTimeMs: Long,
    val endTimeMs: Long?,
    val words: List<LyricWord>,
    val text: String
)

fun parseLrc(lrcContent: String): List<SyncedLyricLine> {
    val lines = lrcContent.lines()
    val parsedLines = mutableListOf<SyncedLyricLine>()
    val lineRegex = Regex("""\[(\d{2,}):(\d{2})\.(\d{2,3})\](.*)""")
    val wordRegex = Regex("""<(\d{2,}):(\d{2})\.(\d{2,3})>([^<]*)""")

    for (line in lines) {
        val lineMatch = lineRegex.matchEntire(line.trim())
        if (lineMatch != null) {
            val (minStr, secStr, msStr, rest) = lineMatch.destructured
            val min = minStr.toLong()
            val sec = secStr.toLong()
            val ms = if (msStr.length == 2) msStr.toLong() * 10 else msStr.toLong()
            val lineStartTimeMs = min * 60000 + sec * 1000 + ms

            val words = mutableListOf<LyricWord>()
            val wordMatches = wordRegex.findAll(rest).toList()

            if (wordMatches.isNotEmpty()) {
                for (i in wordMatches.indices) {
                    val wMatch = wordMatches[i]
                    val wMin = wMatch.groupValues[1].toLong()
                    val wSec = wMatch.groupValues[2].toLong()
                    val wMsStr = wMatch.groupValues[3]
                    val wMs = if (wMsStr.length == 2) wMsStr.toLong() * 10 else wMsStr.toLong()
                    val wTimeMs = wMin * 60000 + wSec * 1000 + wMs
                    val wText = wMatch.groupValues[4]

                    val endTimeMs = if (i + 1 < wordMatches.size) {
                        val nextWMatch = wordMatches[i + 1]
                        val nwMin = nextWMatch.groupValues[1].toLong()
                        val nwSec = nextWMatch.groupValues[2].toLong()
                        val nwMsStr = nextWMatch.groupValues[3]
                        val nwMs = if (nwMsStr.length == 2) nwMsStr.toLong() * 10 else nwMsStr.toLong()
                        nwMin * 60000 + nwSec * 1000 + nwMs
                    } else {
                        null
                    }
                    words.add(LyricWord(wText, wTimeMs, endTimeMs))
                }
                val plainText = rest.replace(Regex("<[^>]*>"), "").trim()
                parsedLines.add(SyncedLyricLine(lineStartTimeMs, null, words, plainText))
            } else {
                parsedLines.add(SyncedLyricLine(lineStartTimeMs, null, emptyList(), rest.trim()))
            }
        }
    }

    for (i in 0 until parsedLines.size - 1) {
        val currentLine = parsedLines[i]
        val nextLine = parsedLines[i + 1]
        parsedLines[i] = currentLine.copy(endTimeMs = nextLine.startTimeMs)
        if (currentLine.words.isNotEmpty() && currentLine.words.last().endTimeMs == null) {
            val updatedWords = currentLine.words.toMutableList()
            updatedWords[updatedWords.lastIndex] = updatedWords.last().copy(endTimeMs = nextLine.startTimeMs)
            parsedLines[i] = parsedLines[i].copy(words = updatedWords)
        }
    }

    return parsedLines
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SyncedLyricLineView(
    line: SyncedLyricLine,
    isCurrentLine: Boolean,
    positionMs: Long,
    onClick: () -> Unit,
    textScale: Float = 1.0f,
) {
    val activeColor = Color.White
    val inactiveColor = Color.White.copy(alpha = 0.38f)
    val safeScale = textScale.coerceIn(0.75f, 1.50f)

    if (line.words.isNotEmpty()) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onClick() }
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            line.words.forEach { word ->
                val progress = if (positionMs >= word.startTimeMs) {
                    if (word.endTimeMs != null && word.endTimeMs > word.startTimeMs) {
                        if (positionMs >= word.endTimeMs) 1f
                        else ((positionMs - word.startTimeMs).toFloat() / (word.endTimeMs - word.startTimeMs).toFloat()).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                } else {
                    0f
                }

                val targetColor = if (isCurrentLine) activeColor else inactiveColor
                val baseColor = inactiveColor
                val brush = if (progress <= 0f) {
                    SolidColor(baseColor)
                } else if (progress >= 1f) {
                    SolidColor(targetColor)
                } else {
                    Brush.linearGradient(
                        0f to targetColor,
                        progress to targetColor,
                        progress to baseColor,
                        1f to baseColor
                    )
                }

                val fontSize = ((if (isCurrentLine) 24f else 18f) * safeScale).sp
                val fontWeight = if (isCurrentLine) FontWeight.ExtraBold else FontWeight.SemiBold

                Text(
                    text = word.text,
                    style = TextStyle(
                        brush = brush,
                        fontSize = fontSize,
                        fontWeight = fontWeight
                    ),
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
        }
    } else {
        Text(
            text = line.text,
            color = if (isCurrentLine) activeColor else inactiveColor,
            fontSize = ((if (isCurrentLine) 24f else 18f) * safeScale).sp,
            fontWeight = if (isCurrentLine) FontWeight.ExtraBold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onClick() }
                .padding(vertical = 12.dp, horizontal = 8.dp)
        )
    }
}

@Composable
fun LyricsView(lyricsListState: LazyListState, trackViewModel: TrackViewModel, currentTrack: Track?) {
    val positionMs by trackViewModel.playbackPositionMs.collectAsStateWithLifecycle(initialValue = 0L)
    val lyricsState by trackViewModel.activeLyricsState.collectAsStateWithLifecycle()
    val geetSettings = com.example.data.settings.LocalGeetSettings.current
    val lyricsAlignPref = geetSettings.lyricsAlignment
    val textScale = geetSettings.lyricsTextScale.coerceIn(0.75f, 1.50f)
    val adjustedPositionMs = (positionMs + geetSettings.lyricsOffsetMs).coerceAtLeast(0L)
    val columnAlign = when (lyricsAlignPref) {
        com.example.data.settings.LyricsAlignment.START -> Alignment.Start
        com.example.data.settings.LyricsAlignment.CENTER -> Alignment.CenterHorizontally
        com.example.data.settings.LyricsAlignment.END -> Alignment.End
    }
    val textAlign = when (lyricsAlignPref) {
        com.example.data.settings.LyricsAlignment.START -> TextAlign.Start
        com.example.data.settings.LyricsAlignment.CENTER -> TextAlign.Center
        com.example.data.settings.LyricsAlignment.END -> TextAlign.End
    }
    val loaded = lyricsState as? LyricsUiState.Loaded
    val rawLyrics = loaded?.rawText ?: currentTrack?.lyrics
    val sourceCredit = loaded?.sourceLabel?.takeIf { it.isNotBlank() && it != "Embedded" }

    if (rawLyrics.isNullOrBlank()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (lyricsState is LyricsUiState.Loading) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = Color.White.copy(alpha = 0.85f),
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(28.dp),
                )
            } else {
                Text(
                    text = "No lyrics available for this track",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    } else {
        val parsedLrc = remember(rawLyrics) { parseLrc(rawLyrics) }
        if (parsedLrc.isNotEmpty()) {
            var followCurrentLyric by remember { mutableStateOf(true) }

            val currentLineIndex = remember(parsedLrc, adjustedPositionMs) {
                val index = parsedLrc.indexOfLast { it.startTimeMs <= adjustedPositionMs }
                if (index != -1) index else 0
            }

            LaunchedEffect(lyricsListState.isScrollInProgress) {
                if (lyricsListState.isScrollInProgress) {
                    followCurrentLyric = false
                }
            }

            LaunchedEffect(currentLineIndex, followCurrentLyric) {
                if (followCurrentLyric && parsedLrc.isNotEmpty()) {
                    val index = currentLineIndex.coerceIn(0, parsedLrc.size - 1)
                    val viewportHeight =
                        lyricsListState.layoutInfo.viewportEndOffset - lyricsListState.layoutInfo.viewportStartOffset
                    if (viewportHeight > 0) {
                        lyricsListState.animateScrollToItem(index, scrollOffset = -viewportHeight / 2)
                    } else {
                        lyricsListState.animateScrollToItem(maxOf(0, index - 2))
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = lyricsListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.00f to Color.Transparent,
                                    0.14f to Color.Black,
                                    0.82f to Color.Black,
                                    1.00f to Color.Transparent,
                                ),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                            )
                        },
                    contentPadding = PaddingValues(start = 20.dp, top = 56.dp, end = 20.dp, bottom = 148.dp),
                    horizontalAlignment = columnAlign
                ) {
                    itemsIndexed(parsedLrc, key = { index, _ -> "lyric_$index" }) { index, line ->
                        val isCurrent = index == currentLineIndex
                        SyncedLyricLineView(
                            line = line,
                            isCurrentLine = isCurrent,
                            positionMs = adjustedPositionMs,
                            textScale = textScale,
                            onClick = {
                                followCurrentLyric = true
                                val dur = (currentTrack?.durationMs ?: 1L).coerceAtLeast(1L)
                                val targetP = (line.startTimeMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                                trackViewModel.updateProgress(targetP)
                            }
                        )
                    }
                    if (sourceCredit != null) {
                        item(key = "lyrics_source_credit") {
                            Text(
                                text = "Lyrics via $sourceCredit",
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 12.sp,
                                textAlign = textAlign,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 18.dp),
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !followCurrentLyric,
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut() + slideOutVertically { it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                ) {
                    ExtendedFloatingActionButton(
                        onClick = { followCurrentLyric = true },
                        containerColor = Color(0xFF1C1C1E).copy(alpha = 0.90f),
                        contentColor = Color.White,
                        icon = { Icon(Icons.Default.MyLocation, "Jump to current lyric") },
                        text = { Text("Sync Lyrics", fontWeight = FontWeight.SemiBold) }
                    )
                }
            }
        } else {
            // Clean plain-text scrollable lyrics fallback for non-timestamped embedded or online lyrics
            val plainLines = remember(rawLyrics) {
                rawLyrics.lines().filter { it.isNotBlank() }
            }
            LazyColumn(
                state = lyricsListState,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                0.14f to Color.Black,
                                0.82f to Color.Black,
                                1.00f to Color.Transparent,
                            ),
                            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                        )
                    },
                contentPadding = PaddingValues(start = 24.dp, top = 56.dp, end = 24.dp, bottom = 96.dp),
                horizontalAlignment = columnAlign
            ) {
                itemsIndexed(plainLines, key = { index, _ -> "plain_lyric_$index" }) { _, line ->
                    Text(
                        text = line.trim(),
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = (19f * textScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = textAlign,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                }
                if (sourceCredit != null) {
                    item(key = "plain_lyrics_source_credit") {
                        Text(
                            text = "Lyrics via $sourceCredit",
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 12.sp,
                            textAlign = textAlign,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp),
                        )
                    }
                }
            }
        }
    }
}
