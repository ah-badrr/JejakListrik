# JejakListrik — Planning, PRD & Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Aplikasi Android "JejakListrik" yang membantu rumah tangga mencatat perangkat elektronik, menghitung otomatis konsumsi kWh, estimasi biaya, dan emisi CO₂, serta menyimulasikan penghematan, sebagai kontribusi pada SDG 7.

**Architecture:** Aplikasi native Android dengan UI berbasis **XML layout + ViewBinding** (tanpa Jetpack Compose), pola **MVVM** (Activity/Fragment → ViewModel → Repository), logika perhitungan energi di kelas Kotlin murni yang dites dengan JUnit. Backend sepenuhnya **Firebase**: Authentication (email/password) dan **Cloud Firestore** dengan data terisolasi per pengguna (`users/{uid}/devices/{deviceId}`).

**Tech Stack:** Kotlin 2.x, Android Gradle Plugin 8.x, minSdk 24 / targetSdk 35, Material Components 1.12, ConstraintLayout, RecyclerView, Navigation Component (FragmentContainerView + nav_graph.xml), ViewBinding, AndroidX Lifecycle (ViewModel + StateFlow), Coroutines, `androidx.core:core-splashscreen`, Firebase BoM (Auth + Firestore), JUnit4 + kotlinx-coroutines-test, Firebase Emulator Suite + `@firebase/rules-unit-testing`.

**Spec:** Bagian 1–6 dokumen ini adalah PRD/spesifikasi; Bagian 7 adalah rencana implementasinya. Pelaksana membaca keduanya.

---

## Daftar Isi

1. Ringkasan Konsep Aplikasi & Keterkaitan dengan SDG 7
2. Arsitektur Teknis & Alur Kerja (Claude → Stitch AI → XML + Kotlin + Firebase)
3. Spesifikasi Lengkap 14 Fitur Wajib
4. Rumus Perhitungan Energi, Biaya, Simulasi Hemat & Emisi CO₂
5. Struktur Data Firebase & Aturan Keamanan
6. Daftar Screen & Fragment, Alur Navigasi, Panduan Prompt Stitch AI
7. Rencana Implementasi Bertahap (Milestone & Checklist)

---

## 1. Ringkasan Konsep Aplikasi & Keterkaitan dengan SDG 7

### 1.1 Masalah
Banyak rumah tangga tahu besar tagihan atau token listriknya, tetapi tidak tahu **perangkat mana** yang paling boros dan **berapa yang bisa dihemat** jika kebiasaan pemakaian diubah. Tanpa informasi itu, upaya hemat energi hanya berdasarkan perkiraan.

### 1.2 Solusi
**JejakListrik** ("jejak" = jejak pemakaian listrik dan jejak karbon) adalah aplikasi pencatat perangkat elektronik rumah tangga. Pengguna memasukkan daya (watt), jumlah unit, dan jam pemakaian per hari. Aplikasi lalu otomatis menghitung:
- konsumsi energi harian & bulanan (kWh),
- estimasi biaya bulanan berdasarkan golongan tarif PLN pengguna,
- estimasi emisi CO₂,
- peringkat perangkat paling boros,
- simulasi penghematan jika jam pakai dikurangi,
- status dibandingkan target kWh/anggaran bulanan.

### 1.3 Target Pengguna
| Persona | Kebutuhan |
|---|---|
| Kepala rumah tangga / anak kos | Menekan tagihan listrik, tahu perangkat paling boros |
| Pelajar/mahasiswa | Belajar literasi energi & dampak lingkungan |
| Komunitas peduli lingkungan | Mengukur dan mengurangi jejak karbon rumah |

### 1.4 Keterkaitan dengan SDG 7 — Affordable and Clean Energy
| Target SDG 7 | Kontribusi JejakListrik |
|---|---|
| **7.1** Akses energi yang terjangkau | Estimasi biaya per perangkat membuat pengguna bisa mengatur pemakaian sesuai kemampuan bayar (fitur anggaran bulanan). |
| **7.3** Melipatgandakan laju peningkatan efisiensi energi | Peringkat perangkat boros + simulasi pengurangan jam pakai mendorong perubahan perilaku hemat energi. |
| **7.2** Bauran energi terbarukan (tidak langsung) | Estimasi CO₂ membuat dampak listrik berbasis fosil terlihat; halaman Edukasi menjelaskan energi bersih. |
| **SDG 13** (pendukung) Penanganan perubahan iklim | Penghematan kWh dikonversi menjadi kg CO₂ yang dihindari. |

### 1.5 Ruang Lingkup
**Masuk (MVP):** 14 fitur wajib di Bagian 3, satu jenis data utama (perangkat), profil energi per pengguna.
**Di luar MVP (pengembangan berikutnya):** pencatatan angka meter/token harian, grafik riwayat bulanan, notifikasi pengingat, integrasi smart plug, mode offline-first penuh.

### 1.6 Indikator Keberhasilan
- Pengguna bisa mendaftar → menambah perangkat → melihat total kWh & biaya dalam < 2 menit.
- Semua angka di Home, Daftar, dan Detail konsisten (sumber hitung tunggal: `EnergyCalculator`).
- Data pengguna A tidak bisa dibaca/ditulis pengguna B (diuji di emulator rules).

---

## 2. Arsitektur Teknis & Alur Kerja

### 2.1 Alur Kerja 4 Tahap

```
┌───────────────────┐   ┌──────────────────┐   ┌──────────────────────────┐   ┌─────────────────────┐
│ Tahap 1 — Claude  │──▶│ Tahap 2 — Stitch │──▶│ Tahap 3 — Google AI      │──▶│ Tahap 4 — Firebase  │
│ Planning & PRD    │   │ AI: desain UI    │   │ Studio: kode XML+Kotlin  │   │ Auth + Firestore    │
│ (dokumen ini)     │   │ per screen       │   │ (ViewBinding, MVVM)      │   │ + Security Rules    │
└───────────────────┘   └──────────────────┘   └──────────────────────────┘   └─────────────────────┘
   Output: PRD,           Output: mockup +        Output: proyek Android        Output: proyek Firebase,
   struktur data,         palet warna,            Studio yang bisa di-build     google-services.json,
   prompt desain          komponen (export        dan dites                     rules ter-deploy
                          gambar/HTML sbg ref)
```

| Tahap | Input | Kegiatan | Output / Kriteria Selesai |
|---|---|---|---|
| 1. Claude | Kebutuhan tugas | Menyusun PRD, rumus, skema data, prompt | Dokumen ini disetujui |
| 2. Stitch AI | Prompt §6.4 | Generate 11 screen, iterasi warna & layout | Screenshot tiap screen + design tokens (§6.3) |
| 3. Google AI Studio | Screenshot Stitch + prompt §6.5 + Bagian 3–5 | Generate XML layout & Kotlin per tugas (Bagian 7) | `./gradlew assembleDebug testDebugUnitTest` lulus |
| 4. Firebase | Bagian 5 | Buat proyek, aktifkan Email/Password, buat Firestore, deploy rules | Login berhasil, CRUD tersimpan, tes rules lulus |

> **Penting:** Stitch AI menghasilkan desain/HTML, **bukan** XML Android. Hasil Stitch dipakai sebagai **referensi visual** saja; Google AI Studio diminta menerjemahkannya ke XML layout (ConstraintLayout/Material Components). Jangan meminta AI Studio menghasilkan Jetpack Compose.

### 2.2 Arsitektur Aplikasi (MVVM)

```
UI Layer (XML + ViewBinding)
  Activity: Splash, Login, Register, Main, DeviceForm, DeviceDetail
  Fragment (di dalam MainActivity): Home, DeviceList, Edu, Profile
        │ observe StateFlow / panggil fungsi
        ▼
ViewModel Layer
  AuthViewModel, HomeViewModel, DeviceListViewModel,
  DeviceFormViewModel, DeviceDetailViewModel, ProfileViewModel
        │
        ▼
Domain (Kotlin murni, dites JUnit)
  EnergyCalculator, TariffTable, DeviceValidator, NumberParser, Formatters
        │
        ▼
Data Layer (Repository)
  AuthRepository ──▶ FirebaseAuth
  UserRepository ──▶ Firestore users/{uid}
  DeviceRepository ──▶ Firestore users/{uid}/devices
```

**Mengapa Cloud Firestore (bukan Realtime Database):** query terurut (`orderBy`), subkoleksi per pengguna yang rapi, Security Rules dengan validasi tipe data, dan offline persistence aktif secara default di Android.

### 2.3 Struktur Paket & File

```
app/src/main/java/com/jejaklistrik/app/
├── JejakListrikApp.kt                 # Application class
├── domain/
│   ├── model/Device.kt                # data class Device, enum DeviceCategory
│   ├── model/UserProfile.kt           # data class UserProfile
│   ├── model/DeviceEnergy.kt          # hasil hitung per perangkat
│   ├── model/DashboardSummary.kt      # hasil agregat untuk Home
│   ├── EnergyCalculator.kt            # SEMUA rumus Bagian 4
│   ├── TariffTable.kt                 # daftar golongan tarif PLN
│   ├── DeviceValidator.kt             # validasi input form
│   ├── NumberParser.kt                # parsing "1,5" / "1.5"
│   └── Formatters.kt                  # format Rp, kWh, kg
├── data/
│   ├── AuthRepository.kt              # interface + FirebaseAuthRepository
│   ├── UserRepository.kt              # interface + FirestoreUserRepository
│   ├── DeviceRepository.kt            # interface + FirestoreDeviceRepository
│   └── FirestoreMappers.kt            # Device <-> Map<String, Any?>
├── ui/
│   ├── splash/SplashActivity.kt
│   ├── auth/LoginActivity.kt, RegisterActivity.kt, AuthViewModel.kt
│   ├── main/MainActivity.kt
│   ├── home/HomeFragment.kt, HomeViewModel.kt, RankingAdapter.kt, MenuAdapter.kt
│   ├── device/DeviceListFragment.kt, DeviceListViewModel.kt, DeviceAdapter.kt
│   ├── form/DeviceFormActivity.kt, DeviceFormViewModel.kt
│   ├── detail/DeviceDetailActivity.kt, DeviceDetailViewModel.kt
│   ├── edu/EduFragment.kt
│   └── profile/ProfileFragment.kt, ProfileViewModel.kt
└── util/UiState.kt, ViewModelFactory.kt

app/src/main/res/
├── layout/  activity_splash.xml, activity_login.xml, activity_register.xml,
│            activity_main.xml, activity_device_form.xml, activity_device_detail.xml,
│            fragment_home.xml, fragment_device_list.xml, fragment_edu.xml,
│            fragment_profile.xml, item_device.xml, item_ranking.xml, item_menu.xml
├── navigation/nav_graph.xml
├── menu/bottom_nav_menu.xml
├── values/colors.xml, themes.xml, strings.xml, dimens.xml
└── drawable/ic_logo_jejaklistrik.xml (vector), ikon kategori

app/src/test/java/com/jejaklistrik/app/   # unit test JVM
firebase/firestore.rules, firebase/firestore.indexes.json, firebase/tests/rules.test.js
```

---

## 3. Spesifikasi Lengkap 14 Fitur Wajib

Notasi alur Firebase: `Auth` = FirebaseAuth, `FS` = Cloud Firestore.

