with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

import re
text = re.sub(r'mediaControllerFuture\?\.let \{\s*androidx\.media3\.session\.MediaController\.releaseFuture\(it\)\s*fun createPlaylistWithTracks', 'mediaControllerFuture?.let { \n            androidx.media3.session.MediaController.releaseFuture(it)\n        }\n    }\n\n    fun createPlaylistWithTracks', text, flags=re.MULTILINE)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
