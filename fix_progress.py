import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

old_updater = """        progressJob = viewModelScope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val currentPos = controller.currentPosition
                    val duration = controller.duration
                    if (duration > 0) {
                        _progress.value = currentPos.toFloat() / duration.toFloat()
                    }
                }
                delay(1000)
            }
        }"""

new_updater = """        progressJob = viewModelScope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val currentPos = controller.currentPosition
                    val duration = controller.duration
                    if (duration != androidx.media3.common.C.TIME_UNSET && duration > 0 && currentPos >= 0) {
                        _progress.value = currentPos.toFloat() / duration.toFloat()
                    }
                }
                delay(1000)
            }
        }"""

content = content.replace(old_updater, new_updater)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
