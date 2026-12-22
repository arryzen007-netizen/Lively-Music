/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ryzen.livelymusic.data.model.DownloadedTrack
import com.ryzen.livelymusic.data.model.ReplayStats
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.UserPlaylist
import com.ryzen.livelymusic.data.model.formatBytes
import com.ryzen.livelymusic.ui.components.GlassTrackRow
import com.ryzen.livelymusic.ui.components.LivelyScreenHeader
import com.ryzen.livelymusic.ui.components.TrackArtworkThumb
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyGlassSurfaceButton
import com.ryzen.livelymusic.ui.theme.LivelyPalette
import com.ryzen.livelymusic.ui.theme.springBounceClick

@Composable
fun LibraryScreen(
    likedTracks: List<Track>,
    playlists: List<UserPlaylist>,
    downloadedTracks: List<DownloadedTrack>,
    localTracks: List<Track>,
    isScanningLocal: Boolean,
    likedIdSet: Set<String>,
    downloadedIdSet: Set<String>,
    downloadProgress: Map<String, Float>,
    currentTrackId: String?,
    isPlaying: Boolean,
    initialTab: Int = 0,
    bottomOverlayPadding: Dp,
    resolvePlaylistTracks: (UserPlaylist) -> List<Track>,
    onRefreshLocal: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onDownloadPlaylist: (List<Track>) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onEnqueueNext: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenCreatePlaylist: () -> Unit,
    onOpenImportSpotify: () -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit = { _, _ -> },
    onTogglePinPlaylist: (String) -> Unit = {},
    onRemoveFromPlaylist: (String, String) -> Unit,
    replayStats: ReplayStats = ReplayStats(),
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }
    var activePlaylistId by remember { mutableStateOf<String?>(null) }
    var showReplayDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<UserPlaylist?>(null) }
    var libraryFilter by remember { mutableStateOf("") }
    var sortMode by remember { mutableIntStateOf(0) } // 0=Recent, 1=Title, 2=Artist, 3=Length
    val sortLabels = remember { listOf("Recent", "Title", "Artist", "Length") }

    fun applyFilterSort(source: List<Track>): List<Track> {
        val q = libraryFilter.trim().lowercase()
        val filtered = if (q.isEmpty()) source else source.filter {
            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
        return when (sortMode) {
            1 -> filtered.sortedBy { it.title.lowercase() }
            2 -> filtered.sortedBy { it.artist.lowercase() }
            3 -> filtered.sortedByDescending { it.durationMs }
            else -> filtered
        }
    }

    val audioPermission = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioPermission = granted
        if (granted) onRefreshLocal()
    }

    LaunchedEffect(selectedTab, hasAudioPermission) {
        if (selectedTab == 3 && hasAudioPermission && localTracks.isEmpty()) {
            onRefreshLocal()
        }
    }

    val activePlaylist = playlists.firstOrNull { it.id == activePlaylistId }

    Column(modifier = Modifier.fillMaxSize()) {
        LivelyScreenHeader(
            title = "Library",
            subtitle = "Favorites, playlists, Replay, offline & device",
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showReplayDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = "Your Replay",
                            tint = LivelyPalette.CyanPrism,
                        )
                    }
                    IconButton(onClick = onOpenCreatePlaylist) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "New Playlist",
                            tint = LivelyPalette.EmeraldGlow,
                        )
                    }
                }
            },
        )

        if (activePlaylist != null) {
            val playlistTracks = resolvePlaylistTracks(activePlaylist)
            PlaylistDetailView(
                playlist = activePlaylist,
                tracks = playlistTracks,
                likedIdSet = likedIdSet,
                downloadedIdSet = downloadedIdSet,
                downloadProgress = downloadProgress,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                bottomOverlayPadding = bottomOverlayPadding,
                onBack = { activePlaylistId = null },
                onPlayTrack = onPlayTrack,
                onToggleLike = onToggleLike,
                onDownloadTrack = onDownloadTrack,
                onDownloadAll = { onDownloadPlaylist(playlistTracks) },
                onEnqueueNext = onEnqueueNext,
                onAddToPlaylist = onAddToPlaylist,
                onRemoveTrack = { trackId -> onRemoveFromPlaylist(activePlaylist.id, trackId) },
            )
            return
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
        ) {
            LivelyGlassBox(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                useContentLayerBlur = true,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val tabs = listOf(
                        "Liked",
                        "Playlists",
                        "Offline (${downloadedTracks.size})",
                        "Device",
                    )
                    tabs.forEachIndexed { index, title ->
                        val selected = selectedTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(15.dp))
                                .background(
                                    if (selected) LivelyPalette.EmeraldGlow.copy(alpha = 0.24f) else Color.Transparent,
                                )
                                .clickable { selectedTab = index }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = title,
                                color = if (selected) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab != 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = libraryFilter,
                        onValueChange = { libraryFilter = it },
                        placeholder = { Text("Filter tracks…", color = LivelyPalette.TextMuted, fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = LivelyPalette.TextMuted, modifier = Modifier.size(16.dp)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = LivelyPalette.TextPrimary,
                            unfocusedTextColor = LivelyPalette.TextPrimary,
                            focusedBorderColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.55f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    LivelyGlassSurfaceButton(onClick = { sortMode = (sortMode + 1) % sortLabels.size }) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Sort, contentDescription = "Sort", tint = LivelyPalette.CyanPrism, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(sortLabels[sortMode], color = LivelyPalette.CyanPrism, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            when (selectedTab) {
                0 -> {
                    val displayedLiked = applyFilterSort(likedTracks)
                    if (likedTracks.isEmpty()) {
                        EmptyGlassMessage(
                            icon = Icons.Rounded.Favorite,
                            title = "No Liked Tracks Yet",
                            subtitle = "Tap the heart on any song to save it in your frosted collection.",
                        )
                    } else {
                        PlayAllActionRow(
                            tracks = displayedLiked,
                            onPlayTrack = onPlayTrack,
                            onDownloadAll = { onDownloadPlaylist(displayedLiked) },
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomOverlayPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(displayedLiked, key = { "liked_${it.id}" }) { track ->
                                GlassTrackRow(
                                    track = track,
                                    isCurrent = track.id == currentTrackId,
                                    isPlaying = isPlaying && track.id == currentTrackId,
                                    isLiked = true,
                                    isDownloaded = track.id in downloadedIdSet,
                                    downloadProgress = downloadProgress[track.id],
                                    onPlay = { onPlayTrack(track, displayedLiked) },
                                    onToggleLike = { onToggleLike(track) },
                                    onDownload = { onDownloadTrack(track) },
                                    onEnqueueNext = { onEnqueueNext(track) },
                                    onAddToPlaylist = { onAddToPlaylist(track) },
                                )
                            }
                        }
                    }
                }

                1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LivelyGlassSurfaceButton(
                            onClick = onOpenImportSpotify,
                            containerColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.20f),
                            borderColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    tint = LivelyPalette.EmeraldGlow,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Import Playlist",
                                    color = LivelyPalette.EmeraldGlow,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        LivelyGlassSurfaceButton(
                            onClick = onOpenCreatePlaylist,
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = LivelyPalette.CyanPrism,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "New Playlist",
                                    color = LivelyPalette.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (playlists.isEmpty()) {
                        EmptyGlassMessage(
                            icon = Icons.Rounded.LibraryMusic,
                            title = "No Playlists Yet",
                            subtitle = "Import any public playlist link or create your own mix above.",
                            actionLabel = "Import Playlist",
                            onAction = onOpenImportSpotify,
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomOverlayPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(playlists, key = { it.id }) { pl ->
                                LivelyGlassBox(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .springBounceClick { activePlaylistId = pl.id },
                                    shape = RoundedCornerShape(22.dp),
                                    accentTint = LivelyPalette.CyanPrism,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(LivelyPalette.VioletAura.copy(alpha = 0.24f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LibraryMusic,
                                                contentDescription = null,
                                                tint = LivelyPalette.CyanPrism,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pl.name,
                                                color = LivelyPalette.TextPrimary,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = buildString {
                                                    if (pl.pinned) append("PINNED • ")
                                                    append("${pl.trackIds.size} track(s)")
                                                    if (pl.description.isNotBlank()) {
                                                        append(" • ${pl.description}")
                                                    }
                                                },
                                                color = if (pl.pinned) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                                                fontSize = 12.sp,
                                            )
                                        }
                                        IconButton(onClick = { onTogglePinPlaylist(pl.id) }, modifier = Modifier.size(34.dp)) {
                                            Icon(
                                                imageVector = Icons.Rounded.PushPin,
                                                contentDescription = if (pl.pinned) "Unpin" else "Pin",
                                                tint = if (pl.pinned) LivelyPalette.EmeraldGlow else LivelyPalette.TextMuted,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(onClick = { renameTarget = pl }, modifier = Modifier.size(34.dp)) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Rename playlist",
                                                tint = LivelyPalette.CyanPrism,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(onClick = { onDeletePlaylist(pl.id) }, modifier = Modifier.size(34.dp)) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete playlist",
                                                tint = LivelyPalette.TextMuted,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val displayedDownloads = remember(downloadedTracks, libraryFilter, sortMode) {
                        val q = libraryFilter.trim().lowercase()
                        val filtered = if (q.isEmpty()) downloadedTracks else downloadedTracks.filter {
                            it.track.title.lowercase().contains(q) || it.track.artist.lowercase().contains(q)
                        }
                        when (sortMode) {
                            1 -> filtered.sortedBy { it.track.title.lowercase() }
                            2 -> filtered.sortedBy { it.track.artist.lowercase() }
                            3 -> filtered.sortedByDescending { it.track.durationMs }
                            else -> filtered
                        }
                    }
                    val dlTrackList = displayedDownloads.map { it.track }
                    if (downloadedTracks.isEmpty()) {
                        EmptyGlassMessage(
                            icon = Icons.Rounded.DownloadDone,
                            title = "No Offline Downloads Yet",
                            subtitle = "Tap the download icon on any track, Mini Player, or playlist to save songs for offline playback.",
                        )
                    } else {
                        val totalBytes = downloadedTracks.sumOf { it.fileSizeBytes }
                        Text(
                            text = "${downloadedTracks.size} offline track(s) • ${formatBytes(totalBytes)}",
                            color = LivelyPalette.TextSecondary,
                            fontSize = 12.sp,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PlayAllActionRow(
                            tracks = dlTrackList,
                            onPlayTrack = onPlayTrack,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomOverlayPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(displayedDownloads, key = { "dl_${it.track.id}" }) { dl ->
                                LivelyGlassBox(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .springBounceClick { onPlayTrack(dl.track, dlTrackList) },
                                    shape = RoundedCornerShape(22.dp),
                                    accentTint = if (dl.track.id == currentTrackId) LivelyPalette.EmeraldGlow else LivelyPalette.CyanPrism,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        TrackArtworkThumb(
                                            artworkUrl = dl.track.artworkUrl,
                                            modifier = Modifier.size(50.dp),
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = dl.track.title,
                                                color = if (dl.track.id == currentTrackId) LivelyPalette.EmeraldGlow else LivelyPalette.TextPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${dl.track.artist} • ${dl.bitrateKbps} kbps • ${formatBytes(dl.fileSizeBytes)}",
                                                color = LivelyPalette.TextSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(onClick = { onDeleteDownload(dl.track.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Remove download",
                                                tint = LivelyPalette.RoseAccent,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (!hasAudioPermission) {
                        EmptyGlassMessage(
                            icon = Icons.Rounded.FolderOpen,
                            title = "Access Device Music",
                            subtitle = "Grant audio permission so Lively Music can play your local MP3, FLAC, and M4A files offline.",
                            actionLabel = "Allow Audio Access",
                            onAction = { permissionLauncher.launch(audioPermission) },
                        )
                    } else if (isScanningLocal) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = LivelyPalette.EmeraldGlow)
                        }
                    } else if (localTracks.isEmpty()) {
                        EmptyGlassMessage(
                            icon = Icons.Rounded.FolderOpen,
                            title = "No Local Songs Found",
                            subtitle = "No audio files were detected in device storage.",
                            actionLabel = "Scan Again",
                            onAction = onRefreshLocal,
                        )
                    } else {
                        val displayedLocal = applyFilterSort(localTracks)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlayAllActionRow(
                                tracks = displayedLocal,
                                onPlayTrack = onPlayTrack,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onRefreshLocal) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Rescan",
                                    tint = LivelyPalette.TextPrimary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomOverlayPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(displayedLocal, key = { it.id }) { track ->
                                GlassTrackRow(
                                    track = track,
                                    isCurrent = track.id == currentTrackId,
                                    isPlaying = isPlaying && track.id == currentTrackId,
                                    isLiked = track.id in likedIdSet,
                                    isDownloaded = true,
                                    downloadProgress = null,
                                    onPlay = { onPlayTrack(track, displayedLocal) },
                                    onToggleLike = { onToggleLike(track) },
                                    onDownload = {},
                                    onEnqueueNext = { onEnqueueNext(track) },
                                    onAddToPlaylist = { onAddToPlaylist(track) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        var draft by remember(target.id) { mutableStateOf(target.name) }
        Dialog(onDismissRequest = { renameTarget = null }) {
            LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.CyanPrism) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Rename Playlist", color = LivelyPalette.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text("Playlist name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = LivelyPalette.TextPrimary,
                            unfocusedTextColor = LivelyPalette.TextPrimary,
                            focusedBorderColor = LivelyPalette.EmeraldGlow,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { renameTarget = null }) {
                            Text("Cancel", color = LivelyPalette.TextSecondary)
                        }
                        TextButton(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    onRenamePlaylist(target.id, draft.trim())
                                    renameTarget = null
                                }
                            },
                        ) {
                            Text("Save", color = LivelyPalette.EmeraldGlow, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showReplayDialog) {
        val minutes = (replayStats.totalListenMs / 60_000L).toInt()
        val replayQueue = replayStats.topTracks.map { it.first }
        Dialog(onDismissRequest = { showReplayDialog = false }) {
            LivelyGlassBox(shape = RoundedCornerShape(28.dp), accentTint = LivelyPalette.EmeraldGlow) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Your Replay", color = LivelyPalette.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Built privately on this device", color = LivelyPalette.TextSecondary, fontSize = 11.sp)
                        }
                        IconButton(
                            onClick = {
                                val topArtistsTxt = replayStats.topArtists.take(3)
                                    .mapIndexed { i, (name, c) -> "${i + 1}. $name ($c plays)" }
                                    .joinToString("\n")
                                val shareTxt = buildString {
                                    append("My Lively Music Replay\n")
                                    append("$minutes min listened • ${replayStats.totalPlays} plays • ${replayStats.uniqueTracksCount} songs\n")
                                    if (topArtistsTxt.isNotBlank()) {
                                        append("\nTop Artists:\n$topArtistsTxt\n")
                                    }
                                    append("\n(App created by ryzen)")
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareTxt)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share my Replay"))
                            },
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share Replay", tint = LivelyPalette.EmeraldGlow)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReplayStatTile("Minutes", "$minutes", LivelyPalette.EmeraldGlow, Modifier.weight(1f))
                        ReplayStatTile("Plays", "${replayStats.totalPlays}", LivelyPalette.CyanPrism, Modifier.weight(1f))
                        ReplayStatTile("Songs", "${replayStats.uniqueTracksCount}", LivelyPalette.VioletAura, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (replayStats.totalPlays == 0) {
                        Text(
                            "Listen to a few songs to unlock your on-device Replay stats.",
                            color = LivelyPalette.TextSecondary,
                            fontSize = 12.sp,
                        )
                    } else {
                        if (replayStats.topArtists.isNotEmpty()) {
                            Text("TOP ARTISTS", color = LivelyPalette.CyanPrism, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            replayStats.topArtists.take(4).forEachIndexed { idx, (name, count) ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                    Text("${idx + 1}. $name", color = LivelyPalette.TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$count plays", color = LivelyPalette.TextSecondary, fontSize = 11.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        if (replayStats.topTracks.isNotEmpty()) {
                            Text("TOP TRACKS", color = LivelyPalette.EmeraldGlow, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            replayStats.topTracks.take(4).forEachIndexed { idx, (tr, count) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onPlayTrack(tr, replayQueue)
                                            showReplayDialog = false
                                        }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${idx + 1}. ${tr.title}", color = LivelyPalette.TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$count×", color = LivelyPalette.EmeraldGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LivelyGlassSurfaceButton(
                                onClick = {
                                    onPlayTrack(replayQueue.first(), replayQueue)
                                    showReplayDialog = false
                                },
                                containerColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.24f),
                                borderColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = LivelyPalette.EmeraldGlow, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Play your Replay", color = LivelyPalette.EmeraldGlow, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showReplayDialog = false }) {
                            Text("Close", color = LivelyPalette.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplayStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.14f))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = accent, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = LivelyPalette.TextSecondary, fontSize = 10.sp)
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: UserPlaylist,
    tracks: List<Track>,
    likedIdSet: Set<String>,
    downloadedIdSet: Set<String>,
    downloadProgress: Map<String, Float>,
    currentTrackId: String?,
    isPlaying: Boolean,
    initialTab: Int = 0,
    bottomOverlayPadding: Dp,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onDownloadAll: () -> Unit,
    onEnqueueNext: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onRemoveTrack: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
    ) {
        LivelyGlassBox(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            accentTint = LivelyPalette.VioletAura,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = LivelyPalette.TextPrimary,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        color = LivelyPalette.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${tracks.size} track(s)",
                        color = LivelyPalette.TextSecondary,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        if (tracks.isEmpty()) {
            EmptyGlassMessage(
                icon = Icons.Rounded.LibraryMusic,
                title = "Playlist is Empty",
                subtitle = "Use the ⋮ menu on any song to add it here.",
            )
        } else {
            PlayAllActionRow(
                tracks = tracks,
                onPlayTrack = onPlayTrack,
                onDownloadAll = onDownloadAll,
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                contentPadding = PaddingValues(bottom = bottomOverlayPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(tracks, key = { "pl_${playlist.id}_${it.id}" }) { track ->
                    GlassTrackRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying && track.id == currentTrackId,
                        isLiked = track.id in likedIdSet,
                        isDownloaded = track.id in downloadedIdSet,
                        downloadProgress = downloadProgress[track.id],
                        onPlay = { onPlayTrack(track, tracks) },
                        onToggleLike = { onToggleLike(track) },
                        onDownload = { onDownloadTrack(track) },
                        onEnqueueNext = { onEnqueueNext(track) },
                        onAddToPlaylist = { onAddToPlaylist(track) },
                        extraActionLabel = "Remove from Playlist",
                        onExtraAction = { onRemoveTrack(track.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayAllActionRow(
    tracks: List<Track>,
    onPlayTrack: (Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    onDownloadAll: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LivelyGlassSurfaceButton(
            onClick = { tracks.firstOrNull()?.let { onPlayTrack(it, tracks) } },
            containerColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.22f),
            borderColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.55f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = LivelyPalette.EmeraldGlow, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Play All", color = LivelyPalette.EmeraldGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        LivelyGlassSurfaceButton(
            onClick = {
                val shuffled = tracks.shuffled()
                shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
            },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = LivelyPalette.CyanPrism, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Shuffle", color = LivelyPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (onDownloadAll != null) {
            LivelyGlassSurfaceButton(
                onClick = onDownloadAll,
                containerColor = LivelyPalette.CyanPrism.copy(alpha = 0.16f),
                borderColor = LivelyPalette.CyanPrism.copy(alpha = 0.48f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = LivelyPalette.CyanPrism, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Download", color = LivelyPalette.CyanPrism, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun EmptyGlassMessage(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        LivelyGlassBox(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LivelyPalette.CyanPrism,
                    modifier = Modifier.size(38.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = title,
                    color = LivelyPalette.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    color = LivelyPalette.TextSecondary,
                    fontSize = 13.sp,
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    LivelyGlassSurfaceButton(
                        onClick = onAction,
                        containerColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.22f),
                        borderColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.55f),
                    ) {
                        Text(
                            text = actionLabel,
                            color = LivelyPalette.EmeraldGlow,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }
    }
}
