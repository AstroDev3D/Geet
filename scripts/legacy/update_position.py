import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    text = f.read()

# Add _playbackPositionMs
text = text.replace('private val _progress = MutableStateFlow(0f)', 'private val _progress = MutableStateFlow(0f)\n    private val _playbackPositionMs = MutableStateFlow(0L)\n    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()')

# Update updater
new_updater = """    private fun startProgressUpdater() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val pos = controller.currentPosition
                    val dur = controller.duration
                    if (dur > 0 && dur != androidx.media3.common.C.TIME_UNSET) {
                        _progress.value = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                    }
                    _playbackPositionMs.value = pos
                } else if (controller != null && !controller.isPlaying) {
                    _playbackPositionMs.value = controller.currentPosition
                }
                delay(32)
            }
        }
    }"""
text = re.sub(r'    private fun startProgressUpdater\(\) \{[\s\S]*?delay\(500\)\n            \}\n        \}', new_updater, text)

# update seek to also update playbackPositionMs immediately
text = text.replace('controller.seekTo(targetMs)', 'controller.seekTo(targetMs)\n            _playbackPositionMs.value = targetMs')

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(text)

