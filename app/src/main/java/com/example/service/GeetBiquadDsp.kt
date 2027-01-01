package com.example.service

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Filter topology for [ParametricFilter], matching the W3C Audio EQ Cookbook
 * specification used by Mornye's parametric DSP pipeline.
 */
enum class EqFilterType(val wireName: String, val label: String) {
    PEAK("peak", "Peak"),
    LOW_SHELF("lowshelf", "Low Shelf"),
    HIGH_SHELF("highshelf", "High Shelf");

    companion object {
        fun fromWire(value: String?): EqFilterType = when (value?.lowercase()) {
            "lowshelf", "low_shelf", "ls" -> LOW_SHELF
            "highshelf", "high_shelf", "hs" -> HIGH_SHELF
            else -> PEAK
        }
    }
}

/**
 * Single biquad EQ section parameterized by center/corner frequency (Hz),
 * gain (dB), and quality factor Q.
 */
data class ParametricFilter(
    val type: EqFilterType = EqFilterType.PEAK,
    val frequency: Double,
    val gainDb: Double,
    val q: Double = 1.414,
) {
    fun clamped(): ParametricFilter = ParametricFilter(
        type = type,
        frequency = finiteIn(frequency, 1000.0, MIN_FREQ_HZ, MAX_FREQ_HZ),
        gainDb = finiteIn(gainDb, 0.0, MIN_GAIN_DB, MAX_GAIN_DB),
        q = finiteIn(q, 1.414, MIN_Q, MAX_Q),
    )

    /**
     * Writes normalized `b0, b1, b2, a1, a2` Audio EQ Cookbook coefficients
     * into [out] starting at [offset] with zero heap allocations.
     */
    fun writeCoefficients(sampleRate: Double, out: DoubleArray, offset: Int) {
        val safeRate = if (sampleRate.isFinite()) sampleRate.coerceAtLeast(8000.0) else 48000.0
        val safeFreq = finiteIn(frequency, 1000.0, MIN_FREQ_HZ, min(MAX_FREQ_HZ, safeRate * 0.45))
        val safeGain = finiteIn(gainDb, 0.0, MIN_GAIN_DB, MAX_GAIN_DB)
        val safeQ = finiteIn(q, 1.414, MIN_Q, MAX_Q)

        val w = 2.0 * PI * safeFreq / safeRate
        val a = 10.0.pow(safeGain / 40.0)
        val cosine = cos(w)
        val alpha = sin(w) / (2.0 * safeQ)
        val slope = 2.0 * sqrt(a) * alpha

        val b0: Double
        val b1: Double
        val b2: Double
        val a0: Double
        val a1: Double
        val a2: Double
        when (type) {
            EqFilterType.LOW_SHELF -> {
                b0 = a * ((a + 1.0) - (a - 1.0) * cosine + slope)
                b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosine)
                b2 = a * ((a + 1.0) - (a - 1.0) * cosine - slope)
                a0 = (a + 1.0) + (a - 1.0) * cosine + slope
                a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosine)
                a2 = (a + 1.0) + (a - 1.0) * cosine - slope
            }
            EqFilterType.HIGH_SHELF -> {
                b0 = a * ((a + 1.0) + (a - 1.0) * cosine + slope)
                b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosine)
                b2 = a * ((a + 1.0) + (a - 1.0) * cosine - slope)
                a0 = (a + 1.0) - (a - 1.0) * cosine + slope
                a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosine)
                a2 = (a + 1.0) - (a - 1.0) * cosine - slope
            }
            EqFilterType.PEAK -> {
                b0 = 1.0 + alpha * a
                b1 = -2.0 * cosine
                b2 = 1.0 - alpha * a
                a0 = 1.0 + alpha / a
                a1 = -2.0 * cosine
                a2 = 1.0 - alpha / a
            }
        }
        val invA0 = if (a0 != 0.0 && a0.isFinite()) 1.0 / a0 else 1.0
        out[offset] = b0 * invA0
        out[offset + 1] = b1 * invA0
        out[offset + 2] = b2 * invA0
        out[offset + 3] = a1 * invA0
        out[offset + 4] = a2 * invA0
    }

    /** Exact magnitude response |H(e^jw)| in dB at [freqHz] for curve UI rendering and unit tests. */
    fun magnitudeDbAt(freqHz: Double, sampleRate: Double = 48000.0): Double {
        if (!gainDb.isFinite() || abs(gainDb) < 1e-5) return 0.0
        val safeRate = if (sampleRate.isFinite()) sampleRate.coerceAtLeast(8000.0) else 48000.0
        val c = scratchCoeffs.get() ?: DoubleArray(5).also { scratchCoeffs.set(it) }
        writeCoefficients(safeRate, c, 0)
        val w = 2.0 * PI * finiteIn(freqHz, 1000.0, 10.0, safeRate * 0.49) / safeRate
        val cos1 = cos(w)
        val sin1 = sin(w)
        val cos2 = cos(2.0 * w)
        val sin2 = sin(2.0 * w)

        val numRe = c[0] + c[1] * cos1 + c[2] * cos2
        val numIm = -(c[1] * sin1 + c[2] * sin2)
        val denRe = 1.0 + c[3] * cos1 + c[4] * cos2
        val denIm = -(c[3] * sin1 + c[4] * sin2)

        val numMagSq = numRe * numRe + numIm * numIm
        val denMagSq = denRe * denRe + denIm * denIm
        if (denMagSq <= 1e-24 || numMagSq <= 1e-24) return 0.0
        return 10.0 * log10(numMagSq / denMagSq)
    }

    companion object {
        const val MIN_FREQ_HZ = 10.0
        const val MAX_FREQ_HZ = 24000.0
        const val MIN_GAIN_DB = -12.0
        const val MAX_GAIN_DB = 12.0
        const val MIN_Q = 0.1
        const val MAX_Q = 20.0
        const val MAX_FILTERS = 32

        private val scratchCoeffs = object : ThreadLocal<DoubleArray>() {
            override fun initialValue(): DoubleArray = DoubleArray(5)
        }

        private fun finiteIn(value: Double, fallback: Double, min: Double, max: Double): Double =
            if (value.isFinite()) value.coerceIn(min, max) else fallback
    }
}

