cat << 'INNER_EOF' > replacement.txt
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(currentTrack?.title ?: "Unknown Audio", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = primaryTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(currentTrack?.artist ?: "Unknown Artist", fontSize = 16.sp, color = secondaryTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val isFav = currentTrack?.isFavorite == true
            IconButton(onClick = { trackViewModel.toggleFavorite(currentTrack) }) {
                Icon(painter = painterResource(if (isFav) Hicon.LikeFilled else Hicon.Like), contentDescription = "Favorite", modifier = Modifier.size(24.dp), tint = if (isFav) accentColor else Color.Unspecified)
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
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
            val codecText = currentTrack?.codec ?: currentTrack?.mimeType?.substringAfter("audio/")?.uppercase()
            val isLossless = codecText?.contains("FLAC", ignoreCase = true) == true || codecText?.contains("ALAC", ignoreCase = true) == true || codecText?.contains("WAV", ignoreCase = true) == true
            if (codecText != null) {
                Text(codecText, fontSize = 10.sp, color = if (isLossless) accentColor else secondaryTextColor, fontWeight = FontWeight.Bold, modifier = Modifier.background(controlBgColor, RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp))
            }
            Text(String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60), fontSize = 12.sp, color = secondaryTextColor)
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            val isShuffle by trackViewModel.isShuffleEnabled.collectAsStateWithLifecycle(initialValue = false)
            val repeatMode by trackViewModel.repeatMode.collectAsStateWithLifecycle(initialValue = RepeatMode.OFF)
            
            HiconButton(icon = Hicon.Shuffle, contentDescription = "Shuffle", onClick = { triggerHaptic(); trackViewModel.toggleShuffle() }, tint = if (isShuffle) accentColor else Color.Unspecified)
            HiconButton(icon = Hicon.Previous, contentDescription = "Previous", onClick = { triggerHaptic(); trackViewModel.playPrevious() }, modifier = Modifier.size(64.dp))
            
            androidx.compose.material3.FilledIconButton(onClick = { triggerHaptic(); trackViewModel.togglePlayPause() }, modifier = Modifier.size(80.dp), colors = androidx.compose.material3.IconButtonDefaults.filledIconButtonColors(containerColor = accentColor)) {
                Icon(painter = painterResource(if (isPlaying) Hicon.Pause else Hicon.Play), contentDescription = if (isPlaying) "Pause" else "Play", modifier = Modifier.size(24.dp), tint = Color.Unspecified)
            }
            
            HiconButton(icon = Hicon.Next, contentDescription = "Next", onClick = { triggerHaptic(); trackViewModel.playNext() }, modifier = Modifier.size(64.dp))
            
            IconButton(onClick = { triggerHaptic(); trackViewModel.cycleRepeatMode() }) {
                val repeatIcon = if (repeatMode == RepeatMode.ONE) Hicon.RepeatOne else Hicon.Repeat
                Icon(painter = painterResource(repeatIcon), contentDescription = "Repeat", modifier = Modifier.size(24.dp), tint = if (repeatMode != RepeatMode.OFF) accentColor else Color.Unspecified)
            }
        }
INNER_EOF
