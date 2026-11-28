-- Announcements board: admins, counselors and maintenance workers post notices for everyone or one dorm.

CREATE TABLE IF NOT EXISTS announcements (
    id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    body TEXT NOT NULL,
    dormitory VARCHAR(2) NULL,
    important TINYINT(1) NOT NULL DEFAULT 0,
    visible_until DATE NULL,
    emailed TINYINT(1) NOT NULL DEFAULT 0,
    author_id INT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL DEFAULT NULL,
    FOREIGN KEY (author_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_announcements_visible ON announcements (visible_until, created_at);
