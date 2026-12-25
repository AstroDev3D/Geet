package com.example.ui.theme

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts a vivid, accessible accent color from the playing track's artwork
 * (matching Pear Music's `ArtworkAccent.kt`, adapted for Coil 2).
 * Grey/monochrome covers fall back gracefully to [AppleRed].
 */
@Composable
fun rememberArtworkAccent(url: String?): Color {
    val context = LocalContext.current
    val picked by produceState(AppleRed, url) {
        if (url.isNullOrBlank()) {
            value = AppleRed
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .size(128)
                    .allowHardware(false)
                    .build()
                val result = Coil.imageLoader(context).execute(request) as? SuccessResult
                val bitmap = (result?.drawable as? BitmapDrawable)?.bitmap
                    ?: return@runCatching AppleRed
                val palette = Palette.from(bitmap).maximumColorCount(16).generate()
                val swatch = listOfNotNull(
                    palette.vibrantSwatch,
                    palette.lightVibrantSwatch,
                    palette.darkVibrantSwatch,
                    palette.mutedSwatch,
                    palette.dominantSwatch,
                ).maxByOrNull { s ->
                    val hsl = s.hsl
                    hsl[1] * 2f + (s.population / 1000f).coerceAtMost(1f)
                } ?: return@runCatching AppleRed
                val hsl = swatch.hsl.copyOf()
                if (hsl[1] < 0.22f) return@runCatching AppleRed
                hsl[1] = hsl[1].coerceIn(0.55f, 0.9f)
                hsl[2] = hsl[2].coerceIn(0.5f, 0.62f)
                Color(ColorUtils.HSLToColor(hsl))
            }.getOrDefault(AppleRed)
        }
    }
    val animated by animateColorAsState(picked, tween(600), label = "pearArtAccent")
    return animated
}
