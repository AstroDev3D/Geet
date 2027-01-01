package com.example.ui.material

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Airplay
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Track
import com.example.data.settings.LocalGeetSettings
import com.example.data.settings.LyricsAlignment
import com.example.ui.LyricsUiState
import com.example.ui.RepeatMode
import com.example.ui.SyncedLyricLine
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.parseLrc
import com.example.ui.player.PlayerMorphMath
import com.example.ui.player.PlayerSheetState
import com.example.ui.player.registerFullArtworkBounds
import com.example.ui.rememberArtworkPalette
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.buildSeededMaterialColorScheme
import com.example.ui.utils.LocalReduceMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import kotlin.math.roundToInt

/**
 * Pure Mornye v5.6.1 Material 3 Expressive full-screen Now Playing experience matching
 * `material_player_layout.dart`, `player_title_shade.dart`, `expressive_seek_track.dart`,
 * `expressive_playback_transport.dart`, `player_lyric_preview.dart`, `player_lyrics.dart`,
 * and `glyph_swap.dart`.
 *
 * Exact vertical order:
 * Layer A: Full-bleed edge-to-edge artwork from y = 0 + PlayerTitleShade melt
 * Layer B: Smoothly crossfading artwork-derived ColorScheme (400ms)
 * Layer C: Title (marquee), Artist, Favorite (GlyphSwap love), inline lyric preview (`••• >` / live line)
 * Layer D: Expressive wavy seek bar + timestamps + centered tappable quality pill
 * Layer E: Edge-to-edge 3-button transport row ONLY (Prev | Play/Pause w/ scalloped loader | Next)
 * Layer F: Inline expressive volume slider (toggleable)
 * Layer G: Bottom row (Lyrics | connected Shuffle+Repeat pair | Up Next) + Playing on device footer
 */