/** ISO center-frequency tables and preset interpolation helpers for 5/10/15/31-band graphic EQ. */
object EqBandTables {
    val SUPPORTED_COUNTS = listOf(5, 10, 15, 31)

    val BAND_5 = listOf(60, 230, 910, 3600, 14000)
    val BAND_10 = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    val BAND_15 = listOf(25, 40, 63, 100, 160, 250, 400, 630, 1000, 1600, 2500, 4000, 6300, 10000, 16000)
    val BAND_31 = listOf(
        20, 25, 31, 40, 50, 63, 80, 100, 125, 160,
        200, 250, 315, 400, 500, 630, 800, 1000, 1250, 1600,
        2000, 2500, 3150, 4000, 5000, 6300, 8000, 10000, 12500, 16000, 20000,
    )

    fun normalizeCount(count: Int): Int = when {
        count >= 24 -> 31
        count >= 13 -> 15
        count >= 8 -> 10
        else -> 5
    }

    fun frequenciesForCount(count: Int): List<Int> = when (normalizeCount(count)) {
        31 -> BAND_31
        15 -> BAND_15
        10 -> BAND_10
        else -> BAND_5
    }

    /** Octave-matched Q factors so adjacent graphic bands sum cleanly with minimal ripple. */
    fun qForBandCount(count: Int): Double = when (normalizeCount(count)) {
        31 -> 4.32
        15 -> 2.15
        10 -> 1.414
        else -> 1.0
    }

    fun formatFrequency(hz: Int): String = when {
        hz >= 1000 && hz % 1000 == 0 -> "${hz / 1000}k"
        hz >= 1000 -> "${String.format(java.util.Locale.US, "%.1f", hz / 1000f)}k"
        else -> "$hz"
    }

