package com.example.service

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.example.data.PlaybackPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.ceil

/** Snapshot of PlaybackService's elapsed-realtime sleep timer state. */
data class SleepTimerState(
    val minutesLeft: Int? = null,
    val stopsAtWallMs: Long? = null,
    val stopsAtElapsedMs: Long? = null,
    val remainingMs: Long = 0L,
    val endOfSong: Boolean = false,
    val isFadingOut: Boolean = false,
) {
    val isActive: Boolean
        get() = endOfSong || stopsAtElapsedMs != null
}

/** Rich live readout of the currently routed Android audio output device. */
data class OutputDeviceInfo(
    val label: String = "Phone speaker",
    val typeLabel: String = "Built-in speaker",
    val maxSampleRateHz: Int = 48000,
    val channels: Int = 2,
    val isBluetooth: Boolean = false,
    val isUsb: Boolean = false,
    val isWired: Boolean = false,
    val volumePercent: Int = 50,
    val currentVolume: Int = 0,
    val maxVolume: Int = 15,
)

/**
 * Process-wide DSP & Sleep Timer state bridge shared between `PlaybackService`
 * (real-time audio thread owner) and `TrackViewModel` / Compose UI.
 *
 * Eliminates legacy session-0 `AudioEffect` bugs and keeps EQ curves, per-song
 * gains, custom presets, and elapsed-realtime sleep timers alive even when UI
 * ViewModels are recreated.
 */
class GeetDspController private constructor(context: Context) {
    val prefs: PlaybackPreferences = PlaybackPreferences(context.applicationContext)

    private val _config = MutableStateFlow(loadInitialConfig())
    val config: StateFlow<DspConfig> = _config.asStateFlow()

    private val _customPresets = MutableStateFlow(prefs.getCustomEqPresets())
    val customPresets: StateFlow<Map<String, List<Float>>> = _customPresets.asStateFlow()

    private val _sleepTimerState = MutableStateFlow(SleepTimerState())
    val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState.asStateFlow()

    private val _outputDevice = MutableStateFlow(queryOutputDevice(context.applicationContext))
    val outputDevice: StateFlow<OutputDeviceInfo> = _outputDevice.asStateFlow()

    /** Optional hook invoked by `PlaybackService` when a crossfade transition is triggered. */
    @Volatile
    var crossfadeRequestedMs: Long? = null

    private fun loadInitialConfig(): DspConfig {
        val count = EqBandTables.normalizeCount(prefs.eqBandCount.value)
        val preset = prefs.eqPreset.value
        val enabled = prefs.eqEnabled.value
        val savedBands = prefs.getEqBandGains(count)
        val savedParametric = prefs.getParametricFilters()
        return DspConfig(
            enabled = enabled,
            bypassHold = false,
            presetName = preset,
            bandCount = count,
            bandGains = savedBands,
            parametricMode = prefs.eqParametricMode.value,
            parametricFilters = if (savedParametric.isNotEmpty()) {
                savedParametric
            } else {
                EqBandTables.DEFAULT_PARAMETRIC_FILTERS
            },
            preampDb = prefs.eqPreampDb.value,
            globalGainDb = prefs.globalGainDb.value,
            trackGainDb = 0f,
            normalizationDb = if (prefs.soundCheckEnabled.value) SOUND_CHECK_GAIN_DB else 0f,
            bassBoostStrength = prefs.bassBoostStrength.value,
            virtualizerStrength = prefs.virtualizerStrength.value,
            limiterEnabled = true,
        )
    }

    /** Reloads persisted state from SharedPreferences (e.g. right after Backup & Restore). */
    fun reloadFromPreferences() {
        _customPresets.value = prefs.getCustomEqPresets()
        _config.value = loadInitialConfig()
    }

    /**
     * Toggles the EQ master switch WITHOUT clobbering the listener's saved curve.
     * If the curve was `"Off"` and flat, it stays on the user's current curve instead
     * of overwriting it with `"Bass Booster"`.
     */
    fun setEnabled(enabled: Boolean) {
        prefs.setEqEnabled(enabled)
        _config.update { current ->
            current.copy(enabled = enabled)
        }
    }

    fun setBypassHold(holding: Boolean) {
        _config.update { it.copy(bypassHold = holding) }
    }

