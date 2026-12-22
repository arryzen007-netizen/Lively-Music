// Copyright (c) 2026 ryzen. All rights reserved.
// App created by ryzen.

import AVFoundation
import Foundation
import MediaPlayer

@MainActor
final class PlayerViewModel: ObservableObject {
    static let appVersion = "2.1.5"

    @Published var homeTracks: [Track] = []
    @Published var searchQuery: String = ""
    @Published var searchResults: [Track] = []
    @Published var isSearching: Bool = false

    @Published var currentTrack: Track?
    @Published var queue: [Track] = []
    @Published var queueHistory: [Track] = []
    @Published var currentIndex: Int = -1
    @Published var isPlaying: Bool = false
    @Published var positionMs: Int64 = 0
    @Published var durationMs: Int64 = 0
    @Published var shuffleEnabled: Bool = false
    @Published var repeatMode: RepeatMode = .off
    @Published var lyrics: LyricsResult?
    @Published var sleepOption: SleepTimerOption = .off
    @Published var sleepRemainingSec: Int = 0

    @Published var likedTracks: [Track] = []
    @Published var playlists: [UserPlaylist] = []
    @Published var prefs: PlayerPreferences = PlayerPreferences()
    @Published var theme: ThemePreset = .emerald
    @Published var updateInfo: UpdateInfo?
    @Published var updateAvailable: Bool = false
    @Published var replayStats: ReplayStats = ReplayStats()

    private let api = MusicAPIService()
    private var player: AVPlayer?
    private var timeObserver: Any?
    private var sleepTimer: Timer?
    private var sessionPlayedIds = Set<String>()
    private var trackPlayCounts: [String: Int] = [:]
    private var artistPlayCounts: [String: Int] = [:]
    private var knownTracks: [String: Track] = [:]
    private var totalListenMs: Int64 = 0

    init() {
        loadState()
        configureAudioSessionAndRemoteControls()
        Task {
            homeTracks = await api.searchTracks(query: "trending hits 2026", prefs: prefs)
            if prefs.autoCheckUpdates {
                await checkForUpdates()
            }
        }
    }

