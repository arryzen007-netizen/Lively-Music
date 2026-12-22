// Copyright (c) 2026 ryzen. All rights reserved.
// App created by ryzen.

import SwiftUI

extension ThemePreset {
    var accent: Color {
        switch self {
        case .emerald: return Color(red: 0.16, green: 0.89, blue: 0.65)
        case .frostBlue: return Color(red: 0.31, green: 0.72, blue: 1.0)
        case .crimsonVelvet: return Color(red: 0.96, green: 0.30, blue: 0.44)
        case .sunset: return Color(red: 1.0, green: 0.72, blue: 0.28)
        case .electricViolet: return Color(red: 0.68, green: 0.45, blue: 1.0)
        case .obsidianSilver: return Color(red: 0.82, green: 0.86, blue: 0.90)
        }
    }
}

struct RootView: View {
    @EnvironmentObject var vm: PlayerViewModel
    @State private var showPlayer = false
    @State private var playlistTargetTrack: Track?
    @State private var showCreatePlaylist = false
    @State private var newPlaylistName = ""

    var body: some View {
        ZStack(alignment: .bottom) {
            LinearGradient(
                colors: [
                    Color(red: 0.04, green: 0.06, blue: 0.09),
                    vm.theme.accent.opacity(vm.prefs.driftingGradient ? 0.16 : 0.05),
                    Color(red: 0.02, green: 0.03, blue: 0.05),
                ],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            .ignoresSafeArea()

            TabView {
                HomeTabView(onAddToPlaylist: { playlistTargetTrack = $0 })
                    .tabItem { Label("Home", systemImage: "house.fill") }
                SearchTabView(onAddToPlaylist: { playlistTargetTrack = $0 })
                    .tabItem { Label("Search", systemImage: "magnifyingglass") }
                LibraryTabView(
                    onCreatePlaylist: { showCreatePlaylist = true },
                    onAddToPlaylist: { playlistTargetTrack = $0 }
                )
                .tabItem { Label("Library", systemImage: "music.note.list") }
                SettingsTabView()
                    .tabItem { Label("Settings", systemImage: "gearshape.fill") }
            }
            .tint(vm.theme.accent)

            VStack(spacing: 8) {
                if let toast = vm.statusToast {
                    Text(toast)
                        .font(.caption.bold())
                        .padding(.horizontal, 14)
                        .padding(.vertical, 8)
                        .background(.ultraThinMaterial, in: Capsule())
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                }
                if let track = vm.currentTrack {
                    MiniPlayerBar(track: track)
                        .padding(.horizontal, 12)
                        .onTapGesture { showPlayer = true }
                }
            }
            .padding(.bottom, miniBarBottomPadding)
            .animation(.easeInOut(duration: 0.2), value: vm.statusToast)
        }
        .preferredColorScheme(.dark)
        .sheet(isPresented: $showPlayer) {
            NowPlayingSheet(onAddToPlaylist: { playlistTargetTrack = $0 })
                .environmentObject(vm)
        }
        .sheet(item: $playlistTargetTrack) { track in
            AddToPlaylistSheet(track: track, onCreateNew: {
                playlistTargetTrack = nil
                showCreatePlaylist = true
            })
            .environmentObject(vm)
        }
        .alert("New Playlist", isPresented: $showCreatePlaylist) {
            TextField("Playlist name", text: $newPlaylistName)
            Button("Create") {
                vm.createPlaylist(name: newPlaylistName)
                newPlaylistName = ""
            }
            Button("Cancel", role: .cancel) { newPlaylistName = "" }
        }
    }

    private var miniBarBottomPadding: CGFloat {
        #if os(iOS)
        return 54
        #else
        return 14
        #endif
    }
}

struct ArtworkView: View {
    let urlString: String
    let size: CGFloat
    var cornerRadius: CGFloat = 10

    var body: some View {
        AsyncImage(url: URL(string: urlString)) { phase in
            switch phase {
            case .success(let image):
                image.resizable().scaledToFill()
            default:
                ZStack {
                    Color.white.opacity(0.08)
                    Image(systemName: "music.note")
                        .font(.system(size: size * 0.36))
                        .foregroundStyle(.secondary)
                }
            }
        }
        .frame(width: size, height: size)
        .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
    }
}

struct HomeTabView: View {
    @EnvironmentObject var vm: PlayerViewModel
    let onAddToPlaylist: (Track) -> Void
    private let moodChips = ["Haryanvi", "Punjabi", "Bollywood", "Lo-Fi", "Pop", "Electronic"]

