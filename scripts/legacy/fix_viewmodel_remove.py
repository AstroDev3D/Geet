import re
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

target = """    fun removeFromQueue(track: Track) {
        val currentQueue = _queue.value.toMutableList()
        val index = currentQueue.indexOf(track)
        if (index != -1) {
            currentQueue.removeAt(index)
            _queue.value = currentQueue
            mediaController?.removeMediaItem(index)
        }
    }"""

replacement = """    fun removeFromQueue(track: Track) {
        val currentQueue = _queue.value.toMutableList()
        val index = currentQueue.indexOf(track)
        if (index != -1) {
            currentQueue.removeAt(index)
            _queue.value = currentQueue
            mediaController?.removeMediaItem(index)
        }
    }

    fun removeFromQueueAt(index: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (index in currentQueue.indices) {
            currentQueue.removeAt(index)
            _queue.value = currentQueue
            mediaController?.removeMediaItem(index)
        }
    }"""

text = text.replace(target, replacement)
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
