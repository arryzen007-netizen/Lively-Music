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
    }
}
