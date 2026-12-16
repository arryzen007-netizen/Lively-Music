/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * App created by ryzen.
 */
package com.ryzen.livelymusic.playback

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import com.ryzen.livelymusic.data.model.DownloadedTrack
import com.ryzen.livelymusic.data.model.ResolvedAudio
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.TrackSource
import com.ryzen.livelymusic.data.source.OnlineMusicSource
import com.ryzen.livelymusic.data.store.LibraryStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

/**
 * App-only offline download manager.
 * Saves audio exclusively inside the app's private storage using chunked Media3 CacheDataSource
 * so downloads work reliably even on range-gated audio streams and never clutter external storage.
 */
@OptIn(UnstableApi::class)
class TrackDownloadManager(
    context: Context,
    private val audioCacheManager: AudioCacheManager,
    private val onlineSource: OnlineMusicSource,
    private val libraryStore: LibraryStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val appOfflineDir = File(context.filesDir, "lively_offline").apply { mkdirs() }

    private val _activeProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val activeProgress: StateFlow<Map<String, Float>> = _activeProgress.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val activeJobs = mutableMapOf<String, Job>()

    fun downloadTrack(track: Track) {
        if (track.source == TrackSource.LOCAL) {
            _statusMessage.value = "\"${track.title}\" is already on your device."
            return
        }
        if (libraryStore.getDownloadedTrack(track.id) != null) {
            _statusMessage.value = "\"${track.title}\" is already saved offline in Lively Music."
            return
        }
        if (activeJobs[track.id]?.isActive == true) {
            _statusMessage.value = "Already downloading \"${track.title}\"…"
            return
        }

        _statusMessage.value = "Downloading \"${track.title}\"…"

        val job = scope.launch {
            updateProgress(track.id, 0.03f)
            runCatching {
                val candidates = onlineSource.resolveCandidateStreams(track, libraryStore.audioQuality.value)
                var savedRecord: DownloadedTrack? = null
                var lastErr: Throwable? = null

                for (candidate in candidates) {
                    val attempt = runCatching { downloadWithMedia3Chunks(track, candidate) }
                    if (attempt.isSuccess) {
                        savedRecord = attempt.getOrThrow()
                        break
                    } else {
                        lastErr = attempt.exceptionOrNull()
                    }
                }

                val finalItem = savedRecord
                    ?: throw (lastErr ?: IllegalStateException("All audio streams rejected download"))

                libraryStore.recordDownloaded(finalItem)
                audioCacheManager.refreshUsage()
                _statusMessage.value = "Saved \"${track.title}\" inside app (Offline Ready)"
            }.onFailure { err ->
                _statusMessage.value = "Download failed: ${err.localizedMessage ?: "Stream error"}"
            }
            removeProgress(track.id)
            activeJobs.remove(track.id)
        }
        activeJobs[track.id] = job
    }

    private fun downloadWithMedia3Chunks(track: Track, candidate: ResolvedAudio): DownloadedTrack {
        val ext = when {
            candidate.mimeType.contains("webm", ignoreCase = true) ||
                candidate.mimeType.contains("opus", ignoreCase = true) -> "webm"
            candidate.mimeType.contains("mpeg", ignoreCase = true) -> "mp3"
            else -> "m4a"
        }
        val safeId = track.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(appOfflineDir, "$safeId.$ext")
        val tmpFile = File(appOfflineDir, "$safeId.$ext.part")
        if (tmpFile.exists()) tmpFile.delete()

        val uri = Uri.parse(candidate.streamUrl)
        val ds = audioCacheManager.dataSourceFactory().createDataSource()
        val chunkSize = 512 * 1024L // 512 KB range chunks avoid YouTube single-GET 403/throttling
        var offset = 0L
        var totalKnown = -1L

        try {
            FileOutputStream(tmpFile).use { out ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val spec = DataSpec(uri, offset, chunkSize)
                    val openedLen = ds.open(spec)
                    if (totalKnown <= 0L && openedLen != C.LENGTH_UNSET.toLong() && openedLen > 0L) {
                        totalKnown = offset + openedLen
                    }

                    var chunkBytes = 0L
                    try {
                        while (true) {
                            val read = ds.read(buf, 0, buf.size)
                            if (read == C.RESULT_END_OF_INPUT || read <= 0) break
                            out.write(buf, 0, read)
                            chunkBytes += read
                            offset += read

                            val pct = if (totalKnown > 0L) {
                                (offset.toFloat() / totalKnown.toFloat()).coerceIn(0.05f, 0.99f)
                            } else {
                                (0.15f + (offset / (6f * 1024f * 1024f)).coerceAtMost(0.8f))
                            }
                            updateProgress(track.id, pct)
                        }
                    } finally {
                        runCatching { ds.close() }
                    }

                    if (chunkBytes < chunkSize) {
                        break // Reached true EOF of audio stream
                    }
                    if (totalKnown > 0L && offset >= totalKnown) {
                        break
                    }
                }
                out.flush()
            }
        } catch (t: Throwable) {
            tmpFile.delete()
            throw t
        }

        if (!tmpFile.exists() || tmpFile.length() < 4096L) {
            tmpFile.delete()
            error("Incomplete audio payload")
        }

        if (outFile.exists()) outFile.delete()
        if (!tmpFile.renameTo(outFile)) {
            tmpFile.copyTo(outFile, overwrite = true)
            tmpFile.delete()
        }

        return DownloadedTrack(
            track = track,
            filePath = outFile.absolutePath,
            fileSizeBytes = outFile.length(),
            bitrateKbps = candidate.bitrateKbps,
            mimeType = candidate.mimeType,
        )
    }

    fun downloadAll(tracks: List<Track>) {
        val online = tracks.filter { it.source == TrackSource.ONLINE }
        if (online.isEmpty()) return
        _statusMessage.value = "Queued ${online.size} track(s) for offline app storage…"
        online.forEach { downloadTrack(it) }
    }

    fun deleteDownload(trackId: String) {
        activeJobs[trackId]?.cancel()
        activeJobs.remove(trackId)
        removeProgress(trackId)
        libraryStore.removeDownloaded(trackId)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun updateProgress(trackId: String, pct: Float) {
        _activeProgress.value = _activeProgress.value + (trackId to pct)
    }

    private fun removeProgress(trackId: String) {
        _activeProgress.value = _activeProgress.value - trackId
    }
}