    var body: some View {
        NavigationStack {
            List {
                Section("Quick Genres") {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(moodChips, id: \.self) { mood in
                                Button {
                                    vm.performSearch(explicitQuery: "\(mood) hits")
                                } label: {
                                    Text(mood)
                                        .font(.caption.bold())
                                        .padding(.horizontal, 12)
                                        .padding(.vertical, 7)
                                        .background(vm.theme.accent.opacity(0.18), in: Capsule())
                                        .foregroundStyle(vm.theme.accent)
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        .padding(.vertical, 2)
                    }
                }

                if !vm.recommendedTracks.isEmpty {
                    Section(vm.homeGenreLabel) {
                        ForEach(vm.recommendedTracks) { track in
                            TrackRowView(track: track, onTap: {
                                vm.playTrack(track, newQueue: vm.recommendedTracks)
                            }, onAddToPlaylist: { onAddToPlaylist(track) })
                        }
                    }
                }

                Section("Trending Now") {
                    if vm.homeTracks.isEmpty {
                        ProgressView("Loading catalog…")
                    } else {
                        ForEach(vm.homeTracks) { track in
                            TrackRowView(track: track, onTap: {
                                vm.playTrack(track, newQueue: vm.homeTracks)
                            }, onAddToPlaylist: { onAddToPlaylist(track) })
                        }
                    }
                }
            }
            .refreshable { await vm.refreshHome() }
            .navigationTitle("Home")
        }
    }
}

struct SearchTabView: View {
    @EnvironmentObject var vm: PlayerViewModel
    let onAddToPlaylist: (Track) -> Void
    private let vibeTags = ["Masoom Sharma", "Karan Aujla", "Diljit Dosanjh", "Bollywood Hits", "Chill Lo-Fi", "Punjabi 320k"]

    var body: some View {
        NavigationStack {
            List {
                if vm.isSearching {
                    ProgressView("Searching catalogs…")
                } else if !vm.searchResults.isEmpty {
                    Section("Results (Tap to start genre radio)") {
                        ForEach(vm.searchResults) { track in
                            TrackRowView(track: track, onTap: {
                                vm.playTrackFromSearch(track)
                            }, onAddToPlaylist: { onAddToPlaylist(track) })
                        }
                    }
                } else {
                    if !vm.searchHistory.isEmpty {
                        Section {
                            ForEach(vm.searchHistory, id: \.self) { term in
                                HStack {
                                    Button {
                                        vm.performSearch(explicitQuery: term)
                                    } label: {
                                        Label(term, systemImage: "clock.arrow.circlepath")
                                            .foregroundStyle(.primary)
                                    }
                                    .buttonStyle(.plain)
                                    Spacer()
                                    Button {
                                        vm.removeSearchHistoryItem(term)
                                    } label: {
                                        Image(systemName: "xmark.circle.fill")
                                            .foregroundStyle(.secondary)
                                    }
                                    .buttonStyle(.plain)
                                    .accessibilityLabel("Remove \(term)")
                                }
                            }
                        } header: {
                            HStack {
                                Text("Recent Searches")
                                Spacer()
                                Button("Clear") { vm.clearSearchHistory() }
                                    .font(.caption)
                            }
                        }
                    }
                    Section("Discover Vibes") {
                        ForEach(vibeTags, id: \.self) { tag in
                            Button {
                                vm.performSearch(explicitQuery: tag)
                            } label: {
                                Label(tag, systemImage: "sparkles")
                                    .foregroundStyle(vm.theme.accent)
                            }
                        }
                    }
                }
            }
            .searchable(text: $vm.searchQuery, prompt: "Songs, artists, moods…")
            .onSubmit(of: .search) { vm.performSearch() }
            .navigationTitle("Search")
        }
    }
}

struct LibraryTabView: View {
    @EnvironmentObject var vm: PlayerViewModel
    let onCreatePlaylist: () -> Void
    let onAddToPlaylist: (Track) -> Void
    @State private var selectedSection = 0
    @State private var filterText = ""
    @State private var sortMode: LibrarySortMode = .recent
    @State private var renameTarget: UserPlaylist?
    @State private var renameDraft = ""

    private var filteredLiked: [Track] {
        let q = filterText.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let filtered = q.isEmpty ? vm.likedTracks : vm.likedTracks.filter {
            $0.title.lowercased().contains(q) || $0.artist.lowercased().contains(q)
        }
        switch sortMode {
        case .recent: return filtered
        case .title: return filtered.sorted { $0.title.localizedCaseInsensitiveCompare($1.title) == .orderedAscending }
        case .artist: return filtered.sorted { $0.artist.localizedCaseInsensitiveCompare($1.artist) == .orderedAscending }
        case .length: return filtered.sorted { $0.durationMs > $1.durationMs }
        }
    }

