# AturDana

Aplikasi manajemen keuangan pribadi berbasis Android yang dibangun menggunakan **Kotlin**, arsitektur **MVVM** (`ViewModel` dan `Repository`), serta penyimpanan lokal **Room** dengan antarmuka **XML + Material Design**.

---

## 1. Informasi Tugas & Proyek
* **Mata Kuliah:** Mobile Programming (UAS Berbasis Proyek)
* **Topik / Judul Aplikasi:** AturDana (Pencatatan Keuangan, Riwayat Transaksi, dan Target Tabungan)
* **Platform & Bahasa:** Android (Android Studio) — **Kotlin**
* **Arsitektur:** MVVM (`ViewModel` + `Repository`)
* **Penyimpanan Data:** Room Database (`AppDatabase`, `Daos`, `Entities`) & `SessionManager`
* **Antarmuka & Navigasi:** XML Layout, Material Design, `BottomNavigationView`, `RecyclerView`, serta tipografi kustom (`Poppins` & `Junge`)

---

## 2. Pemenuhan Fitur Wajib Tugas

### 2.1 Autentikasi Pengguna
* **Registrasi, Login, & Logout:** Disediakan melalui `LoginActivity`, `RegisterActivity`, `AuthViewModel`, `AuthRepository`, serta dialog lupa kata sandi (`dialog_forgot_password.xml`).
* **Persistensi Sesi:** Dikelola menggunakan `SessionManager` sehingga pengguna tetap masuk saat aplikasi dibuka kembali.
* **Penanganan Error:** Validasi dan umpan balik pesan kesalahan saat proses login atau registrasi gagal melalui `UiState`.

### 2.2 Pengelolaan Data Utama (CRUD)
* **Create, Read, Update, Delete:** Diimplementasikan pada pengelolaan transaksi keuangan (`KeuanganFragment`, `FormFragment`, `DetailFragment`, `FormViewModel`, `DetailViewModel`), daftar riwayat (`RiwayatFragment`, `RiwayatViewModel`, `HistoryAdapter`), serta target tabungan (`SavingFragment`, `SavingDialog`, `SavingViewModel`, `SavingAdapter`).
* **Penyimpanan Persisten:** Seluruh data disimpan secara lokal menggunakan **Room** (`Entities.kt`, `Daos.kt`, `AppDatabase.kt`) melalui `FinanceRepository` sehingga data tetap aman ketika aplikasi ditutup.

### 2.3 Pencarian atau Filter Data
* Pengguna dapat menyaring data transaksi berdasarkan kategori/periode melalui dialog filter (`dialog_filter.xml`) serta memantau ringkasan melalui grafik (`dialog_history_chart.xml`, `ChartBuilder.kt`, `DailyBarChartView.kt`).

### 2.4 Halaman Detail dan Navigasi
* **Navigasi Multi-Layar:** Menggunakan `MainActivity`, `nav_main.xml`, dan `menu_bottom_nav.xml` (`BottomNavigationView`) untuk berpindah antar halaman utama (Beranda, Keuangan, Tabungan, Riwayat, Profil/Pengaturan) serta halaman detail transaksi (`DetailFragment`).
* **Stabilitas Layar & Tombol Kembali:** State dipertahankan oleh `ViewModel` dan `UiState` agar tidak hilang saat rotasi layar maupun navigasi kembali.

### 2.5 Integrasi Layanan atau Fitur Perangkat
* **Notifikasi Lokal Terjadwal:** Pengingat pencatatan keuangan menggunakan `ReminderScheduler`, `NotificationHelper`, dan `ReminderWorker`.
* **Akses Kamera / Galeri:** Pengelolaan gambar profil/lampiran menggunakan `ImageUtil.kt` dan konfigurasi `file_paths.xml` dengan penanganan izin saat *runtime*.

### 2.6 Tampilan dan Pengalaman Pengguna (UI/UX)
* **Material Design & Responsivitas:** Penerapan tema, warna, dimensi (`colors.xml`, `themes.xml`, `dimens.xml`), serta dukungan mode gelap (`values-night`).
* **State UI & Sumber Daya Teks:** Pengelolaan status *loading*, *empty*, dan *error* melalui `UiState.kt` dan `layout_state.xml`, serta pemusatan teks pada `res/values/strings.xml`.

