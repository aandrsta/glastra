# Glastra · Sistem desain 01

> Dokumen ini mencatat keputusan desain sebelum implementasi. Status rilis dan bukti uji terbaru ada di [laporan](../Laporan.md).

**Revisi bilah atas.** Pada kanvas 1080 × 2340, jam memakai Inter 47 px bobot 680 di sisi kiri sekitar x = 122, dengan pusat vertikal sekitar y = 84. Sinyal empat batang mendahului tiga lengkung Wi-Fi di sisi kanan. Baterai berukuran 67 × 34, radius 10, tepi 3 dan terminal kecil terpisah di sisi kanan. Isi putih menyesuaikan level, merah saat rendah, hijau dan petir saat mengisi. Angka persentase bersifat opsional. Area tengah untuk potongan kamera dibiarkan kosong. Perilaku final, kontrol dan batasan ada di [panduan](../Panduan-instalasi.md).

**Usulan visual untuk Galaxy A15 4G · SM-A155F · Android 16 / One UI 8**

Tahap persetujuan visual. Semua ukuran di bawah memakai piksel pada kanvas acuan 1080 × 2340 potret, kecuali jika ditandai lain. Angka ini merupakan pilihan desain Glastra. Ukuran sentuh, inset asli, animasi, dan kecepatan perlu diverifikasi di Android sesudah desain disetujui.

## 1 · Dari referensi ke layar A15

