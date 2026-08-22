import re

with open('app/src/main/java/com/example/ui/MiniPlayer.kt', 'r') as f:
    content = f.read()

start_idx = content.find('@Composable\nfun MiniPlayer')

new_mini_player = """@Composable
fun MiniPlayer(
    trackViewModel: TrackViewModel,
    onNavigateToPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()
    val progress by trackViewModel.progress.collectAsStateWithLifecycle()
    
    val track = currentTrack ?: return
    val context = androidx.compose.ui.platform.LocalContext.current
    val view = LocalView.current
        
    val baseBgColor = Color(0xFF5A3E2B) // Warm dark ochre/brown
    
    // Dynamic color extraction
    val dominantColor = rememberDominantColor(
        context = context, 
        imageUrl = currentTrack?.coverUrl, 
        defaultColor = Color(0xFFC1CFA0) // Default pale muted sage green
    )
    
    // Derived colors based on dominant
    val playPauseBtnColor = dominantColor
    val primaryTextColor = Color(0xFFFFF9EC) // Warm cream
    val secondaryTextColor = Color(0xFFDCCDBE) // Muted cream
    val iconColorDark = Color(0xFF261910) // Very dark brown

    var offsetX by remember { mutableFloatStateOf(0f) }
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .offset { IntOffset(offsetX.roundToInt(), 0) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (offsetX < -100f) {
                            try {
                                view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                            } catch (e: Exception) {}
                            trackViewModel.playNext()
                        } else if (offsetX > 100f) {
                            try {
                                view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                            } catch (e: Exception) {}
                            trackViewModel.playPrevious()
                        }
                        offsetX = 0f
                    },
                    onDragCancel = {
                        offsetX = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        offsetX = (offsetX + dragAmount).coerceIn(-250f, 250f)
                    }
                )
            }
            .clip(RoundedCornerShape(20.dp))
            .background(baseBgColor)
            .clickable { onNavigateToPlayer() }
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album Art
            AsyncImage(
                model = track.coverUrl,
                contentDescription = "Album Art",
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Text Info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = track.title,
                    color = primaryTextColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    color = secondaryTextColor,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            // Previous Button
            IconButton(
                onClick = {
                    try { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) } catch (e: Exception) {}
                    trackViewModel.playPrevious()
                },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.SkipPrevious,
                    contentDescription = "Previous",
                    tint = primaryTextColor
                )
            }
            
            // Play/Pause Button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(playPauseBtnColor)
                    .clickable {
                        try { view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY) } catch (e: Exception) {}
                        trackViewModel.togglePlayPause()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = iconColorDark,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(4.dp))
        }
        
        // Progress bar at bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(2.dp)
                .background(Color.White.copy(alpha = 0.1f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress)
                    .background(playPauseBtnColor)
            )
        }
    }
}
"""

with open('app/src/main/java/com/example/ui/MiniPlayer.kt', 'w') as f:
    f.write(content[:start_idx] + new_mini_player)
