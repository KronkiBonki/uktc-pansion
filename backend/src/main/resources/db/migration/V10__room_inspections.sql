-- Daily room inspections: counselors rate each part of an apartment (e.g. 217 = 217М + 217Г +
-- corridor + toilet + bathroom). One record per apartment per day; a recheck overwrites it.

CREATE TABLE IF NOT EXISTS room_inspections (
    id INT AUTO_INCREMENT PRIMARY KEY,
    dormitory VARCHAR(2) NOT NULL,
    unit VARCHAR(10) NOT NULL,
    inspection_date DATE NOT NULL,
    small_rating VARCHAR(8) NOT NULL,
    small_note VARCHAR(200) NULL,
    big_rating VARCHAR(8) NOT NULL,
    big_note VARCHAR(200) NULL,
    corridor_rating VARCHAR(8) NOT NULL,
    corridor_note VARCHAR(200) NULL,
    toilet_rating VARCHAR(8) NOT NULL,
    toilet_note VARCHAR(200) NULL,
    bathroom_rating VARCHAR(8) NOT NULL,
    bathroom_note VARCHAR(200) NULL,
    passed BOOLEAN NOT NULL,
    recheck BOOLEAN NOT NULL DEFAULT FALSE,
    attempts INT NOT NULL DEFAULT 1,
    inspector_id INT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT NULL,
    UNIQUE KEY uq_room_inspection (dormitory, unit, inspection_date),
    FOREIGN KEY (inspector_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_room_inspections_date ON room_inspections (inspection_date, dormitory);
