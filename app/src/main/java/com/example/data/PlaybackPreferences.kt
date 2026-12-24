package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.ui.SortMode

class PlaybackPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("playback_prefs", Context.MODE_PRIVATE)

    private val _crossfadeEnabled = MutableStateFlow(prefs.getBoolean("crossfade_enabled", true))
    val crossfadeEnabled: StateFlow<Boolean> = _crossfadeEnabled.asStateFlow()

    private val _crossfadeDurationMs = MutableStateFlow(prefs.getInt("crossfade_duration", 3000))
    val crossfadeDurationMs: StateFlow<Int> = _crossfadeDurationMs.asStateFlow()

    private val _autoLoadQueue = MutableStateFlow(prefs.getBoolean("auto_load_queue", true))
    val autoLoadQueue: StateFlow<Boolean> = _autoLoadQueue.asStateFlow()

    private val _saveMusicHistory = MutableStateFlow(prefs.getBoolean("save_music_history", true))
    val saveMusicHistory: StateFlow<Boolean> = _saveMusicHistory.asStateFlow()

    fun setCrossfadeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("crossfade_enabled", enabled).apply()
        _crossfadeEnabled.value = enabled
    }

    fun setCrossfadeDuration(durationMs: Int) {
        val value = durationMs.coerceIn(1000, 12000)
        prefs.edit().putInt("crossfade_duration", value).apply()
        _crossfadeDurationMs.value = value
    }

    fun setAutoLoadQueue(enabled: Boolean) {
        prefs.edit().putBoolean("auto_load_queue", enabled).apply()
        _autoLoadQueue.value = enabled
    }

    fun setSaveMusicHistory(enabled: Boolean) {
        prefs.edit().putBoolean("save_music_history", enabled).apply()
        _saveMusicHistory.value = enabled
    }

    

    fun getSortMode(screen: String, defaultMode: SortMode = SortMode.DATE_NEWEST): SortMode {
        val saved = prefs.getString("sort_mode_$screen", defaultMode.name) ?: defaultMode.name
        return try { SortMode.valueOf(saved) } catch (e: Exception) { defaultMode }
    }
    
    fun setSortMode(screen: String, mode: SortMode) {
        prefs.edit().putString("sort_mode_$screen", mode.name).apply()
    }

}
