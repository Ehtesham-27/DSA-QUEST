-- =============================================================================
-- Flyway Migration: V1__initial_schema.sql
-- QUESTDSA Initial Database Schema Definition
-- Engine: InnoDB | Charset: utf8mb4 | Collation: utf8mb4_unicode_ci
-- =============================================================================

-- 1. USERS & ROLES
CREATE TABLE roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(255) NULL,
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    legacy_user_id VARCHAR(36) NULL,
    username VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    avatar VARCHAR(50) NOT NULL DEFAULT 'warrior',
    onboarding_complete BOOLEAN NOT NULL DEFAULT FALSE,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_legacy_id UNIQUE (legacy_user_id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id INT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_settings (
    user_id BIGINT PRIMARY KEY,
    theme ENUM('light', 'dark') NOT NULL DEFAULT 'light',
    sound_effects BOOLEAN NOT NULL DEFAULT TRUE,
    reduced_motion BOOLEAN NOT NULL DEFAULT FALSE,
    notifications BOOLEAN NOT NULL DEFAULT TRUE,
    timezone VARCHAR(50) NOT NULL DEFAULT 'UTC',
    challenge_start_date DATE NULL,
    daily_goal INT NOT NULL DEFAULT 6,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_daily_goal CHECK (daily_goal BETWEEN 1 AND 50),
    CONSTRAINT fk_settings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expiry_date TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    revoked_at TIMESTAMP NULL,
    replaced_by_token_hash VARCHAR(64) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_rt_user (user_id),
    INDEX idx_rt_expiry (expiry_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. ROADMAP, QUESTIONS & PATTERNS
CREATE TABLE topics (
    id INT AUTO_INCREMENT PRIMARY KEY,
    step_order INT NOT NULL,
    name VARCHAR(100) NOT NULL,
    sections_summary TEXT NOT NULL,
    why_this_order TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_topics_step UNIQUE (step_order),
    CONSTRAINT uk_topics_name UNIQUE (name),
    CONSTRAINT chk_topic_step CHECK (step_order BETWEEN 1 AND 12)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE questions (
    id INT PRIMARY KEY,
    topic_id INT NOT NULL,
    section VARCHAR(100) NOT NULL,
    problem VARCHAR(255) NOT NULL,
    difficulty ENUM('Easy', 'Medium', 'Hard') NOT NULL,
    link VARCHAR(500) NOT NULL,
    key_idea TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_q_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE RESTRICT,
    INDEX idx_questions_topic (topic_id),
    INDEX idx_questions_difficulty (difficulty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE patterns (
    id INT PRIMARY KEY,
    topic_id INT NOT NULL,
    pattern_name VARCHAR(150) NOT NULL,
    recognition_clues TEXT NOT NULL,
    core_idea TEXT NOT NULL,
    typical_complexity VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_p_topic FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE RESTRICT,
    INDEX idx_patterns_topic (topic_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE question_patterns (
    question_id INT NOT NULL,
    pattern_id INT NOT NULL,
    PRIMARY KEY (question_id, pattern_id),
    CONSTRAINT fk_qp_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE,
    CONSTRAINT fk_qp_pattern FOREIGN KEY (pattern_id) REFERENCES patterns (id) ON DELETE CASCADE,
    INDEX idx_qp_pattern (pattern_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_pattern_favorites (
    user_id BIGINT NOT NULL,
    pattern_id INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, pattern_id),
    CONSTRAINT fk_upf_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_upf_pattern FOREIGN KEY (pattern_id) REFERENCES patterns (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. 30-DAY CHALLENGE
CREATE TABLE challenge_days (
    day_number INT PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    description VARCHAR(255) NULL,
    target_questions_count INT NOT NULL DEFAULT 6,
    CONSTRAINT chk_day_number CHECK (day_number BETWEEN 1 AND 30)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE challenge_day_questions (
    day_number INT NOT NULL,
    question_id INT NOT NULL,
    display_order INT NOT NULL,
    PRIMARY KEY (day_number, question_id),
    CONSTRAINT uk_cdq_question UNIQUE (question_id),
    CONSTRAINT uk_cdq_order UNIQUE (day_number, display_order),
    CONSTRAINT chk_display_order CHECK (display_order BETWEEN 1 AND 10),
    CONSTRAINT fk_cdq_day FOREIGN KEY (day_number) REFERENCES challenge_days (day_number) ON DELETE CASCADE,
    CONSTRAINT fk_cdq_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. USER PROGRESSION
CREATE TABLE user_question_progress (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    question_id INT NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    time_spent_seconds INT NOT NULL DEFAULT 0,
    status ENUM('Not Started', 'In Progress', 'Done') NOT NULL DEFAULT 'Not Started',
    notes TEXT NULL,
    date_solved DATE NULL,
    marked_for_revision BOOLEAN NOT NULL DEFAULT FALSE,
    marked_for_reattempt BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_uqp_user_question UNIQUE (user_id, question_id),
    CONSTRAINT chk_attempts CHECK (attempts >= 0),
    CONSTRAINT chk_time_spent CHECK (time_spent_seconds >= 0),
    CONSTRAINT fk_uqp_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_uqp_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE,
    INDEX idx_uqp_user_status (user_id, status),
    INDEX idx_uqp_user_revision (user_id, marked_for_revision)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. REVISION RECORDS & FOCUS SESSIONS
CREATE TABLE revision_records (
    id VARCHAR(64) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    question_id INT NOT NULL,
    status ENUM('To Revise', 'Scheduled', 'Completed') NOT NULL DEFAULT 'To Revise',
    scheduled_date DATE NULL,
    completed_date TIMESTAMP NULL,
    mistakes TEXT NULL,
    correct_approach TEXT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_rev_attempts CHECK (attempt_count >= 0),
    CONSTRAINT fk_rev_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_rev_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE CASCADE,
    INDEX idx_rev_user_status (user_id, status),
    INDEX idx_rev_user_scheduled (user_id, scheduled_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE focus_sessions (
    id VARCHAR(64) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    question_id INT NULL,
    started_at TIMESTAMP NOT NULL,
    ended_at TIMESTAMP NULL,
    duration_seconds INT NOT NULL DEFAULT 0,
    session_type VARCHAR(50) NOT NULL DEFAULT 'solve',
    completed BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_focus_duration CHECK (duration_seconds >= 0),
    CONSTRAINT fk_fs_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_fs_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE SET NULL,
    INDEX idx_fs_user_time (user_id, started_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. DAILY ACTIVITY, XP & ACHIEVEMENTS
CREATE TABLE daily_activity (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    activity_date DATE NOT NULL,
    questions_completed INT NOT NULL DEFAULT 0,
    xp_earned INT NOT NULL DEFAULT 0,
    streak_maintained BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_da_user_date UNIQUE (user_id, activity_date),
    CONSTRAINT chk_da_completed CHECK (questions_completed >= 0),
    CONSTRAINT chk_da_xp CHECK (xp_earned >= 0),
    CONSTRAINT fk_da_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_da_user_date (user_id, activity_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE xp_transactions (
    id VARCHAR(64) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    type ENUM('question', 'daily-bonus', 'streak-bonus', 'milestone') NOT NULL,
    amount INT NOT NULL,
    description VARCHAR(255) NOT NULL,
    question_id INT NULL,
    challenge_day INT NULL,
    dedup_key VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_xp_user_dedup UNIQUE (user_id, dedup_key),
    CONSTRAINT chk_xp_amount CHECK (amount >= 0),
    CONSTRAINT fk_xp_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_xp_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE SET NULL,
    INDEX idx_xp_user_time (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE achievements (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255) NOT NULL,
    badge_icon VARCHAR(50) NOT NULL,
    color_hex VARCHAR(10) NOT NULL,
    xp_reward INT NOT NULL DEFAULT 0,
    criteria VARCHAR(255) NOT NULL,
    display_order INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_achievements (
    user_id BIGINT NOT NULL,
    achievement_id VARCHAR(50) NOT NULL,
    unlocked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, achievement_id),
    CONSTRAINT fk_ua_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ua_achievement FOREIGN KEY (achievement_id) REFERENCES achievements (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE user_activity_log (
    id VARCHAR(64) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    activity_type ENUM('status-change', 'achievement', 'revision', 'xp-award') NOT NULL,
    description VARCHAR(255) NOT NULL,
    question_id INT NULL,
    achievement_id VARCHAR(50) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ual_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ual_question FOREIGN KEY (question_id) REFERENCES questions (id) ON DELETE SET NULL,
    CONSTRAINT fk_ual_achievement FOREIGN KEY (achievement_id) REFERENCES achievements (id) ON DELETE SET NULL,
    INDEX idx_ual_user_time (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
