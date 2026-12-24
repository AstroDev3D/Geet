import re

with open("app/src/main/java/com/example/ui/DownloadedScreen.kt", "r") as f:
    text = f.read()

# Move sortedTracks up
sorted_tracks_block = """    val sortedTracks = remember(filteredTracks, sortMode) {
        filteredTracks.sortedByMode(sortMode)
    }"""
text = text.replace(sorted_tracks_block, "")

text = text.replace("    val firstTrackCover = filteredTracks.firstOrNull()?.coverUrl", f"""{sorted_tracks_block}
    val firstTrackCover = sortedTracks.firstOrNull()?.coverUrl""")

# Replace filteredTracks with sortedTracks in the playback buttons
text = text.replace("trackViewModel.setQueue(filteredTracks)", "trackViewModel.setQueue(sortedTracks)")
text = text.replace("if (filteredTracks.isNotEmpty()) {\n                                    trackViewModel.playTrack(filteredTracks.random())", "if (sortedTracks.isNotEmpty()) {\n                                    trackViewModel.playTrack(sortedTracks.random())")
text = text.replace("if (filteredTracks.isNotEmpty()) {\n                                    trackViewModel.setQueue(sortedTracks)\n                                    trackViewModel.playTrack(filteredTracks.first())", "if (sortedTracks.isNotEmpty()) {\n                                    trackViewModel.setQueue(sortedTracks)\n                                    trackViewModel.playTrack(sortedTracks.first())")

# Remove 3 dot button
three_dot = """                        Spacer(modifier = Modifier.width(16.dp))
                        
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(controlBgColor)
                                .clickable { },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More Options", tint = primaryTextColor)
                        }"""
text = text.replace(three_dot, "")

with open("app/src/main/java/com/example/ui/DownloadedScreen.kt", "w") as f:
    f.write(text)

