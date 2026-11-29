-- SOS / "I need help": a student asks for help and the counselors on duty in their dorm are alerted.

CREATE TABLE IF NOT EXISTS sos_alerts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    category VARCHAR(12) NOT NULL,
    message VARCHAR(300) NULL,
    status VARCHAR(14) NOT NULL DEFAULT 'open',
    acknowledged_by INT NULL,
    acknowledged_at TIMESTAMP NULL DEFAULT NULL,
    resolved_by INT NULL,
    resolved_at TIMESTAMP NULL DEFAULT NULL,
    resolution_note VARCHAR(300) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (acknowledged_by) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (resolved_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_sos_alerts_status ON sos_alerts (status, created_at);
CREATE INDEX idx_sos_alerts_student ON sos_alerts (student_id, created_at);
