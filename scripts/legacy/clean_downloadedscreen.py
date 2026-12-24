import re
with open("app/src/main/java/com/example/ui/DownloadedScreen.kt", "r") as f:
    text = f.read()

text = re.sub(r'    showAddToPlaylistTrack\?\.let \{ safeTrack ->\n        if \(trackViewModel != null\) \{\n            AddToPlaylistDialog\(\n                track = safeTrack,\n                trackViewModel = trackViewModel,\n                onDismissRequest = \{ showAddToPlaylistTrack = null \}\n            \)\n        \}\n    \}', '', text)

with open("app/src/main/java/com/example/ui/DownloadedScreen.kt", "w") as f:
    f.write(text)