### F1. Splash Screen
- **User Story:** Sebagai pengguna, saya ingin melihat logo JejakListrik saat membuka aplikasi, lalu langsung diarahkan ke halaman yang sesuai status login saya.
- **Komponen XML:** `activity_splash.xml` — `ConstraintLayout` berisi `ImageView` (logo vector), `TextView` nama aplikasi & tagline "Kenali jejak listrikmu", `CircularProgressIndicator`. Tema `Theme.JejakListrik.Splash` (core-splashscreen) dengan `windowSplashScreenAnimatedIcon` = logo.
- **Launcher:** `SplashActivity` ber-`intent-filter` MAIN/LAUNCHER di `AndroidManifest.xml`; ikon launcher adaptif `ic_launcher` (logo petir + daun).
- **Alur Firebase:** `Auth.currentUser != null` → `MainActivity`; jika null → `LoginActivity`. Durasi tampil minimum 1 detik. `finish()` agar tidak bisa kembali dengan tombol Back.
- **Kriteria Terima:** Tidak ada kedipan layar putih; pengguna yang sudah login tidak melihat halaman Login.

### F2. Login
- **User Story:** Sebagai pengguna terdaftar, saya ingin masuk dengan email dan kata sandi agar data perangkat saya tersedia.
- **Komponen XML:** `activity_login.xml` — `ScrollView` > `ConstraintLayout`; logo; 2× `TextInputLayout` + `TextInputEditText` (email `inputType="textEmailAddress"`, password dengan `endIconMode="password_toggle"`); `MaterialButton` "Masuk"; `TextView` tautan "Belum punya akun? Daftar"; `LinearProgressIndicator` (gone saat idle).
- **Alur Firebase:** `Auth.signInWithEmailAndPassword(email, pass)` → sukses: `MainActivity` (flag `NEW_TASK | CLEAR_TASK`) → gagal: pesan error di `TextInputLayout.error` / Snackbar.
- **Validasi:** email format valid; password tidak kosong. Tombol dinonaktifkan saat loading.
- **Pemetaan error:** `FirebaseAuthInvalidCredentialsException`/`InvalidUser` → "Email atau kata sandi salah"; `FirebaseNetworkException` → "Tidak ada koneksi internet".

### F3. Register
- **User Story:** Sebagai pengguna baru, saya ingin membuat akun dengan nama, email, dan kata sandi.
- **Komponen XML:** `activity_register.xml` — `TextInputLayout` untuk Nama, Email, Kata Sandi, Konfirmasi Kata Sandi; `MaterialButton` "Daftar"; tautan "Sudah punya akun? Masuk"; `LinearProgressIndicator`.
- **Validasi:** nama 2–50 karakter; email valid; password ≥ 6 karakter (batas Firebase); konfirmasi sama.
- **Alur Firebase:**
  1. `Auth.createUserWithEmailAndPassword()`
  2. `user.updateProfile(displayName = nama)`
  3. `FS.collection("users").document(uid).set(profilDefault)` — profil default: `powerVa = 1300`, `tariffCode = "R1_1300"`, `tariffPerKwh = 1444.70`, `monthlyTargetKwh = 150.0`, `monthlyBudgetRp = 250000.0`, `emissionFactor = 0.87`.
  4. Arahkan ke `MainActivity`.