    /**
     * Smoothly resamples a graphic EQ curve in log-frequency space so switching
     * between 5, 10, 15, and 31 bands preserves the listener's tonal shape.
     */
    fun interpolateGains(sourceGains: List<Float>, targetCount: Int): List<Float> {
        val normalizedTarget = normalizeCount(targetCount)
        if (sourceGains.isEmpty()) return List(normalizedTarget) { 0f }
        if (sourceGains.size == normalizedTarget) return sourceGains.map { it.coerceIn(-12f, 12f) }

        val srcFreqs = frequenciesForCount(sourceGains.size)
        val dstFreqs = frequenciesForCount(normalizedTarget)
        val srcLog = srcFreqs.map { ln(it.toDouble()) }
        val srcVals = if (sourceGains.size >= srcFreqs.size) {
            sourceGains.take(srcFreqs.size)
        } else {
            sourceGains + List(srcFreqs.size - sourceGains.size) { 0f }
        }

        return dstFreqs.map { freq ->
            val x = ln(freq.toDouble())
            when {
                x <= srcLog.first() -> srcVals.first()
                x >= srcLog.last() -> srcVals.last()
                else -> {
                    var i = 0
                    while (i < srcLog.lastIndex - 1 && x > srcLog[i + 1]) i++
                    val span = (srcLog[i + 1] - srcLog[i]).coerceAtLeast(1e-6)
                    val t = ((x - srcLog[i]) / span).toFloat().coerceIn(0f, 1f)
                    srcVals[i] + (srcVals[i + 1] - srcVals[i]) * t
                }
            }.coerceIn(-12f, 12f)
        }
    }

    /** Evaluates the combined graphic/parametric frequency response in dB at [freqHz]. */
    fun totalMagnitudeDb(config: DspConfig, freqHz: Double, sampleRate: Double = 48000.0): Double {
        if (!config.enabled || config.bypassHold) return 0.0
        val filters = config.activeFilters()
        if (filters.isEmpty()) return 0.0
        var sum = 0.0
        for (filter in filters) {
            sum += filter.magnitudeDbAt(freqHz, sampleRate)
        }
        return sum
    }

    /** Converts a list of graphic band gains to cookbook biquad sections. */
    fun graphicBandsToFilters(gains: List<Float>, bandCount: Int = gains.size): List<ParametricFilter> {
        val normalizedCount = normalizeCount(bandCount)
        val freqs = frequenciesForCount(normalizedCount)
        val q = qForBandCount(normalizedCount)
        val resized = interpolateGains(gains, normalizedCount)
        return freqs.mapIndexed { index, hz ->
            val type = when (index) {
                0 -> EqFilterType.LOW_SHELF
                freqs.lastIndex -> EqFilterType.HIGH_SHELF
                else -> EqFilterType.PEAK
            }
            val bandQ = if (type == EqFilterType.PEAK) q else 0.707
            ParametricFilter(
                type = type,
                frequency = hz.toDouble(),
                gainDb = resized[index].toDouble().coerceIn(-12.0, 12.0),
                q = bandQ,
            )
        }
    }

    val DEFAULT_PARAMETRIC_FILTERS = listOf(
        ParametricFilter(EqFilterType.LOW_SHELF, 60.0, 0.0, 0.707),
        ParametricFilter(EqFilterType.PEAK, 250.0, 0.0, 1.2),
        ParametricFilter(EqFilterType.PEAK, 1000.0, 0.0, 1.4),
        ParametricFilter(EqFilterType.PEAK, 4000.0, 0.0, 1.4),
        ParametricFilter(EqFilterType.HIGH_SHELF, 12000.0, 0.0, 0.707),
    )
}

/**
 * Immutable atomic snapshot published from UI/Controller threads to the Media3
 * playback audio thread so live EQ dragging never allocates or locks.
 */
