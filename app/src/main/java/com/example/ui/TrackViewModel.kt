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
import kotlinx.coroutines.flow.update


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
    val bandCount: Int = 5,
    val activeBands: List<Float> = List(5) { 0f },
    val bandFrequenciesHz: List<Int> = com.example.service.EqBandTables.BAND_5,
    val parametricMode: Boolean = false,
    val parametricFilters: List<com.example.service.ParametricFilter> = com.example.service.EqBandTables.DEFAULT_PARAMETRIC_FILTERS,
    val band60Hz: Float = 0f,   // -12dB to +12dB
    val band230Hz: Float = 0f,
    val band910Hz: Float = 0f,
    val band36kHz: Float = 0f,
    val band14kHz: Float = 0f,
    val customPresets: Map<String, List<Float>> = emptyMap()
) {
    companion object {
        fun fromDsp(
            cfg: com.example.service.DspConfig,
            customPresets: Map<String, List<Float>>,
        ): EqualizerState {
            val normalizedCount = com.example.service.EqBandTables.normalizeCount(cfg.bandCount)
            val resized = com.example.service.EqBandTables.interpolateGains(cfg.bandGains, normalizedCount)
            val compat5 = com.example.service.EqBandTables.interpolateGains(resized, 5)
            return EqualizerState(
                isEnabled = cfg.enabled,
                preset = cfg.presetName,
                bandCount = normalizedCount,
                activeBands = resized,
                bandFrequenciesHz = com.example.service.EqBandTables.frequenciesForCount(normalizedCount),
                parametricMode = cfg.parametricMode,
                parametricFilters = cfg.parametricFilters,
                band60Hz = compat5.getOrElse(0) { 0f },
                band230Hz = compat5.getOrElse(1) { 0f },
                band910Hz = compat5.getOrElse(2) { 0f },
                band36kHz = compat5.getOrElse(3) { 0f },
                band14kHz = compat5.getOrElse(4) { 0f },
                customPresets = customPresets,
            )
        }
    }
}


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

/**
 * UI state for resolving embedded, local `.lrc`, cached, or online lyrics.
 */
sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data class Loaded(
        val rawText: String,
        val sourceLabel: String,
        val isSynced: Boolean,
    ) : LyricsUiState
    data object NotFound : LyricsUiState
}

