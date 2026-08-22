import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

start_idx = content.find('@Composable\nfun PlayerScreen')

new_player_screen = """import android.media.AudioManager
import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

@Composable
fun AnimatedPlaybackButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 100), label = "button_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null, // Disable default ripple
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun PlayerScreen(onNavigateBack: () -> Unit, trackViewModel: TrackViewModel? = null) {
    val currentTrack by trackViewModel?.currentTrack?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    
    val isPlaying by trackViewModel?.isPlaying?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val progress by trackViewModel?.progress?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(0f) } 
    val playbackSpeed by trackViewModel?.playbackSpeed?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(1f) }
    val isShuffleEnabled by trackViewModel?.isShuffleEnabled?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val repeatMode by trackViewModel?.repeatMode?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(RepeatMode.OFF) }
    
    val isLongAudio = (currentTrack?.durationMs ?: 0L) > 600000L

    val context = androidx.compose.ui.platform.LocalContext.current
    val baseBgColor = Color(0xFF5A3E2B) // Warm dark ochre/brown
    
    // Dynamic color extraction
    val dominantColor = rememberDominantColor(
        context = context, 
        imageUrl = currentTrack?.coverUrl, 
        defaultColor = Color(0xFFC1CFA0) // Default pale muted sage green
    )
    
    // Derived colors based on dominant
    val playPauseBtnColor = dominantColor
    // Lighten the dominant color for the skip buttons to maintain the original palette's relationship
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(dominantColor.toArgb(), hsl)
    hsl[2] = (hsl[2] + 0.15f).coerceAtMost(0.9f) // Lighten
    val skipBtnColor = Color(ColorUtils.HSLToColor(hsl))

    val bgColor = baseBgColor
    val primaryTextColor = Color(0xFFFFF9EC) // Warm cream
    val secondaryTextColor = Color(0xFFDCCDBE) // Muted cream
    val secondaryControlBg = Color(0x3325150A) // Darker brown/transparent
    val iconColorDark = Color(0xFF261910) // Very dark brown
    val sliderColor = Color(0xFFF1E6D8) // Pale cream

    // Audio manager for volume
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var currentVolume by remember { 
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(32.dp)) // Reduced for bottom sheet
        
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .size(48.dp)
                    .background(secondaryControlBg, CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowDown, contentDescription = "Close", tint = primaryTextColor)
            }

            Text(
                text = "Now Playing",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = secondaryTextColor
            )

            var showTimerDialog by remember { mutableStateOf(false) }
            val sleepTimer by trackViewModel?.sleepTimerMinutesLeft?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
            
            IconButton(
                onClick = { 
                    if (sleepTimer != null) {
                        trackViewModel?.cancelSleepTimer()
                    } else {
                        showTimerDialog = true
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(secondaryControlBg, CircleShape)
            ) {
                Icon(if (sleepTimer != null) Icons.Default.Timer else Icons.Default.TimerOff, contentDescription = "Sleep Timer", tint = if (sleepTimer != null) playPauseBtnColor else primaryTextColor)
            }
            
            if (showTimerDialog) {
                AlertDialog(
                    onDismissRequest = { showTimerDialog = false },
                    title = { Text("Sleep Timer") },
                    text = { Text("Stop playback after how many minutes?") },
                    confirmButton = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30, 60).forEach { mins ->
                                TextButton(onClick = { 
                                    trackViewModel?.startSleepTimer(mins)
                                    showTimerDialog = false
                                }) {
                                    Text("$mins m")
                                }
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showTimerDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))

        // Large Album Art
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = currentTrack?.coverUrl ?: "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?auto=format&fit=crop&q=80&w=600",
                contentDescription = "Album Art",
                modifier = Modifier
                    .fillMaxSize(0.9f)
                    .clip(RoundedCornerShape(32.dp)),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Titles and Lyrics Action Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentTrack?.title ?: "Unknown Audio",
                    fontSize = 28.sp,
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
            
            val lyricsLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
            ) { uri ->
                uri?.let {
                    trackViewModel?.uploadLyrics(context, it)
                }
            }
            
            AnimatedPlaybackButton(
                onClick = { lyricsLauncher.launch(arrayOf("text/plain", "application/octet-stream")) },
                modifier = Modifier
                    .size(48.dp)
                    .background(secondaryControlBg, CircleShape)
            ) {
                Icon(Icons.Default.Upload, contentDescription = "Upload Lyrics", tint = primaryTextColor)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        
        // Scrubbable Progress Bar
        Column(modifier = Modifier.fillMaxWidth()) {
            Slider(
                value = progress,
                onValueChange = { trackViewModel?.updateProgress(it) },
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = sliderColor,
                    activeTrackColor = sliderColor,
                    inactiveTrackColor = sliderColor.copy(alpha = 0.3f)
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
                
                Text(currentStr, fontSize = 13.sp, color = secondaryTextColor, fontWeight = FontWeight.Medium)
                
                // Audio quality metadata chip
                Box(
                    modifier = Modifier
                        .background(secondaryControlBg, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "44.1 kHz • 889 kbps • FLAC",
                        fontSize = 11.sp,
                        color = secondaryTextColor,
                        fontWeight = FontWeight.Medium
                    )
                }
                
                Text(totalStr, fontSize = 13.sp, color = secondaryTextColor, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Main Playback Controls
        val view = androidx.compose.ui.platform.LocalView.current
        fun triggerHaptic() {
            try {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
            } catch (e: Exception) {}
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous
            AnimatedPlaybackButton(
                modifier = Modifier
                    .weight(1f)
                    .height(80.dp)
                    .clip(RoundedCornerShape(40.dp))
                    .background(skipBtnColor),
                onClick = {
                    triggerHaptic()
                    if (isLongAudio) {
                        val skipFrac = 10000f / (currentTrack?.durationMs ?: 180000L).toFloat()
                        trackViewModel?.updateProgress(maxOf(0f, progress - skipFrac)) 
                    } else {
                        trackViewModel?.playPrevious()
                    }
                }
            ) {
                Icon(
                    imageVector = if (isLongAudio) Icons.Default.FastRewind else Icons.Default.SkipPrevious,
                    contentDescription = "Previous Track",
                    tint = iconColorDark,
                    modifier = Modifier.size(32.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))

            // Play/Pause
            AnimatedPlaybackButton(
                modifier = Modifier
                    .weight(1.2f)
                    .height(88.dp)
                    .clip(RoundedCornerShape(44.dp))
                    .background(playPauseBtnColor),
                onClick = {
                    triggerHaptic()
                    trackViewModel?.togglePlayPause()
                }
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = iconColorDark,
                    modifier = Modifier.size(48.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))

            // Next
            AnimatedPlaybackButton(
                modifier = Modifier
                    .weight(1f)
                    .height(80.dp)
                    .clip(RoundedCornerShape(40.dp))
                    .background(skipBtnColor),
                onClick = {
                    triggerHaptic()
                    if (isLongAudio) {
                        val skipFrac = 10000f / (currentTrack?.durationMs ?: 180000L).toFloat()
                        trackViewModel?.updateProgress(minOf(1f, progress + skipFrac))
                    } else {
                        trackViewModel?.playNext()
                    }
                }
            ) {
                Icon(
                    imageVector = if (isLongAudio) Icons.Default.FastForward else Icons.Default.SkipNext,
                    contentDescription = "Next Track",
                    tint = iconColorDark,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Secondary controls (Shuffle, Repeat, Favorite)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(secondaryControlBg),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Shuffle
            AnimatedPlaybackButton(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onClick = {
                    triggerHaptic()
                    trackViewModel?.toggleShuffle()
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (isShuffleEnabled) primaryTextColor else secondaryTextColor
                )
            }
            
            // Repeat
            AnimatedPlaybackButton(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onClick = {
                    triggerHaptic()
                    trackViewModel?.cycleRepeatMode()
                }
            ) {
                Icon(
                    imageVector = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                    contentDescription = "Repeat",
                    tint = if (repeatMode != RepeatMode.OFF) primaryTextColor else secondaryTextColor
                )
            }
            
            // Favorite
            AnimatedPlaybackButton(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                onClick = {
                    triggerHaptic()
                    currentTrack?.let { trackViewModel?.toggleFavorite(it) }
                }
            ) {
                val isFav = currentTrack?.isFavorite == true
                Icon(
                    imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFav) playPauseBtnColor else secondaryTextColor
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Volume Slider Control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(secondaryControlBg)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.VolumeDown, 
                contentDescription = "Volume Down",
                tint = secondaryTextColor,
                modifier = Modifier.size(20.dp)
            )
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
                    thumbColor = sliderColor,
                    activeTrackColor = sliderColor,
                    inactiveTrackColor = sliderColor.copy(alpha = 0.3f)
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.VolumeUp, 
                contentDescription = "Volume Up",
                tint = secondaryTextColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(48.dp))
    }
}
"""

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    # Need to keep the original imports and append new ones before replacing the body
    idx = content.find('@Composable\nfun PlayerScreen')
    imports = """import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.KeyboardArrowDown\n"""
    f.write(content[:idx] + imports + new_player_screen)
