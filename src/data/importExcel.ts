import * as XLSX from 'xlsx';
import type { Question, RoadmapTopic, PatternEntry, Difficulty, QuestionStatus } from '../types';

export interface ImportResult {
  questions: Question[];
  roadmap: RoadmapTopic[];
  patterns: PatternEntry[];
  report: string[];
}

export function parseExcelFile(buffer: ArrayBuffer): ImportResult {
  const wb = XLSX.read(buffer, { type: 'array' });
  const report: string[] = [];
  report.push(`Workbook loaded. Sheets: ${wb.SheetNames.join(', ')}`);

  // --- Sheet 1: Roadmap ---
  const roadmapSheet = wb.Sheets[wb.SheetNames[0]];
  const roadmapRaw: any[][] = XLSX.utils.sheet_to_json(roadmapSheet, { header: 1 });
  const roadmap: RoadmapTopic[] = [];
  
  // Find header row
  let headerRowIdx = -1;
  for (let i = 0; i < roadmapRaw.length; i++) {
    const row = roadmapRaw[i];
    if (row && String(row[0]).trim() === 'Step') {
      headerRowIdx = i;
      break;
    }
  }

  if (headerRowIdx >= 0) {
    for (let i = headerRowIdx + 1; i < roadmapRaw.length; i++) {
      const row = roadmapRaw[i];
      if (!row) continue;
      const step = Number(row[0]);
      if (isNaN(step) || step < 1 || step > 12) continue;
      roadmap.push({
        step,
        topic: String(row[1] || '').trim(),
        sections: String(row[2] || '').trim(),
        whyThisOrder: String(row[3] || '').trim(),
      });
    }
  }
  report.push(`Roadmap: ${roadmap.length} topics extracted.`);

  // --- Sheet 2: DSA Sheet ---
  const dsaSheet = wb.Sheets[wb.SheetNames[1]];
  const dsaRaw: any[][] = XLSX.utils.sheet_to_json(dsaSheet, { header: 1 });
  const questions: Question[] = [];

  // Find header row
  let dsaHeaderIdx = -1;
  for (let i = 0; i < dsaRaw.length; i++) {
    const row = dsaRaw[i];
    if (row && String(row[0]).trim() === '#') {
      dsaHeaderIdx = i;
      break;
    }
  }

  // Extract hyperlinks from the sheet
  const hyperlinks: Record<string, string> = {};
  if (dsaSheet['!hyperlinks']) {
    for (const hl of dsaSheet['!hyperlinks'] as any[]) {
      hyperlinks[hl.ref] = hl.Target || hl.target || '';
    }
  }
  // Also check individual cells for hyperlinks
  for (const cellRef in dsaSheet) {
    if (cellRef.startsWith('!')) continue;
    const cell = dsaSheet[cellRef];
    if (cell && cell.l && cell.l.Target) {
      hyperlinks[cellRef] = cell.l.Target;
    }
  }

  if (dsaHeaderIdx >= 0) {
    for (let i = dsaHeaderIdx + 1; i < dsaRaw.length; i++) {
      const row = dsaRaw[i];
      if (!row) continue;
      const num = Number(row[0]);
      if (isNaN(num) || num < 1 || num > 180) continue;

      // Find the hyperlink for this row's Link column (column F = index 5)
      const excelRow = i + 1; // 1-based
      const linkCellRef = XLSX.utils.encode_cell({ r: excelRow, c: 5 });
      let link = hyperlinks[linkCellRef] || '';
      
      // If no hyperlink found via cell reference, try to extract from value
      if (!link && row[5]) {
        const val = String(row[5]);
        if (val.startsWith('http')) link = val;
      }

      const statusRaw = String(row[7] || 'Not Started').trim();
      let status: QuestionStatus = 'Not Started';
      if (statusRaw === 'Done') status = 'Done';
      else if (statusRaw === 'In Progress') status = 'In Progress';

      const diffRaw = String(row[4] || 'Medium').trim();
      let difficulty: Difficulty = 'Medium';
      if (diffRaw === 'Easy') difficulty = 'Easy';
      else if (diffRaw === 'Hard') difficulty = 'Hard';

      questions.push({
        id: num,
        topic: String(row[1] || '').trim(),
        section: String(row[2] || '').trim(),
        problem: String(row[3] || '').trim(),
        difficulty,
        link,
        keyIdea: String(row[6] || '').trim(),
        status,
        notes: String(row[8] || '').trim(),
        dateSolved: status === 'Done' ? new Date().toISOString().split('T')[0] : null,
        markedForRevision: false,
        markedForReattempt: false,
      });
    }
  }

  report.push(`DSA Sheet: ${questions.length} questions extracted.`);
  
  // Validate count
  if (questions.length !== 180) {
    report.push(`WARNING: Expected 180 questions, got ${questions.length}.`);
  } else {
    report.push(`All 180 questions imported successfully.`);
  }

  // Check for duplicates
  const ids = new Set(questions.map(q => q.id));
  if (ids.size !== questions.length) {
    report.push(`WARNING: Duplicate question IDs detected.`);
  } else {
    report.push(`No duplicate question IDs.`);
  }

  // Status breakdown
  const statusCounts = { Done: 0, 'In Progress': 0, 'Not Started': 0 };
  questions.forEach(q => statusCounts[q.status]++);
  report.push(`Status: Done=${statusCounts.Done}, In Progress=${statusCounts['In Progress']}, Not Started=${statusCounts['Not Started']}`);

  // Difficulty breakdown
  const diffCounts = { Easy: 0, Medium: 0, Hard: 0 };
  questions.forEach(q => diffCounts[q.difficulty]++);
  report.push(`Difficulty: Easy=${diffCounts.Easy}, Medium=${diffCounts.Medium}, Hard=${diffCounts.Hard}`);

  // --- Sheet 3: Pattern Cheatsheet ---
  const patternSheet = wb.Sheets[wb.SheetNames[2]];
  const patternRaw: any[][] = XLSX.utils.sheet_to_json(patternSheet, { header: 1 });
  const patterns: PatternEntry[] = [];

  // Find the header row for patterns
  let patHeaderIdx = -1;
  for (let i = 0; i < patternRaw.length; i++) {
    const row = patternRaw[i];
    if (row && String(row[0]).trim() === 'Topic') {
      patHeaderIdx = i;
      break;
    }
  }

  if (patHeaderIdx >= 0) {
    let patId = 1;
    for (let i = patHeaderIdx + 1; i < patternRaw.length; i++) {
      const row = patternRaw[i];
      if (!row || !row[0] || String(row[0]).trim() === '') continue;
      patterns.push({
        id: patId++,
        topic: String(row[0] || '').trim(),
        pattern: String(row[1] || '').trim(),
        recognitionClues: String(row[2] || '').trim(),
        coreIdea: String(row[3] || '').trim(),
        typicalComplexity: String(row[4] || '').trim(),
        isFavorite: false,
      });
    }
  }

  report.push(`Pattern Cheatsheet: ${patterns.length} entries extracted.`);
  if (patterns.length !== 22) {
    report.push(`WARNING: Expected 22 patterns, got ${patterns.length}.`);
  } else {
    report.push(`All 22 patterns imported successfully.`);
  }

  return { questions, roadmap, patterns, report };
}

// Generate initial data from embedded JSON (fallback when no Excel file is provided)
export function generateInitialData(): ImportResult | null {
  return null; // Must import from Excel
}
