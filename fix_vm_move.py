import re
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

target = """    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (fromIndex in currentQueue.indices && toIndex in currentQueue.indices) {
            val item = currentQueue.removeAt(fromIndex)
            currentQueue.add(toIndex, item)
            _queue.value = currentQueue
        }
    }"""

replacement = """    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toList()
        if (fromIndex !in currentQueue.indices || toIndex !in currentQueue.indices) return
        
        // Regenerate keys to check locks
        val occurrences = mutableMapOf<Int, Int>()
        val keys = currentQueue.map { track ->
            val count = (occurrences[track.id] ?: 0) + 1
            occurrences[track.id] = count
            "queue_${track.id}_$count"
        }
        
        val lockedKeys = _lockedQueueItems.value
        
        if (lockedKeys.contains(keys[fromIndex])) return // Cannot move a locked item
        
        // Extract unlocked items
        val unlockedItems = mutableListOf<com.example.data.Track>()
        val unlockedOriginalIndices = mutableListOf<Int>()
        for (i in currentQueue.indices) {
            if (!lockedKeys.contains(keys[i])) {
                unlockedItems.add(currentQueue[i])
                unlockedOriginalIndices.add(i)
            }
        }
        
        // Find indices in the unlocked sublist
        val fromUnlockedIndex = unlockedOriginalIndices.indexOf(fromIndex)
        // If we move it, we want it to end up such that it sits before/after items.
        // It's easier to just simulate the move in the main list, then correct the locked items.
        
        val tempQueue = currentQueue.toMutableList()
        val item = tempQueue.removeAt(fromIndex)
        tempQueue.add(toIndex, item)
        
        // Now fix the locked items to remain at their absolute original indices
        val finalQueue = arrayOfNulls<com.example.data.Track>(currentQueue.size)
        // Place locked items
        for (i in currentQueue.indices) {
            if (lockedKeys.contains(keys[i])) {
                finalQueue[i] = currentQueue[i]
                tempQueue.remove(currentQueue[i]) // Remove them from temp to place them exactly
            }
        }
        // Place remaining (unlocked) items in empty slots
        var tempIndex = 0
        for (i in finalQueue.indices) {
            if (finalQueue[i] == null) {
                // Wait, tempQueue might have duplicates, remove(track) might remove the wrong occurrence!
                // Better approach: filter tempQueue by checking if it's the exact occurrence? No, tracks are same data class.
            }
        }
    }"""

# Using a simpler reorder algorithm:
replacement2 = """    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toList()
        if (fromIndex !in currentQueue.indices || toIndex !in currentQueue.indices) return
        
        val occurrences = mutableMapOf<Int, Int>()
        val keys = currentQueue.map { track ->
            val count = (occurrences[track.id] ?: 0) + 1
            occurrences[track.id] = count
            "queue_${track.id}_$count"
        }
        val lockedKeys = _lockedQueueItems.value
        
        if (lockedKeys.contains(keys[fromIndex])) return
        
        val newQueue = currentQueue.toMutableList()
        val item = newQueue.removeAt(fromIndex)
        newQueue.add(toIndex, item)
        
        // Fix locked positions
        val finalQueue = mutableListOf<com.example.data.Track>()
        var unlockedIdx = 0
        val unlockedMoved = newQueue.filterIndexed { idx, _ ->
            // In the new list, it's hard to track. Let's filter the UNLOCKED from newQueue.
            // Wait, we can't easily map back.
            false
        }
    }"""

final_replacement = """    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toList()
        if (fromIndex !in currentQueue.indices || toIndex !in currentQueue.indices) return
        
        val occurrences = mutableMapOf<Int, Int>()
        val keys = currentQueue.map { track ->
            val count = (occurrences[track.id] ?: 0) + 1
            occurrences[track.id] = count
            "queue_${track.id}_$count"
        }
        val lockedKeys = _lockedQueueItems.value
        
        if (lockedKeys.contains(keys[fromIndex])) return
        
        // Extract unlocked elements in their current order
        val unlockedTracks = currentQueue.filterIndexed { index, _ -> !lockedKeys.contains(keys[index]) }.toMutableList()
        
        // Where is the moving item in the unlocked list?
        var unlockedFrom = 0
        var unlockedTo = 0
        
        var uIdx = 0
        for (i in currentQueue.indices) {
            if (!lockedKeys.contains(keys[i])) {
                if (i == fromIndex) unlockedFrom = uIdx
                if (i == toIndex) unlockedTo = uIdx
                uIdx++
            } else {
                // If the target index is on a locked item, we place it after or before
                if (i == toIndex) unlockedTo = uIdx
            }
        }
        if (unlockedTo >= unlockedTracks.size) unlockedTo = unlockedTracks.size - 1
        if (unlockedFrom < unlockedTracks.size && unlockedTo < unlockedTracks.size) {
            val movingItem = unlockedTracks.removeAt(unlockedFrom)
            unlockedTracks.add(unlockedTo, movingItem)
        }
        
        // Merge back
        val finalQueue = mutableListOf<com.example.data.Track>()
        var uPtr = 0
        for (i in currentQueue.indices) {
            if (lockedKeys.contains(keys[i])) {
                finalQueue.add(currentQueue[i])
            } else {
                finalQueue.add(unlockedTracks[uPtr++])
            }
        }
        
        _queue.value = finalQueue
    }"""

text = text.replace(target, final_replacement)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
