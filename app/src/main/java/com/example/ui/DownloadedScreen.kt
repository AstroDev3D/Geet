package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PlaybackPreferences
import com.example.data.Track
import com.example.ui.components.Hicon
import com.example.ui.components.SongActionMenu
import com.example.ui.components.TrackDetailsDialog
import com.example.ui.components.TrackItem

private enum class LibraryTab(val label: String) {
    ALL_TRACKS("Tracks"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres")
}

private data class LibraryGroupSummary(
    val name: String,
    val subtitle: String,
    val coverUrl: String?,
    val tracks: List<Track>
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DownloadedScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues = PaddingValues(0.dp)
) {
    val tracks by trackViewModel.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()
    val importState by trackViewModel.importState.collectAsStateWithLifecycle(initialValue = ImportState.Idle)

    var selectedTab by remember { mutableStateOf(LibraryTab.ALL_TRACKS) }
    var selectedGroupName by remember { mutableStateOf<String?>(null) }

    var showAddToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    var showTrackDetails by remember { mutableStateOf<Track?>(null) }
    var showDeleteDialog by remember { mutableStateOf<Track?>(null) }
    var showTrackMenu by remember { mutableStateOf<Track?>(null) }
    var isSearchActive by remember { mutableStateOf(false) }
    var localSearchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = selectedGroupName != null || isSearchActive) {
        when {
            selectedGroupName != null -> selectedGroupName = null
            isSearchActive -> {
                isSearchActive = false
                localSearchQuery = ""
            }
        }
    }

