DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'support_ticket'
          AND column_name = 'subject' AND data_type = 'bytea'
    ) THEN
        ALTER TABLE support_ticket
            ALTER COLUMN subject TYPE VARCHAR(140)
            USING left(convert_from(subject, 'UTF8'), 140);
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'support_ticket'
          AND column_name = 'category' AND data_type = 'bytea'
    ) THEN
        ALTER TABLE support_ticket
            ALTER COLUMN category TYPE VARCHAR(40)
            USING left(convert_from(category, 'UTF8'), 40);
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'support_ticket'
          AND column_name = 'assigned_admin_email' AND data_type = 'bytea'
    ) THEN
        ALTER TABLE support_ticket
            ALTER COLUMN assigned_admin_email TYPE VARCHAR(255)
            USING left(convert_from(assigned_admin_email, 'UTF8'), 255);
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'support_ticket'
          AND column_name = 'tags_csv' AND data_type = 'bytea'
    ) THEN
        ALTER TABLE support_ticket
            ALTER COLUMN tags_csv TYPE VARCHAR(400)
            USING left(convert_from(tags_csv, 'UTF8'), 400);
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'support_ticket'
          AND column_name = 'admin_note' AND data_type = 'bytea'
    ) THEN
        ALTER TABLE support_ticket
            ALTER COLUMN admin_note TYPE TEXT
            USING convert_from(admin_note, 'UTF8');
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'support_ticket'
          AND column_name = 'internal_note' AND data_type = 'bytea'
    ) THEN
        ALTER TABLE support_ticket
            ALTER COLUMN internal_note TYPE TEXT
            USING convert_from(internal_note, 'UTF8');
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'support_ticket'
          AND column_name = 'satisfaction_note' AND data_type = 'bytea'
    ) THEN
        ALTER TABLE support_ticket
            ALTER COLUMN satisfaction_note TYPE TEXT
            USING convert_from(satisfaction_note, 'UTF8');
    END IF;
END $$;

