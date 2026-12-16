/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.ryzen.livelymusic.R
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.TrackSource
import com.ryzen.livelymusic.data.model.UserPlaylist
import com.ryzen.livelymusic.data.model.formatDurationMs
import com.ryzen.livelymusic.data.source.SpotifyImportProgress
import com.ryzen.livelymusic.playback.PlayerUiState
import com.ryzen.livelymusic.ui.AppDestination
import com.ryzen.livelymusic.ui.theme.LiquidEqualizerBars
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyPalette
import com.ryzen.livelymusic.ui.theme.appleBounceClick

@Composable
fun LivelyGlassTopBar(
    subtitle: String? = null,
    trailingContent: @Composable () -> Unit = {},
) {
    LivelyGlassBox(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        shape = RoundedCornerShape(28.dp),
        useContentLayerBlur = true,
        accentTint = LivelyPalette.EmeraldGlow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.lively_logo),
                contentDescription = stringResource(id = R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(id = R.string.app_name),
                        color = LivelyPalette.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(LivelyPalette.EmeraldGlow.copy(alpha = 0.18f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "by ${stringResource(id = R.string.author_name)}",
                            color = LivelyPalette.EmeraldGlow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = LivelyPalette.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            trailingContent()
        }
    }
}

@Composable
fun TrackArtworkThumb(
    artworkUrl: String,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        LivelyPalette.MidnightCard,
                        Color(0xFF1A2742),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = LivelyPalette.CyanPrism.copy(alpha = 0.65f),
            modifier = Modifier.size(24.dp),
        )
        if (artworkUrl.isNotBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun TrackDownloadActionButton(
    isOnlineTrack: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isOnlineTrack) return
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (!isDownloaded && downloadProgress == null) {
                    onDownloadClick()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        when {
            downloadProgress != null -> {
                CircularProgressIndicator(
                    progress = { downloadProgress },
                    color = LivelyPalette.EmeraldGlow,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(20.dp),
                )
            }
            isDownloaded -> {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Downloaded",
                    tint = LivelyPalette.EmeraldGlow,
                    modifier = Modifier.size(19.dp),
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Download offline",
                    tint = LivelyPalette.CyanPrism,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
fun GlassTrackSquareCard(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onEnqueueNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    LivelyGlassBox(
        modifier = modifier
            .width(160.dp)
            .appleBounceClick(onClick = onPlay),
        shape = RoundedCornerShape(24.dp),
        accentTint = if (isCurrent) LivelyPalette.EmeraldGlow else null,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box {
                TrackArtworkThumb(
                    artworkUrl = track.artworkUrl,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(138.dp),
                    shape = RoundedCornerShape(16.dp),
                )
                if (track.durationMs > 0L) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.68f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = formatDurationMs(track.durationMs),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                if (isDownloaded || downloadProgress != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.68f))
                            .padding(4.dp),
                    ) {
                        if (downloadProgress != null) {
                            CircularProgressIndicator(
                                progress = { downloadProgress },
                                color = LivelyPalette.EmeraldGlow,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Downloaded",
                                tint = LivelyPalette.EmeraldGlow,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCurrent) LivelyPalette.EmeraldGlow else Color.Black.copy(alpha = 0.72f),
                        )
                        .appleBounceClick(onClick = onPlay),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isCurrent) {
                        LiquidEqualizerBars(
                            isPlaying = isPlaying,
                            barCount = 3,
                            barWidth = 2.5.dp,
                            maxHeight = 14.dp,
                            color = Color(0xFF03140E),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = if (isCurrent) LivelyPalette.EmeraldGlow else LivelyPalette.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        color = LivelyPalette.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Options",
                            tint = LivelyPalette.TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    TrackOptionsDropdown(
                        expanded = menuExpanded,
                        onDismiss = { menuExpanded = false },
                        showDownload = track.source == TrackSource.ONLINE && !isDownloaded && downloadProgress == null,
                        onDownload = {
                            menuExpanded = false
                            onDownload()
                        },
                        onEnqueueNext = {
                            menuExpanded = false
                            onEnqueueNext()
                        },
                        onAddToPlaylist = {
                            menuExpanded = false
                            onAddToPlaylist()
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun GlassTrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onDownload: () -> Unit,
    onEnqueueNext: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    LivelyGlassBox(
        modifier = modifier
            .fillMaxWidth()
            .appleBounceClick(onClick = onPlay),
        shape = RoundedCornerShape(22.dp),
        accentTint = if (isCurrent) LivelyPalette.EmeraldGlow else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.Center) {
                TrackArtworkThumb(
                    artworkUrl = track.artworkUrl,
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(14.dp),
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        LiquidEqualizerBars(
                            isPlaying = isPlaying,
                            barCount = 4,
                            barWidth = 3.dp,
                            maxHeight = 20.dp,
                            color = LivelyPalette.EmeraldGlow,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = if (isCurrent) LivelyPalette.EmeraldGlow else LivelyPalette.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (track.source == TrackSource.LOCAL) {
                        SmallPillTag("LOCAL", LivelyPalette.CyanPrism)
                    } else if (isDownloaded) {
                        SmallPillTag("OFFLINE", LivelyPalette.EmeraldGlow)
                    }
                    Text(
                        text = buildString {
                            append(track.artist)
                            if (track.durationMs > 0L) {
                                append(" • ")
                                append(formatDurationMs(track.durationMs))
                            }
                        },
                        color = LivelyPalette.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TrackDownloadActionButton(
                isOnlineTrack = track.source == TrackSource.ONLINE,
                isDownloaded = isDownloaded,
                downloadProgress = downloadProgress,
                onDownloadClick = onDownload,
            )
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleLike()
                },
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (isLiked) LivelyPalette.RoseAccent else LivelyPalette.TextSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More",
                        tint = LivelyPalette.TextSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
                TrackOptionsDropdown(
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    showDownload = track.source == TrackSource.ONLINE && !isDownloaded && downloadProgress == null,
                    onDownload = {
                        menuExpanded = false
                        onDownload()
                    },
                    onEnqueueNext = {
                        menuExpanded = false
                        onEnqueueNext()
                    },
                    onAddToPlaylist = {
                        menuExpanded = false
                        onAddToPlaylist()
                    },
                    extraLabel = extraActionLabel,
                    onExtra = onExtraAction?.let { fn ->
                        {
                            menuExpanded = false
                            fn()
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SmallPillTag(label: String, color: Color) {
    Box(
        modifier = Modifier
            .padding(end = 6.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.20f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun TrackOptionsDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    showDownload: Boolean,
    onDownload: () -> Unit,
    onEnqueueNext: () -> Unit,
    onAddToPlaylist: () -> Unit,
    extraLabel: String? = null,
    onExtra: (() -> Unit)? = null,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(Color(0xFF121A2F)),
    ) {
        if (showDownload) {
            DropdownMenuItem(
                text = { Text("Download Offline", color = LivelyPalette.TextPrimary) },
                leadingIcon = {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = LivelyPalette.EmeraldGlow)
                },
                onClick = onDownload,
            )
        }
        DropdownMenuItem(
            text = { Text("Play Next in Queue", color = LivelyPalette.TextPrimary) },
            leadingIcon = {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = LivelyPalette.CyanPrism)
            },
            onClick = onEnqueueNext,
        )
        DropdownMenuItem(
            text = { Text("Add to Playlist", color = LivelyPalette.TextPrimary) },
            leadingIcon = {
                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = LivelyPalette.EmeraldGlow)
            },
            onClick = onAddToPlaylist,
        )
        if (!extraLabel.isNullOrBlank() && onExtra != null) {
            DropdownMenuItem(
                text = { Text(extraLabel, color = LivelyPalette.RoseAccent) },
                leadingIcon = {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = LivelyPalette.RoseAccent)
                },
                onClick = onExtra,
            )
        }
    }
}

@Composable
fun GlassMiniPlayer(
    playerState: PlayerUiState,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDownload: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playerState.currentTrack
    val haptic = LocalHapticFeedback.current
    AnimatedVisibility(
        visible = track != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        if (track != null) {
            val progress = if (playerState.durationMs > 0L) {
                (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

            LivelyGlassBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(track.id) {
                        var dragY = 0f
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragY < -36f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenPlayer()
                                }
                                dragY = 0f
                            },
                        ) { _, dy -> dragY += dy }
                    }
                    .pointerInput("horiz_${track.id}") {
                        var dragX = 0f
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                when {
                                    dragX < -65f -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNext()
                                    }
                                    dragX > 65f -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPrevious()
                                    }
                                }
                                dragX = 0f
                            },
                        ) { _, dx -> dragX += dx }
                    }
                    .appleBounceClick(onClick = onOpenPlayer),
                shape = RoundedCornerShape(26.dp),
                useContentLayerBlur = true,
                accentTint = LivelyPalette.CyanPrism,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            TrackArtworkThumb(
                                artworkUrl = track.artworkUrl,
                                modifier = Modifier.size(46.dp),
                                shape = RoundedCornerShape(14.dp),
                            )
                            if (playerState.isPlaying) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.Black.copy(alpha = 0.42f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    LiquidEqualizerBars(
                                        isPlaying = true,
                                        barCount = 3,
                                        barWidth = 3.dp,
                                        maxHeight = 16.dp,
                                        color = LivelyPalette.EmeraldGlow,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                color = LivelyPalette.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    playerState.isBuffering -> "Buffering stream…"
                                    playerState.streamBitrateKbps > 0 -> "${track.artist} • ${playerState.streamBitrateKbps} kbps"
                                    else -> track.artist
                                },
                                color = if (playerState.isBuffering) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TrackDownloadActionButton(
                            isOnlineTrack = track.source == TrackSource.ONLINE,
                            isDownloaded = isDownloaded,
                            downloadProgress = downloadProgress,
                            onDownloadClick = { onDownload(track) },
                        )
                        if (playerState.isBuffering) {
                            CircularProgressIndicator(
                                color = LivelyPalette.EmeraldGlow,
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .size(22.dp),
                            )
                        } else {
                            IconButton(
                                onClick = onTogglePlayPause,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play or Pause",
                                    tint = LivelyPalette.EmeraldGlow,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                tint = LivelyPalette.TextPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = LivelyPalette.EmeraldGlow,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                    )
                }
            }
        }
    }
}

/**
 * Apple iOS Liquid Glass Tab Pill Bar with animated sliding selection indicator.
 */
@Composable
fun GlassBottomNavBar(
    current: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val items = AppDestination.entries
    val selectedIndex = items.indexOf(current).coerceAtLeast(0)

    LivelyGlassBox(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        shape = RoundedCornerShape(32.dp),
        useContentLayerBlur = true,
        accentTint = LivelyPalette.VioletAura,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
        ) {
            val tabWidth = maxWidth / items.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "liquidTabPillOffset",
            )

            // Sliding Apple Liquid Glass pill indicator behind active item
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                LivelyPalette.EmeraldGlow.copy(alpha = 0.28f),
                                LivelyPalette.CyanPrism.copy(alpha = 0.14f),
                            ),
                        ),
                    ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { dest ->
                    val selected = dest == current
                    val icon = when (dest) {
                        AppDestination.HOME -> Icons.Rounded.Home
                        AppDestination.SEARCH -> Icons.Rounded.Search
                        AppDestination.LIBRARY -> Icons.Rounded.LibraryMusic
                        AppDestination.SETTINGS -> Icons.Rounded.Settings
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(dest)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = icon,
                                contentDescription = dest.label,
                                tint = if (selected) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = dest.label,
                                color = if (selected) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    track: Track,
    playlists: List<UserPlaylist>,
    onAddToPlaylist: (UserPlaylist) -> Unit,
    onCreateNewPlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        LivelyGlassBox(
            shape = RoundedCornerShape(28.dp),
            useContentLayerBlur = true,
            accentTint = LivelyPalette.EmeraldGlow,
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Add to Playlist",
                    color = LivelyPalette.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = track.title,
                    color = LivelyPalette.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text("New playlist name", color = LivelyPalette.TextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = LivelyPalette.TextPrimary,
                            unfocusedTextColor = LivelyPalette.TextPrimary,
                            focusedBorderColor = LivelyPalette.EmeraldGlow,
                            unfocusedBorderColor = LivelyPalette.BorderLight,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onCreateNewPlaylist(newName.trim())
                                newName = ""
                            }
                        },
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(LivelyPalette.EmeraldGlow.copy(alpha = 0.2f)),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Create", tint = LivelyPalette.EmeraldGlow)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                if (playlists.isEmpty()) {
                    Text(
                        text = "No playlists yet. Create one above!",
                        color = LivelyPalette.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((playlists.size * 54).coerceAtMost(220).dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        items(playlists, key = { it.id }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .clickable { onAddToPlaylist(pl) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    tint = LivelyPalette.CyanPrism,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = pl.name,
                                    color = LivelyPalette.TextPrimary,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${pl.trackIds.size}",
                                    color = LivelyPalette.TextSecondary,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = LivelyPalette.TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    onCreate: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        LivelyGlassBox(
            shape = RoundedCornerShape(28.dp),
            useContentLayerBlur = true,
            accentTint = LivelyPalette.CyanPrism,
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Create Playlist",
                    color = LivelyPalette.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = LivelyPalette.TextPrimary,
                        unfocusedTextColor = LivelyPalette.TextPrimary,
                        focusedBorderColor = LivelyPalette.EmeraldGlow,
                        unfocusedBorderColor = LivelyPalette.BorderLight,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = LivelyPalette.TextPrimary,
                        unfocusedTextColor = LivelyPalette.TextPrimary,
                        focusedBorderColor = LivelyPalette.CyanPrism,
                        unfocusedBorderColor = LivelyPalette.BorderLight,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = LivelyPalette.TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            if (name.isNotBlank()) onCreate(name.trim(), desc.trim())
                        },
                    ) {
                        Text("Create", color = LivelyPalette.EmeraldGlow, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ImportSpotifyPlaylistDialog(
    state: SpotifyImportProgress,
    onStartImport: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var urlText by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { if (!state.isRunning) onDismiss() }) {
        LivelyGlassBox(
            shape = RoundedCornerShape(28.dp),
            useContentLayerBlur = true,
            accentTint = LivelyPalette.EmeraldGlow,
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Import Spotify Playlist",
                    color = LivelyPalette.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Paste any public open.spotify.com playlist, album, or track URL (no login needed).",
                    color = LivelyPalette.TextSecondary,
                    fontSize = 12.sp,
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    enabled = !state.isRunning,
                    label = { Text("Spotify URL or URI") },
                    placeholder = { Text("https://open.spotify.com/playlist/...", color = LivelyPalette.TextMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = LivelyPalette.TextPrimary,
                        unfocusedTextColor = LivelyPalette.TextPrimary,
                        focusedBorderColor = LivelyPalette.EmeraldGlow,
                        unfocusedBorderColor = LivelyPalette.BorderLight,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (state.isRunning) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (state.totalCount > 0) {
                            "Matching \"${state.playlistTitle}\" (${state.completedCount}/${state.totalCount})…"
                        } else {
                            state.playlistTitle
                        },
                        color = LivelyPalette.EmeraldGlow,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.totalCount > 0) {
                        LinearProgressIndicator(
                            progress = { (state.completedCount.toFloat() / state.totalCount.toFloat()).coerceIn(0f, 1f) },
                            color = LivelyPalette.EmeraldGlow,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        LinearProgressIndicator(
                            color = LivelyPalette.EmeraldGlow,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else if (state.error != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = state.error,
                        color = LivelyPalette.RoseAccent,
                        fontSize = 12.sp,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = if (state.isRunning) "Cancel" else "Close",
                            color = LivelyPalette.TextSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        enabled = !state.isRunning && urlText.isNotBlank(),
                        onClick = { onStartImport(urlText.trim()) },
                    ) {
                        Text(
                            text = "Import",
                            color = if (!state.isRunning && urlText.isNotBlank()) {
                                LivelyPalette.EmeraldGlow
                            } else {
                                LivelyPalette.TextMuted
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
