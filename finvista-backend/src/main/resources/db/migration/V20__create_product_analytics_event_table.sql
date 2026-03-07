CREATE TABLE IF NOT EXISTS product_analytics_event (
    id UUID PRIMARY KEY,
    user_id UUID REFERENCES app_user(id) ON DELETE SET NULL,
    event_name VARCHAR(80) NOT NULL,
    page_path VARCHAR(512),
    session_id VARCHAR(80),
    properties_json TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_product_analytics_event_occurred
    ON product_analytics_event (occurred_at DESC);

CREATE INDEX IF NOT EXISTS idx_product_analytics_event_name_occurred
    ON product_analytics_event (event_name, occurred_at DESC);

CREATE INDEX IF NOT EXISTS idx_product_analytics_event_user_occurred
    ON product_analytics_event (user_id, occurred_at DESC);
