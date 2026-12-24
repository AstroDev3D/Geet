with open("app/src/main/java/com/example/ui/PlayerViews.kt", "r") as f:
    text = f.read()

text = text.replace("fun LyricsView(lyricsListState: LazyListState, trackViewModel: TrackViewModel, currentTrack: Track?, positionMs: Long) {", "fun LyricsView(lyricsListState: LazyListState, trackViewModel: TrackViewModel, currentTrack: Track?) {\n    val positionMs by trackViewModel.playbackPositionMs.collectAsStateWithLifecycle(initialValue = 0L)")

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "w") as f:
    f.write(text)
