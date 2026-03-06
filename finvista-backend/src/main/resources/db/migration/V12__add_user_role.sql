ALTER TABLE app_user
    ADD COLUMN IF NOT EXISTS role VARCHAR(20) NOT NULL DEFAULT 'USER';

UPDATE app_user
SET role = 'USER'
WHERE role IS NULL;

CREATE INDEX IF NOT EXISTS idx_app_user_role ON app_user (role);

