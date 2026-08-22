package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.io.File

@Composable
fun TrackCover(
    coverUrl: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val model = coverUrl?.ifEmpty { null }?.let {
        if (it.startsWith("file://")) File(it.removePrefix("file://")) else it
    }
    
    Box(
        modifier = modifier.background(Color(0xFF2A2A2A)),
        contentAlignment = Alignment.Center
    ) {
        // Fallback Icon underneath
        Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = null,
            tint = Color.Gray
        )
        
        // Image over it (if it loads successfully, it covers the icon)
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}
