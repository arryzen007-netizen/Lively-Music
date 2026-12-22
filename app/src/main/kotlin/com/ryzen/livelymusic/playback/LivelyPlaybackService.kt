/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.ryzen.livelymusic.LivelyMusicApp
import com.ryzen.livelymusic.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

class LivelyPlaybackService : MediaSessionService() {
    companion object {
        private var activeServiceRef: WeakReference<LivelyPlaybackService>? = null

        fun startOverlapFadeOut(item: MediaItem, positionMs: Long, durationMs: Long) {
            activeServiceRef?.get()?.runOverlapFadeOut(item, positionMs, durationMs)
        }

        fun applyPlaybackSettings(speed: Float, skipSilence: Boolean) {
            activeServiceRef?.get()?.applyPlaybackSettingsInternal(speed, skipSilence)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null
    private var basePlayer: ExoPlayer? = null
    private var fadeOutPlayer: ExoPlayer? = null
    private var fadeJob: Job? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        activeServiceRef = WeakReference(this)

        val app = application as LivelyMusicApp
        val cacheFactory = app.audioCacheManager.dataSourceFactory()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(35_000, 120_000, 1_200, 2_500)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        // Lock consistent track selection — disable low-bitrate ABR fallback switches
        val trackParams = TrackSelectionParameters.Builder(this)
            .setForceHighestSupportedBitrate(true)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(cacheFactory))
            .setAudioAttributes(audioAttributes, true)
            .setLoadControl(loadControl)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build().apply {
                trackSelectionParameters = trackParams
                addListener(
                    object : Player.Listener {
                        override fun onAudioSessionIdChanged(audioSessionId: Int) {
                            app.audioEffectsManager.attachToSession(audioSessionId)
                        }
                    },
                )
            }
        basePlayer = player

        fadeOutPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(cacheFactory))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                false, // Do not steal audio focus from primary deck
            )
            .build()

        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            app.audioEffectsManager.attachToSession(player.audioSessionId)
        }
        val initialPrefs = app.libraryStore.playerPrefs.value
        player.playbackParameters = PlaybackParameters(initialPrefs.playbackSpeed.coerceIn(0.5f, 2.0f))
        player.skipSilenceEnabled = initialPrefs.skipSilence

        val launchIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val sessionPlayer = object : ForwardingPlayer(player) {
            override fun getAvailableCommands(): Player.Commands =
                super.getAvailableCommands().buildUpon()
                    .addAll(
                        Player.COMMAND_SEEK_TO_NEXT,
                        Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                        Player.COMMAND_SEEK_TO_PREVIOUS,
                        Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                    )
                    .build()

            override fun isCommandAvailable(command: Int): Boolean =
                command == Player.COMMAND_SEEK_TO_NEXT ||
                    command == Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM ||
                    command == Player.COMMAND_SEEK_TO_PREVIOUS ||
                    command == Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM ||
                    super.isCommandAvailable(command)

            override fun hasNextMediaItem(): Boolean = true
            override fun hasPreviousMediaItem(): Boolean = true

            override fun seekToNext() {
                app.playbackController.skipNext()
            }

            override fun seekToNextMediaItem() {
                app.playbackController.skipNext()
            }

            override fun seekToPrevious() {
                app.playbackController.skipPrevious()
            }

            override fun seekToPreviousMediaItem() {
                app.playbackController.skipPrevious()
            }
        }

        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(launchIntent)
            .build()
    }

    private fun runOverlapFadeOut(item: MediaItem, positionMs: Long, durationMs: Long) {
        if (durationMs <= 200L) return
        Handler(Looper.getMainLooper()).post {
            val deck = fadeOutPlayer ?: return@post
            fadeJob?.cancel()
            deck.volume = 1f
            deck.setMediaItem(item)
            deck.seekTo(positionMs.coerceAtLeast(0L))
            deck.prepare()
            deck.play()

            fadeJob = serviceScope.launch {
                val steps = 20
                val stepDelay = (durationMs / steps).coerceAtLeast(35L)
                for (i in 1..steps) {
                    if (!isActive) break
                    deck.volume = (1f - i.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
                    delay(stepDelay)
                }
                deck.stop()
                deck.clearMediaItems()
                deck.volume = 1f
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun applyPlaybackSettingsInternal(speed: Float, skipSilence: Boolean) {
        Handler(Looper.getMainLooper()).post {
            val player = basePlayer ?: return@post
            player.playbackParameters = PlaybackParameters(speed.coerceIn(0.5f, 2.0f))
            player.skipSilenceEnabled = skipSilence
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        fadeJob?.cancel()
        fadeOutPlayer?.release()
        fadeOutPlayer = null
        (application as? LivelyMusicApp)?.audioEffectsManager?.releaseEffects()
        mediaSession?.run {
            release()
            mediaSession = null
        }
        basePlayer?.release()
        basePlayer = null
        super.onDestroy()
    }
}
