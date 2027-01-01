package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.service.EqBandTables
import com.example.ui.SortMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.WeakHashMap

private class SharedPlaybackState(val prefs: SharedPreferences) {
    private fun readEqEnabled(): Boolean =
        if (prefs.contains("eq_enabled")) {
            prefs.getBoolean("eq_enabled", false)
        } else {
            (prefs.getString("eq_preset", "Off") ?: "Off") != "Off"
        }

    private fun readFiniteFloat(key: String, default: Float, min: Float, max: Float): Float {
        val raw = prefs.getFloat(key, default)
        return if (raw.isFinite()) raw.coerceIn(min, max) else default
    }

    val crossfadeEnabled = MutableStateFlow(prefs.getBoolean("crossfade_enabled", true))
    val crossfadeDurationMs = MutableStateFlow(prefs.getInt("crossfade_duration", 3000).coerceIn(1000, 12000))
    val autoLoadQueue = MutableStateFlow(prefs.getBoolean("auto_load_queue", true))
    val saveMusicHistory = MutableStateFlow(prefs.getBoolean("save_music_history", true))
    val soundCheckEnabled = MutableStateFlow(prefs.getBoolean("sound_check_enabled", false))
    val eqPreset = MutableStateFlow(prefs.getString("eq_preset", "Off") ?: "Off")
    val eqEnabled = MutableStateFlow(readEqEnabled())
    val eqParametricMode = MutableStateFlow(prefs.getBoolean("eq_parametric_mode", false))
    val globalGainDb = MutableStateFlow(readFiniteFloat("global_gain_db", 0f, -12f, 12f))
    val keepPitch = MutableStateFlow(prefs.getBoolean("keep_pitch", true))
    val bassBoostStrength = MutableStateFlow(prefs.getInt("bass_boost_strength", 0).coerceIn(0, 1000))
    val virtualizerStrength = MutableStateFlow(prefs.getInt("virtualizer_strength", 0).coerceIn(0, 1000))
    val eqPreampDb = MutableStateFlow(readFiniteFloat("eq_preamp_db", 0f, -12f, 12f))
    val eqBandCount = MutableStateFlow(EqBandTables.normalizeCount(prefs.getInt("eq_band_count", 5)))

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null) {
            reloadAll()
            return@OnSharedPreferenceChangeListener
        }
        when (key) {
            "crossfade_enabled" -> crossfadeEnabled.value = prefs.getBoolean("crossfade_enabled", true)
            "crossfade_duration" -> crossfadeDurationMs.value = prefs.getInt("crossfade_duration", 3000).coerceIn(1000, 12000)
            "auto_load_queue" -> autoLoadQueue.value = prefs.getBoolean("auto_load_queue", true)
            "save_music_history" -> saveMusicHistory.value = prefs.getBoolean("save_music_history", true)
            "sound_check_enabled" -> soundCheckEnabled.value = prefs.getBoolean("sound_check_enabled", false)
            "eq_preset" -> {
                eqPreset.value = prefs.getString("eq_preset", "Off") ?: "Off"
                if (!prefs.contains("eq_enabled")) eqEnabled.value = eqPreset.value != "Off"
            }
            "eq_enabled" -> eqEnabled.value = readEqEnabled()
            "eq_parametric_mode" -> eqParametricMode.value = prefs.getBoolean("eq_parametric_mode", false)
            "global_gain_db" -> globalGainDb.value = readFiniteFloat("global_gain_db", 0f, -12f, 12f)
            "keep_pitch" -> keepPitch.value = prefs.getBoolean("keep_pitch", true)
            "bass_boost_strength" -> bassBoostStrength.value = prefs.getInt("bass_boost_strength", 0).coerceIn(0, 1000)
            "virtualizer_strength" -> virtualizerStrength.value = prefs.getInt("virtualizer_strength", 0).coerceIn(0, 1000)
            "eq_preamp_db" -> eqPreampDb.value = readFiniteFloat("eq_preamp_db", 0f, -12f, 12f)
            "eq_band_count" -> eqBandCount.value = EqBandTables.normalizeCount(prefs.getInt("eq_band_count", 5))
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun reloadAll() {
        crossfadeEnabled.value = prefs.getBoolean("crossfade_enabled", true)
        crossfadeDurationMs.value = prefs.getInt("crossfade_duration", 3000).coerceIn(1000, 12000)
        autoLoadQueue.value = prefs.getBoolean("auto_load_queue", true)
        saveMusicHistory.value = prefs.getBoolean("save_music_history", true)
        soundCheckEnabled.value = prefs.getBoolean("sound_check_enabled", false)
        eqPreset.value = prefs.getString("eq_preset", "Off") ?: "Off"
        eqEnabled.value = readEqEnabled()
        eqParametricMode.value = prefs.getBoolean("eq_parametric_mode", false)
        globalGainDb.value = readFiniteFloat("global_gain_db", 0f, -12f, 12f)
        keepPitch.value = prefs.getBoolean("keep_pitch", true)
        bassBoostStrength.value = prefs.getInt("bass_boost_strength", 0).coerceIn(0, 1000)
        virtualizerStrength.value = prefs.getInt("virtualizer_strength", 0).coerceIn(0, 1000)
        eqPreampDb.value = readFiniteFloat("eq_preamp_db", 0f, -12f, 12f)
        eqBandCount.value = EqBandTables.normalizeCount(prefs.getInt("eq_band_count", 5))
    }
}

