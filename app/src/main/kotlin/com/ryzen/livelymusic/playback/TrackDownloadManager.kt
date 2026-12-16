/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.playback

import android.content.Context
import android.os.Environment
import com.ryzen.livelymusic.data.model.DownloadedTrack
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
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class TrackDownloadManager(
    context: Context,
    private val httpClient: OkHttpClient,
    private val onlineSource: OnlineMusicSource,
    private val libraryStore: LibraryStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val downloadDir = File(
        context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir,
        "LivelyDownloads",
    ).apply { mkdirs() }

    private val _activeProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val activeProgress: StateFlow<Map<String, Float>> = _activeProgress.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val activeJobs = mutableMapOf<String, Job>()

    fun downloadTrack(track: Track) {
        if (track.source == TrackSource.LOCAL) return
        if (libraryStore.getDownloadedTrack(track.id) != null) {
            _statusMessage.value = "\"${track.title}\" is already downloaded."
            return
        }
        if (activeJobs[track.id]?.isActive == true) return

        val job = scope.launch {
            updateProgress(track.id, 0.02f)
            runCatching {
                val resolved = onlineSource.resolveAudioStream(track, libraryStore.audioQuality.value)
                val ext = when {
                    resolved.mimeType.contains("webm", ignoreCase = true) ||
                        resolved.mimeType.contains("opus", ignoreCase = true) -> "webm"
                    resolved.mimeType.contains("mpeg", ignoreCase = true) -> "mp3"
                    else -> "m4a"
                }
                val safeId = track.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
                val outFile = File(downloadDir, "$safeId.$ext")
                val tmpFile = File(downloadDir, "$safeId.$ext.part")

                val req = Request.Builder()
                    .url(resolved.streamUrl)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36")
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                    val body = resp.body ?: error("Empty download response")
                    val total = body.contentLength().coerceAtLeast(-1L)
                    body.byteStream().use { input ->
                        FileOutputStream(tmpFile).use { output ->
                            val buf = ByteArray(16 * 1024)
                            var copied = 0L
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                output.write(buf, 0, read)
                                copied += read
                                val pct = if (total > 0L) {
                                    (copied.toFloat() / total.toFloat()).coerceIn(0.05f, 0.99f)
                                } else {
                                    0.5f
                                }
                                updateProgress(track.id, pct)
                            }
                            output.flush()
                        }
                    }
                }

                if (outFile.exists()) outFile.delete()
                if (!tmpFile.renameTo(outFile)) {
                    tmpFile.copyTo(outFile, overwrite = true)
                    tmpFile.delete()
                }

                libraryStore.recordDownloaded(
                    DownloadedTrack(
                        track = track,
                        filePath = outFile.absolutePath,
                        fileSizeBytes = outFile.length(),
                        bitrateKbps = resolved.bitrateKbps,
                        mimeType = resolved.mimeType,
                    ),
                )
                _statusMessage.value = "Downloaded \"${track.title}\" for offline playback."
            }.onFailure { err ->
                _statusMessage.value = "Download error: ${err.localizedMessage ?: "Failed"}"
            }
            removeProgress(track.id)
            activeJobs.remove(track.id)
        }
        activeJobs[track.id] = job
    }

    fun downloadAll(tracks: List<Track>) {
        tracks.filter { it.source == TrackSource.ONLINE }.forEach { track ->
            downloadTrack(track)
        }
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
