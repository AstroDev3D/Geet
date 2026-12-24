import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    text = f.read()
    
# Let's fix extractMetadata -> extractFromFile
text = text.replace('extractMetadata(appContext, android.net.Uri.fromFile(localFile))', 'extractFromFile(appContext, localFile)')

# Let's check for missing brackets
# I will just rewrite the end of TrackViewModel.kt from "fun createPlaylistWithTracks"

idx = text.find('    fun createPlaylistWithTracks')
if idx != -1:
    text = text[:idx]
    
new_end = """
    fun createPlaylistWithTracks(name: String, uris: List<android.net.Uri>) {
        val appContext = getApplication<android.app.Application>()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            if (uris.isEmpty()) {
                val pId = repository.createPlaylist(name).toInt()
                return@launch
            }
            
            val playlistId = repository.createPlaylist(name).toInt()
            var firstArtworkUri: String? = null
            
            for (uri in uris) {
                if (!isActive) break
                val existing = repository.getTrackByUri(uri.toString())
                var trackId = existing?.id
                var coverUrl = existing?.coverUrl
                
                if (existing == null) {
                    val localFile = com.example.util.AudioFileStorage.copyFromUri(appContext, uri)
                    if (localFile != null) {
                        val metadata = com.example.util.AudioMetadataExtractor.extractFromFile(appContext, localFile)
                        val track = com.example.data.Track(
                            title = metadata.title ?: "Unknown Title",
                            artist = metadata.artist ?: "Unknown Artist",
                            album = metadata.album ?: "Unknown Album",
                            coverUrl = if (metadata.coverPath != null) "file://${metadata.coverPath}" else "",
                            localFilePath = localFile.absolutePath,
                            sourceUri = uri.toString(),
                            durationMs = metadata.durationMs,
                            mimeType = metadata.mimeType,
                            codec = metadata.codec,
                            sampleRate = metadata.sampleRate,
                            bitrate = metadata.bitrate,
                            bitDepth = metadata.bitDepth,
                            channelCount = metadata.channelCount
                        )
                        trackId = repository.insertTrack(track).toInt()
                        coverUrl = track.coverUrl
                    }
                }
                
                if (trackId != null) {
                    try {
                        repository.addTrackToPlaylist(playlistId, trackId)
                    } catch (e: Exception) {}
                    
                    if (firstArtworkUri == null && !coverUrl.isNullOrEmpty()) {
                        firstArtworkUri = coverUrl
                    }
                }
            }
            
            if (firstArtworkUri != null) {
                repository.updatePlaylistArtwork(playlistId, firstArtworkUri)
            }
        }
    }
}

class TrackViewModelFactory(
    private val application: android.app.Application,
    private val repository: com.example.data.TrackRepository
) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TrackViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TrackViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
"""

text = text.rstrip()
if text.endswith('}'):
    text = text[:-1].rstrip() + '\n' + new_end
else:
    text = text + '\n' + new_end

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(text)
