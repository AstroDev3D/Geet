with open("app/src/main/java/com/example/data/PlaybackPreferences.kt", "r") as f:
    text = f.read()

import re

# Insert the import
text = text.replace("import kotlinx.coroutines.flow.asStateFlow", "import kotlinx.coroutines.flow.asStateFlow\nimport com.example.ui.SortMode")

# Replace recentSortMode string stuff with a generic function or properties for SortModes
# Find recentSortMode
text = re.sub(r'private val _recentSortMode = MutableStateFlow\(prefs\.getString\("recent_sort_mode", "DATE_DESC"\) \?: "DATE_DESC"\)[\s\S]*?\}', '', text)

# Add generic sort modes for all screen types
new_prefs = """
    fun getSortMode(screen: String, defaultMode: SortMode = SortMode.DATE_NEWEST): SortMode {
        val saved = prefs.getString("sort_mode_$screen", defaultMode.name) ?: defaultMode.name
        return try { SortMode.valueOf(saved) } catch (e: Exception) { defaultMode }
    }
    
    fun setSortMode(screen: String, mode: SortMode) {
        prefs.edit().putString("sort_mode_$screen", mode.name).apply()
    }
"""

text = text[:-2] + new_prefs + "\n}\n"

with open("app/src/main/java/com/example/data/PlaybackPreferences.kt", "w") as f:
    f.write(text)
