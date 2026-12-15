/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.screens

import android.Manifest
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
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.UserPlaylist
import com.ryzen.livelymusic.ui.components.GlassTrackRow
import com.ryzen.livelymusic.ui.components.LivelyGlassTopBar
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyGlassSurfaceButton
import com.ryzen.livelymusic.ui.theme.LivelyPalette

@Composable
fun LibraryScreen(
    likedTracks: List<Track>,
    playlists: List<UserPlaylist>,
    localTracks: List<Track>,
    isScanningLocal: Boolean,
    likedIdSet: Set<String>,
    currentTrackId: String?,
    bottomOverlayPadding: Dp,
    resolvePlaylistTracks: (UserPlaylist) -> List<Track>,
    onRefreshLocal: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onEnqueueNext: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenCreatePlaylist: () -> Unit,
    onOpenImportSpotify: () -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (String, String) -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var activePlaylistId by remember { mutableStateOf<String?>(null) }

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
        if (selectedTab == 2 && hasAudioPermission && localTracks.isEmpty()) {
            onRefreshLocal()
        }
    }

    val activePlaylist = playlists.firstOrNull { it.id == activePlaylistId }

    Column(modifier = Modifier.fillMaxSize()) {
        LivelyGlassTopBar(
            subtitle = "Favorites, playlists & offline songs",
            trailingContent = {
                IconButton(onClick = onOpenCreatePlaylist) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New Playlist",
                        tint = LivelyPalette.EmeraldGlow,
                    )
                }
            },
        )

        if (activePlaylist != null) {
            val playlistTracks = resolvePlaylistTracks(activePlaylist)
            PlaylistDetailView(
                playlist = activePlaylist,
                tracks = playlistTracks,
                likedIdSet = likedIdSet,
                currentTrackId = currentTrackId,
                bottomOverlayPadding = bottomOverlayPadding,
                onBack = { activePlaylistId = null },
                onPlayTrack = onPlayTrack,
                onToggleLike = onToggleLike,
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
                shape = RoundedCornerShape(18.dp),
                useContentLayerBlur = true,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val tabs = listOf(
                        "Liked (${likedTracks.size})",
                        "Playlists (${playlists.size})",
                        "Device (${localTracks.size})",
                    )
                    tabs.forEachIndexed { index, title ->
                        val selected = selectedTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) LivelyPalette.EmeraldGlow.copy(alpha = 0.22f) else Color.Transparent,
                                )
                                .clickable { selectedTab = index }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = title,
                                color = if (selected) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    if (likedTracks.isEmpty()) {
                        EmptyGlassMessage(
                            icon = Icons.Rounded.Favorite,
                            title = "No Liked Tracks Yet",
                            subtitle = "Tap the heart on any song to save it in your frosted collection.",
                        )
                    } else {
                        PlayAllActionRow(
                            tracks = likedTracks,
                            onPlayTrack = onPlayTrack,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomOverlayPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(likedTracks, key = { "liked_${it.id}" }) { track ->
                                GlassTrackRow(
                                    track = track,
                                    isCurrent = track.id == currentTrackId,
                                    isLiked = true,
                                    onPlay = { onPlayTrack(track, likedTracks) },
                                    onToggleLike = { onToggleLike(track) },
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
                                    "Import Spotify",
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
                            subtitle = "Import any public Spotify playlist or create your own glass mix above.",
                            actionLabel = "Import from Spotify",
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
                                        .clickable { activePlaylistId = pl.id },
                                    shape = RoundedCornerShape(18.dp),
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
                                                .clip(RoundedCornerShape(12.dp))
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
                                                    append("${pl.trackIds.size} track(s)")
                                                    if (pl.description.isNotBlank()) {
                                                        append(" • ${pl.description}")
                                                    }
                                                },
                                                color = LivelyPalette.TextSecondary,
                                                fontSize = 12.sp,
                                            )
                                        }
                                        IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete playlist",
                                                tint = LivelyPalette.TextMuted,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlayAllActionRow(
                                tracks = localTracks,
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
                            items(localTracks, key = { it.id }) { track ->
                                GlassTrackRow(
                                    track = track,
                                    isCurrent = track.id == currentTrackId,
                                    isLiked = track.id in likedIdSet,
                                    onPlay = { onPlayTrack(track, localTracks) },
                                    onToggleLike = { onToggleLike(track) },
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
}

@Composable
private fun PlaylistDetailView(
    playlist: UserPlaylist,
    tracks: List<Track>,
    likedIdSet: Set<String>,
    currentTrackId: String?,
    bottomOverlayPadding: Dp,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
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
            shape = RoundedCornerShape(20.dp),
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
            PlayAllActionRow(tracks = tracks, onPlayTrack = onPlayTrack)
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                contentPadding = PaddingValues(bottom = bottomOverlayPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(tracks, key = { "pl_${playlist.id}_${it.id}" }) { track ->
                    GlassTrackRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isLiked = track.id in likedIdSet,
                        onPlay = { onPlayTrack(track, tracks) },
                        onToggleLike = { onToggleLike(track) },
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
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LivelyGlassSurfaceButton(
            onClick = { tracks.firstOrNull()?.let { onPlayTrack(it, tracks) } },
            containerColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.22f),
            borderColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.5f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = LivelyPalette.EmeraldGlow, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play All", color = LivelyPalette.EmeraldGlow, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        LivelyGlassSurfaceButton(
            onClick = {
                val shuffled = tracks.shuffled()
                shuffled.firstOrNull()?.let { onPlayTrack(it, shuffled) }
            },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = LivelyPalette.CyanPrism, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Shuffle", color = LivelyPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
            shape = RoundedCornerShape(24.dp),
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
