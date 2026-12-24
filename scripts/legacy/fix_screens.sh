cat << 'END' > /tmp/menu.kt
    if (showTrackMenu != null) {
        val track = showTrackMenu!!
        ModalBottomSheet(
            onDismissRequest = { showTrackMenu = null },
            containerColor = Color(0xFF1E1E1E)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp)) {
                val isFav = track.isFavorite
                val options = listOf(
                    "Play Next" to androidx.compose.material.icons.Icons.AutoMirrored.Filled.PlaylistPlay,
                    "Add to Queue" to androidx.compose.material.icons.Icons.AutoMirrored.Filled.QueueMusic,
                    if (isFav) "Remove from Favorites" to androidx.compose.material.icons.Icons.Default.FavoriteBorder else "Add to Favorites" to androidx.compose.material.icons.Icons.Default.Favorite
                )
                options.forEach { (text, icon) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (text) {
                                    "Play Next" -> { trackViewModel.enqueueNext(track) }
                                    "Add to Queue" -> { trackViewModel.enqueue(track) }
                                    "Remove from Favorites", "Add to Favorites" -> trackViewModel.toggleFavorite(track)
                                }
                                showTrackMenu = null
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = if (text.contains("Favorite") && isFav) accentColor else Color.White)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text, color = Color.White, fontSize = 16.sp)
                    }
                }
            }
        }
    }
END
sed -i -e '/TrackMenuDialog(/,+4d' -e '/showTrackMenu?.let { track ->/r /tmp/menu.kt' -e '/showTrackMenu?.let { track ->/d' app/src/main/java/com/example/ui/LikedScreen.kt
sed -i -e '/TrackMenuDialog(/,+4d' -e '/showTrackMenu?.let { track ->/r /tmp/menu.kt' -e '/showTrackMenu?.let { track ->/d' app/src/main/java/com/example/ui/RecentScreen.kt
