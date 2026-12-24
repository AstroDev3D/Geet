import re
with open("app/src/main/java/com/example/ui/RecentScreen.kt", "r") as f:
    text = f.read()

target = """    Scaffold(
        topBar = {"""

replacement = """    var showTrackMenu by remember { mutableStateOf<com.example.data.Track?>(null) }
    var showTrackDetails by remember { mutableStateOf<com.example.data.Track?>(null) }
    var showAddToPlaylistTrack by remember { mutableStateOf<com.example.data.Track?>(null) }
    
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
    }
    
    if (showAddToPlaylistTrack != null) {
        com.example.ui.AddToPlaylistDialog(
            track = showAddToPlaylistTrack!!,
            trackViewModel = trackViewModel,
            onDismiss = { showAddToPlaylistTrack = null }
        )
    }

    Scaffold(
        topBar = {"""

text = text.replace(target, replacement)

text = text.replace("onShowOptions = { {} }", "onShowOptions = { showTrackMenu = track }")

with open("app/src/main/java/com/example/ui/RecentScreen.kt", "w") as f:
    f.write(text)
