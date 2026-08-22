import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

start_idx = content.find("private fun playMedia(track: Track) {")
if start_idx == -1:
    print("Could not find start index")
    exit(1)

end_marker = '            }\n        }\n    }'
end_idx = content.find(end_marker, start_idx) + len(end_marker)

new_func = """private fun playMedia(track: Track) {
        crossfadeJob?.cancel()
        crossfadeJob = viewModelScope.launch {
            val controller = mediaController
            if (controller != null) {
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
                        e.printStackTrace()
                        // Stop playback, inform UI
                        controller.stop()
                        _isPlaying.value = false
                        launch(kotlinx.coroutines.Dispatchers.Main) {
                            android.widget.Toast.makeText(getApplication(), "This audio file is no longer available.", android.widget.Toast.LENGTH_SHORT).show()
                        }
                        return@launch
                    }

                    val mediaItem = MediaItem.fromUri(uri)
                    
                    controller.volume = 0f
                    controller.setMediaItem(mediaItem)
                    controller.setPlaybackParameters(PlaybackParameters(_playbackSpeed.value))
                    controller.prepare()
                    controller.play()
                    
                    startProgressUpdater()
                    
                    // Fade in new track
                    if (_useCrossfade.value) {
                        for (i in 1..20) {
                            if (!kotlinx.coroutines.isActive) return@launch
                            controller.volume = (i / 20f)
                            delay(25) // 500ms fade in
                        }
                    }
                    controller.volume = 1f
                } catch (e: Exception) {
                    e.printStackTrace()
                    controller.volume = 1f
                }
            }
        }
    }"""

new_content = content[:start_idx] + new_func + content[end_idx:]

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(new_content)
