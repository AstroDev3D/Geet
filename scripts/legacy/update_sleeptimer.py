import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

sleep_timer_funcs = """
    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        _sleepTimerMinutesLeft.value = minutes
        sleepTimerJob = viewModelScope.launch {
            var minsLeft = minutes
            while (minsLeft > 0) {
                delay(60000)
                minsLeft--
                _sleepTimerMinutesLeft.value = minsLeft
            }
            mediaController?.stop()
            _isPlaying.value = false
            _sleepTimerMinutesLeft.value = null
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _sleepTimerMinutesLeft.value = null
    }
"""

content = content.replace("fun toggleCrossfade()", sleep_timer_funcs.strip() + "\n\n    fun toggleCrossfade()")

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
