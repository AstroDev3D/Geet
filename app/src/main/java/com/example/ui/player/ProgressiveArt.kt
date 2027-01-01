package com.example.ui.player

import android.graphics.Bitmap
import android.os.Build
import coil.size.Size
import coil.transform.Transformation
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pear Music's ProgressiveArtTransformation adapted for Coil 2:
 * Builds the Now Playing backdrop as ONE cached image with a truly progressive Gaussian blur.
 * The cover (center-cropped to [coverAspect]) continues downward as a mirror image, and each
 * row receives its own blur radius — crisp near the top, smoothly softening under the title,
 * and heavily blurred at the bottom with zero visible seams.
 */
class ProgressiveArtTransformation(
    private val coverAspect: Float = 0.76f,
    private val width: Int = 360,
    private val heightRatio: Float = 2.3f,
) : Transformation {

    override val cacheKey: String = "pear-progressive-art-v6-$coverAspect-$width-$heightRatio"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val src = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && input.config == Bitmap.Config.HARDWARE) {
            input.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            input
        }
        val w = width.coerceAtLeast(1)
        val coverH = (w / coverAspect).roundToInt().coerceAtLeast(1)
        val h = (w * heightRatio).roundToInt().coerceAtLeast(1)

        val srcAspect = src.width.toFloat() / src.height.coerceAtLeast(1)
        val (cw, ch) = if (srcAspect > coverAspect) {
            (src.height * coverAspect).roundToInt() to src.height
        } else {
            src.width to (src.width / coverAspect).roundToInt()
        }
        val cropW = cw.coerceIn(1, src.width)
        val cropH = ch.coerceIn(1, src.height)
        val cropX = ((src.width - cropW) / 2).coerceAtLeast(0)
        val cropY = ((src.height - cropH) / 2).coerceAtLeast(0)
        val crop = try {
            Bitmap.createBitmap(src, cropX, cropY, cropW, cropH)
        } finally {
            if (src !== input) src.recycle()
        }
        val cover = try {
            Bitmap.createScaledBitmap(crop, w, coverH, true)
        } finally {
            if (crop !== src && crop !== input) crop.recycle()
        }
        val coverPx = IntArray(w * coverH)
        try {
            cover.getPixels(coverPx, 0, w, 0, 0, w, coverH)
        } finally {
            if (cover !== crop && cover !== src && cover !== input) cover.recycle()
        }

        val r = IntArray(w * h)
        val g = IntArray(w * h)
        val b = IntArray(w * h)
        val pivot = (coverH * 0.94f).roundToInt()
        for (y in 0 until h) {
            val sy = if (y < pivot) y else (2 * pivot - 1 - y).coerceIn(0, coverH - 1)
            val so = sy * w
            val o = y * w
            for (x in 0 until w) {
                val c = coverPx[so + x]
                r[o + x] = (c shr 16) and 0xFF
                g[o + x] = (c shr 8) and 0xFF
                b[o + x] = c and 0xFF
            }
        }

        val maxR = w * 0.085f
        val radius = IntArray(h) { y ->
            val f = y.toFloat() / coverH
            val early = smooth((f - 0.84f) / 0.16f) * 0.12f
            val late = smooth((f - 0.98f) / 0.6f).pow(1.1f) * 0.88f
            (maxR * (early + late)).roundToInt()
        }

        repeat(3) {
            for (channel in arrayOf(r, g, b)) {
                blurRows(channel, w, h, radius)
                blurColumns(channel, w, h, radius)
            }
        }

        val out = IntArray(w * h)
        for (i in out.indices) {
            out[i] = (0xFF shl 24) or (r[i] shl 16) or (g[i] shl 8) or b[i]
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun smooth(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3 - 2 * x)
    }

    private fun blurRows(ch: IntArray, w: Int, h: Int, radius: IntArray) {
        val prefix = IntArray(w + 1)
        for (y in 0 until h) {
            val rad = radius[y]
            if (rad <= 0) continue
            val o = y * w
            for (x in 0 until w) prefix[x + 1] = prefix[x] + ch[o + x]
            for (x in 0 until w) {
                val a = max(0, x - rad)
                val z = min(w, x + rad + 1)
                ch[o + x] = (prefix[z] - prefix[a]) / (z - a)
            }
        }
    }

    private fun blurColumns(ch: IntArray, w: Int, h: Int, radius: IntArray) {
        val prefix = IntArray(h + 1)
        val col = IntArray(h)
        for (x in 0 until w) {
            for (y in 0 until h) prefix[y + 1] = prefix[y] + ch[y * w + x]
            for (y in 0 until h) {
                val rad = radius[y]
                col[y] = if (rad <= 0) ch[y * w + x] else {
                    val a = max(0, y - rad)
                    val z = min(h, y + rad + 1)
                    (prefix[z] - prefix[a]) / (z - a)
                }
            }
            for (y in 0 until h) ch[y * w + x] = col[y]
        }
    }
}
