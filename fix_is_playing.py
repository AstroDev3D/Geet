import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

# Fix playTrack
old_play_track = """    fun playTrack(track: Track) {
        _currentTrack.value = track
        _isPlaying.value = true
        _progress.value = 0f"""

new_play_track = """    fun playTrack(track: Track) {
        _currentTrack.value = track
        _progress.value = 0f"""

content = content.replace(old_play_track, new_play_track)

# Fix playMedia error state where it manually set _isPlaying = false
# Wait, let's just make sure we only removed _isPlaying = true where it shouldn't be.
# It's fine if we manually set _isPlaying = false when there's an error.

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
