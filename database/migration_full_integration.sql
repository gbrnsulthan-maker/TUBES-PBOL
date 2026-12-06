USE sportfield_booking;

ALTER TABLE fields ADD COLUMN IF NOT EXISTS photo_path VARCHAR(500) NULL AFTER status;
ALTER TABLE fields ADD COLUMN IF NOT EXISTS facilities TEXT NULL AFTER photo_path;

ALTER TABLE sports MODIFY name VARCHAR(80) NOT NULL UNIQUE;
ALTER TABLE sports ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE reservations
    MODIFY status ENUM(
        'PENDING_PAYMENT','WAITING_VERIFICATION','CONFIRMED',
        'COMPLETED','CANCELLATION_REQUESTED','CANCELLED'
    ) NOT NULL DEFAULT 'PENDING_PAYMENT';

ALTER TABLE payments
    MODIFY status ENUM('PENDING','WAITING_VERIFICATION','PAID','REJECTED','REFUNDED')
    NOT NULL DEFAULT 'PENDING';

ALTER TABLE reservations
    ADD COLUMN IF NOT EXISTS duration_hours INT NOT NULL DEFAULT 1 AFTER booking_date,
    ADD COLUMN IF NOT EXISTS start_time TIME NULL AFTER duration_hours,
    ADD COLUMN IF NOT EXISTS end_time TIME NULL AFTER start_time;

CREATE TABLE IF NOT EXISTS cancellation_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    reason VARCHAR(500),
    status ENUM('REQUESTED','APPROVED','REJECTED') NOT NULL DEFAULT 'REQUESTED',
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at DATETIME NULL,
    FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id)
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

SET @ph_has_old = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='payment_histories' AND COLUMN_NAME='old_status'
);
SET @ph_has_from = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='payment_histories' AND COLUMN_NAME='from_status'
);
SET @ph_migrate_from = IF(
    @ph_has_old=1 AND @ph_has_from=0,
    'ALTER TABLE payment_histories CHANGE COLUMN old_status from_status VARCHAR(40) NULL',
    'SELECT 1'
);
PREPARE ph_from_stmt FROM @ph_migrate_from;
EXECUTE ph_from_stmt;
DEALLOCATE PREPARE ph_from_stmt;

SET @ph_has_new = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='payment_histories' AND COLUMN_NAME='new_status'
);
SET @ph_has_to = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='payment_histories' AND COLUMN_NAME='to_status'
);
SET @ph_migrate_to = IF(
    @ph_has_new=1 AND @ph_has_to=0,
    'ALTER TABLE payment_histories CHANGE COLUMN new_status to_status VARCHAR(40) NOT NULL',
    'SELECT 1'
);
PREPARE ph_to_stmt FROM @ph_migrate_to;
EXECUTE ph_to_stmt;
DEALLOCATE PREPARE ph_to_stmt;

ALTER TABLE reservation_schedules
    ADD COLUMN IF NOT EXISTS schedule_id BIGINT NULL AFTER reservation_id;

SET @legacy_slot_columns = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE()
      AND TABLE_NAME='reservation_schedules'
      AND COLUMN_NAME IN ('field_id','schedule_date','start_time','end_time')
);
SET @legacy_backfill_sql = IF(
    @legacy_slot_columns=4,
    'UPDATE reservation_schedules rs JOIN field_schedules fs ON fs.field_id=rs.field_id AND fs.schedule_date=rs.schedule_date AND fs.start_time=rs.start_time AND fs.end_time=rs.end_time SET rs.schedule_id=fs.id WHERE rs.schedule_id IS NULL',
    'SELECT 1'
);
PREPARE legacy_backfill_stmt FROM @legacy_backfill_sql;
EXECUTE legacy_backfill_stmt;
DEALLOCATE PREPARE legacy_backfill_stmt;

SET @legacy_nullable_sql = IF(
    @legacy_slot_columns=4,
    'ALTER TABLE reservation_schedules MODIFY COLUMN field_id BIGINT NULL, MODIFY COLUMN schedule_date DATE NULL, MODIFY COLUMN start_time TIME NULL, MODIFY COLUMN end_time TIME NULL',
    'SELECT 1'
);
PREPARE legacy_nullable_stmt FROM @legacy_nullable_sql;
EXECUTE legacy_nullable_stmt;
DEALLOCATE PREPARE legacy_nullable_stmt;

SET @schedule_fk_exists = (
    SELECT COUNT(*) FROM information_schema.REFERENTIAL_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA=DATABASE()
      AND TABLE_NAME='reservation_schedules'
      AND CONSTRAINT_NAME='fk_reservation_schedules_schedule'
);
SET @schedule_fk_sql = IF(
    @schedule_fk_exists=0,
    'ALTER TABLE reservation_schedules ADD CONSTRAINT fk_reservation_schedules_schedule FOREIGN KEY (schedule_id) REFERENCES field_schedules(id)',
    'SELECT 1'
);
PREPARE schedule_fk_stmt FROM @schedule_fk_sql;
EXECUTE schedule_fk_stmt;
DEALLOCATE PREPARE schedule_fk_stmt;

CREATE INDEX IF NOT EXISTS idx_reservations_user_date ON reservations(user_id, booking_date);
CREATE INDEX IF NOT EXISTS idx_fields_status_sport ON fields(status, sport_id);

-- Seed initial demo slots for existing active fields. New fields remain without schedules.
INSERT IGNORE INTO field_schedules(field_id, schedule_date, start_time, end_time, status)
SELECT f.id,
       DATE_ADD(CURDATE(), INTERVAL d.n DAY),
       ADDTIME('08:00:00', SEC_TO_TIME(h.n * 3600)),
       ADDTIME('08:00:00', SEC_TO_TIME((h.n + 1) * 3600)),
       'AVAILABLE'
FROM fields f
JOIN (SELECT 0 n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL
      SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL
      SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL
      SELECT 12 UNION ALL SELECT 13 UNION ALL SELECT 14) d
JOIN (SELECT 0 n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL
      SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL
      SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL
      SELECT 12 UNION ALL SELECT 13) h
WHERE f.status='ACTIVE';
