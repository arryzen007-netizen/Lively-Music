/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.data.source

import com.ryzen.livelymusic.data.model.AudioQualityPref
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

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.tokhmi.xyz",
    )

    suspend fun searchTracks(query: String, songsOnly: Boolean = true): List<Track> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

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

        if (items.isNotEmpty() || !songsOnly) return@withContext items

        // Fallback to general search if strict MUSIC_SONGS filter returns nothing
        runCatching {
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

    suspend fun loadDiscoverSections(): List<HomeSection> = coroutineScope {
        val trendingDeferred = async(Dispatchers.IO) {
            runCatching {
                val extractor = ServiceList.YouTube.kioskList.defaultKioskExtractor
                val info = KioskInfo.getInfo(extractor)
                info.relatedItems.mapNotNull { it.toTrackOrNull() }.take(18)
            }.getOrDefault(emptyList())
        }
        val hitsDeferred = async(Dispatchers.IO) {
            runCatching { searchTracks("top global hits audio", songsOnly = true).take(14) }
                .getOrDefault(emptyList())
        }
        val chillDeferred = async(Dispatchers.IO) {
            runCatching { searchTracks("lofi chill beats mix", songsOnly = false).take(12) }
                .getOrDefault(emptyList())
        }
        val phonkDeferred = async(Dispatchers.IO) {
            runCatching { searchTracks("night drive synthwave electronic", songsOnly = true).take(12) }
                .getOrDefault(emptyList())
        }

        buildList {
            val hits = hitsDeferred.await()
            if (hits.isNotEmpty()) {
                add(
                    HomeSection(
                        id = "top_hits",
                        title = "Fresh Global Hits",
                        subtitle = "Picked live for Lively Music",
                        tracks = hits,
                    ),
                )
            }
            val trending = trendingDeferred.await()
            if (trending.isNotEmpty()) {
                add(
                    HomeSection(
                        id = "trending_now",
                        title = "Trending Waves",
                        subtitle = "Popular streams right now",
                        tracks = trending,
                    ),
                )
            }
            val chill = chillDeferred.await()
            if (chill.isNotEmpty()) {
                add(
                    HomeSection(
                        id = "chill_focus",
                        title = "Midnight Glass & Focus",
                        subtitle = "Ambient, lo-fi and study sessions",
                        tracks = chill,
                    ),
                )
            }
            val synth = phonkDeferred.await()
            if (synth.isNotEmpty()) {
                add(
                    HomeSection(
                        id = "night_drive",
                        title = "Neon Drive",
                        subtitle = "Electronic, synth & high-energy",
                        tracks = synth,
                    ),
                )
            }
        }
    }

    suspend fun resolveAudioStream(
        track: Track,
        quality: AudioQualityPref,
    ): ResolvedAudio = withContext(Dispatchers.IO) {
        val extractorResult = runCatching {
            val info = StreamInfo.getInfo(ServiceList.YouTube, track.streamPageUrl)
            val usableStreams = info.audioStreams
                .filter { it.isUrl && !it.content.isNullOrBlank() }
                .filter { stream ->
                    val fmt = stream.format
                    fmt == MediaFormat.M4A || fmt == MediaFormat.WEBMA || fmt == MediaFormat.WEBMA_OPUS || fmt == MediaFormat.MP3
                }
                .ifEmpty { info.audioStreams.filter { it.isUrl && !it.content.isNullOrBlank() } }

            val picked = selectStreamByQuality(usableStreams, quality)
                ?: error("No playable audio stream available")

            val related = info.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { it.toTrackOrNull() }
                .take(15)

            val bitrate = picked.averageBitrate.coerceAtLeast(picked.bitrate / 1000)

            // If 320k/256k tier is requested and primary source only yielded < 128 kbps, also probe Piped
            if ((quality == AudioQualityPref.HIGH || quality == AudioQualityPref.HIGH_256) && bitrate in 1..127) {
                val videoId = extractYouTubeId(track.streamPageUrl) ?: track.id.removePrefix("yt:")
                val betterPiped = pipedInstances.firstNotNullOfOrNull { inst ->
                    runCatching { fetchFromPiped(inst, videoId, quality) }.getOrNull()
                }
                if (betterPiped != null && betterPiped.bitrateKbps > bitrate) {
                    return@withContext betterPiped.copy(relatedTracks = related)
                }
            }

            ResolvedAudio(
                streamUrl = picked.content,
                mimeType = picked.format?.mimeType ?: "audio/mp4",
                bitrateKbps = bitrate,
                relatedTracks = related,
            )
        }

        if (extractorResult.isSuccess) return@withContext extractorResult.getOrThrow()

        // Resilient Piped JSON fallback if primary extraction fails
        val videoId = extractYouTubeId(track.streamPageUrl) ?: track.id.removePrefix("yt:")
        for (instance in pipedInstances) {
            val piped = runCatching { fetchFromPiped(instance, videoId, quality) }.getOrNull()
            if (piped != null) return@withContext piped
        }

        throw extractorResult.exceptionOrNull()
            ?: IllegalStateException("Unable to resolve stream for ${track.title}")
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