- **Catatan:** Jika langkah 3 gagal, `UserRepository.observeProfile()` akan membuat profil default saat pertama dibaca (lihat Review Focus #3).

### F4. Home Page (Dashboard)
- **User Story:** Sebagai pengguna, saya ingin melihat ringkasan konsumsi dan biaya listrik bulan ini serta perangkat paling boros dalam satu layar.
- **Komponen XML:** `fragment_home.xml` — `NestedScrollView` > `LinearLayout` vertikal:
  - Header: `TextView` "Halo, {nama}" + chip golongan daya (`Chip` "1.300 VA").
  - **Kartu Ringkasan** (`MaterialCardView`): Estimasi kWh/bulan, Estimasi Biaya/bulan, Emisi CO₂/bulan (3 kolom `LinearLayout`).
  - **Kartu Target**: `LinearProgressIndicator` (persen terhadap target kWh) + `TextView` status (Aman/Waspada/Melebihi) dengan warna hijau/kuning/merah + sisa anggaran Rp.
  - **Menu Cepat** (F5): `RecyclerView` `GridLayoutManager(4)`.
  - **Top 3 Perangkat Paling Boros**: `RecyclerView` `item_ranking.xml` (nomor peringkat, nama, kWh, Rp, `LinearProgressIndicator` persentase kontribusi).
  - **Empty state**: `LinearLayout` (ilustrasi + "Belum ada perangkat" + tombol "Tambah Perangkat") saat daftar kosong.
- **Alur Firebase:** `HomeViewModel` meng-collect `UserRepository.observeProfile(uid)` dan `DeviceRepository.observeDevices(uid)` (snapshot listener) → `combine` → `EnergyCalculator.summarize(devices, profile)` → `DashboardSummary`. Data otomatis ter-update saat perangkat ditambah/diubah.

### F5. List Menu (Navigasi)
- **User Story:** Sebagai pengguna, saya ingin menu yang jelas untuk berpindah antar fitur.
- **Komponen XML:**
  - `activity_main.xml` — `ConstraintLayout` berisi `MaterialToolbar`, `FragmentContainerView` (`androidx.navigation.fragment.NavHostFragment`, `app:navGraph="@navigation/nav_graph"`), `BottomNavigationView` (`menu/bottom_nav_menu.xml`) dengan 4 item: **Beranda**, **Perangkat**, **Edukasi**, **Profil**; `ExtendedFloatingActionButton` "Tambah" (tampil di Beranda & Perangkat).
  - **Menu Cepat** di Home: grid `item_menu.xml` (ikon + label): *Tambah Perangkat*, *Daftar Perangkat*, *Tips Hemat*, *Profil Energi*.
- **Alur:** `NavigationUI.setupWithNavController(bottomNav, navController)`; item Menu Cepat memanggil `navController.navigate(id)` atau `startActivity(DeviceFormActivity)`.

### F6. Create — Tambah Perangkat
- **User Story:** Sebagai pengguna, saya ingin menambahkan perangkat elektronik beserta daya dan jam pemakaiannya agar konsumsinya dihitung otomatis.
- **Komponen XML:** `activity_device_form.xml` — `MaterialToolbar` (judul "Tambah Perangkat"), `ScrollView` berisi:
  - `TextInputLayout` Nama Perangkat (contoh: "AC Kamar").
  - `TextInputLayout` gaya `ExposedDropdownMenu` + `MaterialAutoCompleteTextView` Kategori (AC, Kulkas, Lampu, TV, Kipas, Mesin Cuci, Rice Cooker, Komputer/Laptop, Pompa Air, Setrika, Dispenser, Lainnya).
  - `TextInputLayout` Daya (Watt) — `inputType="number"`.
  - `TextInputLayout` Jumlah Unit — `inputType="number"`, default 1.
  - `TextInputLayout` Jam Pemakaian/Hari — `inputType="numberDecimal"` + `Slider` 0–24 step 0,5 yang tersinkron.
  - `TextInputLayout` Hari Pakai/Bulan — default 30.
  - `TextInputLayout` Daya Standby (Watt, opsional) — default 0.
  - `TextInputLayout` Catatan (opsional, multiline).
  - **Kartu Pratinjau Langsung**: kWh/bulan, Rp/bulan, kg CO₂ (berubah saat input diketik).
  - `MaterialButton` "Simpan".
- **Alur Firebase:** validasi (`DeviceValidator`) → `FS.collection("users/{uid}/devices").add(map)` dengan `createdAt` & `updatedAt` = `FieldValue.serverTimestamp()` → `finish()` + Snackbar "Perangkat ditambahkan".

### F7. Read — Daftar Perangkat dengan Perhitungan Otomatis
- **User Story:** Sebagai pengguna, saya ingin melihat semua perangkat saya beserta kWh dan biaya bulanannya.
- **Komponen XML:** `fragment_device_list.xml` — `ChipGroup` urutkan (Terboros / Nama / Terbaru), `SearchView` (opsional), `RecyclerView` dengan `item_device.xml`: `MaterialCardView` > ikon kategori, nama, "800 W × 1 unit · 8 jam/hari", `TextView` kWh/bulan, `TextView` Rp/bulan, `ImageButton` menu ⋮ (Edit / Hapus). Footer total. Empty state seperti Home.
- **Alur Firebase:** `observeDevices(uid)` (`orderBy("createdAt", DESCENDING)`) → mapping ke `DeviceEnergy` via `EnergyCalculator` → `ListAdapter` + `DiffUtil`. Klik item → `DeviceDetailActivity` dengan extra `deviceId`.

### F8. Update — Edit Perangkat
- **User Story:** Sebagai pengguna, saya ingin mengubah data perangkat (mis. jam pakai berkurang) dan melihat angka diperbarui.
- **Komponen XML:** memakai ulang `activity_device_form.xml`; judul toolbar "Edit Perangkat", field terisi data lama.
- **Alur Firebase:** `DeviceFormActivity` menerima extra `EXTRA_DEVICE_ID` → `DeviceRepository.getDevice(uid, id)` mengisi form → simpan dengan `document(id).update(map + updatedAt)`; `createdAt` tidak diubah.

### F9. Delete — Hapus Perangkat
- **User Story:** Sebagai pengguna, saya ingin menghapus perangkat yang sudah tidak dipakai, dengan konfirmasi agar tidak terhapus tak sengaja.
- **Komponen XML:** `MaterialAlertDialogBuilder` "Hapus {nama}?" (Batal / Hapus); dipicu dari menu ⋮ di daftar dan tombol hapus di Detail. Setelah terhapus: `Snackbar` dengan aksi **"Urungkan"** (menulis ulang dokumen dengan id & data yang sama).
- **Alur Firebase:** `FS.document("users/{uid}/devices/{id}").delete()`; listener daftar otomatis memperbarui UI dan Home.

### F10. Detail Perangkat
- **User Story:** Sebagai pengguna, saya ingin melihat rincian konsumsi sebuah perangkat dan mensimulasikan berapa yang bisa dihemat jika jam pemakaiannya dikurangi.
- **Komponen XML:** `activity_device_detail.xml` — `CoordinatorLayout` + `AppBarLayout`/`MaterialToolbar` (aksi Edit & Hapus), `NestedScrollView`:
  - **Kartu Info**: kategori, daya, unit, jam/hari, hari/bulan, standby, catatan.
  - **Kartu Konsumsi**: kWh/hari, kWh/bulan, kWh/tahun, Rp/hari, Rp/bulan, Rp/tahun, kontribusi % terhadap total rumah.
  - **Kartu Simulasi Hemat**: `Slider` "Kurangi jam pakai" 0 … jam saat ini (step 0,5) → hasil: hemat kWh/bulan, hemat Rp/bulan, Rp/tahun, CO₂ dihindari kg/bulan; `MaterialButton` "Terapkan ke perangkat" (meng-update `hoursPerDay`).
  - **Kartu Dampak CO₂**: kg CO₂/bulan & /tahun + padanan: "setara {n} pohon menyerap CO₂ selama 1 tahun".
  - **Tips** kontekstual per kategori (string resource).
- **Alur Firebase:** `observeDevice(uid, id)` (snapshot listener dokumen) + `observeProfile(uid)` + `observeDevices(uid)` (untuk persentase kontribusi). Jika dokumen terhapus → `finish()`.

### F11. Profile & Pengaturan Profil Energi
- **User Story:** Sebagai pengguna, saya ingin mengatur daya listrik, golongan tarif, target kWh, dan anggaran bulanan agar perhitungan sesuai kondisi rumah saya.
- **Komponen XML:** `fragment_profile.xml` — `ShapeableImageView` avatar inisial, nama & email; kartu **Profil Energi**: `ExposedDropdownMenu` Golongan Tarif (lihat §4.6, otomatis mengisi daya VA & tarif/kWh), `TextInputLayout` Tarif per kWh (bisa diubah manual), `TextInputLayout` Target kWh/bulan, `TextInputLayout` Anggaran Rp/bulan, `TextInputLayout` Faktor Emisi (kg CO₂/kWh, lanjutan); `MaterialButton` "Simpan Pengaturan"; `MaterialButton` (style Outlined, warna error) "Keluar".
- **Alur Firebase:** `observeProfile(uid)` mengisi form → `UserRepository.updateProfile(uid, profile)` dengan `set(…, SetOptions.merge())` + `updatedAt`. Nama juga disinkronkan ke `Auth.updateProfile(displayName)`.

### F12. Fragment — Halaman Informasi Tambahan
- **User Story:** Sebagai pengguna, saya ingin membaca edukasi singkat tentang hemat energi dan SDG 7.
- **Komponen XML:** `fragment_edu.xml` — `NestedScrollView` berisi kartu-kartu: "Apa itu SDG 7?", "Cara membaca label watt", "10 Tips Hemat Listrik", "Apa itu faktor emisi?", "Rumus yang dipakai aplikasi" (konten dari `strings.xml`, statis, tanpa Firebase).
- **Peran Fragment & integrasinya:**
  - `MainActivity` adalah *host* tunggal; empat layar tab (**HomeFragment, DeviceListFragment, EduFragment, ProfileFragment**) adalah Fragment yang ditukar di dalam `FragmentContainerView` oleh `NavHostFragment` sesuai `nav_graph.xml`.
  - Setiap Fragment memakai ViewBinding dengan pola aman siklus hidup:
    `private var _binding: FragmentHomeBinding? = null` → di-`inflate` di `onCreateView`, di-null-kan di `onDestroyView`.
  - Pengumpulan Flow memakai `viewLifecycleOwner.lifecycleScope` + `repeatOnLifecycle(STARTED)` agar listener tidak bocor.
  - ViewModel bersama yang perlu (mis. profil) bisa diambil lewat `activityViewModels()`.
  - Keuntungan: navigasi tab cepat tanpa membuat Activity baru, satu Toolbar & BottomNav, state tab dipertahankan oleh Navigation Component.

### F13. Logout
- **User Story:** Sebagai pengguna, saya ingin keluar dari akun dengan aman.
- **Komponen XML:** tombol "Keluar" di `fragment_profile.xml` + dialog konfirmasi `MaterialAlertDialogBuilder`.
- **Alur Firebase:** `AuthRepository.signOut()` → `Auth.signOut()` → `startActivity(LoginActivity)` dengan `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK` sehingga Back tidak kembali ke data pengguna. Semua snapshot listener dilepas otomatis karena Activity/Fragment dihancurkan (`awaitClose { registration.remove() }`).

### F14. Database Firebase
- **User Story:** Sebagai pengguna, saya ingin data saya tersimpan di cloud, tetap ada saat ganti perangkat, dan tidak bisa diakses orang lain.
- **Rincian:** Lihat Bagian 5 (struktur koleksi, field, relasi per user, rules, index).

### Matriks Ringkas Fitur × Screen × Firebase

| # | Fitur | Screen | Operasi Firebase |
|---|---|---|---|
| 1 | Splash | SplashActivity | `Auth.currentUser` |
| 2 | Login | LoginActivity | `signInWithEmailAndPassword` |
| 3 | Register | RegisterActivity | `createUser…` + `users/{uid}.set` |
| 4 | Home | HomeFragment | listen `users/{uid}` + `devices` |
| 5 | List Menu | MainActivity (BottomNav) + grid Home | — |
| 6 | Create | DeviceFormActivity | `devices.add` |
| 7 | Read | DeviceListFragment | listen `devices` orderBy |
| 8 | Update | DeviceFormActivity (mode edit) | `devices/{id}.update` |
| 9 | Delete | Dialog di List/Detail | `devices/{id}.delete` |
| 10 | Detail | DeviceDetailActivity | listen `devices/{id}` |
| 11 | Profile | ProfileFragment | `users/{uid}.set(merge)` |
| 12 | Fragment | Home/DeviceList/Edu/Profile Fragment | — |
| 13 | Logout | ProfileFragment | `Auth.signOut` |
| 14 | Database | — | Firestore + rules |

---

## 4. Rumus Perhitungan Energi, Biaya, Simulasi Hemat & Emisi CO₂

Semua rumus diimplementasikan **hanya** di `EnergyCalculator.kt` (Kotlin murni). UI tidak boleh menghitung sendiri.

### 4.1 Variabel
| Simbol | Field | Satuan | Keterangan |
|---|---|---|---|
| P | `powerWatt` | W | daya aktif per unit |
| S | `standbyWatt` | W | daya siaga per unit (0 jika tidak ada) |
| n | `quantity` | unit | jumlah unit |
| h | `hoursPerDay` | jam | jam aktif per hari (0–24) |
| d | `daysPerMonth` | hari | 1–31, default 30 |
| T | `tariffPerKwh` | Rp/kWh | dari profil |
| EF | `emissionFactor` | kg CO₂/kWh | dari profil, default 0,87 |

### 4.2 Energi
```
kWh_harian   = [ P × n × h  +  S × n × (24 − h) ] / 1000
kWh_bulanan  = kWh_harian × d
kWh_tahunan  = kWh_bulanan × 12
```
Contoh: AC 800 W, 1 unit, 8 jam/hari, standby 2 W, 30 hari
→ harian = (800×1×8 + 2×1×16)/1000 = (6400 + 32)/1000 = **6,432 kWh**
→ bulanan = 6,432 × 30 = **192,96 kWh**

### 4.3 Biaya
```
Biaya_bulanan (Rp) = kWh_bulanan × T
```
Contoh (R-1 1.300 VA, T = 1.444,70): 192,96 × 1.444,70 = **Rp278.769,31** → ditampilkan **Rp278.769**.

### 4.4 Emisi CO₂
```
CO2_bulanan (kg) = kWh_bulanan × EF
Pohon_setara      = (CO2_bulanan × 12) / 22        // ±22 kg CO₂ diserap 1 pohon per tahun (asumsi edukatif)
```
Contoh: 192,96 × 0,87 = **167,88 kg CO₂/bulan**.

> EF default **0,87 kg CO₂/kWh** adalah nilai pendekatan untuk jaringan listrik Indonesia (sistem Jawa-Madura-Bali). Nilai ini disimpan di profil dan dapat diubah pengguna; perbarui dengan publikasi faktor emisi Kementerian ESDM terbaru sebelum aplikasi dirilis. Tampilkan label "estimasi" di UI.

### 4.5 Simulasi Hemat (mengurangi jam pakai sebesar Δ jam/hari)
Saat jam aktif berkurang, perangkat beralih ke mode standby selama Δ jam tersebut, sehingga:
```
Δ_efektif         = min(Δ, h)                     // tidak boleh melebihi jam pakai saat ini
hemat_kWh_bulanan = (P − S) × n × Δ_efektif × d / 1000
hemat_Rp_bulanan  = hemat_kWh_bulanan × T
hemat_Rp_tahunan  = hemat_Rp_bulanan × 12
CO2_dihindari     = hemat_kWh_bulanan × EF
```
Contoh AC di atas, Δ = 2 jam: (800 − 2) × 1 × 2 × 30 / 1000 = **47,88 kWh** → **Rp69.172** /bulan → **41,66 kg CO₂**.

### 4.6 Agregat Dashboard, Peringkat & Status Target
```
Total_kWh   = Σ kWh_bulanan(perangkat_i)
Total_Rp    = Total_kWh × T
Total_CO2   = Total_kWh × EF
Kontribusi_i (%) = kWh_bulanan_i / Total_kWh × 100      // 0 jika Total_kWh = 0
Peringkat   = urutkan perangkat berdasarkan kWh_bulanan menurun; Top 3 di Home
Persen_target = Total_kWh / monthlyTargetKwh × 100      // jika target ≤ 0 → status NO_TARGET
Status: < 80% → SAFE (hijau) | 80–100% → WARNING (kuning) | > 100% → OVER (merah)
Sisa_anggaran = monthlyBudgetRp − Total_Rp               // boleh negatif, tampil merah
```

### 4.7 Tabel Golongan Tarif (TariffTable)
Tarif PLN triwulan IV 2026 (Oktober–Desember) ditetapkan tidak berubah dari periode sebelumnya. Nilai di bawah dipakai sebagai default dan bisa diubah manual di Profil.

| `tariffCode` | Label | Daya (VA) | Rp/kWh |
|---|---|---|---|
| `R1_450_S` | R-1 450 VA (subsidi) | 450 | 415,00 |
| `R1_900_S` | R-1 900 VA (subsidi) | 900 | 605,00 |
| `R1_900_RTM` | R-1 900 VA (non-subsidi/RTM) | 900 | 1.352,00 |
| `R1_1300` | R-1 1.300 VA | 1300 | 1.444,70 |
| `R1_2200` | R-1 2.200 VA | 2200 | 1.444,70 |
| `R2_3500` | R-2 3.500–5.500 VA | 3500 | 1.699,53 |
| `R3_6600` | R-3 ≥ 6.600 VA | 6600 | 1.699,53 |
| `CUSTOM` | Tarif manual | (isian) | (isian) |

### 4.8 Pembulatan & Format
- Hitung dengan `Double` penuh; bulatkan **hanya saat ditampilkan**.
- kWh: 2 desimal ("192,96 kWh"); Rp: tanpa desimal, `Locale("id","ID")` ("Rp278.769"); CO₂: 1 desimal ("167,9 kg").
- Input desimal menerima koma **dan** titik ("1,5" = "1.5" = 1,5 jam).

### 4.9 Batas Validasi Input
| Field | Aturan |
|---|---|
| name | 1–50 karakter setelah trim |
| powerWatt | bilangan bulat 1–10.000 |
| quantity | bilangan bulat 1–100 |
| hoursPerDay | 0–24, kelipatan bebas |
| daysPerMonth | bilangan bulat 1–31 |
| standbyWatt | 0 ≤ S ≤ P |
| tariffPerKwh | > 0 dan ≤ 10.000 |
| monthlyTargetKwh / monthlyBudgetRp | ≥ 0 |
| emissionFactor | 0–2 |

---

## 5. Rancangan Struktur Data Firebase & Aturan Keamanan

### 5.1 Struktur Koleksi (Cloud Firestore)

```
users (collection)
└── {uid} (document)                 ← id = Firebase Auth UID (relasi 1:1 dengan akun)
    ├── name: string
    ├── email: string
    ├── powerVa: number              (450 | 900 | 1300 | 2200 | 3500 | 6600 | custom)
    ├── tariffCode: string           (lihat §4.7)
    ├── tariffPerKwh: number
    ├── monthlyTargetKwh: number
    ├── monthlyBudgetRp: number
    ├── emissionFactor: number
    ├── createdAt: timestamp
    ├── updatedAt: timestamp
    └── devices (subcollection)      ← relasi 1:N, hanya milik {uid}
        └── {deviceId} (auto-id)
            ├── name: string
            ├── category: string     (AC | FRIDGE | LAMP | TV | FAN | WASHER | RICE_COOKER
            │                          | COMPUTER | WATER_PUMP | IRON | DISPENSER | OTHER)
            ├── powerWatt: number (int)
            ├── quantity: number (int)
            ├── hoursPerDay: number
            ├── daysPerMonth: number (int)
            ├── standbyWatt: number
            ├── notes: string
            ├── createdAt: timestamp
            └── updatedAt: timestamp
```

**Prinsip desain:**
- Hasil hitung (kWh, Rp, CO₂) **tidak disimpan** — selalu dihitung dari data mentah, sehingga perubahan tarif di Profil langsung memperbarui semua angka.
- Relasi per user lewat jalur (path) dokumen, bukan field `userId`, sehingga rules sederhana dan query tidak perlu filter tambahan.

**Contoh dokumen:**
```json
// users/abc123
{ "name": "Otter", "email": "otter@mail.com", "powerVa": 1300, "tariffCode": "R1_1300",
  "tariffPerKwh": 1444.70, "monthlyTargetKwh": 150, "monthlyBudgetRp": 250000,
  "emissionFactor": 0.87, "createdAt": "<ts>", "updatedAt": "<ts>" }

// users/abc123/devices/Xk29…
{ "name": "AC Kamar", "category": "AC", "powerWatt": 800, "quantity": 1, "hoursPerDay": 8,
  "daysPerMonth": 30, "standbyWatt": 2, "notes": "", "createdAt": "<ts>", "updatedAt": "<ts>" }
```

### 5.2 Security Rules (`firebase/firestore.rules`)

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    function signedIn() { return request.auth != null; }
    function isOwner(uid) { return signedIn() && request.auth.uid == uid; }

    function validProfile(d) {
      return d.name is string && d.name.size() >= 1 && d.name.size() <= 50
        && d.tariffPerKwh is number && d.tariffPerKwh > 0 && d.tariffPerKwh <= 10000
        && d.monthlyTargetKwh is number && d.monthlyTargetKwh >= 0
        && d.monthlyBudgetRp is number && d.monthlyBudgetRp >= 0
        && d.emissionFactor is number && d.emissionFactor >= 0 && d.emissionFactor <= 2;
    }

    function validDevice(d) {
      return d.keys().hasOnly(['name','category','powerWatt','quantity','hoursPerDay',
                               'daysPerMonth','standbyWatt','notes','createdAt','updatedAt'])
        && d.name is string && d.name.size() >= 1 && d.name.size() <= 50
        && d.category is string
        && d.powerWatt is int && d.powerWatt >= 1 && d.powerWatt <= 10000
        && d.quantity is int && d.quantity >= 1 && d.quantity <= 100
        && d.hoursPerDay is number && d.hoursPerDay >= 0 && d.hoursPerDay <= 24
        && d.daysPerMonth is int && d.daysPerMonth >= 1 && d.daysPerMonth <= 31
        && d.standbyWatt is number && d.standbyWatt >= 0 && d.standbyWatt <= d.powerWatt;
    }

    match /users/{uid} {
      allow read, delete: if isOwner(uid);
      allow create, update: if isOwner(uid) && validProfile(request.resource.data);

      match /devices/{deviceId} {
        allow read, delete: if isOwner(uid);
        allow create, update: if isOwner(uid) && validDevice(request.resource.data);
      }
    }
    // Semua path lain tertutup secara default.
  }
}
```

### 5.3 Index
Query `devices.orderBy("createdAt", DESC)` memakai index satu field otomatis — **tidak perlu** composite index. Pengurutan "Terboros" dan "Nama" dilakukan di klien (data per user kecil).

### 5.4 Konfigurasi Proyek Firebase
1. Buat proyek di Firebase Console → tambahkan aplikasi Android dengan package `com.jejaklistrik.app`.
2. Unduh `google-services.json` → letakkan di `app/`. **Jangan** commit ke repositori publik.
3. Authentication → Sign-in method → aktifkan **Email/Password**.
4. Firestore Database → buat database (mode production, lokasi `asia-southeast2` Jakarta).
5. Deploy rules: `firebase deploy --only firestore:rules`.

---

## 6. Daftar Screen & Fragment, Alur Navigasi, Panduan Prompt Stitch AI

### 6.1 Daftar Screen

| # | Nama | Tipe | File XML | Fitur |
|---|---|---|---|---|
| S1 | Splash | Activity | `activity_splash.xml` | F1 |
| S2 | Login | Activity | `activity_login.xml` | F2 |
| S3 | Register | Activity | `activity_register.xml` | F3 |
| S4 | Main (host) | Activity | `activity_main.xml` | F5, F12 |
| S5 | Beranda | Fragment | `fragment_home.xml` | F4, F5 |
| S6 | Perangkat | Fragment | `fragment_device_list.xml` | F7, F9 |
| S7 | Edukasi | Fragment | `fragment_edu.xml` | F12 |
| S8 | Profil | Fragment | `fragment_profile.xml` | F11, F13 |
| S9 | Form Perangkat | Activity | `activity_device_form.xml` | F6, F8 |
| S10 | Detail Perangkat | Activity | `activity_device_detail.xml` | F10, F9 |
| S11 | Dialog Hapus / Logout | Dialog | (MaterialAlertDialog) | F9, F13 |

### 6.2 Alur Navigasi

```
[Splash] ──(sudah login)──────────────────────────────▶ [Main]
   │                                                      │
   └─(belum login)─▶ [Login] ◀──▶ [Register]              │
                       │ sukses        │ sukses           │
                       └───────────────┴─────────────────▶│
                                                          ▼
                 ┌───────────── BottomNavigationView ──────────────┐
                 │  Beranda   │   Perangkat   │  Edukasi  │  Profil │
                 └─────┬──────┴──────┬────────┴───────────┴────┬───┘
                       │ FAB/Menu    │ klik item               │ Keluar
                       ▼             ▼                         ▼
                 [Form Tambah]   [Detail] ──Edit──▶ [Form Edit] [Login] (clear task)
                                    │
                                    └──Hapus──▶ dialog ──▶ kembali ke Perangkat
