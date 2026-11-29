-- Evacuations (real or drills). When one starts, every student who is in the dorm gets a row;
-- counselors (or the student) mark them as out of the building.

CREATE TABLE IF NOT EXISTS evacuations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    dormitory VARCHAR(2) NOT NULL,
    drill BOOLEAN NOT NULL DEFAULT TRUE,
    started_by INT NULL,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_by INT NULL,
    ended_at TIMESTAMP NULL DEFAULT NULL,
    FOREIGN KEY (started_by) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (ended_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_evacuations_dorm ON evacuations (dormitory, ended_at);

CREATE TABLE IF NOT EXISTS evacuation_marks (
    id INT AUTO_INCREMENT PRIMARY KEY,
    evacuation_id INT NOT NULL,
    student_id INT NOT NULL,
    out_at TIMESTAMP NULL DEFAULT NULL,
    marked_by INT NULL,
    UNIQUE KEY uq_evacuation_mark (evacuation_id, student_id),
    FOREIGN KEY (evacuation_id) REFERENCES evacuations(id) ON DELETE CASCADE,
    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (marked_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
