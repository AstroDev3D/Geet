package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.material.icons.filled.MusicNote
import com.example.data.Track
import kotlinx.coroutines.launch



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(onDismiss: () -> Unit, trackViewModel: TrackViewModel) {
    val queue by trackViewModel.queue.collectAsStateWithLifecycle()
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        modifier = Modifier.fillMaxHeight(0.85f)
    ) {
Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Playing Next", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                TextButton(onClick = { trackViewModel.clearQueue() }) {
                    Text("Clear", color = Color(0xFFB39DDB))
                }
            }
            
            LazyColumn(modifier = Modifier.fillMaxSize()) {

                itemsIndexed(queue) { index, track ->
                    val isCurrent = track.id == currentTrack?.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .clickable { trackViewModel.playTrack(track) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackCover(
                            coverUrl = track.coverUrl,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, color = if (isCurrent) Color(0xFFB39DDB) else Color.White, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, color = Color.Gray, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (index > 0) {
                            IconButton(onClick = { trackViewModel.reorderQueue(index, index - 1) }) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move Up", tint = Color.Gray)
                            }
                        }
                        if (index < queue.size - 1) {
                            IconButton(onClick = { trackViewModel.reorderQueue(index, index + 1) }) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move Down", tint = Color.Gray)
                            }
                        }
                        IconButton(onClick = { trackViewModel.removeFromQueue(track) }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsBottomSheet(onDismiss: () -> Unit, trackViewModel: TrackViewModel, currentTrack: Track?, progress: Float) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        modifier = Modifier.fillMaxHeight(0.85f)
    ) {
        var showAddLyricsDialog by remember { mutableStateOf(false) }

        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("Lyrics", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 16.dp))
            val rawLyrics = currentTrack?.lyrics
            if (rawLyrics.isNullOrBlank()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No lyrics available", color = Color.Gray, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { showAddLyricsDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2A2A))
                        ) {
                            Text("Add Lyrics", color = Color.White)
                        }
                    }
                }
            } else {
                val parsedLrc = parseLrc(rawLyrics)
                if (parsedLrc.isNotEmpty()) {
                    val totalSeconds = (currentTrack?.durationMs ?: 180000L) / 1000
                    val currentSeconds = (progress * totalSeconds).toLong()
                    val currentTimeMs = currentSeconds * 1000
                    var currentLineIndex = parsedLrc.indexOfLast { it.startTimeMs <= currentTimeMs }
                    if (currentLineIndex == -1) currentLineIndex = 0
                    
                    val listState = rememberLazyListState()
                    LaunchedEffect(currentLineIndex) {
                        listState.animateScrollToItem(maxOf(0, currentLineIndex - 2))
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        item { Spacer(modifier = Modifier.height(100.dp)) }
                        itemsIndexed(parsedLrc) { index, line ->
                            val isCurrent = index == currentLineIndex
                            Text(
                                text = line.text,
                                color = if (isCurrent) Color.White else Color.Gray.copy(alpha = 0.5f),
                                fontSize = if (isCurrent) 22.sp else 16.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        item { Spacer(modifier = Modifier.height(100.dp)) }
                    }
                } else {
                    val scrollState = rememberScrollState()
                    Text(
                        text = rawLyrics,
                        color = Color.Gray,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        modifier = Modifier.fillMaxSize().verticalScroll(scrollState)
                    )
                }
            }
        }

        if (showAddLyricsDialog) {
            var lyricsInput by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showAddLyricsDialog = false },
                containerColor = Color(0xFF2A2A2A),
                title = { Text("Add Lyrics", color = Color.White) },
                text = {
                    OutlinedTextField(
                        value = lyricsInput,
                        onValueChange = { lyricsInput = it },
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        label = { Text("Paste .lrc or plain text", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFB39DDB)
                        )
                    )
                },
                confirmButton = {
                    TextButton(onClick = { 
                        currentTrack?.let { trackViewModel.updateTrackLyrics(it.id, lyricsInput) }
                        showAddLyricsDialog = false 
                    }) {
                        Text("Save", color = Color(0xFFB39DDB))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddLyricsDialog = false }) {
                        Text("Cancel", color = Color.Gray)
                    }
                }
            )
        }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerDialog(onDismiss: () -> Unit, trackViewModel: TrackViewModel) {
    val sleepTimer by trackViewModel.sleepTimerMinutesLeft.collectAsStateWithLifecycle()
    var customMins by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF2A2A2A),
        title = { Text("Sleep Timer", color = Color.White) },
        text = {
            Column {
                if (sleepTimer != null) {
                    Text("Timer active: $sleepTimer minutes left", color = Color(0xFFB39DDB), fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))
                }
                val options = listOf(15, 30, 45, 60)
                options.forEach { mins ->
                    TextButton(
                        onClick = { trackViewModel.startSleepTimer(mins); onDismiss() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("$mins Minutes", color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = customMins,
                    onValueChange = { customMins = it },
                    label = { Text("Custom (minutes)", color = Color.Gray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFB39DDB)
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { 
                val mins = customMins.toIntOrNull()
                if (mins != null) {
                    trackViewModel.startSleepTimer(mins)
                    onDismiss()
                }
            }) {
                Text("Start", color = Color(0xFFB39DDB))
            }
        },
        dismissButton = {
            if (sleepTimer != null) {
                TextButton(onClick = { trackViewModel.cancelSleepTimer(); onDismiss() }) {
                    Text("Cancel Timer", color = Color.Red)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = Color.Gray)
                }
            }
        }
    )
}

@Composable
fun OutputDevicesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF2A2A2A),
        title = { Text("Output Devices", color = Color.White) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = Color.Gray)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("This Device", color = Color.White)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    Icon(Icons.Default.Bluetooth, contentDescription = null, tint = Color(0xFFB39DDB))
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("realme Buds T310", color = Color(0xFFB39DDB), fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color.Gray)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreOptionsBottomSheet(onDismiss: () -> Unit, currentTrack: Track?, trackViewModel: TrackViewModel) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp)) {
            val options = listOf(
                "Add to Playlist" to Icons.Default.PlaylistAdd,
                "Go to Album" to Icons.Default.Album,
                "Go to Artist" to Icons.Default.Person,
                "Share" to Icons.Default.Share,
                "Delete from Device" to Icons.Default.Delete
            )
            options.forEach { (text, icon) ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { /* Handle action */ onDismiss() }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(text, color = Color.White, fontSize = 16.sp)
                }
            }
        }
    }
}

data class LrcLine(val startTimeMs: Long, val text: String)

fun parseLrc(lrcContent: String): List<LrcLine> {
    val regex = Regex("\\[(\\d{2}):(\\d{2})\\.(\\d{2,3})\\](.*)")
    val lines = lrcContent.lines()
    val parsedLines = mutableListOf<LrcLine>()
    for (line in lines) {
        val matchResult = regex.matchEntire(line.trim())
        if (matchResult != null) {
            val (minStr, secStr, msStr, text) = matchResult.destructured
            val min = minStr.toLong()
            val sec = secStr.toLong()
            val ms = if (msStr.length == 2) msStr.toLong() * 10 else msStr.toLong()
            val timeMs = min * 60000 + sec * 1000 + ms
            parsedLines.add(LrcLine(timeMs, text.trim()))
        }
    }
    return parsedLines
}
