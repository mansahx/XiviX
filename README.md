# XiviX Music

**English** | [Bahasa Indonesia](README.id.md)

> **Note:**  
> This is a personal hobby project built purely for fun and personal use — not intended for redistribution or commercial sale.

**XiviX** is a modern Android music player built from scratch in **Kotlin** & **Jetpack Compose** featuring an original **Midnight Black & Sapphire Blue** editorial interface.

## Features
- **YouTube Music Streaming:** Search songs, videos, and albums with live YouTube Music suggestions, search history, and auto-play radio queue powered by Media3 ExoPlayer and TubeX (`v1.0.0`).
- **Offline Downloads:** Download tracks in bounded 512 KB chunks for 100% offline playback directly from **Library → Downloaded**.
- **Cinematic Now Playing & Live Lyrics:** Full-bleed album artwork mode (toggleable to framed mode), minimalist scrubber, and live synced lyrics via LRCLIB (`lrclib.net`).
- **Midnight Black & Sapphire Blue UI:** Editorial 2×2 Home shortcut grid, Spotlight hero card, Jump Back In carousel, and optional Dynamic Album Accent tinting.
- **Library & Playlists:** Liked songs, offline downloads, custom local playlists, Top 50 most-played tracker, albums, artists, and recent history.
- **Bilingual Settings (EN / ID):** Instant in-app switching between **English** and **Bahasa Indonesia**, along with appearance, playback, and storage settings.

## Build Requirements
- Android SDK Platform 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)
- JDK 21+
- Gradle Wrapper (`9.1.0`)

## Build APK
```bash
# Debug APK
./gradlew assembleDebug --no-configuration-cache

# Release APK (minified with R8)
./gradlew assembleRelease --no-configuration-cache
```

## License
Licensed under the [MIT License](LICENSE).
