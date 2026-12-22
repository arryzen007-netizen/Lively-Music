/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.ryzen.livelymusic.data.model.PlaybackSpeedOption
import com.ryzen.livelymusic.data.model.PlayerPreferences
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
import com.ryzen.livelymusic.ui.theme.springBounceClick

@Composable
fun NowPlayingOverlay(
    playerState: PlayerUiState,
    audioQuality: AudioQualityPref,
    playerPrefs: PlayerPreferences = PlayerPreferences(),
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
    onRemoveFromQueue: (Int) -> Unit = {},
    onMoveQueueItem: (Int, Int) -> Unit = { _, _ -> },
    onClearUpcomingQueue: () -> Unit = {},
    onStartRadio: (Track) -> Unit = {},
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    onUpdatePlayerPrefs: ((PlayerPreferences) -> PlayerPreferences) -> Unit = {},
    onOpenEqualizer: () -> Unit,
) {
    val track = playerState.currentTrack ?: return
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isLiked = track.id in likedIdSet
    val isDownloaded = track.id in downloadedIdSet
    val dlProgress = downloadProgress[track.id]
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Artwork, 1 = Lyrics, 2 = Queue
    var showSleepDialog by remember { mutableStateOf(false) }
    var showTrackInfoDialog by remember { mutableStateOf(false) }
    var showHeartBurst by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(750L)
            showHeartBurst = false
        }
    }

    // Subtle artwork scale-up while playing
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
            // Drag handle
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
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showTrackInfoDialog = true }
                        .padding(vertical = 2.dp),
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
                            if (playerPrefs.showStatsForNerds) {
                                val codec = playerState.streamMimeType.substringAfter("/").uppercase()
                                if (codec.isNotBlank()) append(" • $codec")
                                if (playerState.streamSourceTag.isNotBlank()) append(" • ${playerState.streamSourceTag}")
                                if (playerPrefs.playbackSpeed != 1.0f) append(" • ${playerPrefs.playbackSpeed}x")
                                if (playerPrefs.skipSilence) append(" • SKIP-SIL")
                            }
                            if (playerState.isCachedOrOffline || isDownloaded) {
                                append(" • OFFLINE")
                            } else if (playerPrefs.showStatsForNerds) {
                                append(" • STREAM")
                            }
                        },
                        color = LivelyPalette.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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

            // Glass mode pill: Artwork / Lyrics / Queue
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
                                .springBounceClick { modeTab = idx }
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
                        Box(contentAlignment = Alignment.Center) {
                            if (playerPrefs.driftingAmbientGradient && playerState.isPlaying) {
                                Box(
                                    modifier = Modifier
                                        .size(316.dp)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    LivelyPalette.EmeraldGlow.copy(alpha = 0.24f),
                                                    LivelyPalette.CyanPrism.copy(alpha = 0.12f),
                                                    Color.Transparent,
                                                ),
                                            ),
                                            shape = CircleShape,
                                        ),
                                )
                            }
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
                    }

                    1 -> {
                        SyncedLyricsPanel(
                            playerState = playerState,
                            blurUnfocused = playerPrefs.blurUnfocusedLyrics,
                            lyricsOffsetMs = playerPrefs.lyricsOffsetMs,
                            onChangeOffsetMs = { nextOffset ->
                                onUpdatePlayerPrefs { it.copy(lyricsOffsetMs = nextOffset.coerceIn(-10_000L, 10_000L)) }
                            },
                            onShareLyrics = { snippet ->
                                val shareText = "\"$snippet\"\n\n— ${track.title} by ${track.artist}\n(Lively Music)"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Lyrics"))
                            },
                            onSeekTo = onSeekTo,
                        )
                    }

                    else -> {
                        QueueListPanel(
                            queue = playerState.queue,
                            queueHistory = if (playerPrefs.showQueueHistory) playerState.queueHistory else emptyList(),
                            currentIndex = playerState.currentIndex,
                            onPlayTrack = onPlayFromQueue,
                            onRemoveAt = onRemoveFromQueue,
                            onMoveUp = { idx ->
                                if (idx > playerState.currentIndex + 1) {
                                    onMoveQueueItem(idx, idx - 1)
                                }
                            },
                            onClearUpcoming = onClearUpcomingQueue,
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
                if (track.source == TrackSource.ONLINE) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStartRadio(track)
                        },
                        enabled = !playerState.isLoadingRadio,
                    ) {
                        if (playerState.isLoadingRadio) {
                            CircularProgressIndicator(
                                color = LivelyPalette.VioletAura,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Radio,
                                contentDescription = "Start radio",
                                tint = LivelyPalette.VioletAura,
                            )
                        }
                    }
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
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDurationMs(if (dragging) (dragFraction * total).toLong() else playerState.positionMs),
                    color = LivelyPalette.TextSecondary,
                    fontSize = 11.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onSeekTo((playerState.positionMs - 10_000L).coerceAtLeast(0L)) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Back 10s", tint = LivelyPalette.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { onSeekTo((playerState.positionMs + 10_000L).coerceAtMost(total)) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = LivelyPalette.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = formatDurationMs(playerState.durationMs),
                    color = LivelyPalette.TextSecondary,
                    fontSize = 11.sp,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Transport controls inside glass capsule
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
                            .springBounceClick(onClick = onTogglePlayPause),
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

    if (showTrackInfoDialog) {
        val genreLabel = remember(track.id) {
            com.ryzen.livelymusic.data.source.OnlineMusicSource.inferLocalGenre(track) ?: "General"
        }
        Dialog(onDismissRequest = { showTrackInfoDialog = false }) {
            LivelyGlassBox(
                shape = RoundedCornerShape(28.dp),
                accentTint = LivelyPalette.EmeraldGlow,
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Track & Audio Info", color = LivelyPalette.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(track.title, color = LivelyPalette.EmeraldGlow, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(track.artist, color = LivelyPalette.TextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    val rows = listOfNotNull(
                        track.album.takeIf { it.isNotBlank() }?.let { "Album" to it },
                        "Genre" to genreLabel,
                        "Quality" to (if (playerState.streamBitrateKbps > 0) "${playerState.streamBitrateKbps} kbps" else audioQuality.label),
                        playerState.streamMimeType.substringAfter("/").uppercase().takeIf { it.isNotBlank() }?.let { "Codec" to it },
                        "Duration" to formatDurationMs(playerState.durationMs.coerceAtLeast(track.durationMs)),
                        "Source" to (if (playerState.isCachedOrOffline || isDownloaded) "Offline App Storage" else playerState.streamSourceTag.ifBlank { track.source.name }),
                    )
                    rows.forEach { (k, v) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(k, color = LivelyPalette.TextMuted, fontSize = 12.sp)
                            Text(v, color = LivelyPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            val shareText = "${track.title} — ${track.artist}\n(${genreLabel}, ${if (playerState.streamBitrateKbps > 0) "${playerState.streamBitrateKbps} kbps" else audioQuality.shortBadge}) • Lively Music"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Track Info"))
                        }) {
                            Text("Share", color = LivelyPalette.CyanPrism)
                        }
                        if (track.source == TrackSource.ONLINE) {
                            TextButton(onClick = {
                                showTrackInfoDialog = false
                                onStartRadio(track)
                            }) {
                                Text("Radio", color = LivelyPalette.EmeraldGlow)
                            }
                        }
                        TextButton(onClick = { showTrackInfoDialog = false }) {
                            Text("Close", color = LivelyPalette.TextSecondary)
                        }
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
                        text = "Sleep Timer & Speed",
                        color = LivelyPalette.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Playback Speed", color = LivelyPalette.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlaybackSpeedOption.entries.forEach { sp ->
                            val selected = playerPrefs.playbackSpeed == sp.speed
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) LivelyPalette.CyanPrism.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f))
                                    .clickable { onUpdatePlayerPrefs { it.copy(playbackSpeed = sp.speed) } }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = sp.label,
                                    color = if (selected) LivelyPalette.CyanPrism else LivelyPalette.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fade out before pausing", color = LivelyPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Gradually lowers volume over last 30s", color = LivelyPalette.TextSecondary, fontSize = 10.sp)
                        }
                        Switch(
                            checked = playerPrefs.sleepFadeOut,
                            onCheckedChange = { checked -> onUpdatePlayerPrefs { it.copy(sleepFadeOut = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF03140E), checkedTrackColor = LivelyPalette.EmeraldGlow),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SleepTimerOption.entries.forEach { option ->
                        val active = option == playerState.sleepOption
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) LivelyPalette.EmeraldGlow.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                                )
                                .clickable {
                                    onSelectSleepTimer(option)
                                    showSleepDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = option.label,
                                color = if (active) LivelyPalette.EmeraldGlow else LivelyPalette.TextPrimary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 13.sp,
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
    blurUnfocused: Boolean,
    lyricsOffsetMs: Long,
    onChangeOffsetMs: (Long) -> Unit,
    onShareLyrics: (String) -> Unit,
    onSeekTo: (Long) -> Unit,
) {
    val lyrics = playerState.lyrics
    val listState = rememberLazyListState()
    val adjustedPosMs = (playerState.positionMs + lyricsOffsetMs).coerceAtLeast(0L)

    val activeLineIndex = remember(lyrics, adjustedPosMs) {
        val synced = lyrics?.syncedLines.orEmpty()
        if (synced.isEmpty()) -1
        else synced.indexOfLast { it.timeMs <= adjustedPosMs }.coerceAtLeast(0)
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
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact lyrics toolbar: timing offset + share lyrics
            if (lyrics != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { onChangeOffsetMs(lyricsOffsetMs - 500L) },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Delay lyrics", tint = LivelyPalette.TextSecondary, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = if (lyricsOffsetMs == 0L) "Sync 0.0s" else "Sync %+.1fs".format(lyricsOffsetMs / 1000f),
                        color = if (lyricsOffsetMs != 0L) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onChangeOffsetMs(0L) }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    IconButton(
                        onClick = { onChangeOffsetMs(lyricsOffsetMs + 500L) },
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Advance lyrics", tint = LivelyPalette.TextSecondary, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(LivelyPalette.EmeraldGlow.copy(alpha = 0.16f))
                            .clickable {
                                val snippet = if (lyrics.syncedLines.isNotEmpty() && activeLineIndex >= 0) {
                                    val start = (activeLineIndex - 1).coerceAtLeast(0)
                                    val end = (activeLineIndex + 2).coerceAtMost(lyrics.syncedLines.lastIndex)
                                    lyrics.syncedLines.slice(start..end).joinToString("\n") { it.text }
                                } else {
                                    lyrics.plainLyrics.orEmpty().lines().take(4).joinToString("\n")
                                }
                                if (snippet.isNotBlank()) onShareLyrics(snippet)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share lyrics", tint = LivelyPalette.EmeraldGlow, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share", color = LivelyPalette.EmeraldGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(lyrics.syncedLines) { idx, line ->
                                val active = idx == activeLineIndex
                                val distance = kotlin.math.abs(idx - activeLineIndex)
                                val lineAlpha = when {
                                    active -> 1f
                                    distance == 1 -> 0.72f
                                    distance == 2 -> 0.48f
                                    else -> 0.30f
                                }
                                val blurModifier = if (blurUnfocused && !active && activeLineIndex >= 0) {
                                    Modifier.blur(if (distance == 1) 1.2.dp else 2.6.dp)
                                } else {
                                    Modifier
                                }
                                Text(
                                    text = line.text,
                                    color = if (active) LivelyPalette.EmeraldGlow else LivelyPalette.TextPrimary,
                                    fontSize = if (active) 21.sp else 16.sp,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .springBounceClick { onSeekTo((line.timeMs - lyricsOffsetMs).coerceAtLeast(0L)) }
                                        .then(blurModifier)
                                        .alpha(lineAlpha)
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
    }
}

@Composable
private fun QueueListPanel(
    queue: List<Track>,
    queueHistory: List<Track>,
    currentIndex: Int,
    onPlayTrack: (Track) -> Unit,
    onRemoveAt: (Int) -> Unit,
    onMoveUp: (Int) -> Unit,
    onClearUpcoming: () -> Unit,
) {
    LivelyGlassBox(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(28.dp),
        accentTint = LivelyPalette.CyanPrism,
    ) {
        if (queue.isEmpty() && queueHistory.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Queue is empty", color = LivelyPalette.TextSecondary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (queueHistory.isNotEmpty()) {
                    item {
                        Text(
                            text = "PREVIOUSLY PLAYED (${queueHistory.size})",
                            color = LivelyPalette.TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    itemsIndexed(queueHistory) { _, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.03f))
                                .springBounceClick { onPlayTrack(item) }
                                .alpha(0.75f)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrackArtworkThumb(
                                artworkUrl = item.artworkUrl,
                                modifier = Modifier.size(36.dp),
                                shape = RoundedCornerShape(9.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, color = LivelyPalette.TextPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.artist, color = LivelyPalette.TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val upcoming = if (currentIndex in queue.indices && currentIndex + 1 < queue.size) {
                            queue.subList(currentIndex + 1, queue.size)
                        } else emptyList()
                        val upcomingMs = upcoming.sumOf { it.durationMs.coerceAtLeast(0L) }
                        Text(
                            text = buildString {
                                append("UP NEXT (${upcoming.size})")
                                if (upcomingMs > 0L) append(" • ${formatDurationMs(upcomingMs)}")
                            },
                            color = LivelyPalette.EmeraldGlow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.weight(1f),
                        )
                        if (queue.size > 1) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable(onClick = onClearUpcoming)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = LivelyPalette.RoseAccent, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear", color = LivelyPalette.RoseAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                itemsIndexed(queue) { idx, item ->
                    val current = idx == currentIndex
                    val isUpcoming = idx > currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (current) LivelyPalette.EmeraldGlow.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
                            )
                            .springBounceClick { onPlayTrack(item) }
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
                        if (isUpcoming && idx > currentIndex + 1) {
                            IconButton(onClick = { onMoveUp(idx) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = LivelyPalette.CyanPrism, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (!current) {
                            IconButton(onClick = { onRemoveAt(idx) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = LivelyPalette.TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
