package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.drawable.BitmapDrawable
import android.media.AudioManager
import android.media.MediaRouter2
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Airplay
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.palette.graphics.Palette
import coil.Coil
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.Track
import com.example.data.settings.LocalGeetSettings
import com.example.data.settings.LyricsAlignment
import android.widget.Toast
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.example.ui.PEAR_EQ_PRESETS
import com.example.ui.glass.glassSource
import com.example.ui.glass.rememberGlassBackdrop
import com.example.ui.AddToPlaylistDialog
import com.example.ui.LyricsUiState
import com.example.ui.RepeatMode
import com.example.ui.SyncedLyricLine
import com.example.ui.TrackViewModel
import com.example.ui.components.PearArtwork
import com.example.ui.components.PearBlurredImage
import com.example.ui.components.bounceClick
import com.example.ui.components.formatPearMs
import com.example.ui.glass.glassChip
import com.example.ui.parseLrc
import com.example.ui.theme.AppTheme
import com.example.ui.theme.InterDisplay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val PearCoverAspect = 0.76f
private val PearQueueRowHeight = 62.dp

internal val LocalPearTint = compositionLocalOf { Color.White }
private val PearDim: Color
    @Composable get() = LocalPearTint.current.copy(alpha = 0.62f)

private enum class PearPanelMode { Artwork, Lyrics, Queue }

@Immutable
private data class PearArtworkPalette(
    val top: Color,
    val bottom: Color,
    val tint: Color = Color.White,
)

private val DefaultPearPalette = PearArtworkPalette(
    top = Color(0xFF3A3A3C),
    bottom = Color(0xFF111113),
    tint = Color.White,
)

/**
 * Exact Pear Music NowPlayingScreen UI, karaoke lyrics syncing, and QueuePanel,
 * wired 100% to Geet's real [TrackViewModel] and [PlayerSheetState].
 * When [com.example.ui.theme.isMaterialAppearance] is true, delegates to
 * [MaterialPlayerLayout] for Mornye's Material 3 Expressive player.
 */
