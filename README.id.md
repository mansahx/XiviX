# XiviX Music

[English](README.md) | **Bahasa Indonesia**

> **Catatan:**  
> Ini adalah proyek pribadi yang dibuat murni untuk bersenang-senang dan penggunaan personal — tidak untuk dibagikan ulang ataupun diperjualbelikan.

**XiviX** adalah aplikasi pemutar musik Android modern yang dibangun dari awal menggunakan **Kotlin** & **Jetpack Compose** dengan desain editorial orisinal bernuansa **Midnight Black & Sapphire Blue**.

## Fitur Utama
- **Streaming YouTube Music:** Pencarian lagu, video, dan album dengan saran pencarian (*live suggestions*), riwayat pencarian, serta antrean radio otomatis menggunakan Media3 ExoPlayer dan TubeX (`v1.0.0`).
- **Unduhan Offline:** Unduh lagu dalam potongan *bounded range* 512 KB untuk pemutaran 100% offline langsung dari **Pustaka → Terunduh**.
- **Pemutar Sinematik & Lirik Live:** Mode sampul album layar penuh (*full-bleed*) yang bisa dialihkan ke mode berbingkai (*framed*), scrubber minimalis, dan lirik tersinkronisasi dari LRCLIB (`lrclib.net`).
- **Tampilan Midnight Black & Sapphire Blue:** Grid pintasan 2×2 di Beranda, kartu Spotlight (*Pilihan Untukmu*), carousel *Putar Lagi*, serta opsi *Aksen Dinamis Cover Album*.
- **Pustaka & Playlist:** Lagu Disukai, Unduhan Offline, playlist lokal kustom, pelacak Top 50 paling sering diputar, Album, Artis, dan Riwayat Terbaru.
- **Pengaturan Dua Bahasa (ID / EN):** Perpindahan bahasa langsung di dalam aplikasi antara **Bahasa Indonesia** dan **English**, lengkap dengan pengaturan tampilan, pemutaran, dan penyimpanan.

## Kebutuhan Build
- Android SDK Platform 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)
- JDK 21+
- Gradle Wrapper (`9.1.0`)

## Cara Build APK
```bash
# APK Debug
./gradlew assembleDebug --no-configuration-cache

# APK Release (diperkecil dengan R8)
./gradlew assembleRelease --no-configuration-cache
```

## Lisensi
Proyek ini menggunakan [MIT License](LICENSE).
