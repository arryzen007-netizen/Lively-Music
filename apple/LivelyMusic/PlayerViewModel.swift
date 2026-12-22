// Copyright (c) 2026 ryzen. All rights reserved.
// App created by ryzen.

import AVFoundation
import Foundation
import MediaPlayer

@MainActor
final class PlayerViewModel: ObservableObject {
    static let appVersion = "2.2.1"

    @Published var homeTracks: [Track] = []
    @Published var recommendedTracks: [Track] = []
    @Published var homeGenreLabel: String = "Trending Hits"
    @Published var searchQuery: String = ""
    @Published var searchHistory: [String] = []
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
    @Published var statusToast: String?

    @Published var likedTracks: [Track] = []
    @Published var playlists: [UserPlaylist] = []
    @Published var prefs: PlayerPreferences = PlayerPreferences()
    @Published var theme: ThemePreset = .emerald
    @Published var updateInfo: UpdateInfo?
    @Published var updateAvailable: Bool = false
    @Published var isCheckingUpdates: Bool = false
    @Published var updateMessage: String = ""
    @Published var sourceTestResults: [SourceTestResult] = []
    @Published var isTestingSources: Bool = false
    @Published var replayStats: ReplayStats = ReplayStats()

    var remainingQueueDurationMs: Int64 {
        guard currentIndex >= 0, currentIndex + 1 < queue.count else { return 0 }
        return queue[(currentIndex + 1)...].reduce(0) { $0 + max(0, $1.durationMs) }
    }

    var upNextTracks: [Track] {
        guard currentIndex >= 0, currentIndex + 1 < queue.count else { return [] }
        return Array(queue[(currentIndex + 1)...])
    }

    private let api = MusicAPIService()
    private var player: AVPlayer?
    private var timeObserver: Any?
    private var endObserver: NSObjectProtocol?
    private var sleepTimer: Timer?
    private var toastTask: Task<Void, Never>?
    private var sessionPlayedIds = Set<String>()
    private var trackPlayCounts: [String: Int] = [:]
    private var artistPlayCounts: [String: Int] = [:]
    private var genrePlayCounts: [String: Int] = [:]
    private var knownTracks: [String: Track] = [:]
    private var totalListenMs: Int64 = 0

    init() {
        loadState()
        rebuildReplayStats()
        configureAudioSessionAndRemoteControls()
        Task {
            await refreshHome()
            if prefs.autoCheckUpdates {
                await checkForUpdates()
            }
        }
    }

    deinit {
        if let endObserver { NotificationCenter.default.removeObserver(endObserver) }
        sleepTimer?.invalidate()
    }

    func refreshHome() async {
        let topGenre = genrePlayCounts.max(by: { $0.value < $1.value })?.key
        homeTracks = await api.searchTracks(query: "latest hits 2026", prefs: prefs)
        if let topGenre {
            homeGenreLabel = "Top Genre: \(topGenre)"
            recommendedTracks = await api.recommendByGenre(genre: topGenre, excludeIds: Set(homeTracks.map(\.id)), prefs: prefs)
        } else {
            homeGenreLabel = "Fresh Picks"
            recommendedTracks = await api.searchTracks(query: "chill lofi pop", prefs: prefs)
        }
    }

    func performSearch(explicitQuery: String? = nil) {
        let q = (explicitQuery ?? searchQuery).trimmingCharacters(in: .whitespacesAndNewlines)
        guard !q.isEmpty else { return }
        searchQuery = q
        addSearchHistory(q)
        isSearching = true
        Task {
            searchResults = await api.searchTracks(query: q, prefs: prefs)
            isSearching = false
        }
    }

