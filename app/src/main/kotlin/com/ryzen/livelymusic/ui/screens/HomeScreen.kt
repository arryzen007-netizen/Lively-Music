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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.ui.HomeUiState
import com.ryzen.livelymusic.ui.components.GlassTrackRow
import com.ryzen.livelymusic.ui.components.GlassTrackSquareCard
import com.ryzen.livelymusic.ui.components.LivelyGlassTopBar
import com.ryzen.livelymusic.ui.components.TrackArtworkThumb
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyGlassSurfaceButton
import com.ryzen.livelymusic.ui.theme.LivelyPalette

@Composable
fun HomeScreen(
    homeState: HomeUiState,
    recentTracks: List<Track>,
    currentTrackId: String?,
    likedIdSet: Set<String>,
    bottomOverlayPadding: Dp,
    onRefresh: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onEnqueueNext: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenSearch: () -> Unit,
) {
    val featuredTrack = recentTracks.firstOrNull()
        ?: homeState.sections.firstOrNull()?.tracks?.firstOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        LivelyGlassTopBar(
            subtitle = "Glassmorphism Audio • Streaming & Local",
            trailingContent = {
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = LivelyPalette.TextPrimary,
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 8.dp,
                bottom = bottomOverlayPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (featuredTrack != null) {
                item(key = "hero") {
                    val heroQueue = recentTracks.ifEmpty {
                        homeState.sections.firstOrNull()?.tracks ?: listOf(featuredTrack)
                    }
                    HeroGlassCard(
                        track = featuredTrack,
                        isResume = recentTracks.isNotEmpty(),
                        onPlay = { onPlayTrack(featuredTrack, heroQueue) },
                        onOpenSearch = onOpenSearch,
                    )
                }
            }

            if (recentTracks.isNotEmpty()) {
                item(key = "recent_header") {
                    SectionHeader(
                        title = "Recently Played",
                        subtitle = "Jump right back into your flow",
                    )
                }
                item(key = "recent_row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(recentTracks.take(12), key = { "recent_${it.id}" }) { track ->
                            GlassTrackSquareCard(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                onPlay = { onPlayTrack(track, recentTracks) },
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
                        shape = RoundedCornerShape(22.dp),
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
                                text = "Tuning Lively Music live streams…",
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
                        shape = RoundedCornerShape(22.dp),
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
                                    text = "Retry Feed",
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
                                    onPlay = { onPlayTrack(track, section.tracks) },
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
                            isLiked = track.id in likedIdSet,
                            onPlay = { onPlayTrack(track, section.tracks) },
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

@Composable
private fun HeroGlassCard(
    track: Track,
    isResume: Boolean,
    onPlay: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    LivelyGlassBox(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(26.dp),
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
                    modifier = Modifier.size(90.dp),
                    shape = RoundedCornerShape(18.dp),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = LivelyPalette.EmeraldGlow,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isResume) "CONTINUE LISTENING" else "FEATURED IN LIVELY MUSIC",
                            color = LivelyPalette.EmeraldGlow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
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
                                .clickable(onClick = onPlay)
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
