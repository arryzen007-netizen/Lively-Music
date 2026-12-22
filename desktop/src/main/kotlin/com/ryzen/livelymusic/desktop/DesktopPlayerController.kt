/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * App created by ryzen.
 */
package com.ryzen.livelymusic.desktop

import com.ryzen.livelymusic.data.model.EqualizerConfig
import com.ryzen.livelymusic.data.model.LyricsResult
import com.ryzen.livelymusic.data.model.RepeatMode
import com.ryzen.livelymusic.data.model.ResolvedAudio
import com.ryzen.livelymusic.data.model.SleepTimerOption
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.TrackSource
import com.ryzen.livelymusic.data.source.LyricsRepository
import com.ryzen.livelymusic.data.source.OnlineMusicSource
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
import uk.co.caprica.vlcj.factory.MediaPlayerFactory
import uk.co.caprica.vlcj.player.base.Equalizer
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import java.io.File

data class DesktopPlayerState(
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
    val lyrics: LyricsResult? = null,
    val isLoadingLyrics: Boolean = false,
    val errorMessage: String? = null,
    val vlcAvailable: Boolean = true,
    val sleepOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingMs: Long = 0L,
    val isLoadingRadio: Boolean = false,
    val volumePercent: Int = 100,
    val isMuted: Boolean = false,
)

