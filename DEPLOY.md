# Panduan Deployment AturDana (Firebase Auth + GitHub Releases)

Urutan kerja: **A. Firebase → B. Uji di Android Studio → C. GitHub → D. Signed APK → E. GitHub Releases → F. Uji di perangkat lain.**

---

## A. Menyiapkan Firebase Authentication (±10 menit)

Aplikasi memakai Firebase Authentication (email + password). Anda perlu proyek Firebase sendiri, karena file konfigurasinya berisi identitas proyek Anda.

1. Buka <https://console.firebase.google.com> → login Google → **Add project** → beri nama (mis. `aturdana`) → Google Analytics boleh dimatikan → **Create project**.
2. Di halaman proyek klik ikon **Android** (</> atau robot) → isi:
   - **Android package name:** `com.aturdana.app` (harus persis sama)
   - App nickname: `AturDana` (bebas)
   - SHA-1: kosongkan (tidak dibutuhkan untuk email/password)
3. Klik **Register app** → **Download google-services.json**.
4. Salin file itu ke folder **`AturDana/app/`** (sejajar dengan `build.gradle.kts` milik modul app, **bukan** di root proyek).
5. Di console: **Build → Authentication → Get started → Sign-in method → Email/Password → Enable → Save**.
6. Di Android Studio: **File → Sync Project with Gradle Files**. Plugin `google-services` aktif otomatis begitu file `google-services.json` ada.

> Tanpa file ini aplikasi tetap bisa di-build, tetapi login/registrasi menampilkan pesan "Firebase belum dikonfigurasi".
> File `google-services.json` boleh di-commit ke GitHub (berisi ID proyek, bukan password). Sebaiknya di-commit agar dosen bisa membangun ulang proyek.

## B. Uji autentikasi

1. Jalankan aplikasi → **Daftar** (username, email asli/uji, password ≥ 6 karakter) → langsung masuk ke Beranda.
2. Di Firebase Console → **Authentication → Users**: akun yang baru didaftarkan harus muncul.
3. **Logout** (tab Saya) lalu **login** lagi dengan **email** dan password.
4. Tutup aplikasi dari recent apps lalu buka lagi: harus langsung masuk (sesi tersimpan).
5. Uji pesan error: password salah, email salah format, email sudah terdaftar, mode pesawat (harus muncul pesan "Tidak ada koneksi internet…").
6. Uji **Lupa password?** di halaman login (email reset dikirim Firebase; cek folder spam).

Catatan: login sekarang memakai **email** (Firebase). Akun lokal lama dari versi sebelumnya tidak bisa dipakai; data ujinya terhapus otomatis saat aplikasi diperbarui.

---

## C. Git dan GitHub

### 1. Buat repository kosong di GitHub
GitHub → **New repository** → nama `aturdana` → Public (atau Private lalu undang dosen) → **jangan** centang README/.gitignore (sudah ada di proyek) → **Create**.

### 2. Commit dan push dari folder proyek
```bash
cd AturDana
git init
git branch -M main
git config user.name  "Nama Anda"
git config user.email "email-github-anda@contoh.com"
git add .
git status          # pastikan tidak ada *.jks, keystore.properties, atau *.apk
git commit -m "Setup proyek AturDana: autentikasi Firebase, CRUD, Room, UI Material"
git remote add origin https://github.com/USERNAME/aturdana.git
git push -u origin main
```
Saat diminta password, gunakan **Personal Access Token** (GitHub → Settings → Developer settings → Personal access tokens), bukan password akun. Alternatif tanpa terminal: **GitHub Desktop** atau menu **Git** di Android Studio.

### 2b. Tentang riwayat commit "bertahap"
Soal meminta riwayat commit bertahap. Riwayat itu harus mencerminkan pekerjaan yang benar-benar Anda lakukan, dan tanggalnya terlihat jelas di GitHub. Karena kode sudah ada, sebaiknya mulai sekarang commit **setiap selesai satu pekerjaan nyata**, misalnya:
```bash
git commit -am "Tambah google-services.json dan uji registrasi/login Firebase"
git commit -am "Perbaiki bug <deskripsikan>"
git commit -am "Tambah laporan dan README"
git commit -am "Rilis v1.0"
```
Commit kecil, pesan jelas, dan sering lebih baik daripada satu commit besar.

---

## D. Membuat Signed APK

APK harus **ditandatangani** (signed) agar dapat dipasang di perangkat lain. Ada dua cara; pilih **salah satu**.

### Cara 1: lewat Android Studio (paling mudah)
1. **Build → Generate Signed App Bundle / APK…** → pilih **APK** → **Next**.
2. Pada **Key store path** klik **Create new…**:
   - Key store path: simpan **di luar** folder proyek, mis. `D:\kunci\aturdana.jks`
   - Password keystore, Alias (mis. `aturdana`), Password key: **catat semuanya**
   - Validity: 25 tahun, isi minimal satu kolom nama (First and Last Name) → **OK**
