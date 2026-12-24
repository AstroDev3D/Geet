with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "r") as f:
    text = f.read()

text = text.replace("positionMs = positionMs", "")
text = text.replace("QueueView(\n                                queueListState = queueListState,\n                                trackViewModel = trackViewModel,\n                                currentTrack = currentTrack\n                            )", "QueueView(queueListState = queueListState, trackViewModel = trackViewModel, currentTrack = currentTrack)")
text = text.replace("LyricsView(\n                                lyricsListState = lyricsListState,\n                                trackViewModel = trackViewModel,\n                                currentTrack = currentTrack,\n                                \n                            )", "LyricsView(lyricsListState = lyricsListState, trackViewModel = trackViewModel, currentTrack = currentTrack)")


with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "w") as f:
    f.write(text)

