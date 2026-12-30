package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Airplay
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Track
import com.example.data.settings.LocalGeetSettings
import com.example.ui.AddToPlaylistDialog
import com.example.ui.RepeatMode
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.components.PearBlurredImage
import com.example.ui.components.formatPearMs
import com.example.ui.glass.glassSource
import com.example.ui.glass.rememberGlassBackdrop
import com.example.ui.theme.MaterialTokens
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

private enum class MaterialPlayerPanel { Artwork, Lyrics, Queue }

/**
 * Full-screen Material 3 Expressive Now Playing screen modeled on Mornye's
 * `material_player_layout.dart`, `material_player_backdrop.dart`, and
 * `expressive_playback_transport.dart`.
 *
 * Wired 100% to Geet's real [TrackViewModel], [PlayerSheetState], karaoke lyrics syncing,
 * draggable queue reordering, Sleep Timer / EQ / Speed context menus, audio output switcher,
 * and system volume control.
 */
@Composable
fun MaterialPlayerLayout(
    trackViewModel: TrackViewModel,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    morphProgress: Float = 1f,
    sheetState: PlayerSheetState? = null,
    onDismissed: () -> Unit = onCollapse,
    onGoToAlbum: ((String) -> Unit)? = null,
    onGoToArtist: ((String) -> Unit)? = null,
) {
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val track = currentTrack ?: return
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle(initialValue = false)
    val positionMs by trackViewModel.playbackPositionMs.collectAsStateWithLifecycle(initialValue = 0L)
    val queue by trackViewModel.queue.collectAsStateWithLifecycle(initialValue = emptyList())
    val shuffle by trackViewModel.isShuffleEnabled.collectAsStateWithLifecycle(initialValue = false)
    val repeatMode by trackViewModel.repeatMode.collectAsStateWithLifecycle(initialValue = RepeatMode.OFF)
    val crossfade by trackViewModel.useCrossfade.collectAsStateWithLifecycle(initialValue = false)

    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val geetSettings = LocalGeetSettings.current
    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var panel by rememberSaveable { mutableStateOf(MaterialPlayerPanel.Artwork) }
    var lyricsFull by rememberSaveable { mutableStateOf(false) }
    var removeCandidate by remember { mutableStateOf<Track?>(null) }

    val menuController = rememberPlayerMenuController()
    val playerBackdrop = rememberGlassBackdrop()

    val addToPlaylistTrack by trackViewModel.showAddToPlaylistTrack.collectAsStateWithLifecycle(initialValue = null)
    addToPlaylistTrack?.let { target ->
        AddToPlaylistDialog(
            track = target,
            trackViewModel = trackViewModel,
            onDismissRequest = { trackViewModel.triggerAddToPlaylist(null) },
        )
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var volume by remember {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) / maxVol.toFloat())
    }
    DisposableEffect(context, audioManager) {
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) / maxVol.toFloat()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        }
        onDispose { runCatching { context.contentResolver.unregisterContentObserver(observer) } }
    }

    val keepScreenOn = geetSettings.keepScreenOnPlayer
    val isSheetExpanded = sheetState?.isExpanded ?: true
    DisposableEffect(context, keepScreenOn, isSheetExpanded) {
        val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>()
            .firstOrNull()
        if (keepScreenOn && isSheetExpanded) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (keepScreenOn && isSheetExpanded) {
                activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    val standaloneOffsetY = remember { Animatable(0f) }
    val dismissPx = with(LocalDensity.current) { 150.dp.toPx() }
    val backdropAlpha = PlayerMorphMath.fullBackdropAlpha(morphProgress)
    val chromeAlpha = PlayerMorphMath.fullChromeAlpha(morphProgress)

    BackHandler {
        when {
            menuController.isActive -> menuController.dismissMenu()
            panel != MaterialPlayerPanel.Artwork -> panel = MaterialPlayerPanel.Artwork
            else -> onCollapse()
        }
    }

    val codecText = track.codec ?: track.mimeType?.substringAfter("audio/")?.uppercase()
    val qualityBadge = when {
        codecText?.contains("FLAC", ignoreCase = true) == true -> "FLAC"
        codecText?.contains("ALAC", ignoreCase = true) == true -> "ALAC"
        codecText?.contains("WAV", ignoreCase = true) == true -> "WAV"
        else -> null
    }
    val hasLyrics = !track.lyrics.isNullOrBlank()

    // Artwork morph mirroring Mornye's MaterialPlayerLayout: playing 1.0f / 20dp, paused 0.90f / 40dp
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.90f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.80f, stiffness = 240f),
        label = "matArtScale",
    )
    val artRadius by animateDpAsState(
        targetValue = if (isPlaying) MaterialTokens.radiusCard else 40.dp,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.80f, stiffness = 240f),
        label = "matArtRadius",
    )

    CompositionLocalProvider(LocalPearTint provides scheme.onSurface) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (sheetState == null) {
                        translationY = standaloneOffsetY.value
                        shape = RoundedCornerShape(if (standaloneOffsetY.value > 1f) MaterialTokens.radiusSheet else 0.dp)
                        clip = true
                    }
                }
                .background(scheme.surface.copy(alpha = backdropAlpha))
                .pointerInput(Unit) { detectTapGestures { } }
                .draggable(
                    orientation = Orientation.Vertical,
                    enabled = panel == MaterialPlayerPanel.Artwork && !menuController.isActive,
                    state = rememberDraggableState { delta ->
                        if (sheetState != null) {
                            if (delta > 0f || sheetState.progress < 1f) {
                                sheetState.onDragDelta(delta, totalTravelPx = 1500f)
                            }
                        } else {
                            scope.launch {
                                standaloneOffsetY.snapTo((standaloneOffsetY.value + delta).coerceAtLeast(0f))
                            }
                        }
                    },
                    onDragStopped = { velocity ->
                        if (sheetState != null) {
                            sheetState.onDragEnd(
                                velocityY = velocity,
                                startedExpanded = true,
                                onSettledExpanded = {},
                                onSettledCollapsed = onDismissed,
                            )
                        } else {
                            if (standaloneOffsetY.value > dismissPx || velocity > 1800f) onCollapse()
                            else scope.launch { standaloneOffsetY.animateTo(0f, spring(dampingRatio = 0.85f)) }
                        }
                    },
                ),
        ) {
            Box(Modifier.fillMaxSize().glassSource(playerBackdrop, scheme.surface)) {
                // 1. Soft tinted blurred artwork backdrop blending cleanly into colorScheme.surface
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = backdropAlpha }) {
                    if (track.coverUrl.isNotBlank()) {
                        PearBlurredImage(
                            coverData = track.coverUrl,
                            blurWidth = 56,
                            blurRadius = 10,
                            saturation = 1.2f,
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                alpha = if (isDark) 0.42f else 0.28f
                                scaleX = 1.25f
                                scaleY = 1.25f
                            },
                        )
                    }
                    // Surface wash keeps text crisp and status bar legible in both light & dark themes
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to scheme.surface.copy(alpha = if (isDark) 0.52f else 0.62f),
                                    0.45f to scheme.surface.copy(alpha = if (isDark) 0.42f else 0.54f),
                                    0.78f to scheme.surface.copy(alpha = if (isDark) 0.88f else 0.90f),
                                    1f to scheme.surface,
                                ),
                            ),
                    )
                }

                // 2. Main Material 3 Expressive player content
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp)
                        .graphicsLayer { alpha = chromeAlpha },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Top header bar: collapse chevron, centered context, overflow menu
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalIconButton(
                            onClick = onCollapse,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHigh.copy(alpha = 0.72f),
                                contentColor = scheme.onSurface,
                            ),
                            modifier = Modifier.size(MaterialTokens.minTouchTarget),
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Collapse player")
                        }

                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = when (panel) {
                                    MaterialPlayerPanel.Artwork -> "NOW PLAYING"
                                    MaterialPlayerPanel.Lyrics -> "LYRICS"
                                    MaterialPlayerPanel.Queue -> "UP NEXT"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                ),
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                            if (qualityBadge != null) {
                                Text(
                                    text = "LOSSLESS · $qualityBadge",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }

                        if (panel == MaterialPlayerPanel.Lyrics && hasLyrics) {
                            FilledTonalIconButton(
                                onClick = { lyricsFull = !lyricsFull },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = scheme.surfaceContainerHigh.copy(alpha = 0.72f),
                                    contentColor = scheme.onSurface,
                                ),
                                modifier = Modifier.size(MaterialTokens.minTouchTarget),
                            ) {
                                Icon(
                                    if (lyricsFull) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                    contentDescription = if (lyricsFull) "Exit full screen" else "Full screen lyrics",
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(MaterialTokens.minTouchTarget)
                                    .clip(CircleShape)
                                    .background(scheme.surfaceContainerHigh.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                PearPlayerMoreMenuButton(
                                    track = track,
                                    trackViewModel = trackViewModel,
                                    menuController = menuController,
                                    onRequestRemove = { removeCandidate = track },
                                    onGoToAlbum = onGoToAlbum?.let { cb -> { a -> onCollapse(); cb(a) } },
                                    onGoToArtist = onGoToArtist?.let { cb -> { a -> onCollapse(); cb(a) } },
                                )
                            }
                        }
                    }

                    // Body switcher: Artwork / Synced Lyrics / Queue
                    AnimatedContent(
                        targetState = panel,
                        transitionSpec = { Motion.materialPanelTransform(reduceMotion, animSpeed) },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        label = "materialPlayerPanel",
                    ) { active ->
                        when (active) {
                            MaterialPlayerPanel.Artwork -> Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .fillMaxWidth()
                                        .widthIn(max = 360.dp)
                                        .aspectRatio(1f)
                                        .padding(vertical = 8.dp)
                                        .graphicsLayer {
                                            scaleX = artScale
                                            scaleY = artScale
                                        }
                                        .shadow(
                                            elevation = if (isPlaying) 20.dp else 10.dp,
                                            shape = RoundedCornerShape(artRadius),
                                            ambientColor = Color.Black.copy(alpha = 0.25f),
                                            spotColor = Color.Black.copy(alpha = 0.35f),
                                        )
                                        .clip(RoundedCornerShape(artRadius))
                                        .background(scheme.surfaceContainerHigh),
                                ) {
                                    TrackCover(
                                        coverUrl = track.coverUrl,
                                        contentDescription = "${track.title} album art",
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }

                                Spacer(Modifier.height(18.dp))

                                // Title + Artist + Favorite
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                            modifier = Modifier.basicMarquee(),
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = track.artist.ifBlank { "Local Audio" },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    FilledTonalIconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            trackViewModel.toggleFavorite(track)
                                        },
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = if (track.isFavorite) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                            contentColor = if (track.isFavorite) scheme.primary else scheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier.size(MaterialTokens.minTouchTarget),
                                    ) {
                                        Icon(
                                            imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = if (track.isFavorite) "Remove from favorites" else "Favorite",
                                        )
                                    }
                                }
                            }

                            MaterialPlayerPanel.Lyrics -> Column(Modifier.fillMaxSize()) {
                                MaterialCompactTrackBanner(
                                    track = track,
                                    onFavorite = { trackViewModel.toggleFavorite(track) },
                                )
                                PearLyricsPanel(
                                    rawLyrics = track.lyrics,
                                    positionMs = positionMs,
                                    isPlaying = isPlaying,
                                    trackTitle = track.title,
                                    trackArtist = track.artist,
                                    onSeek = { trackViewModel.seekToMs(it) },
                                )
                            }

                            MaterialPlayerPanel.Queue -> Column(Modifier.fillMaxSize()) {
                                MaterialCompactTrackBanner(
                                    track = track,
                                    onFavorite = { trackViewModel.toggleFavorite(track) },
                                )
                                PearQueuePanel(
                                    queue = queue,
                                    currentTrack = track,
                                    shuffle = shuffle,
                                    repeatMode = repeatMode,
                                    crossfade = crossfade,
                                    accent = scheme.primary,
                                    trackViewModel = trackViewModel,
                                )
                            }
                        }
                    }

                    // Seek scrubber, Expressive transport row, and volume bar
                    AnimatedVisibility(
                        visible = !(panel == MaterialPlayerPanel.Lyrics && lyricsFull),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(Modifier.height(10.dp))
                            MaterialProgressScrubber(
                                positionMs = positionMs,
                                durationMs = track.durationMs,
                                onSeek = { trackViewModel.seekToMs(it) },
                            )
                            Spacer(Modifier.height(12.dp))
                            ExpressivePlaybackTransportRow(
                                isPlaying = isPlaying,
                                shuffleEnabled = shuffle,
                                repeatMode = repeatMode,
                                onShuffle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    trackViewModel.toggleShuffle()
                                },
                                onPrevious = {
                                    runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
                                    trackViewModel.playPrevious()
                                },
                                onPlayPause = {
                                    runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
                                    trackViewModel.togglePlayPause()
                                },
                                onNext = {
                                    runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
                                    trackViewModel.playNext()
                                },
                                onRepeat = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    trackViewModel.cycleRepeatMode()
                                },
                            )
                            if (!geetSettings.hidePlayerVolumeBar) {
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.VolumeDown,
                                        contentDescription = "Lower volume",
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Slider(
                                        value = volume,
                                        onValueChange = { v ->
                                            volume = v
                                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (v * maxVol).roundToInt(), 0)
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = scheme.primary,
                                            activeTrackColor = scheme.primary,
                                            inactiveTrackColor = scheme.secondaryContainer,
                                        ),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Higher volume",
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Bottom Material 3 tonal action bar: Lyrics | Output | Queue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MaterialFooterToggleButton(
                            icon = Icons.Rounded.FormatQuote,
                            label = "Lyrics",
                            active = panel == MaterialPlayerPanel.Lyrics,
                            dimmed = !hasLyrics,
                            testTag = "player_lyrics_button",
                        ) {
                            panel = if (panel == MaterialPlayerPanel.Lyrics) MaterialPlayerPanel.Artwork else MaterialPlayerPanel.Lyrics
                        }
                        MaterialFooterToggleButton(
                            icon = Icons.Rounded.Airplay,
                            label = "Output",
                            active = false,
                        ) {
                            openSystemOutputSwitcher(context)
                        }
                        MaterialFooterToggleButton(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            label = "Queue",
                            active = panel == MaterialPlayerPanel.Queue,
                            testTag = "player_queue_button",
                        ) {
                            panel = if (panel == MaterialPlayerPanel.Queue) MaterialPlayerPanel.Artwork else MaterialPlayerPanel.Queue
                        }
                    }
                }
            }

            PlayerContextMenuLayer(
                controller = menuController,
                backdrop = playerBackdrop,
                fallbackArtworkUrl = track.coverUrl,
                dark = isDark,
                modifier = Modifier.zIndex(10f),
            )
        }
    }

    removeCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { removeCandidate = null },
            shape = RoundedCornerShape(MaterialTokens.radiusSheet),
            containerColor = scheme.surfaceContainerHigh,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RemoveCircleOutline,
                    contentDescription = null,
                    tint = scheme.error,
                )
            },
            title = { Text("Remove Download?") },
            text = {
                Text("Remove \"${target.title}\" from your Geet library? The original file on your device will not be deleted.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        trackViewModel.deleteTrack(target)
                        removeCandidate = null
                    },
                ) {
                    Text("Remove", color = scheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { removeCandidate = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun MaterialCompactTrackBanner(
    track: Track,
    onFavorite: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackCover(
            coverUrl = track.coverUrl,
            contentDescription = null,
            modifier = Modifier
                .size(MaterialTokens.coverCompact)
                .clip(RoundedCornerShape(MaterialTokens.radiusThumb)),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist.ifBlank { "Local Audio" },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onFavorite) {
            Icon(
                imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (track.isFavorite) "Remove from favorites" else "Favorite",
                tint = if (track.isFavorite) scheme.primary else scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MaterialProgressScrubber(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val safeDuration = durationMs.coerceAtLeast(1L)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val shownFraction = if (dragging) dragFraction else (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val shownMs = (shownFraction * safeDuration).toLong()

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = shownFraction,
            onValueChange = {
                dragging = true
                dragFraction = it
            },
            onValueChangeFinished = {
                dragging = false
                onSeek((dragFraction * safeDuration).toLong())
            },
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.primary,
                inactiveTrackColor = scheme.secondaryContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatPearMs(shownMs),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurfaceVariant,
            )
            Text(
                text = formatPearMs(durationMs),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Material 3 Expressive transport row matching Mornye's `ExpressivePlaybackTransport`:
 * - Resting widths `[68, 104, 68]` at `72.dp` height, adapting cleanly to narrow phones.
 * - Play/Pause center pill morphs from round (`CircleShape`, paused) to rounded square (`22.dp`, playing).
 * - Press-widening squish widens the held button while neighbors shrink by the exact delta.
 */
@Composable
fun ExpressivePlaybackTransportRow(
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    onShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onRepeat: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val gap = 8.dp
    val sideActionSize = 48.dp
    val height = 72.dp
    val resting = listOf(68.dp, 104.dp, 68.dp)
    val squishRatio = 0.14f

    val prevInt = remember { mutableIntStateOf(0) }
    val prevSource = remember { MutableInteractionSource() }
    val playSource = remember { MutableInteractionSource() }
    val nextSource = remember { MutableInteractionSource() }
    val prevPressed by prevSource.collectIsPressedAsState()
    val playPressed by playSource.collectIsPressedAsState()
    val nextPressed by nextSource.collectIsPressedAsState()
    val pressedSlot = when {
        prevPressed -> 0
        playPressed -> 1
        nextPressed -> 2
        else -> -1
    }
    if (prevInt.intValue != pressedSlot) prevInt.intValue = pressedSlot

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        FilledTonalIconButton(
            onClick = onShuffle,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (shuffleEnabled) scheme.primaryContainer else Color.Transparent,
                contentColor = if (shuffleEnabled) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            ),
            modifier = Modifier.size(sideActionSize),
        ) {
            Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle")
        }

        BoxWithConstraints(
            modifier = Modifier.weight(1f).height(height),
            contentAlignment = Alignment.Center,
        ) {
            val avail = (maxWidth - gap * 2).coerceAtLeast(156.dp)
            val baseSum = resting[0] + resting[1] + resting[2]
            val baseWidths = if (avail < baseSum) {
                val side = max(48f, (resting[0].value * avail.value / baseSum.value)).dp
                listOf(side, max(48f, avail.value - side.value * 2f).dp, side)
            } else {
                resting
            }

            val targets = if (pressedSlot in 0..2 && !reduceMotion) {
                val gain = baseWidths[pressedSlot] * squishRatio
                val neighborCount = if (pressedSlot == 1) 2 else 1
                List(3) { i ->
                    when {
                        i == pressedSlot -> baseWidths[i] + gain
                        i == pressedSlot - 1 || i == pressedSlot + 1 -> (baseWidths[i] - gain / neighborCount).coerceAtLeast(42.dp)
                        else -> baseWidths[i]
                    }
                }
            } else {
                baseWidths
            }

            val w0 by animateDpAsState(targets[0], if (reduceMotion) snap() else spring(0.75f, 520f), label = "tpW0")
            val w1 by animateDpAsState(targets[1], if (reduceMotion) snap() else spring(0.75f, 520f), label = "tpW1")
            val w2 by animateDpAsState(targets[2], if (reduceMotion) snap() else spring(0.75f, 520f), label = "tpW2")
            val playRadius by animateDpAsState(
                targetValue = if (isPlaying) 22.dp else 36.dp,
                animationSpec = if (reduceMotion) snap() else spring(0.72f, 380f),
                label = "tpPlayRad",
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onPrevious,
                    interactionSource = prevSource,
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                    modifier = Modifier.width(w0).height(height),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(32.dp))
                    }
                }

                Surface(
                    onClick = onPlayPause,
                    interactionSource = playSource,
                    shape = RoundedCornerShape(playRadius),
                    color = scheme.primary,
                    contentColor = scheme.onPrimary,
                    modifier = Modifier
                        .width(w1)
                        .height(height)
                        .testTag("player_play_pause_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = {
                                if (reduceMotion) fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                                else fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                            },
                            label = "tpPlayIcon",
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                }

                Surface(
                    onClick = onNext,
                    interactionSource = nextSource,
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                    modifier = Modifier.width(w2).height(height),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(32.dp))
                    }
                }
            }
        }

        FilledTonalIconButton(
            onClick = onRepeat,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (repeatMode != RepeatMode.OFF) scheme.primaryContainer else Color.Transparent,
                contentColor = if (repeatMode != RepeatMode.OFF) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            ),
            modifier = Modifier.size(sideActionSize),
        ) {
            Icon(
                imageVector = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = "Repeat mode",
            )
        }
    }
}

@Composable
private fun MaterialFooterToggleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    dimmed: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (active) scheme.secondaryContainer else Color.Transparent,
        animationSpec = tween(180),
        label = "matFootBg",
    )
    val fg by animateColorAsState(
        targetValue = when {
            active -> scheme.onSecondaryContainer
            dimmed -> scheme.onSurfaceVariant.copy(alpha = 0.45f)
            else -> scheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "matFootFg",
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        modifier = Modifier
            .height(MaterialTokens.minTouchTarget)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .semantics { contentDescription = label },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
            )
        }
    }
}
