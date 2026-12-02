-- =============================================================================
-- Flyway Migration: V6__add_google_auth.sql
-- Add Google Authentication support and make password_hash nullable for OAuth users
-- =============================================================================

ALTER TABLE users MODIFY COLUMN password_hash VARCHAR(255) NULL;
ALTER TABLE users ADD COLUMN google_id VARCHAR(255) NULL;
ALTER TABLE users ADD CONSTRAINT uk_users_google_id UNIQUE (google_id);
