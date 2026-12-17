# XiviX Music

> **Note / Catatan:**  
> Proyek ini adalah **proyek pribadi untuk bersenang-senang** (*personal project for fun*), **tidak untuk dibagikan ulang atau diperjualbelikan** (*not for redistribution or commercial sale*).  
> **Code Copyright © 2026 mansahx.** All rights reserved.

Modern Android music player built in **Kotlin** & **Jetpack Compose** with an original **Midnight Black & Sapphire Blue** editorial aesthetic.

## Features
- **YouTube Music Streaming:** Search songs, videos, and albums with live YouTube Music suggestions, search history, and auto-play radio queue powered by Media3 ExoPlayer + TubeX (`v1.0.0`).
- **Offline Downloads:** Download tracks in bounded 512 KB chunks for 100% offline playback directly from **Library → Downloaded**.
- **Cinematic Now Playing & Live Lyrics:** Full-bleed album artwork mode (toggleable to framed mode), minimal scrubber, and live synced lyrics via LRCLIB (`lrclib.net`).
- **Editorial Midnight Black & Sapphire Blue UI:** 2×2 Home shortcut grid, Spotlight hero card, Jump Back In carousel, and optional Dynamic Album Accent tinting.
- **Library & Playlists:** Liked songs, offline downloads, custom local playlists, Top 50 most-played tracker, albums, artists, and recent history.
- **Bilingual Settings (ID / EN):** Instant in-app language switching between **Bahasa Indonesia** and **English**, plus appearance, playback, and storage controls.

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

---

**Disclaimer & Copyright:**  
Ini adalah proyek pribadi yang dibuat murni untuk bersenang-senang dan penggunaan personal, tidak untuk dibagikan secara publik ataupun diperjualbelikan.  
Code Copyright © 2026 **mansahx**.