    var body: some View {
        NavigationStack {
            List {
                Picker("Library", selection: $selectedSection) {
                    Text("Liked").tag(0)
                    Text("Playlists").tag(1)
                    Text("Replay").tag(2)
                }
                .pickerStyle(.segmented)
                .listRowBackground(Color.clear)

                if selectedSection == 0 {
                    Section {
                        Picker("Sort", selection: $sortMode) {
                            ForEach(LibrarySortMode.allCases) { mode in
                                Text(mode.rawValue).tag(mode)
                            }
                        }
                        .pickerStyle(.menu)
                        if filteredLiked.isEmpty {
                            Text("No liked tracks match.").foregroundStyle(.secondary)
                        } else {
                            ForEach(filteredLiked) { track in
                                TrackRowView(track: track, onTap: {
                                    vm.playTrack(track, newQueue: filteredLiked)
                                }, onAddToPlaylist: { onAddToPlaylist(track) })
                            }
                        }
                    } header: {
                        Text("Liked Songs (\(filteredLiked.count))")
                    }
                } else if selectedSection == 1 {
                    Section {
                        Button(action: onCreatePlaylist) {
                            Label("New Playlist", systemImage: "plus.circle.fill")
                                .foregroundStyle(vm.theme.accent)
                        }
                        ForEach(vm.playlists) { pl in
                            NavigationLink {
                                PlaylistDetailView(playlist: pl, onAddToPlaylist: onAddToPlaylist)
                            } label: {
                                HStack {
                                    Image(systemName: pl.pinned ? "pin.fill" : "music.note.list")
                                        .foregroundStyle(pl.pinned ? vm.theme.accent : .secondary)
                                    VStack(alignment: .leading) {
                                        Text(pl.name).font(.subheadline.bold())
                                        Text("\(pl.trackIds.count) track(s)").font(.caption).foregroundStyle(.secondary)
                                    }
                                }
                            }
                            .swipeActions(edge: .trailing) {
                                Button(role: .destructive) { vm.deletePlaylist(id: pl.id) } label: {
                                    Label("Delete", systemImage: "trash")
                                }
                                Button {
                                    renameTarget = pl
                                    renameDraft = pl.name
                                } label: {
                                    Label("Rename", systemImage: "pencil")
                                }.tint(.blue)
                                Button { vm.togglePinPlaylist(id: pl.id) } label: {
                                    Label(pl.pinned ? "Unpin" : "Pin", systemImage: "pin")
                                }.tint(vm.theme.accent)
                            }
                        }
                    } header: {
                        Text("Playlists (\(vm.playlists.count))")
                    }
                } else {
                    Section("On-Device Listening Stats") {
                        HStack {
                            StatBadge(title: "Minutes", value: "\(vm.replayStats.totalListenMs / 60_000)", accent: vm.theme.accent)
                            StatBadge(title: "Plays", value: "\(vm.replayStats.totalPlays)", accent: vm.theme.accent)
                            StatBadge(title: "Songs", value: "\(vm.replayStats.uniqueTracksCount)", accent: vm.theme.accent)
                        }
                    }
                    if !vm.replayStats.topGenres.isEmpty {
                        Section("Top Genres") {
                            ForEach(vm.replayStats.topGenres, id: \.0) { genre, count in
                                HStack {
                                    Text(genre)
                                    Spacer()
                                    Text("\(count) plays").foregroundStyle(.secondary).font(.caption)
                                }
                            }
                        }
                    }
                    if !vm.replayStats.topArtists.isEmpty {
                        Section("Top Artists") {
                            ForEach(vm.replayStats.topArtists, id: \.0) { artist, count in
                                HStack {
                                    Text(artist)
                                    Spacer()
                                    Text("\(count) plays").foregroundStyle(.secondary).font(.caption)
                                }
                            }
                        }
                    }
                    if !vm.replayStats.topTracks.isEmpty {
                        Section("Most Played") {
                            ForEach(vm.replayStats.topTracks, id: \.0.id) { track, count in
                                TrackRowView(track: track, subtitleSuffix: "• \(count) plays", onTap: {
                                    vm.playTrack(track, newQueue: vm.replayStats.topTracks.map(\.0))
                                }, onAddToPlaylist: { onAddToPlaylist(track) })
                            }
                        }
                    }
                }
            }
            .searchable(text: $filterText, prompt: "Filter library…")
            .navigationTitle("Library")
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button(action: onCreatePlaylist) {
                        Image(systemName: "plus")
                    }
                }
            }
            .alert("Rename Playlist", isPresented: Binding(
                get: { renameTarget != nil },
                set: { if !$0 { renameTarget = nil } }
            )) {
                TextField("New name", text: $renameDraft)
                Button("Save") {
                    if let target = renameTarget { vm.renamePlaylist(id: target.id, newName: renameDraft) }
                    renameTarget = nil
                }
                Button("Cancel", role: .cancel) { renameTarget = nil }
            }
        }
    }
}

struct PlaylistDetailView: View {
    @EnvironmentObject var vm: PlayerViewModel
    let playlist: UserPlaylist
    let onAddToPlaylist: (Track) -> Void

    var body: some View {
        let tracks = vm.resolvePlaylistTracks(playlist)
        List {
            if !tracks.isEmpty {
                HStack(spacing: 12) {
                    Button {
                        if let first = tracks.first { vm.playTrack(first, newQueue: tracks) }
                    } label: {
                        Label("Play All", systemImage: "play.fill")
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(vm.theme.accent)

                    Button {
                        let shuffled = tracks.shuffled()
                        if let first = shuffled.first { vm.playTrack(first, newQueue: shuffled) }
                    } label: {
                        Label("Shuffle", systemImage: "shuffle")
                    }
                    .buttonStyle(.bordered)
                }
            }
            ForEach(tracks) { track in
                TrackRowView(track: track, onTap: {
                    vm.playTrack(track, newQueue: tracks)
                }, onAddToPlaylist: { onAddToPlaylist(track) })
                .swipeActions {
                    Button(role: .destructive) {
                        vm.removeTrack(trackId: track.id, fromPlaylist: playlist.id)
                    } label: {
                        Label("Remove", systemImage: "trash")
                    }
                }
            }
        }
        .navigationTitle(playlist.name)
    }
}

struct AddToPlaylistSheet: View {
    @EnvironmentObject var vm: PlayerViewModel
    @Environment(\.dismiss) var dismiss
    let track: Track
    let onCreateNew: () -> Void

