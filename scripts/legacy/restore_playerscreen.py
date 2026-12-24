import urllib.request
import urllib.parse
# I don't need to download it, I'll just write the string.
content = r'''package com.example.ui

import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.material.icons.filled.MusicNote
import com.example.data.Track
import kotlinx.coroutines.launch

import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(onNavigateBack: () -> Unit, trackViewModel: TrackViewModel? = null) {
    val addToPlaylistTrack by trackViewModel?.showAddToPlaylistTrack?.collectAsStateWithLifecycle(initialValue = null) ?: androidx.compose.runtime.mutableStateOf(null)
    if (addToPlaylistTrack != null && trackViewModel != null) {
        AddToPlaylistDialog(
            track = addToPlaylistTrack!!,
            trackViewModel = trackViewModel,
            onDismissRequest = { trackViewModel.triggerAddToPlaylist(null) }
        )
    }

    val coroutineScope = rememberCoroutineScope()
    val offsetY = remember { androidx.compose.animation.core.Animatable(0f) }

    val scale = 1f - (offsetY.value / 3000f).coerceIn(0f, 0.1f)
    val alpha = 1f - (offsetY.value / 2000f).coerceIn(0f, 0.5f)

    val currentTrack by trackViewModel?.currentTrack?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val isPlaying by trackViewModel?.isPlaying?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val progress by trackViewModel?.progress?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(0f) }
    
    val context = androidx.compose.ui.platform.LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current

    fun triggerHaptic() {
        try {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        } catch (e: Exception) {}
    }

    val fallbackBgColor = Color(0xFF1E1E1E)
    val primaryTextColor = Color(0xFFFFFFFF)
    val secondaryTextColor = Color(0xFFAAAAAA)
    val accentColor = Color(0xFFB39DDB) // Lavender/Purple accent from screenshot
    val controlBgColor = Color(0xFF2A2A2A)

    val useDynamicColors by trackViewModel?.useDynamicColors?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(true) }
    val dominantColorRaw = rememberDominantColor(
        context = context,
        imageUrl = currentTrack?.coverUrl,
        defaultColor = fallbackBgColor
    )
    val dominantColor = if (useDynamicColors) dominantColorRaw else fallbackBgColor

    val domHsl = FloatArray(3)
    ColorUtils.colorToHSL(dominantColor.toArgb(), domHsl)
    domHsl[1] = domHsl[1].coerceAtMost(0.3f)
    domHsl[2] = 0.1f 
    val bgTopColor = Color(ColorUtils.HSLToColor(domHsl))
    domHsl[2] = 0.05f 
    val bgBottomColor = Color(ColorUtils.HSLToColor(domHsl))

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var currentVolume by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC))
    }
    
    var showQueueSheet by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showDevicesDialog by remember { mutableStateOf(false) }
    var showMoreOptions by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .scale(scale)
            .alpha(alpha)
            .background(Color.Black)
    ) {
        // Subtle background gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            bgTopColor,
                            bgBottomColor
                        )
                    )
                )
        )
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            // Drag Handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                coroutineScope.launch {
                                    if (offsetY.value > 250f) {
                                        onNavigateBack()
                                        offsetY.snapTo(0f)
                                    } else {
                                        offsetY.animateTo(0f, tween(300))
                                    }
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                if (dragAmount > 0 || offsetY.value > 0) {
                                    coroutineScope.launch {
                                        offsetY.snapTo(offsetY.value + dragAmount)
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.width(48.dp).height(4.dp).background(secondaryTextColor.copy(alpha = 0.5f), CircleShape))
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            // Large Album Art
            var offsetX by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .offset { IntOffset(offsetX.roundToInt(), 0) }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (offsetX < -100f) {
                                    triggerHaptic()
                                    trackViewModel?.playNext()
                                } else if (offsetX > 100f) {
                                    triggerHaptic()
                                    trackViewModel?.playPrevious()
                                }
                                offsetX = 0f
                            },
                            onDragCancel = { offsetX = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                offsetX = (offsetX + dragAmount).coerceIn(-250f, 250f)
                            }
                        )
                    }
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color(0xFF2A2A2A)),
                contentAlignment = Alignment.Center
            ) {
                TrackCover(
                    coverUrl = currentTrack?.coverUrl,
                    contentDescription = "Album Art",
                    modifier = Modifier.fillMaxSize()
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))

            // Title, Artist, More, Like
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentTrack?.title ?: "Unknown Audio",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentTrack?.artist ?: "Unknown Artist",
                        fontSize = 16.sp,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                // More Options
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(controlBgColor)
                        .clickable { showMoreOptions = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More", tint = primaryTextColor)
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                // Like Button
                val isFav = currentTrack?.isFavorite == true
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(controlBgColor)
                        .clickable {
                            triggerHaptic()
                            currentTrack?.let { trackViewModel?.toggleFavorite(it) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFav) accentColor else primaryTextColor
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Scrubbable Progress Bar
            Slider(
                value = progress,
                onValueChange = { trackViewModel?.updateProgress(it) },
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = controlBgColor
                )
            )
            
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val totalSeconds = (currentTrack?.durationMs ?: 180000L) / 1000
                val currentSeconds = (progress * totalSeconds).toLong()
                val currentStr = String.format("%02d:%02d", currentSeconds / 60, currentSeconds % 60)
                val totalStr = String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60)
                
                Text(currentStr, fontSize = 12.sp, color = secondaryTextColor)
                
                // Codec Badge
                val codecText = currentTrack?.codec ?: currentTrack?.mimeType?.substringAfter("audio/")?.uppercase()
                val isLossless = codecText?.contains("FLAC", ignoreCase = true) == true || codecText?.contains("ALAC", ignoreCase = true) == true || codecText?.contains("WAV", ignoreCase = true) == true
                val badgeText = if (isLossless) "$codecText • Lossless" else codecText ?: "Unknown"
                
                Box(
                    modifier = Modifier
                        .background(controlBgColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 10.sp,
                        color = secondaryTextColor,
                        fontWeight = FontWeight.Medium
                    )
                }
                
                Text(totalStr, fontSize = 12.sp, color = secondaryTextColor)
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
// Player Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isShuffle by trackViewModel?.isShuffleEnabled?.collectAsStateWithLifecycle(initialValue = false) ?: androidx.compose.runtime.mutableStateOf(false)
                val repeatMode by trackViewModel?.repeatMode?.collectAsStateWithLifecycle(initialValue = RepeatMode.OFF) ?: androidx.compose.runtime.mutableStateOf(RepeatMode.OFF)
                
                IconButton(onClick = { triggerHaptic(); trackViewModel?.toggleShuffle() }) {
                    Icon(Icons.Default.Shuffle, contentDescription = "Shuffle", tint = if (isShuffle) accentColor else secondaryTextColor)
                }

                IconButton(
                    onClick = {
                        triggerHaptic()
                        trackViewModel?.playPrevious()
                    },
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = primaryTextColor, modifier = Modifier.size(40.dp))
                }
                
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(primaryTextColor)
                        .clickable {
                            triggerHaptic()
                            trackViewModel?.togglePlayPause()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.Black,
                        modifier = Modifier.size(48.dp)
                    )
                }
                
                IconButton(
                    onClick = {
                        triggerHaptic()
                        trackViewModel?.playNext()
                    },
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = primaryTextColor, modifier = Modifier.size(40.dp))
                }

                IconButton(onClick = { triggerHaptic(); trackViewModel?.cycleRepeatMode() }) {
                    val repeatIcon = when(repeatMode) {
                        RepeatMode.OFF -> Icons.Default.Repeat
                        RepeatMode.ALL -> Icons.Default.Repeat
                        RepeatMode.ONE -> Icons.Default.RepeatOne
                    }
                    Icon(repeatIcon, contentDescription = "Repeat", tint = if (repeatMode != RepeatMode.OFF) accentColor else secondaryTextColor)
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            // Volume
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.VolumeDown, contentDescription = "Volume Down", tint = secondaryTextColor)
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = currentVolume,
                    onValueChange = { 
                        currentVolume = it
                        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVolume).toInt(), 0)
                    },
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = primaryTextColor,
                        activeTrackColor = primaryTextColor,
                        inactiveTrackColor = controlBgColor
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.Default.VolumeUp, contentDescription = "Volume Up", tint = secondaryTextColor)
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Bottom Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showQueueSheet = true }) {
                    Icon(Icons.Default.QueueMusic, contentDescription = "Queue", tint = secondaryTextColor)
                }
                IconButton(onClick = { showDevicesDialog = true }) {
                    Icon(Icons.Default.Bluetooth, contentDescription = "Devices", tint = secondaryTextColor)
                }
                IconButton(onClick = { showTimerDialog = true }) {
                    val sleepTimer by trackViewModel?.sleepTimerMinutesLeft?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
                    Icon(
                        if (sleepTimer != null) Icons.Default.Timer else Icons.Default.TimerOff,
                        contentDescription = "Timer",
                        tint = if (sleepTimer != null) accentColor else secondaryTextColor
                    )
                }
                IconButton(onClick = { showLyricsSheet = true }) {
                    Icon(Icons.Default.Lyrics, contentDescription = "Lyrics", tint = secondaryTextColor)
                }
            }
        }
    }
    
    if (showQueueSheet) {
        QueueBottomSheet(
            onDismiss = { showQueueSheet = false },
            trackViewModel = trackViewModel!!
        )
    }
    
    if (showLyricsSheet) {
        LyricsBottomSheet(
            onDismiss = { showLyricsSheet = false },
            trackViewModel = trackViewModel!!,
            currentTrack = currentTrack,
            progress = progress
        )
    }
    
    if (showTimerDialog) {
        SleepTimerDialog(
            onDismiss = { showTimerDialog = false },
            trackViewModel = trackViewModel!!
        )
    }
    
    if (showDevicesDialog) {
        OutputDevicesDialog(
            onDismiss = { showDevicesDialog = false }
        )
    }
    
    if (showMoreOptions) {
        MoreOptionsBottomSheet(
            onDismiss = { showMoreOptions = false },
            currentTrack = currentTrack,
            trackViewModel = trackViewModel!!
        )
    }
}
'''
with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "w") as f:
    f.write(content)
print("Restored PlayerScreen.kt")
