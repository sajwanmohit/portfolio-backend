ALTER TABLE users
    ADD COLUMN IF NOT EXISTS central_subject UUID;

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS enabled BOOLEAN NOT NULL DEFAULT TRUE;

CREATE UNIQUE INDEX IF NOT EXISTS ux_users_central_subject
    ON users (central_subject);
