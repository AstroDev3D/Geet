sed -i '1i import com.example.ui.components.Hicon\nimport com.example.ui.components.HiconButton\nimport androidx.compose.ui.res.painterResource\nimport com.example.R' app/src/main/java/com/example/ui/PlayerViews.kt

sed -i 's/Icon(if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Favorite", tint = if (isFav) accentColor else primaryTextColor)/Icon(painter = painterResource(if (isFav) Hicon.LikeFilled else Hicon.Like), contentDescription = "Favorite", modifier = Modifier.size(24.dp), tint = if (isFav) accentColor else Color.Unspecified)/g' app/src/main/java/com/example/ui/PlayerViews.kt

sed -i 's/IconButton(onClick = { triggerHaptic(); trackViewModel.toggleShuffle() }) { Icon(Icons.Default.Shuffle, "Shuffle", tint = if (isShuffle) accentColor else secondaryTextColor) }/HiconButton(icon = Hicon.Shuffle, contentDescription = "Shuffle", onClick = { triggerHaptic(); trackViewModel.toggleShuffle() }, tint = if (isShuffle) accentColor else Color.Unspecified)/g' app/src/main/java/com/example/ui/PlayerViews.kt

sed -i 's/IconButton(onClick = { triggerHaptic(); trackViewModel.playPrevious() }, modifier = Modifier.size(64.dp)) { Icon(Icons.Default.SkipPrevious, "Previous", tint = primaryTextColor, modifier = Modifier.size(40.dp)) }/HiconButton(icon = Hicon.Previous, contentDescription = "Previous", onClick = { triggerHaptic(); trackViewModel.playPrevious() }, modifier = Modifier.size(64.dp))/g' app/src/main/java/com/example/ui/PlayerViews.kt

sed -i 's/IconButton(onClick = { triggerHaptic(); trackViewModel.playNext() }, modifier = Modifier.size(64.dp)) { Icon(Icons.Default.SkipNext, "Next", tint = primaryTextColor, modifier = Modifier.size(40.dp)) }/HiconButton(icon = Hicon.Next, contentDescription = "Next", onClick = { triggerHaptic(); trackViewModel.playNext() }, modifier = Modifier.size(64.dp))/g' app/src/main/java/com/example/ui/PlayerViews.kt

sed -i 's/IconButton(onClick = onQueueClick) { Icon(Icons.Default.QueueMusic, "Queue", tint = secondaryTextColor) }/HiconButton(icon = Hicon.Queue, contentDescription = "Queue", onClick = onQueueClick)/g' app/src/main/java/com/example/ui/PlayerViews.kt

sed -i 's/IconButton(onClick = onLyricsClick) { Icon(Icons.Default.Lyrics, "Lyrics", tint = secondaryTextColor) }/HiconButton(icon = Hicon.Lyrics, contentDescription = "Lyrics", onClick = onLyricsClick)/g' app/src/main/java/com/example/ui/PlayerViews.kt

