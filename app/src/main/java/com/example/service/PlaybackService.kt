package com.example.service

import android.app.ForegroundServiceStartNotAllowedException
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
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
import com.example.MainActivity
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

        serviceScope.launch {
            settingsRepository.settings
                .map { it.skipSilence }
                .distinctUntilChanged()
                .collect { skipSilence ->
                    runCatching { exoPlayer?.skipSilenceEnabled = skipSilence }
                }
        }

        serviceScope.launch {
            dspController.config.collect { cfg ->
                biquadDsp.updateConfig(cfg)
                outputEffects.configure(cfg.activeBassBoost(), cfg.activeVirtualizer())
            }
        }

        serviceScope.launch {
            dspController.sleepTimerState
                .map { it.stopsAtElapsedMs to it.totalDurationMs }
                .distinctUntilChanged()
                .collect { (targetElapsedMs, totalDurationMs) ->
                    sleepTimerJob?.cancel()
                    if (targetElapsedMs == null) {
                        restoreVolumeIfNeeded()
                    } else {
                        sleepTimerJob = launch { runSleepCountdown(targetElapsedMs, totalDurationMs) }
                    }
                }
        }
    }

    private suspend fun runSleepCountdown(targetElapsedMs: Long, totalDurationMs: Long) {
        val fadeWindowMs = if (totalDurationMs > 0L) {
            minOf(GeetDspController.SLEEP_FADE_DURATION_MS, (totalDurationMs / 4L).coerceAtLeast(10_000L))
        } else {
            GeetDspController.SLEEP_FADE_DURATION_MS
        }
        while (serviceScope.isActive) {
            val remainingMs = targetElapsedMs - SystemClock.elapsedRealtime()
            if (remainingMs <= 0L) {
                runCatching { exoPlayer?.pause() }
                restoreVolumeIfNeeded()
                dspController.cancelSleepTimer()
                break
            }
            val fading = remainingMs <= fadeWindowMs
            sleepFadeFactor = if (fading) {
                (remainingMs.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
            } else {
                1f
            }
            dspController.setSleepFadeFactor(sleepFadeFactor)
            runCatching { exoPlayer?.volume = sleepFadeFactor }
            dspController.updateSleepTimerTick(remainingMs, fading)
            delay(if (fading) 200L else 1000L)
        }
    }

    private fun restoreVolumeIfNeeded() {
        if (sleepFadeFactor != 1f) {
            sleepFadeFactor = 1f
            dspController.setSleepFadeFactor(1f)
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
                val naturalEnd = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                if (naturalEnd && dspController.consumeEndOfSongTimer()) {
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

        // Live-read seek interval so changes in Settings apply immediately without recreating ExoPlayer.
        val sessionPlayer = object : ForwardingPlayer(player) {
            private fun liveSeekMs(): Long =
                settingsRepository.settings.value.seekIntervalSeconds.coerceIn(5, 60) * 1000L

            override fun getSeekBackIncrement(): Long = liveSeekMs()
            override fun getSeekForwardIncrement(): Long = liveSeekMs()

            override fun seekBack() {
                val target = (player.currentPosition - liveSeekMs()).coerceAtLeast(0L)
                player.seekTo(target)
            }

            override fun seekForward() {
                val dur = player.duration
                val raw = player.currentPosition + liveSeekMs()
                val target = if (dur > 0L && dur != C.TIME_UNSET) raw.coerceAtMost(dur) else raw
                player.seekTo(target)
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val sessionCallback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
            ): MediaSession.ConnectionResult {
                val trusted = controller.uid == Process.myUid() ||
                    controller.packageName == packageName ||
                    controller.isTrusted ||
                    session.isMediaNotificationController(controller)
                return if (trusted) {
                    MediaSession.ConnectionResult.AcceptedResultBuilder(session).build()
                } else {
                    Log.w(TAG, "Rejected untrusted MediaSession controller: ${controller.packageName}")
                    MediaSession.ConnectionResult.reject()
                }
            }
        }

        val session = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(sessionCallback)
            .build()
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

    @OptIn(UnstableApi::class)
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        val session = mediaSession ?: ensureSessionInitialized()
        val trusted = controllerInfo.uid == Process.myUid() ||
            controllerInfo.packageName == packageName ||
            controllerInfo.isTrusted ||
            session.isMediaNotificationController(controllerInfo)
        return if (trusted) session else null
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = exoPlayer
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
        // Release MediaSession BEFORE releasing the underlying ExoPlayer.
        val session = mediaSession
        mediaSession = null
        runCatching { session?.release() }
        val player = exoPlayer
        exoPlayer = null
        runCatching { player?.stop() }
        runCatching { player?.release() }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "GeetPlayback"
    }
}
