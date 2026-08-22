import os

path = "app/src/main/java/com/example/ui/TrackViewModel.kt"
with open(path, "r") as f:
    content = f.read()

new_methods = """
    fun updatePlaylistArtwork(playlistId: Int, artworkUri: String) {
        viewModelScope.launch {
            repository.updatePlaylistArtwork(playlistId, artworkUri)
        }
    }
"""

content = content.replace("fun renamePlaylist(playlistId: Int, newName: String) {\n        viewModelScope.launch {\n            repository.renamePlaylist(playlistId, newName)\n        }\n    }", "fun renamePlaylist(playlistId: Int, newName: String) {\n        viewModelScope.launch {\n            repository.renamePlaylist(playlistId, newName)\n        }\n    }\n" + new_methods)

with open(path, "w") as f:
    f.write(content)
