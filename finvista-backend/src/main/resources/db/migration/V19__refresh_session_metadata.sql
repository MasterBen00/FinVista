ALTER TABLE refresh_token_session
  ADD COLUMN IF NOT EXISTS last_used_at TIMESTAMPTZ;

ALTER TABLE refresh_token_session
  ADD COLUMN IF NOT EXISTS ip_address VARCHAR(64);

ALTER TABLE refresh_token_session
  ADD COLUMN IF NOT EXISTS user_agent VARCHAR(512);

UPDATE refresh_token_session
SET last_used_at = COALESCE(last_used_at, created_at)
WHERE last_used_at IS NULL;
