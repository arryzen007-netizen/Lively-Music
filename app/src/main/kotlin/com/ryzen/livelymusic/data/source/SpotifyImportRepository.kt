/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.data.source

import com.ryzen.livelymusic.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

data class SpotifyTrackSeed(
    val title: String,
    val artist: String,
    val durationMs: Long,
)

data class ImportedSpotifyCollection(
    val title: String,
    val subtitle: String,
    val sourceKind: String,
    val seeds: List<SpotifyTrackSeed>,
)

data class SpotifyImportProgress(
    val isRunning: Boolean = false,
    val playlistTitle: String = "",
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val matchedTracks: List<Track> = emptyList(),
    val error: String? = null,
    val finishedPlaylistId: String? = null,
)

class SpotifyImportRepository(
    private val httpClient: OkHttpClient,
    private val onlineSource: OnlineMusicSource,
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        private const val BROWSER_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }

    suspend fun fetchPublicCollection(rawInput: String): ImportedSpotifyCollection = withContext(Dispatchers.IO) {
        val (kind, id) = resolveSpotifyResource(rawInput)
        val embedUrl = "https://open.spotify.com/embed/$kind/$id"
        val req = Request.Builder()
            .url(embedUrl)
            .header("User-Agent", BROWSER_UA)
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()

        val html = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("Could not load public Spotify $kind (HTTP ${resp.code}). Make sure the link is public.")
            }
            resp.body?.string().orEmpty()
        }

        val nextDataJson = extractNextDataJson(html)
            ?: error("Spotify did not expose public track metadata for this link. Verify the playlist is set to Public.")

        parseNextDataEntity(nextDataJson, kind)
    }

    suspend fun matchSeedsToStreams(
        seeds: List<SpotifyTrackSeed>,
        onProgress: (completed: Int, total: Int) -> Unit,
    ): List<Track> = coroutineScope {
        val total = seeds.size
        val completed = AtomicInteger(0)
        val semaphore = Semaphore(4)

        val matchedPairs = seeds.mapIndexed { idx, seed ->
            async(Dispatchers.IO) {
                val matched = semaphore.withPermit {
                    findBestMatch(seed)
                }
                val done = completed.incrementAndGet()
                onProgress(done, total)
                idx to matched
            }
        }.awaitAll()

        matchedPairs
            .sortedBy { it.first }
            .mapNotNull { it.second }
            .distinctBy { it.id }
    }

    internal fun resolveSpotifyResource(rawInput: String): Pair<String, String> {
        val trimmed = rawInput.trim()
        require(trimmed.isNotEmpty()) { "Paste a Spotify playlist, album, or track link first." }

        // Direct URI syntax: spotify:playlist:37i9dQZF1DXcBWIGoYBM5M
        Regex("spotify:(playlist|album|track):([A-Za-z0-9]{10,})").find(trimmed)?.let { m ->
            return m.groupValues[1] to m.groupValues[2]
        }

        var candidateUrl = trimmed
        if (!candidateUrl.startsWith("http://") && !candidateUrl.startsWith("https://")) {
            if (candidateUrl.contains("spotify.")) {
                candidateUrl = "https://$candidateUrl"
            }
        }

        // Resolve spotify.link / spotify.app.link short share URLs via HTTP redirect
        if (candidateUrl.contains("spotify.link") || candidateUrl.contains("spotify.app.link")) {
            runCatching {
                val req = Request.Builder()
                    .url(candidateUrl)
                    .header("User-Agent", BROWSER_UA)
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    candidateUrl = resp.request.url.toString()
                }
            }
        }

        Regex("open\\.spotify\\.com/(?:intl-[a-z-]+/)?(?:embed/)?(playlist|album|track)/([A-Za-z0-9]{10,})")
            .find(candidateUrl)
            ?.let { m ->
                return m.groupValues[1] to m.groupValues[2]
            }

        error("Unsupported Spotify URL. Paste an open.spotify.com playlist, album, or track link.")
    }

    internal fun extractNextDataJson(html: String): String? {
        val regex = Regex("<script\\s+id=[\"']__NEXT_DATA__[\"'][^>]*>(.*?)</script>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        return regex.find(html)?.groupValues?.getOrNull(1)?.trim()
    }

    internal fun parseNextDataEntity(rawJson: String, fallbackKind: String): ImportedSpotifyCollection {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val entity = root["props"]?.jsonObject
            ?.get("pageProps")?.jsonObject
            ?.get("state")?.jsonObject
            ?.get("data")?.jsonObject
            ?.get("entity")?.jsonObject
            ?: error("Missing Spotify entity payload.")

        val title = entity.stringOrEmpty("name")
            .ifBlank { entity.stringOrEmpty("title") }
            .ifBlank { "Imported Spotify Mix" }
        val subtitle = entity.stringOrEmpty("subtitle")
            .replace('\u00A0', ' ')
            .ifBlank { "Imported from Spotify" }
        val kind = entity.stringOrEmpty("type").ifBlank { fallbackKind }

        val seeds = mutableListOf<SpotifyTrackSeed>()
        val trackList = entity["trackList"]?.jsonArray
        if (trackList != null && trackList.isNotEmpty()) {
            trackList.forEach { elem ->
                val obj = elem.jsonObject
                val tTitle = obj.stringOrEmpty("title").ifBlank { obj.stringOrEmpty("name") }
                val tArtist = obj.stringOrEmpty("subtitle").replace('\u00A0', ' ')
                val dur = obj["duration"]?.jsonPrimitive?.longOrNull ?: 0L
                if (tTitle.isNotBlank()) {
                    seeds.add(
                        SpotifyTrackSeed(
                            title = tTitle,
                            artist = tArtist.ifBlank { "Unknown Artist" },
                            durationMs = dur,
                        ),
                    )
                }
            }
        } else if (kind == "track") {
            val dur = entity["duration"]?.jsonPrimitive?.longOrNull ?: 0L
            seeds.add(
                SpotifyTrackSeed(
                    title = title,
                    artist = subtitle,
                    durationMs = dur,
                ),
            )
        }

        if (seeds.isEmpty()) {
            error("No public tracks found in \"$title\". Make sure the playlist is public and non-empty.")
        }

        return ImportedSpotifyCollection(
            title = title,
            subtitle = subtitle,
            sourceKind = kind,
            seeds = seeds,
        )
    }

    private suspend fun findBestMatch(seed: SpotifyTrackSeed): Track? {
        val cleanArtist = seed.artist.split(",").firstOrNull()?.trim().orEmpty()
        val query = "${seed.title} $cleanArtist".trim()
        val candidates = runCatching {
            onlineSource.searchTracks(query, songsOnly = true)
        }.getOrDefault(emptyList())

        if (candidates.isEmpty()) return null

        val targetTitle = seed.title.lowercase()
        val targetArtist = cleanArtist.lowercase()

        return candidates.minByOrNull { candidate ->
            var penalty = 0L
            val candTitle = candidate.title.lowercase()
            val candArtist = candidate.artist.lowercase()
            if (!candTitle.contains(targetTitle) && !targetTitle.contains(candTitle)) {
                penalty += 25_000L
            }
            if (targetArtist.isNotBlank() && !candArtist.contains(targetArtist) && !candTitle.contains(targetArtist)) {
                penalty += 15_000L
            }
            if (seed.durationMs > 0L && candidate.durationMs > 0L) {
                penalty += abs(candidate.durationMs - seed.durationMs)
            }
            penalty
        }?.copy(
            // Preserve Spotify artist/title if YouTube uploader was "Topic" or noisy
            artist = if (seed.artist.isNotBlank() && seed.artist != "Unknown Artist") seed.artist else candidates.first().artist,
        )
    }

    private fun JsonObject.stringOrEmpty(key: String): String =
        this[key]?.jsonPrimitive?.content.orEmpty().trim()
}
