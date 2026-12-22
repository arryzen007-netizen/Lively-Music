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
import com.ryzen.livelymusic.data.model.ResolvedAudio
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
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class PlayerUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val queueHistory: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val streamBitrateKbps: Int = 0,
    val streamMimeType: String = "",
    val streamSourceTag: String = "",
    val isCachedOrOffline: Boolean = false,
    val errorMessage: String? = null,
    val lyrics: LyricsResult? = null,
    val isLoadingLyrics: Boolean = false,
    val sleepOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingMs: Long = 0L,
    val isLoadingRadio: Boolean = false,
)

class PlaybackController(
    private val context: Context,
    private val onlineSource: OnlineMusicSource,
    private val lyricsRepo: LyricsRepository,
    private val libraryStore: LibraryStore,
    private val audioCacheManager: AudioCacheManager,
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
    private var fadeInJob: Job? = null

    private var activeMediaItem: MediaItem? = null
    private var preResolvedNext: Pair<String, ResolvedAudio>? = null
    private var preResolvingTrackId: String? = null
    private var crossfadeTriggeredForTrackId: String? = null
    private val sessionPlayedIds = mutableSetOf<String>()
    private var accumulatedListenMs: Long = 0L
    private var lastPollTimestampMs: Long = 0L

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.value = _uiState.value.copy(isPlaying = isPlaying)
            if (isPlaying) startProgressPolling() else updateProgressSnapshot()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _uiState.value = _uiState.value.copy(isBuffering = buffering)
            updateProgressSnapshot()
            if (playbackState == Player.STATE_READY) {
                audioCacheManager.refreshUsage()
            } else if (playbackState == Player.STATE_ENDED) {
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
        startIndexInQueue(idx, queue, useCrossfade = false)
    }

    /**
     * Immediately plays a song chosen from Search and replaces the upcoming queue
     * with a genre + vibe radio (excluding tracks with matching names/titles).
     */
    fun playTrackWithRadio(track: Track) {
        startIndexInQueue(0, listOf(track), useCrossfade = false)
        startRadioFromTrack(track)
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

    fun enqueueLast(track: Track) {
        val current = _uiState.value
        if (current.currentTrack == null) {
            playTrack(track)
            return
        }
        val mutable = current.queue.toMutableList()
        mutable.removeAll { it.id == track.id }
        mutable.add(track)
        val newIdx = mutable.indexOfFirst { it.id == current.currentTrack.id }
        _uiState.value = current.copy(queue = mutable, currentIndex = newIdx)
    }

    fun removeFromQueue(index: Int) {
        val current = _uiState.value
        if (index !in current.queue.indices || index == current.currentIndex) return
        val mutable = current.queue.toMutableList()
        mutable.removeAt(index)
        val newIdx = current.currentTrack?.let { ct -> mutable.indexOfFirst { it.id == ct.id } } ?: -1
        _uiState.value = current.copy(queue = mutable, currentIndex = newIdx)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val current = _uiState.value
        if (fromIndex !in current.queue.indices || toIndex !in current.queue.indices || fromIndex == toIndex) return
        val mutable = current.queue.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        val newIdx = current.currentTrack?.let { ct -> mutable.indexOfFirst { it.id == ct.id } } ?: -1
        _uiState.value = current.copy(queue = mutable, currentIndex = newIdx)
    }

    fun clearUpcomingQueue() {
        val current = _uiState.value
        val track = current.currentTrack ?: return
        _uiState.value = current.copy(queue = listOf(track), currentIndex = 0)
    }

    fun startRadioFromTrack(track: Track) {
        scope.launch {
            _uiState.value = _uiState.value.copy(isLoadingRadio = true)
            runCatching {
                onlineSource.recommendByGenre(
                    seed = track,
                    excludeIds = setOf(track.id),
                    sourcesConfig = libraryStore.sourcesConfig.value,
                    limit = 20,
                )
            }.onSuccess { filtered ->
                if (filtered.isNotEmpty()) {
                    val isSameTrack = _uiState.value.currentTrack?.id == track.id
                    if (isSameTrack) {
                        _uiState.value = _uiState.value.copy(
                            queue = listOf(track) + filtered,
                            currentIndex = 0,
                            isLoadingRadio = false,
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(isLoadingRadio = false)
                        playTrack(track, listOf(track) + filtered)
                    }
                } else {
                    _uiState.value = _uiState.value.copy(isLoadingRadio = false)
                }
            }.onFailure {
                _uiState.value = _uiState.value.copy(isLoadingRadio = false)
            }
        }
    }

    fun applyPlayerPreferencesToEngine() {
        val p = libraryStore.playerPrefs.value
        LivelyPlaybackService.applyPlaybackSettings(p.playbackSpeed, p.skipSilence)
    }

    private fun startIndexInQueue(index: Int, queue: List<Track>, useCrossfade: Boolean) {
        if (index !in queue.indices) return
        val track = queue[index]
        val previousTrack = _uiState.value.currentTrack
        val updatedHistory = if (previousTrack != null && previousTrack.id != track.id) {
            (listOf(previousTrack) + _uiState.value.queueHistory.filterNot { it.id == previousTrack.id }).take(25)
        } else {
            _uiState.value.queueHistory
        }
        val crossfadeMs = if (useCrossfade) libraryStore.crossfadeSeconds.value * 1000L else 0L

        if (crossfadeMs > 0L) {
            val outgoingItem = activeMediaItem
            val outgoingPos = controller?.currentPosition ?: 0L
            if (outgoingItem != null && controller?.isPlaying == true) {
                LivelyPlaybackService.startOverlapFadeOut(outgoingItem, outgoingPos, crossfadeMs)
            }
        }

        playJob?.cancel()
        fadeInJob?.cancel()
        crossfadeTriggeredForTrackId = null
        flushListenDuration()
        sessionPlayedIds.add(track.id)
        _uiState.value = _uiState.value.copy(
            currentTrack = track,
            queue = queue,
            queueHistory = updatedHistory,
            currentIndex = index,
            isBuffering = true,
            positionMs = 0L,
            durationMs = track.durationMs,
            errorMessage = null,
            streamBitrateKbps = 0,
            streamMimeType = "",
            isCachedOrOffline = false,
        )
        libraryStore.recordPlayed(track)
        loadLyricsForTrack(track)

        playJob = scope.launch {
            runCatching {
                val mc = ensureController()
                val resolved = resolvePlayable(track)
                if (!isActive || _uiState.value.currentTrack?.id != track.id) {
                    return@runCatching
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
                    .setUri(Uri.parse(resolved.streamUrl))
                    .setMediaMetadata(metadata)
                    .build()

                activeMediaItem = item
                if (_uiState.value.queue.size == 1 && resolved.relatedTracks.isNotEmpty()) {
                    val merged = listOf(track) + resolved.relatedTracks.filterNot { it.id == track.id }
                    _uiState.value = _uiState.value.copy(queue = merged, currentIndex = 0)
                }

                _uiState.value = _uiState.value.copy(
                    streamBitrateKbps = resolved.bitrateKbps,
                    streamMimeType = resolved.mimeType,
                    streamSourceTag = resolved.sourceTag,
                    isCachedOrOffline = resolved.isFromCacheOrOffline,
                )

                if (crossfadeMs > 0L) {
                    mc.volume = 0.05f
                    mc.setMediaItem(item)
                    mc.prepare()
                    mc.play()
                    startFadeIn(mc, crossfadeMs)
                } else {
                    mc.volume = 1f
                    mc.setMediaItem(item)
                    mc.prepare()
                    mc.play()
                }
                applyPlayerPreferencesToEngine()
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

    private suspend fun resolvePlayable(track: Track): ResolvedAudio {
        // 1. Offline downloaded file
        libraryStore.getDownloadedTrack(track.id)?.let { dl ->
            return ResolvedAudio(
                streamUrl = Uri.fromFile(File(dl.filePath)).toString(),
                mimeType = dl.mimeType,
                bitrateKbps = dl.bitrateKbps,
                isFromCacheOrOffline = true,
            )
        }
        // 2. Local MediaStore file
        if (track.source == TrackSource.LOCAL && track.localUri.isNotBlank()) {
            return ResolvedAudio(
                streamUrl = track.localUri,
                mimeType = "audio/local",
                bitrateKbps = 320,
                isFromCacheOrOffline = true,
            )
        }
        // 3. Pre-resolved crossfade cache
        preResolvedNext?.let { (cachedId, cachedAudio) ->
            if (cachedId == track.id) {
                preResolvedNext = null
                return cachedAudio
            }
        }
        // 4. Live extraction following configured Sources order & quality tier
        return onlineSource.resolveAudioStream(track, libraryStore.audioQuality.value, libraryStore.sourcesConfig.value)
    }

    private fun startFadeIn(mc: MediaController, durationMs: Long) {
        fadeInJob?.cancel()
        fadeInJob = scope.launch {
            val steps = 16
            val stepDelay = (durationMs / steps).coerceAtLeast(35L)
            for (i in 1..steps) {
                if (!isActive) break
                mc.volume = (i.toFloat() / steps.toFloat()).coerceIn(0.05f, 1f)
                delay(stepDelay)
            }
            mc.volume = 1f
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        mc.volume = 1f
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
        val nextIdx = resolveNextIndex() ?: return
        val crossfade = libraryStore.crossfadeSeconds.value > 0
        startIndexInQueue(nextIdx, _uiState.value.queue, useCrossfade = crossfade)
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
        startIndexInQueue(prevIndex, queue, useCrossfade = libraryStore.crossfadeSeconds.value > 0)
    }

    fun toggleShuffle() {
        _uiState.value = _uiState.value.copy(shuffleEnabled = !_uiState.value.shuffleEnabled)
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
        controller?.volume = 1f
        if (option == SleepTimerOption.OFF) {
            _uiState.value = _uiState.value.copy(sleepOption = SleepTimerOption.OFF, sleepRemainingMs = 0L)
            return
        }
        if (option == SleepTimerOption.END_OF_TRACK) {
            val remaining = (_uiState.value.durationMs - _uiState.value.positionMs).coerceAtLeast(0L)
            _uiState.value = _uiState.value.copy(sleepOption = option, sleepRemainingMs = remaining)
            return
        }
        var remaining = option.minutes * 60_000L
        _uiState.value = _uiState.value.copy(sleepOption = option, sleepRemainingMs = remaining)
        sleepJob = scope.launch {
            while (remaining > 0L && isActive) {
                delay(1_000L)
                remaining = (remaining - 1_000L).coerceAtLeast(0L)
                _uiState.value = _uiState.value.copy(sleepRemainingMs = remaining)
                val fadeEnabled = libraryStore.playerPrefs.value.sleepFadeOut
                if (fadeEnabled && remaining in 1L..30_000L) {
                    val vol = (remaining.toFloat() / 30_000f).coerceIn(0.04f, 1f)
                    controller?.volume = vol
                }
            }
            if (isActive) {
                controller?.pause()
                controller?.volume = 1f
                _uiState.value = _uiState.value.copy(
                    sleepOption = SleepTimerOption.OFF,
                    sleepRemainingMs = 0L,
                )
            }
        }
    }

    private fun resolveNextIndex(): Int? {
        val state = _uiState.value
        val queue = state.queue
        if (queue.isEmpty()) return null
        if (state.repeatMode == RepeatMode.ONE) return state.currentIndex
        val noRepeat = libraryStore.playerPrefs.value.noRepeatSession
        return when {
            state.shuffleEnabled && queue.size > 1 -> {
                val unplayed = if (noRepeat) {
                    queue.indices.filter { it != state.currentIndex && queue[it].id !in sessionPlayedIds }
                } else {
                    emptyList()
                }
                val pool = unplayed.ifEmpty { queue.indices.filterNot { it == state.currentIndex } }
                pool.random()
            }
            state.currentIndex + 1 < queue.size -> state.currentIndex + 1
            state.repeatMode == RepeatMode.ALL -> 0
            else -> null
        }
    }

    private fun handleTrackEnded() {
        val state = _uiState.value
        if (state.sleepOption == SleepTimerOption.END_OF_TRACK) {
            controller?.pause()
            controller?.volume = 1f
            _uiState.value = state.copy(
                isPlaying = false,
                sleepOption = SleepTimerOption.OFF,
                sleepRemainingMs = 0L,
            )
            return
        }
        when (state.repeatMode) {
            RepeatMode.ONE -> {
                seekTo(0L)
                controller?.play()
            }
            RepeatMode.ALL, RepeatMode.OFF -> {
                val next = resolveNextIndex()
                if (next != null) {
                    startIndexInQueue(next, state.queue, useCrossfade = false)
                } else if (libraryStore.playerPrefs.value.autoPlaySimilar && state.currentTrack != null) {
                    loadAndPlaySimilarAuto(state.currentTrack)
                } else {
                    _uiState.value = state.copy(isPlaying = false, positionMs = state.durationMs)
                }
            }
        }
    }

    private fun loadAndPlaySimilarAuto(seed: Track) {
        scope.launch {
            val noRepeat = libraryStore.playerPrefs.value.noRepeatSession
            val excludes = if (noRepeat) sessionPlayedIds.toSet() + seed.id else setOf(seed.id)
            val fresh = runCatching {
                onlineSource.recommendByGenre(
                    seed = seed,
                    excludeIds = excludes,
                    sourcesConfig = libraryStore.sourcesConfig.value,
                    limit = 12,
                )
            }.getOrDefault(emptyList())
            if (fresh.isNotEmpty()) {
                val currentQueue = _uiState.value.queue
                val startAt = currentQueue.size
                startIndexInQueue(startAt, currentQueue + fresh, useCrossfade = false)
            } else {
                _uiState.value = _uiState.value.copy(isPlaying = false, positionMs = _uiState.value.durationMs)
            }
        }
    }

    private fun flushListenDuration() {
        if (accumulatedListenMs >= 2_000L) {
            val toFlush = accumulatedListenMs
            accumulatedListenMs = 0L
            libraryStore.recordListenDuration(toFlush)
        }
    }

    private fun loadLyricsForTrack(track: Track) {
        lyricsJob?.cancel()
        _uiState.value = _uiState.value.copy(lyrics = null, isLoadingLyrics = true)
        lyricsJob = scope.launch {
            val result = lyricsRepo.fetchLyrics(track, libraryStore.sourcesConfig.value)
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
                checkCrossfadeTrigger()
                delay(300L)
            }
        }
    }

    private fun checkCrossfadeTrigger() {
        val crossfadeMs = libraryStore.crossfadeSeconds.value * 1000L
        if (crossfadeMs <= 0L) return
        val state = _uiState.value
        val current = state.currentTrack ?: return
        if (!state.isPlaying || state.durationMs <= crossfadeMs + 4_000L) return
        val remaining = state.durationMs - state.positionMs
        if (remaining <= 0L) return

        // Pre-resolve next online stream 8s before crossfade starts
        val nextIdx = resolveNextIndex() ?: return
        val nextTrack = state.queue.getOrNull(nextIdx) ?: return
        if (remaining <= crossfadeMs + 8_000L &&
            nextTrack.source == TrackSource.ONLINE &&
            libraryStore.getDownloadedTrack(nextTrack.id) == null &&
            preResolvedNext?.first != nextTrack.id &&
            preResolvingTrackId != nextTrack.id
        ) {
            preResolvingTrackId = nextTrack.id
            scope.launch {
                runCatching {
                    onlineSource.resolveAudioStream(nextTrack, libraryStore.audioQuality.value, libraryStore.sourcesConfig.value)
                }.onSuccess { res ->
                    preResolvedNext = nextTrack.id to res
                }
                preResolvingTrackId = null
            }
        }

        if (remaining <= crossfadeMs && crossfadeTriggeredForTrackId != current.id && state.repeatMode != RepeatMode.ONE) {
            crossfadeTriggeredForTrackId = current.id
            startIndexInQueue(nextIdx, state.queue, useCrossfade = true)
        }
    }

    private fun updateProgressSnapshot() {
        val mc = controller ?: return
        val dur = mc.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
        val pos = mc.currentPosition.coerceAtLeast(0L)
        val playing = mc.isPlaying
        val now = System.currentTimeMillis()
        if (playing && lastPollTimestampMs > 0L) {
            val delta = (now - lastPollTimestampMs).coerceIn(0L, 1_500L)
            accumulatedListenMs += delta
            if (accumulatedListenMs >= 10_000L) {
                flushListenDuration()
            }
        }
        lastPollTimestampMs = now
        val sleepRem = if (_uiState.value.sleepOption == SleepTimerOption.END_OF_TRACK) {
            (dur - pos).coerceAtLeast(0L)
        } else {
            _uiState.value.sleepRemainingMs
        }
        _uiState.value = _uiState.value.copy(
            positionMs = pos,
            durationMs = dur,
            isPlaying = playing,
            sleepRemainingMs = sleepRem,
        )
    }
}
