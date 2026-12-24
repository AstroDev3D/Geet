import re

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "r") as f:
    text = f.read()

# I used TrackRow but it doesn't exist. I need to change it back to the original Row format for a track item.
track_row = """
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { trackViewModel.playTrack(track) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = track.coverUrl,
                            contentDescription = "Cover",
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, fontWeight = FontWeight.Bold, color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
                            Text(track.artist, color = Color.Gray, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.DragHandle, contentDescription = "Reorder", tint = Color.Gray)
                    }
"""

text = re.sub(r'TrackRow\(\s*track = track,\s*onClick = \{ trackViewModel\.playTrack\(track\) \},\s*isCurrentlyPlaying = isCurrent,\s*modifier = Modifier\.background\(Color\.Transparent\)\s*\)', track_row, text, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "w") as f:
    f.write(text)