class PlaybackPreferences(context: Context) {
    private val appContext = context.applicationContext ?: context
    private val prefs: SharedPreferences = appContext.getSharedPreferences("playback_prefs", Context.MODE_PRIVATE)
    private val shared: SharedPlaybackState = getSharedState(prefs)

    companion object {
        private const val KEY_CUSTOM_PRESETS_JSON = "eq_custom_presets_json"
        private const val KEY_CUSTOM_PRESETS_LEGACY = "eq_custom_presets"

        private val lock = Any()
        private val states = WeakHashMap<SharedPreferences, SharedPlaybackState>()

        private fun getSharedState(prefs: SharedPreferences): SharedPlaybackState =
            synchronized(lock) {
                states.getOrPut(prefs) { SharedPlaybackState(prefs) }
            }

        private fun finiteOr(value: Float, default: Float, min: Float, max: Float): Float =
            if (value.isFinite()) value.coerceIn(min, max) else default

        @Volatile
        private var instance: PlaybackPreferences? = null

        fun getInstance(context: Context): PlaybackPreferences {
            return instance ?: synchronized(lock) {
                instance ?: PlaybackPreferences(context.applicationContext ?: context).also { instance = it }
            }
        }
    }

    val crossfadeEnabled: StateFlow<Boolean> = shared.crossfadeEnabled.asStateFlow()
    val crossfadeDurationMs: StateFlow<Int> = shared.crossfadeDurationMs.asStateFlow()
    val autoLoadQueue: StateFlow<Boolean> = shared.autoLoadQueue.asStateFlow()
    val saveMusicHistory: StateFlow<Boolean> = shared.saveMusicHistory.asStateFlow()
    val soundCheckEnabled: StateFlow<Boolean> = shared.soundCheckEnabled.asStateFlow()
    val eqPreset: StateFlow<String> = shared.eqPreset.asStateFlow()
    val eqEnabled: StateFlow<Boolean> = shared.eqEnabled.asStateFlow()
    val eqParametricMode: StateFlow<Boolean> = shared.eqParametricMode.asStateFlow()
    val globalGainDb: StateFlow<Float> = shared.globalGainDb.asStateFlow()
    val keepPitch: StateFlow<Boolean> = shared.keepPitch.asStateFlow()
    val bassBoostStrength: StateFlow<Int> = shared.bassBoostStrength.asStateFlow()
    val virtualizerStrength: StateFlow<Int> = shared.virtualizerStrength.asStateFlow()
    val eqPreampDb: StateFlow<Float> = shared.eqPreampDb.asStateFlow()
    val eqBandCount: StateFlow<Int> = shared.eqBandCount.asStateFlow()

