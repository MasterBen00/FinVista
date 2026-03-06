CREATE TABLE exchange_rate_snapshot (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    base_currency VARCHAR(3) NOT NULL,
    rate_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_exchange_rate_snapshot UNIQUE (base_currency, rate_date)
);

CREATE TABLE exchange_rate_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    snapshot_id UUID NOT NULL REFERENCES exchange_rate_snapshot(id) ON DELETE CASCADE,
    currency VARCHAR(3) NOT NULL,
    rate NUMERIC(19,8) NOT NULL,
    CONSTRAINT uq_exchange_rate_item UNIQUE (snapshot_id, currency)
);

CREATE INDEX idx_exchange_rate_snapshot_base_date ON exchange_rate_snapshot(base_currency, rate_date DESC);
CREATE INDEX idx_exchange_rate_item_currency ON exchange_rate_item(currency);
