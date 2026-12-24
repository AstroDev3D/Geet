import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

play_playlist = """    fun playPlaylist(playlistId: Long) {
        viewModelScope.launch {
            val tracksList = repository.getTracksForPlaylist(playlistId.toInt()).first()
            if (tracksList.isNotEmpty()) {
                setQueue(tracksList)
                playTrack(tracksList.first())
            }
        }
    }
"""

if "fun playPlaylist" not in content:
    content = content.replace("    fun playTrack(track: Track) {", play_playlist + "\n    fun playTrack(track: Track) {")

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