@Composable
fun PlayerV2(
    trackViewModel: TrackViewModel,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    morphProgress: Float = 1f,
    sheetState: PlayerSheetState? = null,
    onDismissed: () -> Unit = onCollapse,
    onGoToAlbum: ((String) -> Unit)? = null,
    onGoToArtist: ((String) -> Unit)? = null,
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        MaterialPlayerLayout(
            trackViewModel = trackViewModel,
            onCollapse = onCollapse,
            modifier = modifier,
            morphProgress = morphProgress,
            sheetState = sheetState,
            onDismissed = onDismissed,
            onGoToAlbum = onGoToAlbum,
            onGoToArtist = onGoToArtist,
        )
        return
    }
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val track = currentTrack ?: return
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle(initialValue = false)
    val queue by trackViewModel.queue.collectAsStateWithLifecycle(initialValue = emptyList())
    val shuffle by trackViewModel.isShuffleEnabled.collectAsStateWithLifecycle(initialValue = false)
    val repeatMode by trackViewModel.repeatMode.collectAsStateWithLifecycle(initialValue = RepeatMode.OFF)
    val crossfade by trackViewModel.useCrossfade.collectAsStateWithLifecycle(initialValue = false)
    val v2LyricsState by trackViewModel.activeLyricsState.collectAsStateWithLifecycle()

    var mode by rememberSaveable { mutableStateOf(PearPanelMode.Artwork) }
    var lyricsFull by rememberSaveable { mutableStateOf(false) }
    var removeCandidate by remember { mutableStateOf<Track?>(null) }

    val menuController = rememberPlayerMenuController()
    val playerBackdrop = rememberGlassBackdrop()
    val layoutRegistry = LocalPlayerLayoutRegistry.current
    DisposableEffect(layoutRegistry) {
        onDispose { layoutRegistry?.clearFullBounds() }
    }

    val addToPlaylistTrack by trackViewModel.showAddToPlaylistTrack.collectAsStateWithLifecycle(initialValue = null)
    addToPlaylistTrack?.let { target ->
        AddToPlaylistDialog(
            track = target,
            trackViewModel = trackViewModel,
            onDismissRequest = { trackViewModel.triggerAddToPlaylist(null) },
        )
    }

    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val palette = rememberPearArtworkPalette(track.coverUrl)
    val screenTravelPx = remember(context) {
        context.resources.displayMetrics.heightPixels.toFloat().coerceAtLeast(600f)
    }

    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var volume by remember {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat())
    }
    DisposableEffect(context, audioManager) {
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                volume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        }
        onDispose { runCatching { context.contentResolver.unregisterContentObserver(observer) } }
    }

    val keepScreenOn = LocalGeetSettings.current.keepScreenOnPlayer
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
            mode != PearPanelMode.Artwork -> mode = PearPanelMode.Artwork
            else -> onCollapse()
        }
    }

    val codecText = track.codec ?: track.mimeType?.substringAfter("audio/")?.uppercase(java.util.Locale.ROOT)
    val qualityBadge = when {
        codecText?.contains("FLAC", ignoreCase = true) == true -> "LOSSLESS · FLAC"
        codecText?.contains("ALAC", ignoreCase = true) == true -> "LOSSLESS · ALAC"
        codecText?.contains("WAV", ignoreCase = true) == true -> "LOSSLESS · WAV"
        else -> null
    }

    val v2Loaded = v2LyricsState as? LyricsUiState.Loaded
    val hasLyrics = !track.lyrics.isNullOrBlank() || !(v2Loaded?.rawText.isNullOrBlank())
    val toggleFavorite = {
        runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
        trackViewModel.toggleFavorite(track)
    }

    CompositionLocalProvider(LocalPearTint provides palette.tint) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (sheetState == null) {
                        translationY = standaloneOffsetY.value
                        shape = RoundedCornerShape(if (standaloneOffsetY.value > 1f) 32.dp else 0.dp)
                        clip = true
                    }
                }
                .background(palette.bottom.copy(alpha = backdropAlpha))
                .pointerInput(Unit) { detectTapGestures { } }
                .draggable(
                    orientation = Orientation.Vertical,
                    enabled = mode == PearPanelMode.Artwork && !menuController.isActive,
                    state = rememberDraggableState { delta ->
                        if (sheetState != null) {
                            if (delta > 0f || sheetState.progress < 1f) {
                                sheetState.onDragDelta(delta, totalTravelPx = screenTravelPx)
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
            Box(Modifier.fillMaxSize().glassSource(playerBackdrop, palette.bottom)) {
                // 1. Exact Pear Music FullBleedArtwork (progressive blur + sharp cover dissolve + adaptive scrim)
                PearFullBleedArtwork(
                    coverUrl = track.coverUrl,
                    palette = palette,
                    sharp = mode == PearPanelMode.Artwork,
                    modifier = Modifier.graphicsLayer { alpha = backdropAlpha },
                )

                // 2. Main vertical chrome (identical spacing & hierarchy to Pear Music NowPlayingScreen)
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 30.dp)
                        .graphicsLayer { alpha = chromeAlpha },
                ) {
                    // Top grabber capsule
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 6.dp)
                            .size(width = 40.dp, height = 5.dp)
                            .clip(CircleShape)
                            .background(palette.tint.copy(alpha = 0.55f))
                            .testTag("player_collapse_button")
                            .clickable { onCollapse() },
                    )

                    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = { com.example.ui.utils.Motion.pearPanelTransform(reduceMotion) },
                        modifier = Modifier.weight(1f),
                        label = "pearPlayerPanel",
                    ) { panel ->
                        when (panel) {
                            PearPanelMode.Artwork -> Column(Modifier.fillMaxSize()) {
                                Spacer(Modifier.weight(1f))
                                PearTitleRow(
                                    track = track,
                                    trackViewModel = trackViewModel,
                                    menuController = menuController,
                                    onFavorite = toggleFavorite,
                                    onRequestRemove = { removeCandidate = track },
                                    onGoToAlbum = onGoToAlbum?.let { cb ->
                                        { album ->
                                            onCollapse()
                                            cb(album)
                                        }
                                    },
                                    onGoToArtist = onGoToArtist?.let { cb ->
                                        { artist ->
                                            onCollapse()
                                            cb(artist)
                                        }
                                    },
                                )
                            }
                            PearPanelMode.Lyrics -> Column(Modifier.fillMaxSize()) {
                                PearCompactHeader(track = track, onFavorite = toggleFavorite) {
                                    if (hasLyrics) {
                                        PearPlayerCircleButton(
                                            icon = if (lyricsFull) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                                            description = if (lyricsFull) "Exit full screen" else "Full screen",
                                            onClick = { lyricsFull = !lyricsFull },
                                        )
                                        Spacer(Modifier.width(10.dp))
                                    }
                                }
                                val posMs by trackViewModel.playbackPositionMs.collectAsStateWithLifecycle(initialValue = 0L)
                                PearLyricsPanel(
                                    rawLyrics = v2Loaded?.rawText ?: track.lyrics,
                                    sourceLabel = v2Loaded?.sourceLabel,
                                    isLoading = v2LyricsState is LyricsUiState.Loading,
                                    positionMs = posMs,
                                    isPlaying = isPlaying,
                                    trackTitle = track.title,
                                    trackArtist = track.artist,
                                    onSeek = { trackViewModel.seekToMs(it) },
                                )
                            }
                            PearPanelMode.Queue -> Column(Modifier.fillMaxSize()) {
                                PearCompactHeader(track = track, onFavorite = toggleFavorite)
                                PearQueuePanel(
                                    queue = queue,
                                    currentTrack = track,
                                    shuffle = shuffle,
                                    repeatMode = repeatMode,
                                    crossfade = crossfade,
                                    accent = palette.top,
                                    trackViewModel = trackViewModel,
                                )
                            }
                        }
                    }

                    // Controls collapse smoothly during full-screen lyrics
                    AnimatedVisibility(
                        visible = !(mode == PearPanelMode.Lyrics && lyricsFull),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column {
                            Spacer(Modifier.height(22.dp))
                            val posMs by trackViewModel.playbackPositionMs.collectAsStateWithLifecycle(initialValue = 0L)
                            PearScrubber(
                                positionMs = posMs,
                                durationMs = track.durationMs,
                                badge = qualityBadge,
                                onSeek = { trackViewModel.seekToMs(it) },
                            )
                            Spacer(Modifier.height(18.dp))
                            PearTransport(
                                isPlaying = isPlaying,
                                onPrevious = {
                                    runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
                                    trackViewModel.playPrevious()
                                },
                                onToggle = {
                                    runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
                                    trackViewModel.togglePlayPause()
                                },
                                onNext = {
                                    runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
                                    trackViewModel.playNext()
                                },
                            )
                            Spacer(Modifier.height(22.dp))
                            PearVolumeRow(
                                volume = volume,
                                onVolumeChange = { v ->
                                    volume = v
                                    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (v * max).roundToInt(), 0)
                                },
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Bottom 3-icon Pear Music mode bar: Lyrics, Output (AirPlay), Playing Next
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 30.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PearToggleIcon(
                            icon = Icons.Rounded.FormatQuote,
                            description = "Lyrics",
                            active = mode == PearPanelMode.Lyrics,
                            accent = palette.top,
                            dimmed = !hasLyrics,
                            testTag = "player_lyrics_button",
                        ) { mode = if (mode == PearPanelMode.Lyrics) PearPanelMode.Artwork else PearPanelMode.Lyrics }

                        PearToggleIcon(
                            icon = Icons.Rounded.Airplay,
                            description = "Output",
                            active = false,
                            accent = palette.top,
                        ) { openSystemOutputSwitcher(context) }

                        PearToggleIcon(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            description = "Playing Next",
                            active = mode == PearPanelMode.Queue,
                            accent = palette.top,
                            testTag = "player_queue_button",
                        ) { mode = if (mode == PearPanelMode.Queue) PearPanelMode.Artwork else PearPanelMode.Queue }
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }

            // 3. Exact Pear Music Liquid Glass three-dot context menu + Sleep Timer / EQ / Speed submenus
            PlayerContextMenuLayer(
                controller = menuController,
                backdrop = playerBackdrop,
                fallbackArtworkUrl = track.coverUrl,
                modifier = Modifier.zIndex(10f),
            )
        }
    }

    removeCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { removeCandidate = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RemoveCircleOutline,
                    contentDescription = null,
                    tint = Color(0xFFFF453A),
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
                    Text("Remove", color = Color(0xFFFF453A))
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

private fun canonicalArtworkModelAndKey(coverUrl: String?): Pair<Any, String>? {
    val raw = coverUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return when {
        raw.startsWith("file://") -> {
            val path = runCatching { android.net.Uri.parse(raw).path }.getOrNull() ?: raw.removePrefix("file://")
            val file = java.io.File(path)
            file to file.absolutePath
        }
        raw.startsWith("/") -> {
            val file = java.io.File(raw)
            file to file.absolutePath
        }
        else -> raw to raw
    }
}

@Composable
private fun PearFullBleedArtwork(
    coverUrl: String?,
    palette: PearArtworkPalette,
    sharp: Boolean,
    modifier: Modifier = Modifier,
) {
    val sharpAlpha by animateFloatAsState(if (sharp) 1f else 0f, tween(420), label = "pearSharp")
    val context = LocalContext.current
    val modelAndKey = remember(coverUrl) { canonicalArtworkModelAndKey(coverUrl) }
    val model = modelAndKey?.first
    val cacheKey = modelAndKey?.second
    val url = coverUrl?.takeIf { it.isNotBlank() }
    val backdrop = remember(model, cacheKey, context) {
        model?.let {
            ImageRequest.Builder(context)
                .data(it)
                .size(544)
                .memoryCacheKey("pear-prog-$cacheKey")
                .diskCacheKey("pear-prog-$cacheKey")
                .placeholderMemoryCacheKey(cacheKey)
                .crossfade(false)
                .allowHardware(false)
                .transformations(ProgressiveArtTransformation(PearCoverAspect))
                .build()
        }
    }
    val sharpRequest = remember(model, cacheKey, context) {
        model?.let {
            ImageRequest.Builder(context)
                .data(it)
                .memoryCacheKey(cacheKey)
                .diskCacheKey(cacheKey)
                .placeholderMemoryCacheKey(cacheKey)
                .crossfade(false)
                .build()
        }
    }

    Box(modifier.fillMaxSize().background(palette.bottom)) {
        if (backdrop != null) {
            // 1. Progressive-blur backdrop (cached single bitmap)
            AsyncImage(
                model = backdrop,
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                alignment = Alignment.TopCenter,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
            )

            // 2. Sharp cover melting into the backdrop via BlendMode.DstIn
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(PearCoverAspect)
                    .graphicsLayer {
                        alpha = sharpAlpha
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(
                                0.00f to Color.Black,
                                0.82f to Color.Black,
                                0.90f to Color.Black.copy(alpha = 0.65f),
                                0.96f to Color.Black.copy(alpha = 0.20f),
                                1.00f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                AsyncImage(
                    model = sharpRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // 3. Dedicated top status bar scrim so white clock/icons remain crisp over bright artwork
        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 0.72f),
                        0.45f to Color.Black.copy(alpha = 0.40f),
                        0.78f to Color.Black.copy(alpha = 0.14f),
                        1.00f to Color.Transparent,
                    )
                ),
        )

        // 4. Brightness-adaptive bottom shade for crisp white controls
        val bright = maxOf(palette.bottom.luminance(), palette.top.luminance()).coerceIn(0f, 1f)
        val dim = 0.18f + 0.50f * bright
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.42f to Color.Transparent,
                        0.56f to Color.Black.copy(alpha = dim * 0.7f),
                        1.00f to Color.Black.copy(alpha = dim),
                    )
                )
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.50f to Color.Transparent,
                        0.75f to palette.bottom.copy(alpha = 0.22f * (1f - bright)),
                        1.00f to palette.bottom.copy(alpha = 0.50f * (1f - bright)),
                    )
                ),
        )

        // 5. Lyrics / Queue heavily blurred & dimmed backing so poster text never competes with lyrics
        if (sharpAlpha < 1f && url != null) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - sharpAlpha }) {
                PearBlurredImage(
                    coverData = url,
                    modifier = Modifier.fillMaxSize(),
                    saturation = 1.15f,
                    blurWidth = 48,
                    blurRadius = 8,
                ) {
                    scaleX = 1.38f
                    scaleY = 1.38f
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.56f),
                                0.5f to Color.Black.copy(alpha = 0.62f),
                                1.0f to Color.Black.copy(alpha = 0.76f),
                            )
                        )
                        .background(
                            Brush.verticalGradient(
                                0.0f to palette.bottom.copy(alpha = 0.34f),
                                0.5f to palette.bottom.copy(alpha = 0.42f),
                                1.0f to palette.bottom.copy(alpha = 0.62f),
                            )
                        ),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PearTitleRow(
    track: Track,
    trackViewModel: TrackViewModel,
    menuController: PlayerMenuController,
    onFavorite: () -> Unit,
    onRequestRemove: () -> Unit,
    onGoToAlbum: ((String) -> Unit)? = null,
    onGoToArtist: ((String) -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = AppTheme.type.title3.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.basicMarquee(initialDelayMillis = 2500),
            )
            Text(
                track.artist,
                style = AppTheme.type.title3.copy(fontWeight = FontWeight.Normal, fontSize = 22.sp),
                color = LocalPearTint.current,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        MornyePlayerFavoriteButton(
            isFavorite = track.isFavorite,
            onClick = onFavorite,
            color = Color.White,
            iconSize = 24.dp,
        )
        Spacer(Modifier.width(2.dp))
        PearPlayerMoreMenuButton(
            track = track,
            trackViewModel = trackViewModel,
            menuController = menuController,
            onRequestRemove = onRequestRemove,
            onGoToAlbum = onGoToAlbum,
            onGoToArtist = onGoToArtist,
        )
    }
}

