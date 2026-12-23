import { useState, useMemo } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import {
  Code2, Search, ExternalLink, RefreshCw, RotateCcw, X,
  CircleCheck
} from 'lucide-react';
import { ClayCard, ClayButton, ClayBadge, DifficultyBadge, StatusBadge } from '../components/ui/ClayComponents';
import { useApp } from '../hooks/useAppState';
import type { Question, QuestionStatus } from '../types';

const container = { hidden: {}, show: { transition: { staggerChildren: 0.02 } } };
const item = { hidden: { opacity: 0, y: 10 }, show: { opacity: 1, y: 0 } };

export default function Questions() {
  const { state, updateQuestionStatus, updateNotes, toggleRevision, toggleReattempt } = useApp();
  const { questions } = state;

  const [search, setSearch] = useState('');
  const [filterTopic, setFilterTopic] = useState('');
  const [filterDifficulty, setFilterDifficulty] = useState('');
  const [filterStatus, setFilterStatus] = useState('');
  const [filterSection, setFilterSection] = useState('');
  const [filterPattern, setFilterPattern] = useState('');
  const [sortBy, setSortBy] = useState<'id' | 'difficulty' | 'status'>('id');
  const [selectedQ, setSelectedQ] = useState<Question | null>(null);
  const [editNotes, setEditNotes] = useState('');

  const topics = useMemo(() => [...new Set(questions.map(q => q.topic))], [questions]);
  const sections = useMemo(() => {
    if (!filterTopic) return [...new Set(questions.map(q => q.section))];
    return [...new Set(questions.filter(q => q.topic === filterTopic).map(q => q.section))];
  }, [questions, filterTopic]);
  const patternsList = useMemo(() => {
    const list = [...new Set(questions.map(q => q.pattern).filter(Boolean))] as string[];
    return list.sort();
  }, [questions]);

  const filtered = useMemo(() => {
    let result = [...questions];
    if (search) {
      const s = search.toLowerCase();
      result = result.filter(q =>
        q.problem.toLowerCase().includes(s) ||
        q.topic.toLowerCase().includes(s) ||
        q.keyIdea.toLowerCase().includes(s) ||
        (q.pattern && q.pattern.toLowerCase().includes(s)) ||
        String(q.id).includes(s)
      );
    }
    if (filterTopic) result = result.filter(q => q.topic === filterTopic);
    if (filterDifficulty) result = result.filter(q => q.difficulty === filterDifficulty);
    if (filterStatus) result = result.filter(q => q.status === filterStatus);
    if (filterSection) result = result.filter(q => q.section === filterSection);
    if (filterPattern) result = result.filter(q => q.pattern === filterPattern);

    if (sortBy === 'difficulty') {
      const order: Record<string, number> = { Easy: 0, Medium: 1, Hard: 2 };
      result.sort((a, b) => order[a.difficulty] - order[b.difficulty]);
    } else if (sortBy === 'status') {
      const order: Record<string, number> = { 'Not Started': 0, 'In Progress': 1, Done: 2 };
      result.sort((a, b) => order[a.status] - order[b.status]);
    } else {
      result.sort((a, b) => a.id - b.id);
    }

    return result;
  }, [questions, search, filterTopic, filterDifficulty, filterStatus, filterSection, filterPattern, sortBy]);

  const solved = questions.filter(q => q.status === 'Done').length;

  return (
    <motion.div variants={container} initial="hidden" animate="show" className="space-y-6">
      {/* Header */}
      <motion.div variants={item} className="flex items-center gap-3">
        <div
          className="w-12 h-12 rounded-2xl flex items-center justify-center flex-shrink-0"
          style={{
            background: '#BBD5ED',
            boxShadow: '0 4px 12px rgba(187,213,237,0.5), inset 0 1px 2px rgba(255,255,255,0.7)',
          }}
        >
          <Code2 size={24} color="#302E35" strokeWidth={2} />
        </div>
        <div>
          <h1 className="text-3xl font-bold" style={{ color: '#302E35' }}>All Questions</h1>
          <p className="mt-0.5 text-sm" style={{ color: '#77727D' }}>
            {solved}/{questions.length} completed • {filtered.length} showing
          </p>
        </div>
      </motion.div>

      {/* Filters */}
      <motion.div variants={item}>
        <ClayCard>
          <div className="flex flex-wrap gap-3">
            {/* Search */}
            <div className="relative flex-1 min-w-[200px]">
              <Search size={16} strokeWidth={2} className="absolute left-3.5 top-1/2 -translate-y-1/2" style={{ color: '#77727D' }} />
              <input
                type="text"
                placeholder="Search by problem, topic, or key pattern..."
                value={search}
                onChange={e => setSearch(e.target.value)}
                className="w-full pl-10 pr-4 py-2.5 rounded-2xl text-sm outline-none"
                style={{
                  background: '#F8F5EF',
                  color: '#302E35',
                  boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
                }}
              />
            </div>

            {/* Topic */}
            <select
              value={filterTopic}
              onChange={e => { setFilterTopic(e.target.value); setFilterSection(''); }}
              className="px-3.5 py-2.5 rounded-2xl text-sm outline-none appearance-none cursor-pointer"
              style={{
                background: '#F8F5EF',
                color: '#302E35',
                boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
              }}
            >
              <option value="">All Topics</option>
              {topics.map(t => <option key={t} value={t}>{t}</option>)}
            </select>

            {/* Section */}
            <select
              value={filterSection}
              onChange={e => setFilterSection(e.target.value)}
              className="px-3.5 py-2.5 rounded-2xl text-sm outline-none appearance-none cursor-pointer"
              style={{
                background: '#F8F5EF',
                color: '#302E35',
                boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
              }}
            >
              <option value="">All Sections</option>
              {sections.map(s => <option key={s} value={s}>{s}</option>)}
            </select>

            {/* Difficulty */}
            <select
              value={filterDifficulty}
              onChange={e => setFilterDifficulty(e.target.value)}
              className="px-3.5 py-2.5 rounded-2xl text-sm outline-none appearance-none cursor-pointer"
              style={{
                background: '#F8F5EF',
                color: '#302E35',
                boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
              }}
            >
              <option value="">All Difficulties</option>
              <option value="Easy">Easy</option>
              <option value="Medium">Medium</option>
              <option value="Hard">Hard</option>
            </select>

            {/* Status */}
            <select
              value={filterStatus}
              onChange={e => setFilterStatus(e.target.value)}
              className="px-3.5 py-2.5 rounded-2xl text-sm outline-none appearance-none cursor-pointer"
              style={{
                background: '#F8F5EF',
                color: '#302E35',
                boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
              }}
            >
              <option value="">All Statuses</option>
              <option value="Not Started">Not Started</option>
              <option value="In Progress">In Progress</option>
              <option value="Done">Done</option>
            </select>

            {/* Pattern */}
            <select
              value={filterPattern}
              onChange={e => setFilterPattern(e.target.value)}
              className="px-3.5 py-2.5 rounded-2xl text-sm outline-none appearance-none cursor-pointer"
              style={{
                background: '#F8F5EF',
                color: '#302E35',
                boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
              }}
            >
              <option value="">All Patterns</option>
              {patternsList.map(p => <option key={p} value={p}>{p}</option>)}
            </select>

            {/* Sort */}
            <select
              value={sortBy}
              onChange={e => setSortBy(e.target.value as any)}
              className="px-3.5 py-2.5 rounded-2xl text-sm outline-none appearance-none cursor-pointer"
              style={{
                background: '#F8F5EF',
                color: '#302E35',
                boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
              }}
            >
              <option value="id">Sort by #</option>
              <option value="difficulty">Sort by Difficulty</option>
              <option value="status">Sort by Status</option>
            </select>
          </div>
        </ClayCard>
      </motion.div>

      {/* Questions List */}
      <motion.div variants={item} className="space-y-2">
        {filtered.map(q => (
          <motion.div key={q.id} layout variants={item}>
            <ClayCard
              hoverable
              className="!p-3.5"
              onClick={() => { setSelectedQ(q); setEditNotes(q.notes); }}
            >
              <div className="flex items-center gap-3 flex-wrap">
                <span className="text-xs font-mono font-bold w-8 text-center" style={{ color: '#77727D' }}>
                  #{q.id}
                </span>
                <div className="flex-1 min-w-0">
                  <span className="text-sm font-medium block truncate" style={{ color: '#302E35' }}>
                    {q.problem}
                  </span>
                  <span className="text-xs" style={{ color: '#77727D' }}>
                    {q.topic} • {q.section}
                  </span>
                </div>
                <div className="flex items-center gap-2 flex-shrink-0">
                  <DifficultyBadge difficulty={q.difficulty} />
                  <StatusBadge status={q.status} />
                  {q.pattern && (
                    <ClayBadge color="#D1C5F4" className="hidden md:inline-flex">
                      {q.pattern}
                    </ClayBadge>
                  )}
                  {q.markedForRevision && (
                    <ClayBadge color="#BBD5ED">
                      <RefreshCw size={11} strokeWidth={2} className="inline mr-1" /> Rev
                    </ClayBadge>
                  )}
                  {q.markedForReattempt && (
                    <ClayBadge color="#F2B8A8">
                      <RotateCcw size={11} strokeWidth={2} className="inline mr-1" /> Retry
                    </ClayBadge>
                  )}
                  {/* Quick status */}
                  <select
                    value={q.status}
                    onClick={e => e.stopPropagation()}
                    onChange={e => {
                      e.stopPropagation();
                      updateQuestionStatus(q.id, e.target.value as QuestionStatus);
                    }}
                    className="px-2.5 py-1 rounded-xl text-xs outline-none cursor-pointer"
                    style={{
                      background: '#F8F5EF',
                      boxShadow: 'inset 0 1px 3px rgba(0,0,0,0.06)',
                    }}
                  >
                    <option value="Not Started">Not Started</option>
                    <option value="In Progress">In Progress</option>
                    <option value="Done">Done</option>
                  </select>
                  {q.link && (
                    <a
                      href={q.link}
                      target="_blank"
                      rel="noopener noreferrer"
                      onClick={e => e.stopPropagation()}
                      className="p-1.5 rounded-xl hover:bg-black/5 text-[#77727D] hover:text-[#302E35] transition-colors"
                      title="Open on LeetCode"
                    >
                      <ExternalLink size={14} strokeWidth={2} />
                    </a>
                  )}
                </div>
              </div>
            </ClayCard>
          </motion.div>
        ))}
      </motion.div>

      {/* Question Detail Modal */}
      <AnimatePresence>
        {selectedQ && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 z-50 flex items-center justify-center p-4"
            style={{ background: 'rgba(0,0,0,0.35)' }}
            onClick={() => setSelectedQ(null)}
          >
            <motion.div
              initial={{ scale: 0.9, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.9, opacity: 0 }}
              className="w-full max-w-lg max-h-[85vh] overflow-y-auto rounded-3xl p-6 sm:p-7"
              style={{
                background: '#fff',
                boxShadow: '0 20px 60px rgba(0,0,0,0.18)',
              }}
              onClick={e => e.stopPropagation()}
            >
              <div className="flex justify-between items-start mb-4">
                <div>
                  <h2 className="text-lg font-bold" style={{ color: '#302E35' }}>
                    #{selectedQ.id} {selectedQ.problem}
                  </h2>
                  <p className="text-xs mt-0.5" style={{ color: '#77727D' }}>
                    {selectedQ.topic} → {selectedQ.section}
                  </p>
                </div>
                <button onClick={() => setSelectedQ(null)} className="p-1.5 rounded-xl hover:bg-black/5 cursor-pointer text-[#77727D]">
                  <X size={18} strokeWidth={2} />
                </button>
              </div>

              <div className="flex flex-wrap gap-2 mb-4">
                <DifficultyBadge difficulty={selectedQ.difficulty} />
                <StatusBadge status={selectedQ.status} />
                {selectedQ.pattern && (
                  <ClayBadge color="#D1C5F4">Pattern: {selectedQ.pattern}</ClayBadge>
                )}
              </div>

              <div className="space-y-3.5">
                <div>
                  <label className="text-xs font-semibold mb-1 block" style={{ color: '#77727D' }}>Key Idea / Pattern</label>
                  <p className="text-sm p-3 rounded-2xl" style={{ background: '#F8F5EF', color: '#302E35' }}>
                    {selectedQ.keyIdea || '—'}
                  </p>
                </div>

                {selectedQ.link && (
                  <a
                    href={selectedQ.link}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="flex items-center justify-between p-3 rounded-2xl text-sm font-semibold transition-transform hover:scale-[1.01]"
                    style={{ background: '#D1C5F4', color: '#302E35' }}
                  >
                    <span className="flex items-center gap-2">
                      <Code2 size={16} strokeWidth={2} /> Open Problem on LeetCode
                    </span>
                    <ExternalLink size={14} strokeWidth={2} />
                  </a>
                )}

                <div>
                  <label className="text-xs font-semibold mb-1 block" style={{ color: '#77727D' }}>Status</label>
                  <select
                    value={selectedQ.status}
                    onChange={e => {
                      updateQuestionStatus(selectedQ.id, e.target.value as QuestionStatus);
                      setSelectedQ({ ...selectedQ, status: e.target.value as QuestionStatus });
                    }}
                    className="w-full px-3 py-2.5 rounded-2xl text-sm outline-none cursor-pointer"
                    style={{ background: '#F8F5EF', boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)' }}
                  >
                    <option value="Not Started">Not Started</option>
                    <option value="In Progress">In Progress</option>
                    <option value="Done">Done</option>
                  </select>
                </div>

                <div>
                  <label className="text-xs font-semibold mb-1 block" style={{ color: '#77727D' }}>Personal Notes & Solution Approach</label>
                  <textarea
                    value={editNotes}
                    onChange={e => setEditNotes(e.target.value)}
                    rows={3}
                    className="w-full px-3.5 py-2.5 rounded-2xl text-sm outline-none resize-none"
                    style={{ background: '#F8F5EF', boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)', color: '#302E35' }}
                    placeholder="Write your edge-case thoughts, runtime complexity, or mistake patterns here..."
                  />
                  <div className="mt-1.5 flex justify-end">
                    <ClayButton
                      size="sm"
                      color="#B9D8C5"
                      onClick={() => {
                        updateNotes(selectedQ.id, editNotes);
                        setSelectedQ({ ...selectedQ, notes: editNotes });
                      }}
                    >
                      <CircleCheck size={13} strokeWidth={2} /> Save Notes
                    </ClayButton>
                  </div>
                </div>

                {selectedQ.dateSolved && (
                  <div>
                    <label className="text-xs font-semibold mb-1 block" style={{ color: '#77727D' }}>Date Solved</label>
                    <p className="text-xs font-medium" style={{ color: '#302E35' }}>{selectedQ.dateSolved}</p>
                  </div>
                )}

                <div className="flex gap-2 pt-2">
                  <ClayButton
                    size="sm"
                    color={selectedQ.markedForRevision ? '#BBD5ED' : '#F8F5EF'}
                    onClick={() => {
                      toggleRevision(selectedQ.id);
                      setSelectedQ({ ...selectedQ, markedForRevision: !selectedQ.markedForRevision });
                    }}
                  >
                    <RefreshCw size={13} strokeWidth={2} />
                    {selectedQ.markedForRevision ? 'Remove Revision' : 'Add to Revision'}
                  </ClayButton>
                  <ClayButton
                    size="sm"
                    color={selectedQ.markedForReattempt ? '#F2B8A8' : '#F8F5EF'}
                    onClick={() => {
                      toggleReattempt(selectedQ.id);
                      setSelectedQ({ ...selectedQ, markedForReattempt: !selectedQ.markedForReattempt });
                    }}
                  >
                    <RotateCcw size={13} strokeWidth={2} />
                    {selectedQ.markedForReattempt ? 'Unmark Retry' : 'Mark for Retry'}
                  </ClayButton>
                </div>
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </motion.div>
  );
}
