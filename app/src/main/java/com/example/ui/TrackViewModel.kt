package com.example.ui

import kotlinx.coroutines.isActive
import android.media.MediaExtractor
import android.media.MediaFormat
import android.widget.Toast

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.Playlist
import com.example.data.Track
import com.example.data.TrackRepository
import com.example.service.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RepeatMode { OFF, ALL, ONE }

enum class LibraryGrouping { TRACKS, ARTIST, ALBUM, GENRE }

data class EqualizerState(
    val isEnabled: Boolean = true,
    val preset: String = "Normal",
    val band60Hz: Float = 0f,   // -12dB to +12dB
    val band230Hz: Float = 0f,
    val band910Hz: Float = 0f,
    val band36kHz: Float = 0f,
    val band14kHz: Float = 0f,
    val customPresets: Map<String, List<Float>> = emptyMap()
)


    data class ImportResult(
        val uri: android.net.Uri,
        val success: Boolean,
        val trackId: Long? = null,
        val skipped: Boolean = false,
        val error: String? = null
    )


sealed interface ImportState {
    data object Idle : ImportState
    data class Importing(val completed: Int, val total: Int, val currentFile: String, val errors: List<String> = emptyList()) : ImportState
    data class Completed(val imported: Int, val skipped: Int, val failed: Int, val errors: List<String> = emptyList()) : ImportState
    data class Failed(val message: String) : ImportState
}

