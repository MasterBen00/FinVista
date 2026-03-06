ALTER TABLE transaction_entry
    ADD COLUMN from_account VARCHAR(60),
    ADD COLUMN to_account VARCHAR(60);
