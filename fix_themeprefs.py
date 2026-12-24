import re

with open("app/src/main/java/com/example/ui/theme/ThemePreferences.kt", "r") as f:
    text = f.read()

# Ah, it's SharedPreferences, not DataStore! My script assumed DataStore because of `booleanPreferencesKey`.
if "val reduceAnimations" not in text:
    text = text.replace("private const val KEY_PLAYER_ARTWORK_COLORS = \"player_artwork_colors\"", "private const val KEY_PLAYER_ARTWORK_COLORS = \"player_artwork_colors\"\n        private const val KEY_REDUCE_ANIMATIONS = \"reduce_animations\"\n        private const val KEY_REDUCE_BLUR = \"reduce_blur\"")
    
    text = text.replace("val amoledTheme: StateFlow<Boolean> = _amoledTheme.asStateFlow()", "val amoledTheme: StateFlow<Boolean> = _amoledTheme.asStateFlow()\n\n    private val _reduceAnimations = MutableStateFlow(prefs.getBoolean(KEY_REDUCE_ANIMATIONS, false))\n    val reduceAnimations: StateFlow<Boolean> = _reduceAnimations.asStateFlow()\n\n    private val _reduceBlur = MutableStateFlow(prefs.getBoolean(KEY_REDUCE_BLUR, false))\n    val reduceBlur: StateFlow<Boolean> = _reduceBlur.asStateFlow()")
    
    text = text.replace("fun setAmoledTheme(enabled: Boolean) {", "fun setReduceAnimations(enabled: Boolean) {\n        prefs.edit().putBoolean(KEY_REDUCE_ANIMATIONS, enabled).apply()\n        _reduceAnimations.value = enabled\n    }\n\n    fun setReduceBlur(enabled: Boolean) {\n        prefs.edit().putBoolean(KEY_REDUCE_BLUR, enabled).apply()\n        _reduceBlur.value = enabled\n    }\n\n    fun setAmoledTheme(enabled: Boolean) {")

with open("app/src/main/java/com/example/ui/theme/ThemePreferences.kt", "w") as f:
    f.write(text)

