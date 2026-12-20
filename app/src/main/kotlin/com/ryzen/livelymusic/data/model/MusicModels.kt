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
enum class AudioQualityPref(
    val label: String,
    val shortBadge: String,
    val targetBitrateKbps: Int,
) {
    HIGH("320 kbps Ultra (Consistent)", "320k", 320),
    HIGH_256("256 kbps High (Consistent)", "256k", 256),
    BALANCED("128 kbps Standard (Consistent)", "128k", 128),
    DATA_SAVER("64 kbps Saver (Consistent)", "64k", 64),
}

@Serializable
enum class AppThemePreset(
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val tertiaryHex: Long,
    val backgroundHex: Long,
    val cardHex: Long,
) {
    LIQUID_EMERALD("Liquid Emerald", 0xFF10F5A8, 0xFF38BDF8, 0xFF8B5CF6, 0xFF060913, 0xFF0E1526),
    FROST_BLUE("Frost Blue", 0xFF5AC8FA, 0xFF0A84FF, 0xFF64D2FF, 0xFF050A14, 0xFF0F192B),
    RUBY_VELVET("Crimson Velvet", 0xFFFF375F, 0xFFFF6482, 0xFFBF5AF2, 0xFF11060C, 0xFF210E19),
    SOLAR_GOLD("Liquid Sunset", 0xFFFFD60A, 0xFFFF9F0A, 0xFFFF453A, 0xFF100B05, 0xFF20170C),
    CYBER_PRISM("Electric Violet", 0xFFBF5AF2, 0xFF5E5CE6, 0xFF32ADE6, 0xFF090614, 0xFF151029),
    MONOCHROME_GLASS("Obsidian Silver", 0xFFF2F2F7, 0xFFA1A1AA, 0xFF636366, 0xFF08090B, 0xFF16181D),
}

enum class SleepTimerOption(val label: String, val minutes: Int) {
    OFF("Off", 0),
    MIN_15("15 min", 15),
    MIN_30("30 min", 30),
    MIN_45("45 min", 45),
    MIN_60("60 min", 60),
    END_OF_TRACK("End of song", -1),
}

enum class PlaybackSpeedOption(val label: String, val speed: Float) {
    S_0_75("0.75x", 0.75f),
    S_1_0("1.0x", 1.0f),
    S_1_25("1.25x", 1.25f),
    S_1_5("1.5x", 1.5f),
    S_2_0("2.0x", 2.0f),
}

enum class CrossfadeOption(val label: String, val seconds: Int) {
    OFF("Off", 0),
    SEC_2("2s", 2),
    SEC_4("4s", 4),
    SEC_6("6s", 6),
    SEC_8("8s", 8),
    SEC_10("10s", 10),
}

enum class CacheSizeOption(val label: String, val sizeMb: Int) {
    MB_256("256 MB", 256),
    MB_512("512 MB", 512),
    GB_1("1 GB", 1024),
    GB_2("2 GB", 2048),
}

enum class GlassIntensity(val label: String, val blurRadiusDp: Float, val tintAlpha: Float) {
    SUBTLE("Crystal Light", 20f, 0.28f),
    BALANCED("Liquid Blur", 28f, 0.38f),
    DEEP("Deep Velvet", 36f, 0.52f),
}

enum class SearchFilter(val label: String) {
    SONGS("Songs"),
    ALL_VIDEOS("Videos & Mixes"),
    LOCAL("On Device"),
}

@Serializable
data class EqualizerConfig(
    val enabled: Boolean = false,
    val presetName: String = "Flat",
    val bandLevelsDb: List<Float> = emptyList(),
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
)

@Serializable
data class HomePersonalizationConfig(
    val enabled: Boolean = true,
    val showHaryanviCatalog: Boolean = true,
    val showPunjabiCatalog: Boolean = true,
    val showGlobalHits: Boolean = true,
)

@Serializable
data class PlayerPreferences(
    val blurUnfocusedLyrics: Boolean = true,
    val showStatsForNerds: Boolean = false,
    val driftingAmbientGradient: Boolean = true,
    val lyricsOffsetMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val skipSilence: Boolean = false,
    val loudnessNormalize: Boolean = false,
    val sleepFadeOut: Boolean = true,
    val noRepeatSession: Boolean = true,
    val showQueueHistory: Boolean = true,
    val swipeToPlayNext: Boolean = true,
    val autoPlaySimilar: Boolean = true,
    val autoCheckUpdates: Boolean = true,
)

data class ReplayStats(
    val totalPlays: Int = 0,
    val totalListenMs: Long = 0L,
    val uniqueTracksCount: Int = 0,
    val topArtists: List<Pair<String, Int>> = emptyList(),
    val topTracks: List<Pair<Track, Int>> = emptyList(),
)

@Serializable
data class DownloadedTrack(
    val track: Track,
    val filePath: String,
    val fileSizeBytes: Long,
    val bitrateKbps: Int,
    val mimeType: String = "audio/mp4",
    val downloadedAtMs: Long = System.currentTimeMillis(),
)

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
    val pinned: Boolean = false,
)

@Serializable
enum class AudioSourceId(val label: String, val subtitle: String, val shortTag: String) {
    HQ_PRIMARY("Primary 320 kbps Catalog", "High-bitrate AAC catalog & mirrors", "HQ-1"),
    HQ_ELECTRONIC("Electronic & Indie 320k", "Independent high-bitrate MP3 mirror", "HQ-2"),
    VIDEO_STREAM("Online Video Streams", "Adaptive stream extraction & fallbacks", "STREAM"),
    CUSTOM_SERVER("Shared Music Server", "HTTP / WebDAV folder without login", "SERVER"),
}

@Serializable
enum class LyricsSourceId(val label: String, val subtitle: String) {
    SYNCED_DB("Synced Lyrics Database", "Timestamped line-by-line & plain lyrics"),
    PUBLIC_MIRROR("Public Lyrics Mirror", "Plain-text fallback lyrics catalog"),
}

@Serializable
data class SourcesConfig(
    val audioOrder: List<AudioSourceId> = AudioSourceId.entries,
    val enabledAudioSources: Set<AudioSourceId> = setOf(
        AudioSourceId.HQ_PRIMARY,
        AudioSourceId.HQ_ELECTRONIC,
        AudioSourceId.VIDEO_STREAM,
    ),
    val matchToleranceSec: Int = 8,
    val lyricsOrder: List<LyricsSourceId> = LyricsSourceId.entries,
    val enabledLyricsSources: Set<LyricsSourceId> = LyricsSourceId.entries.toSet(),
    val customServerUrl: String = "",
    val customServerLabel: String = "Shared Music Server",
)

data class SourceTestResult(
    val sourceId: AudioSourceId,
    val ok: Boolean,
    val latencyMs: Long = 0L,
    val message: String = "",
)

data class ResolvedAudio(
    val streamUrl: String,
    val mimeType: String,
    val bitrateKbps: Int,
    val relatedTracks: List<Track> = emptyList(),
    val isFromCacheOrOffline: Boolean = false,
    val sourceTag: String = "",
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

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        "%.2f GB".format(mb / 1024.0)
    } else {
        "%.1f MB".format(mb)
    }
}
