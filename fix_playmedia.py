import os

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

old_code = """        crossfadeJob = viewModelScope.launch {
            val controller = mediaController ?: return@launch
            
            if (track.storageType == "APP_PRIVATE") {
                val file = java.io.File(track.localFilePath)
                if (!file.exists()) {
                    android.util.Log.e("GeetPlayback", "PLAY_FAILED File not found: ${track.localFilePath}")
                    controller.stop()
                    _isPlaying.value = false
                    // Update state to handle missing file
                    return@launch
                }
                val uri = android.net.Uri.fromFile(file)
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
                        if (!isActive) return@launch
                        controller.volume = (i / 20f)
                        delay(25) // 500ms fade in
                    }
                }
                _isPlaying.value = true
            } else {
                // ... handling other storage types if any ...
                val uri = android.net.Uri.parse(track.sourceUri ?: "")
                val mediaItem = MediaItem.fromUri(uri)
                controller.setMediaItem(mediaItem)
                controller.prepare()
                controller.play()
                _isPlaying.value = true
                startProgressUpdater()
            }
        }"""

new_code = """        crossfadeJob = viewModelScope.launch {
            val controller = mediaController ?: return@launch
            try {
                if (track.storageType == "APP_PRIVATE") {
                    val file = java.io.File(track.localFilePath)
                    if (!file.exists()) {
                        android.util.Log.e("GeetPlayback", "PLAY_FAILED File not found: ${track.localFilePath}")
                        controller.stop()
                        _isPlaying.value = false
                        // Update state to handle missing file
                        return@launch
                    }
                    val uri = android.net.Uri.fromFile(file)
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
                            if (!isActive) return@launch
                            controller.volume = (i / 20f)
                            delay(25) // 500ms fade in
                        }
                    }
                    _isPlaying.value = true
                } else {
                    // ... handling other storage types if any ...
                    val uri = android.net.Uri.parse(track.sourceUri ?: "")
                    val mediaItem = MediaItem.fromUri(uri)
                    controller.setMediaItem(mediaItem)
                    controller.prepare()
                    controller.play()
                    _isPlaying.value = true
                    startProgressUpdater()
                }
            } catch (e: Throwable) {
                android.util.Log.e("GeetPlayback", "PLAY_FAILED Exception", e)
                _isPlaying.value = false
            }
        }"""

content = content.replace(old_code, new_code)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
