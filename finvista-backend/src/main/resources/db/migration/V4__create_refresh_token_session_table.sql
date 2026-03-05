CREATE TABLE refresh_token_session (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    revoked_at TIMESTAMPTZ,
    replaced_by_token_id UUID
);

CREATE INDEX idx_refresh_token_session_user ON refresh_token_session (user_id);
CREATE INDEX idx_refresh_token_session_revoked ON refresh_token_session (revoked_at);