    var body: some View {
        NavigationStack {
            List {
                Button(action: onCreateNew) {
                    Label("Create New Playlist", systemImage: "plus.circle.fill")
                        .foregroundStyle(vm.theme.accent)
                }
                ForEach(vm.playlists) { pl in
                    Button {
                        vm.addTrack(track, toPlaylist: pl.id)
                        dismiss()
                    } label: {
                        HStack {
                            Text(pl.name)
                            Spacer()
                            Text("\(pl.trackIds.count)").foregroundStyle(.secondary)
                        }
                    }
                }
            }
            .navigationTitle("Add to Playlist")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Done") { dismiss() }
                }
            }
        }
    }
}

// 3-Level Nested Settings: Category -> Sub-Setting -> Editor
struct SettingsTabView: View {
    @EnvironmentObject var vm: PlayerViewModel

    var body: some View {
        NavigationStack {
            List {
                NavigationLink {
                    List {
                        NavigationLink("Color Themes") {
                            Form {
                                Picker("Theme", selection: $vm.theme) {
                                    ForEach(ThemePreset.allCases) { preset in
                                        Text(preset.rawValue).tag(preset)
                                    }
                                }
                                .onChange(of: vm.theme) { _ in vm.saveState() }
                            }
                            .navigationTitle("Color Themes")
                        }
                        NavigationLink("Lyrics Appearance") {
                            Form {
                                Toggle("Blur unfocused lyrics", isOn: $vm.prefs.blurUnfocusedLyrics)
                                    .onChange(of: vm.prefs.blurUnfocusedLyrics) { _ in vm.saveState() }
                                Stepper("Sync Offset: \(vm.prefs.lyricsOffsetMs) ms", value: $vm.prefs.lyricsOffsetMs, in: -2000...2000, step: 100)
                                    .onChange(of: vm.prefs.lyricsOffsetMs) { _ in vm.saveState() }
                            }
                            .navigationTitle("Lyrics Appearance")
                        }
                        NavigationLink("Player Appearance") {
                            Form {
                                Toggle("Drifting ambient gradient", isOn: $vm.prefs.driftingGradient)
                                    .onChange(of: vm.prefs.driftingGradient) { _ in vm.saveState() }
                                Toggle("Stats for nerds", isOn: $vm.prefs.showStatsForNerds)
                                    .onChange(of: vm.prefs.showStatsForNerds) { _ in vm.saveState() }
                            }
                            .navigationTitle("Player Appearance")
                        }
                    }
                    .navigationTitle("Theme")
                } label: {
                    Label("Theme", systemImage: "paintpalette.fill")
                }

                NavigationLink {
                    List {
                        NavigationLink("Audio Quality") {
                            Form {
                                Picker("Quality", selection: $vm.prefs.qualityPref) {
                                    ForEach(AudioQualityPref.allCases) { q in
                                        Text(q.rawValue).tag(q)
                                    }
                                }
                                .onChange(of: vm.prefs.qualityPref) { _ in vm.saveState() }
                            }
                            .navigationTitle("Audio Quality")
                        }
                        NavigationLink("Catalog Sources") {
                            Form {
                                Toggle("Primary 320 kbps Catalog", isOn: $vm.prefs.enablePrimaryCatalog)
                                    .onChange(of: vm.prefs.enablePrimaryCatalog) { _ in vm.saveState() }
                                Toggle("Electronic & Indie Mirror", isOn: $vm.prefs.enableElectronicMirror)
                                    .onChange(of: vm.prefs.enableElectronicMirror) { _ in vm.saveState() }
                                Toggle("Lyrics Fallback Mirror", isOn: $vm.prefs.enableLyricsFallback)
                                    .onChange(of: vm.prefs.enableLyricsFallback) { _ in vm.saveState() }
                                Stepper("Match Tolerance: ±\(vm.prefs.matchToleranceSec)s", value: $vm.prefs.matchToleranceSec, in: 2...25)
                                    .onChange(of: vm.prefs.matchToleranceSec) { _ in vm.saveState() }
                            }
                            .navigationTitle("Catalog Sources")
                        }
                        NavigationLink("Source Diagnostics") {
                            List {
                                Button {
                                    Task { await vm.testSources() }
                                } label: {
                                    if vm.isTestingSources {
                                        ProgressView("Testing sources…")
                                    } else {
                                        Label("Run Ping Test", systemImage: "antenna.radiowaves.left.and.right")
                                    }
                                }
                                ForEach(vm.sourceTestResults) { res in
                                    HStack {
                                        Image(systemName: res.ok ? "checkmark.circle.fill" : "xmark.circle.fill")
                                            .foregroundStyle(res.ok ? .green : .red)
                                        VStack(alignment: .leading) {
                                            Text(res.name).font(.subheadline)
                                            Text("\(res.detail) • \(res.latencyMs) ms").font(.caption).foregroundStyle(.secondary)
                                        }
                                    }
                                }
                            }
                            .navigationTitle("Source Diagnostics")
                        }
                    }
                    .navigationTitle("Sources & Audio")
                } label: {
                    Label("Sources & Audio", systemImage: "slider.horizontal.3")
                }

                NavigationLink {
                    List {
                        NavigationLink("Crossfade & Speed") {
                            Form {
                                Stepper("Crossfade: \(vm.prefs.crossfadeSeconds)s", value: $vm.prefs.crossfadeSeconds, in: 0...12)
                                    .onChange(of: vm.prefs.crossfadeSeconds) { _ in vm.saveState() }
                                VStack(alignment: .leading) {
                                    Text("Playback Speed: \(String(format: "%.2fx", vm.prefs.playbackSpeed))")
                                    Slider(value: Binding(
                                        get: { Double(vm.prefs.playbackSpeed) },
                                        set: { vm.setPlaybackSpeed(Float($0)) }
                                    ), in: 0.5...2.0, step: 0.05)
                                }
                            }
                            .navigationTitle("Crossfade & Speed")
                        }
                        NavigationLink("Sleep Timer") {
                            Form {
                                Picker("Sleep Timer", selection: Binding(
                                    get: { vm.sleepOption },
                                    set: { vm.setSleepTimer($0) }
                                )) {
                                    ForEach(SleepTimerOption.allCases) { opt in
                                        Text(opt.rawValue).tag(opt)
                                    }
                                }
                                Toggle("30s fade-out before stopping", isOn: $vm.prefs.sleepFadeOut)
                                    .onChange(of: vm.prefs.sleepFadeOut) { _ in vm.saveState() }
                                if vm.sleepRemainingSec > 0 {
                                    Text("Remaining: \(formatDurationMs(Int64(vm.sleepRemainingSec) * 1000))")
                                        .foregroundStyle(vm.theme.accent)
                                }
                            }
                            .navigationTitle("Sleep Timer")
                        }
                        NavigationLink("Queue & AutoPlay") {
                            Form {
                                Toggle("AutoPlay similar genre tracks", isOn: $vm.prefs.autoPlaySimilar)
                                    .onChange(of: vm.prefs.autoPlaySimilar) { _ in vm.saveState() }
                                Toggle("Don't repeat tracks this session", isOn: $vm.prefs.noRepeatSession)
                                    .onChange(of: vm.prefs.noRepeatSession) { _ in vm.saveState() }
                                Toggle("Show queue history", isOn: $vm.prefs.showQueueHistory)
                                    .onChange(of: vm.prefs.showQueueHistory) { _ in vm.saveState() }
                            }
                            .navigationTitle("Queue & AutoPlay")
                        }
                    }
                    .navigationTitle("Playback")
                } label: {
                    Label("Playback", systemImage: "play.circle.fill")
                }

                NavigationLink {
                    List {
                        NavigationLink("App Updates") {
                            Form {
                                Toggle("Auto-check on launch", isOn: $vm.prefs.autoCheckUpdates)
                                    .onChange(of: vm.prefs.autoCheckUpdates) { _ in vm.saveState() }
                                Button {
                                    Task { await vm.checkForUpdates() }
                                } label: {
                                    if vm.isCheckingUpdates {
                                        ProgressView("Checking…")
                                    } else {
                                        Text("Check for Updates")
                                    }
                                }
                                if !vm.updateMessage.isEmpty {
                                    Text(vm.updateMessage)
                                        .font(.caption)
                                        .foregroundStyle(vm.updateAvailable ? vm.theme.accent : .secondary)
                                }
                                if vm.updateAvailable, let info = vm.updateInfo, let url = URL(string: info.htmlUrl) {
                                    Link("Download v\(info.version)", destination: url)
                                }
                            }
                            .navigationTitle("App Updates")
                        }
                        NavigationLink("About") {
                            VStack(spacing: 12) {
                                Image(systemName: "music.note.house.fill")
                                    .font(.system(size: 54))
                                    .foregroundStyle(vm.theme.accent)
                                Text("Lively Music")
                                    .font(.title2.bold())
                                Text("App created by ryzen")
                                    .foregroundStyle(vm.theme.accent)
                                Text("Version \(PlayerViewModel.appVersion)")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                            .navigationTitle("About")
                        }
                    }
                    .navigationTitle("App & Updates")
                } label: {
                    Label("App & Updates", systemImage: "arrow.down.circle.fill")
                }
            }
            .navigationTitle("Settings")
        }
    }
}

struct TrackRowView: View {
    @EnvironmentObject var vm: PlayerViewModel
    let track: Track
    var subtitleSuffix: String = ""
    let onTap: () -> Void
    var onAddToPlaylist: (() -> Void)? = nil

