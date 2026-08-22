package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.Track
import com.example.data.Playlist
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel?
) {
    val playlists by trackViewModel?.playlists?.collectAsStateWithLifecycle(initialValue = emptyList()) ?: remember { mutableStateOf(emptyList()) }
    val playlist = playlists.find { it.id == playlistId.toInt() }
    
    val tracksFlow = remember(playlistId) { trackViewModel?.getTracksForPlaylist(playlistId.toInt()) }
    val tracks by tracksFlow?.collectAsStateWithLifecycle(initialValue = emptyList()) ?: remember { mutableStateOf(emptyList()) }
    
    val currentTrack by trackViewModel?.currentTrack?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val isPlaying by trackViewModel?.isPlaying?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }

    var showTrackMenu by remember { mutableStateOf<Track?>(null) }
    var showAddToPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    val bgColor = Color(0xFF121212)
    val headerColor = Color(0xFF282828)
    val primaryTextColor = Color.White
    val secondaryTextColor = Color.White.copy(alpha = 0.6f)
    val controlBgColor = Color(0xFF333333)
    val accentColor = Color(0xFFBB86FC)

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        if (playlist == null) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Playlist not found", color = primaryTextColor)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onNavigateBack) { Text("Go Back") }
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth().background(Brush.verticalGradient(colors = listOf(headerColor, bgColor))).padding(top = 48.dp, bottom = 24.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onNavigateBack) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = primaryTextColor)
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        
                        Row(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                            Surface(shape = RoundedCornerShape(16.dp), color = controlBgColor, modifier = Modifier.size(120.dp)) {
                                if (tracks.isNotEmpty()) {
                                    TrackCover(coverUrl = tracks.first().coverUrl, contentDescription = null, modifier = Modifier.fillMaxSize())
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.QueueMusic, contentDescription = null, tint = secondaryTextColor, modifier = Modifier.size(48.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(24.dp))
                            Column(verticalArrangement = Arrangement.Center, modifier = Modifier.height(120.dp)) {
                                Text(
                                    text = playlist.name,
                                    color = primaryTextColor,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                val totalDurSecs = tracks.sumOf { it.durationMs } / 1000
                                val totalDurStr = if (totalDurSecs > 3600) {
                                    String.format("%d:%02d:%02d", totalDurSecs / 3600, (totalDurSecs % 3600) / 60, totalDurSecs % 60)
                                } else {
                                    String.format("%d:%02d", totalDurSecs / 60, totalDurSecs % 60)
                                }
                                Text(
                                    text = "${tracks.size} songs • $totalDurStr",
                                    color = secondaryTextColor,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Button(
                                onClick = {
                                    if (tracks.isNotEmpty()) {
                                        trackViewModel?.setQueue(tracks.shuffled())
                                        trackViewModel?.playTrack(tracks.random())
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = controlBgColor),
                                shape = CircleShape,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Shuffle, contentDescription = null, tint = primaryTextColor)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Shuffle", color = primaryTextColor)
                            }
                            Button(
                                onClick = {
                                    if (tracks.isNotEmpty()) {
                                        trackViewModel?.setQueue(tracks)
                                        trackViewModel?.playTrack(tracks.first())
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = primaryTextColor),
                                shape = CircleShape,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = bgColor)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Play", color = bgColor)
                            }
                        }
                    }
                }
            }
            
            items(tracks) { track ->
                val isPlayingTrack = currentTrack?.id == track.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                trackViewModel?.setQueue(tracks)
                                trackViewModel?.playTrack(track)
                            },
                            onLongClick = { showTrackMenu = track }
                        )
                        .background(if (isPlayingTrack) Color.White.copy(alpha = 0.05f) else Color.Transparent)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(50.dp)) {
                        TrackCover(coverUrl = track.coverUrl, contentDescription = null, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)))
                    }
                    Spacer(modifier = Modifier.width(16.dp))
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
                        Text(
                            text = track.artist,
                            color = secondaryTextColor,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                    "Remove from Playlist" to Icons.Default.RemoveCircleOutline
                )
                options.forEach { (text, icon) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (text) {
                                    "Play Next" -> { /* Implement play next */ }
                                    "Add to Queue" -> { /* Implement add to queue */ }
                                    "Remove from Favorites", "Add to Favorites" -> trackViewModel?.toggleFavorite(track)
                                    "Add to Playlist" -> showAddToPlaylistTrack = track
                                    "Remove from Playlist" -> {
                                        trackViewModel?.removeTrackFromPlaylist(playlistId.toInt(), track.id)
                                        showTrackMenu = null
                                    }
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
    
    showAddToPlaylistTrack?.let { safeTrack ->
        if (trackViewModel != null) {
            AddToPlaylistDialog(
                track = safeTrack,
                trackViewModel = trackViewModel,
                onDismissRequest = { showAddToPlaylistTrack = null }
            )
        }
    }
}