    fun setBandGain(index: Int, gainDb: Float) {
        val clamped = gainDb.coerceIn(-12f, 12f)
        _config.update { current ->
            val targetCount = EqBandTables.normalizeCount(current.bandCount)
            val bands = EqBandTables.interpolateGains(current.bandGains, targetCount).toMutableList()
            if (index !in bands.indices) return@update current
            bands[index] = clamped
            prefs.setEqBandGains(targetCount, bands)
            prefs.setEqPreset("Custom")
            prefs.setEqEnabled(true)
            current.copy(
                enabled = true,
                presetName = "Custom",
                bandCount = targetCount,
                bandGains = bands,
                parametricMode = false,
            )
        }
        prefs.setEqParametricMode(false)
    }

    fun setAllBands(gains: List<Float>, presetName: String, enabled: Boolean = true) {
        _config.update { current ->
            val targetCount = EqBandTables.normalizeCount(current.bandCount)
            val resized = EqBandTables.interpolateGains(gains, targetCount)
            prefs.setEqBandGains(targetCount, resized)
            prefs.setEqPreset(presetName)
            prefs.setEqEnabled(enabled)
            current.copy(
                enabled = enabled,
                presetName = presetName,
                bandCount = targetCount,
                bandGains = resized,
                parametricMode = false,
            )
        }
        prefs.setEqParametricMode(false)
    }

    fun setBandCount(count: Int) {
        val targetCount = EqBandTables.normalizeCount(count)
        prefs.setEqBandCount(targetCount)
        _config.update { current ->
            val resampled = EqBandTables.interpolateGains(current.bandGains, targetCount)
            prefs.setEqBandGains(targetCount, resampled)
            current.copy(
                bandCount = targetCount,
                bandGains = resampled,
                parametricMode = false,
            )
        }
        prefs.setEqParametricMode(false)
    }

    fun setParametricMode(enabled: Boolean) {
        prefs.setEqParametricMode(enabled)
        _config.update { current ->
            val filters = if (current.parametricFilters.isEmpty()) {
                EqBandTables.DEFAULT_PARAMETRIC_FILTERS
            } else {
                current.parametricFilters
            }
            if (enabled) prefs.setEqEnabled(true)
            current.copy(
                enabled = if (enabled) true else current.enabled,
                parametricMode = enabled,
                parametricFilters = filters,
                presetName = if (enabled) "Parametric" else current.presetName,
            )
        }
    }

    fun setParametricFilters(filters: List<ParametricFilter>) {
        val safe = filters.take(ParametricFilter.MAX_FILTERS).map { it.clamped() }
        prefs.saveParametricFilters(safe)
        prefs.setEqParametricMode(true)
        prefs.setEqEnabled(true)
        _config.update { current ->
            current.copy(
                enabled = true,
                parametricMode = true,
                presetName = "Parametric",
                parametricFilters = safe,
            )
        }
    }

    fun upsertParametricFilter(index: Int, filter: ParametricFilter) {
        val current = _config.value.parametricFilters.toMutableList()
        val safe = filter.clamped()
        if (index in current.indices) {
            current[index] = safe
        } else if (current.size < ParametricFilter.MAX_FILTERS) {
            current.add(safe)
        }
        setParametricFilters(current)
    }

    fun addParametricFilter(filter: ParametricFilter = ParametricFilter(EqFilterType.PEAK, 1000.0, 0.0, 1.4)) {
        val current = _config.value.parametricFilters.toMutableList()
        if (current.size < ParametricFilter.MAX_FILTERS) {
            current.add(filter.clamped())
            setParametricFilters(current)
        }
    }

    fun removeParametricFilter(index: Int) {
        val current = _config.value.parametricFilters.toMutableList()
        if (current.size <= 1 || index !in current.indices) return
        current.removeAt(index)
        setParametricFilters(current)
    }

    fun resetFlat() {
        _config.update { current ->
            val targetCount = EqBandTables.normalizeCount(current.bandCount)
            val zeros = List(targetCount) { 0f }
            val flatParam = EqBandTables.DEFAULT_PARAMETRIC_FILTERS.map { it.copy(gainDb = 0.0) }
            prefs.setEqBandGains(targetCount, zeros)
            prefs.saveParametricFilters(flatParam)
            prefs.setEqPreset("Flat")
            current.copy(
                presetName = "Flat",
                bandGains = zeros,
                parametricFilters = flatParam,
            )
        }
    }

