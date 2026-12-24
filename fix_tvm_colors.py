import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

text = re.sub(r'\s*private val _useDynamicColors = MutableStateFlow\(true\)\s*val useDynamicColors: StateFlow<Boolean> = _useDynamicColors.asStateFlow\(\)\s*fun toggleDynamicColors\(\) \{\s*_useDynamicColors.value = !_useDynamicColors.value\s*\}', '', text)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)

