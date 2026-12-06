<<<<<<< HEAD
# SportField Booking

Aplikasi desktop reservasi lapangan olahraga menggunakan Java Swing, FlatLaf, Maven, JDBC, dan MySQL/MariaDB.

## Persyaratan

- JDK 25 (sesuai `maven.compiler.release` pada `pom.xml`).
- Apache Maven.
- MySQL atau MariaDB yang berjalan.

## Menyiapkan database

Impor schema dan seed terlebih dahulu, lalu jalankan migration:

```text
mysql -u root -p < database/sportfield_booking.sql
mysql -u root -p < database/migration_full_integration.sql
```

Konfigurasikan URL, username, dan password database melalui `src/main/resources/application.properties`.
Migration menambahkan data lapangan (termasuk fasilitas dan path foto), status reservasi/pembayaran, data historis, dan relasi slot reservasi. Jalankan pada database yang sudah dibuat dari schema dasar. Jangan jalankan migration pada database produksi tanpa backup.
Untuk database yang sudah berisi data, jangan impor ulang `sportfield_booking.sql`; jalankan migration saja setelah membuat backup. Impor schema dasar hanya untuk database baru/kosong.

## Build dan menjalankan

Dari direktori project:

```text
mvn test
mvn compile exec:java
```

`run.bat` juga tersedia untuk Windows.

## Implementasi yang tersedia

- Autentikasi Customer/Admin menggunakan MySQL dan BCrypt.
- Katalog lapangan, pencarian, kategori, dan status lapangan dari database.
- Admin dapat mengelola lokasi, deskripsi, tipe, fasilitas, dan foto lapangan. Foto unggahan disimpan lokal di `uploads/fields/`; foto tidak diunduh saat katalog dibuka.
- Pengelolaan lapangan dan kategori Admin.
- Pembacaan slot berdasarkan jadwal database; lapangan baru tidak diberi jadwal otomatis.
- Reservasi dan pembayaran simulasi disimpan ke database. Pembayaran non-tunai menunggu verifikasi Admin.
- Permintaan pembatalan, pengelolaan pengguna, dashboard, dan laporan memiliki integrasi DAO/Service.
- Booking memeriksa ketersediaan dalam transaksi dan menggunakan harga lapangan dari database.

Pembayaran bukan transaksi uang sungguhan atau integrasi payment gateway.

## Batasan dan pengujian

Project masih memerlukan pengujian end-to-end dengan database untuk alur Customer/Admin, perubahan jadwal, verifikasi pembayaran, dan pembatalan. Beberapa tampilan memakai model sementara untuk mengisi UI, sehingga perilaku setiap alur perlu diverifikasi terhadap database sebelum presentasi.

Belum tersedia dalam repository ini: dokumentasi PDF maksimal 10 halaman, presentasi 15 slide, dan paket diagram UML/ERD yang telah diverifikasi terhadap implementasi aktual.

## Struktur source utama

- `src/main/java/com/sportfield/Main.java` — titik masuk.
- `src/main/java/com/sportfield/ui/MainFrame.java` — navigasi dan alur UI.
- `src/main/java/com/sportfield/model/` — model domain.
- `src/main/java/com/sportfield/dao/` — query JDBC.
- `src/main/java/com/sportfield/service/` — validasi dan layanan bisnis.
- `src/main/java/com/sportfield/ui/customer/` — halaman Customer.
- `src/main/java/com/sportfield/ui/admin/` — halaman Admin.
- `database/` — schema, seed, dan migration SQL.
=======
# TUBES-PBOL
>>>>>>> 288f12e26162314288584c6c99c3efe8cfd3e640
