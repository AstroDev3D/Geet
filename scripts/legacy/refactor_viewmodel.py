import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

# 1. Add onMediaItemTransition
listener_str = """                controller.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _isPlaying.value = isPlaying
                    }

                    override fun onPlaybackStateChanged(state: Int) {
                        if (state == Player.STATE_ENDED && _isPlaying.value) {
                            // Prevent recursive calls by checking _isPlaying and only processing if it was playing
                            playNext()
                        }
                    }"""

new_listener_str = """                controller.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _isPlaying.value = isPlaying
                    }

                    override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                        super.onMediaItemTransition(mediaItem, reason)
                        android.util.Log.i("GeetPlayback", "onMediaItemTransition: reason=$reason, mediaId=${mediaItem?.mediaId}")
                        mediaItem?.mediaId?.toIntOrNull()?.let { id ->
                            val currentList = if (_queue.value.isNotEmpty()) _queue.value else tracks.value
                            val track = currentList.find { it.id == id }
                            if (track != null) {
                                _currentTrack.value = track
                                com.example.util.AppDiagnostics.currentTrackName = track.title
                            }
                        }
                    }

                    override fun onPlaybackStateChanged(state: Int) {
                        // STATE_ENDED is handled natively by ExoPlayer if queue is synced
                    }"""

content = content.replace(listener_str, new_listener_str)

# 2. Refactor playMedia -> replace it entirely or just remove crossfade manual logic?
# Actually, the user wants us to sync the queue.
# Let's create a syncQueueToPlayer function.
sync_queue_func = """    private fun syncQueueToPlayer() {
        val controller = mediaController ?: return
        val currentList = if (_queue.value.isNotEmpty()) _queue.value else tracks.value
        android.util.Log.i("GeetPlayback", "Syncing queue to ExoPlayer, size=${currentList.size}")
        val mediaItems = currentList.map { track ->
            androidx.media3.common.MediaItem.Builder()
                .setMediaId(track.id.toString())
                .setUri(android.net.Uri.fromFile(java.io.File(track.localFilePath)))
                .build()
        }
        controller.setMediaItems(mediaItems)
    }

    private var crossfadeJob: kotlinx.coroutines.Job? = null
"""

content = content.replace("    private var crossfadeJob: kotlinx.coroutines.Job? = null\n", sync_queue_func)

# 3. Refactor playTrack
play_track_old = """    fun playTrack(track: Track) {
        com.example.util.AppDiagnostics.currentTrackName = track.title
        _currentTrack.value = track
        _progress.value = 0f
        _playbackSpeed.value = 1f
        playMedia(track)
    }"""

play_track_new = """    fun playTrack(track: Track) {
        android.util.Log.i("GeetPlayback", "playTrack requested for track: ${track.title} (${track.id})")
        val currentList = if (_queue.value.isNotEmpty()) _queue.value else tracks.value
        val index = currentList.indexOfFirst { it.id == track.id }
        
        com.example.util.AppDiagnostics.currentTrackName = track.title
        _currentTrack.value = track
        _progress.value = 0f
        _playbackSpeed.value = 1f
        
        val controller = mediaController
        if (controller != null) {
            if (controller.mediaItemCount != currentList.size) {
                syncQueueToPlayer()
            }
            if (index != -1) {
                controller.seekToDefaultPosition(index)
            }
            controller.setPlaybackParameters(androidx.media3.common.PlaybackParameters(_playbackSpeed.value))
            controller.prepare()
            controller.play()
            startProgressUpdater()
        } else {
            android.util.Log.e("GeetPlayback", "PLAY_FAILED Controller not connected")
        }
    }"""
content = content.replace(play_track_old, play_track_new)

# 4. Refactor setQueue
set_queue_old = """    fun setQueue(newQueue: List<Track>) {
        _queue.value = newQueue
    }"""
set_queue_new = """    fun setQueue(newQueue: List<Track>) {
        android.util.Log.i("GeetPlayback", "setQueue: new queue size=${newQueue.size}")
        _queue.value = newQueue
        syncQueueToPlayer()
    }"""
content = content.replace(set_queue_old, set_queue_new)

# 5. Refactor playNext
play_next_old = r"""    fun playNext() \{
        val currentList = if \(_queue.value.isNotEmpty\(\)\) _queue.value else tracks.value
        if \(currentList.isEmpty\(\)\) return

        if \(_repeatMode.value == RepeatMode.ONE && _currentTrack.value != null\) \{
            _currentTrack.value\?\.let \{ playTrack\(it\) \}
            return
        \}

        if \(_isShuffleEnabled.value && currentList.size > 1\) \{
            val currentId = _currentTrack.value\?.id
            val otherTracks = currentList.filter \{ it.id != currentId \}
            val nextTrack = otherTracks.random\(\)
            playTrack\(nextTrack\)
            return
        \}

        val currentIndex = currentList.indexOfFirst \{ it.id == _currentTrack.value\?.id \}
        if \(currentIndex != -1 && currentIndex \+ 1 < currentList.size\) \{
            playTrack\(currentList\[currentIndex \+ 1\]\)
        \} else if \(_repeatMode.value == RepeatMode.ALL && currentList.isNotEmpty\(\)\) \{
            playTrack\(currentList\[0\]\)
        \} else \{
            mediaController\?.stop\(\)
            _isPlaying.value = false
        \}
    \}"""

play_next_new = """    fun playNext() {
        val controller = mediaController
        if (controller != null && controller.hasNextMediaItem()) {
            controller.seekToNext()
            controller.play()
        }
    }"""
content = re.sub(play_next_old, play_next_new, content)

# 6. Refactor playPrevious
play_prev_old = r"""    fun playPrevious() \{
        val currentList = if \(_queue.value.isNotEmpty\(\)\) _queue.value else tracks.value
        if \(currentList.isEmpty\(\)\) return

        if \(_progress.value > 0.05f\) \{ // If more than 5% into the song, restart it
            mediaController\?.seekTo\(0\)
            _progress.value = 0f
            return
        \}

        val currentIndex = currentList.indexOfFirst \{ it.id == _currentTrack.value\?.id \}
        if \(currentIndex > 0\) \{
            playTrack\(currentList\[currentIndex - 1\]\)
        \} else if \(_repeatMode.value == RepeatMode.ALL && currentList.isNotEmpty\(\)\) \{
            playTrack\(currentList.last\(\)\)
        \} else \{
            mediaController\?.seekTo\(0\)
            _progress.value = 0f
        \}
    \}"""

play_prev_new = """    fun playPrevious() {
        val controller = mediaController
        if (controller != null) {
            if (_progress.value > 0.05f || !controller.hasPreviousMediaItem()) {
                controller.seekTo(0)
                _progress.value = 0f
            } else {
                controller.seekToPrevious()
                controller.play()
            }
        }
    }"""
content = re.sub(play_prev_old, play_prev_new, content)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
