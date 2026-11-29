-- "Болен/а съм днес": a student stays in the dorm instead of going to school.
CREATE TABLE IF NOT EXISTS sick_days (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    sick_date DATE NOT NULL,
    note VARCHAR(200) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_sick_day (student_id, sick_date),
    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_sick_days_date ON sick_days (sick_date);

-- Visitor log: a student asks to bring a guest, a counselor approves, then logs arrival and departure.
CREATE TABLE IF NOT EXISTS visits (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    guest_name VARCHAR(100) NOT NULL,
    relation VARCHAR(60) NULL,
    visit_date DATE NOT NULL,
    visit_time VARCHAR(5) NULL,
    note VARCHAR(200) NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'pending',
    reviewed_by INT NULL,
    reviewed_at TIMESTAMP NULL DEFAULT NULL,
    arrived_at TIMESTAMP NULL DEFAULT NULL,
    left_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (reviewed_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_visits_date ON visits (visit_date, status);
