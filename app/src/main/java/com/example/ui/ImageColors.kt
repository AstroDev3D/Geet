package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult

@Composable
fun rememberDominantColor(context: Context, imageUrl: String?, defaultColor: Color): Color {
    val dominantColor = remember { mutableStateOf(defaultColor) }

    LaunchedEffect(imageUrl) {
        if (imageUrl != null) {
            
            val dataObj = if (imageUrl.startsWith("file://")) java.io.File(imageUrl.removePrefix("file://")) else imageUrl
            val request = ImageRequest.Builder(context)
                .data(dataObj)

                .allowHardware(false)
                .build()
            
            val result = ImageLoader(context).execute(request)
            if (result is SuccessResult) {
                val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    val palette = Palette.from(bitmap).generate()
                    // Try to get vibrant or muted colors
                    val colorInt = palette.getMutedColor(
                        palette.getDominantColor(defaultColor.hashCode())
                    )
                    dominantColor.value = Color(colorInt)
                }
            }
        }
    }

    return dominantColor.value
}
