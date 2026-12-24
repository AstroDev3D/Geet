import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# It's inside onCleared() because I injected it right after the mediaControllerFuture release... No, the previous script injected it in `fun createPlaylist(name: String)` but wait... I never ran my script on TrackViewModel, I ran `fix_tvm_playlists.py` which did:
# `text.replace("fun createPlaylist(name: String) {", replacement + "\n    fun createPlaylist(name: String) {")`
# Oh wait, this looks like it accidentally replaced something else. Wait, where is `} }` closing `onCleared`?

fix_str = """
        mediaControllerFuture?.let { 
            androidx.media3.session.MediaController.releaseFuture(it)
    fun createPlaylistWithTracks(name: String, uris: List<android.net.Uri>) {"""

correct_str = """
        mediaControllerFuture?.let { 
            androidx.media3.session.MediaController.releaseFuture(it)
        }
    }
    fun createPlaylistWithTracks(name: String, uris: List<android.net.Uri>) {"""

text = text.replace(fix_str, correct_str)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)

