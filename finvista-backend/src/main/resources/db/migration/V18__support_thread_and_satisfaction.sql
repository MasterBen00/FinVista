CREATE TABLE IF NOT EXISTS support_ticket_message (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ticket_id UUID NOT NULL REFERENCES support_ticket(id) ON DELETE CASCADE,
    author_user_id UUID REFERENCES app_user(id) ON DELETE SET NULL,
    author_role VARCHAR(20) NOT NULL,
    message TEXT NOT NULL,
    internal BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_support_ticket_message_ticket_created
    ON support_ticket_message (ticket_id, created_at ASC);

ALTER TABLE support_ticket
    ADD COLUMN IF NOT EXISTS satisfaction_rating SMALLINT,
    ADD COLUMN IF NOT EXISTS satisfaction_note TEXT,
    ADD COLUMN IF NOT EXISTS sla_breach_alerted_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_support_ticket_sla_breach_alerted
    ON support_ticket (sla_due_at, status, sla_breach_alerted_at);
