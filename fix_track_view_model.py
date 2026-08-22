import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

# Replace the newTrack logic
old_logic = """                    if (successCount == 0 && _currentTrack.value == null) {
                        val newTrack = repository.getAllTracksFlow().value.find { it.id == insertedId.toInt() }
                        if (newTrack != null) playTrack(newTrack)
                    }"""
new_logic = """                    if (successCount == 0 && _currentTrack.value == null) {
                        val newTrack = Track(
                            id = insertedId.toInt(),
                            title = finalTitle,
                            artist = artist,
                            coverUrl = finalCoverUrl,
                            localFilePath = uri.toString(),
                            durationMs = durationMs,
                            lyrics = embeddedLyrics,
                            isPodcast = isPodcast,
                            album = album,
                            genre = genre,
                            mimeType = mimeType,
                            codec = codec,
                            sampleRate = sampleRate,
                            bitrate = bitrate?.div(1000), // convert to kbps
                            bitDepth = bitDepth
                        )
                        playTrack(newTrack)
                    }"""
content = content.replace(old_logic, new_logic)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
