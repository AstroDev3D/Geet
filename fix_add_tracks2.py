import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

target = """val track = com.example.data.Track(
                            uri = uri.toString(),
                            filePath = localFile.absolutePath,
                            title = metadata.title,
                            artist = metadata.artist,
                            album = metadata.album,
                            genre = metadata.genre,
                            durationMs = metadata.durationMs,
                            isPodcast = isPodcast,
                            coverUrl = null
                        )"""

replacement = """val track = com.example.data.Track(
                            sourceUri = uri.toString(),
                            localFilePath = localFile.absolutePath,
                            title = metadata.title,
                            artist = metadata.artist,
                            album = metadata.album,
                            genre = metadata.genre,
                            durationMs = metadata.durationMs,
                            isPodcast = isPodcast,
                            coverUrl = ""
                        )"""

content = content.replace(target, replacement)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
