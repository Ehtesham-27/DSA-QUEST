import json
import re
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent
MIGRATIONS_DIR = Path(__file__).resolve().parent / 'src' / 'main' / 'resources' / 'db' / 'migration'

with open(ROOT_DIR / 'src' / 'data' / 'initialData.ts', 'r', encoding='utf-8') as f:
    content = f.read()

questions = json.loads(re.search(r'export const INITIAL_QUESTIONS: Question\[\] = (\[.*?\]);', content, re.DOTALL).group(1))
roadmap = json.loads(re.search(r'export const INITIAL_ROADMAP: RoadmapTopic\[\] = (\[.*?\]);', content, re.DOTALL).group(1))
patterns = json.loads(re.search(r'export const INITIAL_PATTERNS: PatternEntry\[\] = (\[.*?\]);', content, re.DOTALL).group(1))

topic_map = { r['topic']: r['step'] for r in roadmap }

def escape_sql(val):
    if val is None:
        return 'NULL'
    return "'" + str(val).replace("'", "''") + "'"

# 1. V2__seed_catalog_data.sql
v2_lines = [
    '-- =============================================================================',
    '-- Flyway Migration: V2__seed_catalog_data.sql',
    '-- Seeds Roles, 12 Roadmap Topics, 180 Questions, and 22 Patterns',
    '-- =============================================================================',
    '',
    '-- Standard Roles',
    "INSERT INTO roles (id, name, description) VALUES",
    "(1, 'ROLE_USER', 'Standard user with personal question tracking'),",
    "(2, 'ROLE_ADMIN', 'Platform administrator');",
    '',
    '-- 12 Roadmap Topics',
    "INSERT INTO topics (id, step_order, name, sections_summary, why_this_order) VALUES"
]

topic_vals = []
for t in roadmap:
    topic_vals.append(f"({t['step']}, {t['step']}, {escape_sql(t['topic'])}, {escape_sql(t['sections'])}, {escape_sql(t['whyThisOrder'])})")
v2_lines.append(',\n'.join(topic_vals) + ';')

v2_lines.append('')
v2_lines.append('-- 180 Questions')
v2_lines.append('INSERT INTO questions (id, topic_id, section, problem, difficulty, link, key_idea) VALUES')
q_vals = []
for q in questions:
    t_id = topic_map[q['topic']]
    q_vals.append(f"({q['id']}, {t_id}, {escape_sql(q['section'])}, {escape_sql(q['problem'])}, '{q['difficulty']}', {escape_sql(q['link'])}, {escape_sql(q['keyIdea'])})")
v2_lines.append(',\n'.join(q_vals) + ';')

v2_lines.append('')
v2_lines.append('-- 22 Core Algorithmic Patterns')
v2_lines.append('INSERT INTO patterns (id, topic_id, pattern_name, recognition_clues, core_idea, typical_complexity) VALUES')
p_vals = []
for p in patterns:
    t_id = topic_map[p['topic']]
    p_vals.append(f"({p['id']}, {t_id}, {escape_sql(p['pattern'])}, {escape_sql(p['recognitionClues'])}, {escape_sql(p['coreIdea'])}, {escape_sql(p['typicalComplexity'])})")
v2_lines.append(',\n'.join(p_vals) + ';')

with open(MIGRATIONS_DIR / 'V2__seed_catalog_data.sql', 'w', encoding='utf-8') as f:
    f.write('\n'.join(v2_lines) + '\n')

print('V2 written successfully.')

# 2. V3__seed_challenge_schedule.sql
v3_lines = [
    '-- =============================================================================',
    '-- Flyway Migration: V3__seed_challenge_schedule.sql',
    '-- Seeds 30 Challenge Days and 180 Day Question Assignments (6 per day)',
    '-- =============================================================================',
    '',
    '-- 30 Challenge Days',
    'INSERT INTO challenge_days (day_number, title, description, target_questions_count) VALUES'
]

day_vals = []
for d in range(1, 31):
    start_q = (d - 1) * 6 + 1
    end_q = d * 6
    day_topic = questions[start_q - 1]['topic']
    title = f'Day {d:02d}: {day_topic}'
    desc = f'Conquer questions #{start_q} to #{end_q}'
    day_vals.append(f"({d}, {escape_sql(title)}, {escape_sql(desc)}, 6)")
v3_lines.append(',\n'.join(day_vals) + ';')

v3_lines.append('')
v3_lines.append('-- 180 Question Assignments across 30 Days (UNIQUE question_id)')
v3_lines.append('INSERT INTO challenge_day_questions (day_number, question_id, display_order) VALUES')
cdq_vals = []
for d in range(1, 31):
    for order in range(1, 7):
        q_id = (d - 1) * 6 + order
        cdq_vals.append(f"({d}, {q_id}, {order})")
v3_lines.append(',\n'.join(cdq_vals) + ';')

with open(MIGRATIONS_DIR / 'V3__seed_challenge_schedule.sql', 'w', encoding='utf-8') as f:
    f.write('\n'.join(v3_lines) + '\n')

print('V3 written successfully.')

# 3. V4__seed_achievements.sql
v4_lines = [
    '-- =============================================================================',
    '-- Flyway Migration: V4__seed_achievements.sql',
    '-- Seeds 9 Gamified Achievement Badges with Criteria & XP Rewards',
    '-- =============================================================================',
    '',
    'INSERT INTO achievements (id, name, description, badge_icon, color_hex, xp_reward, criteria, display_order) VALUES',
    "('first-blood', 'First Blood', 'Complete the first question.', 'Swords', '#F2B8A8', 50, 'solved_count >= 1', 1),",
    "('perfect-day', 'Perfect Day', 'Complete all six questions assigned to a day.', 'CircleCheck', '#F4D99D', 50, 'daily_bonus_earned >= 1', 2),",
    "('seven-day-warrior', 'Seven-Day Warrior', 'Maintain a seven-day streak.', 'Flame', '#E58D8D', 100, 'current_streak >= 7', 3),",
    "('speed-runner', 'Speed Runner', 'Complete the daily target before the end of the day.', 'Zap', '#BBD5ED', 50, 'daily_target_completed', 4),",
    "('hard-mode', 'Hard Mode', 'Complete five Hard questions.', 'Target', '#D1C5F4', 150, 'hard_solved_count >= 5', 5),",
    "('array-conqueror', 'Array Conqueror', 'Complete all Array questions.', 'Code2', '#B9D8C5', 100, 'all_array_questions_done', 6),",
    "('halfway-hero', 'Halfway Hero', 'Complete 90 questions.', 'ChartNoAxesCombined', '#F2B8A8', 200, 'solved_count >= 90', 7),",
    "('revision-champion', 'Revision Champion', 'Complete 20 revision sessions.', 'RefreshCw', '#BBD5ED', 100, 'revisions_completed >= 20', 8),",
    "('dsa-master', 'DSA Master', 'Complete all 180 questions.', 'Crown', '#F4D99D', 500, 'solved_count >= 180', 9);"
]

with open(MIGRATIONS_DIR / 'V4__seed_achievements.sql', 'w', encoding='utf-8') as f:
    f.write('\n'.join(v4_lines) + '\n')

print('V4 written successfully.')
