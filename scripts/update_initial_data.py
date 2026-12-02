import json
import re
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent

def main():
    with open(Path(__file__).resolve().parent / 'catalog_data.json', 'r', encoding='utf-8') as f:
        catalog = json.load(f)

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
