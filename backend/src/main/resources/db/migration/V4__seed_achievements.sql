-- =============================================================================
-- Flyway Migration: V4__seed_achievements.sql
-- Seeds 9 Gamified Achievement Badges with Criteria & XP Rewards
-- =============================================================================

INSERT INTO achievements (id, name, description, badge_icon, color_hex, xp_reward, criteria, display_order) VALUES
('first-blood', 'First Blood', 'Complete the first question.', 'Swords', '#F2B8A8', 50, 'solved_count >= 1', 1),
('perfect-day', 'Perfect Day', 'Complete all six questions assigned to a day.', 'CircleCheck', '#F4D99D', 50, 'daily_bonus_earned >= 1', 2),
('seven-day-warrior', 'Seven-Day Warrior', 'Maintain a seven-day streak.', 'Flame', '#E58D8D', 100, 'current_streak >= 7', 3),
('speed-runner', 'Speed Runner', 'Complete the daily target before the end of the day.', 'Zap', '#BBD5ED', 50, 'daily_target_completed', 4),
('hard-mode', 'Hard Mode', 'Complete five Hard questions.', 'Target', '#D1C5F4', 150, 'hard_solved_count >= 5', 5),
('array-conqueror', 'Array Conqueror', 'Complete all Array questions.', 'Code2', '#B9D8C5', 100, 'all_array_questions_done', 6),
('halfway-hero', 'Halfway Hero', 'Complete 90 questions.', 'ChartNoAxesCombined', '#F2B8A8', 200, 'solved_count >= 90', 7),
('revision-champion', 'Revision Champion', 'Complete 20 revision sessions.', 'RefreshCw', '#BBD5ED', 100, 'revisions_completed >= 20', 8),
('dsa-master', 'DSA Master', 'Complete all 180 questions.', 'Crown', '#F4D99D', 500, 'solved_count >= 180', 9);
