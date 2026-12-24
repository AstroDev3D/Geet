import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

target = """                _isShuffleEnabled.value = controller.shuffleModeEnabled
                _repeatMode.value = when (controller.repeatMode) {
                    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                    else -> RepeatMode.OFF
                }"""

replacement = """                _isShuffleEnabled.value = controller.shuffleModeEnabled
                _repeatMode.value = when (controller.repeatMode) {
                    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                    else -> RepeatMode.OFF
                }
                _isPlaying.value = controller.isPlaying
                
                controller.currentMediaItem?.mediaId?.toIntOrNull()?.let { id ->
                    viewModelScope.launch {
                        val tracksList = repository.allTracks.first()
                        val track = tracksList.find { it.id == id }
                        if (track != null) {
                            _currentTrack.value = track
                            com.example.util.AppDiagnostics.currentTrackName = track.title
                        }
                    }
                }
                
                startProgressUpdater()"""

new_text = text.replace(target, replacement)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(new_text)

