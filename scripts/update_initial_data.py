import json
import openpyxl
import re
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent

def extract_catalog():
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

    wb.close()
    return  {
        'topics': topics,
        'patterns': patterns,
        'problems': problems
    }



def main():
    catalog = extract_catalog()

    # Read existing initialData to capture any user modifications for Q1-180
    initial_data_path = ROOT_DIR / 'src' / 'data' / 'initialData.ts'
    with open(initial_data_path, 'r', encoding='utf-8') as f:
        existing_ts = f.read()

    # Extract existing questions JSON block
    match = re.search(r'export const INITIAL_QUESTIONS: Question\[\] = (\[[\s\S]*?\]);', existing_ts)
    existing_map = {}
    if match:
        try:
            parsed = json.loads(match.group(1))
            for item in parsed:
                existing_map[item['id']] = item
        except Exception as e:
            print("Could not parse existing questions json directly:", e)

    questions = []
    for p in catalog['problems']:
        qid = p['id']
        ex = existing_map.get(qid, {})
        q = {
            "id": qid,
            "topic": p['topic'],
            "section": p['section'],
            "problem": p['problem'],
            "difficulty": p['difficulty'],
            "link": p['link'],
            "keyIdea": p['key_idea'],
            "pattern": p['pattern'],
            "status": ex.get("status", "Not Started"),
            "notes": ex.get("notes", ""),
            "dateSolved": ex.get("dateSolved", None),
            "markedForRevision": ex.get("markedForRevision", False),
            "markedForReattempt": ex.get("markedForReattempt", False)
        }
        questions.append(q)

    topics = []
    for t in catalog['topics']:
        topics.append({
            "step": t['step_order'],
            "topic": t['name'],
            "sections": t['sections_summary'],
            "whyThisOrder": t['why_this_order']
        })

    patterns = []
    for pat in catalog['patterns']:
        patterns.append({
            "id": pat['id'],
            "topic": pat['topic'],
            "pattern": pat['pattern'],
            "recognitionClues": pat['recognition_clues'],
            "coreIdea": pat['core_idea'],
            "typicalComplexity": pat['typical_complexity'],
            "isFavorite": False
        })

    output_lines = [
        "// Authentic pre-loaded data from DSA_Complete_Roadmap.xlsx",
        "import type { Question, RoadmapTopic, PatternEntry } from '../types';",
        "",
        "export const INITIAL_QUESTIONS: Question[] = " + json.dumps(questions, indent=2) + ";",
        "",
        "export const INITIAL_ROADMAP: RoadmapTopic[] = " + json.dumps(topics, indent=2) + ";",
        "",
        "export const INITIAL_PATTERNS: PatternEntry[] = " + json.dumps(patterns, indent=2) + ";",
        ""
    ]

    out_file = ROOT_DIR / 'src' / 'data' / 'initialData.ts'
    with open(out_file, 'w', encoding='utf-8') as f:
        f.write("\n".join(output_lines))

    print(f"Successfully generated {out_file}:")
    print(f"  Questions: {len(questions)}")
    print(f"  Topics: {len(topics)}")
    print(f"  Patterns: {len(patterns)}")

if __name__ == '__main__':
    main()
