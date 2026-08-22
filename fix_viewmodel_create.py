import re

path = "app/src/main/java/com/example/ui/TrackViewModel.kt"
with open(path, "r") as f:
    content = f.read()

content = content.replace("fun createPlaylist(name: String) {\n        viewModelScope.launch {\n            repository.createPlaylist(name)\n        }\n    }", "fun createPlaylist(name: String, artworkUri: String? = null) {\n        viewModelScope.launch {\n            val id = repository.createPlaylist(name)\n            if (artworkUri != null) {\n                repository.updatePlaylistArtwork(id.toInt(), artworkUri)\n            }\n        }\n    }")

with open(path, "w") as f:
    f.write(content)
