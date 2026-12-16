/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * App created by ryzen.
 */
package com.ryzen.livelymusic.desktop

import com.ryzen.livelymusic.data.model.DownloadedTrack
import com.ryzen.livelymusic.data.model.ResolvedAudio
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.TrackSource
import com.ryzen.livelymusic.data.source.OnlineMusicSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class DesktopDownloadManager(
    private val httpClient: OkHttpClient,
    private val onlineSource: OnlineMusicSource,
    private val store: DesktopStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _activeProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val activeProgress: StateFlow<Map<String, Float>> = _activeProgress.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val activeJobs = mutableMapOf<String, Job>()

    fun downloadTrack(track: Track) {
        if (track.source == TrackSource.LOCAL) return
        if (store.getDownloadedTrack(track.id) != null) {
            _statusMessage.value = "\"${track.title}\" is already saved offline in Lively Music."
            return
        }
        if (activeJobs[track.id]?.isActive == true) return
        _statusMessage.value = "Downloading \"${track.title}\"…"

        val job = scope.launch {
            _activeProgress.value = _activeProgress.value + (track.id to 0.04f)
            runCatching {
                val candidates = onlineSource.resolveCandidateStreams(track, store.audioQuality.value)
                var saved: DownloadedTrack? = null
                var lastErr: Throwable? = null
                for (c in candidates) {
                    val res = runCatching { downloadChunked(track, c, store.offlineDir) }
                    if (res.isSuccess) {
                        saved = res.getOrThrow()
                        break
                    } else {
                        lastErr = res.exceptionOrNull()
                    }
                }
                val item = saved ?: throw (lastErr ?: IllegalStateException("Download failed"))
                store.recordDownloaded(item)
                _statusMessage.value = "Saved \"${track.title}\" inside app (${item.bitrateKbps} kbps)"
            }.onFailure { err ->
                _statusMessage.value = "Download failed: ${err.localizedMessage ?: "Stream error"}"
            }
            _activeProgress.value = _activeProgress.value - track.id
            activeJobs.remove(track.id)
        }
        activeJobs[track.id] = job
    }

    fun cacheTrackInBackground(track: Track, candidate: ResolvedAudio) {
        if (store.getCachedAudioFile(track.id) != null) return
        scope.launch {
            runCatching {
                downloadToFile(candidate, store.cacheDir, track.id, reportProgress = false)
                store.refreshCacheUsage()
            }
        }
    }

    fun downloadAll(tracks: List<Track>) {
        val list = tracks.filter { it.source == TrackSource.ONLINE }
        if (list.isEmpty()) return
        _statusMessage.value = "Queued ${list.size} track(s) for offline app storage…"
        list.forEach { downloadTrack(it) }
    }

    fun deleteDownload(trackId: String) {
        activeJobs[trackId]?.cancel()
        activeJobs.remove(trackId)
        _activeProgress.value = _activeProgress.value - trackId
        store.removeDownloaded(trackId)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun downloadChunked(track: Track, candidate: ResolvedAudio, targetDir: File): DownloadedTrack {
        val outFile = downloadToFile(candidate, targetDir, track.id, reportProgress = true)
        return DownloadedTrack(
            track = track,
            filePath = outFile.absolutePath,
            fileSizeBytes = outFile.length(),
            bitrateKbps = candidate.bitrateKbps,
            mimeType = candidate.mimeType,
        )
    }

    private fun downloadToFile(
        candidate: ResolvedAudio,
        dir: File,
        trackId: String,
        reportProgress: Boolean,
    ): File {
        val ext = when {
            candidate.mimeType.contains("webm", true) || candidate.mimeType.contains("opus", true) -> "webm"
            candidate.mimeType.contains("mpeg", true) -> "mp3"
            else -> "m4a"
        }
        val safeId = trackId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(dir, "$safeId.$ext")
        val tmpFile = File(dir, "$safeId.$ext.part")
        if (tmpFile.exists()) tmpFile.delete()

        val chunkSize = 512 * 1024L
        var offset = 0L
        var totalSize = -1L

        FileOutputStream(tmpFile).use { out ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val endByte = offset + chunkSize - 1L
                val req = Request.Builder()
                    .url(candidate.streamUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36")
                    .header("Range", "bytes=$offset-$endByte")
                    .build()

                var receivedThisChunk = 0L
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) {
                        error("HTTP ${resp.code}")
                    }
                    val contentRange = resp.header("Content-Range")
                    if (totalSize <= 0L && contentRange != null) {
                        totalSize = contentRange.substringAfter("/", "").toLongOrNull() ?: -1L
                    }
                    if (totalSize <= 0L && resp.code == 200) {
                        totalSize = resp.body?.contentLength() ?: -1L
                    }
                    val stream = resp.body?.byteStream() ?: error("Empty body")
                    while (true) {
                        val r = stream.read(buf)
                        if (r == -1) break
                        out.write(buf, 0, r)
                        receivedThisChunk += r
                        offset += r
                        if (reportProgress) {
                            val pct = if (totalSize > 0L) (offset.toFloat() / totalSize.toFloat()).coerceIn(0.05f, 0.99f)
                            else (0.15f + (offset / (6f * 1024f * 1024f)).coerceAtMost(0.8f))
                            _activeProgress.value = _activeProgress.value + (trackId to pct)
                        }
                    }
                    if (resp.code == 200) {
                        // Server ignored Range and sent whole stream in one pass
                        receivedThisChunk = 0L
                    }
                }
                if (receivedThisChunk < chunkSize || (totalSize > 0L && offset >= totalSize)) break
            }
            out.flush()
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
        return outFile
    }
}