### 2.7 Validasi dan Stabilitas
* Validasi input form (kolom wajib, format input, dan nominal) diterapkan pada lapisan UI dan `ViewModel` (`FormFragment`, `FormViewModel`, `LoginActivity`, `RegisterActivity`) bersama utilitas pemformatan (`Formatters.kt`, `DateHelper.kt`).

### 2.8 Deployment dan Distribusi
* Proyek siap di-build menjadi **Signed APK / AAB** melalui konfigurasi Gradle (`build.gradle.kts`, `proguard-rules.pro`) dengan panduan distribusi pada `DEPLOY.md`.

---

## 3. Struktur Proyek
```text
AturDana/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/aturdana/app/
│       │   ├── data/
│       │   │   ├── local/        # AppDatabase.kt, Daos.kt, Entities.kt
│       │   │   └── repository/   # AuthRepository.kt, FinanceRepository.kt
│       │   ├── notification/ # NotificationHelper.kt, ReminderScheduler.kt, ReminderWorker.kt
│       │   ├── ui/
│       │   │   ├── auth/       # LoginActivity.kt, RegisterActivity.kt, AuthViewModel.kt
│       │   │   ├── home/       # HomeFragment.kt, HomeViewModel.kt, ChartBuilder.kt, ...
│       │   │   ├── keuangan/   # KeuanganFragment.kt, FormFragment.kt, DetailFragment.kt, ...
│       │   │   ├── main/       # MainActivity.kt
│       │   │   ├── profile/    # ProfileFragment.kt, ProfileViewModel.kt
│       │   │   ├── riwayat/    # RiwayatFragment.kt, RiwayatViewModel.kt, HistoryAdapter.kt
│       │   │   ├── saving/     # SavingFragment.kt, SavingDialog.kt, SavingViewModel.kt
│       │   │   ├── settings/   # SettingsFragment.kt, SettingsViewModel.kt
│       │   │   └── widget/     # DailyBarChartView.kt
│       │   └── util/           # SessionManager.kt, UiState.kt, ImageUtil.kt, DateHelper.kt, ...
│       └── res/                # layout, drawable, menu, navigation, values, font, mipmap, xml
├── build.gradle.kts
├── settings.gradle.kts
└── DEPLOY.md
```

---

## 4. Checklist Penilaian Fitur Wajib

| No | Fitur Wajib | Status | Keterangan Implementasi |
| :--- | :--- | :---: | :--- |
| 1 | Autentikasi (login, registrasi, logout) | ☑ | `LoginActivity`, `RegisterActivity`, `SessionManager` |
| 2 | CRUD data utama dengan penyimpanan persisten | ☑ | Room (`AppDatabase`), `FormFragment`, `DetailFragment`, `SavingFragment` |
| 3 | Pencarian atau filter | ☑ | `dialog_filter.xml`, `RiwayatViewModel` |
| 4 | Detail dan navigasi (minimal 3 layar) | ☑ | `BottomNavigationView` (`nav_main.xml`), `DetailFragment` |
| 5 | Minimal 1 integrasi layanan/fitur perangkat | ☑ | Notifikasi terjadwal (`ReminderWorker`) & Kamera/Galeri (`ImageUtil`) |
| 6 | UI/UX Material + loading/empty/error state | ☑ | Material Design, Dark Mode (`values-night`), `UiState.kt`, `layout_state.xml` |
| 7 | Validasi input dan stabilitas | ☑ | Validasi form pada `AuthViewModel` & `FormViewModel` |
| 8 | Signed APK + link distribusi | ☑ | Konfigurasi build release & `DEPLOY.md` |

---

## 5. Identitas Mahasiswa & Pengumpulan

* **Nama:** Ammar fatin
* **NIM:** 240170164
* **Judul/Topik Aplikasi:** AturDana — Aplikasi Manajemen Keuangan Pribadi
* **Link GitHub:** https://github.com/fatinammar19-hub/aturdana.git
* **Link Download APK:** https://github.com/fatinammar19-hub/aturdana/releases/download/v1.0/AturDana-v1.0.apk
* **Link Video Demo (3–5 Menit):** https://youtu.be/W-6MzIRwoK0