data class DspConfig(
    val enabled: Boolean = false,
    val bypassHold: Boolean = false,
    val presetName: String = "Off",
    val bandCount: Int = 5,
    val bandGains: List<Float> = List(5) { 0f },
    val parametricMode: Boolean = false,
    val parametricFilters: List<ParametricFilter> = EqBandTables.DEFAULT_PARAMETRIC_FILTERS,
    val preampDb: Float = 0f,
    val globalGainDb: Float = 0f,
    val trackGainDb: Float = 0f,
    val normalizationDb: Float = 0f,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val limiterEnabled: Boolean = true,
) {
    /** Total input gain applied ahead of the filter bank (excludes A/B bypassed EQ preamp). */
    fun effectiveGainDb(): Float {
        val eqPreamp = if (enabled && !bypassHold) preampDb else 0f
        val sum = eqPreamp + globalGainDb + trackGainDb + normalizationDb
        return if (sum.isFinite()) sum.coerceIn(-24f, 18f) else 0f
    }

    /** Active biquad filters for the current mode; empty when EQ is off or temporarily bypassed. */
    fun activeFilters(): List<ParametricFilter> {
        if (!enabled || bypassHold) return emptyList()
        val raw = if (parametricMode) {
            parametricFilters.take(ParametricFilter.MAX_FILTERS).map { it.clamped() }
        } else {
            EqBandTables.graphicBandsToFilters(bandGains, bandCount)
        }
        return raw.filter { it.gainDb.isFinite() && abs(it.gainDb) > 0.01 }
    }

    /** True when any DSP stage alters samples away from unity passthrough. */
    fun requiresProcessing(): Boolean {
        val hasGain = abs(effectiveGainDb()) > 0.05f
        val hasFilters = activeFilters().isNotEmpty()
        return hasGain || hasFilters
    }

    /** True when output session effects (BassBoost / Virtualizer) should be active. */
    fun activeBassBoost(): Int = if (enabled && !bypassHold) bassBoostStrength.coerceIn(0, 1000) else 0
    fun activeVirtualizer(): Int = if (enabled && !bypassHold) virtualizerStrength.coerceIn(0, 1000) else 0
}

/**
 * Zero-allocation Direct Form II Transposed biquad filter cascade with:
 * - Preallocated max-capacity coefficient & state buffers (no audio-thread allocations)
 * - 5 ms coefficient & gain interpolation ramp (click-free live slider drags including across 0 dB)
 * - NaN / Infinity stability guard & denormal flush-to-zero
 * - Soft-clipping tanh knee + stereo-linked instant-attack / 60 ms release peak ceiling limiter
 * - Triangular xorshift dither for 16-bit PCM output
 * - Full PCM 16 / 24 / 32 / Float support
 */
class GeetBiquadDsp {
    private class Plan(
        val inputGain: Double,
        val filters: List<ParametricFilter>,
        val limiterEnabled: Boolean,
        val peaksOnly: Boolean,
    )

    @Volatile
    private var plan: Plan? = null

    private var built: Plan? = null
    private var rate = 48000.0
    private var channels = 2
    private var stateCapacityChannels = 2

    private var sections = 0
    private val coefficients = DoubleArray(ParametricFilter.MAX_FILTERS * 5)
    private val targets = DoubleArray(ParametricFilter.MAX_FILTERS * 5)
    private var state = DoubleArray(ParametricFilter.MAX_FILTERS * 2 * 2)
    private var ramp = 0
    private var gain = 1.0
    private var targetGain = 1.0
    private var noise = 0x2545F491
    private var peakGain = 1.0
    private var peakRelease = 0.0
    private var frameSamples = DoubleArray(2)

    val active: Boolean
        get() = plan != null

    /** Publishes a new immutable [DspConfig] snapshot from any thread without locking. */
    fun updateConfig(config: DspConfig) {
        val totalGainDb = config.effectiveGainDb().toDouble()
        val filters = config.activeFilters()
        val hasGain = abs(totalGainDb) > 0.05
        val hasFilters = filters.isNotEmpty()
        if (!hasGain && !hasFilters) {
            // True zero-copy bypass when EQ is off (or flat with limiter disabled).
            if (!config.limiterEnabled || !config.enabled || config.bypassHold) {
                plan = null
            } else if (plan?.peaksOnly != true) {
                plan = Plan(
                    inputGain = 1.0,
                    filters = emptyList(),
                    limiterEnabled = true,
                    peaksOnly = true,
                )
            }
            return
        }
        plan = Plan(
            inputGain = 10.0.pow(totalGainDb / 20.0),
            filters = filters,
            limiterEnabled = config.limiterEnabled,
            peaksOnly = false,
        )
    }

