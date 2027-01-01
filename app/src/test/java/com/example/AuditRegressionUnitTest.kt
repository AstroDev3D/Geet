package com.example

import android.content.Context
import androidx.media3.common.C
import androidx.test.core.app.ApplicationProvider
import com.example.data.OnlineLyricsRepository
import com.example.data.PlaybackPreferences
import com.example.data.settings.BackupRestoreManager
import com.example.data.settings.ExcludedFolderMatcher
import com.example.data.settings.GeetBackupPayload
import com.example.data.settings.GeetSettingsState
import com.example.data.settings.MornyeAccent
import com.example.service.DspConfig
import com.example.service.EqFilterType
import com.example.service.GeetBiquadDsp
import com.example.service.ParametricFilter
import com.example.util.AppIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuditRegressionUnitTest {

    @Test
    fun `normalizeText preserves unicode scripts and strips punctuation`() {
        assertEquals("नमस्ते दुनिया", OnlineLyricsRepository.normalizeText("नमस्ते (Official) दुनिया!"))
        assertEquals("君の名は", OnlineLyricsRepository.normalizeText("君の名は。(Remastered)"))
        assertEquals("café", OnlineLyricsRepository.normalizeText("Café! [2024]"))
        assertEquals("live", OnlineLyricsRepository.normalizeText("(Live)"))
    }

    @Test
    fun `lyrics parsers strip UTF-8 BOM and ignore invalid timestamps`() {
        val lrcJson = "\uFEFF{\"instrumental\":false,\"syncedLyrics\":\"\uFEFF[00:01.00]Hello\",\"plainLyrics\":\"Hello\"}"
        val lrc = OnlineLyricsRepository.parseLrcLibResponse(lrcJson)
        assertNotNull(lrc)
        assertTrue(lrc!!.isSynced)
        assertEquals("[00:01.00]Hello", lrc.rawText)

        val plusJson = "\uFEFF{\"type\":\"line\",\"lyrics\":[{\"time\":1000,\"text\":\"First\"},{\"time\":-1,\"text\":\"NoTime\"}]}"
        val plus = OnlineLyricsRepository.parseLyricsPlusResponse(plusJson)
        assertNotNull(plus)
        assertTrue(plus!!.rawText.contains("[00:01.00]First"))
        assertTrue(plus.rawText.contains("\nNoTime"))
    }

    @Test
    fun `excluded folder matcher enforces slash boundary`() {
        val excluded = setOf("content://com.android.externalstorage.documents/tree/primary%3AMusic")
        assertTrue(
            ExcludedFolderMatcher.isUriExcluded(
                "content://com.android.externalstorage.documents/document/primary%3AMusic%2Fsong.flac",
                excluded,
            ),
        )
        assertFalse(
            ExcludedFolderMatcher.isUriExcluded(
                "content://com.android.externalstorage.documents/document/primary%3AMusic2%2Fsong.flac",
                excluded,
            ),
        )
        assertFalse(
            ExcludedFolderMatcher.isUriExcluded(
                "file:///storage/emulated/0/MusicVideos/clip.mp4",
                setOf("file:///storage/emulated/0/Music"),
            ),
        )
        assertTrue(
            ExcludedFolderMatcher.isUriExcluded(
                "file:///storage/emulated/0/Music/track.mp3",
                setOf("file:///storage/emulated/0/Music"),
            ),
        )
    }

    @Test
    fun `backup serialize and parse preserves newly added settings and clamps non-finite values`() {
        val original = GeetBackupPayload(
            appVersionName = "2.9.2",
            settings = GeetSettingsState(
                mornyeStyleEnabled = false,
                mornyeAccent = MornyeAccent.ORANGE,
                mornyeGlassClarity = 0.72f,
                mornyeGlassOutlines = false,
                mornyeFullLiquidGlass = false,
                mornyeUseCustomAccent = true,
                appIconVariant = "orange",
                matchIconToAccent = true,
                savedShuffleEnabled = true,
                savedRepeatMode = 2,
            ),
        )
        val json = BackupRestoreManager.serialize(original)
        val parsed = BackupRestoreManager.parseAndValidate(json).getOrThrow()
        assertEquals(false, parsed.settings.mornyeStyleEnabled)
        assertEquals(MornyeAccent.ORANGE, parsed.settings.mornyeAccent)
        assertEquals(0.72f, parsed.settings.mornyeGlassClarity, 1e-4f)
        assertEquals(false, parsed.settings.mornyeGlassOutlines)
        assertEquals(false, parsed.settings.mornyeFullLiquidGlass)
        assertEquals(true, parsed.settings.mornyeUseCustomAccent)
        assertEquals("orange", parsed.settings.appIconVariant)
        assertEquals(true, parsed.settings.matchIconToAccent)
        assertEquals(true, parsed.settings.savedShuffleEnabled)
        assertEquals(2, parsed.settings.savedRepeatMode)

        val poisoned = json.replace(Regex("\"mornyeGlassClarity\"\\s*:\\s*0\\.72"), "\"mornyeGlassClarity\":99.5")
        assertFalse(poisoned == json)
        val clamped = BackupRestoreManager.parseAndValidate(poisoned).getOrThrow()
        assertEquals(1f, clamped.settings.mornyeGlassClarity, 1e-4f)
    }

    @Test
    fun `biquad DSP clamps non-finite filter params and recovers from NaN input`() {
        val filter = ParametricFilter(
            type = EqFilterType.PEAK,
            frequency = Double.NaN,
            gainDb = Double.POSITIVE_INFINITY,
            q = Double.NEGATIVE_INFINITY,
        ).clamped()
        assertTrue(filter.frequency.isFinite())
        assertTrue(filter.gainDb.isFinite())
        assertTrue(filter.q.isFinite())

        val dsp = GeetBiquadDsp()
        dsp.prepare(48_000, 2)
        dsp.updateConfig(
            DspConfig(
                enabled = true,
                parametricMode = true,
                parametricFilters = listOf(ParametricFilter(EqFilterType.PEAK, 1000.0, 6.0, 1.4)),
            ),
        )

        val input = ByteBuffer.allocateDirect(64 * 2 * 4).order(ByteOrder.nativeOrder())
        val out = ByteBuffer.allocateDirect(64 * 2 * 4).order(ByteOrder.nativeOrder())
        repeat(64) { i ->
            val sample = if (i < 4) Float.NaN else 0.1f
            input.putFloat(sample)
            input.putFloat(sample)
        }
        input.flip()
        assertTrue(dsp.process(input, out, C.ENCODING_PCM_FLOAT))
        out.flip()
        assertTrue(out.hasRemaining())
        while (out.hasRemaining()) {
            assertTrue(out.getFloat().isFinite())
        }
    }

    @Test
    fun `planForTasks skips taskBases lookup when deferRemoval is true`() {
        var queried = false
        val plan = AppIcons.planForTasks(
            enabled = setOf(AppIcons.aliasOf("brand")),
            desired = "orange",
            taskBases = {
                queried = true
                emptySet()
            },
            deferRemoval = true,
        )
        assertFalse(queried)
        assertEquals(setOf(AppIcons.aliasOf("orange")), plan.enable)
    }

    @Test
    fun `playback preferences stores custom EQ presets as JSON including double colon names`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PlaybackPreferences.getInstance(context)
        val presets = mapOf(
            "Studio::Warm" to listOf(2f, 1f, 0f, -1f, 1.5f),
            "Night::Sub" to listOf(4f, 2f, 0f, 0f, -2f),
        )
        prefs.saveCustomEqPresets(presets)
        val loaded = prefs.getCustomEqPresets()
        assertEquals(presets.keys, loaded.keys)
        assertEquals(2f, loaded["Studio::Warm"]!![0], 1e-4f)
        assertEquals(4f, loaded["Night::Sub"]!![0], 1e-4f)
    }
}
