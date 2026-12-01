-- Adds an optional contact field to events, allowing organisers to share
-- contact information with other users (e.g. email or phone number).
ALTER TABLE events
    ADD COLUMN IF NOT EXISTS contact VARCHAR(255);
