import re

with open("app/src/main/java/com/example/ui/PlaylistsScreen.kt", "r") as f:
    text = f.read()

# I need to find the showCreateDialog AlertDialog
old_dialog = """        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        trackViewModel.createPlaylist(newPlaylistName.trim())
                    }
                    showCreateDialog = false
                    newPlaylistName = ""
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false; newPlaylistName = "" }) {
                    Text("Cancel")
                }
            }
        )"""

new_dialog = """        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        trackViewModel.createPlaylistWithTracks(context, newPlaylistName.trim(), selectedUris)
                    }
                    showCreateDialog = false
                    newPlaylistName = ""
                    selectedUris = emptyList()
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false; newPlaylistName = ""; selectedUris = emptyList() }) {
                    Text("Cancel")
                }
            }
        )"""

text = text.replace(old_dialog, new_dialog)

with open("app/src/main/java/com/example/ui/PlaylistsScreen.kt", "w") as f:
    f.write(text)

