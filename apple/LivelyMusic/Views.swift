// Copyright (c) 2026 ryzen. All rights reserved.
// App created by ryzen.

import SwiftUI

struct RootView: View {
    @EnvironmentObject var vm: PlayerViewModel
    @State private var showPlayer = false

    var body: some View {
        ZStack(alignment: .bottom) {
            TabView {
                HomeTabView()
                    .tabItem { Label("Home", systemImage: "house.fill") }
                SearchTabView()
                    .tabItem { Label("Search", systemImage: "magnifyingglass") }
                LibraryTabView()
                    .tabItem { Label("Library", systemImage: "music.note.list") }
                SettingsTabView()
                    .tabItem { Label("Settings", systemImage: "gearshape.fill") }
            }
            .tint(.mint)

            if let track = vm.currentTrack {
                MiniPlayerBar(track: track)
                    .padding(.horizontal, 12)
                    .padding(.bottom, 56)
                    .onTapGesture { showPlayer = true }
            }
        }
        .preferredColorScheme(.dark)
        .sheet(isPresented: $showPlayer) {
            NowPlayingSheet()
                .environmentObject(vm)
        }
    }
}

struct HomeTabView: View {
    @EnvironmentObject var vm: PlayerViewModel

    var body: some View {
        NavigationStack {
            List(vm.homeTracks) { track in
                TrackRowView(track: track) {
                    vm.playTrack(track, newQueue: vm.homeTracks)
                }
            }
            .navigationTitle("Home")
        }
    }
}

struct SearchTabView: View {
    @EnvironmentObject var vm: PlayerViewModel

