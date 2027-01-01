package com.example.ui.material

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.Track
import com.example.data.settings.GeetSettingsRepository
import com.example.data.settings.LocalGeetSettings
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.materialGroupColor
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SongMenuPage {
    MAIN,
    GAIN,
    DETAILS,
    TEMPO,
    SLEEP_TIMER,
    ADD_TO_PLAYLIST,
    LYRICS_SETTINGS,
}

/**
 * Unified multi-page Mornye "Menus with a Face" Song Menu Sheet (`song_menu_sheet.dart` +
 * `sheet_pages.dart` + `playback_gain_sheet.dart` + `playback_tempo_sheet.dart` + `sleep_timer_sheet.dart`).
 *
 * Sub-pages slide smoothly INSIDE the exact same modal bottom sheet with `<-` back arrow
 * and a `36.dp` mini track cover thumbnail top-right — never dismissing to spawn a separate AlertDialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialSongMenuSheet(
    track: Track,
    trackViewModel: TrackViewModel,
    onDismiss: () -> Unit,
    initialPage: SongMenuPage = SongMenuPage.MAIN,
    onOpenEqualizer: (() -> Unit)? = null,
    onOpenUpNext: (() -> Unit)? = null,
    onOpenLyrics: (() -> Unit)? = null,
    onGoToAlbum: ((String) -> Unit)? = null,
    onGoToArtist: ((String) -> Unit)? = null,
    onRemoveFromQueue: (() -> Unit)? = null,
    onDeleteTrack: ((Track) -> Unit)? = null,
    deleteActionLabel: String = "Delete Track",
    isLocked: Boolean? = null,
    onToggleLock: (() -> Unit)? = null,
    showSpeedDial: Boolean = true,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val settings = LocalGeetSettings.current
    val settingsRepo = remember(context) { GeetSettingsRepository.getInstance(context) }

    val favoriteTracks by trackViewModel.favoriteTracks.collectAsStateWithLifecycle()
    val liveFavorite = favoriteTracks.any { it.id == track.id }
    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
    val animSpeed = com.example.ui.utils.LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val sleepMin by trackViewModel.sleepTimerMinutesLeft.collectAsStateWithLifecycle()
    val sleepStopsAt by trackViewModel.sleepTimerStopsAtMs.collectAsStateWithLifecycle()
    val sleepEndOfSong by trackViewModel.sleepTimerEndOfSong.collectAsStateWithLifecycle()
    val speed by trackViewModel.playbackSpeed.collectAsStateWithLifecycle()
    val gainDb by trackViewModel.playbackGainDb.collectAsStateWithLifecycle()
    val eqState by trackViewModel.equalizerState.collectAsStateWithLifecycle()
    val queue by trackViewModel.queue.collectAsStateWithLifecycle()

    val pageStack = remember { mutableStateListOf(initialPage) }
    val activePage = pageStack.lastOrNull() ?: SongMenuPage.MAIN
    var goingForward by remember { mutableStateOf(true) }
    var showFullCover by remember { mutableStateOf(false) }

    fun pushPage(page: SongMenuPage) {
        goingForward = true
        pageStack.add(page)
    }

    fun popPage() {
        if (pageStack.size > 1) {
            goingForward = false
            pageStack.removeAt(pageStack.lastIndex)
        } else {
            onDismiss()
        }
    }

    androidx.activity.compose.BackHandler(enabled = pageStack.size > 1) {
        popPage()
    }

    if (showFullCover) {
        FullScreenCoverViewerDialog(
            track = track,
            onDismiss = { showFullCover = false },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = MaterialTokens.radiusSheet, topEnd = MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerHigh,
        dragHandle = { BottomSheetDefaults.DragHandle(color = scheme.onSurfaceVariant.copy(alpha = 0.4f)) },
    ) {
        AnimatedContent(
            targetState = activePage,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(androidx.compose.animation.core.snap()) togetherWith fadeOut(androidx.compose.animation.core.snap())
                } else {
                    val dur = (220f / animSpeed).toInt().coerceAtLeast(80)
                    val spec = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(dur)
                    val fSpec = androidx.compose.animation.core.tween<Float>(dur)
                    if (goingForward) {
                        (slideInHorizontally(spec) { it / 3 } + fadeIn(fSpec)) togetherWith (slideOutHorizontally(spec) { -it / 3 } + fadeOut(fSpec))
                    } else {
                        (slideInHorizontally(spec) { -it / 3 } + fadeIn(fSpec)) togetherWith (slideOutHorizontally(spec) { it / 3 } + fadeOut(fSpec))
                    }
                }
            },
            label = "songMenuInSheetNav",
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (page == SongMenuPage.MAIN) {
                    // Header: 48dp artwork + title + artist + quality subtitle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        TrackCover(
                            coverUrl = track.coverUrl,
                            contentDescription = track.title,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track.artist.ifBlank { "Unknown artist" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = formatAudioQualityPill(track),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // 4-tile connected quick-action row (Love, Playlist, Lyrics, Share)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
                    ) {
                        QuickMenuTile(
                            icon = if (liveFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            label = if (liveFavorite) "Loved" else "Love",
                            selected = liveFavorite,
                            index = 0,
                            count = 4,
                            onClick = { trackViewModel.toggleFavorite(track) },
                            modifier = Modifier.weight(1f),
                        )
                        QuickMenuTile(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            label = "Playlist",
                            selected = false,
                            index = 1,
                            count = 4,
                            onClick = { pushPage(SongMenuPage.ADD_TO_PLAYLIST) },
                            modifier = Modifier.weight(1f),
                        )
                        QuickMenuTile(
                            icon = Icons.Rounded.FormatQuote,
                            label = "Lyrics",
                            selected = false,
                            index = 2,
                            count = 4,
                            onClick = {
                                if (onOpenLyrics != null) {
                                    onDismiss()
                                    onOpenLyrics()
                                } else {
                                    val snippet = track.lyrics?.lineSequence()?.take(4)?.joinToString("\n")?.ifBlank { null }
                                    if (snippet != null) {
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "$snippet\n— ${track.title} · ${track.artist}")
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(send, "Share lyrics")) }
                                    } else {
                                        Toast.makeText(context, "No lyrics saved for this song", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        QuickMenuTile(
                            icon = Icons.Rounded.Share,
                            label = "Share",
                            selected = false,
                            index = 3,
                            count = 4,
                            onClick = {
                                onDismiss()
                                trackViewModel.shareTrack(context, track)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // 2-column grid of rounded tonal status cards (Up next, Sleep timer, Equalizer, Speed & pitch, Gain)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MenuStatusCard(
                                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                title = "Up next",
                                value = if (queue.isEmpty()) "Play next" else "${queue.size} in queue",
                                active = false,
                                onClick = {
                                    if (onOpenUpNext != null) {
                                        onDismiss()
                                        onOpenUpNext()
                                    } else {
                                        trackViewModel.enqueueNext(track)
                                        Toast.makeText(context, "Playing next", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            MenuStatusCard(
                                icon = Icons.Rounded.Timer,
                                title = "Sleep timer",
                                value = when {
                                    sleepEndOfSong -> "End of song"
                                    sleepMin != null && sleepMin!! > 0 -> "$sleepMin min"
                                    else -> "Off"
                                },
                                active = sleepEndOfSong || (sleepMin != null && sleepMin!! > 0),
                                onClick = { pushPage(SongMenuPage.SLEEP_TIMER) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MenuStatusCard(
                                icon = Icons.Rounded.Equalizer,
                                title = "Equalizer",
                                value = if (eqState.isEnabled) eqState.preset else "Off",
                                active = eqState.isEnabled,
                                enabled = onOpenEqualizer != null,
                                onClick = {
                                    onOpenEqualizer?.let { cb ->
                                        onDismiss()
                                        cb()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            MenuStatusCard(
                                icon = Icons.Rounded.Speed,
                                title = "Speed & pitch",
                                value = formatSpeedLabel(speed),
                                active = abs(speed - 1f) > 0.01f,
                                onClick = { pushPage(SongMenuPage.TEMPO) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MenuStatusCard(
                                icon = Icons.Rounded.GraphicEq,
                                title = "Gain",
                                value = formatSignedDb(gainDb),
                                active = abs(gainDb) > 0.05f,
                                onClick = { pushPage(SongMenuPage.GAIN) },
                                modifier = Modifier.weight(1f),
                            )
                            MenuStatusCard(
                                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                title = "Play last",
                                value = "Add to end",
                                active = false,
                                onClick = {
                                    trackViewModel.enqueue(track)
                                    Toast.makeText(context, "Added to end of queue", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Connected action rows
                    val actions = buildList<Triple<ImageVector, String, () -> Unit>> {
                        if (showSpeedDial) {
                            add(
                                Triple(
                                    Icons.Rounded.PushPin,
                                    if (track.isPinned) "Remove from quick play" else "Pin to quick play",
                                ) {
                                    trackViewModel.toggleSpeedDial(track)
                                    onDismiss()
                                },
                            )
                        }
                        if (onGoToAlbum != null && track.album.isNotBlank()) {
                            add(Triple(Icons.Rounded.Album, "Go to Album") {
                                onDismiss()
                                onGoToAlbum(track.album)
                            })
                        }
                        if (onGoToArtist != null && track.artist.isNotBlank()) {
                            add(Triple(Icons.Rounded.Person, "Go to Artist") {
                                onDismiss()
                                onGoToArtist(track.artist)
                            })
                        }
                        add(Triple(Icons.Rounded.Info, "Details") { pushPage(SongMenuPage.DETAILS) })
                        if (track.coverUrl.isNotBlank()) {
                            add(Triple(Icons.Rounded.Image, "View cover") { showFullCover = true })
                        }
                        if (currentTrack?.id == track.id) {
                            add(
                                Triple(
                                    if (settings.hidePlayerVolumeBar) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    if (settings.hidePlayerVolumeBar) "Show volume" else "Hide volume",
                                ) {
                                    settingsRepo.setHidePlayerVolumeBar(!settings.hidePlayerVolumeBar)
                                },
                            )
                        }
                        add(Triple(Icons.AutoMirrored.Rounded.OpenInNew, "Open in external player") {
                            openInExternalPlayer(context, track)
                            onDismiss()
                        })
                        if (isLocked != null && onToggleLock != null) {
                            add(
                                Triple(
                                    if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                    if (isLocked) "Unlock in queue" else "Lock in queue",
                                ) {
                                    onToggleLock()
                                    onDismiss()
                                },
                            )
                        }
                        if (onRemoveFromQueue != null) {
                            add(Triple(Icons.Rounded.RemoveCircleOutline, "Remove from queue") {
                                onRemoveFromQueue()
                                onDismiss()
                            })
                        }
                    }

                    MaterialConnectedGroup {
                        actions.forEachIndexed { idx, (icon, label, action) ->
                            val trailingChevron = label == "Details" || label == "Go to Album" || label == "Go to Artist"
                            MaterialListActionRow(
                                title = label,
                                icon = icon,
                                showChevron = trailingChevron,
                                onSheet = true,
                                index = idx,
                                count = actions.size,
                                onClick = action,
                            )
                        }
                    }

                    if (onDeleteTrack != null) {
                        MaterialConnectedGroup {
                            MaterialListActionRow(
                                title = deleteActionLabel,
                                icon = Icons.Rounded.DeleteOutline,
                                isDestructive = true,
                                showChevron = false,
                                onSheet = true,
                                index = 0,
                                count = 1,
                                onClick = {
                                    onDeleteTrack(track)
                                    onDismiss()
                                },
                            )
                        }
                    }
                } else {
                    // Sub-page header with <- back arrow + title + mini 36dp artwork thumbnail top-right
                    val pageTitle = when (page) {
                        SongMenuPage.GAIN -> "Gain"
                        SongMenuPage.DETAILS -> "Details"
                        SongMenuPage.TEMPO -> "Speed & pitch"
                        SongMenuPage.SLEEP_TIMER -> "Sleep timer"
                        SongMenuPage.ADD_TO_PLAYLIST -> "Add to playlist"
                        SongMenuPage.LYRICS_SETTINGS -> "Lyrics options"
                        SongMenuPage.MAIN -> ""
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = ::popPage,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHighest,
                                contentColor = scheme.onSurface,
                            ),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = pageTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        TrackCover(
                            coverUrl = track.coverUrl,
                            contentDescription = track.title,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    }

                    when (page) {
                        SongMenuPage.GAIN -> GainSubPage(trackViewModel = trackViewModel)
                        SongMenuPage.DETAILS -> DetailsSubPage(track = track)
                        SongMenuPage.TEMPO -> TempoPitchSubPage(trackViewModel = trackViewModel)
                        SongMenuPage.SLEEP_TIMER -> MaterialSleepTimerContent(
                            minutesLeft = sleepMin,
                            stopsAtMs = sleepStopsAt,
                            endOfSongActive = sleepEndOfSong,
                            onStartMinutes = { trackViewModel.startSleepTimer(it) },
                            onStartEndOfSong = { trackViewModel.startSleepTimerEndOfSong() },
                            onCancel = { trackViewModel.cancelSleepTimer() },
                        )
                        SongMenuPage.ADD_TO_PLAYLIST -> AddToPlaylistSubPage(
                            track = track,
                            trackViewModel = trackViewModel,
                            onDone = ::popPage,
                        )
                        SongMenuPage.LYRICS_SETTINGS -> LyricsSettingsSubPage()
                        SongMenuPage.MAIN -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickMenuTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = when (index) {
        0 -> RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp)
        count - 1 -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp)
        else -> RoundedCornerShape(6.dp)
    }
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) scheme.primaryContainer else materialGroupColor(scheme, onSheet = true),
        modifier = modifier.heightIn(min = 66.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) scheme.primary else scheme.onSurface,
                modifier = Modifier.size(21.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MenuStatusCard(
    icon: ImageVector,
    title: String,
    value: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = if (active) scheme.primaryContainer else materialGroupColor(scheme, onSheet = true),
        modifier = modifier
            .heightIn(min = 66.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.55f },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (active) scheme.primary else scheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) scheme.onPrimary else scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (active) scheme.onPrimaryContainer else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun GainSubPage(trackViewModel: TrackViewModel) {
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val gainDb by trackViewModel.playbackGainDb.collectAsStateWithLifecycle()
    val rememberForSong by trackViewModel.rememberGainForSong.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MaterialConnectedGroup {
            MaterialConnectedRow(index = 0, count = 1, onSheet = true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Remember for this song", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                        Text("Save gain offset per track", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = rememberForSong,
                        onCheckedChange = { trackViewModel.setRememberGainForSong(it) },
                        thumbContent = if (rememberForSong) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        colors = SwitchDefaults.colors(checkedThumbColor = scheme.onPrimary, checkedTrackColor = scheme.primary),
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = materialGroupColor(scheme, onSheet = true),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Output gain", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSurface)
                    Surface(shape = CircleShape, color = scheme.primaryContainer) {
                        Text(
                            text = formatSignedDb(gainDb),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
                Slider(
                    value = gainDb,
                    onValueChange = { raw ->
                        val stepped = raw.roundToInt().toFloat()
                        if (stepped != gainDb) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        trackViewModel.setPlaybackGainDb(stepped)
                    },
                    valueRange = -12f..12f,
                    steps = 23,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary,
                        inactiveTrackColor = scheme.surfaceContainerHighest,
                    ),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("−12 dB", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    Text("0 dB", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    Text("+12 dB", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
                if (gainDb >= 6f) {
                    Text(
                        text = "High boost may clip loud recordings on headphones or speakers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Surface(
                        onClick = { trackViewModel.setPlaybackGainDb(0f) },
                        shape = CircleShape,
                        color = scheme.surfaceContainerHighest,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = scheme.onSurface)
                            Text("Reset", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailsSubPage(track: Track) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    fun copy(label: String, value: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "Copied $label", Toast.LENGTH_SHORT).show()
    }
    val fileSize by androidx.compose.runtime.produceState(
        initialValue = "Unknown",
        track.localFilePath,
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val f = File(track.localFilePath)
                if (f.exists()) String.format(Locale.US, "%.2f MB", f.length() / (1024.0 * 1024.0)) else "Unknown"
            }.getOrDefault("Unknown")
        }
    }

    val metadataRows = listOf(
        "Title" to track.title,
        "Artist" to track.artist.ifBlank { "Unknown" },
        "Album" to track.album.ifBlank { "Unknown" },
        "Genre" to track.genre.ifBlank { "Unknown" },
        "Duration" to formatMaterialMs(track.durationMs),
    )
    val fileRows = listOf(
        "Quality" to formatAudioQualityPill(track),
        "MIME" to (track.mimeType?.ifBlank { "—" } ?: "—"),
        "File size" to fileSize,
        "Path" to track.localFilePath,
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Tap any row to copy",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
        MaterialConnectedGroup(title = "Metadata") {
            metadataRows.forEachIndexed { idx, (label, value) ->
                MaterialConnectedRow(index = idx, count = metadataRows.size, onSheet = true, onClick = { copy(label, value) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            value,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
        }
        MaterialConnectedGroup(title = "File") {
            fileRows.forEachIndexed { idx, (label, value) ->
                MaterialConnectedRow(index = idx, count = fileRows.size, onSheet = true, onClick = { copy(label, value) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            value,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TempoPitchSubPage(trackViewModel: TrackViewModel) {
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val speed by trackViewModel.playbackSpeed.collectAsStateWithLifecycle()
    val pitchSemi by trackViewModel.playbackPitchSemitones.collectAsStateWithLifecycle()
    val keepPitch by trackViewModel.keepPitch.collectAsStateWithLifecycle()
    val rememberTempo by trackViewModel.rememberTempoForSong.collectAsStateWithLifecycle()
    val baseBpm by trackViewModel.songBpm.collectAsStateWithLifecycle()

    val tapTimes = remember { mutableStateListOf<Long>() }
    val targetBpm = baseBpm?.let { (it * speed).roundToInt() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Remember for this song
        MaterialConnectedGroup {
            MaterialConnectedRow(index = 0, count = 1, onSheet = true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Remember for this song", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                        Text("Keep custom speed & pitch per track", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = rememberTempo,
                        onCheckedChange = { trackViewModel.setRememberTempoForSong(it) },
                        thumbContent = if (rememberTempo) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        colors = SwitchDefaults.colors(checkedThumbColor = scheme.onPrimary, checkedTrackColor = scheme.primary),
                    )
                }
            }
        }

        // Speed slider + 4 quick presets
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = materialGroupColor(scheme, onSheet = true),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Speed", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSurface)
                    Surface(shape = CircleShape, color = scheme.primaryContainer) {
                        Text(
                            formatSpeedLabel(speed),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
                Slider(
                    value = speed,
                    onValueChange = { raw ->
                        val snapped = ((raw / 0.05f).roundToInt() * 0.05f).coerceIn(0.5f, 2.0f)
                        if (abs(snapped - speed) >= 0.04f) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        trackViewModel.setPlaybackSpeed(snapped)
                    },
                    valueRange = 0.5f..2.0f,
                    steps = 29,
                    colors = SliderDefaults.colors(thumbColor = scheme.primary, activeTrackColor = scheme.primary, inactiveTrackColor = scheme.surfaceContainerHighest),
                )
                val quickSpeeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap)) {
                    quickSpeeds.forEachIndexed { idx, preset ->
                        val active = abs(speed - preset) < 0.02f
                        val shape = when {
                            active -> CircleShape
                            idx == 0 -> RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                            idx == quickSpeeds.lastIndex -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp)
                            else -> RoundedCornerShape(6.dp)
                        }
                        Surface(
                            onClick = { trackViewModel.setPlaybackSpeed(preset) },
                            shape = shape,
                            color = if (active) scheme.primary else scheme.surfaceContainerHighest,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    formatSpeedLabel(preset),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (active) scheme.onPrimary else scheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tempo / BPM card (coupled with speed + Tap the beat + ÷2 + ×2)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = materialGroupColor(scheme, onSheet = true),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tempo (BPM)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSurface)
                        Text(
                            text = if (baseBpm != null) "This song is $baseBpm BPM" else "Tap the beat to measure BPM",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalIconButton(
                            onClick = {
                                val b = baseBpm ?: return@FilledTonalIconButton
                                val nextTarget = ((targetBpm ?: b) - 1).coerceIn(40, 260)
                                trackViewModel.setPlaybackSpeed((nextTarget.toFloat() / b).coerceIn(0.5f, 2.0f))
                            },
                            enabled = baseBpm != null,
                            modifier = Modifier.size(34.dp),
                        ) { Icon(Icons.Rounded.Remove, contentDescription = "Slower", modifier = Modifier.size(18.dp)) }
                        Text(
                            text = targetBpm?.toString() ?: "—",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                        )
                        FilledTonalIconButton(
                            onClick = {
                                val b = baseBpm ?: return@FilledTonalIconButton
                                val nextTarget = ((targetBpm ?: b) + 1).coerceIn(40, 260)
                                trackViewModel.setPlaybackSpeed((nextTarget.toFloat() / b).coerceIn(0.5f, 2.0f))
                            },
                            enabled = baseBpm != null,
                            modifier = Modifier.size(34.dp),
                        ) { Icon(Icons.Rounded.Add, contentDescription = "Faster", modifier = Modifier.size(18.dp)) }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap)) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val now = android.os.SystemClock.elapsedRealtime()
                            if (tapTimes.isNotEmpty() && now - tapTimes.last() > 2200L) tapTimes.clear()
                            tapTimes.add(now)
                            if (tapTimes.size > 6) tapTimes.removeAt(0)
                            if (tapTimes.size >= 3) {
                                val intervals = tapTimes.zipWithNext { a, b -> b - a }.filter { it in 200L..1600L }
                                if (intervals.isNotEmpty()) {
                                    val avgMs = intervals.average()
                                    val tappedBpm = (60_000.0 / avgMs).roundToInt()
                                    val baseMeasured = (tappedBpm / speed).roundToInt().coerceIn(40, 260)
                                    trackViewModel.setSongBpm(baseMeasured)
                                }
                            }
                        },
                        shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                        color = scheme.surfaceContainerHighest,
                        modifier = Modifier
                            .weight(2f)
                            .height(40.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp), tint = scheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (tapTimes.size in 1..2) "Keep tapping…" else "Tap the beat",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = scheme.onSurface,
                            )
                        }
                    }
                    Surface(
                        onClick = { baseBpm?.let { trackViewModel.setSongBpm((it / 2).coerceIn(40, 260)) } },
                        enabled = baseBpm != null && baseBpm!! >= 80,
                        shape = RoundedCornerShape(6.dp),
                        color = scheme.surfaceContainerHighest,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                    ) { Box(contentAlignment = Alignment.Center) { Text("÷2", fontWeight = FontWeight.Bold) } }
                    Surface(
                        onClick = { baseBpm?.let { trackViewModel.setSongBpm((it * 2).coerceIn(40, 260)) } },
                        enabled = baseBpm != null && baseBpm!! <= 130,
                        shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp),
                        color = scheme.surfaceContainerHighest,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                    ) { Box(contentAlignment = Alignment.Center) { Text("×2", fontWeight = FontWeight.Bold) } }
                }
            }
        }

        // Pitch + Keep pitch switch
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = materialGroupColor(scheme, onSheet = true),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Keep pitch", style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
                    Switch(
                        checked = keepPitch,
                        onCheckedChange = { trackViewModel.setKeepPitch(it) },
                        thumbContent = if (keepPitch) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        colors = SwitchDefaults.colors(checkedThumbColor = scheme.onPrimary, checkedTrackColor = scheme.primary),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Pitch shift", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSurface)
                    Text(formatSignedSemitones(pitchSemi), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = scheme.primary)
                }
                Slider(
                    value = pitchSemi,
                    onValueChange = { raw ->
                        val stepped = raw.roundToInt().toFloat()
                        if (stepped != pitchSemi) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        trackViewModel.setPlaybackPitchSemitones(stepped)
                    },
                    valueRange = -12f..12f,
                    steps = 23,
                    colors = SliderDefaults.colors(thumbColor = scheme.primary, activeTrackColor = scheme.primary, inactiveTrackColor = scheme.surfaceContainerHighest),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Surface(
                        onClick = {
                            trackViewModel.setPlaybackSpeed(1f)
                            trackViewModel.setPlaybackPitchSemitones(0f)
                            trackViewModel.setKeepPitch(true)
                        },
                        shape = CircleShape,
                        color = scheme.surfaceContainerHighest,
                    ) {
                        Text("Reset", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AddToPlaylistSubPage(
    track: Track,
    trackViewModel: TrackViewModel,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme

    if (playlists.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(MaterialTokens.radiusCard),
            color = materialGroupColor(scheme, onSheet = true),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No playlists yet", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text("Create one from the Playlists tab.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }
    } else {
        MaterialConnectedGroup {
            playlists.forEachIndexed { idx, playlist ->
                MaterialListActionRow(
                    title = playlist.name,
                    subtitle = "Tap to add this song",
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    showChevron = false,
                    onSheet = true,
                    index = idx,
                    count = playlists.size,
                    onClick = {
                        trackViewModel.addTrackToPlaylist(playlist.id, track.id)
                        Toast.makeText(context, "Added to ${playlist.name}", Toast.LENGTH_SHORT).show()
                        onDone()
                    },
                )
            }
        }
    }
}

@Composable
private fun FullScreenCoverViewerDialog(
    track: Track,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            val viewW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val viewH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(viewW, viewH) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            if (nextScale > 1.02f) {
                                val maxX = (viewW * (nextScale - 1f)) * 0.5f
                                val maxY = (viewH * (nextScale - 1f)) * 0.5f
                                offset = Offset(
                                    x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + pan.y).coerceIn(-maxY, maxY),
                                )
                            } else {
                                offset = Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = track.coverUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                )
                FilledTonalIconButton(
                    onClick = onDismiss,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 12.dp, end = 20.dp),
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close cover viewer")
                }
            }
        }
    }
}

private fun openInExternalPlayer(context: Context, track: Track) {
    runCatching {
        val file = File(track.localFilePath)
        val uri = if (file.exists()) {
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrElse { Uri.fromFile(file) }
        } else {
            Uri.parse(track.sourceUri)
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, track.mimeType?.ifBlank { "audio/*" } ?: "audio/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Open with"))
    }.onFailure {
        Toast.makeText(context, "No external audio player found", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun LyricsSettingsSubPage() {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val repo = remember(context) { GeetSettingsRepository.getInstance(context) }
    val settings by repo.settings.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Alignment",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = scheme.primary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            val options = com.example.data.settings.LyricsAlignment.entries
            options.forEachIndexed { idx, align ->
                val selected = settings.lyricsAlignment == align
                val shape = when {
                    selected -> CircleShape
                    idx == 0 -> RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                    idx == options.lastIndex -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp)
                    else -> RoundedCornerShape(6.dp)
                }
                Surface(
                    onClick = { repo.setLyricsAlignment(align) },
                    shape = shape,
                    color = if (selected) scheme.primary else materialGroupColor(scheme, onSheet = true),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = align.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) scheme.onPrimary else scheme.onSurface,
                        )
                    }
                }
            }
        }
        MaterialConnectedGroup {
            MaterialListActionRow(
                title = "Auto-fullscreen lyrics",
                subtitle = "Hide controls after 5 seconds idle while playing",
                index = 0,
                count = 1,
                onSheet = true,
                showChevron = false,
                trailing = {
                    MaterialSwitch(
                        checked = settings.autoFullscreenLyrics,
                        onCheckedChange = { repo.setAutoFullscreenLyrics(it) },
                    )
                },
                onClick = { repo.setAutoFullscreenLyrics(!settings.autoFullscreenLyrics) },
            )
        }
    }
}

