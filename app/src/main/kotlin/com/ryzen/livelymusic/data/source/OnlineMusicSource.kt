/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.data.source

import com.ryzen.livelymusic.data.model.AudioQualityPref
import com.ryzen.livelymusic.data.model.HomePersonalizationConfig
import com.ryzen.livelymusic.data.model.HomeSection
import com.ryzen.livelymusic.data.model.ResolvedAudio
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
import okhttp3.OkHttpClient
import okhttp3.Request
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

    suspend fun searchTracks(query: String, songsOnly: Boolean = true): List<Track> = coroutineScope {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@coroutineScope emptyList()

        val hqDeferred = async(Dispatchers.IO) {
            if (songsOnly) hqCatalog.searchSaavnTracks(trimmed, limit = 12) else emptyList()
        }
        val audiusDeferred = async(Dispatchers.IO) {
            if (songsOnly) hqCatalog.searchAudiusTracks(trimmed, limit = 6) else emptyList()
        }
        val ytDeferred = async(Dispatchers.IO) {
            searchYouTubeOnly(trimmed, songsOnly)
        }

        val hq = hqDeferred.await()
        val yt = ytDeferred.await()
        val audius = audiusDeferred.await()

        val seenKeys = mutableSetOf<String>()
        buildList {
            (hq + yt + audius).forEach { track ->
                val dedupeKey = "${track.title.lowercase().take(28)}|${track.artist.lowercase().take(16)}"
                if (seenKeys.add(dedupeKey) || track.id.startsWith("hq:")) {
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
                        subtitle = "Audius high-bitrate mixes",
                        tracks = synth,
                    ),
                )
            }
        }
    }

    suspend fun resolveAudioStream(
        track: Track,
        quality: AudioQualityPref,
    ): ResolvedAudio = resolveCandidateStreams(track, quality).firstOrNull()
        ?: error("Unable to resolve stream for ${track.title}")

    suspend fun resolveCandidateStreams(
        track: Track,
        quality: AudioQualityPref,
    ): List<ResolvedAudio> = withContext(Dispatchers.IO) {
        val candidates = mutableListOf<ResolvedAudio>()
        var lastError: Throwable? = null

        // 1. Resolve from 320 kbps HQ catalog (direct or auto cross-matched by title + artist)
        val shouldCheckHq = track.id.startsWith("hq:") ||
            track.streamPageUrl.startsWith("audius://") ||
            quality == AudioQualityPref.HIGH ||
            quality == AudioQualityPref.HIGH_256

        if (shouldCheckHq) {
            runCatching { hqCatalog.resolveStreamsForTrack(track, quality) }
                .onSuccess { hqList -> candidates.addAll(hqList) }
                .onFailure { lastError = it }
        }

        // 2. If native HTTP(S) YouTube URL exists, extract YouTube / Piped fallbacks too
        val youtubeUrl = track.streamPageUrl.takeIf { it.startsWith("http") }
            ?: if (candidates.isEmpty()) {
                // Cross-fallback: find YouTube stream by title+artist if HQ source missed
                searchYouTubeOnly("${track.title} ${track.artist}", songsOnly = true)
                    .firstOrNull()?.streamPageUrl
            } else {
                null
            }

        if (!youtubeUrl.isNullOrBlank()) {
            val extractorResult = runCatching {
                val info = StreamInfo.getInfo(ServiceList.YouTube, youtubeUrl)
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
                        ),
                    )
                }
            }
            if (extractorResult.isFailure && lastError == null) {
                lastError = extractorResult.exceptionOrNull()
            }

            if (candidates.none { it.bitrateKbps >= 128 }) {
                val videoId = extractYouTubeId(youtubeUrl) ?: track.id.removePrefix("yt:")
                for (instance in pipedInstances) {
                    val piped = runCatching { fetchFromPiped(instance, videoId, quality) }.getOrNull()
                    if (piped != null) {
                        candidates.add(piped)
                        break
                    }
                }
            }
        }

        if (candidates.isEmpty()) {
            throw lastError ?: IllegalStateException("Unable to resolve stream for ${track.title}")
        }
        candidates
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
