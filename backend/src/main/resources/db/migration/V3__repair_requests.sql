-- Repair requests: students report broken things (door, heating, ...) and staff track the fix.

CREATE TABLE IF NOT EXISTS repair_requests (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    location VARCHAR(100) NOT NULL,
    category VARCHAR(20) NOT NULL,
    description TEXT NOT NULL,
    urgent TINYINT(1) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'new',
    staff_comment TEXT NULL,
    handled_by INT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT NULL,
    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (handled_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_repair_requests_status ON repair_requests (status, created_at);
CREATE INDEX idx_repair_requests_student ON repair_requests (student_id, created_at);
