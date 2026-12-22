// Copyright (c) 2026 ryzen. All rights reserved.
// App created by ryzen.

import SwiftUI

@main
struct LivelyMusicApp: App {
    @StateObject private var vm = PlayerViewModel()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(vm)
        }
        #if os(macOS)
        .commands {
            CommandMenu("Playback") {
                Button(vm.isPlaying ? "Pause" : "Play") {
                    vm.togglePlayPause()
                }
                .keyboardShortcut(.space, modifiers: [.command])

                Button("Next Track") {
                    vm.skipNext()
                }
                .keyboardShortcut(.rightArrow, modifiers: [.command])

                Button("Previous Track") {
                    vm.skipPrevious()
                }
                .keyboardShortcut(.leftArrow, modifiers: [.command])

                Button("Seek Backward 10s") {
                    vm.seekTo(ms: vm.positionMs - 10_000)
                }
                .keyboardShortcut(.leftArrow, modifiers: [.option])

                Button("Seek Forward 10s") {
                    vm.seekTo(ms: vm.positionMs + 10_000)
                }
                .keyboardShortcut(.rightArrow, modifiers: [.option])

                Divider()

                Button("Volume Up") {
                    vm.adjustVolume(by: 10)
                }
                .keyboardShortcut(.upArrow, modifiers: [.command])

                Button("Volume Down") {
                    vm.adjustVolume(by: -10)
                }
                .keyboardShortcut(.downArrow, modifiers: [.command])

                Button(vm.prefs.isMuted ? "Unmute" : "Mute") {
                    vm.toggleMute()
                }
                .keyboardShortcut("m", modifiers: [.command])

                Divider()

                Button("Toggle Shuffle") {
                    vm.toggleShuffle()
                }
                .keyboardShortcut("s", modifiers: [.command, .shift])

                Button("Cycle Repeat") {
                    vm.cycleRepeatMode()
                }
                .keyboardShortcut("r", modifiers: [.command, .shift])
            }
        }
        #endif
    }
}
