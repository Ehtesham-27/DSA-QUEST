import { useState, useMemo } from 'react';
import { motion } from 'framer-motion';
import { Plus, X, RefreshCw, AlertTriangle, AlertCircle, CircleCheck, Trash2, ExternalLink } from 'lucide-react';
import { ClayCard, ClayButton, ClayBadge, DifficultyBadge, ClayIconBox } from '../components/ui/ClayComponents';
import { useApp } from '../hooks/useAppState';
import { revisionApi } from '../services/api/revisionApi';
import type { RevisionRecord, RevisionStatus } from '../types';

const container = { hidden: {}, show: { transition: { staggerChildren: 0.05 } } };
const item = { hidden: { opacity: 0, y: 15 }, show: { opacity: 1, y: 0 } };

export default function Revision() {
  const { state, dispatch, addRevisionRecord, completeRevisionRecord, deleteRevisionRecord } = useApp();
  const { questions, revisions } = state;
  const [filterTopic, setFilterTopic] = useState('');
  const [filterStatus, setFilterStatus] = useState('');
  const [showAddModal, setShowAddModal] = useState(false);
  const [selectedQuestionId, setSelectedQuestionId] = useState<number | null>(null);
  const [scheduledDate, setScheduledDate] = useState('');
  const [editingRevision, setEditingRevision] = useState<RevisionRecord | null>(null);

  const topics = useMemo(() => [...new Set(questions.map(q => q.topic))], [questions]);

  const filtered = useMemo(() => {
    let result = [...revisions];
    if (filterTopic) {
      const topicQids = questions.filter(q => q.topic === filterTopic).map(q => q.id);
      result = result.filter(r => topicQids.includes(r.questionId));
    }
    if (filterStatus) result = result.filter(r => r.status === filterStatus);
    return result.sort((a, b) => {
      if (a.status === 'Completed' && b.status !== 'Completed') return 1;
      if (a.status !== 'Completed' && b.status === 'Completed') return -1;
      return new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime();
    });
  }, [revisions, filterTopic, filterStatus, questions]);

  const overdue = revisions.filter(r =>
    r.status === 'Scheduled' && r.scheduledDate && new Date(r.scheduledDate) < new Date()
  );

  const upcoming = revisions.filter(r =>
    r.status === 'Scheduled' && r.scheduledDate && new Date(r.scheduledDate) >= new Date()
  );

  const weakTopics = useMemo(() => {
    const topicMistakes = new Map<string, number>();
    revisions.forEach(r => {
      const q = questions.find(q => q.id === r.questionId);
      if (q && r.mistakes) {
        topicMistakes.set(q.topic, (topicMistakes.get(q.topic) || 0) + 1);
      }
    });
    return Array.from(topicMistakes.entries())
      .sort((a, b) => b[1] - a[1])
      .slice(0, 5);
  }, [revisions, questions]);

  async function addRevision() {
    if (!selectedQuestionId) return;
    try {
      await addRevisionRecord(
        selectedQuestionId,
        scheduledDate || new Date().toISOString().split('T')[0],
        '',
        ''
      );
      setShowAddModal(false);
      setSelectedQuestionId(null);
      setScheduledDate('');
    } catch (err: any) {
      alert(err.message || 'Failed to add revision');
    }
  }

  async function updateRevisionStatus(rev: RevisionRecord, status: RevisionStatus) {
    if (status === 'Completed') {
      try {
        await completeRevisionRecord(rev.id);
      } catch (err: any) {
        alert(err.message || 'Failed to complete revision');
      }
    } else {
      dispatch({
        type: 'UPDATE_REVISION',
        payload: {
          ...rev,
          status,
        },
      });
    }
  }

  async function saveEditingRevision() {
    if (!editingRevision) return;
    try {
      await revisionApi.updateRevision(editingRevision.id, {
        mistakes: editingRevision.mistakes,
        correctApproach: editingRevision.correctApproach,
        scheduledDate: editingRevision.scheduledDate || undefined,
      });
      dispatch({ type: 'UPDATE_REVISION', payload: editingRevision });
      setEditingRevision(null);
    } catch (err: any) {
      alert(err.message || 'Failed to update revision');
    }
  }

  async function handleDeleteRevision(id: string) {
    if (!confirm('Are you sure you want to delete this revision record?')) return;
    try {
      await deleteRevisionRecord(id);
    } catch (err: any) {
      alert(err.message || 'Failed to delete revision');
    }
  }

  return (
    <motion.div variants={container} initial="hidden" animate="show" className="space-y-6">
      <motion.div variants={item} className="flex justify-between items-start">
        <div className="flex items-center gap-3">
          <ClayIconBox icon={RefreshCw} color="#D1C5F4" size={24} boxSize="w-12 h-12" />
          <div>
            <h1 className="text-3xl font-bold" style={{ color: '#302E35' }}>Revision Room</h1>
            <p className="mt-1" style={{ color: '#77727D' }}>
              {revisions.length} revisions • {overdue.length} overdue
            </p>
          </div>
        </div>
        <ClayButton color="#D1C5F4" onClick={() => setShowAddModal(true)}>
          <Plus size={14} className="inline mr-1" /> Add Revision
        </ClayButton>
      </motion.div>

      {/* Summary cards */}
      <motion.div variants={item} className="grid grid-cols-2 md:grid-cols-4 gap-4">
        {[
          { label: 'To Revise', value: revisions.filter(r => r.status === 'To Revise').length, color: '#F4D99D' },
          { label: 'Scheduled', value: upcoming.length, color: '#BBD5ED' },
          { label: 'Overdue', value: overdue.length, color: '#E58D8D' },
          { label: 'Completed', value: revisions.filter(r => r.status === 'Completed').length, color: '#B9D8C5' },
        ].map(s => (
          <ClayCard key={s.label} color={s.color} className="text-center">
            <div className="text-2xl font-bold" style={{ color: '#302E35' }}>{s.value}</div>
            <div className="text-xs" style={{ color: '#302E35', opacity: 0.7 }}>{s.label}</div>
          </ClayCard>
        ))}
      </motion.div>

      {/* Weak topics */}
      {weakTopics.length > 0 && (
        <motion.div variants={item}>
          <ClayCard color="#F2B8A8">
            <h3 className="font-semibold mb-2 flex items-center gap-2" style={{ color: '#302E35' }}>
              <AlertTriangle size={18} /> Weak Topics (Most Mistakes)
            </h3>
            <div className="flex flex-wrap gap-2">
              {weakTopics.map(([topic, count]) => (
                <ClayBadge key={topic} color="#fff">{topic}: {count} mistakes</ClayBadge>
              ))}
            </div>
          </ClayCard>
        </motion.div>
      )}

      {/* Filters */}
      <motion.div variants={item} className="flex gap-3 flex-wrap">
        <select
          value={filterTopic}
          onChange={e => setFilterTopic(e.target.value)}
          className="px-3 py-2 rounded-2xl text-sm outline-none cursor-pointer"
          style={{ background: '#fff', boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)' }}
        >
          <option value="">All Topics</option>
          {topics.map(t => <option key={t} value={t}>{t}</option>)}
        </select>
        <select
          value={filterStatus}
          onChange={e => setFilterStatus(e.target.value)}
          className="px-3 py-2 rounded-2xl text-sm outline-none cursor-pointer"
          style={{ background: '#fff', boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)' }}
        >
          <option value="">All Statuses</option>
          <option value="To Revise">To Revise</option>
          <option value="Scheduled">Scheduled</option>
          <option value="Completed">Completed</option>
        </select>
      </motion.div>

      {/* Revision list */}
      {filtered.length === 0 ? (
        <ClayCard className="text-center">
          <p style={{ color: '#77727D' }}>No revisions yet. Mark questions for revision from the Questions page.</p>
        </ClayCard>
      ) : (
        <div className="space-y-3">
          {filtered.map(rev => {
            const q = questions.find(q => q.id === rev.questionId);
            if (!q) return null;
            const statusColors: Record<string, string> = {
              'To Revise': '#F4D99D',
              Scheduled: '#BBD5ED',
              Completed: '#B9D8C5',
            };
            return (
              <motion.div key={rev.id} variants={item}>
                <ClayCard className="!p-4">
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex-1">
                      <div className="flex items-center gap-2 mb-1">
                        <span className="text-sm font-semibold" style={{ color: '#302E35' }}>
                          #{q.id} {q.problem}
                        </span>
                        <DifficultyBadge difficulty={q.difficulty} />
                        <ClayBadge color={statusColors[rev.status]}>{rev.status}</ClayBadge>
                        {q.link && (
                          <a
                            href={q.link}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="p-1 rounded-lg hover:bg-black/5 text-[#77727D] hover:text-[#302E35] transition-colors inline-flex items-center"
                            title="Open on LeetCode"
                          >
                            <ExternalLink size={13} strokeWidth={2} />
                          </a>
                        )}
                      </div>
                      <p className="text-xs" style={{ color: '#77727D' }}>
                        {q.topic} • Attempts: {rev.attemptCount}
                        {rev.scheduledDate && ` • Scheduled: ${new Date(rev.scheduledDate).toLocaleDateString()}`}
                      </p>

                      {/* Edit mistakes/approach */}
                      {editingRevision?.id === rev.id ? (
                        <div className="mt-2 space-y-2">
                          <textarea
                            value={editingRevision.mistakes}
                            onChange={e => setEditingRevision({ ...editingRevision, mistakes: e.target.value })}
                            placeholder="What mistakes did you make?"
                            rows={2}
                            className="w-full px-3 py-2 rounded-xl text-xs outline-none resize-none"
                            style={{ background: '#F8F5EF', boxShadow: 'inset 0 1px 3px rgba(0,0,0,0.06)' }}
                          />
                          <textarea
                            value={editingRevision.correctApproach}
                            onChange={e => setEditingRevision({ ...editingRevision, correctApproach: e.target.value })}
                            placeholder="Correct approach"
                            rows={2}
                            className="w-full px-3 py-2 rounded-xl text-xs outline-none resize-none"
                            style={{ background: '#F8F5EF', boxShadow: 'inset 0 1px 3px rgba(0,0,0,0.06)' }}
                          />
                          <div className="flex gap-2">
                            <ClayButton size="sm" color="#B9D8C5" onClick={saveEditingRevision}>Save</ClayButton>
                            <ClayButton size="sm" color="#E8E5DF" onClick={() => setEditingRevision(null)}>Cancel</ClayButton>
                          </div>
                        </div>
                      ) : (
                        <>
                          {rev.mistakes && (
                            <div className="flex items-center gap-1.5 text-xs mt-1" style={{ color: '#E58D8D' }}>
                              <AlertCircle size={14} className="flex-shrink-0" />
                              <span>{rev.mistakes}</span>
                            </div>
                          )}
                          {rev.correctApproach && (
                            <div className="flex items-center gap-1.5 text-xs mt-1" style={{ color: '#69B990' }}>
                              <CircleCheck size={14} className="flex-shrink-0" />
                              <span>{rev.correctApproach}</span>
                            </div>
                          )}
                        </>
                      )}
                    </div>

                    <div className="flex flex-col gap-1">
                      {rev.status !== 'Completed' && (
                        <ClayButton size="sm" color="#69B990" textColor="#fff" onClick={() => updateRevisionStatus(rev, 'Completed')}>
                          Done
                        </ClayButton>
                      )}
                      <ClayButton size="sm" color="#F8F5EF" onClick={() => setEditingRevision({ ...rev })}>
                        Edit
                      </ClayButton>
                      <button
                        onClick={() => handleDeleteRevision(rev.id)}
                        className="p-1 rounded-xl text-[#77727D] hover:text-[#E58D8D] hover:bg-black/5 transition-colors self-center cursor-pointer mt-1"
                        title="Delete revision"
                      >
                        <Trash2 size={13} />
                      </button>
                    </div>
                  </div>
                </ClayCard>
              </motion.div>
            );
          })}
        </div>
      )}

      {/* Add Revision Modal */}
      {showAddModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          style={{ background: 'rgba(0,0,0,0.3)' }}
          onClick={() => setShowAddModal(false)}
        >
          <div
            className="w-full max-w-md rounded-3xl p-6"
            style={{ background: '#fff', boxShadow: '0 20px 60px rgba(0,0,0,0.15)' }}
            onClick={e => e.stopPropagation()}
          >
            <div className="flex justify-between mb-4">
              <h3 className="font-bold" style={{ color: '#302E35' }}>Add Revision</h3>
              <button onClick={() => setShowAddModal(false)} className="cursor-pointer"><X size={20} /></button>
            </div>

            <select
              value={selectedQuestionId || ''}
              onChange={e => setSelectedQuestionId(Number(e.target.value))}
              className="w-full px-3 py-2.5 rounded-2xl text-sm outline-none mb-3 cursor-pointer"
              style={{ background: '#F8F5EF', boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)' }}
            >
              <option value="">Select a question...</option>
              {questions.map(q => (
                <option key={q.id} value={q.id}>#{q.id} {q.problem}</option>
              ))}
            </select>

            <input
              type="date"
              value={scheduledDate}
              onChange={e => setScheduledDate(e.target.value)}
              className="w-full px-3 py-2.5 rounded-2xl text-sm outline-none mb-4"
              style={{ background: '#F8F5EF', boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)' }}
            />

            <ClayButton color="#D1C5F4" className="w-full" onClick={addRevision} disabled={!selectedQuestionId}>
              Add Revision
            </ClayButton>
          </div>
        </div>
      )}
    </motion.div>
  );
}
