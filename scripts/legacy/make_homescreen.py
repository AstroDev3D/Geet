import re

content = """package com.example.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavigateToPlayer: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    trackViewModel: TrackViewModel? = null
) {
    val searchQuery by trackViewModel?.searchQuery?.collectAsStateWithLifecycle(initialValue = "") ?: remember { mutableStateOf("") }
    val tracks by trackViewModel?.tracks?.collectAsStateWithLifecycle(initialValue = emptyList()) ?: remember { mutableStateOf(emptyList()) }
    val currentTrack by trackViewModel?.currentTrack?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val isPlaying by trackViewModel?.isPlaying?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }

    var showAddToPlaylistTrack by remember { mutableStateOf<com.example.data.Track?>(null) }
    var selectedPlaylistDetail by remember { mutableStateOf<com.example.data.Playlist?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf<com.example.data.Track?>(null) }
    var showTrackMenu by remember { mutableStateOf<com.example.data.Track?>(null) }

    val filteredTracks = tracks

    val context = LocalContext.current
    val importState by trackViewModel?.importState?.collectAsStateWithLifecycle(initialValue = com.example.ui.ImportState.Idle) ?: remember { mutableStateOf(com.example.ui.ImportState.Idle) }

    var isPodcastUpload by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            for (uri in uris) {
                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (e: Exception) {
                    android.util.Log.w("HomeScreen", "Failed to take persistable URI permission for $uri", e)
                }
            }
            trackViewModel?.addTracksFromUris(context, uris, isPodcastUpload)
        }
    }

    val fallbackBgColor = Color(0xFF000000)
    val firstTrackCover = filteredTracks.firstOrNull()?.coverUrl
    val dominantColorRaw = rememberDominantColor(
        context = context,
        imageUrl = firstTrackCover,
        defaultColor = fallbackBgColor
    )
    val useDynamicColors by trackViewModel?.useDynamicColors?.collectAsStateWithLifecycle(initialValue = true) ?: remember { mutableStateOf(true) }
    val dominantColor = if (useDynamicColors && filteredTracks.isNotEmpty()) dominantColorRaw else fallbackBgColor

    val domHsl = FloatArray(3)
    ColorUtils.colorToHSL(dominantColor.toArgb(), domHsl)
    domHsl[1] = domHsl[1].coerceAtMost(0.4f)
    domHsl[2] = 0.15f
    val bgTopColor = Color(ColorUtils.HSLToColor(domHsl))
    domHsl[2] = 0.02f
    val bgBottomColor = Color(ColorUtils.HSLToColor(domHsl))

    val accentHsl = FloatArray(3)
    ColorUtils.colorToHSL(dominantColor.toArgb(), accentHsl)
    accentHsl[1] = accentHsl[1].coerceAtLeast(0.3f)
    accentHsl[2] = 0.7f
    val accentColor = Color(ColorUtils.HSLToColor(accentHsl))
    
    val primaryTextColor = Color.White
    val secondaryTextColor = Color(0xFFAAAAAA)
    val controlBgColor = Color(0xFF1E1E1E)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Top Background Gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(bgTopColor, bgBottomColor)
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp) // space for mini player
        ) {
            item {
                Spacer(modifier = Modifier.height(48.dp))
                
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { /* Back or Menu */ }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = primaryTextColor)
                    }
                    Row {
                        IconButton(onClick = { launcher.launch(arrayOf("audio/*")) }) {
                            Icon(Icons.Default.Add, contentDescription = "Add Audio", tint = primaryTextColor)
                        }
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = primaryTextColor)
                        }
                        IconButton(onClick = { /* Search */ }) {
                            Icon(Icons.Default.Search, contentDescription = "Search", tint = primaryTextColor)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                // Large Artwork
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = firstTrackCover,
                        contentDescription = "Collection Art",
                        modifier = Modifier
                            .size(260.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                // Collection Info
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Downloaded",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Shuffle and Play Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { 
                                trackViewModel?.setQueue(filteredTracks)
                                trackViewModel?.toggleShuffle()
                                if (filteredTracks.isNotEmpty()) {
                                    trackViewModel?.playTrack(filteredTracks.random())
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = controlBgColor),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = null, tint = primaryTextColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Shuffle", color = primaryTextColor, fontWeight = FontWeight.SemiBold)
                        }
                        
                        Spacer(modifier = Modifier.width(16.dp))
                        
                        Button(
                            onClick = { 
                                if (filteredTracks.isNotEmpty()) {
                                    trackViewModel?.setQueue(filteredTracks)
                                    trackViewModel?.playTrack(filteredTracks.first())
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Play", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                        
                        Spacer(modifier = Modifier.width(16.dp))
                        
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(controlBgColor)
                                .clickable { },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More Options", tint = primaryTextColor)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Stats
                    val totalDurationMs = filteredTracks.sumOf { it.durationMs }
                    val hours = totalDurationMs / 3600000
                    val minutes = (totalDurationMs % 3600000) / 60000
                    val durationText = if (hours > 0) "$hours:$minutes:00" else "$minutes:00"
                    
                    Text(
                        text = "${filteredTracks.size} songs • $durationText",
                        color = secondaryTextColor,
                        fontSize = 14.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // About Section
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                    Text("About", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = primaryTextColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Downloaded is a personalized collection featuring ${filteredTracks.size} songs. Total listening time is $durationText. This playlist is automatically curated for your musical enjoyment.",
                        color = secondaryTextColor,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Date added sort
                Row(modifier = Modifier.padding(horizontal = 24.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(controlBgColor)
                            .clickable { }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Date added", color = primaryTextColor, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Sort", tint = primaryTextColor, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // Song List
            itemsIndexed(filteredTracks) { index, track ->
                val isPlayingTrack = currentTrack?.id == track.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isPlayingTrack) controlBgColor.copy(alpha = 0.3f) else Color.Transparent)
                        .combinedClickable(
                            onClick = {
                                trackViewModel?.setQueue(filteredTracks)
                                trackViewModel?.playTrack(track)
                            },
                            onLongClick = { showTrackMenu = track }
                        )
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Artwork
                    Box {
                        AsyncImage(
                            model = track.coverUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            contentScale = ContentScale.Crop
                        )
                        if (isPlayingTrack) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Black.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    // Titles
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = if (isPlayingTrack) accentColor else primaryTextColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (track.isFavorite) {
                                Icon(Icons.Default.Favorite, contentDescription = null, tint = accentColor, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            // Codec badge mock or true
                            val codecText = track.codec ?: track.mimeType?.substringAfter("audio/")?.uppercase()
                            val isLossless = codecText?.contains("FLAC", ignoreCase = true) == true || codecText?.contains("ALAC", ignoreCase = true) == true || codecText?.contains("WAV", ignoreCase = true) == true
                            if (isLossless) {
                                Box(
                                    modifier = Modifier
                                        .background(controlBgColor, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("LOSSLESS", fontSize = 8.sp, color = secondaryTextColor, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            
                            val durSecs = track.durationMs / 1000
                            val durStr = String.format("%d:%02d", durSecs / 60, durSecs % 60)
                            Text(
                                text = "${track.artist} • $durStr",
                                color = secondaryTextColor,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    
                    IconButton(onClick = { showTrackMenu = track }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More", tint = secondaryTextColor)
                    }
                }
            }
        }
    }

    if (showTrackMenu != null) {
        val track = showTrackMenu!!
        ModalBottomSheet(
            onDismissRequest = { showTrackMenu = null },
            containerColor = Color(0xFF1E1E1E)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp)) {
                val isFav = track.isFavorite
                val options = listOf(
                    "Play Next" to Icons.Default.PlaylistPlay,
                    "Add to Queue" to Icons.Default.QueueMusic,
                    if (isFav) "Remove from Favorites" to Icons.Default.FavoriteBorder else "Add to Favorites" to Icons.Default.Favorite,
                    "Add to Playlist" to Icons.Default.PlaylistAdd,
                    "Delete Track" to Icons.Default.Delete
                )
                options.forEach { (text, icon) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (text) {
                                    "Play Next" -> { /* Add to next */ }
                                    "Add to Queue" -> { /* Add to queue */ }
                                    "Remove from Favorites", "Add to Favorites" -> trackViewModel?.toggleFavorite(track)
                                    "Add to Playlist" -> showAddToPlaylistTrack = track
                                    "Delete Track" -> showDeleteDialog = track
                                }
                                showTrackMenu = null
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = if (text.contains("Favorite") && isFav) accentColor else Color.White)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text, color = Color.White, fontSize = 16.sp)
                    }
                }
            }
        }
    }

    if (importState !is com.example.ui.ImportState.Idle) {
        AlertDialog(
            onDismissRequest = { 
                if (importState is com.example.ui.ImportState.Completed || importState is com.example.ui.ImportState.Failed) {
                    trackViewModel?.dismissImportState()
                }
            },
            title = { Text(if (importState is com.example.ui.ImportState.Importing) "Importing..." else "Import Status") },
            text = {
                Column {
                    when (val state = importState) {
                        is com.example.ui.ImportState.Importing -> {
                            Text("Importing: ${state.completed}/${state.total}")
                            Text("Current: ${state.currentFile}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            LinearProgressIndicator(
                                progress = { if (state.total > 0) state.completed.toFloat() / state.total else 0f },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            )
                        }
                        is com.example.ui.ImportState.Completed -> {
                            Text("Import completed.")
                            Text("Imported: ${state.imported}")
                            Text("Skipped: ${state.skipped}")
                            Text("Failed: ${state.failed}")
                        }
                        is com.example.ui.ImportState.Failed -> {
                            Text("Import failed: ${state.message}", color = MaterialTheme.colorScheme.error)
                        }
                        else -> {}
                    }
                }
            },
            confirmButton = {
                if (importState !is com.example.ui.ImportState.Importing) {
                    TextButton(onClick = { trackViewModel?.dismissImportState() }) {
                        Text("OK")
                    }
                }
            }
        )
    }

    showAddToPlaylistTrack?.let { safeTrack ->
        if (trackViewModel != null) {
            AddToPlaylistDialog(
                track = safeTrack,
                trackViewModel = trackViewModel,
                onDismissRequest = { showAddToPlaylistTrack = null }
            )
        }
    }
    
    if (showDeleteDialog != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Delete Track") },
            text = { Text("Are you sure you want to delete ${showDeleteDialog!!.title}?") },
            confirmButton = {
                TextButton(onClick = {
                    trackViewModel?.deleteTrack(showDeleteDialog!!)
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
"""

with open('app/src/main/java/com/example/ui/HomeScreen.kt', 'w') as f:
    f.write(content)