@Composable
fun MaterialFullPlayer(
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
    val isBuffering by trackViewModel.isBuffering.collectAsStateWithLifecycle(initialValue = false)
    val positionMs by trackViewModel.playbackPositionMs.collectAsStateWithLifecycle(initialValue = 0L)
    val shuffle by trackViewModel.isShuffleEnabled.collectAsStateWithLifecycle(initialValue = false)
    val repeatMode by trackViewModel.repeatMode.collectAsStateWithLifecycle(initialValue = RepeatMode.OFF)
    val sleepMin by trackViewModel.sleepTimerMinutesLeft.collectAsStateWithLifecycle()
    val sleepEndOfSong by trackViewModel.sleepTimerEndOfSong.collectAsStateWithLifecycle()
    val outputName by trackViewModel.activeOutputDeviceName.collectAsStateWithLifecycle()
    val lyricsState by trackViewModel.activeLyricsState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val geetSettings = LocalGeetSettings.current
    val themePrefs = remember { ThemePreferences(context) }
    val useDynamicColors by themePrefs.playerArtworkColors.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        trackViewModel.refreshOutputDevice(context)
    }

    // Brief track-switch transition pulse so the Play/Pause button reveals its scalloped loader
    var trackSwitchPulse by remember { mutableStateOf(false) }
    LaunchedEffect(track.id) {
        if (!reduceMotion) {
            trackSwitchPulse = true
            delay(180L)
            trackSwitchPulse = false
        }
    }
    val showPlayLoading = isBuffering || trackSwitchPulse

    // Layer B: Smoothly animate entire derived M3 ColorScheme (400ms) on track change
    val baseScheme = MaterialTheme.colorScheme
    val isDark = baseScheme.surface.luminance() < 0.5f
    val artPalette = rememberArtworkPalette(context, track.coverUrl, baseScheme.primary)
    val targetScheme = remember(track.id, track.coverUrl, useDynamicColors, artPalette.dominant, isDark, baseScheme) {
        if (useDynamicColors && track.coverUrl.isNotBlank() && artPalette.dominant != baseScheme.primary) {
            buildSeededMaterialColorScheme(artPalette.dominant, darkTheme = isDark)
        } else {
            baseScheme
        }
    }
    val scheme = rememberAnimatedColorScheme(targetScheme, reduceMotion = reduceMotion)

    var inlineLyricsOpen by rememberSaveable { mutableStateOf(false) }
    var lyricsControlsHidden by remember { mutableStateOf(false) }
    var lyricsInteractionSeq by remember { mutableIntStateOf(0) }
    var measuredDockHeightPx by remember { mutableIntStateOf(0) }

    var menuInitialPage by remember { mutableStateOf<SongMenuPage?>(null) }
    var showAudioInfo by remember { mutableStateOf(false) }
    var showAudioOutput by remember { mutableStateOf(false) }
    var showEqScreen by remember { mutableStateOf(false) }
    val upNextFold = remember { Animatable(0f) }

    // 5-second auto-fullscreen lyrics idle collapse when playing
    LaunchedEffect(inlineLyricsOpen, isPlaying, geetSettings.autoFullscreenLyrics, lyricsInteractionSeq, menuInitialPage, showAudioInfo, showAudioOutput) {
        if (!inlineLyricsOpen) {
            lyricsControlsHidden = false
            return@LaunchedEffect
        }
        if (!geetSettings.autoFullscreenLyrics || !isPlaying || menuInitialPage != null || showAudioInfo || showAudioOutput) {
            lyricsControlsHidden = false
            return@LaunchedEffect
        }
        lyricsControlsHidden = false
        delay(5_000L)
        lyricsControlsHidden = true
    }

    if (showEqScreen) {
        MaterialEqualizerDialog(
            trackViewModel = trackViewModel,
            onDismissRequest = { showEqScreen = false },
        )
    }
    if (showAudioInfo) {
        MaterialAudioInfoSheet(
            track = track,
            trackViewModel = trackViewModel,
            onDismiss = { showAudioInfo = false },
        )
    }
    if (showAudioOutput) {
        MaterialAudioOutputSheet(
            trackViewModel = trackViewModel,
            onDismiss = { showAudioOutput = false },
        )
    }
    menuInitialPage?.let { initPage ->
        MaterialSongMenuSheet(
            track = track,
            trackViewModel = trackViewModel,
            initialPage = initPage,
            onDismiss = { menuInitialPage = null },
            onOpenEqualizer = { showEqScreen = true },
            onOpenUpNext = {
                scope.launch {
                    if (reduceMotion) upNextFold.snapTo(1f)
                    else upNextFold.animateTo(1f, spring(stiffness = 190f, dampingRatio = 0.84f))
                }
            },
            onOpenLyrics = {
                inlineLyricsOpen = true
                lyricsInteractionSeq++
            },
            onGoToAlbum = onGoToAlbum?.let { cb -> { album -> onCollapse(); cb(album) } },
            onGoToArtist = onGoToArtist?.let { cb -> { artist -> onCollapse(); cb(artist) } },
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
        runCatching { context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer) }
        onDispose { runCatching { context.contentResolver.unregisterContentObserver(observer) } }
    }

    val keepScreenOn = geetSettings.keepScreenOnPlayer || (inlineLyricsOpen && geetSettings.lyricsKeepScreenOn)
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
    val chromeSlideY = PlayerMorphMath.fullChromeTranslationY(morphProgress, 48f)
    val hideFullArtworkDuringFlight = morphProgress > 0.03f && morphProgress < 0.34f

    BackHandler {
        when {
            upNextFold.value > 0.25f -> scope.launch {
                if (reduceMotion) upNextFold.snapTo(0f)
                else upNextFold.animateTo(0f, spring(stiffness = 190f, dampingRatio = 0.88f))
            }
            inlineLyricsOpen && lyricsControlsHidden -> {
                lyricsControlsHidden = false
                lyricsInteractionSeq++
            }
            inlineLyricsOpen -> inlineLyricsOpen = false
            else -> onCollapse()
        }
    }

    val loadedLyrics = lyricsState as? LyricsUiState.Loaded
    val resolvedLyricsText = loadedLyrics?.rawText ?: track.lyrics
    val resolvedLyricsSource = loadedLyrics?.sourceLabel?.takeIf { it.isNotBlank() && it != "Embedded" }
    val adjustedPositionMs = (positionMs + geetSettings.lyricsOffsetMs).coerceAtLeast(0L)
    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val parsedLyrics = remember(resolvedLyricsText) {
        val raw = resolvedLyricsText?.trim().orEmpty()
        if (raw.isEmpty()) emptyList() else parseLrc(raw)
    }
    val hasLyrics = !resolvedLyricsText.isNullOrBlank()
    val activeLyricIndex = remember(parsedLyrics, adjustedPositionMs) {
        if (parsedLyrics.isEmpty()) -1
        else parsedLyrics.indexOfLast { it.startTimeMs <= adjustedPositionMs }.coerceAtLeast(0)
    }
    val currentLyricLine = if (activeLyricIndex in parsedLyrics.indices) parsedLyrics[activeLyricIndex] else null
    val nextLyricStartMs = if (activeLyricIndex >= 0 && activeLyricIndex + 1 in parsedLyrics.indices) {
        parsedLyrics[activeLyricIndex + 1].startTimeMs
    } else {
        track.durationMs.coerceAtLeast(adjustedPositionMs + 3000L)
    }
    val lyricLineProgress = remember(currentLyricLine, adjustedPositionMs, nextLyricStartMs) {
        if (currentLyricLine == null) 0f
        else {
            val span = (nextLyricStartMs - currentLyricLine.startTimeMs).coerceAtLeast(500L)
            ((adjustedPositionMs - currentLyricLine.startTimeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
    }

    val qualityPill = remember(track.codec, track.mimeType, track.bitDepth, track.bitrate, track.sampleRate, track.localFilePath) {
        formatAudioQualityPill(track)
    }
    val safeDuration = track.durationMs.coerceAtLeast(1L)
    val progressFraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    MaterialTheme(colorScheme = scheme) {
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
                    enabled = upNextFold.value < 0.05f && menuInitialPage == null,
                    state = rememberDraggableState { delta ->
                        if (delta < 0f && !inlineLyricsOpen) {
                            val next = (upNextFold.value - delta / 900f).coerceIn(0f, 1f)
                            scope.launch { upNextFold.snapTo(next) }
                        } else if (delta > 0f && upNextFold.value > 0f) {
                            val next = (upNextFold.value - delta / 900f).coerceIn(0f, 1f)
                            scope.launch { upNextFold.snapTo(next) }
                        } else if (sheetState != null) {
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
                        if (upNextFold.value > 0.02f) {
                            val open = upNextFold.value > 0.28f || velocity < -900f
                            scope.launch {
                                if (reduceMotion) upNextFold.snapTo(if (open) 1f else 0f)
                                else upNextFold.animateTo(if (open) 1f else 0f, spring(stiffness = 190f, dampingRatio = 0.85f))
                            }
                        } else if (sheetState != null) {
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
            // LAYER A: Full-bleed edge-to-edge artwork from y = 0 + exact PlayerTitleShade ramp
            val playerAlpha = (1f - upNextFold.value * 0.85f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = backdropAlpha * playerAlpha
                        scaleX = 1f - upNextFold.value * 0.06f
                        scaleY = 1f - upNextFold.value * 0.06f
                    },
            ) {
                if (!inlineLyricsOpen) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val coverH = (maxHeight * 0.60f).coerceIn(360.dp, 540.dp)
                        val shadeH = coverH * 0.42f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(coverH)
                                .registerFullArtworkBounds(cornerRadius = 0.dp)
                                .graphicsLayer { alpha = if (hideFullArtworkDuringFlight) 0f else 1f },
                        ) {
                            AnimatedContent(
                                targetState = track.id to track.coverUrl,
                                transitionSpec = {
                                    if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                                    else fadeIn(tween(380)) togetherWith fadeOut(tween(320))
                                },
                                label = "matFullCoverCrossfade",
                            ) { (_, cover) ->
                                TrackCover(
                                    coverUrl = cover,
                                    contentDescription = "${track.title} album art",
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            // Top status-bar scrim for crisp system icons
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Black.copy(alpha = 0.50f),
                                            0.62f to Color.Black.copy(alpha = 0.16f),
                                            1f to Color.Transparent,
                                        ),
                                    ),
                            )
                            // Exact Mornye PlayerTitleShade: _left = 0.12 (0.88 alpha), _ramp = 0.34 eased ramp
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(shadeH)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            0.00f to Color.Transparent,
                                            0.26f to scheme.surface.copy(alpha = 0.18f),
                                            0.54f to scheme.surface.copy(alpha = 0.54f),
                                            0.78f to scheme.surface.copy(alpha = 0.88f),
                                            1.00f to scheme.surface,
                                        ),
                                    ),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .height(maxHeight - coverH + 40.dp)
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.16f to scheme.surface,
                                        1f to scheme.surface,
                                    ),
                                ),
                        )
                    }
                } else {
                    MaterialBlurredBackdrop(
                        imageData = track.coverUrl.takeIf { it.isNotBlank() },
                        surfaceColor = scheme.surface,
                        surfaceTintAlpha = if (isDark) 0.78f else 0.84f,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Full-bleed lyrics layer extends behind top chevron / 3-dot buttons with soft DstIn fade
            // Bottom clearance is dynamically bound to measuredDockHeightPx so Sync Lyrics & Options NEVER overlap the title/heart row.
            if (inlineLyricsOpen) {
                val measuredDockDp = if (measuredDockHeightPx > 0) with(LocalDensity.current) { measuredDockHeightPx.toDp().value } else 0f
                val dockSpaceBottom by animateDpAsState(
                    targetValue = computeLyricsDockClearanceDp(
                        controlsHidden = lyricsControlsHidden,
                        measuredDockHeightDp = measuredDockDp,
                    ).dp,
                    animationSpec = if (reduceMotion) snap() else tween(260),
                    label = "lyricsDockClearance",
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 22.dp)
                        .graphicsLayer {
                            alpha = chromeAlpha * playerAlpha
                            translationY = chromeSlideY
                        },
                ) {
                    MaterialLyricsPanel(
                        rawLyrics = resolvedLyricsText,
                        sourceLabel = resolvedLyricsSource,
                        isLoading = lyricsState is LyricsUiState.Loading,
                        positionMs = adjustedPositionMs,
                        alignment = geetSettings.lyricsAlignment,
                        textScale = geetSettings.lyricsTextScale,
                        showRomanization = geetSettings.lyricsShowRomanization,
                        controlsHidden = lyricsControlsHidden,
                        topContentPadding = statusBarTopDp + 56.dp,
                        bottomContentPadding = if (lyricsControlsHidden) 56.dp else 88.dp,
                        onInteraction = {
                            lyricsControlsHidden = false
                            lyricsInteractionSeq++
                        },
                        onOpenOptions = { menuInitialPage = SongMenuPage.LYRICS_SETTINGS },
                        onRetryFetch = { trackViewModel.retryFetchLyrics() },
                        onSeek = {
                            lyricsControlsHidden = false
                            lyricsInteractionSeq++
                            trackViewModel.seekToMs(it)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = dockSpaceBottom),
                    )
                }
            }

            // Main vertical chrome
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp)
                    .graphicsLayer {
                        alpha = chromeAlpha * playerAlpha
                        translationY = chromeSlideY
                    },
            ) {
                // Header: chevron-down | active SleepTimerPill | 3-dots menu
                AnimatedVisibility(
                    visible = !(inlineLyricsOpen && lyricsControlsHidden),
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(220)) + shrinkVertically(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                if (inlineLyricsOpen) inlineLyricsOpen = false else onCollapse()
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHigh.copy(alpha = 0.72f),
                                contentColor = scheme.onSurface,
                            ),
                            modifier = Modifier
                                .size(MaterialTokens.minTouchTarget)
                                .testTag("player_collapse_button"),
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Collapse")
                        }

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            MaterialSleepTimerPill(
                                minutesLeft = sleepMin,
                                endOfSongActive = sleepEndOfSong,
                                onClick = { menuInitialPage = SongMenuPage.SLEEP_TIMER },
                                containerColor = scheme.secondaryContainer.copy(alpha = 0.90f),
                                contentColor = scheme.onSecondaryContainer,
                            )
                        }

                        FilledTonalIconButton(
                            onClick = { menuInitialPage = SongMenuPage.MAIN },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHigh.copy(alpha = 0.72f),
                                contentColor = scheme.onSurface,
                            ),
                            modifier = Modifier.size(MaterialTokens.minTouchTarget),
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                        }
                    }
                }

                // Upper stage spacer (lyrics render behind header above when inlineLyricsOpen == true)
                Spacer(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )

                // Bottom live player controls dock (auto-fades after 5s idle in lyrics mode)
                AnimatedVisibility(
                    visible = !(inlineLyricsOpen && lyricsControlsHidden),
                    enter = fadeIn(tween(260)) + expandVertically(expandFrom = Alignment.Bottom),
                    exit = fadeOut(tween(340)) + shrinkVertically(shrinkTowards = Alignment.Bottom),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { measuredDockHeightPx = it.height },
                    ) {
                        // LAYER C: Title (marquee), Artist, Favorite (GlyphSwap), inline lyric preview
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                        .drawWithContent {
                                            drawContent()
                                            drawRect(
                                                brush = Brush.horizontalGradient(
                                                    0.00f to Color.Transparent,
                                                    0.03f to Color.Black,
                                                    0.94f to Color.Black,
                                                    1.00f to Color.Transparent,
                                                ),
                                                blendMode = BlendMode.DstIn,
                                            )
                                        },
                                ) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .basicMarquee(
                                                iterations = Int.MAX_VALUE,
                                                initialDelayMillis = 1800,
                                                repeatDelayMillis = 2600,
                                                spacing = MarqueeSpacing(48.dp),
                                            ),
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = track.artist.ifBlank { "Local Audio" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = if (onGoToArtist != null && track.artist.isNotBlank()) {
                                        Modifier.clickable { onCollapse(); onGoToArtist(track.artist) }
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            FilledTonalIconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    trackViewModel.toggleFavorite(track)
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (track.isFavorite) scheme.primaryContainer else scheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                    contentColor = if (track.isFavorite) scheme.primary else scheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.size(MaterialTokens.minTouchTarget),
                            ) {
                                MaterialGlyphSwap(targetState = track.isFavorite, isLove = track.isFavorite) { fav ->
                                    Icon(
                                        imageVector = if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = if (fav) "Remove from favorites" else "Favorite",
                                    )
                                }
                            }
                        }

                        // Single-line tappable inline lyric preview (respects playerShowLyricLine toggle)
                        if (!inlineLyricsOpen && geetSettings.playerShowLyricLine) {
                            Spacer(Modifier.height(8.dp))
                            val previewText = if (hasLyrics) {
                                currentLyricLine?.text?.takeIf { it.isNotBlank() }
                                    ?: resolvedLyricsText?.lineSequence()?.firstOrNull { it.isNotBlank() }.orEmpty()
                            } else {
                                ""
                            }
                            Surface(
                                onClick = {
                                    inlineLyricsOpen = true
                                    lyricsInteractionSeq++
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = scheme.surfaceContainerHigh.copy(alpha = 0.56f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (previewText.isNotBlank()) {
                                        val litChars = (previewText.length * lyricLineProgress).toInt().coerceIn(0, previewText.length)
                                        val annotated = remember(previewText, litChars, scheme.onSurface, scheme.onSurfaceVariant) {
                                            buildAnnotatedString {
                                                pushStyle(SpanStyle(color = scheme.onSurface, fontWeight = FontWeight.SemiBold))
                                                append(previewText.substring(0, litChars))
                                                pop()
                                                pushStyle(SpanStyle(color = scheme.onSurfaceVariant.copy(alpha = 0.72f)))
                                                append(previewText.substring(litChars))
                                                pop()
                                            }
                                        }
                                        Text(
                                            text = annotated,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        Text(
                                            text = if (lyricsState is LyricsUiState.Loading) "Finding lyrics…" else "•••",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = if (lyricsState is LyricsUiState.Loading) 0.sp else 2.sp,
                                            ),
                                            color = scheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Open lyrics",
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // LAYER D: Wavy expressive seek track + timestamps + centered tappable quality pill
                        MaterialWavyProgressWithQualityPill(
                            positionMs = positionMs,
                            durationMs = track.durationMs,
                            isPlaying = isPlaying,
                            qualityPill = qualityPill,
                            onQualityClick = { showAudioInfo = true },
                            onSeek = {
                                lyricsInteractionSeq++
                                trackViewModel.seekToMs(it)
                            },
                        )

                        Spacer(Modifier.height(12.dp))

                        // LAYER E: Edge-to-edge 3-button transport row ONLY (Prev | Play/Pause | Next)
                        MaterialTransportRow(
                            isPlaying = isPlaying,
                            isLoading = showPlayLoading,
                            onPrevious = {
                                lyricsInteractionSeq++
                                runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
                                trackViewModel.playPrevious()
                            },
                            onPlayPause = {
                                lyricsInteractionSeq++
                                runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
                                trackViewModel.togglePlayPause()
                            },
                            onNext = {
                                lyricsInteractionSeq++
                                runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) }
                                trackViewModel.playNext()
                            },
                        )

                        // LAYER F: Inline Expressive volume slider (toggleable from Song Menu)
                        if (!geetSettings.hidePlayerVolumeBar) {
                            Spacer(Modifier.height(10.dp))
                            MaterialExpressiveVolumeRow(
                                volume = volume,
                                onVolumeChange = { v ->
                                    lyricsInteractionSeq++
                                    volume = v
                                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (v * maxVol).roundToInt(), 0)
                                },
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        // LAYER G: Lyrics (left) | Connected Shuffle+Repeat pair (center) | Queue (right)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    inlineLyricsOpen = !inlineLyricsOpen
                                    lyricsInteractionSeq++
                                },
                                shape = RoundedCornerShape(if (inlineLyricsOpen) 24.dp else 16.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (inlineLyricsOpen) scheme.primaryContainer else scheme.surfaceContainerHigh.copy(alpha = 0.80f),
                                    contentColor = if (inlineLyricsOpen) scheme.onPrimaryContainer else if (hasLyrics) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.55f),
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("player_lyrics_button"),
                            ) {
                                Icon(Icons.Rounded.FormatQuote, contentDescription = "Lyrics", modifier = Modifier.size(22.dp))
                            }

                            // Connected 2-button segmented pair for Shuffle & Repeat
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val shuffleRadiusStart by animateDpAsState(24.dp, label = "shufStart")
                                val shuffleRadiusEnd by animateDpAsState(if (shuffle) 24.dp else 6.dp, label = "shufEnd")
                                val repeatRadiusStart by animateDpAsState(if (repeatMode != RepeatMode.OFF) 24.dp else 6.dp, label = "repStart")
                                val repeatRadiusEnd by animateDpAsState(24.dp, label = "repEnd")

                                Surface(
                                    onClick = {
                                        lyricsInteractionSeq++
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        trackViewModel.toggleShuffle()
                                    },
                                    shape = RoundedCornerShape(
                                        topStart = shuffleRadiusStart,
                                        bottomStart = shuffleRadiusStart,
                                        topEnd = shuffleRadiusEnd,
                                        bottomEnd = shuffleRadiusEnd,
                                    ),
                                    color = if (shuffle) scheme.primaryContainer else scheme.surfaceContainerHigh.copy(alpha = 0.80f),
                                    contentColor = if (shuffle) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                    modifier = Modifier.size(width = 64.dp, height = 46.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        TurnOnChange(
                                            value = shuffle,
                                            whenChange = { _, next -> next },
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", modifier = Modifier.size(21.dp))
                                        }
                                    }
                                }
                                Surface(
                                    onClick = {
                                        lyricsInteractionSeq++
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        trackViewModel.cycleRepeatMode()
                                    },
                                    shape = RoundedCornerShape(
                                        topStart = repeatRadiusStart,
                                        bottomStart = repeatRadiusStart,
                                        topEnd = repeatRadiusEnd,
                                        bottomEnd = repeatRadiusEnd,
                                    ),
                                    color = if (repeatMode != RepeatMode.OFF) scheme.primaryContainer else scheme.surfaceContainerHigh.copy(alpha = 0.80f),
                                    contentColor = if (repeatMode != RepeatMode.OFF) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                    modifier = Modifier.size(width = 64.dp, height = 46.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        TurnOnChange(
                                            value = repeatMode,
                                            whenChange = { _, next -> next != RepeatMode.OFF },
                                        ) {
                                            MaterialGlyphSwap(targetState = repeatMode) { mode ->
                                                Icon(
                                                    imageVector = if (mode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                                    contentDescription = "Repeat mode",
                                                    modifier = Modifier.size(21.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    lyricsInteractionSeq++
                                    scope.launch {
                                        if (reduceMotion) upNextFold.snapTo(1f)
                                        else upNextFold.animateTo(1f, spring(stiffness = 190f, dampingRatio = 0.85f))
                                    }
                                },
                                shape = RoundedCornerShape(if (upNextFold.value > 0.5f) 24.dp else 16.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (upNextFold.value > 0.5f) scheme.primaryContainer else scheme.surfaceContainerHigh.copy(alpha = 0.80f),
                                    contentColor = if (upNextFold.value > 0.5f) scheme.onPrimaryContainer else scheme.onSurface,
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("player_queue_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Up next", modifier = Modifier.size(22.dp))
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        // Centered "Playing on <device>" Audio Output footer
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .clip(CircleShape)
                                .clickable { showAudioOutput = true }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Airplay,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Playing on $outputName",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Fold-in Up next overlay
            if (upNextFold.value > 0.01f) {
                MaterialUpNextOverlay(
                    trackViewModel = trackViewModel,
                    currentTrack = track,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = track.durationMs,
                    progress = progressFraction,
                    foldFraction = upNextFold.value,
                    onFoldBack = {
                        scope.launch {
                            if (reduceMotion) upNextFold.snapTo(0f)
                            else upNextFold.animateTo(0f, spring(stiffness = 190f, dampingRatio = 0.88f))
                        }
                    },
                    onOpenMenu = { menuInitialPage = SongMenuPage.MAIN },
                )
            }
        }
    }
}

@Composable
private fun rememberAnimatedColorScheme(
    target: ColorScheme,
    reduceMotion: Boolean,
): ColorScheme {
    val spec = if (reduceMotion) snap<Color>() else tween<Color>(400)
    val surface by animateColorAsState(target.surface, spec, label = "psSurface")
    val background by animateColorAsState(target.background, spec, label = "psBg")
    val primary by animateColorAsState(target.primary, spec, label = "psPrimary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "psOnPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "psPC")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "psOnPC")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "psSC")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "psOnSC")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "psTertiary")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "psOnSurf")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "psOnSurfVar")
    val surfaceContainerHigh by animateColorAsState(target.surfaceContainerHigh, spec, label = "psSCH")
    val surfaceContainerHighest by animateColorAsState(target.surfaceContainerHighest, spec, label = "psSCHst")

    return target.copy(
        surface = surface,
        background = background,
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
    )
}

@Composable
private fun MaterialWavyProgressWithQualityPill(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    qualityPill: String,
    onQualityClick: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val safeDuration = durationMs.coerceAtLeast(1L)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val shownFraction = if (dragging) dragFraction else (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val shownMs = (shownFraction * safeDuration).toLong()

    Column(modifier = Modifier.fillMaxWidth()) {
        MaterialWavySlider(
            value = shownFraction,
            isPlaying = isPlaying,
            onValueChange = {
                dragging = true
                dragFraction = it
            },
            onValueChangeFinished = {
                dragging = false
                onSeek((dragFraction * safeDuration).toLong())
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatMaterialMs(shownMs),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurfaceVariant,
            )
            Surface(
                onClick = onQualityClick,
                shape = CircleShape,
                color = scheme.surfaceContainerHigh.copy(alpha = 0.84f),
            ) {
                Text(
                    text = qualityPill,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Text(
                text = formatMaterialMs(durationMs),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Exact Mornye `ExpressivePlaybackTransport`: edge-to-edge 3-button row ONLY (`68 : 104 : 68`
 * proportions stretched across full width, `72.dp` height, `8.dp` gap, `squishRatio = 0.15f`).
 * Center Play/Pause morphs between stadium pill (paused) and `20.dp` squircle (playing),
 * plays `MaterialGlyphSwap` on Play <-> Pause, and renders rotating `cookie12 <-> clover`
 * `MaterialScallopedLoadingIndicator` while buffering or switching tracks.
 */
@Composable
private fun MaterialTransportRow(
    isPlaying: Boolean,
    isLoading: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val gap = 8.dp
    val height = 72.dp
    val squishRatio = 0.15f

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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center,
    ) {
        val avail = (maxWidth - gap * 2).coerceAtLeast(180.dp)
        val totalProp = 68f + 104f + 68f
        val baseWidths = listOf(
            avail * (68f / totalProp),
            avail * (104f / totalProp),
            avail * (68f / totalProp),
        )

        val targets = if (pressedSlot in 0..2 && !reduceMotion) {
            val gain = baseWidths[pressedSlot] * squishRatio
            val neighborCount = if (pressedSlot == 1) 2 else 1
            List(3) { i ->
                when {
                    i == pressedSlot -> baseWidths[i] + gain
                    i == pressedSlot - 1 || i == pressedSlot + 1 -> (baseWidths[i] - gain / neighborCount).coerceAtLeast(48.dp)
                    else -> baseWidths[i]
                }
            }
        } else {
            baseWidths
        }

        val w0 by animateDpAsState(targets[0], if (reduceMotion) snap() else spring(0.75f, 520f), label = "mtpW0")
        val w1 by animateDpAsState(targets[1], if (reduceMotion) snap() else spring(0.75f, 520f), label = "mtpW1")
        val w2 by animateDpAsState(targets[2], if (reduceMotion) snap() else spring(0.75f, 520f), label = "mtpW2")
        val playRadius by animateDpAsState(
            targetValue = if (isPlaying && !isLoading) 20.dp else 36.dp,
            animationSpec = if (reduceMotion) snap() else spring(0.72f, 380f),
            label = "mtpPlayRad",
        )
        val playBg by animateColorAsState(
            targetValue = if (isLoading) scheme.surfaceContainerHighest else scheme.primary,
            animationSpec = if (reduceMotion) snap() else tween(200),
            label = "mtpPlayBg",
        )
        val playFg by animateColorAsState(
            targetValue = if (isLoading) scheme.onSurfaceVariant else scheme.onPrimary,
            animationSpec = if (reduceMotion) snap() else tween(200),
            label = "mtpPlayFg",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onPrevious,
                interactionSource = prevSource,
                shape = RoundedCornerShape(20.dp),
                color = scheme.surfaceContainerHigh,
                contentColor = scheme.onSurface,
                modifier = Modifier
                    .width(w0)
                    .height(height),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(34.dp))
                }
            }

            Surface(
                onClick = onPlayPause,
                interactionSource = playSource,
                shape = RoundedCornerShape(playRadius),
                color = playBg,
                contentColor = playFg,
                modifier = Modifier
                    .width(w1)
                    .height(height)
                    .testTag("player_play_pause_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val centerState = when {
                        isLoading -> 2
                        isPlaying -> 1
                        else -> 0
                    }
                    MaterialGlyphSwap(targetState = centerState) { state ->
                        when (state) {
                            2 -> MaterialScallopedLoadingIndicator(size = 32.dp, color = playFg)
                            1 -> Icon(Icons.Rounded.Pause, contentDescription = "Pause", modifier = Modifier.size(40.dp))
                            else -> Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", modifier = Modifier.size(40.dp))
                        }
                    }
                }
            }

            Surface(
                onClick = onNext,
                interactionSource = nextSource,
                shape = RoundedCornerShape(20.dp),
                color = scheme.surfaceContainerHigh,
                contentColor = scheme.onSurface,
                modifier = Modifier
                    .width(w2)
                    .height(height),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(34.dp))
                }
            }
        }
    }
}

@Composable
private fun MaterialExpressiveVolumeRow(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    var widthPx by remember { mutableFloatStateOf(0f) }
    var isHeld by remember { mutableStateOf(false) }
    val latestOnChange by rememberUpdatedState(onVolumeChange)
    val holdFactor by animateFloatAsState(
        targetValue = if (isHeld) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "volHold",
    )
    val frac = volume.coerceIn(0f, 1f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.VolumeDown,
            contentDescription = "Lower volume",
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .onSizeChanged { widthPx = it.width.toFloat() }
                .semantics {
                    contentDescription = "Volume ${(frac * 100).roundToInt()} percent"
                    progressBarRangeInfo = ProgressBarRangeInfo(frac, 0f..1f)
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { offset ->
                            isHeld = true
                            if (widthPx > 0f) latestOnChange((offset.x / widthPx).coerceIn(0f, 1f))
                            tryAwaitRelease()
                            isHeld = false
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isHeld = true
                            if (widthPx > 0f) latestOnChange((offset.x / widthPx).coerceIn(0f, 1f))
                        },
                        onDragEnd = { isHeld = false },
                        onDragCancel = { isHeld = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            if (widthPx > 0f) latestOnChange((change.position.x / widthPx).coerceIn(0f, 1f))
                        },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val cy = size.height * 0.5f
                val trackH = (5f + 4f * holdFactor).dp.toPx()
                val handleW = 4.dp.toPx()
                val handleH = (20f + 8f * holdFactor).dp.toPx()
                val gap = 6.dp.toPx()
                val hx = (frac * w).coerceIn(handleW * 0.5f, w - handleW * 0.5f)
                val activeEnd = (hx - handleW * 0.5f - gap).coerceAtLeast(0f)
                if (activeEnd > 2f) {
                    drawRoundRect(
                        color = scheme.primary,
                        topLeft = Offset(0f, cy - trackH * 0.5f),
                        size = Size(activeEnd, trackH),
                        cornerRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f),
                    )
                }
                val inactiveStart = (hx + handleW * 0.5f + gap).coerceAtMost(w)
                if (w - inactiveStart > 2f) {
                    drawRoundRect(
                        color = scheme.surfaceContainerHighest,
                        topLeft = Offset(inactiveStart, cy - trackH * 0.5f),
                        size = Size(w - inactiveStart, trackH),
                        cornerRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f),
                    )
                }
                drawRoundRect(
                    color = scheme.primary,
                    topLeft = Offset(hx - handleW * 0.5f, cy - handleH * 0.5f),
                    size = Size(handleW, handleH),
                    cornerRadius = CornerRadius(handleW * 0.5f, handleW * 0.5f),
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = "Higher volume",
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// Inline Synced Lyrics Panel (top blur/fade, floating circular options button, tap-to-restore)
// ──────────────────────────────────────────────────────────────────────────────

@Composable
private fun MaterialLyricsPanel(
    rawLyrics: String?,
    sourceLabel: String?,
    isLoading: Boolean,
    positionMs: Long,
    alignment: LyricsAlignment,
    textScale: Float,
    showRomanization: Boolean,
    controlsHidden: Boolean,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
    onInteraction: () -> Unit,
    onOpenOptions: () -> Unit,
    onRetryFetch: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val safeScale = textScale.coerceIn(0.75f, 1.50f)
    val lines = remember(rawLyrics) {
        val text = rawLyrics?.trim().orEmpty()
        if (text.isEmpty()) emptyList() else parseLrc(text)
    }
    val plainLines = remember(rawLyrics, lines) {
        if (lines.isNotEmpty()) emptyList()
        else rawLyrics?.lines()?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
    }

    if (lines.isEmpty() && plainLines.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { onInteraction() } },
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        color = scheme.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(32.dp),
                    )
                    Text(
                        text = "Searching lyrics…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MaterialEmptyState(
                        icon = Icons.Rounded.FormatQuote,
                        title = "No lyrics available",
                        message = "Add synced LRC metadata or enable online sources (Zarz-LRC, LRCLIB, LyricsPlus) in Settings → Lyrics.",
                    )
                    FilledTonalButton(onClick = onRetryFetch, shape = CircleShape) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Try again")
                    }
                }
            }
        }
        return
    }

    val activeIdx by remember(lines, positionMs) {
        derivedStateOf {
            if (lines.isEmpty()) -1
            else lines.indexOfLast { it.startTimeMs <= positionMs }.coerceAtLeast(0)
        }
    }
    var userScrolled by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            userScrolled = true
            onInteraction()
        }
    }
    LaunchedEffect(activeIdx, userScrolled) {
        if (!userScrolled && activeIdx >= 0 && lines.isNotEmpty()) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    val textAlign = when (alignment) {
        LyricsAlignment.START -> TextAlign.Start
        LyricsAlignment.CENTER -> TextAlign.Center
        LyricsAlignment.END -> TextAlign.End
    }

    val lyricsFadeMask = Modifier
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.14f to Color.Black,
                    0.84f to Color.Black,
                    1.00f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
        }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures { onInteraction() }
            },
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = topContentPadding, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .then(lyricsFadeMask),
        ) {
            if (lines.isNotEmpty()) {
                itemsIndexed(lines, key = { idx, line -> "${idx}_${line.startTimeMs}" }) { idx, line ->
                    MaterialLyricRow(
                        line = line,
                        isActive = idx == activeIdx,
                        isPast = idx < activeIdx,
                        positionMs = positionMs,
                        textAlign = textAlign,
                        textScale = safeScale,
                        showRomanization = showRomanization,
                        onClick = {
                            userScrolled = false
                            onSeek(line.startTimeMs)
                        },
                    )
                }
            } else {
                itemsIndexed(plainLines) { _, text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = (22f * safeScale).sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = (30f * safeScale).sp,
                        ),
                        color = scheme.onSurface.copy(alpha = 0.88f),
                        textAlign = textAlign,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onInteraction() },
                    )
                }
            }

            if (!sourceLabel.isNullOrBlank()) {
                item(key = "material_lyrics_source_credit") {
                    Text(
                        text = "Lyrics via $sourceLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                        textAlign = textAlign,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    )
                }
            }
        }

        // Floating 48dp circular tonal Lyrics Options button on right edge (strictly above compact player dock)
        AnimatedVisibility(
            visible = !controlsHidden,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 12.dp),
        ) {
            FilledTonalIconButton(
                onClick = {
                    onInteraction()
                    onOpenOptions()
                },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.surfaceContainerHighest.copy(alpha = 0.90f),
                    contentColor = scheme.onSurface,
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("lyrics_options_button"),
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = "Lyrics options", modifier = Modifier.size(22.dp))
            }
        }

        // Floating "Sync Lyrics" pill centered strictly above the compact dock with clearance for Options button
        if (lines.isNotEmpty() && userScrolled) {
            FilledTonalButton(
                onClick = {
                    userScrolled = false
                    onInteraction()
                    scope.launch {
                        if (activeIdx >= 0) listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                ),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 56.dp, end = 56.dp, bottom = 12.dp)
                    .testTag("lyrics_sync_button"),
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sync Lyrics", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Pure helper computing the exact bottom clearance of the expanded inline lyrics viewport
 * so the `Sync Lyrics` pill and `Lyrics Options` button never overlap the title, artist, or heart row.
 */
internal fun computeLyricsDockClearanceDp(
    controlsHidden: Boolean,
    measuredDockHeightDp: Float,
    extraGapDp: Float = 8f,
    fallbackDockHeightDp: Float = 368f,
): Float = when {
    controlsHidden -> 12f
    measuredDockHeightDp > 0f -> measuredDockHeightDp + extraGapDp
    else -> fallbackDockHeightDp
}

@Composable
private fun MaterialLyricRow(
    line: SyncedLyricLine,
    isActive: Boolean,
    isPast: Boolean,
    positionMs: Long,
    textAlign: TextAlign,
    textScale: Float,
    showRomanization: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val alpha by animateFloatAsState(
        targetValue = when {
            isActive -> 1f
            isPast -> 0.42f
            else -> 0.56f
        },
        animationSpec = tween(220),
        label = "matLyricAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.0f else 0.96f,
        animationSpec = tween(220),
        label = "matLyricScale",
    )

    val safeScale = textScale.coerceIn(0.75f, 1.50f)
    val displayText = if (isActive && line.words.isNotEmpty()) {
        buildAnnotatedString {
            line.words.forEach { w ->
                val sung = positionMs >= w.startTimeMs
                pushStyle(
                    SpanStyle(
                        color = if (sung) scheme.onSurface else scheme.onSurface.copy(alpha = 0.42f),
                        fontWeight = if (sung) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                )
                append(w.text)
                pop()
            }
        }
    } else {
        val rawLine = if (!showRomanization && line.text.contains(" / ")) {
            line.text.substringBefore(" / ").trim()
        } else {
            line.text
        }
        buildAnnotatedString { append(rawLine) }
    }

    Text(
        text = displayText,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontSize = (22f * safeScale).sp,
            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
            lineHeight = (30f * safeScale).sp,
        ),
        color = if (isActive) scheme.onSurface else scheme.onSurfaceVariant,
        textAlign = textAlign,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
    )
}

// ──────────────────────────────────────────────────────────────────────────────
// Queue Panel (retained helper for completeness)
// ──────────────────────────────────────────────────────────────────────────────

@Composable
private fun MaterialQueuePanel(
    queue: List<Track>,
    currentTrack: Track,
    lockedKeys: Set<String>,
    trackViewModel: TrackViewModel,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    var localQueue by remember { mutableStateOf(queue) }
    LaunchedEffect(queue) { localQueue = queue }

    val reorderState = rememberReorderableLazyListState(
        listState = listState,
        onMove = { from, to ->
            val f = from.index
            val t = to.index
            if (f in localQueue.indices && t in localQueue.indices && f != t) {
                val moved = localQueue.toMutableList()
                val item = moved.removeAt(f)
                moved.add(t, item)
                localQueue = moved
                trackViewModel.moveQueueItem(f, t)
            }
        },
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Up Next (${localQueue.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.primary,
            )
            if (localQueue.isNotEmpty()) {
                TextButton(onClick = { trackViewModel.clearQueue() }) {
                    Text("Clear", color = scheme.error)
                }
            }
        }

        if (localQueue.isEmpty()) {
            val libraryTracks by trackViewModel.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
            MaterialEmptyState(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = "Queue is empty",
                message = "Play songs or shuffle your library to fill Up Next.",
                actionLabel = if (libraryTracks.isNotEmpty()) "Shuffle Library" else null,
                onAction = if (libraryTracks.isNotEmpty()) {
                    { trackViewModel.playQueue(libraryTracks.shuffled(), 0) }
                } else null,
                modifier = Modifier.weight(1f),
            )
            return
        }

        LazyColumn(
            state = reorderState.listState,
            verticalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
            contentPadding = PaddingValues(bottom = 12.dp),
            modifier = Modifier
                .fillMaxSize()
                .reorderable(reorderState),
        ) {
            itemsIndexed(localQueue, key = { idx, t -> "${t.id}_$idx" }) { idx, item ->
                val lockKey = "${item.id}_$idx"
                val isLocked = lockedKeys.contains(lockKey)
                val isCurrent = item.id == currentTrack.id
                ReorderableItem(reorderState, key = lockKey) { isDragging ->
                    MaterialConnectedRow(
                        index = idx,
                        count = localQueue.size,
                        onSheet = true,
                        backgroundColor = if (isCurrent) scheme.primaryContainer.copy(alpha = 0.72f) else null,
                        onClick = { trackViewModel.playQueue(localQueue, idx) },
                        modifier = Modifier.graphicsLayer {
                            shadowElevation = if (isDragging) 12.dp.toPx() else 0f
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Reorder",
                                tint = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .size(28.dp)
                                    .padding(4.dp)
                                    .detectReorder(reorderState),
                            )
                            Spacer(Modifier.width(6.dp))
                            TrackCover(
                                coverUrl = item.coverUrl,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(MaterialTokens.radiusThumb)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isCurrent) scheme.onPrimaryContainer else scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.artist.ifBlank { "Local Audio" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { trackViewModel.toggleQueueItemLock(lockKey) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = if (isLocked) "Unlock" else "Lock",
                                    tint = if (isLocked) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                enabled = !isLocked,
                                onClick = { trackViewModel.removeFromQueueAt(idx) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove from queue",
                                    tint = scheme.onSurfaceVariant.copy(alpha = if (isLocked) 0.25f else 0.75f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
