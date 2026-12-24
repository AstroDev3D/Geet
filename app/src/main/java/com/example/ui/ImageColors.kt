package com.example.ui

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.collection.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.palette.graphics.Palette
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ArtworkPalette(
    val dominant: Color,
    val vibrant: Color,
    val muted: Color
)

private val artworkPaletteCache = LruCache<String, ArtworkPalette>(60)

@Composable
fun rememberArtworkPalette(
    context: Context,
    imageUrl: String?,
    defaultColor: Color
): ArtworkPalette {
    val defaultPalette = remember(defaultColor) {
        ArtworkPalette(
            dominant = defaultColor,
            vibrant = defaultColor,
            muted = defaultColor
        )
    }
    var extractedPalette by remember { mutableStateOf(defaultPalette) }

    LaunchedEffect(imageUrl, defaultColor) {
        if (imageUrl.isNullOrBlank()) {
            extractedPalette = defaultPalette
            return@LaunchedEffect
        }
        val cached = artworkPaletteCache.get(imageUrl)
        if (cached != null) {
            extractedPalette = cached
            return@LaunchedEffect
        }

        val paletteResult = runCatching {
            val dataObj = if (imageUrl.startsWith("file://")) {
                File(imageUrl.removePrefix("file://"))
            } else {
                imageUrl
            }
            val request = ImageRequest.Builder(context)
                .data(dataObj)
                .size(128)
                .allowHardware(false)
                .build()

            val result = withContext(Dispatchers.IO) {
                Coil.imageLoader(context).execute(request)
            }
            if (result is SuccessResult) {
                val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null && !bitmap.isRecycled) {
                    withContext(Dispatchers.Default) {
                        val palette = Palette.from(bitmap).generate()
                        val defaultArgb = defaultColor.toArgb()
                        val domInt = palette.getDominantColor(defaultArgb)
                        val vibInt = palette.getVibrantColor(
                            palette.getLightVibrantColor(domInt)
                        )
                        val mutInt = palette.getMutedColor(
                            palette.getDarkMutedColor(domInt)
                        )
                        ArtworkPalette(
                            dominant = Color(domInt),
                            vibrant = Color(vibInt),
                            muted = Color(mutInt)
                        )
                    }
                } else null
            } else null
        }.getOrNull()

        if (paletteResult != null) {
            artworkPaletteCache.put(imageUrl, paletteResult)
            extractedPalette = paletteResult
        } else {
            extractedPalette = defaultPalette
        }
    }

    val animatedDominant by animateColorAsState(
        targetValue = extractedPalette.dominant,
        animationSpec = tween(durationMillis = 450),
        label = "artwork_dominant"
    )
    val animatedVibrant by animateColorAsState(
        targetValue = extractedPalette.vibrant,
        animationSpec = tween(durationMillis = 450),
        label = "artwork_vibrant"
    )
    val animatedMuted by animateColorAsState(
        targetValue = extractedPalette.muted,
        animationSpec = tween(durationMillis = 450),
        label = "artwork_muted"
    )

    return ArtworkPalette(
        dominant = animatedDominant,
        vibrant = animatedVibrant,
        muted = animatedMuted
    )
}

@Composable
fun rememberDominantColor(context: Context, imageUrl: String?, defaultColor: Color): Color {
    return rememberArtworkPalette(
        context = context,
        imageUrl = imageUrl,
        defaultColor = defaultColor
    ).muted
}
