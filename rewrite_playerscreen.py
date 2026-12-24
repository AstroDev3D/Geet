import urllib.request

content = r'''package com.example.ui

import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Track
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

enum class PlayerTab {
    NOW_PLAYING, QUEUE, LYRICS
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PlayerScreen(onNavigateBack: () -> Unit, trackViewModel: TrackViewModel? = null) {
    if (trackViewModel == null) return

    val addToPlaylistTrack by trackViewModel.showAddToPlaylistTrack.collectAsStateWithLifecycle(initialValue = null)
    if (addToPlaylistTrack != null) {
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

    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle(initialValue = false)
    
    // Create playback position flow (simulated here for architecture compliance)
    val positionMs by trackViewModel.positionMs.collectAsStateWithLifecycle(initialValue = 0L)
    val progress = if ((currentTrack?.durationMs ?: 1L) > 0L) positionMs.toFloat() / (currentTrack?.durationMs ?: 1L).toFloat() else 0f

    val context = androidx.compose.ui.platform.LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current

    fun triggerHaptic() {
        try { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) } catch (e: Exception) {}
    }

    val fallbackBgColor = Color(0xFF1E1E1E)
    val primaryTextColor = Color(0xFFFFFFFF)
    val secondaryTextColor = Color(0xFFAAAAAA)
    val accentColor = Color(0xFFB39DDB)
    val controlBgColor = Color(0xFF2A2A2A)

    val dominantColorRaw = rememberDominantColor(context = context, imageUrl = currentTrack?.coverUrl, defaultColor = fallbackBgColor)
    val domHsl = FloatArray(3)
    ColorUtils.colorToHSL(dominantColorRaw.toArgb(), domHsl)
    domHsl[1] = domHsl[1].coerceAtMost(0.3f)
    domHsl[2] = 0.1f
    val bgTopColor = Color(ColorUtils.HSLToColor(domHsl))
    domHsl[2] = 0.05f
    val bgBottomColor = Color(ColorUtils.HSLToColor(domHsl))

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var currentVolume by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC))
    }

    var currentTab by remember { mutableStateOf(PlayerTab.NOW_PLAYING) }
    
    var showTimerDialog by remember { mutableStateOf(false) }
    var showDevicesDialog by remember { mutableStateOf(false) }
    var showMoreOptions by remember { mutableStateOf(false) }

    val queueListState = rememberLazyListState()
    val lyricsListState = rememberLazyListState()

    val canChildScrollBackward = {
        when (currentTab) {
            PlayerTab.QUEUE -> queueListState.canScrollBackward
            PlayerTab.LYRICS -> lyricsListState.canScrollBackward
            else -> false
        }
    }

    val nestedScrollConnection = remember(currentTab) {
        PlayerNestedScrollCoordinator(
            canChildScrollBackward = canChildScrollBackward,
            onCollapseDrag = { dragAmount ->
                coroutineScope.launch {
                    offsetY.snapTo((offsetY.value + dragAmount).coerceAtLeast(0f))
                }
            },
            onDragEnd = { velocity ->
                coroutineScope.launch {
                    if (offsetY.value > 250f || velocity > 1000f) {
                        onNavigateBack()
                        offsetY.snapTo(0f)
                    } else {
                        offsetY.animateTo(0f, tween(300))
                    }
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .scale(scale)
            .alpha(alpha)
            .background(Color.Black)
            .nestedScroll(nestedScrollConnection)
            .pointerInput(currentTab) {
                if (currentTab == PlayerTab.NOW_PLAYING) {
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
                                    offsetY.snapTo((offsetY.value + dragAmount).coerceAtLeast(0f))
                                }
                            }
                        }
                    )
                }
            }
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(bgTopColor, bgBottomColor))))
        
        Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { 
                    if (currentTab != PlayerTab.NOW_PLAYING) currentTab = PlayerTab.NOW_PLAYING 
                    else {
                        coroutineScope.launch { onNavigateBack() }
                    }
                }) {
                    Icon(Icons.Default.KeyboardArrowDown, "Collapse", tint = primaryTextColor)
                }
                
                Text(
                    text = when (currentTab) {
                        PlayerTab.NOW_PLAYING -> "Now Playing"
                        PlayerTab.QUEUE -> "Up Next"
                        PlayerTab.LYRICS -> "Lyrics"
                    },
                    color = primaryTextColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                
                IconButton(onClick = { showMoreOptions = true }) {
                    Icon(Icons.Default.MoreVert, "More", tint = primaryTextColor)
                }
            }
            
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(targetState = currentTab, transitionSpec = {
                    fadeIn(tween(300)) togetherWith fadeOut(tween(300))
                }, label = "TabTransition") { tab ->
                    when (tab) {
                        PlayerTab.NOW_PLAYING -> {
                            NowPlayingView(
                                currentTrack = currentTrack,
                                isPlaying = isPlaying,
                                progress = progress,
                                positionMs = positionMs,
                                trackViewModel = trackViewModel,
                                triggerHaptic = ::triggerHaptic,
                                primaryTextColor = primaryTextColor,
                                secondaryTextColor = secondaryTextColor,
                                accentColor = accentColor,
                                controlBgColor = controlBgColor,
                                currentVolume = currentVolume,
                                onVolumeChange = {
                                    currentVolume = it
                                    val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVolume).toInt(), 0)
                                },
                                onQueueClick = { currentTab = PlayerTab.QUEUE },
                                onLyricsClick = { currentTab = PlayerTab.LYRICS },
                                onTimerClick = { showTimerDialog = true },
                                onDevicesClick = { showDevicesDialog = true }
                            )
                        }
                        PlayerTab.QUEUE -> {
                            QueueView(
                                queueListState = queueListState,
                                trackViewModel = trackViewModel,
                                currentTrack = currentTrack
                            )
                        }
                        PlayerTab.LYRICS -> {
                            LyricsView(
                                lyricsListState = lyricsListState,
                                trackViewModel = trackViewModel,
                                currentTrack = currentTrack,
                                positionMs = positionMs
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTimerDialog) { SleepTimerDialog(onDismiss = { showTimerDialog = false }, trackViewModel = trackViewModel) }
    if (showDevicesDialog) { OutputDevicesDialog(onDismiss = { showDevicesDialog = false }) }
    if (showMoreOptions) { MoreOptionsBottomSheet(onDismiss = { showMoreOptions = false }, currentTrack = currentTrack, trackViewModel = trackViewModel) }
}
'''
with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "w") as f:
    f.write(content)
