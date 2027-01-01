package com.example.ui.components

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import coil.transform.Transformation
import com.example.ui.theme.AppTheme
import kotlin.math.max

/**
 * Pear Music's SoftBlurTransformation adapted for Coil 2:
 * blurs a tiny copy (64px wide) once with a 3-pass box blur (~Gaussian) and caches it.
 * Drawn scaled up with bilinear filtering it looks like a massive live blur at zero frame cost.
 */
class SoftBlurTransformation(
    private val width: Int = 64,
    private val radius: Int = 4,
) : Transformation {
    override val cacheKey: String = "pear-softblur-$width-$radius"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val w = width.coerceAtLeast(1)
        val h = max(1, input.height * w / max(1, input.width))
        val safeRadius = radius.coerceAtLeast(1)
        val src = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && input.config == Bitmap.Config.HARDWARE) {
            input.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            input
        }
        val small = try {
            Bitmap.createScaledBitmap(src, w, h, true)
        } finally {
            if (src !== input) src.recycle()
        }
        val px = IntArray(w * h)
        try {
            small.getPixels(px, 0, w, 0, 0, w, h)
        } finally {
            if (small !== src && small !== input) small.recycle()
        }
        repeat(3) {
            boxBlur(px, w, h, safeRadius, horizontal = true)
            boxBlur(px, w, h, safeRadius, horizontal = false)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun boxBlur(px: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
        val lines = if (horizontal) h else w
        val len = if (horizontal) w else h
        val line = IntArray(len)
        val div = 2 * r + 1
        for (l in 0 until lines) {
            for (i in 0 until len) line[i] = px[if (horizontal) l * w + i else i * w + l]
            var ra = 0
            var rr = 0
            var rg = 0
            var rb = 0
            for (k in -r..r) {
                val c = line[k.coerceIn(0, len - 1)]
                ra += c ushr 24
                rr += (c shr 16) and 0xFF
                rg += (c shr 8) and 0xFF
                rb += c and 0xFF
            }
            for (i in 0 until len) {
                px[if (horizontal) l * w + i else i * w + l] =
                    ((ra / div) shl 24) or ((rr / div) shl 16) or ((rg / div) shl 8) or (rb / div)
                val outPx = line[(i - r).coerceIn(0, len - 1)]
                val inPx = line[(i + r + 1).coerceIn(0, len - 1)]
                ra += (inPx ushr 24) - (outPx ushr 24)
                rr += ((inPx shr 16) and 0xFF) - ((outPx shr 16) and 0xFF)
                rg += ((inPx shr 8) and 0xFF) - ((outPx shr 8) and 0xFF)
                rb += (inPx and 0xFF) - (outPx and 0xFF)
            }
        }
    }
}

/** A heavily blurred rendition of [coverData], cheap enough for full-screen backgrounds. */
@Composable
fun PearBlurredImage(
    coverData: Any?,
    modifier: Modifier = Modifier,
    saturation: Float = 1f,
    blurWidth: Int = 64,
    blurRadius: Int = 4,
    cacheKey: String? = null,
    layer: GraphicsLayerScope.() -> Unit = {},
) {
    val context = LocalContext.current
    val effectiveKey = cacheKey ?: coverData?.toString()
    val request = remember(coverData, blurWidth, blurRadius, effectiveKey) {
        ImageRequest.Builder(context)
            .data(coverData)
            .size(226)
            .memoryCacheKey("pear-blur-$effectiveKey-$blurWidth-$blurRadius")
            .allowHardware(false)
            .transformations(SoftBlurTransformation(width = blurWidth, radius = blurRadius))
            .build()
    }
    val saturationFilter = remember(saturation) {
        if (saturation != 1f) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) })
        } else {
            null
        }
    }
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        filterQuality = FilterQuality.High,
        colorFilter = saturationFilter,
        modifier = modifier.graphicsLayer(layer),
    )
}

/**
 * Pear Music's iOS 26/27 page background: blurred artwork colour field tinted toward
 * the theme so text stays crisp. [glow] pools color at the top and melts into background.
 */
@Composable
fun TintedBackdrop(
    coverData: Any?,
    glow: Boolean = false,
    drift: () -> Float = { 0f },
) {
    val c = AppTheme.colors
    Box(Modifier.fillMaxSize().clipToBounds().background(c.background)) {
        if (coverData != null) {
            PearBlurredImage(
                coverData = coverData,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (glow) {
                            Modifier
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        Brush.verticalGradient(
                                            0f to Color.Black,
                                            0.28f to Color.Black.copy(alpha = 0.75f),
                                            0.62f to Color.Transparent,
                                        ),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                        } else {
                            Modifier
                        }
                    ),
                saturation = if (glow) 1.5f else 1f,
            ) {
                scaleX = 1.35f
                scaleY = 1.35f
                translationY = -drift() * (if (glow) 0.3f else 0.12f)
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        when {
                            c.isDark && glow -> Color.Black.copy(alpha = 0.38f)
                            c.isDark -> Color.Black.copy(alpha = 0.50f)
                            glow -> Color.White.copy(alpha = 0.35f)
                            else -> Color.White.copy(alpha = 0.42f)
                        }
                    ),
            )
        }
    }
}
