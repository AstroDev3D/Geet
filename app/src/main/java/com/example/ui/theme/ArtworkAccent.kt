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

/**
 * Derives a calibrated `(container, onContainer, subtleAccent)` triple from [url] for
 * Material 3 Expressive tinted genre/collection cards (matching Mornye's `GenreCard`).
 */
@Composable
fun rememberArtworkCardColors(
    url: String?,
    fallbackContainer: Color,
    fallbackContent: Color,
    isDark: Boolean,
): Triple<Color, Color, Color> {
    val context = LocalContext.current
    val raw by produceState(Triple(fallbackContainer, fallbackContent, fallbackContent), url, isDark, fallbackContainer, fallbackContent) {
        if (url.isNullOrBlank()) {
            value = Triple(fallbackContainer, fallbackContent, fallbackContent)
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .size(96)
                    .allowHardware(false)
                    .build()
                val result = Coil.imageLoader(context).execute(request) as? SuccessResult
                val bitmap = (result?.drawable as? BitmapDrawable)?.bitmap
                    ?: return@runCatching Triple(fallbackContainer, fallbackContent, fallbackContent)
                val palette = Palette.from(bitmap).maximumColorCount(12).generate()
                val swatch = listOfNotNull(
                    palette.dominantSwatch,
                    palette.vibrantSwatch,
                    palette.mutedSwatch,
                    palette.darkMutedSwatch,
                    palette.lightMutedSwatch,
                ).firstOrNull() ?: return@runCatching Triple(fallbackContainer, fallbackContent, fallbackContent)
                val hsl = swatch.hsl.copyOf()
                if (hsl[1] < 0.08f) {
                    return@runCatching Triple(fallbackContainer, fallbackContent, fallbackContent)
                }
                val bgHsl = floatArrayOf(
                    hsl[0],
                    hsl[1].coerceIn(0.24f, 0.58f),
                    if (isDark) 0.22f else 0.86f,
                )
                val fgHsl = floatArrayOf(
                    hsl[0],
                    hsl[1].coerceIn(0.18f, 0.42f),
                    if (isDark) 0.94f else 0.14f,
                )
                val subHsl = floatArrayOf(
                    hsl[0],
                    hsl[1].coerceIn(0.18f, 0.42f),
                    if (isDark) 0.78f else 0.28f,
                )
                Triple(
                    Color(ColorUtils.HSLToColor(bgHsl)),
                    Color(ColorUtils.HSLToColor(fgHsl)),
                    Color(ColorUtils.HSLToColor(subHsl)),
                )
            }.getOrDefault(Triple(fallbackContainer, fallbackContent, fallbackContent))
        }
    }
    val container by animateColorAsState(raw.first, tween(420), label = "cardColorBg")
    val content by animateColorAsState(raw.second, tween(420), label = "cardColorFg")
    val subtle by animateColorAsState(raw.third, tween(420), label = "cardColorSub")
    return Triple(container, content, subtle)
}

