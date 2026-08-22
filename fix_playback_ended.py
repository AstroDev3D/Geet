import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

old_state = """                    override fun onPlaybackStateChanged(state: Int) {
                        if (state == Player.STATE_ENDED) {
                            playNext()
                        }
                    }"""

new_state = """                    override fun onPlaybackStateChanged(state: Int) {
                        if (state == Player.STATE_ENDED && _isPlaying.value) {
                            // Prevent recursive calls by checking _isPlaying and only processing if it was playing
                            playNext()
                        }
                    }"""

content = content.replace(old_state, new_state)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
