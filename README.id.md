<div align="center">

# XiviX Music

**Pemutar Musik Android Minimalis Bernuansa Midnight Black & Sapphire Blue**

[English](README.md) | **Bahasa Indonesia**

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-0E131E?style=for-the-badge&logo=android&logoColor=4F9CFF)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.21-0E131E?style=for-the-badge&logo=kotlin&logoColor=4F9CFF)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-0E131E?style=for-the-badge&logo=jetpackcompose&logoColor=4F9CFF)
![Media3](https://img.shields.io/badge/Media3-ExoPlayer%201.6.1-0E131E?style=for-the-badge&color=102242)
![License](https://img.shields.io/badge/License-MIT-3B82F6?style=for-the-badge)

<p>
  <a href="https://github.com/mansahx/XiviX/releases/download/XiviX/XiviX.apk">
    <img src="https://img.shields.io/badge/Unduh-XiviX.apk-3B82F6?style=for-the-badge&logo=android&logoColor=white" alt="Unduh XiviX APK" />
  </a>
  <a href="https://github.com/mansahx/XiviX/releases/latest">
    <img src="https://img.shields.io/github/v/release/mansahx/XiviX?label=Rilis%20Terbaru&style=for-the-badge&color=102242&labelColor=0E131E" alt="Rilis Terbaru" />
  </a>
  <a href="https://github.com/mansahx/XiviX/releases">
    <img src="https://img.shields.io/github/downloads/mansahx/XiviX/total?label=Unduhan&style=for-the-badge&color=161E2E&labelColor=0E131E" alt="Total Unduhan" />
  </a>
</p>

</div>

---

> **Catatan Proyek Pribadi:**  
> **XiviX** adalah proyek hobi pribadi yang dibuat murni untuk bersenang-senang, belajar, dan pemakaian personal — **tidak untuk dibagikan ulang secara publik ataupun diperjualbelikan**.

---

## Gambaran Umum

**XiviX Music** adalah aplikasi pemutar musik Android native yang dibangun dari awal menggunakan **Kotlin**, **Jetpack Compose**, dan **AndroidX Media3**. Mengusung identitas visual editorial orisinal **Midnight Black & Sapphire Blue**, XiviX dirancang agar tetap bersih, tajam, nyaman dipandang di layar OLED, serta mendukung streaming musik, lirik live tersinkronisasi, dan unduhan lagu offline tanpa pelacakan atau iklan.

---

## Unduh & Cara Install

Unduh file APK siap pakai langsung dari [GitHub Releases](https://github.com/mansahx/XiviX/releases/latest):

| File | Rilis | Sistem | Tautan Langsung |
| :--- | :--- | :--- | :--- |
| **`XiviX.apk`** | `XiviX 1.0` (`Latest`) | Android 8.0+ (API 26+) | [Unduh XiviX.apk](https://github.com/mansahx/XiviX/releases/download/XiviX/XiviX.apk) |

### Langkah Instalasi
1. Ketuk **[Unduh XiviX.apk](https://github.com/mansahx/XiviX/releases/download/XiviX/XiviX.apk)** di HP Android Anda (atau buka halaman [Releases](https://github.com/mansahx/XiviX/releases)).
2. Buka file `.apk` yang selesai diunduh.
3. Jika diminta, aktifkan izin **Install aplikasi dari sumber tidak dikenal** untuk browser/file manager Anda.
4. Ketuk **Install** lalu buka aplikasi **XiviX**.

---

## Bahasa Desain

Alih-alih memakai warna yang terlalu ramai atau tampilan penuh kartu bertumpuk, XiviX memfokuskan kontras yang tenang, elegan, dan modern:

| Peran Warna | Kode Hex | Penggunaan |
| :--- | :--- | :--- |
| **Obsidian Pitch Black** | `#06080D` | Latar utama aplikasi & bilah navigasi bawah |
| **Midnight Slate** | `#0E131E` | Kartu editorial, spotlight & grup pengaturan |
| **Elevated Slate** | `#161E2E` | Mini player, kotak pencarian & permukaan aktif |
| **Sapphire Blue** | `#4F9CFF` | Aksen utama, tab aktif, garis progres & highlight |
| **Midnight Cobalt** | `#102242` | Sorotan baris lagu aktif & kontainer halus |
| **Ice Blue** | `#93C5FD` | Aksen sekunder lembut |

Tersedia juga opsi **Aksen Dinamis Cover Album** di menu **Pengaturan** apabila Anda ingin nuansa biru-hitam aplikasi ikut beradaptasi secara halus dengan warna sampul lagu yang sedang diputar.

---

## Fitur Lengkap

### 1. Beranda Editorial yang Fresh
- **Grid Pintasan 2×2:** Akses cepat ke *Disukai*, *Unduhan Offline*, *Trending Hits*, dan *Hits Indonesia* langsung di bagian atas layar.
- **Filter Mood & Genre:** Pilihan cepat untuk *Trending*, *Indonesia*, *Pop*, *Lo-Fi*, *Santai*, *Rock*, *Anime*, dan *Jazz*.
- **Kartu Spotlight (*Pilihan Untukmu*):** Kartu horizontal bergaya editorial dengan sampul besar, tombol simpan (`+`), dan tombol putar instan.
- **Carousel *Putar Lagi*:** Deretan sampul album kotak untuk melanjutkan lagu yang baru diputar beserta rekomendasi pilihan.
- **Daftar *Sedang Populer*:** Daftar lagu bersih dengan garis pemisah tipis, penanda status offline, dan menu opsi cepat.

### 2. Pencarian Cerdas & Rekomendasi Real-Time
- **Saran Pencarian Live:** Autocomplete langsung dari endpoint `get_search_suggestions` YouTube Music saat Anda mengetik, lengkap dengan rekomendasi lagu yang bisa langsung diputar.
- **Riwayat Pencarian Interaktif:** Ketuk riwayat untuk mencari ulang, ketuk `↖` untuk mengisi kotak pencarian, hapus satu per satu, atau bersihkan seluruh riwayat dari Pengaturan.
- **Filter Kategori:** Saring hasil pencarian berdasarkan **Semua**, **Lagu**, **Video**, dan **Album**, disertai kartu **Hasil Teratas**.

### 3. Pemutar Sinematik & Lirik Live Tersinkronisasi
- **Mode Layar Penuh (*Full-Bleed*):** Sampul album tampil penuh dari ujung ke ujung dengan gradasi gelap elegan (dapat diubah ke mode berbingkai di Pengaturan).
- **Scrubber Minimalis:** Bilah durasi tipis dengan penunjuk waktu berjalan (`0:09`) dan sisa waktu (`-4:27`).
- **Lirik Live (LRCLIB):** Otomatis mengambil lirik tersinkronisasi (`.lrc`) maupun lirik teks dari `lrclib.net`. Baris lirik aktif muncul langsung di atas judul lagu, serta kartu **Lirik** di bagian bawah bisa diperluas (ketuk baris lirik mana pun untuk langsung melompat ke detik tersebut).
- **Pemutaran Latar Belakang Penuh:** Berjalan di `MediaSessionService` lengkap dengan kontrol notifikasi, layar kunci, *shuffle*, *repeat* (Mati / Semua / Satu), dan **Antrean Putar** yang urutannya bisa diatur naik/turun.

### 4. Unduhan Lagu Offline
- **Unduh Sekali Ketuk:** Unduh lagu lewat menu `⋮` pada setiap baris lagu atau langsung dari tombol **Unduh** di layar *Now Playing* lengkap dengan persentase progres.
- **Downloader Chunk 512 KB:** Mengunduh audio per potongan 512 KB ke penyimpanan privat aplikasi (`filesDir/downloads/`) dengan penulisan file sementara (`.tmp`) yang aman agar file tidak rusak jika koneksi terputus.
- **Pemutaran Offline-First:** Jika file lagu sudah terunduh, `AuraPlaybackService` otomatis memutarnya langsung dari memori lokal (`file://`) secara instan meskipun tanpa koneksi internet.
- **Manajemen Penyimpanan:** Pantau jumlah lagu offline dan total ukuran penyimpanan (MB), hapus satu lagu, atau bersihkan semua unduhan lewat Pengaturan.

### 5. Pustaka & Playlist Lokal
- **Navigasi Kategori Rapi:** Beralih cepat antara *Semua*, *Disukai*, *Terunduh*, *Playlist*, *Top 50 Saya*, *Album*, *Artis*, dan *Terbaru*.
- **Playlist Kustom:** Buat playlist lokal sebanyak yang Anda mau, tambahkan lagu dari layar mana saja, lalu putar semua atau acak.
- **Top 50 Saya:** Menghitung otomatis lagu yang paling sering Anda dengarkan secara lokal.

### 6. Pengaturan Dua Bahasa (Indonesia & English)
- **Ganti Bahasa Instan:** Beralih antara **Bahasa Indonesia** dan **English** kapan saja melalui layar **Pengaturan** — seluruh teks aplikasi langsung berubah tanpa perlu restart.
- **Kontrol Lengkap:** Atur *Aksen Dinamis Cover Album*, *Pemutar Layar Penuh Sinematik*, *Radio Otomatis*, hingga pembersihan unduhan & riwayat.

---

## Cara Kerja Mesin Audio

XiviX memakai alur resolusi berlapis untuk menjaga pemutaran tetap lancar dan meminimalkan error HTTP 403 dari CDN YouTube:

```text
Pengguna mengetuk Putar
   │
   ├─► 1. Cek File Offline Lokal (TrackDownloadManager)
   │       └─ File sudah ada di perangkat? ──► Putar langsung via file:// (0ms, 100% Offline)
   │
   └─► 2. Resolusi Stream Online (StreamResolver + TubeX)
           ├─ Ambil & simpan visitorData segar dari YouTube Music
           ├─ Buat BotGuard PoToken langsung di perangkat (headless WebView)
           ├─ Dekripsi signature & n-parameter menggunakan solver EJS AST
           ├─ Uji byte awal + byte akhir untuk menyaring stream terpotong / 403
           └─ Streaming via BoundedRangeDataSource 512 KB + User-Agent klien yang sesuai
                   └─ Jika tetap terkena HTTP 403/410: tandai klien gagal, rotasi sesi & coba ulang otomatis (maks 3×)
```

---

## Struktur Proyek

```text
app/src/main/java/com/auramusic/app/
├── AuraMusicApplication.kt             # Inisialisasi aplikasi, prewarm TubeX & download manager
├── MainActivity.kt                     # Activity edge-to-edge & izin notifikasi Android 13+
├── data/
│   ├── download/
│   │   └── TrackDownloadManager.kt     # Pengunduh audio offline 512 KB & pengelola file lokal
│   ├── model/
│   │   └── Track.kt                    # Model Track, DownloadedTrack, LocalPlaylist, PlayStat, SearchFilter
│   ├── network/
│   │   ├── LyricsClient.kt             # Pengambil & parser lirik tersinkronisasi LRCLIB (.lrc)
│   │   ├── OkHttpDownloader.kt         # OkHttpClient bersama & adaptor Downloader NewPipe
│   │   ├── StreamResolver.kt           # Resolver multi-klien TubeX + PoToken + probe validasi stream
│   │   └── YouTubeMusicClient.kt       # Pencarian YTM InnerTube, saran live & radio lagu serupa
│   └── storage/
│       └── LocalLibraryStore.kt        # Penyimpanan JSON SharedPreferences untuk pustaka & pengaturan
├── player/
│   ├── AuraPlaybackService.kt          # Media3 MediaSessionService dengan offline-first & failover 403
│   ├── BoundedRangeDataSource.kt       # DataSource pemecah request HTTP Range per 512 KB
│   └── MusicPlayerController.kt        # Kontroler reaktif StateFlow di atas MediaController
└── ui/
    ├── AuraApp.kt                      # Kerangka utama, navigasi, overlay & pemilih playlist
    ├── AuraViewModel.kt                # State management Beranda, Cari, Pustaka, Lirik & Pengaturan
    ├── components/
    │   └── ExpressivePlayerComponents.kt # XivixSeekBar, TrackRow, MiniPlayerBar, EqualizerBars
    ├── i18n/
    │   └── AppStrings.kt               # Kamus teks lengkap Indonesia & English + LocalStrings
    ├── screens/
    │   ├── HomeScreen.kt               # Pintasan 2×2, Spotlight, Putar Lagi & Sedang Populer
    │   ├── SearchScreen.kt             # Saran live, riwayat, filter kategori & Hasil Teratas
    │   ├── LibraryScreen.kt            # Koleksi, pengelola offline, playlist, album & Top 50
    │   ├── NowPlayingSheet.kt          # Pemutar full-bleed/berbingkai & lembar lirik tersinkronisasi
    │   ├── QueueSheet.kt               # Lembar antrean putar yang bisa diatur urutannya
    │   └── SettingsScreen.kt           # Pengaturan bahasa, tampilan, pemutaran & penyimpanan
    └── theme/
        ├── AlbumColorExtractor.kt      # Ekstraktor warna sampul + palet bawaan Hitam & Biru
        └── AuraTheme.kt                # Tema gelap Material 3, tipografi & provider bahasa
```

---

## Teknologi yang Digunakan

| Kategori | Pustaka / Teknologi |
| :--- | :--- |
| **Bahasa Pemrograman** | Kotlin `2.2.21` (Target JVM 21) |
| **Antarmuka (UI)** | Jetpack Compose (BOM `2025.05.00`) + Material 3 |
| **Pemutar Audio** | AndroidX Media3 (`1.6.1` — ExoPlayer, Session, Extractor, OkHttp DataSource) |
| **Ekstraksi Stream** | TubeX (`v1.0.0`) + fallback NewPipeExtractor (`v0.26.1`) |
| **Jaringan & JSON** | OkHttp `4.12.0` + Ktor `3.4.0` + Kotlinx Serialization `1.8.1` |
| **Gambar & Warna** | Coil 3 (`3.2.0`) + AndroidX Palette (`1.0.0`) |
| **Lirik** | API Publik LRCLIB (`lrclib.net`) |
| **Sistem Build** | Gradle Wrapper `9.1.0` + Android Gradle Plugin `8.13.0` |

---

## Cara Build dari Source Code

### Prasyarat
- **JDK 21 atau lebih baru** (mendukung JDK 21 / 24)
- **Android SDK Platform 36** (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)
- Variabel lingkungan `ANDROID_HOME` terpasang (atau tulis `sdk.dir` di `local.properties`)

### Clone & Build

#### Windows (PowerShell)
```powershell
git clone https://github.com/mansahx/XiviX.git
cd XiviX

# Build APK Debug
.\gradlew.bat assembleDebug --no-configuration-cache

# Build APK Release (minify R8 + shrink resources)
.\gradlew.bat assembleRelease --no-configuration-cache
```

#### Linux / macOS
```bash
git clone https://github.com/mansahx/XiviX.git
cd XiviX
chmod +x gradlew

# Build APK Debug
./gradlew assembleDebug --no-configuration-cache

# Build APK Release
./gradlew assembleRelease --no-configuration-cache
```

### Lokasi Hasil APK
- **Debug:** `app/build/outputs/apk/debug/app-debug.apk`
- **Release:** `app/build/outputs/apk/release/app-release.apk`

### Install ke Perangkat via ADB
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Pemecahan Masalah

- **Lagu pertama butuh 2–4 detik saat aplikasi baru dibuka:** Saat startup, *BotGuard PoToken WebView* melakukan *prewarm* di latar belakang. Setelah siap, lagu-lagu berikutnya akan mulai jauh lebih cepat.
- **Error HTTP 403 pada lagu tertentu:** XiviX otomatis mencoba ulang hingga 3 kali dengan merotasi klien dan `visitorData`. Jika IP jaringan sedang dibatasi sementara oleh YouTube, coba alihkan Wi-Fi / data seluler atau tunggu beberapa saat.
- **Lirik tidak muncul untuk lagu tertentu:** Lirik diambil dari `lrclib.net` berdasarkan judul dan artis. Unggahan remix, cover independen, atau mashup mungkin belum memiliki data di LRCLIB.

---

## Penafian & Lisensi

- Proyek ini tidak berafiliasi dengan, disponsori oleh, atau terkait dengan Google LLC, YouTube, maupun YouTube Music.
- Seluruh merek dagang, sampul album, dan konten audio merupakan milik pemegang hak masing-masing.
- Dirilis di bawah [MIT License](LICENSE).
