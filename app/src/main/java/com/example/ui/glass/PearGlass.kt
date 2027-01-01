package com.example.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassRefraction
import kotlin.math.min

/*
 * Pear Music Liquid Glass pipeline adapted for Geet (minSdk 24, AGSL API 33+):
 * 1. Page content is recorded once per frame into a GraphicsLayer ([GlassBackdrop]).
 * 2. Each glass element redraws the slice behind itself with a RenderEffect chain:
 *    blur -> AGSL SDF rim-refraction lens shader with RGB chromatic dispersion.
 * 3. On API 31-32 it falls back to blur; on API 24-30 it falls back cleanly to tinted
 *    translucent glass with top sheen and specular rim.
 */

private const val LENS_SHADER = """
uniform shader content;
uniform float2 origin;
uniform float2 size;
uniform float radius;
uniform float band;
uniform float amount;
uniform float chroma;

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 main(float2 coord) {
    float2 hs = size * 0.5;
    float2 p = coord - origin - hs;
    float d = sdRoundRect(p, hs, radius);
    if (d > 0.0 || d < -band) {
        return content.eval(coord);
    }
    float2 g = float2(
        sdRoundRect(p + float2(1.0, 0.0), hs, radius) - sdRoundRect(p - float2(1.0, 0.0), hs, radius),
        sdRoundRect(p + float2(0.0, 1.0), hs, radius) - sdRoundRect(p - float2(0.0, 1.0), hs, radius)
    );
    float gLen = length(g);
    float2 n = (gLen > 0.0001) ? (g / gLen) : float2(0.0, 0.0);
    float safeBand = max(band, 1.0);
    float x = clamp(1.0 + d / safeBand, 0.0, 1.0);
    float bend = amount * x * x * x;
    float2 o = n * bend;
    half4 gr = content.eval(coord - o);
    half r = content.eval(coord - o * (1.0 + chroma)).r;
    half b = content.eval(coord - o * (1.0 - chroma)).b;
    return half4(r, gr.g, b, gr.a);
}
"""

@Stable
class GlassBackdrop internal constructor(internal val layer: GraphicsLayer) {
    @Volatile
    internal var origin: Offset = Offset.Zero

    @Volatile
    internal var background: Color = Color.Black
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdrop(layer) }
}

/** Marks the content that Pear glass elements refract or blur. */
fun Modifier.glassSource(
    backdrop: GlassBackdrop,
    background: Color,
    enabled: () -> Boolean = { true },
): Modifier = this
    .onGloballyPositioned { backdrop.origin = it.positionInRoot() }
    .drawWithContent {
        backdrop.background = background
        if (enabled() && size.width > 0.5f && size.height > 0.5f) {
            try {
                backdrop.layer.record { this@drawWithContent.drawContent() }
                drawLayer(backdrop.layer)
            } catch (_: Throwable) {
                drawContent()
            }
        } else {
            drawContent()
        }
    }

@Stable
data class PearGlassStyle(
    val tint: Color,
    val blur: Dp = 14.dp,
    val refraction: Dp = 22.dp,
    val band: Dp = 26.dp,
    val chroma: Float = 0.12f,
    val sheen: Float = 0.10f,
    val rim: Float = 0.55f,
    val edge: Color = Color.Transparent,
)

/** Real Liquid Glass material for floating chrome, buttons, and context menus. */
fun Modifier.pearLiquidGlass(
    backdrop: GlassBackdrop,
    style: PearGlassStyle,
    corner: Dp = 1000.dp,
): Modifier = composed {
    val layer = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    val shapePath = remember { Path() }
    val refract = LocalGlassRefraction.current
    val needsShader = refract && style.refraction > 0.dp
    val shader = remember(needsShader) {
        if (needsShader && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LENS_SHADER) }.getOrNull()
        } else {
            null
        }
    }

    this
        .onGloballyPositioned { position = it.positionInRoot() }
        .drawBehind {
            if (size.width <= 0.5f || size.height <= 0.5f) return@drawBehind
            val r = min(corner.toPx(), size.minDimension / 2f).coerceAtLeast(0f)
            shapePath.reset()
            shapePath.addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r)))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val pad = (style.blur * 3).toPx().coerceAtLeast(0f)
                val rec = IntSize(
                    (size.width + pad * 2).toInt().coerceAtLeast(1),
                    (size.height + pad * 2).toInt().coerceAtLeast(1),
                )
                val dx = position.x - backdrop.origin.x
                val dy = position.y - backdrop.origin.y
                layer.record(size = rec) {
                    drawRect(backdrop.background)
                    translate(-dx + pad, -dy + pad) { drawLayer(backdrop.layer) }
                }
                val blurPx = style.blur.toPx().coerceAtLeast(0.1f)
                val blur = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                layer.renderEffect = if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    shader.setFloatUniform("origin", pad, pad)
                    shader.setFloatUniform("size", size.width, size.height)
                    shader.setFloatUniform("radius", r)
                    shader.setFloatUniform("band", min(style.band.toPx(), size.minDimension / 2f).coerceAtLeast(1f))
                    shader.setFloatUniform("amount", style.refraction.toPx().coerceAtLeast(0f))
                    shader.setFloatUniform("chroma", style.chroma.coerceIn(0f, 1f))
                    RenderEffect.createChainEffect(
                        RenderEffect.createRuntimeShaderEffect(shader, "content"),
                        blur,
                    ).asComposeRenderEffect()
                } else {
                    blur.asComposeRenderEffect()
                }
                clipPath(shapePath) {
                    translate(-pad, -pad) { drawLayer(layer) }
                    drawRect(style.tint)
                    drawRect(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = style.sheen), Color.Transparent),
                            endY = size.height * 0.6f,
                        )
                    )
                }
            } else {
                clipPath(shapePath) {
                    drawRect(style.tint.copy(alpha = (style.tint.alpha + 0.16f).coerceAtMost(0.95f)))
                    drawRect(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = style.sheen), Color.Transparent),
                            endY = size.height * 0.6f,
                        )
                    )
                }
            }
            drawPearSpecularRim(r, style.rim)
            if (style.edge.alpha > 0f && size.width > 1f && size.height > 1f) {
                val e = 0.75.dp.toPx()
                drawRoundRect(
                    color = style.edge,
                    topLeft = Offset(e / 2, e / 2),
                    size = Size((size.width - e).coerceAtLeast(0f), (size.height - e).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius((r - e / 2).coerceAtLeast(0f)),
                    style = Stroke(e),
                )
            }
        }
}

