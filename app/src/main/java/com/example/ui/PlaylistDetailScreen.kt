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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.ui.player.LocalPearMenuController
import com.example.ui.player.PearMenuAction
import com.example.ui.player.PearMenuSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.components.PearCollageArt
import com.example.ui.components.PearEmptyState
import com.example.ui.components.PearFilterChips
import com.example.ui.components.PearGlassIconButton
import com.example.ui.components.PearGutter
import com.example.ui.components.PearInlineTitleBar
import com.example.ui.components.PearNavBarHeight
import com.example.ui.components.PearPlayShuffleButtons
import com.example.ui.components.PearSearchField
import com.example.ui.components.SongActionMenu
import com.example.ui.components.TintedBackdrop
import com.example.ui.components.TrackDetailsDialog
import com.example.ui.components.TrackItem
import com.example.ui.components.bounceClick
import com.example.ui.components.pearGlassCardTint
import com.example.ui.glass.glassChip
import com.example.ui.glass.glassSource
import com.example.ui.glass.rememberGlassBackdrop
import com.example.ui.theme.AppTheme
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable

/**
 * Exact Pear Music CollectionScreen UI with 100% of Geet's playlist features:
 * - TintedBackdrop + receding hero cover (custom cover or 2×2 collage!)
 * - Collapsing InlineTitleBar + floating GlassIconButton Back & More (`⋯`) toolbar
 * - Dual Play/Shuffle pills + Pear glass pills: Add Songs, Edit/Done (red circle minus!), Rename/Art
 * - Inline SearchField inside playlist + Sort chips + drag-to-reorder handle
 * - EditPlaylistDialog (rename + cover art picker/remove) & Delete confirmation
 * - In-playlist Add Songs picker sheet with instant search & AddCircle check feedback
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues = PaddingValues(0.dp),
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialPlaylistDetailScreen(
            playlistId = playlistId,
            onNavigateBack = onNavigateBack,
            trackViewModel = trackViewModel,
            bottomInset = bottomInset,
        )
        return
    }
    val c = AppTheme.colors
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val allLibraryTracks by trackViewModel.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val playlist = playlists.find { it.id == playlistId.toInt() }
    val tracksFlow = remember(playlistId) { trackViewModel.getTracksForPlaylist(playlistId.toInt()) }
    val tracks by tracksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()

    var editing by rememberSaveable(playlistId) { mutableStateOf(false) }
    var showEditDialog by remember(playlistId) { mutableStateOf(false) }
    var showDeleteDialog by remember(playlistId) { mutableStateOf(false) }
    var showAddSongsSheet by remember(playlistId) { mutableStateOf(false) }
    var showMoreMenu by remember(playlistId) { mutableStateOf(false) }
    var searchQuery by remember(playlistId) { mutableStateOf("") }
    var sortMode by remember(playlistId) { mutableStateOf<SortMode?>(null) }

    var localTracks by remember(playlistId) { mutableStateOf(emptyList<Track>()) }
    LaunchedEffect(playlistId, tracks, sortMode, searchQuery) {
        val base = if (sortMode != null) tracks.sortedByMode(sortMode!!) else tracks
        val q = searchQuery.trim()
        localTracks = if (q.isBlank()) base else base.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }

    val state = rememberReorderableLazyListState(
        onMove = { from, to ->
            if (searchQuery.isBlank() && sortMode == null) {
                localTracks = localTracks.toMutableList().apply {
                    val fromIndex = from.index - 1
                    val toIndex = to.index - 1
                    if (fromIndex in indices && toIndex in indices) {
                        add(toIndex, removeAt(fromIndex))
                    }
                }
            }
        },
        onDragEnd = { _, _ ->
            if (searchQuery.isBlank() && sortMode == null) {
                trackViewModel.reorderPlaylistTracks(playlistId.toInt(), localTracks.map { it.id })
            }
        },
    )

    var showTrackMenu by remember { mutableStateOf<Pair<Track, Offset?>?>(null) }
    var showTrackDetails by remember { mutableStateOf<Track?>(null) }
    var showAddToPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    showTrackMenu?.let { (track, anchor) ->
        SongActionMenu(
            track = track,
            trackViewModel = trackViewModel,
            onDismiss = { showTrackMenu = null },
            onDetails = { showTrackDetails = it },
            onAddToPlaylist = { showAddToPlaylistTrack = it },
            onDeleteTrack = {
                trackViewModel.removeTrackFromPlaylist(playlistId.toInt(), track.id)
            },
            deleteActionLabel = "Remove from Playlist",
            anchor = anchor,
        )
    }
    showTrackDetails?.let { track ->
        TrackDetailsDialog(track = track, onDismiss = { showTrackDetails = null })
    }
    showAddToPlaylistTrack?.let { track ->
        AddToPlaylistDialog(track = track, trackViewModel = trackViewModel, onDismissRequest = { showAddToPlaylistTrack = null })
    }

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

    if (showEditDialog) {
        EditPlaylistDialog(
            initialName = playlist.name,
            initialArtwork = playlist.customArtworkUri,
            onDismissRequest = { showEditDialog = false },
            onSave = { newName, newArtwork ->
                trackViewModel.renamePlaylist(playlist.id, newName)
                if (newArtwork != playlist.customArtworkUri) {
                    trackViewModel.updatePlaylistArtwork(playlist.id, newArtwork.orEmpty())
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete \"${playlist.name}\"?") },
            text = { Text("This removes the playlist only. Your songs stay safely in Library.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    trackViewModel.deletePlaylist(playlist.id)
                    onNavigateBack()
                }) { Text("Delete", color = Color(0xFFFF453A)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showAddSongsSheet) {
        AddSongsToPlaylistSheet(
            playlistName = playlist.name,
            allTracks = allLibraryTracks,
            existingIds = remember(tracks) { tracks.map { it.id }.toSet() },
            onAdd = { track -> trackViewModel.addTrackToPlaylist(playlist.id, track.id) },
            onDismiss = { showAddSongsSheet = false },
        )
    }

    val trackCovers = remember(tracks) {
        tracks.mapNotNull { it.coverUrl.trim().takeIf(String::isNotEmpty) }.distinct().take(4)
    }
    val covers = remember(playlist.customArtworkUri, trackCovers, tracks) {
        com.example.ui.components.resolvePlaylistCovers(playlist.customArtworkUri, tracks)
    }

    val backdrop = rememberGlassBackdrop()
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

    val totalSecs = tracks.sumOf { it.durationMs.coerceAtLeast(0L) } / 1000L
    val metaText = remember(tracks.size, totalSecs) {
        val count = if (tracks.size == 1) "1 song" else "${tracks.size} songs"
        if (totalSecs <= 0L) count
        else {
            val roundedMins = (totalSecs + 30L) / 60L
            val h = roundedMins / 60L
            val m = roundedMins % 60L
            val dur = when {
                h > 0 && m > 0 -> "$h hr $m min"
                h > 0 -> "$h hr"
                m == 0L -> "< 1 min"
                else -> "$m min"
            }
            "$count · $dur"
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().glassSource(backdrop, c.background)) {
            TintedBackdrop(coverData = covers.firstOrNull()) {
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
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.elevated),
                            ) {
                                PearCollageArt(
                                    covers = covers,
                                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                    iconSize = 72.dp,
                                    fallbackCovers = trackCovers,
                                )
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
                                text = metaText.uppercase(java.util.Locale.ROOT),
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
                            }

                            // Exact Pear Music PlaylistPill action row: Add Songs, Edit/Done, Rename & Art
                            Row(
                                Modifier.padding(horizontal = PearGutter).padding(bottom = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PearPlaylistPill(Icons.Rounded.Add, "Add Songs", accent = true) {
                                    showAddSongsSheet = true
                                }
                                PearPlaylistPill(
                                    icon = if (editing) Icons.Rounded.Check else Icons.Rounded.Edit,
                                    label = if (editing) "Done" else "Edit",
                                    active = editing,
                                ) { editing = !editing }
                                if (editing) {
                                    PearPlaylistPill(Icons.Rounded.Edit, "Cover & Name") {
                                        showEditDialog = true
                                    }
                                }
                            }

                            if (tracks.size > 4) {
                                PearSearchField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = "Find in ${playlist.name}",
                                    modifier = Modifier.padding(horizontal = PearGutter, vertical = 4.dp),
                                )
                            }

                            if (tracks.size > 1) {
                                PearFilterChips(
                                    options = listOf(null) + SortMode.entries,
                                    selected = sortMode,
                                    label = {
                                        when (it) {
                                            null -> "Custom"
                                            SortMode.DATE_NEWEST -> "Recent"
                                            SortMode.DATE_OLDEST -> "Oldest"
                                            SortMode.NAME_AZ -> "A–Z"
                                            SortMode.NAME_ZA -> "Z–A"
                                        }
                                    },
                                    onSelect = { sortMode = it },
                                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
                                )
                            }
                        }
                    }
                }

                if (localTracks.isEmpty()) {
                    item(key = "empty") {
                        PearEmptyState(
                            icon = Icons.Rounded.MusicNote,
                            title = if (searchQuery.isNotBlank()) "No matches" else "No songs yet",
                            message = if (searchQuery.isNotBlank()) "Try another search."
                            else "Tap Add Songs above to pick tracks from your Geet library.",
                            action = if (searchQuery.isBlank()) ("Add Songs" to { showAddSongsSheet = true }) else null,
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
                                // Pear Music Edit mode: red circle minus button removes immediately
                                if (editing) {
                                    Box(
                                        Modifier
                                            .padding(start = 10.dp)
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .clickable { trackViewModel.removeTrackFromPlaylist(playlist.id, track.id) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            Modifier.size(24.dp).clip(CircleShape).background(Color(0xFFFF3B30)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(
                                                Modifier
                                                    .size(width = 11.dp, height = 2.5.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(Color.White),
                                            )
                                        }
                                    }
                                }
                                Box(Modifier.weight(1f)) {
                                    TrackItem(
                                        track = track,
                                        isPlaying = currentTrack?.id == track.id && isPlaying,
                                        isCurrentTrack = currentTrack?.id == track.id,
                                        onClick = { trackViewModel.playQueue(localTracks, index) },
                                        onLikeToggle = { trackViewModel.toggleFavorite(track) },
                                        onShowOptions = { showTrackMenu = track to null },
                                        onShowOptionsAt = { offset -> showTrackMenu = track to offset },
                                        showLikeButton = false,
                                        showDivider = index != localTracks.lastIndex,
                                    )
                                }
                                if (searchQuery.isBlank() && sortMode == null) {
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
        }

        PearInlineTitleBar(
            title = playlist.name,
            visible = titleCollapsed,
            backdrop = backdrop,
            scrolled = scrolled,
            tint = c.background.copy(alpha = 0.30f),
        )

        // Floating glass toolbar: Back (left) + More actions menu (right)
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
            Spacer(Modifier.weight(1f))
            val menuController = LocalPearMenuController.current
            var moreCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
            Box {
                PearGlassIconButton(
                    backdrop = backdrop,
                    icon = Icons.Rounded.MoreHoriz,
                    description = "Playlist actions",
                    onClick = {
                        if (menuController != null) {
                            val cCoords = moreCoords
                            val anchor = if (cCoords != null && cCoords.isAttached) {
                                cCoords.localToRoot(Offset(cCoords.size.width * 0.5f, cCoords.size.height * 0.5f))
                            } else {
                                null
                            }
                            val playbackGroup = if (localTracks.isNotEmpty()) {
                                listOf(
                                    PearMenuAction("Play All", Icons.Rounded.PlayArrow) {
                                        trackViewModel.playQueue(localTracks, 0)
                                    },
                                    PearMenuAction("Shuffle Play", Icons.Rounded.Shuffle) {
                                        trackViewModel.playQueue(localTracks.shuffled(), 0)
                                    },
                                )
                            } else {
                                emptyList()
                            }
                            val manageGroup = listOf(
                                PearMenuAction("Add Songs", Icons.Rounded.Add) {
                                    showAddSongsSheet = true
                                },
                                PearMenuAction("Edit Name & Cover", Icons.Rounded.Edit) {
                                    showEditDialog = true
                                },
                            )
                            val deleteGroup = listOf(
                                PearMenuAction(
                                    label = "Delete Playlist",
                                    icon = Icons.Rounded.RemoveCircleOutline,
                                    destructive = true,
                                ) {
                                    showDeleteDialog = true
                                },
                            )
                            menuController.showMenu(
                                spec = PearMenuSpec(
                                    title = playlist.name,
                                    subtitle = "${localTracks.size} ${if (localTracks.size == 1) "song" else "songs"}",
                                    artworkUrl = covers.firstOrNull() ?: trackCovers.firstOrNull(),
                                    groups = listOf(playbackGroup, manageGroup, deleteGroup).filter { it.isNotEmpty() },
                                ),
                                at = anchor,
                            )
                        } else {
                            showMoreMenu = true
                        }
                    },
                    modifier = Modifier.onGloballyPositioned { moreCoords = it },
                    iconSize = 24.dp,
                )
                DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                    if (localTracks.isNotEmpty()) {
                        DropdownMenuItem(
                            text = { Text("Play All") },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                            onClick = { showMoreMenu = false; trackViewModel.playQueue(localTracks, 0) },
                        )
                        DropdownMenuItem(
                            text = { Text("Shuffle Play") },
                            leadingIcon = { Icon(Icons.Rounded.Shuffle, null) },
                            onClick = { showMoreMenu = false; trackViewModel.playQueue(localTracks.shuffled(), 0) },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Add Songs") },
                        leadingIcon = { Icon(Icons.Rounded.Add, null) },
                        onClick = { showMoreMenu = false; showAddSongsSheet = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Edit Name & Cover") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                        onClick = { showMoreMenu = false; showEditDialog = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Playlist", color = Color(0xFFFF453A)) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = Color(0xFFFF453A)) },
                        onClick = { showMoreMenu = false; showDeleteDialog = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun PearPlaylistPill(
    icon: ImageVector,
    label: String,
    accent: Boolean = false,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val isMaterial = com.example.ui.theme.isMaterialAppearance
    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
    val c = AppTheme.colors
    val tint = when {
        isMaterial && active -> matScheme.onPrimary
        isMaterial && accent -> matScheme.primary
        isMaterial -> matScheme.onSurfaceVariant
        active -> Color.White
        accent -> c.accent
        else -> c.label
    }
    Row(
        Modifier
            .height(if (isMaterial) 40.dp else 38.dp)
            .bounceClick(pressedScale = 0.94f, onClick = onClick)
            .then(
                if (isMaterial) {
                    Modifier
                        .clip(CircleShape)
                        .background(if (active) matScheme.primary else matScheme.surfaceContainerHigh, CircleShape)
                } else {
                    Modifier.glassChip(
                        tint = if (active) c.accent.copy(alpha = 0.90f) else pearGlassCardTint(c.isDark),
                        corner = 19.dp,
                        rim = if (c.isDark) 0.30f else 0.80f,
                    )
                }
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = AppTheme.type.subhead.copy(fontWeight = FontWeight.SemiBold), color = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSongsToPlaylistSheet(
    playlistName: String,
    allTracks: List<Track>,
    existingIds: Set<Int>,
    onAdd: (Track) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = AppTheme.colors
    var query by remember { mutableStateOf("") }
    var addedLocal by remember { mutableStateOf(existingIds) }
    val filtered = remember(allTracks, query) {
        val q = query.trim()
        if (q.isBlank()) allTracks
        else allTracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.elevated,
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(bottom = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = PearGutter, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Add to $playlistName",
                    style = AppTheme.type.headline,
                    color = c.label,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TextButton(onClick = onDismiss) {
                    Text("Done", color = c.accent, fontWeight = FontWeight.SemiBold)
                }
            }
            PearSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search library songs",
                modifier = Modifier.padding(horizontal = PearGutter, vertical = 8.dp),
            )
            LazyColumn(Modifier.fillMaxWidth()) {
                itemsIndexed(filtered, key = { _, t -> "add-${t.id}" }) { _, track ->
                    val added = track.id in addedLocal
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !added) {
                                addedLocal = addedLocal + track.id
                                onAdd(track)
                            }
                            .padding(horizontal = PearGutter, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PearArtwork(track.coverUrl, Modifier.size(46.dp), corner = 7.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(track.title, style = AppTheme.type.callout, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, style = AppTheme.type.footnote, color = c.secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (added) c.fill else c.accent.copy(alpha = if (c.isDark) 0.22f else 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (added) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = if (added) "Added" else "Add",
                                tint = if (added) c.secondaryLabel else c.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
