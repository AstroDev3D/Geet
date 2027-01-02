package com.example.ui.components

import android.app.ActivityManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.ui.components.backdrop.Backdrop
import com.example.ui.components.backdrop.BackdropEffectScope
import com.example.ui.components.backdrop.drawBackdrop
import com.example.ui.components.backdrop.effects.blur
import com.example.ui.components.backdrop.effects.colorControls
import com.example.ui.components.backdrop.effects.lens
import com.example.ui.components.backdrop.effects.motionGlass
import com.example.ui.components.backdrop.highlight.Highlight
import com.example.ui.components.backdrop.highlight.HighlightStyle
import com.example.ui.components.backdrop.isRenderEffectSupported
import com.example.ui.components.backdrop.shadow.Shadow

/**
 * BeatWave's Liquid Glass configuration adapted directly for GEET and distributed
 * through [LocalGlassEffectConfig].
 *
 * When GEET's user-facing `reduceBlur` preference is enabled, [MainActivity] sets
 * `style = GlassStyle.TRANSPARENT` so every glass surface gracefully switches to a
 * crisp, non-opaque translucent material with zero backdrop capture overhead.
 */
@Stable
data class GlassEffectConfig(
    val globalEnabled: Boolean = true,
    val vibrancy: Float = 1.2f,
    /** Blur in dp applied to glass pills. */
    val blurRadius: Float = 2f,
    /** 0..1, mapped to 0..[LENS_MAX_DP] dp of lens refraction height. 0.4 = 40%. */
    val lensHeight: Float = 0.4f,
    /** 0..1, mapped to 0..[LENS_MAX_DP] dp of lens refraction amount. 0.6 = 60%. */
    val lensAmount: Float = 0.6f,
    val chromaticAberration: Boolean = false,
    val depthEffect: Boolean = false,
    /** [Color.Unspecified] means adaptive: dark grey on dark, luminous frost on light. */
    val surfaceTintColor: Color = Color.Unspecified,
    /** Specular rim ("pluck") colour. [Color.Unspecified] keeps the default white. */
    val highlightColor: Color = Color.Unspecified,
    /** Specular rim opacity, 0..1. */
    val highlightOpacity: Float = EdgeHighlightAlpha,
    /** Which rendering style every glass surface uses. */
    val style: GlassStyle = GlassStyle.LIQUID,
    /** Wash painted over the nav bar's selection puck. [Color.Unspecified] adapts to theme. */
    val puckColor: Color = Color.Unspecified,
    /** Puck wash opacity at rest. It eases toward clear while pressed. */
    val puckOpacity: Float = 0.8f,
    val surfaceOpacity: Float = 0.5f,
    val textColor: Color = Color.White,
    val playerEnabled: Boolean = true,
    val miniPlayerEnabled: Boolean = true,
    val navBarEnabled: Boolean = true,
    val sidePanelEnabled: Boolean = true,
    val sidePanelVibrancy: Float = 1.2f,
    val sidePanelBlurRadius: Float = 2f,
    val sidePanelLensHeight: Float = 0.4f,
    val sidePanelLensAmount: Float = 0.6f,
    val sidePanelColor: Color = Color.Unspecified,
    val sidePanelSurfaceOpacity: Float = 0.5f,
    val sidePanelTextColor: Color = Color.White,
) {
    fun forSidePanel(): GlassEffectConfig = copy(
        vibrancy = sidePanelVibrancy,
        blurRadius = sidePanelBlurRadius,
        lensHeight = sidePanelLensHeight,
        lensAmount = sidePanelLensAmount,
        surfaceTintColor = sidePanelColor,
        surfaceOpacity = sidePanelSurfaceOpacity,
        textColor = sidePanelTextColor,
    )

    fun isEnabledFor(component: GlassComponent): Boolean =
        globalEnabled && when (component) {
            GlassComponent.PLAYER -> playerEnabled
            GlassComponent.MINI_PLAYER -> miniPlayerEnabled
            GlassComponent.NAV_BAR -> navBarEnabled
            GlassComponent.SIDE_PANEL -> sidePanelEnabled
        }

    val anyComponentEnabled: Boolean
        get() = globalEnabled &&
            (playerEnabled || miniPlayerEnabled || navBarEnabled || sidePanelEnabled)
}

