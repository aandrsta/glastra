# Glastra

Launcher Android dengan tampilan kaca transparan yang bisa kamu sesuaikan. Dibuat dengan Kotlin dan Jetpack Compose untuk Android 13 ke atas.

<p align="center">
  <a href="docs/screenshots/beranda.png"><img src="docs/screenshots/beranda.png" width="31%" alt="Beranda Glastra dengan wallpaper siang dan dock transparan"></a>
  <a href="docs/screenshots/grid.png"><img src="docs/screenshots/grid.png" width="31%" alt="Pengaturan grid Beranda, jarak ikon, dan jumlah baris"></a>
  <a href="docs/screenshots/wallpaper.png"><img src="docs/screenshots/wallpaper.png" width="31%" alt="Pratinjau wallpaper malam dan pilihan profil wallpaper"></a>
</p>

## Fitur unggulan

- Atur ikon, wallpaper, grid, dan dock di Beranda.
- Cari aplikasi dan susun folder di Beranda maupun Pustaka.
- Tampilkan foto favorit dalam widget 2 × 2, 4 × 4, atau ukuran kustom.
- Tambahkan widget Daeri jika aplikasinya terpasang.
- Sesuaikan bilah status dan animasi.
- Buka Pusat Kontrol dari Beranda, pilih susunan tombol, dan tambahkan pintasan aplikasi.

## Aktivitas dan widget · 1.1.0

<p align="center">
  <img src="docs/screenshots/aktivitas-langsung.png" width="31%" alt="Kapsul terbuka dengan baterai, timer dan media">
  <img src="docs/screenshots/widget-glastra.png" width="31%" alt="Timer dan Daya di Beranda dengan aksen Lila">
  <img src="docs/screenshots/pengisian-orbit.png" width="31%" alt="Pratinjau Orbit dengan persentase baterai">
</p>

Tekan lama area kosong di Beranda untuk membuka **Sesuaikan** atau **Widget**.

- **Sesuaikan → Aktivitas langsung** menampilkan kapsul saat layar tegak. Ketuk untuk melihat baterai, mengontrol media, atau memulai timer visual 1, 5, 15, atau 25 menit. Timer tidak membunyikan alarm.
- **Widget → Glastra** menyediakan [Timer, Daya, dan Pusat Kontrol](docs/screenshots/tambah-widget.png). Pilih ukuran sebelum memilih widget. Timer di widget dan kapsul selalu sama.
- **Sesuaikan → [Tema & Good Lock](docs/screenshots/tema-good-lock.png)** menyediakan warna aksen, palet sistem, rona kustom, dan pintasan modul Samsung. Ketuk **Simpan** untuk menerapkan aksen di Glastra.
- **Sesuaikan → Animasi pengisian** menyediakan gaya Ringkas dan Orbit. Pratinjau memakai persentase saat ini. Setelah disimpan, animasi muncul saat pengisian dimulai di Beranda yang aktif dan tegak.
- Ketuk tulisan **[Media](docs/screenshots/panel-media.png)** di Pusat Kontrol untuk membuka pemutar atau panel suara. Glastra tidak membaca isi notifikasi.

Kapsul dan animasi pengisian nonaktif secara bawaan. Keduanya hanya tampil di Beranda Glastra.

## Pusat Kontrol · 1.1.0

Usap ke bawah dari sepertiga kanan atas Beranda. Mulai **di bawah bilah status**. Usapan dari tepi paling atas tetap membuka panel sistem. Di bagian lain Beranda, usap ke bawah untuk mencari aplikasi.

<p align="center">
  <img src="docs/screenshots/pusat-kontrol.png" width="31%" alt="Pusat Kontrol tiga kolom dengan kontrol media">
  <img src="docs/screenshots/atur-kontrol.png" width="31%" alt="Editor urutan tombol dan pintasan">
  <img src="docs/screenshots/kontrol-empat-kolom.png" width="31%" alt="Pusat Kontrol empat kolom dengan pintasan Kalkulator">
</p>

- Tekan lama area kosong, lalu pilih **Sesuaikan → Pusat Kontrol** untuk membuka panel tanpa gestur.
- Ketuk pensil untuk memilih tiga atau empat kolom, menyusun tombol, dan memilih hingga empat aplikasi. Ketuk **Simpan** untuk menerapkan perubahan.
- Pilih **Tambahkan ke panel cepat** di editor untuk meminta tombol akses dari Android. Penambahan tombol ini dikonfirmasi terpisah oleh sistem.
- Wi-Fi, Bluetooth, Internet, mode pesawat dan hemat daya membuka kontrol Android. Penggeser kecerahan tersedia dalam mode manual setelah kamu memberi akses khusus. Dalam mode adaptif, ketuk **Kecerahan** untuk membuka pengaturan Tampilan.

## Cara memasang

1. Unduh APK dari [rilis terbaru](https://github.com/aandrsta/glastra/releases/latest) dan pasang di HP.
2. Buka **Glastra** dari daftar aplikasi.
3. Tekan lama area kosong di Beranda, lalu pilih **Sesuaikan → Jadikan Beranda utama**.
