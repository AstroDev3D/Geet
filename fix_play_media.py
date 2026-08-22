import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

# Replace the URI checking inside playMedia
old_play_media_start = """                val uri = Uri.parse(track.localFilePath)
                
                // Validate URI before playing
                try {
                    val appContext = getApplication<android.app.Application>()
                    appContext.contentResolver.openFileDescriptor(uri, "r")?.close()
                } catch (e: Exception) {
                    android.util.Log.e("GeetPlayback", "PLAY_FAILED Cannot access file", e)
                    // Stop playback, inform UI
                    controller.stop()
                    _isPlaying.value = false
                    launch(kotlinx.coroutines.Dispatchers.Main) {
                        android.widget.Toast.makeText(getApplication(), "This audio file is no longer available.", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }"""

new_play_media_start = """                val file = java.io.File(track.localFilePath)
                if (!file.exists()) {
                    android.util.Log.e("GeetPlayback", "PLAY_FAILED File not found: ${track.localFilePath}")
                    controller.stop()
                    _isPlaying.value = false
                    // Update state to handle missing file
                    return@launch
                }
                val uri = android.net.Uri.fromFile(file)"""

content = content.replace(old_play_media_start, new_play_media_start)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