3. **Next** → pilih build variant **release** → centang **V1** dan **V2** pada *Signature Versions* → **Create**.
4. Hasil: `AturDana/app/release/app-release.apk` (Android Studio menampilkan notifikasi *locate*).

### Cara 2: lewat command line (bisa diulang kapan saja)
1. Buat keystore (sekali saja; JDK 17 atau 21):
   ```bash
   keytool -genkeypair -v -keystore aturdana.jks -alias aturdana -keyalg RSA -keysize 2048 -validity 9125
   ```
2. Buat file **`keystore.properties`** di root proyek (sudah masuk `.gitignore`, **jangan di-commit**):
   ```
   storeFile=aturdana.jks
   storePassword=PASSWORD_KEYSTORE
   keyAlias=aturdana
   keyPassword=PASSWORD_KEY
   ```
   (`storeFile` relatif terhadap root proyek; salin `aturdana.jks` ke sana atau tulis path lengkap.)
3. Build:
   ```bash
   ./gradlew assembleRelease        # Windows: gradlew.bat assembleRelease
   ```
4. Hasil: `app/build/outputs/apk/release/app-release.apk`.

> **Simpan file `.jks` dan passwordnya dengan aman** (cadangkan di tempat lain). Rilis berikutnya harus memakai keystore yang sama; jika hilang, pengguna tidak bisa memperbarui aplikasi. **Jangan** unggah keystore ke GitHub.

### Cek APK sudah bertanda tangan
Dari folder `build-tools` di Android SDK:
```bash
apksigner verify --print-certs app-release.apk
```
Jika keluar daftar sertifikat tanpa error, APK sudah signed. APK bernama `app-release-unsigned.apk` berarti **belum** ditandatangani.

---

## E. Distribusi lewat GitHub Releases

1. Buka repository di GitHub → kolom kanan **Releases** → **Create a new release** (atau **Draft a new release**).
2. **Choose a tag** → ketik `v1.0` → **Create new tag: v1.0 on publish**.
3. **Release title:** `AturDana v1.0`. Pada deskripsi tulis ringkasan fitur dan cara pasang (bisa ambil dari README).
4. Di kotak **Attach binaries** seret file **`app-release.apk`** (disarankan ganti nama menjadi `AturDana-v1.0.apk` agar jelas).
5. Klik **Publish release**.
6. Setelah terbit, **klik kanan nama file APK di bagian Assets → Copy link address**. Itulah **link download APK** untuk lembar identitas, bentuknya:
   `https://github.com/USERNAME/aturdana/releases/download/v1.0/AturDana-v1.0.apk`
   Link halaman rilisnya: `https://github.com/USERNAME/aturdana/releases/tag/v1.0`

Syarat: repository harus **Public** (atau dosen sudah diundang bila Private), kalau tidak link tidak bisa diunduh dosen.

---

## F. Uji pemasangan di perangkat lain (wajib sebelum dikumpulkan)

1. Di HP lain (bukan HP yang dipakai debugging), buka **link download** dari browser dan unduh APK.
2. Buka file APK → bila diminta, izinkan **"Pasang aplikasi dari sumber ini / Install unknown apps"** untuk browser → **Pasang**.
3. Jika muncul peringatan Play Protect ("aplikasi tidak dikenal"), pilih **Tetap pasang**; ini normal untuk aplikasi di luar Play Store.
4. Buka aplikasi: **daftar akun baru**, tambah data, uji foto, notifikasi, dan dark mode.
5. Pastikan HP tersambung internet (login/registrasi membutuhkannya).

### Jika terjadi masalah
| Gejala | Penyebab / solusi |
|--------|-------------------|
| "App not installed" | Ada versi lama dengan tanda tangan berbeda (mis. versi debug). Uninstall dulu, lalu pasang ulang. |
| Pesan "Firebase belum dikonfigurasi" | `google-services.json` belum ada di `app/` saat build. Tambahkan, lalu build ulang APK. |
| Login gagal di APK rilis tetapi lancar saat debug | Pastikan Email/Password sudah *Enable* di console dan HP terkoneksi internet. |
| APK bernama `...-unsigned.apk` | Keystore belum dikonfigurasi (lihat bagian D). |

---

## G. Checklist akhir pengumpulan
- [ ] `google-services.json` ada di `app/`, registrasi dan login Firebase berhasil.
- [ ] Repository GitHub berisi kode, README, DEPLOY.md, dan riwayat commit.
- [ ] Tidak ada `.jks`, `keystore.properties`, atau password di repository.
- [ ] Release `v1.0` terbit dengan file APK; link download dapat diunduh tanpa login GitHub.
- [ ] APK terpasang dan berjalan di perangkat lain.
- [ ] Laporan singkat (deskripsi, desain UI, ERD, screenshot) dan video demo 3–5 menit.
- [ ] Lembar identitas: nama, NIM, judul aplikasi, link GitHub, link download APK.
