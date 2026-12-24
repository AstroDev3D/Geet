import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# Force standard string matching to repair the missing closing braces
text = text.replace("androidx.media3.session.MediaController.releaseFuture(it)\n    fun createPlaylistWithTracks", "androidx.media3.session.MediaController.releaseFuture(it)\n        }\n    }\n\n    fun createPlaylistWithTracks")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
