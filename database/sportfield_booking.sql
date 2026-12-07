CREATE DATABASE IF NOT EXISTS sportfield_booking CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE sportfield_booking;

CREATE TABLE IF NOT EXISTS sports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    phone VARCHAR(30) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role ENUM('ADMIN','CUSTOMER') NOT NULL DEFAULT 'CUSTOMER',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS fields (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    sport_id BIGINT NOT NULL,
    description TEXT,
    location VARCHAR(255),
    surface_type ENUM('INDOOR','OUTDOOR') NOT NULL DEFAULT 'INDOOR',
    price_per_hour DECIMAL(12,2) NOT NULL,
    status ENUM('ACTIVE','INACTIVE','MAINTENANCE') NOT NULL DEFAULT 'ACTIVE',
    photo_path VARCHAR(500) NULL,
    facilities TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_field_sport_name (sport_id, name),
    FOREIGN KEY (sport_id) REFERENCES sports(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reservations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    booking_code VARCHAR(40) NOT NULL UNIQUE,
    booking_date DATE NOT NULL,
    total_amount DECIMAL(12,2) NOT NULL,
    status ENUM('CONFIRMED','COMPLETED','CANCELLED') NOT NULL DEFAULT 'CONFIRMED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS field_schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    field_id BIGINT NOT NULL,
    schedule_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    status ENUM('AVAILABLE','BOOKED','BLOCKED','CLOSED') NOT NULL DEFAULT 'AVAILABLE',
    UNIQUE KEY uq_field_schedule (field_id, schedule_date, start_time),
    FOREIGN KEY (field_id) REFERENCES fields(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS reservation_schedules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT NOT NULL,
    schedule_id BIGINT NOT NULL,
    FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE,
    CONSTRAINT fk_reservation_schedules_schedule
        FOREIGN KEY (schedule_id) REFERENCES field_schedules(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT NOT NULL UNIQUE,
    amount DECIMAL(12,2) NOT NULL,
    method ENUM('QRIS','BANK_TRANSFER','CASH') DEFAULT NULL,
    proof_path VARCHAR(500),
    status ENUM('PENDING','WAITING_VERIFICATION','PAID','REJECTED','REFUNDED') NOT NULL DEFAULT 'PENDING',
    admin_note TEXT,
    submitted_at DATETIME,
    verified_at DATETIME,
    FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS payment_histories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_id BIGINT NOT NULL,
    from_status VARCHAR(40),
    to_status VARCHAR(40) NOT NULL,
    note TEXT,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (payment_id) REFERENCES payments(id) ON DELETE CASCADE
) ENGINE=InnoDB;

ALTER TABLE fields ADD COLUMN IF NOT EXISTS photo_path VARCHAR(500) NULL AFTER status;
ALTER TABLE fields ADD COLUMN IF NOT EXISTS facilities TEXT NULL AFTER photo_path;

INSERT IGNORE INTO sports(name) VALUES
    ('FUTSAL'), ('BADMINTON'), ('BASKETBALL'), ('TENNIS');

INSERT IGNORE INTO users(name, email, phone, password_hash, role, is_active)
VALUES ('SportField Administrator', 'admin@sportfield.com',
        '081234567890',
        '$2a$12$2HuwqC7K.PhB0FyoJ4f5nO/rckIUyRjOzaj8QEfa9571XCjNxef/C',
        'ADMIN', TRUE);

UPDATE users
SET name = 'SportField Administrator',
    phone = '081234567890',
    password_hash = '$2a$12$2HuwqC7K.PhB0FyoJ4f5nO/rckIUyRjOzaj8QEfa9571XCjNxef/C',
    role = 'ADMIN',
    is_active = TRUE
WHERE email = 'admin@sportfield.com';

INSERT IGNORE INTO sports(name, is_active) VALUES
('Futsal', TRUE), ('Mini Soccer', TRUE), ('Sepak Bola', TRUE),
('Badminton', TRUE), ('Basketball', TRUE), ('Volleyball', TRUE),
('Tennis', TRUE), ('Table Tennis', TRUE), ('Padel', TRUE),
('Squash', TRUE), ('Swimming', TRUE), ('Boxing', TRUE),
('Martial Arts', TRUE), ('Gym & Fitness', TRUE),
('Bowling', TRUE), ('Archery', TRUE);

INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Medan Futsal Arena', id, 'Lapangan futsal indoor untuk latihan dan pertandingan.', 'Medan', 'INDOOR', 150000, 'ACTIVE' FROM sports WHERE name='Futsal'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Medan Futsal Arena' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Grand Futsal Center', id, 'Lapangan futsal sintetis dengan fasilitas parkir.', 'Medan', 'INDOOR', 175000, 'ACTIVE' FROM sports WHERE name='Futsal'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Grand Futsal Center' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Northside Mini Soccer', id, 'Lapangan mini soccer dengan rumput sintetis.', 'Medan', 'OUTDOOR', 200000, 'ACTIVE' FROM sports WHERE name='Mini Soccer'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Northside Mini Soccer' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Mini Soccer Galaxy', id, 'Lapangan mini soccer untuk tim dan latihan.', 'Medan', 'OUTDOOR', 180000, 'ACTIVE' FROM sports WHERE name='Mini Soccer'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Mini Soccer Galaxy' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Medan Football Center', id, 'Lapangan sepak bola berstandar latihan.', 'Medan', 'OUTDOOR', 350000, 'ACTIVE' FROM sports WHERE name='Sepak Bola'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Medan Football Center' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Greenfield Football Arena', id, 'Lapangan rumput luas untuk pertandingan komunitas.', 'Medan', 'OUTDOOR', 325000, 'ACTIVE' FROM sports WHERE name='Sepak Bola'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Greenfield Football Arena' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Green Shuttle Court', id, 'Lapangan badminton standar kompetisi.', 'Medan', 'INDOOR', 60000, 'ACTIVE' FROM sports WHERE name='Badminton'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Green Shuttle Court' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Smash Badminton Center', id, 'Lapangan badminton lantai vinyl dengan pencahayaan baik.', 'Medan', 'INDOOR', 70000, 'ACTIVE' FROM sports WHERE name='Badminton'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Smash Badminton Center' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Court District', id, 'Lapangan basket outdoor dengan ring standar.', 'Medan', 'OUTDOOR', 120000, 'ACTIVE' FROM sports WHERE name='Basketball'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Court District' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Medan Hoops Arena', id, 'Arena basket indoor untuk latihan dan pertandingan.', 'Medan', 'INDOOR', 140000, 'ACTIVE' FROM sports WHERE name='Basketball'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Medan Hoops Arena' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Victory Volleyball Court', id, 'Lapangan voli indoor dengan lantai profesional.', 'Medan', 'INDOOR', 90000, 'ACTIVE' FROM sports WHERE name='Volleyball'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Victory Volleyball Court' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Medan Volleyball Center', id, 'Lapangan voli indoor dan outdoor.', 'Medan', 'OUTDOOR', 80000, 'ACTIVE' FROM sports WHERE name='Volleyball'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Medan Volleyball Center' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Ace Tennis Center', id, 'Lapangan tennis hard court yang terawat.', 'Medan', 'OUTDOOR', 110000, 'ACTIVE' FROM sports WHERE name='Tennis'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Ace Tennis Center' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Medan Tennis Club', id, 'Lapangan tennis indoor untuk latihan.', 'Medan', 'INDOOR', 125000, 'ACTIVE' FROM sports WHERE name='Tennis'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Medan Tennis Club' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Medan Table Tennis Arena', id, 'Meja table tennis standar latihan.', 'Medan', 'INDOOR', 50000, 'ACTIVE' FROM sports WHERE name='Table Tennis'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Medan Table Tennis Arena' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Spin Table Tennis Club', id, 'Area table tennis ber-AC untuk komunitas.', 'Medan', 'INDOOR', 55000, 'ACTIVE' FROM sports WHERE name='Table Tennis'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Spin Table Tennis Club' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Medan Padel Club', id, 'Lapangan padel indoor dengan kaca pengaman.', 'Medan', 'INDOOR', 180000, 'ACTIVE' FROM sports WHERE name='Padel'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Medan Padel Club' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Padel Green Court', id, 'Lapangan padel premium untuk dua pasangan.', 'Medan', 'OUTDOOR', 165000, 'ACTIVE' FROM sports WHERE name='Padel'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Padel Green Court' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Northside Squash Court', id, 'Lapangan squash tertutup yang tenang.', 'Medan', 'INDOOR', 95000, 'ACTIVE' FROM sports WHERE name='Squash'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Northside Squash Court' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Elite Squash Arena', id, 'Lapangan squash berstandar klub.', 'Medan', 'INDOOR', 105000, 'ACTIVE' FROM sports WHERE name='Squash'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Elite Squash Arena' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Blue Wave Swimming Pool', id, 'Kolam renang semi-olimpiade.', 'Medan', 'OUTDOOR', 85000, 'ACTIVE' FROM sports WHERE name='Swimming'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Blue Wave Swimming Pool' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Aqua Medan Swimming Club', id, 'Kolam renang indoor untuk latihan.', 'Medan', 'INDOOR', 95000, 'ACTIVE' FROM sports WHERE name='Swimming'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Aqua Medan Swimming Club' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Medan Boxing Arena', id, 'Ring boxing dan area latihan teknik.', 'Medan', 'INDOOR', 100000, 'ACTIVE' FROM sports WHERE name='Boxing'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Medan Boxing Arena' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Champion Boxing Gym', id, 'Gym boxing dengan pelatih dan peralatan.', 'Medan', 'INDOOR', 115000, 'ACTIVE' FROM sports WHERE name='Boxing'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Champion Boxing Gym' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Medan Martial Arts Dojo', id, 'Dojo untuk pencak silat dan bela diri.', 'Medan', 'INDOOR', 80000, 'ACTIVE' FROM sports WHERE name='Martial Arts'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Medan Martial Arts Dojo' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Warrior Martial Arts Center', id, 'Studio bela diri berperalatan lengkap.', 'Medan', 'INDOOR', 90000, 'ACTIVE' FROM sports WHERE name='Martial Arts'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Warrior Martial Arts Center' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Prime Fitness Center', id, 'Area gym lengkap untuk latihan harian.', 'Medan', 'INDOOR', 75000, 'ACTIVE' FROM sports WHERE name='Gym & Fitness'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Prime Fitness Center' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Medan Strength Studio', id, 'Studio kebugaran dengan cardio dan weight area.', 'Medan', 'INDOOR', 85000, 'ACTIVE' FROM sports WHERE name='Gym & Fitness'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Medan Strength Studio' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Strike Bowling Center', id, 'Arena bowling untuk keluarga dan komunitas.', 'Medan', 'INDOOR', 80000, 'ACTIVE' FROM sports WHERE name='Bowling'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Strike Bowling Center' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Galaxy Bowling Medan', id, 'Lintasan bowling modern dengan area istirahat.', 'Medan', 'INDOOR', 90000, 'ACTIVE' FROM sports WHERE name='Bowling'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Galaxy Bowling Medan' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Medan Archery Club', id, 'Lapangan panahan outdoor yang aman.', 'Medan', 'OUTDOOR', 70000, 'ACTIVE' FROM sports WHERE name='Archery'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Medan Archery Club' AND f.sport_id=sports.id);
INSERT IGNORE INTO fields(name, sport_id, description, location, surface_type, price_per_hour, status)
SELECT 'Bullseye Archery Range', id, 'Arena panahan untuk pemula dan mahir.', 'Medan', 'OUTDOOR', 75000, 'ACTIVE' FROM sports WHERE name='Archery'
AND NOT EXISTS (SELECT 1 FROM fields f WHERE f.name='Bullseye Archery Range' AND f.sport_id=sports.id);

-- Default unique classpath photo for each of the 32 seeded fields (idempotent: preserves custom admin photos)
UPDATE fields SET photo_path = 'classpath:/images/futsal.jpg' WHERE name = 'Medan Futsal Arena' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/grand-futsal-center.jpg' WHERE name = 'Grand Futsal Center' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/northside-mini-soccer.jpg' WHERE name = 'Northside Mini Soccer' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/mini-soccer-galaxy.jpg' WHERE name = 'Mini Soccer Galaxy' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/medan-football-center.jpg' WHERE name = 'Medan Football Center' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/greenfield-football-arena.jpg' WHERE name = 'Greenfield Football Arena' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/badminton.jpg' WHERE name = 'Green Shuttle Court' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/smash-badminton-center.jpg' WHERE name = 'Smash Badminton Center' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/court-district.jpg' WHERE name = 'Court District' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/basketball.jpg' WHERE name = 'Medan Hoops Arena' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/victory-volleyball-court.jpg' WHERE name = 'Victory Volleyball Court' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/medan-volleyball-center.jpg' WHERE name = 'Medan Volleyball Center' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/tennis.jpg' WHERE name = 'Ace Tennis Center' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/medan-tennis-club.jpg' WHERE name = 'Medan Tennis Club' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/medan-table-tennis-arena.jpg' WHERE name = 'Medan Table Tennis Arena' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/spin-table-tennis-club.jpg' WHERE name = 'Spin Table Tennis Club' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/medan-padel-club.jpg' WHERE name = 'Medan Padel Club' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/padel-green-court.jpg' WHERE name = 'Padel Green Court' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/northside-squash-court.jpg' WHERE name = 'Northside Squash Court' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/elite-squash-arena.jpg' WHERE name = 'Elite Squash Arena' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/blue-wave-swimming-pool.jpg' WHERE name = 'Blue Wave Swimming Pool' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/aqua-medan-swimming-club.jpg' WHERE name = 'Aqua Medan Swimming Club' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/medan-boxing-arena.jpg' WHERE name = 'Medan Boxing Arena' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/champion-boxing-gym.jpg' WHERE name = 'Champion Boxing Gym' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/medan-martial-arts-dojo.jpg' WHERE name = 'Medan Martial Arts Dojo' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/warrior-martial-arts-center.jpg' WHERE name = 'Warrior Martial Arts Center' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/prime-fitness-center.jpg' WHERE name = 'Prime Fitness Center' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/medan-strength-studio.jpg' WHERE name = 'Medan Strength Studio' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/strike-bowling-center.jpg' WHERE name = 'Strike Bowling Center' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/galaxy-bowling-medan.jpg' WHERE name = 'Galaxy Bowling Medan' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/medan-archery-club.jpg' WHERE name = 'Medan Archery Club' AND (photo_path IS NULL OR photo_path = '');
UPDATE fields SET photo_path = 'classpath:/images/fields/bullseye-archery-range.jpg' WHERE name = 'Bullseye Archery Range' AND (photo_path IS NULL OR photo_path = '');
