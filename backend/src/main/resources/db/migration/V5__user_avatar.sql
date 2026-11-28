-- Optional profile picture, stored as a small data URL (the browser crops and shrinks it first).

ALTER TABLE users
    ADD COLUMN avatar MEDIUMTEXT NULL;
