import re
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

target = """    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (fromIndex in currentQueue.indices && toIndex in currentQueue.indices) {
            val item = currentQueue.removeAt(fromIndex)
            currentQueue.add(toIndex, item)
            _queue.value = currentQueue
            mediaController?.moveMediaItem(fromIndex, toIndex)
        }
    }"""

replacement = """    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (fromIndex in currentQueue.indices && toIndex in currentQueue.indices) {
            val item = currentQueue.removeAt(fromIndex)
            currentQueue.add(toIndex, item)
            _queue.value = currentQueue
            mediaController?.moveMediaItem(fromIndex, toIndex)
        }
    }
    
    fun swapQueueItems(idx1: Int, idx2: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (idx1 !in currentQueue.indices || idx2 !in currentQueue.indices || idx1 == idx2) return
        
        val temp = currentQueue[idx1]
        currentQueue[idx1] = currentQueue[idx2]
        currentQueue[idx2] = temp
        _queue.value = currentQueue
        
        val minIdx = minOf(idx1, idx2)
        val maxIdx = maxOf(idx1, idx2)
        
        if (maxIdx - minIdx == 1) {
            // Adjacent items, only 1 move needed
            mediaController?.moveMediaItem(maxIdx, minIdx)
        } else {
            // Non-adjacent swap requires 2 moves to preserve middle items
            mediaController?.moveMediaItem(maxIdx, minIdx)
            mediaController?.moveMediaItem(minIdx + 1, maxIdx)
        }
    }"""
text = text.replace(target, replacement)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
