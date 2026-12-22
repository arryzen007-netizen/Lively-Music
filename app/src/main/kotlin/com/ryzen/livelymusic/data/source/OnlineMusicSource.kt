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
    private val artistGenreCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    companion object {
        private val GENRE_RULES: List<Pair<String, List<String>>> = listOf(
            "Haryanvi" to listOf(
                "haryanvi", "masoom sharma", "dhanda nyoliwala", "khasa aala", "sumit goswami",
                "raju punjabi", "pranjal dahiya", "mc square", "renuka panwar", "gulzaar chhaniwala",
                "sapna choudhary", "ajay hooda", "amit saini", "rohtak", "hisar", "haryana", "jaat", "bhola",
            ),
            "Punjabi" to listOf(
                "punjabi", "karan aujla", "diljit", "sidhu", "moose wala", "shubh", "ap dhillon",
                "arjan dhillon", "guru randhawa", "amrinder gill", "b praak", "parmish", "jass manak",
                "babbu maan", "ammy virk", "sharry mann", "gippy grewal", "harrdy sandhu", "jassi gill",
            ),
            "Lo-Fi & Chill" to listOf(
                "lofi", "lo-fi", "chill", "ambient", "study beats", "slowed", "reverb", "sleep music", "instrumental",
            ),
            "Electronic" to listOf(
                "electronic", "edm", "synthwave", "techno", "house", "trance", "dubstep",
                "drum and bass", "dnb", "cyberpunk", "electro", "future bass", "320k stream", "remix",
            ),
            "Hip-Hop & Rap" to listOf(
                "hip-hop", "hip hop", "rap", "trap", "drill", "freestyle", "cypher", "seedhe maut",
                "divine", "krsna", "raftaar", "badshah", "honey singh", "eminem", "drake", "kendrick", "travis scott",
            ),
            "Devotional" to listOf(
                "bhajan", "aarti", "chalisa", "mantra", "devotional", "kirtan", "hanuman", "shiv", "krishna",
            ),
            "Rock & Metal" to listOf(
                "rock", "metal", "punk", "grunge", "alternative", "indie rock", "hard rock", "linkin park", "metallica",
            ),
            "Bollywood" to listOf(
                "bollywood", "hindi", "arijit", "pritam", "shreya ghoshal", "jubin", "atif aslam",
                "sonu nigam", "neha kakkar", "vishal", "ghazal", "qawwali", "t-series", "desi",
            ),
            "Pop" to listOf(
                "pop", "taylor swift", "weeknd", "billie eilish", "dua lipa", "ed sheeran",
                "justin bieber", "ariana grande", "bruno mars", "charlie puth", "selena", "shawn mendes",
            ),
        )

        private val GENRE_QUERIES: Map<String, List<String>> = mapOf(
            "Haryanvi" to listOf("latest haryanvi hits", "haryanvi dj songs", "top haryanvi songs"),
            "Punjabi" to listOf("latest punjabi hits", "top punjabi songs", "punjabi party hits"),
            "Lo-Fi & Chill" to listOf("lofi chill beats", "midnight lofi vibes", "relaxing chill instrumental"),
            "Electronic" to listOf("electronic dance hits", "synthwave electronic mix", "edm festival hits"),
            "Hip-Hop & Rap" to listOf("hip hop rap hits", "desi hip hop top songs", "trap rap playlist"),
            "Devotional" to listOf("morning bhajan hits", "peaceful devotional songs", "hindi aarti bhajan"),
            "Rock & Metal" to listOf("best rock hits", "alternative rock songs", "classic rock anthems"),
            "Bollywood" to listOf("bollywood top 50 hits", "hindi romantic hits", "latest bollywood songs"),
            "Pop" to listOf("global pop hits", "top english pop songs", "pop chart hits"),
        )

        private val VIBE_RULES: List<Pair<String, List<String>>> = listOf(
            "Sad" to listOf("sad", "heartbreak", "bewafa", "dard", "alone", "broken", "yaad", "tanha", "rona", "cry", "miss you", "judai"),
            "Romantic" to listOf("romantic", "love", "pyar", "ishq", "dil", "mohabbat", "crush", "valentine", "couple", "jaan", "tere", "meri"),
            "Party" to listOf("party", "dj", "dance", "club", "bhangra", "patola", "nach", "banger", "wedding", "shaadi", "festival"),
            "Attitude" to listOf("badmashi", "gangster", "attitude", "jaat", "don", "mafia", "kutta", "gun", "swag", "boss", "flex", "drill", "trap"),
            "Workout" to listOf("gym", "workout", "beast", "power", "motivation", "pump", "running", "hard", "phonk", "hype"),
            "Chill" to listOf("lofi", "lo-fi", "chill", "slowed", "reverb", "midnight", "late night", "soft", "acoustic", "calm", "sleep", "rain"),
            "Devotional" to listOf("bhajan", "aarti", "chalisa", "mantra", "devotional", "kirtan", "shiv", "hanuman", "krishna"),
        )

        fun inferLocalVibe(track: Track): String? {
            val haystack = "${track.album} ${track.title}".lowercase()
            return VIBE_RULES.firstOrNull { (_, keywords) ->
                keywords.any { kw -> haystack.contains(kw) }
            }?.first
        }

        fun inferLocalGenre(track: Track): String? {
            val haystack = "${track.album} ${track.artist} ${track.title}".lowercase()
            return GENRE_RULES.firstOrNull { (_, keywords) ->
                keywords.any { kw -> haystack.contains(kw) }
            }?.first
        }
    }

    suspend fun detectGenreForTrack(track: Track): String = withContext(Dispatchers.IO) {
        inferLocalGenre(track)?.let { return@withContext it }

        val primaryArtist = track.artist.split(",", "&", "feat.", "Feat.").firstOrNull()?.trim().orEmpty()
        if (primaryArtist.length >= 2 && !primaryArtist.equals("Unknown Artist", ignoreCase = true)) {
            val cacheKey = primaryArtist.lowercase()
            artistGenreCache[cacheKey]?.let { return@withContext it }

            val mbGenre = runCatching {
                val enc = java.net.URLEncoder.encode(primaryArtist, "UTF-8")
                val url = "https://musicbrainz.org/ws/2/artist/?query=artist:$enc&fmt=json&limit=1"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "LivelyMusic/2.1.5 (ryzen)")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val body = resp.body?.string() ?: return@runCatching null
                    val artists = json.parseToJsonElement(body).jsonObject["artists"]?.jsonArray
                    val tags = artists?.firstOrNull()?.jsonObject?.get("tags")?.jsonArray
                    tags?.mapNotNull { el ->
                        val tObj = el.jsonObject
                        val name = tObj["name"]?.jsonPrimitive?.content.orEmpty().trim()
                        val count = tObj["count"]?.jsonPrimitive?.intOrNull ?: 0
                        if (name.isBlank()) null else name to count
                    }?.maxByOrNull { it.second }?.first?.replaceFirstChar { it.uppercase() }
                }
            }.getOrNull()

            if (!mbGenre.isNullOrBlank()) {
                artistGenreCache[cacheKey] = mbGenre
                return@withContext mbGenre
            }
        }

        // Neutral genre fallback (never the song title)
        if (track.album.isNotBlank() && track.album.length in 3..24 &&
            !track.album.equals("Device Storage", ignoreCase = true) &&
            !track.album.equals("PC Music", ignoreCase = true) &&
            !track.album.equals("Network Folder", ignoreCase = true)
        ) {
            return@withContext track.album
        }
        "Pop"
    }

    suspend fun recommendByGenre(
        seed: Track,
        excludeIds: Set<String> = emptySet(),
        sourcesConfig: SourcesConfig = SourcesConfig(),
        limit: Int = 20,
    ): List<Track> = withContext(Dispatchers.IO) {
        val genre = detectGenreForTrack(seed)
        val vibe = inferLocalVibe(seed)
        val baseQueries = GENRE_QUERIES[genre] ?: listOf("$genre hits", "$genre songs")
        val queries = buildList {
            if (!vibe.isNullOrBlank()) {
                add("$genre $vibe songs")
                add("$genre $vibe hits")
            }
            addAll(baseQueries.shuffled().take(2))
        }.distinct().take(3)

        val seedNorm = seed.title
            .replace(Regex("\\s*[\\[(].*?[\\])]"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        val seedTokens = seedNorm.split(" ").filter { it.length >= 3 }.toSet()

        val collected = mutableListOf<Track>()
        for (q in queries) {
            val res = if (genre == "Electronic") {
                hqCatalog.searchAudiusTracks(q, limit = 12) +
                    hqCatalog.searchSaavnTracks(q, limit = 10)
            } else {
                searchTracks(q, songsOnly = true, sourcesConfig = sourcesConfig)
            }
            collected.addAll(res)
        }

        collected
            .distinctBy { it.id }
            .filter { cand ->
                if (cand.id == seed.id || cand.id in excludeIds) return@filter false
                val candNorm = cand.title
                    .replace(Regex("\\s*[\\[(].*?[\\])]"), "")
                    .lowercase()
                    .replace(Regex("[^a-z0-9 ]"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                if (seedNorm.length >= 3 && (candNorm == seedNorm || candNorm.contains(seedNorm) || seedNorm.contains(candNorm))) {
                    return@filter false
                }
                if (seedTokens.isNotEmpty()) {
                    val candTokens = candNorm.split(" ").filter { it.length >= 3 }.toSet()
                    if (candTokens.isNotEmpty()) {
                        val overlap = candTokens.intersect(seedTokens).size.toFloat() /
                            candTokens.union(seedTokens).size.toFloat()
                        if (overlap >= 0.55f) return@filter false
                    }
                }
                true
            }
            .shuffled()
            .take(limit)
    }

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
        topGenres: List<String> = emptyList(),
        personalization: HomePersonalizationConfig = HomePersonalizationConfig(),
    ): List<HomeSection> = coroutineScope {
        val personalizedDeferred = async(Dispatchers.IO) {
            if (!personalization.enabled || topGenres.isEmpty()) return@async emptyList()
            val genreQueries = topGenres.take(2).flatMap { g ->
                GENRE_QUERIES[g]?.take(2) ?: listOf("$g hits", "top $g songs")
            }
            hqCatalog.searchManySaavnQueries(genreQueries, perQuery = 7).shuffled()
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
                val leadGenre = topGenres.firstOrNull().orEmpty()
                add(
                    HomeSection(
                        id = "personalized_mix",
                        title = if (leadGenre.isNotBlank()) "More $leadGenre Picks" else "Genre Picks For You",
                        subtitle = "Recommended from the genre you play most",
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

        // 0. Always try the track's own native source ID first so the audio strictly matches its title
        if (track.streamPageUrl.startsWith("audius://") && AudioSourceId.HQ_ELECTRONIC in activeOrder) {
            runCatching { hqCatalog.resolveElectronicStreams(track, tolSec) }
                .onSuccess { if (it.isNotEmpty()) return@withContext it }
                .onFailure { lastError = it }
        } else if (track.id.startsWith("hq:") && AudioSourceId.HQ_PRIMARY in activeOrder) {
            runCatching { hqCatalog.resolvePrimaryCatalogStreams(track, quality, tolSec) }
                .onSuccess { if (it.isNotEmpty()) return@withContext it }
                .onFailure { lastError = it }
        }

        for (sourceId in activeOrder) {
            when (sourceId) {
                AudioSourceId.HQ_PRIMARY -> {
                    val shouldCheck = !track.streamPageUrl.startsWith("audius://") &&
                        (track.id.startsWith("hq:") ||
                            quality == AudioQualityPref.HIGH ||
                            quality == AudioQualityPref.HIGH_256)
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
                            val searchCandidates = searchYouTubeOnly("${track.title} ${track.artist}", songsOnly = true)
                            searchCandidates.firstOrNull { cand ->
                                HqCatalogSource.isStrictTrackMatch(
                                    sourceTitle = track.title,
                                    sourceArtist = track.artist,
                                    sourceDurationMs = track.durationMs,
                                    candidate = cand,
                                    matchToleranceSec = tolSec.coerceAtLeast(10),
                                )
                            }?.streamPageUrl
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
                                .firstOrNull { cand ->
                                    HqCatalogSource.isStrictTrackMatch(
                                        sourceTitle = track.title,
                                        sourceArtist = "",
                                        sourceDurationMs = 0L,
                                        candidate = cand,
                                    )
                                }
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
