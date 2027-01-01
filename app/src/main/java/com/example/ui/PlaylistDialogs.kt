package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ui.components.Hicon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.Playlist
import com.example.data.Track
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import kotlinx.coroutines.launch


private suspend fun persistPlaylistArtwork(context: android.content.Context, uri: Uri): String =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val dir = java.io.File(context.filesDir, "playlist_covers").apply { mkdirs() }
        val target = java.io.File(dir, "playlist_cover_${System.currentTimeMillis()}.jpg")
        val tmp = java.io.File(dir, "${target.name}.tmp")
        runCatching {
            val input = context.contentResolver.openInputStream(uri) ?: return@runCatching uri.toString()
            input.use { src ->
                java.io.FileOutputStream(tmp).use { dst ->
                    src.copyTo(dst)
                    dst.flush()
                }
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            "file://${target.absolutePath}"
        }.getOrElse {
            runCatching { tmp.delete() }
            uri.toString()
        }
    }

@Composable
fun CreatePlaylistDialog(
    onDismissRequest: () -> Unit,
    onCreatePlaylist: (String, String?) -> Unit
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialCreatePlaylistDialog(
            onDismissRequest = onDismissRequest,
            onCreatePlaylist = onCreatePlaylist,
        )
        return
    }
    var text by remember { mutableStateOf("") }
    var selectedArtworkUri by remember { mutableStateOf<Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val context = LocalView.current.context
    val scope = rememberCoroutineScope()
    
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            // Persist permissions
            try {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {}
            selectedArtworkUri = it
        }
    }
    val view = LocalView.current

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismissRequest() },
        icon = {
            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = {
            Text("Create New Playlist", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (selectedArtworkUri != null) {
                    AsyncImage(
                        model = selectedArtworkUri,
                        contentDescription = "Cover Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(100.dp).clip(RoundedCornerShape(8.dp)).clickable {
                            imagePickerLauncher.launch(arrayOf("image/*"))
                        }
                    )
                } else {
                    OutlinedButton(onClick = { imagePickerLauncher.launch(arrayOf("image/*")) }) {
                        Text("Add Cover Art")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isNotBlank() && !isSaving) {
                        isSaving = true
                        val trimmed = text.trim()
                        val uriToPersist = selectedArtworkUri
                        try { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) } catch (e: Exception) {}
                        scope.launch {
                            val savedArt = uriToPersist?.let { persistPlaylistArtwork(context, it) }
                            onCreatePlaylist(trimmed, savedArt)
                            onDismissRequest()
                        }
                    }
                },
                enabled = text.isNotBlank() && !isSaving
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditPlaylistDialog(
    initialName: String,
    initialArtwork: String?,
    onDismissRequest: () -> Unit,
    onSave: (String, String?) -> Unit
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialEditPlaylistDialog(
            initialName = initialName,
            initialArtwork = initialArtwork,
            onDismissRequest = onDismissRequest,
            onSave = onSave,
        )
        return
    }
    var text by remember { mutableStateOf(initialName) }
    var selectedArtworkUri by remember { mutableStateOf<Uri?>(initialArtwork?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }) }
    var pickedNewArtwork by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    val view = LocalView.current
    val context = view.context
    val scope = rememberCoroutineScope()
    
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {}
            selectedArtworkUri = it
            pickedNewArtwork = true
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismissRequest() },
        icon = {
            Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = {
            Text("Edit Playlist", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (selectedArtworkUri != null) {
                    AsyncImage(
                        model = selectedArtworkUri,
                        contentDescription = "Cover Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(100.dp).clip(RoundedCornerShape(8.dp)).clickable {
                            imagePickerLauncher.launch(arrayOf("image/*"))
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = {
                        selectedArtworkUri = null
                        pickedNewArtwork = false
                    }) {
                        Text("Remove Art")
                    }
                } else {
                    OutlinedButton(onClick = { imagePickerLauncher.launch(arrayOf("image/*")) }) {
                        Text("Change Cover Art")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("New Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isNotBlank() && !isSaving) {
                        isSaving = true
                        val trimmed = text.trim()
                        val uriToSave = selectedArtworkUri
                        val shouldPersist = pickedNewArtwork && uriToSave != null
                        try { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) } catch (e: Exception) {}
                        scope.launch {
                            val savedArt = if (shouldPersist) persistPlaylistArtwork(context, uriToSave!!) else uriToSave?.toString()
                            onSave(trimmed, savedArt)
                            onDismissRequest()
                        }
                    }
                },
                enabled = text.isNotBlank() && !isSaving
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest, enabled = !isSaving) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddToPlaylistDialog(
    track: Track,
    trackViewModel: TrackViewModel,
    onDismissRequest: () -> Unit
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialAddToPlaylistDialog(
            track = track,
            trackViewModel = trackViewModel,
            onDismissRequest = onDismissRequest,
        )
        return
    }
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }
    val view = LocalView.current

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismissRequest = { showCreateDialog = false },
            onCreatePlaylist = { name, it ->
                trackViewModel.createPlaylist(name, it)
            }
        )
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add to Playlist",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Track: ${track.title}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create New Playlist")
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (playlists.isEmpty()) {
                    Text(
                        text = "No playlists created yet.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                    ) {
                        items(playlists) { playlist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        try { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) } catch (e: Exception) {}
                                        trackViewModel.addTrackToPlaylist(playlist.id, track.id)
                                        onDismissRequest()
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = playlist.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailDialog(
    playlist: Playlist,
    trackViewModel: TrackViewModel,
    onDismissRequest: () -> Unit
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialPlaylistDetailDialog(
            playlist = playlist,
            trackViewModel = trackViewModel,
            onDismissRequest = onDismissRequest,
        )
        return
    }
    val tracksState = remember(playlist.id) {
        trackViewModel.getTracksForPlaylist(playlist.id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val tracks = tracksState.value
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val view = LocalView.current

    if (showRenameDialog) {
        EditPlaylistDialog(
            initialName = playlist.name,
            initialArtwork = playlist.customArtworkUri,
            onDismissRequest = { showRenameDialog = false },
            onSave = { newName, newArtwork ->
                trackViewModel.renamePlaylist(playlist.id, newName)
                if (newArtwork != playlist.customArtworkUri) {
                    if (newArtwork != null) {
                        trackViewModel.updatePlaylistArtwork(playlist.id, newArtwork)
                    } else {
                        // Need a way to clear artwork, passing empty or handling null
                        trackViewModel.updatePlaylistArtwork(playlist.id, "")
                    }
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Playlist") },
            text = { Text("Are you sure you want to delete '${playlist.name}'? Tracks will remain in your library.") },
            confirmButton = {
                Button(
                    onClick = {
                        try { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) } catch (e: Exception) {}
                        trackViewModel.deletePlaylist(playlist.id)
                        showDeleteConfirm = false
                        onDismissRequest()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Top Header with Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playlist.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${tracks.size} tracks",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row {
                        IconButton(onClick = { showRenameDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Rename", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                        IconButton(onClick = onDismissRequest) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (tracks.isNotEmpty()) {
                    Button(
                        onClick = {
                            try { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) } catch (e: Exception) {}
                            trackViewModel.playQueue(tracks, 0)
                            trackViewModel.showPlayerBottomSheet()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(painter = painterResource(Hicon.Play), contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Play All")
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (tracks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No tracks in this playlist.\nLong press or tap menu on any track in your library to add it here.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                    ) {
                        items(tracks.size, key = { idx -> tracks[idx].id }) { idx ->
                            val track = tracks[idx]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        try { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) } catch (e: Exception) {}
                                        trackViewModel.playQueue(tracks, idx)
                                        trackViewModel.showPlayerBottomSheet()
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TrackCover(coverUrl = track.coverUrl, contentDescription = null, modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp)))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        trackViewModel.removeTrackFromPlaylist(playlist.id, track.id)
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove from playlist",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