    func performSearch() {
        let q = searchQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return }
        isSearching = true
        Task {
            searchResults = await api.searchTracks(query: q, prefs: prefs)
            isSearching = false
        }
    }

    func playTrackFromSearch(_ track: Track) {
        playTrack(track, newQueue: [track])
        Task {
            let radio = await api.recommendByGenreAndVibe(seed: track, excludeIds: [track.id], prefs: prefs)
            if currentTrack?.id == track.id && !radio.isEmpty {
                queue = [track] + radio
                currentIndex = 0
            }
        }
    }

    func playTrack(_ track: Track, newQueue: [Track]? = nil) {
        if let prev = currentTrack, prev.id != track.id {
            queueHistory.insert(prev, at: 0)
            queueHistory = Array(queueHistory.prefix(25))
        }
        let targetQueue = newQueue ?? (queue.contains(track) ? queue : [track])
        queue = targetQueue
        currentIndex = targetQueue.firstIndex(of: track) ?? 0
        currentTrack = track
        knownTracks[track.id] = track
        trackPlayCounts[track.id, default: 0] += 1
        let primaryArtist = track.artist.components(separatedBy: ",").first?.trimmingCharacters(in: .whitespaces) ?? track.artist
        artistPlayCounts[primaryArtist, default: 0] += 1
        sessionPlayedIds.insert(track.id)
        rebuildReplayStats()
        saveState()

        guard let url = URL(string: track.streamUrl) else { return }
        let item = AVPlayerItem(url: url)
        if player == nil {
            player = AVPlayer(playerItem: item)
        } else {
            player?.replaceCurrentItem(with: item)
        }
        player?.volume = 1.0
        player?.rate = prefs.playbackSpeed
        player?.play()
        isPlaying = true
        durationMs = track.durationMs
        positionMs = 0
        attachTimeObserver()
        updateNowPlayingInfo()

        Task {
            lyrics = await api.fetchLyrics(for: track, fallbackEnabled: prefs.enableLyricsFallback)
        }
    }

    func togglePlayPause() {
        guard let player else { return }
        if isPlaying {
            player.pause()
            isPlaying = false
        } else {
            player.rate = prefs.playbackSpeed
            player.play()
            isPlaying = true
        }
        updateNowPlayingInfo()
    }

    func seekTo(ms: Int64) {
        let clamped = max(0, ms)
        player?.seek(to: CMTime(value: clamped, timescale: 1000))
        positionMs = clamped
        updateNowPlayingInfo()
    }

    func skipNext() {
        guard !queue.isEmpty else { return }
        if repeatMode == .one {
            seekTo(ms: 0)
            player?.play()
            return
        }
        let nextIdx: Int?
        if shuffleEnabled && queue.count > 1 {
            let candidates = queue.indices.filter { $0 != currentIndex && (!prefs.noRepeatSession || !sessionPlayedIds.contains(queue[$0].id)) }
            nextIdx = candidates.randomElement() ?? queue.indices.filter { $0 != currentIndex }.randomElement()
        } else if currentIndex + 1 < queue.count {
            nextIdx = currentIndex + 1
        } else if repeatMode == .all {
            nextIdx = 0
        } else {
            nextIdx = nil
        }
        if let idx = nextIdx {
            playTrack(queue[idx], newQueue: queue)
        } else if prefs.autoPlaySimilar, let seed = currentTrack {
            Task {
                let extra = await api.recommendByGenreAndVibe(seed: seed, excludeIds: sessionPlayedIds, prefs: prefs)
                if let first = extra.first {
                    playTrack(first, newQueue: queue + extra)
                }
            }
        }
    }

    func skipPrevious() {
        if positionMs > 3500 {
            seekTo(ms: 0)
            return
        }
        guard !queue.isEmpty else { return }
        let prevIdx = currentIndex - 1 >= 0 ? currentIndex - 1 : queue.count - 1
        playTrack(queue[prevIdx], newQueue: queue)
    }

    func toggleLike(_ track: Track) {
        if let idx = likedTracks.firstIndex(where: { $0.id == track.id }) {
            likedTracks.remove(at: idx)
        } else {
            likedTracks.insert(track, at: 0)
        }
        saveState()
    }

    func setSleepTimer(_ option: SleepTimerOption) {
        sleepTimer?.invalidate()
        sleepOption = option
        player?.volume = 1.0
        guard let sec = option.seconds, sec > 0 else {
            sleepRemainingSec = 0
            return
        }
        sleepRemainingSec = sec
        sleepTimer = Timer.scheduledTimer(withTimeInterval: 1.0, repeats: true) { [weak self] t in
            Task { @MainActor in
                guard let self else { t.invalidate(); return }
                self.sleepRemainingSec = max(0, self.sleepRemainingSec - 1)
                if self.prefs.sleepFadeOut && self.sleepRemainingSec <= 30 && self.sleepRemainingSec > 0 {
                    self.player?.volume = max(0.04, Float(self.sleepRemainingSec) / 30.0)
                }
                if self.sleepRemainingSec == 0 {
                    t.invalidate()
                    self.player?.pause()
                    self.player?.volume = 1.0
                    self.isPlaying = false
                    self.sleepOption = .off
                }
            }
        }
    }

    func checkForUpdates() async {
        guard let info = await api.checkLatestUpdate() else { return }
        updateInfo = info
        updateAvailable = info.version.compare(Self.appVersion, options: .numeric) == .orderedDescending
    }

    func saveState() {
        if let d = try? JSONEncoder().encode(prefs) { UserDefaults.standard.set(d, forKey: "lively_prefs") }
        if let d = try? JSONEncoder().encode(likedTracks) { UserDefaults.standard.set(d, forKey: "lively_liked") }
        if let d = try? JSONEncoder().encode(playlists) { UserDefaults.standard.set(d, forKey: "lively_playlists") }
    }

    private func loadState() {
        if let d = UserDefaults.standard.data(forKey: "lively_prefs"),
           let p = try? JSONDecoder().decode(PlayerPreferences.self, from: d) { prefs = p }
        if let d = UserDefaults.standard.data(forKey: "lively_liked"),
           let l = try? JSONDecoder().decode([Track].self, from: d) { likedTracks = l }
        if let d = UserDefaults.standard.data(forKey: "lively_playlists"),
           let pl = try? JSONDecoder().decode([UserPlaylist].self, from: d) { playlists = pl }
    }

    private func rebuildReplayStats() {
        let topA = artistPlayCounts.sorted { $0.value > $1.value }.prefix(8).map { ($0.key, $0.value) }
        let topT = trackPlayCounts.sorted { $0.value > $1.value }.compactMap { k, v in knownTracks[k].map { ($0, v) } }.prefix(12).map { $0 }
        replayStats = ReplayStats(
            totalPlays: trackPlayCounts.values.reduce(0, +),
            totalListenMs: totalListenMs,
            uniqueTracksCount: trackPlayCounts.count,
            topArtists: topA,
            topTracks: topT
        )
    }

    private func attachTimeObserver() {
        if let obs = timeObserver { player?.removeTimeObserver(obs) }
        timeObserver = player?.addPeriodicTimeObserver(forInterval: CMTime(seconds: 0.5, preferredTimescale: 600), queue: .main) { [weak self] time in
            guard let self else { return }
            let ms = Int64(time.seconds * 1000)
            if ms >= 0 { self.positionMs = ms }
            if let dur = self.player?.currentItem?.duration.seconds, dur.isFinite, dur > 0 {
                self.durationMs = Int64(dur * 1000)
            }
            if self.isPlaying { self.totalListenMs += 500 }
        }
    }

    private func configureAudioSessionAndRemoteControls() {
        #if os(iOS)
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .default)
        try? AVAudioSession.sharedInstance().setActive(true)
        #endif
        let rc = MPRemoteCommandCenter.shared()
        rc.playCommand.addTarget { [weak self] _ in Task { @MainActor in self?.togglePlayPause() }; return .success }
        rc.pauseCommand.addTarget { [weak self] _ in Task { @MainActor in self?.togglePlayPause() }; return .success }
        rc.nextTrackCommand.addTarget { [weak self] _ in Task { @MainActor in self?.skipNext() }; return .success }
        rc.previousTrackCommand.addTarget { [weak self] _ in Task { @MainActor in self?.skipPrevious() }; return .success }
    }

    private func updateNowPlayingInfo() {
        guard let t = currentTrack else { return }
        MPNowPlayingInfoCenter.default().nowPlayingInfo = [
            MPMediaItemPropertyTitle: t.title,
            MPMediaItemPropertyArtist: t.artist,
            MPMediaItemPropertyPlaybackDuration: Double(durationMs) / 1000.0,
            MPNowPlayingInfoPropertyElapsedPlaybackTime: Double(positionMs) / 1000.0,
            MPNowPlayingInfoPropertyPlaybackRate: isPlaying ? Double(prefs.playbackSpeed) : 0.0,
        ]
    }
}
