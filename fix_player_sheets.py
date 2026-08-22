filepath = 'app/src/main/java/com/example/ui/PlayerSheets.kt'
with open(filepath, 'r') as f:
    content = f.read()

old_block = """                        AsyncImage(
                            model = track.coverUrl.let { if (it.startsWith("file://")) java.io.File(it.removePrefix("file://")) else it.ifEmpty { null } },
                            contentDescription = null,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2A2A2A)),
                            contentScale = ContentScale.Crop,
                    fallback = rememberVectorPainter(Icons.Default.MusicNote),
                    error = rememberVectorPainter(Icons.Default.MusicNote)
                        )"""

new_block = """                        TrackCover(
                            coverUrl = track.coverUrl,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                        )"""

content = content.replace(old_block, new_block)
with open(filepath, 'w') as f:
    f.write(content)
