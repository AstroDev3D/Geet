import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

# Add ImportState at the top
import_state_code = """
sealed interface ImportState {
    data object Idle : ImportState
    data class Importing(val completed: Int, val total: Int) : ImportState
    data class Completed(val imported: Int, val skipped: Int, val failed: Int) : ImportState
    data class Failed(val message: String) : ImportState
}
"""

if "sealed interface ImportState" not in content:
    content = content.replace("class TrackViewModel(", import_state_code + "\nclass TrackViewModel(")

# Add _importState
import_state_flow = """
    private val _importState = kotlinx.coroutines.flow.MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: kotlinx.coroutines.flow.StateFlow<ImportState> = _importState
"""

if "_importState" not in content:
    content = content.replace("private val _controllerState", import_state_flow + "\n    private val _controllerState")

# Replace addTracksFromUris completely
pattern = re.compile(r"fun addTracksFromUris\(context: Context, uris: List<Uri>, isPodcast: Boolean\) \{.*?(?=override fun onCleared)", re.DOTALL)

new_add_tracks = """fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean) {
        if (uris.isEmpty()) return
        _importState.value = ImportState.Importing(0, uris.size)
        val appContext = getApplication<android.app.Application>()
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            var imported = 0
            var skipped = 0
            var failed = 0
            
            for (uri in uris) {
                if (!isActive) break // Safe cancellation
                try {
                    // Prevent duplicate imports based on original URI
                    val existing = repository.getTrackByUri(uri.toString())
                    if (existing != null) {
                        skipped++
                        _importState.value = ImportState.Importing(imported + skipped + failed, uris.size)
                        continue
                    }
                    
                    // Copy to private storage
                    val localFile = com.example.util.AudioFileStorage.copyFromUri(appContext, uri)
                    if (localFile != null) {
                        // Extract metadata locally
                        var displayName = "Unknown Audio"
                        appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                                if (index != -1) displayName = cursor.getString(index)?.substringBeforeLast('.') ?: displayName
                            }
                        }
                        
                        val track = com.example.util.AudioMetadataExtractor.extract(
                            localFile.absolutePath,
                            uri.toString(),
                            displayName,
                            isPodcast
                        )
                        
                        val insertedId = repository.insertTrack(track)
                        if (insertedId > 0) {
                            imported++
                            val recentlyAdded = playlists.value.firstOrNull { it.name == "Recently Added" }
                            if (recentlyAdded != null) {
                                try {
                                    repository.addTrackToPlaylist(recentlyAdded.id, insertedId.toInt())
                                } catch (e: Exception) {
                                    // Ignore playlist cross-ref error
                                }
                            }
                        } else {
                            // Insert failed or ignored
                            com.example.util.AudioFileStorage.deleteImportedFile(localFile.absolutePath)
                            failed++
                        }
                    } else {
                        failed++
                    }
                } catch (e: Exception) {
                    android.util.Log.e("GeetImport", "Import failed for $uri", e)
                    failed++
                }
                _importState.value = ImportState.Importing(imported + skipped + failed, uris.size)
            }
            
            _importState.value = ImportState.Completed(imported, skipped, failed)
            delay(3000)
            if (_importState.value is ImportState.Completed) {
                _importState.value = ImportState.Idle
            }
        }
    }
    
    fun dismissImportState() {
        _importState.value = ImportState.Idle
    }
    
    """
    
content = pattern.sub(new_add_tracks, content)

# Remove unused imports
content = content.replace("import android.media.MediaExtractor\\n", "")
content = content.replace("import android.media.MediaFormat\\n", "")
content = content.replace("import android.media.MediaMetadataRetriever\\n", "")
content = content.replace("import android.widget.Toast\\n", "")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
