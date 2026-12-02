import json
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent

with open(Path(__file__).resolve().parent / 'catalog_data.json', 'r', encoding='utf-8') as f:
    data = json.load(f)

topics = data['topics']
patterns = data['patterns']
problems = data['problems']

topic_name_to_id = {t['name'].lower(): t['id'] for t in topics}

sql_lines = [
    "-- =============================================================================",
    "-- Flyway Migration: V7__hybrid_personalized_roadmap_and_expanded_catalog.sql",
    "-- Expands DSA Catalog to 28 Topics, 403 Questions, 29 Patterns",
    "-- Introduces Hybrid Personalized Roadmap Tables",
    "-- =============================================================================",
    "",
    "-- 1. Safely add pattern_name column to questions table if not exists",
    "SET @col_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'questions' AND COLUMN_NAME = 'pattern_name');",
    "SET @sql = IF(@col_exists = 0, 'ALTER TABLE questions ADD COLUMN pattern_name VARCHAR(150) NULL;', 'SELECT 1;');",
    "PREPARE stmt FROM @sql;",
    "EXECUTE stmt;",
    "DEALLOCATE PREPARE stmt;",
    "",
    "-- 2. Safely expand topics check constraint to support indefinite topics (1 to N)",
    "SET @chk_exists = (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'topics' AND CONSTRAINT_NAME = 'chk_topic_step');",
    "SET @sql2 = IF(@chk_exists > 0, 'ALTER TABLE topics DROP CHECK chk_topic_step;', 'SELECT 1;');",
    "PREPARE stmt2 FROM @sql2;",
    "EXECUTE stmt2;",
    "DEALLOCATE PREPARE stmt2;",
    "ALTER TABLE topics ADD CONSTRAINT chk_topic_step CHECK (step_order >= 1);",
    "",
    "-- 3. Insert Topics 13 to 28 (Topics 1 to 12 were seeded in V2)",
    "INSERT IGNORE INTO topics (id, step_order, name, sections_summary, why_this_order) VALUES"
]

def esc(s):
    if s is None:
        return ""
    return str(s).replace("'", "''")

topic_vals = []
for t in topics:
    if t['id'] >= 13:
        topic_vals.append(f"({t['id']}, {t['step_order']}, '{esc(t['name'])}', '{esc(t['sections_summary'])}', '{esc(t['why_this_order'])}')")

sql_lines.append(",\n".join(topic_vals) + ";")
sql_lines.append("")

# 4. Add problem_count column to patterns if not present, and replace with 29 patterns
sql_lines.append("-- 4. Safely update patterns table to match authentic 29 patterns")
sql_lines.append("SET @col_pc = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'patterns' AND COLUMN_NAME = 'problem_count');")
sql_lines.append("SET @sql3 = IF(@col_pc = 0, 'ALTER TABLE patterns ADD COLUMN problem_count INT NOT NULL DEFAULT 0;', 'SELECT 1;');")
sql_lines.append("PREPARE stmt3 FROM @sql3;")
sql_lines.append("EXECUTE stmt3;")
sql_lines.append("DEALLOCATE PREPARE stmt3;")
sql_lines.append("DELETE FROM patterns;")
sql_lines.append("INSERT INTO patterns (id, topic_id, pattern_name, recognition_clues, core_idea, typical_complexity, problem_count) VALUES")

pattern_vals = []
for p in patterns:
    t_name = p['topic'].lower()
    t_id = topic_name_to_id.get(t_name)
    if not t_id:
        if 'heap' in t_name:
            t_id = 16
        elif 'dp' in t_name:
            t_id = 23
        else:
            t_id = 1
    pattern_vals.append(f"({p['id']}, {t_id}, '{esc(p['pattern'])}', '{esc(p['recognition_clues'])}', '{esc(p['core_idea'])}', '{esc(p['typical_complexity'])}', {p['problem_count']})")

sql_lines.append(",\n".join(pattern_vals) + ";")
sql_lines.append("")

# 5. Update pattern_name for existing questions 1 to 180
sql_lines.append("-- 5. Update pattern_name for existing questions 1 to 180")
for p in problems:
    if p['id'] <= 180:
        sql_lines.append(f"UPDATE questions SET pattern_name = '{esc(p['pattern'])}' WHERE id = {p['id']};")

sql_lines.append("")

