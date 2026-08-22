import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

# We need to find addTracksFromUris
# and add newly imported tracks to the "Recently Added" playlist.
# Wait, let's just make a function `ensureRecentlyAddedPlaylist` and call it on init, and when tracks are imported.

init_target = """    init {
        // Observe playlists
        viewModelScope.launch {
            repository.getAllPlaylists().collect { list ->
                _playlists.value = list
            }
        }"""

new_init = """    init {
        // Ensure Recently Added playlist exists
        viewModelScope.launch {
            val existing = repository.getAllPlaylists().value.firstOrNull { it.name == "Recently Added" }
            if (existing == null) {
                repository.createPlaylist("Recently Added")
            }
        }
        
        // Observe playlists
        viewModelScope.launch {
            repository.getAllPlaylists().collect { list ->
                _playlists.value = list
            }
        }"""

content = content.replace(init_target, new_init)

# Now in addTracksFromUris
target_after_import = """                    // We only want to play the first track automatically if there was nothing playing
                    if (successCount == 0 && _currentTrack.value == null) {"""

new_after_import = """                    // Add to Recently Added playlist
                    val recentlyAdded = _playlists.value.firstOrNull { it.name == "Recently Added" }
                    if (recentlyAdded != null) {
                        repository.addTrackToPlaylist(recentlyAdded.id, insertedId.toInt())
                    }
                    
                    // We only want to play the first track automatically if there was nothing playing
                    if (successCount == 0 && _currentTrack.value == null) {"""

content = content.replace(target_after_import, new_after_import)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
