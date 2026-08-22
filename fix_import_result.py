with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

import_result_code = """
    data class ImportResult(
        val uri: android.net.Uri,
        val success: Boolean,
        val trackId: Long? = null,
        val skipped: Boolean = false,
        val error: String? = null
    )
"""

content = content.replace("class TrackViewModel(", import_result_code + "\nclass TrackViewModel(")

new_addTracks = """fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean) {
        val appContext = getApplication<android.app.Application>()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val results = mutableListOf<ImportResult>()

            for (uri in uris) {
                try {
                    // Prevent duplicate imports
                    val existing = repository.getTrackByUri(uri.toString())
                    if (existing != null) {
                        results.add(ImportResult(uri, success = false, skipped = true, error = "Already exists"))
                        continue
                    }

                    val track = com.example.util.AudioMetadataExtractor.extract(appContext, uri, isPodcast)
                    if (track != null) {
                        val insertedId = repository.insertTrack(track)
                        
                        // Add to Recently Added playlist
                        val recentlyAdded = playlists.value.firstOrNull { it.name == "Recently Added" }
                        if (recentlyAdded != null) {
                            repository.addTrackToPlaylist(recentlyAdded.id, insertedId.toInt())
                        }
                        
                        results.add(ImportResult(uri, success = true, trackId = insertedId))
                    } else {
                        results.add(ImportResult(uri, success = false, error = "Metadata extraction failed"))
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    results.add(ImportResult(uri, success = false, error = e.message))
                }
            }
            
            // Show toast message about the result
            launch(kotlinx.coroutines.Dispatchers.Main) {
                val successCount = results.count { it.success }
                val skipCount = results.count { it.skipped }
                val failCount = results.count { !it.success && !it.skipped }
                
                val msgs = mutableListOf<String>()
                if (successCount > 0) msgs.add("$successCount imported")
                if (failCount > 0) msgs.add("$failCount failed")
                if (skipCount > 0) msgs.add("$skipCount skipped")
                
                val msg = if (msgs.isEmpty()) "No tracks imported" else msgs.joinToString(", ")
                android.widget.Toast.makeText(appContext, msg, android.widget.Toast.LENGTH_SHORT).show()
                
                // Detailed logging
                for (res in results) {
                    if (res.success) {
                        android.util.Log.i("TrackViewModel", "Imported ${res.uri} -> ID ${res.trackId}")
                    } else if (res.skipped) {
                        android.util.Log.i("TrackViewModel", "Skipped ${res.uri}: ${res.error}")
                    } else {
                        android.util.Log.e("TrackViewModel", "Failed ${res.uri}: ${res.error}")
                    }
                }
            }
        }
    }"""

import re
# Regex to match the old addTracksFromUris
start_idx = content.find("fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean)")
end_marker = '            }\n        }\n    }'
end_idx = content.find(end_marker, start_idx) + len(end_marker)

content = content[:start_idx] + new_addTracks + content[end_idx:]

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
