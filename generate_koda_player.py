import os

def write_file(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        f.write(content)

# PlayerStyle.kt
write_file("app/src/main/java/com/example/ui/player/PlayerStyle.kt", """package com.example.ui.player

enum class PlayerStyle {
    CLASSIC,
    GESTURE,
    EDITORIAL,
    POSTER,
    BENTO,
    STICKER,
    MORPH,
    DIAL
}
""")

# PlayerScreen.kt
write_file("app/src/main/java/com/example/ui/player/PlayerScreen.kt", """package com.example.ui.player

import androidx.compose.runtime.Composable
import com.example.ui.TrackViewModel
import androidx.compose.foundation.layout.*

@Composable
fun PlayerScreen(
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel
) {
    // This file might not be used directly if we use ExpandablePlayer as overlay,
    // but preserving the signature to avoid breaking MainActivity composable("player")
    Box(modifier = Modifier.fillMaxSize()) {
        // Player content handled globally now
    }
}
""")

# ExpandablePlayer.kt
write_file("app/src/main/java/com/example/ui/player/ExpandablePlayer.kt", """package com.example.ui.player

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.TrackViewModel
import com.example.ui.components.MiniPlayer

@Composable
fun ExpandablePlayer(
    trackViewModel: TrackViewModel,
    isExpanded: Boolean,
    onExpandChange: (Boolean) -> Unit
) {
    val expandProgress = animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "expandProgress"
    )

    val progress = expandProgress.value

    if (progress > 0f) {
        PredictiveBackHandler(enabled = isExpanded) { flow ->
            // handle predictive back if needed
            onExpandChange(false)
        }
    }

    val height = 80.dp // collapsed height
    val horizontalPadding = 16.dp * (1f - progress)
    val cornerRadius = 40.dp * (1f - progress)
    val bottomPadding = 20.dp * (1f - progress)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, bottom = bottomPadding)
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { },
                    onDrag = { change, dragAmount -> 
                        change.consume()
                        if (dragAmount.y > 50 && isExpanded) {
                            onExpandChange(false)
                        } else if (dragAmount.y < -50 && !isExpanded) {
                            onExpandChange(true)
                        }
                    }
                )
            }
    ) {
        // Mini Player fades out
        if (progress < 1f) {
            Box(modifier = Modifier.alpha(1f - progress)) {
                MiniPlayer(trackViewModel, { onExpandChange(true) }, Modifier)
            }
        }
        
        // Full Player fades in
        if (progress > 0f) {
            Box(modifier = Modifier.alpha(progress)) {
                FullPlayerContent(trackViewModel, onExpandChange)
            }
        }
    }
}

@Composable
fun FullPlayerContent(trackViewModel: TrackViewModel, onExpandChange: (Boolean) -> Unit) {
    // Dispatch to PlayerStyle
    val playerStyle by trackViewModel.playerStyle.collectAsState()
    
    Crossfade(
        targetState = playerStyle,
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "PlayerStyleSwap"
    ) { style ->
        when (style) {
            PlayerStyle.CLASSIC -> ClassicPlayerSheetContent(trackViewModel, onExpandChange)
            PlayerStyle.GESTURE -> ClassicPlayerSheetContent(trackViewModel, onExpandChange) // TODO
            PlayerStyle.EDITORIAL -> ClassicPlayerSheetContent(trackViewModel, onExpandChange) // TODO
            PlayerStyle.POSTER -> ClassicPlayerSheetContent(trackViewModel, onExpandChange) // TODO
            PlayerStyle.BENTO -> ClassicPlayerSheetContent(trackViewModel, onExpandChange) // TODO
            PlayerStyle.STICKER -> ClassicPlayerSheetContent(trackViewModel, onExpandChange) // TODO
            PlayerStyle.MORPH -> ClassicPlayerSheetContent(trackViewModel, onExpandChange) // TODO
            PlayerStyle.DIAL -> ClassicPlayerSheetContent(trackViewModel, onExpandChange) // TODO
        }
    }
}
""")

# ClassicPlayerSheetContent.kt
write_file("app/src/main/java/com/example/ui/player/ClassicPlayerSheetContent.kt", """package com.example.ui.player

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.TrackViewModel
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Repeat

@Composable
fun ClassicPlayerSheetContent(trackViewModel: TrackViewModel, onExpandChange: (Boolean) -> Unit) {
    val track by trackViewModel.currentTrack.collectAsState()
    val isPlaying by trackViewModel.isPlaying.collectAsState()
    
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        IconButton(onClick = { onExpandChange(false) }) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Collapse player")
        }
        
        Spacer(modifier = Modifier.weight(1f))
        
        Text(text = track?.title ?: "No track playing", style = MaterialTheme.typography.headlineMedium)
        Text(text = track?.artist ?: "Unknown Artist", style = MaterialTheme.typography.bodyLarge)
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { /* TODO shuffle */ }) {
                Icon(Icons.Default.Shuffle, contentDescription = "Shuffle")
            }
            IconButton(onClick = { trackViewModel.skipToPrevious() }) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous")
            }
            FilledIconButton(onClick = { trackViewModel.togglePlayPause() }, modifier = Modifier.size(64.dp)) {
                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (isPlaying) "Pause" else "Play", modifier = Modifier.size(32.dp))
            }
            IconButton(onClick = { trackViewModel.skipToNext() }) {
                Icon(Icons.Default.SkipNext, contentDescription = "Next")
            }
            IconButton(onClick = { /* TODO repeat */ }) {
                Icon(Icons.Default.Repeat, contentDescription = "Repeat")
            }
        }
        
        Spacer(modifier = Modifier.weight(1f))
    }
}
""")

print("Generated player files")
