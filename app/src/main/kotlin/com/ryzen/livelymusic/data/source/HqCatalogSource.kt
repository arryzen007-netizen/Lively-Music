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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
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
 * Multi-source 320 kbps catalog resolver (AAC 320 kbps + MP3 320 kbps mirrors),
 * including vast Haryanvi & Punjabi catalogs and smart cross-matching for imported/video tracks.
 */
class HqCatalogSource(private val httpClient: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }
    private val streamCache = ConcurrentHashMap<String, List<Pair<Int, String>>>()

    suspend fun searchSaavnTracks(query: String, limit: Int = 15): List<Track> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext emptyList()

        val primary = runCatching { fetchSaavnVercel(clean, limit) }.getOrDefault(emptyList())
        if (primary.isNotEmpty()) return@withContext primary
        runCatching { fetchSaavnSumit(clean, limit) }.getOrDefault(emptyList())
    }

    suspend fun searchManySaavnQueries(queries: List<String>, perQuery: Int = 7): List<Track> = coroutineScope {
        val batches = queries.map { q ->
            async(Dispatchers.IO) {
                runCatching { searchSaavnTracks(q, limit = perQuery) }.getOrDefault(emptyList())
            }
        }.awaitAll()
        batches.flatten().distinctBy { it.id }
    }

    suspend fun loadHaryanviCatalog(): List<Track> = searchManySaavnQueries(
        queries = listOf(
            "Masoom Sharma Haryanvi",
            "Dhanda Nyoliwala",
            "Khasa Aala Chahar",
            "Sumit Goswami",
            "Raju Punjabi Haryanvi",
            "Pranjal Dahiya Haryanvi",
            "MC Square Haryanvi",
            "Latest Haryanvi Hits 2026",
        ),
        perQuery = 6,
    )

    suspend fun loadPunjabiCatalog(): List<Track> = searchManySaavnQueries(
        queries = listOf(
            "Karan Aujla Punjabi",
            "Diljit Dosanjh",
            "Sidhu Moose Wala",
            "Shubh Punjabi",
            "AP Dhillon",
            "Arjan Dhillon",
            "Guru Randhawa",
            "Latest Punjabi Hits 2026",
        ),
        perQuery = 6,
    )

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

    suspend fun resolvePrimaryCatalogStreams(
        track: Track,
        quality: AudioQualityPref,
        matchToleranceSec: Int = 8,
    ): List<ResolvedAudio> = withContext(Dispatchers.IO) {
        if (track.id.startsWith("hq:")) {
            val cached = streamCache[track.id]
            if (!cached.isNullOrEmpty()) {
                return@withContext rankStreamsByQuality(cached, quality)
            }
            val refreshed = searchSaavnTracks("${track.title} ${track.artist}", limit = 8)
            val exact = refreshed.firstOrNull { it.id == track.id }
                ?: findConfidentMatch(track.title, track.artist, track.durationMs, refreshed, matchToleranceSec)
            val streams = exact?.let { streamCache[it.id] }
            if (!streams.isNullOrEmpty()) {
                return@withContext rankStreamsByQuality(streams, quality)
            }
            return@withContext emptyList()
        }
        val cleanTitle = cleanQueryPart(track.title)
        val cleanArtist = cleanQueryPart(track.artist.split(",").firstOrNull().orEmpty())

        val pass1 = searchSaavnTracks("$cleanTitle $cleanArtist".trim(), limit = 8)
        findConfidentMatch(track.title, track.artist, track.durationMs, pass1, matchToleranceSec)?.let { best ->
            streamCache[best.id]?.let { tiers ->
                return@withContext rankStreamsByQuality(tiers, quality)
            }
        }
        if (cleanTitle.length >= 3) {
            val pass2 = searchSaavnTracks(cleanTitle, limit = 8)
            findConfidentMatch(track.title, track.artist, track.durationMs, pass2, matchToleranceSec)?.let { best ->
                streamCache[best.id]?.let { tiers ->
                    return@withContext rankStreamsByQuality(tiers, quality)
                }
            }
        }
        emptyList()
    }

    suspend fun resolveElectronicStreams(
        track: Track,
        matchToleranceSec: Int = 8,
    ): List<ResolvedAudio> = withContext(Dispatchers.IO) {
        if (track.streamPageUrl.startsWith("audius://")) {
            val id = track.streamPageUrl.removePrefix("audius://")
            return@withContext listOf(
                ResolvedAudio(
                    streamUrl = "https://discoveryprovider.audius.co/v1/tracks/$id/stream?app_name=LivelyMusic",
                    mimeType = "audio/mpeg",
                    bitrateKbps = 320,
                    sourceTag = "HQ-2",
                ),
            )
        }
        val cleanTitle = cleanQueryPart(track.title)
        val matches = searchAudiusTracks(cleanTitle, limit = 6)
        val best = findConfidentMatch(track.title, track.artist, track.durationMs, matches, matchToleranceSec)
        if (best != null && best.streamPageUrl.startsWith("audius://")) {
            val id = best.streamPageUrl.removePrefix("audius://")
            return@withContext listOf(
                ResolvedAudio(
                    streamUrl = "https://discoveryprovider.audius.co/v1/tracks/$id/stream?app_name=LivelyMusic",
                    mimeType = "audio/mpeg",
                    bitrateKbps = 320,
                    sourceTag = "HQ-2",
                ),
            )
        }
        emptyList()
    }

    suspend fun resolveStreamsForTrack(
        track: Track,
        quality: AudioQualityPref,
        matchToleranceSec: Int = 8,
    ): List<ResolvedAudio> = withContext(Dispatchers.IO) {
        if (track.streamPageUrl.startsWith("audius://")) {
            return@withContext resolveElectronicStreams(track, matchToleranceSec)
        }
        val primary = resolvePrimaryCatalogStreams(track, quality, matchToleranceSec)
        if (primary.isNotEmpty()) return@withContext primary
        resolveElectronicStreams(track, matchToleranceSec)
    }

    companion object {
        private val VERSION_MODIFIERS = setOf(
            "remix", "slowed", "reverb", "lofi", "cover", "karaoke",
            "instrumental", "live", "acoustic", "mashup", "ringtone",
            "sped", "unplugged", "dj", "nightcore", "8d",
        )

        fun isStrictTrackMatch(
            sourceTitle: String,
            sourceArtist: String,
            sourceDurationMs: Long,
            candidate: Track,
            matchToleranceSec: Int = 8,
        ): Boolean {
            val rawSrcTitle = sourceTitle.lowercase()
            val rawCandTitle = candidate.title.lowercase()

            // Version modifiers (remix / slowed / lofi / cover / karaoke / live / etc.) must match
            val srcMods = VERSION_MODIFIERS.filter { Regex("\\b$it\\b").containsMatchIn(rawSrcTitle) }.toSet()
            val candMods = VERSION_MODIFIERS.filter { Regex("\\b$it\\b").containsMatchIn(rawCandTitle) }.toSet()
            if (srcMods != candMods) return false

            val srcNorm = normWords(stripNoise(sourceTitle))
            val candNorm = normWords(stripNoise(candidate.title))
            if (srcNorm.isBlank() || candNorm.isBlank()) return false

            val srcTokens = srcNorm.split(" ").filter { it.length >= 2 }.toSet()
            val candTokens = candNorm.split(" ").filter { it.length >= 2 }.toSet()
            val exactTitle = candNorm == srcNorm
            val jaccard = if (srcTokens.isEmpty() || candTokens.isEmpty()) 0f else {
                val inter = srcTokens.intersect(candTokens).size.toFloat()
                val union = srcTokens.union(candTokens).size.toFloat()
                inter / union
            }
            // Also handle "Artist - Song Title" format in video titles
            val dashPart = sourceTitle.substringAfter("-", missingDelimiterValue = "").trim()
            val dashNorm = if (dashPart.isNotBlank()) normWords(stripNoise(dashPart)) else ""
            val titleMatch = exactTitle ||
                (dashNorm.isNotBlank() && candNorm == dashNorm) ||
                jaccard >= 0.80f
            if (!titleMatch) return false

            // Duration check
            val toleranceMs = matchToleranceSec.coerceIn(2, 30) * 1000L
            if (sourceDurationMs > 0L && candidate.durationMs > 0L &&
                abs(candidate.durationMs - sourceDurationMs) > toleranceMs
            ) {
                return false
            }

            // Artist check (required whenever both sides have a known artist)
            val srcArtistNorm = normWords(stripNoise(sourceArtist.split(",").firstOrNull().orEmpty()))
            val candArtistNorm = normWords(stripNoise(candidate.artist))
            val hasSrcArtist = srcArtistNorm.length >= 2 &&
                !srcArtistNorm.contains("unknown artist") &&
                !srcArtistNorm.contains("local artist")
            val hasCandArtist = candArtistNorm.length >= 2 &&
                !candArtistNorm.contains("unknown artist")
            if (hasSrcArtist && hasCandArtist) {
                val srcArtistTokens = srcArtistNorm.split(" ").filter { it.length >= 3 }.toSet()
                val candArtistTokens = candArtistNorm.split(" ").filter { it.length >= 3 }.toSet()
                val srcRawNorm = normWords(stripNoise(sourceTitle))
                val artistOverlap = candArtistTokens.any { it in srcArtistTokens } ||
                    candArtistTokens.any { srcRawNorm.contains(it) } ||
                    srcArtistNorm == candArtistNorm ||
                    candArtistNorm.contains(srcArtistNorm) ||
                    srcArtistNorm.contains(candArtistNorm)
                if (!artistOverlap) return false
            }

            return true
        }

        private fun stripNoise(raw: String): String =
            raw.replace(Regex("\\s*[\\[(].*?[\\])]"), "")
                .replace(Regex("\\b(official|video|music|lyrics?|audio|full|song|new|latest|hd|4k|visualizer|mp3|320\\s*kbps)\\b", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*-\\s*(topic|vevo).*$", RegexOption.IGNORE_CASE), "")
                .trim()

        private fun normWords(raw: String): String =
            raw.lowercase().replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()
    }

    private fun findConfidentMatch(
        rawSourceTitle: String,
        rawSourceArtist: String,
        targetDurationMs: Long,
        candidates: List<Track>,
        matchToleranceSec: Int = 8,
    ): Track? = candidates.firstOrNull { cand ->
        isStrictTrackMatch(
            sourceTitle = rawSourceTitle,
            sourceArtist = rawSourceArtist,
            sourceDurationMs = targetDurationMs,
            candidate = cand,
            matchToleranceSec = matchToleranceSec,
        )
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
                sourceTag = "HQ-1",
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
            .replace(Regex("\\b(official|video|music|lyrics?|audio|full|song|new|latest|hd|4k)\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*-\\s*(topic|vevo).*$", RegexOption.IGNORE_CASE), "")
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