@kotlin.OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TrackViewModel(
    application: android.app.Application,
    private val repository: com.example.data.TrackRepository
) : androidx.lifecycle.AndroidViewModel(application) {

    private val diagnosticsExceptionHandler = com.example.util.GlobalExceptionHandler.getCoroutineExceptionHandler(application)
    private val settingsRepository = com.example.data.settings.GeetSettingsRepository.getInstance(application)
    private val dspController = com.example.service.GeetDspController.getInstance(application)
    private val onlineLyricsRepository = com.example.data.OnlineLyricsRepository(application)

    private var mediaControllerFuture: ListenableFuture<MediaController>? = null

    enum class ControllerState {
        CONNECTING, CONNECTED, FAILED, RELEASED
    }

    private val _importState = kotlinx.coroutines.flow.MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: kotlinx.coroutines.flow.StateFlow<ImportState> = _importState

    private val _controllerState = MutableStateFlow(ControllerState.CONNECTING)

    private var mediaController: MediaController? = null

    private data class PendingPlayRequest(
        val track: Track,
        val queue: List<Track>,
        val startIndex: Int,
    )

    private var progressJob: kotlinx.coroutines.Job? = null
    private var trackSyncJob: kotlinx.coroutines.Job? = null
    private var lyricsFetchJob: kotlinx.coroutines.Job? = null
    private var lastSyncedTrackId: Int? = null
    private var syncedQueueTrackIds: List<Int> = emptyList()
    private var pendingPlayRequest: PendingPlayRequest? = null
    private var consecutivePlaybackErrors: Int = 0
    @Volatile
    private var isAppInForeground: Boolean = true
    @Volatile
    private var allTracksSnapshot: List<Track> = emptyList()

    private val tracksByIdLock = Any()
    @Volatile
    private var tracksById: Map<Int, Track> = emptyMap()

    private fun mergeTracksIntoMap(items: Iterable<Track>) {
        synchronized(tracksByIdLock) {
            val next = tracksById.toMutableMap()
            items.forEach { next[it.id] = it }
            tracksById = next
        }
    }

    private fun replaceTracksMap(items: List<Track>) {
        synchronized(tracksByIdLock) {
            tracksById = items.associateBy { it.id }
        }
    }

    fun setAppForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (inForeground) {
            val controller = mediaController
            if (controller != null) {
                if (controller.isPlaying) {
                    startProgressUpdater()
                } else {
                    _playbackPositionMs.value = controller.currentPosition.coerceAtLeast(0L)
                }
            }
        } else {
            progressJob?.cancel()
            progressJob = null
        }
    }

    private val _activeLyricsState = MutableStateFlow<LyricsUiState>(LyricsUiState.Idle)
    val activeLyricsState: StateFlow<LyricsUiState> = _activeLyricsState.asStateFlow()

    private val playbackPrefs = dspController.prefs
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

    val sleepTimerEndOfSong: StateFlow<Boolean> = dspController.sleepTimerState
        .map { it.endOfSong }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val sleepTimerStopsAtMs: StateFlow<Long?> = dspController.sleepTimerState
        .map { it.stopsAtWallMs }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val sleepTimerIsFadingOut: StateFlow<Boolean> = dspController.sleepTimerState
        .map { it.isFadingOut }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    val soundCheckEnabled: StateFlow<Boolean> = playbackPrefs.soundCheckEnabled

    fun startSleepTimer(minutes: Int) {
        dspController.startSleepTimer(minutes)
    }

    fun startSleepTimerEndOfSong() {
        dspController.startSleepTimerEndOfSong()
    }

    fun cancelSleepTimer() {
        dspController.cancelSleepTimer()
    }

    fun toggleSoundCheck() {
        val next = !playbackPrefs.soundCheckEnabled.value
        dspController.setNormalizationEnabled(next)
    }

    fun toggleCrossfade() { playbackPrefs.setCrossfadeEnabled(!useCrossfade.value) }
    
    private val _useDynamicColors = MutableStateFlow(true)
    val useDynamicColors: StateFlow<Boolean> = _useDynamicColors.asStateFlow()
    
    fun toggleDynamicColors() {
        _useDynamicColors.value = !_useDynamicColors.value
    }

    val sleepTimerMinutesLeft: StateFlow<Int?> = dspController.sleepTimerState
        .map { it.minutesLeft }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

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
    val globalGainDb: StateFlow<Float> = playbackPrefs.globalGainDb
    val eqBandCount: StateFlow<Int> = playbackPrefs.eqBandCount

    val eqBypassedTemporarily: StateFlow<Boolean> = dspController.config
        .map { it.bypassHold }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val outputDeviceInfo: StateFlow<com.example.service.OutputDeviceInfo> = dspController.outputDevice
    val activeOutputDeviceName: StateFlow<String> = dspController.outputDevice
        .map { it.label }
        .stateIn(viewModelScope, SharingStarted.Eagerly, dspController.outputDevice.value.label)

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode

    private val _libraryGrouping = MutableStateFlow(LibraryGrouping.TRACKS)
    val libraryGrouping: StateFlow<LibraryGrouping> = _libraryGrouping

    val equalizerState: StateFlow<EqualizerState> = kotlinx.coroutines.flow.combine(
        dspController.config,
        dspController.customPresets,
    ) { cfg, presets ->
        EqualizerState.fromDsp(cfg, presets)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = EqualizerState.fromDsp(dspController.config.value, dspController.customPresets.value),
    )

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
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            repository.allTracks.collect { list ->
                allTracksSnapshot = list
                replaceTracksMap(list)
                val active = _currentTrack.value
                if (active != null) {
                    val fresh = tracksById[active.id]
                    if (fresh != null && fresh != active) {
                        var lyricsChanged = false
                        _currentTrack.update { cur ->
                            if (cur != null && cur.id == fresh.id && cur != fresh) {
                                lyricsChanged = fresh.lyrics != cur.lyrics
                                fresh
                            } else {
                                cur
                            }
                        }
                        if (lyricsChanged) {
                            requestLyricsResolution(fresh)
                        }
                    }
                }
            }
        }

        // Re-evaluate online lyrics when user toggles auto-fetch or provider switches
        viewModelScope.launch(diagnosticsExceptionHandler) {
            var lastOptions: com.example.data.LyricsFetchOptions? = null
            settingsRepository.settings.collect { s ->
                val nextOpts = com.example.data.LyricsFetchOptions(
                    autoFetchOnline = s.lyricsAutoFetchOnline,
                    enableZarzLrc = s.lyricsEnableZarzLrc,
                    enableLrcLib = s.lyricsEnableLrcLib,
                    enableLyricsPlus = s.lyricsEnableLyricsPlus,
                    preferSynced = s.lyricsPreferSynced,
                )
                if (lastOptions != null && lastOptions != nextOpts) {
                    _currentTrack.value?.let { requestLyricsResolution(it, nextOpts) }
                }
                lastOptions = nextOpts
            }
        }

        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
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

        // Prune expired listening history non-destructively when HistoryRetention is configured
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            pruneExpiredHistoryIfNeeded()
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

                    viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main.immediate) {
                        try {
                            settingsRepository.isLoaded.first { it }
                            val savedSettings = settingsRepository.settings.value
                            val serviceAlreadyActive = controller.currentMediaItem != null
                            if (savedSettings.rememberShuffleRepeat && !serviceAlreadyActive) {
                                controller.shuffleModeEnabled = savedSettings.savedShuffleEnabled
                                controller.repeatMode = when (savedSettings.savedRepeatMode) {
                                    1 -> Player.REPEAT_MODE_ALL
                                    2 -> Player.REPEAT_MODE_ONE
                                    else -> Player.REPEAT_MODE_OFF
                                }
                            }
                            val targetSpeed = savedSettings.defaultPlaybackSpeed.coerceIn(0.5f, 2.0f)
                            if (targetSpeed != 1.0f && !serviceAlreadyActive) {
                                _playbackSpeed.value = targetSpeed
                                controller.setPlaybackParameters(PlaybackParameters(targetSpeed))
                            }
                        } catch (e: Throwable) {
                            android.util.Log.w("TrackViewModel", "Initial settings sync error: ${e.message}")
                        }
                    }

                    try {
                        _isShuffleEnabled.value = controller.shuffleModeEnabled
                        _repeatMode.value = when (controller.repeatMode) {
                            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                            else -> RepeatMode.OFF
                        }
                        _isPlaying.value = controller.isPlaying
                    } catch (e: Throwable) {
                        android.util.Log.w("TrackViewModel", "Initial controller state read error: ${e.message}")
                    }

                    try {
                        reconcileActiveTrackWithController(controller, recordHistory = false)
                    } catch (e: Throwable) {
                        android.util.Log.w("TrackViewModel", "Initial media item check error: ${e.message}")
                    }

                    if (controller.isPlaying && isAppInForeground) {
                        startProgressUpdater()
                    } else {
                        _playbackPositionMs.value = controller.currentPosition.coerceAtLeast(0L)
                    }

                    controller.addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            _isPlaying.value = isPlaying
                            if (isPlaying && isAppInForeground) {
                                startProgressUpdater()
                            } else {
                                progressJob?.cancel()
                                progressJob = null
                                _playbackPositionMs.value = controller.currentPosition.coerceAtLeast(0L)
                            }
                        }

                        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                            super.onMediaItemTransition(mediaItem, reason)
                            android.util.Log.i("GeetPlayback", "onMediaItemTransition: reason=$reason, mediaId=${mediaItem?.mediaId}")
                            val naturalEnd = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                                reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                            if (naturalEnd && dspController.consumeEndOfSongTimer()) {
                                controller.pause()
                                controller.seekTo(0)
                                _isPlaying.value = false
                                return
                            }
                            val id = mediaItem?.mediaId?.toIntOrNull() ?: return
                            resolveAndApplyTrack(
                                trackId = id,
                                controller = controller,
                                recordHistory = playbackPrefs.saveMusicHistory.value,
                            )
                        }

                        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                            reconcileActiveTrackWithController(controller, recordHistory = false)
                        }

                        override fun onPositionDiscontinuity(
                            oldPosition: Player.PositionInfo,
                            newPosition: Player.PositionInfo,
                            reason: Int,
                        ) {
                            reconcileActiveTrackWithController(controller, recordHistory = false)
                        }

                        override fun onPlaybackStateChanged(state: Int) {
                            _isBuffering.value = state == Player.STATE_BUFFERING
                            if (state == Player.STATE_READY) {
                                consecutivePlaybackErrors = 0
                            }
                            if (state == Player.STATE_ENDED && dspController.consumeEndOfSongTimer()) {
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
                            consecutivePlaybackErrors++

                            val autoSkip = settingsRepository.settings.value.autoSkipFailedTracks
                            val isUnreadable = error.errorCode == androidx.media3.common.PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND
                            val maxSkips = minOf(_queue.value.size.coerceAtLeast(1), 3)
                            val shouldSkip = (autoSkip || isUnreadable) && consecutivePlaybackErrors < maxSkips
                            if (shouldSkip) {
                                playNext()
                            }

                            viewModelScope.launch(kotlinx.coroutines.Dispatchers.Main) {
                                val msg = when {
                                    shouldSkip -> "Skipping unreadable track"
                                    consecutivePlaybackErrors >= maxSkips -> "Stopped after repeated unreadable tracks"
                                    else -> "Playback error: ${error.message}"
                                }
                                android.widget.Toast.makeText(getApplication(), msg, android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    })

                    val pending = pendingPlayRequest
                    pendingPlayRequest = null
                    if (pending != null) {
                        playTrackInternal(pending.track, pending.queue, pending.startIndex)
                    } else {
                        _currentTrack.value?.let { track ->
                            if (_isPlaying.value && controller.currentMediaItem == null) {
                                playTrack(track)
                            }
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

    private fun currentLyricsOptions(): com.example.data.LyricsFetchOptions {
        val s = settingsRepository.settings.value
        return com.example.data.LyricsFetchOptions(
            autoFetchOnline = s.lyricsAutoFetchOnline,
            enableZarzLrc = s.lyricsEnableZarzLrc,
            enableLrcLib = s.lyricsEnableLrcLib,
            enableLyricsPlus = s.lyricsEnableLyricsPlus,
            preferSynced = s.lyricsPreferSynced,
        )
    }

    private fun requestLyricsResolution(
        track: Track,
        options: com.example.data.LyricsFetchOptions = currentLyricsOptions(),
    ) {
        lyricsFetchJob?.cancel()
        val embedded = track.lyrics?.trim()
        if (!embedded.isNullOrEmpty()) {
            _activeLyricsState.value = LyricsUiState.Loaded(
                rawText = embedded,
                sourceLabel = "Embedded",
                isSynced = com.example.data.OnlineLyricsRepository.isLrcSynced(embedded),
            )
            return
        }
        _activeLyricsState.value = LyricsUiState.Loading
        val requestedTrackId = track.id
        lyricsFetchJob = viewModelScope.launch {
            val resolved = onlineLyricsRepository.resolveLyrics(track, options)
            if (_currentTrack.value?.id != requestedTrackId) return@launch
            _activeLyricsState.value = if (resolved != null) {
                LyricsUiState.Loaded(
                    rawText = resolved.rawText,
                    sourceLabel = resolved.sourceLabel,
                    isSynced = resolved.isSynced,
                )
            } else {
                LyricsUiState.NotFound
            }
        }
    }

    fun retryFetchLyrics() {
        _currentTrack.value?.let { requestLyricsResolution(it) }
    }

    private fun applyResolvedTrack(track: Track, recordHistory: Boolean) {
        val changed = _currentTrack.value?.id != track.id
        _currentTrack.value = track
        lastSyncedTrackId = track.id
        com.example.util.AppDiagnostics.currentTrackName = track.title
        if (changed) {
            loadPerSongDspState(track.id)
            requestLyricsResolution(track)
        }
        if (recordHistory) {
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                repository.updateLastPlayed(track.id, System.currentTimeMillis())
                pruneExpiredHistoryIfNeeded()
            }
        }
    }

    private fun resolveTrackInMemory(trackId: Int): Track? {
        return tracksById[trackId]
            ?: _queue.value.firstOrNull { it.id == trackId }
            ?: tracks.value.firstOrNull { it.id == trackId }
    }

    private fun resolveAndApplyTrack(
        trackId: Int,
        controller: MediaController,
        recordHistory: Boolean,
    ) {
        val cached = resolveTrackInMemory(trackId)
        if (cached != null) {
            trackSyncJob?.cancel()
            if (shouldApplyResolvedTrack(controller.currentMediaItem?.mediaId, cached.id)) {
                applyResolvedTrack(cached, recordHistory)
            }
            return
        }
        trackSyncJob?.cancel()
        trackSyncJob = viewModelScope.launch {
            val tracksList = repository.allTracks.first()
            tracksById = tracksList.associateBy { it.id }
            val resolved = tracksById[trackId] ?: return@launch
            if (!shouldApplyResolvedTrack(mediaController?.currentMediaItem?.mediaId, resolved.id)) {
                return@launch
            }
            applyResolvedTrack(resolved, recordHistory)
        }
    }

    private fun reconcileActiveTrackWithController(
        controller: MediaController,
        recordHistory: Boolean,
    ) {
        val activeId = controller.currentMediaItem?.mediaId?.toIntOrNull() ?: return
        if (_currentTrack.value?.id != activeId || lastSyncedTrackId != activeId) {
            resolveAndApplyTrack(activeId, controller, recordHistory)
        }
    }

    private suspend fun pruneExpiredHistoryIfNeeded() {
        val days = settingsRepository.settings.value.historyRetention.days ?: return
        val cutoffMs = System.currentTimeMillis() - days.toLong() * 86_400_000L
        runCatching { repository.pruneHistoryOlderThan(cutoffMs) }
    }

    private fun buildMediaItem(track: Track): MediaItem {
        val metadataBuilder = androidx.media3.common.MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setGenre(track.genre)
        if (track.coverUrl.isNotBlank()) {
            runCatching { Uri.parse(track.coverUrl) }.getOrNull()?.let {
                metadataBuilder.setArtworkUri(it)
            }
        }
        return MediaItem.Builder()
            .setMediaId(track.id.toString())
            .setUri(Uri.fromFile(java.io.File(track.localFilePath)))
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private fun isPlayerQueueSynced(controller: MediaController, targetQueue: List<Track>): Boolean {
        val targetIds = targetQueue.map { it.id }
        if (syncedQueueTrackIds != targetIds) return false
        if (controller.mediaItemCount != targetQueue.size) return false
        for (i in targetQueue.indices) {
            if (controller.getMediaItemAt(i).mediaId != targetQueue[i].id.toString()) {
                return false
            }
        }
        return true
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun playPlaylist(playlistId: Long) {
        viewModelScope.launch {
            val tracksList = repository.getTracksForPlaylist(playlistId.toInt()).first()
            if (tracksList.isNotEmpty()) {
                playQueue(tracksList, 0)
            }
        }
    }

    fun playQueue(tracksList: List<Track>, startIndex: Int = 0) {
        if (tracksList.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracksList.lastIndex)
        mergeTracksIntoMap(tracksList)
        _queue.value = tracksList
        playTrackInternal(tracksList[safeIndex], tracksList, safeIndex)
    }

    fun syncPlayerState() {
        val controller = mediaController ?: return
        reconcileActiveTrackWithController(controller, recordHistory = false)
        _isPlaying.value = controller.isPlaying
    }

    fun playTrack(track: Track) {
        val currentList = if (_queue.value.isNotEmpty()) _queue.value else allTracksSnapshot.ifEmpty { tracks.value }
        val existingIdx = currentList.indexOfFirst { it.id == track.id }
        val targetQueue = if (existingIdx != -1) currentList else listOf(track) + currentList
        val targetIndex = computeAtomicQueueTargetIndex(
            queueTrackIds = targetQueue.map { it.id },
            targetTrackId = track.id,
            fallbackIndex = 0,
        )
        mergeTracksIntoMap(targetQueue)
        if (targetQueue !== _queue.value) {
            _queue.value = targetQueue
        }
        playTrackInternal(track, targetQueue, targetIndex)
    }

    private fun playTrackInternal(
        track: Track,
        targetQueue: List<Track>,
        targetIndex: Int,
    ) {
        android.util.Log.i("GeetPlayback", "playTrack requested for track: ${track.title} (${track.id}) at index=$targetIndex")
        trackSyncJob?.cancel()
        val safeIndex = targetIndex.coerceIn(0, (targetQueue.size - 1).coerceAtLeast(0))

        _progress.value = 0f
        _playbackPositionMs.value = 0L
        applyResolvedTrack(track, recordHistory = playbackPrefs.saveMusicHistory.value)

        val controller = mediaController
        if (controller == null) {
            pendingPlayRequest = PendingPlayRequest(track, targetQueue, safeIndex)
            android.util.Log.w("GeetPlayback", "Controller not yet connected; queued pending playback for ${track.title}")
            return
        }

        pendingPlayRequest = null
        crossfadeJob?.cancel()
        val shouldCrossfade = useCrossfade.value && controller.isPlaying
        val applyAtomicQueueAndPlay: () -> Unit = {
            if (!isPlayerQueueSynced(controller, targetQueue)) {
                val mediaItems = targetQueue.map { buildMediaItem(it) }
                controller.setMediaItems(mediaItems, safeIndex, androidx.media3.common.C.TIME_UNSET)
                syncedQueueTrackIds = targetQueue.map { it.id }
            } else {
                controller.seekToDefaultPosition(safeIndex)
            }
            applyPlaybackParameters()
            controller.volume = dspController.sleepFadeFactor.value
            controller.prepare()
            controller.play()
            if (isAppInForeground) startProgressUpdater()
        }

        if (!shouldCrossfade) {
            applyAtomicQueueAndPlay()
            return
        }

        // Equal-power sin/cos crossfade multiplied by sleep timer fade factor.
        crossfadeJob = viewModelScope.launch {
            val fadeMs = (playbackPrefs.crossfadeDurationMs.value / 2).toLong().coerceIn(80L, 2500L)
            val startOut = android.os.SystemClock.uptimeMillis()
            while (isActive) {
                val t = ((android.os.SystemClock.uptimeMillis() - startOut).toFloat() / fadeMs).coerceIn(0f, 1f)
                val xfade = kotlin.math.cos(t * (Math.PI.toFloat() * 0.5f)).coerceIn(0f, 1f)
                controller.volume = (xfade * dspController.sleepFadeFactor.value).coerceIn(0f, 1f)
                if (t >= 1f) break
                delay(16L)
            }
            controller.volume = 0f

            if (!isPlayerQueueSynced(controller, targetQueue)) {
                val mediaItems = targetQueue.map { buildMediaItem(it) }
                controller.setMediaItems(mediaItems, safeIndex, androidx.media3.common.C.TIME_UNSET)
                syncedQueueTrackIds = targetQueue.map { it.id }
            } else {
                controller.seekToDefaultPosition(safeIndex)
            }
            applyPlaybackParameters()
            controller.prepare()
            controller.play()
            if (isAppInForeground) startProgressUpdater()

            val startIn = android.os.SystemClock.uptimeMillis()
            while (isActive) {
                val t = ((android.os.SystemClock.uptimeMillis() - startIn).toFloat() / fadeMs).coerceIn(0f, 1f)
                val xfade = kotlin.math.sin(t * (Math.PI.toFloat() * 0.5f)).coerceIn(0f, 1f)
                controller.volume = (xfade * dspController.sleepFadeFactor.value).coerceIn(0f, 1f)
                if (t >= 1f) break
                delay(16L)
            }
            controller.volume = dspController.sleepFadeFactor.value.coerceIn(0f, 1f)
        }
    }

    private fun syncQueueToPlayer(startIndex: Int = 0) {
        val controller = mediaController ?: return
        val currentList = if (_queue.value.isNotEmpty()) _queue.value else allTracksSnapshot.ifEmpty { tracks.value }
        val safeIndex = if (currentList.isNotEmpty()) startIndex.coerceIn(0, currentList.lastIndex) else 0
        android.util.Log.i("GeetPlayback", "Syncing queue to ExoPlayer, size=${currentList.size}, startIndex=$safeIndex")
        val mediaItems = currentList.map { buildMediaItem(it) }
        controller.setMediaItems(mediaItems, safeIndex, androidx.media3.common.C.TIME_UNSET)
        syncedQueueTrackIds = currentList.map { it.id }
    }

    private var crossfadeJob: kotlinx.coroutines.Job? = null

    private fun startProgressUpdater() {
        progressJob?.cancel()
        if (!isAppInForeground) return
        progressJob = viewModelScope.launch {
            while (isActive) {
                val controller = mediaController ?: break
                if (!controller.isPlaying) {
                    _playbackPositionMs.value = controller.currentPosition.coerceAtLeast(0L)
                    break
                }
                if (crossfadeJob?.isActive != true) {
                    reconcileActiveTrackWithController(controller, recordHistory = false)
                }
                val pos = controller.currentPosition.coerceAtLeast(0L)
                val dur = controller.duration
                if (dur > 0 && dur != androidx.media3.common.C.TIME_UNSET) {
                    _progress.value = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                }
                _playbackPositionMs.value = pos
                delay(100L)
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
        dspController.setEnabled(enabled)
    }

    fun updateEqualizerBand(bandIndex: Int, value: Float) {
        dspController.setBandGain(bandIndex, value)
    }

    fun applyEqualizerPreset(presetName: String) {
        val pearMatch = PEAR_EQ_PRESETS.firstOrNull {
            it.label.equals(presetName, ignoreCase = true) || it.id.equals(presetName, ignoreCase = true)
        }
        val customMatch = dspController.customPresets.value[presetName]
        when {
            pearMatch != null && pearMatch.id == "off" -> {
                dspController.setAllBands(List(5) { 0f }, "Off", enabled = false)
            }
            pearMatch != null -> {
                dspController.setAllBands(pearMatch.gains, pearMatch.label, enabled = true)
            }
            customMatch != null -> {
                dspController.setAllBands(customMatch, presetName, enabled = true)
            }
            else -> when (presetName) {
                "Bass Boost" -> dspController.setAllBands(listOf(6f, 3f, 0f, 0f, 0f), "Bass Booster", enabled = true)
                "Rock" -> dspController.setAllBands(listOf(6f, 3f, -1f, 4f, 7f), "Rock", enabled = true)
                "Pop" -> dspController.setAllBands(listOf(2f, 4f, 6f, 3f, 1f), "Pop", enabled = true)
                "Jazz" -> dspController.setAllBands(listOf(4f, 2f, -2f, 3f, 5f), "Jazz", enabled = true)
                else -> dspController.setAllBands(List(5) { 0f }, "Off", enabled = false)
            }
        }
    }

    fun saveCustomEqualizerPreset(name: String) {
        dspController.saveCustomPreset(name)
    }

    fun deleteCustomEqualizerPreset(name: String) {
        dspController.deleteCustomPreset(name)
    }

    fun setEqPreampDb(db: Float) {
        dspController.setPreampDb(db)
    }

    fun setGlobalGainDb(db: Float) {
        dspController.setGlobalGainDb(db)
    }

    fun setBassBoostStrength(strength: Int) {
        dspController.setBassBoostStrength(strength)
    }

    fun setVirtualizerStrength(strength: Int) {
        dspController.setVirtualizerStrength(strength)
    }

    fun setEqBandCountMode(count: Int) {
        dspController.setBandCount(count)
    }

    fun setEqParametricMode(enabled: Boolean) {
        dspController.setParametricMode(enabled)
    }

    fun upsertParametricFilter(index: Int, filter: com.example.service.ParametricFilter) {
        dspController.upsertParametricFilter(index, filter)
    }

    fun addParametricFilter() {
        dspController.addParametricFilter()
    }

    fun removeParametricFilter(index: Int) {
        dspController.removeParametricFilter(index)
    }

    fun resetEqualizerFlat() {
        dspController.resetFlat()
    }

    fun setEqBypassHold(holding: Boolean) {
        dspController.setBypassHold(holding)
    }

    fun setPlaybackGainDb(db: Float) {
        val clamped = db.coerceIn(-12f, 12f)
        _playbackGainDb.value = clamped
        val trackId = _currentTrack.value?.id
        if (_rememberGainForSong.value && trackId != null) {
            playbackPrefs.setSongGainDb(trackId, clamped)
        }
        dspController.setTrackGainDb(clamped)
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
        dspController.setTrackGainDb(_playbackGainDb.value)

        val savedSpeed = playbackPrefs.getSongSpeed(trackId)
        val savedPitch = playbackPrefs.getSongPitchSemitones(trackId)
        _rememberTempoForSong.value = savedSpeed != null || savedPitch != null
        _playbackSpeed.value = savedSpeed ?: settingsRepository.settings.value.defaultPlaybackSpeed.coerceIn(0.5f, 2.0f)
        _playbackPitchSemitones.value = savedPitch ?: 0f
        _songBpm.value = playbackPrefs.getSongBpm(trackId)

        applyPlaybackParameters()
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
        return dspController.refreshOutputDevice(context).label
    }

    fun getDeviceEqBandFrequenciesHz(): List<Int> {
        return com.example.service.EqBandTables.frequenciesForCount(dspController.config.value.bandCount)
    }

    /**
     * Builds a local smart radio station starting with [seedTrack], followed by shuffled
     * tracks matching the same artist, album, or genre, then the remaining library.
     */
    fun startStation(seedTrack: Track) {
        val all = allTracksSnapshot.ifEmpty { tracks.value }
        if (all.isEmpty()) return
        val seedArtist = seedTrack.artist.trim().lowercase(java.util.Locale.ROOT)
        val seedAlbum = seedTrack.album.trim().lowercase(java.util.Locale.ROOT)
        val seedGenre = seedTrack.genre.trim().lowercase(java.util.Locale.ROOT)
        val others = all.filter { it.id != seedTrack.id }
        val related = others.filter { t ->
            (seedArtist.isNotEmpty() && t.artist.trim().lowercase(java.util.Locale.ROOT) == seedArtist) ||
                (seedAlbum.isNotEmpty() && t.album.trim().lowercase(java.util.Locale.ROOT) == seedAlbum) ||
                (seedGenre.isNotEmpty() && t.genre.trim().lowercase(java.util.Locale.ROOT) == seedGenre)
        }.shuffled()
        val relatedIds = related.map { it.id }.toSet()
        val remaining = others.filter { it.id !in relatedIds }.shuffled()
        playQueue(listOf(seedTrack) + related + remaining, 0)
    }

    fun enqueueNext(track: Track) {
        val controller = mediaController
        val priorQueue = if (_queue.value.isNotEmpty()) _queue.value else allTracksSnapshot.ifEmpty { tracks.value }
        val baseQueue = priorQueue.toMutableList()
        if (settingsRepository.settings.value.preventDuplicateQueue && baseQueue.any { it.id == track.id }) {
            return
        }
        val activeIdx = if (controller != null && isPlayerQueueSynced(controller, priorQueue) && controller.currentMediaItemIndex in baseQueue.indices) {
            controller.currentMediaItemIndex
        } else {
            currentTrack.value?.let { cur -> baseQueue.indexOfFirst { it.id == cur.id } } ?: -1
        }
        val insertIndex = if (activeIdx != -1) (activeIdx + 1).coerceAtMost(baseQueue.size) else 0
        baseQueue.add(insertIndex, track)
        mergeTracksIntoMap(listOf(track))
        _queue.value = baseQueue
        if (controller != null) {
            if (isPlayerQueueSynced(controller, priorQueue)) {
                val safePlayerIdx = insertIndex.coerceIn(0, controller.mediaItemCount)
                controller.addMediaItem(safePlayerIdx, buildMediaItem(track))
            } else {
                val keepIdx = activeIdx.coerceAtLeast(0).coerceAtMost(baseQueue.lastIndex)
                controller.setMediaItems(baseQueue.map { buildMediaItem(it) }, keepIdx, controller.currentPosition)
            }
            syncedQueueTrackIds = baseQueue.map { it.id }
        }
    }

    fun enqueue(track: Track) {
        val priorQueue = if (_queue.value.isNotEmpty()) _queue.value else allTracksSnapshot.ifEmpty { tracks.value }
        val baseQueue = priorQueue.toMutableList()
        if (settingsRepository.settings.value.preventDuplicateQueue && baseQueue.any { it.id == track.id }) {
            return
        }
        baseQueue.add(track)
        mergeTracksIntoMap(listOf(track))
        _queue.value = baseQueue
        mediaController?.let { controller ->
            if (isPlayerQueueSynced(controller, priorQueue)) {
                controller.addMediaItem(buildMediaItem(track))
            } else {
                val keepIdx = _currentTrack.value?.let { cur -> baseQueue.indexOfFirst { it.id == cur.id } }?.coerceAtLeast(0) ?: 0
                controller.setMediaItems(baseQueue.map { buildMediaItem(it) }, keepIdx, controller.currentPosition)
            }
            syncedQueueTrackIds = baseQueue.map { it.id }
        }
    }

    fun playNext() {
        val controller = mediaController
        crossfadeJob?.cancel()
        if (controller != null && controller.hasNextMediaItem()) {
            controller.volume = dspController.sleepFadeFactor.value
            controller.seekToNext()
            controller.play()
        }
    }

    fun playPrevious() {
        val controller = mediaController
        crossfadeJob?.cancel()
        if (controller != null) {
            controller.volume = dspController.sleepFadeFactor.value
            val posMs = controller.currentPosition.coerceAtLeast(0L)
            if (posMs > 3000L || !controller.hasPreviousMediaItem()) {
                controller.seekTo(0)
                _progress.value = 0f
                _playbackPositionMs.value = 0L
            } else {
                controller.seekToPrevious()
                controller.play()
            }
        }
    }

    fun setQueue(newQueue: List<Track>) {
        mergeTracksIntoMap(newQueue)
        _queue.value = newQueue
        syncQueueToPlayer()
    }

    fun reorderQueue(fromIndex: Int, toIndex: Int) {
        moveQueueItem(fromIndex, toIndex)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (fromIndex in currentQueue.indices && toIndex in currentQueue.indices && fromIndex != toIndex) {
            val priorQueue = currentQueue.toList()
            val item = currentQueue.removeAt(fromIndex)
            currentQueue.add(toIndex, item)
            _queue.value = currentQueue
            mediaController?.let { controller ->
                if (isPlayerQueueSynced(controller, priorQueue) &&
                    fromIndex < controller.mediaItemCount && toIndex < controller.mediaItemCount
                ) {
                    controller.moveMediaItem(fromIndex, toIndex)
                } else {
                    val curId = _currentTrack.value?.id
                    val keepIdx = currentQueue.indexOfFirst { it.id == curId }.coerceAtLeast(0)
                    controller.setMediaItems(currentQueue.map { buildMediaItem(it) }, keepIdx, controller.currentPosition)
                }
                syncedQueueTrackIds = currentQueue.map { it.id }
            }
        }
    }

    fun swapQueueItems(idx1: Int, idx2: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (idx1 !in currentQueue.indices || idx2 !in currentQueue.indices || idx1 == idx2) return
        val priorQueue = currentQueue.toList()

        val temp = currentQueue[idx1]
        currentQueue[idx1] = currentQueue[idx2]
        currentQueue[idx2] = temp
        _queue.value = currentQueue

        val minIdx = minOf(idx1, idx2)
        val maxIdx = maxOf(idx1, idx2)

        mediaController?.let { controller ->
            if (isPlayerQueueSynced(controller, priorQueue) && maxIdx < controller.mediaItemCount) {
                if (maxIdx - minIdx == 1) {
                    controller.moveMediaItem(maxIdx, minIdx)
                } else {
                    controller.moveMediaItem(maxIdx, minIdx)
                    controller.moveMediaItem(minIdx + 1, maxIdx)
                }
            } else {
                val curId = _currentTrack.value?.id
                val keepIdx = currentQueue.indexOfFirst { it.id == curId }.coerceAtLeast(0)
                controller.setMediaItems(currentQueue.map { buildMediaItem(it) }, keepIdx, controller.currentPosition)
            }
            syncedQueueTrackIds = currentQueue.map { it.id }
        }
    }

    fun removeFromQueue(track: Track) {
        val index = _queue.value.indexOfFirst { it.id == track.id }
        if (index != -1) removeFromQueueAt(index)
    }

    fun removeFromQueueAt(index: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (index in currentQueue.indices) {
            val priorQueue = currentQueue.toList()
            currentQueue.removeAt(index)
            _queue.value = currentQueue
            mediaController?.let { controller ->
                if (isPlayerQueueSynced(controller, priorQueue) && index < controller.mediaItemCount) {
                    controller.removeMediaItem(index)
                    syncedQueueTrackIds = currentQueue.map { it.id }
                } else if (currentQueue.isEmpty()) {
                    controller.clearMediaItems()
                    syncedQueueTrackIds = emptyList()
                } else {
                    val curId = _currentTrack.value?.id
                    val keepIdx = currentQueue.indexOfFirst { it.id == curId }.coerceAtLeast(0)
                    controller.setMediaItems(currentQueue.map { buildMediaItem(it) }, keepIdx, controller.currentPosition)
                    syncedQueueTrackIds = currentQueue.map { it.id }
                }
            }
        }
    }

    fun insertQueueItem(index: Int, track: Track) {
        val currentQueue = _queue.value.toMutableList()
        val priorQueue = currentQueue.toList()
        val target = index.coerceIn(0, currentQueue.size)
        currentQueue.add(target, track)
        mergeTracksIntoMap(listOf(track))
        _queue.value = currentQueue
        mediaController?.let { controller ->
            if (isPlayerQueueSynced(controller, priorQueue)) {
                controller.addMediaItem(target.coerceIn(0, controller.mediaItemCount), buildMediaItem(track))
            } else {
                val curId = _currentTrack.value?.id
                val keepIdx = currentQueue.indexOfFirst { it.id == curId }.coerceAtLeast(0)
                controller.setMediaItems(currentQueue.map { buildMediaItem(it) }, keepIdx, controller.currentPosition)
            }
            syncedQueueTrackIds = currentQueue.map { it.id }
        }
    }

    fun clearQueue() {
        crossfadeJob?.cancel()
        _queue.value = emptyList()
        syncedQueueTrackIds = emptyList()
        mediaController?.apply {
            volume = dspController.sleepFadeFactor.value
            clearMediaItems()
        }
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
                controller.volume = dspController.sleepFadeFactor.value
                controller.play()
                _isPlaying.value = true
                if (isAppInForeground) startProgressUpdater()
            }
        } else {
            _currentTrack.value?.let { pending ->
                val q = _queue.value.ifEmpty { listOf(pending) }
                val idx = q.indexOfFirst { it.id == pending.id }.coerceAtLeast(0)
                pendingPlayRequest = PendingPlayRequest(pending, q, idx)
            }
        }
    }

    fun updateProgress(p: Float) {
        if (!p.isFinite()) return
        val clamped = p.coerceIn(0f, 1f)
        _progress.value = clamped
        val controller = mediaController
        val dur = controller?.duration ?: androidx.media3.common.C.TIME_UNSET
        if (controller != null && dur > 0L && dur != androidx.media3.common.C.TIME_UNSET) {
            val targetMs = (clamped * dur).toLong().coerceIn(0L, dur)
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

    fun seekBackByInterval() {
        val intervalMs = settingsRepository.settings.value.seekIntervalSeconds.coerceIn(5, 60) * 1000L
        val pos = mediaController?.currentPosition ?: _playbackPositionMs.value
        seekToMs(pos - intervalMs)
    }

    fun seekForwardByInterval() {
        val intervalMs = settingsRepository.settings.value.seekIntervalSeconds.coerceIn(5, 60) * 1000L
        val pos = mediaController?.currentPosition ?: _playbackPositionMs.value
        seekToMs(pos + intervalMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = if (speed.isFinite()) speed.coerceIn(0.5f, 2.0f) else 1.0f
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
        val s = _playbackSpeed.value
        val newSpeed = when {
            s < 0.7f -> 0.75f
            s < 0.95f -> 1.0f
            s < 1.2f -> 1.25f
            s < 1.45f -> 1.5f
            s < 1.9f -> 2.0f
            else -> 0.5f
        }
        setPlaybackSpeed(newSpeed)
    }

    fun updateTrackLyrics(trackId: Int, lyrics: String) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            repository.updateLyrics(trackId, lyrics)
            val updated = _currentTrack.value?.takeIf { it.id == trackId }?.copy(lyrics = lyrics)
            if (updated != null) {
                _currentTrack.update { cur -> if (cur?.id == trackId) updated else cur }
                requestLyricsResolution(updated)
            }
        }
    }

    fun toggleSpeedDial(track: Track) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            val latest = repository.getTrackById(track.id.toLong()) ?: track
            val newPinned = !latest.isPinned
            val updated = latest.copy(isPinned = newPinned)
            repository.updatePinned(latest.id, newPinned)
            mergeTracksIntoMap(listOf(updated))
            _currentTrack.update { cur -> if (cur?.id == updated.id) updated else cur }
            _queue.update { q -> q.map { if (it.id == updated.id) updated else it } }
        }
    }

    fun addToLibrary(track: Track) {
        Toast.makeText(getApplication(), "${track.title} added to Library", Toast.LENGTH_SHORT).show()
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            val latest = repository.getTrackById(track.id.toLong()) ?: track
            val newFav = !latest.isFavorite
            val updated = latest.copy(isFavorite = newFav)
            repository.updateFavorite(latest.id, newFav)
            mergeTracksIntoMap(listOf(updated))
            _currentTrack.update { cur -> if (cur?.id == updated.id) updated else cur }
            _queue.update { q -> q.map { if (it.id == updated.id) updated else it } }
        }
    }

    fun uploadLyrics(context: Context, uri: Uri) {
        val appContext = context.applicationContext ?: context
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            try {
                val text = appContext.contentResolver.openInputStream(uri)?.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(4096)
                    var total = 0
                    val maxBytes = 2 * 1024 * 1024
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        total += read
                        if (total > maxBytes) break
                        out.write(buf, 0, read)
                    }
                    out.toString(Charsets.UTF_8.name()).removePrefix("\uFEFF")
                }
                if (!text.isNullOrBlank()) {
                    _currentTrack.value?.let { track ->
                        repository.updateLyrics(track.id, text)
                        val updated = track.copy(lyrics = text)
                        _currentTrack.update { cur -> if (cur?.id == track.id) updated else cur }
                        requestLyricsResolution(updated)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("TrackViewModel", "Failed to upload lyrics: ${e.message}")
            }
        }
    }


    private val _showAddToPlaylistTrack = kotlinx.coroutines.flow.MutableStateFlow<Track?>(null)
    val showAddToPlaylistTrack: kotlinx.coroutines.flow.StateFlow<Track?> = _showAddToPlaylistTrack
    fun triggerAddToPlaylist(track: Track?) { _showAddToPlaylistTrack.value = track }

    fun shareTrack(context: android.content.Context, track: Track?) {
        if (track == null) return
        val shareUri: Uri = runCatching {
            val file = java.io.File(track.localFilePath)
            if (file.isFile) {
                androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
            } else {
                track.sourceUri?.takeIf { it.startsWith("content://") }?.let { Uri.parse(it) }
            }
        }.getOrNull() ?: run {
            Toast.makeText(context, "Unable to share audio file", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = track.mimeType?.takeIf { it.startsWith("audio/") } ?: "audio/*"
            putExtra(android.content.Intent.EXTRA_STREAM, shareUri)
            putExtra(android.content.Intent.EXTRA_TEXT, "${track.title} — ${track.artist}")
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = android.content.ClipData.newRawUri(track.title, shareUri)
        }
        runCatching {
            context.startActivity(android.content.Intent.createChooser(intent, "Share Audio"))
        }.onFailure {
            Toast.makeText(context, "No app available to share audio", Toast.LENGTH_SHORT).show()
        }
    }

    fun deleteTrack(track: Track) {
        viewModelScope.launch {
            crossfadeJob?.cancel()
            repository.deleteTrack(track)
            val remaining = _queue.value.filterNot { it.id == track.id }
            val removedFromQueue = remaining.size != _queue.value.size
            _queue.value = remaining
            if (removedFromQueue) {
                mediaController?.let { controller ->
                    if (remaining.isEmpty()) {
                        controller.clearMediaItems()
                        syncedQueueTrackIds = emptyList()
                    } else {
                        val curId = _currentTrack.value?.id?.takeIf { it != track.id }
                        val keepIdx = remaining.indexOfFirst { it.id == curId }.coerceAtLeast(0)
                        controller.setMediaItems(remaining.map { buildMediaItem(it) }, keepIdx, if (curId != null) controller.currentPosition else 0L)
                        syncedQueueTrackIds = remaining.map { it.id }
                    }
                }
            }
            if (_currentTrack.value?.id == track.id) {
                mediaController?.stop()
                _isPlaying.value = false
                _currentTrack.value = null
                lastSyncedTrackId = null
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
        trackSyncJob?.cancel()
        lyricsFetchJob?.cancel()
        mediaController?.release()
        mediaController = null
        _controllerState.value = ControllerState.RELEASED
        mediaControllerFuture?.let {
            androidx.media3.session.MediaController.releaseFuture(it)
        }
    }

    fun createPlaylistWithTracks(name: String, uris: List<android.net.Uri>) {
        val appContext = getApplication<android.app.Application>()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO + diagnosticsExceptionHandler) {
            val playlistId = repository.createPlaylist(name.trim().ifBlank { "Playlist" }).toInt()
            if (uris.isEmpty() || playlistId <= 0) {
                return@launch
            }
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
                            title = metadata.title,
                            artist = metadata.artist,
                            album = metadata.album,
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
                        val insertedId = repository.insertTrack(track)
                        if (insertedId > 0L) {
                            trackId = insertedId.toInt()
                            coverUrl = track.coverUrl
                        } else {
                            com.example.util.AudioFileStorage.deleteImportedFile(localFile.absolutePath)
                        }
                    }
                }
                
                if (trackId != null && trackId > 0) {
                    runCatching { repository.addTrackToPlaylist(playlistId, trackId) }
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

    companion object {
        /**
         * Guards async track lookups against overwriting the active song title/artwork
         * when ExoPlayer has already transitioned to a newer media item.
         */
        fun shouldApplyResolvedTrack(activeMediaId: String?, resolvedTrackId: Int): Boolean {
            val activeId = activeMediaId?.toIntOrNull() ?: return false
            return activeId == resolvedTrackId
        }

        /**
         * Resolves the atomic starting index passed to `MediaController.setMediaItems(items, idx, TIME_UNSET)`.
         */
        fun computeAtomicQueueTargetIndex(
            queueTrackIds: List<Int>,
            targetTrackId: Int,
            fallbackIndex: Int = 0,
        ): Int {
            if (queueTrackIds.isEmpty()) return 0
            val idx = queueTrackIds.indexOf(targetTrackId)
            return if (idx in queueTrackIds.indices) idx else fallbackIndex.coerceIn(0, queueTrackIds.lastIndex)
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