/**
 * iOS 26/27 scroll-edge effect: content scrolled beneath a bar is blurred and tinted,
 * melting away vertically over [fade] instead of terminating in a hard line.
 */
fun Modifier.scrollEdge(
    backdrop: GlassBackdrop,
    tint: Color,
    blur: Dp = 22.dp,
    fade: Dp = 22.dp,
): Modifier = composed {
    val layer = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    this
        .onGloballyPositioned { position = it.positionInRoot() }
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            if (size.width <= 0.5f || size.height <= 0.5f) {
                drawContent()
                return@drawWithContent
            }
            val f = fade.toPx().coerceIn(0f, size.height)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val pad = (blur * 3).toPx().coerceAtLeast(0f)
                val rec = IntSize(
                    (size.width + pad * 2).toInt().coerceAtLeast(1),
                    (size.height + pad * 2).toInt().coerceAtLeast(1),
                )
                val dx = position.x - backdrop.origin.x
                val dy = position.y - backdrop.origin.y
                layer.record(size = rec) {
                    drawRect(backdrop.background)
                    translate(-dx + pad, -dy + pad) { drawLayer(backdrop.layer) }
                }
                val b = blur.toPx().coerceAtLeast(0.1f)
                layer.renderEffect = RenderEffect.createBlurEffect(b, b, Shader.TileMode.CLAMP).asComposeRenderEffect()
                translate(-pad, -pad) { drawLayer(layer) }
            }
            drawRect(tint)
            drawRect(
                Brush.verticalGradient(
                    0f to Color.Black,
                    ((size.height - f) / size.height).coerceIn(0f, 1f) to Color.Black,
                    1f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
            drawContent()
        }
}

/** Full-size blurred copy of [backdrop] for dimming behind context menus and sheets. */
fun Modifier.blurredBackdrop(backdrop: GlassBackdrop, blur: Dp): Modifier = composed {
    val layer = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    this
        .onGloballyPositioned { position = it.positionInRoot() }
        .drawBehind {
            if (size.width <= 0.5f || size.height <= 0.5f) return@drawBehind
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val pad = (blur * 2).toPx().coerceAtLeast(0f)
                val rec = IntSize(
                    (size.width + pad * 2).toInt().coerceAtLeast(1),
                    (size.height + pad * 2).toInt().coerceAtLeast(1),
                )
                layer.record(size = rec) {
                    drawRect(backdrop.background)
                    translate(backdrop.origin.x - position.x + pad, backdrop.origin.y - position.y + pad) {
                        drawLayer(backdrop.layer)
                    }
                }
                val b = blur.toPx().coerceAtLeast(0.1f)
                layer.renderEffect = RenderEffect.createBlurEffect(b, b, Shader.TileMode.CLAMP).asComposeRenderEffect()
                translate(-pad, -pad) { drawLayer(layer) }
            } else {
                drawRect(backdrop.background.copy(alpha = 0.55f))
            }
        }
}

private fun DrawScope.drawPearSpecularRim(radius: Float, strength: Float) {
    val w = 1.dp.toPx()
    if (size.width <= w || size.height <= w) return
    drawRoundRect(
        brush = Brush.linearGradient(
            0f to Color.White.copy(alpha = strength),
            0.35f to Color.White.copy(alpha = strength * 0.12f),
            0.65f to Color.White.copy(alpha = strength * 0.08f),
            1f to Color.White.copy(alpha = strength * 0.6f),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
        topLeft = Offset(w / 2, w / 2),
        size = Size((size.width - w).coerceAtLeast(0f), (size.height - w).coerceAtLeast(0f)),
        cornerRadius = CornerRadius((radius - w / 2).coerceAtLeast(0f)),
        style = Stroke(w),
    )
}

/** Lightweight glass chip for controls drawn inside content (no backdrop needed). */
fun Modifier.glassChip(
    tint: Color = Color.White.copy(alpha = 0.16f),
    corner: Dp = 1000.dp,
    rim: Float = 0.5f,
): Modifier = this
    .clip(RoundedCornerShape(corner))
    .background(tint)
    .drawBehind {
        val r = min(corner.toPx(), size.minDimension / 2f).coerceAtLeast(0f)
        drawRect(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                endY = size.height * 0.6f,
            )
        )
        drawPearSpecularRim(r, rim)
    }
