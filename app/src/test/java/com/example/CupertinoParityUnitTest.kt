package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.settings.AppAppearance
import com.example.data.settings.BackupRestoreManager
import com.example.data.settings.GeetBackupPayload
import com.example.data.settings.GeetSettingsRepository
import com.example.data.settings.GeetSettingsState
import com.example.data.settings.MornyeAccent
import com.example.ui.components.CupertinoGlassConstants
import com.example.ui.launch.mornyeOpeningSettle
import com.example.ui.player.mornyeEase
import com.example.ui.player.mornyePlayerGradient
import com.example.ui.theme.cupertinoLabelOn
import com.example.ui.utils.MornyeMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

/**
 * Pure JVM unit tests verifying Mornye v5.6.7 Cupertino parity math, migrations, and defaults.
 */
class CupertinoParityUnitTest {

    @Test
    fun appAppearance_deserializesLegacyAndCupertinoTokens() {
        assertEquals("Cupertino", AppAppearance.REGULAR.label)
        assertEquals("Apple-inspired Liquid Glass design", AppAppearance.REGULAR.subtitle)

        assertEquals(AppAppearance.REGULAR, GeetSettingsRepository.parseAppAppearance("REGULAR", AppAppearance.MATERIAL))
        assertEquals(AppAppearance.REGULAR, GeetSettingsRepository.parseAppAppearance("LIQUID_GLASS", AppAppearance.MATERIAL))
        assertEquals(AppAppearance.REGULAR, GeetSettingsRepository.parseAppAppearance("liquid glass", AppAppearance.MATERIAL))
        assertEquals(AppAppearance.REGULAR, GeetSettingsRepository.parseAppAppearance("MORNYE", AppAppearance.MATERIAL))
        assertEquals(AppAppearance.REGULAR, GeetSettingsRepository.parseAppAppearance("CUPERTINO", AppAppearance.MATERIAL))
        assertEquals(AppAppearance.MATERIAL, GeetSettingsRepository.parseAppAppearance("MATERIAL", AppAppearance.REGULAR))
        assertEquals(AppAppearance.REGULAR, GeetSettingsRepository.parseAppAppearance(null, AppAppearance.REGULAR))
    }

    @Test
    fun cupertinoDefaults_matchMornye567() {
        val defaults = GeetSettingsState()
        assertEquals(MornyeAccent.BLUE, defaults.mornyeAccent)
        assertEquals(0.75f, defaults.mornyeGlassClarity, 1e-4f)
        assertFalse(defaults.mornyeFullLiquidGlass)
        assertEquals(1.0f, defaults.lyricsBlur, 1e-4f)
    }

    @Test
    fun cupertinoLabelOn_picksAccessibleForeground() {
        // Dark orange/green/teal are bright accents (> 0.3 luminance) -> black text
        assertEquals(Color.Black, cupertinoLabelOn(MornyeAccent.ORANGE.colorFor(isDark = true)))
        assertEquals(Color.Black, cupertinoLabelOn(MornyeAccent.GREEN.colorFor(isDark = true)))
        assertEquals(Color.Black, cupertinoLabelOn(MornyeAccent.TEAL.colorFor(isDark = true)))
        // Dark blue/red/purple/black are darker (<= 0.3 luminance) -> white text
        assertEquals(Color.White, cupertinoLabelOn(MornyeAccent.BLUE.colorFor(isDark = true)))
        assertEquals(Color.White, cupertinoLabelOn(MornyeAccent.RED.colorFor(isDark = true)))
        assertEquals(Color.White, cupertinoLabelOn(MornyeAccent.PURPLE.colorFor(isDark = true)))
        assertEquals(Color.White, cupertinoLabelOn(Color.Black))
        assertEquals(Color.Black, cupertinoLabelOn(Color.White))
    }

