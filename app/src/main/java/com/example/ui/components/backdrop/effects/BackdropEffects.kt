package com.example.ui.components.backdrop.effects

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.shape.CornerBasedShape
import com.example.ui.components.backdrop.BackdropEffectScope
import com.example.ui.components.backdrop.LiquidGlassShaders
import kotlin.math.max

/**
 * Adjusts brightness, contrast, and saturation of the sampled backdrop via a
 * hardware-accelerated [ColorMatrixColorFilter] RenderEffect (API 31+).
 */
fun BackdropEffectScope.colorControls(
    brightness: Float = 0f,
    contrast: Float = 1f,
    saturation: Float = 1f,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    if (brightness == 0f && contrast == 1f && saturation == 1f) return

    val matrix = ColorMatrix()
    if (saturation != 1f) {
        matrix.setSaturation(saturation.coerceAtLeast(0f))
    }
    if (contrast != 1f || brightness != 0f) {
        val c = contrast.coerceAtLeast(0f)
        val translate = (-0.5f * c + 0.5f + brightness) * 255f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, translate,
                0f, c, 0f, 0f, translate,
                0f, 0f, c, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        matrix.postConcat(contrastMatrix)
    }

    val colorEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix))
    renderEffect = chainEffect(outer = colorEffect, inner = renderEffect)
}

/**
 * Applies a hardware-accelerated Gaussian blur to the sampled backdrop (API 31+).
 * Uses [Shader.TileMode.CLAMP] by default to guarantee zero transparent-edge bleed.
 */
fun BackdropEffectScope.blur(
    radius: Float,
    edgeTreatment: Shader.TileMode = Shader.TileMode.CLAMP,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    if (radius <= 0.1f) return

    val safeRadius = radius.coerceIn(0.1f, 120f)
    val blurEffect = RenderEffect.createBlurEffect(safeRadius, safeRadius, edgeTreatment)
    renderEffect = chainEffect(outer = blurEffect, inner = renderEffect)
}

/**
 * Applies BeatWave's refractive liquid-glass lens effect using a cached AGSL
 * [android.graphics.RuntimeShader] on Android 13+ (API 33+).
 *
 * Extracts the exact corner radii from [shape] (must be a [CornerBasedShape]) so
 * refraction bends smoothly along the capsule/pill bezel without clipping artifacts.
 */
fun BackdropEffectScope.lens(
    refractionHeight: Float,
    refractionAmount: Float,
    depthEffect: Boolean = false,
    chromaticAberration: Boolean = false,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    if (refractionHeight <= 0.1f && refractionAmount <= 0.1f) return
    if (size.width <= 1f || size.height <= 1f) return

    val cornerShape = shape as? CornerBasedShape ?: return

    val shader = try {
        runtimeShaderCache.obtainRuntimeShader(
            key = LiquidGlassShaders.KEY_ROUNDED_RECT_LENS,
            shaderSource = LiquidGlassShaders.ROUNDED_RECT_LENS_AGSL,
        )
    } catch (_: Throwable) {
        return
    }

    val maxRadius = minOf(size.width, size.height) * 0.5f
    val topStart = cornerShape.topStart.toPx(size, this).coerceIn(0f, maxRadius)
    val topEnd = cornerShape.topEnd.toPx(size, this).coerceIn(0f, maxRadius)
    val bottomEnd = cornerShape.bottomEnd.toPx(size, this).coerceIn(0f, maxRadius)
    val bottomStart = cornerShape.bottomStart.toPx(size, this).coerceIn(0f, maxRadius)

    val topLeft = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) topEnd else topStart
    val topRight = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) topStart else topEnd
    val bottomLeft = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) bottomEnd else bottomStart
    val bottomRight = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) bottomStart else bottomEnd

    shader.setFloatUniform("size", size.width, size.height)
    // Packed as (bottomRight, topRight, bottomLeft, topLeft) matching sdRoundedBox
    shader.setFloatUniform("cornerRadii", bottomRight, topRight, bottomLeft, topLeft)
    shader.setFloatUniform("refractionHeight", max(refractionHeight, 1f))
    shader.setFloatUniform("refractionAmount", max(refractionAmount, 0f))
    shader.setFloatUniform("depthEffect", if (depthEffect) 1f else 0f)
    shader.setFloatUniform("chromaticAberration", if (chromaticAberration) 1f else 0f)

    val lensEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
    renderEffect = chainEffect(outer = lensEffect, inner = renderEffect)
}

/**
 * Port of Mornye v5.6.7 `MornyeMotionGlass` body pass (API 33+):
 * blends tint, adjusts saturation, and applies quadratic `uBodyShade` darkening on bright backdrops.
 * Call BEFORE [blur] so the color pass runs first inside the chain (`outer = blur, inner = motionGlass`).
 */
fun BackdropEffectScope.motionGlass(
    tint: androidx.compose.ui.graphics.Color,
    saturation: Float = 1.0f,
    bodyShade: Float = 0.55f,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val shader = try {
        runtimeShaderCache.obtainRuntimeShader(
            key = LiquidGlassShaders.KEY_MOTION_GLASS,
            shaderSource = LiquidGlassShaders.MOTION_GLASS_AGSL,
        )
    } catch (_: Throwable) {
        return
    }
    shader.setFloatUniform("uTint", tint.red, tint.green, tint.blue, tint.alpha)
    shader.setFloatUniform("uSaturation", saturation.coerceAtLeast(0f))
    shader.setFloatUniform("uBodyShade", bodyShade.coerceIn(0f, 1f))
    val effect = RenderEffect.createRuntimeShaderEffect(shader, "content")
    renderEffect = chainEffect(outer = effect, inner = renderEffect)
}

private fun chainEffect(outer: RenderEffect, inner: RenderEffect?): RenderEffect {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return outer
    return if (inner == null) {
        outer
    } else {
        RenderEffect.createChainEffect(outer, inner)
    }
}
