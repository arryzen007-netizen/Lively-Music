# Lively Music

> **Apple iOS Liquid Glass Audio Experience for Android**  
> Created and owned by **ryzen** — **Copyright © 2026 ryzen. All rights reserved.**

> **IMPORTANT INSTALL NOTE (`v1.2.0`):**  
> Before installing **`Lively-Music-v1.2.0.apk`**, please **uninstall any older version** (`v1.0.0` / `v1.1.0` or earlier test builds) on your Android device first to prevent upgrade or signature conflicts.

---

## Features (`v1.2.0`)

- **Apple iOS Liquid Glass UI** — Multi-layered high-blur frosted glass surfaces with curved specular top rim highlights, spring bounce + haptic feedback, swipe-down Now Playing sheet, swipe-up Mini Player, sliding liquid tab pill indicator, and live animated spectrum bars.
- **6 Switchable Liquid Glass Themes** — `Liquid Emerald`, `iOS Frost Blue`, `Apple Crimson`, `Liquid Sunset`, `Electric Violet`, and `Obsidian Silver`, plus 3 frost depths and dynamic cover-art refraction.
- **In-App Offline Downloads** — One-tap download button on songs, Mini Player, Now Playing, and **Download All** inside playlists & Liked Songs, saved cleanly into **Library → Offline**.
- **Hardware Studio Equalizer** — Multi-band `android.media.audiofx.Equalizer` with presets (`Flat`, `Bass Boost`, `Apple Pop`, `Electronic`, `Rock`, `Vocal Clarity`, `Late Night`), **Bass Boost**, and **Spatial Audio Virtualizer**.
- **Smooth Overlap Crossfade** — Configurable `2s`–`10s` dual-deck audio crossfade with automatic pre-fetching.
- **Music Stream Caching (`SimpleCache`)** — Persistent LRU disk cache (`256 MB` – `2 GB`) for instant replay and zero redundant data usage, with live storage usage and one-tap clear.
- **Consistent Bitrate Quality Lock** — Disables mid-song ABR downgrades so streams lock consistently to your chosen tier (`320 kbps Ultra`, `256 kbps High`, `128 kbps Standard`, or `64 kbps Saver`).
- **Spotify Playlist, Album & Track Import** — Paste any public `open.spotify.com` / `spotify.link` / `spotify:` URL in **Library → Playlists → Import Spotify** (no login or API key needed).
- **Synchronized Lyrics & Local Device Audio** — Time-synced `.lrc` lyrics via LRCLib with tap-to-seek, plus `MP3` / `FLAC` / `M4A` / `OGG` playback via `MediaStore`.

---

## Project Structure

- `app/src/main/kotlin/com/ryzen/livelymusic/ui/` — Apple Liquid Glass theme engine, Home, Search, Library (`Offline`, `Playlists`, `Device`), Settings, Equalizer dialog, and Now Playing player
- `app/src/main/kotlin/com/ryzen/livelymusic/playback/` — Media3 `MediaSessionService` (`SimpleCache` + Dual-Deck Crossfade), `AudioEffectsManager`, `TrackDownloadManager`, and `PlaybackController`
- `app/src/main/kotlin/com/ryzen/livelymusic/data/` — Consistent-bitrate `OnlineMusicSource`, `SpotifyImportRepository`, `LyricsRepository`, `LocalAudioRepository`, and `LibraryStore`

---

## Building from Source

```bash
./gradlew :app:assembleDebug
```

Requires Android SDK Platform `37` (`compileSdk = 37`, `minSdk = 26`) and JDK `17`.

---

## License & Ownership

**Copyright © 2026 ryzen. All rights reserved.**
