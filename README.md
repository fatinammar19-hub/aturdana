# AturDana

Aplikasi Android untuk monitoring dan manajemen arus keuangan pribadi (UAS Mobile Programming).
Kotlin · XML + Material 3 (mode terang/gelap) · MVVM (ViewModel + Repository) · Room (SQLite) · Navigation Component · WorkManager.

## Cara menjalankan di Android Studio
1. **File → Open** lalu pilih folder `AturDana` (yang berisi `settings.gradle.kts`).
2. Tunggu *Gradle Sync* selesai. Jika Android Studio menawarkan *Upgrade AGP/Gradle*, boleh diterima.
3. Pilih emulator atau perangkat (Android 8.0 / API 26 ke atas), lalu tekan **Run**.
4. **Sebelum login:** siapkan Firebase dan tambahkan `app/google-services.json` (langkah lengkap di [DEPLOY.md](DEPLOY.md), bagian A).
5. Buka aplikasi → **Daftar** akun baru → langsung masuk ke Beranda. Login memakai **email** dan password.

Versi: AGP 8.7.3, Gradle 8.9, Kotlin 2.0.21, compileSdk 35, minSdk 26, JDK 17.

## Alur uji cepat
1. Tab **Keuangan** → kartu **+** → isi form → *Simpan* (buat pemasukan dan pengeluaran).
2. Di form, pilih tipe **Tabungan**: kolom *Jenis keuangan* otomatis dinonaktifkan dan jumlah menjadi **target tabungan**. Simpan → tabungan muncul di Beranda dan Riwayat.
3. **Beranda**: persentase pengeluaran/pemasukan bulan ini dan status keuangan. **Tekan lama kartu persentase** → popup grafik batang pemasukan/pengeluaran (7 hari terakhir per hari, atau 12 bulan terakhir per bulan); tombol **Kembali** di kanan bawah. Ketuk atau tekan lama kartu tabungan (atau item bertipe Tabungan di Riwayat) → halaman Tabungan: setor (*Tabung*), grafik harian, pengingat harian. Centang **Gunakan uang dari keuangan** agar setoran otomatis dicatat sebagai pengeluaran (muncul di Riwayat dan memengaruhi persentase Beranda). Tombol **+ Tambah** juga membuat target tabungan.
4. **Riwayat**: cari (SearchView), **Filter** (tipe + urutan), ketuk item → Detail → Edit / Hapus (ada dialog konfirmasi). Tombol **←** di pojok kiri atas kembali dari halaman Detail, Form, dan Tabungan.
5. **Foto:** di form Pemasukan/Pengeluaran ada tombol **Tambah foto** (di bawah Deskripsi) → pilih **Kamera** atau **Galeri**. Foto tampil di halaman **Detail** (tidak tersedia untuk tipe Tabungan).
6. **Saya**: Edit Profile, tombol **Pengaturan**, switch **Aktifkan mode gelap** (di bawah Pengaturan), switch notifikasi (meminta izin runtime), Logout.
7. Untuk menguji notifikasi: buat catatan dengan tanggal hari ini dan pengingat aktif; notifikasi muncul beberapa detik kemudian (pukul 08.00 sudah lewat).

## Pengaturan (Saya → Pengaturan)
- **Waktu muncul notifikasi:** pilih jam (bawaan 08.00); semua pengingat yang aktif dijadwalkan ulang otomatis.
- **Pengingat kondisi keuangan:** switch notifikasi harian, hanya muncul saat status **waspada** atau **boros**.
- **Reset persentase Beranda** tanpa menghapus riwayat: **Manual** (tombol *Reset persentase sekarang*) atau **Otomatis** per hari / per minggu (Senin) / per bulan. Tombol reset manual juga tersedia di mode otomatis.
- **Reset Riwayat** (dipindahkan dari Profil): menghapus pemasukan, pengeluaran, setoran, dan foto.

