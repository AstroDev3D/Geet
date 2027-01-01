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
    contentDescription: String? = null,
    onLoadFailed: ((Boolean) -> Unit)? = null,
) {
    val context = LocalContext.current
    val cleanUrl = coverUrl?.trim()?.ifEmpty { null }
    val modelAndKey = remember(cleanUrl) {
        cleanUrl?.let { raw ->
            when {
                raw.startsWith("file://") -> {
                    val decodedPath = runCatching { android.net.Uri.parse(raw).path }.getOrNull()
                        ?: raw.removePrefix("file://")
                    val file = File(decodedPath)
                    file to file.absolutePath
                }
                raw.startsWith("/") -> {
                    val file = File(raw)
                    file to file.absolutePath
                }
                else -> raw to raw
            }
        }
    }
    val model = modelAndKey?.first
    val cacheKey = modelAndKey?.second
    val request = remember(model, cacheKey, context) {
        model?.let {
            ImageRequest.Builder(context)
                .data(it)
                .memoryCacheKey(cacheKey)
                .diskCacheKey(cacheKey)
                .placeholderMemoryCacheKey(cacheKey)
                .crossfade(false)
                .build()
        }
    }
    var loadFailed by remember(cleanUrl, cacheKey) { mutableStateOf(false) }

    Box(
        modifier = modifier.background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        if (cleanUrl == null || loadFailed) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (request != null) {
            androidx.compose.runtime.key(cleanUrl, cacheKey) {
                AsyncImage(
                    model = request,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onState = { state ->
                        val failed = state is AsyncImagePainter.State.Error
                        if (failed != loadFailed) {
                            loadFailed = failed
                            onLoadFailed?.invoke(failed)
                        }
                    },
                )
            }
        }
    }
}
