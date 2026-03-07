DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'support_ticket'
          AND column_name = 'message'
          AND data_type = 'bytea'
    ) THEN
        ALTER TABLE support_ticket
            ALTER COLUMN message TYPE TEXT
            USING convert_from(message, 'UTF8');
    END IF;

    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'support_ticket_message'
          AND column_name = 'message'
          AND data_type = 'bytea'
    ) THEN
        ALTER TABLE support_ticket_message
            ALTER COLUMN message TYPE TEXT
            USING convert_from(message, 'UTF8');
    END IF;
END $$;

