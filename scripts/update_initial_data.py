import argparse
import csv
import json
import re
from pathlib import Path

import openpyxl

WORKBOOK = Path(__file__).with_name('DSA_Complete_Roadmap.xlsx')
ROOT_DIR = WORKBOOK.resolve().parent.parent
OUTPUT = ROOT_DIR / 'src/data/initialData.ts'
SEED = ROOT_DIR / 'backend/src/main/resources/db/migration/V2__seed_catalog_data.sql'


def extract_catalog():
    wb = openpyxl.load_workbook(WORKBOOK, data_only=True)

    # 1. Extract Topics from 'Roadmap' sheet
    ws_rm = wb['Roadmap']
    topics = []
    for r in range(5, 33):
        step = ws_rm.cell(r, 1).value
        name = ws_rm.cell(r, 2).value
        sections = ws_rm.cell(r, 3).value
        why = ws_rm.cell(r, 4).value
        if step is not None and name is not None:
            topics.append({
                'id': int(step),
                'step_order': int(step),
                'name': str(name).strip(),
                'sections_summary': str(sections).strip() if sections else '',
                'why_this_order': str(why).strip() if why else '',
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
        if p_num is not None and p_name is not None:
            patterns.append({
                'id': int(p_num),
                'topic': str(t_name).strip() if t_name else '',
                'pattern': str(p_name).strip(),
                'recognition_clues': str(clues).strip() if clues else '',
                'core_idea': str(idea).strip() if idea else '',
                'typical_complexity': str(comp).strip() if comp else '',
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

    wb.close()
    if not problems or not topics or not patterns:
        raise ValueError('Workbook contains an empty catalog section')
    if len({p['id'] for p in problems}) != len(problems):
        raise ValueError('Duplicate question IDs in workbook')
    missing = {p['topic'] for p in problems if p['topic_id'] is None}
    if missing:
        raise ValueError(f'Unknown topics: {missing}')
    return {'topics': topics, 'patterns': patterns, 'problems': problems}


def check_seed(problems):
    """Compare the original question IDs and titles with the historical V2 seed."""
    titles = {q['id']: q['problem'].casefold() for q in problems}
    sql = SEED.read_text(encoding='utf-8').split('INSERT INTO questions (', 1)[1]
    checked = 0
    for line in sql.splitlines():
        row = line.strip()
        if not row.startswith('('):
            continue
        columns = next(csv.reader([row.rstrip(',;')[1:-1]], quotechar="'", skipinitialspace=True))
        if titles.get(int(columns[0])) != columns[3].casefold():
            raise ValueError(f'V2 title mismatch for question {columns[0]}: {columns[3]}')
        checked += 1
        if row.endswith(';'):
            break
    if not checked:
        raise ValueError('No V2 question rows found')
    print(f'Checked {checked} original question titles against V2')


def main():
    parser = argparse.ArgumentParser(description='Refresh the bundled QuestDSA catalog.')
    parser.add_argument('--check', action='store_true', help='Check the catalog and V2 titles without writing files')
    args = parser.parse_args()
    catalog = extract_catalog()

    # Preserve the seed progress stored in the TypeScript catalog.
    existing_ts = OUTPUT.read_text(encoding='utf-8')
    match = re.search(r'export const INITIAL_QUESTIONS: Question\[\] = (\[[\s\S]*?\]);', existing_ts)
    if not match:
        raise ValueError('Cannot read existing questions. Refusing to overwrite progress.')
    existing_map = {item['id']: item for item in json.loads(match.group(1))}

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

    generated = "\n".join(output_lines)
    if args.check:
        check_seed(catalog['problems'])
        if generated != existing_ts:
            raise SystemExit('Catalog differs. Run python scripts/update_initial_data.py and review the diff.')
        print('Bundled catalog matches the workbook')
    elif generated != existing_ts:
        OUTPUT.write_text(generated, encoding='utf-8')
        print(f'Updated {OUTPUT}')
    else:
        print('Catalog already up to date')


if __name__ == '__main__':
    main()
