ALTER TABLE app_user
    ADD COLUMN plan VARCHAR(20) NOT NULL DEFAULT 'FREE';

CREATE INDEX idx_app_user_plan ON app_user (plan);
