/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.ui.AppDestination
import com.ryzen.livelymusic.ui.MainViewModel
import com.ryzen.livelymusic.ui.components.AddToPlaylistDialog
import com.ryzen.livelymusic.ui.components.CreatePlaylistDialog
import com.ryzen.livelymusic.ui.components.EqualizerSheetDialog
import com.ryzen.livelymusic.ui.components.GlassBottomNavBar
import com.ryzen.livelymusic.ui.components.GlassMiniPlayer
import com.ryzen.livelymusic.ui.components.ImportSpotifyPlaylistDialog
import com.ryzen.livelymusic.ui.screens.HomeScreen
import com.ryzen.livelymusic.ui.screens.LibraryScreen
import com.ryzen.livelymusic.ui.screens.NowPlayingOverlay
import com.ryzen.livelymusic.ui.screens.SearchScreen
import com.ryzen.livelymusic.ui.screens.SettingsScreen
import com.ryzen.livelymusic.ui.theme.LivelyAmbientBackdrop
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyMusicTheme
import com.ryzen.livelymusic.ui.theme.LivelyPalette
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            LivelyMusicRoot()
        }
    }
}

@Composable
private fun LivelyMusicRoot(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val backdropHazeState = remember { HazeState() }
    val contentHazeState = remember { HazeState() }

    val homeState by viewModel.homeState.collectAsState()
    val searchState by viewModel.searchState.collectAsState()
    val localTracks by viewModel.localTracks.collectAsState()
    val isScanningLocal by viewModel.isScanningLocal.collectAsState()
    val spotifyImportState by viewModel.spotifyImportState.collectAsState()
    val playerState by viewModel.playbackController.uiState.collectAsState()

    val likedTracks by viewModel.libraryStore.likedTracks.collectAsState()
    val recentTracks by viewModel.libraryStore.recentTracks.collectAsState()
    val playlists by viewModel.libraryStore.playlists.collectAsState()
    val downloadedTracks by viewModel.libraryStore.downloadedTracks.collectAsState()
    val downloadedIdSet by viewModel.libraryStore.downloadedIdSet.collectAsState()
    val searchHistory by viewModel.libraryStore.searchHistory.collectAsState()
    val likedIdSet by viewModel.libraryStore.likedIdSet.collectAsState()
    val audioQuality by viewModel.libraryStore.audioQuality.collectAsState()
    val glassIntensity by viewModel.libraryStore.glassIntensity.collectAsState()
    val themePreset by viewModel.libraryStore.themePreset.collectAsState()
    val dynamicArtworkGlow by viewModel.libraryStore.dynamicArtworkGlow.collectAsState()
    val crossfadeSeconds by viewModel.libraryStore.crossfadeSeconds.collectAsState()
    val cacheSizeMb by viewModel.libraryStore.cacheSizeMb.collectAsState()
    val cacheUsedBytes by viewModel.audioCacheManager.usedBytes.collectAsState()
    val equalizerState by viewModel.audioEffectsManager.uiState.collectAsState()
    val homePersonalization by viewModel.libraryStore.homePersonalization.collectAsState()
    val playerPrefs by viewModel.libraryStore.playerPrefs.collectAsState()
    val sourcesConfig by viewModel.libraryStore.sourcesConfig.collectAsState()
    val sourceTestResults by viewModel.sourceTestResults.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val replayStats by viewModel.libraryStore.replayStats.collectAsState()
    val eqUiState = equalizerState
    val downloadProgress by viewModel.downloadManager.activeProgress.collectAsState()
    val downloadStatusMsg by viewModel.downloadManager.statusMessage.collectAsState()
    var backupStatusMsg by remember { mutableStateOf<String?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.libraryStore.exportBackupJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                backupStatusMsg = "Backup exported successfully."
            }.onFailure { err ->
                backupStatusMsg = "Export failed: ${err.localizedMessage}"
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read file")
                viewModel.libraryStore.importBackupJson(raw).getOrThrow()
            }.onSuccess { msg ->
                viewModel.playbackController.applyPlayerPreferencesToEngine()
                viewModel.audioEffectsManager.setLoudnessNormalization(viewModel.libraryStore.playerPrefs.value.loudnessNormalize)
                backupStatusMsg = msg
            }.onFailure { err ->
                backupStatusMsg = "Import failed: ${err.localizedMessage}"
            }
        }
    }

    var currentDestination by remember { mutableStateOf(AppDestination.HOME) }
    var libraryInitialTab by remember { mutableStateOf(0) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var playlistTargetTrack by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showImportSpotifyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(spotifyImportState.finishedPlaylistId) {
        if (spotifyImportState.finishedPlaylistId != null) {
            showImportSpotifyDialog = false
            viewModel.resetSpotifyImport()
            currentDestination = AppDestination.LIBRARY
        }
    }

    LaunchedEffect(downloadStatusMsg) {
        if (downloadStatusMsg != null) {
            delay(2_800L)
            viewModel.downloadManager.clearStatusMessage()
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LivelyMusicTheme(
        backdropHazeState = backdropHazeState,
        contentHazeState = contentHazeState,
        glassIntensity = glassIntensity,
        themePreset = themePreset,
    ) {
        val bottomOverlayPadding = if (playerState.currentTrack != null) 190.dp else 112.dp

        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Live ambient + artwork aura background
            LivelyAmbientBackdrop(
                artworkUrl = playerState.currentTrack?.artworkUrl,
                dynamicGlowEnabled = dynamicArtworkGlow,
                hazeState = backdropHazeState,
                driftingGradient = playerPrefs.driftingAmbientGradient,
            )

            // 2. Screen content captured for floating glass dock & sheets
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = contentHazeState),
            ) {
                when (currentDestination) {
                    AppDestination.HOME -> HomeScreen(
                        homeState = homeState,
                        recentTracks = recentTracks,
                        currentTrackId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        audioQuality = audioQuality,
                        likedIdSet = likedIdSet,
                        downloadedIdSet = downloadedIdSet,
                        downloadProgress = downloadProgress,
                        bottomOverlayPadding = bottomOverlayPadding,
                        onRefresh = viewModel::refreshHome,
                        onPlayTrack = { track, queue ->
                            viewModel.playbackController.playTrack(track, queue)
                        },
                        onToggleLike = viewModel.libraryStore::toggleLike,
                        onDownloadTrack = viewModel.downloadManager::downloadTrack,
                        onEnqueueNext = { t ->
                            if (playerPrefs.swipeToPlayNext) {
                                viewModel.playbackController.enqueueNext(t)
                            } else {
                                viewModel.playbackController.enqueueLast(t)
                            }
                        },
                        onAddToPlaylist = { playlistTargetTrack = it },
                        onOpenSearch = { currentDestination = AppDestination.SEARCH },
                        onQuickMoodQuery = { mood ->
                            currentDestination = AppDestination.SEARCH
                            viewModel.submitSearch(mood)
                        },
                        onOpenEqualizer = { showEqualizer = true },
                        onOpenSpotifyImport = { showImportSpotifyDialog = true },
                    )

                    AppDestination.SEARCH -> SearchScreen(
                        searchState = searchState,
                        searchHistory = searchHistory,
                        currentTrackId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        likedIdSet = likedIdSet,
                        downloadedIdSet = downloadedIdSet,
                        downloadProgress = downloadProgress,
                        bottomOverlayPadding = bottomOverlayPadding,
                        onQueryChange = viewModel::updateSearchQuery,
                        onSubmitSearch = viewModel::submitSearch,
                        onSelectFilter = viewModel::selectSearchFilter,
                        onClearHistory = viewModel.libraryStore::clearSearchHistory,
                        onRemoveHistoryItem = viewModel.libraryStore::removeSearchHistoryItem,
                        onPlayTrack = { track, _ ->
                            viewModel.playbackController.playTrackWithRadio(track)
                        },
                        onToggleLike = viewModel.libraryStore::toggleLike,
                        onDownloadTrack = viewModel.downloadManager::downloadTrack,
                        onEnqueueNext = viewModel.playbackController::enqueueNext,
                        onAddToPlaylist = { playlistTargetTrack = it },
                    )

                    AppDestination.LIBRARY -> LibraryScreen(
                        likedTracks = likedTracks,
                        playlists = playlists,
                        downloadedTracks = downloadedTracks,
                        localTracks = localTracks,
                        isScanningLocal = isScanningLocal,
                        likedIdSet = likedIdSet,
                        downloadedIdSet = downloadedIdSet,
                        downloadProgress = downloadProgress,
                        currentTrackId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        initialTab = libraryInitialTab,
                        bottomOverlayPadding = bottomOverlayPadding,
                        resolvePlaylistTracks = { pl -> viewModel.libraryStore.resolveTracks(pl.trackIds) },
                        onRefreshLocal = viewModel::refreshLocalAudio,
                        onPlayTrack = { track, queue ->
                            viewModel.playbackController.playTrack(track, queue)
                        },
                        onToggleLike = viewModel.libraryStore::toggleLike,
                        onDownloadTrack = viewModel.downloadManager::downloadTrack,
                        onDownloadPlaylist = viewModel.downloadManager::downloadAll,
                        onDeleteDownload = viewModel.downloadManager::deleteDownload,
                        onEnqueueNext = viewModel.playbackController::enqueueNext,
                        onAddToPlaylist = { playlistTargetTrack = it },
                        onOpenCreatePlaylist = { showCreatePlaylistDialog = true },
                        onOpenImportSpotify = { showImportSpotifyDialog = true },
                        onDeletePlaylist = viewModel.libraryStore::deletePlaylist,
                        onRenamePlaylist = viewModel.libraryStore::renamePlaylist,
                        onTogglePinPlaylist = viewModel.libraryStore::togglePinPlaylist,
                        onRemoveFromPlaylist = viewModel.libraryStore::removeTrackFromPlaylist,
                        replayStats = replayStats,
                    )

                    AppDestination.SETTINGS -> SettingsScreen(
                        themePreset = themePreset,
                        glassIntensity = glassIntensity,
                        dynamicArtworkGlow = dynamicArtworkGlow,
                        audioQuality = audioQuality,
                        crossfadeSeconds = crossfadeSeconds,
                        cacheSizeMb = cacheSizeMb,
                        cacheUsedBytes = cacheUsedBytes,
                        eqState = eqUiState,
                        homePersonalization = homePersonalization,
                        playerPrefs = playerPrefs,
                        sourcesConfig = sourcesConfig,
                        sourceTestResults = sourceTestResults,
                        offlineCount = downloadedTracks.size,
                        offlineBytes = downloadedTracks.sumOf { it.fileSizeBytes },
                        backupStatusMsg = backupStatusMsg,
                        updateState = updateState,
                        bottomOverlayPadding = bottomOverlayPadding,
                        onSelectThemePreset = viewModel.libraryStore::setThemePreset,
                        onSelectGlassIntensity = viewModel.libraryStore::setGlassIntensity,
                        onToggleDynamicGlow = viewModel.libraryStore::setDynamicArtworkGlow,
                        onSelectAudioQuality = viewModel.libraryStore::setAudioQuality,
                        onSelectCrossfadeSeconds = viewModel.libraryStore::setCrossfadeSeconds,
                        onToggleEqEnabled = viewModel.audioEffectsManager::setEnabled,
                        onSelectEqPreset = viewModel.audioEffectsManager::selectPreset,
                        onChangeEqBandDb = viewModel.audioEffectsManager::setBandLevelDb,
                        onChangeBassBoost = viewModel.audioEffectsManager::setBassBoost,
                        onChangeVirtualizer = viewModel.audioEffectsManager::setVirtualizer,
                        onSelectCacheLimitMb = viewModel::setCacheLimitMb,
                        onClearCache = viewModel::clearAudioCache,
                        onUpdateHomePersonalization = viewModel::updateHomePersonalization,
                        onUpdatePlayerPrefs = viewModel::updatePlayerPreferences,
                        onUpdateSourcesConfig = viewModel::updateSourcesConfig,
                        onTestAudioSource = viewModel::testAudioSource,
                        onResetPlaybackStats = viewModel::resetPersonalizationHistory,
                        onOpenOfflineLibrary = {
                            libraryInitialTab = 2
                            currentDestination = AppDestination.LIBRARY
                        },
                        onExportBackup = { exportBackupLauncher.launch("lively-music-backup.json") },
                        onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
                        onInstallUpdate = viewModel::downloadAndInstallUpdate,
                    )
                }
            }

            // 3. Transient status toast / error banners
            downloadStatusMsg?.let { msg ->
                LivelyGlassBox(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 96.dp),
                    shape = RoundedCornerShape(18.dp),
                    useContentLayerBlur = true,
                    accentTint = LivelyPalette.EmeraldGlow,
                ) {
                    Text(
                        text = msg,
                        color = LivelyPalette.TextPrimary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }

            playerState.errorMessage?.let { err ->
                LivelyGlassBox(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 96.dp),
                    shape = RoundedCornerShape(18.dp),
                    useContentLayerBlur = true,
                    accentTint = LivelyPalette.RoseAccent,
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = err,
                            color = LivelyPalette.TextPrimary,
                            fontSize = 12.sp,
                        )
                        TextButton(
                            onClick = viewModel.playbackController::clearError,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Dismiss", color = LivelyPalette.EmeraldGlow, fontSize = 12.sp)
                        }
                    }
                }
            }

            // 4. Floating Glass Mini-Player + Tab Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                GlassMiniPlayer(
                    playerState = playerState,
                    isDownloaded = playerState.currentTrack?.id in downloadedIdSet,
                    downloadProgress = playerState.currentTrack?.id?.let { downloadProgress[it] },
                    onOpenPlayer = { showFullPlayer = true },
                    onTogglePlayPause = viewModel.playbackController::togglePlayPause,
                    onPrevious = viewModel.playbackController::skipPrevious,
                    onNext = viewModel.playbackController::skipNext,
                    onDownload = viewModel.downloadManager::downloadTrack,
                )
                if (playerState.currentTrack != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
                GlassBottomNavBar(
                    current = currentDestination,
                    onSelect = { currentDestination = it },
                )
            }

            // 5. Full-screen Glass Now Playing Player
            AnimatedVisibility(
                visible = showFullPlayer && playerState.currentTrack != null,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                NowPlayingOverlay(
                    playerState = playerState,
                    audioQuality = audioQuality,
                    playerPrefs = playerPrefs,
                    likedIdSet = likedIdSet,
                    downloadedIdSet = downloadedIdSet,
                    downloadProgress = downloadProgress,
                    onDismiss = { showFullPlayer = false },
                    onTogglePlayPause = viewModel.playbackController::togglePlayPause,
                    onSeekTo = viewModel.playbackController::seekTo,
                    onPrevious = viewModel.playbackController::skipPrevious,
                    onNext = viewModel.playbackController::skipNext,
                    onToggleShuffle = viewModel.playbackController::toggleShuffle,
                    onCycleRepeat = viewModel.playbackController::cycleRepeatMode,
                    onToggleLike = viewModel.libraryStore::toggleLike,
                    onDownloadTrack = viewModel.downloadManager::downloadTrack,
                    onAddToPlaylist = { playlistTargetTrack = it },
                    onPlayFromQueue = { t -> viewModel.playbackController.playTrack(t) },
                    onRemoveFromQueue = viewModel.playbackController::removeFromQueue,
                    onMoveQueueItem = viewModel.playbackController::moveQueueItem,
                    onClearUpcomingQueue = viewModel.playbackController::clearUpcomingQueue,
                    onStartRadio = viewModel.playbackController::startRadioFromTrack,
                    onSelectSleepTimer = viewModel.playbackController::setSleepTimer,
                    onUpdatePlayerPrefs = viewModel::updatePlayerPreferences,
                    onOpenEqualizer = { showEqualizer = true },
                )
            }

            if (showEqualizer) {
                EqualizerSheetDialog(
                    state = eqUiState,
                    onToggleEnabled = viewModel.audioEffectsManager::setEnabled,
                    onSelectPreset = viewModel.audioEffectsManager::selectPreset,
                    onChangeBandDb = viewModel.audioEffectsManager::setBandLevelDb,
                    onChangeBassBoost = viewModel.audioEffectsManager::setBassBoost,
                    onChangeVirtualizer = viewModel.audioEffectsManager::setVirtualizer,
                    onDismiss = { showEqualizer = false },
                )
            }

            playlistTargetTrack?.let { target ->
                AddToPlaylistDialog(
                    track = target,
                    playlists = playlists,
                    onAddToPlaylist = { pl ->
                        viewModel.libraryStore.addTrackToPlaylist(pl.id, target)
                        playlistTargetTrack = null
                    },
                    onCreateNewPlaylist = { name ->
                        val created = viewModel.libraryStore.createPlaylist(name)
                        if (created != null) {
                            viewModel.libraryStore.addTrackToPlaylist(created.id, target)
                            playlistTargetTrack = null
                        }
                    },
                    onDismiss = { playlistTargetTrack = null },
                )
            }

            if (showCreatePlaylistDialog) {
                CreatePlaylistDialog(
                    onCreate = { name, desc ->
                        viewModel.libraryStore.createPlaylist(name, desc)
                        showCreatePlaylistDialog = false
                    },
                    onDismiss = { showCreatePlaylistDialog = false },
                )
            }

            if (showImportSpotifyDialog) {
                ImportSpotifyPlaylistDialog(
                    state = spotifyImportState,
                    onStartImport = viewModel::startSpotifyImport,
                    onDismiss = {
                        viewModel.resetSpotifyImport()
                        showImportSpotifyDialog = false
                    },
                )
            }

            val latestUpdate = updateState.latest
            if (updateState.showPromptDialog && updateState.updateAvailable && latestUpdate != null) {
                Dialog(onDismissRequest = viewModel::dismissUpdatePrompt) {
                    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.EmeraldGlow) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Update Available (v${latestUpdate.version})",
                                color = LivelyPalette.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = latestUpdate.releaseNotes.ifBlank { "A newer version of Lively Music is ready to download." }.take(320),
                                color = LivelyPalette.TextSecondary,
                                fontSize = 12.sp,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
                            ) {
                                TextButton(onClick = viewModel::dismissUpdatePrompt) {
                                    Text("Later", color = LivelyPalette.TextSecondary)
                                }
                                TextButton(onClick = { viewModel.downloadAndInstallUpdate(latestUpdate) }) {
                                    Text("Update Now", color = LivelyPalette.EmeraldGlow, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