```

`nav_graph.xml`: `startDestination="@id/homeFragment"`; destinasi `homeFragment`, `deviceListFragment`, `eduFragment`, `profileFragment` (id menu BottomNav **harus sama** dengan id destinasi). Form & Detail adalah Activity terpisah yang dibuka dengan `Intent` + extra `deviceId`.

### 6.3 Design Tokens (dipakai di Stitch & `colors.xml`/`themes.xml`)

| Token | Nilai | Pemakaian |
|---|---|---|
| `colorPrimary` | `#1B7F5A` (hijau energi) | tombol utama, BottomNav aktif |
| `colorOnPrimary` | `#FFFFFF` | teks di atas primer |
| `colorSecondary` | `#F2A900` (kuning listrik) | aksen, ikon petir, FAB |
| `colorTertiary` | `#2F6FDE` | info/edukasi |
| `colorSurface` / `background` | `#F7FAF8` | latar |
| `statusSafe` / `statusWarning` / `statusOver` | `#2E9E5B` / `#E8A317` / `#D64545` | status target |
| Tipografi | Poppins (judul) / Inter (isi) via Downloadable Fonts | — |
| Radius kartu | 16dp; tombol 12dp | — |
| Jarak | kelipatan 8dp; margin layar 16dp | — |
| Tema | `Theme.Material3.Light.NoActionBar` (MaterialComponents) | — |

### 6.4 Panduan Prompt Stitch AI

**Prompt dasar (tempel di awal setiap sesi Stitch):**
> Design a mobile Android app called **"JejakListrik"**, an energy-efficiency tracker for Indonesian households supporting UN SDG 7 (Affordable and Clean Energy). Language of all UI text: **Bahasa Indonesia**. Style: Material Design 3, clean, friendly, eco-tech. Primary color #1B7F5A (green), secondary #F2A900 (electric yellow), background #F7FAF8, cards with 16dp rounded corners and soft shadow, Poppins for headings and Inter for body text. Currency format "Rp278.769", energy "192,96 kWh". Screen size 360×800 dp. The design will be rebuilt with Android XML layouts, so use standard Material components only (TopAppBar, Card, TextField outlined, Button, Chip, BottomNavigation, FAB, Slider, LinearProgressIndicator, Dialog). Avoid custom shapes or effects that XML cannot reproduce easily.

**Prompt per screen:**

| Screen | Prompt Stitch |
|---|---|
| S1 Splash | "Splash screen: centered logo (lightning bolt merged with a leaf) in green and yellow, app name 'JejakListrik' and tagline 'Kenali jejak listrikmu', small circular loader at bottom, plain light background." |
| S2 Login | "Login screen: logo on top, title 'Masuk', outlined text fields 'Email' and 'Kata Sandi' (with show/hide icon), full-width primary button 'Masuk', text link 'Belum punya akun? Daftar' at bottom." |
| S3 Register | "Register screen: title 'Buat Akun', outlined fields 'Nama Lengkap', 'Email', 'Kata Sandi', 'Konfirmasi Kata Sandi', primary button 'Daftar', link 'Sudah punya akun? Masuk'." |
| S5 Beranda | "Home dashboard: greeting 'Halo, Otter' with chip '1.300 VA'; summary card with 3 stats (kWh/bulan, Biaya/bulan, CO₂/bulan); target card with horizontal progress bar 72% labelled 'Aman' in green and 'Sisa anggaran Rp70.000'; quick menu grid of 4 icons (Tambah Perangkat, Daftar Perangkat, Tips Hemat, Profil Energi); section 'Perangkat Paling Boros' with 3 ranked rows showing name, kWh, Rp and a thin contribution bar; bottom navigation with 4 tabs: Beranda, Perangkat, Edukasi, Profil; extended FAB 'Tambah'." |
| S6 Perangkat | "Device list screen: top app bar 'Perangkat Saya', filter chips 'Terboros', 'Nama', 'Terbaru'; list of cards each with category icon, device name, subtitle '800 W × 1 unit · 8 jam/hari', right side 'kWh/bulan' and 'Rp/bulan', overflow menu; sticky footer total; bottom navigation; FAB '+'. Also design the empty state variant." |
| S7 Edukasi | "Education screen: header 'Edukasi Energi' with SDG 7 badge, vertical stack of expandable cards: 'Apa itu SDG 7?', 'Cara Membaca Label Watt', '10 Tips Hemat Listrik', 'Apa itu Faktor Emisi?', 'Rumus Perhitungan'. Bottom navigation." |
| S8 Profil | "Profile screen: avatar with initials, name and email; card 'Profil Energi' with dropdown 'Golongan Tarif', fields 'Tarif per kWh', 'Target kWh/bulan', 'Anggaran Rp/bulan', 'Faktor Emisi (kg CO₂/kWh)'; primary button 'Simpan Pengaturan'; red outlined button 'Keluar'; bottom navigation." |
| S9 Form | "Add device form: top app bar with back arrow 'Tambah Perangkat'; fields: Nama Perangkat, Kategori (dropdown), Daya (Watt), Jumlah Unit, Jam Pemakaian/Hari with slider 0–24, Hari Pakai/Bulan, Daya Standby (opsional), Catatan; a live preview card showing kWh/bulan, Rp/bulan, kg CO₂; full-width button 'Simpan'." |
| S10 Detail | "Device detail: top app bar 'AC Kamar' with edit and delete icons; info card; consumption card with grid kWh & Rp per hari/bulan/tahun and 'Kontribusi 38% dari total'; 'Simulasi Hemat' card with slider 'Kurangi jam pakai: 2 jam' and results 'Hemat 47,88 kWh · Rp69.172/bulan · 41,7 kg CO₂', button 'Terapkan'; CO₂ impact card with tree icon 'setara 91 pohon/tahun'; tips card." |
| S11 Dialog | "Confirmation dialog: title 'Hapus AC Kamar?', body 'Data perangkat akan dihapus.', buttons 'Batal' and 'Hapus' (red)." |