    fun disable() {
        plan = null
    }

    fun prepare(sampleRate: Int, channelCount: Int) {
        rate = sampleRate.toDouble().coerceAtLeast(8000.0)
        channels = channelCount.coerceAtLeast(1)
        peakRelease = 1.0 - exp(-1.0 / (rate * 0.060))
        if (channels > stateCapacityChannels) {
            stateCapacityChannels = channels
            state = DoubleArray(ParametricFilter.MAX_FILTERS * stateCapacityChannels * 2)
        } else {
            state.fill(0.0)
        }
        if (frameSamples.size < channels) {
            frameSamples = DoubleArray(channels)
        }
        built = null
    }

    fun reset() {
        built = null
        peakGain = 1.0
        state.fill(0.0)
    }

    private fun writeUnity(offset: Int) {
        targets[offset] = 1.0
        targets[offset + 1] = 0.0
        targets[offset + 2] = 0.0
        targets[offset + 3] = 0.0
        targets[offset + 4] = 0.0
    }

    private fun build(next: Plan) {
        if (next.peaksOnly) {
            built = next
            return
        }
        val prevSections = if (built?.peaksOnly == false) sections else 0
        val nextCount = next.filters.size.coerceAtMost(ParametricFilter.MAX_FILTERS)
        val activeSections = max(prevSections, nextCount)
        val canSmooth = built?.peaksOnly == false && activeSections > 0

        for (index in 0 until nextCount) {
            next.filters[index].writeCoefficients(rate, targets, index * 5)
        }
        for (index in nextCount until activeSections) {
            writeUnity(index * 5)
        }
        if (!canSmooth) {
            state.fill(0.0)
            targets.copyInto(coefficients, 0, 0, activeSections * 5)
            gain = next.inputGain
            targetGain = next.inputGain
            sections = nextCount
            ramp = 0
        } else {
            // Initialize newly added filter slots as unity and clear only their state.
            for (index in prevSections until nextCount) {
                val c = index * 5
                coefficients[c] = 1.0
                coefficients[c + 1] = 0.0
                coefficients[c + 2] = 0.0
                coefficients[c + 3] = 0.0
                coefficients[c + 4] = 0.0
                val zStart = index * channels * 2
                val zEnd = ((index + 1) * channels * 2).coerceAtMost(state.size)
                state.fill(0.0, zStart, zEnd)
            }
            sections = activeSections
            targetGain = next.inputGain
            // Slide coefficients & gain smoothly over 5 ms so live dragging is click-free.
            ramp = max(1, (rate * 0.005).toInt())
        }
        built = next
    }

    private fun advanceRamp() {
        val step = 1.0 / ramp
        val coeffs = coefficients
        val dest = targets
        val limit = sections * 5
        for (index in 0 until limit) {
            coeffs[index] += (dest[index] - coeffs[index]) * step
        }
        gain += (targetGain - gain) * step
        ramp--
        if (ramp == 0) {
            val activeCount = built?.filters?.size?.coerceAtMost(ParametricFilter.MAX_FILTERS) ?: 0
            if (activeCount < sections) {
                sections = activeCount
            }
        }
    }

