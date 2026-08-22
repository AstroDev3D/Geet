import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

target = """                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        android.util.Log.e("GeetPlayback", "PLAYER_ERROR code=${error.errorCode} name=${error.errorCodeName} message=${error.message}")
                        _isPlaying.value = false
                        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                            android.widget.Toast.makeText(getApplication(), "Playback error: ${error.message}", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }"""

replacement = """                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        android.util.Log.e("GeetPlayback", "PLAYER_ERROR code=${error.errorCode} name=${error.errorCodeName} message=${error.message}")
                        _isPlaying.value = false
                        
                        // Automatically skip to next track if file is missing/unreadable to prevent being stuck
                        if (error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND) {
                            playNext()
                        }
                        
                        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                            val msg = if (error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND) "Skipping unreadable track" else "Playback error: ${error.message}"
                            android.widget.Toast.makeText(getApplication(), msg, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }"""

content = content.replace(target, replacement)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