    fun setPreampDb(db: Float) {
        val clamped = db.coerceIn(-12f, 12f)
        prefs.setEqPreampDb(clamped)
        _config.update { it.copy(preampDb = clamped) }
    }

    fun setGlobalGainDb(db: Float) {
        val clamped = db.coerceIn(-12f, 12f)
        prefs.setGlobalGainDb(clamped)
        _config.update { it.copy(globalGainDb = clamped) }
    }

    fun setTrackGainDb(db: Float) {
        val clamped = db.coerceIn(-12f, 12f)
        _config.update { it.copy(trackGainDb = clamped) }
    }

    fun setNormalizationEnabled(enabled: Boolean) {
        prefs.setSoundCheckEnabled(enabled)
        _config.update { it.copy(normalizationDb = if (enabled) SOUND_CHECK_GAIN_DB else 0f) }
    }

    fun setBassBoostStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        prefs.setBassBoostStrength(clamped)
        _config.update { it.copy(bassBoostStrength = clamped) }
    }

    fun setVirtualizerStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        prefs.setVirtualizerStrength(clamped)
        _config.update { it.copy(virtualizerStrength = clamped) }
    }

    fun saveCustomPreset(name: String): Boolean {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return false
        val current = _config.value
        val gains = EqBandTables.interpolateGains(current.bandGains, current.bandCount)
        val updated = _customPresets.value + (cleanName to gains)
        prefs.saveCustomEqPresets(updated)
        prefs.setEqPreset(cleanName)
        prefs.setEqEnabled(true)
        _customPresets.value = updated
        _config.update { it.copy(presetName = cleanName, enabled = true, parametricMode = false) }
        return true
    }

    fun deleteCustomPreset(name: String) {
        val updated = _customPresets.value - name
        prefs.saveCustomEqPresets(updated)
        _customPresets.value = updated
        _config.update { current ->
            if (current.presetName == name) {
                prefs.setEqPreset("Custom")
                current.copy(presetName = "Custom")
            } else {
                current
            }
        }
    }

    fun startSleepTimer(minutes: Int) {
        val safeMinutes = minutes.coerceIn(1, 120)
        val durationMs = safeMinutes * 60_000L
        _sleepTimerState.value = SleepTimerState(
            minutesLeft = safeMinutes,
            stopsAtWallMs = System.currentTimeMillis() + durationMs,
            stopsAtElapsedMs = SystemClock.elapsedRealtime() + durationMs,
            remainingMs = durationMs,
            endOfSong = false,
            isFadingOut = false,
        )
    }

    fun startSleepTimerEndOfSong() {
        _sleepTimerState.value = SleepTimerState(
            minutesLeft = null,
            stopsAtWallMs = null,
            stopsAtElapsedMs = null,
            remainingMs = 0L,
            endOfSong = true,
            isFadingOut = false,
        )
    }

    fun cancelSleepTimer() {
        _sleepTimerState.value = SleepTimerState()
    }

    /** Called strictly by `PlaybackService` tick loop using monotonic elapsed time. */
    internal fun updateSleepTimerTick(remainingMs: Long, isFadingOut: Boolean) {
        val current = _sleepTimerState.value
        val minsLeft = if (remainingMs > 0L) ceil(remainingMs / 60_000.0).toInt().coerceAtLeast(1) else 0
        _sleepTimerState.value = current.copy(
            minutesLeft = minsLeft,
            remainingMs = remainingMs.coerceAtLeast(0L),
            isFadingOut = isFadingOut,
        )
    }

    fun consumeEndOfSongTimer(): Boolean {
        return if (_sleepTimerState.value.endOfSong) {
            _sleepTimerState.value = SleepTimerState()
            true
        } else {
            false
        }
    }

    fun refreshOutputDevice(context: Context): OutputDeviceInfo {
        val info = queryOutputDevice(context)
        _outputDevice.value = info
        return info
    }

    companion object {
        const val SOUND_CHECK_GAIN_DB = 3.5f
        const val SLEEP_FADE_DURATION_MS = 60_000L

        @Volatile
        private var instance: GeetDspController? = null

        fun getInstance(context: Context): GeetDspController {
            return instance ?: synchronized(this) {
                instance ?: GeetDspController(context.applicationContext).also { instance = it }
            }
        }

        fun queryOutputDevice(context: Context): OutputDeviceInfo = runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val curVol = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
            val maxVol = (am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
            val volPct = ((curVol.toFloat() / maxVol.toFloat()) * 100f).toInt().coerceIn(0, 100)
            val devices = am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
            val chosen = devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    (Build.VERSION.SDK_INT >= 31 && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET) ||
                    (Build.VERSION.SDK_INT >= 31 && it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER) ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
            } ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }

            val isBt = chosen != null && (
                chosen.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    (Build.VERSION.SDK_INT >= 31 && chosen.type == AudioDeviceInfo.TYPE_BLE_HEADSET) ||
                    (Build.VERSION.SDK_INT >= 31 && chosen.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                )
            val isUsb = chosen != null && (
                chosen.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    chosen.type == AudioDeviceInfo.TYPE_USB_DEVICE
                )
            val isWired = chosen != null && (
                chosen.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    chosen.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
                )
            val label = when {
                chosen == null -> "Phone speaker"
                !chosen.productName.isNullOrBlank() && chosen.type != AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ->
                    chosen.productName.toString()
                isWired -> "Wired headphones"
                isUsb -> "USB audio device"
                isBt -> "Bluetooth audio"
                else -> "Phone speaker"
            }
            val typeLabel = when {
                isBt -> "Bluetooth wireless"
                isUsb -> "USB DAC / Headset"
                isWired -> "3.5 mm / Wired"
                else -> "Built-in speaker"
            }
            val maxRate = chosen?.sampleRates?.maxOrNull()?.takeIf { it > 0 } ?: 48000
            val channels = chosen?.channelCounts?.maxOrNull()?.takeIf { it > 0 } ?: 2
            OutputDeviceInfo(
                label = label,
                typeLabel = typeLabel,
                maxSampleRateHz = maxRate,
                channels = channels,
                isBluetooth = isBt,
                isUsb = isUsb,
                isWired = isWired,
                volumePercent = volPct,
                currentVolume = curVol,
                maxVolume = maxVol,
            )
        }.getOrDefault(OutputDeviceInfo())
    }
}

