CREATE TABLE transaction_entry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    type VARCHAR(20) NOT NULL,
    amount NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    currency VARCHAR(3) NOT NULL,
    category VARCHAR(60) NOT NULL,
    description VARCHAR(255),
    notes TEXT,
    transaction_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transaction_entry_user_date ON transaction_entry (user_id, transaction_date DESC);
CREATE INDEX idx_transaction_entry_user_type ON transaction_entry (user_id, type);
CREATE INDEX idx_transaction_entry_user_category ON transaction_entry (user_id, category);
