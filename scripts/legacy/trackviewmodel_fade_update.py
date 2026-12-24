import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

target = """                if (controller.isPlaying) {
                    for (i in 20 downTo 1) {
                        controller.volume = (i / 20f)
                        delay(25) // 500ms fade out
                    }
                }"""
new_target = """                if (controller.isPlaying) {
                    if (_useCrossfade.value) {
                        for (i in 20 downTo 1) {
                            controller.volume = (i / 20f)
                            delay(25) // 500ms fade out
                        }
                    } else {
                        controller.stop()
                    }
                }"""
content = content.replace(target, new_target)

target2 = """                    // Fade in new track
                    for (i in 1..20) {
                        controller.volume = (i / 20f)
                        delay(25) // 500ms fade in
                    }
                    controller.volume = 1f"""
new_target2 = """                    // Fade in new track
                    if (_useCrossfade.value) {
                        for (i in 1..20) {
                            controller.volume = (i / 20f)
                            delay(25) // 500ms fade in
                        }
                    }
                    controller.volume = 1f"""
content = content.replace(target2, new_target2)

state_target = "private val _useDynamicColors = MutableStateFlow(true)"
new_state_target = """private val _useCrossfade = MutableStateFlow(true)
    val useCrossfade: StateFlow<Boolean> = _useCrossfade.asStateFlow()
    
    fun toggleCrossfade() {
        _useCrossfade.value = !_useCrossfade.value
    }
    
    private val _useDynamicColors = MutableStateFlow(true)"""
content = content.replace(state_target, new_state_target)
    
with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
