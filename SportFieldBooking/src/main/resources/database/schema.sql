CREATE TABLE IF NOT EXISTS app_lock (id INT PRIMARY KEY) ENGINE=InnoDB;
INSERT IGNORE INTO app_lock VALUES (1);
CREATE TABLE IF NOT EXISTS users (
 id VARCHAR(64) PRIMARY KEY, name VARCHAR(200) NOT NULL, email VARCHAR(254) NOT NULL UNIQUE,
 phone VARCHAR(32) NOT NULL, password_hash VARCHAR(512) NOT NULL, role VARCHAR(16) NOT NULL,
 active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS categories (name VARCHAR(80) PRIMARY KEY, active BOOLEAN NOT NULL DEFAULT TRUE) ENGINE=InnoDB;
INSERT IGNORE INTO categories(name) VALUES ('BADMINTON'),('FUTSAL'),('BASKETBALL'),('TENNIS');
CREATE TABLE IF NOT EXISTS fields (
 id VARCHAR(64) PRIMARY KEY, name VARCHAR(200) NOT NULL UNIQUE, type VARCHAR(80) NOT NULL,
 hourly_rate BIGINT NOT NULL, opening VARCHAR(8) NOT NULL, closing VARCHAR(8) NOT NULL,
 active BOOLEAN NOT NULL, description TEXT NOT NULL, photo_path VARCHAR(1024) NOT NULL,
 location VARCHAR(255) NOT NULL DEFAULT '', facilities TEXT NOT NULL, surface VARCHAR(16) NOT NULL DEFAULT 'INDOOR',
 FOREIGN KEY(type) REFERENCES categories(name) ON UPDATE CASCADE,
 CHECK(hourly_rate BETWEEN 1 AND 1000000000), CHECK(opening < closing)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS reservations (
 id VARCHAR(64) PRIMARY KEY, user_id VARCHAR(64) NOT NULL, field_id VARCHAR(64) NOT NULL,
 field_name VARCHAR(200) NOT NULL, date VARCHAR(10) NOT NULL, start_time VARCHAR(8) NOT NULL,
 end_time VARCHAR(8) NOT NULL, hourly_rate BIGINT NOT NULL, status VARCHAR(40) NOT NULL, created_at VARCHAR(40) NOT NULL,
 FOREIGN KEY(user_id) REFERENCES users(id), FOREIGN KEY(field_id) REFERENCES fields(id),
 INDEX reservation_slots(field_id,date,start_time,end_time), INDEX reservation_owner(user_id),
 CHECK(start_time < end_time), CHECK(hourly_rate > 0)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS payments (
 reservation_id VARCHAR(64) PRIMARY KEY, method VARCHAR(16) NOT NULL, status VARCHAR(24) NOT NULL, paid_at VARCHAR(40),
 FOREIGN KEY(reservation_id) REFERENCES reservations(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS payment_histories (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, reservation_id VARCHAR(64) NOT NULL, admin_id VARCHAR(64) NOT NULL,
 approved BOOLEAN NOT NULL, note TEXT NOT NULL, changed_at VARCHAR(40) NOT NULL,
 FOREIGN KEY(reservation_id) REFERENCES reservations(id), FOREIGN KEY(admin_id) REFERENCES users(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS cancellation_requests (
 reservation_id VARCHAR(64) PRIMARY KEY, previous_status VARCHAR(40) NOT NULL, status VARCHAR(24) NOT NULL,
 requested_at VARCHAR(40) NOT NULL, reviewed_at VARCHAR(40), admin_id VARCHAR(64),
 FOREIGN KEY(reservation_id) REFERENCES reservations(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS field_schedules (
 field_id VARCHAR(64) NOT NULL, weekday INT NOT NULL, opening VARCHAR(8) NOT NULL, closing VARCHAR(8) NOT NULL,
 closed BOOLEAN NOT NULL DEFAULT FALSE, PRIMARY KEY(field_id,weekday),
 FOREIGN KEY(field_id) REFERENCES fields(id), CHECK(weekday BETWEEN 1 AND 7), CHECK(opening < closing)
) ENGINE=InnoDB;
