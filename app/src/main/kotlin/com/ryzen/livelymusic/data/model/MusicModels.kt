/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class TrackSource {
    ONLINE,
    LOCAL,
}

@Serializable
enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

@Serializable
enum class AudioQualityPref(val label: String, val targetBitrateKbps: Int) {
    HIGH("Studio Ultra (Up to 320 kbps)", 320),
    HIGH_256("High Fidelity (Up to 256 kbps)", 256),
    BALANCED("Balanced (128 kbps)", 128),
    DATA_SAVER("Data Saver (64 kbps)", 64),
}

enum class SleepTimerOption(val label: String, val minutes: Int) {
    OFF("Off", 0),
    MIN_15("15 min", 15),
    MIN_30("30 min", 30),
    MIN_45("45 min", 45),
    MIN_60("60 min", 60),
}

enum class GlassIntensity(val label: String, val blurRadiusDp: Float, val tintAlpha: Float) {
    SUBTLE("Crystal Light", 16f, 0.36f),
    BALANCED("Frosted Glass", 24f, 0.48f),
    DEEP("Deep Velvet", 32f, 0.62f),
}

enum class SearchFilter(val label: String) {
    SONGS("Songs"),
    ALL_VIDEOS("Videos & Mixes"),
    LOCAL("On Device"),
}

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationMs: Long = 0L,
    val artworkUrl: String = "",
    val streamPageUrl: String = "",
    val localUri: String = "",
    val source: TrackSource = TrackSource.ONLINE,
)

data class LyricsLine(
    val timeMs: Long,
    val text: String,
)

data class LyricsResult(
    val syncedLines: List<LyricsLine> = emptyList(),
    val plainLyrics: String? = null,
    val trackTitle: String = "",
    val artistName: String = "",
)

data class HomeSection(
    val id: String,
    val title: String,
    val subtitle: String,
    val tracks: List<Track>,
)

@Serializable
data class UserPlaylist(
    val id: String,
    val name: String,
    val description: String = "",
    val trackIds: List<String> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class ResolvedAudio(
    val streamUrl: String,
    val mimeType: String,
    val bitrateKbps: Int,
    val relatedTracks: List<Track> = emptyList(),
)

fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
