package com.example.service

import android.app.ForegroundServiceStartNotAllowedException
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.data.settings.GeetSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Offline Media3 playback service for GEET.
 *
 * Hosts the zero-allocation [GeetBiquadDsp] cascade directly inside a custom
 * [GeetEqualizerAudioSink], manages session-bound output effects via
 * [OutputEffectsController] (never session 0), and owns the monotonic
 * elapsed-realtime sleep timer with a smooth 60-second fade-out.
 */
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var settingsRepository: GeetSettingsRepository
    private lateinit var dspController: GeetDspController
    private val biquadDsp = GeetBiquadDsp()
    private val outputEffects = OutputEffectsController()
    private var sleepTimerJob: Job? = null
    private var sleepFadeFactor: Float = 1f

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        settingsRepository = GeetSettingsRepository.getInstance(this)
        dspController = GeetDspController.getInstance(this)
        biquadDsp.updateConfig(dspController.config.value)

        setListener(object : Listener {
            override fun onForegroundServiceStartNotAllowedException() {
                Log.w(TAG, "Foreground service start blocked by OS background restrictions")
            }
        })
        ensureSessionInitialized()

        // Reactively sync ExoPlayer's skip-silence DSP with GEET's Player & Audio setting
        serviceScope.launch {
            settingsRepository.settings
                .map { it.skipSilence }
                .distinctUntilChanged()
                .collect { skipSilence ->
                    runCatching {
                        exoPlayer?.skipSilenceEnabled = skipSilence
                    }
                }
        }

        // Reactively publish immutable DSP snapshots to the audio thread & session effects
        serviceScope.launch {
            dspController.config.collect { cfg ->
                biquadDsp.updateConfig(cfg)
                outputEffects.configure(cfg.activeBassBoost(), cfg.activeVirtualizer())
            }
        }

        // Drive monotonic elapsed-realtime sleep timer inside the service so it survives UI recreation
        serviceScope.launch {
            dspController.sleepTimerState
                .map { it.stopsAtElapsedMs }
                .distinctUntilChanged()
                .collect { targetElapsedMs ->
                    sleepTimerJob?.cancel()
                    if (targetElapsedMs == null) {
                        restoreVolumeIfNeeded()
                    } else {
                        sleepTimerJob = launch { runSleepCountdown(targetElapsedMs) }
                    }
                }
        }
    }

    private suspend fun runSleepCountdown(targetElapsedMs: Long) {
        while (serviceScope.isActive) {
            val remainingMs = targetElapsedMs - SystemClock.elapsedRealtime()
            if (remainingMs <= 0L) {
                runCatching {
                    exoPlayer?.pause()
                }
                restoreVolumeIfNeeded()
                dspController.cancelSleepTimer()
                break
            }
            val fading = remainingMs <= GeetDspController.SLEEP_FADE_DURATION_MS
            sleepFadeFactor = if (fading) {
                (remainingMs.toFloat() / GeetDspController.SLEEP_FADE_DURATION_MS.toFloat())
                    .coerceIn(0f, 1f)
            } else {
                1f
            }
            runCatching {
                exoPlayer?.volume = sleepFadeFactor
            }
            dspController.updateSleepTimerTick(remainingMs, fading)
            delay(if (fading) 200L else 1000L)
        }
    }

    private fun restoreVolumeIfNeeded() {
        if (sleepFadeFactor != 1f) {
            sleepFadeFactor = 1f
            runCatching { exoPlayer?.volume = 1f }
        }
    }

    @OptIn(UnstableApi::class)
    @Synchronized
    private fun ensureSessionInitialized(): MediaSession {
        mediaSession?.let { return it }

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setMp3ExtractorFlags(Mp3Extractor.FLAG_ENABLE_INDEX_SEEKING)

        val mediaSourceFactory = DefaultMediaSourceFactory(this, extractorsFactory)

        // Wrap DefaultAudioSink with GeetEqualizerAudioSink (do not attach a second processor)
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink {
                val baseSink = DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
                return GeetEqualizerAudioSink(baseSink, biquadDsp)
            }
        }

        val initialSeekMs = settingsRepository.settings.value.seekIntervalSeconds.coerceIn(5, 60) * 1000L
        val player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekBackIncrementMs(initialSeekMs)
            .setSeekForwardIncrementMs(initialSeekMs)
            .build()

        player.skipSilenceEnabled = settingsRepository.settings.value.skipSilence
        exoPlayer = player

        val initialSessionId = player.audioSessionId
        if (initialSessionId > 0) {
            outputEffects.onSessionChanged(initialSessionId)
            val cfg = dspController.config.value
            outputEffects.configure(cfg.activeBassBoost(), cfg.activeVirtualizer())
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                outputEffects.onSessionChanged(audioSessionId)
                val cfg = dspController.config.value
                outputEffects.configure(cfg.activeBassBoost(), cfg.activeVirtualizer())
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && dspController.consumeEndOfSongTimer()) {
                    player.pause()
                    player.seekTo(0)
                    restoreVolumeIfNeeded()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && dspController.consumeEndOfSongTimer()) {
                    restoreVolumeIfNeeded()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(
                    TAG,
                    "Service-side ExoPlayer error code=${error.errorCode} (${error.errorCodeName}): ${error.message}",
                    error
                )
            }
        })

        val launchIntent = packageManager?.getLaunchIntentForPackage(packageName)
        val sessionActivityPendingIntent = launchIntent?.let { intent ->
            PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        val builder = MediaSession.Builder(this, player)
        if (sessionActivityPendingIntent != null) {
            builder.setSessionActivity(sessionActivityPendingIntent)
        }
        val session = builder.build()
        mediaSession = session
        return session
    }

    override fun startForegroundService(service: Intent?): ComponentName? {
        return try {
            super.startForegroundService(service)
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Log.w(TAG, "Caught ForegroundServiceStartNotAllowedException while starting playback service", e)
            } else {
                Log.w(TAG, "Unable to start foreground service: ${e.message}", e)
            }
            null
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession ?: ensureSessionInitialized()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        val stopOnClear = if (::settingsRepository.isInitialized) {
            settingsRepository.settings.value.stopMusicOnTaskClear
        } else {
            false
        }
        if (stopOnClear) {
            runCatching {
                player?.pause()
                player?.stop()
            }
            stopSelf()
            return
        }
        if (player == null || (!player.playWhenReady && !player.isPlaying) || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    @OptIn(UnstableApi::class)
    override fun onDestroy() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        serviceScope.cancel()
        outputEffects.detach()
        biquadDsp.disable()
        clearListener()
        mediaSession?.run {
            runCatching { player.stop() }
            runCatching { player.release() }
            runCatching { release() }
            mediaSession = null
        }
        exoPlayer = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "GeetPlayback"
    }
}
