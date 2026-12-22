// Copyright (c) 2026 ryzen. All rights reserved.
// App created by ryzen.

import Foundation

enum TrackSource: String, Codable {
    case online
    case local
}

enum RepeatMode: String, Codable, CaseIterable {
    case off
    case all
    case one

    var next: RepeatMode {
        switch self {
        case .off: return .all
        case .all: return .one
        case .one: return .off
        }
    }

    var systemImage: String {
        switch self {
        case .off: return "repeat"
        case .all: return "repeat"
        case .one: return "repeat.1"
        }
    }
}

enum LibrarySortMode: String, Codable, CaseIterable, Identifiable {
    case recent = "Recent"
    case title = "Title"
    case artist = "Artist"
    case length = "Length"

    var id: String { rawValue }
}

enum AudioQualityPref: String, Codable, CaseIterable, Identifiable {
    case ultra320 = "320 kbps Ultra"
    case high256 = "256 kbps High"
    case balanced128 = "128 kbps Standard"
    case saver64 = "64 kbps Saver"

    var id: String { rawValue }
    var targetBitrate: Int {
        switch self {
        case .ultra320: return 320
        case .high256: return 256
        case .balanced128: return 128
        case .saver64: return 64
        }
    }
    var shortBadge: String { "\(targetBitrate)k" }
}

enum ThemePreset: String, Codable, CaseIterable, Identifiable {
    case emerald = "Emerald Glow"
    case frostBlue = "Frost Blue"
    case crimsonVelvet = "Crimson Velvet"
    case sunset = "Sunset Gold"
    case electricViolet = "Electric Violet"
    case obsidianSilver = "Obsidian Silver"

    var id: String { rawValue }
}

enum SleepTimerOption: String, CaseIterable, Identifiable {
    case off = "Off"
    case min15 = "15 min"
    case min30 = "30 min"
    case min45 = "45 min"
    case min60 = "60 min"
    case endOfTrack = "End of song"

    var id: String { rawValue }
    var seconds: Int? {
        switch self {
        case .off: return nil
        case .min15: return 15 * 60
        case .min30: return 30 * 60
        case .min45: return 45 * 60
        case .min60: return 60 * 60
        case .endOfTrack: return -1
        }
    }
}

struct Track: Identifiable, Codable, Hashable {
    let id: String
    let title: String
    let artist: String
    var album: String = ""
    var durationMs: Int64 = 0
    var artworkUrl: String = ""
    var streamUrl: String = ""
    var streamPageUrl: String = ""
    var source: TrackSource = .online
    var sourceTag: String = "Primary 320k"
}

struct LyricsLine: Identifiable, Hashable {
    var id: Int64 { timeMs }
    let timeMs: Int64
    let text: String
}

struct LyricsResult {
    var syncedLines: [LyricsLine] = []
    var plainLyrics: String?
}

struct UserPlaylist: Identifiable, Codable, Hashable {
    let id: String
    var name: String
    var description: String = ""
    var trackIds: [String] = []
    var pinned: Bool = false
    var createdAtMs: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
}

struct PlayerPreferences: Codable {
    var blurUnfocusedLyrics: Bool = true
    var showStatsForNerds: Bool = false
    var driftingGradient: Bool = true
    var lyricsOffsetMs: Int64 = 0
    var playbackSpeed: Float = 1.0
    var crossfadeSeconds: Int = 0
    var sleepFadeOut: Bool = true
    var noRepeatSession: Bool = true
    var showQueueHistory: Bool = true
    var autoPlaySimilar: Bool = true
    var autoCheckUpdates: Bool = true
    var matchToleranceSec: Int = 8
    var enablePrimaryCatalog: Bool = true
    var enableElectronicMirror: Bool = true
    var enableLyricsFallback: Bool = true
    var qualityPref: AudioQualityPref = .ultra320
    var customServerUrl: String = ""
    var volumePercent: Int = 100
    var isMuted: Bool = false
}

struct SourceTestResult: Identifiable {
    let id: String
    let name: String
    let ok: Bool
    let latencyMs: Int
    let detail: String
}

struct ReplayStats {
    var totalPlays: Int = 0
    var totalListenMs: Int64 = 0
    var uniqueTracksCount: Int = 0
    var topGenres: [(String, Int)] = []
    var topArtists: [(String, Int)] = []
    var topTracks: [(Track, Int)] = []
}

struct UpdateInfo {
    let version: String
    let title: String
    let releaseNotes: String
    let htmlUrl: String
}

func formatDurationMs(_ ms: Int64) -> String {
    guard ms > 0 else { return "0:00" }
    let totalSec = ms / 1000
    let hours = totalSec / 3600
    let mins = (totalSec % 3600) / 60
    let secs = totalSec % 60
    if hours > 0 {
        return String(format: "%d:%02d:%02d", hours, mins, secs)
    }
    return String(format: "%d:%02d", mins, secs)
}

func decodeHtmlEntities(_ raw: String) -> String {
    raw
        .replacingOccurrences(of: "&amp;", with: "&")
        .replacingOccurrences(of: "&quot;", with: "\"")
        .replacingOccurrences(of: "&#039;", with: "'")
        .replacingOccurrences(of: "&apos;", with: "'")
        .replacingOccurrences(of: "&lt;", with: "<")
        .replacingOccurrences(of: "&gt;", with: ">")
}