    private fun filterSample(raw: Double, channel: Int): Double {
        var value = if (raw.isFinite()) raw * gain else 0.0
        val coeffs = coefficients
        val zState = state
        val channelCount = channels
        val sectionCount = sections
        for (section in 0 until sectionCount) {
            val c = section * 5
            val z = (section * channelCount + channel) * 2
            val out = coeffs[c] * value + zState[z]
            var z0 = coeffs[c + 1] * value - coeffs[c + 3] * out + zState[z + 1]
            var z1 = coeffs[c + 2] * value - coeffs[c + 4] * out
            if (abs(z0) < DENORMAL_FLOOR) z0 = 0.0
            if (abs(z1) < DENORMAL_FLOOR) z1 = 0.0
            zState[z] = z0
            zState[z + 1] = z1
            value = out
        }
        if (!value.isFinite()) {
            // Reset only the offending channel's filter state so other channels stay click-free.
            for (section in 0 until sectionCount) {
                val z = (section * channelCount + channel) * 2
                zState[z] = 0.0
                zState[z + 1] = 0.0
            }
            return 0.0
        }
        return value
    }

    /** Soft-clip knee above 0.90 + hard ceiling at 1.0 so high EQ boosts remain smooth and musical. */
    private fun softLimit(sample: Double): Double {
        if (!sample.isFinite()) return 0.0
        val a = abs(sample)
        if (a <= SOFT_KNEE) return sample
        val sign = if (sample >= 0.0) 1.0 else -1.0
        val excess = (a - SOFT_KNEE) / (PEAK_CEILING - SOFT_KNEE)
        val compressed = SOFT_KNEE + (PEAK_CEILING - SOFT_KNEE) * tanh(excess)
        return (sign * compressed).coerceIn(-1.0, 1.0)
    }

    private inline fun limitPeaksOnly(
        frames: Int,
        scale: Double,
        read: () -> Double,
        write: (Double) -> Unit,
    ) {
        val ceiling = scale * PEAK_CEILING
        val samples = frameSamples
        val channelCount = channels
        var level = peakGain
        repeat(frames) {
            var peak = 0.0
            for (channel in 0 until channelCount) {
                val raw = read()
                val value = if (raw.isFinite()) raw else 0.0
                samples[channel] = value
                peak = max(peak, abs(value))
            }
            val wanted = if (peak > ceiling) ceiling / peak else 1.0
            if (wanted < level) {
                level = wanted
            } else if (level < 1.0) {
                level += (wanted - level) * peakRelease
                if (wanted == 1.0 && level > 0.9999999) level = 1.0
            }
            for (channel in 0 until channelCount) write(samples[channel] * level)
        }
        peakGain = level
    }

