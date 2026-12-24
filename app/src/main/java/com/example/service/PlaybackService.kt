package com.example.service

import android.app.ForegroundServiceStartNotAllowedException
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.data.settings.GeetSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Offline Media3 playback service for GEET.
 *
 * Preserves GEET's local MediaSessionService architecture while wiring live ExoPlayer
 * skip-silence DSP and Stop-Music-on-Task-Clear preferences from [GeetSettingsRepository].
 */
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var settingsRepository: GeetSettingsRepository

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        settingsRepository = GeetSettingsRepository.getInstance(this)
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

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.skipSilenceEnabled = settingsRepository.settings.value.skipSilence
        exoPlayer = player

        player.addListener(object : Player.Listener {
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
        serviceScope.cancel()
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
