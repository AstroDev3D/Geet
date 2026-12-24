import re
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# Fix onMediaItemTransition to use allTracks.first() instead of tracks.value synchronously
old_block = """                        mediaItem?.mediaId?.toIntOrNull()?.let { id ->
                            val currentList = if (_queue.value.isNotEmpty()) _queue.value else tracks.value
                            val track = currentList.find { it.id == id }
                            if (track != null) {
                                _currentTrack.value = track
                                com.example.util.AppDiagnostics.currentTrackName = track.title
                                kotlinx.coroutines.GlobalScope.launch {
                                    if (playbackPrefs.saveMusicHistory.value) { repository.updateLastPlayed(track.id, System.currentTimeMillis()) }
                                }
                            }
                        }"""

new_block = """                        mediaItem?.mediaId?.toIntOrNull()?.let { id ->
                            viewModelScope.launch {
                                val tracksList = repository.allTracks.first()
                                val track = tracksList.find { it.id == id }
                                if (track != null) {
                                    _currentTrack.value = track
                                    com.example.util.AppDiagnostics.currentTrackName = track.title
                                    if (playbackPrefs.saveMusicHistory.value) { repository.updateLastPlayed(track.id, System.currentTimeMillis()) }
                                }
                            }
                        }"""

text = text.replace(old_block, new_block)

# Also fix the init block where the listener is added to ensure we aren't duplicating efforts
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
