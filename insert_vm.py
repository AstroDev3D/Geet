import re
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

func = """    fun toggleSpeedDial(track: Track) {
        viewModelScope.launch {
            val newPinned = !track.isPinned
            val updated = track.copy(isPinned = newPinned)
            repository.updatePinned(track.id, newPinned)
            if (_currentTrack.value?.id == track.id) {
                _currentTrack.value = updated
            }
            val currentQueue = _queue.value.toMutableList()
            val index = currentQueue.indexOfFirst { it.id == track.id }
            if (index != -1) {
                currentQueue[index] = updated
                _queue.value = currentQueue
            }
        }
    }
"""

text = text.replace("fun toggleFavorite(track: Track) {", func + "\n    fun toggleFavorite(track: Track) {")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