## Pemetaan ke fitur wajib UAS
| No | Fitur | Implementasi |
|----|-------|--------------|
| 1 | Autentikasi | **Firebase Authentication** (email + password): registrasi, login, lupa password, logout, sesi tersimpan, pesan error jelas termasuk saat tidak ada internet. Kode di `data/repository/AuthRepository.kt` dan `ui/auth`. |
| 2 | CRUD + penyimpanan persisten | Entitas `Keuangan` (judul, jumlah, tipe, jenis, tanggal, deskripsi, pengingat, …) di Room; `RecyclerView` di Riwayat; hapus dengan dialog konfirmasi. |
| 3 | Pencarian / filter | `SearchView` + filter tipe + 4 urutan; hasil berubah saat mengetik; pesan "Data tidak ditemukan". |
| 4 | Detail & navigasi | `BottomNavigationView` + Navigation Component; Login, Register, Beranda, Keuangan, Form, Riwayat, Detail, Tabungan, Profil (9 layar). State form disimpan di ViewModel agar aman saat layar diputar. |
| 5 | Integrasi fitur perangkat | **Notifikasi lokal terjadwal** (WorkManager) dengan izin `POST_NOTIFICATIONS` diminta saat runtime; bila ditolak aplikasi tetap normal. **Kamera + galeri** untuk foto catatan (FileProvider dan Photo Picker, tanpa izin berbahaya; bila tidak ada aplikasi kamera, muncul pesan dan aplikasi tetap normal). |
| 6 | UI/UX | Material 3, `ConstraintLayout`, dp/sp, teks di `strings.xml`, state **loading / empty / error** (`UiState`). |
| 7 | Validasi & stabilitas | Semua form divalidasi (kosong, format email, angka > 0, tanggal pengingat, password cocok); operasi database dibungkus try/catch. |
| 8 | Deployment | Lihat bagian di bawah. |

## Struktur data (ERD)
```
users(id PK, username, email UNIQUE, firebaseUid UNIQUE, createdAt)   -- profil lokal yang dipetakan ke akun Firebase
tabungan(id PK, userId, judul, deskripsi, target, tanggal, pengingat)
keuangan(id PK, userId, judul, jumlah, tipe[INCOME|EXPENSE|SAVING], jenis,
         tanggal, deskripsi, pengingat, fotoPath, tabunganId FK→tabungan.id ON DELETE CASCADE)
setoran(id PK, userId, tabunganId FK→tabungan.id ON DELETE CASCADE, jumlah, tanggal)
```
Catatan bertipe SAVING di `keuangan` mewakili target tabungannya (jumlah = target). Saldo tabungan dan grafik harian dihitung dari tabel `setoran`. Versi database 4 (perubahan ke Firebase mereset data uji lama; data tersimpan lokal per akun): jika sebelumnya memasang versi lama aplikasi, data uji lama dihapus otomatis (atau uninstall dulu).

## Deployment dan distribusi
Langkah lengkap Firebase, GitHub, **signed APK**, dan **GitHub Releases** ada di **[DEPLOY.md](DEPLOY.md)**.

## Catatan penting
- Login memakai **email** (Firebase). Registrasi tetap meminta username yang dipakai sebagai nama tampilan. Email tidak dapat diubah dari halaman Edit Profile.
- Tombol "Google" pada desain Figma tidak diimplementasikan (butuh konfigurasi Google Sign-In tambahan).
- Mode gelap: pilihan tersimpan di preferensi dan diterapkan saat aplikasi dibuka. Warna kartu status di Beranda mengikuti kondisi: aman (cyan), waspada (oranye), boros (merah).
- Logo aplikasi: `res/drawable-nodpi/ic_logo.png` (logo asli di dalam kotak #00C0E8, radius 15, rasio 82:72 seperti Figma). Ikon launcher memakai logo yang sama di atas latar #00C0E8.
- Font (disertakan di `res/font`): **Poppins** untuk teks umum dan **Junge** untuk heading, kolom auth, dan tombol. Pada desain Figma halaman Profil memakai font serif Ponomar; di aplikasi dipetakan ke Junge.