/** How a glass surface is rendered. */
enum class GlassStyle {
    /** Blur + saturation + lens refraction + specular rim. The default. */
    LIQUID,

    /** Blur and saturation only: frosted capture without AGSL lens refraction or rim. */
    BLUR,

    /** No capture at all — a clean translucent tinted fill at the configured opacity. */
    TRANSPARENT,
}

/**
 * True when [Modifier.liquidGlass] should take its cheap translucent-tint path
 * (no backdrop capture, no RenderEffect) instead of the full liquid treatment:
 * either [GlassStyle.TRANSPARENT] is active or the device is below Android 12.
 */
fun shouldUseTranslucentGlassFallback(
    style: GlassStyle,
    renderEffectSupported: Boolean,
): Boolean = style == GlassStyle.TRANSPARENT || !renderEffectSupported

enum class GlassComponent {
    PLAYER,
    MINI_PLAYER,
    NAV_BAR,
    SIDE_PANEL,
}

internal const val LENS_MAX_DP = 48f
internal const val PLAYER_BLUR_MULTIPLIER = 4f
internal const val MIN_GLASS_RESOLUTION_SCALE = 0.30f
internal const val FULL_QUALITY_BLUR_DP = 8f

/**
 * Resolution fraction at which a glass surface records and processes its backdrop.
 * At [FULL_QUALITY_BLUR_DP]+ dp of blur it drops smoothly to [MIN_GLASS_RESOLUTION_SCALE];
 * at 0dp blur it stays at full 1.0x resolution so clear glass remains crisp.
 */
fun glassResolutionScale(blurRadiusDp: Float): Float {
    val t = (blurRadiusDp / FULL_QUALITY_BLUR_DP).coerceIn(0f, 1f)
    return 1f - t * (1f - MIN_GLASS_RESOLUTION_SCALE)
}

/**
 * The backdrop blur pipeline requires [android.graphics.RenderEffect] on a
 * [android.graphics.RenderNode], available from Android 12 (API 31).
 */
fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.S

/** Hardware performance tier for adaptive Liquid Glass rendering. */
enum class DevicePerformanceTier {
    LOW,
    MEDIUM,
    HIGH,
}

@Composable
fun rememberDevicePerformanceTier(): DevicePerformanceTier {
    val context = LocalContext.current
    return remember {
        try {
            val am = context.getSystemService(ActivityManager::class.java)
            if (am?.isLowRamDevice == true) return@remember DevicePerformanceTier.LOW
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
            val cores = Runtime.getRuntime().availableProcessors()
            when {
                totalRamGb < 3.5 || cores <= 4 -> DevicePerformanceTier.LOW
                totalRamGb < 6.0 || cores <= 6 -> DevicePerformanceTier.MEDIUM
                else -> DevicePerformanceTier.HIGH
            }
        } catch (_: Throwable) {
            DevicePerformanceTier.MEDIUM
        }
    }
}

@Composable
fun isLowRamDevice(): Boolean = rememberDevicePerformanceTier() == DevicePerformanceTier.LOW

@Composable
fun isGlassAllowed(): Boolean = isGlassSupported()

/**
 * Maps vibrancy preference (0..2, default 1.2) to a saturation multiplier.
 * vibrancy = 1 -> 1.5x saturation; vibrancy = 0 -> 1.0x; vibrancy = 2 -> 2.0x.
 */
fun glassSaturation(vibrancy: Float): Float = 1f + 0.5f * vibrancy.coerceIn(0f, 2f)

/**
 * Composites [behind] with [tint] at [opacity] and returns a guaranteed-readable
 * foreground content color (dark charcoal on light glass, crisp white on dark glass).
 */
fun glassContentColorFor(behind: Color, tint: Color, opacity: Float): Color {
    val effective = if (tint.isSpecified) {
        lerp(behind, tint, opacity.coerceIn(0f, 1f))
    } else {
        behind
    }
    return if (effective.luminance() > 0.5f) Color(0xFF1A1A1A) else Color.White
}

