import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

# We need to replace `fun addTracksFromUris` up to `Toast.makeText(appContext, "Failed to import tracks", Toast.LENGTH_SHORT).show()\n                }\n            }\n        }\n    }`

start_idx = content.find("fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean)")

if start_idx == -1:
    print("Could not find start index")
    exit(1)

end_marker = '            }\n        }\n    }'
end_idx = content.find(end_marker, start_idx) + len(end_marker)

if end_idx < len(end_marker):
    print("Could not find end index")
    exit(1)

new_func = """fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean) {
        val appContext = getApplication<android.app.Application>()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            var successCount = 0
            var failCount = 0
            var skipCount = 0

            for (uri in uris) {
                try {
                    // Prevent duplicate imports
                    val existing = repository.getTrackByUri(uri.toString())
                    if (existing != null) {
                        skipCount++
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
                        
                        successCount++
                    } else {
                        failCount++
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    failCount++
                }
            }
            
            // Show toast message about the result
            launch(kotlinx.coroutines.Dispatchers.Main) {
                val msgs = mutableListOf<String>()
                if (successCount > 0) msgs.add("$successCount imported")
                if (failCount > 0) msgs.add("$failCount failed")
                if (skipCount > 0) msgs.add("$skipCount skipped")
                
                val msg = if (msgs.isEmpty()) "No tracks imported" else msgs.joinToString(", ")
                Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }"""

new_content = content[:start_idx] + new_func + content[end_idx:]

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(new_content)
