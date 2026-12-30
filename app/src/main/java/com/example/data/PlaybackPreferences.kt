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

    private val _soundCheckEnabled = MutableStateFlow(prefs.getBoolean("sound_check_enabled", false))
    val soundCheckEnabled: StateFlow<Boolean> = _soundCheckEnabled.asStateFlow()

    private val _eqPreset = MutableStateFlow(prefs.getString("eq_preset", "Off") ?: "Off")
    val eqPreset: StateFlow<String> = _eqPreset.asStateFlow()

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

    fun setSoundCheckEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sound_check_enabled", enabled).apply()
        _soundCheckEnabled.value = enabled
    }

    fun setEqPreset(preset: String) {
        prefs.edit().putString("eq_preset", preset).apply()
        _eqPreset.value = preset
    }

    fun getSortMode(screen: String, defaultMode: SortMode = SortMode.DATE_NEWEST): SortMode {
        val saved = prefs.getString("sort_mode_$screen", defaultMode.name) ?: defaultMode.name
        return try { SortMode.valueOf(saved) } catch (e: Exception) { defaultMode }
    }
    
    fun setSortMode(screen: String, mode: SortMode) {
        prefs.edit().putString("sort_mode_$screen", mode.name).apply()
    }

    // --- Per-song & Expressive DSP preferences (no Room schema change) ---
    private val _keepPitch = MutableStateFlow(prefs.getBoolean("keep_pitch", true))
    val keepPitch: StateFlow<Boolean> = _keepPitch.asStateFlow()

    private val _bassBoostStrength = MutableStateFlow(prefs.getInt("bass_boost_strength", 0))
    val bassBoostStrength: StateFlow<Int> = _bassBoostStrength.asStateFlow()

    private val _virtualizerStrength = MutableStateFlow(prefs.getInt("virtualizer_strength", 0))
    val virtualizerStrength: StateFlow<Int> = _virtualizerStrength.asStateFlow()

    private val _eqPreampDb = MutableStateFlow(prefs.getFloat("eq_preamp_db", 0f))
    val eqPreampDb: StateFlow<Float> = _eqPreampDb.asStateFlow()

    private val _eqBandCount = MutableStateFlow(prefs.getInt("eq_band_count", 5))
    val eqBandCount: StateFlow<Int> = _eqBandCount.asStateFlow()

    fun setKeepPitch(keep: Boolean) {
        prefs.edit().putBoolean("keep_pitch", keep).apply()
        _keepPitch.value = keep
    }

    fun setBassBoostStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        prefs.edit().putInt("bass_boost_strength", clamped).apply()
        _bassBoostStrength.value = clamped
    }

    fun setVirtualizerStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        prefs.edit().putInt("virtualizer_strength", clamped).apply()
        _virtualizerStrength.value = clamped
    }

    fun setEqPreampDb(db: Float) {
        val clamped = db.coerceIn(-12f, 12f)
        prefs.edit().putFloat("eq_preamp_db", clamped).apply()
        _eqPreampDb.value = clamped
    }

    fun setEqBandCount(count: Int) {
        prefs.edit().putInt("eq_band_count", count.coerceIn(5, 31)).apply()
        _eqBandCount.value = count.coerceIn(5, 31)
    }

    fun getSongGainDb(trackId: Int): Float? =
        if (prefs.contains("song_gain_$trackId")) prefs.getFloat("song_gain_$trackId", 0f) else null

    fun setSongGainDb(trackId: Int, db: Float?) {
        val editor = prefs.edit()
        if (db == null) editor.remove("song_gain_$trackId") else editor.putFloat("song_gain_$trackId", db.coerceIn(-12f, 12f))
        editor.apply()
    }

    fun getSongSpeed(trackId: Int): Float? =
        if (prefs.contains("song_speed_$trackId")) prefs.getFloat("song_speed_$trackId", 1f) else null

    fun setSongSpeed(trackId: Int, speed: Float?) {
        val editor = prefs.edit()
        if (speed == null) editor.remove("song_speed_$trackId") else editor.putFloat("song_speed_$trackId", speed.coerceIn(0.5f, 2.0f))
        editor.apply()
    }

    fun getSongPitchSemitones(trackId: Int): Float? =
        if (prefs.contains("song_pitch_$trackId")) prefs.getFloat("song_pitch_$trackId", 0f) else null

    fun setSongPitchSemitones(trackId: Int, semitones: Float?) {
        val editor = prefs.edit()
        if (semitones == null) editor.remove("song_pitch_$trackId") else editor.putFloat("song_pitch_$trackId", semitones.coerceIn(-12f, 12f))
        editor.apply()
    }

    fun getSongBpm(trackId: Int): Int? =
        if (prefs.contains("song_bpm_$trackId")) prefs.getInt("song_bpm_$trackId", 0).takeIf { it > 0 } else null

    fun setSongBpm(trackId: Int, bpm: Int?) {
        val editor = prefs.edit()
        if (bpm == null || bpm <= 0) editor.remove("song_bpm_$trackId") else editor.putInt("song_bpm_$trackId", bpm.coerceIn(40, 260))
        editor.apply()
    }

    fun getCustomEqPresets(): Map<String, List<Float>> {
        val raw = prefs.getStringSet("eq_custom_presets", emptySet()).orEmpty()
        return buildMap {
            raw.forEach { entry ->
                val parts = entry.split("::")
                if (parts.size == 2) {
                    val values = parts[1].split(",").mapNotNull { it.toFloatOrNull() }
                    if (values.size >= 5) put(parts[0], values.take(5))
                }
            }
        }
    }

    fun saveCustomEqPresets(presets: Map<String, List<Float>>) {
        val encoded = presets.entries.map { (name, vals) ->
            val safeName = name.replace("::", " ").trim()
            "$safeName::${vals.joinToString(",")}"
        }.toSet()
        prefs.edit().putStringSet("eq_custom_presets", encoded).apply()
    }
}
