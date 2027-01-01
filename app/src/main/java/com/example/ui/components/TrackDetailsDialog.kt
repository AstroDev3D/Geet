package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Track

@Composable
fun TrackDetailsDialog(track: Track, onDismiss: () -> Unit) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialTrackDetailsDialog(track = track, onDismiss = onDismiss)
        return
    }
    val totalSecs = (track.durationMs / 1000L).coerceAtLeast(0L)
    val durationFormatted = if (totalSecs >= 3600L) {
        String.format(java.util.Locale.ROOT, "%d:%02d:%02d", totalSecs / 3600L, (totalSecs % 3600L) / 60L, totalSecs % 60L)
    } else {
        String.format(java.util.Locale.ROOT, "%d:%02d", totalSecs / 60L, totalSecs % 60L)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(
            if (com.example.ui.theme.isMaterialAppearance) com.example.ui.theme.MaterialTokens.radiusSheet else 24.dp
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Track Details",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DetailLine("Title", track.title)
                DetailLine("Artist", track.artist)
                DetailLine("Album", track.album)
                DetailLine("Genre", track.genre)
                DetailLine("Duration", durationFormatted)
                DetailLine("Format", track.codec ?: track.mimeType ?: "Unknown")
                DetailLine("Bitrate", track.bitrate?.let { "$it kbps" } ?: "Unknown")
                DetailLine("Sample Rate", track.sampleRate?.let { "$it Hz" } ?: "Unknown")
                DetailLine("Channels", track.channelCount?.toString() ?: "Unknown")
                DetailLine("Bit Depth", track.bitDepth?.let { "$it-bit" } ?: "Unknown")
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "File: ${track.localFilePath}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Text(
        text = "$label: $value",
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 14.sp
    )
}
