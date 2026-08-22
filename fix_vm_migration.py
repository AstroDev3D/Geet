import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

migration_code = """        _controllerState.value = ControllerState.CONNECTING

        viewModelScope.launch {
            repository.allTracks.collect { tracksList ->
                for (track in tracksList) {
                    if (track.coverUrl.isEmpty()) {
                        val file = java.io.File(track.localFilePath)
                        if (file.exists()) {
                            val metadata = com.example.util.AudioMetadataExtractor.extractFromFile(getApplication(), file)
                            if (!metadata.coverPath.isNullOrEmpty()) {
                                repository.updateCoverUrl(track.id, metadata.coverPath)
                            }
                        }
                    }
                }
            }
        }
"""

content = content.replace("        _controllerState.value = ControllerState.CONNECTING", migration_code)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)