    val context = LocalContext.current
    val prefs = remember { PlaybackPreferences(context) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode("downloaded")) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            for (uri in uris) {
                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (e: Exception) {
                    android.util.Log.w("DownloadedScreen", "Failed to take persistable URI permission for $uri", e)
                }
            }
            trackViewModel.addTracksFromUris(context, uris, false)
        }
    }

    val trimmedQuery = localSearchQuery.trim()
    val filteredTracks = remember(tracks, trimmedQuery) {
        if (trimmedQuery.isBlank()) {
            tracks
        } else {
            tracks.filter {
                it.title.contains(trimmedQuery, ignoreCase = true) ||
                    it.artist.contains(trimmedQuery, ignoreCase = true) ||
                    it.album.contains(trimmedQuery, ignoreCase = true) ||
                    it.genre.contains(trimmedQuery, ignoreCase = true)
            }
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
                .entries
                .sortedBy { it.key.lowercase() }
                .map { (album, list) ->
                    LibraryGroupSummary(
                        name = album,
                        subtitle = "${list.firstOrNull()?.artist ?: "Unknown Artist"} • ${list.size} ${if (list.size == 1) "song" else "songs"}",
                        coverUrl = list.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl,
                        tracks = list
                    )
                }
            LibraryTab.ARTISTS -> sortedTracks
                .groupBy { it.artist.ifBlank { "Unknown Artist" } }
                .entries
                .sortedBy { it.key.lowercase() }
                .map { (artist, list) ->
                    val albumCount = list.map { it.album.ifBlank { "Unknown Album" } }.distinct().size
                    LibraryGroupSummary(
                        name = artist,
                        subtitle = "$albumCount ${if (albumCount == 1) "album" else "albums"} • ${list.size} ${if (list.size == 1) "song" else "songs"}",
                        coverUrl = list.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl,
                        tracks = list
                    )
                }
            LibraryTab.GENRES -> sortedTracks
                .groupBy { it.genre.ifBlank { "General" } }
                .entries
                .sortedBy { it.key.lowercase() }
                .map { (genre, list) ->
                    LibraryGroupSummary(
                        name = genre,
                        subtitle = "${list.size} ${if (list.size == 1) "song" else "songs"}",
                        coverUrl = list.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl,
                        tracks = list
                    )
                }
        }
    }

    val activeTracks = remember(sortedTracks, groupedSummaries, selectedGroupName, selectedTab) {
        if (selectedTab == LibraryTab.ALL_TRACKS || selectedGroupName == null) {
            sortedTracks
        } else {
            groupedSummaries.firstOrNull { it.name == selectedGroupName }?.tracks.orEmpty()
        }
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val surfaceBg = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val headerTint = primaryColor.copy(alpha = if (isDark) 0.16f else 0.10f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceBg)
            .testTag("library_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(headerTint, Color.Transparent)
                    )
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = bottomInset.calculateBottomPadding() + 16.dp)
        ) {
            // Top bar & Search bar
            item(key = "library_top_bar") {
                if (isSearchActive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                isSearchActive = false
                                localSearchQuery = ""
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Close search",
                                tint = primaryTextColor
                            )
                        }
                        OutlinedTextField(
                            value = localSearchQuery,
                            onValueChange = { localSearchQuery = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("library_search_input"),
                            placeholder = { Text("Search title, artist, album, genre") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            trailingIcon = {
                                if (localSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { localSearchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                                    }
                                }
                            }
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (selectedGroupName != null) {
                                IconButton(
                                    onClick = { selectedGroupName = null },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to ${selectedTab.label}",
                                        tint = primaryTextColor
                                    )
                                }
                            }
                            Column(modifier = Modifier.padding(start = if (selectedGroupName == null) 8.dp else 0.dp)) {
                                Text(
                                    text = selectedGroupName ?: "Library",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val durationText = formatCollectionDuration(activeTracks.sumOf { it.durationMs })
                                Text(
                                    text = "${activeTracks.size} ${if (activeTracks.size == 1) "song" else "songs"} • $durationText",
                                    fontSize = 13.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { launcher.launch(arrayOf("audio/*")) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("library_import_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Import audio", tint = primaryTextColor)
                            }
                            IconButton(
                                onClick = { isSearchActive = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("library_search_button")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Search library", tint = primaryTextColor)
                            }
                            IconButton(
                                onClick = onNavigateToSettings,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = primaryTextColor)
                            }
                        }
                    }
                }
            }

            // Section Filter Chips: All Tracks / Albums / Artists / Genres
            if (selectedGroupName == null) {
                item(key = "library_section_chips") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(LibraryTab.entries, key = { it.name }) { tab ->
                            FilterChip(
                                selected = selectedTab == tab,
                                onClick = {
                                    selectedTab = tab
                                    selectedGroupName = null
                                },
                                label = { Text(tab.label, fontWeight = FontWeight.Medium) },
                                modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Action Bar: Play All, Shuffle, Sort
            if (activeTracks.isNotEmpty() && (selectedTab == LibraryTab.ALL_TRACKS || selectedGroupName != null)) {
                item(key = "library_play_controls") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                trackViewModel.setQueue(activeTracks)
                                trackViewModel.playTrack(activeTracks.first())
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("library_play_all_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                painter = painterResource(Hicon.Play),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Play", fontWeight = FontWeight.SemiBold)
                        }

                        FilledTonalButton(
                            onClick = {
                                val shuffled = activeTracks.shuffled()
                                trackViewModel.setQueue(shuffled)
                                trackViewModel.playTrack(shuffled.first())
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("library_shuffle_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                painter = painterResource(Hicon.Shuffle),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Shuffle", fontWeight = FontWeight.SemiBold)
                        }

                        SortButton(
                            currentSortMode = sortMode,
                            onSortModeChange = {
                                sortMode = it
                                prefs.setSortMode("downloaded", it)
                            },
                            primaryTextColor = primaryTextColor,
                            controlBgColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    }
                }
            }

            // Body: Either Empty State, Group List (Albums/Artists/Genres), or Track Rows
            if (sortedTracks.isEmpty()) {
                item(key = "library_empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LibraryMusic,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (trimmedQuery.isNotBlank()) "No matching tracks" else "Your local library is empty",
                            color = primaryTextColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (trimmedQuery.isNotBlank()) {
                                "Try searching by a different title, artist, album, or genre."
                            } else {
                                "Import audio files from your device to build your offline collection."
                            },
                            color = secondaryTextColor,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        if (trimmedQuery.isBlank()) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { launcher.launch(arrayOf("audio/*")) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Import Audio")
                            }
                        }
                    }
                }
            } else if (selectedTab != LibraryTab.ALL_TRACKS && selectedGroupName == null) {
                items(groupedSummaries, key = { "${selectedTab.name}_${it.name}" }) { group ->
                    val fallbackIcon = when (selectedTab) {
                        LibraryTab.ALBUMS -> Icons.Default.Album
                        LibraryTab.ARTISTS -> Icons.Default.Person
                        else -> Icons.Default.Category
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedGroupName = group.name }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!group.coverUrl.isNullOrBlank()) {
                            TrackCover(
                                coverUrl = group.coverUrl,
                                contentDescription = group.name,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(if (selectedTab == LibraryTab.ARTISTS) 26.dp else 12.dp))
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(if (selectedTab == LibraryTab.ARTISTS) 26.dp else 12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = fallbackIcon,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group.name,
                                color = primaryTextColor,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = group.subtitle,
                                color = secondaryTextColor,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                if (group.tracks.isNotEmpty()) {
                                    trackViewModel.setQueue(group.tracks)
                                    trackViewModel.playTrack(group.tracks.first())
                                }
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(Hicon.Play),
                                contentDescription = "Play ${group.name}",
                                tint = primaryColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            } else {
                items(activeTracks, key = { it.id }) { track ->
                    val isCurrent = currentTrack?.id == track.id
                    TrackItem(
                        track = track,
                        isPlaying = isCurrent && isPlaying,
                        isCurrentTrack = isCurrent,
                        onClick = {
                            trackViewModel.setQueue(activeTracks)
                            trackViewModel.playTrack(track)
                        },
                        onLikeToggle = { trackViewModel.toggleFavorite(track) },
                        onShowOptions = { showTrackMenu = track }
                    )
                }
            }
        }
    }

    // Track options sheet (wired completely to Playlist, Details, Queue, Favorite, and Delete)
    showTrackMenu?.let { track ->
        SongActionMenu(
            track = track,
            trackViewModel = trackViewModel,
            onDismiss = { showTrackMenu = null },
            showLibrary = false,
            onDetails = { showTrackDetails = it },
            onAddToPlaylist = { showAddToPlaylistTrack = it },
            onDeleteTrack = { showDeleteDialog = it }
        )
    }

    showTrackDetails?.let { track ->
        TrackDetailsDialog(track = track, onDismiss = { showTrackDetails = null })
    }

    showAddToPlaylistTrack?.let { track ->
        AddToPlaylistDialog(
            track = track,
            trackViewModel = trackViewModel,
            onDismissRequest = { showAddToPlaylistTrack = null }
        )
    }

    if (importState !is ImportState.Idle) {
        AlertDialog(
            onDismissRequest = {
                if (importState is ImportState.Completed || importState is ImportState.Failed) {
                    trackViewModel.dismissImportState()
                }
            },
            title = { Text(if (importState is ImportState.Importing) "Importing Audio..." else "Import Status") },
            text = {
                Column {
                    when (val state = importState) {
                        is ImportState.Importing -> {
                            Text("Importing: ${state.completed}/${state.total}")
                            Text("Current: ${state.currentFile}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            LinearProgressIndicator(
                                progress = { if (state.total > 0) state.completed.toFloat() / state.total else 0f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            )
                        }
                        is ImportState.Completed -> {
                            Text("Import completed.")
                            Text("Imported: ${state.imported}")
                            Text("Skipped: ${state.skipped}")
                            Text("Failed: ${state.failed}")
                        }
                        is ImportState.Failed -> {
                            Text("Import failed: ${state.message}", color = MaterialTheme.colorScheme.error)
                        }
                        else -> Unit
                    }
                }
            },
            confirmButton = {
                if (importState !is ImportState.Importing) {
                    TextButton(onClick = { trackViewModel.dismissImportState() }) {
                        Text("OK")
                    }
                }
            }
        )
    }

    showDeleteDialog?.let { track ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Delete Track") },
            text = { Text("Are you sure you want to remove \"${track.title}\" from your library?") },
            confirmButton = {
                TextButton(onClick = {
                    trackViewModel.deleteTrack(track)
                    showDeleteDialog = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun formatCollectionDuration(totalDurationMs: Long): String {
    val totalMinutes = (totalDurationMs / 60000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
}
