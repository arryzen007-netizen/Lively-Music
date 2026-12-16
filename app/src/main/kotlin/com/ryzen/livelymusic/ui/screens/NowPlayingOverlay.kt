/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import com.ryzen.livelymusic.data.model.AudioQualityPref
import com.ryzen.livelymusic.data.model.RepeatMode
import com.ryzen.livelymusic.data.model.SleepTimerOption
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.TrackSource
import com.ryzen.livelymusic.data.model.formatDurationMs
import com.ryzen.livelymusic.playback.PlayerUiState
import com.ryzen.livelymusic.ui.components.TrackArtworkThumb
import com.ryzen.livelymusic.ui.components.TrackDownloadActionButton
import com.ryzen.livelymusic.ui.theme.LiquidEqualizerBars
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyPalette
import com.ryzen.livelymusic.ui.theme.appleBounceClick

@Composable
fun NowPlayingOverlay(
    playerState: PlayerUiState,
    audioQuality: AudioQualityPref,
    likedIdSet: Set<String>,
    downloadedIdSet: Set<String>,
    downloadProgress: Map<String, Float>,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onPlayFromQueue: (Track) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    onOpenEqualizer: () -> Unit,
) {
    val track = playerState.currentTrack ?: return
    val haptic = LocalHapticFeedback.current
    val isLiked = track.id in likedIdSet
    val isDownloaded = track.id in downloadedIdSet
    val dlProgress = downloadProgress[track.id]
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Artwork, 1 = Lyrics, 2 = Queue
    var showSleepDialog by remember { mutableStateOf(false) }
    var showHeartBurst by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(750L)
            showHeartBurst = false
        }
    }

    // Apple Music style subtle scale-up while playing
    val artworkScale by animateFloatAsState(
        targetValue = if (playerState.isPlaying) 1.0f else 0.91f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "artPlayScale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LivelyPalette.ObsidianBg)
            .pointerInput(track.id) {
                var totalDrag = 0f
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (totalDrag > 95f) onDismiss()
                        totalDrag = 0f
                    },
                ) { _, dragAmount ->
                    totalDrag += dragAmount
                }
            },
    ) {
        if (track.artworkUrl.isNotBlank()) {
            AsyncImage(
                model = track.artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.45f,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xA6060913),
                            Color(0xC8060913),
                            Color(0xF2060913),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Apple drag handle
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.35f)),
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Top header bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize",
                        tint = LivelyPalette.TextPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "APP CREATED BY RYZEN",
                        color = LivelyPalette.EmeraldGlow,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = buildString {
                            if (playerState.streamBitrateKbps > 0) {
                                append("${playerState.streamBitrateKbps} kbps")
                            } else {
                                append(audioQuality.shortBadge)
                            }
                            if (playerState.isCachedOrOffline || isDownloaded) {
                                append(" • OFFLINE")
                            }
                        },
                        color = LivelyPalette.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
                IconButton(onClick = onOpenEqualizer) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = "Equalizer",
                        tint = LivelyPalette.EmeraldGlow,
                    )
                }
                IconButton(onClick = { showSleepDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = "Sleep Timer",
                        tint = if (playerState.sleepOption != SleepTimerOption.OFF) {
                            LivelyPalette.EmeraldGlow
                        } else {
                            LivelyPalette.TextPrimary
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Apple Liquid Glass mode pill: Artwork / Lyrics / Queue
            LivelyGlassBox(shape = RoundedCornerShape(999.dp)) {
                Row(modifier = Modifier.padding(4.dp)) {
                    val modes = listOf(
                        Triple(0, "Artwork", Icons.Rounded.Album),
                        Triple(1, "Lyrics", Icons.Rounded.Lyrics),
                        Triple(2, "Queue (${playerState.queue.size})", Icons.AutoMirrored.Rounded.QueueMusic),
                    )
                    modes.forEach { (idx, title, icon) ->
                        val active = modeTab == idx
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) LivelyPalette.EmeraldGlow.copy(alpha = 0.24f) else Color.Transparent,
                                )
                                .appleBounceClick { modeTab = idx }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = title,
                                color = if (active) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Center visual stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                when (modeTab) {
                    0 -> {
                        LivelyGlassBox(
                            shape = RoundedCornerShape(32.dp),
                            accentTint = LivelyPalette.CyanPrism,
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .height(308.dp)
                                .scale(artworkScale)
                                .pointerInput("artSwipe_${track.id}") {
                                    var dragX = 0f
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            when {
                                                dragX < -70f -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onNext()
                                                }
                                                dragX > 70f -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onPrevious()
                                                }
                                            }
                                            dragX = 0f
                                        },
                                    ) { _, dx -> dragX += dx }
                                }
                                .pointerInput("artTap_${track.id}") {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (!isLiked) onToggleLike(track)
                                            showHeartBurst = true
                                        },
                                        onTap = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTogglePlayPause()
                                        },
                                    )
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                            ) {
                                TrackArtworkThumb(
                                    artworkUrl = track.artworkUrl,
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(22.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(12.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black.copy(alpha = 0.62f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    LiquidEqualizerBars(
                                        isPlaying = playerState.isPlaying,
                                        barCount = 6,
                                        barWidth = 3.dp,
                                        maxHeight = 16.dp,
                                        color = LivelyPalette.EmeraldGlow,
                                    )
                                }
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showHeartBurst,
                                    enter = scaleIn() + fadeIn(),
                                    exit = scaleOut() + fadeOut(),
                                    modifier = Modifier.align(Alignment.Center),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = LivelyPalette.RoseAccent,
                                        modifier = Modifier.size(82.dp),
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        SyncedLyricsPanel(
                            playerState = playerState,
                            onSeekTo = onSeekTo,
                        )
                    }

                    else -> {
                        QueueListPanel(
                            queue = playerState.queue,
                            currentIndex = playerState.currentIndex,
                            onPlayTrack = onPlayFromQueue,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Title & quick actions (Like + Download + Add to Playlist)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = LivelyPalette.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        color = LivelyPalette.TextSecondary,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TrackDownloadActionButton(
                    isOnlineTrack = track.source == TrackSource.ONLINE,
                    isDownloaded = isDownloaded,
                    downloadProgress = dlProgress,
                    onDownloadClick = { onDownloadTrack(track) },
                )
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLike(track)
                    },
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) LivelyPalette.RoseAccent else LivelyPalette.TextPrimary,
                    )
                }
                IconButton(onClick = { onAddToPlaylist(track) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Add to playlist",
                        tint = LivelyPalette.CyanPrism,
                    )
                }
            }

            if (playerState.sleepOption != SleepTimerOption.OFF && playerState.sleepRemainingMs > 0L) {
                Text(
                    text = "Sleep timer: ${formatDurationMs(playerState.sleepRemainingMs)}",
                    color = LivelyPalette.EmeraldGlow,
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.Start),
                )
            }

            // Seek slider
            val total = playerState.durationMs.coerceAtLeast(1L)
            var dragging by remember(track.id) { mutableStateOf(false) }
            var dragFraction by remember(track.id) { mutableStateOf(0f) }
            val currentFraction = (playerState.positionMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)

            Slider(
                value = if (dragging) dragFraction else currentFraction,
                onValueChange = {
                    dragging = true
                    dragFraction = it
                },
                onValueChangeFinished = {
                    dragging = false
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSeekTo((dragFraction * total).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = LivelyPalette.EmeraldGlow,
                    activeTrackColor = LivelyPalette.EmeraldGlow,
                    inactiveTrackColor = Color.White.copy(alpha = 0.20f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDurationMs(if (dragging) (dragFraction * total).toLong() else playerState.positionMs),
                    color = LivelyPalette.TextSecondary,
                    fontSize = 11.sp,
                )
                Text(
                    text = formatDurationMs(playerState.durationMs),
                    color = LivelyPalette.TextSecondary,
                    fontSize = 11.sp,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Transport controls inside Apple Liquid Glass capsule
            LivelyGlassBox(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                accentTint = LivelyPalette.EmeraldGlow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playerState.shuffleEnabled) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                        )
                    }
                    IconButton(onClick = onPrevious) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = LivelyPalette.TextPrimary,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(LivelyPalette.EmeraldGlow, LivelyPalette.CyanPrism),
                                ),
                            )
                            .appleBounceClick(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (playerState.isBuffering) {
                            CircularProgressIndicator(
                                color = Color(0xFF03140E),
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(26.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color(0xFF03140E),
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }
                    IconButton(onClick = onNext) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = LivelyPalette.TextPrimary,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    IconButton(onClick = onCycleRepeat) {
                        Icon(
                            imageVector = if (playerState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (playerState.repeatMode != RepeatMode.OFF) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                        )
                    }
                }
            }
        }
    }

    if (showSleepDialog) {
        Dialog(onDismissRequest = { showSleepDialog = false }) {
            LivelyGlassBox(
                shape = RoundedCornerShape(28.dp),
                accentTint = LivelyPalette.CyanPrism,
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Sleep Timer",
                        color = LivelyPalette.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SleepTimerOption.entries.forEach { option ->
                        val active = option == playerState.sleepOption
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) LivelyPalette.EmeraldGlow.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                                )
                                .clickable {
                                    onSelectSleepTimer(option)
                                    showSleepDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                        ) {
                            Text(
                                text = option.label,
                                color = if (active) LivelyPalette.EmeraldGlow else LivelyPalette.TextPrimary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showSleepDialog = false }) {
                            Text("Close", color = LivelyPalette.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncedLyricsPanel(
    playerState: PlayerUiState,
    onSeekTo: (Long) -> Unit,
) {
    val lyrics = playerState.lyrics
    val listState = rememberLazyListState()

    val activeLineIndex = remember(lyrics, playerState.positionMs) {
        val synced = lyrics?.syncedLines.orEmpty()
        if (synced.isEmpty()) -1
        else synced.indexOfLast { it.timeMs <= playerState.positionMs }.coerceAtLeast(0)
    }

    LaunchedEffect(activeLineIndex) {
        if (activeLineIndex >= 2) {
            listState.animateScrollToItem((activeLineIndex - 2).coerceAtLeast(0))
        }
    }

    LivelyGlassBox(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(28.dp),
        accentTint = LivelyPalette.VioletAura,
    ) {
        when {
            playerState.isLoadingLyrics -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LivelyPalette.EmeraldGlow)
                }
            }

            lyrics == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No lyrics found for this track yet.",
                        color = LivelyPalette.TextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }

            lyrics.syncedLines.isNotEmpty() -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(lyrics.syncedLines) { idx, line ->
                        val active = idx == activeLineIndex
                        Text(
                            text = line.text,
                            color = if (active) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary.copy(alpha = 0.65f),
                            fontSize = if (active) 20.sp else 15.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .appleBounceClick { onSeekTo(line.timeMs) }
                                .padding(vertical = 4.dp, horizontal = 8.dp),
                        )
                    }
                }
            }

            else -> {
                LazyColumn(contentPadding = PaddingValues(18.dp)) {
                    item {
                        Text(
                            text = lyrics.plainLyrics.orEmpty(),
                            color = LivelyPalette.TextPrimary,
                            fontSize = 15.sp,
                            lineHeight = 24.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueListPanel(
    queue: List<Track>,
    currentIndex: Int,
    onPlayTrack: (Track) -> Unit,
) {
    LivelyGlassBox(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(28.dp),
        accentTint = LivelyPalette.CyanPrism,
    ) {
        if (queue.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Queue is empty", color = LivelyPalette.TextSecondary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(queue) { idx, item ->
                    val current = idx == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (current) LivelyPalette.EmeraldGlow.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
                            )
                            .appleBounceClick { onPlayTrack(item) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TrackArtworkThumb(
                            artworkUrl = item.artworkUrl,
                            modifier = Modifier.size(42.dp),
                            shape = RoundedCornerShape(10.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = if (current) LivelyPalette.EmeraldGlow else LivelyPalette.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.artist,
                                color = LivelyPalette.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
