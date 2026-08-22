import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

old_secondary = """        Row(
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
        }"""

new_secondary = """        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Shuffle
            AnimatedPlaybackButton(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(32.dp))
                    .background(if (isShuffleEnabled) secondaryControlBg.copy(alpha = 0.5f) else secondaryControlBg),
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
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Repeat
            AnimatedPlaybackButton(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(32.dp))
                    .background(if (repeatMode != RepeatMode.OFF) secondaryControlBg.copy(alpha = 0.5f) else secondaryControlBg),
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
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Favorite
            AnimatedPlaybackButton(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(32.dp))
                    .background(secondaryControlBg),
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
        }"""

content = content.replace(old_secondary, new_secondary)

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)

