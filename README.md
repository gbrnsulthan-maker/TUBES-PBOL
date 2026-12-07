# SportField Booking

Aplikasi desktop **UAS Pemrograman Berorientasi Objek Lanjutan (PBOL)** untuk manajemen reservasi lapangan olahraga berbasis **Java 21+**, **Swing/AWT**, **FlatLaf 3.4**, dan **MySQL + MySQL Connector/J 9.5.0** (JDBC murni tanpa framework ORM/web).

Folder aplikasi aktif berada di `SportFieldBooking/`, terhubung ke database relasional MySQL **`sportfield_booking`** (9 tabel ternormalisasi dengan 16 kategori olahraga, 32 lapangan di Medan, dan slot jadwal).

---

## Panduan Menjalankan (Dari Clone Sampai Jalan)

### 1. Prasyarat
- **JDK 21 atau lebih baru** (diverifikasi pada JDK 25.0.4.1 dengan target bytecode `--release 21`).
- **MySQL / MariaDB Server** aktif pada port default `3306` (misalnya melalui **Laragon**, **XAMPP**, atau instalasi MySQL Server lokal).
- Dependency runtime (`flatlaf-3.4.jar` dan `mysql-connector-j-9.5.0.jar`) sudah tersedia di `SportFieldBooking/libs/` sehingga tidak perlu mengunduh dependency saat startup.

### 2. Setup Database MySQL (`sportfield_booking`)
Import kedua skrip SQL secara berurutan untuk membentuk database **`sportfield_booking`** beserta 16 kategori olahraga, 32 lapangan, akun admin awal, dan slot jadwal:

```powershell
# Contoh menggunakan CLI mysql (sesuaikan user/password jika berbeda)
mysql -u root < database/sportfield_booking.sql
mysql -u root < database/migration_full_integration.sql
```

Atau import file `database/sportfield_booking.sql` diikuti `database/migration_full_integration.sql` melalui phpMyAdmin / HeidiSQL / MySQL Workbench.

#### Konfigurasi Koneksi Default & Override
Secara default, `Database.java` terhubung ke:
- **URL:** `jdbc:mysql://127.0.0.1:3306/sportfield_booking?connectionTimeZone=LOCAL&connectTimeout=5000&socketTimeout=15000`
- **Username:** `root`
- **Password:** *(kosong)*

Jika konfigurasi MySQL lokal Anda berbeda (misalnya menggunakan password atau port lain), Anda dapat melakukan override dengan salah satu cara berikut:
1. **File `SportFieldBooking/data/mysql.properties`:**
   ```properties
   db.url=jdbc:mysql://127.0.0.1:3306/sportfield_booking?connectionTimeZone=LOCAL&connectTimeout=5000&socketTimeout=15000
   db.username=root
   db.password=password_anda
   ```
2. **JVM System Properties (prioritas lebih tinggi dari `mysql.properties`):**
   ```text
   -Dsportfield.jdbc.url=jdbc:mysql://127.0.0.1:3306/sportfield_booking?connectionTimeZone=LOCAL
   -Dsportfield.jdbc.user=root
   -Dsportfield.jdbc.password=password_anda
   ```
3. **Lokasi folder data & foto:** default di `SportFieldBooking/data` (dapat diganti dengan `-Dsportfield.dataDir=D:/folder-data`; fallback `${user.home}/.sportfield-booking`).

### 3. Menjalankan Aplikasi
Dari root repository, jalankan:

```powershell
.\SportFieldBooking\run.bat
```

Script `run.bat` otomatis mencari JDK dari `JAVA_HOME`, `PATH`, lalu folder instalasi JDK Windows, melakukan clean build UTF-8 (`SportFieldBooking/build.ps1`), menyalin resource classpath, lalu menjalankan `com.sportfield.Main`.

### 4. Akun Default & Registrasi
- **Admin bawaan:** `admin@sportfield.com` / `admin123` (otomatis dipastikan tersedia dan dimigrasi ke hash PBKDF2 saat startup).
- **Customer:** Silakan mendaftar melalui halaman **Register** (email unik, validasi format nama/nomor HP Indonesia, password minimal 6 karakter yang disimpan menggunakan PBKDF2-HMAC-SHA256).

### 5. Perintah Build, Test, dan Package
Jalankan dari root repository:

```powershell
# Clean build (output di SportFieldBooking/build/classes)
powershell -NoProfile -ExecutionPolicy Bypass -File SportFieldBooking/build.ps1

# Jalankan seluruh automated test pada database test terisolasi (sportfield_booking_test_*)
powershell -NoProfile -ExecutionPolicy Bypass -File SportFieldBooking/test.ps1

# Buat paket ZIP pengumpulan (SportFieldBooking/build/SportFieldBooking-java.zip)
powershell -NoProfile -ExecutionPolicy Bypass -File SportFieldBooking/package.ps1
```

> **Catatan keamanan test:** `test.ps1` menggunakan `TestDatabases.java` yang membuat schema temporer acak `sportfield_booking_test_<uuid>` dan otomatis menghapusnya saat JVM selesai, sehingga **tidak pernah mengubah atau menghapus data pada database `sportfield_booking` utama**.

### Konfigurasi IntelliJ IDEA (Opsional)
- Buka folder proyek, atur Project SDK **JDK 21+**, language level **21**, encoding **UTF-8**.
- Tandai `SportFieldBooking/src/main/java` sebagai **Sources Root**, `SportFieldBooking/src/test/java` sebagai **Test Sources Root**, dan `SportFieldBooking/src/main/resources` sebagai **Resources Root**.
- Tambahkan `flatlaf-3.4.jar` dan `mysql-connector-j-9.5.0.jar` dari `SportFieldBooking/libs/` ke **Module Dependencies**.
- Buat Run Configuration: Main class `com.sportfield.Main`, Working directory `SportFieldBooking`, VM option `--enable-native-access=ALL-UNNAMED`.

---

## Penyimpanan Foto & Portabilitas
- Foto lapangan yang diunggah admin (JPG/PNG, maksimal 2 MB) disalin sebagai PNG ke `SportFieldBooking/data/photos/` dan path relatifnya disimpan pada kolom `fields.photo_path`.
- Lapangan dengan `photo_path = NULL` otomatis menampilkan gambar default berdasarkan kategori olahraga melalui `FieldVisuals`.
- Clean build tidak menghapus folder `data/` maupun isi database MySQL.

---

## Struktur Package & Konsep PBOL / OOP

Seluruh source code aktif berada di `SportFieldBooking/src/main/java/com/sportfield/`:

| Package / Class | Tanggung Jawab & Penerapan Konsep PBOL/OOP |
|---|---|
| `model/User`, `Category`, `SportField`, `OpeningHours`, `BookingRequest`, `Payment`, `Reservation` | **Encapsulation & Immutability** menggunakan Java `record` dengan validasi invariant pada compact constructor (tarif rupiah `long`, jam operasional valid, `SportField.SportType` dengan `equals`/`hashCode` case-insensitive dan `toString()` bersih). |
| `model/PaymentMethod` | **Polymorphism & Abstraction pada Enum:** abstract method `displayName()`, `description()`, `confirmationNote()`, serta `paidOnBooking()` dengan implementasi khusus untuk `TUNAI`, `TRANSFER`, dan `QRIS`. |
| `model/Reservation` | Enkapsulasi aturan bisnis domain (`duration()`, `total()`, `paymentDeadline()`, `isPaymentExpired()`, `canCancel()`, `displayStatus()`). |
| `database/Database`, `AppPaths`, `DemoData` | Koneksi JDBC MySQL, inisialisasi skema idempotent (`schema.sql`), manajemen transaksi InnoDB (`read()` & `transaction()` via functional interface `SqlWork<T>` dengan `setAutoCommit(false)`, `commit()`, dan `rollback()`). |
| `repository/CategoryRepository`, `UserRepository`, `FieldRepository`, `ScheduleRepository`, `ReservationRepository` | **Separation of Concerns / Data Access Layer:** seluruh query SQL berparameter (`PreparedStatement`) dan pemetaan `ResultSet` ke model domain (termasuk `JOIN` relasional `fields -> sports`, `field_schedules`, `reservation_schedules`, `payments`, `payment_histories`, `cancellation_requests`). |
| `service/AuthService`, `PasswordHasher` | Autentikasi, registrasi, manajemen profil & status pengguna; hashing password **PBKDF2-HMAC-SHA256** (salt acak 16 byte, 600.000 iterasi, perbandingan constant-time). |
| `service/FieldService` | CRUD lapangan, pengelolaan kategori (`sports`), validasi & sinkronisasi jadwal mingguan ke `field_schedules`, serta impor foto lokal. |
| `service/BookingService` | Ketersediaan slot riil, pemesanan atomik dengan InnoDB row lock (`SELECT ... FOR UPDATE`), kedaluwarsa otomatis 30 menit, konfirmasi & verifikasi pembayaran (`TUNAI`, `TRANSFER`, `QRIS`), pengajuan & persetujuan pembatalan, serta audit riwayat pembayaran. |
| `ui/MainFrame`, `Theme`, `DisplayFormat` | Koordinasi navigasi `CardLayout`, eksekusi query latar belakang menggunakan `SwingWorker` (EDT tetap responsif), dan utilitas format rupiah/tanggal/status. |
| `ui/auth`, `ui/customer`, `ui/admin`, `ui/components` | **Inheritance & Custom Rendering:** turunan `JPanel`/`JFrame`/`AbstractCellEditor`/`JTable` untuk autentikasi (`AuthLayout`, `PhotoCarouselPanel`), katalog & booking customer, serta manajemen admin (`AdminDashboard`, `ManageFieldPanel`, `AddFieldPanel`, `ManageSchedulePanel`, `ReservationPanel`, `ReportPanel`, `StatisticsChartPanel`, `AdminToolsPanel`). |

