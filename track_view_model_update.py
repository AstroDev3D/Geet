import re
import os

path = "app/src/main/java/com/example/ui/TrackViewModel.kt"
with open(path, "r") as f:
    content = f.read()

# Let's add the requested StateFlows if they are missing
additions = """
    private val _playerStyle = kotlinx.coroutines.flow.MutableStateFlow(com.example.ui.player.PlayerStyle.CLASSIC)
    val playerStyle: kotlinx.coroutines.flow.StateFlow<com.example.ui.player.PlayerStyle> = _playerStyle

    fun setPlayerStyle(style: com.example.ui.player.PlayerStyle) {
        _playerStyle.value = style
    }

    private val _shuffleModeEnabled = kotlinx.coroutines.flow.MutableStateFlow(false)
    val shuffleModeEnabled: kotlinx.coroutines.flow.StateFlow<Boolean> = _shuffleModeEnabled

    fun toggleShuffle() {
        _shuffleModeEnabled.value = !_shuffleModeEnabled.value
        mediaController?.shuffleModeEnabled = _shuffleModeEnabled.value
    }

    private val _repeatMode = kotlinx.coroutines.flow.MutableStateFlow(androidx.media3.common.Player.REPEAT_MODE_OFF)
    val repeatMode: kotlinx.coroutines.flow.StateFlow<Int> = _repeatMode

    fun toggleRepeat() {
        val next = when (_repeatMode.value) {
            androidx.media3.common.Player.REPEAT_MODE_OFF -> androidx.media3.common.Player.REPEAT_MODE_ALL
            androidx.media3.common.Player.REPEAT_MODE_ALL -> androidx.media3.common.Player.REPEAT_MODE_ONE
            else -> androidx.media3.common.Player.REPEAT_MODE_OFF
        }
        _repeatMode.value = next
        mediaController?.repeatMode = next
    }

    private val _isCurrentSongLiked = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isCurrentSongLiked: kotlinx.coroutines.flow.StateFlow<Boolean> = _isCurrentSongLiked
    
    fun toggleLike() {
        _isCurrentSongLiked.value = !_isCurrentSongLiked.value
        // TODO: Save to Room
    }

    private val _sleepTimer = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val sleepTimer: kotlinx.coroutines.flow.StateFlow<Long> = _sleepTimer
    private var sleepTimerJob: kotlinx.coroutines.Job? = null

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes == 0) {
            _sleepTimer.value = 0L
            return
        }
        sleepTimerJob = viewModelScope.launch {
            _sleepTimer.value = minutes * 60_000L
            while (_sleepTimer.value > 0) {
                kotlinx.coroutines.delay(1000)
                _sleepTimer.value -= 1000
            }
            togglePlayPause()
        }
    }
"""

if "val playerStyle" not in content:
    content = content.replace("class TrackViewModel", "import kotlinx.coroutines.launch\n\nclass TrackViewModel")
    content = content.replace("fun togglePlayPause() {", additions + "\n    fun togglePlayPause() {")
    with open(path, "w") as f:
        f.write(content)
    print("Added StateFlows to TrackViewModel")
else:
    print("StateFlows already exist")
