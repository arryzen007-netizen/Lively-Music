/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ryzen.livelymusic.data.model.SearchFilter
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.ui.SearchUiState
import com.ryzen.livelymusic.ui.components.GlassTrackRow
import com.ryzen.livelymusic.ui.components.LivelyScreenHeader
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyPalette
import com.ryzen.livelymusic.ui.theme.springBounceClick

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    searchState: SearchUiState,
    searchHistory: List<String>,
    currentTrackId: String?,
    isPlaying: Boolean,
    likedIdSet: Set<String>,
    downloadedIdSet: Set<String>,
    downloadProgress: Map<String, Float>,
    bottomOverlayPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onClearHistory: () -> Unit,
    onRemoveHistoryItem: (String) -> Unit = {},
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onEnqueueNext: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
) {
    val moodTags = listOf(
        "Masoom Sharma",
        "Karan Aujla",
        "Dhanda Nyoliwala",
        "Diljit Dosanjh",
        "Haryanvi Hits",
        "Punjabi 320k",
        "Bollywood Hits",
        "Chill Lo-Fi",
    )

    Column(modifier = Modifier.fillMaxSize()) {
        LivelyScreenHeader(title = "Search", subtitle = "320 kbps & Local Catalog")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
        ) {
            LivelyGlassBox(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                useContentLayerBlur = true,
                accentTint = LivelyPalette.CyanPrism,
            ) {
                OutlinedTextField(
                    value = searchState.query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = "Search any song, artist, or mood…",
                            color = LivelyPalette.TextMuted,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = LivelyPalette.EmeraldGlow,
                        )
                    },
                    trailingIcon = {
                        if (searchState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    tint = LivelyPalette.TextSecondary,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(searchState.query) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = LivelyPalette.TextPrimary,
                        unfocusedTextColor = LivelyPalette.TextPrimary,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = LivelyPalette.EmeraldGlow,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SearchFilter.entries) { filter ->
                    val selected = filter == searchState.filter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (selected) LivelyPalette.EmeraldGlow else Color.White.copy(alpha = 0.08f),
                            )
                            .springBounceClick { onSelectFilter(filter) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = filter.label,
                            color = if (selected) Color(0xFF03140E) else LivelyPalette.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                searchState.isSearching -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = LivelyPalette.EmeraldGlow)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Searching music catalogs…",
                                color = LivelyPalette.TextSecondary,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }

                searchState.results.isNotEmpty() -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = bottomOverlayPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(searchState.results, key = { it.id }) { track ->
                            GlassTrackRow(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying && track.id == currentTrackId,
                                isLiked = track.id in likedIdSet,
                                isDownloaded = track.id in downloadedIdSet,
                                downloadProgress = downloadProgress[track.id],
                                onPlay = { onPlayTrack(track, searchState.results) },
                                onToggleLike = { onToggleLike(track) },
                                onDownload = { onDownloadTrack(track) },
                                onEnqueueNext = { onEnqueueNext(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                            )
                        }
                    }
                }

                searchState.hasSearched -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        LivelyGlassBox(shape = RoundedCornerShape(24.dp)) {
                            Text(
                                text = searchState.error ?: "No songs matched \"${searchState.query}\". Try another keyword.",
                                color = LivelyPalette.TextSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = bottomOverlayPadding),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (searchHistory.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Recent Searches",
                                        color = LivelyPalette.TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    TextButton(onClick = onClearHistory) {
                                        Text("Clear", color = LivelyPalette.TextSecondary, fontSize = 12.sp)
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    searchHistory.forEach { term ->
                                        LivelyGlassBox(
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.springBounceClick { onSubmitSearch(term) },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.History,
                                                    contentDescription = null,
                                                    tint = LivelyPalette.CyanPrism,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = term,
                                                    color = LivelyPalette.TextPrimary,
                                                    fontSize = 12.sp,
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove search history item",
                                                    tint = LivelyPalette.TextMuted,
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .springBounceClick { onRemoveHistoryItem(term) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Discover Vibes",
                                color = LivelyPalette.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                moodTags.forEach { tag ->
                                    LivelyGlassBox(
                                        shape = RoundedCornerShape(18.dp),
                                        accentTint = LivelyPalette.VioletAura,
                                        modifier = Modifier.springBounceClick { onSubmitSearch(tag) },
                                    ) {
                                        Text(
                                            text = tag,
                                            color = LivelyPalette.TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
