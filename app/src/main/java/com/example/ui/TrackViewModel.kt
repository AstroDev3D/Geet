package com.example.ui

import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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

import android.provider.OpenableColumns
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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


import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

enum class RepeatMode { OFF, ALL, ONE }

enum class LibraryGrouping { TRACKS, ARTIST, ALBUM, GENRE }

data class PearEqPreset(
    val id: String,
    val label: String,
    val gains: List<Float>,
)

val PEAR_EQ_PRESETS = listOf(
    PearEqPreset("off", "Off", listOf(0f, 0f, 0f, 0f, 0f)),
    PearEqPreset("bass", "Bass Booster", listOf(6f, 3f, 0f, 0f, 0f)),
    PearEqPreset("vocal", "Vocal", listOf(-2f, 0f, 3f, 3f, 0f)),
    PearEqPreset("treble", "Treble Booster", listOf(0f, 0f, 0f, 3f, 5f)),
    PearEqPreset("acoustic", "Acoustic", listOf(3f, 1f, 1f, 2f, 2f)),
    PearEqPreset("electronic", "Electronic", listOf(4f, 2f, -1f, 2f, 4f)),
    PearEqPreset("late", "Late Night", listOf(-3f, 0f, 2f, 1f, -3f)),
    PearEqPreset("loud", "Loudness", listOf(4f, 1f, 0f, 1f, 3f)),
)