    var body: some View {
        let isCurrent = vm.currentTrack?.id == track.id
        HStack(spacing: 10) {
            ArtworkView(urlString: track.artworkUrl, size: 44, cornerRadius: 8)
            VStack(alignment: .leading, spacing: 2) {
                Text(track.title)
                    .font(.subheadline.bold())
                    .foregroundStyle(isCurrent ? vm.theme.accent : .primary)
                    .lineLimit(1)
                Text("\(track.artist)\(subtitleSuffix.isEmpty ? "" : " \(subtitleSuffix)")")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
            }
            Spacer()
            if track.durationMs > 0 {
                Text(formatDurationMs(track.durationMs))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
            Button {
                vm.toggleLike(track)
            } label: {
                Image(systemName: vm.likedTracks.contains(where: { $0.id == track.id }) ? "heart.fill" : "heart")
                    .foregroundStyle(vm.likedTracks.contains(where: { $0.id == track.id }) ? .pink : .secondary)
            }
            .buttonStyle(.plain)
        }
        .contentShape(Rectangle())
        .onTapGesture(perform: onTap)
        .contextMenu {
            Button { onTap() } label: { Label("Play", systemImage: "play.fill") }
            Button { vm.enqueueNext(track) } label: { Label("Play Next", systemImage: "text.insert") }
            Button { vm.toggleLike(track) } label: {
                Label(vm.likedTracks.contains(where: { $0.id == track.id }) ? "Unlike" : "Like", systemImage: "heart")
            }
            if let onAddToPlaylist {
                Button(action: onAddToPlaylist) { Label("Add to Playlist", systemImage: "plus.rectangle.on.folder") }
            }
        }
    }
}

struct MiniPlayerBar: View {
    @EnvironmentObject var vm: PlayerViewModel
    let track: Track

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 10) {
                ArtworkView(urlString: track.artworkUrl, size: 38, cornerRadius: 8)
                VStack(alignment: .leading, spacing: 2) {
                    Text(track.title).font(.subheadline.bold()).lineLimit(1)
                    Text(track.artist).font(.caption2).foregroundStyle(.secondary).lineLimit(1)
                }
                Spacer()
                #if os(macOS)
                HStack(spacing: 6) {
                    Button { vm.toggleMute() } label: {
                        Image(systemName: vm.prefs.isMuted || vm.prefs.volumePercent == 0 ? "speaker.slash.fill" : "speaker.wave.2.fill")
                    }
                    .buttonStyle(.plain)
                    Slider(value: Binding(
                        get: { Double(vm.prefs.isMuted ? 0 : vm.prefs.volumePercent) },
                        set: { vm.setVolumePercent(Int($0)) }
                    ), in: 0...100)
                    .frame(width: 84)
                }
                #endif
                Button { vm.skipPrevious() } label: { Image(systemName: "backward.fill") }
                    .buttonStyle(.plain)
                Button { vm.togglePlayPause() } label: { Image(systemName: vm.isPlaying ? "pause.fill" : "play.fill") }
                    .buttonStyle(.plain)
                    .foregroundStyle(vm.theme.accent)
                Button { vm.skipNext() } label: { Image(systemName: "forward.fill") }
                    .buttonStyle(.plain)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 9)

