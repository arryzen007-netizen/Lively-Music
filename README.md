# Lively Music

> **App created by ryzen**

> **⚠️ IMPORTANT INSTALL NOTE (`v2.2.1` Android):**  
> Please **uninstall any older Android version** (`v1.0.0` / `v1.1.0` / `v1.2.0` / `v1.3.0` / `v1.4.0` / `v2.1.0` / `v2.1.1` / `v2.1.2` / `v2.1.3` / `v2.1.4` / `v2.1.5` / `v2.2.0`) on your phone before installing **`Lively-Music-v2.2.1.apk`**.

---

## Platforms Included (`v2.2.1`)

- **Android (`Lively-Music-v2.2.1.apk`)** — Native Kotlin + Jetpack Compose + Media3 ExoPlayer
- **Windows PC (`Lively-Music-PC-v2.2.1-win64.zip`)** — Standalone Compose Desktop `.exe` + VLCJ audio/EQ/crossfade engine *(requires 64-bit VLC installed on PC)*
- **iOS / iPadOS / macOS (`apple/`)** — SwiftUI multiplatform app with full zero-login parity (artwork, seek scrubber, ±10s seek, shuffle/repeat, remaining queue duration, queue history, search history with `×` remove, library filter & sort, playlists CRUD, Replay stats, 3-level nested Settings, source diagnostics, sleep timer with end-of-song & fade-out, lock-screen controls, auto-scrolling synced lyrics with offset & sharing, track/audio info sheet, macOS volume slider & keyboard shortcuts, GitHub auto-update checker). Built as unsigned `Lively-Music-iOS-unsigned.ipa` & `Lively-Music-macOS.zip` via GitHub Actions (`.github/workflows/build-apple.yml` on `macos-latest`) and attached automatically to GitHub Releases.

---

## Features (`v2.2.1`)

- **Clean Header-Free Glassmorphism UI** — Removed the `"Lively Music"` banner headers; features swipeable Home carousel, double-tap cover art to Like, swipe left/right to skip tracks, swipe up/down mini/full player gestures, animated equalizer bars, and 6 glass themes.
- **3-Level Nested Settings (`Category → Sub-Setting → Editor`)** — Zero direct editing on main or sub-object pages:
  - **Theme** → `Color Themes`, `Glass Blur Depth`, `Dynamic Cover Aura`, `Player Appearance`
  - **Audio** → `Quality Lock`, `Studio Equalizer`, `Music Stream Cache`, `Playback Audio`
  - **Playback** → `Crossfade`, `Speed & Queue`, `Home Personalization`
  - **Storage & App** → `Offline App Downloads`, `Backup & Restore`, `About` (`App created by ryzen`)
- **Personalized Home + Vast Haryanvi & Punjabi `320 kbps` Catalogs** — Live Home recommendations dynamically adapt to your most-played artists alongside dedicated **Haryanvi 320 kbps Non-Stop** (`Masoom Sharma`, `Dhanda Nyoliwala`, `Khasa Aala Chahar`, `Sumit Goswami`, `Raju Punjabi`, `Pranjal Dahiya`, `MC Square`), **Punjabi 320 kbps Crown** (`Karan Aujla`, `Diljit Dosanjh`, `Sidhu Moose Wala`, `Shubh`, `AP Dhillon`, `Arjan Dhillon`, `Guru Randhawa`), Global Pop, & Electronic `320 kbps` catalogs.
- **App-Only Offline Downloads** — Chunked Media3/OkHttp range downloads saved inside private app storage (**Library → Offline**).
- **Public Playlist, Album & Track Link Import** — Paste any public playlist, album, or track link without login or API keys.

```bash
# Build Android APK
./gradlew :app:assembleDebug

# Run or build Windows PC Desktop App
./gradlew :desktop:run
./gradlew :desktop:createDistributable
```

**Versioning rule:** Every update increments the patch version up to `.5` (e.g. `2.1.1 → 2.1.2 → … → 2.1.5`); after `.5`, increment the middle number by `1` and reset the patch to `0` (`2.1.5 → 2.2.0`).

**App created by ryzen.**
