import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

# Add queue variables
if "val queue: StateFlow<List<Track>>" not in content:
    queue_defs = """
    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()
"""
    content = content.replace("val useCrossfade: StateFlow<Boolean> = _useCrossfade.asStateFlow()", "val useCrossfade: StateFlow<Boolean> = _useCrossfade.asStateFlow()" + queue_defs)

# Update playNext
new_play_next = """
    fun playNext() {
        val currentList = if (_queue.value.isNotEmpty()) _queue.value else tracks.value
        if (currentList.isEmpty()) return

        if (_repeatMode.value == RepeatMode.ONE && _currentTrack.value != null) {
            _currentTrack.value?.let { playTrack(it) }
            return
        }

        if (_isShuffleEnabled.value && currentList.size > 1) {
            val currentId = _currentTrack.value?.id
            val otherTracks = currentList.filter { it.id != currentId }
            val nextTrack = otherTracks.random()
            playTrack(nextTrack)
            return
        }

        val currentIndex = currentList.indexOfFirst { it.id == _currentTrack.value?.id }
        if (currentIndex != -1 && currentIndex + 1 < currentList.size) {
            playTrack(currentList[currentIndex + 1])
        } else if (_repeatMode.value == RepeatMode.ALL && currentList.isNotEmpty()) {
            playTrack(currentList[0])
        } else {
            mediaController?.stop()
            _isPlaying.value = false
        }
    }
"""
content = re.sub(r'fun playNext\(\) \{[\s\S]*?(?=fun playPrevious)', new_play_next.strip() + '\n\n    ', content)

# Update playPrevious
new_play_prev = """
    fun playPrevious() {
        val currentList = if (_queue.value.isNotEmpty()) _queue.value else tracks.value
        if (currentList.isEmpty()) return

        if (_progress.value > 0.05f) { // If more than 5% into the song, restart it
            mediaController?.seekTo(0)
            _progress.value = 0f
            return
        }

        val currentIndex = currentList.indexOfFirst { it.id == _currentTrack.value?.id }
        if (currentIndex > 0) {
            playTrack(currentList[currentIndex - 1])
        } else if (_repeatMode.value == RepeatMode.ALL && currentList.isNotEmpty()) {
            playTrack(currentList.last())
        } else {
            mediaController?.seekTo(0)
            _progress.value = 0f
        }
    }
"""
content = re.sub(r'fun playPrevious\(\) \{[\s\S]*?(?=fun togglePlayPause)', new_play_prev.strip() + '\n\n    ', content)

# Add Queue Management functions
if "fun reorderQueue" not in content:
    queue_mgmt = """
    fun setQueue(newQueue: List<Track>) {
        _queue.value = newQueue
    }
    
    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (fromIndex in currentQueue.indices && toIndex in currentQueue.indices) {
            val item = currentQueue.removeAt(fromIndex)
            currentQueue.add(toIndex, item)
            _queue.value = currentQueue
        }
    }
    
    fun removeFromQueue(track: Track) {
        val currentQueue = _queue.value.toMutableList()
        currentQueue.remove(track)
        _queue.value = currentQueue
    }
    
    fun clearQueue() {
        _queue.value = emptyList()
    }
"""
    content = content.replace("fun togglePlayPause()", queue_mgmt.strip() + "\n\n    fun togglePlayPause()")

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
