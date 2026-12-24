package com.example

import android.os.Build
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import com.example.ui.components.GlassComponent
import com.example.ui.components.GlassEffectConfig
import com.example.ui.components.GlassStyle
import com.example.ui.components.backdrop.isLensRuntimeShaderSupported
import com.example.ui.components.backdrop.isRenderEffectSupported
import com.example.ui.components.glassContentColorFor
import com.example.ui.components.glassResolutionScale
import com.example.ui.components.glassSaturation
import com.example.ui.components.isGlassSupported
import com.example.ui.components.shouldUseTranslucentGlassFallback
import com.example.ui.parseLrc
import com.example.ui.player.PlayerMorphMath
import com.example.ui.utils.Motion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassEffectUnitTest {

    @Test
    fun `glass support and AGSL shader checks gate accurately on Android 12 and 13`() {
        assertFalse(isGlassSupported(Build.VERSION_CODES.R))
        assertTrue(isGlassSupported(Build.VERSION_CODES.S))
        assertFalse(isRenderEffectSupported(Build.VERSION_CODES.R))
        assertTrue(isRenderEffectSupported(Build.VERSION_CODES.S))
        assertFalse(isLensRuntimeShaderSupported(Build.VERSION_CODES.S))
        assertTrue(isLensRuntimeShaderSupported(Build.VERSION_CODES.TIRAMISU))
    }

    @Test
    fun `translucent fallback activates for transparent style or unsupported RenderEffect`() {
        assertFalse(shouldUseTranslucentGlassFallback(GlassStyle.LIQUID, renderEffectSupported = true))
        assertFalse(shouldUseTranslucentGlassFallback(GlassStyle.BLUR, renderEffectSupported = true))
        assertTrue(shouldUseTranslucentGlassFallback(GlassStyle.TRANSPARENT, renderEffectSupported = true))
        assertTrue(shouldUseTranslucentGlassFallback(GlassStyle.LIQUID, renderEffectSupported = false))
    }

    @Test
    fun `glassEffectConfig per-component toggles and resolution scale ramp behave as designed`() {
        val defaultConfig = GlassEffectConfig()
        assertTrue(defaultConfig.anyComponentEnabled)
        assertTrue(defaultConfig.isEnabledFor(GlassComponent.NAV_BAR))
        assertTrue(defaultConfig.isEnabledFor(GlassComponent.MINI_PLAYER))
        assertTrue(defaultConfig.isEnabledFor(GlassComponent.PLAYER))

        val disabledAll = defaultConfig.copy(globalEnabled = false)
        assertFalse(disabledAll.anyComponentEnabled)
        assertFalse(disabledAll.isEnabledFor(GlassComponent.NAV_BAR))

        // Resolution scale ramps from 1.0 at 0dp down to 0.30 at 8dp+
        assertEquals(1.0f, glassResolutionScale(0f), 0.001f)
        assertTrue(glassResolutionScale(2f) in 0.70f..0.90f)
        assertEquals(0.30f, glassResolutionScale(8f), 0.001f)
        assertEquals(0.30f, glassResolutionScale(32f), 0.001f)

        // Vibrancy maps 0 -> 1.0x, 1 -> 1.5x, 2 -> 2.0x
        assertEquals(1.0f, glassSaturation(0f), 0.001f)
        assertEquals(1.5f, glassSaturation(1f), 0.001f)
        assertEquals(2.0f, glassSaturation(2f), 0.001f)
    }

    @Test
    fun `glassContentColorFor picks readable contrast against composited tint and backdrop`() {
        val onDark = glassContentColorFor(
            behind = Color(0xFF101016),
            tint = Color(0xFF1E1E26),
            opacity = 0.55f,
        )
        val onLight = glassContentColorFor(
            behind = Color(0xFFF4F4FA),
            tint = Color(0xFFFAFAFE),
            opacity = 0.55f,
        )
        assertEquals(Color.White, onDark)
        assertEquals(Color(0xFF1A1A1A), onLight)
    }

    @Test
    fun `player morph math smoothly interpolates container bounds artwork bounds and chrome alphas`() {
        val miniRect = Rect(24f, 1800f, 1056f, 1980f)
        val fullRect = Rect(0f, 0f, 1080f, 2400f)

        assertFalse(PlayerMorphMath.isMorphInFlight(0f))
        assertTrue(PlayerMorphMath.isMorphInFlight(0.5f))
        assertFalse(PlayerMorphMath.isMorphInFlight(1f))

        val startRect = PlayerMorphMath.lerpRect(miniRect, fullRect, 0f)
        val midRect = PlayerMorphMath.lerpRect(miniRect, fullRect, 0.5f)
        val endRect = PlayerMorphMath.lerpRect(miniRect, fullRect, 1f)

        assertEquals(miniRect.top, startRect.top, 0.01f)
        assertTrue(midRect.top in fullRect.top..miniRect.top)
        assertEquals(fullRect.height, endRect.height, 0.01f)

        // Mini content fades out early while full chrome fades in later
        assertEquals(1f, PlayerMorphMath.miniContentAlpha(0f), 0.001f)
        assertEquals(0f, PlayerMorphMath.miniContentAlpha(0.35f), 0.001f)
        assertEquals(0f, PlayerMorphMath.fullChromeAlpha(0.35f), 0.001f)
        assertEquals(1f, PlayerMorphMath.fullChromeAlpha(1f), 0.001f)

        // Velocity settle direction
        assertTrue(PlayerMorphMath.shouldSettleExpanded(0.15f, velocityY = -1200f, currentlyExpanded = false))
        assertFalse(PlayerMorphMath.shouldSettleExpanded(0.85f, velocityY = 1200f, currentlyExpanded = true))
        assertEquals(-360, Motion.parallaxOffset(1080))
    }

    @Test
    fun `lrc parser extracts timestamps and plain text lines cleanly`() {
        val lrc = """
            [00:12.50]First synced line
            [00:18.00]Second synced line
        """.trimIndent()
        val parsed = parseLrc(lrc)
        assertEquals(2, parsed.size)
        assertEquals(12500L, parsed[0].startTimeMs)
        assertEquals(18000L, parsed[0].endTimeMs)
        assertEquals("First synced line", parsed[0].text)
        assertEquals("Second synced line", parsed[1].text)
    }
}