    var body: some View {
        NavigationStack {
            List {
                if vm.isSearching {
                    ProgressView("Searching…")
                }
                ForEach(vm.searchResults) { track in
                    TrackRowView(track: track) {
                        vm.playTrackFromSearch(track)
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
    @State private var filterText = ""

    var filteredLiked: [Track] {
        guard !filterText.isEmpty else { return vm.likedTracks }
        let q = filterText.lowercased()
        return vm.likedTracks.filter { $0.title.lowercased().contains(q) || $0.artist.lowercased().contains(q) }
    }

    var body: some View {
        NavigationStack {
            List {
                Section("Replay Stats (On-Device)") {
                    HStack {
                        StatBadge(title: "Minutes", value: "\(vm.replayStats.totalListenMs / 60_000)")
                        StatBadge(title: "Plays", value: "\(vm.replayStats.totalPlays)")
                        StatBadge(title: "Songs", value: "\(vm.replayStats.uniqueTracksCount)")
                    }
                }
                Section("Liked Songs (\(filteredLiked.count))") {
                    ForEach(filteredLiked) { track in
                        TrackRowView(track: track) {
                            vm.playTrack(track, newQueue: filteredLiked)
                        }
                    }
                }
            }
            .searchable(text: $filterText, prompt: "Filter library…")
            .navigationTitle("Library")
        }
    }
}

struct SettingsTabView: View {
    @EnvironmentObject var vm: PlayerViewModel

    var body: some View {
        NavigationStack {
            Form {
                NavigationLink("Theme") {
                    Picker("Color Theme", selection: $vm.theme) {
                        ForEach(ThemePreset.allCases) { preset in
                            Text(preset.rawValue).tag(preset)
                        }
                    }
                    Toggle("Blur unfocused lyrics", isOn: $vm.prefs.blurUnfocusedLyrics)
                    Toggle("Stats for nerds", isOn: $vm.prefs.showStatsForNerds)
                    Toggle("Drifting ambient gradient", isOn: $vm.prefs.driftingGradient)
                }
                NavigationLink("Sources") {
                    Toggle("Primary 320 kbps Catalog", isOn: $vm.prefs.enablePrimaryCatalog)
                    Toggle("Electronic & Indie Mirror", isOn: $vm.prefs.enableElectronicMirror)
                    Toggle("Lyrics Fallback Mirror", isOn: $vm.prefs.enableLyricsFallback)
                    Stepper("Match Tolerance: ±\(vm.prefs.matchToleranceSec)s", value: $vm.prefs.matchToleranceSec, in: 2...25)
                }
                NavigationLink("Playback") {
                    Stepper("Crossfade: \(vm.prefs.crossfadeSeconds)s", value: $vm.prefs.crossfadeSeconds, in: 0...12)
                    Toggle("Sleep timer 30s fade-out", isOn: $vm.prefs.sleepFadeOut)
                    Toggle("Don't repeat this session", isOn: $vm.prefs.noRepeatSession)
                    Toggle("Show queue history", isOn: $vm.prefs.showQueueHistory)
                    Toggle("AutoPlay similar tracks", isOn: $vm.prefs.autoPlaySimilar)
                }
                NavigationLink("App Updates") {
                    Toggle("Auto-check updates on launch", isOn: $vm.prefs.autoCheckUpdates)
                    Button("Check for Updates") {
                        Task { await vm.checkForUpdates() }
                    }
                    if vm.updateAvailable, let info = vm.updateInfo, let url = URL(string: info.htmlUrl) {
                        Link("Download v\(info.version)", destination: url)
                    }
                    Text("Version \(PlayerViewModel.appVersion) • App created by ryzen")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Settings")
        }
    }
}

struct TrackRowView: View {
    @EnvironmentObject var vm: PlayerViewModel
    let track: Track
    let onTap: () -> Void

    var body: some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(track.title)
                    .font(.subheadline.bold())
                    .lineLimit(1)
                Text(track.artist)
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
            }
            Spacer()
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
    }
}

struct MiniPlayerBar: View {
    @EnvironmentObject var vm: PlayerViewModel
    let track: Track

    var body: some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(track.title).font(.subheadline.bold()).lineLimit(1)
                Text(track.artist).font(.caption2).foregroundStyle(.secondary).lineLimit(1)
            }
            Spacer()
            Button { vm.skipPrevious() } label: { Image(systemName: "backward.fill") }
            Button { vm.togglePlayPause() } label: { Image(systemName: vm.isPlaying ? "pause.fill" : "play.fill") }
            Button { vm.skipNext() } label: { Image(systemName: "forward.fill") }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 12)
        .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
    }
}

struct NowPlayingSheet: View {
    @EnvironmentObject var vm: PlayerViewModel
    @State private var mode = 0

    var body: some View {
        VStack(spacing: 16) {
            Picker("Mode", selection: $mode) {
                Text("Player").tag(0)
                Text("Lyrics").tag(1)
                Text("Queue (\(vm.queue.count))").tag(2)
            }
            .pickerStyle(.segmented)

            if mode == 0, let t = vm.currentTrack {
                Spacer()
                Text(t.title).font(.title2.bold()).multilineTextAlignment(.center)
                Text(t.artist).font(.subheadline).foregroundStyle(.secondary)
                Spacer()
            } else if mode == 1 {
                ScrollView {
                    let lines = vm.lyrics?.syncedLines ?? []
                    if lines.isEmpty {
                        Text(vm.lyrics?.plainLyrics ?? "No lyrics available.")
                            .padding()
                    } else {
                        let activeIdx = lines.lastIndex(where: { $0.timeMs <= vm.positionMs + vm.prefs.lyricsOffsetMs }) ?? 0
                        VStack(alignment: .leading, spacing: 10) {
                            ForEach(Array(lines.enumerated()), id: \.offset) { idx, line in
                                let active = idx == activeIdx
                                Text(line.text)
                                    .font(active ? .title3.bold() : .body)
                                    .foregroundStyle(active ? .mint : .secondary)
                                    .blur(radius: vm.prefs.blurUnfocusedLyrics && !active ? 1.8 : 0)
                                    .onTapGesture { vm.seekTo(ms: max(0, line.timeMs - vm.prefs.lyricsOffsetMs)) }
                            }
                        }
                        .padding()
                    }
                }
            } else {
                List(vm.queue) { t in
                    TrackRowView(track: t) { vm.playTrack(t, newQueue: vm.queue) }
                }
            }

            HStack(spacing: 28) {
                Button { vm.seekTo(ms: vm.positionMs - 10_000) } label: { Image(systemName: "gobackward.10").font(.title3) }
                Button { vm.skipPrevious() } label: { Image(systemName: "backward.fill").font(.title2) }
                Button { vm.togglePlayPause() } label: {
                    Image(systemName: vm.isPlaying ? "pause.circle.fill" : "play.circle.fill")
                        .font(.system(size: 54))
                        .foregroundStyle(.mint)
                }
                Button { vm.skipNext() } label: { Image(systemName: "forward.fill").font(.title2) }
                Button { vm.seekTo(ms: vm.positionMs + 10_000) } label: { Image(systemName: "goforward.10").font(.title3) }
            }
            Text("App created by ryzen").font(.caption2).foregroundStyle(.secondary)
        }
        .padding()
        .preferredColorScheme(.dark)
    }
}

struct StatBadge: View {
    let title: String
    let value: String

    var body: some View {
        VStack {
            Text(value).font(.headline.bold()).foregroundStyle(.mint)
            Text(title).font(.caption2).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity)
    }
}
