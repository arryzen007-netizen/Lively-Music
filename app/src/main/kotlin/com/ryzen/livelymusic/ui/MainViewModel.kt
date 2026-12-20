/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ryzen.livelymusic.BuildConfig
import com.ryzen.livelymusic.LivelyMusicApp
import com.ryzen.livelymusic.data.model.AudioSourceId
import com.ryzen.livelymusic.data.model.HomePersonalizationConfig
import com.ryzen.livelymusic.data.model.HomeSection
import com.ryzen.livelymusic.data.model.PlayerPreferences
import com.ryzen.livelymusic.data.model.SearchFilter
import com.ryzen.livelymusic.data.model.SourceTestResult
import com.ryzen.livelymusic.data.model.SourcesConfig
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.source.SpotifyImportProgress
import com.ryzen.livelymusic.data.source.UpdateCheckState
import com.ryzen.livelymusic.data.source.UpdateChecker
import com.ryzen.livelymusic.data.source.UpdateInfo
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AppDestination(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIBRARY("Library"),
    SETTINGS("Settings"),
}

data class HomeUiState(
    val sections: List<HomeSection> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.SONGS,
    val results: List<Track> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val error: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LivelyMusicApp

    val onlineSource = app.onlineSource
    val spotifyImportRepo = app.spotifyImportRepository
    val localAudioRepo = app.localAudioRepository
    val libraryStore = app.libraryStore
    val audioCacheManager = app.audioCacheManager
    val audioEffectsManager = app.audioEffectsManager
    val downloadManager = app.downloadManager
    val playbackController = app.playbackController
    val updateChecker = app.updateChecker

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _localTracks = MutableStateFlow<List<Track>>(emptyList())
    val localTracks: StateFlow<List<Track>> = _localTracks.asStateFlow()

    private val _isScanningLocal = MutableStateFlow(false)
    val isScanningLocal: StateFlow<Boolean> = _isScanningLocal.asStateFlow()

    private val _spotifyImportState = MutableStateFlow(SpotifyImportProgress())
    val spotifyImportState: StateFlow<SpotifyImportProgress> = _spotifyImportState.asStateFlow()

    private val _sourceTestResults = MutableStateFlow<Map<AudioSourceId, SourceTestResult>>(emptyMap())
    val sourceTestResults: StateFlow<Map<AudioSourceId, SourceTestResult>> = _sourceTestResults.asStateFlow()

    private val _updateState = MutableStateFlow(UpdateCheckState())
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private var searchJob: Job? = null
    private var importJob: Job? = null

    init {
        refreshHome()
        if (libraryStore.playerPrefs.value.autoCheckUpdates) {
            checkForUpdates(manual = false)
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_updateState.value.isChecking || _updateState.value.isDownloading) return
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isChecking = true,
                error = null,
                message = if (manual) "Checking for updates…" else null,
            )
            updateChecker.fetchLatestRelease()
                .onSuccess { info ->
                    val available = UpdateChecker.isNewerVersion(info.version, BuildConfig.VERSION_NAME)
                    _updateState.value = UpdateCheckState(
                        isChecking = false,
                        hasChecked = true,
                        updateAvailable = available,
                        latest = info,
                        message = if (available) {
                            "Update available: v${info.version}"
                        } else {
                            "You are on the latest version (v${BuildConfig.VERSION_NAME})."
                        },
                        showPromptDialog = available && !manual,
                    )
                }
                .onFailure { err ->
                    _updateState.value = _updateState.value.copy(
                        isChecking = false,
                        hasChecked = true,
                        error = if (manual) err.localizedMessage ?: "Failed to check for updates." else null,
                        message = null,
                    )
                }
        }
    }

    fun downloadAndInstallUpdate(info: UpdateInfo) {
        val asset = info.apkAsset
        if (asset == null) {
            if (info.htmlUrl.isNotBlank()) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.htmlUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { app.startActivity(intent) }
            }
            return
        }
        if (_updateState.value.isDownloading) return
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isDownloading = true,
                downloadProgress = 0f,
                error = null,
                message = "Downloading v${info.version}…",
                showPromptDialog = false,
            )
            val target = File(app.cacheDir, "updates/${asset.name}")
            updateChecker.downloadAsset(asset, target) { p ->
                _updateState.value = _updateState.value.copy(downloadProgress = p)
            }.onSuccess { file ->
                _updateState.value = _updateState.value.copy(
                    isDownloading = false,
                    downloadProgress = 1f,
                    downloadedPath = file.absolutePath,
                    message = "Downloaded v${info.version}. Opening installer…",
                )
                launchApkInstaller(file)
            }.onFailure { err ->
                _updateState.value = _updateState.value.copy(
                    isDownloading = false,
                    error = err.localizedMessage ?: "Failed to download update.",
                    message = null,
                )
            }
        }
    }

    fun dismissUpdatePrompt() {
        _updateState.value = _updateState.value.copy(showPromptDialog = false)
    }

    private fun launchApkInstaller(apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !app.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${app.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { app.startActivity(settingsIntent) }
            _updateState.value = _updateState.value.copy(
                message = "Allow app installs in Settings, then tap Install Update again.",
            )
            return
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { app.startActivity(installIntent) }
            .onFailure { err ->
                _updateState.value = _updateState.value.copy(
                    error = err.localizedMessage ?: "Could not launch installer.",
                )
            }
    }

    fun refreshHome() {
        viewModelScope.launch {
            _homeState.value = _homeState.value.copy(isLoading = true, error = null)
            val topArtists = libraryStore.getTopPlayedArtists(limit = 3)
            val prefs = libraryStore.homePersonalization.value
            runCatching { onlineSource.loadDiscoverSections(topArtists, prefs) }
                .onSuccess { sections ->
                    _homeState.value = HomeUiState(
                        sections = sections,
                        isLoading = false,
                        error = if (sections.isEmpty()) "No online tracks found right now. Check connection and retry." else null,
                    )
                }
                .onFailure { err ->
                    _homeState.value = HomeUiState(
                        sections = emptyList(),
                        isLoading = false,
                        error = err.localizedMessage ?: "Unable to connect for discovery feeds.",
                    )
                }
        }
    }

    fun updateHomePersonalization(config: HomePersonalizationConfig) {
        libraryStore.setHomePersonalization(config)
        refreshHome()
    }

    fun resetPersonalizationHistory() {
        libraryStore.resetPlaybackHistoryStats()
        refreshHome()
    }

    fun updatePlayerPreferences(transform: (PlayerPreferences) -> PlayerPreferences) {
        libraryStore.updatePlayerPreferences(transform)
        val prefs = libraryStore.playerPrefs.value
        playbackController.applyPlayerPreferencesToEngine()
        audioEffectsManager.setLoudnessNormalization(prefs.loudnessNormalize)
    }

    fun updateSourcesConfig(transform: (SourcesConfig) -> SourcesConfig) {
        libraryStore.updateSourcesConfig(transform)
    }

    fun testAudioSource(sourceId: AudioSourceId) {
        viewModelScope.launch {
            val res = onlineSource.testAudioSource(sourceId, libraryStore.sourcesConfig.value)
            _sourceTestResults.value = _sourceTestResults.value + (sourceId to res)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchState.value = _searchState.value.copy(query = query)
        if (_searchState.value.filter == SearchFilter.LOCAL) {
            filterLocalSearch(query)
        }
    }

    fun selectSearchFilter(filter: SearchFilter) {
        _searchState.value = _searchState.value.copy(filter = filter)
        val q = _searchState.value.query
        if (filter == SearchFilter.LOCAL) {
            filterLocalSearch(q)
        } else if (q.isNotBlank()) {
            submitSearch(q)
        }
    }

    fun submitSearch(rawQuery: String = _searchState.value.query) {
        val clean = rawQuery.trim()
        _searchState.value = _searchState.value.copy(query = rawQuery)
        if (clean.isEmpty()) return

        val filter = _searchState.value.filter
        if (filter == SearchFilter.LOCAL) {
            filterLocalSearch(clean)
            return
        }

        libraryStore.recordSearch(clean)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _searchState.value = _searchState.value.copy(
                isSearching = true,
                hasSearched = true,
                error = null,
            )
            runCatching {
                onlineSource.searchTracks(
                    clean,
                    songsOnly = filter == SearchFilter.SONGS,
                    sourcesConfig = libraryStore.sourcesConfig.value,
                )
            }.onSuccess { list ->
                _searchState.value = _searchState.value.copy(
                    results = list,
                    isSearching = false,
                    hasSearched = true,
                    error = null,
                )
            }.onFailure { err ->
                _searchState.value = _searchState.value.copy(
                    results = emptyList(),
                    isSearching = false,
                    hasSearched = true,
                    error = err.localizedMessage ?: "Search failed",
                )
            }
        }
    }

    fun startSpotifyImport(rawLink: String) {
        importJob?.cancel()
        importJob = viewModelScope.launch {
            _spotifyImportState.value = SpotifyImportProgress(
                isRunning = true,
                playlistTitle = "Fetching public playlist…",
            )
            runCatching {
                val collection = spotifyImportRepo.fetchPublicCollection(rawLink)
                _spotifyImportState.value = SpotifyImportProgress(
                    isRunning = true,
                    playlistTitle = collection.title,
                    completedCount = 0,
                    totalCount = collection.seeds.size,
                )
                val matched = spotifyImportRepo.matchSeedsToStreams(collection.seeds) { done, total ->
                    _spotifyImportState.value = _spotifyImportState.value.copy(
                        completedCount = done,
                        totalCount = total,
                    )
                }
                if (matched.isEmpty()) {
                    error("No playable audio matches found for \"${collection.title}\".")
                }
                val created = libraryStore.createPlaylist(
                    name = collection.title,
                    description = "Imported • ${matched.size}/${collection.seeds.size} matched",
                ) ?: error("Could not save imported playlist.")
                libraryStore.addTracksToPlaylist(created.id, matched)
                _spotifyImportState.value = SpotifyImportProgress(
                    isRunning = false,
                    playlistTitle = collection.title,
                    completedCount = collection.seeds.size,
                    totalCount = collection.seeds.size,
                    matchedTracks = matched,
                    finishedPlaylistId = created.id,
                )
            }.onFailure { err ->
                _spotifyImportState.value = SpotifyImportProgress(
                    isRunning = false,
                    error = err.localizedMessage ?: "Failed to import playlist link.",
                )
            }
        }
    }

    fun resetSpotifyImport() {
        importJob?.cancel()
        _spotifyImportState.value = SpotifyImportProgress()
    }

    fun setCacheLimitMb(sizeMb: Int) {
        libraryStore.setCacheSizeMb(sizeMb)
        audioCacheManager.updateMaxSizeMb(sizeMb)
    }

    fun clearAudioCache() {
        audioCacheManager.clearCache()
    }

    fun refreshLocalAudio() {
        viewModelScope.launch {
            _isScanningLocal.value = true
            val scanned = localAudioRepo.scanDeviceAudio()
            _localTracks.value = scanned
            _isScanningLocal.value = false
            if (_searchState.value.filter == SearchFilter.LOCAL) {
                filterLocalSearch(_searchState.value.query)
            }
        }
    }

    private fun filterLocalSearch(query: String) {
        val q = query.trim().lowercase()
        val matches = if (q.isEmpty()) {
            _localTracks.value
        } else {
            _localTracks.value.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }
        _searchState.value = _searchState.value.copy(
            results = matches,
            isSearching = false,
            hasSearched = true,
            error = null,
        )
    }
}