data class EqualizerState(
    val isEnabled: Boolean = false,
    val preset: String = "Off",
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


enum class SortOrder {
    TITLE_ASC, TITLE_DESC, ARTIST_ASC, ARTIST_DESC, DATE_ADDED_ASC, DATE_ADDED_DESC
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TrackViewModel(
    application: android.app.Application,
    private val repository: com.example.data.TrackRepository
) : androidx.lifecycle.AndroidViewModel(application) {

    private val diagnosticsExceptionHandler = com.example.util.GlobalExceptionHandler.getCoroutineExceptionHandler(application)
    private val settingsRepository = com.example.data.settings.GeetSettingsRepository.getInstance(application)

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

    private val playbackPrefs = com.example.data.PlaybackPreferences(application)
    val useCrossfade: StateFlow<Boolean> = playbackPrefs.crossfadeEnabled
    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    private val _lockedQueueItems = MutableStateFlow<Set<String>>(emptySet())
    val lockedQueueItems: StateFlow<Set<String>> = _lockedQueueItems.asStateFlow()
    
    fun toggleQueueItemLock(key: String) {
        val current = _lockedQueueItems.value.toMutableSet()
        if (current.contains(key)) {
            current.remove(key)
        } else {
            current.add(key)
        }
        _lockedQueueItems.value = current
    }
    


    
    private val _sleepTimerEndOfSong = MutableStateFlow(false)
    val sleepTimerEndOfSong: StateFlow<Boolean> = _sleepTimerEndOfSong.asStateFlow()

    private val _sleepTimerStopsAtMs = MutableStateFlow<Long?>(null)
    val sleepTimerStopsAtMs: StateFlow<Long?> = _sleepTimerStopsAtMs.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    val soundCheckEnabled: StateFlow<Boolean> = playbackPrefs.soundCheckEnabled

    fun startSleepTimer(minutes: Int) {
        val safeMinutes = minutes.coerceIn(1, 120)
        sleepTimerJob?.cancel()
        _sleepTimerEndOfSong.value = false
        _sleepTimerMinutesLeft.value = safeMinutes
        _sleepTimerStopsAtMs.value = System.currentTimeMillis() + safeMinutes * 60_000L
        sleepTimerJob = viewModelScope.launch {
            var minsLeft = safeMinutes
            while (minsLeft > 0) {
                delay(60_000L)
                minsLeft--
                _sleepTimerMinutesLeft.value = minsLeft
            }
            mediaController?.pause()
            _isPlaying.value = false
            _sleepTimerMinutesLeft.value = null
            _sleepTimerStopsAtMs.value = null
        }
    }

    fun startSleepTimerEndOfSong() {
        sleepTimerJob?.cancel()
        _sleepTimerMinutesLeft.value = null
        _sleepTimerStopsAtMs.value = null
        _sleepTimerEndOfSong.value = true
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _sleepTimerMinutesLeft.value = null
        _sleepTimerStopsAtMs.value = null
        _sleepTimerEndOfSong.value = false
    }

    fun toggleSoundCheck() {
        val next = !playbackPrefs.soundCheckEnabled.value
        playbackPrefs.setSoundCheckEnabled(next)
        applySoundCheckSettings(next)
    }

    fun toggleCrossfade() { playbackPrefs.setCrossfadeEnabled(!useCrossfade.value) }
    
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
    private val _playbackPositionMs = MutableStateFlow(0L)
    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()
    val progress: StateFlow<Float> = _progress

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed

    private val _playbackPitchSemitones = MutableStateFlow(0f)
    val playbackPitchSemitones: StateFlow<Float> = _playbackPitchSemitones.asStateFlow()

    val keepPitch: StateFlow<Boolean> = playbackPrefs.keepPitch

    private val _playbackGainDb = MutableStateFlow(0f)
    val playbackGainDb: StateFlow<Float> = _playbackGainDb.asStateFlow()

    private val _rememberGainForSong = MutableStateFlow(false)
    val rememberGainForSong: StateFlow<Boolean> = _rememberGainForSong.asStateFlow()

    private val _rememberTempoForSong = MutableStateFlow(false)
    val rememberTempoForSong: StateFlow<Boolean> = _rememberTempoForSong.asStateFlow()

    private val _songBpm = MutableStateFlow<Int?>(null)
    val songBpm: StateFlow<Int?> = _songBpm.asStateFlow()

    val bassBoostStrength: StateFlow<Int> = playbackPrefs.bassBoostStrength
    val virtualizerStrength: StateFlow<Int> = playbackPrefs.virtualizerStrength
    val eqPreampDb: StateFlow<Float> = playbackPrefs.eqPreampDb
    val eqBandCount: StateFlow<Int> = playbackPrefs.eqBandCount

    private val _eqBypassedTemporarily = MutableStateFlow(false)
    val eqBypassedTemporarily: StateFlow<Boolean> = _eqBypassedTemporarily.asStateFlow()

    private val _activeOutputDeviceName = MutableStateFlow("Phone speaker")
    val activeOutputDeviceName: StateFlow<String> = _activeOutputDeviceName.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode

    private val _libraryGrouping = MutableStateFlow(LibraryGrouping.TRACKS)
    val libraryGrouping: StateFlow<LibraryGrouping> = _libraryGrouping

    private val _equalizerState = MutableStateFlow(
        EqualizerState(customPresets = playbackPrefs.getCustomEqPresets())
    )
    val equalizerState: StateFlow<EqualizerState> = _equalizerState

    val playlists: StateFlow<List<Playlist>> = repository.allPlaylists
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _sortOrder = MutableStateFlow(SortOrder.DATE_ADDED_DESC)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    val tracks: StateFlow<List<Track>> = kotlinx.coroutines.flow.combine(_searchQuery, _sortOrder) { query, order ->
        Pair(query, order)
    }.flatMapLatest { (query, order) ->
        val baseFlow = if (query.isBlank()) repository.allTracks else repository.searchTracks(query)
        baseFlow.map { list ->
            when (order) {
                SortOrder.TITLE_ASC -> list.sortedBy { it.title.lowercase() }
                SortOrder.TITLE_DESC -> list.sortedByDescending { it.title.lowercase() }
                SortOrder.ARTIST_ASC -> list.sortedBy { it.artist.lowercase() }
                SortOrder.ARTIST_DESC -> list.sortedByDescending { it.artist.lowercase() }
                SortOrder.DATE_ADDED_ASC -> list.sortedBy { it.id }
                SortOrder.DATE_ADDED_DESC -> list.sortedByDescending { it.id }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val favoriteTracks: kotlinx.coroutines.flow.StateFlow<List<com.example.data.Track>> = repository.favoriteTracks
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedTracks: kotlinx.coroutines.flow.StateFlow<List<com.example.data.Track>> = repository.pinnedTracks
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    

    val recentTracks: kotlinx.coroutines.flow.StateFlow<List<com.example.data.Track>> = repository.recentTracksByDate.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), emptyList())

    


    init {
        viewModelScope.launch(diagnosticsExceptionHandler) {
            try {
                val tracksList = repository.allTracks.first()
                for (track in tracksList) {
                    if (track.coverUrl.isEmpty()) {
                        val file = java.io.File(track.localFilePath)
                        val exists = try { file.exists() } catch (e: Exception) { false }
                        if (exists) {
                            val metadata = com.example.util.AudioMetadataExtractor.extractFromFile(getApplication(), file)
                            if (!metadata.coverPath.isNullOrEmpty()) {
                                repository.updateCoverUrl(track.id, "file://${metadata.coverPath}")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("TrackViewModel", "Startup track cover scan encountered non-fatal error: ${e.message}")
            }
        }

        try {
            val sessionToken = SessionToken(
                getApplication(),
                ComponentName(getApplication(), PlaybackService::class.java)
            )
            val controllerFuture = MediaController.Builder(getApplication(), sessionToken).buildAsync()
            mediaControllerFuture = controllerFuture
            
            _controllerState.value = ControllerState.CONNECTING

            controllerFuture.addListener({
                try {
                    val controller = controllerFuture.get()
                mediaController = controller
                _controllerState.value = ControllerState.CONNECTED
                
                try {
                    val savedSettings = settingsRepository.settings.value
                    if (savedSettings.rememberShuffleRepeat) {
                        controller.shuffleModeEnabled = savedSettings.savedShuffleEnabled
                        controller.repeatMode = when (savedSettings.savedRepeatMode) {
                            1 -> Player.REPEAT_MODE_ALL
                            2 -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                    }
                    val targetSpeed = savedSettings.defaultPlaybackSpeed.coerceIn(0.5f, 2.0f)
                    if (targetSpeed != 1.0f) {
                        _playbackSpeed.value = targetSpeed
                        controller.setPlaybackParameters(PlaybackParameters(targetSpeed))
                    }
                    _isShuffleEnabled.value = controller.shuffleModeEnabled
                    _repeatMode.value = when (controller.repeatMode) {
                        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                        else -> RepeatMode.OFF
                    }
                    val savedEqPreset = playbackPrefs.eqPreset.value
                    if (savedEqPreset != "Off") {
                        applyEqualizerPreset(savedEqPreset)
                    }
                    if (playbackPrefs.soundCheckEnabled.value) {
                        applySoundCheckSettings(true)
                    }
                    _isPlaying.value = controller.isPlaying
                } catch (e: Throwable) {
                    android.util.Log.w("TrackViewModel", "Initial controller state read error: ${e.message}")
                }
                
                try {
                    controller.currentMediaItem?.mediaId?.toIntOrNull()?.let { id ->
                        viewModelScope.launch {
                            val tracksList = repository.allTracks.first()
                            val track = tracksList.find { it.id == id }
                            if (track != null) {
                                _currentTrack.value = track
                                com.example.util.AppDiagnostics.currentTrackName = track.title
                            }
                        }
                    }
                } catch (e: Throwable) {
                    android.util.Log.w("TrackViewModel", "Initial media item check error: ${e.message}")
                }
                
                startProgressUpdater()
                
                controller.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _isPlaying.value = isPlaying
                    }

                    override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                        super.onMediaItemTransition(mediaItem, reason)
                        android.util.Log.i("GeetPlayback", "onMediaItemTransition: reason=$reason, mediaId=${mediaItem?.mediaId}")
                        if (_sleepTimerEndOfSong.value && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                            _sleepTimerEndOfSong.value = false
                            controller.pause()
                            controller.seekTo(0)
                            _isPlaying.value = false
                        }
                        mediaItem?.mediaId?.toIntOrNull()?.let { id ->
                            viewModelScope.launch {
                                val tracksList = repository.allTracks.first()
                                val track = tracksList.find { it.id == id }
                                if (track != null) {
                                    _currentTrack.value = track
                                    loadPerSongDspState(track.id)
                                    com.example.util.AppDiagnostics.currentTrackName = track.title
                                    if (playbackPrefs.saveMusicHistory.value) { repository.updateLastPlayed(track.id, System.currentTimeMillis()) }
                                }
                            }
                        }
                    }

                    override fun onPlaybackStateChanged(state: Int) {
                        _isBuffering.value = state == Player.STATE_BUFFERING
                        if (state == Player.STATE_ENDED && _sleepTimerEndOfSong.value) {
                            _sleepTimerEndOfSong.value = false
                            _isPlaying.value = false
                        }
                    }
                    
                    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                        _isShuffleEnabled.value = shuffleModeEnabled
                    }
                    
                    override fun onRepeatModeChanged(repeatMode: Int) {
                        _repeatMode.value = when (repeatMode) {
                            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                            else -> RepeatMode.OFF
                        }
                    }
                    
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        android.util.Log.e("GeetPlayback", "PLAYER_ERROR code=${error.errorCode} name=${error.errorCodeName} message=${error.message}")
                        _isPlaying.value = false
                        
                        val autoSkip = settingsRepository.settings.value.autoSkipFailedTracks
                        val isUnreadable = error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND
                        if (autoSkip || isUnreadable) {
                            playNext()
                        }
                        
                        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                            val msg = if (autoSkip || isUnreadable) "Skipping unreadable track" else "Playback error: ${error.message}"
                            android.widget.Toast.makeText(getApplication(), msg, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                })

                _currentTrack.value?.let { track ->
                    if (_isPlaying.value && controller.currentMediaItem == null) {
                        playMedia(track)
                    }
                }
            } catch (e: Throwable) {
                android.util.Log.e("GeetPlayback", "CONTROLLER_FAILED", e)
                _controllerState.value = ControllerState.FAILED
            }
        }, androidx.core.content.ContextCompat.getMainExecutor(getApplication()))
        } catch (e: Throwable) {
            android.util.Log.e("GeetPlayback", "Failed to initialize MediaController in ViewModel", e)
            _controllerState.value = ControllerState.FAILED
        }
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

    fun playQueue(tracksList: List<Track>, startIndex: Int = 0) {
        if (tracksList.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracksList.lastIndex)
        setQueue(tracksList)
        playTrack(tracksList[safeIndex])
    }

    fun syncPlayerState() {
        val controller = mediaController ?: return
        controller.currentMediaItem?.mediaId?.toIntOrNull()?.let { id ->
            viewModelScope.launch {
                val tracksList = repository.allTracks.first()
                val track = tracksList.find { it.id == id }
                if (track != null) {
                    _currentTrack.value = track
                    com.example.util.AppDiagnostics.currentTrackName = track.title
                }
            }
        }
        _isPlaying.value = controller.isPlaying
    }

    fun playTrack(track: Track) {
        android.util.Log.i("GeetPlayback", "playTrack requested for track: ${track.title} (${track.id})")
        val currentList = if (_queue.value.isNotEmpty()) _queue.value else tracks.value
        val index = currentList.indexOfFirst { it.id == track.id }
        
        com.example.util.AppDiagnostics.currentTrackName = track.title
        _currentTrack.value = track
        _progress.value = 0f
        loadPerSongDspState(track.id)

        val controller = mediaController
        if (controller != null) {
            if (controller.mediaItemCount != currentList.size) {
                syncQueueToPlayer()
            }
            if (index != -1) {
                controller.seekToDefaultPosition(index)
            }
            applyPlaybackParameters()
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
            
            // Smooth equal-power fade-out (adapted from CrossfadeController sin/cos law)
            if (controller.isPlaying) {
                if (useCrossfade.value) {
                    val fadeMs = playbackPrefs.crossfadeDurationMs.value.toLong().coerceIn(80L, 4000L)
                    val startMs = android.os.SystemClock.uptimeMillis()
                    while (isActive) {
                        val t = ((android.os.SystemClock.uptimeMillis() - startMs).toFloat() / fadeMs).coerceIn(0f, 1f)
                        controller.volume = kotlin.math.cos(t * (Math.PI.toFloat() * 0.5f)).coerceIn(0f, 1f)
                        if (t >= 1f) break
                        delay(16L)
                    }
                    controller.volume = 0f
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
                
                controller.volume = if (useCrossfade.value) 0f else 1f
                
                controller.setMediaItem(mediaItem)
                controller.setPlaybackParameters(PlaybackParameters(_playbackSpeed.value))
                controller.prepare()
                controller.play()
                android.util.Log.i("GeetPlayback", "PLAY_START uri=${track.localFilePath}")
                
                startProgressUpdater()
                
                // Smooth equal-power fade-in (~60Hz, clickless, dip-free)
                if (useCrossfade.value) {
                    val fadeMs = playbackPrefs.crossfadeDurationMs.value.toLong().coerceIn(80L, 4000L)
                    val startMs = android.os.SystemClock.uptimeMillis()
                    while (isActive) {
                        val t = ((android.os.SystemClock.uptimeMillis() - startMs).toFloat() / fadeMs).coerceIn(0f, 1f)
                        controller.volume = kotlin.math.sin(t * (Math.PI.toFloat() * 0.5f)).coerceIn(0f, 1f)
                        if (t >= 1f) break
                        delay(16L)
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
                    val pos = controller.currentPosition
                    val dur = controller.duration
                    if (dur > 0 && dur != androidx.media3.common.C.TIME_UNSET) {
                        _progress.value = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                    }
                    _playbackPositionMs.value = pos
                } else if (controller != null && !controller.isPlaying) {
                    _playbackPositionMs.value = controller.currentPosition
                }
                delay(32)
            }
        }
    }

    fun toggleShuffle() {
        _isShuffleEnabled.value = !_isShuffleEnabled.value
        mediaController?.shuffleModeEnabled = _isShuffleEnabled.value
        if (settingsRepository.settings.value.rememberShuffleRepeat) {
            settingsRepository.saveShuffleState(_isShuffleEnabled.value)
        }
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
        if (settingsRepository.settings.value.rememberShuffleRepeat) {
            val savedOrdinal = when (_repeatMode.value) {
                RepeatMode.OFF -> 0
                RepeatMode.ALL -> 1
                RepeatMode.ONE -> 2
            }
            settingsRepository.saveRepeatMode(savedOrdinal)
        }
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

    fun reorderPlaylistTracks(playlistId: Int, trackIds: List<Int>) {
        viewModelScope.launch {
            repository.reorderPlaylistTracks(playlistId, trackIds)
        }
    }

    fun toggleEqualizer(enabled: Boolean) {
        val current = _equalizerState.value
        val nextPreset = if (!enabled) "Off" else if (current.preset == "Off") "Bass Booster" else current.preset
        _equalizerState.value = current.copy(isEnabled = enabled, preset = nextPreset)
        playbackPrefs.setEqPreset(if (enabled) nextPreset else "Off")
        applyEqualizerSettings()
    }

    fun updateEqualizerBand(bandIndex: Int, value: Float) {
        val current = _equalizerState.value
        val updated = when (bandIndex) {
            0 -> current.copy(band60Hz = value, preset = "Custom", isEnabled = true)
            1 -> current.copy(band230Hz = value, preset = "Custom", isEnabled = true)
            2 -> current.copy(band910Hz = value, preset = "Custom", isEnabled = true)
            3 -> current.copy(band36kHz = value, preset = "Custom", isEnabled = true)
            4 -> current.copy(band14kHz = value, preset = "Custom", isEnabled = true)
            else -> current
        }
        _equalizerState.value = updated
        applyEqualizerSettings()
    }

    fun applyEqualizerPreset(presetName: String) {
        val current = _equalizerState.value
        val pearMatch = PEAR_EQ_PRESETS.firstOrNull {
            it.label.equals(presetName, ignoreCase = true) || it.id.equals(presetName, ignoreCase = true)
        }
        val bands = current.customPresets[presetName]
        val updated = when {
            pearMatch != null && pearMatch.id == "off" -> current.copy(
                isEnabled = false,
                preset = "Off",
                band60Hz = 0f,
                band230Hz = 0f,
                band910Hz = 0f,
                band36kHz = 0f,
                band14kHz = 0f,
            )
            pearMatch != null -> current.copy(
                isEnabled = true,
                preset = pearMatch.label,
                band60Hz = pearMatch.gains[0],
                band230Hz = pearMatch.gains[1],
                band910Hz = pearMatch.gains[2],
                band36kHz = pearMatch.gains[3],
                band14kHz = pearMatch.gains[4],
            )
            bands != null -> current.copy(
                isEnabled = true,
                preset = presetName,
                band60Hz = bands[0],
                band230Hz = bands[1],
                band910Hz = bands[2],
                band36kHz = bands[3],
                band14kHz = bands[4],
            )
            else -> when (presetName) {
                "Bass Boost" -> current.copy(isEnabled = true, preset = "Bass Booster", band60Hz = 6f, band230Hz = 3f, band910Hz = 0f, band36kHz = 0f, band14kHz = 0f)
                "Rock" -> current.copy(isEnabled = true, preset = "Rock", band60Hz = 6f, band230Hz = 3f, band910Hz = -1f, band36kHz = 4f, band14kHz = 7f)
                "Pop" -> current.copy(isEnabled = true, preset = "Pop", band60Hz = 2f, band230Hz = 4f, band910Hz = 6f, band36kHz = 3f, band14kHz = 1f)
                "Jazz" -> current.copy(isEnabled = true, preset = "Jazz", band60Hz = 4f, band230Hz = 2f, band910Hz = -2f, band36kHz = 3f, band14kHz = 5f)
                else -> current.copy(isEnabled = false, preset = "Off", band60Hz = 0f, band230Hz = 0f, band910Hz = 0f, band36kHz = 0f, band14kHz = 0f)
            }
        }
        _equalizerState.value = updated
        playbackPrefs.setEqPreset(updated.preset)
        applyEqualizerSettings()
    }

    fun saveCustomEqualizerPreset(name: String) {
        val cleanName = name.trim().ifBlank { return }
        val current = _equalizerState.value
        val bands = listOf(current.band60Hz, current.band230Hz, current.band910Hz, current.band36kHz, current.band14kHz)
        val updatedCustomPresets = current.customPresets + (cleanName to bands)
        playbackPrefs.saveCustomEqPresets(updatedCustomPresets)
        _equalizerState.value = current.copy(customPresets = updatedCustomPresets, preset = cleanName, isEnabled = true)
    }

    fun deleteCustomEqualizerPreset(name: String) {
        val current = _equalizerState.value
        val updatedCustomPresets = current.customPresets - name
        playbackPrefs.saveCustomEqPresets(updatedCustomPresets)
        _equalizerState.value = current.copy(
            customPresets = updatedCustomPresets,
            preset = if (current.preset == name) "Custom" else current.preset,
        )
    }

    fun setEqPreampDb(db: Float) {
        playbackPrefs.setEqPreampDb(db)
        applyCombinedGain()
    }

    fun setBassBoostStrength(strength: Int) {
        playbackPrefs.setBassBoostStrength(strength)
        applyBassBoostAndVirtualizer()
    }

    fun setVirtualizerStrength(strength: Int) {
        playbackPrefs.setVirtualizerStrength(strength)
        applyBassBoostAndVirtualizer()
    }

    fun setEqBandCountMode(count: Int) {
        playbackPrefs.setEqBandCount(count)
    }

    fun setEqBypassHold(holding: Boolean) {
        _eqBypassedTemporarily.value = holding
        applyEqualizerSettings()
        applyBassBoostAndVirtualizer()
        applyCombinedGain()
    }

    fun setPlaybackGainDb(db: Float) {
        val clamped = db.coerceIn(-12f, 12f)
        _playbackGainDb.value = clamped
        val trackId = _currentTrack.value?.id
        if (_rememberGainForSong.value && trackId != null) {
            playbackPrefs.setSongGainDb(trackId, clamped)
        }
        applyCombinedGain()
    }

    fun setRememberGainForSong(remember: Boolean) {
        _rememberGainForSong.value = remember
        val trackId = _currentTrack.value?.id ?: return
        if (remember) {
            playbackPrefs.setSongGainDb(trackId, _playbackGainDb.value)
        } else {
            playbackPrefs.setSongGainDb(trackId, null)
        }
    }

    fun setPlaybackPitchSemitones(semitones: Float) {
        val clamped = semitones.coerceIn(-12f, 12f)
        _playbackPitchSemitones.value = clamped
        val trackId = _currentTrack.value?.id
        if (_rememberTempoForSong.value && trackId != null) {
            playbackPrefs.setSongPitchSemitones(trackId, clamped)
        }
        applyPlaybackParameters()
    }

    fun setKeepPitch(keep: Boolean) {
        playbackPrefs.setKeepPitch(keep)
        applyPlaybackParameters()
    }

    fun setRememberTempoForSong(remember: Boolean) {
        _rememberTempoForSong.value = remember
        val trackId = _currentTrack.value?.id ?: return
        if (remember) {
            playbackPrefs.setSongSpeed(trackId, _playbackSpeed.value)
            playbackPrefs.setSongPitchSemitones(trackId, _playbackPitchSemitones.value)
        } else {
            playbackPrefs.setSongSpeed(trackId, null)
            playbackPrefs.setSongPitchSemitones(trackId, null)
        }
    }

    fun setSongBpm(bpm: Int?) {
        val safe = bpm?.coerceIn(40, 260)
        _songBpm.value = safe
        val trackId = _currentTrack.value?.id ?: return
        playbackPrefs.setSongBpm(trackId, safe)
    }

    fun loadPerSongDspState(trackId: Int) {
        val savedGain = playbackPrefs.getSongGainDb(trackId)
        _rememberGainForSong.value = savedGain != null
        _playbackGainDb.value = savedGain ?: 0f

        val savedSpeed = playbackPrefs.getSongSpeed(trackId)
        val savedPitch = playbackPrefs.getSongPitchSemitones(trackId)
        _rememberTempoForSong.value = savedSpeed != null || savedPitch != null
        _playbackSpeed.value = savedSpeed ?: settingsRepository.settings.value.defaultPlaybackSpeed.coerceIn(0.5f, 2.0f)
        _playbackPitchSemitones.value = savedPitch ?: 0f
        _songBpm.value = playbackPrefs.getSongBpm(trackId)

        applyPlaybackParameters()
        applyCombinedGain()
    }

    fun applyPlaybackParameters() {
        val speed = _playbackSpeed.value.coerceIn(0.5f, 2.0f)
        val semitones = _playbackPitchSemitones.value.coerceIn(-12f, 12f)
        val pitchFactor = if (semitones != 0f) {
            Math.pow(2.0, semitones / 12.0).toFloat().coerceIn(0.5f, 2.0f)
        } else if (!playbackPrefs.keepPitch.value) {
            speed
        } else {
            1.0f
        }
        runCatching {
            mediaController?.setPlaybackParameters(PlaybackParameters(speed, pitchFactor))
        }
    }

    fun refreshOutputDevice(context: Context = getApplication()): String {
        val label = runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            val devices = am?.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
            val chosen = devices.firstOrNull {
                it.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    it.type == android.media.AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                    it.type == android.media.AudioDeviceInfo.TYPE_USB_HEADSET ||
                    it.type == android.media.AudioDeviceInfo.TYPE_USB_DEVICE ||
                    it.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET
            } ?: devices.firstOrNull { it.type == android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
            when {
                chosen == null -> "Phone speaker"
                !chosen.productName.isNullOrBlank() && chosen.type != android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ->
                    chosen.productName.toString()
                chosen.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    chosen.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired headphones"
                chosen.type == android.media.AudioDeviceInfo.TYPE_USB_HEADSET ||
                    chosen.type == android.media.AudioDeviceInfo.TYPE_USB_DEVICE -> "USB audio device"
                chosen.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    chosen.type == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET -> "Bluetooth audio"
                else -> "Phone speaker"
            }
        }.getOrDefault("Phone speaker")
        _activeOutputDeviceName.value = label
        return label
    }

    fun getDeviceEqBandFrequenciesHz(): List<Int> {
        return runCatching {
            val eq = nativeEqualizer ?: android.media.audiofx.Equalizer(0, 0).also { nativeEqualizer = it }
            (0 until eq.numberOfBands.toInt()).map { idx ->
                (eq.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(20)
            }
        }.getOrDefault(listOf(60, 230, 910, 3600, 14000))
    }

    private var nativeEqualizer: android.media.audiofx.Equalizer? = null
    private var nativeLoudnessEnhancer: android.media.audiofx.LoudnessEnhancer? = null
    private var nativeBassBoost: android.media.audiofx.BassBoost? = null
    private var nativeVirtualizer: android.media.audiofx.Virtualizer? = null

    private fun applySoundCheckSettings(enabled: Boolean) {
        applyCombinedGain(soundCheckOverride = enabled)
    }

    private fun applyCombinedGain(soundCheckOverride: Boolean? = null) {
        val soundCheckOn = soundCheckOverride ?: playbackPrefs.soundCheckEnabled.value
        val preampDb = if (_equalizerState.value.isEnabled && !_eqBypassedTemporarily.value) {
            playbackPrefs.eqPreampDb.value
        } else {
            0f
        }
        val totalDb = (if (soundCheckOn) 3.5f else 0f) + _playbackGainDb.value + preampDb
        val shouldEnable = kotlin.math.abs(totalDb) > 0.05f
        runCatching {
            if (nativeLoudnessEnhancer == null && shouldEnable) {
                nativeLoudnessEnhancer = android.media.audiofx.LoudnessEnhancer(0)
            }
            nativeLoudnessEnhancer?.let { le ->
                le.setTargetGain((totalDb * 100f).toInt().coerceIn(-1200, 1500))
                le.enabled = shouldEnable
            }
        }.onFailure { e ->
            android.util.Log.w("TrackViewModel", "LoudnessEnhancer unavailable: ${e.message}")
        }
    }

    private fun applyBassBoostAndVirtualizer() {
        val bypassed = _eqBypassedTemporarily.value || !_equalizerState.value.isEnabled
        val bass = if (bypassed) 0 else playbackPrefs.bassBoostStrength.value.coerceIn(0, 1000)
        val virt = if (bypassed) 0 else playbackPrefs.virtualizerStrength.value.coerceIn(0, 1000)
        runCatching {
            if (nativeBassBoost == null && bass > 0) {
                nativeBassBoost = android.media.audiofx.BassBoost(0, 0)
            }
            nativeBassBoost?.let {
                if (it.strengthSupported) it.setStrength(bass.toShort())
                it.enabled = bass > 0
            }
        }.onFailure { android.util.Log.w("TrackViewModel", "BassBoost unavailable: ${it.message}") }
        runCatching {
            if (nativeVirtualizer == null && virt > 0) {
                @Suppress("DEPRECATION")
                nativeVirtualizer = android.media.audiofx.Virtualizer(0, 0)
            }
            nativeVirtualizer?.let {
                @Suppress("DEPRECATION")
                if (it.strengthSupported) it.setStrength(virt.toShort())
                it.enabled = virt > 0
            }
        }.onFailure { android.util.Log.w("TrackViewModel", "Virtualizer unavailable: ${it.message}") }
    }

    /**
     * Builds a local smart radio station starting with [seedTrack], followed by shuffled
     * tracks matching the same artist, album, or genre, then the remaining library.
     */
    fun startStation(seedTrack: Track) {
        val all = tracks.value
        if (all.isEmpty()) return
        val seedArtist = seedTrack.artist.trim().lowercase()
        val seedAlbum = seedTrack.album.trim().lowercase()
        val seedGenre = seedTrack.genre.trim().lowercase()
        val others = all.filter { it.id != seedTrack.id }
        val related = others.filter { t ->
            (seedArtist.isNotEmpty() && t.artist.trim().lowercase() == seedArtist) ||
                (seedAlbum.isNotEmpty() && t.album.trim().lowercase() == seedAlbum) ||
                (seedGenre.isNotEmpty() && t.genre.trim().lowercase() == seedGenre)
        }.shuffled()
        val relatedIds = related.map { it.id }.toSet()
        val remaining = others.filter { it.id !in relatedIds }.shuffled()
        playQueue(listOf(seedTrack) + related + remaining, 0)
    }

    private fun applyEqualizerSettings() {
        try {
            val active = _equalizerState.value.isEnabled && !_eqBypassedTemporarily.value
            if (nativeEqualizer == null && active) {
                nativeEqualizer = android.media.audiofx.Equalizer(0, 0)
            }
            val eq = nativeEqualizer ?: return
            eq.enabled = active
            if (active && eq.numberOfBands >= 5) {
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
            applyBassBoostAndVirtualizer()
            applyCombinedGain()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }


    fun enqueueNext(track: Track) {
        val currentQueue = if (_queue.value.isNotEmpty()) _queue.value.toMutableList() else tracks.value.toMutableList()
        if (settingsRepository.settings.value.preventDuplicateQueue && currentQueue.any { it.id == track.id }) {
            return
        }
        val currentIndex = currentTrack.value?.let { current -> currentQueue.indexOfFirst { it.id == current.id } } ?: -1
        val insertIndex = if (currentIndex != -1) currentIndex + 1 else 0
        currentQueue.add(insertIndex, track)
        _queue.value = currentQueue
        val mediaItem = androidx.media3.common.MediaItem.Builder()
            .setMediaId(track.id.toString())
            .setUri(android.net.Uri.fromFile(java.io.File(track.localFilePath)))
            .build()
        mediaController?.addMediaItem(insertIndex, mediaItem)
    }

    fun enqueue(track: Track) {
        val currentQueue = if (_queue.value.isNotEmpty()) _queue.value.toMutableList() else tracks.value.toMutableList()
        if (settingsRepository.settings.value.preventDuplicateQueue && currentQueue.any { it.id == track.id }) {
            return
        }
        currentQueue.add(track)
        _queue.value = currentQueue
        val mediaItem = androidx.media3.common.MediaItem.Builder()
            .setMediaId(track.id.toString())
            .setUri(android.net.Uri.fromFile(java.io.File(track.localFilePath)))
            .build()
        mediaController?.addMediaItem(mediaItem)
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
        _queue.value = newQueue
        syncQueueToPlayer()
    }

    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toMutableList()
        val item = currentQueue.removeAt(fromIndex)
        currentQueue.add(toIndex, item)
        _queue.value = currentQueue
        mediaController?.moveMediaItem(fromIndex, toIndex)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (fromIndex in currentQueue.indices && toIndex in currentQueue.indices) {
            val item = currentQueue.removeAt(fromIndex)
            currentQueue.add(toIndex, item)
            _queue.value = currentQueue
            mediaController?.moveMediaItem(fromIndex, toIndex)
        }
    }
    
    fun swapQueueItems(idx1: Int, idx2: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (idx1 !in currentQueue.indices || idx2 !in currentQueue.indices || idx1 == idx2) return
        
        val temp = currentQueue[idx1]
        currentQueue[idx1] = currentQueue[idx2]
        currentQueue[idx2] = temp
        _queue.value = currentQueue
        
        val minIdx = minOf(idx1, idx2)
        val maxIdx = maxOf(idx1, idx2)
        
        if (maxIdx - minIdx == 1) {
            // Adjacent items, only 1 move needed
            mediaController?.moveMediaItem(maxIdx, minIdx)
        } else {
            // Non-adjacent swap requires 2 moves to preserve middle items
            mediaController?.moveMediaItem(maxIdx, minIdx)
            mediaController?.moveMediaItem(minIdx + 1, maxIdx)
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

    fun removeFromQueueAt(index: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (index in currentQueue.indices) {
            currentQueue.removeAt(index)
            _queue.value = currentQueue
            mediaController?.removeMediaItem(index)
        }
    }

    fun insertQueueItem(index: Int, track: Track) {
        val currentQueue = _queue.value.toMutableList()
        val target = index.coerceIn(0, currentQueue.size)
        currentQueue.add(target, track)
        _queue.value = currentQueue
        val mediaItem = androidx.media3.common.MediaItem.Builder()
            .setMediaId(track.id.toString())
            .setUri(android.net.Uri.fromFile(java.io.File(track.localFilePath)))
            .build()
        mediaController?.addMediaItem(target, mediaItem)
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
            _playbackPositionMs.value = targetMs
        }
    }

    fun seekToMs(targetMs: Long) {
        val controller = mediaController
        val dur = controller?.duration?.takeIf { it > 0L } ?: _currentTrack.value?.durationMs ?: 0L
        val clamped = if (dur > 0L) targetMs.coerceIn(0L, dur) else targetMs.coerceAtLeast(0L)
        _playbackPositionMs.value = clamped
        if (dur > 0L) {
            _progress.value = (clamped.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
        }
        controller?.seekTo(clamped)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _playbackSpeed.value = clamped
        val trackId = _currentTrack.value?.id
        if (_rememberTempoForSong.value && trackId != null) {
            playbackPrefs.setSongSpeed(trackId, clamped)
        }
        applyPlaybackParameters()
    }

    fun rescanLibraryMetadata() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            try {
                val tracksList = repository.allTracks.first()
                for (track in tracksList) {
                    val file = java.io.File(track.localFilePath)
                    if (file.exists() && (track.coverUrl.isEmpty() || track.lyrics.isNullOrBlank())) {
                        val metadata = com.example.util.AudioMetadataExtractor.extractFromFile(getApplication(), file)
                        if (track.coverUrl.isEmpty() && !metadata.coverPath.isNullOrEmpty()) {
                            repository.updateCoverUrl(track.id, "file://${metadata.coverPath}")
                        }
                        if (track.lyrics.isNullOrBlank() && !metadata.lyrics.isNullOrBlank()) {
                            repository.updateLyrics(track.id, metadata.lyrics)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("TrackViewModel", "Library metadata rescan error: ${e.message}")
            }
        }
    }

    fun cyclePlaybackSpeed() {
        val newSpeed = when (_playbackSpeed.value) {
            0.5f -> 1f
            1f -> 1.5f
            1.5f -> 2f
            else -> 0.5f
        }
        setPlaybackSpeed(newSpeed)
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

    fun toggleSpeedDial(track: Track) {
        viewModelScope.launch {
            val newPinned = !track.isPinned
            val updated = track.copy(isPinned = newPinned)
            repository.updatePinned(track.id, newPinned)
            if (_currentTrack.value?.id == track.id) {
                _currentTrack.value = updated
            }
            val currentQueue = _queue.value.toMutableList()
            val index = currentQueue.indexOfFirst { it.id == track.id }
            if (index != -1) {
                currentQueue[index] = updated
                _queue.value = currentQueue
            }
        }
    }

        fun addToLibrary(track: Track) {
        // The track is already in the database/library if we are viewing it here.
        Toast.makeText(getApplication(), "${track.title} added to Library", Toast.LENGTH_SHORT).show()
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            val newFav = !track.isFavorite
            val updated = track.copy(isFavorite = newFav)
            repository.updateFavorite(track.id, newFav)
            if (_currentTrack.value?.id == track.id) {
                _currentTrack.value = updated
            }
            val currentQueue = _queue.value.toMutableList()
            val index = currentQueue.indexOfFirst { it.id == track.id }
            if (index != -1) {
                currentQueue[index] = updated
                _queue.value = currentQueue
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


    private val _showAddToPlaylistTrack = kotlinx.coroutines.flow.MutableStateFlow<Track?>(null)
    val showAddToPlaylistTrack: kotlinx.coroutines.flow.StateFlow<Track?> = _showAddToPlaylistTrack
    fun triggerAddToPlaylist(track: Track?) { _showAddToPlaylistTrack.value = track }

    fun shareTrack(context: android.content.Context, track: Track?) {
        if (track == null) return
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(android.content.Intent.EXTRA_STREAM, android.net.Uri.parse("file://" + track.localFilePath))
        }
        context.startActivity(android.content.Intent.createChooser(intent, "Share Audio"))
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
                    
                    // Skip files belonging to user-excluded SAF folders
                    val excludedFolders = settingsRepository.settings.value.excludedFolderUris
                    if (com.example.data.settings.ExcludedFolderMatcher.isUriExcluded(uri.toString(), excludedFolders)) {
                        skipped++
                        _importState.value = ImportState.Importing(imported + skipped + failed, uris.size, displayName, errorsList.toList())
                        continue
                    }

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
        runCatching { nativeEqualizer?.release() }
        nativeEqualizer = null
        runCatching { nativeLoudnessEnhancer?.release() }
        nativeLoudnessEnhancer = null
        runCatching { nativeBassBoost?.release() }
        nativeBassBoost = null
        runCatching { nativeVirtualizer?.release() }
        nativeVirtualizer = null
        
        mediaController?.release()
        mediaController = null
        
        mediaControllerFuture?.let { 
            androidx.media3.session.MediaController.releaseFuture(it)
        }
    }

    fun createPlaylistWithTracks(name: String, uris: List<android.net.Uri>) {
        val appContext = getApplication<android.app.Application>()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            if (uris.isEmpty()) {
                val pId = repository.createPlaylist(name).toInt()
                return@launch
            }
            
            val playlistId = repository.createPlaylist(name).toInt()
            var firstArtworkUri: String? = null
            
            for (uri in uris) {
                if (!isActive) break
                val existing = repository.getTrackByUri(uri.toString())
                var trackId = existing?.id
                var coverUrl = existing?.coverUrl
                
                if (existing == null) {
                    val localFile = com.example.util.AudioFileStorage.copyFromUri(appContext, uri)
                    if (localFile != null) {
                        val metadata = com.example.util.AudioMetadataExtractor.extractFromFile(appContext, localFile)
                        val track = com.example.data.Track(
                            title = metadata.title ?: "Unknown Title",
                            artist = metadata.artist ?: "Unknown Artist",
                            album = metadata.album ?: "Unknown Album",
                            coverUrl = if (metadata.coverPath != null) "file://${metadata.coverPath}" else "",
                            localFilePath = localFile.absolutePath,
                            sourceUri = uri.toString(),
                            durationMs = metadata.durationMs,
                            mimeType = metadata.mimeType,
                            codec = metadata.codec,
                            sampleRate = metadata.sampleRate,
                            bitrate = metadata.bitrate,
                            bitDepth = metadata.bitDepth,
                            channelCount = metadata.channelCount
                        )
                        trackId = repository.insertTrack(track).toInt()
                        coverUrl = track.coverUrl
                    }
                }
                
                if (trackId != null) {
                    try {
                        repository.addTrackToPlaylist(playlistId, trackId)
                    } catch (e: Exception) {}
                    
                    if (firstArtworkUri == null && !coverUrl.isNullOrEmpty()) {
                        firstArtworkUri = coverUrl
                    }
                }
            }
            
            if (firstArtworkUri != null) {
                repository.updatePlaylistArtwork(playlistId, firstArtworkUri)
            }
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

