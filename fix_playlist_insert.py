with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

old_playlist = """                        // Add to Recently Added playlist
                        val recentlyAdded = playlists.value.firstOrNull { it.name == "Recently Added" }
                        if (recentlyAdded != null) {
                            repository.addTrackToPlaylist(recentlyAdded.id, insertedId.toInt())
                        }"""

new_playlist = """                        // Add to Recently Added playlist
                        val recentlyAdded = playlists.value.firstOrNull { it.name == "Recently Added" }
                        if (recentlyAdded != null) {
                            try {
                                repository.addTrackToPlaylist(recentlyAdded.id, insertedId.toInt())
                            } catch (e: Exception) {
                                android.util.Log.w("GeetImport", "Failed to add track to Recently Added playlist", e)
                            }
                        }"""

content = content.replace(old_playlist, new_playlist)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
