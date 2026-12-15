# JejakListrik

**Pantau listrik, hemat energi.** JejakListrik membantu penghuni rumah dan kos memahami perkiraan pemakaian listrik, biaya, dan emisi karbon dari perangkat sehari-hari—lalu mencoba langkah penghematan sebelum menerapkannya.

> Proyek Android bertema **SDG 7: Energi Bersih dan Terjangkau**. Semua angka yang ditampilkan merupakan estimasi berdasarkan data perangkat dan pengaturan pengguna, bukan pengukuran meter listrik.

## Daftar isi

- [Fitur](#fitur)
- [Teknologi](#teknologi)
- [Cara perhitungan](#cara-perhitungan)
- [Menjalankan aplikasi](#menjalankan-aplikasi)
- [Firebase](#firebase)
- [Build dan pengujian](#build-dan-pengujian)
- [Struktur proyek](#struktur-proyek)

## Fitur

- **Ringkasan energi:** estimasi pemakaian bulanan, biaya/token atau tagihan, emisi CO₂, status target dan anggaran, serta tiga perangkat paling boros.
- **Pencatatan perangkat:** tambah, ubah, cari, urutkan, hapus, dan pulihkan perangkat. Catat daya, jumlah unit, jam dan hari pemakaian, konsumsi standby, serta catatan.
- **Detail dan simulasi:** lihat estimasi harian, bulanan, dan tahunan; simulasikan pengurangan jam pemakaian, lalu terapkan perubahan ke data perangkat.
- **Profil energi:** pilih preset daya/tarif, atur jenis meteran prabayar atau pascabayar, target kWh, anggaran, serta faktor emisi.
- **Edukasi hemat energi:** tips berdasarkan kategori perangkat, 10 kebiasaan hemat listrik, penjelasan label watt, faktor emisi, rumus, dan konteks SDG 7.
- **Akun dan sinkronisasi:** masuk dengan Google; profil dan perangkat disimpan per pengguna di Cloud Firestore.

## Teknologi

- Kotlin dan Android Jetpack Compose (Material 3)
- AndroidX Navigation, Lifecycle, dan Kotlin Coroutines
- Firebase Authentication dengan Google Sign-In / Credential Manager
- Cloud Firestore dan Firestore Security Rules
- Gradle Kotlin DSL

## Cara perhitungan

Perhitungan menggunakan daya aktif, daya standby, jumlah unit, lama pemakaian, dan hari pemakaian yang dicatat untuk setiap perangkat:

```text
kWh harian   = ((Watt × jam aktif + Watt standby × (24 − jam aktif)) × jumlah unit) ÷ 1.000
kWh bulanan  = kWh harian × hari pemakaian per bulan
kWh tahunan  = kWh bulanan × 12
Biaya        = kWh × tarif per kWh
Emisi CO₂    = kWh × faktor emisi
```

Simulasi menghitung penghematan dari selisih daya aktif dan standby selama jam pemakaian yang dikurangi. Faktor emisi awal aplikasi adalah **0,87 kg CO₂/kWh** dan dapat diubah di profil. Tarif preset adalah nilai bawaan aplikasi; periksa tarif resmi yang berlaku atau gunakan tarif manual agar estimasi lebih sesuai.

## Menjalankan aplikasi

### Prasyarat

- Android Studio yang mendukung Android Gradle Plugin **9.1.1**
- JDK **17** untuk menjalankan Gradle
- Android SDK dengan platform **API 36** dan perangkat/emulator Android **API 24 atau lebih baru**
- Proyek Firebase untuk menggunakan Google Sign-In dan sinkronisasi Firestore

### Langkah

1. Clone repositori dan buka folder proyek di Android Studio:

   ```bash
   git clone https://github.com/ah-badrr/JejakListrik.git
   cd JejakListrik
   ```

2. Siapkan Firebase mengikuti [bagian Firebase](#firebase).
3. Sinkronkan Gradle, pilih konfigurasi **app**, lalu jalankan di perangkat atau emulator.

Atau bangun APK debug dari terminal:

```bash
./gradlew assembleDebug
```

APK tersedia di `app/build/outputs/apk/debug/app-debug.apk`.

## Firebase

Aplikasi memakai Google Sign-In melalui Firebase Authentication dan menyimpan data di Cloud Firestore. Untuk menghubungkan instalasi ke proyek Firebase milik Anda:

1. Tambahkan aplikasi Android dengan application ID `com.aistudio.jejaklistrik.kxmpzq`.
2. Aktifkan **Google** sebagai penyedia sign-in di Firebase Authentication. Ikuti petunjuk Firebase untuk menambahkan SHA-1 debug aplikasi bila diminta.
3. Unduh `google-services.json` untuk aplikasi tersebut dan letakkan di `app/google-services.json`. Plugin Google Services memakai berkas ini untuk menyediakan konfigurasi klien yang diperlukan proses sign-in.
4. Buat database Cloud Firestore dengan ID yang sesuai nilai `firestore_database_id` pada [firebase_applet_config.xml](app/src/main/res/values/firebase_applet_config.xml), atau ubah nilai itu agar cocok dengan database proyek Anda.
5. Terapkan aturan dari [firestore.rules](firestore.rules) ke database:

   ```bash
   firebase deploy --only firestore:rules --project <firebase-project-id>
   ```

Aturan membatasi akses profil dan koleksi perangkat ke pemilik akun, serta memvalidasi bentuk dan rentang data. Struktur data utama:

```text
users/{uid}
users/{uid}/devices/{deviceId}
```

> `firebase.json` mengatur Firestore Emulator di `127.0.0.1:8085` untuk pengujian aturan. Konfigurasi ini tidak otomatis mengarahkan aplikasi Android ke emulator; aplikasi yang dijalankan memakai konfigurasi Firebase pada perangkat.

## Build dan pengujian

Jalankan pengujian unit Kotlin:

```bash
./gradlew testDebugUnitTest
```

Untuk pengujian Android instrumentasi, jalankan emulator/perangkat terlebih dahulu:

```bash
./gradlew connectedDebugAndroidTest
```

Aturan Firestore juga memiliki pengujian berbasis Node.js dan Firestore Emulator. Dengan Node.js, npm, dan Java tersedia:

```bash
npm install --no-save firebase @firebase/rules-unit-testing firebase-tools
npx firebase-tools emulators:exec --project demo-no-project --only firestore "node --test firestore.test.js"
```

Tes aturan mencakup akses tanpa autentikasi dan lintas pengguna, validasi profil/perangkat, pembaruan jam pemakaian, penghapusan, serta pemulihan perangkat.

## Struktur proyek

```text
app/src/main/java/com/example/
├── auth/       # Google Sign-In dan alur autentikasi
├── data/       # Model, repository, dan penanganan Firestore
├── domain/     # Kalkulator energi dan preset tarif/daya
├── ui/         # Layar Compose, navigasi, komponen, dan tema
└── util/       # Validasi, pemetaan error, dan state UI

app/src/test/   # Pengujian unit dan UI lokal
design/         # Berkas desain layar
firestore.rules # Aturan keamanan Cloud Firestore
firestore.test.js
                # Pengujian aturan Firestore di emulator
```
