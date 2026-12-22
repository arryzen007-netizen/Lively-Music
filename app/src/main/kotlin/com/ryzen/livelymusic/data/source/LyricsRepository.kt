/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.data.source

import com.ryzen.livelymusic.data.model.LyricsLine
import com.ryzen.livelymusic.data.model.LyricsResult
import com.ryzen.livelymusic.data.model.LyricsSourceId
import com.ryzen.livelymusic.data.model.SourcesConfig
import com.ryzen.livelymusic.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

class LyricsRepository(private val httpClient: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = object : LinkedHashMap<String, LyricsResult>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, LyricsResult>?): Boolean = size > 40
    }

    suspend fun fetchLyrics(
        track: Track,
        sourcesConfig: SourcesConfig = SourcesConfig(),
    ): LyricsResult? = withContext(Dispatchers.IO) {
        val activeSources = sourcesConfig.lyricsOrder.filter { it in sourcesConfig.enabledLyricsSources }
        if (activeSources.isEmpty()) return@withContext null

        val cacheKey = "${track.id}|${activeSources.joinToString(",")}"
        cache[cacheKey]?.let { return@withContext it }

        val cleanTitle = cleanSongTitle(track.title)
        val cleanArtist = cleanArtistName(track.artist)

        var result: LyricsResult? = null
        for (source in activeSources) {
            result = when (source) {
                LyricsSourceId.SYNCED_DB -> fetchFromSyncedDb(track, cleanTitle, cleanArtist)
                LyricsSourceId.PUBLIC_MIRROR -> fetchFromPublicMirror(cleanTitle, cleanArtist)
            }
            if (result != null) break
        }

        if (result != null) {
            synchronized(cache) { cache[cacheKey] = result }
        }
        result
    }

    private fun fetchFromSyncedDb(track: Track, cleanTitle: String, cleanArtist: String): LyricsResult? {
        val exact = runCatching {
            val builder = "https://lrclib.net/api/get".toHttpUrl().newBuilder()
                .addQueryParameter("track_name", cleanTitle)
                .addQueryParameter("artist_name", cleanArtist)
            if (track.durationMs > 0L) {
                builder.addQueryParameter("duration", (track.durationMs / 1000L).toString())
            }
            executeLyricsObject(builder.build().toString())
        }.getOrNull()

        return exact ?: runCatching {
            val q = "$cleanTitle $cleanArtist".trim()
            val url = "https://lrclib.net/api/search".toHttpUrl().newBuilder()
                .addQueryParameter("q", q)
                .build()
                .toString()
            executeLyricsSearch(url)
        }.getOrNull()
    }

    private fun fetchFromPublicMirror(cleanTitle: String, cleanArtist: String): LyricsResult? {
        if (cleanTitle.isBlank() || cleanArtist.isBlank()) return null
        return runCatching {
            val encArtist = java.net.URLEncoder.encode(cleanArtist, "UTF-8").replace("+", "%20")
            val encTitle = java.net.URLEncoder.encode(cleanTitle, "UTF-8").replace("+", "%20")
            val url = "https://api.lyrics.ovh/v1/$encArtist/$encTitle"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "LivelyMusic/2.1.1 (ryzen)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string() ?: return@runCatching null
                val text = json.parseToJsonElement(body).jsonObject["lyrics"]?.jsonPrimitive?.content.orEmpty().trim()
                if (text.isBlank()) null
                else LyricsResult(plainLyrics = text, trackTitle = cleanTitle, artistName = cleanArtist)
            }
        }.getOrNull()
    }

    private fun executeLyricsObject(url: String): LyricsResult? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "LivelyMusic/1.0.0 (ryzen)")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val obj = json.parseToJsonElement(body).jsonObject
            return parseLyricsObj(obj)
        }
    }

    private fun executeLyricsSearch(url: String): LyricsResult? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "LivelyMusic/1.0.0 (ryzen)")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val array = json.parseToJsonElement(body).jsonArray
            for (el in array) {
                val parsed = parseLyricsObj(el.jsonObject)
                if (parsed != null) return parsed
            }
            return null
        }
    }

    private fun parseLyricsObj(obj: JsonObject): LyricsResult? {
        val syncedRaw = obj["syncedLyrics"]?.jsonPrimitive?.content.orEmpty()
        val plainRaw = obj["plainLyrics"]?.jsonPrimitive?.content.orEmpty()
        if (syncedRaw.isBlank() && plainRaw.isBlank()) return null
        val parsedLines = parseLrcLines(syncedRaw)
        return LyricsResult(
            syncedLines = parsedLines,
            plainLyrics = plainRaw.takeIf { it.isNotBlank() },
            trackTitle = obj["trackName"]?.jsonPrimitive?.content.orEmpty(),
            artistName = obj["artistName"]?.jsonPrimitive?.content.orEmpty(),
        )
    }

    private fun parseLrcLines(lrc: String): List<LyricsLine> {
        if (lrc.isBlank()) return emptyList()
        val pattern = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?](.*)")
        return lrc.lineSequence().mapNotNull { line ->
            val match = pattern.find(line.trim()) ?: return@mapNotNull null
            val mins = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
            val secs = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
            val fracStr = match.groupValues[3]
            val millisPart = when (fracStr.length) {
                0 -> 0L
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                else -> fracStr.take(3).toLongOrNull() ?: 0L
            }
            val text = match.groupValues[4].trim()
            if (text.isBlank()) return@mapNotNull null
            LyricsLine(timeMs = mins * 60_000L + secs * 1000L + millisPart, text = text)
        }.sortedBy { it.timeMs }.toList()
    }

    private fun cleanSongTitle(raw: String): String =
        raw.replace(Regex("\\s*[\\[(](official|lyrics?|audio|music\\s*video|hd|4k|visualizer|remastered).*?[\\])]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*-\\s*(official|lyric).*$", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw }

    private fun cleanArtistName(raw: String): String =
        raw.replace(Regex("\\s*-\\s*Topic$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("VEVO$", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw }
}
