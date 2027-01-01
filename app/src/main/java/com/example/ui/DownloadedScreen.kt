package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.example.data.PlaybackPreferences
import com.example.data.Track
import com.example.ui.components.PearCollectionRow
import com.example.ui.components.PearEmptyState
import com.example.ui.components.PearFilterChips
import com.example.ui.components.PearGutter
import com.example.ui.components.PearPinnedCard
import com.example.ui.components.PearPlayShuffleButtons
import com.example.ui.components.PearScreenScaffold
import com.example.ui.components.PearSearchField
import com.example.ui.components.PearSectionHeader
import com.example.ui.components.SongActionMenu
import com.example.ui.components.TrackDetailsDialog
import com.example.ui.components.TrackItem
import com.example.ui.components.bounceClick
import com.example.ui.components.isPearLandscape
import com.example.ui.components.pearAppear
import com.example.ui.theme.AppTheme

private enum class LibraryTab(val label: String) {
    ALL_TRACKS("Tracks"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres"),
}

private data class LibraryGroupSummary(
    val name: String,
    val subtitle: String,
    val coverUrl: String?,
    val tracks: List<Track>,
)

private fun formatLibraryStats(list: List<Track>): String {
    val totalMin = list.sumOf { it.durationMs.coerceAtLeast(0L) } / 60_000L
    val hours = totalMin / 60L
    val mins = totalMin % 60L
    return when {
        list.isEmpty() -> "No songs yet"
        hours > 0L -> "${list.size} ${if (list.size == 1) "song" else "songs"} • ${hours}h ${mins}m"
        totalMin == 0L -> "${list.size} ${if (list.size == 1) "song" else "songs"} • < 1m"
        else -> "${list.size} ${if (list.size == 1) "song" else "songs"} • ${mins}m"
    }
}

data class LibraryGroupNavRequest(
    val id: Int,
    val isArtist: Boolean,
    val name: String,
)

@Composable
fun DownloadedScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues = PaddingValues(0.dp),
    searchTriggerId: Int = 0,
    resetTriggerId: Int = 0,
    groupNavRequest: LibraryGroupNavRequest? = null,
    onGroupNavConsumed: () -> Unit = {},
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialLibraryScreen(
            onNavigateBack = onNavigateBack,
            onNavigateToSettings = onNavigateToSettings,
            trackViewModel = trackViewModel,
            bottomInset = bottomInset,
            searchTriggerId = searchTriggerId,
            resetTriggerId = resetTriggerId,
            groupNavRequest = groupNavRequest,
            onGroupNavConsumed = onGroupNavConsumed,
        )
        return
    }
    val c = AppTheme.colors
    val tracks by trackViewModel.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val favoriteTracks by trackViewModel.favoriteTracks.collectAsStateWithLifecycle()
    val recentTracks by trackViewModel.recentTracks.collectAsStateWithLifecycle()
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()
    val importState by trackViewModel.importState.collectAsStateWithLifecycle(initialValue = ImportState.Idle)

    var selectedTab by remember { mutableStateOf(LibraryTab.ALL_TRACKS) }
    var selectedGroupName by remember { mutableStateOf<String?>(null) }

    var showAddToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    var showTrackDetails by remember { mutableStateOf<Track?>(null) }
    var showDeleteDialog by remember { mutableStateOf<Track?>(null) }
    var showTrackMenu by remember { mutableStateOf<Pair<Track, androidx.compose.ui.geometry.Offset?>?>(null) }
    var localSearchQuery by remember { mutableStateOf("") }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(searchTriggerId) {
        if (searchTriggerId > 0) {
            selectedTab = LibraryTab.ALL_TRACKS
            selectedGroupName = null
        }
    }
    LaunchedEffect(resetTriggerId) {
        if (resetTriggerId > 0) {
            selectedGroupName = null
        }
    }
    LaunchedEffect(groupNavRequest?.id) {
        val req = groupNavRequest ?: return@LaunchedEffect
        localSearchQuery = ""
        selectedTab = if (req.isArtist) LibraryTab.ARTISTS else LibraryTab.ALBUMS
        selectedGroupName = req.name
        listState.scrollToItem(0)
        onGroupNavConsumed()
    }

    BackHandler(enabled = selectedGroupName != null) {
        selectedGroupName = null
    }

    val context = LocalContext.current
    val prefs = remember(context) { PlaybackPreferences.getInstance(context) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode("downloaded")) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            for (uri in uris) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            trackViewModel.addTracksFromUris(context, uris, false)
        }
    }

    val trimmedQuery = localSearchQuery.trim()
    val filteredTracks = remember(tracks, trimmedQuery) {
        if (trimmedQuery.isBlank()) tracks
        else tracks.filter {
            it.title.contains(trimmedQuery, ignoreCase = true) ||
                it.artist.contains(trimmedQuery, ignoreCase = true) ||
                it.album.contains(trimmedQuery, ignoreCase = true) ||
                it.genre.contains(trimmedQuery, ignoreCase = true)
        }
    }
    val sortedTracks = remember(filteredTracks, sortMode) {
        filteredTracks.sortedByMode(sortMode)
    }

    val groupedSummaries = remember(sortedTracks, selectedTab) {
        when (selectedTab) {
            LibraryTab.ALL_TRACKS -> emptyList()
            LibraryTab.ALBUMS -> sortedTracks
                .groupBy { it.album.ifBlank { "Unknown Album" } }
                .entries.sortedBy { it.key.lowercase(java.util.Locale.ROOT) }
                .map { (album, list) ->
                    LibraryGroupSummary(
                        name = album,
                        subtitle = "${list.firstOrNull()?.artist ?: "Unknown Artist"} · ${list.size} ${if (list.size == 1) "song" else "songs"}",
                        coverUrl = list.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl,
                        tracks = list,
                    )
                }
            LibraryTab.ARTISTS -> sortedTracks
                .groupBy { it.artist.ifBlank { "Unknown Artist" } }
                .entries.sortedBy { it.key.lowercase(java.util.Locale.ROOT) }
                .map { (artist, list) ->
                    val albumCount = list.map { it.album.ifBlank { "Unknown Album" } }.distinct().size
                    LibraryGroupSummary(
                        name = artist,
                        subtitle = "$albumCount ${if (albumCount == 1) "album" else "albums"} · ${list.size} ${if (list.size == 1) "song" else "songs"}",
                        coverUrl = list.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl,
                        tracks = list,
                    )
                }
            LibraryTab.GENRES -> sortedTracks
                .groupBy { it.genre.ifBlank { "General" } }
                .entries.sortedBy { it.key.lowercase(java.util.Locale.ROOT) }
                .map { (genre, list) ->
                    LibraryGroupSummary(
                        name = genre,
                        subtitle = "${list.size} ${if (list.size == 1) "song" else "songs"}",
                        coverUrl = list.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl,
                        tracks = list,
                    )
                }
        }
    }

    val activeGroup = remember(groupedSummaries, selectedGroupName) {
        selectedGroupName?.let { name -> groupedSummaries.find { it.name == name } }
    }

    showTrackMenu?.let { (track, anchor) ->
        SongActionMenu(
            track = track,
            trackViewModel = trackViewModel,
            onDismiss = { showTrackMenu = null },
            onDetails = { showTrackDetails = it },
            onAddToPlaylist = { showAddToPlaylistTrack = it },
            onDeleteTrack = { showDeleteDialog = it },
            anchor = anchor,
        )
    }
    showTrackDetails?.let { track ->
        TrackDetailsDialog(track = track, onDismiss = { showTrackDetails = null })
    }
    showAddToPlaylistTrack?.let { track ->
        AddToPlaylistDialog(track = track, trackViewModel = trackViewModel, onDismissRequest = { showAddToPlaylistTrack = null })
    }
    showDeleteDialog?.let { track ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = Color(0xFFFF453A)) },
            title = { Text("Remove song?") },
            text = { Text("Remove \"${track.title}\" from your Geet library? The original file on your device will not be deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    trackViewModel.deleteTrack(track)
                    showDeleteDialog = null
                }) { Text("Remove", color = Color(0xFFFF453A)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) { Text("Cancel") }
            },
        )
    }

    val landscape = isPearLandscape()
    val favoriteCovers = remember(favoriteTracks) { favoriteTracks.mapNotNull { it.coverUrl.takeIf(String::isNotBlank) }.distinct().take(4) }
    val recentCovers = remember(recentTracks) { recentTracks.mapNotNull { it.coverUrl.takeIf(String::isNotBlank) }.distinct().take(4) }

    val totalDurationLabel = remember(tracks) { formatLibraryStats(tracks) }
    var showSearchField by remember { mutableStateOf(false) }
    LaunchedEffect(searchTriggerId) {
        if (searchTriggerId > 0) {
            showSearchField = true
        }
    }

    val showFastScroller = activeGroup == null && (
        (selectedTab == LibraryTab.ALL_TRACKS && sortedTracks.size >= 25) ||
            (selectedTab != LibraryTab.ALL_TRACKS && groupedSummaries.size >= 20)
        )
    val fastScrollItemCount = if (selectedTab == LibraryTab.ALL_TRACKS) sortedTracks.size else groupedSummaries.size

    val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
    val isMaterialGroup = com.example.ui.theme.isMaterialAppearance
    val animSpeedGroup = com.example.ui.utils.LocalAnimationSpeed.current

    Box(Modifier.fillMaxSize()) {
        androidx.compose.animation.AnimatedContent(
            targetState = activeGroup,
            contentKey = { it?.name },
            transitionSpec = {
                if (isMaterialGroup) {
                    com.example.ui.utils.Motion.materialPageTransform(
                        forward = targetState != null,
                        reduceMotion = reduceMotion,
                        speed = animSpeedGroup,
                    )
                } else {
                    com.example.ui.utils.Motion.pearPageTransform(
                        forward = targetState != null,
                        reduceMotion = reduceMotion,
                        speed = animSpeedGroup,
                    )
                }
            },
            label = "libraryGroupPageTransition",
        ) { targetGroup ->
            if (targetGroup != null) {
                val detailListState = androidx.compose.foundation.lazy.rememberLazyListState()
                PearScreenScaffold(
                    title = targetGroup.name,
                    modifier = Modifier.testTag("downloaded_group_screen"),
                    bottomPadding = bottomInset.calculateBottomPadding(),
                    state = detailListState,
                    onBack = { selectedGroupName = null },
                    backdropUrl = targetGroup.coverUrl ?: tracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl,
                    backdropGlow = true,
                ) {
                    item(key = "group-subtitle-${targetGroup.name}") {
                        Text(
                            text = formatLibraryStats(targetGroup.tracks),
                            style = AppTheme.type.subhead.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                            color = c.secondaryLabel,
                            modifier = Modifier.padding(horizontal = PearGutter).padding(bottom = 12.dp),
                        )
                    }
                    item(key = "group-actions-${targetGroup.name}") {
                        PearPlayShuffleButtons(
                            onPlay = { trackViewModel.playQueue(targetGroup.tracks, 0) },
                            onShuffle = { trackViewModel.playQueue(targetGroup.tracks.shuffled(), 0) },
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    itemsIndexed(targetGroup.tracks, key = { _, t -> "grp-${targetGroup.name}-${t.id}" }) { i, track ->
                        Box(Modifier.animateItem()) {
                            TrackItem(
                                track = track,
                                isPlaying = currentTrack?.id == track.id && isPlaying,
                                isCurrentTrack = currentTrack?.id == track.id,
                                onClick = { trackViewModel.playQueue(targetGroup.tracks, i) },
                                onLikeToggle = { trackViewModel.toggleFavorite(track) },
                                onShowOptions = { showTrackMenu = track to null },
                                onShowOptionsAt = { offset -> showTrackMenu = track to offset },
                                showDivider = i != targetGroup.tracks.lastIndex,
                            )
                        }
                    }
                }
            } else {
    PearScreenScaffold(
        title = "Library",
        modifier = Modifier.testTag("downloaded_screen"),
        bottomPadding = bottomInset.calculateBottomPadding(),
        state = listState,
        onBack = null,
        backdropUrl = tracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl,
        backdropGlow = true,
        trailing = {
            val isMaterial = com.example.ui.theme.isMaterialAppearance
            val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
            val btnSize = if (isMaterial) 42.dp else 38.dp
            val btnBg = if (isMaterial) matScheme.surfaceContainerHigh
            else if (c.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
            val rimMod = if (isMaterial) Modifier else Modifier.border(0.6.dp, Color.White.copy(alpha = if (c.isDark) 0.22f else 0.55f), CircleShape)
            val iconTint = if (isMaterial) matScheme.onSurface else c.label
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .size(btnSize)
                        .bounceClick(pressedScale = 0.88f) { launcher.launch(arrayOf("audio/*")) }
                        .clip(CircleShape)
                        .background(btnBg)
                        .then(rimMod),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Import audio", tint = iconTint, modifier = Modifier.size(21.dp))
                }
                Box(
                    Modifier
                        .size(btnSize)
                        .testTag("library_search_button")
                        .bounceClick(pressedScale = 0.88f) { showSearchField = !showSearchField }
                        .clip(CircleShape)
                        .background(
                            when {
                                isMaterial && showSearchField -> matScheme.primaryContainer
                                showSearchField -> c.accent
                                else -> btnBg
                            }
                        )
                        .then(rimMod),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = "Search library",
                        tint = when {
                            isMaterial && showSearchField -> matScheme.onPrimaryContainer
                            showSearchField -> Color.White
                            else -> iconTint
                        },
                        modifier = Modifier.size(19.dp),
                    )
                }
                Box(
                    Modifier
                        .size(btnSize)
                        .bounceClick(pressedScale = 0.88f, onClick = onNavigateToSettings)
                        .clip(CircleShape)
                        .background(btnBg)
                        .then(rimMod),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = iconTint, modifier = Modifier.size(19.dp))
                }
            }
        },
    ) {
        if (importState is ImportState.Importing) {
            val st = importState as ImportState.Importing
            item(key = "importing") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PearGutter, vertical = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.elevated)
                        .padding(14.dp),
                ) {
                    Text(
                        "Importing ${st.completed} of ${st.total}…",
                        style = AppTheme.type.footnote.copy(fontWeight = FontWeight.SemiBold),
                        color = c.label,
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { if (st.total > 0) st.completed.toFloat() / st.total else 0f },
                        color = c.accent,
                        trackColor = c.fill,
                        modifier = Modifier.fillMaxWidth().clip(CircleShape),
                    )
                }
            }
        }

        // Library stats subtitle matching BitChord / user screenshot
        item(key = "library-subtitle") {
            Text(
                text = totalDurationLabel,
                style = AppTheme.type.subhead.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                color = c.secondaryLabel,
                modifier = Modifier.padding(horizontal = PearGutter).padding(bottom = 12.dp),
            )
        }

        // Expandable search bar with smooth Motion-aware AnimatedVisibility
        item(key = "search") {
            val reduceMotion = com.example.ui.utils.LocalReduceMotion.current
            androidx.compose.animation.AnimatedVisibility(
                visible = showSearchField || localSearchQuery.isNotBlank(),
                enter = if (reduceMotion) {
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(com.example.ui.utils.Motion.ReducedMotionFadeMs))
                } else {
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(com.example.ui.utils.Motion.AppearDurationMs)) +
                        androidx.compose.animation.expandVertically(
                            animationSpec = androidx.compose.animation.core.tween(
                                durationMillis = com.example.ui.utils.Motion.AppearDurationMs,
                                easing = com.example.ui.utils.Motion.FluidEasing,
                            ),
                        )
                },
                exit = if (reduceMotion) {
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(com.example.ui.utils.Motion.ReducedMotionFadeMs))
                } else {
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160, easing = com.example.ui.utils.Motion.QuickEasing)) +
                        androidx.compose.animation.shrinkVertically(
                            animationSpec = androidx.compose.animation.core.tween(180, easing = com.example.ui.utils.Motion.QuickEasing),
                        )
                },
            ) {
                PearSearchField(
                    value = localSearchQuery,
                    onValueChange = { localSearchQuery = it },
                    placeholder = "Songs, Artists, Albums, and Genres",
                    modifier = Modifier
                        .padding(horizontal = PearGutter)
                        .padding(bottom = 12.dp)
                        .testTag("library_search_input"),
                )
            }
        }

        // BitChord animated sliding squircle segmented control (Tracks | Albums | Artists | Genres)
        item(key = "tabs") {
            com.example.ui.components.BitChordSegmentedControl(
                options = LibraryTab.entries.map { it.label },
                selectedIndex = LibraryTab.entries.indexOf(selectedTab),
                tagForIndex = { idx -> "library_tab_${LibraryTab.entries[idx].name.lowercase(java.util.Locale.ROOT)}" },
                onSelect = { idx ->
                    selectedTab = LibraryTab.entries[idx]
                    selectedGroupName = null
                    coroutineScope.launch { listState.scrollToItem(0) }
                },
                modifier = Modifier.padding(horizontal = PearGutter).padding(bottom = 14.dp),
            )
        }

        if (tracks.isEmpty()) {
            item(key = "empty") {
                PearEmptyState(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "No songs in library",
                    message = "Tap + to import MP3, FLAC, WAV, or M4A music from your device.",
                    action = "Import Audio" to { launcher.launch(arrayOf("audio/*")) },
                )
            }
            return@PearScreenScaffold
        }

        if (selectedTab == LibraryTab.ALL_TRACKS) {
            // Adaptive Play | Shuffle | Sort row matching the reference screenshot with zero wrapping/clipping
            item(key = "action-bar") {
                val pillShape = com.example.ui.components.SquirclePillShape()
                val labelStyle = AppTheme.type.subhead.copy(fontWeight = FontWeight.SemiBold)
                val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
                val density = androidx.compose.ui.platform.LocalDensity.current
                val sortLabel = when (sortMode) {
                    SortMode.DATE_NEWEST -> "Newest"
                    SortMode.DATE_OLDEST -> "Oldest"
                    SortMode.NAME_AZ -> "A–Z"
                    SortMode.NAME_ZA -> "Z–A"
                }
                val (playMinWidth, shuffleMinWidth, sortFullWidth) = remember(textMeasurer, density, labelStyle, sortLabel) {
                    with(density) {
                        Triple(
                            textMeasurer.measure("Play", labelStyle, maxLines = 1, softWrap = false).size.width.toDp() + 44.dp,
                            textMeasurer.measure("Shuffle", labelStyle, maxLines = 1, softWrap = false).size.width.toDp() + 46.dp,
                            textMeasurer.measure(
                                sortLabel,
                                labelStyle.copy(fontSize = androidx.compose.ui.unit.TextUnit(14f, androidx.compose.ui.unit.TextUnitType.Sp)),
                                maxLines = 1,
                                softWrap = false,
                            ).size.width.toDp() + 62.dp,
                        )
                    }
                }
                androidx.compose.foundation.layout.BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PearGutter)
                        .padding(bottom = 14.dp),
                ) {
                    val isMaterial = com.example.ui.theme.isMaterialAppearance
                    val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
                    val gapDp = 8.dp
                    val sortBg = if (isMaterial) matScheme.surfaceContainerHigh
                    else if (c.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
                    val shuffleBg = if (isMaterial) matScheme.secondaryContainer
                    else c.accent.copy(alpha = if (c.isDark) 0.20f else 0.13f)
                    val playBg = if (isMaterial) matScheme.primary else c.accent
                    val playFg = if (isMaterial) matScheme.onPrimary else Color.White
                    val shuffleFg = if (isMaterial) matScheme.onSecondaryContainer else c.label
                    val shuffleIconFg = if (isMaterial) matScheme.onSecondaryContainer else c.accent
                    val sortCompactWidth = 58.dp
                    val useStacked = playMinWidth + shuffleMinWidth + sortCompactWidth + gapDp * 2 > maxWidth
                    val useCompactSort = !useStacked && (playMinWidth + shuffleMinWidth + sortFullWidth + gapDp * 2 > maxWidth)

                    val playPill: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                        Row(
                            modifier = Modifier
                                .weight(playMinWidth.value.coerceAtLeast(1f))
                                .height(46.dp)
                                .bounceClick(pressedScale = 0.94f) {
                                    if (sortedTracks.isNotEmpty()) trackViewModel.playQueue(sortedTracks, 0)
                                }
                                .clip(pillShape)
                                .background(playBg)
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = androidx.compose.ui.res.painterResource(com.example.ui.components.SolarIcons.Play),
                                contentDescription = null,
                                tint = playFg,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Play",
                                style = labelStyle,
                                color = playFg,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    val shufflePill: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                        Row(
                            modifier = Modifier
                                .weight(shuffleMinWidth.value.coerceAtLeast(1f))
                                .height(46.dp)
                                .bounceClick(pressedScale = 0.94f) {
                                    if (sortedTracks.isNotEmpty()) trackViewModel.playQueue(sortedTracks.shuffled(), 0)
                                }
                                .clip(pillShape)
                                .background(shuffleBg)
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = androidx.compose.ui.res.painterResource(com.example.ui.components.SolarIcons.Shuffle),
                                contentDescription = null,
                                tint = shuffleIconFg,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Shuffle",
                                style = labelStyle,
                                color = shuffleFg,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    if (useStacked) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(gapDp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                playPill()
                                shufflePill()
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                SortButton(
                                    currentSortMode = sortMode,
                                    onSortModeChange = {
                                        sortMode = it
                                        prefs.setSortMode("downloaded", it)
                                    },
                                    primaryTextColor = c.label,
                                    controlBgColor = sortBg,
                                    compact = false,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gapDp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            playPill()
                            shufflePill()
                            SortButton(
                                currentSortMode = sortMode,
                                onSortModeChange = {
                                    sortMode = it
                                    prefs.setSortMode("downloaded", it)
                                },
                                primaryTextColor = c.label,
                                controlBgColor = sortBg,
                                compact = useCompactSort,
                            )
                        }
                    }
                }
            }

            if (sortedTracks.isEmpty()) {
                item(key = "no-results") {
                    PearEmptyState(Icons.Rounded.Search, "No matches", "Try another search.")
                }
            } else {
                itemsIndexed(sortedTracks, key = { _, t -> "lib-${t.id}" }) { i, track ->
                    Box(Modifier.animateItem()) {
                        TrackItem(
                            track = track,
                            isPlaying = currentTrack?.id == track.id && isPlaying,
                            isCurrentTrack = currentTrack?.id == track.id,
                            onClick = { trackViewModel.playQueue(sortedTracks, i) },
                            onLikeToggle = { trackViewModel.toggleFavorite(track) },
                            onShowOptions = { showTrackMenu = track to null },
                            onShowOptionsAt = { offset -> showTrackMenu = track to offset },
                            showDivider = i != sortedTracks.lastIndex,
                        )
                    }
                }
            }
        } else {
            if (groupedSummaries.isEmpty()) {
                item(key = "empty-group") {
                    PearEmptyState(Icons.Rounded.Album, "Nothing found", "Try another search or tab.")
                }
            } else {
                itemsIndexed(groupedSummaries, key = { _, g -> "grp-row-${selectedTab.name}-${g.name}" }) { i, group ->
                    PearCollectionRow(
                        title = group.name,
                        subtitle = group.subtitle,
                        coverUrl = group.coverUrl,
                        isArtist = selectedTab == LibraryTab.ARTISTS,
                        showDivider = i != groupedSummaries.lastIndex,
                        modifier = Modifier.animateItem(),
                        onClick = { selectedGroupName = group.name },
                    )
                }
            }
        }
    }
            }
        }

    if (showFastScroller && fastScrollItemCount > 0) {
        val headerItemCount = listState.layoutInfo.totalItemsCount - fastScrollItemCount
        LibraryFastScroller(
            listState = listState,
            itemCount = fastScrollItemCount,
            headerCount = headerItemCount.coerceAtLeast(0),
            bottomInset = bottomInset.calculateBottomPadding(),
            labelForIndex = { idx ->
                if (selectedTab == LibraryTab.ALL_TRACKS) {
                    val track = sortedTracks.getOrNull(idx)
                    if (sortMode == SortMode.NAME_AZ || sortMode == SortMode.NAME_ZA) {
                        val ch = track?.title?.trim()?.firstOrNull()?.uppercaseChar()
                        if (ch != null && ch.isLetter()) ch.toString() else "#"
                    } else {
                        "${idx + 1} / $fastScrollItemCount"
                    }
                } else {
                    val ch = groupedSummaries.getOrNull(idx)?.name?.trim()?.firstOrNull()?.uppercaseChar()
                    if (ch != null && ch.isLetter()) ch.toString() else "#"
                }
            },
            onScrubToIndex = { targetIdx ->
                coroutineScope.launch {
                    val safeHeader = headerItemCount.coerceAtLeast(0)
                    listState.scrollToItem((safeHeader + targetIdx).coerceIn(0, (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)))
                }
            },
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
    }
}

