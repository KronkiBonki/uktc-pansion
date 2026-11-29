-- Discipline: оборки (early-morning outdoor cleaning given as a penalty), noise reports and dorm rules.

-- Оборки given to a student. One row per decision ("4 оборки за шум"); cancelled rows don't count.
CREATE TABLE IF NOT EXISTS discipline_penalties (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    amount INT NOT NULL,
    reason VARCHAR(12) NOT NULL,
    note VARCHAR(300) NULL,
    given_by INT NULL,
    session_id INT NULL,
    cancelled_by INT NULL,
    cancelled_at TIMESTAMP NULL DEFAULT NULL,
    cancel_note VARCHAR(300) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (given_by) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (cancelled_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_discipline_penalties_student ON discipline_penalties (student_id, created_at);

-- One mark per student per morning: the оборка was done, or the student did not show up.
CREATE TABLE IF NOT EXISTS cleanup_sessions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    session_date DATE NOT NULL,
    status VARCHAR(8) NOT NULL,
    marked_by INT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_cleanup_session (student_id, session_date),
    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (marked_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Anonymous noise reports: staff never see who reported, only the room.
CREATE TABLE IF NOT EXISTS noise_reports (
    id INT AUTO_INCREMENT PRIMARY KEY,
    reporter_id INT NULL,
    dormitory VARCHAR(2) NOT NULL,
    room VARCHAR(10) NOT NULL,
    note VARCHAR(200) NULL,
    status VARCHAR(8) NOT NULL DEFAULT 'open',
    handled_by INT NULL,
    handled_at TIMESTAMP NULL DEFAULT NULL,
    handled_note VARCHAR(200) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (reporter_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (handled_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_noise_reports_created ON noise_reports (created_at, dormitory);

-- Dorm rules. Every edit adds a new version, and students confirm each version once.
CREATE TABLE IF NOT EXISTS dorm_rules (
    id INT AUTO_INCREMENT PRIMARY KEY,
    body TEXT NOT NULL,
    updated_by INT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (updated_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS rules_acknowledgements (
    id INT AUTO_INCREMENT PRIMARY KEY,
    rules_id INT NOT NULL,
    user_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_rules_ack (rules_id, user_id),
    FOREIGN KEY (rules_id) REFERENCES dorm_rules(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