private fun formatSpeedLabel(speed: Float): String {
    return when {
        kotlin.math.abs(speed - 0.75f) < 0.01f -> "0.75"
        kotlin.math.abs(speed - 1.0f) < 0.01f -> "1.0"
        kotlin.math.abs(speed - 1.25f) < 0.01f -> "1.25"
        kotlin.math.abs(speed - 1.5f) < 0.01f -> "1.5"
        kotlin.math.abs(speed - 2.0f) < 0.01f -> "2.0"
        else -> String.format(java.util.Locale.ROOT, "%.2f", speed).trimEnd('0').trimEnd('.')
    }
}

@Composable
internal fun PearPlayerMoreMenuButton(
    track: Track,
    trackViewModel: TrackViewModel,
    menuController: PlayerMenuController,
    onRequestRemove: () -> Unit,
    onGoToAlbum: ((String) -> Unit)?,
    onGoToArtist: ((String) -> Unit)?,
) {
    val context = LocalContext.current
    val sleepMinutes by trackViewModel.sleepTimerMinutesLeft.collectAsStateWithLifecycle(initialValue = null)
    val sleepEndOfSong by trackViewModel.sleepTimerEndOfSong.collectAsStateWithLifecycle(initialValue = false)
    val speed by trackViewModel.playbackSpeed.collectAsStateWithLifecycle(initialValue = 1f)
    val eqState by trackViewModel.equalizerState.collectAsStateWithLifecycle()
    val soundCheck by trackViewModel.soundCheckEnabled.collectAsStateWithLifecycle(initialValue = false)

    val activeEqLabel = if (!eqState.isEnabled || eqState.preset.equals("Off", ignoreCase = true) || eqState.preset.equals("Normal", ignoreCase = true)) {
        "Off"
    } else {
        eqState.preset
    }

    Box(
        Modifier
            .size(40.dp)
            .testTag("player_more_options_button")
            .pearMenuButton(controller = menuController) { anchor ->
                val quick = listOf(
                    PearMenuAction("Play Next", Icons.AutoMirrored.Rounded.QueueMusic) {
                        trackViewModel.enqueueNext(track)
                        Toast.makeText(context, "Playing next", Toast.LENGTH_SHORT).show()
                    },
                    PearMenuAction("Play Last", Icons.AutoMirrored.Rounded.PlaylistAdd) {
                        trackViewModel.enqueue(track)
                        Toast.makeText(context, "Added to end of queue", Toast.LENGTH_SHORT).show()
                    },
                    PearMenuAction(
                        label = if (track.isFavorite) "Unfavorite" else "Favorite",
                        icon = if (track.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    ) {
                        trackViewModel.toggleFavorite(track)
                    },
                    PearMenuAction("Share", Icons.Rounded.Share) {
                        val shareText = buildString {
                            append(track.title)
                            if (track.artist.isNotBlank()) append(" — ").append(track.artist)
                            if (track.album.isNotBlank() && !track.album.equals("Unknown Album", ignoreCase = true)) {
                                append(" (").append(track.album).append(")")
                            }
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, track.title)
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, "Share Song"))
                        }
                    },
                )

                val libraryGroup = listOf(
                    PearMenuAction("Start Station", Icons.Rounded.Sensors) {
                        trackViewModel.startStation(track)
                        Toast.makeText(context, "Started station", Toast.LENGTH_SHORT).show()
                    },
                    PearMenuAction(
                        label = "Remove Download",
                        icon = Icons.Rounded.RemoveCircleOutline,
                        destructive = true,
                    ) {
                        onRequestRemove()
                    },
                )

                val goGroup = buildList {
                    if (onGoToAlbum != null && track.album.isNotBlank() && !track.album.equals("Unknown Album", ignoreCase = true)) {
                        add(PearMenuAction("Go to Album", Icons.Rounded.Album) { onGoToAlbum(track.album) })
                    }
                    if (onGoToArtist != null && track.artist.isNotBlank() && !track.artist.equals("Unknown Artist", ignoreCase = true)) {
                        add(PearMenuAction("Go to Artist", Icons.Rounded.Person) { onGoToArtist(track.artist) })
                    }
                }

                val sleepLabel = when {
                    sleepEndOfSong -> "Sleep Timer: End of Song"
                    sleepMinutes != null -> "Sleep Timer: $sleepMinutes min"
                    else -> "Sleep Timer"
                }

                val speedLabel = if (kotlin.math.abs(speed - 1f) < 0.01f) {
                    "Playback Speed"
                } else {
                    "Playback Speed: ${formatSpeedLabel(speed)}×"
                }

                val toolsGroup = listOf(
                    PearMenuAction(sleepLabel, Icons.Rounded.Bedtime) {
                        menuController.showMenu(
                            PearMenuSpec(
                                title = "Sleep Timer",
                                subtitle = "Pause playback after",
                                groups = listOf(
                                    listOf(15, 30, 45, 60).map { mins ->
                                        PearMenuAction(
                                            label = "$mins minutes",
                                            icon = Icons.Rounded.Timer,
                                            checked = !sleepEndOfSong && sleepMinutes == mins,
                                        ) {
                                            trackViewModel.startSleepTimer(mins)
                                            Toast.makeText(context, "Sleep timer: $mins min", Toast.LENGTH_SHORT).show()
                                        }
                                    } + PearMenuAction(
                                        label = "End of This Song",
                                        icon = Icons.Rounded.MusicNote,
                                        checked = sleepEndOfSong,
                                    ) {
                                        trackViewModel.startSleepTimerEndOfSong()
                                        Toast.makeText(context, "Pausing at end of song", Toast.LENGTH_SHORT).show()
                                    },
                                ) + if (sleepMinutes != null || sleepEndOfSong) {
                                    listOf(
                                        listOf(
                                            PearMenuAction(
                                                label = "Turn Off",
                                                icon = Icons.Rounded.TimerOff,
                                                destructive = true,
                                            ) {
                                                trackViewModel.cancelSleepTimer()
                                                Toast.makeText(context, "Sleep timer off", Toast.LENGTH_SHORT).show()
                                            },
                                        ),
                                    )
                                } else {
                                    emptyList()
                                },
                            ),
                            anchor,
                        )
                    },
                    PearMenuAction("Equalizer: $activeEqLabel", Icons.Rounded.GraphicEq) {
                        menuController.showMenu(
                            PearMenuSpec(
                                title = "Equalizer",
                                subtitle = if (soundCheck) "Sound Check is on" else null,
                                groups = listOf(
                                    PEAR_EQ_PRESETS.map { preset ->
                                        PearMenuAction(
                                            label = preset.label,
                                            icon = Icons.Rounded.GraphicEq,
                                            checked = activeEqLabel.equals(preset.label, ignoreCase = true),
                                        ) {
                                            trackViewModel.applyEqualizerPreset(preset.label)
                                        }
                                    },
                                    listOf(
                                        PearMenuAction(
                                            label = "Sound Check",
                                            icon = Icons.Rounded.Equalizer,
                                            checked = soundCheck,
                                        ) {
                                            trackViewModel.toggleSoundCheck()
                                        },
                                    ),
                                ),
                            ),
                            anchor,
                        )
                    },
                    PearMenuAction(speedLabel, Icons.Rounded.Speed) {
                        menuController.showMenu(
                            PearMenuSpec(
                                title = "Playback Speed",
                                groups = listOf(
                                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).map { value ->
                                        PearMenuAction(
                                            label = "${formatSpeedLabel(value)}×",
                                            icon = Icons.Rounded.Speed,
                                            checked = kotlin.math.abs(value - speed) < 0.01f,
                                        ) {
                                            trackViewModel.setPlaybackSpeed(value)
                                        }
                                    },
                                ),
                            ),
                            anchor,
                        )
                    },
                )

                PearMenuSpec(
                    title = track.title,
                    subtitle = track.artist,
                    artworkUrl = track.coverUrl,
                    quick = quick,
                    groups = listOf(libraryGroup, goGroup, toolsGroup).filter { it.isNotEmpty() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.MoreHoriz, "More options", tint = Color.White, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun PearCompactHeader(
    track: Track,
    onFavorite: () -> Unit,
    extra: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PearArtwork(track.coverUrl, Modifier.size(64.dp), corner = 8.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, style = AppTheme.type.headline, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = AppTheme.type.subhead, color = PearDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(12.dp))
        extra()
        MornyePlayerFavoriteButton(
            isFavorite = track.isFavorite,
            onClick = onFavorite,
            color = Color.White,
            iconSize = 26.dp,
        )
    }
}

@Composable
private fun PearPlayerCircleButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .size(40.dp)
            .bounceClick(pressedScale = 0.85f, onClick = onClick)
            .glassChip(tint = Color.White.copy(alpha = 0.18f), rim = 0.6f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PearScrubber(
    positionMs: Long,
    durationMs: Long,
    badge: String?,
    onSeek: (Long) -> Unit,
) {
    var preview by remember { mutableStateOf<Long?>(null) }
    val duration = durationMs.coerceAtLeast(1L)
    val shown = (preview ?: positionMs).coerceIn(0L, duration)

    PearPillSlider(
        value = shown.toFloat() / duration,
        onValueChange = { preview = (it * duration).toLong() },
        onValueChangeFinished = {
            onSeek((it * duration).toLong())
            preview = null
        },
    )
    Spacer(Modifier.height(4.dp))
    val timeStyle = AppTheme.type.footnote.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    Box(Modifier.fillMaxWidth()) {
        MornyePlaybackTime(
            timeMs = shown,
            style = timeStyle,
            color = PearDim,
            remaining = false,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        AnimatedVisibility(
            visible = badge != null,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Row(
                Modifier
                    .glassChip(tint = Color.White.copy(alpha = 0.14f), rim = 0.3f)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.GraphicEq, null, tint = PearDim, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    badge.orEmpty(),
                    style = AppTheme.type.caption2.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = PearDim,
                )
            }
        }
        if (durationMs > 0) {
            MornyePlaybackTime(
                timeMs = (durationMs - shown).coerceAtLeast(0L),
                style = timeStyle,
                color = PearDim,
                remaining = true,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        } else {
            Text("--:--", style = timeStyle, color = PearDim, modifier = Modifier.align(Alignment.CenterEnd))
        }
    }
}

@Composable
private fun PearPillSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = LocalPearTint.current
    MornyePlayerSlider(
        value = value.coerceIn(0f, 1f),
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        modifier = modifier,
        activeColor = tint.copy(alpha = 0.96f),
        inactiveColor = tint.copy(alpha = 0.24f),
    )
}

@Composable
private fun PearTransport(
    isPlaying: Boolean,
    onPrevious: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MornyePlaybackButton(
            icon = Icons.Rounded.FastRewind,
            contentDescription = "Previous",
            color = Color.White,
            iconSize = 42.dp,
            touchSize = 68.dp,
            skipDirection = -1,
            onClick = onPrevious,
        )
        MornyePlaybackButton(
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            color = Color.White,
            iconSize = 56.dp,
            touchSize = 80.dp,
            skipDirection = 0,
            onClick = onToggle,
        )
        MornyePlaybackButton(
            icon = Icons.Rounded.FastForward,
            contentDescription = "Next",
            color = Color.White,
            iconSize = 42.dp,
            touchSize = 68.dp,
            skipDirection = 1,
            onClick = onNext,
        )
    }
}

@Composable
private fun PearVolumeRow(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Rounded.VolumeDown, null, tint = PearDim, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        PearPillSlider(
            value = volume,
            onValueChange = onVolumeChange,
            onValueChangeFinished = {},
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = PearDim, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PearToggleIcon(
    icon: ImageVector,
    description: String,
    active: Boolean,
    accent: Color,
    dimmed: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(if (active) Color.White.copy(alpha = 0.90f) else Color.Transparent, label = "pearTbg")
    val tint by animateColorAsState(
        when {
            active -> accent
            dimmed -> LocalPearTint.current.copy(alpha = 0.30f)
            else -> LocalPearTint.current.copy(alpha = 0.90f)
        },
        label = "pearTtint",
    )
    Box(
        Modifier
            .size(50.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .bounceClick(pressedScale = 0.85f, onClick = onClick)
            .then(if (active) Modifier.glassChip(tint = bg, rim = 0.5f) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(27.dp))
    }
}

// ----------------------------------------------------------------- Pear Lyrics (Karaoke Frame-Clock Sync)

private val PearLyricStyle = TextStyle(
    fontFamily = InterDisplay,
    fontWeight = FontWeight.Bold,
    fontSize = 30.sp,
    lineHeight = 37.sp,
    letterSpacing = (-0.6).sp,
)

@Composable
internal fun PearLyricsPanel(
    rawLyrics: String?,
    positionMs: Long,
    isPlaying: Boolean,
    trackTitle: String,
    trackArtist: String,
    onSeek: (Long) -> Unit,
    sourceLabel: String? = null,
    isLoading: Boolean = false,
) {
    val context = LocalContext.current
    val geetSettings = LocalGeetSettings.current
    val alignPref = geetSettings.lyricsAlignment
    val textScale = geetSettings.lyricsTextScale.coerceIn(0.75f, 1.50f)
    val adjustedPosMs = (positionMs + geetSettings.lyricsOffsetMs).coerceAtLeast(0L)
    val sourceCredit = sourceLabel?.takeIf { it.isNotBlank() && it != "Embedded" }
    val textAlign = when (alignPref) {
        LyricsAlignment.START -> TextAlign.Start
        LyricsAlignment.CENTER -> TextAlign.Center
        LyricsAlignment.END -> TextAlign.End
    }
    val transformOrigin = when (alignPref) {
        LyricsAlignment.START -> TransformOrigin(0f, 0.5f)
        LyricsAlignment.CENTER -> TransformOrigin(0.5f, 0.5f)
        LyricsAlignment.END -> TransformOrigin(1f, 0.5f)
    }

    if (rawLyrics.isNullOrBlank()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (isLoading) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = Color.White.copy(alpha = 0.85f),
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(28.dp),
                )
            } else {
                Text("Lyrics aren't available for this song.", style = AppTheme.type.body, color = PearDim)
            }
        }
        return
    }

    val lines = remember(rawLyrics) { parseLrc(rawLyrics) }
    if (lines.isEmpty()) {
        LazyColumn(Modifier.fillMaxSize().pearFadingEdges(), contentPadding = PaddingValues(vertical = 24.dp)) {
            item {
                Text(
                    rawLyrics,
                    style = PearLyricStyle.copy(fontSize = (24f * textScale).sp, lineHeight = (32f * textScale).sp),
                    color = Color.White.copy(alpha = 0.90f),
                    textAlign = textAlign,
                )
            }
            if (sourceCredit != null) {
                item {
                    Text(
                        "Lyrics via $sourceCredit",
                        style = AppTheme.type.caption2,
                        color = PearDim,
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                    )
                }
            }
        }
        return
    }

    // Smooth 60/120fps frame clock anchored to ExoPlayer's adjustedPosMs (identical to Pear Music)
    var smoothPos by remember { mutableLongStateOf(adjustedPosMs) }
    val anchor = remember(adjustedPosMs, isPlaying) { adjustedPosMs to SystemClock.uptimeMillis() }
    LaunchedEffect(anchor, isPlaying) {
        smoothPos = anchor.first
        if (!isPlaying) return@LaunchedEffect
        while (true) {
            withFrameMillis { }
            val elapsed = (SystemClock.uptimeMillis() - anchor.second).coerceAtMost(400L)
            smoothPos = anchor.first + elapsed
        }
    }

    val active = lines.indexOfLast { it.startTimeMs <= smoothPos + 300L }
    val listState = rememberLazyListState()
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    var lastUserScroll by remember(rawLyrics) { mutableLongStateOf(0L) }
    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
    LaunchedEffect(dragged) { if (dragged) lastUserScroll = System.currentTimeMillis() }

    LaunchedEffect(active, reduceMotion) {
        if (active >= 0 && System.currentTimeMillis() - lastUserScroll > 3000L) {
            val viewport = listState.layoutInfo.viewportSize.height
            val offset = -(viewport * 0.22f).toInt()
            if (reduceMotion) listState.scrollToItem(active, scrollOffset = offset)
            else listState.animateScrollToItem(active, scrollOffset = offset)
        }
    }

    val lyricsBlurSetting = LocalGeetSettings.current.lyricsBlur.coerceIn(0f, 1.5f)
    val canLineBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lyricsBlurSetting > 0.01f
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().pearFadingEdges(),
        contentPadding = PaddingValues(top = 24.dp, bottom = 280.dp),
    ) {
        itemsIndexed(lines, key = { i, l -> "$i-${l.startTimeMs}" }) { i, line ->
            val isActive = i == active
            val distance = if (active >= 0) kotlin.math.abs(i - active) else 0
            val targetBlurDp = when {
                isActive || !canLineBlur -> 0f
                else -> (distance.coerceAtMost(4) * 1.1f * lyricsBlurSetting).coerceIn(0f, 6f)
            }
            val blurDp by animateFloatAsState(
                targetValue = targetBlurDp,
                animationSpec = tween(if (reduceMotion) 0 else 280),
                label = "pearLBlur",
            )
            val alpha by animateFloatAsState(
                when {
                    isActive -> 1f
                    i < active -> (0.46f - 0.06f * lyricsBlurSetting).coerceIn(0.28f, 0.52f)
                    else -> (0.60f - 0.06f * lyricsBlurSetting).coerceIn(0.38f, 0.65f)
                },
                tween(if (reduceMotion) 0 else 350),
                label = "pearLa",
            )
            val scale by animateFloatAsState(
                if (isActive || reduceMotion) 1f else 0.95f,
                spring(stiffness = Spring.StiffnessLow),
                label = "pearLs",
            )
            val end = line.endTimeMs ?: lines.getOrNull(i + 1)?.startTimeMs ?: (line.startTimeMs + 5000L)
            Column(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.transformOrigin = transformOrigin
                    }
                    .then(
                        if (blurDp > 0.1f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.graphicsLayer {
                                renderEffect = android.graphics.RenderEffect
                                    .createBlurEffect(
                                        blurDp * density,
                                        blurDp * density,
                                        android.graphics.Shader.TileMode.CLAMP,
                                    )
                                    .asComposeRenderEffect()
                            }
                        } else {
                            Modifier
                        }
                    )
                    .pointerInput(lines, i) {
                        detectTapGestures(
                            onTap = { onSeek(line.startTimeMs) },
                            onLongPress = {
                                val snippet = lines.drop(i).take(2).joinToString("\n") { it.text }.trim()
                                if (snippet.isNotBlank()) {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "\"$snippet\"\n— $trackTitle · $trackArtist")
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(send, "Share Lyrics")) }
                                }
                            },
                        )
                    }
                    .padding(vertical = 10.dp),
            ) {
                val annotated = when {
                    isActive && line.words.isNotEmpty() -> enhancedWordKaraoke(line, smoothPos)
                    isActive && line.text.isNotBlank() -> pearKaraoke(line.text, line.startTimeMs, end, smoothPos)
                    else -> AnnotatedString(line.text.ifBlank { "• • •" })
                }
                Text(
                    text = annotated,
                    style = PearLyricStyle.copy(
                        fontSize = (30f * textScale).sp,
                        lineHeight = (37f * textScale).sp,
                    ),
                    color = Color.White.copy(alpha = alpha),
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (sourceCredit != null) {
            item(key = "pear_lyrics_source_credit") {
                Text(
                    text = "Lyrics via $sourceCredit",
                    style = AppTheme.type.caption2,
                    color = PearDim,
                    textAlign = textAlign,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
                )
            }
        }
    }
}

