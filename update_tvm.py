import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    text = f.read()

# Find the start of createPlaylistWithTracks
start_idx = text.find('    fun createPlaylistWithTracks')
if start_idx != -1:
    text = text[:start_idx]

if not text.strip().endswith('}'):
    text = text.rstrip() + '\n}'

new_methods = """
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
                        val metadata = com.example.util.AudioMetadataExtractor.extractMetadata(appContext, android.net.Uri.fromFile(localFile))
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
"""

text = text[:text.rfind('}')] + new_methods

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(text)

