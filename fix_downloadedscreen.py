import re
with open("app/src/main/java/com/example/ui/DownloadedScreen.kt", "r") as f:
    text = f.read()

target = """    if (showTrackMenu != null) {
        val track = showTrackMenu!!
        ModalBottomSheet(
            onDismissRequest = { showTrackMenu = null },
            containerColor = Color(0xFF1E1E1E)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp)) {
                val isFav = track.isFavorite
                val options = listOf(
                    "Play Next" to Icons.Default.PlaylistPlay,
                    "Add to Queue" to Icons.Default.QueueMusic,
                    if (isFav) "Remove from Favorites" to Icons.Default.FavoriteBorder else "Add to Favorites" to Icons.Default.Favorite,
                    "Add to Playlist" to Icons.Default.PlaylistAdd,
                    "Delete Track" to Icons.Default.Delete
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
                                    "Add to Playlist" -> showAddToPlaylistTrack = track
                                    "Delete Track" -> showDeleteDialog = track
                                }
                                showTrackMenu = null
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = if (text.contains("Favorite") && isFav) accentColor else Color.White)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text, color = Color.White)
                    }
                }
            }
        }
    }"""

replacement = """    var showTrackDetails by remember { mutableStateOf<com.example.data.Track?>(null) }
    
    if (showTrackMenu != null) {
        com.example.ui.components.SongActionMenu(
            track = showTrackMenu!!,
            trackViewModel = trackViewModel,
            onDismiss = { showTrackMenu = null },
            onDetails = { showTrackDetails = it },
            onAddToPlaylist = { showAddToPlaylistTrack = it }
        )
    }
    
    if (showTrackDetails != null) {
        com.example.ui.components.TrackDetailsDialog(track = showTrackDetails!!, onDismiss = { showTrackDetails = null })
    }"""

text = text.replace(target, replacement)

with open("app/src/main/java/com/example/ui/DownloadedScreen.kt", "w") as f:
    f.write(text)