private val PEAR_WORD_REGEX = Regex("""\S+\s*""")

private fun enhancedWordKaraoke(line: SyncedLyricLine, posMs: Long): AnnotatedString =
    buildAnnotatedString {
        line.words.forEach { word ->
            val end = word.endTimeMs ?: (word.startTimeMs + 400L)
            val f = ((posMs - word.startTimeMs).toFloat() / (end - word.startTimeMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
            val alpha = 0.50f + 0.50f * f
            pushStyle(SpanStyle(color = Color.White.copy(alpha = alpha)))
            append(word.text)
            pop()
        }
    }

private fun pearKaraoke(text: String, start: Long, end: Long, pos: Long): AnnotatedString {
    val words = PEAR_WORD_REGEX.findAll(text).map { it.value }.toList()
    val total = words.sumOf { it.trim().length.coerceAtLeast(1) }.coerceAtLeast(1)
    val singMs = ((end - start) * 0.85f).coerceIn(600f, 9000f)
    val t = ((pos - start) / singMs).coerceIn(0f, 1f) * total
    return buildAnnotatedString {
        var acc = 0f
        for (w in words) {
            val len = w.trim().length.coerceAtLeast(1)
            val f = ((t - acc) / len).coerceIn(0f, 1f)
            acc += len
            val alpha = 0.50f + 0.50f * f
            pushStyle(SpanStyle(color = Color.White.copy(alpha = alpha)))
            append(w)
            pop()
        }
    }
}

private fun Modifier.pearFadingEdges(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                0.00f to Color.Transparent,
                0.06f to Color.Black,
                0.82f to Color.Black,
                1.00f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

// ----------------------------------------------------------------- Pear QueuePanel (with SwipeToRemove + Undo + Locks)

@Composable
internal fun PearQueuePanel(
    queue: List<Track>,
    currentTrack: Track,
    shuffle: Boolean,
    repeatMode: RepeatMode,
    crossfade: Boolean,
    accent: Color,
    trackViewModel: TrackViewModel,
) {
    val lockedKeys by trackViewModel.lockedQueueItems.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val rowPx = with(LocalDensity.current) { PearQueueRowHeight.toPx() }
    var undo by remember { mutableStateOf<Pair<Int, Track>?>(null) }
    val queueKeys = remember(queue) {
        val counts = HashMap<Int, Int>(queue.size)
        queue.map { track ->
            val occ = (counts[track.id] ?: 0) + 1
            counts[track.id] = occ
            "${track.id}#$occ"
        }
    }

    LaunchedEffect(undo) {
        if (undo != null) {
            delay(5_000L)
            undo = null
        }
    }

    var dragFrom by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val latestQueue by rememberUpdatedState(queue)
    val latestQueueKeys by rememberUpdatedState(queueKeys)
    val listState = rememberLazyListState()
    var dragStartTop by remember { mutableFloatStateOf(0f) }
    var scrolledSince by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(dragFrom >= 0) {
        if (dragFrom < 0) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            val viewport = listState.layoutInfo.viewportSize.height.toFloat()
            if (viewport <= 0f) continue
            val top = dragStartTop - scrolledSince + dragOffset
            val edge = rowPx * 1.2f
            val maxStep = rowPx * 0.22f
            val step = when {
                top < edge -> -maxStep * ((edge - top) / edge).coerceIn(0f, 1f)
                top + rowPx > viewport - edge -> maxStep * ((top + rowPx - (viewport - edge)) / edge).coerceIn(0f, 1f)
                else -> 0f
            }
            if (step != 0f) {
                val moved = listState.scrollBy(step)
                scrolledSince += moved
                dragOffset += moved
            }
        }
    }

    val dragTarget = if (dragFrom < 0) -1
    else (dragFrom + (dragOffset / rowPx).roundToInt()).coerceIn(0, (queue.size - 1).coerceAtLeast(0))

    Column(Modifier.fillMaxSize()) {
        // Exact Pear Music 3 glass capsules: Shuffle, Repeat, Crossfade
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PearQueueToggle(Icons.Rounded.Shuffle, "Shuffle", shuffle, accent, Modifier.weight(1f)) {
                trackViewModel.toggleShuffle()
            }
            PearQueueToggle(
                if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                "Repeat",
                repeatMode != RepeatMode.OFF,
                accent,
                Modifier.weight(1f),
            ) { trackViewModel.cycleRepeatMode() }
            PearQueueToggle(Icons.Rounded.AllInclusive, "Crossfade", crossfade, accent, Modifier.weight(1f)) {
                trackViewModel.toggleCrossfade()
            }
        }

        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("Playing Next", style = AppTheme.type.headline, color = Color.White)
                Text(
                    if (queue.isEmpty()) "Nothing queued" else "${queue.size} ${if (queue.size == 1) "song" else "songs"}",
                    style = AppTheme.type.footnote,
                    color = PearDim,
                )
            }
            if (queue.isNotEmpty()) {
                Text(
                    "Clear",
                    style = AppTheme.type.subhead.copy(fontWeight = FontWeight.SemiBold),
                    color = LocalPearTint.current,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { trackViewModel.clearQueue() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(Modifier.weight(1f)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().pearFadingEdges(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                itemsIndexed(queue, key = { i, t -> queueKeys.getOrNull(i) ?: "${t.id}#$i" }) { pos, item ->
                    val lockKey = queueKeys.getOrNull(pos) ?: "${item.id}#$pos"
                    val isLocked = lockedKeys.contains(lockKey)
                    val isDragged = pos == dragFrom
                    val pinnable = LocalPinnableContainer.current
                    DisposableEffect(isDragged) {
                        val handle = if (isDragged) pinnable?.pin() else null
                        onDispose { handle?.release() }
                    }
                    val shift = when {
                        dragFrom < 0 || isDragged -> 0f
                        pos in (dragFrom + 1)..dragTarget -> -rowPx
                        pos in dragTarget until dragFrom -> rowPx
                        else -> 0f
                    }
                    val animatedShift by animateFloatAsState(shift, spring(dampingRatio = 0.85f, stiffness = 600f), label = "pearShift")

                    PearSwipeToRemove(
                        enabled = dragFrom < 0 && !isLocked,
                        onRemove = {
                            trackViewModel.removeFromQueueAt(pos)
                            undo = pos to item
                        },
                    ) {
                        PearQueueRow(
                            track = item,
                            isCurrent = item.id == currentTrack.id,
                            isLocked = isLocked,
                            modifier = Modifier
                                .zIndex(if (isDragged) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragged) dragOffset else animatedShift
                                    alpha = if (isDragged) 0f else 1f
                                },
                            onClick = { trackViewModel.playTrack(item) },
                            onToggleLock = { trackViewModel.toggleQueueItemLock(lockKey) },
                            handle = Modifier.pointerInput(lockKey, pos, queue.size, isLocked) {
                                if (isLocked) return@pointerInput
                                detectDragGestures(
                                    onDragStart = {
                                        val rowKey = latestQueueKeys.getOrNull(pos) ?: lockKey
                                        dragStartTop = listState.layoutInfo.visibleItemsInfo
                                            .firstOrNull { it.key == rowKey }?.offset?.toFloat() ?: 0f
                                        scrolledSince = 0f
                                        dragFrom = pos
                                        dragOffset = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDragEnd = {
                                        val list = latestQueue
                                        val to = if (dragFrom < 0) -1
                                        else (dragFrom + (dragOffset / rowPx).roundToInt()).coerceIn(0, (list.size - 1).coerceAtLeast(0))
                                        if (to >= 0 && to != dragFrom && to < list.size) {
                                            trackViewModel.moveQueueItem(dragFrom, to)
                                        }
                                        dragFrom = -1
                                        dragOffset = 0f
                                    },
                                    onDragCancel = { dragFrom = -1; dragOffset = 0f },
                                ) { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                }
                            },
                        )
                    }
                }
            }

            // Lifted floating row following the finger
            queue.getOrNull(dragFrom)?.let { dragged ->
                PearQueueRow(
                    track = dragged,
                    isCurrent = dragged.id == currentTrack.id,
                    isLocked = false,
                    modifier = Modifier
                        .graphicsLayer {
                            translationY = dragStartTop - scrolledSince + dragOffset
                            scaleX = 1.03f
                            scaleY = 1.03f
                            shadowElevation = 18f
                            shape = RoundedCornerShape(14.dp)
                            clip = true
                        }
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 6.dp),
                    onClick = {},
                    onToggleLock = {},
                    handle = Modifier,
                )
            }

            // Floating Undo pill (5s timeout)
            androidx.compose.animation.AnimatedVisibility(
                visible = undo != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
            ) {
                var last by remember { mutableStateOf<Pair<Int, Track>?>(null) }
                undo?.let { last = it }
                val gone = last ?: return@AnimatedVisibility
                val isMaterialUndo = com.example.ui.theme.isMaterialAppearance
                val matSchemeUndo = androidx.compose.material3.MaterialTheme.colorScheme
                Row(
                    Modifier
                        .clip(CircleShape)
                        .clickable {
                            trackViewModel.insertQueueItem(gone.first, gone.second)
                            undo = null
                        }
                        .then(
                            if (isMaterialUndo) Modifier.background(matSchemeUndo.inverseSurface, CircleShape)
                            else Modifier.glassChip(tint = Color.Black.copy(alpha = 0.48f), rim = 0.4f)
                        )
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Removed \"${gone.second.title}\"",
                        style = AppTheme.type.subhead,
                        color = if (isMaterialUndo) matSchemeUndo.inverseOnSurface else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 200.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Undo",
                        style = AppTheme.type.subhead.copy(fontWeight = FontWeight.Bold),
                        color = if (isMaterialUndo) matSchemeUndo.inversePrimary else LocalPearTint.current,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PearQueueToggle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val bg by animateColorAsState(
        when {
            isMaterial && active -> matScheme.primaryContainer
            isMaterial -> matScheme.surfaceContainerHigh
            active -> Color.White.copy(alpha = 0.92f)
            else -> Color.White.copy(alpha = 0.12f)
        },
        label = "pearQbg",
    )
    val tint by animateColorAsState(
        when {
            isMaterial && active -> matScheme.onPrimaryContainer
            isMaterial -> matScheme.onSurfaceVariant
            active -> accent.darkenTo(0.20f)
            else -> Color.White
        },
        label = "pearQtint",
    )
    Box(
        modifier
            .height(44.dp)
            .bounceClick(pressedScale = 0.92f, onClick = onClick)
            .then(
                if (isMaterial) Modifier.clip(CircleShape).background(bg, CircleShape)
                else Modifier.glassChip(tint = bg, rim = if (active) 0.30f else 0.45f)
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PearSwipeToRemove(
    enabled: Boolean,
    onRemove: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val density = LocalDensity.current
    val revealPx = with(density) { 92.dp.toPx() }
    var widthPx by remember { mutableFloatStateOf(1f) }
    var removing by remember { mutableStateOf(false) }
    val remove by rememberUpdatedState(onRemove)

    fun commitRemove() {
        if (removing) return
        removing = true
        scope.launch {
            try {
                offset.animateTo(-widthPx, tween(200))
                remove()
            } finally {
                offset.snapTo(0f)
                removing = false
            }
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (removing) return@detectHorizontalDragGestures
                        val dx = -offset.value
                        when {
                            dx > widthPx * 0.5f -> commitRemove()
                            dx > revealPx * 0.5f -> scope.launch { offset.animateTo(-revealPx, spring(dampingRatio = 0.8f)) }
                            else -> scope.launch { offset.animateTo(0f, spring(dampingRatio = 0.8f)) }
                        }
                    },
                    onDragCancel = {
                        if (!removing) scope.launch { offset.animateTo(0f) }
                    },
                ) { change, dragAmount ->
                    if (removing) return@detectHorizontalDragGestures
                    change.consume()
                    scope.launch { offset.snapTo((offset.value + dragAmount).coerceIn(-widthPx, 0f)) }
                }
            },
    ) {
        val revealed = -offset.value
        if (revealed > 0.5f) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .width(with(density) { revealed.toDp() })
                    .height(PearQueueRowHeight - 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFF453A))
                    .clickable(enabled = !removing) { commitRemove() },
                contentAlignment = Alignment.Center,
            ) {
                if (revealed > revealPx * 0.6f) {
                    Text("Remove", style = AppTheme.type.subhead.copy(fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1)
                }
            }
        }
        Box(Modifier.graphicsLayer { translationX = offset.value }) { content() }
    }
}

@Composable
private fun PearQueueRow(
    track: Track,
    isCurrent: Boolean,
    isLocked: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    onToggleLock: () -> Unit,
    handle: Modifier,
) {
    Row(
        modifier.fillMaxWidth().height(PearQueueRowHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).fillMaxHeight().clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PearArtwork(track.coverUrl, Modifier.size(46.dp), corner = 7.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = AppTheme.type.subhead.copy(fontWeight = FontWeight.Medium),
                    color = if (isCurrent) LocalPearTint.current else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(track.artist, style = AppTheme.type.footnote, color = PearDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(
            Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onToggleLock),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = if (isLocked) "Unlock" else "Lock",
                tint = if (isLocked) LocalPearTint.current else PearDim.copy(alpha = 0.45f),
                modifier = Modifier.size(16.dp),
            )
        }
        Box(handle.size(width = 44.dp, height = PearQueueRowHeight), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.DragHandle, contentDescription = "Reorder", tint = PearDim, modifier = Modifier.size(24.dp))
        }
    }
}

// ----------------------------------------------------------------- Helpers

private val pearPaletteCache = android.util.LruCache<String, PearArtworkPalette>(24)

@Composable
private fun rememberPearArtworkPalette(coverUrl: String?): PearArtworkPalette {
    val context = LocalContext.current
    var target by remember { mutableStateOf(DefaultPearPalette) }
    val modelAndKey = remember(coverUrl) { canonicalArtworkModelAndKey(coverUrl) }
    val cacheKey = modelAndKey?.second

    LaunchedEffect(cacheKey, modelAndKey) {
        if (modelAndKey == null) {
            target = DefaultPearPalette
            return@LaunchedEffect
        }
        pearPaletteCache.get(cacheKey)?.let {
            target = it
            return@LaunchedEffect
        }
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(modelAndKey.first)
                    .size(96)
                    .allowHardware(false)
                    .build()
                ((Coil.imageLoader(context).execute(request) as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
            }.getOrNull()
        }
        if (bitmap == null) {
            target = DefaultPearPalette
            return@LaunchedEffect
        }
        val computed = withContext(Dispatchers.Default) {
            val p = Palette.from(bitmap).maximumColorCount(16).generate()
            val dominant = Color(p.getDominantColor(0xFF3A3A3C.toInt()))
            val vibrant = Color(p.getVibrantColor(p.getLightVibrantColor(dominant.toArgb())))
            val grad = mornyePlayerGradient(dominant)
            PearArtworkPalette(
                top = grad.top,
                bottom = grad.bottom,
                tint = lerp(vibrant, Color.White, 0.60f),
            )
        }
        pearPaletteCache.put(cacheKey, computed)
        target = computed
    }

    val spec = tween<Color>(900)
    val top by animateColorAsState(target.top, spec, label = "pearTop")
    val bottom by animateColorAsState(target.bottom, spec, label = "pearBottom")
    val tint by animateColorAsState(target.tint, spec, label = "pearTint")
    return PearArtworkPalette(top, bottom, tint)
}

private fun Color.darkenTo(maxLuminance: Float): Color {
    var c = this
    var i = 0
    while (c.luminance() > maxLuminance && i < 16) {
        c = lerp(c, Color.Black, 0.12f)
        i++
    }
    return c
}

internal fun openSystemOutputSwitcher(context: Context) {
    if (Build.VERSION.SDK_INT >= 34) {
        val shown = runCatching { MediaRouter2.getInstance(context).showSystemOutputSwitcher() }.getOrDefault(false)
        if (shown) return
    }
    runCatching {
        context.sendBroadcast(
            Intent("com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG")
                .setPackage("com.android.systemui")
                .putExtra("package_name", context.packageName)
        )
    }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
