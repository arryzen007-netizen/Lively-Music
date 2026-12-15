/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.ryzen.livelymusic.data.model.LyricsResult
import com.ryzen.livelymusic.data.model.RepeatMode
import com.ryzen.livelymusic.data.model.SleepTimerOption
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.TrackSource
import com.ryzen.livelymusic.data.source.LyricsRepository
import com.ryzen.livelymusic.data.source.OnlineMusicSource
import com.ryzen.livelymusic.data.store.LibraryStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class PlayerUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val streamBitrateKbps: Int = 0,
    val errorMessage: String? = null,
    val lyrics: LyricsResult? = null,
    val isLoadingLyrics: Boolean = false,
    val sleepOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingMs: Long = 0L,
)

class PlaybackController(
    private val context: Context,
    private val onlineSource: OnlineMusicSource,
    private val lyricsRepo: LyricsRepository,
    private val libraryStore: LibraryStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var playJob: Job? = null
    private var lyricsJob: Job? = null
    private var progressJob: Job? = null
    private var sleepJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            if (isPlaying) startProgressPolling() else updateProgressSnapshot()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _uiState.value = _uiState.value.copy(isBuffering = buffering)
            updateProgressSnapshot()
            if (playbackState == Player.STATE_ENDED) {
                handleTrackEnded()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _uiState.value = _uiState.value.copy(
                isBuffering = false,
                isPlaying = false,
                errorMessage = "Playback failed: ${error.localizedMessage ?: "Stream unavailable"}",
            )
        }
    }

    private suspend fun ensureController(): MediaController {
        controller?.let { return it }
        return withContext(Dispatchers.Main) {
            controller?.let { return@withContext it }
            suspendCancellableCoroutine { cont ->
                val token = SessionToken(context, ComponentName(context, LivelyPlaybackService::class.java))
                val future = MediaController.Builder(context, token).buildAsync()
                controllerFuture = future
                future.addListener(
                    {
                        runCatching { future.get() }
                            .onSuccess { mc ->
                                controller = mc
                                mc.addListener(listener)
                                if (cont.isActive) cont.resume(mc)
                            }
                            .onFailure { err ->
                                if (cont.isActive) cont.resumeWithException(err)
                            }
                    },
                    ContextCompat.getMainExecutor(context),
                )
            }
        }
    }

    fun playTrack(track: Track, newQueue: List<Track>? = null) {
        val queue = when {
            !newQueue.isNullOrEmpty() -> newQueue
            track.id in _uiState.value.queue.map { it.id } -> _uiState.value.queue
            else -> listOf(track)
        }
        val idx = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        startIndexInQueue(idx, queue)
    }

    fun enqueueNext(track: Track) {
        val current = _uiState.value
        if (current.currentTrack == null) {
            playTrack(track)
            return
        }
        val mutable = current.queue.toMutableList()
        val insertAt = (current.currentIndex + 1).coerceAtMost(mutable.size)
        mutable.removeAll { it.id == track.id }
        mutable.add(insertAt.coerceAtMost(mutable.size), track)
        val newIdx = mutable.indexOfFirst { it.id == current.currentTrack.id }
        _uiState.value = current.copy(queue = mutable, currentIndex = newIdx)
    }

    private fun startIndexInQueue(index: Int, queue: List<Track>) {
        if (index !in queue.indices) return
        val track = queue[index]
        playJob?.cancel()
        _uiState.value = _uiState.value.copy(
            currentTrack = track,
            queue = queue,
            currentIndex = index,
            isBuffering = true,
            positionMs = 0L,
            durationMs = track.durationMs,
            errorMessage = null,
            streamBitrateKbps = 0,
        )
        libraryStore.recordPlayed(track)
        loadLyricsForTrack(track)

        playJob = scope.launch {
            runCatching {
                val mc = ensureController()
                val playableUri: Uri
                var bitrate = 0
                if (track.source == TrackSource.LOCAL && track.localUri.isNotBlank()) {
                    playableUri = Uri.parse(track.localUri)
                } else {
                    val resolved = onlineSource.resolveAudioStream(track, libraryStore.audioQuality.value)
                    bitrate = resolved.bitrateKbps
                    playableUri = Uri.parse(resolved.streamUrl)
                    if (_uiState.value.queue.size == 1 && resolved.relatedTracks.isNotEmpty()) {
                        val merged = listOf(track) + resolved.relatedTracks.filterNot { it.id == track.id }
                        _uiState.value = _uiState.value.copy(queue = merged, currentIndex = 0)
                    }
                }

                val metadata = MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .apply {
                        if (track.artworkUrl.isNotBlank()) {
                            setArtworkUri(Uri.parse(track.artworkUrl))
                        }
                    }
                    .build()

                val item = MediaItem.Builder()
                    .setMediaId(track.id)
                    .setUri(playableUri)
                    .setMediaMetadata(metadata)
                    .build()

                _uiState.value = _uiState.value.copy(streamBitrateKbps = bitrate)
                mc.setMediaItem(item)
                mc.prepare()
                mc.play()
                startProgressPolling()
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = err.localizedMessage ?: "Failed to load audio stream",
                )
            }
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_IDLE || mc.playbackState == Player.STATE_ENDED) {
                mc.prepare()
            }
            mc.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        mc.seekTo(clamped)
        _uiState.value = _uiState.value.copy(positionMs = clamped)
    }

    fun skipNext() {
        val state = _uiState.value
        val queue = state.queue
        if (queue.isEmpty()) return
        if (state.repeatMode == RepeatMode.ONE) {
            seekTo(0L)
            controller?.play()
            return
        }
        val nextIndex = when {
            state.shuffleEnabled && queue.size > 1 -> {
                val candidates = queue.indices.filterNot { it == state.currentIndex }
                candidates.random()
            }
            state.currentIndex + 1 < queue.size -> state.currentIndex + 1
            state.repeatMode == RepeatMode.ALL -> 0
            else -> return
        }
        startIndexInQueue(nextIndex, queue)
    }

    fun skipPrevious() {
        val state = _uiState.value
        val mc = controller
        if (mc != null && mc.currentPosition > 3_500L) {
            seekTo(0L)
            return
        }
        val queue = state.queue
        if (queue.isEmpty()) return
        val prevIndex = if (state.currentIndex - 1 >= 0) {
            state.currentIndex - 1
        } else {
            queue.lastIndex
        }
        startIndexInQueue(prevIndex, queue)
    }

    fun toggleShuffle() {
        val next = !_uiState.value.shuffleEnabled
        _uiState.value = _uiState.value.copy(shuffleEnabled = next)
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _uiState.value = _uiState.value.copy(repeatMode = next)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepJob?.cancel()
        if (option == SleepTimerOption.OFF) {
            _uiState.value = _uiState.value.copy(sleepOption = SleepTimerOption.OFF, sleepRemainingMs = 0L)
            return
        }
        var remaining = option.minutes * 60_000L
        _uiState.value = _uiState.value.copy(sleepOption = option, sleepRemainingMs = remaining)
        sleepJob = scope.launch {
            while (remaining > 0L && isActive) {
                delay(1_000L)
                remaining = (remaining - 1_000L).coerceAtLeast(0L)
                _uiState.value = _uiState.value.copy(sleepRemainingMs = remaining)
            }
            if (isActive) {
                controller?.pause()
                _uiState.value = _uiState.value.copy(
                    sleepOption = SleepTimerOption.OFF,
                    sleepRemainingMs = 0L,
                )
            }
        }
    }

    private fun handleTrackEnded() {
        val state = _uiState.value
        when (state.repeatMode) {
            RepeatMode.ONE -> {
                seekTo(0L)
                controller?.play()
            }
            RepeatMode.ALL, RepeatMode.OFF -> {
                if (state.currentIndex + 1 < state.queue.size || state.repeatMode == RepeatMode.ALL || state.shuffleEnabled) {
                    skipNext()
                } else {
                    _uiState.value = state.copy(isPlaying = false, positionMs = state.durationMs)
                }
            }
        }
    }

    private fun loadLyricsForTrack(track: Track) {
        lyricsJob?.cancel()
        _uiState.value = _uiState.value.copy(lyrics = null, isLoadingLyrics = true)
        lyricsJob = scope.launch {
            val result = lyricsRepo.fetchLyrics(track)
            if (_uiState.value.currentTrack?.id == track.id) {
                _uiState.value = _uiState.value.copy(lyrics = result, isLoadingLyrics = false)
            }
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                updateProgressSnapshot()
                delay(350L)
            }
        }
    }

    private fun updateProgressSnapshot() {
        val mc = controller ?: return
        val dur = mc.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
        val pos = mc.currentPosition.coerceAtLeast(0L)
        _uiState.value = _uiState.value.copy(
            positionMs = pos,
            durationMs = dur,
            isPlaying = mc.isPlaying,
        )
    }
}