**Tips Stitch:** buat semua screen dalam satu project agar gaya konsisten; ekspor tiap screen sebagai gambar PNG untuk diunggah ke Google AI Studio.

### 6.5 Template Prompt untuk Google AI Studio (Tahap 3)
> Kamu adalah Android developer senior. Buat kode untuk **[Task N dari Bagian 7]** aplikasi JejakListrik. Ketentuan WAJIB: Kotlin; UI **Android XML layout** (ConstraintLayout/LinearLayout, Material Components, RecyclerView, FragmentContainerView) — **jangan gunakan Jetpack Compose**; ViewBinding (`buildFeatures { viewBinding = true }`); MVVM dengan ViewModel + StateFlow; Firebase Auth & Cloud Firestore sesuai struktur data berikut: [tempel §5.1]. Rumus: [tempel Bagian 4]. Gunakan nama kelas, fungsi, dan file persis seperti blok *Interfaces* di task ini: [tempel]. Desain mengikuti gambar terlampir (hasil Stitch) dan design tokens: [tempel §6.3]. Semua teks UI dalam Bahasa Indonesia di `strings.xml`. Sertakan unit test yang disebutkan di task.

---

## 7. Rencana Implementasi Bertahap

### Global Constraints
- Package / applicationId: `com.jejaklistrik.app`.
- Bahasa: Kotlin. UI: **Android XML layout + ViewBinding saja**; dilarang Jetpack Compose & `kotlin-android-extensions`/synthetics.
- minSdk 24, targetSdk 35, compileSdk 35.
- Backend: **Firebase Authentication (Email/Password)** dan **Cloud Firestore**; tidak ada backend lain.
- Data per pengguna hanya di `users/{uid}` dan `users/{uid}/devices/{deviceId}` dengan nama field persis seperti §5.1.
- Semua perhitungan lewat `EnergyCalculator`; rumus persis seperti Bagian 4.
- Default profil: `powerVa=1300`, `tariffCode="R1_1300"`, `tariffPerKwh=1444.70`, `monthlyTargetKwh=150.0`, `monthlyBudgetRp=250000.0`, `emissionFactor=0.87`.
- Semua teks UI Bahasa Indonesia di `res/values/strings.xml`; format angka `Locale("id","ID")`.
- Warna & tipografi sesuai §6.3.
- `google-services.json` tidak di-commit ke repositori publik (`.gitignore`).

### Review Focus
1. **Input desimal berkoma** ("1,5" jam) — pengguna Indonesia mengetik koma; harus terbaca 1,5, bukan error/0. → tes di Task 2.
2. **Daftar perangkat kosong / total 0 kWh** — Home & persentase kontribusi tidak boleh crash (pembagian nol) dan menampilkan empty state. → tes di Task 1 & Task 7.
3. **Dokumen profil belum ada** (penulisan profil saat register gagal/terputus) — aplikasi memakai profil default dan membuatnya, bukan crash/loading selamanya. → tes di Task 4.
4. **Simulasi Δ melebihi jam pakai** atau jam pakai 24 dengan standby — penghematan tidak boleh negatif atau melebihi konsumsi. → tes di Task 1.
5. **Listener setelah logout / dokumen terhapus saat Detail terbuka** — tidak ada error PERMISSION_DENIED yang muncul ke pengguna; Detail menutup sendiri. → tes di Task 10 & Task 11.

### Milestone Ringkas

| Milestone | Task | Hasil yang bisa didemokan |
|---|---|---|
| M0 Desain | (Tahap 2) | 11 screen Stitch + design tokens |
| M1 Fondasi | 1–4 | Logika hitung lulus tes, rules lulus tes emulator, repository siap |
| M2 Autentikasi | 5 | Splash → Register/Login → Main → Logout |
| M3 Kerangka Navigasi | 6 | BottomNav 4 Fragment + Edukasi |
| M4 CRUD & Dashboard | 7–10 | Tambah/lihat/edit/hapus perangkat, Home & Detail + simulasi |
| M5 Profil & Rilis | 11–12 | Pengaturan energi, uji akhir, APK debug |

---

### Task 1: Scaffold proyek + model domain + `EnergyCalculator`

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `.gitignore`
- Create: `app/src/main/java/com/jejaklistrik/app/domain/model/Device.kt`, `UserProfile.kt`, `DeviceEnergy.kt`, `DashboardSummary.kt`
- Create: `app/src/main/java/com/jejaklistrik/app/domain/EnergyCalculator.kt`
- Test: `app/src/test/java/com/jejaklistrik/app/domain/EnergyCalculatorTest.kt`

**Interfaces:**
- Produces:
  - `enum class DeviceCategory { AC, FRIDGE, LAMP, TV, FAN, WASHER, RICE_COOKER, COMPUTER, WATER_PUMP, IRON, DISPENSER, OTHER }`
  - `data class Device(val id: String = "", val name: String, val category: DeviceCategory, val powerWatt: Int, val quantity: Int, val hoursPerDay: Double, val daysPerMonth: Int = 30, val standbyWatt: Double = 0.0, val notes: String = "")`
  - `data class UserProfile(val name: String = "", val email: String = "", val powerVa: Int = 1300, val tariffCode: String = "R1_1300", val tariffPerKwh: Double = 1444.70, val monthlyTargetKwh: Double = 150.0, val monthlyBudgetRp: Double = 250000.0, val emissionFactor: Double = 0.87)`
  - `data class DeviceEnergy(val device: Device, val kwhPerDay: Double, val kwhPerMonth: Double, val kwhPerYear: Double, val costPerMonth: Double, val co2KgPerMonth: Double, val contributionPercent: Double)`
  - `enum class TargetStatus { SAFE, WARNING, OVER, NO_TARGET }`
  - `data class SavingResult(val hoursReduced: Double, val kwhSavedPerMonth: Double, val rpSavedPerMonth: Double, val rpSavedPerYear: Double, val co2AvoidedKgPerMonth: Double)`
  - `data class DashboardSummary(val totalKwhPerMonth: Double, val totalCostPerMonth: Double, val totalCo2KgPerMonth: Double, val targetPercent: Double, val status: TargetStatus, val remainingBudgetRp: Double, val ranking: List<DeviceEnergy>, val deviceCount: Int)`
  - `object EnergyCalculator` dengan:
    - `fun kwhPerDay(d: Device): Double`
    - `fun kwhPerMonth(d: Device): Double`
    - `fun costPerMonth(d: Device, tariffPerKwh: Double): Double`
    - `fun co2PerMonth(d: Device, emissionFactor: Double): Double`
    - `fun treesEquivalentPerYear(co2KgPerMonth: Double): Double`
    - `fun simulateSaving(d: Device, hoursReduced: Double, profile: UserProfile): SavingResult`
    - `fun targetStatus(totalKwh: Double, targetKwh: Double): TargetStatus`
    - `fun summarize(devices: List<Device>, profile: UserProfile): DashboardSummary`

- [ ] **Step 1: Buat proyek Android Studio "Empty Views Activity"**, package `com.jejaklistrik.app`, minSdk 24. Di `app/build.gradle.kts` aktifkan `buildFeatures { viewBinding = true }`, tambahkan plugin `com.google.gms.google-services`, dependensi Firebase BoM (`firebase-auth`, `firebase-firestore`), Material 1.12, Navigation (`navigation-fragment-ktx`, `navigation-ui-ktx`), Lifecycle (`lifecycle-viewmodel-ktx`, `lifecycle-runtime-ktx`), `core-splashscreen`, `kotlinx-coroutines-play-services`, test: `junit:4.13.2`, `kotlinx-coroutines-test`. Tambahkan `app/google-services.json` ke `.gitignore`.
- [ ] **Step 2: Tulis tes gagal** `EnergyCalculatorTest` (delta `1e-6`):

```kotlin
private val ac = Device(name = "AC Kamar", category = DeviceCategory.AC, powerWatt = 800,
    quantity = 1, hoursPerDay = 8.0, daysPerMonth = 30, standbyWatt = 2.0)
private val profile = UserProfile()

@Test fun kwhPerDay_includesStandby() = assertEquals(6.432, EnergyCalculator.kwhPerDay(ac), 1e-6)
@Test fun kwhPerMonth() = assertEquals(192.96, EnergyCalculator.kwhPerMonth(ac), 1e-6)
@Test fun costPerMonth() = assertEquals(278769.312, EnergyCalculator.costPerMonth(ac, 1444.70), 1e-3)
@Test fun co2PerMonth() = assertEquals(167.8752, EnergyCalculator.co2PerMonth(ac, 0.87), 1e-6)
@Test fun hours24_noStandbyHours() {
    val d = ac.copy(hoursPerDay = 24.0)
    assertEquals(19.2, EnergyCalculator.kwhPerDay(d), 1e-6)
}
@Test fun simulate_2hours() {
    val r = EnergyCalculator.simulateSaving(ac, 2.0, profile)
    assertEquals(47.88, r.kwhSavedPerMonth, 1e-6)
    assertEquals(47.88 * 1444.70, r.rpSavedPerMonth, 1e-3)
    assertEquals(47.88 * 0.87, r.co2AvoidedKgPerMonth, 1e-6)
}
@Test fun simulate_clampsToCurrentHours() {          // Review Focus #4
    val r = EnergyCalculator.simulateSaving(ac, 10.0, profile)
    assertEquals(8.0, r.hoursReduced, 1e-9)
    assertTrue(r.kwhSavedPerMonth <= EnergyCalculator.kwhPerMonth(ac))
}
@Test fun simulate_negativeInput_isZero() =
    assertEquals(0.0, EnergyCalculator.simulateSaving(ac, -3.0, profile).kwhSavedPerMonth, 1e-9)
@Test fun targetStatus_thresholds() {
    assertEquals(TargetStatus.SAFE, EnergyCalculator.targetStatus(119.9, 150.0))
    assertEquals(TargetStatus.WARNING, EnergyCalculator.targetStatus(120.0, 150.0))
    assertEquals(TargetStatus.WARNING, EnergyCalculator.targetStatus(150.0, 150.0))
    assertEquals(TargetStatus.OVER, EnergyCalculator.targetStatus(150.1, 150.0))
    assertEquals(TargetStatus.NO_TARGET, EnergyCalculator.targetStatus(50.0, 0.0))
}
@Test fun summarize_empty_noDivisionByZero() {       // Review Focus #2
    val s = EnergyCalculator.summarize(emptyList(), profile)
    assertEquals(0.0, s.totalKwhPerMonth, 0.0); assertEquals(0, s.deviceCount)
    assertTrue(s.ranking.isEmpty()); assertEquals(250000.0, s.remainingBudgetRp, 0.0)
}
@Test fun summarize_rankingDescending_andContributionSums100() {
    val lamp = Device(name = "Lampu", category = DeviceCategory.LAMP, powerWatt = 10, quantity = 5, hoursPerDay = 12.0)
    val s = EnergyCalculator.summarize(listOf(lamp, ac), profile)
    assertEquals("AC Kamar", s.ranking.first().device.name)
    assertEquals(100.0, s.ranking.sumOf { it.contributionPercent }, 1e-6)
}
```

