# SportField Booking

Aplikasi desktop UAS PBOL: Java 21+, Swing/AWT, FlatLaf 3.4, SQLite JDBC 3.53.1.0. Tidak menggunakan frontend/backend web atau framework database. Pengembangan melanjutkan panel dan desain baseline tahap 1.

## Menjalankan

1. Pasang **JDK 21 atau lebih baru**; verifikasi proyek dilakukan pada JDK 25.0.4.1, dengan target bytecode Java 21.
2. Buka `SportFieldBooking/run.bat`. Script mencari JDK dari `JAVA_HOME`, PATH, lalu folder instalasi JDK Windows; selalu melakukan clean build source UTF-8 sebelum menjalankan `com.sportfield.Main`. Class lama dalam `out` tidak dipakai.
3. Admin awal: **admin@sportfield.com / admin123**. Akun ini dibuat otomatis sekali untuk demonstrasi akademik. Customer harus registrasi; email/password sembarang tidak lagi diterima.
4. Dependency sudah ada di `SportFieldBooking/libs`; startup tidak mengunduh apa pun dan tidak memerlukan server database.

Perintah dari root repository:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File SportFieldBooking/build.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File SportFieldBooking/test.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File SportFieldBooking/package.ps1
```

Output build: `SportFieldBooking/build/classes`. Paket pengumpulan: `SportFieldBooking/build/SportFieldBooking-java.zip`. Script paket hanya menyertakan source Java, dependency, script, dan README; tidak menyertakan `sportfield-web`, `references`, `out`, cache build, atau database pengguna. Setelah ekstrak ZIP, jalankan `SportFieldBooking/run.bat`.

### IntelliJ IDEA

- Buka folder proyek, pilih Project SDK **JDK 21+**, language level 21 dan encoding UTF-8.
- Tandai `SportFieldBooking/src/main/java` sebagai **Sources Root**, `SportFieldBooking/src/test/java` sebagai **Test Sources Root**.
- Tandai `SportFieldBooking/src/main/resources` sebagai **Resources Root**, agar foto autentikasi tersedia pada classpath.
- Tambahkan kedua JAR dalam `SportFieldBooking/libs` ke **Module Dependencies**.
- Buat Application run configuration: main class `com.sportfield.Main`, working directory `SportFieldBooking`, **Build** sebelum launch; VM option `--enable-native-access=ALL-UNNAMED`.
- Tandai `build`, `out`, `data`, `references`, dan `sportfield-web` sebagai **Excluded** jika membuka root repository.
- Konfigurasi IntelliJ dijelaskan berdasarkan struktur proyek; pengoperasian IDE secara interaktif belum diuji. Build dan GUI melalui script telah diuji.

## Data dan portabilitas

Database dibuat otomatis di `SportFieldBooking/data/sportfield.db`. `AppPaths` menemukan folder proyek dari lokasi class, bukan bergantung pada working directory. Lokasi bisa diganti dengan VM option `-Dsportfield.dataDir=D:/folder-data`; bila proyek tidak dapat ditemukan, fallback adalah `${user.home}/.sportfield-booking`.

Foto yang dipilih admin (maksimal 2 MB) disalin sebagai PNG ke `data/photos`, dengan path relatif disimpan dalam database. Untuk memindahkan instalasi beserta data, tutup aplikasi lalu salin **seluruh folder data**, bukan hanya file DB. Data tidak dihapus oleh clean build. Empat lapangan contoh disimpan sekali saat database masih kosong; tidak ada booking/statistik dummy.

## Struktur dan konsep PBOL

| Package / file | Tanggung jawab dan contoh konsep |
|---|---|
| `model/User`, `SportField`, `Reservation`, `Payment`, `BookingRequest` | Record Java dengan field privat final/accessor: encapsulation dan data immutable. Constructor `SportField` menjaga nama, tarif, dan jam operasional. |
| `model/PaymentMethod` | Enum dengan implementasi `paidOnBooking()` dan `description()` berbeda untuk tunai/transfer. Abstract method dan polymorphism digunakan untuk perbedaan perilaku nyata. |
| `model/Reservation` | Enum status; `duration()`, `total()`, `displayStatus()`. Nominal `long` rupiah, tanggal/jam `LocalDate`/`LocalTime`. Tarif dan nama lapangan saat booking menjadi snapshot historis. |
| `database/Database` | Koneksi, schema, `read()` dan `transaction()`. Functional interface `SqlWork<T>` menerima pekerjaan JDBC; transaksi memakai `BEGIN IMMEDIATE`, commit/rollback. |
| `database/AppPaths` | Resolusi lokasi DB dan foto portabel. |
| `repository/UserRepository`, `FieldRepository`, `ReservationRepository` | Query per entitas, pemetaan ResultSet ke model. Payment disimpan bersama reservasi karena siklus hidupnya satu-ke-satu. |
| `service/AuthService`, `PasswordHasher` | Registrasi, login, role admin; PBKDF2-HMAC-SHA256, salt acak 16 byte, 600.000 iterasi, verifikasi hash constant-time. |
| `service/FieldService` | Simpan/nonaktifkan lapangan, validasi jadwal terhadap booking aktif, impor foto. |
| `service/BookingService` | Ketersediaan, booking atomik, benturan slot, kepemilikan customer, pembayaran dan pembatalan. |
| `ui/MainFrame` | Navigasi dan koordinasi callback; operasi database/hash melalui `SwingWorker`. Panel tidak dibangun ulang setiap login; daftar lapangan hanya dirender ulang bila data berubah. |
| `ui/auth`, `ui/customer`, `ui/admin`, `ui/components` | Panel Swing dan komponen visual lama dipertahankan. Inheritance dari JPanel/JFrame dan override rendering adalah penerapan inheritance yang relevan. |
| `ui/DisplayFormat` | Format rupiah/tanggal serta teks multiline Swing native. |

Tidak dibuat hierarki pengguna, generic repository, atau class abstrak kosong. `String[]` yang tersisa hanya untuk label menu/kolom/pilihan UI dan format hash; model bisnis tidak lagi memakai array berindeks. GUI tidak berisi query SQL.

## Database dan aturan transaksi

DDL berada di `database/Database.initialize()`. Query runtime berada di `repository`.

| Tabel | Isi dan constraint utama |
|---|---|
| `users` | ID, nama, email unik case-insensitive, telepon, hash password, role dengan CHECK. |
| `fields` | ID, nama unik, jenis, tarif positif, jam buka/tutup, aktif, deskripsi, path foto. Jadwal harian disimpan di sini karena UI hanya mengatur jam operasional tetap. |
| `reservations` | FK user/lapangan, tanggal dan interval waktu, tarif/nama snapshot, status, waktu pembuatan; indeks untuk pemilik dan pencarian slot. |
| `payments` | PK sekaligus FK reservasi (1:1), metode, status, waktu pembayaran; CHECK konsistensi status/waktu. |

`foreign_keys=ON` dan `busy_timeout=5000` diterapkan pada setiap koneksi. Query berparameter memakai PreparedStatement dan resource ditutup dengan try-with-resources. Saat booking, transaksi mengambil write lock **sebelum** membaca jadwal, tarif, status aktif dan benturan; reservasi dan payment disimpan bersama atau sama-sama rollback. Dua instance yang memesan slot sama tidak dapat sama-sama berhasil.

## Fitur aktual

- **Akun & Profil:** registrasi, login, ubah profil (nama & nomor HP), dan ubah password dengan verifikasi password lama dari SQLite; password bukan plaintext; riwayat hanya milik user login. Admin memiliki daftar seluruh reservasi dan dapat membuat reservasi langsung untuk customer terdaftar.
- **Lapangan:** tambah, edit, nonaktifkan/aktifkan kembali lewat form; customer dan admin memakai sumber data yang sama. Nonaktifkan tidak menghapus riwayat.
- **Jadwal:** jam operasional admin mengatur jumlah/jam slot customer. Perubahan yang memotong reservasi mendatang ditolak. Tidak ada jadwal menginap lintas tengah malam atau pengecualian tanggal/hari libur.
- **Booking & Kedaluwarsa:** 1–3 jam berurutan, waktu masa depan, harga dihitung dalam rupiah. Reservasi belum dibayar kedaluwarsa otomatis setelah 30 menit atau saat jadwal dimulai (mana lebih dahulu), melepas slot, dan tidak dapat dikonfirmasi admin. Migrasi schema aman menjaga database lama tetap utuh.
- **Pembayaran & Bukti Reservasi:** tunai menunggu konfirmasi penerimaan oleh admin; transfer secara eksplisit **SIMULASI**, otomatis lunas tanpa koneksi bank. Customer dapat mengubah booking belum dibayar ke transfer simulasi, melihat bukti reservasi setelah booking atau lewat riwayat, dan mencetaknya via `PrinterJob` Java.
- **Pembatalan:** hanya booking belum dibayar, belum kedaluwarsa, dan belum dimulai; slot kembali tersedia. Booking lunas tidak dapat dibatalkan, mengikuti batasan baseline (belum ada refund).
- **Riwayat/statistik:** data aktual; booking terkonfirmasi yang waktu akhirnya lewat ditampilkan Selesai. Dashboard admin dan laporan menghitung dari data tersimpan.
- **Laporan & Grafik:** filter status/periode, grafik batang `Graphics2D` (pendapatan lunas, jumlah reservasi, lapangan terpopuler), dan ekspor CSV dari data aktual.
- **GUI:** halaman detail, kalender, animasi kartu, form, sidebar, dan alur utama dipertahankan. Komponen non-fungsional ("Ingat saya", "Lupa password?", pencarian dummy sidebar) telah dibersihkan. HTML inline diganti komponen Swing native.

## Bukti pengujian

Pengujian menggunakan database temporer terpisah, bukan DB pengguna. Hasil terakhir pengembangan:

```text
BUILD OK: 48 source files; JDK: C:\Program Files\Java\jdk-25.0.4.1\
PASS: persistence in fresh JVM
PASS: 48 integration checks
PASS: Swing login, detail, booking, transfer, slot blocking, account isolation, admin add, shared fields, schedule
```

- `IntegrationTest`: registrasi/login invalid-valid, email duplikat, hash/salt, otorisasi admin, isolasi akun, ubah profil & password, booking langsung oleh admin, kedaluwarsa pembayaran 30 menit & pelepasan slot, migrasi DB lama tanpa hapus data, lapangan tambah/edit/nonaktif, jadwal, total, benturan, batas slot, tarif kedaluwarsa, pembatalan, tunai/transfer/ubah metode, konfirmasi tunai admin, rollback saat insert payment sengaja digagalkan, booking bersamaan, foto relatif, pemindahan data, foreign key/integrity check, persistensi melalui **JVM baru**.
- `BaselineSmokeTest`: membuka frame nyata pada EDT, menjalankan callback panel dan menunggu SwingWorker; menguji booking/riwayat/bukti reservasi/profil/isolation, pembatalan, konfirmasi tunai admin, simpan lapangan dan jadwal, filter laporan, akurasi data grafik statistik, serta penulisan CSV. Dialog error tak terduga menyebabkan test gagal. Screenshot seluruh halaman utama tersimpan di `SportFieldBooking/screenshots/`.
- Tes Swing memerlukan desktop grafis. Tes bukan pengujian manual seluruh kombinasi ukuran layar atau seluruh interaksi mouse.
- Checksum driver diverifikasi terhadap Maven Central; detail di `SportFieldBooking/libs/README.md`.

## Batasan yang masih ada

- Transfer bukan payment gateway; tidak ada OTP, cloud, refund, atau reset password otomatis.
- Notifikasi real-time antar-instance tidak tersedia; navigasi/refresh membaca ulang data, dan konfirmasi tetap memvalidasi langsung di database.
- Dialog OS `JFileChooser` saat ekspor CSV, dialog `PrinterJob` saat cetak bukti, dan dialog konfirmasi `JOptionPane` interaktif belum diklik otomatis penuh di smoke test (logika inti `writeCsv`, `confirmCash`, dan `cancel` sudah terverifikasi).
- Foto lama yang tidak lagi dirujuk tidak otomatis dihapus. Pemindahan seluruh folder `data` tetap mempertahankan foto aktif.

Branch kerja: `fitur-ui-lapangan`. Perubahan baseline tahap 1 dipertahankan; tidak dilakukan commit, push, reset, atau penghapusan proyek referensi web.

## Redesign autentikasi

`LoginPanel` dan `RegisterPanel` memakai `AuthLayout`: satu kartu putih membulat, form kiri sekitar 40%, fotografi kanan sekitar 60%, font Segoe UI, input pill berborder tipis, tombol charcoal solid, serta link navigasi yang berfungsi. Form registrasi memakai scroll sehingga semua input dan tombol tetap terjangkau pada 1366×768. Layout dashboard dan halaman lain tidak diubah oleh redesign ini.

`PhotoCarouselPanel` memakai empat foto olahraga asli dari Pexels (tenis, badminton, basketball, futsal). Foto lokal dan kredit/lisensinya ada di `src/main/resources/images/auth/`. Build menyalinnya ke classpath; paket ZIP menyertakan foto serta `CREDITS.md`, tanpa akses jaringan saat runtime.

Foto asli dicache bersama kedua halaman dan dipreload sebelum EDT membuka jendela. Hasil crop juga dicache per ukuran panel. Satu `javax.swing.Timer` per carousel menjalankan jeda 5 detik dan slide kanan-ke-kiri sekitar 600 ms dengan easing cosine ease-in-out. Transisi terakhir-ke-pertama memakai perhitungan modulo yang sama. Hanya area foto yang repaint; form dan wordmark tidak bergerak. Timer berhenti ketika panel tersembunyi/dispose atau setelah login.

`AuthUiTest` ditambahkan ke `test.ps1` dan telah lulus: proporsi layout, foto classpath/cache bersama, scroll registrasi, registrasi invalid/valid, konfirmasi password, login invalid/valid, navigasi, siklus empat foto termasuk loop, posisi form tetap, serta timer berhenti setelah login. Semua pengujian memakai database sementara; service dan schema tidak diubah untuk redesign.

Screenshot terbaru: `SportFieldBooking/screenshots/auth-login.png`, `auth-register.png`, dan `auth-register-bottom.png`. Screenshot dihasilkan dari render frame Swing aktual pada 1366×768; `Robot.createScreenCapture` pada environment pengujian menghasilkan gambar hitam, sehingga tangkapan desktop fisik tidak digunakan. Render transisi juga tersedia sebagai `auth-transition.png`.
