import re

filepath = 'app/src/main/java/com/example/ui/PlayerScreen.kt'
with open(filepath, 'r') as f:
    content = f.read()

# The messed up part is:
#                                 TrackCover(
#                     coverUrl = currentTrack?.coverUrl,
#                     contentDescription = "Album Art",
#                     modifier = Modifier.fillMaxSize()
#                 )) java.io.File(it.removePrefix("file://")) else it.ifEmpty { null } },
#                     contentDescription = "Album Art",
#                     modifier = Modifier.fillMaxSize(),
#                     contentScale = ContentScale.Crop,
#                     fallback = rememberVectorPainter(Icons.Default.MusicNote),
#                     error = rememberVectorPainter(Icons.Default.MusicNote)
#                 )

messed_up = """                                TrackCover(
                    coverUrl = currentTrack?.coverUrl,
                    contentDescription = "Album Art",
                    modifier = Modifier.fillMaxSize()
                )) java.io.File(it.removePrefix("file://")) else it.ifEmpty { null } },
                    contentDescription = "Album Art",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    fallback = rememberVectorPainter(Icons.Default.MusicNote),
                    error = rememberVectorPainter(Icons.Default.MusicNote)
                )"""

correct = """                TrackCover(
                    coverUrl = currentTrack?.coverUrl,
                    contentDescription = "Album Art",
                    modifier = Modifier.fillMaxSize()
                )"""

content = content.replace(messed_up, correct)

with open(filepath, 'w') as f:
    f.write(content)
