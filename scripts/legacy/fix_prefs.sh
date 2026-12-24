sed -i '$d' app/src/main/java/com/example/data/PlaybackPreferences.kt

cat << 'END' >> app/src/main/java/com/example/data/PlaybackPreferences.kt

    private val _recentSortMode = MutableStateFlow(prefs.getString("recent_sort_mode", "DATE_DESC") ?: "DATE_DESC")
    val recentSortMode: StateFlow<String> = _recentSortMode.asStateFlow()

    fun setRecentSortMode(mode: String) {
        prefs.edit().putString("recent_sort_mode", mode).apply()
        _recentSortMode.value = mode
    }
}
END