            GeometryReader { geo in
                let progress = vm.durationMs > 0 ? min(1, max(0, CGFloat(vm.positionMs) / CGFloat(vm.durationMs))) : 0
                Rectangle()
                    .fill(vm.theme.accent)
                    .frame(width: geo.size.width * progress, height: 2)
            }
            .frame(height: 2)
        }
        .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .stroke(Color.white.opacity(0.12), lineWidth: 1)
        )
    }
}

struct NowPlayingSheet: View {
    @EnvironmentObject var vm: PlayerViewModel
    let onAddToPlaylist: (Track) -> Void
    @State private var mode = 0
    @State private var showTrackInfo = false

    var body: some View {
        VStack(spacing: 14) {
            Picker("Mode", selection: $mode) {
                Text("Player").tag(0)
                Text("Lyrics").tag(1)
                Text("Queue (\(vm.upNextTracks.count))").tag(2)
            }
            .pickerStyle(.segmented)

            if mode == 0, let t = vm.currentTrack {
                Spacer(minLength: 4)
                ArtworkView(urlString: t.artworkUrl, size: 220, cornerRadius: 22)
                    .shadow(color: vm.theme.accent.opacity(0.28), radius: 22, y: 10)
                VStack(spacing: 4) {
                    Text(t.title).font(.title2.bold()).multilineTextAlignment(.center).lineLimit(2)
                    Text(t.artist).font(.subheadline).foregroundStyle(.secondary).lineLimit(1)
                    Button { showTrackInfo = true } label: {
                        HStack(spacing: 4) {
                            Text("\(GenreEngine.inferGenre(for: t)) • \(t.sourceTag)")
                            Image(systemName: "info.circle")
                        }
                        .font(.caption2.bold())
                        .foregroundStyle(vm.theme.accent)
                    }
                    .buttonStyle(.plain)
                }
                if vm.prefs.showStatsForNerds {
                    Text("ID: \(t.id) • \(vm.prefs.qualityPref.shortBadge) • Speed \(String(format: "%.2fx", vm.prefs.playbackSpeed))")
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 5)
                        .background(Color.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 8))
                }
                HStack(spacing: 22) {
                    Button { vm.toggleLike(t) } label: {
                        Image(systemName: vm.likedTracks.contains(where: { $0.id == t.id }) ? "heart.fill" : "heart")
                            .foregroundStyle(vm.likedTracks.contains(where: { $0.id == t.id }) ? .pink : .secondary)
                    }
                    Button { onAddToPlaylist(t) } label: {
                        Image(systemName: "plus.rectangle.on.folder")
                    }
                    Menu {
                        ForEach(SleepTimerOption.allCases) { opt in
                            Button(opt.rawValue) { vm.setSleepTimer(opt) }
                        }
                    } label: {
                        Image(systemName: vm.sleepOption == .off ? "moon.zzz" : "moon.zzz.fill")
                            .foregroundStyle(vm.sleepOption == .off ? Color.secondary : vm.theme.accent)
                    }
                }
                .buttonStyle(.plain)
                Spacer(minLength: 4)
            } else if mode == 1 {
                let lines = vm.lyrics?.syncedLines ?? []
                let activeIdx = lines.lastIndex(where: { $0.timeMs <= vm.positionMs + vm.prefs.lyricsOffsetMs }) ?? 0
                VStack(spacing: 8) {
                    if vm.lyrics != nil {
                        HStack {
                            Button {
                                vm.prefs.lyricsOffsetMs = max(-10_000, vm.prefs.lyricsOffsetMs - 500)
                                vm.saveState()
                            } label: { Image(systemName: "minus.circle") }
                            Button {
                                vm.prefs.lyricsOffsetMs = 0
                                vm.saveState()
                            } label: {
                                Text(vm.prefs.lyricsOffsetMs == 0 ? "Sync 0.0s" : String(format: "Sync %+.1fs", Double(vm.prefs.lyricsOffsetMs) / 1000.0))
                                    .font(.caption2.bold())
                                    .foregroundStyle(vm.prefs.lyricsOffsetMs == 0 ? Color.secondary : vm.theme.accent)
                            }
                            Button {
                                vm.prefs.lyricsOffsetMs = min(10_000, vm.prefs.lyricsOffsetMs + 500)
                                vm.saveState()
                            } label: { Image(systemName: "plus.circle") }
                            Spacer()
                            if let track = vm.currentTrack {
                                let snippet: String = {
                                    if !lines.isEmpty {
                                        let st = max(0, activeIdx - 1)
                                        let en = min(lines.count - 1, activeIdx + 2)
                                        return lines[st...en].map(\.text).joined(separator: "\n")
                                    }
                                    return vm.lyrics?.plainLyrics?.components(separatedBy: .newlines).prefix(4).joined(separator: "\n") ?? ""
                                }()
                                if !snippet.isEmpty {
                                    ShareLink(item: "\"\(snippet)\"\n\n— \(track.title) by \(track.artist)\n(Lively Music)") {
                                        Label("Share", systemImage: "square.and.arrow.up")
                                            .font(.caption.bold())
                                            .foregroundStyle(vm.theme.accent)
                                    }
                                }
                            }
                        }
                        .buttonStyle(.plain)
                    }
                    ScrollViewReader { proxy in
                        ScrollView {
                            if lines.isEmpty {
                                Text(vm.lyrics?.plainLyrics ?? "No lyrics available.")
                                    .padding()
                                    .foregroundStyle(.secondary)
                            } else {
                                VStack(alignment: .leading, spacing: 10) {
                                    ForEach(Array(lines.enumerated()), id: \.offset) { idx, line in
                                        let active = idx == activeIdx
                                        Text(line.text)
                                            .id(idx)
                                            .font(active ? .title3.bold() : .body)
                                            .foregroundStyle(active ? vm.theme.accent : .secondary)
                                            .blur(radius: vm.prefs.blurUnfocusedLyrics && !active ? 1.8 : 0)
                                            .onTapGesture { vm.seekTo(ms: max(0, line.timeMs - vm.prefs.lyricsOffsetMs)) }
                                    }
                                }
                                .padding()
                            }
                        }
                        .onChange(of: activeIdx) { newIdx in
                            guard !lines.isEmpty else { return }
                            withAnimation(.easeInOut(duration: 0.25)) {
                                proxy.scrollTo(newIdx, anchor: .center)
                            }
                        }
                    }
                }
            } else {
                List {
                    Section("UP NEXT (\(vm.upNextTracks.count)) • \(formatDurationMs(vm.remainingQueueDurationMs))") {
                        ForEach(vm.upNextTracks) { t in
                            TrackRowView(track: t, onTap: { vm.playTrack(t, newQueue: vm.queue) }, onAddToPlaylist: { onAddToPlaylist(t) })
                                .swipeActions {
                                    Button(role: .destructive) { vm.removeFromQueue(trackId: t.id) } label: {
                                        Label("Remove", systemImage: "trash")
                                    }
                                }
                        }
                    }
                    if vm.prefs.showQueueHistory && !vm.queueHistory.isEmpty {
                        Section("Recently Played") {
                            ForEach(vm.queueHistory) { t in
                                TrackRowView(track: t, onTap: { vm.playTrack(t) }, onAddToPlaylist: { onAddToPlaylist(t) })
                            }
                        }
                    }
                }
            }

