-- =============================================================================
-- Flyway Migration: V5__add_achievement_xp_type.sql
-- Add 'achievement' to xp_transactions type enum
-- =============================================================================

ALTER TABLE xp_transactions MODIFY COLUMN type ENUM('question', 'daily-bonus', 'streak-bonus', 'milestone', 'achievement') NOT NULL;
