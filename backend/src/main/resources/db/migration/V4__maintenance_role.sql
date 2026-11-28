-- New role: maintenance worker ("майстор") who handles repair requests from every dorm.

ALTER TABLE users
    MODIFY role ENUM('admin', 'student', 'counselor', 'maintenance') NOT NULL DEFAULT 'student';
