<div align="center">

<img src="docs/assets/banner.jpg" alt="XiviX Music Banner" width="100%" />

# XiviX Music

A minimalist Android music player built with Kotlin and Jetpack Compose.

**English** | [Bahasa Indonesia](README.id.md)

[![Latest Release](https://img.shields.io/github/v/release/mansahx/XiviX?label=Release&style=flat-square&color=3B82F6)](https://github.com/mansahx/XiviX/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/mansahx/XiviX/total?label=Downloads&style=flat-square&color=1E293B)](https://github.com/mansahx/XiviX/releases)
[![License](https://img.shields.io/badge/License-GPL--3.0-1E293B?style=flat-square)](LICENSE)

</div>

## About

XiviX Music is an Android music client written in Kotlin and Jetpack Compose (Material 3) with a dark black-and-blue theme. It supports searching and streaming audio from YouTube Music via AndroidX Media3, fetching synced and plain lyrics from LRCLIB, downloading tracks for offline playback, and switching between English and Bahasa Indonesia in-app.

## Preview

<div align="center">
  <img src="docs/assets/preview.jpg" alt="XiviX Preview & Features" width="100%" />
</div>

## Features

### Interface
- Dark black-and-blue Material 3 theme (`#06080D` / `#4F9CFF`), with an optional dynamic album accent extracted from cover art.
- Home screen with 2×2 shortcuts (Liked, Downloads, Trending, Indonesia), mood filters, Spotlight card, Jump Back In carousel, and Popular list.
- Search with Mood & Genre browse cards, live YouTube Music suggestions, search history, 6 category filters (All, Songs, Videos, Albums, Artists, Playlists), grouped results with infinite scroll, Artist/Album/Playlist detail pages, and List/Grid view toggle for Albums.
- Full-bleed or framed Now Playing layout (toggleable in Settings) and persistent mini player bar.
- Defaults to English, with instant in-app switching between English and Bahasa Indonesia without restarting.

### Playback
- Background audio playback via AndroidX Media3 (`ExoPlayer` + `MediaSessionService`) with media notifications and audio focus handling.
- Play queue management: play next, add to queue, reorder, remove items, clear upcoming, shuffle, and repeat (Off / All / One).
- Optional auto-play radio that appends related YouTube Music tracks to the queue.
- Synced (`.lrc`) and plain lyrics from LRCLIB with duration-aware matching, live line preview, auto-scrolling active line, and tap-to-seek in the lyrics sheet.
- Multi-client stream resolution via TubeX (with NewPipeExtractor fallback), next-track prefetching, 512 KB bounded-range HTTP streaming, and automatic retry on HTTP 403/410/404.
- Release builds ship with an ART Baseline Profile (`profileinstaller`) for faster cold startup and smoother scrolling.

### Offline & Library
- Download tracks to private app storage with progress tracking, cancel support, file-size completeness verification, and automatic offline-first playback.
- Library views for All, Liked, Downloaded, Playlists, Top 50, Albums (with List/Grid toggle), Artists, and Recent.
- Local playlists (create, add tracks, play, shuffle, delete) and local play-count tracking for Top 50.
- Storage controls in Settings to inspect offline usage, clear all downloads, or clear search history.

## Download & Install

Requires **Android 8.0 (API 26) or higher**.

1. Download the latest APK from [GitHub Releases](https://github.com/mansahx/XiviX/releases).
2. Open the downloaded `.apk` file on your device.
3. Allow **Install unknown apps** for your browser or file manager if prompted.
4. Tap **Install**.

## Build from Source

### Prerequisites
- JDK 21 or newer
- Android SDK Platform 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)
- `ANDROID_HOME` set, or `sdk.dir` defined in `local.properties`

### Build Commands
```bash
git clone https://github.com/mansahx/XiviX.git
cd XiviX

# Unit tests
./gradlew testDebugUnitTest --no-configuration-cache

# Debug APK (applicationId: com.xivix.music.debug)
./gradlew assembleDebug --no-configuration-cache

# Release APK (applicationId: com.xivix.music, R8 minified + Baseline Profile)
# Copy keystore.properties.example to keystore.properties (or set XIVIX_* env vars) to sign
./gradlew assembleRelease --no-configuration-cache
```

On Windows PowerShell, use `.\gradlew.bat` instead of `./gradlew`.

Generated APKs are placed in:
- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

## Contributing

Contributions and bug reports are welcome:

1. Open an issue describing the bug or feature idea.
2. Fork the repository and create a branch from `main`.
3. Verify your changes compile cleanly with `./gradlew assembleDebug --no-configuration-cache`.
4. Submit a pull request.

## Privacy

- **YouTube / YouTube Music:** Search queries, live suggestions, related tracks, visitor ID requests, on-device BotGuard PoToken WebView requests, and audio streams connect directly to YouTube / YouTube Music (`music.youtube.com`, `youtubei.googleapis.com`, `googlevideo.com`).
- **LRCLIB:** Track title, artist name, and track duration are sent to `lrclib.net` to retrieve lyrics.
- **Artwork:** Cover images are fetched directly over HTTPS via Coil.
- **Local storage:** Liked songs, playlists, recent tracks, play counts, search history, settings, and downloaded audio files are stored locally on the device (`SharedPreferences` and app private storage). No analytics or advertising SDKs are included in the app.

## Disclaimer

This project was created strictly for learning and to test and measure personal development skills — learning and skill benchmarking are its sole intentions.

XiviX Music is an independent project and is not sponsored by, affiliated with, funded by, authorized, or endorsed by Google LLC, YouTube, YouTube Music, or any content provider. All songs, content, and trademarks accessed through this app remain the intellectual property of their respective owners. Streaming or downloading content from YouTube using third-party clients may violate YouTube's Terms of Service. XiviX Music is not responsible for any infringement of copyright or other intellectual property rights that may result from the use of songs or other content available through this app.

This software is released **"as-is"**, without any warranty, responsibility, or liability. In no event shall the author of this software be liable for any special, consequential, incidental, or indirect damages whatsoever (including, without limitation, any other pecuniary loss) arising out of the use of or inability to use this product, even if the author is aware of the possibility of such damages or known defects. You are solely responsible for how you use this application.

## License

This repository is licensed under the [GNU General Public License v3.0 (GPL-3.0)](LICENSE).

## Credits

- [TubeX](https://github.com/ViviMusicGroup/tubex) — YouTube stream resolution, EJS cipher solver, and on-device PoToken helper
- [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) — fallback search and stream extraction
- [LRCLIB](https://lrclib.net) — synced and plain lyrics API
- [AndroidX Media3](https://developer.android.com/media/media3) — ExoPlayer and MediaSession playback
- [Jetpack Compose & Material 3](https://developer.android.com/compose) — declarative UI framework
- [OkHttp](https://square.github.io/okhttp/) & [Ktor](https://ktor.io/) — HTTP networking
- [Coil](https://coil-kt.github.io/coil/) & [AndroidX Palette](https://developer.android.com/jetpack/androidx/releases/palette) — image loading and album color extraction
- [Kotlinx Serialization & Coroutines](https://github.com/Kotlin) — JSON parsing and async concurrency
- [Timber](https://github.com/JakeWharton/timber) — logging
