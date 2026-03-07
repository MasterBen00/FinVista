ALTER TABLE app_user
    ADD COLUMN IF NOT EXISTS suspended BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS suspended_reason VARCHAR(255),
    ADD COLUMN IF NOT EXISTS suspended_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS timezone VARCHAR(60) NOT NULL DEFAULT 'Asia/Dhaka',
    ADD COLUMN IF NOT EXISTS weekly_summary_email_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS nudge_opt_in BOOLEAN NOT NULL DEFAULT TRUE;

CREATE INDEX IF NOT EXISTS idx_app_user_suspended ON app_user (suspended);
CREATE INDEX IF NOT EXISTS idx_app_user_nudge_opt_in ON app_user (nudge_opt_in);
