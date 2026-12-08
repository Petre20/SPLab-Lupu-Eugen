-- Run after exercises.sql as the application role.
ALTER TABLE exercises ADD COLUMN IF NOT EXISTS diagram_key UUID;