    func addSearchHistory(_ query: String) {
        let clean = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }
        searchHistory.removeAll { $0.caseInsensitiveCompare(clean) == .orderedSame }
        searchHistory.insert(clean, at: 0)
        searchHistory = Array(searchHistory.prefix(12))
        saveState()
    }

    func removeSearchHistoryItem(_ query: String) {
        searchHistory.removeAll { $0 == query }
        saveState()
    }

    func clearSearchHistory() {
        searchHistory.removeAll()
        saveState()
    }

    func playTrackFromSearch(_ track: Track) {
        playTrack(track, newQueue: [track])
        showToast("Starting \(GenreEngine.inferGenre(for: track)) radio…")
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
        let genre = GenreEngine.inferGenre(for: track)
        genrePlayCounts[genre, default: 0] += 1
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
        registerEndObserver(for: item)
        applyEffectiveVolume()
        player?.rate = prefs.playbackSpeed
        player?.play()
        isPlaying = true
        durationMs = track.durationMs
        positionMs = 0
        lyrics = nil
        attachTimeObserver()
        updateNowPlayingInfo()

        Task {
            let loaded = await api.fetchLyrics(for: track, prefs: prefs)
            if currentTrack?.id == track.id {
                lyrics = loaded
            }
        }
    }

    func enqueueNext(_ track: Track) {
        knownTracks[track.id] = track
        if queue.isEmpty || currentTrack == nil {
            playTrack(track, newQueue: [track])
            return
        }
        queue.removeAll { $0.id == track.id && $0.id != currentTrack?.id }
        let insertIdx = min(currentIndex + 1, queue.count)
        queue.insert(track, at: insertIdx)
        showToast("Queued next: \(track.title)")
    }

    func removeFromQueue(trackId: String) {
        guard let idx = queue.firstIndex(where: { $0.id == trackId }) else { return }
        if idx == currentIndex { return }
        queue.remove(at: idx)
        if idx < currentIndex { currentIndex -= 1 }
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
        let maxMs = durationMs > 0 ? durationMs : max(0, ms)
        let clamped = min(max(0, ms), maxMs)
        player?.seek(to: CMTime(value: clamped, timescale: 1000))
        positionMs = clamped
        updateNowPlayingInfo()
    }

    func setVolumePercent(_ percent: Int) {
        prefs.volumePercent = min(max(percent, 0), 100)
        if prefs.volumePercent > 0 && prefs.isMuted { prefs.isMuted = false }
        applyEffectiveVolume()
        saveState()
    }

    func adjustVolume(by delta: Int) {
        setVolumePercent(prefs.volumePercent + delta)
    }

    func toggleMute() {
        prefs.isMuted.toggle()
        applyEffectiveVolume()
        saveState()
    }

    func setPlaybackSpeed(_ speed: Float) {
        prefs.playbackSpeed = min(max(speed, 0.5), 2.0)
        if isPlaying { player?.rate = prefs.playbackSpeed }
        updateNowPlayingInfo()
        saveState()
    }

    func toggleShuffle() {
        shuffleEnabled.toggle()
        showToast(shuffleEnabled ? "Shuffle on" : "Shuffle off")
    }

    func cycleRepeatMode() {
        repeatMode = repeatMode.next
        switch repeatMode {
        case .off: showToast("Repeat off")
        case .all: showToast("Repeat all")
        case .one: showToast("Repeat one")
        }
    }

    func skipNext() {
        guard !queue.isEmpty else { return }
        if repeatMode == .one {
            seekTo(ms: 0)
            player?.rate = prefs.playbackSpeed
            player?.play()
            isPlaying = true
            return
        }
        advanceQueue()
    }

    private func advanceQueue() {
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
        } else {
            isPlaying = false
            updateNowPlayingInfo()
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
        knownTracks[track.id] = track
        if let idx = likedTracks.firstIndex(where: { $0.id == track.id }) {
            likedTracks.remove(at: idx)
            showToast("Removed from Liked")
        } else {
            likedTracks.insert(track, at: 0)
            showToast("Saved to Liked")
        }
        saveState()
    }

    // MARK: - Playlists

    func createPlaylist(name: String, description: String = "") {
        let clean = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }
        let pl = UserPlaylist(id: UUID().uuidString, name: clean, description: description)
        playlists.insert(pl, at: 0)
        saveState()
        showToast("Created \"\(clean)\"")
    }

    func renamePlaylist(id: String, newName: String) {
        let clean = newName.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty, let idx = playlists.firstIndex(where: { $0.id == id }) else { return }
        playlists[idx].name = clean
        saveState()
    }

    func deletePlaylist(id: String) {
        playlists.removeAll { $0.id == id }
        saveState()
    }

    func togglePinPlaylist(id: String) {
        guard let idx = playlists.firstIndex(where: { $0.id == id }) else { return }
        playlists[idx].pinned.toggle()
        playlists.sort { a, b in
            if a.pinned != b.pinned { return a.pinned && !b.pinned }
            return a.createdAtMs > b.createdAtMs
        }
        saveState()
    }

    func addTrack(_ track: Track, toPlaylist playlistId: String) {
        knownTracks[track.id] = track
        guard let idx = playlists.firstIndex(where: { $0.id == playlistId }) else { return }
        if !playlists[idx].trackIds.contains(track.id) {
            playlists[idx].trackIds.append(track.id)
            saveState()
            showToast("Added to \(playlists[idx].name)")
        }
    }

    func removeTrack(trackId: String, fromPlaylist playlistId: String) {
        guard let idx = playlists.firstIndex(where: { $0.id == playlistId }) else { return }
        playlists[idx].trackIds.removeAll { $0 == trackId }
        saveState()
    }

    func resolvePlaylistTracks(_ playlist: UserPlaylist) -> [Track] {
        playlist.trackIds.compactMap { id in
            knownTracks[id] ?? likedTracks.first(where: { $0.id == id })
        }
    }

    // MARK: - Sleep Timer

    func setSleepTimer(_ option: SleepTimerOption) {
        sleepTimer?.invalidate()
        sleepOption = option
        applyEffectiveVolume()
        guard let sec = option.seconds else {
            sleepRemainingSec = 0
            showToast("Sleep timer off")
            return
        }
        if sec == -1 {
            sleepRemainingSec = 0
            showToast("Sleep after this song")
            return
        }
        sleepRemainingSec = sec
        showToast("Sleep timer: \(option.rawValue)")
        sleepTimer = Timer.scheduledTimer(withTimeInterval: 1.0, repeats: true) { [weak self] t in
            Task { @MainActor in
                guard let self else { t.invalidate(); return }
                self.sleepRemainingSec = max(0, self.sleepRemainingSec - 1)
                self.applyEffectiveVolume()
                if self.sleepRemainingSec == 0 {
                    t.invalidate()
                    self.player?.pause()
                    self.isPlaying = false
                    self.sleepOption = .off
                    self.applyEffectiveVolume()
                    self.updateNowPlayingInfo()
                }
            }
        }
    }

    // MARK: - Sources & Updates

    func testSources() async {
        isTestingSources = true
        sourceTestResults = await api.pingSources(prefs: prefs)
        isTestingSources = false
    }

    func checkForUpdates() async {
        isCheckingUpdates = true
        defer { isCheckingUpdates = false }
        guard let info = await api.checkLatestUpdate() else {
            updateMessage = "Could not check updates right now."
            return
        }
        updateInfo = info
        updateAvailable = info.version.compare(Self.appVersion, options: .numeric) == .orderedDescending
        updateMessage = updateAvailable ? "Update available: v\(info.version)" : "You are on the latest version (v\(Self.appVersion))."
    }

    // MARK: - Persistence

    func saveState() {
        let defaults = UserDefaults.standard
        if let d = try? JSONEncoder().encode(prefs) { defaults.set(d, forKey: "lively_prefs") }
        if let d = try? JSONEncoder().encode(theme) { defaults.set(d, forKey: "lively_theme") }
        if let d = try? JSONEncoder().encode(likedTracks) { defaults.set(d, forKey: "lively_liked") }
        if let d = try? JSONEncoder().encode(playlists) { defaults.set(d, forKey: "lively_playlists") }
        if let d = try? JSONEncoder().encode(searchHistory) { defaults.set(d, forKey: "lively_search_history") }
        if let d = try? JSONEncoder().encode(knownTracks) { defaults.set(d, forKey: "lively_known_tracks") }
        if let d = try? JSONEncoder().encode(trackPlayCounts) { defaults.set(d, forKey: "lively_track_counts") }
        if let d = try? JSONEncoder().encode(artistPlayCounts) { defaults.set(d, forKey: "lively_artist_counts") }
        if let d = try? JSONEncoder().encode(genrePlayCounts) { defaults.set(d, forKey: "lively_genre_counts") }
        defaults.set(totalListenMs, forKey: "lively_total_listen_ms")
    }

    private func loadState() {
        let defaults = UserDefaults.standard
        if let d = defaults.data(forKey: "lively_prefs"),
           let p = try? JSONDecoder().decode(PlayerPreferences.self, from: d) { prefs = p }
        if let d = defaults.data(forKey: "lively_theme"),
           let t = try? JSONDecoder().decode(ThemePreset.self, from: d) { theme = t }
        if let d = defaults.data(forKey: "lively_liked"),
           let l = try? JSONDecoder().decode([Track].self, from: d) {
            likedTracks = l
            l.forEach { knownTracks[$0.id] = $0 }
        }
        if let d = defaults.data(forKey: "lively_playlists"),
           let pl = try? JSONDecoder().decode([UserPlaylist].self, from: d) { playlists = pl }
        if let d = defaults.data(forKey: "lively_search_history"),
           let sh = try? JSONDecoder().decode([String].self, from: d) { searchHistory = sh }
        if let d = defaults.data(forKey: "lively_known_tracks"),
           let kt = try? JSONDecoder().decode([String: Track].self, from: d) {
            for (k, v) in kt { knownTracks[k] = v }
        }
        if let d = defaults.data(forKey: "lively_track_counts"),
           let tc = try? JSONDecoder().decode([String: Int].self, from: d) { trackPlayCounts = tc }
        if let d = defaults.data(forKey: "lively_artist_counts"),
           let ac = try? JSONDecoder().decode([String: Int].self, from: d) { artistPlayCounts = ac }
        if let d = defaults.data(forKey: "lively_genre_counts"),
           let gc = try? JSONDecoder().decode([String: Int].self, from: d) { genrePlayCounts = gc }
        totalListenMs = Int64(defaults.integer(forKey: "lively_total_listen_ms"))
    }

    private func rebuildReplayStats() {
        let topG = genrePlayCounts.sorted { $0.value > $1.value }.prefix(6).map { ($0.key, $0.value) }
        let topA = artistPlayCounts.sorted { $0.value > $1.value }.prefix(8).map { ($0.key, $0.value) }
        let topT = trackPlayCounts.sorted { $0.value > $1.value }.compactMap { k, v in knownTracks[k].map { ($0, v) } }.prefix(12).map { $0 }
        replayStats = ReplayStats(
            totalPlays: trackPlayCounts.values.reduce(0, +),
            totalListenMs: totalListenMs,
            uniqueTracksCount: trackPlayCounts.count,
            topGenres: topG,
            topArtists: topA,
            topTracks: topT
        )
    }

    private func showToast(_ text: String) {
        statusToast = text
        toastTask?.cancel()
        toastTask = Task {
            try? await Task.sleep(nanoseconds: 2_200_000_000)
            if !Task.isCancelled { statusToast = nil }
        }
    }

    private func applyEffectiveVolume() {
        let base: Float = prefs.isMuted ? 0.0 : Float(prefs.volumePercent) / 100.0
        var fadeFactor: Float = 1.0
        if prefs.sleepFadeOut && sleepOption != .off && sleepOption != .endOfTrack && sleepRemainingSec > 0 && sleepRemainingSec <= 30 {
            fadeFactor = max(0.04, Float(sleepRemainingSec) / 30.0)
        }
        player?.volume = base * fadeFactor
    }

    private func registerEndObserver(for item: AVPlayerItem) {
        if let endObserver { NotificationCenter.default.removeObserver(endObserver) }
        endObserver = NotificationCenter.default.addObserver(
            forName: .AVPlayerItemDidPlayToEndTime,
            object: item,
            queue: .main
        ) { [weak self] _ in
            Task { @MainActor in
                guard let self else { return }
                if self.sleepOption == .endOfTrack {
                    self.sleepOption = .off
                    self.isPlaying = false
                    self.updateNowPlayingInfo()
                    self.showToast("Paused (End of song sleep timer)")
                    return
                }
                if self.repeatMode == .one {
                    self.seekTo(ms: 0)
                    self.player?.rate = self.prefs.playbackSpeed
                    self.player?.play()
                } else {
                    self.advanceQueue()
                }
            }
        }
    }

    private func attachTimeObserver() {
        if let obs = timeObserver { player?.removeTimeObserver(obs) }
        timeObserver = player?.addPeriodicTimeObserver(forInterval: CMTime(seconds: 0.5, preferredTimescale: 600), queue: .main) { [weak self] time in
            Task { @MainActor in
                guard let self else { return }
                let ms = Int64(time.seconds * 1000)
                if ms >= 0 { self.positionMs = ms }
                if let dur = self.player?.currentItem?.duration.seconds, dur.isFinite, dur > 0 {
                    self.durationMs = Int64(dur * 1000)
                }
                if self.isPlaying { self.totalListenMs += 500 }
            }
        }
    }

    private func configureAudioSessionAndRemoteControls() {
        #if os(iOS)
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .default)
        try? AVAudioSession.sharedInstance().setActive(true)
        #endif
        let rc = MPRemoteCommandCenter.shared()
        rc.playCommand.addTarget { [weak self] _ in
            Task { @MainActor in if self?.isPlaying == false { self?.togglePlayPause() } }
            return .success
        }
        rc.pauseCommand.addTarget { [weak self] _ in
            Task { @MainActor in if self?.isPlaying == true { self?.togglePlayPause() } }
            return .success
        }
        rc.togglePlayPauseCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.togglePlayPause() }
            return .success
        }
        rc.nextTrackCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.skipNext() }
            return .success
        }
        rc.previousTrackCommand.addTarget { [weak self] _ in
            Task { @MainActor in self?.skipPrevious() }
            return .success
        }
        rc.changePlaybackPositionCommand.addTarget { [weak self] event in
            guard let posEvent = event as? MPChangePlaybackPositionCommandEvent else { return .commandFailed }
            let ms = Int64(posEvent.positionTime * 1000)
            Task { @MainActor in self?.seekTo(ms: ms) }
            return .success
        }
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
