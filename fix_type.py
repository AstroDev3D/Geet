import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

content = content.replace("fun updateTrackLyrics(trackId: Long, lyrics: String) {", "fun updateTrackLyrics(trackId: Int, lyrics: String) {")
content = content.replace("repository.updateTrack(updated)", "repository.updateLyrics(trackId, lyrics)")

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
