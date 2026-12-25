package com.example.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Track
import com.example.ui.components.PearArtwork
import com.example.ui.components.PearEmptyState
import com.example.ui.components.PearFilterChips
import com.example.ui.components.PearGlassIconButton
import com.example.ui.components.PearGutter
import com.example.ui.components.PearInlineTitleBar
import com.example.ui.components.PearNavBarHeight
import com.example.ui.components.PearPlayShuffleButtons
import com.example.ui.components.SongActionMenu
import com.example.ui.components.TintedBackdrop
import com.example.ui.components.TrackDetailsDialog
import com.example.ui.components.TrackItem
import com.example.ui.glass.glassSource
import com.example.ui.glass.rememberGlassBackdrop
import com.example.ui.theme.AppTheme
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable

/**
 * Pear Music CollectionScreen layout for PlaylistDetailScreen:
 * Full-bleed TintedBackdrop, floating glass back button, collapsing InlineTitleBar,
 * large centered shadowed hero cover receding subtly on scroll, uppercase duration meta,
 * dual Play/Shuffle pills, and reorderable track list.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues = PaddingValues(0.dp),
) {
    val c = AppTheme.colors
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val playlist = playlists.find { it.id == playlistId.toInt() }
    val tracksFlow = remember(playlistId) { trackViewModel.getTracksForPlaylist(playlistId.toInt()) }
    val tracks by tracksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()

    var sortMode by remember { mutableStateOf<SortMode?>(null) }
    var localTracks by remember { mutableStateOf(emptyList<Track>()) }
    LaunchedEffect(tracks, sortMode) {
        localTracks = if (sortMode != null) tracks.sortedByMode(sortMode!!) else tracks
    }

    val state = rememberReorderableLazyListState(
        onMove = { from, to ->
            localTracks = localTracks.toMutableList().apply {
                val fromIndex = from.index - 1
                val toIndex = to.index - 1
                if (fromIndex in indices && toIndex in indices) {
                    add(toIndex, removeAt(fromIndex))
                }
            }
        },
        onDragEnd = { _, _ ->
            trackViewModel.reorderPlaylistTracks(playlistId.toInt(), localTracks.map { it.id })
        },
    )

    var showTrackMenu by remember { mutableStateOf<Track?>(null) }
    var showTrackDetails by remember { mutableStateOf<Track?>(null) }
    var showAddToPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    showTrackMenu?.let { track ->
        SongActionMenu(
            track = track,
            trackViewModel = trackViewModel,
            onDismiss = { showTrackMenu = null },
            onDetails = { showTrackDetails = it },
            onAddToPlaylist = { showAddToPlaylistTrack = it },
        )
    }
    showTrackDetails?.let { track ->
        TrackDetailsDialog(track = track, onDismiss = { showTrackDetails = null })
    }
    showAddToPlaylistTrack?.let { track ->
        AddToPlaylistDialog(track = track, trackViewModel = trackViewModel, onDismissRequest = { showAddToPlaylistTrack = null })
    }

    val backdrop = rememberGlassBackdrop()
    if (playlist == null) {
        Box(Modifier.fillMaxSize().background(c.background), contentAlignment = Alignment.Center) {
            PearEmptyState(
                icon = Icons.Rounded.MusicNote,
                title = "Playlist not found",
                message = "This playlist may have been deleted.",
                action = "Go Back" to onNavigateBack,
            )
        }
        return
    }

    val cover = playlist.customArtworkUri?.takeIf { it.isNotBlank() }
        ?: tracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl

    val density = LocalDensity.current
    val barBottom = with(density) {
        (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + PearNavBarHeight).toPx()
    }
    var titleCollapsed by remember { mutableStateOf(false) }
    val scrolled by remember {
        derivedStateOf {
            state.listState.firstVisibleItemIndex > 0 || state.listState.firstVisibleItemScrollOffset > 4
        }
    }

    val totalSecs = tracks.sumOf { it.durationMs } / 1000L
    val metaText = remember(tracks.size, totalSecs) {
        val count = if (tracks.size == 1) "1 song" else "${tracks.size} songs"
        if (totalSecs <= 0L) count
        else {
            val h = totalSecs / 3600L
            val m = (totalSecs % 3600L + 30L) / 60L
            val dur = when {
                h > 0 && m > 0 -> "$h hr $m min"
                h > 0 -> "$h hr"
                else -> "$m min"
            }
            "$count · $dur"
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().glassSource(backdrop, c.background)) {
            TintedBackdrop(coverData = cover) {
                if (state.listState.firstVisibleItemIndex == 0) state.listState.firstVisibleItemScrollOffset.toFloat() else 2000f
            }

            LazyColumn(
                state = state.listState,
                modifier = Modifier.fillMaxSize().reorderable(state),
                contentPadding = PaddingValues(bottom = bottomInset.calculateBottomPadding() + 16.dp),
            ) {
                item(key = "playlist_header") {
                    BoxWithConstraints(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = PearNavBarHeight + 8.dp),
                    ) {
                        val coverSize = (maxWidth * 0.68f).coerceAtMost(280.dp)
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .size(coverSize)
                                    .graphicsLayer {
                                        val sOff = if (state.listState.firstVisibleItemIndex == 0) {
                                            state.listState.firstVisibleItemScrollOffset.toFloat()
                                        } else 0f
                                        val s = 1f - (sOff / 2400f).coerceIn(0f, 0.08f)
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .shadow(
                                        34.dp,
                                        RoundedCornerShape(14.dp),
                                        ambientColor = Color.Black.copy(0.35f),
                                        spotColor = Color.Black.copy(0.50f),
                                    ),
                            ) {
                                PearArtwork(coverUrl = cover, modifier = Modifier.fillMaxSize(), corner = 14.dp)
                            }

                            Spacer(Modifier.height(22.dp))

                            Text(
                                text = playlist.name,
                                style = AppTheme.type.title1.copy(fontSize = 26.sp, lineHeight = 31.sp),
                                color = c.label,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(horizontal = PearGutter + 8.dp)
                                    .onGloballyPositioned { coords ->
                                        titleCollapsed = coords.positionInRoot().y + coords.size.height < barBottom
                                    },
                            )

                            Spacer(Modifier.height(4.dp))

                            Text(
                                text = metaText.uppercase(),
                                style = AppTheme.type.caption.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
                                color = c.secondaryLabel,
                            )

                            Spacer(Modifier.height(16.dp))

                            if (localTracks.isNotEmpty()) {
                                PearPlayShuffleButtons(
                                    onPlay = { trackViewModel.playQueue(localTracks, 0) },
                                    onShuffle = { trackViewModel.playQueue(localTracks.shuffled(), 0) },
                                )
                                Spacer(Modifier.height(12.dp))
                                if (localTracks.size > 1) {
                                    PearFilterChips(
                                        options = SortMode.entries,
                                        selected = sortMode ?: SortMode.DATE_NEWEST,
                                        label = {
                                            when (it) {
                                                SortMode.DATE_NEWEST -> "Recent"
                                                SortMode.DATE_OLDEST -> "Oldest"
                                                SortMode.NAME_AZ -> "A–Z"
                                                SortMode.NAME_ZA -> "Z–A"
                                            }
                                        },
                                        onSelect = { sortMode = it },
                                        modifier = Modifier.padding(bottom = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (localTracks.isEmpty()) {
                    item(key = "empty") {
                        PearEmptyState(
                            icon = Icons.Rounded.MusicNote,
                            title = "No songs yet",
                            message = "Add songs from Library using the ••• menu on any track.",
                        )
                    }
                } else {
                    itemsIndexed(localTracks, key = { _, t -> t.id }) { index, track ->
                        ReorderableItem(state, key = track.id) { isDragging ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        if (isDragging) {
                                            scaleX = 1.02f
                                            scaleY = 1.02f
                                            shadowElevation = 18f
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.weight(1f)) {
                                    TrackItem(
                                        track = track,
                                        isPlaying = currentTrack?.id == track.id && isPlaying,
                                        isCurrentTrack = currentTrack?.id == track.id,
                                        onClick = { trackViewModel.playQueue(localTracks, index) },
                                        onLikeToggle = { trackViewModel.toggleFavorite(track) },
                                        onShowOptions = { showTrackMenu = track },
                                        showLikeButton = false,
                                        showDivider = index != localTracks.lastIndex,
                                    )
                                }
                                Box(
                                    Modifier
                                        .detectReorder(state)
                                        .padding(end = 10.dp)
                                        .size(36.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.DragHandle,
                                        contentDescription = "Reorder",
                                        tint = c.tertiaryLabel,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        PearInlineTitleBar(
            title = playlist.name,
            visible = titleCollapsed,
            backdrop = backdrop,
            scrolled = scrolled,
            tint = c.background.copy(alpha = 0.30f),
        )

        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PearGlassIconButton(
                backdrop = backdrop,
                icon = Icons.Rounded.ChevronLeft,
                description = "Back",
                onClick = onNavigateBack,
                iconSize = 30.dp,
            )
        }
    }
}