    /**
     * Processes [input] PCM frames into [output]. Returns `false` (leaving [input] untouched)
     * when DSP is off or the PCM encoding is unsupported.
     */
    @OptIn(UnstableApi::class)
    fun process(input: ByteBuffer, output: ByteBuffer, encoding: Int): Boolean {
        val current = plan ?: return false
        val width = when (encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_24BIT -> 3
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
            else -> return false
        }
        if (channels <= 0 || rate <= 0.0) return false
        if (input.remaining() % (width * channels) != 0) return false
        if (current !== built) build(current)

        val channelCount = channels
        val frames = input.remaining() / (width * channelCount)
        if (current.peaksOnly) {
            when (encoding) {
                C.ENCODING_PCM_16BIT -> limitPeaksOnly(frames, 32768.0, { input.short.toDouble() }) {
                    output.putShort(it.roundToLong().coerceIn(-32768L, 32767L).toShort())
                }
                C.ENCODING_PCM_FLOAT -> limitPeaksOnly(frames, 1.0, { input.float.toDouble() }) {
                    output.putFloat(it.coerceIn(-1.0, 1.0).toFloat())
                }
                C.ENCODING_PCM_24BIT -> limitPeaksOnly(frames, 8388608.0, {
                    ((input.get().toInt() and 0xFF) or
                        ((input.get().toInt() and 0xFF) shl 8) or
                        (input.get().toInt() shl 16)).toDouble()
                }) {
                    val sample = it.roundToLong().coerceIn(-8388608L, 8388607L).toInt()
                    output.put(sample.toByte())
                    output.put((sample shr 8).toByte())
                    output.put((sample shr 16).toByte())
                }
                else -> limitPeaksOnly(frames, 2147483648.0, { input.int.toDouble() }) {
                    output.putInt(it.roundToLong().coerceIn(-2147483648L, 2147483647L).toInt())
                }
            }
            return true
        }

        val useLimiter = current.limiterEnabled
        val samples = frameSamples
        var level = peakGain
        var position = input.position()

        for (frame in 0 until frames) {
            if (ramp > 0) advanceRamp()
            var peak = 0.0
            for (channel in 0 until channelCount) {
                val raw = when (encoding) {
                    C.ENCODING_PCM_16BIT -> input.getShort(position) / 32768.0
                    C.ENCODING_PCM_FLOAT -> input.getFloat(position).toDouble()
                    C.ENCODING_PCM_24BIT -> (
                        (input.get(position).toInt() and 0xFF) or
                            ((input.get(position + 1).toInt() and 0xFF) shl 8) or
                            (input.get(position + 2).toInt() shl 16)
                        ) / 8388608.0
                    else -> input.getInt(position) / 2147483648.0
                }
                position += width
                val filtered = filterSample(raw, channel)
                samples[channel] = filtered
                if (useLimiter) peak = max(peak, abs(filtered))
            }

            if (useLimiter) {
                val wanted = if (peak > PEAK_CEILING) PEAK_CEILING / peak else 1.0
                if (wanted < level) {
                    level = wanted
                } else if (level < 1.0) {
                    level += (wanted - level) * peakRelease
                    if (wanted == 1.0 && level > 0.9999999) level = 1.0
                }
            }

            for (channel in 0 until channelCount) {
                val limited = if (useLimiter) softLimit(samples[channel] * level) else samples[channel]
                when (encoding) {
                    C.ENCODING_PCM_16BIT -> {
                        val dithered = limited * 32768.0 + random() - random()
                        output.putShort(dithered.roundToLong().coerceIn(-32768L, 32767L).toShort())
                    }
                    C.ENCODING_PCM_FLOAT -> {
                        output.putFloat(limited.coerceIn(-1.0, 1.0).toFloat())
                    }
                    C.ENCODING_PCM_24BIT -> {
                        val sample = (limited * 8388608.0).roundToLong().coerceIn(-8388608L, 8388607L).toInt()
                        output.put(sample.toByte())
                        output.put((sample shr 8).toByte())
                        output.put((sample shr 16).toByte())
                    }
                    else -> {
                        output.putInt(
                            (limited * 2147483648.0).roundToLong().coerceIn(-2147483648L, 2147483647L).toInt(),
                        )
                    }
                }
            }
        }
        peakGain = level
        input.position(position)
        return true
    }

    /** Uniform in [0, 1); fast xorshift PRNG for triangular 16-bit dither. */
    private fun random(): Double {
        noise = noise xor (noise shl 13)
        noise = noise xor (noise ushr 17)
        noise = noise xor (noise shl 5)
        return (noise ushr 8) / 16777216.0
    }

    companion object {
        const val SOFT_KNEE = 0.90
        const val PEAK_CEILING = 0.996
        private const val DENORMAL_FLOOR = 1e-15
    }
}

/**
 * Standard Media3 [BaseAudioProcessor] backed by [GeetBiquadDsp].
 *
 * Note: [PlaybackService] wraps `DefaultAudioSink` with [GeetEqualizerAudioSink]
 * instead of attaching this processor inside `DefaultAudioSink` so hi-res float PCM
 * streams are never bypassed by `DefaultAudioSink`'s float fast path. Do not attach
 * both simultaneously.
 */
@OptIn(UnstableApi::class)
class GeetEqualizerAudioProcessor(
    private val dsp: GeetBiquadDsp = GeetBiquadDsp(),
) : BaseAudioProcessor() {

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val supported = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_24BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_32BIT ||
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        if (!supported || inputAudioFormat.channelCount <= 0 || inputAudioFormat.sampleRate <= 0) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        dsp.prepare(inputAudioFormat.sampleRate, inputAudioFormat.channelCount)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val size = inputBuffer.remaining()
        val outBuffer = replaceOutputBuffer(size).order(inputBuffer.order())
        if (!dsp.process(inputBuffer, outBuffer, inputAudioFormat.encoding)) {
            outBuffer.put(inputBuffer)
        }
        outBuffer.flip()
    }

    override fun onFlush() {
        dsp.reset()
    }

    override fun onReset() {
        dsp.reset()
    }
}

