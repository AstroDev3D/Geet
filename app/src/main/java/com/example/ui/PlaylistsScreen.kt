package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PlaybackPreferences
import com.example.data.Playlist
import com.example.ui.components.PearArtwork
import com.example.ui.components.PearEmptyState
import com.example.ui.components.PearFilterChips
import com.example.ui.components.PearGutter
import com.example.ui.components.PearScreenScaffold
import com.example.ui.components.pearAppear
import com.example.ui.theme.AppTheme

@Composable
fun PlaylistsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPlaylist: (Long) -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues = PaddingValues(0.dp),
) {
    val c = AppTheme.colors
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
    var newPlaylistName by remember { mutableStateOf("") }
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var deleteCandidate by remember { mutableStateOf<Playlist?>(null) }

    val createPlaylistPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris
            showCreateDialog = true
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        trackViewModel.createPlaylistWithTracks(newPlaylistName.trim(), selectedUris)
                    }
                    showCreateDialog = false
                    newPlaylistName = ""
                    selectedUris = emptyList()
                }) { Text("Create", color = c.accent, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateDialog = false
                    newPlaylistName = ""
                    selectedUris = emptyList()
                }) { Text("Cancel") }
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
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (c.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.05f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Add, null, tint = c.accent, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    "New Playlist…",
                    style = AppTheme.type.callout.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
                    color = c.accent,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { createPlaylistPicker.launch(arrayOf("audio/*")) }) {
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
                    message = "Tap New Playlist above to organize your favorite tracks.",
                    action = "Create Playlist" to { showCreateDialog = true },
                )
            }
        } else {
            itemsIndexed(sortedPlaylists, key = { _, p -> "pl-${p.id}" }) { i, playlist ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .pearAppear(i.coerceAtMost(8))
                        .clickable { onNavigateToPlaylist(playlist.id.toLong()) }
                        .padding(start = PearGutter),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PearArtwork(
                        coverUrl = playlist.customArtworkUri,
                        modifier = Modifier.size(58.dp),
                        corner = 7.dp,
                    )
                    Spacer(Modifier.width(14.dp))
                    Box(Modifier.weight(1f).height(74.dp)) {
                        Row(
                            Modifier.fillMaxWidth().align(Alignment.CenterStart).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                playlist.name,
                                style = AppTheme.type.callout.copy(fontSize = 17.sp),
                                color = c.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { deleteCandidate = playlist }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = c.tertiaryLabel, modifier = Modifier.size(20.dp))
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