/**
 * Blends an extracted artwork color into a balanced translucent glass tint so bright or
 * neon covers never overpower glass readability in either light or dark theme.
 */
fun normalizeGlassAccentTint(artworkColor: Color?, isDark: Boolean): Color {
    val neutralBase = if (isDark) Color(0xFF1C1C22) else Color(0xFFF6F6FA)
    if (artworkColor == null || !artworkColor.isSpecified || artworkColor.alpha <= 0.05f) {
        return neutralBase
    }
    val blendFraction = if (isDark) 0.34f else 0.16f
    return lerp(neutralBase, artworkColor.copy(alpha = 1f), blendFraction)
}

private val EdgeHighlightWidth = 0.8f.dp
private const val EdgeHighlightAlpha = 0.55f
private const val HighlightAngleMin = 25f
private const val HighlightAngleMax = 65f
private const val HighlightAngleFrozen = (HighlightAngleMin + HighlightAngleMax) / 2f

val LocalGlassEffectConfig = staticCompositionLocalOf { GlassEffectConfig() }

/** The backdrop content (app UI) that glass surfaces sample from. */
val LocalAppBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Optional loop-bucket cache provider for looping animated backdrops. */
val LocalBackdropLoopBucket = staticCompositionLocalOf<(() -> Int)?> { null }

/**
 * Renders this composable as a BeatWave Liquid Glass surface sampling [LocalAppBackdrop].
 *
 * Applies vibrancy (saturation), Gaussian blur, and API 33+ AGSL lens refraction clipped
 * strictly to [shape], then composites the surface tint and directional specular rim.
 * Falls back cleanly to a tinted translucent fill when [GlassStyle.TRANSPARENT] is active,
 * when no backdrop is present, or below Android 12.
 */
