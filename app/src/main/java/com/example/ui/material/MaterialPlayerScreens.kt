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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Track
import com.example.data.settings.LocalGeetSettings
import com.example.data.settings.LyricsAlignment
import com.example.ui.RepeatMode
import com.example.ui.SyncedLyricLine
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.parseLrc
import com.example.ui.player.PlayerMorphMath
import com.example.ui.player.PlayerSheetState
import com.example.ui.player.openSystemOutputSwitcher
import com.example.ui.rememberArtworkPalette
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.buildSeededMaterialColorScheme
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import kotlinx.coroutines.launch
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import kotlin.math.max
import kotlin.math.roundToInt

private enum class MatPlayerTab { Artwork, Lyrics, Queue }

/**
 * Pure Mornye Material 3 Expressive full-screen Now Playing experience modeled faithfully on
 * `material_player_layout.dart`, `material_player_backdrop.dart`, `expressive_seek_track.dart`,
 * `expressive_playback_transport.dart`, `player_lyrics.dart`, and `player_queue_sheet.dart`.
 *
 * ZERO imports of Pear*, Glass*, LiquidGlass, Ios*, SolarIcons, Hicon, or bounceClick.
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
    val positionMs by trackViewModel.playbackPositionMs.collectAsStateWithLifecycle(initialValue = 0L)
    val shuffle by trackViewModel.isShuffleEnabled.collectAsStateWithLifecycle(initialValue = false)
    val repeatMode by trackViewModel.repeatMode.collectAsStateWithLifecycle(initialValue = RepeatMode.OFF)
    val sleepMin by trackViewModel.sleepTimerMinutesLeft.collectAsStateWithLifecycle()
    val sleepEndOfSong by trackViewModel.sleepTimerEndOfSong.collectAsStateWithLifecycle()
    val outputName by trackViewModel.activeOutputDeviceName.collectAsStateWithLifecycle()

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

    val baseScheme = MaterialTheme.colorScheme
    val isDark = baseScheme.surface.luminance() < 0.5f
    val artPalette = rememberArtworkPalette(context, track.coverUrl, baseScheme.primary)
    val scheme = remember(useDynamicColors, artPalette.dominant, isDark, baseScheme) {
        if (useDynamicColors && track.coverUrl.isNotBlank() && artPalette.dominant != baseScheme.primary) {
            buildSeededMaterialColorScheme(artPalette.dominant, darkTheme = isDark)
        } else {
            baseScheme
        }
    }

    var inlineLyricsOpen by rememberSaveable { mutableStateOf(false) }
    var menuInitialPage by remember { mutableStateOf<SongMenuPage?>(null) }
    var showAudioInfo by remember { mutableStateOf(false) }
    var showAudioOutput by remember { mutableStateOf(false) }
    var showEqScreen by remember { mutableStateOf(false) }
    val upNextFold = remember { Animatable(0f) }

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
            onOpenLyrics = { inlineLyricsOpen = true },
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
            upNextFold.value > 0.25f -> scope.launch {
                if (reduceMotion) upNextFold.snapTo(0f)
                else upNextFold.animateTo(0f, spring(stiffness = 190f, dampingRatio = 0.88f))
            }
            inlineLyricsOpen -> inlineLyricsOpen = false
            else -> onCollapse()
        }
    }

    val parsedLyrics = remember(track.lyrics) {
        val raw = track.lyrics?.trim().orEmpty()
        if (raw.isEmpty()) emptyList() else parseLrc(raw)
    }
    val hasLyrics = !track.lyrics.isNullOrBlank()
    val activeLyricIndex = remember(parsedLyrics, positionMs) {
        if (parsedLyrics.isEmpty()) -1
        else parsedLyrics.indexOfLast { it.startTimeMs <= positionMs }.coerceAtLeast(0)
    }
    val currentLyricLine = if (activeLyricIndex in parsedLyrics.indices) parsedLyrics[activeLyricIndex] else null
    val nextLyricStartMs = if (activeLyricIndex >= 0 && activeLyricIndex + 1 in parsedLyrics.indices) {
        parsedLyrics[activeLyricIndex + 1].startTimeMs
    } else {
        track.durationMs.coerceAtLeast(positionMs + 3000L)
    }
    val lyricLineProgress = remember(currentLyricLine, positionMs, nextLyricStartMs) {
        if (currentLyricLine == null) 0f
        else {
            val span = (nextLyricStartMs - currentLyricLine.startTimeMs).coerceAtLeast(500L)
            ((positionMs - currentLyricLine.startTimeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
    }

    val qualityPill = remember(track.codec, track.mimeType, track.bitDepth, track.bitrate, track.sampleRate, track.localFilePath) {
        formatAudioQualityPill(track)
    }
    val safeDuration = track.durationMs.coerceAtLeast(1L)
    val progressFraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    // Scoped artwork-derived palette drives every surface, pill, wave, and button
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
                            // Swipe up folds smoothly into Up next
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
            // 1. FULL-BLEED ARTWORK (fills top edge-to-edge behind status bar; NO card box)
            //    Calibrated Mornye PlayerTitleShade ramp: leaves ~12% artwork visible behind title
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
                    // Full-bleed edge-to-edge artwork spanning upper ~64% of screen
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(520.dp),
                    ) {
                        TrackCover(
                            coverUrl = track.coverUrl,
                            contentDescription = "${track.title} album art",
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Subtle top status-bar scrim for crisp clock/icon contrast
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.52f),
                                        0.6f to Color.Black.copy(alpha = 0.18f),
                                        1f to Color.Transparent,
                                    ),
                                ),
                        )
                        // Exact Mornye PlayerTitleShade readability ramp (leaves ~12% cover visible -> alpha = 0.88)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        0.00f to Color.Transparent,
                                        0.34f to scheme.surface.copy(alpha = 0.42f),
                                        0.68f to scheme.surface.copy(alpha = 0.88f),
                                        1.00f to scheme.surface,
                                    ),
                                ),
                        )
                    }
                    // Solid surface continuation below artwork
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .height(340.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.18f to scheme.surface,
                                    1f to scheme.surface,
                                ),
                            ),
                    )
                } else {
                    // Blurred artwork wash behind Inline Expanded Lyrics
                    MaterialBlurredBackdrop(
                        imageData = track.coverUrl.takeIf { it.isNotBlank() },
                        surfaceColor = scheme.surface,
                        surfaceTintAlpha = if (isDark) 0.78f else 0.84f,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // 2. Main vertical chrome (top bar + lyrics viewport/spacer + persistent live compact dock)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp)
                    .graphicsLayer { alpha = chromeAlpha * playerAlpha },
            ) {
                // Header: chevron-down | SleepTimerPill | 3-dots menu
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
                        modifier = Modifier.size(MaterialTokens.minTouchTarget),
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

                // Upper stage: either clear space showcasing full-bleed cover OR Inline Expanded Lyrics
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    AnimatedContent(
                        targetState = inlineLyricsOpen,
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                        label = "playerInlineLyrics",
                    ) { expanded ->
                        if (expanded) {
                            MaterialLyricsPanel(
                                rawLyrics = track.lyrics,
                                positionMs = positionMs,
                                isPlaying = isPlaying,
                                alignment = geetSettings.lyricsAlignment,
                                onSeek = { trackViewModel.seekToMs(it) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Spacer(Modifier.fillMaxSize())
                        }
                    }
                }

                // Title + Artist + Favorite + inline word-level live lyric preview (> chevron)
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
                            modifier = if (onGoToArtist != null && track.artist.isNotBlank()) {
                                Modifier.clickable { onCollapse(); onGoToArtist(track.artist) }
                            } else Modifier,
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
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (track.isFavorite) "Remove from favorites" else "Favorite",
                        )
                    }
                }

                // Interactive single-line synced lyric preview with word-level bright/dim illumination
                if (!inlineLyricsOpen && (currentLyricLine != null || hasLyrics)) {
                    val previewText = currentLyricLine?.text?.takeIf { it.isNotBlank() }
                        ?: track.lyrics?.lineSequence()?.firstOrNull { it.isNotBlank() }.orEmpty()
                    if (previewText.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            onClick = { inlineLyricsOpen = true },
                            shape = RoundedCornerShape(14.dp),
                            color = scheme.surfaceContainerHigh.copy(alpha = 0.56f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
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
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = "Expand lyrics",
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Wavy seek track + flanking timestamps + centered tappable format pill -> Audio Info sheet
                MaterialWavyProgressWithQualityPill(
                    positionMs = positionMs,
                    durationMs = track.durationMs,
                    isPlaying = isPlaying,
                    qualityPill = qualityPill,
                    onQualityClick = { showAudioInfo = true },
                    onSeek = { trackViewModel.seekToMs(it) },
                )

                Spacer(Modifier.height(10.dp))

                // Edge-to-edge 3-button transport row (tonal Prev, morphing squircle/pill Play/Pause, tonal Next)
                MaterialTransportRow(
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

                // Inline Expressive volume slider (toggleable from Song menu -> Hide volume)
                if (!geetSettings.hidePlayerVolumeBar) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeDown,
                            contentDescription = "Lower volume",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        MaterialStandardSlider(
                            value = volume,
                            onValueChange = { v ->
                                volume = v
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (v * maxVol).roundToInt(), 0)
                            },
                            contentDescriptionLabel = "Volume",
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Higher volume",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Bottom action row: Lyrics | Queue (folds into Up next)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MatFooterTogglePill(
                        icon = Icons.Rounded.FormatQuote,
                        label = "Lyrics",
                        active = inlineLyricsOpen,
                        dimmed = !hasLyrics,
                        testTag = "player_lyrics_button",
                    ) {
                        inlineLyricsOpen = !inlineLyricsOpen
                    }
                    MatFooterTogglePill(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = "Up next",
                        active = upNextFold.value > 0.5f,
                        testTag = "player_queue_button",
                    ) {
                        scope.launch {
                            if (reduceMotion) upNextFold.snapTo(1f)
                            else upNextFold.animateTo(1f, spring(stiffness = 190f, dampingRatio = 0.85f))
                        }
                    }
                }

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

            // 3. Fold-in Up next overlay (rendered only while folding or open)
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
                color = scheme.surfaceContainerHigh.copy(alpha = 0.82f),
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

@Composable
private fun MatCompactTrackBanner(track: Track, onFavorite: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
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
private fun MaterialWavyProgressSection(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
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
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatMaterialMs(shownMs),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurfaceVariant,
            )
            Text(
                text = formatMaterialMs(durationMs),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MaterialTransportRow(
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
                val side = max(48f, resting[0].value * avail.value / baseSum.value).dp
                listOf(side, max(48f, avail.value - side.value * 2f).dp, side)
            } else resting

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
            } else baseWidths

            val w0 by animateDpAsState(targets[0], if (reduceMotion) snap() else spring(0.75f, 520f), label = "mtpW0")
            val w1 by animateDpAsState(targets[1], if (reduceMotion) snap() else spring(0.75f, 520f), label = "mtpW1")
            val w2 by animateDpAsState(targets[2], if (reduceMotion) snap() else spring(0.75f, 520f), label = "mtpW2")
            val playRadius by animateDpAsState(
                targetValue = if (isPlaying) 22.dp else 36.dp,
                animationSpec = if (reduceMotion) snap() else spring(0.72f, 380f),
                label = "mtpPlayRad",
            )

            Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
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
                    modifier = Modifier.width(w1).height(height).testTag("player_play_pause_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                            label = "mtpPlayIcon",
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
private fun MatFooterTogglePill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    dimmed: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (active) scheme.secondaryContainer else Color.Transparent, tween(180), label = "mftBg")
    val fg by animateColorAsState(
        when {
            active -> scheme.onSecondaryContainer
            dimmed -> scheme.onSurfaceVariant.copy(alpha = 0.45f)
            else -> scheme.onSurfaceVariant
        },
        tween(180),
        label = "mftFg",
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

// ──────────────────────────────────────────────────────────────────────────────
// Pure Material Lyrics Panel (karaoke sweep, alignment, bottom-padded Sync pill)
// ──────────────────────────────────────────────────────────────────────────────

@Composable
private fun MaterialLyricsPanel(
    rawLyrics: String?,
    positionMs: Long,
    isPlaying: Boolean,
    alignment: LyricsAlignment,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val lines = remember(rawLyrics) {
        val text = rawLyrics?.trim().orEmpty()
        if (text.isEmpty()) emptyList() else parseLrc(text)
    }
    val plainLines = remember(rawLyrics, lines) {
        if (lines.isNotEmpty()) emptyList()
        else rawLyrics?.lines()?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
    }

    if (lines.isEmpty() && plainLines.isEmpty()) {
        MaterialEmptyState(
            icon = Icons.Rounded.FormatQuote,
            title = "No lyrics available",
            message = "Add synced LRC or plain lyrics to this audio file's metadata to follow along.",
            modifier = modifier,
        )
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
        if (listState.isScrollInProgress) userScrolled = true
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

    Box(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 18.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (lines.isNotEmpty()) {
                itemsIndexed(lines, key = { idx, line -> "${idx}_${line.startTimeMs}" }) { idx, line ->
                    MaterialLyricRow(
                        line = line,
                        isActive = idx == activeIdx,
                        isPast = idx < activeIdx,
                        positionMs = positionMs,
                        textAlign = textAlign,
                        onClick = {
                            userScrolled = false
                            onSeek(line.startTimeMs)
                        },
                    )
                }
            } else {
                itemsIndexed(plainLines) { idx, text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 32.sp,
                        ),
                        color = scheme.onSurface.copy(alpha = 0.88f),
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Bottom fade gradient so floating "Sync Lyrics" pill never obscures active text
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(72.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, scheme.surface.copy(alpha = 0.86f))
                    )
                ),
        )

        if (lines.isNotEmpty() && userScrolled) {
            FilledTonalButton(
                onClick = {
                    userScrolled = false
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
                    .padding(bottom = 12.dp),
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sync Lyrics")
            }
        }
    }
}

@Composable
private fun MaterialLyricRow(
    line: SyncedLyricLine,
    isActive: Boolean,
    isPast: Boolean,
    positionMs: Long,
    textAlign: TextAlign,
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

    val displayText = if (isActive && line.words.isNotEmpty()) {
        buildAnnotatedString {
            line.words.forEach { w ->
                val sung = positionMs >= w.startTimeMs
                pushStyle(
                    SpanStyle(
                        color = if (sung) scheme.onSurface else scheme.onSurface.copy(alpha = 0.42f),
                        fontWeight = if (sung) FontWeight.Bold else FontWeight.SemiBold,
                    )
                )
                append(w.text)
                pop()
            }
        }
    } else {
        buildAnnotatedString { append(line.text) }
    }

    Text(
        text = displayText,
        style = MaterialTheme.typography.headlineSmall.copy(
            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
            lineHeight = 32.sp,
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
// Pure Material Queue Panel (connected rows, drag reorder, lock, remove, clear)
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
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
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
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(MaterialTokens.radiusThumb)),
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