# 6. Insert new questions 181 to 403
sql_lines.append("-- 6. Insert new questions 181 to 403")
sql_lines.append("INSERT IGNORE INTO questions (id, topic_id, section, problem, difficulty, link, key_idea, pattern_name) VALUES")
problem_vals = []
for p in problems:
    if p['id'] >= 181:
        problem_vals.append(f"({p['id']}, {p['topic_id']}, '{esc(p['section'])}', '{esc(p['problem'])}', '{esc(p['difficulty'])}', '{esc(p['link'])}', '{esc(p['key_idea'])}', '{esc(p['pattern'])}')")

sql_lines.append(",\n".join(problem_vals) + ";")
sql_lines.append("")

# 7. Create Hybrid Roadmap tables
sql_lines.extend([
    "-- 7. Hybrid Personalized Roadmap Tables",
    "CREATE TABLE IF NOT EXISTS roadmaps (",
    "    id BIGINT AUTO_INCREMENT PRIMARY KEY,",
    "    user_id BIGINT NOT NULL,",
    "    name VARCHAR(150) NOT NULL,",
    "    duration_days INT NOT NULL,",
    "    start_date DATE NOT NULL,",
    "    target_end_date DATE NOT NULL,",
    "    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',",
    "    timezone VARCHAR(50) NOT NULL DEFAULT 'UTC',",
    "    question_count_at_creation INT NOT NULL,",
    "    schedule_version INT NOT NULL DEFAULT 1,",
    "    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,",
    "    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,",
    "    CONSTRAINT fk_roadmaps_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,",
    "    INDEX idx_roadmaps_user_status (user_id, status)",
    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;",
    "",
    "CREATE TABLE IF NOT EXISTS roadmap_days (",
    "    id BIGINT AUTO_INCREMENT PRIMARY KEY,",
    "    roadmap_id BIGINT NOT NULL,",
    "    day_number INT NOT NULL,",
    "    scheduled_date DATE NOT NULL,",
    "    planned_question_count INT NOT NULL DEFAULT 0,",
    "    status VARCHAR(50) NOT NULL DEFAULT 'upcoming',",
    "    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,",
    "    CONSTRAINT fk_roadmap_days_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps(id) ON DELETE CASCADE,",
    "    UNIQUE KEY uk_roadmap_day (roadmap_id, day_number),",
    "    INDEX idx_roadmap_days_sched (roadmap_id, scheduled_date)",
    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;",
    "",
    "CREATE TABLE IF NOT EXISTS roadmap_tasks (",
    "    id BIGINT AUTO_INCREMENT PRIMARY KEY,",
    "    roadmap_id BIGINT NOT NULL,",
    "    roadmap_day_id BIGINT NULL,",
    "    question_id INT NOT NULL,",
    "    assignment_status VARCHAR(50) NOT NULL DEFAULT 'PENDING',",
    "    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,",
    "    completed_at TIMESTAMP NULL,",
    "    display_order INT NOT NULL DEFAULT 0,",
    "    CONSTRAINT fk_roadmap_tasks_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps(id) ON DELETE CASCADE,",
    "    CONSTRAINT fk_roadmap_tasks_day FOREIGN KEY (roadmap_day_id) REFERENCES roadmap_days(id) ON DELETE SET NULL,",
    "    CONSTRAINT fk_roadmap_tasks_question FOREIGN KEY (question_id) REFERENCES questions(id),",
    "    UNIQUE KEY uk_roadmap_question (roadmap_id, question_id),",
    "    INDEX idx_roadmap_tasks_day (roadmap_day_id),",
    "    INDEX idx_roadmap_tasks_status (roadmap_id, assignment_status)",
    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;",
    "",
    "CREATE TABLE IF NOT EXISTS roadmap_revisions (",
    "    id BIGINT AUTO_INCREMENT PRIMARY KEY,",
    "    roadmap_id BIGINT NOT NULL,",
    "    previous_schedule_version INT NOT NULL,",
    "    new_schedule_version INT NOT NULL,",
    "    reason VARCHAR(255) NOT NULL,",
    "    old_target_end_date DATE NOT NULL,",
    "    new_target_end_date DATE NOT NULL,",
    "    old_daily_workload INT NULL,",
    "    new_daily_workload INT NULL,",
    "    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,",
    "    CONSTRAINT fk_roadmap_revisions_roadmap FOREIGN KEY (roadmap_id) REFERENCES roadmaps(id) ON DELETE CASCADE",
    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;"
])

migration_path = ROOT_DIR / 'backend' / 'src' / 'main' / 'resources' / 'db' / 'migration' / 'V7__hybrid_personalized_roadmap_and_expanded_catalog.sql'
with open(migration_path, 'w', encoding='utf-8') as f:
    f.write("\n".join(sql_lines) + "\n")

print(f'Generated migration successfully at {migration_path}')
