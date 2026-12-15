# Lively Music

> **Glassmorphism Audio Experience for Android**  
> Created and owned by **ryzen** — **Copyright © 2026 ryzen. All rights reserved.**

Lively Music is a standalone, native Kotlin + Jetpack Compose Android audio player built with full-UI backdrop glassmorphism (`Haze`), Media3 ExoPlayer background playback, synchronized lyrics, and local device audio support.

---

## Features

- **Full-UI Frosted Glassmorphism** — Real backdrop blur across home cards, search, floating bottom navigation bar, mini-player, dialogs, playlists, and the Now Playing overlay with adjustable blur intensity (`Crystal Light`, `Frosted Glass`, `Deep Velvet`) and dynamic cover-art aura.
- **High-Fidelity Streaming (Up to 320 kbps)** — Search tracks, audio mixes, and live curated charts with bitrate-first stream selection (`Studio Ultra up to 320 kbps`, `High 256 kbps`, `Balanced 128 kbps`, `Data Saver 64 kbps`) and automatic related queue population.
- **Spotify Playlist & Album Import** — Paste any public `open.spotify.com` playlist, album, or track URL (no login/API key required) in **Library → Playlists → Import Spotify** to extract tracks and match them directly to playable streams.
- **Synchronized Lyrics** — Automatic time-synced `.lrc` lyrics via LRCLib with tap-to-seek and plain lyrics fallback.
- **On-Device Audio** — Plays local MP3, FLAC, M4A, and OGG tracks via Android `MediaStore`.
- **Media3 Foreground Service** — Background playback, lock-screen controls, media notifications, shuffle, repeat modes (`Off / All / One`), custom playlists, liked songs, and sleep timer.

---

## Project Structure

- `app/src/main/kotlin/com/ryzen/livelymusic/ui/` — Glassmorphism theme, Home, Search, Library, Settings, and Now Playing player UI
- `app/src/main/kotlin/com/ryzen/livelymusic/playback/` — Media3 `MediaSessionService` & `PlaybackController`
- `app/src/main/kotlin/com/ryzen/livelymusic/data/` — Music streaming, LRCLib lyrics, `MediaStore` scanner, and local `LibraryStore`

---

## Building from Source

```bash
./gradlew :app:assembleDebug
```

Requires Android SDK Platform `37` (`compileSdk = 37`, `minSdk = 26`) and JDK `17`.

---

## License & Ownership

**Copyright © 2026 ryzen. All rights reserved.**
