/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * App created by ryzen.
 */
package com.ryzen.livelymusic.desktop

import com.ryzen.livelymusic.data.model.AppThemePreset
import com.ryzen.livelymusic.data.model.AudioQualityPref
import com.ryzen.livelymusic.data.model.DownloadedTrack
import com.ryzen.livelymusic.data.model.EqualizerConfig
import com.ryzen.livelymusic.data.model.GlassIntensity
import com.ryzen.livelymusic.data.model.HomePersonalizationConfig
import com.ryzen.livelymusic.data.model.PlayerPreferences
import com.ryzen.livelymusic.data.model.ReplayStats
import com.ryzen.livelymusic.data.model.SourcesConfig
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.TrackSource
import com.ryzen.livelymusic.data.model.UserPlaylist
import com.ryzen.livelymusic.data.source.OnlineMusicSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
private data class DesktopPersistedState(
    val knownTracks: Map<String, Track> = emptyMap(),
    val likedIds: List<String> = emptyList(),
    val recentIds: List<String> = emptyList(),
    val artistPlayCounts: Map<String, Int> = emptyMap(),
    val genrePlayCounts: Map<String, Int> = emptyMap(),
    val trackPlayCounts: Map<String, Int> = emptyMap(),
    val totalListenMs: Long = 0L,
    val playlists: List<UserPlaylist> = emptyList(),
    val downloadedTracks: List<DownloadedTrack> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val audioQuality: AudioQualityPref = AudioQualityPref.HIGH,
    val glassIntensity: GlassIntensity = GlassIntensity.BALANCED,
    val themePreset: AppThemePreset = AppThemePreset.LIQUID_EMERALD,
    val dynamicArtworkGlow: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val cacheSizeMb: Int = 512,
    val equalizerConfig: EqualizerConfig = EqualizerConfig(),
    val homePersonalization: HomePersonalizationConfig = HomePersonalizationConfig(),
    val playerPrefs: PlayerPreferences = PlayerPreferences(),
    val sourcesConfig: SourcesConfig = SourcesConfig(),
)

