import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

start_idx = content.find("private fun startProgressUpdater() {")
end_marker = '            }\n        }\n    }'
end_idx = content.find(end_marker, start_idx) + len(end_marker)

new_func = """private fun startProgressUpdater() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (kotlinx.coroutines.isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val pos = controller.currentPosition.toFloat()
                    val dur = controller.duration.toFloat()
                    if (dur > 0 && controller.duration != androidx.media3.common.C.TIME_UNSET) {
                        _progress.value = (pos / dur).coerceIn(0f, 1f)
                    }
                }
                delay(500)
            }
        }
    }"""

new_content = content[:start_idx] + new_func + content[end_idx:]

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(new_content)