- [ ] **Step 3: Jalankan** `./gradlew :app:testDebugUnitTest --tests "*EnergyCalculatorTest"` → Expected: FAIL (unresolved reference).
- [ ] **Step 4: Implementasikan model & `EnergyCalculator`** sesuai rumus §4.2–4.6 (`hoursReduced` di-clamp `coerceIn(0.0, d.hoursPerDay)`; `contributionPercent = 0.0` jika total 0; `ranking` diurutkan `kwhPerMonth` menurun; pohon = `co2KgPerMonth * 12 / 22`).
- [ ] **Step 5: Jalankan ulang tes** → Expected: PASS semua.
- [ ] **Step 6: Commit** — `git commit -m "feat: scaffold project and energy calculator"`

### Task 2: `TariffTable`, `NumberParser`, `DeviceValidator`, `Formatters`

**Files:**
- Create: `domain/TariffTable.kt`, `domain/NumberParser.kt`, `domain/DeviceValidator.kt`, `domain/Formatters.kt`
- Test: `domain/TariffTableTest.kt`, `domain/NumberParserTest.kt`, `domain/DeviceValidatorTest.kt`, `domain/FormattersTest.kt`

**Interfaces:**
- Consumes: `Device`, `DeviceCategory` (Task 1)
- Produces:
  - `data class Tariff(val code: String, val label: String, val powerVa: Int, val pricePerKwh: Double)`
  - `object TariffTable { val all: List<Tariff>; fun byCode(code: String): Tariff? }` — isi persis tabel §4.7 (tanpa baris `CUSTOM`; `byCode("CUSTOM")` = null).
  - `object NumberParser { fun parseDecimal(raw: String): Double?; fun parseInt(raw: String): Int? }`
  - `data class DeviceInput(val name: String, val category: DeviceCategory?, val powerWatt: String, val quantity: String, val hoursPerDay: String, val daysPerMonth: String, val standbyWatt: String, val notes: String)`
  - `enum class DeviceField { NAME, CATEGORY, POWER, QUANTITY, HOURS, DAYS, STANDBY }`
  - `sealed interface ValidationResult { data class Valid(val device: Device) : ValidationResult; data class Invalid(val errors: Map<DeviceField, Int /* @StringRes */>) : ValidationResult }`
  - `object DeviceValidator { fun validate(input: DeviceInput, id: String = ""): ValidationResult }`
  - `object Formatters { fun rupiah(v: Double): String; fun kwh(v: Double): String; fun co2(v: Double): String }`

- [ ] **Step 1: Tulis tes gagal:**

```kotlin
// NumberParserTest  — Review Focus #1
assertEquals(1.5, NumberParser.parseDecimal("1,5")!!, 1e-9)
assertEquals(1.5, NumberParser.parseDecimal(" 1.5 ")!!, 1e-9)
assertNull(NumberParser.parseDecimal("")); assertNull(NumberParser.parseDecimal("abc"))
assertNull(NumberParser.parseDecimal("1,5,2"))
assertEquals(800, NumberParser.parseInt("800")); assertNull(NumberParser.parseInt("8,5"))

// TariffTableTest
assertEquals(1444.70, TariffTable.byCode("R1_1300")!!.pricePerKwh, 1e-9)
assertEquals(415.0, TariffTable.byCode("R1_450_S")!!.pricePerKwh, 1e-9)
assertEquals(7, TariffTable.all.size)

// DeviceValidatorTest
val ok = DeviceInput("AC Kamar", DeviceCategory.AC, "800", "1", "8", "30", "2", "")
assertTrue(DeviceValidator.validate(ok) is ValidationResult.Valid)
assertTrue((DeviceValidator.validate(ok.copy(hoursPerDay = "7,5")) as ValidationResult.Valid).device.hoursPerDay == 7.5)
fun errs(i: DeviceInput) = (DeviceValidator.validate(i) as ValidationResult.Invalid).errors.keys
assertEquals(setOf(DeviceField.NAME), errs(ok.copy(name = "   ")))
assertEquals(setOf(DeviceField.CATEGORY), errs(ok.copy(category = null)))
assertEquals(setOf(DeviceField.POWER), errs(ok.copy(powerWatt = "0")))
assertEquals(setOf(DeviceField.POWER), errs(ok.copy(powerWatt = "10001")))
assertEquals(setOf(DeviceField.HOURS), errs(ok.copy(hoursPerDay = "24,5")))
assertEquals(setOf(DeviceField.DAYS), errs(ok.copy(daysPerMonth = "32")))
assertEquals(setOf(DeviceField.STANDBY), errs(ok.copy(standbyWatt = "900")))
assertTrue((DeviceValidator.validate(ok.copy(standbyWatt = "")) as ValidationResult.Valid).device.standbyWatt == 0.0)

// FormattersTest
assertEquals("Rp278.769", Formatters.rupiah(278769.312))
assertEquals("192,96 kWh", Formatters.kwh(192.96))
assertEquals("167,9 kg", Formatters.co2(167.8752))
```

- [ ] **Step 2: Jalankan** `./gradlew :app:testDebugUnitTest` → Expected: FAIL.
- [ ] **Step 3: Implementasikan** — `parseDecimal`: trim, ganti satu koma menjadi titik, tolak jika >1 pemisah; `Formatters.rupiah` memakai `NumberFormat.getCurrencyInstance(Locale("id","ID"))` dengan `maximumFractionDigits = 0` lalu hapus spasi (hasil "Rp278.769"); batas validasi persis §4.9; `name` di-trim; standby kosong → 0.0; string error di `strings.xml` (`error_name_required`, `error_power_range`, dst.).
- [ ] **Step 4: Jalankan tes** → Expected: PASS.
- [ ] **Step 5: Commit** — `git commit -m "feat: tariff table, number parsing, validation, formatters"`

### Task 3: Firestore Security Rules + tes emulator

**Files:**
- Create: `firebase/firebase.json`, `firebase/firestore.rules` (isi persis §5.2), `firebase/firestore.indexes.json` (`{"indexes":[],"fieldOverrides":[]}`)
- Test: `firebase/tests/rules.test.js`, `firebase/package.json`

**Interfaces:**
- Produces: rules ter-deploy yang dipakai semua repository (Task 4).

- [ ] **Step 1: Siapkan** `npm i -D @firebase/rules-unit-testing firebase mocha` dan `firebase-tools` (global). Script `"test": "firebase emulators:exec --only firestore 'mocha tests/rules.test.js'"`.
- [ ] **Step 2: Tulis tes gagal** (dengan `projectId: "jejaklistrik-test"`, data perangkat valid = contoh §5.1):
  - `alice dapat create & read users/alice/devices/d1` → `assertSucceeds`
  - `bob tidak dapat read users/alice/devices/d1` → `assertFails`
  - `tanpa login tidak dapat read users/alice` → `assertFails`
  - `alice tidak dapat create device dengan powerWatt 0` → `assertFails`
  - `alice tidak dapat create device dengan field tambahan 'kwh'` → `assertFails`
  - `alice tidak dapat create device dengan standbyWatt > powerWatt` → `assertFails`
  - `alice tidak dapat set profil dengan tariffPerKwh 0` → `assertFails`
  - `alice dapat delete users/alice/devices/d1` → `assertSucceeds`
- [ ] **Step 3: Jalankan** `npm test` (rules masih `allow read, write: if true`) → Expected: FAIL pada kasus penolakan.
- [ ] **Step 4: Tulis `firestore.rules` sesuai §5.2.**
- [ ] **Step 5: Jalankan** `npm test` → Expected: 8 passing.
- [ ] **Step 6: Deploy** `firebase deploy --only firestore:rules` → Expected: "Deploy complete!".
- [ ] **Step 7: Commit** — `git commit -m "feat: firestore security rules with emulator tests"`

### Task 4: Repository (Auth, User, Device) + mapper Firestore

**Files:**
- Create: `data/AuthRepository.kt`, `data/UserRepository.kt`, `data/DeviceRepository.kt`, `data/FirestoreMappers.kt`, `JejakListrikApp.kt`, `util/UiState.kt`, `util/ViewModelFactory.kt`
- Test: `data/FirestoreMappersTest.kt`, `test/.../fakes/FakeAuthRepository.kt`, `FakeUserRepository.kt`, `FakeDeviceRepository.kt`, `data/UserRepositoryDefaultTest.kt`

**Interfaces:**
- Consumes: `Device`, `UserProfile`, `DeviceCategory` (Task 1)
- Produces:
  - `interface AuthRepository { val currentUid: String?; suspend fun signIn(email: String, password: String): Result<Unit>; suspend fun register(name: String, email: String, password: String): Result<String /*uid*/>; fun signOut() }`
  - `interface UserRepository { fun observeProfile(uid: String): Flow<UserProfile>; suspend fun createProfile(uid: String, profile: UserProfile): Result<Unit>; suspend fun updateProfile(uid: String, profile: UserProfile): Result<Unit> }`
  - `interface DeviceRepository { fun observeDevices(uid: String): Flow<List<Device>>; fun observeDevice(uid: String, id: String): Flow<Device?>; suspend fun getDevice(uid: String, id: String): Result<Device?>; suspend fun add(uid: String, device: Device): Result<String>; suspend fun update(uid: String, device: Device): Result<Unit>; suspend fun delete(uid: String, id: String): Result<Unit>; suspend fun restore(uid: String, device: Device): Result<Unit> }`
  - `object FirestoreMappers { fun Device.toMap(): Map<String, Any?>; fun deviceFromMap(id: String, m: Map<String, Any?>): Device?; fun UserProfile.toMap(): Map<String, Any?>; fun profileFromMap(m: Map<String, Any?>?): UserProfile }`
  - `sealed interface UiState<out T> { object Loading; data class Success<T>(val data: T); data class Error(val messageRes: Int) }`
  - Implementasi: `FirebaseAuthRepository`, `FirestoreUserRepository`, `FirestoreDeviceRepository`; instance tunggal disediakan `JejakListrikApp` (service locator sederhana, tanpa Hilt).
  - Fakes di source set test dipakai Task 5–11.

