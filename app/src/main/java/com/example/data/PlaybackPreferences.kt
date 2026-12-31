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
    private val _eqEnabled = MutableStateFlow(
        if (prefs.contains("eq_enabled")) {
            prefs.getBoolean("eq_enabled", false)
        } else {
            (prefs.getString("eq_preset", "Off") ?: "Off") != "Off"
        }
    )
    val eqEnabled: StateFlow<Boolean> = _eqEnabled.asStateFlow()

    private val _eqParametricMode = MutableStateFlow(prefs.getBoolean("eq_parametric_mode", false))
    val eqParametricMode: StateFlow<Boolean> = _eqParametricMode.asStateFlow()

    private val _globalGainDb = MutableStateFlow(prefs.getFloat("global_gain_db", 0f))
    val globalGainDb: StateFlow<Float> = _globalGainDb.asStateFlow()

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

    fun setEqEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("eq_enabled", enabled).apply()
        _eqEnabled.value = enabled
    }

    fun setEqParametricMode(enabled: Boolean) {
        prefs.edit().putBoolean("eq_parametric_mode", enabled).apply()
        _eqParametricMode.value = enabled
    }

    fun setGlobalGainDb(db: Float) {
        val clamped = db.coerceIn(-12f, 12f)
        prefs.edit().putFloat("global_gain_db", clamped).apply()
        _globalGainDb.value = clamped
    }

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
        val normalized = com.example.service.EqBandTables.normalizeCount(count)
        prefs.edit().putInt("eq_band_count", normalized).apply()
        _eqBandCount.value = normalized
    }

    fun getEqBandGains(count: Int): List<Float> {
        val normalized = com.example.service.EqBandTables.normalizeCount(count)
        val raw = prefs.getString("eq_band_gains_$normalized", null)
        if (!raw.isNullOrBlank()) {
            val parsed = raw.split(",").mapNotNull { it.toFloatOrNull() }
            if (parsed.isNotEmpty()) {
                return com.example.service.EqBandTables.interpolateGains(parsed, normalized)
            }
        }
        val legacy = prefs.getString("eq_band_gains_5", null)
        if (!legacy.isNullOrBlank()) {
            val parsed = legacy.split(",").mapNotNull { it.toFloatOrNull() }
            if (parsed.isNotEmpty()) {
                return com.example.service.EqBandTables.interpolateGains(parsed, normalized)
            }
        }
        return List(normalized) { 0f }
    }

    fun setEqBandGains(count: Int, gains: List<Float>) {
        val normalized = com.example.service.EqBandTables.normalizeCount(count)
        val safe = com.example.service.EqBandTables.interpolateGains(gains, normalized)
        prefs.edit().putString("eq_band_gains_$normalized", safe.joinToString(",")).apply()
    }

    fun getParametricFilters(): List<com.example.service.ParametricFilter> {
        val raw = prefs.getString("eq_parametric_filters", null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.split("|").mapNotNull { entry ->
            val parts = entry.split(",")
            if (parts.size != 4) return@mapNotNull null
            val freq = parts[1].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null
            val gain = parts[2].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null
            val q = parts[3].toDoubleOrNull()?.takeIf { it.isFinite() } ?: return@mapNotNull null
            com.example.service.ParametricFilter(
                type = com.example.service.EqFilterType.fromWire(parts[0]),
                frequency = freq,
                gainDb = gain,
                q = q,
            ).clamped()
        }.take(com.example.service.ParametricFilter.MAX_FILTERS)
    }

    fun saveParametricFilters(filters: List<com.example.service.ParametricFilter>) {
        val encoded = filters.take(com.example.service.ParametricFilter.MAX_FILTERS).joinToString("|") { f ->
            val safe = f.clamped()
            "${safe.type.wireName},${safe.frequency},${safe.gainDb},${safe.q}"
        }
        prefs.edit().putString("eq_parametric_filters", encoded).apply()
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
                    if (values.size >= 5) put(parts[0], values)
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

    /** Re-emits all in-memory StateFlows from disk after a backup restore. */
    fun reloadFromDisk() {
        _crossfadeEnabled.value = prefs.getBoolean("crossfade_enabled", true)
        _crossfadeDurationMs.value = prefs.getInt("crossfade_duration", 3000)
        _autoLoadQueue.value = prefs.getBoolean("auto_load_queue", true)
        _saveMusicHistory.value = prefs.getBoolean("save_music_history", true)
        _soundCheckEnabled.value = prefs.getBoolean("sound_check_enabled", false)
        _eqPreset.value = prefs.getString("eq_preset", "Off") ?: "Off"
        _eqEnabled.value = if (prefs.contains("eq_enabled")) {
            prefs.getBoolean("eq_enabled", false)
        } else {
            _eqPreset.value != "Off"
        }
        _eqParametricMode.value = prefs.getBoolean("eq_parametric_mode", false)
        _globalGainDb.value = prefs.getFloat("global_gain_db", 0f)
        _keepPitch.value = prefs.getBoolean("keep_pitch", true)
        _bassBoostStrength.value = prefs.getInt("bass_boost_strength", 0)
        _virtualizerStrength.value = prefs.getInt("virtualizer_strength", 0)
        _eqPreampDb.value = prefs.getFloat("eq_preamp_db", 0f)
        _eqBandCount.value = com.example.service.EqBandTables.normalizeCount(prefs.getInt("eq_band_count", 5))
    }
}