class TrackViewModel(
    application: android.app.Application,
    private val repository: com.example.data.TrackRepository
) : androidx.lifecycle.AndroidViewModel(application) {

    private val diagnosticsExceptionHandler = com.example.util.GlobalExceptionHandler.getCoroutineExceptionHandler(application)

    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    
    enum class ControllerState {
        CONNECTING, CONNECTED, FAILED, RELEASED
    }
    
    
    private val _importState = kotlinx.coroutines.flow.MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: kotlinx.coroutines.flow.StateFlow<ImportState> = _importState

    private val _controllerState = MutableStateFlow(ControllerState.CONNECTING)

    private var mediaController: MediaController? = null

    private var progressJob: kotlinx.coroutines.Job? = null
    private var sleepTimerJob: kotlinx.coroutines.Job? = null

    private val _sleepTimerMinutesLeft = MutableStateFlow<Int?>(null)

    private val _useCrossfade = MutableStateFlow(false)
    val useCrossfade: StateFlow<Boolean> = _useCrossfade.asStateFlow()
    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    
    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        _sleepTimerMinutesLeft.value = minutes
        sleepTimerJob = viewModelScope.launch {
            var minsLeft = minutes
            while (minsLeft > 0) {
                delay(60000)
                minsLeft--
                _sleepTimerMinutesLeft.value = minsLeft
            }
            mediaController?.stop()
            _isPlaying.value = false
            _sleepTimerMinutesLeft.value = null
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _sleepTimerMinutesLeft.value = null
    }

    fun toggleCrossfade() {
        _useCrossfade.value = !_useCrossfade.value
    }
    
    private val _useDynamicColors = MutableStateFlow(true)
    val useDynamicColors: StateFlow<Boolean> = _useDynamicColors.asStateFlow()
    
    fun toggleDynamicColors() {
        _useDynamicColors.value = !_useDynamicColors.value
        // We could persist this to SharedPreferences, but for now just keep in VM
    }
    val sleepTimerMinutesLeft: StateFlow<Int?> = _sleepTimerMinutesLeft

    private val _showPlayerBottomSheet = MutableStateFlow(false)
    val showPlayerBottomSheet: StateFlow<Boolean> = _showPlayerBottomSheet.asStateFlow()

    fun showPlayerBottomSheet() {
        _showPlayerBottomSheet.value = true
    }

    fun dismissPlayerBottomSheet() {
        _showPlayerBottomSheet.value = false
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode

    private val _libraryGrouping = MutableStateFlow(LibraryGrouping.TRACKS)
    val libraryGrouping: StateFlow<LibraryGrouping> = _libraryGrouping

    private val _equalizerState = MutableStateFlow(EqualizerState())
    val equalizerState: StateFlow<EqualizerState> = _equalizerState

    val playlists: StateFlow<List<Playlist>> = repository.allPlaylists
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @kotlinx.coroutines.ExperimentalCoroutinesApi
    val tracks: StateFlow<List<Track>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.allTracks
            } else {
                repository.searchTracks(query)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        val sessionToken = SessionToken(
            getApplication(),
            ComponentName(getApplication(), PlaybackService::class.java)
        )
        val controllerFuture = MediaController.Builder(getApplication(), sessionToken).buildAsync()
        mediaControllerFuture = controllerFuture
        
        _controllerState.value = ControllerState.CONNECTING

        viewModelScope.launch {
            val tracksList = repository.allTracks.first()
            run {
                for (track in tracksList) {
                    if (track.coverUrl.isEmpty()) {
                        val file = java.io.File(track.localFilePath)
                        if (file.exists()) {
                            val metadata = com.example.util.AudioMetadataExtractor.extractFromFile(getApplication(), file)
                            if (!metadata.coverPath.isNullOrEmpty()) {
                                repository.updateCoverUrl(track.id, "file://${metadata.coverPath}")
                            }
                        }
                    }
                }
            }
        }

        
        controllerFuture.addListener({
            try {
                val controller = controllerFuture.get()
                mediaController = controller
                _controllerState.value = ControllerState.CONNECTED
                
                controller.addListener(object : Player.Listener {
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
                    }
                    
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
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
                    }
                })

                _currentTrack.value?.let { track ->
                    if (_isPlaying.value && controller.currentMediaItem == null) {
                        playMedia(track)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("GeetPlayback", "CONTROLLER_FAILED", e)
                _controllerState.value = ControllerState.FAILED
            }
        }, MoreExecutors.directExecutor())
    }
fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun playPlaylist(playlistId: Long) {
        viewModelScope.launch {
            val tracksList = repository.getTracksForPlaylist(playlistId.toInt()).first()
            if (tracksList.isNotEmpty()) {
                setQueue(tracksList)
                playTrack(tracksList.first())
            }
        }
    }

    fun playTrack(track: Track) {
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
    }

    private fun syncQueueToPlayer() {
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

    private fun playMedia(track: Track) {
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
                        if (!isActive) return@launch
                        controller.volume = (i / 20f)
                        delay(25) // 500ms fade out
                    }
                } else {
                    controller.stop()
                }
            }
            
            try {
                val file = java.io.File(track.localFilePath)
                if (!file.exists() || !file.canRead() || file.length() <= 0L) {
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
    }
    
    private fun startProgressUpdater() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val pos = controller.currentPosition.toFloat()
                    val dur = controller.duration.toFloat()
                    if (dur > 0 && controller.duration != androidx.media3.common.C.TIME_UNSET) {
                        _progress.value = (pos / dur).coerceIn(0f, 1f)
                    }
                }
                delay(500)
            }
        }
    }

    fun toggleShuffle() {
        _isShuffleEnabled.value = !_isShuffleEnabled.value
        mediaController?.shuffleModeEnabled = _isShuffleEnabled.value
    }

    fun cycleRepeatMode() {
        _repeatMode.value = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        val exoRepeatMode = when (_repeatMode.value) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        mediaController?.repeatMode = exoRepeatMode
    }

    fun setLibraryGrouping(grouping: LibraryGrouping) {
        _libraryGrouping.value = grouping
    }

    fun createPlaylist(name: String, artworkUri: String? = null) {
        viewModelScope.launch {
            val id = repository.createPlaylist(name)
            if (artworkUri != null) {
                repository.updatePlaylistArtwork(id.toInt(), artworkUri)
            }
        }
    }

    fun renamePlaylist(playlistId: Int, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
        }
    }

    fun updatePlaylistArtwork(playlistId: Int, artworkUri: String) {
        viewModelScope.launch {
            repository.updatePlaylistArtwork(playlistId, artworkUri)
        }
    }


    fun deletePlaylist(playlistId: Int) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
        }
    }

    fun addTrackToPlaylist(playlistId: Int, trackId: Int) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Int, trackId: Int) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun getTracksForPlaylist(playlistId: Int): Flow<List<Track>> {
        return repository.getTracksForPlaylist(playlistId)
    }

    fun toggleEqualizer(enabled: Boolean) {
        _equalizerState.value = _equalizerState.value.copy(isEnabled = enabled)
        applyEqualizerSettings()
    }

    fun updateEqualizerBand(bandIndex: Int, value: Float) {
        val current = _equalizerState.value
        val updated = when (bandIndex) {
            0 -> current.copy(band60Hz = value, preset = "Custom")
            1 -> current.copy(band230Hz = value, preset = "Custom")
            2 -> current.copy(band910Hz = value, preset = "Custom")
            3 -> current.copy(band36kHz = value, preset = "Custom")
            4 -> current.copy(band14kHz = value, preset = "Custom")
            else -> current
        }
        _equalizerState.value = updated
        applyEqualizerSettings()
    }

    fun applyEqualizerPreset(presetName: String) {
        val current = _equalizerState.value
        val bands = current.customPresets[presetName]
        val updated = if (bands != null) {
            current.copy(
                preset = presetName,
                band60Hz = bands[0],
                band230Hz = bands[1],
                band910Hz = bands[2],
                band36kHz = bands[3],
                band14kHz = bands[4]
            )
        } else {
            when (presetName) {
                "Bass Boost" -> current.copy(preset = "Bass Boost", band60Hz = 8f, band230Hz = 5f, band910Hz = 0f, band36kHz = -2f, band14kHz = -4f)
                "Vocal" -> current.copy(preset = "Vocal", band60Hz = -3f, band230Hz = 2f, band910Hz = 7f, band36kHz = 4f, band14kHz = 1f)
                "Rock" -> current.copy(preset = "Rock", band60Hz = 6f, band230Hz = 3f, band910Hz = -1f, band36kHz = 4f, band14kHz = 7f)
                "Pop" -> current.copy(preset = "Pop", band60Hz = 2f, band230Hz = 4f, band910Hz = 6f, band36kHz = 3f, band14kHz = 1f)
                "Jazz" -> current.copy(preset = "Jazz", band60Hz = 4f, band230Hz = 2f, band910Hz = -2f, band36kHz = 3f, band14kHz = 5f)
                else -> current.copy(preset = "Normal", band60Hz = 0f, band230Hz = 0f, band910Hz = 0f, band36kHz = 0f, band14kHz = 0f)
            }
        }
        _equalizerState.value = updated
        applyEqualizerSettings()
    }

    fun saveCustomEqualizerPreset(name: String) {
        val current = _equalizerState.value
        val bands = listOf(current.band60Hz, current.band230Hz, current.band910Hz, current.band36kHz, current.band14kHz)
        val updatedCustomPresets = current.customPresets + (name to bands)
        _equalizerState.value = current.copy(customPresets = updatedCustomPresets, preset = name)
    }

    private var nativeEqualizer: android.media.audiofx.Equalizer? = null

    private fun applyEqualizerSettings() {
        try {
            if (nativeEqualizer == null) {
                nativeEqualizer = android.media.audiofx.Equalizer(0, 0)
            }
            val eq = nativeEqualizer ?: return
            eq.enabled = _equalizerState.value.isEnabled
            if (_equalizerState.value.isEnabled && eq.numberOfBands >= 5) {
                val minEq = eq.bandLevelRange[0]
                val maxEq = eq.bandLevelRange[1]
                fun convertToMilliBel(dB: Float): Short {
                    val ratio = (dB + 12f) / 24f
                    return (minEq + (maxEq - minEq) * ratio).toInt().toShort()
                }
                val bands = listOf(
                    _equalizerState.value.band60Hz,
                    _equalizerState.value.band230Hz,
                    _equalizerState.value.band910Hz,
                    _equalizerState.value.band36kHz,
                    _equalizerState.value.band14kHz
                )
                for (i in 0 until minOf(5, eq.numberOfBands.toInt())) {
                    eq.setBandLevel(i.toShort(), convertToMilliBel(bands[i]))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun playNext() {
        val controller = mediaController
        if (controller != null && controller.hasNextMediaItem()) {
            controller.seekToNext()
            controller.play()
        }
    }

    fun playPrevious() {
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
    }

    fun setQueue(newQueue: List<Track>) {
        android.util.Log.i("GeetPlayback", "setQueue: new queue size=${newQueue.size}")
        _queue.value = newQueue
        syncQueueToPlayer()
    }
    
    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (fromIndex in currentQueue.indices && toIndex in currentQueue.indices) {
            val item = currentQueue.removeAt(fromIndex)
            currentQueue.add(toIndex, item)
            _queue.value = currentQueue
            mediaController?.moveMediaItem(fromIndex, toIndex)
        }
    }
    
    fun removeFromQueue(track: Track) {
        val currentQueue = _queue.value.toMutableList()
        val index = currentQueue.indexOf(track)
        if (index != -1) {
            currentQueue.removeAt(index)
            _queue.value = currentQueue
            mediaController?.removeMediaItem(index)
        }
    }
    
    fun clearQueue() {
        _queue.value = emptyList()
        mediaController?.clearMediaItems()
    }

    fun togglePlayPause() {
        val controller = mediaController
        if (controller != null) {
            if (controller.isPlaying) {
                crossfadeJob?.cancel()
                controller.pause()
                _isPlaying.value = false
            } else {
                if (controller.playbackState == Player.STATE_ENDED) {
                    controller.seekTo(0)
                }
                crossfadeJob?.cancel()
                controller.volume = 1f
                controller.play()
                _isPlaying.value = true
            }
        } else {
            _isPlaying.value = !_isPlaying.value
        }
    }

    fun updateProgress(p: Float) {
        _progress.value = p
        val controller = mediaController
        if (controller != null && controller.duration > 0) {
            val targetMs = (p * controller.duration).toLong()
            controller.seekTo(targetMs)
        }
    }

    fun cyclePlaybackSpeed() {
        val newSpeed = when (_playbackSpeed.value) {
            0.5f -> 1f
            1f -> 1.5f
            1.5f -> 2f
            else -> 0.5f
        }
        _playbackSpeed.value = newSpeed
        mediaController?.setPlaybackParameters(PlaybackParameters(newSpeed))
    }

    fun updateTrackLyrics(trackId: Int, lyrics: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val track = tracks.value.find { it.id == trackId } ?: return@launch
            val updated = track.copy(lyrics = lyrics)
            repository.updateLyrics(trackId, lyrics)
            if (_currentTrack.value?.id == trackId) {
                _currentTrack.value = updated
            }
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            val newFav = !track.isFavorite
            repository.updateFavorite(track.id, newFav)
            if (_currentTrack.value?.id == track.id) {
                _currentTrack.value = _currentTrack.value?.copy(isFavorite = newFav)
            }
        }
    }

    fun uploadLyrics(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val text = inputStream?.bufferedReader()?.use { it.readText() }
                if (text != null) {
                    _currentTrack.value?.let { track ->
                        repository.updateLyrics(track.id, text)
                        _currentTrack.value = track.copy(lyrics = text)
                    }
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    fun deleteTrack(track: Track) {
        viewModelScope.launch {
            repository.deleteTrack(track)
            if (_currentTrack.value?.id == track.id) {
                mediaController?.stop()
                _isPlaying.value = false
                _currentTrack.value = null
            }
        }
    }




    fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean) {
        if (uris.isEmpty()) return
        _importState.value = ImportState.Importing(0, uris.size, "Starting import...")
        val appContext = getApplication<android.app.Application>()
        com.example.util.AppDiagnostics.currentImportStage = "Started batch import"
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            var imported = 0
            var skipped = 0
            var failed = 0
            val errorsList = mutableListOf<String>()
            
            for ((index, uri) in uris.withIndex()) {
                if (!isActive) break // Safe cancellation
                var displayName = "Unknown Audio"
                try {
                    appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                            if (nameIdx != -1) displayName = cursor.getString(nameIdx) ?: "Unknown Audio"
                        }
                    }
                    com.example.util.AppDiagnostics.currentImportUri = uri.toString()
                    com.example.util.AppDiagnostics.currentImportStage = "Copying file ${index + 1} of ${uris.size} ($displayName)"
                    
                    // Prevent duplicate imports based on original URI
                    val existing = repository.getTrackByUri(uri.toString())
                    if (existing != null) {
                        skipped++
                        _importState.value = ImportState.Importing(imported + skipped + failed, uris.size, displayName, errorsList.toList())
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
                        
                        val metadata = com.example.util.AudioMetadataExtractor.extractFromFile(appContext, localFile)
                        val track = com.example.data.Track(
                            sourceUri = uri.toString(),
                            localFilePath = localFile.absolutePath,
                            title = metadata.title,
                            artist = metadata.artist,
                            album = metadata.album,
                            genre = metadata.genre,
                            durationMs = metadata.durationMs,
                            isPodcast = isPodcast,
                            coverUrl = metadata.coverPath?.let { "file://$it" } ?: "",
                            codec = metadata.codec,
                            mimeType = metadata.mimeType,
                            bitrate = metadata.bitrate,
                            sampleRate = metadata.sampleRate,
                            channelCount = metadata.channelCount,
                            bitDepth = metadata.bitDepth,
                            lyrics = metadata.lyrics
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
                } catch (e: Throwable) {
                    android.util.Log.e("GeetImport", "Import failed for $uri", e)
                    failed++
                    errorsList.add("$displayName: ${e.message ?: e.javaClass.simpleName}")
                }
                _importState.value = ImportState.Importing(imported + skipped + failed, uris.size, displayName, errorsList.toList())
            }
            
            _importState.value = ImportState.Completed(imported, skipped, failed, errorsList.toList())
            delay(3000)
            if (_importState.value is ImportState.Completed) {
                _importState.value = ImportState.Idle
            }
        }
    }
    
    fun dismissImportState() {
        _importState.value = ImportState.Idle
    }
    
    override fun onCleared() {
        super.onCleared()
        progressJob?.cancel()
        crossfadeJob?.cancel()
        sleepTimerJob?.cancel()
        
        mediaController?.release()
        mediaController = null
        
        mediaControllerFuture?.let { 
            androidx.media3.session.MediaController.releaseFuture(it) 
        }
    }
}

class TrackViewModelFactory(
    private val application: android.app.Application,
    private val repository: com.example.data.TrackRepository
) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TrackViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TrackViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