GUI tidak memuat query SQL langsung; seluruh aturan bisnis dan akses database dijalankan lewat layer `service` dan `repository`.

---

## Skema Database Relasional (`sportfield_booking`)

Database MySQL menggunakan engine **InnoDB** dengan 9 tabel ternormalisasi dan integritas referensial penuh:

| Tabel | Peran & Relasi Utama |
|---|---|
| `sports` | Master kategori olahraga (`id`, `name` UNIQUE, `is_active`). Relasi `1 -> N` ke `fields`. |
| `users` | Akun admin & customer (`id`, `name`, `email` UNIQUE, `phone`, `password_hash`, `role`, `is_active`). Relasi `1 -> N` ke `reservations` dan `cancellation_requests`. |
| `fields` | Data lapangan (`id`, `name`, `sport_id` FK `sports.id`, `description`, `location`, `surface_type`, `price_per_hour`, `status`, `photo_path`, `facilities`, `opening_time`, `closing_time`). Relasi `1 -> N` ke `field_schedules`. |
| `field_schedules` | Slot per tanggal & jam (`id`, `field_id` FK `fields.id`, `schedule_date`, `start_time`, `end_time`, `status`: `AVAILABLE`/`BOOKED`/`BLOCKED`/`CLOSED`). |
| `reservations` | Header reservasi (`id`, `user_id` FK `users.id`, `booking_code` UNIQUE, `booking_date`, `duration_hours`, `start_time`, `end_time`, `total_amount`, `status`: `PENDING_PAYMENT`/`WAITING_VERIFICATION`/`CONFIRMED`/`COMPLETED`/`CANCELLATION_REQUESTED`/`CANCELLED`/`EXPIRED`). |
| `reservation_schedules` | Tabel penghubung (`reservation_id` FK `reservations.id`, `schedule_id` FK `field_schedules.id`) untuk booking multi-jam (1–3 jam). |
| `payments` | Pembayaran 1-ke-1 (`reservation_id` FK & UNIQUE, `amount`, `method`: `CASH`/`BANK_TRANSFER`/`QRIS`, `status`: `PENDING`/`WAITING_VERIFICATION`/`PAID`/`REJECTED`/`REFUNDED`, `admin_note`, `submitted_at`, `verified_at`). |
| `payment_histories` | Jejak audit perubahan & verifikasi pembayaran (`payment_id` FK `payments.id`, `admin_id`, `from_status`, `to_status`, `note`, `changed_at`). |
| `cancellation_requests` | Pengajuan pembatalan pelanggan (`reservation_id` FK `reservations.id`, `user_id` FK `users.id`, `admin_id`, `reason`, `status`: `REQUESTED`/`APPROVED`/`REJECTED`, `requested_at`, `processed_at`). |

Pencegahan double-booking pada transaksi bersamaan menggunakan isolasi `READ COMMITTED` dan penguncian baris InnoDB (`SELECT ... FOR UPDATE` pada `fields` dan `field_schedules`), sehingga seluruh perubahan pada `reservations`, `reservation_schedules`, `field_schedules`, `payments`, dan `payment_histories` bersifat atomik (commit bersama atau rollback bersama).

---

## Fitur Aktual