/**
 * Reusable direct-buffer staging helper for [GeetEqualizerAudioSink] that safely
 * handles borrowed read-only MediaCodec buffers and partial sink writes.
 */
internal class GeetEqualizerWrite {
    private var source: ByteBuffer? = null
    private var owned = ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder())

    var filtered: Boolean? = null
        private set

    fun bufferFor(input: ByteBuffer, dsp: GeetBiquadDsp, encoding: Int): ByteBuffer {
        val borrowed = input.isReadOnly
        if (source !== input) {
            val filter = dsp.active && input.hasRemaining()
            filtered = if (borrowed || filter) fillBuffer(input, dsp, encoding, filter) else null
            source = input
        }
        return if (borrowed || filtered == true) owned else input
    }

    private fun fillBuffer(input: ByteBuffer, dsp: GeetBiquadDsp, encoding: Int, filter: Boolean): Boolean? {
        if (owned.capacity() < input.remaining()) {
            owned = ByteBuffer.allocateDirect(input.remaining())
        }
        owned.clear()
        owned.order(input.order())
        val start = input.position()
        try {
            val applied = if (filter) dsp.process(input, owned, encoding) else null
            if (applied != true && input.isReadOnly) owned.put(input)
            owned.flip()
            return applied
        } finally {
            // Only bytes accepted by the wrapped AudioSink count as consumed.
            input.position(start)
        }
    }

    inline fun forward(input: ByteBuffer, selected: ByteBuffer, handle: (ByteBuffer) -> Boolean): Boolean {
        var done = false
        try {
            done = handle(selected)
            return done
        } finally {
            if (selected !== input) {
                input.position(input.limit() - selected.remaining())
            }
            if (done) clear()
        }
    }

    fun clear() {
        source = null
    }
}

/**
 * ForwardingAudioSink wrapper placed directly in front of ExoPlayer's `DefaultAudioSink`
 * so PCM 16/24/32 and hi-res Float output are all equalized in a single zero-allocation pass.
 */
@OptIn(UnstableApi::class)
class GeetEqualizerAudioSink(
    sink: AudioSink,
    private val dsp: GeetBiquadDsp,
) : ForwardingAudioSink(sink) {
    private var encoding = C.ENCODING_INVALID
    private val write = GeetEqualizerWrite()
    private var lastPlayedState: Boolean? = null

    override fun configure(
        inputFormat: androidx.media3.common.Format,
        specifiedBufferSize: Int,
        outputChannels: IntArray?,
    ) {
        super.configure(inputFormat, specifiedBufferSize, outputChannels)
        encoding = if (inputFormat.sampleMimeType == MimeTypes.AUDIO_RAW) {
            inputFormat.pcmEncoding
        } else {
            C.ENCODING_INVALID
        }
        write.clear()
        dsp.prepare(inputFormat.sampleRate, inputFormat.channelCount)
        lastPlayedState = null
    }

    override fun handleBuffer(
        buffer: ByteBuffer,
        presentationTimeUs: Long,
        encodedAccessUnitCount: Int,
    ): Boolean {
        val output = write.bufferFor(buffer, dsp, encoding)
        val played = write.filtered
        if (played != lastPlayedState) {
            lastPlayedState = played
            if (played != null) {
                Log.i(TAG, "Geet DSP ${if (played) "active" else "passthrough"} on PCM encoding=$encoding")
            }
        }
        return write.forward(buffer, output) {
            super.handleBuffer(it, presentationTimeUs, encodedAccessUnitCount)
        }
    }

    override fun flush() {
        write.clear()
        dsp.reset()
        super.flush()
    }

    override fun reset() {
        write.clear()
        dsp.reset()
        super.reset()
    }

    private companion object {
        const val TAG = "GeetDsp"
    }
}
