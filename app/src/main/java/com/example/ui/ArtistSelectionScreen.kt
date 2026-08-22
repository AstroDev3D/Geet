package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/*
 * NOTE: The original artist selection screen implementation has been commented out per user request.
 *
 * data class Artist(val name: String, val imageUrl: String)
 *
 * val dummyArtists = listOf(...)
 *
 * @Composable
 * fun ArtistSelectionScreenOriginal(onNavigateNext: () -> Unit, onNavigateBack: () -> Unit) {
 *     Column(
 *         modifier = Modifier
 *             .fillMaxSize()
 *             .background(MaterialTheme.colorScheme.background)
 *             .padding(horizontal = 24.dp)
 *     ) {
 *         // Header, grid selection of artists...
 *     }
 * }
 */

@Composable
fun ArtistSelectionScreen(onNavigateNext: () -> Unit, onNavigateBack: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Artist Selection",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

