/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * App created by ryzen.
 */
package com.ryzen.livelymusic.data.source

import com.ryzen.livelymusic.data.model.AudioQualityPref
import com.ryzen.livelymusic.data.model.ResolvedAudio
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Multi-source 320 kbps catalog resolver (AAC 320 kbps + Audius 320 kbps MP3 mirrors).
 */
class HqCatalogSource(private val httpClient: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    // Caches resolved bitrate-tiered stream lists by track ID for instant playback & download
    private val streamCache = ConcurrentHashMap<String, List<Pair<Int, String>>>()

    suspend fun searchSaavnTracks(query: String, limit: Int = 15): List<Track> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext emptyList()

        // Try Vercel mirror first (fast + clean primaryArtists), then Sumit mirror
        val primary = runCatching { fetchSaavnVercel(clean, limit) }.getOrDefault(emptyList())
        if (primary.isNotEmpty()) return@withContext primary
        runCatching { fetchSaavnSumit(clean, limit) }.getOrDefault(emptyList())
    }

    suspend fun searchAudiusTracks(query: String, limit: Int = 8): List<Track> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext emptyList()
        runCatching {
            val url = "https://discoveryprovider.audius.co/v1/tracks/search".toHttpUrl().newBuilder()
                .addQueryParameter("query", clean)
                .addQueryParameter("app_name", "LivelyMusic")
                .build()
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val body = resp.body?.string() ?: return@runCatching emptyList()
                val arr = json.parseToJsonElement(body).jsonObject["data"]?.jsonArray ?: return@runCatching emptyList()
                arr.take(limit).mapNotNull { el ->
                    val obj = el.jsonObject
                    val id = obj.str("id")
                    val title = decodeHtmlEntities(obj.str("title"))
                    if (id.isBlank() || title.isBlank()) return@mapNotNull null
                    val user = obj["user"]?.jsonObject?.str("name").orEmpty().ifBlank { "Independent Artist" }
                    val durSec = obj["duration"]?.jsonPrimitive?.longOrNull ?: 0L
                    val artObj = obj["artwork"] as? JsonObject
                    val art = artObj?.str("480x480")?.takeIf { it.isNotBlank() }
                        ?: artObj?.str("1000x1000")?.takeIf { it.isNotBlank() }
                        ?: artObj?.str("150x150").orEmpty()
                    Track(
                        id = "aud:$id",
                        title = title,
                        artist = decodeHtmlEntities(user),
                        album = obj.str("genre").ifBlank { "320k Stream" },
                        durationMs = durSec * 1000L,
                        artworkUrl = art,
                        streamPageUrl = "audius://$id",
                        source = TrackSource.ONLINE,
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun resolveStreamsForTrack(
        track: Track,
        quality: AudioQualityPref,
    ): List<ResolvedAudio> = withContext(Dispatchers.IO) {
        if (track.streamPageUrl.startsWith("audius://")) {
            val id = track.streamPageUrl.removePrefix("audius://")
            return@withContext listOf(
                ResolvedAudio(
                    streamUrl = "https://discoveryprovider.audius.co/v1/tracks/$id/stream?app_name=LivelyMusic",
                    mimeType = "audio/mpeg",
                    bitrateKbps = 320,
                ),
            )
        }

        if (track.id.startsWith("hq:")) {
            val cached = streamCache[track.id]
            if (!cached.isNullOrEmpty()) {
                return@withContext rankStreamsByQuality(cached, quality)
            }
            val refreshed = searchSaavnTracks("${track.title} ${track.artist}", limit = 5)
            val exact = refreshed.firstOrNull { it.id == track.id } ?: refreshed.firstOrNull()
            val streams = exact?.let { streamCache[it.id] }
            if (!streams.isNullOrEmpty()) {
                return@withContext rankStreamsByQuality(streams, quality)
            }
        }

        // Cross-match non-HQ tracks (e.g. from YouTube or Spotify Import) to get real 320 kbps AAC
        val cleanTitle = cleanQueryPart(track.title)
        val cleanArtist = cleanQueryPart(track.artist.split(",").firstOrNull().orEmpty())
        val matches = searchSaavnTracks("$cleanTitle $cleanArtist".trim(), limit = 5)
        val best = findConfidentMatch(cleanTitle, cleanArtist, track.durationMs, matches)
        if (best != null) {
            val tiers = streamCache[best.id]
            if (!tiers.isNullOrEmpty()) {
                return@withContext rankStreamsByQuality(tiers, quality)
            }
        }

        emptyList()
    }

    private fun findConfidentMatch(
        cleanTitle: String,
        cleanArtist: String,
        targetDurationMs: Long,
        candidates: List<Track>,
    ): Track? {
        if (candidates.isEmpty() || cleanTitle.isBlank()) return null
        val tNorm = normalizeWords(cleanTitle)
        val aNorm = normalizeWords(cleanArtist)

        return candidates.firstOrNull { cand ->
            val cTitle = normalizeWords(cleanQueryPart(cand.title))
            val cArtist = normalizeWords(cleanQueryPart(cand.artist))
            val titleMatch = cTitle == tNorm || cTitle.contains(tNorm) || tNorm.contains(cTitle)
            if (!titleMatch) return@firstOrNull false

            val artistMatch = aNorm.isBlank() || cArtist.contains(aNorm) || aNorm.contains(cArtist) ||
                aNorm.split(" ").any { word -> word.length >= 3 && cArtist.contains(word) }
            val durationClose = targetDurationMs <= 0L || cand.durationMs <= 0L ||
                abs(cand.durationMs - targetDurationMs) <= 15_000L

            artistMatch && durationClose
        }
    }

    internal fun rankStreamsByQuality(
        tiers: List<Pair<Int, String>>,
        quality: AudioQualityPref,
    ): List<ResolvedAudio> {
        if (tiers.isEmpty()) return emptyList()
        val ordered = when (quality) {
            AudioQualityPref.HIGH -> tiers.sortedByDescending { it.first }
            AudioQualityPref.HIGH_256 -> tiers.sortedWith(
                compareBy<Pair<Int, String>> { it.first > 256 }.thenByDescending { it.first },
            )
            AudioQualityPref.BALANCED -> tiers.sortedBy { abs(it.first - 160).coerceAtMost(abs(it.first - 128)) }
            AudioQualityPref.DATA_SAVER -> tiers.sortedBy { abs(it.first - 64) }
        }
        return ordered.map { (kbps, url) ->
            ResolvedAudio(
                streamUrl = url,
                mimeType = "audio/mp4",
                bitrateKbps = kbps,
            )
        }
    }

    private fun fetchSaavnVercel(query: String, limit: Int): List<Track> {
        val url = "https://jiosaavn-api-privatecvc2.vercel.app/search/songs".toHttpUrl().newBuilder()
            .addQueryParameter("query", query)
            .addQueryParameter("limit", limit.toString())
            .build()
        val req = Request.Builder().url(url).header("Accept", "application/json").build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string() ?: return emptyList()
            val results = json.parseToJsonElement(body).jsonObject["data"]?.jsonObject
                ?.get("results")?.jsonArray ?: return emptyList()
            return results.mapNotNull { parseSaavnSongObj(it.jsonObject) }
        }
    }

    private fun fetchSaavnSumit(query: String, limit: Int): List<Track> {
        val url = "https://saavn.sumit.co/api/search/songs".toHttpUrl().newBuilder()
            .addQueryParameter("query", query)
            .addQueryParameter("limit", limit.toString())
            .build()
        val req = Request.Builder().url(url).header("Accept", "application/json").build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string() ?: return emptyList()
            val results = json.parseToJsonElement(body).jsonObject["data"]?.jsonObject
                ?.get("results")?.jsonArray ?: return emptyList()
            return results.mapNotNull { parseSaavnSongObj(it.jsonObject) }
        }
    }

    internal fun parseSaavnSongObj(obj: JsonObject): Track? {
        val id = obj.str("id")
        val rawTitle = obj.str("name").ifBlank { obj.str("title") }
        val title = decodeHtmlEntities(rawTitle)
        if (id.isBlank() || title.isBlank()) return null

        val artist = decodeHtmlEntities(extractArtists(obj)).ifBlank { "Unknown Artist" }
        val albumName = decodeHtmlEntities(
            (obj["album"] as? JsonObject)?.str("name").orEmpty(),
        ).ifBlank { "320 kbps Stream" }

        val durationSec = obj["duration"]?.jsonPrimitive?.content?.toLongOrNull()
            ?: obj["duration"]?.jsonPrimitive?.longOrNull
            ?: 0L

        val artwork = extractBestImage(obj["image"] as? JsonArray)
        val streams = extractDownloadTiers(obj["downloadUrl"] as? JsonArray)
        if (streams.isEmpty()) return null

        val trackId = "hq:$id"
        streamCache[trackId] = streams

        return Track(
            id = trackId,
            title = title,
            artist = artist,
            album = albumName,
            durationMs = durationSec * 1000L,
            artworkUrl = artwork,
            streamPageUrl = "hq://$id",
            source = TrackSource.ONLINE,
        )
    }

    private fun extractArtists(obj: JsonObject): String {
        val direct = obj.str("primaryArtists")
        if (direct.isNotBlank()) return direct
        val artistsObj = obj["artists"] as? JsonObject ?: return ""
        val primary = artistsObj["primary"] as? JsonArray ?: artistsObj["all"] as? JsonArray ?: return ""
        return primary.mapNotNull { (it as? JsonObject)?.str("name")?.takeIf { n -> n.isNotBlank() } }
            .distinct()
            .take(3)
            .joinToString(", ")
    }

    private fun extractBestImage(arr: JsonArray?): String {
        if (arr == null || arr.isEmpty()) return ""
        val last = arr.lastOrNull() as? JsonObject ?: return ""
        return last.str("link").ifBlank { last.str("url") }
    }

    private fun extractDownloadTiers(arr: JsonArray?): List<Pair<Int, String>> {
        if (arr == null) return emptyList()
        return arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val qStr = obj.str("quality")
            val kbps = Regex("(\\d+)").find(qStr)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 160
            val link = obj.str("link").ifBlank { obj.str("url") }
            if (link.isBlank()) null else kbps to link
        }
    }

    private fun JsonObject.str(key: String): String {
        val el: JsonElement = this[key] ?: return ""
        return runCatching { el.jsonPrimitive.content }.getOrDefault("").trim()
    }

    private fun cleanQueryPart(raw: String): String =
        raw.replace(Regex("\\s*[\\[(].*?[\\])]"), "")
            .replace(Regex("\\s*-\\s*(official|lyric|audio|topic|vevo).*$", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun normalizeWords(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()

    private fun decodeHtmlEntities(input: String): String =
        input.replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
}
