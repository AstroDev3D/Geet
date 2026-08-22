import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

# I need to replace the call to extract.
# Right now it does:
# val track = com.example.util.AudioMetadataExtractor.extract(
#     localFile.absolutePath,
#     uri.toString(),
#     displayName,
#     isPodcast
# )

replacement = """val metadata = com.example.util.AudioMetadataExtractor.extractFromFile(localFile)
                        val track = com.example.data.Track(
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

# I'll use regex to find the extract call and replace it.
pattern = r"val track = com\.example\.util\.AudioMetadataExtractor\.extract\(\s*localFile\.absolutePath,\s*uri\.toString\(\),\s*displayName,\s*isPodcast\s*\)"
new_content = re.sub(pattern, replacement, content)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(new_content)