@Composable
fun Modifier.liquidGlass(
    config: GlassEffectConfig,
    shape: CornerBasedShape = RoundedCornerShape(0.dp),
    applyEdgeEffects: Boolean = true,
    blurRadiusDp: Float = config.blurRadius,
    highlightAlpha: Float = EdgeHighlightAlpha,
    backdropScale: Float = glassResolutionScale(blurRadiusDp),
    frozen: () -> Boolean = { false },
    loopBucket: (() -> Int)? = LocalBackdropLoopBucket.current,
    drawShadow: Boolean = true,
): Modifier {
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() <= 0.5f
    val surfaceTintColor = if (config.surfaceTintColor.isSpecified) {
        config.surfaceTintColor
    } else if (!isDarkSurface) {
        Color(0xFFFAFAFA)
    } else {
        Color(0xFF282830)
    }

    val rimColor = if (config.highlightColor.isSpecified) {
        config.highlightColor
    } else if (isDarkSurface) {
        Color.White
    } else {
        Color(0xFF1A1A22)
    }
    val rimAlpha = (highlightAlpha * (config.highlightOpacity / EdgeHighlightAlpha)).coerceIn(0f, 1f)
    val borderAlpha = if (isDarkSurface || config.highlightColor.isSpecified) {
        (rimAlpha * 0.45f).coerceIn(0f, 1f)
    } else {
        (rimAlpha * 0.16f).coerceIn(0f, 0.22f)
    }

    if (LocalInsideGlass.current || !isGlassAllowed() || shouldUseTranslucentGlassFallback(config.style, isRenderEffectSupported())) {
        val fallbackAlpha = (config.surfaceOpacity + 0.24f).coerceIn(0.68f, 0.94f)
        return this
            .clip(shape)
            .background(surfaceTintColor.copy(alpha = fallbackAlpha))
            .then(
                if (applyEdgeEffects) {
                    Modifier.border(
                        width = EdgeHighlightWidth,
                        color = rimColor.copy(alpha = borderAlpha),
                        shape = shape,
                    )
                } else {
                    Modifier
                }
            )
    }

    val backdrop = LocalAppBackdrop.current ?: return this
        .clip(shape)
        .background(surfaceTintColor.copy(alpha = (config.surfaceOpacity + 0.20f).coerceIn(0.65f, 0.92f)))
        .then(
            if (applyEdgeEffects) {
                Modifier.border(
                    width = EdgeHighlightWidth,
                    color = rimColor.copy(alpha = (rimAlpha * 0.45f).coerceIn(0f, 1f)),
                    shape = shape,
                )
            } else {
                Modifier
            }
        )

    val density = LocalDensity.current
    val deviceTier = rememberDevicePerformanceTier()

    val resolutionScale = when (deviceTier) {
        DevicePerformanceTier.LOW -> backdropScale.coerceIn(0.18f, 0.28f)
        DevicePerformanceTier.MEDIUM -> backdropScale.coerceIn(0.25f, 0.50f)
        DevicePerformanceTier.HIGH -> backdropScale.coerceIn(0.05f, 1f)
    }

    val blurPx = with(density) { blurRadiusDp.dp.toPx() } * resolutionScale
    val saturation = glassSaturation(config.vibrancy)
    val lensHeightPx = with(density) { (config.lensHeight * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val lensAmountPx = with(density) { (config.lensAmount * LENS_MAX_DP).dp.toPx() } * resolutionScale

    val animatedHighlightAngle = HighlightAngleFrozen
    val shapeBlock: () -> Shape = remember(shape) { { shape } }
    val plainBlur = config.style == GlassStyle.BLUR

    val enableLens = deviceTier != DevicePerformanceTier.LOW &&
        !plainBlur &&
        applyEdgeEffects &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        (lensHeightPx > 0f || lensAmountPx > 0f)
    val useMotionGlassShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        plainBlur &&
        deviceTier != DevicePerformanceTier.LOW
    val motionGlassTint = surfaceTintColor.copy(alpha = config.surfaceOpacity.coerceIn(0f, 1f))
    val motionBodyShade = if (isDarkSurface) CupertinoGlassConstants.DarkBodyShade else 0.08f

    val effectsBlock: BackdropEffectScope.() -> Unit = remember(
        saturation,
        blurPx,
        enableLens,
        useMotionGlassShader,
        motionGlassTint,
        motionBodyShade,
        lensHeightPx,
        lensAmountPx,
        deviceTier,
        config.depthEffect,
        config.chromaticAberration,
    ) {
        {
            // Mornye v5.6.7 rule: color / bodyShade runs FIRST, before blur, avoiding a double screen draw.
            if (useMotionGlassShader) {
                motionGlass(
                    tint = motionGlassTint,
                    saturation = saturation,
                    bodyShade = motionBodyShade,
                )
            } else if (saturation != 1f) {
                colorControls(saturation = saturation)
            }
            if (blurPx > 0f) {
                blur(blurPx)
            }
            if (enableLens) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = if (deviceTier == DevicePerformanceTier.MEDIUM) false else config.depthEffect,
                    chromaticAberration = if (deviceTier == DevicePerformanceTier.MEDIUM) false else config.chromaticAberration,
                )
            }
        }
    }

    val highlightBlock: (() -> Highlight?)? = remember(applyEdgeEffects, plainBlur, rimColor, rimAlpha, animatedHighlightAngle) {
        if (applyEdgeEffects && !plainBlur) {
            {
                Highlight(
                    width = EdgeHighlightWidth,
                    style = HighlightStyle.Default(
                        color = rimColor.copy(alpha = rimAlpha),
                        angle = animatedHighlightAngle,
                    ),
                )
            }
        } else {
            null
        }
    }

    val shadowBlock: (() -> Shadow?)? = remember(applyEdgeEffects, drawShadow) {
        if (applyEdgeEffects && drawShadow) ({ Shadow.Default }) else null
    }

    val surfaceBlock: DrawScope.() -> Unit = remember(surfaceTintColor, config.surfaceOpacity) {
        {
            if (config.surfaceOpacity > 0f) {
                drawRect(
                    color = surfaceTintColor.copy(alpha = config.surfaceOpacity),
                    size = size,
                )
            }
        }
    }

    return drawBackdrop(
        backdrop = backdrop,
        shape = shapeBlock,
        effects = effectsBlock,
        highlight = highlightBlock,
        shadow = shadowBlock,
        onDrawSurface = surfaceBlock,
        backdropScale = resolutionScale,
        frozen = frozen,
        loopBucket = loopBucket,
    )
}