- [ ] **Step 1: Tulis tes gagal** `FirestoreMappersTest`:
  - `toMap()` menghasilkan tepat key §5.1 (tanpa `id`, tanpa `createdAt/updatedAt` — ditambahkan repository); `powerWatt` bertipe `Int`/`Long`.
  - `deviceFromMap` membaca `Long` dari Firestore (`powerWatt = 800L`) menjadi `Int` 800; `category` tak dikenal → `OTHER`; map tanpa `name` → `null`.
  - `profileFromMap(null)` → `UserProfile()` default (Review Focus #3); map parsial → field yang hilang memakai default.
- [ ] **Step 2: Jalankan** → Expected: FAIL.
- [ ] **Step 3: Implementasikan mapper & repository.** Listener memakai `callbackFlow { val reg = ref.addSnapshotListener { … }; awaitClose { reg.remove() } }`. `observeProfile`: jika snapshot tidak ada → emit `UserProfile()` dan panggil `createProfile` sekali. Error `PERMISSION_DENIED` pada listener → `close()` flow tanpa melempar ke UI (Review Focus #5). `add/update` menambahkan `updatedAt = FieldValue.serverTimestamp()`; `add` dan `restore` juga `createdAt`. `register`: create user → `updateProfile(displayName)` → `createProfile(uid, UserProfile(name, email))`; kegagalan createProfile tidak membatalkan register.
- [ ] **Step 4: Jalankan tes** → Expected: PASS.
- [ ] **Step 5: Verifikasi manual** dengan emulator Firestore (`FirebaseFirestore.getInstance().useEmulator("10.0.2.2", 8080)` di build debug opsional).
- [ ] **Step 6: Commit** — `git commit -m "feat: firebase repositories and mappers"`

### Task 5: Splash, Login, Register (F1–F3)

**Files:**
- Create: `ui/splash/SplashActivity.kt`, `ui/auth/LoginActivity.kt`, `ui/auth/RegisterActivity.kt`, `ui/auth/AuthViewModel.kt`
- Create: `res/layout/activity_splash.xml`, `activity_login.xml`, `activity_register.xml`, `res/drawable/ic_logo_jejaklistrik.xml`, `res/values/themes.xml` (tema `Theme.JejakListrik` + `Theme.JejakListrik.Splash`), `colors.xml` (§6.3)
- Modify: `AndroidManifest.xml` (SplashActivity = LAUNCHER, `android:name=".JejakListrikApp"`)
- Test: `ui/auth/AuthViewModelTest.kt`

**Interfaces:**
- Consumes: `AuthRepository`, `UiState`, `FakeAuthRepository` (Task 4)
- Produces:
  - `class AuthViewModel(repo: AuthRepository) : ViewModel` dengan `val state: StateFlow<UiState<Unit>?>`, `fun login(email: String, password: String)`, `fun register(name: String, email: String, password: String, confirm: String)`
  - `enum class AuthField { NAME, EMAIL, PASSWORD, CONFIRM }` dan `val fieldErrors: StateFlow<Map<AuthField, Int>>`
  - `MainActivity` (dibuat kosong di sini, diisi Task 6) sebagai tujuan sukses.

- [ ] **Step 1: Tulis tes gagal** `AuthViewModelTest` (pakai `StandardTestDispatcher` + `Dispatchers.setMain`):
  - `login dengan email "bukan-email"` → `fieldErrors` berisi `EMAIL`, repo tidak dipanggil.
  - `register password "12345"` → error `PASSWORD`; `confirm` berbeda → error `CONFIRM`; nama 1 huruf → error `NAME`.
  - `login sukses` (fake mengembalikan `Result.success`) → state `Success`.
  - `login gagal` (fake melempar `FirebaseAuthInvalidCredentialsException` dibungkus Result) → `Error(R.string.error_wrong_credentials)`.
- [ ] **Step 2: Jalankan** → Expected: FAIL.
- [ ] **Step 3: Implementasikan ViewModel** (validasi email dengan regex sederhana `^[^@\s]+@[^@\s]+\.[^@\s]+$` agar bisa dites di JVM tanpa `Patterns`).
- [ ] **Step 4: Jalankan tes** → Expected: PASS.
- [ ] **Step 5: Bangun layout XML** sesuai F1–F3 dan screenshot Stitch S1–S3; hubungkan dengan ViewBinding. `SplashActivity`: `installSplashScreen()`, cek `authRepository.currentUid`, `setKeepOnScreenCondition` ≥ 1 detik, lalu `startActivity` + `finish()`.
- [ ] **Step 6: Verifikasi manual** di emulator: daftar akun baru → dokumen `users/{uid}` muncul di Firestore Console; tutup & buka aplikasi → langsung ke Main; email salah → pesan Indonesia.
- [ ] **Step 7: Commit** — `git commit -m "feat: splash, login, register"`

### Task 6: MainActivity, BottomNav, nav_graph, EduFragment (F5, F12)

**Files:**
- Create/Modify: `ui/main/MainActivity.kt`, `res/layout/activity_main.xml`, `res/navigation/nav_graph.xml`, `res/menu/bottom_nav_menu.xml`
- Create: `ui/edu/EduFragment.kt`, `res/layout/fragment_edu.xml`; kerangka kosong `HomeFragment`, `DeviceListFragment`, `ProfileFragment` + layout-nya
- Test: manual (navigasi UI)

**Interfaces:**
- Produces: id destinasi `@id/homeFragment`, `@id/deviceListFragment`, `@id/eduFragment`, `@id/profileFragment` (sama dengan id item menu); `MainActivity.openDeviceForm(deviceId: String? = null)` dan `MainActivity.openDeviceDetail(deviceId: String)` sebagai helper `Intent` yang dipakai fragment; konstanta `const val EXTRA_DEVICE_ID = "extra_device_id"` di `ui/form/DeviceFormActivity.kt` (companion).

- [ ] **Step 1: Buat `nav_graph.xml`** dengan 4 destinasi, `startDestination="@id/homeFragment"`.
- [ ] **Step 2: Buat `activity_main.xml`**: `MaterialToolbar` (atas), `FragmentContainerView` id `nav_host` (`android:name="androidx.navigation.fragment.NavHostFragment"`, `app:defaultNavHost="true"`), `BottomNavigationView` (bawah), `ExtendedFloatingActionButton` "Tambah".
- [ ] **Step 3: Hubungkan** `setupWithNavController(bottomNav, navController)` dan `setupActionBarWithNavController` dengan `AppBarConfiguration(setOf(4 id))`; FAB tampil hanya di `homeFragment` & `deviceListFragment` (via `addOnDestinationChangedListener`). Jika `currentUid == null` saat `onStart` → ke Login.
- [ ] **Step 4: Bangun `EduFragment`** dengan pola binding `_binding`/`onDestroyView` (F12) dan 5 kartu konten dari `strings.xml`.
- [ ] **Step 5: Verifikasi:** `./gradlew assembleDebug` sukses; berpindah 4 tab tanpa crash; rotasi layar mempertahankan tab aktif.
- [ ] **Step 6: Commit** — `git commit -m "feat: main navigation with fragments and edu page"`

### Task 7: Home Dashboard + Menu Cepat (F4, F5)

**Files:**
- Modify: `ui/home/HomeFragment.kt`, `res/layout/fragment_home.xml`
- Create: `ui/home/HomeViewModel.kt`, `ui/home/RankingAdapter.kt`, `ui/home/MenuAdapter.kt`, `res/layout/item_ranking.xml`, `res/layout/item_menu.xml`
- Test: `ui/home/HomeViewModelTest.kt`

**Interfaces:**
- Consumes: `UserRepository.observeProfile`, `DeviceRepository.observeDevices`, `EnergyCalculator.summarize`, `Formatters`, fakes
- Produces: `data class HomeUiState(val userName: String, val tariffLabel: String, val summary: DashboardSummary, val top3: List<DeviceEnergy>, val isEmpty: Boolean)`; `class HomeViewModel(uid: String, users: UserRepository, devices: DeviceRepository) : ViewModel { val state: StateFlow<UiState<HomeUiState>> }`; `data class MenuItem(val iconRes: Int, val labelRes: Int, val action: MenuAction)`; `enum class MenuAction { ADD_DEVICE, DEVICE_LIST, TIPS, PROFILE }`

- [ ] **Step 1: Tulis tes gagal** `HomeViewModelTest`:
  - Fake devices kosong → `isEmpty == true`, `summary.totalKwhPerMonth == 0.0`, `top3` kosong (Review Focus #2).
  - 4 perangkat → `top3.size == 3` dan terurut menurun kWh.
  - Fake profil memancarkan tarif baru (1352.0) → `summary.totalCostPerMonth` ikut berubah tanpa perubahan perangkat.
- [ ] **Step 2: Jalankan** → Expected: FAIL.
- [ ] **Step 3: Implementasikan** `combine(observeProfile, observeDevices) { … }.stateIn(viewModelScope, WhileSubscribed(5000), UiState.Loading)`.
- [ ] **Step 4: Jalankan tes** → Expected: PASS.
- [ ] **Step 5: Bangun `fragment_home.xml`** sesuai F4 & Stitch S5; warna status dari `statusSafe/Warning/Over`; Menu Cepat `GridLayoutManager(requireContext(), 4)` → `ADD_DEVICE` buka form, `DEVICE_LIST`/`TIPS`/`PROFILE` → `findNavController().navigate(...)` ke tab terkait.
- [ ] **Step 6: Verifikasi manual:** tambah perangkat langsung di Firestore Console → Home terupdate tanpa refresh.
- [ ] **Step 7: Commit** — `git commit -m "feat: home dashboard with ranking and quick menu"`

### Task 8: Daftar Perangkat (Read) + Hapus (F7, F9)

**Files:**
- Modify: `ui/device/DeviceListFragment.kt`, `res/layout/fragment_device_list.xml`
- Create: `ui/device/DeviceListViewModel.kt`, `ui/device/DeviceAdapter.kt`, `res/layout/item_device.xml`, `res/menu/menu_device_item.xml`
- Test: `ui/device/DeviceListViewModelTest.kt`

**Interfaces:**
- Consumes: `DeviceRepository` (observeDevices, delete, restore), `UserRepository.observeProfile`, `EnergyCalculator`
- Produces: `enum class SortMode { MOST_WASTEFUL, NAME, NEWEST }`; `class DeviceListViewModel(...) { val items: StateFlow<UiState<List<DeviceEnergy>>>; val totalLabel: StateFlow<String>; fun setSort(mode: SortMode); fun delete(device: Device); fun undoDelete() ; val events: SharedFlow<ListEvent> }`; `sealed interface ListEvent { data class Deleted(val name: String) : ListEvent; data class Failed(val messageRes: Int) : ListEvent }`

- [ ] **Step 1: Tulis tes gagal:**
  - `setSort(MOST_WASTEFUL)` → urutan menurun kWh; `NAME` → alfabet tanpa membedakan huruf besar/kecil; `NEWEST` → urutan asli dari repository.
  - `delete(ac)` → fake repo tidak lagi berisi `ac` dan event `Deleted("AC Kamar")`.
  - `undoDelete()` setelah delete → `restore` dipanggil dengan `id` yang sama, perangkat kembali.
- [ ] **Step 2: Jalankan** → Expected: FAIL.
- [ ] **Step 3: Implementasikan ViewModel**; `DeviceAdapter` sebagai `ListAdapter<DeviceEnergy, VH>` dengan `DiffUtil` berdasarkan `device.id`.
- [ ] **Step 4: Jalankan tes** → Expected: PASS.
- [ ] **Step 5: Bangun UI** (F7, Stitch S6): `ChipGroup` `singleSelection`; menu ⋮ `PopupMenu` Edit/Hapus; dialog konfirmasi `MaterialAlertDialogBuilder`; `Snackbar` dengan aksi "Urungkan"; empty state.
- [ ] **Step 6: Verifikasi manual:** hapus → hilang dari daftar dan Home; urungkan → kembali.
- [ ] **Step 7: Commit** — `git commit -m "feat: device list with sorting and delete/undo"`

### Task 9: Form Tambah & Edit Perangkat (F6, F8)

**Files:**
- Create: `ui/form/DeviceFormActivity.kt`, `ui/form/DeviceFormViewModel.kt`, `res/layout/activity_device_form.xml`, `res/values/arrays.xml` (label kategori)
- Test: `ui/form/DeviceFormViewModelTest.kt`

**Interfaces:**
- Consumes: `DeviceValidator`, `DeviceInput`, `DeviceField`, `EnergyCalculator`, `DeviceRepository` (add, update, getDevice), `UserRepository.observeProfile`
- Produces: `class DeviceFormViewModel(uid: String, deviceId: String?, ...) { val isEdit: Boolean; val initial: StateFlow<Device?>; val preview: StateFlow<SavingPreview?>; val errors: StateFlow<Map<DeviceField, Int>>; val saved: SharedFlow<Unit>; fun onInputChanged(input: DeviceInput); fun save(input: DeviceInput) }`; `data class SavingPreview(val kwhPerMonth: String, val costPerMonth: String, val co2PerMonth: String)` (sudah terformat).

- [ ] **Step 1: Tulis tes gagal:**
  - Mode tambah: `save(valid)` → `add` dipanggil sekali, `saved` memancarkan.
  - Input tidak valid → `errors` berisi field terkait, `add` tidak dipanggil.
  - `onInputChanged` dengan AC contoh → `preview.kwhPerMonth == "192,96 kWh"`, `costPerMonth == "Rp278.769"`.
  - `onInputChanged` input tidak lengkap → `preview == null` (tanpa crash).
  - Mode edit (`deviceId="d1"`) → `initial` terisi dari `getDevice`; `save` memanggil `update` dengan `id == "d1"`, bukan `add`.
- [ ] **Step 2: Jalankan** → Expected: FAIL.
- [ ] **Step 3: Implementasikan ViewModel** dan Activity: `doAfterTextChanged` tiap field → `onInputChanged`; `Slider` jam ↔ field jam tersinkron (pembulatan ke 0,5); error ditampilkan via `TextInputLayout.error`; tombol Simpan nonaktif saat menyimpan.
- [ ] **Step 4: Jalankan tes** → Expected: PASS.
- [ ] **Step 5: Verifikasi manual:** tambah AC contoh → dokumen di Firestore sesuai §5.1 (`powerWatt` integer); edit jam menjadi 6 → Home & Daftar ter-update.
- [ ] **Step 6: Commit** — `git commit -m "feat: add and edit device form with live preview"`

### Task 10: Detail Perangkat + Simulasi Hemat + CO₂ (F10)

**Files:**
- Create: `ui/detail/DeviceDetailActivity.kt`, `ui/detail/DeviceDetailViewModel.kt`, `res/layout/activity_device_detail.xml`, `res/values/strings_tips.xml` (tips per kategori)
- Test: `ui/detail/DeviceDetailViewModelTest.kt`

**Interfaces:**
- Consumes: `DeviceRepository.observeDevice/observeDevices/update/delete`, `UserRepository.observeProfile`, `EnergyCalculator.simulateSaving/treesEquivalentPerYear`
- Produces: `data class DetailUiState(val energy: DeviceEnergy, val costPerDay: Double, val costPerYear: Double, val co2PerYear: Double, val treesPerYear: Double, val saving: SavingResult, val tipRes: Int)`; `class DeviceDetailViewModel(uid: String, deviceId: String, ...) { val state: StateFlow<UiState<DetailUiState>>; val closed: SharedFlow<Unit>; fun setReduction(hours: Double); fun applyReduction(); fun delete() }`

- [ ] **Step 1: Tulis tes gagal:**
  - AC contoh, `setReduction(2.0)` → `saving.kwhSavedPerMonth == 47.88`.
  - `setReduction(10.0)` → `saving.hoursReduced == 8.0` (clamp).
  - `contributionPercent` dihitung terhadap semua perangkat di fake repo.
  - `applyReduction()` setelah `setReduction(2.0)` → `update` dipanggil dengan `hoursPerDay == 6.0`, lalu reduction di-reset ke 0.
  - Fake `observeDevice` memancarkan `null` (dihapus dari tempat lain) → `closed` memancarkan (Review Focus #5).
- [ ] **Step 2: Jalankan** → Expected: FAIL.
- [ ] **Step 3: Implementasikan** ViewModel dan Activity (F10, Stitch S10); `Slider.valueTo` = `hoursPerDay` perangkat (jika 0 → slider disabled dengan teks "Perangkat tidak dipakai"); label "estimasi" pada kartu CO₂.
- [ ] **Step 4: Jalankan tes** → Expected: PASS.
- [ ] **Step 5: Verifikasi manual:** buka Detail, hapus perangkat yang sama dari Firestore Console → Activity menutup tanpa crash.
- [ ] **Step 6: Commit** — `git commit -m "feat: device detail with saving simulation and co2 impact"`

### Task 11: Profil Energi + Logout (F11, F13)

**Files:**
- Modify: `ui/profile/ProfileFragment.kt`, `res/layout/fragment_profile.xml`
- Create: `ui/profile/ProfileViewModel.kt`
- Test: `ui/profile/ProfileViewModelTest.kt`

**Interfaces:**
- Consumes: `UserRepository`, `AuthRepository.signOut`, `TariffTable`, `NumberParser`
- Produces: `class ProfileViewModel(uid: String, ...) { val profile: StateFlow<UiState<UserProfile>>; val errors: StateFlow<Map<ProfileField, Int>>; val loggedOut: SharedFlow<Unit>; fun onTariffSelected(code: String); fun save(name: String, tariffPerKwh: String, targetKwh: String, budgetRp: String, emissionFactor: String); fun logout() }`; `enum class ProfileField { NAME, TARIFF, TARGET, BUDGET, EMISSION }`

- [ ] **Step 1: Tulis tes gagal:**
  - `onTariffSelected("R1_900_RTM")` → draf profil `powerVa == 900`, `tariffPerKwh == 1352.0`.
  - `save` dengan tarif `"1444,70"` → tersimpan 1444.70; tarif `"0"` → error `TARIFF` (input tarif ditulis tanpa pemisah ribuan, satu pemisah desimal koma/titik).
  - `save` emisi `"3"` → error `EMISSION`.
  - `save` valid → `updateProfile` dipanggil dengan nilai terparse dan `tariffCode = "CUSTOM"` bila tarif diubah manual sehingga tidak sama dengan tabel.
  - `logout()` → `signOut` dipanggil, `loggedOut` memancarkan.
- [ ] **Step 2: Jalankan** → Expected: FAIL.
- [ ] **Step 3: Implementasikan** ViewModel dan Fragment (F11, Stitch S8); dialog konfirmasi logout; saat `loggedOut` → `Intent(LoginActivity)` dengan `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TASK`.
- [ ] **Step 4: Jalankan tes** → Expected: PASS.
- [ ] **Step 5: Verifikasi manual:** ubah golongan → angka Rp di Home berubah; logout → tekan Back tidak kembali ke Main; tidak muncul Snackbar/Toast PERMISSION_DENIED setelah logout (Review Focus #5).
- [ ] **Step 6: Commit** — `git commit -m "feat: energy profile settings and logout"`

### Task 12: Verifikasi Akhir & Rilis Debug

**Files:**
- Create: `docs/TEST_CHECKLIST.md` (hasil centang di bawah)

- [ ] **Step 1: Jalankan semua tes** `./gradlew clean testDebugUnitTest` → Expected: BUILD SUCCESSFUL, 0 gagal. `cd firebase && npm test` → semua passing.
- [ ] **Step 2: Build** `./gradlew assembleDebug` → APK di `app/build/outputs/apk/debug/`.
- [ ] **Step 3: Uji 14 fitur** di emulator/HP (centang di `TEST_CHECKLIST.md`):
  - [ ] F1 Splash tampil logo, routing sesuai status login
  - [ ] F2 Login sukses & pesan error salah sandi / tanpa internet
  - [ ] F3 Register membuat `users/{uid}` dengan default profil
  - [ ] F4 Home menampilkan kWh, Rp, CO₂, status target, Top 3, empty state
  - [ ] F5 BottomNav 4 tab + Menu Cepat berfungsi
  - [ ] F6 Tambah perangkat + pratinjau langsung
  - [ ] F7 Daftar dengan kWh & Rp otomatis + urutan
  - [ ] F8 Edit perangkat memperbarui semua layar
  - [ ] F9 Hapus dengan konfirmasi + urungkan
  - [ ] F10 Detail, simulasi, terapkan, dampak CO₂
  - [ ] F11 Profil energi tersimpan & memengaruhi biaya
  - [ ] F12 Fragment Edukasi & tab lain berjalan di FragmentContainerView
  - [ ] F13 Logout membersihkan back stack
  - [ ] F14 Akun B tidak melihat data akun A (login dua akun bergantian)
- [ ] **Step 4: Uji Review Focus 1–5** secara manual (input "1,5"; akun baru tanpa perangkat; hapus dokumen profil di Console lalu buka app; slider simulasi maksimum; hapus perangkat saat Detail terbuka; logout).
- [ ] **Step 5: Mode pesawat** — tambah perangkat saat offline → muncul di daftar (cache Firestore), tersinkron saat online kembali.
- [ ] **Step 6: Commit** — `git commit -m "chore: final verification checklist"`

---

## Lampiran — Asumsi & Keputusan
| Keputusan | Alasan |
|---|---|
| Firestore dipilih, bukan Realtime Database | Subkoleksi per user, validasi tipe di rules, query terurut |
| Data utama = perangkat; "catatan pemakaian" diwakili jam/hari & hari/bulan per perangkat | Memenuhi CRUD tanpa menambah koleksi kedua; log meter harian masuk pengembangan berikutnya |
| Hasil hitung tidak disimpan di database | Satu sumber kebenaran; perubahan tarif langsung berlaku |
| Tanpa Hilt/DI framework | Mengurangi kerumitan untuk generasi kode AI Studio; service locator di `JejakListrikApp` |
| Form & Detail sebagai Activity, tab sebagai Fragment | Memenuhi syarat Fragment sekaligus memudahkan intent extra `deviceId` |
| Tarif triwulan IV 2026 & EF 0,87 sebagai default yang bisa diubah | Tarif dievaluasi tiap triwulan dan EF diperbarui berkala |
