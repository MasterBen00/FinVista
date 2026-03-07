ALTER TABLE support_ticket
    ADD COLUMN IF NOT EXISTS internal_note TEXT,
    ADD COLUMN IF NOT EXISTS assigned_admin_email VARCHAR(255),
    ADD COLUMN IF NOT EXISTS tags_csv VARCHAR(400),
    ADD COLUMN IF NOT EXISTS first_response_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS sla_due_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_support_ticket_assigned_admin
    ON support_ticket (assigned_admin_email);

CREATE INDEX IF NOT EXISTS idx_support_ticket_sla_due_at
    ON support_ticket (sla_due_at);