/**
 * Lifecycle-safe owner for session-bound Android output effects (`BassBoost` / `Virtualizer`)
 * following Mornye's `OutputEqualizer` pattern: effects are never attached to global session 0,
 * are recreated cleanly whenever `audioSessionId` changes, and are released in `onDestroy()`.
 */
internal class OutputEffectsController {
    private var sessionId = 0
    private var bassStrength = 0
    private var virtStrength = 0
    private var bassBoost: BassBoost? = null
    @Suppress("DEPRECATION")
    private var virtualizer: android.media.audiofx.Virtualizer? = null

    fun configure(bass: Int, virt: Int) {
        bassStrength = bass.coerceIn(0, 1000)
        virtStrength = virt.coerceIn(0, 1000)
        if (bassStrength == 0 && virtStrength == 0) {
            detach()
        } else {
            apply()
        }
    }

    fun onSessionChanged(nextSessionId: Int) {
        if (sessionId == nextSessionId) return
        detach()
        sessionId = nextSessionId
        apply()
    }

    private fun apply() {
        val sid = sessionId
        if (sid <= 0) return

        if (bassStrength > 0) {
            runCatching {
                val bb = bassBoost ?: BassBoost(0, sid).also { bassBoost = it }
                if (bb.strengthSupported) bb.setStrength(bassStrength.toShort())
                bb.enabled = true
            }.onFailure { e ->
                Log.w(TAG, "BassBoost unavailable on session $sid: ${e.message}")
            }
        } else {
            runCatching { bassBoost?.release() }
            bassBoost = null
        }

        if (virtStrength > 0) {
            runCatching {
                @Suppress("DEPRECATION")
                val v = virtualizer ?: android.media.audiofx.Virtualizer(0, sid).also { virtualizer = it }
                @Suppress("DEPRECATION")
                if (v.strengthSupported) v.setStrength(virtStrength.toShort())
                v.enabled = true
            }.onFailure { e ->
                Log.w(TAG, "Virtualizer unavailable on session $sid: ${e.message}")
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { virtualizer?.release() }
            virtualizer = null
        }
    }

    fun detach() {
        runCatching { bassBoost?.release() }
        bassBoost = null
        @Suppress("DEPRECATION")
        runCatching { virtualizer?.release() }
        virtualizer = null
    }

    private companion object {
        const val TAG = "GeetDspEffects"
    }
}
