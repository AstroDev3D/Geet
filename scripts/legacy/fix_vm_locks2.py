import re
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

target = """    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()"""

replacement = """    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    private val _lockedQueueItems = MutableStateFlow<Set<String>>(emptySet())
    val lockedQueueItems: StateFlow<Set<String>> = _lockedQueueItems.asStateFlow()
    
    fun toggleQueueItemLock(key: String) {
        val current = _lockedQueueItems.value.toMutableSet()
        if (current.contains(key)) {
            current.remove(key)
        } else {
            current.add(key)
        }
        _lockedQueueItems.value = current
    }"""
text = text.replace(target, replacement)
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
