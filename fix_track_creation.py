import re

path = "app/src/main/java/com/example/ui/TrackViewModel.kt"
with open(path, "r") as f:
    content = f.read()

old_track_creation = """                        val track = com.example.data.Track(
                            sourceUri = uri.toString(),
                            localFilePath = localFile.absolutePath,
                            title = metadata.title,
                            artist = metadata.artist,
                            album = metadata.album,
                            genre = metadata.genre,
                            durationMs = metadata.durationMs,
                            isPodcast = isPodcast,
                            coverUrl = metadata.coverPath?.let { "file://$it" } ?: ""
                        )"""

new_track_creation = """                        val track = com.example.data.Track(
                            sourceUri = uri.toString(),
                            localFilePath = localFile.absolutePath,
                            title = metadata.title,
                            artist = metadata.artist,
                            album = metadata.album,
                            genre = metadata.genre,
                            durationMs = metadata.durationMs,
                            isPodcast = isPodcast,
                            coverUrl = metadata.coverPath?.let { "file://$it" } ?: "",
                            codec = metadata.codec,
                            mimeType = metadata.mimeType,
                            bitrate = metadata.bitrate,
                            sampleRate = metadata.sampleRate,
                            channelCount = metadata.channelCount,
                            bitDepth = metadata.bitDepth,
                            lyrics = metadata.lyrics
                        )"""
content = content.replace(old_track_creation, new_track_creation)

with open(path, "w") as f:
    f.write(content)
