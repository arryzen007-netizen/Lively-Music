/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.data.source

import com.ryzen.livelymusic.data.model.AudioQualityPref
import com.ryzen.livelymusic.data.model.AudioSourceId
import com.ryzen.livelymusic.data.model.HomePersonalizationConfig
import com.ryzen.livelymusic.data.model.HomeSection
import com.ryzen.livelymusic.data.model.ResolvedAudio
import com.ryzen.livelymusic.data.model.SourceTestResult
import com.ryzen.livelymusic.data.model.SourcesConfig
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import kotlin.math.abs

class OnlineMusicSource(private val httpClient: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }
    private val hqCatalog = HqCatalogSource(httpClient)

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.tokhmi.xyz",
    )

    suspend fun searchTracks(
        query: String,
        songsOnly: Boolean = true,
        sourcesConfig: SourcesConfig = SourcesConfig(),
    ): List<Track> = coroutineScope {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@coroutineScope emptyList()

        val activeOrder = sourcesConfig.audioOrder.filter { it in sourcesConfig.enabledAudioSources }
            .ifEmpty { AudioSourceId.entries.filter { it != AudioSourceId.CUSTOM_SERVER } }

        val batches = activeOrder.map { sourceId ->
            async(Dispatchers.IO) {
                runCatching {
                    when (sourceId) {
                        AudioSourceId.HQ_PRIMARY -> if (songsOnly) hqCatalog.searchSaavnTracks(trimmed, limit = 12) else emptyList()
                        AudioSourceId.HQ_ELECTRONIC -> if (songsOnly) hqCatalog.searchAudiusTracks(trimmed, limit = 6) else emptyList()
                        AudioSourceId.VIDEO_STREAM -> searchYouTubeOnly(trimmed, songsOnly)
                        AudioSourceId.CUSTOM_SERVER -> {
                            val url = sourcesConfig.customServerUrl.trim()
                            if (url.isBlank()) emptyList()
                            else listCustomServerTracks(url, sourcesConfig.customServerLabel)
                                .filter { it.title.contains(trimmed, ignoreCase = true) || it.artist.contains(trimmed, ignoreCase = true) }
                        }
                    }
                }.getOrDefault(emptyList())
            }
        }.map { it.await() }

        val seenKeys = mutableSetOf<String>()
        buildList {
            batches.flatten().forEach { track ->
                val dedupeKey = "${track.title.lowercase().take(28)}|${track.artist.lowercase().take(16)}"
                if (seenKeys.add(dedupeKey) || track.id.startsWith("hq:") || track.id.startsWith("srv:")) {
                    add(track)
                }
            }
        }
    }

    private fun searchYouTubeOnly(trimmed: String, songsOnly: Boolean): List<Track> {
        val filter = if (songsOnly) {
            listOf(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS)
        } else {
            listOf(YoutubeSearchQueryHandlerFactory.ALL)
        }

        val items = runCatching {
            val qh = ServiceList.YouTube.searchQHFactory.fromQuery(trimmed, filter, "")
            val info = SearchInfo.getInfo(ServiceList.YouTube, qh)
            info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { it.toTrackOrNull() }
        }.getOrElse { emptyList() }

        if (items.isNotEmpty() || !songsOnly) return items

        return runCatching {
            val qh = ServiceList.YouTube.searchQHFactory.fromQuery(
                trimmed,
                listOf(YoutubeSearchQueryHandlerFactory.ALL),
                "",
            )
            SearchInfo.getInfo(ServiceList.YouTube, qh)
                .relatedItems
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { it.toTrackOrNull() }
        }.getOrDefault(emptyList())
    }

    suspend fun loadDiscoverSections(
        topArtists: List<String> = emptyList(),
        personalization: HomePersonalizationConfig = HomePersonalizationConfig(),
    ): List<HomeSection> = coroutineScope {
        val personalizedDeferred = async(Dispatchers.IO) {
            if (!personalization.enabled || topArtists.isEmpty()) return@async emptyList()
            hqCatalog.searchManySaavnQueries(topArtists.take(3), perQuery = 8)
        }
        val haryanviDeferred = async(Dispatchers.IO) {
            if (!personalization.showHaryanviCatalog) return@async emptyList()
            hqCatalog.loadHaryanviCatalog()
        }
        val punjabiDeferred = async(Dispatchers.IO) {
            if (!personalization.showPunjabiCatalog) return@async emptyList()
            hqCatalog.loadPunjabiCatalog()
        }
        val studio320Deferred = async(Dispatchers.IO) {
            if (!personalization.showGlobalHits) return@async emptyList()
            hqCatalog.searchManySaavnQueries(
                listOf("trending hits 2026", "english pop hits", "bollywood top 50"),
                perQuery = 8,
            )
        }
        val chill320Deferred = async(Dispatchers.IO) {
            runCatching { hqCatalog.searchSaavnTracks("lofi chill vibes", limit = 12) }
                .getOrDefault(emptyList())
        }
        val electronicDeferred = async(Dispatchers.IO) {
            runCatching { hqCatalog.searchAudiusTracks("synthwave electronic", limit = 12) }
                .getOrDefault(emptyList())
        }

        buildList {
            val picked = personalizedDeferred.await()
            if (picked.isNotEmpty()) {
                val leadArtist = topArtists.firstOrNull().orEmpty()
                add(
                    HomeSection(
                        id = "personalized_mix",
                        title = if (leadArtist.isNotBlank()) "Inspired by $leadArtist" else "Made for Your Playback",
                        subtitle = "Personalized 320 kbps mix from what you play",
                        tracks = picked,
                    ),
                )
            }
            val haryanvi = haryanviDeferred.await()
            if (haryanvi.isNotEmpty()) {
                add(
                    HomeSection(
                        id = "haryanvi_320",
                        title = "Haryanvi 320 kbps Non-Stop",
                        subtitle = "Masoom Sharma, Dhanda Nyoliwala, Khasa Aala Chahar & more",
                        tracks = haryanvi,
                    ),
                )
            }
            val punjabi = punjabiDeferred.await()
            if (punjabi.isNotEmpty()) {
                add(
                    HomeSection(
                        id = "punjabi_320",
                        title = "Punjabi 320 kbps Crown",
                        subtitle = "Karan Aujla, Diljit, Sidhu Moose Wala, Shubh & AP Dhillon",
                        tracks = punjabi,
                    ),
                )
            }
            val studio = studio320Deferred.await()
            if (studio.isNotEmpty()) {
                add(
                    HomeSection(
                        id = "studio_320",
                        title = "Global & Bollywood 320 kbps",
                        subtitle = "High-bitrate studio streams",
                        tracks = studio,
                    ),
                )
            }
            val chill = chill320Deferred.await()
            if (chill.isNotEmpty()) {
                add(
                    HomeSection(
                        id = "chill_focus",
                        title = "Midnight Lo-Fi & Chill",
                        subtitle = "Smooth late-night 320k sessions",
                        tracks = chill,
                    ),
                )
            }
            val synth = electronicDeferred.await()
            if (synth.isNotEmpty()) {
                add(
                    HomeSection(
                        id = "night_drive",
                        title = "Electronic 320 kbps",
                        subtitle = "High-bitrate electronic mixes",
                        tracks = synth,
                    ),
                )
            }
        }
    }

    suspend fun resolveAudioStream(
        track: Track,
        quality: AudioQualityPref,
        sourcesConfig: SourcesConfig = SourcesConfig(),
    ): ResolvedAudio = resolveCandidateStreams(track, quality, sourcesConfig).firstOrNull()
        ?: error("Unable to resolve stream for ${track.title}")

    suspend fun resolveCandidateStreams(
        track: Track,
        quality: AudioQualityPref,
        sourcesConfig: SourcesConfig = SourcesConfig(),
    ): List<ResolvedAudio> = withContext(Dispatchers.IO) {
        if (track.id.startsWith("srv:") && track.streamPageUrl.startsWith("http")) {
            return@withContext listOf(
                ResolvedAudio(
                    streamUrl = track.streamPageUrl,
                    mimeType = guessAudioMime(track.streamPageUrl),
                    bitrateKbps = 320,
                    sourceTag = "SERVER",
                ),
            )
        }

        val candidates = mutableListOf<ResolvedAudio>()
        var lastError: Throwable? = null
        val activeOrder = sourcesConfig.audioOrder.filter { it in sourcesConfig.enabledAudioSources }
            .ifEmpty { AudioSourceId.entries.filter { it != AudioSourceId.CUSTOM_SERVER } }
        val tolSec = sourcesConfig.matchToleranceSec.coerceIn(2, 30)

        for (sourceId in activeOrder) {
            when (sourceId) {
                AudioSourceId.HQ_PRIMARY -> {
                    val shouldCheck = track.id.startsWith("hq:") ||
                        quality == AudioQualityPref.HIGH ||
                        quality == AudioQualityPref.HIGH_256
                    if (shouldCheck) {
                        runCatching { hqCatalog.resolvePrimaryCatalogStreams(track, quality, tolSec) }
                            .onSuccess { candidates.addAll(it) }
                            .onFailure { lastError = it }
                    }
                }
                AudioSourceId.HQ_ELECTRONIC -> {
                    if (track.streamPageUrl.startsWith("audius://") || candidates.isEmpty()) {
                        runCatching { hqCatalog.resolveElectronicStreams(track, tolSec) }
                            .onSuccess { candidates.addAll(it) }
                            .onFailure { lastError = it }
                    }
                }
                AudioSourceId.VIDEO_STREAM -> {
                    val videoUrl = track.streamPageUrl.takeIf { it.startsWith("http") }
                        ?: if (candidates.isEmpty()) {
                            searchYouTubeOnly("${track.title} ${track.artist}", songsOnly = true)
                                .firstOrNull()?.streamPageUrl
                        } else null

                    if (!videoUrl.isNullOrBlank()) {
                        val extractorResult = runCatching {
                            val info = StreamInfo.getInfo(ServiceList.YouTube, videoUrl)
                            val usableStreams = info.audioStreams
                                .filter { it.isUrl && !it.content.isNullOrBlank() }
                                .filter { stream ->
                                    val fmt = stream.format
                                    fmt == MediaFormat.M4A || fmt == MediaFormat.WEBMA || fmt == MediaFormat.WEBMA_OPUS || fmt == MediaFormat.MP3
                                }
                                .ifEmpty { info.audioStreams.filter { it.isUrl && !it.content.isNullOrBlank() } }

                            val related = info.relatedItems
                                .filterIsInstance<StreamInfoItem>()
                                .mapNotNull { it.toTrackOrNull() }
                                .take(15)

                            val primary = selectStreamByQuality(usableStreams, quality)
                            val ordered = buildList {
                                if (primary != null) add(primary)
                                addAll(
                                    usableStreams
                                        .filter { it.content != primary?.content }
                                        .sortedByDescending { it.averageBitrate.coerceAtLeast(it.bitrate / 1000) },
                                )
                            }

                            ordered.forEachIndexed { idx, stream ->
                                val br = stream.averageBitrate.coerceAtLeast(stream.bitrate / 1000)
                                candidates.add(
                                    ResolvedAudio(
                                        streamUrl = stream.content,
                                        mimeType = stream.format?.mimeType ?: "audio/mp4",
                                        bitrateKbps = br,
                                        relatedTracks = if (idx == 0) related else emptyList(),
                                        sourceTag = "STREAM",
                                    ),
                                )
                            }
                        }
                        if (extractorResult.isFailure && lastError == null) {
                            lastError = extractorResult.exceptionOrNull()
                        }

                        if (candidates.none { it.bitrateKbps >= 128 }) {
                            val videoId = extractYouTubeId(videoUrl) ?: track.id.removePrefix("yt:")
                            for (instance in pipedInstances) {
                                val piped = runCatching { fetchFromPiped(instance, videoId, quality) }.getOrNull()
                                if (piped != null) {
                                    candidates.add(piped.copy(sourceTag = "STREAM"))
                                    break
                                }
                            }
                        }
                    }
                }
                AudioSourceId.CUSTOM_SERVER -> {
                    val url = sourcesConfig.customServerUrl.trim()
                    if (url.isNotBlank() && candidates.isEmpty()) {
                        val srvMatch = runCatching {
                            listCustomServerTracks(url, sourcesConfig.customServerLabel)
                                .firstOrNull { it.title.contains(track.title.take(18), ignoreCase = true) }
                        }.getOrNull()
                        if (srvMatch != null) {
                            candidates.add(
                                ResolvedAudio(
                                    streamUrl = srvMatch.streamPageUrl,
                                    mimeType = guessAudioMime(srvMatch.streamPageUrl),
                                    bitrateKbps = 320,
                                    sourceTag = "SERVER",
                                ),
                            )
                        }
                    }
                }
            }
        }

        if (candidates.isEmpty()) {
            throw lastError ?: IllegalStateException("Unable to resolve stream for ${track.title}")
        }
        candidates
    }

    suspend fun listCustomServerTracks(
        rawServerUrl: String,
        serverLabel: String = "Shared Music Server",
    ): List<Track> = withContext(Dispatchers.IO) {
        val base = rawServerUrl.trim().trimEnd('/')
        if (!base.startsWith("http://") && !base.startsWith("https://")) return@withContext emptyList()
        val audioExts = setOf("mp3", "m4a", "flac", "wav", "ogg", "opus", "aac")

        // Try WebDAV PROPFIND first (works for Nextcloud / open WebDAV folders)
        val webdavTracks = runCatching {
            val body = """<?xml version="1.0"?><d:propfind xmlns:d="DAV:"><d:prop><d:displayname/></d:prop></d:propfind>"""
                .toRequestBody("application/xml".toMediaType())
            val req = Request.Builder()
                .url("$base/")
                .method("PROPFIND", body)
                .header("Depth", "1")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val xml = resp.body?.string().orEmpty()
                val hrefRegex = Regex("<(?:[a-zA-Z0-9]+:)?href>([^<]+)</(?:[a-zA-Z0-9]+:)?href>", RegexOption.IGNORE_CASE)
                val origin = base.substringBefore("/", missingDelimiterValue = base).let {
                    val m = Regex("^(https?://[^/]+)").find(base)
                    m?.groupValues?.get(1) ?: base
                }
                hrefRegex.findAll(xml).mapNotNull { match ->
                    val rawHref = match.groupValues[1].trim()
                    val decoded = runCatching { java.net.URLDecoder.decode(rawHref, "UTF-8") }.getOrDefault(rawHref)
                    val ext = decoded.substringAfterLast('.', "").lowercase()
                    if (ext !in audioExts) return@mapNotNull null
                    val fullUrl = when {
                        rawHref.startsWith("http") -> rawHref
                        rawHref.startsWith("/") -> "$origin$rawHref"
                        else -> "$base/$rawHref"
                    }
                    val fileName = decoded.substringAfterLast('/').substringBeforeLast('.')
                    Track(
                        id = "srv:${fullUrl.hashCode()}",
                        title = fileName.replace('_', ' ').replace('-', ' ').trim().ifBlank { "Server Track" },
                        artist = serverLabel.ifBlank { "Shared Music Server" },
                        album = "Network Folder",
                        streamPageUrl = fullUrl,
                        source = TrackSource.ONLINE,
                    )
                }.toList()
            }
        }.getOrDefault(emptyList())
        if (webdavTracks.isNotEmpty()) return@withContext webdavTracks

        // Fallback: plain HTTP directory index (<a href="...">)
        runCatching {
            val req = Request.Builder().url("$base/").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val html = resp.body?.string().orEmpty()
                val linkRegex = Regex("href=[\"']([^\"'#?]+)[\"']", RegexOption.IGNORE_CASE)
                val origin = Regex("^(https?://[^/]+)").find(base)?.groupValues?.get(1) ?: base
                linkRegex.findAll(html).mapNotNull { match ->
                    val rawHref = match.groupValues[1].trim()
                    val decoded = runCatching { java.net.URLDecoder.decode(rawHref, "UTF-8") }.getOrDefault(rawHref)
                    val ext = decoded.substringAfterLast('.', "").lowercase()
                    if (ext !in audioExts) return@mapNotNull null
                    val fullUrl = when {
                        rawHref.startsWith("http") -> rawHref
                        rawHref.startsWith("/") -> "$origin$rawHref"
                        else -> "$base/$rawHref"
                    }
                    val fileName = decoded.substringAfterLast('/').substringBeforeLast('.')
                    Track(
                        id = "srv:${fullUrl.hashCode()}",
                        title = fileName.replace('_', ' ').trim().ifBlank { "Server Track" },
                        artist = serverLabel.ifBlank { "Shared Music Server" },
                        album = "Network Folder",
                        streamPageUrl = fullUrl,
                        source = TrackSource.ONLINE,
                    )
                }.distinctBy { it.id }.take(120).toList()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun testAudioSource(
        sourceId: AudioSourceId,
        sourcesConfig: SourcesConfig,
    ): SourceTestResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        runCatching {
            when (sourceId) {
                AudioSourceId.HQ_PRIMARY -> {
                    val res = hqCatalog.searchSaavnTracks("test", limit = 1)
                    val ms = System.currentTimeMillis() - start
                    SourceTestResult(sourceId, res.isNotEmpty(), ms, if (res.isNotEmpty()) "${ms} ms • Ready" else "Empty response")
                }
                AudioSourceId.HQ_ELECTRONIC -> {
                    val res = hqCatalog.searchAudiusTracks("electronic", limit = 1)
                    val ms = System.currentTimeMillis() - start
                    SourceTestResult(sourceId, res.isNotEmpty(), ms, if (res.isNotEmpty()) "${ms} ms • Ready" else "Empty response")
                }
                AudioSourceId.VIDEO_STREAM -> {
                    val res = searchYouTubeOnly("music", songsOnly = true)
                    val ms = System.currentTimeMillis() - start
                    SourceTestResult(sourceId, res.isNotEmpty(), ms, if (res.isNotEmpty()) "${ms} ms • Ready" else "Unavailable")
                }
                AudioSourceId.CUSTOM_SERVER -> {
                    val url = sourcesConfig.customServerUrl.trim()
                    if (url.isBlank()) return@runCatching SourceTestResult(sourceId, false, 0L, "No server URL set")
                    val tracks = listCustomServerTracks(url, sourcesConfig.customServerLabel)
                    val ms = System.currentTimeMillis() - start
                    SourceTestResult(sourceId, tracks.isNotEmpty(), ms, if (tracks.isNotEmpty()) "${ms} ms • ${tracks.size} file(s)" else "No audio files found")
                }
            }
        }.getOrElse { err ->
            val ms = System.currentTimeMillis() - start
            SourceTestResult(sourceId, false, ms, err.localizedMessage?.take(48) ?: "Failed")
        }
    }

    private fun guessAudioMime(url: String): String = when (url.substringAfterLast('.', "").lowercase().substringBefore('?')) {
        "flac" -> "audio/flac"
        "mp3" -> "audio/mpeg"
        "ogg", "opus" -> "audio/ogg"
        "wav" -> "audio/wav"
        else -> "audio/mp4"
    }

    private fun selectStreamByQuality(
        streams: List<AudioStream>,
        quality: AudioQualityPref,
    ): AudioStream? {
        if (streams.isEmpty()) return null

        fun AudioStream.effectiveKbps(): Int =
            averageBitrate.coerceAtLeast(bitrate / 1000)

        fun AudioStream.codecBonus(): Int = when (format) {
            MediaFormat.WEBMA_OPUS -> 2
            MediaFormat.M4A -> 1
            else -> 0
        }

        // Highest real bitrate first; break ties toward Opus/M4A fidelity
        val rankedHighest = streams.sortedWith(
            compareByDescending<AudioStream> { it.effectiveKbps() }
                .thenByDescending { it.codecBonus() },
        )

        return when (quality) {
            AudioQualityPref.HIGH -> rankedHighest.firstOrNull { it.effectiveKbps() <= 320 }
                ?: rankedHighest.firstOrNull()

            AudioQualityPref.HIGH_256 -> rankedHighest.firstOrNull { it.effectiveKbps() <= 256 }
                ?: rankedHighest.minByOrNull { abs(it.effectiveKbps() - 256) }

            AudioQualityPref.BALANCED -> rankedHighest.minByOrNull {
                abs(it.effectiveKbps() - quality.targetBitrateKbps)
            }

            AudioQualityPref.DATA_SAVER -> rankedHighest.minByOrNull {
                val kbps = it.effectiveKbps()
                if (kbps <= 0) 9999 else kbps
            }
        }
    }

    private fun fetchFromPiped(
        baseUrl: String,
        videoId: String,
        quality: AudioQualityPref,
    ): ResolvedAudio? {
        if (videoId.isBlank()) return null
        val req = Request.Builder()
            .url("$baseUrl/streams/$videoId")
            .header("Accept", "application/json")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val root = json.parseToJsonElement(body).jsonObject
            val streams = root["audioStreams"]?.jsonArray ?: return null
            val candidates = streams.mapNotNull { elem ->
                val obj = elem.jsonObject
                val url = obj["url"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val mime = obj["mimeType"]?.jsonPrimitive?.content ?: "audio/mp4"
                val bitrate = (obj["bitrate"]?.jsonPrimitive?.intOrNull ?: 128_000) / 1000
                Triple(url, mime, bitrate)
            }
            if (candidates.isEmpty()) return null
            val chosen = when (quality) {
                AudioQualityPref.HIGH -> candidates.filter { it.third <= 320 }.maxByOrNull { it.third }
                    ?: candidates.maxByOrNull { it.third }
                AudioQualityPref.HIGH_256 -> candidates.filter { it.third <= 256 }.maxByOrNull { it.third }
                    ?: candidates.minByOrNull { abs(it.third - 256) }
                AudioQualityPref.BALANCED -> candidates.minByOrNull { abs(it.third - 128) }
                AudioQualityPref.DATA_SAVER -> candidates.minByOrNull { it.third }
            } ?: return null
            return ResolvedAudio(
                streamUrl = chosen.first,
                mimeType = chosen.second,
                bitrateKbps = chosen.third,
            )
        }
    }

    private fun StreamInfoItem.toTrackOrNull(): Track? {
        val pageUrl = url.orEmpty()
        val videoId = extractYouTubeId(pageUrl) ?: return null
        val durationSec = duration
        if (durationSec in 0L..1L) {
            // Skip livestreams unless needed; duration < 0 means live/unknown
        }
        val bestArt = thumbnails
            .maxByOrNull { it.width * it.height }
            ?.url
            ?.takeIf { it.isNotBlank() }
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        return Track(
            id = "yt:$videoId",
            title = name.orEmpty().ifBlank { "Untitled Track" },
            artist = uploaderName.orEmpty().ifBlank { "Unknown Artist" },
            album = "Lively Stream",
            durationMs = if (durationSec > 0) durationSec * 1000L else 0L,
            artworkUrl = bestArt,
            streamPageUrl = pageUrl,
            source = TrackSource.ONLINE,
        )
    }

    private fun extractYouTubeId(url: String): String? {
        if (url.isBlank()) return null
        val vParam = Regex("[?&]v=([a-zA-Z0-9_-]{6,})").find(url)?.groupValues?.getOrNull(1)
        if (!vParam.isNullOrBlank()) return vParam
        val short = Regex("youtu\\.be/([a-zA-Z0-9_-]{6,})").find(url)?.groupValues?.getOrNull(1)
        if (!short.isNullOrBlank()) return short
        return Regex("/(?:shorts|embed)/([a-zA-Z0-9_-]{6,})").find(url)?.groupValues?.getOrNull(1)
    }
}