- **Autentikasi & Profil:** Login & registrasi dengan desain split-screen (`AuthLayout` + `PhotoCarouselPanel` 4 foto olahraga), validasi input, ubah profil, dan ubah password dengan verifikasi password lama.
- **Katalog & Detail Lapangan (Customer):** Menampilkan seluruh lapangan aktif (32 lapangan di 16 kategori dinamis dari `sports`), pencarian & filter kategori, detail lengkap (lokasi, indoor/outdoor, fasilitas, jam operasional, rekomendasi lapangan lain), serta fallback gambar otomatis bila `photo_path = NULL`.
- **Pilih Slot & Reservasi:** Menampilkan ketersediaan slot riil dari `field_schedules`, booking 1–3 jam berurutan di masa depan, kedaluwarsa otomatis setelah 30 menit atau saat jadwal dimulai (slot otomatis kembali `AVAILABLE`), serta pemilihan metode pembayaran (**Tunai**, **Transfer**, **QRIS**).
- **Riwayat, Bukti, Ubah Metode, & Pembatalan (Customer):** Melihat riwayat reservasi pribadi, mencetak bukti reservasi via `PrinterJob`, mengubah metode pembayaran selama belum dibayar & belum kedaluwarsa, serta mengajukan pembatalan ke admin.
- **Dashboard & Operasional Admin:**
  - **Dashboard Admin:** Ringkasan statistik aktual & tabel reservasi terbaru.
  - **Kelola Lapangan (`ManageFieldPanel` & `AddFieldPanel`):** Tambah, edit, dan nonaktifkan lapangan dengan kategori dinamis dari `sports` dan upload foto lokal.
  - **Kelola Jadwal (`ManageSchedulePanel`):** Atur jam operasional mingguan (Senin–Minggu / hari libur) yang disinkronkan ke `field_schedules` sambil melindungi slot berstatus `BOOKED`.
  - **Daftar Reservasi (`ReservationPanel`):** Filter status/tanggal, pencarian, pagination, buat reservasi langsung untuk customer terdaftar, serta tombol **Konfirmasi Pembayaran** yang mendukung **Tunai**, **Transfer**, maupun **QRIS** berstatus `Menunggu Pembayaran`.
  - **Laporan & Grafik (`ReportPanel` & `StatisticsChartPanel`):** Filter periode/status, grafik batang `Graphics2D`, dan ekspor CSV dari data aktual.
  - **Administrasi (`AdminToolsPanel`):** Kelola status aktif customer (`users`), tambah/ubah/nonaktifkan kategori (`sports`), verifikasi pembayaran (terima/tolak dengan catatan), persetujuan pembatalan (melepas slot kembali ke `AVAILABLE`), dan riwayat audit verifikasi pembayaran.

---

## Pengujian Terverifikasi

Seluruh pengujian otomatis pada `SportFieldBooking/test.ps1` berjalan pada database MySQL temporer terisolasi (`sportfield_booking_test_<uuid>`):
- **`IntegrationTest`**: Registrasi/login, hashing & salt, otorisasi admin, isolasi akun customer, CRUD lapangan & foto relatif, booking atomik & rollback trigger, booking bersamaan (concurrency), konfirmasi pembayaran Tunai & Transfer oleh Admin, ubah metode pembayaran, kedaluwarsa 30 menit & pelepasan slot, verifikasi integritas 9 tabel ERD, serta persistensi lintas JVM baru.
- **`RestoredFeaturesTest`**: Pengelolaan status aktif user, CRUD & rename kategori (`sports`), jadwal mingguan & hari libur (`field_schedules`), verifikasi pembayaran (terima/tolak + riwayat audit), serta pengajuan & persetujuan pembatalan.
- **`ReservationPanelTest`**: Filter status/tanggal, pencarian, pagination, sorting, detail baris, serta tombol **Konfirmasi Pembayaran** untuk metode Tunai & Transfer dan proteksi status tidak valid.
- **`ReportPanelTest`**: Akurasi metrik pendapatan, filter periode/rentang tanggal, grafik `Graphics2D`, dan ekspor CSV.
- **`BaselineSmokeTest`**: Uji GUI Swing end-to-end (login, katalog, detail, booking, riwayat, bukti, profil, dashboard admin, konfirmasi pembayaran, klik `Edit` berulang pada `ManageFieldPanel`, tambah lapangan, simpan jadwal, laporan, dan logout).
- **`AuthUiTest`**: Uji tata letak autentikasi 1366×768, carousel foto, validasi form, dan lifecycle timer.

---

## Batasan yang Masih Ada
- Pembayaran Transfer dan QRIS diverifikasi manual oleh Admin (tidak terhubung ke payment gateway / mutasi bank otomatis).
- Tidak tersedia notifikasi push real-time antar-instance desktop; data disegarkan setiap berpindah menu atau setelah aksi tersimpan.
- Foto lama yang tidak lagi dirujuk oleh lapangan tidak dihapus otomatis dari folder `data/photos/`.