class DesktopStore {
    val rootDir = File(System.getProperty("user.home"), ".lively-music").apply { mkdirs() }
    val offlineDir = File(rootDir, "offline").apply { mkdirs() }
    val cacheDir = File(rootDir, "cache").apply { mkdirs() }
    private val storeFile = File(rootDir, "store.json")

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
        encodeDefaults = true
        coerceInputValues = true
    }

    private var state: DesktopPersistedState = loadState()

    private val _likedTracks = MutableStateFlow(resolveTracks(state.likedIds))
    val likedTracks: StateFlow<List<Track>> = _likedTracks.asStateFlow()

    private val _recentTracks = MutableStateFlow(resolveTracks(state.recentIds))
    val recentTracks: StateFlow<List<Track>> = _recentTracks.asStateFlow()

    private val _playlists = MutableStateFlow(state.playlists)
    val playlists: StateFlow<List<UserPlaylist>> = _playlists.asStateFlow()

    private val _downloadedTracks = MutableStateFlow(pruneMissingFiles(state.downloadedTracks))
    val downloadedTracks: StateFlow<List<DownloadedTrack>> = _downloadedTracks.asStateFlow()

    private val _downloadedIdSet = MutableStateFlow(_downloadedTracks.value.map { it.track.id }.toSet())
    val downloadedIdSet: StateFlow<Set<String>> = _downloadedIdSet.asStateFlow()

    private val _searchHistory = MutableStateFlow(state.searchHistory)
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private val _audioQuality = MutableStateFlow(state.audioQuality)
    val audioQuality: StateFlow<AudioQualityPref> = _audioQuality.asStateFlow()

    private val _glassIntensity = MutableStateFlow(state.glassIntensity)
    val glassIntensity: StateFlow<GlassIntensity> = _glassIntensity.asStateFlow()

    private val _themePreset = MutableStateFlow(state.themePreset)
    val themePreset: StateFlow<AppThemePreset> = _themePreset.asStateFlow()

    private val _dynamicArtworkGlow = MutableStateFlow(state.dynamicArtworkGlow)
    val dynamicArtworkGlow: StateFlow<Boolean> = _dynamicArtworkGlow.asStateFlow()

    private val _crossfadeSeconds = MutableStateFlow(state.crossfadeSeconds)
    val crossfadeSeconds: StateFlow<Int> = _crossfadeSeconds.asStateFlow()

    private val _cacheSizeMb = MutableStateFlow(state.cacheSizeMb)
    val cacheSizeMb: StateFlow<Int> = _cacheSizeMb.asStateFlow()

    private val _cacheUsedBytes = MutableStateFlow(computeCacheBytes())
    val cacheUsedBytes: StateFlow<Long> = _cacheUsedBytes.asStateFlow()

    private val _equalizerConfig = MutableStateFlow(state.equalizerConfig)
    val equalizerConfig: StateFlow<EqualizerConfig> = _equalizerConfig.asStateFlow()

    private val _homePersonalization = MutableStateFlow(state.homePersonalization)
    val homePersonalization: StateFlow<HomePersonalizationConfig> = _homePersonalization.asStateFlow()

    private val _playerPrefs = MutableStateFlow(state.playerPrefs)
    val playerPrefs: StateFlow<PlayerPreferences> = _playerPrefs.asStateFlow()

    private val _sourcesConfig = MutableStateFlow(state.sourcesConfig)
    val sourcesConfig: StateFlow<SourcesConfig> = _sourcesConfig.asStateFlow()

    private val _replayStats = MutableStateFlow(buildReplayStats(state))
    val replayStats: StateFlow<ReplayStats> = _replayStats.asStateFlow()

    private val _likedIdSet = MutableStateFlow(state.likedIds.toSet())
    val likedIdSet: StateFlow<Set<String>> = _likedIdSet.asStateFlow()

    fun resolveTracks(ids: List<String>): List<Track> = ids.mapNotNull { state.knownTracks[it] }

    fun getDownloadedTrack(trackId: String): DownloadedTrack? =
        _downloadedTracks.value.firstOrNull { it.track.id == trackId && File(it.filePath).exists() }

    fun getCachedAudioFile(trackId: String): File? {
        val safe = trackId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return cacheDir.listFiles()?.firstOrNull { it.isFile && it.name.startsWith("$safe.") && !it.name.endsWith(".part") && it.length() > 4096L }
    }

    fun refreshCacheUsage() {
        enforceCacheLimit()
        _cacheUsedBytes.value = computeCacheBytes()
    }

    fun clearCache() {
        cacheDir.listFiles()?.forEach { runCatching { it.delete() } }
        _cacheUsedBytes.value = 0L
    }

    private fun enforceCacheLimit() {
        val limit = state.cacheSizeMb.toLong() * 1024L * 1024L
        var current = computeCacheBytes()
        if (current <= limit) return
        val files = cacheDir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() }.orEmpty()
        for (f in files) {
            if (current <= limit) break
            val len = f.length()
            if (f.delete()) current -= len
        }
    }

    private fun computeCacheBytes(): Long =
        cacheDir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun getTopPlayedArtists(limit: Int = 3): List<String> =
        state.artistPlayCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(limit)

    fun getTopPlayedGenres(limit: Int = 3): List<String> =
        state.genrePlayCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(limit)

    @Synchronized
    fun recordPlayed(track: Track) {
        val updatedKnown = state.knownTracks.toMutableMap().apply { put(track.id, track) }
        val updatedRecent = (listOf(track.id) + state.recentIds.filterNot { it == track.id }).take(40)
        val counts = state.artistPlayCounts.toMutableMap()
        val genreCounts = state.genrePlayCounts.toMutableMap()
        val trackCounts = state.trackPlayCounts.toMutableMap()
        trackCounts[track.id] = (trackCounts[track.id] ?: 0) + 1
        OnlineMusicSource.inferLocalGenre(track)?.let { g ->
            genreCounts[g] = (genreCounts[g] ?: 0) + 1
        }
        track.artist.split(",", "&", "feat.", "Feat.")
            .map { it.trim() }
            .filter { it.length >= 2 && !it.equals("Unknown Artist", ignoreCase = true) }
            .take(2)
            .forEach { artist -> counts[artist] = (counts[artist] ?: 0) + 1 }
        commit(
            state.copy(
                knownTracks = updatedKnown,
                recentIds = updatedRecent,
                artistPlayCounts = counts,
                genrePlayCounts = genreCounts,
                trackPlayCounts = trackCounts,
            ),
        )
    }

    @Synchronized
    fun recordListenDuration(deltaMs: Long) {
        if (deltaMs <= 0L || deltaMs > 60_000L) return
        commit(state.copy(totalListenMs = state.totalListenMs + deltaMs))
    }

    @Synchronized
    fun resetPlaybackHistoryStats() {
        commit(
            state.copy(
                recentIds = emptyList(),
                artistPlayCounts = emptyMap(),
                genrePlayCounts = emptyMap(),
                trackPlayCounts = emptyMap(),
                totalListenMs = 0L,
            ),
        )
    }

    @Synchronized
    fun toggleLike(track: Track) {
        val updatedKnown = state.knownTracks.toMutableMap().apply { put(track.id, track) }
        val isLiked = track.id in state.likedIds
        val updatedLikes = if (isLiked) state.likedIds.filterNot { it == track.id } else listOf(track.id) + state.likedIds
        commit(state.copy(knownTracks = updatedKnown, likedIds = updatedLikes))
    }

    @Synchronized
    fun createPlaylist(name: String, description: String = ""): UserPlaylist? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val playlist = UserPlaylist(id = UUID.randomUUID().toString(), name = clean, description = description.trim())
        commit(state.copy(playlists = listOf(playlist) + state.playlists))
        return playlist
    }

    @Synchronized
    fun deletePlaylist(playlistId: String) {
        commit(state.copy(playlists = state.playlists.filterNot { it.id == playlistId }))
    }

    @Synchronized
    fun renamePlaylist(playlistId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val updated = state.playlists.map { pl -> if (pl.id == playlistId) pl.copy(name = clean) else pl }
        commit(state.copy(playlists = updated))
    }

    @Synchronized
    fun togglePinPlaylist(playlistId: String) {
        val updated = state.playlists.map { pl -> if (pl.id == playlistId) pl.copy(pinned = !pl.pinned) else pl }
            .sortedByDescending { it.pinned }
        commit(state.copy(playlists = updated))
    }

    @Synchronized
    fun addTrackToPlaylist(playlistId: String, track: Track) = addTracksToPlaylist(playlistId, listOf(track))

    @Synchronized
    fun addTracksToPlaylist(playlistId: String, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val updatedKnown = state.knownTracks.toMutableMap().apply { tracks.forEach { put(it.id, it) } }
        val newIds = tracks.map { it.id }
        val updatedPlaylists = state.playlists.map { pl ->
            if (pl.id == playlistId) {
                val existing = pl.trackIds.toSet()
                pl.copy(trackIds = pl.trackIds + newIds.filter { it !in existing }.distinct())
            } else pl
        }
        commit(state.copy(knownTracks = updatedKnown, playlists = updatedPlaylists))
    }

    @Synchronized
    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        val updated = state.playlists.map { pl ->
            if (pl.id == playlistId) pl.copy(trackIds = pl.trackIds.filterNot { it == trackId }) else pl
        }
        commit(state.copy(playlists = updated))
    }

    @Synchronized
    fun recordDownloaded(item: DownloadedTrack) {
        val updatedKnown = state.knownTracks.toMutableMap().apply { put(item.track.id, item.track) }
        val updatedDownloads = listOf(item) + state.downloadedTracks.filterNot { it.track.id == item.track.id }
        commit(state.copy(knownTracks = updatedKnown, downloadedTracks = updatedDownloads))
    }

    @Synchronized
    fun removeDownloaded(trackId: String) {
        state.downloadedTracks.firstOrNull { it.track.id == trackId }?.let { runCatching { File(it.filePath).delete() } }
        commit(state.copy(downloadedTracks = state.downloadedTracks.filterNot { it.track.id == trackId }))
    }

    @Synchronized
    fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val next = (listOf(clean) + state.searchHistory.filterNot { it.equals(clean, ignoreCase = true) }).take(12)
        commit(state.copy(searchHistory = next))
    }

    @Synchronized fun clearSearchHistory() = commit(state.copy(searchHistory = emptyList()))
    @Synchronized fun setAudioQuality(pref: AudioQualityPref) = commit(state.copy(audioQuality = pref))
    @Synchronized fun setGlassIntensity(intensity: GlassIntensity) = commit(state.copy(glassIntensity = intensity))
    @Synchronized fun setThemePreset(preset: AppThemePreset) = commit(state.copy(themePreset = preset))
    @Synchronized fun setDynamicArtworkGlow(enabled: Boolean) = commit(state.copy(dynamicArtworkGlow = enabled))
    @Synchronized fun setCrossfadeSeconds(seconds: Int) = commit(state.copy(crossfadeSeconds = seconds.coerceIn(0, 12)))
    @Synchronized fun setCacheSizeMb(sizeMb: Int) { commit(state.copy(cacheSizeMb = sizeMb.coerceAtLeast(128))); refreshCacheUsage() }
    @Synchronized fun setEqualizerConfig(config: EqualizerConfig) = commit(state.copy(equalizerConfig = config))
    @Synchronized fun setHomePersonalization(config: HomePersonalizationConfig) = commit(state.copy(homePersonalization = config))
    @Synchronized fun updatePlayerPreferences(transform: (PlayerPreferences) -> PlayerPreferences) = commit(state.copy(playerPrefs = transform(state.playerPrefs)))
    @Synchronized fun updateSourcesConfig(transform: (SourcesConfig) -> SourcesConfig) = commit(state.copy(sourcesConfig = transform(state.sourcesConfig)))

    @Synchronized
    fun exportBackupJson(): String = json.encodeToString(state.copy(downloadedTracks = emptyList()))

    @Synchronized
    fun importBackupJson(rawJson: String): Result<String> = runCatching {
        val imported = json.decodeFromString<DesktopPersistedState>(rawJson)
        val existingPlaylistIds = state.playlists.map { it.id }.toSet()
        val mergedPlaylists = (state.playlists + imported.playlists.filter { it.id !in existingPlaylistIds })
            .sortedByDescending { it.pinned }
        commit(
            state.copy(
                knownTracks = state.knownTracks + imported.knownTracks,
                likedIds = (imported.likedIds + state.likedIds).distinct(),
                recentIds = (imported.recentIds + state.recentIds).distinct().take(40),
                artistPlayCounts = imported.artistPlayCounts.ifEmpty { state.artistPlayCounts },
                genrePlayCounts = imported.genrePlayCounts.ifEmpty { state.genrePlayCounts },
                trackPlayCounts = imported.trackPlayCounts.ifEmpty { state.trackPlayCounts },
                totalListenMs = maxOf(state.totalListenMs, imported.totalListenMs),
                playlists = mergedPlaylists,
                audioQuality = imported.audioQuality,
                glassIntensity = imported.glassIntensity,
                themePreset = imported.themePreset,
                dynamicArtworkGlow = imported.dynamicArtworkGlow,
                crossfadeSeconds = imported.crossfadeSeconds,
                cacheSizeMb = imported.cacheSizeMb,
                equalizerConfig = imported.equalizerConfig,
                homePersonalization = imported.homePersonalization,
                playerPrefs = imported.playerPrefs,
                sourcesConfig = imported.sourcesConfig,
            ),
        )
        "Imported ${imported.playlists.size} playlist(s) & ${imported.likedIds.size} liked track(s)"
    }

    private fun buildReplayStats(s: DesktopPersistedState): ReplayStats {
        val topArtists = s.artistPlayCounts.entries.sortedByDescending { it.value }.take(8).map { it.key to it.value }
        val topTracks = s.trackPlayCounts.entries.sortedByDescending { it.value }
            .mapNotNull { (id, c) -> s.knownTracks[id]?.let { it to c } }
            .take(15)
        return ReplayStats(
            totalPlays = s.trackPlayCounts.values.sum(),
            totalListenMs = s.totalListenMs,
            uniqueTracksCount = s.trackPlayCounts.size,
            topArtists = topArtists,
            topTracks = topTracks,
        )
    }

    suspend fun scanPcMusicFolder(): List<Track> = withContext(Dispatchers.IO) {
        val musicDir = File(System.getProperty("user.home"), "Music")
        if (!musicDir.exists() || !musicDir.isDirectory) return@withContext emptyList()
        val exts = setOf("mp3", "m4a", "flac", "wav", "ogg", "opus", "aac")
        musicDir.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in exts }
            .take(300)
            .map { file ->
                Track(
                    id = "pc:${file.absolutePath.hashCode()}",
                    title = file.nameWithoutExtension,
                    artist = file.parentFile?.name ?: "Local PC",
                    album = "PC Music",
                    localUri = file.toURI().toString(),
                    source = TrackSource.LOCAL,
                )
            }
            .sortedBy { it.title.lowercase() }
            .toList()
    }

    private fun commit(next: DesktopPersistedState) {
        val topTrackIds = next.trackPlayCounts.entries.sortedByDescending { it.value }.take(30).map { it.key }
        val pinnedIds = buildSet {
            addAll(next.likedIds); addAll(next.recentIds); addAll(topTrackIds)
            next.playlists.forEach { addAll(it.trackIds) }
            next.downloadedTracks.forEach { add(it.track.id) }
        }
        val normalized = next.copy(
            knownTracks = next.knownTracks.filterKeys { it in pinnedIds },
            playlists = next.playlists.sortedByDescending { it.pinned },
            downloadedTracks = pruneMissingFiles(next.downloadedTracks),
        )
        state = normalized
        runCatching { storeFile.writeText(json.encodeToString(normalized)) }
        _likedTracks.value = normalized.likedIds.mapNotNull { normalized.knownTracks[it] }
        _recentTracks.value = normalized.recentIds.mapNotNull { normalized.knownTracks[it] }
        _playlists.value = normalized.playlists
        _downloadedTracks.value = normalized.downloadedTracks
        _downloadedIdSet.value = normalized.downloadedTracks.map { it.track.id }.toSet()
        _searchHistory.value = normalized.searchHistory
        _audioQuality.value = normalized.audioQuality
        _glassIntensity.value = normalized.glassIntensity
        _themePreset.value = normalized.themePreset
        _dynamicArtworkGlow.value = normalized.dynamicArtworkGlow
        _crossfadeSeconds.value = normalized.crossfadeSeconds
        _cacheSizeMb.value = normalized.cacheSizeMb
        _equalizerConfig.value = normalized.equalizerConfig
        _homePersonalization.value = normalized.homePersonalization
        _playerPrefs.value = normalized.playerPrefs
        _sourcesConfig.value = normalized.sourcesConfig
        _replayStats.value = buildReplayStats(normalized)
        _likedIdSet.value = normalized.likedIds.toSet()
    }

    private fun pruneMissingFiles(items: List<DownloadedTrack>): List<DownloadedTrack> =
        items.filter { File(it.filePath).exists() && File(it.filePath).length() > 0L }

    private fun loadState(): DesktopPersistedState {
        if (!storeFile.exists()) return DesktopPersistedState()
        return runCatching { json.decodeFromString<DesktopPersistedState>(storeFile.readText()) }
            .getOrDefault(DesktopPersistedState())
    }
}
