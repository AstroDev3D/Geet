package com.example.ui.components.backdrop

import android.os.Build

/**
 * Platform feature checks for BeatWave's hardware backdrop pipeline.
 *
 * - Android 12 (API 31, S): [android.graphics.RenderEffect] on [android.graphics.RenderNode]
 *   (hardware blur + color-matrix vibrancy).
 * - Android 13 (API 33, TIRAMISU): AGSL [android.graphics.RuntimeShader] for refractive
 *   liquid glass lens distortion and optional chromatic dispersion.
 */
fun isRenderEffectSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.S

fun isAgslSupported(sdkInt: Int = Build.VERSION_CODES.TIRAMISU.coerceAtMost(Build.VERSION.SDK_INT)): Boolean =
    sdkInt >= Build.VERSION_CODES.TIRAMISU

fun isLensRuntimeShaderSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.TIRAMISU