            // Seek bar & timestamps
            VStack(spacing: 2) {
                Slider(
                    value: Binding(
                        get: { Double(min(vm.positionMs, max(vm.durationMs, 1))) },
                        set: { vm.seekTo(ms: Int64($0)) }
                    ),
                    in: 0...Double(max(vm.durationMs, 1))
                )
                .tint(vm.theme.accent)
                HStack {
                    Text(formatDurationMs(vm.positionMs)).font(.caption2).foregroundStyle(.secondary)
                    Spacer()
                    Text(formatDurationMs(vm.durationMs)).font(.caption2).foregroundStyle(.secondary)
                }
            }

            HStack(spacing: 20) {
                Button { vm.toggleShuffle() } label: {
                    Image(systemName: "shuffle").foregroundStyle(vm.shuffleEnabled ? vm.theme.accent : .secondary)
                }
                Button { vm.seekTo(ms: vm.positionMs - 10_000) } label: { Image(systemName: "gobackward.10").font(.title3) }
                Button { vm.skipPrevious() } label: { Image(systemName: "backward.fill").font(.title2) }
                Button { vm.togglePlayPause() } label: {
                    Image(systemName: vm.isPlaying ? "pause.circle.fill" : "play.circle.fill")
                        .font(.system(size: 54))
                        .foregroundStyle(vm.theme.accent)
                }
                Button { vm.skipNext() } label: { Image(systemName: "forward.fill").font(.title2) }
                Button { vm.seekTo(ms: vm.positionMs + 10_000) } label: { Image(systemName: "goforward.10").font(.title3) }
                Button { vm.cycleRepeatMode() } label: {
                    Image(systemName: vm.repeatMode.systemImage)
                        .foregroundStyle(vm.repeatMode == .off ? Color.secondary : vm.theme.accent)
                }
            }
            .buttonStyle(.plain)

