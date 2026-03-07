ALTER TABLE app_user
    ADD COLUMN IF NOT EXISTS onboarding_completed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS onboarding_completed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS referral_code VARCHAR(32),
    ADD COLUMN IF NOT EXISTS referred_by_user_id UUID REFERENCES app_user(id) ON DELETE SET NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_app_user_referral_code ON app_user (referral_code);
CREATE INDEX IF NOT EXISTS idx_app_user_referred_by ON app_user (referred_by_user_id);

CREATE TABLE IF NOT EXISTS report_schedule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    template_key VARCHAR(40) NOT NULL,
    frequency VARCHAR(20) NOT NULL,
    timezone VARCHAR(60) NOT NULL DEFAULT 'Asia/Dhaka',
    email_to VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    next_run_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_report_schedule_due ON report_schedule (active, next_run_at);
CREATE INDEX IF NOT EXISTS idx_report_schedule_user ON report_schedule (user_id, created_at DESC);

