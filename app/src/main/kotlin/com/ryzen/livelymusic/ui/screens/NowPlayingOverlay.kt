/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.screens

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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.ryzen.livelymusic.data.model.RepeatMode
import com.ryzen.livelymusic.data.model.SleepTimerOption
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.formatDurationMs
import com.ryzen.livelymusic.playback.PlayerUiState
import com.ryzen.livelymusic.ui.components.TrackArtworkThumb
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyPalette

@Composable
fun NowPlayingOverlay(
    playerState: PlayerUiState,
    likedIdSet: Set<String>,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onPlayFromQueue: (Track) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
) {
    val track = playerState.currentTrack ?: return
    val isLiked = track.id in likedIdSet
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Artwork, 1 = Lyrics, 2 = Queue
    var showSleepDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LivelyPalette.ObsidianBg),
    ) {
        if (track.artworkUrl.isNotBlank()) {
            AsyncImage(
                model = track.artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.42f,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xB3060913),
                            Color(0xCC060913),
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
            // Top bar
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
                        text = "NOW PLAYING • LIVELY MUSIC",
                        color = LivelyPalette.EmeraldGlow,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = buildString {
                            append("by ryzen")
                            if (playerState.streamBitrateKbps > 0) {
                                append(" • ${playerState.streamBitrateKbps} kbps")
                            }
                        },
                        color = LivelyPalette.TextSecondary,
                        fontSize = 11.sp,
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

            Spacer(modifier = Modifier.height(8.dp))

            // Mode switcher pill: Artwork / Lyrics / Queue
            LivelyGlassBox(shape = RoundedCornerShape(999.dp)) {
                Row(modifier = Modifier.padding(4.dp)) {
                    val modes = listOf(
                        Triple(0, "Artwork", Icons.Rounded.Album),
                        Triple(1, "Lyrics", Icons.Rounded.Lyrics),
                        Triple(2, "Queue (${playerState.queue.size})", Icons.Rounded.QueueMusic),
                    )
                    modes.forEach { (idx, title, icon) ->
                        val active = modeTab == idx
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) LivelyPalette.EmeraldGlow.copy(alpha = 0.22f) else Color.Transparent,
                                )
                                .clickable { modeTab = idx }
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

            Spacer(modifier = Modifier.height(14.dp))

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
                            shape = RoundedCornerShape(30.dp),
                            accentTint = LivelyPalette.CyanPrism,
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .height(310.dp),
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

            Spacer(modifier = Modifier.height(14.dp))

            // Title & quick actions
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
                IconButton(onClick = { onToggleLike(track) }) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) LivelyPalette.RoseAccent else LivelyPalette.TextPrimary,
                    )
                }
                IconButton(onClick = { onAddToPlaylist(track) }) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAdd,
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
                    onSeekTo((dragFraction * total).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = LivelyPalette.EmeraldGlow,
                    activeTrackColor = LivelyPalette.EmeraldGlow,
                    inactiveTrackColor = Color.White.copy(alpha = 0.18f),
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

            // Transport controls inside frosted glass capsule
            LivelyGlassBox(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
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
                            .clickable(onClick = onTogglePlayPause),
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
                shape = RoundedCornerShape(26.dp),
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
        shape = RoundedCornerShape(26.dp),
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
                            color = if (active) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary.copy(alpha = 0.72f),
                            fontSize = if (active) 19.sp else 15.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSeekTo(line.timeMs) }
                                .padding(vertical = 4.dp, horizontal = 6.dp),
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(18.dp),
                ) {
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
        shape = RoundedCornerShape(26.dp),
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (current) LivelyPalette.EmeraldGlow.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
                            )
                            .clickable { onPlayTrack(item) }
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
