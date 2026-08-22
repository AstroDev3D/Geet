import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

target = "private val _sleepTimerMinutesLeft = MutableStateFlow<Int?>(null)"
new_target = """private val _sleepTimerMinutesLeft = MutableStateFlow<Int?>(null)

    private val _useDynamicColors = MutableStateFlow(true)
    val useDynamicColors: StateFlow<Boolean> = _useDynamicColors.asStateFlow()
    
    fun toggleDynamicColors() {
        _useDynamicColors.value = !_useDynamicColors.value
        // We could persist this to SharedPreferences, but for now just keep in VM
    }"""
    
content = content.replace(target, new_target)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
