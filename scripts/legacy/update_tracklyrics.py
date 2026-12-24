import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

lyrics_func = """
    fun updateTrackLyrics(trackId: Long, lyrics: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val track = repository.allTracks.value.find { it.id == trackId } ?: return@launch
            val updated = track.copy(lyrics = lyrics)
            repository.updateTrack(updated)
            if (_currentTrack.value?.id == trackId) {
                _currentTrack.value = updated
            }
        }
    }
"""

content = content.replace("fun toggleFavorite(track: Track)", lyrics_func.strip() + "\n\n    fun toggleFavorite(track: Track)")

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
