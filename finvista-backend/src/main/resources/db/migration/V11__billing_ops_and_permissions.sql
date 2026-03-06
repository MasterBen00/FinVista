CREATE TABLE billing_checkout_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    requested_plan VARCHAR(20) NOT NULL,
    provider VARCHAR(30) NOT NULL,
    provider_session_id VARCHAR(160) NOT NULL,
    status VARCHAR(30) NOT NULL,
    checkout_url TEXT,
    amount NUMERIC(19,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    expires_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX uq_billing_checkout_provider_session ON billing_checkout_session(provider, provider_session_id);
CREATE INDEX idx_billing_checkout_user_created ON billing_checkout_session(user_id, created_at DESC);

CREATE TABLE billing_webhook_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider VARCHAR(30) NOT NULL,
    event_id VARCHAR(160) NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(30) NOT NULL,
    error_message TEXT,
    received_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    processed_at TIMESTAMPTZ
);

CREATE UNIQUE INDEX uq_billing_webhook_provider_event ON billing_webhook_event(provider, event_id);

CREATE TABLE audit_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id UUID REFERENCES app_user(id) ON DELETE SET NULL,
    actor_email VARCHAR(255),
    action VARCHAR(80) NOT NULL,
    target_type VARCHAR(80),
    target_id VARCHAR(80),
    status VARCHAR(20) NOT NULL,
    message TEXT,
    metadata_json TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_log_created ON audit_log(created_at DESC);
CREATE INDEX idx_audit_log_actor ON audit_log(actor_user_id, created_at DESC);

CREATE TABLE user_plan_override (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE REFERENCES app_user(id) ON DELETE CASCADE,
    plan_override VARCHAR(20),
    ai_daily_limit_override INTEGER,
    feature_ai_insights_enabled BOOLEAN,
    feature_advanced_reports_enabled BOOLEAN,
    feature_family_sharing_enabled BOOLEAN,
    updated_by_email VARCHAR(255),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE notification_preference (
    user_id UUID PRIMARY KEY REFERENCES app_user(id) ON DELETE CASCADE,
    budget_alert_email BOOLEAN NOT NULL DEFAULT FALSE,
    savings_goal_email BOOLEAN NOT NULL DEFAULT FALSE,
    recurring_email BOOLEAN NOT NULL DEFAULT FALSE,
    system_email BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE email_delivery (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES app_user(id) ON DELETE SET NULL,
    to_email VARCHAR(255) NOT NULL,
    template_key VARCHAR(60) NOT NULL,
    provider VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    provider_message_id VARCHAR(255),
    error_message TEXT,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    last_attempt_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_email_delivery_created ON email_delivery(created_at DESC);
CREATE INDEX idx_email_delivery_status ON email_delivery(status);

ALTER TABLE household_member
    ADD COLUMN can_view_transactions BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN can_view_reports BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN can_view_budgets BOOLEAN NOT NULL DEFAULT TRUE;
