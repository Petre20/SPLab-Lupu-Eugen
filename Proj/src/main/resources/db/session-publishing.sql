-- Run after training.sql. Existing sessions start as drafts.
ALTER TABLE training_sessions
    ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
    CHECK (status IN ('DRAFT', 'PUBLISHED'));
