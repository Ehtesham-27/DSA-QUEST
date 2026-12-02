import openpyxl
import json
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent

wb = openpyxl.load_workbook(ROOT_DIR / 'DSA_Complete_Roadmap.xlsx', data_only=True)

# 1. Extract Topics from 'Roadmap' sheet
ws_rm = wb['Roadmap']
topics = []
for r in range(5, 33):
    step = ws_rm.cell(r, 1).value
    name = ws_rm.cell(r, 2).value
    sections = ws_rm.cell(r, 3).value
    why = ws_rm.cell(r, 4).value
    problems = ws_rm.cell(r, 5).value
    if step is not None and name is not None:
        topics.append({
            'id': int(step),
            'step_order': int(step),
            'name': str(name).strip(),
            'sections_summary': str(sections).strip() if sections else '',
            'why_this_order': str(why).strip() if why else '',
            'problem_count': int(problems) if problems else 0
        })

print(f'Extracted {len(topics)} topics from Roadmap sheet')
topic_name_to_id = {t['name'].lower(): t['id'] for t in topics}

# 2. Extract Patterns from 'Pattern Cheatsheet' sheet
ws_pc = wb['Pattern Cheatsheet']
patterns = []
for r in range(4, 33):
    p_num = ws_pc.cell(r, 1).value
    t_name = ws_pc.cell(r, 2).value
    p_name = ws_pc.cell(r, 3).value
    clues = ws_pc.cell(r, 4).value
    idea = ws_pc.cell(r, 5).value
    comp = ws_pc.cell(r, 6).value
    p_count = ws_pc.cell(r, 7).value
    if p_num is not None and p_name is not None:
        patterns.append({
            'id': int(p_num),
            'pattern_number': int(p_num),
            'topic': str(t_name).strip() if t_name else '',
            'pattern': str(p_name).strip(),
            'recognition_clues': str(clues).strip() if clues else '',
            'core_idea': str(idea).strip() if idea else '',
            'typical_complexity': str(comp).strip() if comp else '',
            'problem_count': int(p_count) if p_count else 0
        })

print(f'Extracted {len(patterns)} patterns from Pattern Cheatsheet sheet')

# 3. Extract Problems from 'DSA Sheet'
ws_ds = wb['DSA Sheet']
problems = []
for r in range(2, ws_ds.max_row + 1):
    c1 = ws_ds.cell(r, 1).value
    link_cell = ws_ds.cell(r, 6)
    if link_cell.hyperlink and c1 is not None:
        t_name = str(ws_ds.cell(r, 2).value).strip() if ws_ds.cell(r, 2).value else ''
        t_id = topic_name_to_id.get(t_name.lower())
        if not t_id:
            # try fuzzy or prefix match
            for k, v in topic_name_to_id.items():
                if k in t_name.lower() or t_name.lower() in k:
                    t_id = v
                    break
        
        problems.append({
            'id': int(c1),
            'topic_id': t_id,
            'topic': t_name,
            'section': str(ws_ds.cell(r, 3).value).strip() if ws_ds.cell(r, 3).value else '',
            'problem': str(ws_ds.cell(r, 4).value).strip() if ws_ds.cell(r, 4).value else '',
            'difficulty': str(ws_ds.cell(r, 5).value).strip() if ws_ds.cell(r, 5).value else '',
            'link': str(link_cell.hyperlink.target).strip(),
            'pattern': str(ws_ds.cell(r, 7).value).strip() if ws_ds.cell(r, 7).value else '',
            'key_idea': str(ws_ds.cell(r, 8).value).strip() if ws_ds.cell(r, 8).value else ''
        })

print(f'Extracted {len(problems)} problems from DSA Sheet')

# Verify no missing topic_id
missing_topics = [p for p in problems if p['topic_id'] is None]
if missing_topics:
    print('ERROR: Missing topic_id for:', set(p['topic'] for p in missing_topics))
else:
    print('All 403 problems successfully mapped to topic_ids!')

# Save JSON
out_data = {
    'topics': topics,
    'patterns': patterns,
    'problems': problems
}

out_path = Path(__file__).resolve().parent / 'catalog_data.json'
with open(out_path, 'w', encoding='utf-8') as f:
    json.dump(out_data, f, indent=2, ensure_ascii=False)

print(f'Catalog data exported to {out_path}')
