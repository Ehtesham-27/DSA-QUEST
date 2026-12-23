import { useState, useRef } from 'react';
import { motion } from 'framer-motion';
import {
  Upload, Download, Trash2, Calendar, Volume2, Eye,
  Bell, Zap, AlertTriangle, Settings2, CircleCheck, CircleAlert, CloudUpload
} from 'lucide-react';
import { ClayCard, ClayButton, ClayIconBox } from '../components/ui/ClayComponents';
import MigrationModal from '../components/ui/MigrationModal';
import { useApp } from '../hooks/useAppState';
import { parseExcelFile } from '../data/importExcel';
import { exportBackupJSON, importBackupJSON } from '../services/backup';
import { clearState } from '../services/userDatabase';
import { XP_REWARDS, LEVELS } from '../types';
import * as XLSX from 'xlsx';

const container = { hidden: {}, show: { transition: { staggerChildren: 0.06 } } };
const item = { hidden: { opacity: 0, y: 15 }, show: { opacity: 1, y: 0 } };

export default function SettingsPage() {
  const { state, dispatch } = useApp();
  const { settings } = state;
  const fileInputRef = useRef<HTMLInputElement>(null);
  const backupInputRef = useRef<HTMLInputElement>(null);

  const [importReport, setImportReport] = useState<string[]>([]);
  const [showResetConfirm, setShowResetConfirm] = useState(false);
  const [importing, setImporting] = useState(false);
  const [showMigrationModal, setShowMigrationModal] = useState(false);

  async function handleExcelImport(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;
    setImporting(true);
    try {
      const buffer = await file.arrayBuffer();
      const result = parseExcelFile(buffer);
      setImportReport(result.report);

      if (result.questions.length === 180) {
        dispatch({
          type: 'IMPORT_DATA',
          payload: {
            questions: result.questions,
            roadmap: result.roadmap,
            patterns: result.patterns,
          },
        });
        setImportReport(prev => [...prev, 'Data imported and saved successfully!']);
      } else {
        setImportReport(prev => [...prev, `Import failed: expected 180 questions, got ${result.questions.length}`]);
      }
    } catch (err) {
      setImportReport([`Error importing: ${String(err)}`]);
    }
    setImporting(false);
    if (fileInputRef.current) fileInputRef.current.value = '';
  }

  function handleExportExcel() {
    const wsData = [
      ['#', 'Topic', 'Section', 'Problem', 'Difficulty', 'Link', 'Key Idea / Pattern', 'Status', 'Notes / Date Solved'],
      ...state.questions.map(q => [
        q.id, q.topic, q.section, q.problem, q.difficulty,
        q.link, q.keyIdea, q.status,
        [q.notes, q.dateSolved].filter(Boolean).join(' | '),
      ]),
    ];
    const ws = XLSX.utils.aoa_to_sheet(wsData);
    const wb = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(wb, ws, 'DSA Sheet');
    XLSX.writeFile(wb, 'QuestDSA_Export.xlsx');
  }

  function handleExportJSON() {
    const json = exportBackupJSON(state);
    const blob = new Blob([json], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `QuestDSA_Backup_${new Date().toISOString().split('T')[0]}.json`;
    a.click();
    URL.revokeObjectURL(url);
  }

  async function handleImportJSON(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const text = await file.text();
      const restored = importBackupJSON(text);
      if (restored) {
        dispatch({ type: 'RESTORE_BACKUP', payload: restored });
        setImportReport(['Backup restored successfully!']);
      } else {
        setImportReport(['Invalid backup file.']);
      }
    } catch (err) {
      setImportReport([`Error: ${String(err)}`]);
    }
    if (backupInputRef.current) backupInputRef.current.value = '';
  }

  async function handleReset() {
    await clearState();
    dispatch({ type: 'RESET' });
    setShowResetConfirm(false);
    setImportReport(['All data has been reset.']);
  }

  return (
    <motion.div variants={container} initial="hidden" animate="show" className="space-y-6">
      <motion.div variants={item} className="flex items-center gap-3">
        <ClayIconBox icon={Settings2} color="#D1C5F4" size={24} boxSize="w-12 h-12" />
        <div>
          <h1 className="text-3xl font-bold" style={{ color: '#302E35' }}>Settings</h1>
          <p className="mt-1" style={{ color: '#77727D' }}>
            Configure your QUESTDSA experience.
          </p>
        </div>
      </motion.div>

      {/* Import Excel */}
      <motion.div variants={item}>
        <ClayCard>
          <h3 className="font-semibold mb-3 flex items-center gap-2" style={{ color: '#302E35' }}>
            <Upload size={18} /> Import Excel Workbook
          </h3>
          <p className="text-sm mb-3" style={{ color: '#77727D' }}>
            Upload your DSA_Sheet.xlsx to import all 180 questions, roadmap, and patterns.
          </p>
          <input
            type="file"
            ref={fileInputRef}
            accept=".xlsx,.xls"
            onChange={handleExcelImport}
            className="hidden"
          />
          <ClayButton
            color="#D1C5F4"
            onClick={() => fileInputRef.current?.click()}
            disabled={importing}
          >
            {importing ? 'Importing...' : 'Choose Excel File'}
          </ClayButton>

          {importReport.length > 0 && (
            <div className="mt-3 p-3 rounded-2xl space-y-1" style={{ background: '#F8F5EF' }}>
              <h4 className="text-xs font-semibold mb-1" style={{ color: '#302E35' }}>Import Report:</h4>
              {importReport.map((line, i) => {
                const isSuccess = line.toLowerCase().includes('success') || line.includes('✓');
                const isError = line.toLowerCase().includes('error') || line.toLowerCase().includes('failed') || line.toLowerCase().includes('invalid');
                const isWarning = line.toLowerCase().includes('warning') || line.toLowerCase().includes('reset');
                return (
                  <div key={i} className="flex items-center gap-1.5 text-xs py-0.5" style={{ color: '#302E35' }}>
                    {isSuccess && <CircleCheck size={14} className="text-[#69B990] flex-shrink-0" />}
                    {isError && <CircleAlert size={14} className="text-[#E58D8D] flex-shrink-0" />}
                    {isWarning && !isError && <AlertTriangle size={14} className="text-[#E9B95B] flex-shrink-0" />}
                    <span>{line.replace(/^(?:⚠\uFE0F?|[✅❌✓])\s*/u, '')}</span>
                  </div>
                );
              })}
            </div>
          )}
        </ClayCard>
      </motion.div>

      {/* Challenge Start Date */}
      <motion.div variants={item}>
        <ClayCard>
          <h3 className="font-semibold mb-3 flex items-center gap-2" style={{ color: '#302E35' }}>
            <Calendar size={18} /> Roadmap Start Date
          </h3>
          <p className="text-sm mb-3" style={{ color: '#77727D' }}>
            Select when your personalized roadmap begins.
          </p>
          <input
            type="date"
            value={state.challenge.startDate || ''}
            onChange={e => dispatch({ type: 'SET_CHALLENGE_START', payload: e.target.value })}
            className="px-4 py-2.5 rounded-2xl text-sm outline-none cursor-pointer"
            style={{
              background: '#F8F5EF',
              color: '#302E35',
              boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
            }}
          />
        </ClayCard>
      </motion.div>

      {/* Preferences */}
      <motion.div variants={item}>
        <ClayCard>
          <h3 className="font-semibold mb-3" style={{ color: '#302E35' }}>Preferences</h3>
          <div className="space-y-3">
            {[
              { key: 'soundEffects', label: 'Sound Effects', icon: Volume2, value: settings.soundEffects },
              { key: 'reducedMotion', label: 'Reduced Motion', icon: Eye, value: settings.reducedMotion },
              { key: 'notifications', label: 'Notifications', icon: Bell, value: settings.notifications },
            ].map(pref => (
              <label key={pref.key} className="flex items-center justify-between p-3 rounded-2xl cursor-pointer hover:bg-black/[0.02]">
                <span className="flex items-center gap-2 text-sm" style={{ color: '#302E35' }}>
                  <pref.icon size={16} /> {pref.label}
                </span>
                <div
                  className="w-11 h-6 rounded-full relative cursor-pointer transition-colors"
                  style={{
                    background: pref.value ? '#69B990' : '#E8E5DF',
                    boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.1)',
                  }}
                  onClick={() => dispatch({
                    type: 'UPDATE_SETTINGS',
                    payload: { [pref.key]: !pref.value },
                  })}
                >
                  <div
                    className="w-5 h-5 rounded-full absolute top-0.5 transition-all"
                    style={{
                      left: pref.value ? 'calc(100% - 22px)' : '2px',
                      background: '#fff',
                      boxShadow: '0 2px 4px rgba(0,0,0,0.15)',
                    }}
                  />
                </div>
              </label>
            ))}
          </div>
        </ClayCard>
      </motion.div>

      {/* XP Rules */}
      <motion.div variants={item}>
        <ClayCard>
          <h3 className="font-semibold mb-3 flex items-center gap-2" style={{ color: '#302E35' }}>
            <Zap size={18} /> XP Rules
          </h3>
          <div className="grid grid-cols-2 md:grid-cols-3 gap-2 text-sm">
            {[
              { label: 'Easy Question', xp: XP_REWARDS.easy },
              { label: 'Medium Question', xp: XP_REWARDS.medium },
              { label: 'Hard Question', xp: XP_REWARDS.hard },
              { label: 'Daily Target', xp: XP_REWARDS.dailyBonus },
              { label: '7-Day Streak', xp: XP_REWARDS.weekStreak },
              { label: 'Halfway Milestone', xp: XP_REWARDS.halfwayMilestone },
              { label: 'Roadmap Completion', xp: XP_REWARDS.completionBonus },
            ].map(r => (
              <div key={r.label} className="p-2 rounded-xl" style={{ background: '#F8F5EF' }}>
                <span style={{ color: '#77727D' }}>{r.label}:</span>{' '}
                <strong style={{ color: '#302E35' }}>{r.xp} XP</strong>
              </div>
            ))}
          </div>
          <div className="mt-3">
            <h4 className="text-xs font-semibold mb-1" style={{ color: '#77727D' }}>Levels:</h4>
            <div className="flex flex-wrap gap-2">
              {LEVELS.map(l => (
                <span key={l.level} className="text-xs px-2 py-1 rounded-xl" style={{ background: '#D1C5F4' }}>
                  Lv.{l.level} {l.name} ({l.minXP}+ XP)
                </span>
              ))}
            </div>
          </div>
        </ClayCard>
      </motion.div>

      {/* Cloud Migration */}
      <motion.div variants={item}>
        <ClayCard>
          <div className="flex justify-between items-center flex-wrap gap-3">
            <div>
              <h3 className="font-semibold flex items-center gap-2" style={{ color: '#302E35' }}>
                <CloudUpload size={18} color="#7E57C2" /> Cloud Synchronization & Migration
              </h3>
              <p className="text-xs text-[#77727D] mt-1">
                Migrate legacy offline IndexedDB accounts and local question progress to QuestDSA Cloud.
              </p>
            </div>
            <ClayButton color="#D1C5F4" onClick={() => setShowMigrationModal(true)}>
              Migrate Data to Cloud
            </ClayButton>
          </div>
        </ClayCard>
      </motion.div>

      {/* Backup & Restore */}
      <motion.div variants={item}>
        <ClayCard>
          <h3 className="font-semibold mb-3 flex items-center gap-2" style={{ color: '#302E35' }}>
            <Download size={18} /> Backup & Restore
          </h3>
          <div className="flex flex-wrap gap-3">
            <ClayButton color="#B9D8C5" onClick={handleExportExcel}>
              Export to Excel
            </ClayButton>
            <ClayButton color="#BBD5ED" onClick={handleExportJSON}>
              Export JSON Backup
            </ClayButton>
            <input
              type="file"
              ref={backupInputRef}
              accept=".json"
              onChange={handleImportJSON}
              className="hidden"
            />
            <ClayButton color="#F4D99D" onClick={() => backupInputRef.current?.click()}>
              Restore JSON Backup
            </ClayButton>
          </div>
        </ClayCard>
      </motion.div>

      {/* Reset */}
      <motion.div variants={item}>
        <ClayCard color="#E58D8D22">
          <h3 className="font-semibold mb-3 flex items-center gap-2" style={{ color: '#E58D8D' }}>
            <AlertTriangle size={18} /> Danger Zone
          </h3>
          {showResetConfirm ? (
            <div>
              <p className="text-sm mb-3 flex items-center gap-2" style={{ color: '#302E35' }}>
                <AlertTriangle size={16} className="text-[#E58D8D] flex-shrink-0" />
                <span>This will permanently delete ALL data. Are you sure?</span>
              </p>
              <div className="flex gap-3">
                <ClayButton color="#E58D8D" textColor="#fff" onClick={handleReset}>
                  Yes, Reset Everything
                </ClayButton>
                <ClayButton color="#E8E5DF" onClick={() => setShowResetConfirm(false)}>
                  Cancel
                </ClayButton>
              </div>
            </div>
          ) : (
            <ClayButton color="#E58D8D" textColor="#fff" onClick={() => setShowResetConfirm(true)}>
              <Trash2 size={14} className="inline mr-1" /> Reset All Data
            </ClayButton>
          )}
        </ClayCard>
      </motion.div>

      <MigrationModal
        isOpen={showMigrationModal}
        onClose={() => setShowMigrationModal(false)}
      />
    </motion.div>
  );
}
