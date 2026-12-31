package com.example

import androidx.media3.common.C
import com.example.service.DspConfig
import com.example.service.EqBandTables
import com.example.service.EqFilterType
import com.example.service.GeetBiquadDsp
import com.example.service.ParametricFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure JVM unit tests verifying GEET's 64-bit Media3 biquad DSP engine:
 * - Flat 0 dB curve is unity passthrough
 * - +6 dB peaking filter at 1 kHz measures ~+6 dB RMS boost
 * - Soft-clip knee & peak limiter strictly bound boosted peaks <= 1.0
 * - NaN / Infinity inputs recover cleanly to finite silence
 * - 5/10/15/31 graphic interpolation preserves curve shape cleanly
 */
class GeetDspUnitTest {

    private fun sineWaveBuffer(freqHz: Double, sampleRate: Int, frames: Int, amplitude: Float = 0.25f): ByteBuffer {
        val buf = ByteBuffer.allocate(frames * 2 * 4).order(ByteOrder.nativeOrder())
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude).toFloat()
            buf.putFloat(s)
            buf.putFloat(s)
        }
        buf.flip()
        return buf
    }

    private fun rms(buf: ByteBuffer, skipFrames: Int = 256): Double {
        val dup = buf.duplicate().order(ByteOrder.nativeOrder())
        dup.position(skipFrames * 2 * 4)
        var sumSq = 0.0
        var count = 0
        while (dup.remaining() >= 4) {
            val s = dup.float.toDouble()
            sumSq += s * s
            count++
        }
        return if (count > 0) sqrt(sumSq / count) else 0.0
    }

    @Test
    fun flatZeroDb_isUnityPassthrough() {
        val dsp = GeetBiquadDsp()
        dsp.prepare(48000, 2)
        val cfg = DspConfig(
            enabled = true,
            bandCount = 5,
            bandGains = List(5) { 0f },
            preampDb = 0f,
            limiterEnabled = false,
        )
        assertFalse("Flat 0 dB curve should not require filtering", cfg.requiresProcessing())
        dsp.updateConfig(cfg)
        assertFalse("Disabled limiter + flat curve should leave DSP inactive", dsp.active)

        val input = sineWaveBuffer(1000.0, 48000, 1024, amplitude = 0.4f)
        val output = ByteBuffer.allocate(input.remaining()).order(ByteOrder.nativeOrder())
        val processed = dsp.process(input, output, C.ENCODING_PCM_FLOAT)
        assertFalse(processed)
    }

    @Test
    fun peakFilterPlus6DbAt1kHz_boostsTargetFrequencyBy6Db() {
        val sampleRate = 48000
        val filter = ParametricFilter(EqFilterType.PEAK, 1000.0, 6.0, 1.414)
        assertEquals(6.0, filter.magnitudeDbAt(1000.0, sampleRate.toDouble()), 0.15)
        assertEquals(0.0, filter.magnitudeDbAt(40.0, sampleRate.toDouble()), 0.25)

        val dsp = GeetBiquadDsp()
        dsp.prepare(sampleRate, 2)
        dsp.updateConfig(
            DspConfig(
                enabled = true,
                parametricMode = true,
                parametricFilters = listOf(filter),
                preampDb = 0f,
                limiterEnabled = true,
            )
        )

        val input = sineWaveBuffer(1000.0, sampleRate, 4096, amplitude = 0.2f)
        val output = ByteBuffer.allocate(input.remaining()).order(ByteOrder.nativeOrder())
        val inRms = rms(input)
        assertTrue(dsp.process(input, output, C.ENCODING_PCM_FLOAT))
        output.flip()
        val outRms = rms(output)
        val gainDb = 20.0 * log10(outRms / inRms)
        assertEquals("Expected ~+6 dB boost at 1 kHz", 6.0, gainDb, 0.35)
    }

    @Test
    fun limiter_boundsExtremeBoostedPeaksAtOrBelowUnity() {
        val sampleRate = 48000
        val dsp = GeetBiquadDsp()
        dsp.prepare(sampleRate, 2)
        dsp.updateConfig(
            DspConfig(
                enabled = true,
                bandCount = 10,
                bandGains = List(10) { 12f },
                preampDb = 12f,
                limiterEnabled = true,
            )
        )
        val input = sineWaveBuffer(250.0, sampleRate, 4096, amplitude = 0.95f)
        val output = ByteBuffer.allocate(input.remaining()).order(ByteOrder.nativeOrder())
        assertTrue(dsp.process(input, output, C.ENCODING_PCM_FLOAT))
        output.flip()

        var maxPeak = 0f
        while (output.remaining() >= 4) {
            val s = output.float
            assertTrue("Output sample must stay finite", s.isFinite())
            val a = abs(s)
            if (a > maxPeak) maxPeak = a
        }
        assertTrue("Limiter must keep peaks <= 1.0, got $maxPeak", maxPeak <= 1.0f)
    }

    @Test
    fun graphicBandInterpolation_preservesSupportedSizesAndEndpoints() {
        val fiveBand = listOf(6f, 3f, 0f, -2f, 4f)
        EqBandTables.SUPPORTED_COUNTS.forEach { count ->
            val interpolated = EqBandTables.interpolateGains(fiveBand, count)
            assertEquals(count, interpolated.size)
            assertTrue(interpolated.all { it in -12f..12f })
        }
        val tenBand = EqBandTables.interpolateGains(fiveBand, 10)
        assertEquals(6f, tenBand.first(), 0.01f)
        assertEquals(4f, tenBand.last(), 0.01f)
        val filters = EqBandTables.graphicBandsToFilters(tenBand, 10)
        assertEquals(10, filters.size)
        assertEquals(EqFilterType.LOW_SHELF, filters.first().type)
        assertEquals(EqFilterType.HIGH_SHELF, filters.last().type)
    }

    @Test
    fun dsp_recoversCleanlyFromNonFiniteInputs() {
        val dsp = GeetBiquadDsp()
        dsp.prepare(48000, 2)
        dsp.updateConfig(
            DspConfig(
                enabled = true,
                parametricMode = true,
                parametricFilters = listOf(ParametricFilter(EqFilterType.PEAK, 1000.0, 6.0, 1.4)),
                limiterEnabled = true,
            )
        )
        val input = ByteBuffer.allocate(64 * 2 * 4).order(ByteOrder.nativeOrder())
        repeat(64) { i ->
            val sample = if (i == 4) Float.NaN else if (i == 5) Float.POSITIVE_INFINITY else 0.1f
            input.putFloat(sample)
            input.putFloat(sample)
        }
        input.flip()
        val output = ByteBuffer.allocate(input.remaining()).order(ByteOrder.nativeOrder())
        assertTrue(dsp.process(input, output, C.ENCODING_PCM_FLOAT))
        output.flip()
        while (output.remaining() >= 4) {
            assertTrue(output.float.isFinite())
        }
    }
}