@Composable
private fun LibraryFastScroller(
    listState: androidx.compose.foundation.lazy.LazyListState,
    itemCount: Int,
    headerCount: Int,
    bottomInset: androidx.compose.ui.unit.Dp,
    labelForIndex: (Int) -> String,
    onScrubToIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = AppTheme.colors
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    var lastBubbleLabel by remember { mutableStateOf("") }

    val scrollFraction by remember(itemCount, headerCount) {
        androidx.compose.runtime.derivedStateOf {
            if (isDragging) dragFraction
            else {
                val raw = (listState.firstVisibleItemIndex - headerCount).coerceAtLeast(0)
                (raw.toFloat() / (itemCount - 1).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            }
        }
    }

    val isVisible by remember {
        androidx.compose.runtime.derivedStateOf {
            isDragging || listState.isScrollInProgress || listState.firstVisibleItemIndex > 0
        }
    }
    val thumbAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isVisible) 1f else 0.42f,
        animationSpec = androidx.compose.animation.core.tween(220),
        label = "fastScrollAlpha",
    )
    val bubbleScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isDragging) 1f else 0.6f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "fastScrollBubble",
    )
    val activeIdx = (scrollFraction * (itemCount - 1).coerceAtLeast(0)).toInt().coerceIn(0, (itemCount - 1).coerceAtLeast(0))
    val bubbleLabel = labelForIndex(activeIdx)

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .padding(top = 112.dp, bottom = bottomInset + 16.dp, end = 4.dp)
            .width(34.dp)
            .fillMaxHeight()
            .pointerInput(itemCount, headerCount) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val f = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        dragFraction = f
                        val target = (f * (itemCount - 1).coerceAtLeast(0)).toInt()
                        lastBubbleLabel = labelForIndex(target)
                        onScrubToIndex(target)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val f = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        dragFraction = f
                        val target = (f * (itemCount - 1).coerceAtLeast(0)).toInt()
                        val nextLabel = labelForIndex(target)
                        if (nextLabel != lastBubbleLabel) {
                            lastBubbleLabel = nextLabel
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        }
                        onScrubToIndex(target)
                    },
                )
            },
        contentAlignment = Alignment.TopEnd,
    ) {
        val trackHeightPx = with(density) { maxHeight.toPx() }
        val thumbHeight = if (isDragging) 52.dp else 40.dp
        val thumbHeightPx = with(density) { thumbHeight.toPx() }
        val thumbY = ((trackHeightPx - thumbHeightPx).coerceAtLeast(0f) * scrollFraction).toInt()

        // Subtle vertical track rail
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 5.dp)
                .width(2.dp)
                .fillMaxHeight()
                .graphicsLayer { alpha = thumbAlpha * 0.28f }
                .clip(CircleShape)
                .background(c.secondaryLabel),
        )

        // Draggable pill thumb
        Box(
            Modifier
                .offset { androidx.compose.ui.unit.IntOffset(0, thumbY) }
                .padding(end = 2.dp)
                .width(if (isDragging) 8.dp else 6.dp)
                .height(thumbHeight)
                .graphicsLayer { alpha = thumbAlpha }
                .clip(CircleShape)
                .background(if (isDragging) c.accent else c.label.copy(alpha = 0.65f)),
        )

        // Floating index bubble while scrubbing
        if (isDragging) {
            Box(
                Modifier
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            x = with(density) { (-40).dp.roundToPx() },
                            y = (thumbY - with(density) { 2.dp.roundToPx() }).coerceAtLeast(0),
                        )
                    }
                    .wrapContentWidth(unbounded = true, align = Alignment.End)
                    .graphicsLayer {
                        scaleX = bubbleScale
                        scaleY = bubbleScale
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.accent)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = bubbleLabel,
                    style = AppTheme.type.subhead.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                    color = com.example.ui.theme.contrastOn(c.accent),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
