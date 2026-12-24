import re

with open("app/src/main/java/com/example/ui/theme/ThemeViewModel.kt", "r") as f:
    text = f.read()

# I used stateIn(viewModelScope) but if ThemePreferences uses StateFlow, I just need to map it or expose it directly.
text = text.replace("val reduceAnimations: StateFlow<Boolean> = themePreferences.reduceAnimations.stateIn(viewModelScope, SharingStarted.Eagerly, false)", "val reduceAnimations: StateFlow<Boolean> = themePreferences.reduceAnimations")
text = text.replace("val reduceBlur: StateFlow<Boolean> = themePreferences.reduceBlur.stateIn(viewModelScope, SharingStarted.Eagerly, false)", "val reduceBlur: StateFlow<Boolean> = themePreferences.reduceBlur")

text = text.replace("fun setReduceAnimations(reduce: Boolean) { viewModelScope.launch { themePreferences.setReduceAnimations(reduce) } }", "fun setReduceAnimations(reduce: Boolean) { themePreferences.setReduceAnimations(reduce) }")
text = text.replace("fun setReduceBlur(reduce: Boolean) { viewModelScope.launch { themePreferences.setReduceBlur(reduce) } }", "fun setReduceBlur(reduce: Boolean) { themePreferences.setReduceBlur(reduce) }")

with open("app/src/main/java/com/example/ui/theme/ThemeViewModel.kt", "w") as f:
    f.write(text)

