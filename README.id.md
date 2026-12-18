<div align="center">

<img src="docs/assets/banner.jpg" alt="Banner XiviX Music" width="100%" />

# XiviX Music

Pemutar musik Android minimalis yang dibangun dengan Kotlin dan Jetpack Compose.

[English](README.md) | **Bahasa Indonesia**

[![Rilis Terbaru](https://img.shields.io/github/v/release/mansahx/XiviX?label=Rilis&style=flat-square&color=3B82F6)](https://github.com/mansahx/XiviX/releases/latest)
[![Unduhan](https://img.shields.io/github/downloads/mansahx/XiviX/total?label=Unduhan&style=flat-square&color=1E293B)](https://github.com/mansahx/XiviX/releases)
[![Lisensi](https://img.shields.io/badge/Lisensi-GPL--3.0-1E293B?style=flat-square)](LICENSE)

</div>

## Tentang

XiviX Music adalah aplikasi pemutar musik Android yang ditulis dengan Kotlin dan Jetpack Compose (Material 3) dengan tema gelap hitam-biru. Aplikasi ini mendukung pencarian dan pemutaran audio dari YouTube Music melalui AndroidX Media3, lirik tersinkronisasi dan teks biasa dari LRCLIB, unduhan lagu lokal untuk pemutaran offline, serta pergantian bahasa Indonesia dan Inggris langsung di dalam aplikasi.

## Pratinjau

<div align="center">
  <img src="docs/assets/preview.jpg" alt="Pratinjau & Fitur XiviX" width="100%" />
</div>

## Fitur

### Tampilan
- Tema gelap hitam-biru Material 3 (`#06080D` / `#4F9CFF`), dengan opsi aksen dinamis dari warna sampul album.
- Beranda dengan pintasan 2×2 (Disukai, Unduhan, Trending, Indonesia), filter mood, kartu Spotlight, carousel Putar Lagi, dan daftar Populer.
- Pencarian dengan kartu kategori Mood & Genre, saran langsung YouTube Music, riwayat pencarian, 6 filter kategori (Semua, Lagu, Video, Album, Artis, Playlist), hasil terkelompok dengan gulir tanpa batas (*pagination*), halaman detail Artis/Album/Playlist, serta toggle tampilan Daftar/Grid untuk Album.
- Tata letak Now Playing layar penuh (*full-bleed*) atau berbingkai (dapat diubah di Pengaturan) serta bilah mini player.
- Bahasa bawaan Inggris, dengan pergantian instan antara Inggris dan Bahasa Indonesia langsung di dalam aplikasi tanpa perlu restart.

### Pemutaran
- Pemutaran audio di latar belakang menggunakan AndroidX Media3 (`ExoPlayer` + `MediaSessionService`) lengkap dengan notifikasi media dan pengelolaan fokus audio.
- Pengelolaan antrean putar: putar berikutnya, tambah ke antrean, ubah urutan, hapus item, bersihkan antrean, acak, dan ulangi (Mati / Semua / Satu).
- Opsi radio otomatis yang menambahkan lagu terkait dari YouTube Music ke antrean.
- Lirik tersinkronisasi (`.lrc`) dan teks biasa dari LRCLIB dengan pencocokan durasi, pratinjau baris aktif, gulir otomatis ke baris yang sedang diputar, serta ketuk baris untuk melompat ke detik lagu.
- Resolusi stream multi-klien lewat TubeX (dengan fallback NewPipeExtractor), *prefetch* lagu berikutnya, streaming HTTP *bounded-range* 512 KB, dan coba ulang otomatis saat HTTP 403/410/404.
- Build rilis menyertakan ART Baseline Profile (`profileinstaller`) untuk waktu buka lebih cepat dan guliran lebih mulus.

### Offline & Pustaka
- Unduh lagu ke penyimpanan privat aplikasi dengan indikator progres, dukungan batal unduhan, verifikasi kelengkapan ukuran file, dan pemutaran otomatis dari file lokal saat tersedia.
- Tampilan Pustaka untuk Semua, Disukai, Terunduh, Playlist, Top 50, Album (dengan toggle Daftar/Grid), Artis, dan Terbaru.
- Playlist lokal (buat, tambah lagu, putar, acak, hapus) dan pencatatan jumlah putar lokal untuk Top 50.
- Kontrol penyimpanan di Pengaturan untuk melihat pemakaian ruang offline, menghapus semua unduhan, atau menghapus riwayat pencarian.

## Unduh & Pasang

Membutuhkan **Android 8.0 (API 26) atau lebih baru**.

1. Unduh APK terbaru dari [GitHub Releases](https://github.com/mansahx/XiviX/releases).
2. Buka file `.apk` yang telah diunduh di perangkat Anda.
3. Aktifkan izin **Install aplikasi tidak dikenal** untuk browser atau pengelola file jika diminta.
4. Ketuk **Pasang**.

## Build dari Source

### Prasyarat
- JDK 21 atau lebih baru
- Android SDK Platform 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)
- Variabel `ANDROID_HOME` terpasang, atau `sdk.dir` diatur di `local.properties`

### Perintah Build
```bash
git clone https://github.com/mansahx/XiviX.git
cd XiviX

# Pengujian unit
./gradlew testDebugUnitTest --no-configuration-cache

# APK Debug (applicationId: com.xivix.music.debug)
./gradlew assembleDebug --no-configuration-cache

# APK Release (applicationId: com.xivix.music, minify R8 + Baseline Profile)
# Salin keystore.properties.example ke keystore.properties (atau atur env var XIVIX_*) untuk penandatanganan
./gradlew assembleRelease --no-configuration-cache
```

Di Windows PowerShell, gunakan `.\gradlew.bat` sebagai pengganti `./gradlew`.

File APK hasil build tersimpan di:
- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

## Kontribusi

Kontribusi dan laporan bug terbuka untuk siapa saja:

1. Buat *issue* untuk melaporkan bug atau mengusulkan fitur.
2. *Fork* repositori ini dan buat branch baru dari `main`.
3. Pastikan perubahan berhasil di-build dengan `./gradlew assembleDebug --no-configuration-cache`.
4. Ajukan *pull request*.

## Privasi

- **YouTube / YouTube Music:** Kueri pencarian, saran langsung, lagu terkait, permintaan visitor ID, permintaan WebView BotGuard PoToken di perangkat, serta aliran audio terhubung langsung ke YouTube / YouTube Music (`music.youtube.com`, `youtubei.googleapis.com`, `googlevideo.com`).
- **LRCLIB:** Judul lagu, nama artis, dan durasi lagu dikirim ke `lrclib.net` untuk mengambil lirik.
- **Sampul Album:** Gambar sampul dimuat langsung melalui HTTPS menggunakan Coil.
- **Penyimpanan Lokal:** Lagu disukai, playlist, riwayat putar, jumlah putar, riwayat pencarian, pengaturan, dan file audio unduhan disimpan secara lokal di perangkat (`SharedPreferences` dan penyimpanan privat aplikasi). Tidak ada SDK analitik atau iklan yang disertakan di dalam aplikasi.

## Penafian

Proyek ini dibuat semata-mata untuk belajar serta menguji dan mengukur sejauh mana kemampuan pengembangan aplikasi — belajar dan menguji *skill* adalah tujuan utamanya.

XiviX Music adalah proyek independen dan tidak disponsori, berafiliasi, didanai, diotorisasi, maupun didukung oleh Google LLC, YouTube, YouTube Music, atau penyedia konten mana pun. Seluruh lagu, konten, dan merek dagang yang diakses melalui aplikasi ini tetap merupakan kekayaan intelektual pemiliknya masing-masing. Memutar atau mengunduh konten dari YouTube melalui klien pihak ketiga dapat melanggar Ketentuan Layanan YouTube. XiviX Music tidak bertanggung jawab atas segala pelanggaran hak cipta atau hak kekayaan intelektual lainnya yang mungkin timbul dari penggunaan lagu maupun konten yang tersedia melalui aplikasi ini.

Perangkat lunak ini dirilis **"sebagaimana adanya" (*as-is*)**, tanpa jaminan, tanggung jawab, atau liabilitas dalam bentuk apa pun. Dalam keadaan apa pun, pembuat perangkat lunak ini tidak bertanggung jawab atas segala kerugian khusus, konsekuensial, insidental, atau tidak langsung (termasuk, tanpa batasan, kerugian finansial lainnya) yang timbul akibat penggunaan atau ketidakmampuan menggunakan produk ini, meskipun pembuat menyadari kemungkinan terjadinya kerugian atau cacat yang diketahui. Pengguna bertanggung jawab penuh atas penggunaan aplikasi ini.

## Lisensi

Repositori ini menggunakan [GNU General Public License v3.0 (GPL-3.0)](LICENSE).

## Kredit

- [TubeX](https://github.com/ViviMusicGroup/tubex) — resolusi stream YouTube, solver cipher EJS, dan helper PoToken di perangkat
- [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) — fallback pencarian dan ekstraksi stream
- [LRCLIB](https://lrclib.net) — API lirik tersinkronisasi dan teks biasa
- [AndroidX Media3](https://developer.android.com/media/media3) — pemutaran ExoPlayer dan MediaSession
- [Jetpack Compose & Material 3](https://developer.android.com/compose) — framework UI deklaratif
- [OkHttp](https://square.github.io/okhttp/) & [Ktor](https://ktor.io/) — pustaka jaringan HTTP
- [Coil](https://coil-kt.github.io/coil/) & [AndroidX Palette](https://developer.android.com/jetpack/androidx/releases/palette) — pemuatan gambar dan ekstraksi warna sampul
- [Kotlinx Serialization & Coroutines](https://github.com/Kotlin) — parsing JSON dan konkurensi asinkron
- [Timber](https://github.com/JakeWharton/timber) — logging