    @Test
    fun mornyeEase_andPlayerGradient_behaveAccurately() {
        assertEquals(0f, mornyeEase(0f), 1e-5f)
        assertEquals(0.5f, mornyeEase(0.5f), 1e-5f)
        assertEquals(1f, mornyeEase(1f), 1e-5f)
        assertEquals(0f, mornyeEase(-0.5f), 1e-5f)
        assertEquals(1f, mornyeEase(1.5f), 1e-5f)

        val blackGrad = mornyePlayerGradient(Color.Black)
        assertTrue("Pure black top should stay near black", blackGrad.top.red < 0.05f && blackGrad.top.green < 0.05f && blackGrad.top.blue < 0.05f)
        assertTrue("Pure black bottom should stay near black", blackGrad.bottom.red < 0.03f && blackGrad.bottom.green < 0.03f && blackGrad.bottom.blue < 0.03f)

        val brightGrad = mornyePlayerGradient(Color(0xFFFF8800))
        assertTrue("Top tone should be lighter than bottom tone", brightGrad.top.red > brightGrad.bottom.red)
    }

    @Test
    fun mornyeMotion_convertsDurationAndBounceToComposeSpring() {
        val (fastStiff, fastDamp) = MornyeMotion.springParams(durationMs = 250, bounce = 0f, speed = 1f)
        val expectedFastOmega = 2.0 * PI / 0.25
        assertEquals((expectedFastOmega * expectedFastOmega).toFloat(), fastStiff, 0.5f)
        assertEquals(1.0f, fastDamp, 1e-4f)

        val (replaceStiff, replaceDamp) = MornyeMotion.springParams(durationMs = 480, bounce = 0.38f, speed = 1f)
        val expectedReplaceOmega = 2.0 * PI / 0.48
        assertEquals((expectedReplaceOmega * expectedReplaceOmega).toFloat(), replaceStiff, 0.5f)
        assertEquals(0.62f, replaceDamp, 1e-4f)

        val (doubleStiff, _) = MornyeMotion.springParams(durationMs = 250, bounce = 0f, speed = 2f)
        assertEquals(fastStiff * 4f, doubleStiff, 1.0f)
    }

    @Test
    fun glassConstants_andOpeningSettle_matchSpec() {
        assertEquals(2f, CupertinoGlassConstants.quantizeSigma(1.2f), 1e-4f)
        assertEquals(3f, CupertinoGlassConstants.quantizeSigma(3.4f), 1e-4f)
        assertEquals(6f, CupertinoGlassConstants.quantizeSigma(7.0f), 1e-4f)
        assertEquals(16f, CupertinoGlassConstants.quantizeSigma(14.0f), 1e-4f)

        assertFalse(CupertinoGlassConstants.shouldBlur(0.4f, liquid = false))
        assertTrue(CupertinoGlassConstants.shouldBlur(0.6f, liquid = false))
        assertTrue(CupertinoGlassConstants.shouldBlur(0.3f, liquid = true))
        assertFalse(CupertinoGlassConstants.shouldBlur(0.1f, liquid = true))

        assertEquals(0f, mornyeOpeningSettle(0f, 0.56f), 1e-5f)
        assertTrue(mornyeOpeningSettle(0.56f, 0.56f) > 0.98f)
    }

    @Test
    fun backupRestore_roundTripsLyricsBlurAndClamps() {
        val json = BackupRestoreManager.serialize(
            GeetBackupPayload(settings = GeetSettingsState(lyricsBlur = 1.25f))
        )
        val parsed = BackupRestoreManager.parseAndValidate(json).getOrThrow()
        assertEquals(1.25f, parsed.settings.lyricsBlur, 1e-4f)

        val poisoned = json.replace("\"lyricsBlur\": 1.25", "\"lyricsBlur\": 9.0")
        val clamped = BackupRestoreManager.parseAndValidate(poisoned).getOrThrow()
        assertEquals(1.5f, clamped.settings.lyricsBlur, 1e-4f)
    }
}
