import re

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "r") as f:
    text = f.read()

replacement = """
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        var offsetX by remember { mutableFloatStateOf(0f) }
        
        val artScale by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (isPlaying) 1f else 0.86f,
            animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioLowBouncy,
                stiffness = androidx.compose.animation.core.Spring.StiffnessLow
            ),
            label = "artScale"
        )
        
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (offsetX < -100f) {
                                triggerHaptic()
                                trackViewModel.playNext()
                            } else if (offsetX > 100f) {
                                triggerHaptic()
                                trackViewModel.playPrevious()
                            }
                            offsetX = 0f
                        },
                        onDragCancel = { offsetX = 0f },
                        onHorizontalDrag = { _, dragAmount -> offsetX = (offsetX + dragAmount).coerceIn(-250f, 250f) }
                    )
                }
                .androidx.compose.ui.draw.scale(artScale)
                .clip(RoundedCornerShape(32.dp))
                .background(Color(0xFF2A2A2A)),
            contentAlignment = Alignment.Center
        ) {
            TrackCover(coverUrl = currentTrack?.coverUrl, contentDescription = "Album Art", modifier = Modifier.fillMaxSize())
        }
        
        Spacer(modifier = Modifier.weight(1f))
        
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(currentTrack?.title ?: "Unknown Audio", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = primaryTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(currentTrack?.artist ?: "Unknown Artist", fontSize = 16.sp, color = secondaryTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val isFav = currentTrack?.isFavorite == true
            IconButton(onClick = { currentTrack?.let { trackViewModel.toggleFavorite(it) } }) {
                Icon(painter = painterResource(if (isFav) Hicon.LikeFilled else Hicon.Like), contentDescription = "Favorite", modifier = Modifier.size(24.dp), tint = if (isFav) accentColor else Color.Unspecified)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Slider(
            value = progress,
            onValueChange = { trackViewModel.updateProgress(it) },
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor, inactiveTrackColor = controlBgColor)
        )
        
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            val totalSeconds = (currentTrack?.durationMs ?: 180000L) / 1000
            val currentSeconds = positionMs / 1000
            Text(String.format("%02d:%02d", currentSeconds / 60, currentSeconds % 60), fontSize = 12.sp, color = secondaryTextColor)
            val rawCodec = currentTrack?.codec ?: currentTrack?.mimeType?.substringAfter("audio/")?.uppercase()
            val isLossless = rawCodec?.contains("FLAC", ignoreCase = true) == true || rawCodec?.contains("ALAC", ignoreCase = true) == true || rawCodec?.contains("WAV", ignoreCase = true) == true || rawCodec?.contains("AIFF", ignoreCase = true) == true
            val isOpus = rawCodec?.contains("OPUS", ignoreCase = true) == true
            val displayCodec = when {
                isLossless -> "LOSSLESS"
                isOpus -> "OPUS"
                else -> rawCodec ?: ""
            }
            if (displayCodec.isNotBlank()) {
                Text(displayCodec, fontSize = 10.sp, color = if (isLossless) accentColor else secondaryTextColor, fontWeight = FontWeight.Bold, modifier = Modifier.background(controlBgColor, RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp))
            }
            Text(String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60), fontSize = 12.sp, color = secondaryTextColor)
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        val isShuffle by trackViewModel.isShuffleEnabled.collectAsStateWithLifecycle(initialValue = false)
        val repeatMode by trackViewModel.repeatMode.collectAsStateWithLifecycle(initialValue = RepeatMode.OFF)
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { triggerHaptic(); trackViewModel.toggleShuffle() }) {
                Icon(painter = painterResource(Hicon.Shuffle), contentDescription = "Shuffle", modifier = Modifier.size(24.dp), tint = if (isShuffle) accentColor else secondaryTextColor)
            }
            IconButton(
                onClick = { triggerHaptic(); trackViewModel.playPrevious() },
                modifier = Modifier.size(56.dp)
            ) {
                Icon(painter = painterResource(Hicon.Previous), contentDescription = "Previous", modifier = Modifier.size(32.dp), tint = primaryTextColor)
            }
            
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(primaryTextColor)
                    .clickable {
                        triggerHaptic()
                        trackViewModel.togglePlayPause()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = if (isPlaying) painterResource(Hicon.Pause) else painterResource(Hicon.Play),
                    contentDescription = "Play/Pause",
                    tint = Color.Black,
                    modifier = Modifier.size(36.dp)
                )
            }
            
            IconButton(
                onClick = { triggerHaptic(); trackViewModel.playNext() },
                modifier = Modifier.size(56.dp)
            ) {
                Icon(painter = painterResource(Hicon.Next), contentDescription = "Next", modifier = Modifier.size(32.dp), tint = primaryTextColor)
            }
            IconButton(onClick = { triggerHaptic(); trackViewModel.cycleRepeatMode() }) {
                val repeatIcon = if (repeatMode == RepeatMode.ONE) Hicon.RepeatOne else Hicon.Repeat
                Icon(painter = painterResource(repeatIcon), contentDescription = "Repeat", modifier = Modifier.size(24.dp), tint = if (repeatMode != RepeatMode.OFF) accentColor else secondaryTextColor)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.VolumeDown, "Volume Down", tint = secondaryTextColor)
            Spacer(modifier = Modifier.width(8.dp))
            Slider(value = currentVolume, onValueChange = onVolumeChange, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = primaryTextColor, activeTrackColor = primaryTextColor, inactiveTrackColor = controlBgColor))
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.Default.VolumeUp, "Volume Up", tint = secondaryTextColor)
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            HiconButton(icon = Hicon.Queue, contentDescription = "Queue", onClick = onQueueClick)
            HiconButton(icon = Hicon.Lyrics, contentDescription = "Lyrics", onClick = onLyricsClick)
        }
    }
"""

text = re.sub(r'Column\(modifier = Modifier\.fillMaxSize\(\)\.padding\(horizontal = 24\.dp\)\) \{[\s\S]*?HiconButton\(icon = Hicon\.Lyrics, contentDescription = "Lyrics", onClick = onLyricsClick\)\s*\}\s*\}', replacement.strip(), text, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "w") as f:
    f.write(text)