            HStack(spacing: 8) {
                Button { vm.toggleMute() } label: {
                    Image(systemName: vm.prefs.isMuted || vm.prefs.volumePercent == 0 ? "speaker.slash.fill" : "speaker.wave.2.fill")
                        .foregroundStyle(.secondary)
                }
                .buttonStyle(.plain)
                Slider(value: Binding(
                    get: { Double(vm.prefs.isMuted ? 0 : vm.prefs.volumePercent) },
                    set: { vm.setVolumePercent(Int($0)) }
                ), in: 0...100)
                .tint(vm.theme.accent)
                Text("\(vm.prefs.isMuted ? 0 : vm.prefs.volumePercent)%")
                    .font(.caption2)
                    .foregroundStyle(.secondary)
                    .frame(width: 34, alignment: .trailing)
            }

            Text("App created by ryzen").font(.caption2).foregroundStyle(.secondary)
        }
        .padding()
        .preferredColorScheme(.dark)
        .sheet(isPresented: $showTrackInfo) {
            if let t = vm.currentTrack {
                NavigationStack {
                    List {
                        Section("Track") {
                            LabeledContent("Title", value: t.title)
                            LabeledContent("Artist", value: t.artist)
                            if !t.album.isEmpty { LabeledContent("Album", value: t.album) }
                            LabeledContent("Genre", value: GenreEngine.inferGenre(for: t))
                        }
                        Section("Audio Signal") {
                            LabeledContent("Quality Target", value: vm.prefs.qualityPref.rawValue)
                            LabeledContent("Duration", value: formatDurationMs(max(vm.durationMs, t.durationMs)))
                            LabeledContent("Source", value: t.sourceTag)
                            LabeledContent("Speed", value: String(format: "%.2fx", vm.prefs.playbackSpeed))
                        }
                        Section {
                            ShareLink(item: "\(t.title) — \(t.artist) (\(GenreEngine.inferGenre(for: t)), \(vm.prefs.qualityPref.shortBadge)) • Lively Music") {
                                Label("Share Track Info", systemImage: "square.and.arrow.up")
                            }
                        }
                    }
                    .navigationTitle("Track & Audio Info")
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) {
                            Button("Close") { showTrackInfo = false }
                        }
                    }
                }
                .preferredColorScheme(.dark)
            }
        }
    }
}

struct StatBadge: View {
    let title: String
    let value: String
    var accent: Color = .mint

    var body: some View {
        VStack {
            Text(value).font(.headline.bold()).foregroundStyle(accent)
            Text(title).font(.caption2).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity)
    }
}
