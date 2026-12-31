package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.example.ui.player.LocalPearMenuController
import com.example.ui.player.PearMenuAction
import com.example.ui.player.PearMenuSpec
import com.example.ui.player.pearMenuButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PlaybackPreferences
import com.example.data.Playlist
import com.example.ui.components.PearCollageArt
import com.example.ui.components.PearEmptyState
import com.example.ui.components.PearFilterChips
import com.example.ui.components.PearGutter
import com.example.ui.components.PearScreenScaffold
import com.example.ui.components.pearAppear
import com.example.ui.theme.AppTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Pear Music LibraryGrid/Playlists UI preserving 100% of Geet's playlist features:
 * - Create playlist with custom cover art ([CreatePlaylistDialog])
 * - Create playlist from local audio files (`createPlaylistWithTracks`)
 * - Live song counts and 2×2 collage artwork fallbacks
 * - Sort chips persisted in [PlaybackPreferences]
 * - Per-playlist quick menu: Play, Shuffle, Rename / Edit Cover Art, Delete
 */
@Composable
fun PlaylistsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPlaylist: (Long) -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues = PaddingValues(0.dp),
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialPlaylistsScreen(
            onNavigateBack = onNavigateBack,
            onNavigateToPlaylist = onNavigateToPlaylist,
            trackViewModel = trackViewModel,
            bottomInset = bottomInset,
        )
        return
    }
    val c = AppTheme.colors
    val scope = rememberCoroutineScope()
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val context = LocalContext.current
    val prefs = remember { PlaybackPreferences(context) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode("playlists")) }

    val sortedPlaylists = remember(playlists, sortMode) {
        val collator = java.text.Collator.getInstance().apply { strength = java.text.Collator.PRIMARY }
        when (sortMode) {
            SortMode.DATE_NEWEST -> playlists.sortedByDescending { it.id }
            SortMode.DATE_OLDEST -> playlists.sortedBy { it.id }
            SortMode.NAME_AZ -> playlists.sortedWith { p1, p2 -> collator.compare(p1.name.trim(), p2.name.trim()) }
            SortMode.NAME_ZA -> playlists.sortedWith { p1, p2 -> collator.compare(p2.name.trim(), p1.name.trim()) }
        }
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showCreateFromFilesDialog by remember { mutableStateOf(false) }
    var newFilesPlaylistName by remember { mutableStateOf("") }
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var editCandidate by remember { mutableStateOf<Playlist?>(null) }
    var deleteCandidate by remember { mutableStateOf<Playlist?>(null) }

    val createPlaylistPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris
            showCreateFromFilesDialog = true
        }
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismissRequest = { showCreateDialog = false },
            onCreatePlaylist = { name, artworkUri ->
                trackViewModel.createPlaylist(name, artworkUri)
            },
        )
    }

    if (showCreateFromFilesDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreateFromFilesDialog = false
                newFilesPlaylistName = ""
                selectedUris = emptyList()
            },
            title = { Text("New Playlist from ${selectedUris.size} files") },
            text = {
                OutlinedTextField(
                    value = newFilesPlaylistName,
                    onValueChange = { newFilesPlaylistName = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newFilesPlaylistName.isNotBlank()) {
                        trackViewModel.createPlaylistWithTracks(newFilesPlaylistName.trim(), selectedUris)
                    }
                    showCreateFromFilesDialog = false
                    newFilesPlaylistName = ""
                    selectedUris = emptyList()
                }) { Text("Create", color = c.accent, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateFromFilesDialog = false
                    newFilesPlaylistName = ""
                    selectedUris = emptyList()
                }) { Text("Cancel") }
            },
        )
    }

    editCandidate?.let { pl ->
        EditPlaylistDialog(
            initialName = pl.name,
            initialArtwork = pl.customArtworkUri,
            onDismissRequest = { editCandidate = null },
            onSave = { newName, newArtwork ->
                trackViewModel.renamePlaylist(pl.id, newName)
                if (newArtwork != pl.customArtworkUri) {
                    trackViewModel.updatePlaylistArtwork(pl.id, newArtwork.orEmpty())
                }
            },
        )
    }

    deleteCandidate?.let { pl ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete \"${pl.name}\"?") },
            text = { Text("This removes the playlist only. Your songs stay safely in Library.") },
            confirmButton = {
                TextButton(onClick = {
                    trackViewModel.deletePlaylist(pl.id)
                    deleteCandidate = null
                }) { Text("Delete", color = Color(0xFFFF453A)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            },
        )
    }

    PearScreenScaffold(
        title = "Playlists",
        bottomPadding = bottomInset.calculateBottomPadding(),
        backdropUrl = playlists.firstOrNull { !it.customArtworkUri.isNullOrBlank() }?.customArtworkUri,
        backdropGlow = true,
    ) {
        item(key = "new-playlist-row") {
            val isMaterial = com.example.ui.theme.isMaterialAppearance
            val matScheme = androidx.compose.material3.MaterialTheme.colorScheme
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { showCreateDialog = true }
                    .padding(start = PearGutter, end = PearGutter, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(if (isMaterial) com.example.ui.theme.MaterialTokens.radiusCover else 7.dp))
                        .background(
                            if (isMaterial) matScheme.primaryContainer
                            else if (c.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.05f)
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        null,
                        tint = if (isMaterial) matScheme.onPrimaryContainer else c.accent,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    "New Playlist…",
                    style = AppTheme.type.callout.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
                    color = c.accent,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { createPlaylistPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.testTag("playlist_from_files_button"),
                ) {
                    Text("From Files", style = AppTheme.type.footnote, color = c.secondaryLabel)
                }
            }
        }

        if (playlists.size > 1) {
            item(key = "sort") {
                PearFilterChips(
                    options = SortMode.entries,
                    selected = sortMode,
                    label = {
                        when (it) {
                            SortMode.DATE_NEWEST -> "Recent"
                            SortMode.DATE_OLDEST -> "Oldest"
                            SortMode.NAME_AZ -> "A–Z"
                            SortMode.NAME_ZA -> "Z–A"
                        }
                    },
                    onSelect = {
                        sortMode = it
                        prefs.setSortMode("playlists", it)
                    },
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
            }
        }

        if (sortedPlaylists.isEmpty()) {
            item(key = "empty") {
                PearEmptyState(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    title = "No playlists yet",
                    message = "Tap New Playlist above to organize your favorite tracks or create one from audio files.",
                    action = "Create Playlist" to { showCreateDialog = true },
                )
            }
        } else {
            itemsIndexed(sortedPlaylists, key = { _, p -> "pl-${p.id}" }) { i, playlist ->
                val plTracksFlow = remember(playlist.id) { trackViewModel.getTracksForPlaylist(playlist.id) }
                val plTracks by plTracksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                val trackCovers = remember(plTracks) {
                    plTracks.mapNotNull { it.coverUrl.trim().takeIf(String::isNotEmpty) }.distinct().take(4)
                }
                val covers = remember(playlist.customArtworkUri, trackCovers, plTracks) {
                    com.example.ui.components.resolvePlaylistCovers(playlist.customArtworkUri, plTracks)
                }
                var menuOpen by remember { mutableStateOf(false) }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .clickable { onNavigateToPlaylist(playlist.id.toLong()) }
                        .padding(start = PearGutter),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val isMaterialRow = com.example.ui.theme.isMaterialAppearance
                    Box(
                        Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(if (isMaterialRow) com.example.ui.theme.MaterialTokens.radiusCover else 8.dp))
                            .background(if (isMaterialRow) androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHigh else c.elevated),
                    ) {
                        PearCollageArt(
                            covers = covers,
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            iconSize = 26.dp,
                            fallbackCovers = trackCovers,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Box(Modifier.weight(1f).height(74.dp)) {
                        Row(
                            Modifier.fillMaxWidth().align(Alignment.CenterStart).padding(end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    playlist.name,
                                    style = AppTheme.type.callout.copy(fontSize = 17.sp),
                                    color = c.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${plTracks.size} ${if (plTracks.size == 1) "song" else "songs"}",
                                    style = AppTheme.type.subhead.copy(fontSize = 14.sp),
                                    color = c.secondaryLabel,
                                )
                            }
                            val menuController = LocalPearMenuController.current
                            Box {
                                if (menuController != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .pearMenuButton(controller = menuController) {
                                                PearMenuSpec(
                                                    title = playlist.name,
                                                    subtitle = "${plTracks.size} ${if (plTracks.size == 1) "song" else "songs"}",
                                                    artworkUrl = covers.firstOrNull() ?: trackCovers.firstOrNull(),
                                                    groups = listOf(
                                                        listOf(
                                                            PearMenuAction("Play", Icons.Rounded.PlayArrow) {
                                                                trackViewModel.playPlaylist(playlist.id.toLong())
                                                            },
                                                            PearMenuAction("Shuffle", Icons.Rounded.Shuffle) {
                                                                scope.launch {
                                                                    val list = trackViewModel.getTracksForPlaylist(playlist.id).first()
                                                                    if (list.isNotEmpty()) trackViewModel.playQueue(list.shuffled(), 0)
                                                                }
                                                            },
                                                        ),
                                                        listOf(
                                                            PearMenuAction("Edit Name & Cover", Icons.Rounded.Edit) {
                                                                editCandidate = playlist
                                                            },
                                                        ),
                                                        listOf(
                                                            PearMenuAction(
                                                                label = "Delete",
                                                                icon = Icons.Rounded.RemoveCircleOutline,
                                                                destructive = true,
                                                            ) {
                                                                deleteCandidate = playlist
                                                            },
                                                        ),
                                                    ),
                                                )
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.MoreHoriz,
                                            contentDescription = "Playlist options",
                                            tint = c.secondaryLabel,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                } else {
                                    IconButton(onClick = { menuOpen = true }) {
                                        Icon(
                                            Icons.Rounded.MoreHoriz,
                                            contentDescription = "Playlist options",
                                            tint = c.secondaryLabel,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                        DropdownMenuItem(
                                            text = { Text("Play") },
                                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null) },
                                            onClick = {
                                                menuOpen = false
                                                trackViewModel.playPlaylist(playlist.id.toLong())
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Shuffle") },
                                            leadingIcon = { Icon(Icons.Rounded.Shuffle, null) },
                                            onClick = {
                                                menuOpen = false
                                                scope.launch {
                                                    val list = trackViewModel.getTracksForPlaylist(playlist.id).first()
                                                    if (list.isNotEmpty()) trackViewModel.playQueue(list.shuffled(), 0)
                                                }
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Edit Name & Cover") },
                                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                            onClick = {
                                                menuOpen = false
                                                editCandidate = playlist
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Delete", color = Color(0xFFFF453A)) },
                                            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = Color(0xFFFF453A)) },
                                            onClick = {
                                                menuOpen = false
                                                deleteCandidate = playlist
                                            },
                                        )
                                    }
                                }
                            }
                            Icon(Icons.Rounded.ChevronRight, null, tint = c.tertiaryLabel, modifier = Modifier.size(22.dp))
                        }
                        if (i != sortedPlaylists.lastIndex) {
                            HorizontalDivider(
                                Modifier.align(Alignment.BottomStart),
                                thickness = 0.5.dp,
                                color = c.separator.copy(alpha = if (c.isDark) 0.55f else 0.7f),
                            )
                        }
                    }
                }
            }
        }
    }
}
