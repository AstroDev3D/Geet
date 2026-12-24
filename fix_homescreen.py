import re
with open("app/src/main/java/com/example/ui/HomeScreen.kt", "r") as f:
    text = f.read()

target = """        if (queue.isNotEmpty()) {"""

replacement = """        val pinnedTracks by trackViewModel.pinnedTracks.collectAsStateWithLifecycle(initialValue = emptyList())
        if (pinnedTracks.isNotEmpty()) {
            item {
                Text(
                    text = "Speed Dial",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(pinnedTracks) { track ->
                        TrackCard(track = track, onClick = { trackViewModel.playTrack(track) })
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
        
        if (queue.isNotEmpty()) {"""

text = text.replace(target, replacement)

with open("app/src/main/java/com/example/ui/HomeScreen.kt", "w") as f:
    f.write(text)
