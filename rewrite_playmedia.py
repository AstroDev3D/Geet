import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

start_idx = content.find("private fun playMedia(track: Track) {")
end_marker = '            }\n        }\n    }'
end_idx = content.find(end_marker, start_idx) + len(end_marker)

new_playMedia = """private fun playMedia(track: Track) {
        crossfadeJob?.cancel()
        
        if (_controllerState.value != ControllerState.CONNECTED) {
            android.util.Log.e("GeetPlayback", "PLAY_FAILED Controller not connected")
            _isPlaying.value = false
            return
        }
        
        crossfadeJob = viewModelScope.launch {
            val controller = mediaController ?: return@launch
            
            // Fade out current track if playing
            if (controller.isPlaying) {
                if (_useCrossfade.value) {
                    for (i in 20 downTo 1) {
                        if (!kotlinx.coroutines.isActive) return@launch
                        controller.volume = (i / 20f)
                        delay(25) // 500ms fade out
                    }
                } else {
                    controller.stop()
                }
            }
            
            try {
                val uri = Uri.parse(track.localFilePath)
                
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
                }

                val mediaItem = MediaItem.fromUri(uri)
                
                controller.volume = 1f
                if (_useCrossfade.value) {
                    controller.volume = 0f
                }
                
                controller.setMediaItem(mediaItem)
                controller.setPlaybackParameters(PlaybackParameters(_playbackSpeed.value))
                controller.prepare()
                controller.play()
                android.util.Log.i("GeetPlayback", "PLAY_START uri=${track.localFilePath}")
                
                startProgressUpdater()
                
                // Fade in new track
                if (_useCrossfade.value) {
                    for (i in 1..20) {
                        if (!kotlinx.coroutines.isActive) return@launch
                        controller.volume = (i / 20f)
                        delay(25) // 500ms fade in
                    }
                    controller.volume = 1f
                }
            } catch (e: Exception) {
                android.util.Log.e("GeetPlayback", "PLAY_FAILED Exception during playback", e)
                controller.volume = 1f
                _isPlaying.value = false
                launch(kotlinx.coroutines.Dispatchers.Main) {
                    android.widget.Toast.makeText(getApplication(), "Failed to play track.", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }"""

content = content[:start_idx] + new_playMedia + content[end_idx:]

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
