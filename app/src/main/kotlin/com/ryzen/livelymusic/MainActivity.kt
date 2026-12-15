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
    val searchHistory by viewModel.libraryStore.searchHistory.collectAsState()
    val likedIdSet by viewModel.libraryStore.likedIdSet.collectAsState()
    val audioQuality by viewModel.libraryStore.audioQuality.collectAsState()
    val glassIntensity by viewModel.libraryStore.glassIntensity.collectAsState()
    val dynamicArtworkGlow by viewModel.libraryStore.dynamicArtworkGlow.collectAsState()

    var currentDestination by remember { mutableStateOf(AppDestination.HOME) }
    var showFullPlayer by remember { mutableStateOf(false) }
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

    // Politely request notification permission on Android 13+ once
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
    ) {
        val bottomOverlayPadding = if (playerState.currentTrack != null) 186.dp else 108.dp

        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Live ambient + artwork aura background (blurred by cards)
            LivelyAmbientBackdrop(
                artworkUrl = playerState.currentTrack?.artworkUrl,
                dynamicGlowEnabled = dynamicArtworkGlow,
                hazeState = backdropHazeState,
            )

            // 2. Main screen content captured as haze source for floating bars & mini-player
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
                        likedIdSet = likedIdSet,
                        bottomOverlayPadding = bottomOverlayPadding,
                        onRefresh = viewModel::refreshHome,
                        onPlayTrack = { track, queue ->
                            viewModel.playbackController.playTrack(track, queue)
                        },
                        onToggleLike = viewModel.libraryStore::toggleLike,
                        onEnqueueNext = viewModel.playbackController::enqueueNext,
                        onAddToPlaylist = { playlistTargetTrack = it },
                        onOpenSearch = { currentDestination = AppDestination.SEARCH },
                    )

                    AppDestination.SEARCH -> SearchScreen(
                        searchState = searchState,
                        searchHistory = searchHistory,
                        currentTrackId = playerState.currentTrack?.id,
                        likedIdSet = likedIdSet,
                        bottomOverlayPadding = bottomOverlayPadding,
                        onQueryChange = viewModel::updateSearchQuery,
                        onSubmitSearch = viewModel::submitSearch,
                        onSelectFilter = viewModel::selectSearchFilter,
                        onClearHistory = viewModel.libraryStore::clearSearchHistory,
                        onPlayTrack = { track, queue ->
                            viewModel.playbackController.playTrack(track, queue)
                        },
                        onToggleLike = viewModel.libraryStore::toggleLike,
                        onEnqueueNext = viewModel.playbackController::enqueueNext,
                        onAddToPlaylist = { playlistTargetTrack = it },
                    )

                    AppDestination.LIBRARY -> LibraryScreen(
                        likedTracks = likedTracks,
                        playlists = playlists,
                        localTracks = localTracks,
                        isScanningLocal = isScanningLocal,
                        likedIdSet = likedIdSet,
                        currentTrackId = playerState.currentTrack?.id,
                        bottomOverlayPadding = bottomOverlayPadding,
                        resolvePlaylistTracks = { pl -> viewModel.libraryStore.resolveTracks(pl.trackIds) },
                        onRefreshLocal = viewModel::refreshLocalAudio,
                        onPlayTrack = { track, queue ->
                            viewModel.playbackController.playTrack(track, queue)
                        },
                        onToggleLike = viewModel.libraryStore::toggleLike,
                        onEnqueueNext = viewModel.playbackController::enqueueNext,
                        onAddToPlaylist = { playlistTargetTrack = it },
                        onOpenCreatePlaylist = { showCreatePlaylistDialog = true },
                        onOpenImportSpotify = { showImportSpotifyDialog = true },
                        onDeletePlaylist = viewModel.libraryStore::deletePlaylist,
                        onRemoveFromPlaylist = viewModel.libraryStore::removeTrackFromPlaylist,
                    )

                    AppDestination.SETTINGS -> SettingsScreen(
                        glassIntensity = glassIntensity,
                        dynamicArtworkGlow = dynamicArtworkGlow,
                        audioQuality = audioQuality,
                        bottomOverlayPadding = bottomOverlayPadding,
                        onSelectGlassIntensity = viewModel.libraryStore::setGlassIntensity,
                        onToggleDynamicGlow = viewModel.libraryStore::setDynamicArtworkGlow,
                        onSelectAudioQuality = viewModel.libraryStore::setAudioQuality,
                    )
                }
            }

            // 3. Floating error banner if playback encounters a transient stream issue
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

            // 4. Floating glass Mini-Player + Bottom Nav dock
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                GlassMiniPlayer(
                    playerState = playerState,
                    onOpenPlayer = { showFullPlayer = true },
                    onTogglePlayPause = viewModel.playbackController::togglePlayPause,
                    onNext = viewModel.playbackController::skipNext,
                )
                if (playerState.currentTrack != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
                GlassBottomNavBar(
                    current = currentDestination,
                    onSelect = { currentDestination = it },
                )
            }

            // 5. Full-screen Glass Now Playing Player with Synced Lyrics & Queue
            AnimatedVisibility(
                visible = showFullPlayer && playerState.currentTrack != null,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                NowPlayingOverlay(
                    playerState = playerState,
                    likedIdSet = likedIdSet,
                    onDismiss = { showFullPlayer = false },
                    onTogglePlayPause = viewModel.playbackController::togglePlayPause,
                    onSeekTo = viewModel.playbackController::seekTo,
                    onPrevious = viewModel.playbackController::skipPrevious,
                    onNext = viewModel.playbackController::skipNext,
                    onToggleShuffle = viewModel.playbackController::toggleShuffle,
                    onCycleRepeat = viewModel.playbackController::cycleRepeatMode,
                    onToggleLike = viewModel.libraryStore::toggleLike,
                    onAddToPlaylist = { playlistTargetTrack = it },
                    onPlayFromQueue = { t -> viewModel.playbackController.playTrack(t) },
                    onSelectSleepTimer = viewModel.playbackController::setSleepTimer,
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
        }
    }
}
