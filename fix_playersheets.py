import re
with open("app/src/main/java/com/example/ui/PlayerSheets.kt", "r") as f:
    text = f.read()

target = """            if (showDetails && currentTrack != null) {
                AlertDialog(
                    onDismissRequest = { showDetails = false },
                    containerColor = Color(0xFF2A2A2A),
                    title = { Text("Track Details", color = Color.White) },
                    text = {
                        Column {
                            Text("Title: ${currentTrack.title}", color = Color.White)
                            Text("Artist: ${currentTrack.artist}", color = Color.White)
                            Text("Album: ${currentTrack.album}", color = Color.White)
                            Text("Duration: ${currentTrack.durationMs / 1000}s", color = Color.White)
                            Text("Format: ${currentTrack.codec ?: currentTrack.mimeType}", color = Color.White)
                            Text("Bitrate: ${currentTrack.bitrate?.let { it.toString() + " kbps" } ?: "Unknown"}", color = Color.White)
                            Text("Sample Rate: ${currentTrack.sampleRate?.let { it.toString() + " Hz" } ?: "Unknown"}", color = Color.White)
                            Text("Channels: ${currentTrack.channelCount ?: "Unknown"}", color = Color.White)
                            Text("Bit Depth: ${currentTrack.bitDepth?.let { it.toString() + "-bit" } ?: "Unknown"}", color = Color.White)
                            Text("Location: ${currentTrack.localFilePath}", color = Color.Gray, fontSize = 12.sp)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showDetails = false }) {
                            Text("Close", color = Color.Gray)
                        }
                    }
                )
            }"""

replacement = """            if (showDetails && currentTrack != null) {
                com.example.ui.components.TrackDetailsDialog(track = currentTrack, onDismiss = { showDetails = false })
            }"""

text = text.replace(target, replacement)

with open("app/src/main/java/com/example/ui/PlayerSheets.kt", "w") as f:
    f.write(text)
