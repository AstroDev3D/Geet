import os

with open("app/src/main/java/com/example/ui/HomeScreen.kt", "r") as f:
    content = f.read()

content = content.replace("""        if (showAddToPlaylistTrack != null && trackViewModel != null) {
            AddToPlaylistDialog(
                track = showAddToPlaylistTrack!!,
                trackViewModel = trackViewModel,
                onDismissRequest = { showAddToPlaylistTrack = null }
            )
        }""", """        showAddToPlaylistTrack?.let { safeTrack ->
            if (trackViewModel != null) {
                AddToPlaylistDialog(
                    track = safeTrack,
                    trackViewModel = trackViewModel,
                    onDismissRequest = { showAddToPlaylistTrack = null }
                )
            }
        }""")

content = content.replace("""        if (selectedPlaylistDetail != null && trackViewModel != null) {
            PlaylistDetailDialog(
                playlist = selectedPlaylistDetail!!,
                trackViewModel = trackViewModel,
                onDismissRequest = { selectedPlaylistDetail = null }
            )
        }""", """        selectedPlaylistDetail?.let { safePlaylist ->
            if (trackViewModel != null) {
                PlaylistDetailDialog(
                    playlist = safePlaylist,
                    trackViewModel = trackViewModel,
                    onDismissRequest = { selectedPlaylistDetail = null }
                )
            }
        }""")

with open("app/src/main/java/com/example/ui/HomeScreen.kt", "w") as f:
    f.write(content)

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "r") as f:
    content = f.read()

content = content.replace("""    if (currentSubScreen != null) {
        SubSettingsScreen(
            title = currentSubScreen!!,
            trackViewModel = trackViewModel,
            onNavigateBack = { currentSubScreen = null }
        )
        return
    }""", """    currentSubScreen?.let { safeTitle ->
        SubSettingsScreen(
            title = safeTitle,
            trackViewModel = trackViewModel,
            onNavigateBack = { currentSubScreen = null }
        )
        return
    }""")

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "w") as f:
    f.write(content)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

content = content.replace("""        val updated = if (current.customPresets.containsKey(presetName)) {
            val bands = current.customPresets[presetName]!!
            current.copy(""", """        val bands = current.customPresets[presetName]
        val updated = if (bands != null) {
            current.copy(""")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)

