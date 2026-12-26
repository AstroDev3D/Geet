package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import java.io.File

@Composable
fun TrackCover(
    coverUrl: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val context = LocalContext.current
    val cleanUrl = coverUrl?.ifEmpty { null }
    val model = remember(cleanUrl) {
        cleanUrl?.let { if (it.startsWith("file://")) File(it.removePrefix("file://")) else it }
    }
    val request = remember(model, context) {
        model?.let {
            ImageRequest.Builder(context)
                .data(it)
                .memoryCacheKey(cleanUrl)
                .diskCacheKey(cleanUrl)
                .placeholderMemoryCacheKey(cleanUrl)
                .crossfade(false)
                .build()
        }
    }
    var loadFailed by remember(cleanUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier.background(Color(0xFF1F1F24)),
        contentAlignment = Alignment.Center
    ) {
        if (cleanUrl == null || loadFailed) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = Color.Gray
            )
        }

        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onState = { state ->
                    loadFailed = state is AsyncImagePainter.State.Error
                },
            )
        }
    }
}
