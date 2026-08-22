import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

state_funcs = """
    private val _showPlayerBottomSheet = MutableStateFlow(false)
    val showPlayerBottomSheet: StateFlow<Boolean> = _showPlayerBottomSheet.asStateFlow()

    fun showPlayerBottomSheet() {
        _showPlayerBottomSheet.value = true
    }

    fun dismissPlayerBottomSheet() {
        _showPlayerBottomSheet.value = false
    }
"""

content = content.replace("private val _searchQuery = MutableStateFlow(\"\")", state_funcs.strip() + "\n\n    private val _searchQuery = MutableStateFlow(\"\")")

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
