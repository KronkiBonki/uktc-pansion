-- Shared kitchen + laundry room (in dorm 1's building). Students ask to use one or more devices
-- (stoves, oven, microwave, washing machines, dryer); each device is tracked on its own.

CREATE TABLE IF NOT EXISTS kitchen_requests (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    note VARCHAR(200) NULL,
    status VARCHAR(12) NOT NULL DEFAULT 'pending',
    reviewed_by INT NULL,
    reviewed_at TIMESTAMP NULL DEFAULT NULL,
    finished_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (reviewed_by) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS kitchen_request_devices (
    id INT AUTO_INCREMENT PRIMARY KEY,
    request_id INT NOT NULL,
    device VARCHAR(12) NOT NULL,
    released_at TIMESTAMP NULL DEFAULT NULL,
    UNIQUE KEY uq_kitchen_request_device (request_id, device),
    FOREIGN KEY (request_id) REFERENCES kitchen_requests(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE INDEX idx_kitchen_requests_status ON kitchen_requests (status, created_at);
CREATE INDEX idx_kitchen_requests_student ON kitchen_requests (student_id, created_at);
