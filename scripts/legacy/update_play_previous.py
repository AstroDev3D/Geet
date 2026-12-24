import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

# Modify playPrevious
old_play_previous = """    fun playPrevious() {
        val currentList = tracks.value
        if (currentList.isEmpty()) return"""

new_play_previous = """    fun playPrevious() {
        val controller = mediaController
        if (controller != null && controller.currentPosition > 3000) {
            controller.seekTo(0)
            _progress.value = 0f
            return
        }

        val currentList = tracks.value
        if (currentList.isEmpty()) return"""

content = content.replace(old_play_previous, new_play_previous)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
