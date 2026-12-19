/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * App created by ryzen.
 */
package com.ryzen.livelymusic.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ryzen.livelymusic.data.model.AudioQualityPref
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.ui.HomeUiState
import com.ryzen.livelymusic.ui.components.GlassTrackRow
import com.ryzen.livelymusic.ui.components.GlassTrackSquareCard
import com.ryzen.livelymusic.ui.components.LivelyScreenHeader
import com.ryzen.livelymusic.ui.components.TrackArtworkThumb
import com.ryzen.livelymusic.ui.components.TrackDownloadActionButton
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyGlassSurfaceButton
import com.ryzen.livelymusic.ui.theme.LivelyPalette
import com.ryzen.livelymusic.ui.theme.springBounceClick

@Composable
fun HomeScreen(
    homeState: HomeUiState,
    recentTracks: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    audioQuality: AudioQualityPref,
    likedIdSet: Set<String>,
    downloadedIdSet: Set<String>,
    downloadProgress: Map<String, Float>,
    bottomOverlayPadding: Dp,
    onRefresh: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onEnqueueNext: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenSearch: () -> Unit,
    onQuickMoodQuery: (String) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSpotifyImport: () -> Unit,
) {
    val heroTracks = buildList {
        addAll(recentTracks.take(2))
        homeState.sections.firstOrNull()?.tracks?.forEach { t ->
            if (none { it.id == t.id } && size < 5) add(t)
        }
    }

    val quickMoods = listOf(
        "Haryanvi Hits",
        "Punjabi Hits",
        "Masoom Sharma",
        "Karan Aujla",
        "Dhanda Nyoliwala",
        "Diljit Dosanjh",
        "Chill Lo-Fi",
        "Bass Boosted",
    )

    Column(modifier = Modifier.fillMaxSize()) {
        LivelyScreenHeader(
            title = "Home",
            subtitle = "${audioQuality.shortBadge} Locked",
            trailingContent = {
                Row {
                    IconButton(onClick = onOpenEqualizer) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Equalizer",
                            tint = LivelyPalette.EmeraldGlow,
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = LivelyPalette.TextPrimary,
                        )
                    }
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 6.dp,
                bottom = bottomOverlayPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Interactive action + mood bar
            item(key = "quick_actions") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        LivelyGlassBox(
                            shape = RoundedCornerShape(999.dp),
                            accentTint = LivelyPalette.EmeraldGlow,
                            modifier = Modifier.springBounceClick(onClick = onOpenSpotifyImport),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    tint = LivelyPalette.EmeraldGlow,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Import Playlist",
                                    color = LivelyPalette.EmeraldGlow,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    if (heroTracks.isNotEmpty()) {
                        item {
                            LivelyGlassBox(
                                shape = RoundedCornerShape(999.dp),
                                accentTint = LivelyPalette.CyanPrism,
                                modifier = Modifier.springBounceClick {
                                    val pool = homeState.sections.flatMap { it.tracks }.ifEmpty { heroTracks }.shuffled()
                                    pool.firstOrNull()?.let { onPlayTrack(it, pool) }
                                },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Rounded.Shuffle,
                                        contentDescription = null,
                                        tint = LivelyPalette.CyanPrism,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "Shuffle Mix",
                                        color = LivelyPalette.CyanPrism,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                    items(quickMoods) { mood ->
                        LivelyGlassBox(
                            shape = RoundedCornerShape(999.dp),
                            accentTint = LivelyPalette.VioletAura,
                            modifier = Modifier.springBounceClick { onQuickMoodQuery(mood) },
                        ) {
                            Text(
                                text = mood,
                                color = LivelyPalette.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Swipeable Interactive Featured Carousel
            if (heroTracks.isNotEmpty()) {
                item(key = "hero_pager") {
                    val pagerState = rememberPagerState(pageCount = { heroTracks.size })
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalPager(
                            state = pagerState,
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            val track = heroTracks[page]
                            val heroQueue = homeState.sections.firstOrNull()?.tracks ?: heroTracks
                            HeroGlassCard(
                                track = track,
                                isResume = page == 0 && recentTracks.isNotEmpty(),
                                isDownloaded = track.id in downloadedIdSet,
                                downloadProgress = downloadProgress[track.id],
                                onPlay = { onPlayTrack(track, heroQueue) },
                                onDownload = { onDownloadTrack(track) },
                                onOpenSearch = onOpenSearch,
                            )
                        }
                        if (heroTracks.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                repeat(heroTracks.size) { idx ->
                                    val active = idx == pagerState.currentPage
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .width(if (active) 18.dp else 6.dp)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) LivelyPalette.EmeraldGlow else Color.White.copy(alpha = 0.28f),
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (recentTracks.isNotEmpty()) {
                item(key = "recent_header") {
                    SectionHeader(
                        title = "Recently Played",
                        subtitle = "Cached for instant replay",
                    )
                }
                item(key = "recent_row") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentTracks.take(12), key = { "recent_${it.id}" }) { track ->
                            GlassTrackSquareCard(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying && track.id == currentTrackId,
                                isDownloaded = track.id in downloadedIdSet,
                                downloadProgress = downloadProgress[track.id],
                                onPlay = { onPlayTrack(track, recentTracks) },
                                onDownload = { onDownloadTrack(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onEnqueueNext = { onEnqueueNext(track) },
                            )
                        }
                    }
                }
            }

            if (homeState.isLoading && homeState.sections.isEmpty()) {
                item(key = "loading") {
                    LivelyGlassBox(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator(
                                color = LivelyPalette.EmeraldGlow,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Loading tracks…",
                                color = LivelyPalette.TextSecondary,
                                fontSize = 14.sp,
                            )
                        }
                    }
                }
            } else if (homeState.error != null && homeState.sections.isEmpty()) {
                item(key = "error") {
                    LivelyGlassBox(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        accentTint = LivelyPalette.RoseAccent,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = homeState.error,
                                color = LivelyPalette.TextPrimary,
                                fontSize = 14.sp,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LivelyGlassSurfaceButton(onClick = onRefresh) {
                                Text(
                                    text = "Retry",
                                    color = LivelyPalette.EmeraldGlow,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }
                }
            }

            homeState.sections.forEachIndexed { idx, section ->
                item(key = "sec_hdr_${section.id}") {
                    SectionHeader(title = section.title, subtitle = section.subtitle)
                }
                if (idx % 2 == 0) {
                    item(key = "sec_row_${section.id}") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(section.tracks, key = { "${section.id}_${it.id}" }) { track ->
                                GlassTrackSquareCard(
                                    track = track,
                                    isCurrent = track.id == currentTrackId,
                                    isPlaying = isPlaying && track.id == currentTrackId,
                                    isDownloaded = track.id in downloadedIdSet,
                                    downloadProgress = downloadProgress[track.id],
                                    onPlay = { onPlayTrack(track, section.tracks) },
                                    onDownload = { onDownloadTrack(track) },
                                    onAddToPlaylist = { onAddToPlaylist(track) },
                                    onEnqueueNext = { onEnqueueNext(track) },
                                )
                            }
                        }
                    }
                } else {
                    items(section.tracks.take(6), key = { "${section.id}_${it.id}" }) { track ->
                        GlassTrackRow(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying && track.id == currentTrackId,
                            isLiked = track.id in likedIdSet,
                            isDownloaded = track.id in downloadedIdSet,
                            downloadProgress = downloadProgress[track.id],
                            onPlay = { onPlayTrack(track, section.tracks) },
                            onToggleLike = { onToggleLike(track) },
                            onDownload = { onDownloadTrack(track) },
                            onEnqueueNext = { onEnqueueNext(track) },
                            onAddToPlaylist = { onAddToPlaylist(track) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroGlassCard(
    track: Track,
    isResume: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    LivelyGlassBox(
        modifier = Modifier
            .fillMaxWidth()
            .springBounceClick(onClick = onPlay),
        shape = RoundedCornerShape(28.dp),
        accentTint = LivelyPalette.EmeraldGlow,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            LivelyPalette.EmeraldGlow.copy(alpha = 0.14f),
                            LivelyPalette.CyanPrism.copy(alpha = 0.10f),
                            LivelyPalette.VioletAura.copy(alpha = 0.12f),
                        ),
                    ),
                )
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrackArtworkThumb(
                    artworkUrl = track.artworkUrl,
                    modifier = Modifier.size(92.dp),
                    shape = RoundedCornerShape(20.dp),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = LivelyPalette.EmeraldGlow,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isResume) "CONTINUE" else "FEATURED",
                            color = LivelyPalette.EmeraldGlow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.weight(1f),
                        )
                        TrackDownloadActionButton(
                            isOnlineTrack = true,
                            isDownloaded = isDownloaded,
                            downloadProgress = downloadProgress,
                            onDownloadClick = onDownload,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = track.title,
                        color = LivelyPalette.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        color = LivelyPalette.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(LivelyPalette.EmeraldGlow)
                                .springBounceClick(onClick = onPlay)
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color(0xFF03140E),
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Play Now",
                                    color = Color(0xFF03140E),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        LivelyGlassSurfaceButton(onClick = onOpenSearch) {
                            Text(
                                text = "Explore",
                                color = LivelyPalette.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = LivelyPalette.TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = subtitle,
            color = LivelyPalette.TextSecondary,
            fontSize = 12.sp,
        )
    }
}
