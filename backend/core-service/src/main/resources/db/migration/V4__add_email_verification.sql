-- Email verification for registered user accounts.
-- System accounts (guest, user, admin) are pre-verified via DEFAULT TRUE.
ALTER TABLE users ADD COLUMN email_verified    BOOLEAN      NOT NULL DEFAULT TRUE;
ALTER TABLE users ADD COLUMN verification_token VARCHAR(255);
