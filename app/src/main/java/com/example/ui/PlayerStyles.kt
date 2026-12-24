package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ClassicPlayer(trackViewModel: TrackViewModel, onNavigateBack: () -> Unit) {
    // Just delegating to the old PlayerScreen logic we had, we can just use a simplified version here.
    val track by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TrackCover(
            coverUrl = track?.coverUrl,
            contentDescription = null,
            modifier = Modifier.size(300.dp)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(track?.title ?: "Unknown", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(track?.artist ?: "Artist", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        
        Spacer(modifier = Modifier.height(32.dp))
        // Player controls (play, pause, next, prev)
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { trackViewModel.playPrevious() }) { Text("Prev") }
            Button(onClick = { trackViewModel.togglePlayPause() }) { Text("Play/Pause") }
            Button(onClick = { trackViewModel.playNext() }) { Text("Next") }
        }
    }
}

@Composable
fun GesturePlayer(trackViewModel: TrackViewModel, onNavigateBack: () -> Unit) {
    val track by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        TrackCover(coverUrl = track?.coverUrl, contentDescription = null, modifier = Modifier.fillMaxSize())
        Box(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.5f)))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(track?.title ?: "Unknown", style = MaterialTheme.typography.displaySmall, color = androidx.compose.ui.graphics.Color.White)
            Text("Swipe to change tracks", color = androidx.compose.ui.graphics.Color.White)
        }
    }
}

@Composable
fun EditorialPlayer(trackViewModel: TrackViewModel, onNavigateBack: () -> Unit) {
    ClassicPlayer(trackViewModel, onNavigateBack)
}

@Composable
fun PosterPlayer(trackViewModel: TrackViewModel, onNavigateBack: () -> Unit) {
    ClassicPlayer(trackViewModel, onNavigateBack)
}

@Composable
fun BentoPlayer(trackViewModel: TrackViewModel, onNavigateBack: () -> Unit) {
    ClassicPlayer(trackViewModel, onNavigateBack)
}

@Composable
fun StickerPlayer(trackViewModel: TrackViewModel, onNavigateBack: () -> Unit) {
    ClassicPlayer(trackViewModel, onNavigateBack)
}

@Composable
fun MorphPlayer(trackViewModel: TrackViewModel, onNavigateBack: () -> Unit) {
    ClassicPlayer(trackViewModel, onNavigateBack)
}

@Composable
fun DialPlayer(trackViewModel: TrackViewModel, onNavigateBack: () -> Unit) {
    ClassicPlayer(trackViewModel, onNavigateBack)
}