    fun setCrossfadeEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("crossfade_enabled", enabled) }
        shared.crossfadeEnabled.value = enabled
    }

    fun setCrossfadeDuration(durationMs: Int) {
        val value = durationMs.coerceIn(1000, 12000)
        prefs.edit { putInt("crossfade_duration", value) }
        shared.crossfadeDurationMs.value = value
    }

    fun setAutoLoadQueue(enabled: Boolean) {
        prefs.edit { putBoolean("auto_load_queue", enabled) }
        shared.autoLoadQueue.value = enabled
    }

    fun setSaveMusicHistory(enabled: Boolean) {
        prefs.edit { putBoolean("save_music_history", enabled) }
        shared.saveMusicHistory.value = enabled
    }

    fun setSoundCheckEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("sound_check_enabled", enabled) }
        shared.soundCheckEnabled.value = enabled
    }

    fun setEqPreset(preset: String) {
        prefs.edit { putString("eq_preset", preset) }
        shared.eqPreset.value = preset
    }

    fun getSortMode(screen: String, defaultMode: SortMode = SortMode.DATE_NEWEST): SortMode {
        val saved = prefs.getString("sort_mode_$screen", defaultMode.name) ?: defaultMode.name
        return try { SortMode.valueOf(saved) } catch (_: Exception) { defaultMode }
    }

    fun setSortMode(screen: String, mode: SortMode) {
        prefs.edit { putString("sort_mode_$screen", mode.name) }
    }

    fun setEqEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("eq_enabled", enabled) }
        shared.eqEnabled.value = enabled
    }

    fun setEqParametricMode(enabled: Boolean) {
        prefs.edit { putBoolean("eq_parametric_mode", enabled) }
        shared.eqParametricMode.value = enabled
    }

    fun setGlobalGainDb(db: Float) {
        val clamped = finiteOr(db, 0f, -12f, 12f)
        prefs.edit { putFloat("global_gain_db", clamped) }
        shared.globalGainDb.value = clamped
    }

    fun setKeepPitch(keep: Boolean) {
        prefs.edit { putBoolean("keep_pitch", keep) }
        shared.keepPitch.value = keep
    }

    fun setBassBoostStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        prefs.edit { putInt("bass_boost_strength", clamped) }
        shared.bassBoostStrength.value = clamped
    }

    fun setVirtualizerStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        prefs.edit { putInt("virtualizer_strength", clamped) }
        shared.virtualizerStrength.value = clamped
    }

    fun setEqPreampDb(db: Float) {
        val clamped = finiteOr(db, 0f, -12f, 12f)
        prefs.edit { putFloat("eq_preamp_db", clamped) }
        shared.eqPreampDb.value = clamped
    }

    fun setEqBandCount(count: Int) {
        val normalized = EqBandTables.normalizeCount(count)
        prefs.edit { putInt("eq_band_count", normalized) }
        shared.eqBandCount.value = normalized
    }

    fun getEqBandGains(count: Int): List<Float> {
        val normalized = EqBandTables.normalizeCount(count)
        val raw = prefs.getString("eq_band_gains_$normalized", null)
        if (!raw.isNullOrBlank()) {
            val parsed = raw.split(",").mapNotNull { it.toFloatOrNull()?.takeIf { v -> v.isFinite() } }
            if (parsed.isNotEmpty()) {
                return EqBandTables.interpolateGains(parsed, normalized)
            }
        }
        val legacy = prefs.getString("eq_band_gains_5", null)
        if (!legacy.isNullOrBlank()) {
            val parsed = legacy.split(",").mapNotNull { it.toFloatOrNull()?.takeIf { v -> v.isFinite() } }
            if (parsed.isNotEmpty()) {
                return EqBandTables.interpolateGains(parsed, normalized)
            }
        }
        return List(normalized) { 0f }
    }

    fun setEqBandGains(count: Int, gains: List<Float>) {
        val normalized = EqBandTables.normalizeCount(count)
        val clean = gains.map { finiteOr(it, 0f, -12f, 12f) }
        val safe = EqBandTables.interpolateGains(clean, normalized)
        prefs.edit { putString("eq_band_gains_$normalized", safe.joinToString(",")) }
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
        prefs.edit { putString("eq_parametric_filters", encoded) }
    }

    fun getSongGainDb(trackId: Int): Float? =
        if (prefs.contains("song_gain_$trackId")) {
            prefs.getFloat("song_gain_$trackId", 0f).takeIf { it.isFinite() }
        } else null

    fun setSongGainDb(trackId: Int, db: Float?) {
        prefs.edit {
            if (db == null || !db.isFinite()) remove("song_gain_$trackId")
            else putFloat("song_gain_$trackId", db.coerceIn(-12f, 12f))
        }
    }

    fun getSongSpeed(trackId: Int): Float? =
        if (prefs.contains("song_speed_$trackId")) {
            prefs.getFloat("song_speed_$trackId", 1f).takeIf { it.isFinite() }
        } else null

    fun setSongSpeed(trackId: Int, speed: Float?) {
        prefs.edit {
            if (speed == null || !speed.isFinite()) remove("song_speed_$trackId")
            else putFloat("song_speed_$trackId", speed.coerceIn(0.5f, 2.0f))
        }
    }

    fun getSongPitchSemitones(trackId: Int): Float? =
        if (prefs.contains("song_pitch_$trackId")) {
            prefs.getFloat("song_pitch_$trackId", 0f).takeIf { it.isFinite() }
        } else null

    fun setSongPitchSemitones(trackId: Int, semitones: Float?) {
        prefs.edit {
            if (semitones == null || !semitones.isFinite()) remove("song_pitch_$trackId")
            else putFloat("song_pitch_$trackId", semitones.coerceIn(-12f, 12f))
        }
    }

    fun getSongBpm(trackId: Int): Int? =
        if (prefs.contains("song_bpm_$trackId")) prefs.getInt("song_bpm_$trackId", 0).takeIf { it > 0 } else null

    fun setSongBpm(trackId: Int, bpm: Int?) {
        prefs.edit {
            if (bpm == null || bpm <= 0) remove("song_bpm_$trackId")
            else putInt("song_bpm_$trackId", bpm.coerceIn(40, 260))
        }
    }

    fun getCustomEqPresets(): Map<String, List<Float>> {
        val jsonRaw = prefs.getString(KEY_CUSTOM_PRESETS_JSON, null)
        if (!jsonRaw.isNullOrBlank()) {
            val parsed = runCatching {
                val obj = JSONObject(jsonRaw)
                buildMap<String, List<Float>> {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val name = keys.next()
                        val arr = obj.optJSONArray(name) ?: continue
                        val values = buildList {
                            for (i in 0 until arr.length()) {
                                val v = arr.optDouble(i, Double.NaN).toFloat()
                                if (v.isFinite()) add(v.coerceIn(-12f, 12f))
                            }
                        }
                        if (values.size >= 5) put(name, values)
                    }
                }
            }.getOrNull()
            if (parsed != null) return parsed
        }
        val raw = prefs.getStringSet(KEY_CUSTOM_PRESETS_LEGACY, emptySet()).orEmpty()
        return buildMap {
            raw.forEach { entry ->
                val splitIdx = entry.lastIndexOf("::")
                if (splitIdx > 0) {
                    val name = entry.substring(0, splitIdx)
                    val values = entry.substring(splitIdx + 2)
                        .split(",")
                        .mapNotNull { it.toFloatOrNull()?.takeIf { v -> v.isFinite() } }
                    if (values.size >= 5) put(name, values)
                }
            }
        }
    }

    fun saveCustomEqPresets(presets: Map<String, List<Float>>) {
        val obj = JSONObject()
        presets.forEach { (name, vals) ->
            val trimmed = name.trim()
            if (trimmed.isNotEmpty()) {
                val arr = JSONArray()
                vals.forEach { v -> arr.put(finiteOr(v, 0f, -12f, 12f).toDouble()) }
                obj.put(trimmed, arr)
            }
        }
        prefs.edit {
            putString(KEY_CUSTOM_PRESETS_JSON, obj.toString())
            remove(KEY_CUSTOM_PRESETS_LEGACY)
        }
    }

    /** Re-emits all in-memory StateFlows from disk after a backup restore. */
    fun reloadFromDisk() {
        shared.reloadAll()
    }
}
