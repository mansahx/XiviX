<div align="center">

# XiviX Music

**A Minimalist, Midnight Black & Sapphire Blue Music Player for Android**

**English** | [Bahasa Indonesia](README.id.md)

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-0E131E?style=for-the-badge&logo=android&logoColor=4F9CFF)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-0E131E?style=for-the-badge&logo=kotlin&logoColor=4F9CFF)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-0E131E?style=for-the-badge&logo=jetpackcompose&logoColor=4F9CFF)
![Media3](https://img.shields.io/badge/Media3-ExoPlayer%201.6.1-0E131E?style=for-the-badge&color=102242)
![License](https://img.shields.io/badge/License-MIT-3B82F6?style=for-the-badge)

<p>
  <a href="https://github.com/mansahx/XiviX/releases/download/XiviX/XiviX.apk">
    <img src="https://img.shields.io/badge/Download-XiviX.apk-3B82F6?style=for-the-badge&logo=android&logoColor=white" alt="Download XiviX APK" />
  </a>
  <a href="https://github.com/mansahx/XiviX/releases/latest">
    <img src="https://img.shields.io/github/v/release/mansahx/XiviX?label=Latest%20Release&style=for-the-badge&color=102242&labelColor=0E131E" alt="Latest Release" />
  </a>
  <a href="https://github.com/mansahx/XiviX/releases">
    <img src="https://img.shields.io/github/downloads/mansahx/XiviX/total?label=Downloads&style=for-the-badge&color=161E2E&labelColor=0E131E" alt="Total Downloads" />
  </a>
</p>

</div>

---

> **Personal Project Note:**  
> **XiviX** is a personal hobby project built purely for fun, learning, and personal listening — it is **not intended for public redistribution or commercial sale**.

---

## Overview

**XiviX Music** is a native Android music streaming and offline playback client built from the ground up with **Kotlin**, **Jetpack Compose**, and **AndroidX Media3**. Designed around an original **Midnight Black & Sapphire Blue** editorial visual system, XiviX focuses on crisp typography, clean visual hierarchy, fluid background playback, live synced lyrics, and true offline track downloads — all packed into a lightweight, privacy-friendly app with zero telemetry.

---

## Download & Installation

Get the latest pre-built APK directly from [GitHub Releases](https://github.com/mansahx/XiviX/releases/latest):

| File | Release | Platform | Direct Link |
| :--- | :--- | :--- | :--- |
| **`XiviX.apk`** | `XiviX 1.0` (`Latest`) | Android 8.0+ (API 26+) | [Download XiviX.apk](https://github.com/mansahx/XiviX/releases/download/XiviX/XiviX.apk) |

### How to Install
1. Tap **[Download XiviX.apk](https://github.com/mansahx/XiviX/releases/download/XiviX/XiviX.apk)** on your Android device (or browse [Releases](https://github.com/mansahx/XiviX/releases)).
2. Open the downloaded `.apk` file.
3. If prompted, enable **Install unknown apps** for your browser or file manager.
4. Tap **Install** and launch **XiviX**.

---

## Design Language

Rather than relying on cluttered surfaces or overly saturated themes, XiviX uses a calm, high-contrast studio palette designed for OLED screens and nighttime listening:

| Role | Hex | Usage |
| :--- | :--- | :--- |
| **Obsidian Pitch Black** | `#06080D` | Primary app canvas & navigation dock |
| **Midnight Slate** | `#0E131E` | Editorial cards, spotlight containers & settings groups |
| **Elevated Slate** | `#161E2E` | Mini player dock, search bar & active surfaces |
| **Sapphire Blue** | `#4F9CFF` | Primary accent, active tabs, progress arcs & highlights |
| **Midnight Cobalt** | `#102242` | Subtle active row highlights & tinted containers |
| **Ice Blue** | `#93C5FD` | Secondary soft highlights |

An optional **Dynamic Album Accent** toggle is also available in **Settings** if you want the black-and-blue theme to softly adapt to the artwork of the currently playing song.

---

## Key Features

### 1. Editorial Home Experience
- **2×2 Quick Shortcut Grid:** Instant access to *Liked Songs*, *Offline Downloads*, *Trending Hits*, and *Indonesia Hits* right at the top of the screen.
- **Mood & Genre Pills:** Switch cleanly across *Trending*, *Indonesia*, *Pop*, *Lo-Fi*, *Chill*, *Rock*, *Anime*, and *Jazz*.
- **Spotlight Hero Card (*You might like*):** Highlighted horizontal editorial card with quick-save (`+`) and instant play actions.
- **Jump Back In Carousel:** Horizontal square-artwork strip combining your recently played tracks and fresh recommendations.
- **Popular Now Feed:** Clean, divider-separated track list with inline offline badges and quick action menus.

### 2. Smart Search & Live Recommendations
- **Real-Time YouTube Music Suggestions:** Debounced autocomplete powered directly by YouTube Music's `get_search_suggestions` endpoint as you type, plus instant playable track recommendations.
- **Search History Management:** Tap any past query to search immediately, tap `↖` to edit it in the search box, remove individual items, or wipe the entire history from Settings.
- **Category Filtering:** Filter results across **All**, **Songs**, **Videos**, and **Albums**, complete with a highlighted **Top Result** card.

### 3. Cinematic Now Playing & Live Synced Lyrics
- **Full-Bleed Backdrop Mode:** Edge-to-edge album art with a calibrated dark gradient scrim for crystal-clear legibility (can be toggled to **Framed Studio Mode** in Settings).
- **Minimalist Scrubber:** Clean thin seek bar displaying both elapsed time (`0:09`) and remaining time (`-4:27`).
- **Live Synced Lyrics:** Automatically fetches timestamped `.lrc` and plain lyrics from **LRCLIB** (`lrclib.net`). Displays the active lyric line directly above the track info and includes an expandable full-screen **Lyrics Sheet** where tapping any line jumps straight to that timestamp.
- **Background Playback & Media Controls:** Powered by a foreground `MediaSessionService` with lock-screen controls, notification controls, audio focus handling, shuffle, repeat (Off / All / One), and a reorderable **Play Queue**.

### 4. True Offline Downloads
- **One-Tap Download:** Download any song from the `⋮` track menu or directly inside the **Now Playing** screen with live percentage progress indicators.
- **512 KB Bounded Chunk Downloader:** Downloads audio cleanly in 512 KB byte-range segments to private app storage (`filesDir/downloads/`) using atomic `.tmp` writes so interrupted downloads never corrupt files.
- **Offline-First Playback:** Whenever a track exists locally, `AuraPlaybackService` automatically plays directly from local disk (`file://`) with zero buffering and zero internet required.
- **Storage Management:** View total downloaded track count and disk usage, delete individual tracks, or clear all downloads in one tap from Settings.

### 5. Organized Personal Library
- **Filterable Views:** Switch smoothly between *All*, *Liked*, *Downloaded*, *Playlists*, *Top 50*, *Albums*, *Artists*, and *Recent*.
- **Local Playlists:** Create custom playlists, add tracks from anywhere in the app, and play or shuffle entire playlists.
- **My Top 50:** Automatically tracks your local play counts and ranks your most-listened tracks.

### 6. Bilingual Settings (English & Bahasa Indonesia)
- **Instant Language Switching:** Switch between **Bahasa Indonesia** and **English** inside **Settings** with immediate live UI updates — no app restart required.
- **Customizable Behavior:** Toggle *Dynamic Album Accent*, *Cinematic Full-Bleed Player*, and *Auto-Play Radio* independently.

---

## How the Audio Engine Works

XiviX uses a resilient, multi-stage resolution pipeline built to handle YouTube's modern stream restrictions cleanly:

```text
User taps Play
   │
   ├─► 1. Local Offline Check (TrackDownloadManager)
   │       └─ File exists on disk? ──► Play directly via file:// (0ms, 100% Offline)
   │
   └─► 2. Online Stream Resolution (StreamResolver + TubeX)
           ├─ Fetch & cache fresh YouTube Music visitorData
           ├─ Generate on-device BotGuard PoToken (headless WebView)
           ├─ Solve signature & n-parameter via EJS AST solver
           ├─ Probe start + tail byte ranges to filter truncated/403 streams
           └─ Stream via 512 KB BoundedRangeDataSource + exact client User-Agent
                   └─ On HTTP 403/410: mark client failed, rotate session & auto-retry (up to 3×)
```

---

## Project Structure

```text
app/src/main/java/com/auramusic/app/
├── AuraMusicApplication.kt             # App entry point, TubeX prewarm & download manager
├── MainActivity.kt                     # Edge-to-edge activity & Android 13+ notification permission
├── data/
│   ├── download/
│   │   └── TrackDownloadManager.kt     # 512 KB chunked offline audio downloader & storage manager
│   ├── model/
│   │   └── Track.kt                    # Track, DownloadedTrack, LocalPlaylist, PlayStat, SearchFilter
│   ├── network/
│   │   ├── LyricsClient.kt             # LRCLIB synced (.lrc) & plain lyrics fetcher/parser
│   │   ├── OkHttpDownloader.kt         # Shared OkHttpClient & NewPipe Downloader bridge
│   │   ├── StreamResolver.kt           # TubeX + PoToken + multi-client resolver & tail prober
│   │   └── YouTubeMusicClient.kt       # YTM InnerTube search, live suggestions & up-next radio
│   └── storage/
│       └── LocalLibraryStore.kt        # JSON SharedPreferences store for library & app settings
├── player/
│   ├── AuraPlaybackService.kt          # Media3 MediaSessionService with offline-first & 403 failover
│   ├── BoundedRangeDataSource.kt       # Seamless 512 KB HTTP byte-range chunking DataSource
│   └── MusicPlayerController.kt        # Reactive StateFlow wrapper around MediaController
└── ui/
    ├── AuraApp.kt                      # Root scaffold, navigation, overlays & playlist picker
    ├── AuraViewModel.kt                # State management for Home, Search, Library, Lyrics & Settings
    ├── components/
    │   └── ExpressivePlayerComponents.kt # XivixSeekBar, TrackRow, MiniPlayerBar, EqualizerBars
    ├── i18n/
    │   └── AppStrings.kt               # Full Indonesian & English string tables + LocalStrings
    ├── screens/
    │   ├── HomeScreen.kt               # 2×2 shortcuts, Spotlight hero, Jump Back In & Popular feed
    │   ├── SearchScreen.kt             # Live suggestions, history, category filters & Top Result
    │   ├── LibraryScreen.kt            # Collections, offline manager, playlists, albums & Top 50
    │   ├── NowPlayingSheet.kt          # Full-bleed/framed player & interactive synced lyrics sheet
    │   ├── QueueSheet.kt               # Reorderable queue modal sheet
    │   └── SettingsScreen.kt           # Language switcher, appearance, playback & storage settings
    └── theme/
        ├── AlbumColorExtractor.kt      # Palette extractor + Midnight Black & Sapphire Blue defaults
        └── AuraTheme.kt                # Material 3 dark color scheme, typography & Localization provider
```

---

## Tech Stack

| Category | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.2.21` (JVM Target 21) |
| **UI Toolkit** | Jetpack Compose (BOM `2025.05.00`) + Material 3 |
| **Audio Playback** | AndroidX Media3 (`1.6.1` — ExoPlayer, Session, Extractor, OkHttp DataSource) |
| **Stream Extraction** | TubeX (`v1.0.0`) + NewPipeExtractor (`v0.26.1`) fallback |
| **Networking** | OkHttp `4.12.0` + Ktor `3.4.0` + Kotlinx Serialization `1.8.1` |
| **Image & Color** | Coil 3 (`3.2.0`) + AndroidX Palette (`1.0.0`) |
| **Lyrics** | LRCLIB Public API (`lrclib.net`) |
| **Build System** | Gradle Wrapper `9.1.0` + Android Gradle Plugin `8.13.0` |

---

## Building from Source

### Prerequisites
- **JDK 21 or newer** (JDK 21 / 24 supported)
- **Android SDK Platform 36** (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)
- `ANDROID_HOME` environment variable set (or `sdk.dir` configured in `local.properties`)

### Clone & Build

#### Windows (PowerShell)
```powershell
git clone https://github.com/mansahx/XiviX.git
cd XiviX

# Build Debug APK
.\gradlew.bat assembleDebug --no-configuration-cache

# Build Release APK (R8 minified & resource-shrunk)
.\gradlew.bat assembleRelease --no-configuration-cache
```

#### Linux / macOS
```bash
git clone https://github.com/mansahx/XiviX.git
cd XiviX
chmod +x gradlew

# Build Debug APK
./gradlew assembleDebug --no-configuration-cache

# Build Release APK
./gradlew assembleRelease --no-configuration-cache
```

### Output APKs
- **Debug:** `app/build/outputs/apk/debug/app-debug.apk`
- **Release:** `app/build/outputs/apk/release/app-release.apk`

### Install via ADB
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Troubleshooting

- **First playback takes 2–4 seconds on a cold launch:** On initial startup, the on-device BotGuard PoToken WebView warms up in the background. Subsequent tracks start much faster.
- **HTTP 403 on a specific track:** XiviX automatically rotates YouTube clients and `visitorData` up to 3 times. If your network or IP is temporarily rate-limited by YouTube, try toggling Wi-Fi / mobile data or waiting a minute.
- **Lyrics not showing for a track:** Lyrics are fetched from `lrclib.net` based on the song title and artist. Niche uploads, remixes, or DJ mixes may not have entries in LRCLIB yet.

---

## Disclaimer & License

- This project is not affiliated with, endorsed by, or associated with Google LLC, YouTube, or YouTube Music.
- All trademarks, album artwork, and audio content belong to their respective owners.
- Released under the [MIT License](LICENSE).
