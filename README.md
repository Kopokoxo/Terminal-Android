# JackTerm

**JackTerm** adalah aplikasi emulator terminal Android bergaya klasik yang terinspirasi dari **Jackpal Android Terminal Emulator**. Dibangun menggunakan **Kotlin**, **Jetpack Compose**, dan **Material Design 3**.

## Fitur Utama

- **Shell Lokal Nyata**: Menjalankan sesi `/system/bin/sh` langsung di perangkat secara streaming dengan pelacakan direktori kerja (`pwd`) dan kode keluar perintah secara real-time.
- **Banyak Jendela Terminal (Multi-Window)**: Buka beberapa sesi shell independen secara bersamaan, berpindah lewat daftar jendela dengan pratinjau output terakhir, serta tutup jendela yang tidak diperlukan.
- **Parser ANSI / VT100 & xterm**: Mendukung 16 warna ANSI standar dan terang, palet 256 warna, warna TrueColor 24-bit, serta gaya teks tebal, redup, miring, garis bawah, dan inverse.
- **Bar Tombol Khusus**: Pintasan sentuh cepat (`ESC`, `TAB`, `CTRL`, `ALT`, panah riwayat & kursor, `HOME`, `END`, `^C`, `^D`, `^L`, dan simbol shell) dengan umpan balik getar dan dukungan *sticky modifier* `CTRL`/`ALT`.
- **Autocompletion & Riwayat Perintah**: Tekan `TAB` untuk melengkapi nama file/direktori atau perintah shell, dan gunakan tombol panah `↑`/`↓` untuk menavigasi riwayat perintah yang tersimpan.
- **Pencarian, Seleksi, & Berbagi**: Cari teks di dalam buffer scrollback, aktifkan mode seleksi teks untuk menyalin sebagian, salin seluruh output, tempel dari papan klip, atau bagikan log terminal ke aplikasi lain.
- **Pintasan Perintah Cepat**: Kumpulan perintah siap pakai (`ls -la`, `uname -a`, `id`, `df -h`, `ps`, `env`, dan lainnya) untuk langsung dijalankan dalam satu ketukan.
- **Zoom Cubit (Pinch-to-Zoom)**: Sesuaikan ukuran font terminal langsung di layar menggunakan gestur cubit dua jari.
- **Preferensi Lengkap**:
  - 8 skema warna klasik (Hijau di Hitam, Putih di Hitam/Jackpal, Hitam di Putih, Amber CRT, Solarized Dark, Solarized Light, Linux Console, dan Dracula).
  - Ukuran font (`8 sp` – `24 sp`), gaya kursor (`Blok`, `Garis Bawah`, `Batang`), kursor berkedip, bungkus baris (*line wrap*), jarak baris rapat, dan batas scrollback (`500` – `5000` baris).
  - Konfigurasi path shell, tipe `$TERM`, perintah awal otomatis, banner sambutan, perilaku tombol kembali, layar tetap menyala, dan mode layar penuh.
  - Seluruh preferensi dan riwayat perintah tersimpan otomatis menggunakan **Jetpack DataStore**.

## Rilis Otomatis

Setiap pembaruan yang dikirim ke branch utama (`main` atau `master`) akan otomatis dibangun menjadi file APK dan dipublikasikan di halaman **Releases** repositori ini melalui GitHub Actions.

## Persyaratan Minimum

- **Android 7.0 (API 24)** atau lebih baru
