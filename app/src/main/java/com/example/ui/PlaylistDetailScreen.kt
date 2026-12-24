package com.example.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Track
import com.example.ui.components.Hicon
import com.example.ui.components.SongActionMenu
import com.example.ui.components.TrackDetailsDialog
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues = PaddingValues(0.dp)
) {
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val playlist = playlists.find { it.id == playlistId.toInt() }

    var sortMode by remember { mutableStateOf<SortMode?>(null) }

    val tracksFlow = remember(playlistId) { trackViewModel.getTracksForPlaylist(playlistId.toInt()) }
    val tracks by tracksFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var localTracks by remember { mutableStateOf(emptyList<Track>()) }
    LaunchedEffect(tracks, sortMode) {
        localTracks = if (sortMode != null) {
            tracks.sortedByMode(sortMode!!)
        } else {
            tracks
        }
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
        }
    )

    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()

    var showTrackMenu by remember { mutableStateOf<Track?>(null) }
    var showTrackDetails by remember { mutableStateOf<Track?>(null) }
    var showAddToPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val bgColor = MaterialTheme.colorScheme.background
    val headerColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.12f)
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val controlBgColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val accentColor = MaterialTheme.colorScheme.primary

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        if (playlist == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Playlist not found", color = primaryTextColor)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onNavigateBack) { Text("Go Back") }
            }
            return@Box
        }

        LazyColumn(
            state = state.listState,
            modifier = Modifier
                .fillMaxSize()
                .reorderable(state),
            contentPadding = PaddingValues(bottom = bottomInset.calculateBottomPadding() + 16.dp)
        ) {
            item(key = "playlist_header") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(colors = listOf(headerColor, bgColor)))
                        .statusBarsPadding()
                        .padding(top = 8.dp, bottom = 20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onNavigateBack, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = primaryTextColor
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        Row(modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = controlBgColor,
                                modifier = Modifier.size(116.dp)
                            ) {
                                val cover = playlist.customArtworkUri?.takeIf { it.isNotBlank() }
                                    ?: tracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl
                                if (cover != null) {
                                    TrackCover(coverUrl = cover, contentDescription = null, modifier = Modifier.fillMaxSize())
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(Hicon.Queue),
                                            contentDescription = null,
                                            tint = secondaryTextColor,
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(20.dp))
                            Column(
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.height(116.dp)
                            ) {
                                Text(
                                    text = playlist.name,
                                    color = primaryTextColor,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                val totalDurSecs = tracks.sumOf { it.durationMs } / 1000
                                val totalDurStr = if (totalDurSecs > 3600) {
                                    String.format("%d:%02d:%02d", totalDurSecs / 3600, (totalDurSecs % 3600) / 60, totalDurSecs % 60)
                                } else {
                                    String.format("%d:%02d", totalDurSecs / 60, totalDurSecs % 60)
                                }
                                Text(
                                    text = "${tracks.size} ${if (tracks.size == 1) "song" else "songs"} • $totalDurStr",
                                    color = secondaryTextColor,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SortButton(
                                currentSortMode = sortMode ?: SortMode.DATE_OLDEST,
                                onSortModeChange = { sortMode = it },
                                primaryTextColor = primaryTextColor,
                                controlBgColor = controlBgColor
                            )
                            FilledTonalButton(
                                onClick = {
                                    if (localTracks.isNotEmpty()) {
                                        val shuffled = localTracks.shuffled()
                                        trackViewModel.setQueue(shuffled)
                                        trackViewModel.playTrack(shuffled.first())
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(painter = painterResource(Hicon.Shuffle), contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Shuffle", fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    if (localTracks.isNotEmpty()) {
                                        trackViewModel.setQueue(localTracks)
                                        trackViewModel.playTrack(localTracks.first())
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(painter = painterResource(Hicon.Play), contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            if (localTracks.isEmpty()) {
                item(key = "playlist_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No songs in this playlist yet.",
                            color = secondaryTextColor,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            items(localTracks, key = { it.id }) { track ->
                ReorderableItem(state, key = track.id) { isDragging ->
                    val elevation = if (isDragging) 8.dp else 0.dp
                    val isPlayingTrack = currentTrack?.id == track.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(elevation)
                            .background(
                                when {
                                    isPlayingTrack -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                    isDragging -> controlBgColor
                                    else -> Color.Transparent
                                }
                            )
                            .combinedClickable(
                                onClick = {
                                    trackViewModel.setQueue(localTracks)
                                    trackViewModel.playTrack(track)
                                },
                                onLongClick = { showTrackMenu = track }
                            )
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(50.dp)) {
                            TrackCover(
                                coverUrl = track.coverUrl,
                                contentDescription = "${track.title} cover",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                color = if (isPlayingTrack) accentColor else primaryTextColor,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = track.artist,
                                color = secondaryTextColor,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { showTrackMenu = track }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More", tint = secondaryTextColor)
                        }
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = "Drag to reorder",
                            tint = secondaryTextColor,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .detectReorder(state)
                        )
                    }
                }
            }
        }
    }

    showTrackMenu?.let { track ->
        SongActionMenu(
            track = track,
            trackViewModel = trackViewModel,
            onDismiss = { showTrackMenu = null },
            showLibrary = false,
            onDetails = { showTrackDetails = it },
            onAddToPlaylist = { showAddToPlaylistTrack = it },
            onDeleteTrack = {
                trackViewModel.removeTrackFromPlaylist(playlistId.toInt(), it.id)
            },
            deleteActionLabel = "Remove from Playlist"
        )
    }

    showTrackDetails?.let { track ->
        TrackDetailsDialog(track = track, onDismiss = { showTrackDetails = null })
    }

    showAddToPlaylistTrack?.let { safeTrack ->
        AddToPlaylistDialog(
            track = safeTrack,
            trackViewModel = trackViewModel,
            onDismissRequest = { showAddToPlaylistTrack = null }
        )
    }
}
