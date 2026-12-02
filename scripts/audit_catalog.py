import openpyxl
import csv, io
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent

wb = openpyxl.load_workbook(ROOT_DIR / 'DSA_Complete_Roadmap.xlsx', data_only=True)
ws = wb['DSA Sheet']

wb_map = {}
for r in range(2, ws.max_row + 1):
    c1 = ws.cell(r, 1).value
    link_cell = ws.cell(r, 6)
    if link_cell.hyperlink:
        wb_map[int(c1)] = {
            'num': int(c1),
            'topic': str(ws.cell(r, 2).value).strip() if ws.cell(r, 2).value else '',
            'section': str(ws.cell(r, 3).value).strip() if ws.cell(r, 3).value else '',
            'title': str(ws.cell(r, 4).value).strip() if ws.cell(r, 4).value else '',
            'difficulty': str(ws.cell(r, 5).value).strip() if ws.cell(r, 5).value else '',
            'url': str(link_cell.hyperlink.target).strip(),
            'pattern': str(ws.cell(r, 7).value).strip() if ws.cell(r, 7).value else '',
            'key_idea': str(ws.cell(r, 8).value).strip() if ws.cell(r, 8).value else ''
        }

with open(ROOT_DIR / 'backend' / 'src' / 'main' / 'resources' / 'db' / 'migration' / 'V2__seed_catalog_data.sql', 'r', encoding='utf-8') as f:
    text = f.read()

q_block = text.split('INSERT INTO questions (id, topic_id, section, problem, difficulty, link, key_idea) VALUES')[1].split(';')[0]
q_tuples = []
for line in q_block.strip().splitlines():
    line = line.strip()
    if line.startswith('('):
        row_str = line.rstrip(';,').strip()[1:-1]
        # Replace '' with a temp placeholder so csv reader handles it
        row_str = row_str.replace("''", "__ESCAPED_QUOTE__")
        reader = csv.reader(io.StringIO(row_str), quotechar="'", skipinitialspace=True)
        row = next(reader)
        row = [val.replace("__ESCAPED_QUOTE__", "'") for val in row]
        q_tuples.append({
            'id': int(row[0]),
            'topic_id': int(row[1]),
            'section': row[2],
            'title': row[3],
            'difficulty': row[4],
            'url': row[5],
            'key_idea': row[6]
        })

print(f'Total parsed from V2 SQL: {len(q_tuples)}')
identical_count = 0
for q in q_tuples:
    wq = wb_map.get(q['id'])
    if wq and wq['title'].lower() == q['title'].lower():
        identical_count += 1
    else:
        print(f"Diff at ID {q['id']}: SQL=\"{q['title']}\" vs WB=\"{wq['title'] if wq else 'None'}\"")

print(f'Identical title at same ID: {identical_count}/180')