class DesktopPlayerController(
    private val onlineSource: OnlineMusicSource,
    private val lyricsRepo: LyricsRepository,
    private val store: DesktopStore,
    private val downloader: DesktopDownloadManager,
) {
    companion object {
        val EQ_PRESETS: Map<String, List<Float>> = linkedMapOf(
            "Flat" to listOf(0f, 0f, 0f, 0f, 0f),
            "Bass Boost" to listOf(6.5f, 4.5f, 1.0f, 0f, 1.0f),
            "Pop Boost" to listOf(2.0f, 4.0f, 3.0f, 1.5f, -1.0f),
            "Electronic" to listOf(5.5f, 3.5f, -1.0f, 3.5f, 5.5f),
            "Rock" to listOf(4.5f, 2.5f, -1.5f, 3.0f, 4.5f),
            "Vocal Clarity" to listOf(-2.5f, -1.0f, 4.5f, 4.0f, 1.5f),
            "Late Night" to listOf(3.0f, 1.5f, 0.5f, 1.5f, 3.0f),
        )
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _uiState = MutableStateFlow(DesktopPlayerState())
    val uiState: StateFlow<DesktopPlayerState> = _uiState.asStateFlow()

    private var factory: MediaPlayerFactory? = null
    private var deckA: MediaPlayer? = null
    private var deckB: MediaPlayer? = null
    private var useDeckA = true
    private var vlcEqualizer: Equalizer? = null

    private var activeMrl: String? = null
    private var playJob: Job? = null
    private var progressJob: Job? = null
    private var lyricsJob: Job? = null
    private var fadeJob: Job? = null
    private var sleepJob: Job? = null
    private var crossfadeTriggeredForId: String? = null
    private val sessionPlayedIds = mutableSetOf<String>()
    private var accumulatedListenMs: Long = 0L
    private var lastPollTimestampMs: Long = 0L

    init {
        initVlcEngine()
    }

    private fun initVlcEngine() {
        runCatching {
            val f = MediaPlayerFactory("--no-video", "--quiet")
            factory = f
            deckA = f.mediaPlayers().newMediaPlayer()
            deckB = f.mediaPlayers().newMediaPlayer()
            vlcEqualizer = runCatching { f.equalizer().newEqualizer() }.getOrNull()
            applyEqualizerConfig(store.equalizerConfig.value)

            val adapter = object : MediaPlayerEventAdapter() {
                override fun playing(mediaPlayer: MediaPlayer) {
                    if (mediaPlayer == activeDeck()) {
                        _uiState.value = _uiState.value.copy(isPlaying = true, isBuffering = false)
                    }
                }

                override fun paused(mediaPlayer: MediaPlayer) {
                    if (mediaPlayer == activeDeck()) {
                        _uiState.value = _uiState.value.copy(isPlaying = false)
                    }
                }

                override fun finished(mediaPlayer: MediaPlayer) {
                    if (mediaPlayer == activeDeck()) {
                        scope.launch { handleTrackEnded() }
                    }
                }

                override fun error(mediaPlayer: MediaPlayer) {
                    if (mediaPlayer == activeDeck()) {
                        _uiState.value = _uiState.value.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Audio playback failed on this track.",
                        )
                    }
                }
            }
            deckA?.events()?.addMediaPlayerEventListener(adapter)
            deckB?.events()?.addMediaPlayerEventListener(adapter)
        }.onFailure {
            _uiState.value = _uiState.value.copy(
                vlcAvailable = false,
                errorMessage = "VLC media engine not found. Install VLC Media Player (64-bit) to play audio on PC.",
            )
        }
    }

    private fun activeDeck(): MediaPlayer? = if (useDeckA) deckA else deckB
    private fun inactiveDeck(): MediaPlayer? = if (useDeckA) deckB else deckA

    fun playTrack(track: Track, newQueue: List<Track>? = null) {
        val queue = when {
            !newQueue.isNullOrEmpty() -> newQueue
            track.id in _uiState.value.queue.map { it.id } -> _uiState.value.queue
            else -> listOf(track)
        }
        val idx = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        startIndex(idx, queue, crossfade = false)
    }

    /**
     * Immediately plays a song chosen from Search and builds a genre + vibe radio
     * queue behind it (never matching the song's title/name).
     */
    fun playTrackWithRadio(track: Track) {
        startIndex(0, listOf(track), crossfade = false)
        startRadioFromTrack(track)
    }

    fun enqueueNext(track: Track) {
        val cur = _uiState.value
        if (cur.currentTrack == null) {
            playTrack(track); return
        }
        val list = cur.queue.toMutableList()
        val at = (cur.currentIndex + 1).coerceAtMost(list.size)
        list.removeAll { it.id == track.id }
        list.add(at.coerceAtMost(list.size), track)
        _uiState.value = cur.copy(queue = list, currentIndex = list.indexOfFirst { it.id == cur.currentTrack.id })
    }

    fun removeFromQueue(index: Int) {
        val cur = _uiState.value
        if (index !in cur.queue.indices || index == cur.currentIndex) return
        val list = cur.queue.toMutableList()
        list.removeAt(index)
        val newIdx = cur.currentTrack?.let { ct -> list.indexOfFirst { it.id == ct.id } } ?: -1
        _uiState.value = cur.copy(queue = list, currentIndex = newIdx)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val cur = _uiState.value
        if (fromIndex !in cur.queue.indices || toIndex !in cur.queue.indices || fromIndex == toIndex) return
        val list = cur.queue.toMutableList()
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        val newIdx = cur.currentTrack?.let { ct -> list.indexOfFirst { it.id == ct.id } } ?: -1
        _uiState.value = cur.copy(queue = list, currentIndex = newIdx)
    }

    fun clearUpcomingQueue() {
        val cur = _uiState.value
        val track = cur.currentTrack ?: return
        _uiState.value = cur.copy(queue = listOf(track), currentIndex = 0)
    }

    fun startRadioFromTrack(track: Track) {
        scope.launch {
            _uiState.value = _uiState.value.copy(isLoadingRadio = true)
            runCatching {
                onlineSource.recommendByGenre(
                    seed = track,
                    excludeIds = setOf(track.id),
                    sourcesConfig = store.sourcesConfig.value,
                    limit = 20,
                )
            }
                .onSuccess { fresh ->
                    if (fresh.isNotEmpty()) {
                        if (_uiState.value.currentTrack?.id == track.id) {
                            _uiState.value = _uiState.value.copy(queue = listOf(track) + fresh, currentIndex = 0, isLoadingRadio = false)
                        } else {
                            _uiState.value = _uiState.value.copy(isLoadingRadio = false)
                            playTrack(track, listOf(track) + fresh)
                        }
                    } else {
                        _uiState.value = _uiState.value.copy(isLoadingRadio = false)
                    }
                }
                .onFailure { _uiState.value = _uiState.value.copy(isLoadingRadio = false) }
        }
    }

    fun applyPlaybackPreferences() {
        val prefs = store.playerPrefs.value
        runCatching { activeDeck()?.controls()?.setRate(prefs.playbackSpeed.coerceIn(0.5f, 2.0f)) }
        applyEqualizerConfig(store.equalizerConfig.value)
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepJob?.cancel()
        runCatching { activeDeck()?.audio()?.setVolume(100) }
        if (option == SleepTimerOption.OFF) {
            _uiState.value = _uiState.value.copy(sleepOption = SleepTimerOption.OFF, sleepRemainingMs = 0L)
            return
        }
        if (option == SleepTimerOption.END_OF_TRACK) {
            val rem = (_uiState.value.durationMs - _uiState.value.positionMs).coerceAtLeast(0L)
            _uiState.value = _uiState.value.copy(sleepOption = option, sleepRemainingMs = rem)
            return
        }
        var remaining = option.minutes * 60_000L
        _uiState.value = _uiState.value.copy(sleepOption = option, sleepRemainingMs = remaining)
        sleepJob = scope.launch {
            while (remaining > 0L && isActive) {
                delay(1_000L)
                remaining = (remaining - 1_000L).coerceAtLeast(0L)
                _uiState.value = _uiState.value.copy(sleepRemainingMs = remaining)
                if (store.playerPrefs.value.sleepFadeOut && remaining in 1L..30_000L) {
                    val vol = ((remaining.toFloat() / 30_000f) * 100f).toInt().coerceIn(4, 100)
                    runCatching { activeDeck()?.audio()?.setVolume(vol) }
                }
            }
            if (isActive) {
                runCatching { activeDeck()?.controls()?.pause() }
                runCatching { activeDeck()?.audio()?.setVolume(100) }
                _uiState.value = _uiState.value.copy(sleepOption = SleepTimerOption.OFF, sleepRemainingMs = 0L)
            }
        }
    }

    private fun flushListenDuration() {
        if (accumulatedListenMs >= 2_000L) {
            val toFlush = accumulatedListenMs
            accumulatedListenMs = 0L
            store.recordListenDuration(toFlush)
        }
    }

    private fun startIndex(index: Int, queue: List<Track>, crossfade: Boolean) {
        if (index !in queue.indices) return
        val track = queue[index]
        val prev = _uiState.value.currentTrack
        val updatedHistory = if (prev != null && prev.id != track.id) {
            (listOf(prev) + _uiState.value.queueHistory.filterNot { it.id == prev.id }).take(25)
        } else {
            _uiState.value.queueHistory
        }
        val crossfadeMs = if (crossfade) store.crossfadeSeconds.value * 1000L else 0L
        playJob?.cancel()
        crossfadeTriggeredForId = null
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
        store.recordPlayed(track)
        loadLyrics(track)

        playJob = scope.launch {
            runCatching {
                val resolved = resolvePlayable(track)
                if (!isActive || _uiState.value.currentTrack?.id != track.id) {
                    return@runCatching
                }
                if (_uiState.value.queue.size == 1 && resolved.relatedTracks.isNotEmpty()) {
                    val merged = listOf(track) + resolved.relatedTracks.filterNot { it.id == track.id }
                    _uiState.value = _uiState.value.copy(queue = merged, currentIndex = 0)
                }

                val prevDeck = activeDeck()
                if (crossfadeMs > 0L && prevDeck != null && prevDeck.status().isPlaying) {
                    useDeckA = !useDeckA
                    val nextDeck = activeDeck() ?: error("VLC not initialized")
                    applyEqualizerToDeck(nextDeck)
                    nextDeck.audio().setVolume(5)
                    activeMrl = resolved.streamUrl
                    nextDeck.media().play(resolved.streamUrl)
                    runCrossfade(prevDeck, nextDeck, crossfadeMs)
                } else {
                    prevDeck?.controls()?.stop()
                    val nextDeck = activeDeck() ?: error("VLC not initialized")
                    applyEqualizerToDeck(nextDeck)
                    nextDeck.audio().setVolume(100)
                    activeMrl = resolved.streamUrl
                    nextDeck.media().play(resolved.streamUrl)
                }

                _uiState.value = _uiState.value.copy(
                    streamBitrateKbps = resolved.bitrateKbps,
                    streamMimeType = resolved.mimeType,
                    streamSourceTag = resolved.sourceTag,
                    isCachedOrOffline = resolved.isFromCacheOrOffline,
                    isBuffering = false,
                )
                runCatching { activeDeck()?.controls()?.setRate(store.playerPrefs.value.playbackSpeed.coerceIn(0.5f, 2.0f)) }
                startProgressLoop()
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = err.localizedMessage ?: "Failed to resolve audio stream",
                )
            }
        }
    }

    private suspend fun resolvePlayable(track: Track): ResolvedAudio {
        store.getDownloadedTrack(track.id)?.let { dl ->
            return ResolvedAudio(
                streamUrl = File(dl.filePath).absolutePath,
                mimeType = dl.mimeType,
                bitrateKbps = dl.bitrateKbps,
                isFromCacheOrOffline = true,
            )
        }
        store.getCachedAudioFile(track.id)?.let { cached ->
            return ResolvedAudio(
                streamUrl = cached.absolutePath,
                mimeType = "audio/mp4",
                bitrateKbps = 320,
                isFromCacheOrOffline = true,
            )
        }
        if (track.source == TrackSource.LOCAL && track.localUri.isNotBlank()) {
            val filePath = runCatching { File(java.net.URI(track.localUri)).absolutePath }.getOrDefault(track.localUri)
            return ResolvedAudio(
                streamUrl = filePath,
                mimeType = "audio/local",
                bitrateKbps = 320,
                isFromCacheOrOffline = true,
            )
        }
        val candidates = onlineSource.resolveCandidateStreams(track, store.audioQuality.value, store.sourcesConfig.value)
        val picked = candidates.first()
        downloader.cacheTrackInBackground(track, picked)
        return picked
    }

    private fun runCrossfade(outgoing: MediaPlayer, incoming: MediaPlayer, durationMs: Long) {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            val steps = 20
            val delayStep = (durationMs / steps).coerceAtLeast(35L)
            for (i in 1..steps) {
                if (!isActive) break
                val frac = i.toFloat() / steps.toFloat()
                outgoing.audio().setVolume(((1f - frac) * 100).toInt().coerceIn(0, 100))
                incoming.audio().setVolume((frac * 100).toInt().coerceIn(5, 100))
                delay(delayStep)
            }
            outgoing.controls().stop()
            outgoing.audio().setVolume(100)
            incoming.audio().setVolume(100)
        }
    }

    fun togglePlayPause() {
        val d = activeDeck() ?: return
        if (d.status().isPlaying) d.controls().pause() else d.controls().play()
    }

    fun setVolumePercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        _uiState.value = _uiState.value.copy(volumePercent = clamped, isMuted = clamped == 0)
        runCatching { activeDeck()?.audio()?.setVolume(clamped) }
    }

    fun toggleMute() {
        val cur = _uiState.value
        val nextMuted = !cur.isMuted
        _uiState.value = cur.copy(isMuted = nextMuted)
        runCatching { activeDeck()?.audio()?.setVolume(if (nextMuted) 0 else cur.volumePercent.coerceIn(10, 100)) }
    }

    fun seekTo(ms: Long) {
        activeDeck()?.controls()?.setTime(ms.coerceAtLeast(0L))
        _uiState.value = _uiState.value.copy(positionMs = ms.coerceAtLeast(0L))
    }

    fun skipNext() {
        val next = resolveNextIndex() ?: return
        startIndex(next, _uiState.value.queue, crossfade = store.crossfadeSeconds.value > 0)
    }

    fun skipPrevious() {
        val cur = _uiState.value
        if (cur.positionMs > 3500L) {
            seekTo(0L); return
        }
        val q = cur.queue
        if (q.isEmpty()) return
        val prev = if (cur.currentIndex - 1 >= 0) cur.currentIndex - 1 else q.lastIndex
        startIndex(prev, q, crossfade = store.crossfadeSeconds.value > 0)
    }

    fun toggleShuffle() { _uiState.value = _uiState.value.copy(shuffleEnabled = !_uiState.value.shuffleEnabled) }
    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _uiState.value = _uiState.value.copy(repeatMode = next)
    }

    fun clearError() { _uiState.value = _uiState.value.copy(errorMessage = null) }

    fun applyEqualizerConfig(cfg: EqualizerConfig) {
        store.setEqualizerConfig(cfg)
        val eq = vlcEqualizer ?: return
        val normalizeBoost = if (store.playerPrefs.value.loudnessNormalize) 3.5f else 0f
        val shouldAttach = cfg.enabled || normalizeBoost > 0f
        runCatching {
            val bandCount = eq.bandCount()
            eq.setPreamp(normalizeBoost)
            for (b in 0 until bandCount) {
                val mappedIdx = ((b.toFloat() / bandCount.coerceAtLeast(1)) * cfg.bandLevelsDb.size.coerceAtLeast(1)).toInt()
                    .coerceIn(0, (cfg.bandLevelsDb.size - 1).coerceAtLeast(0))
                val db = if (cfg.enabled) cfg.bandLevelsDb.getOrElse(mappedIdx) { 0f } else 0f
                val bassExtra = if (cfg.enabled && b <= 1) (cfg.bassBoostStrength / 1000f) * 8f else 0f
                eq.setAmp(b, (db + bassExtra).coerceIn(-20f, 20f))
            }
            activeDeck()?.let { deck ->
                if (shouldAttach) deck.audio().setEqualizer(vlcEqualizer) else deck.audio().setEqualizer(null)
            }
        }
    }

    private fun applyEqualizerToDeck(deck: MediaPlayer) {
        val cfg = store.equalizerConfig.value
        val shouldAttach = cfg.enabled || store.playerPrefs.value.loudnessNormalize
        runCatching {
            if (shouldAttach) {
                deck.audio().setEqualizer(vlcEqualizer)
            } else {
                deck.audio().setEqualizer(null)
            }
        }
    }

    private fun resolveNextIndex(): Int? {
        val s = _uiState.value
        if (s.queue.isEmpty()) return null
        if (s.repeatMode == RepeatMode.ONE) return s.currentIndex
        val noRepeat = store.playerPrefs.value.noRepeatSession
        return when {
            s.shuffleEnabled && s.queue.size > 1 -> {
                val unplayed = if (noRepeat) {
                    s.queue.indices.filter { it != s.currentIndex && s.queue[it].id !in sessionPlayedIds }
                } else emptyList()
                unplayed.ifEmpty { s.queue.indices.filterNot { it == s.currentIndex } }.random()
            }
            s.currentIndex + 1 < s.queue.size -> s.currentIndex + 1
            s.repeatMode == RepeatMode.ALL -> 0
            else -> null
        }
    }

    private fun handleTrackEnded() {
        val s = _uiState.value
        if (s.sleepOption == SleepTimerOption.END_OF_TRACK) {
            runCatching { activeDeck()?.controls()?.pause() }
            runCatching { activeDeck()?.audio()?.setVolume(100) }
            _uiState.value = s.copy(isPlaying = false, sleepOption = SleepTimerOption.OFF, sleepRemainingMs = 0L)
            return
        }
        val next = resolveNextIndex()
        if (next != null) {
            startIndex(next, s.queue, crossfade = false)
        } else if (store.playerPrefs.value.autoPlaySimilar && s.currentTrack != null) {
            scope.launch {
                val seed = s.currentTrack
                val noRepeat = store.playerPrefs.value.noRepeatSession
                val excludes = if (noRepeat) sessionPlayedIds.toSet() + seed.id else setOf(seed.id)
                val fresh = runCatching {
                    onlineSource.recommendByGenre(
                        seed = seed,
                        excludeIds = excludes,
                        sourcesConfig = store.sourcesConfig.value,
                        limit = 12,
                    )
                }.getOrDefault(emptyList())
                if (fresh.isNotEmpty()) {
                    val curQ = _uiState.value.queue
                    startIndex(curQ.size, curQ + fresh, crossfade = false)
                } else {
                    _uiState.value = _uiState.value.copy(isPlaying = false, positionMs = _uiState.value.durationMs)
                }
            }
        } else {
            _uiState.value = s.copy(isPlaying = false, positionMs = s.durationMs)
        }
    }

    private fun loadLyrics(track: Track) {
        lyricsJob?.cancel()
        _uiState.value = _uiState.value.copy(lyrics = null, isLoadingLyrics = true)
        lyricsJob = scope.launch {
            val res = lyricsRepo.fetchLyrics(track, store.sourcesConfig.value)
            if (_uiState.value.currentTrack?.id == track.id) {
                _uiState.value = _uiState.value.copy(lyrics = res, isLoadingLyrics = false)
            }
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val d = activeDeck()
                if (d != null) {
                    val pos = d.status().time().coerceAtLeast(0L)
                    val len = d.status().length().takeIf { it > 0L } ?: _uiState.value.durationMs
                    val playing = d.status().isPlaying
                    val now = System.currentTimeMillis()
                    if (playing && lastPollTimestampMs > 0L) {
                        accumulatedListenMs += (now - lastPollTimestampMs).coerceIn(0L, 1_500L)
                        if (accumulatedListenMs >= 10_000L) flushListenDuration()
                    }
                    lastPollTimestampMs = now
                    val sleepRem = if (_uiState.value.sleepOption == SleepTimerOption.END_OF_TRACK) {
                        (len - pos).coerceAtLeast(0L)
                    } else _uiState.value.sleepRemainingMs
                    _uiState.value = _uiState.value.copy(positionMs = pos, durationMs = len, isPlaying = playing, sleepRemainingMs = sleepRem)

                    val crossfadeMs = store.crossfadeSeconds.value * 1000L
                    val cur = _uiState.value.currentTrack
                    if (crossfadeMs > 0L && cur != null && playing && len > crossfadeMs + 4000L) {
                        val rem = len - pos
                        if (rem in 1..crossfadeMs && crossfadeTriggeredForId != cur.id && _uiState.value.repeatMode != RepeatMode.ONE) {
                            crossfadeTriggeredForId = cur.id
                            resolveNextIndex()?.let { nxt -> startIndex(nxt, _uiState.value.queue, crossfade = true) }
                        }
                    }
                }
                delay(300L)
            }
        }
    }

    fun shutdown() {
        flushListenDuration()
        progressJob?.cancel(); fadeJob?.cancel(); playJob?.cancel(); lyricsJob?.cancel(); sleepJob?.cancel()
        runCatching { deckA?.release() }
        runCatching { deckB?.release() }
        runCatching { factory?.release() }
    }
}