| Yang diteliti | Yang terlihat dan keputusan untuk Glastra |
|---|---|
| [Tiga layar Apple, Juni 2025](https://www.apple.com/newsroom/2025/06/apple-elevates-the-iphone-experience-with-ios-26/) · [gambar asli](https://www.apple.com/newsroom/images/2025/06/apple-elevates-the-iphone-experience-with-ios-26/article/Apple-WWDC25-iOS-26-Home-Screen-customization-250609_big.jpg.large.jpg) | Ikon penuh warna, gelap dan transparan mempertahankan siluet yang sama. Dock berisi empat ikon tanpa nama. Glastra mempertahankan posisi saat berganti tema dan mengosongkan area widget bawaan. |
| [O2 · iPhone 15 Pro, iOS 26](https://www.o2.co.uk/help/phones-sims-and-devices/apple/iphone-15-pro-ios-26/setup-and-first-use/personalise-your-phone-s-home-screen) · [tangkapan layar yang diukur](https://cdn.sp-selfservice.com/ml/030726-f-c586c9fc-d7f2-434e-be94-3818246f8b30.png?height=1356&width=626) | Empat kolom, label putih satu baris, pencarian kecil di atas dock. Acuan numerik di bawah berasal dari pembacaan batas visual gambar ini. |
| [Apple · tampilan ikon](https://support.apple.com/guide/iphone/customize-apps-and-widgets-on-the-home-screen-iph385473442/26/ios/26) · [sesi ikon WWDC25](https://developer.apple.com/videos/play/wwdc2025/220/) | Pratinjau berbagi motif. Cahaya di lapisan depan membantu membedakan bentuk. Gunakan satu contoh Cuaca di empat pilihan pada lembar bawah. |
| [Meet Liquid Glass · menit 1.29, 6.00, 10.31](https://developer.apple.com/videos/play/wwdc2025/219/) | Transmisi, pembiasan tepi, respons saat disentuh dan kontras mengikuti latar. Bedakan kepadatan kaca untuk kontrol kecil dengan panel berisi teks. |
| [Apple · Pustaka](https://support.apple.com/en-gb/guide/iphone/iph87abad19a/26/ios/26) · [folder](https://support.apple.com/en-au/guide/iphone/iph822ece7dd/26/ios/26) · [Spotlight](https://support.apple.com/en-us/118232) | Pustaka di ujung kanan dengan dua kolom kategori. Ikon mungil membuka kategori. Seret satu aplikasi ke aplikasi lain untuk membentuk folder. Geser ke bawah dari area Beranda untuk mencari. Pencarian Glastra dibatasi ke aplikasi lokal. |
| [Tipografi Apple](https://developer.apple.com/design/human-interface-guidelines/typography) · [Animate with springs](https://developer.apple.com/videos/play/wwdc2023/10158/) | Hirarki caption, body dan headline jadi acuan skala. Pegas yang teredam mempertahankan arah dan kecepatan saat gerak diinterupsi. |
| [Android · inset sistem](https://developer.android.com/develop/ui/compose/system/insets) | Wallpaper meluas ke tepi. Posisi konten bergantung pada potongan kamera, status bar, navigasi dan keyboard yang nyata. |

**Kalibrasi.** Gambar acuan berukuran 626 × 1356. Faktor horizontal 1080 ÷ 626 ≈ 1,725. Pembacaan memiliki toleransi sekitar 2 piksel sumber karena tepi lembut. Grafik Apple dan O2 hanya dipakai selama riset.

| Elemen | Perkiraan pada sumber | Setelah dikali 1,725 | Pilihan Glastra |
|---|---:|---:|---:|
| Sisi ikon | 101 | 174 | 174 |
| Jarak pusat kolom | 144–145 | 248–250 | 250 |
| Langkah baris | 157 | 271 | 270 |
| Awal baris pertama | 128 | 221 | 206 |
| Kapsul Cari | 123 × 46 | 212 × 79 | 206 × 80 |
| Dock | 586 × 173 | 1011 × 298 | 1012 × 290 |
| Ruang bawah dock | 19 | 33 | 76 dalam contoh gestur |

## 2 · Grid, zona aman, dan ritme

- Pusat ikon di x = 165, 415, 665, 915. Tepi pertama 78. Baris dimulai di y = 206, 476, 746, 1016, 1286, 1556. Jarak bersih horizontal 76. Empat baris pertama terisi pada contoh. Dua baris terakhir tersedia untuk aplikasi dan widget.
- Baseline nama ada 219 dari atas ikon. Lebar maksimum 232. Nama panjang memakai elipsis di akhir dan nama utuh untuk pembaca layar. Tanpa lencana atau persentase buatan.
- Dock di (34, 1974), ukuran 1012 × 290. Pusat ikon di x = 181, 420, 660, 899 dan y = 2119. Ruang vertikal dalam 58. Sudut kontinu dengan jangkauan 121. Empat pintasan bisa ditukar lewat seret.
- Cari di (437, 1848), tinggi 80, radius 40. Saat halaman bergerak, titik halaman menggantikan tulisan di ruang yang sama. Setelah berhenti, tahan titik selama 650 ms lalu kembalikan Cari. Jumlah titik mengikuti jumlah halaman. Jangan tampilkan dua kontrol bertumpuk.
- Untuk Android, skala acuan berdasarkan lebar konten. Contoh memakai inset atas 108 dan bawah 64. Gunakan posisi bawah dock = tinggi layar − inset navigasi − 12, lalu tempatkan Cari 46 di atasnya. Awal grid harus melewati batas aman atas. Jika ruang menipis, kurangi spasi baris, lalu jumlah baris dan pindahkan sisanya tanpa menghilangkan urutan. Jaga area tekan minimal 48 dp termasuk area tak terlihat di sekitar kapsul dan ikon.
- Widget opsional kecil 2 × 2, sedang 4 × 2, besar 4 × 4 sel. Sel pertama ke ujung ikon terakhir memberi bidang 424 × 444, 924 × 444 dan 924 × 984. Sesuaikan rasio dengan batas penyedia AppWidget dan sisakan ruang label. Jam dan kalender lokal, baterai dari sistem. Cuaca hanya dengan data berizin, lokasi manual atau pilihan pengguna dan waktu pembaruan. Musik memerlukan sesi yang bisa diakses secara sah. Jika sumber kosong, beri tindakan pengaturan atau keadaan kosong. Jangan mengarang nilai.

## 3 · Tipografi dan warna

Gunakan **Inter Variable**, tersedia dengan lisensi OFL. Bentuk huruf relatif terbuka menjaga nama kecil terbaca. Di Compose gunakan sp dan uji ulang skala font pengguna. Nilai piksel berikut khusus gambar tinjauan.

| Peran | Ukuran / tinggi baris | Bobot | Aturan |
|---|---:|---:|---|
| Nama aplikasi | 34 / 42 | 510 | Tengah, satu baris, jarak huruf optis rapat |
| Kategori | 35 / 44 | 550 | Tengah, di bawah blok |
| Teks kontrol | 44 / 56 | 490 | Rata kiri kecuali kapsul |
| Judul panel | 50 / 60 | 630 | Satu tingkat di atas kontrol |
| Judul folder | 84 / 102 | 590 | Tengah, mengikuti panel saat membuka |

| Peran | sRGB | Penggunaan |
|---|---|---|
| Utama | #FFFFFF | Label, simbol aktif, judul |
| Sekunder | #FFFFFF pada 80% | Keterangan dan ikon sekunder jika latar cukup gelap |
| Tinta | #0C1A31 | Konten pada permukaan terang |
| Bayangan | #051434 | Kontak tipis serta bayangan menyebar |
| Sorot dingin | #88E6FF | Fokus dan pantulan |
| Warna pilihan | #90EAFF | Contoh mode Berwarna, dapat diubah |
| Aksi aktif | #237CFF | Konfirmasi dan fokus |

Target kontras teks kecil 4,5∶1, simbol utama 3∶1. Sampel luminans di sekitar **setiap label** saat wallpaper atau posisi berubah. Pertahankan putih dengan bayangan kontak gelap dan penggelapan lembut terlokalisasi saat latar terlalu cerah. Untuk pengaturan kontras tinggi, perkuat lapisan gelap dan hilangkan kilau di belakang tulisan. Verifikasi nilai pada tangkapan layar perangkat termasuk foto yang hampir putih.

## 4 · Anatomi material

Dua wallpaper **Selat** berbagi garis lengkung. Bidang biru tenang menjaga fokus di atas. Cahaya hijau air dan biru di bawah memberi konteks pada kaca. Varian malam menurunkan luminans sambil mempertahankan posisi objek. Potong dari tengah untuk kanvas acuan. Untuk wallpaper galeri, siapkan pratinjau potongan dan sisakan 14 piksel per sisi bila paralaks aktif.

1. Ambil area wallpaper sesuai koordinat sebenarnya dengan tambahan piksel di luar tepi. Buramkan sebelum memotong masker, supaya tepi tidak menghitam.
2. Belokkan koordinat sampel mendekati tepi mengikuti normal kurva. Perubahan terbesar di dekat pinggir, menurun secara halus ke pusat. Jaga teks dan ikon di atas lapisan pembiasan.
3. Campurkan sedikit putih sejuk dan tinta sesuai luminans lokal. Beri sorot paling kuat di kiri atas dan pantulan kedua di kanan bawah, dengan bagian tengah sisi yang hampir hilang. Tepi optis sekitar 1–2 piksel. Bayangan berjarak dekat menjaga komponen terasa mengambang.
4. Kaca yang memuat teks memakai lapisan lebih pekat. Kontrol kecil di atas bidang terang harus tetap terbaca. Saat pelebaran, interpolasikan intensitas lensa dan posisi konten bersama-sama.

| Lapisan | Sigma blur acuan | Lebar zona tepi | Pergeseran maks. | Putih / tinta dasar |
|---|---:|---:|---:|---:|
| Dock | 26 | 17 | 13 | 19% / 5,5% |
| Cari | 19 | 9 | 5 | 11% / 24% |
| Ikon Bening | 12 | 11 | 7 | 14% / 4% |
| Kategori | 23 | 13 | 9 | 17% / 3,5% |
| Folder | 34 | 21 | 13 | 20% / 9% |
| Lembar pengaturan | 42 | 16 | 9 | 17% / 29% |

**Ikon.** Kanvas lokal 100 × 100. Sudut menyambung dengan kurva Bézier yang beralih bertahap dari tepi datar menuju lengkung. Simbol dominan umumnya 64–78% lebar, dikoreksi optis untuk lingkaran dan bentuk diagonal. Susun warna dasar, kedalaman, simbol, dan kilau terarah. Gunakan bentuk adaptif aplikasi bila tersedia, hindari latar kotak ganda. Untuk ikon lama yang sudah menyatu dengan latar, pertahankan siluet jika pemotongan merusak identitas. Paket ikon pilihan pengguna mendapat prioritas, lalu aset khusus, lalu ikon sistem.

- **Terang** menggunakan warna pengenal dan simbol berlapis.
- **Gelap** memakai grafit dengan simbol yang tetap berwarna.
- **Bening** meneruskan warna wallpaper. Simbol putih memiliki beberapa tingkat transparansi untuk menjaga detail.
- **Berwarna** menggunakan satu rona dan beberapa tingkat kecerahan. Lihat contoh pada panel kustomisasi.

## 5 · Gerak dan perilaku yang diusulkan

Angka pegas memakai rasio redaman ζ dan kekakuan k sebagai titik awal untuk massa satu. Waktu perseptual perlu ditinjau di perangkat. Mockup PNG hanya menunjukkan keadaan diam.

| Interaksi | Spesifikasi | Ketika dibatalkan |
|---|---|---|
| Tekan ikon | Skala 1 ke 0,947 dalam 80 ms, lepas ζ 0,86 dan k 840 | Kembali dengan kecepatan saat ini bila berubah menjadi gulir |
| Pindah halaman | Ikuti jari 1∶1. Lepas ζ 0,95 dan k 440. Paralaks maksimum 14 piksel | Tetap bisa diseret saat pegas berjalan |
| Folder | Berangkat dari posisi ikon, ζ 0,90 dan k 370. Latar melembut, judul muncul sesudah seperempat lintasan | Ketuk luar atau Kembali mengembalikan fokus ke ikon asal |
| Cari | Geser turun dari tengah atau ketuk Cari. Silangkan dua tingkat blur selama 230 ms dan ikuti inset keyboard | Kembali menutup keyboard, lalu hasil. Pertahankan posisi halaman |
| Edit | Tekan lama mengikuti waktu sistem. Ikon bergoyang ±1,15° dengan siklus 320 ms dan fase berbeda | Hentikan saat diseret, layar tidak aktif atau keluar edit |
| Susun | Celah mengikuti target, ζ 0,92 dan k 500. Tahan di atas ikon lain untuk membuat folder, tahan di tepi untuk pindah halaman | Pulihkan urutan awal saat dibatalkan. Simpan saat dijatuhkan |
| Buka aplikasi | Gunakan batas ikon sebagai asal transisi yang diizinkan sistem. Hindari animasi kedua | Transisi keluar dan Recents mengikuti One UI |

Jika gerak dikurangi, hentikan goyangan dan paralaks, gunakan pergantian langsung atau transisi opasitas singkat sesuai skala animasi sistem. Tidak ada sorot yang bergerak tanpa interaksi.

## 6 · Perilaku layar dan batas sistem

- **Beranda.** Tata letak dan aplikasi pada contoh hanya ilustrasi. Di perangkat, isi berasal dari aplikasi yang dapat dibuka oleh profil aktif. Hilangkan pintasan usang ketika aplikasi dicopot, pertahankan posisi ketika diperbarui.
- **Pencarian.** Tampilkan saran lokal dan riwayat yang bisa dihapus. Saat mengetik, dahulukan kecocokan awal nama, lalu bagian lain. Masukan kosong menampilkan saran. Jika tak ada hasil, tampilkan “Aplikasi tidak ditemukan” dan tindakan hapus kueri. Keyboard milik pengguna.
- **Pustaka.** Geser setelah halaman terakhir. Saran dan baru ditambahkan lebih dulu, lalu kategori otomatis. Ketuk ikon besar untuk membuka aplikasi atau empat ikon kecil untuk memperluas kelompok. Ketuk kolom pencarian untuk daftar alfabetis A–Z dan grup angka. Sediakan kategori Lainnya untuk aplikasi yang tidak dikenali.
- **Folder.** Tiga kolom, hingga sembilan aplikasi per halaman. Titik hanya muncul jika ada lebih dari satu halaman. Nama dapat diganti dalam mode edit.
- **Kustomisasi.** Perubahan tampilan dipratinjau pada Beranda. Centang menyimpan, batal mengembalikan pilihan sebelumnya. Warna ikon terpisah dari tema wallpaper.
- **Batas.** Peran HOME mencakup area launcher. Status bar, keyboard, layar kunci, panel notifikasi, navigasi, daftar aplikasi terbaru dan sebagian transisi dikendalikan sistem atau aplikasi lain. Ilustrasi status, jam, kalender dan keyboard hanya penanda konteks. Ikon Cuaca merupakan lambang aplikasi. Tidak ada pembacaan sensor atau data pengguna di gambar ini.

## 7 · Sasaran implementasi setelah persetujuan

Gunakan Kotlin dan Compose. Cache wallpaper versi kecil yang sudah diburamkan, gunakan ulang selama animasi dan invalidasi saat gambar, potongan atau ukuran berubah. Pertimbangkan RenderEffect untuk blur dan AGSL hanya untuk pita tepi jika biaya GPU memungkinkan. Mode hemat memakai sampel blur statis, menghilangkan pembiasan, paralaks, serta goyangan berkelanjutan. Ikon dimuat asinkron dengan cache terbatas berdasarkan komponen, profil, ukuran, versi paket dan mode. Hindari pemuatan ulang seluruh grid dan layanan yang terus hidup.

Target 60–90 fps berarti sekitar 16,67 atau 11,11 ms per frame. Uji pada SM-A155F dengan navigasi gestur dan tombol, tema terang/gelap, wallpaper sangat terang, ukuran font besar, rotasi yang diizinkan, pemasangan dan pencopotan aplikasi, restart, widget tanpa izin dan kondisi offline. Bandingkan posisi, kontras, memori, waktu frame dan frame terlambat dengan mode hemat aktif dan mati. **Belum ada hasil uji perangkat atau klaim performa.**

Sumber angka yang dapat diubah ada di [studio/tokens.json](studio/tokens.json). Gunakan [petunjuk studio](studio/README.md) untuk mengekspor ulang gambar.
