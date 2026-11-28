-- Room number for students (e.g. "214"). Optional, so existing accounts keep working.

ALTER TABLE users
    ADD COLUMN room VARCHAR(10) NULL;
