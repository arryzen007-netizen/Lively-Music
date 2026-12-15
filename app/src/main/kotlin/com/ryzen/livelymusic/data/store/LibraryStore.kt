/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.data.store

import android.content.Context
import androidx.core.content.edit
import com.ryzen.livelymusic.data.model.AudioQualityPref
import com.ryzen.livelymusic.data.model.GlassIntensity
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.UserPlaylist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
private data class PersistedLibraryState(
    val knownTracks: Map<String, Track> = emptyMap(),
    val likedIds: List<String> = emptyList(),
    val recentIds: List<String> = emptyList(),
    val playlists: List<UserPlaylist> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val audioQuality: AudioQualityPref = AudioQualityPref.HIGH,
    val glassIntensity: GlassIntensity = GlassIntensity.BALANCED,
    val dynamicArtworkGlow: Boolean = true,
)

class LibraryStore(context: Context) {
    private val prefs = context.getSharedPreferences("lively_music_ryzen_store", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private var state: PersistedLibraryState = loadState()

    private val _likedTracks = MutableStateFlow<List<Track>>(resolveTracks(state.likedIds))
    val likedTracks: StateFlow<List<Track>> = _likedTracks.asStateFlow()

    private val _recentTracks = MutableStateFlow<List<Track>>(resolveTracks(state.recentIds))
    val recentTracks: StateFlow<List<Track>> = _recentTracks.asStateFlow()

    private val _playlists = MutableStateFlow(state.playlists)
    val playlists: StateFlow<List<UserPlaylist>> = _playlists.asStateFlow()

    private val _searchHistory = MutableStateFlow(state.searchHistory)
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private val _audioQuality = MutableStateFlow(state.audioQuality)
    val audioQuality: StateFlow<AudioQualityPref> = _audioQuality.asStateFlow()

    private val _glassIntensity = MutableStateFlow(state.glassIntensity)
    val glassIntensity: StateFlow<GlassIntensity> = _glassIntensity.asStateFlow()

    private val _dynamicArtworkGlow = MutableStateFlow(state.dynamicArtworkGlow)
    val dynamicArtworkGlow: StateFlow<Boolean> = _dynamicArtworkGlow.asStateFlow()

    private val _likedIdSet = MutableStateFlow(state.likedIds.toSet())
    val likedIdSet: StateFlow<Set<String>> = _likedIdSet.asStateFlow()

    fun resolveTrack(id: String): Track? = state.knownTracks[id]

    fun resolveTracks(ids: List<String>): List<Track> = ids.mapNotNull { state.knownTracks[it] }

    @Synchronized
    fun recordPlayed(track: Track) {
        val updatedKnown = state.knownTracks.toMutableMap().apply { put(track.id, track) }
        val updatedRecent = (listOf(track.id) + state.recentIds.filterNot { it == track.id }).take(40)
        commit(state.copy(knownTracks = updatedKnown, recentIds = updatedRecent))
    }

    @Synchronized
    fun toggleLike(track: Track) {
        val updatedKnown = state.knownTracks.toMutableMap().apply { put(track.id, track) }
        val isLiked = track.id in state.likedIds
        val updatedLikes = if (isLiked) {
            state.likedIds.filterNot { it == track.id }
        } else {
            listOf(track.id) + state.likedIds
        }
        commit(state.copy(knownTracks = updatedKnown, likedIds = updatedLikes))
    }

    @Synchronized
    fun createPlaylist(name: String, description: String = ""): UserPlaylist? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val playlist = UserPlaylist(
            id = UUID.randomUUID().toString(),
            name = clean,
            description = description.trim(),
        )
        commit(state.copy(playlists = listOf(playlist) + state.playlists))
        return playlist
    }

    @Synchronized
    fun deletePlaylist(playlistId: String) {
        commit(state.copy(playlists = state.playlists.filterNot { it.id == playlistId }))
    }

    @Synchronized
    fun addTrackToPlaylist(playlistId: String, track: Track) {
        addTracksToPlaylist(playlistId, listOf(track))
    }

    @Synchronized
    fun addTracksToPlaylist(playlistId: String, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val updatedKnown = state.knownTracks.toMutableMap().apply {
            tracks.forEach { put(it.id, it) }
        }
        val newIds = tracks.map { it.id }
        val updatedPlaylists = state.playlists.map { pl ->
            if (pl.id == playlistId) {
                val existing = pl.trackIds.toSet()
                pl.copy(trackIds = pl.trackIds + newIds.filter { it !in existing }.distinct())
            } else {
                pl
            }
        }
        commit(state.copy(knownTracks = updatedKnown, playlists = updatedPlaylists))
    }

    @Synchronized
    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        val updatedPlaylists = state.playlists.map { pl ->
            if (pl.id == playlistId) {
                pl.copy(trackIds = pl.trackIds.filterNot { it == trackId })
            } else {
                pl
            }
        }
        commit(state.copy(playlists = updatedPlaylists))
    }

    @Synchronized
    fun recordSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val next = (listOf(clean) + state.searchHistory.filterNot { it.equals(clean, ignoreCase = true) }).take(12)
        commit(state.copy(searchHistory = next))
    }

    @Synchronized
    fun clearSearchHistory() {
        commit(state.copy(searchHistory = emptyList()))
    }

    @Synchronized
    fun setAudioQuality(pref: AudioQualityPref) {
        commit(state.copy(audioQuality = pref))
    }

    @Synchronized
    fun setGlassIntensity(intensity: GlassIntensity) {
        commit(state.copy(glassIntensity = intensity))
    }

    @Synchronized
    fun setDynamicArtworkGlow(enabled: Boolean) {
        commit(state.copy(dynamicArtworkGlow = enabled))
    }

    private fun commit(next: PersistedLibraryState) {
        // Trim unreferenced cached track metadata to keep prefs lightweight
        val pinnedIds = buildSet {
            addAll(next.likedIds)
            addAll(next.recentIds)
            next.playlists.forEach { addAll(it.trackIds) }
        }
        val compactedKnown = next.knownTracks.filterKeys { it in pinnedIds }
        val normalized = next.copy(knownTracks = compactedKnown)
        state = normalized
        prefs.edit {
            putString("state_json", json.encodeToString(normalized))
        }
        _likedTracks.value = normalized.likedIds.mapNotNull { normalized.knownTracks[it] }
        _recentTracks.value = normalized.recentIds.mapNotNull { normalized.knownTracks[it] }
        _playlists.value = normalized.playlists
        _searchHistory.value = normalized.searchHistory
        _audioQuality.value = normalized.audioQuality
        _glassIntensity.value = normalized.glassIntensity
        _dynamicArtworkGlow.value = normalized.dynamicArtworkGlow
        _likedIdSet.value = normalized.likedIds.toSet()
    }

    private fun loadState(): PersistedLibraryState {
        val raw = prefs.getString("state_json", null) ?: return PersistedLibraryState()
        return runCatching { json.decodeFromString<PersistedLibraryState>(raw) }
            .getOrDefault(PersistedLibraryState())
    }
}
