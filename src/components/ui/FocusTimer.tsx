import { useState, useEffect } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { Timer, Play, CheckCircle2, X, Flame } from 'lucide-react';
import { ClayButton } from './ClayComponents';
import { focusApi } from '../../services/api/focusApi';
import type { FocusSessionResponse, FocusSummaryResponse } from '../../services/api/types';
import { useApp } from '../../hooks/useAppState';

export default function FocusTimer() {
  const { state } = useApp();
  const [activeSession, setActiveSession] = useState<FocusSessionResponse | null>(null);
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  const [isOpen, setIsOpen] = useState(false);
  const [summary, setSummary] = useState<FocusSummaryResponse | null>(null);
  const [selectedQuestionId, setSelectedQuestionId] = useState<number | undefined>(undefined);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [sessionCompletedMsg, setSessionCompletedMsg] = useState<string | null>(null);

  // Check for active session on boot and poll summary
  useEffect(() => {
    focusApi.getActiveSession()
      .then(sess => {
        if (sess) {
          setActiveSession(sess);
          const startMs = new Date(sess.startedAt).getTime();
          const nowMs = Date.now();
          setElapsedSeconds(Math.max(0, Math.floor((nowMs - startMs) / 1000)));
        }
      })
      .catch(() => null);

    focusApi.getSummary()
      .then(setSummary)
      .catch(() => null);
  }, []);

  // Tick timer every second when active session is running
  useEffect(() => {
    if (!activeSession) return;
    const interval = setInterval(() => {
      const startMs = new Date(activeSession.startedAt).getTime();
      const nowMs = Date.now();
      setElapsedSeconds(Math.max(0, Math.floor((nowMs - startMs) / 1000)));
    }, 1000);
    return () => clearInterval(interval);
  }, [activeSession]);

  async function handleStartSession() {
    setIsSubmitting(true);
    try {
      const sess = await focusApi.startSession({
        questionId: selectedQuestionId,
        sessionType: 'solve',
      });
      setActiveSession(sess);
      setElapsedSeconds(0);
      setIsOpen(false);
    } catch (err: any) {
      alert(err.message || 'Failed to start focus session.');
    } finally {
      setIsSubmitting(false);
    }
  }

  async function handleFinishSession() {
    if (!activeSession) return;
    setIsSubmitting(true);
    try {
      const finished = await focusApi.finishSession(activeSession.id);
      const mins = Math.floor(finished.durationSeconds / 60);
      const secs = finished.durationSeconds % 60;
      setSessionCompletedMsg(`Great job! Completed focus session: ${mins}m ${secs}s.`);
      setActiveSession(null);
      setElapsedSeconds(0);
      // Refresh summary
      focusApi.getSummary().then(setSummary).catch(() => null);
      setTimeout(() => setSessionCompletedMsg(null), 4000);
    } catch (err: any) {
      alert(err.message || 'Failed to finish focus session.');
    } finally {
      setIsSubmitting(false);
    }
  }

  const formatTime = (secs: number) => {
    const m = Math.floor(secs / 60);
    const s = secs % 60;
    return `${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`;
  };

  return (
    <>
      {/* Floating or Docked Focus Bar Indicator */}
      <div className="fixed bottom-6 right-6 z-40 flex flex-col items-end gap-2">
        {sessionCompletedMsg && (
          <motion.div
            initial={{ opacity: 0, y: 10 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0 }}
            className="p-3.5 rounded-2xl text-xs font-bold text-[#302E35] flex items-center gap-2"
            style={{
              background: '#B9D8C5',
              boxShadow: '0 8px 24px rgba(0,0,0,0.12)',
            }}
          >
            <CheckCircle2 size={16} color="#302E35" />
            {sessionCompletedMsg}
          </motion.div>
        )}

        {activeSession ? (
          <motion.div
            initial={{ scale: 0.9, opacity: 0 }}
            animate={{ scale: 1, opacity: 1 }}
            className="flex items-center gap-3 p-3.5 px-4 rounded-3xl"
            style={{
              background: '#FFFFFF',
              boxShadow: '0 10px 30px rgba(209,197,244,0.45), 0 2px 6px rgba(0,0,0,0.06)',
              border: '2px solid #D1C5F4',
            }}
          >
            <div className="w-8 h-8 rounded-xl bg-[#D1C5F4] flex items-center justify-center animate-pulse">
              <Flame size={16} color="#302E35" />
            </div>
            <div>
              <div className="text-[10px] uppercase font-black tracking-wider text-[#77727D]">
                Focus Session Active
              </div>
              <div className="text-base font-black font-mono text-[#302E35]">
                {formatTime(elapsedSeconds)}
              </div>
            </div>
            <ClayButton
              size="sm"
              color="#B9D8C5"
              onClick={handleFinishSession}
              disabled={isSubmitting}
            >
              <CheckCircle2 size={14} className="inline mr-1" />
              Finish
            </ClayButton>
          </motion.div>
        ) : (
          <motion.button
            whileHover={{ scale: 1.05 }}
            whileTap={{ scale: 0.95 }}
            onClick={() => setIsOpen(true)}
            className="flex items-center gap-2 px-4 py-3 rounded-2xl cursor-pointer text-xs font-bold"
            style={{
              background: '#FFFFFF',
              boxShadow: '0 8px 20px rgba(0,0,0,0.08), inset 0 2px 4px rgba(255,255,255,0.9)',
              color: '#302E35',
              border: '1px solid rgba(0,0,0,0.06)',
            }}
          >
            <Timer size={16} color="#77727D" />
            Focus Timer
            {summary && summary.completedSessions > 0 && (
              <span className="ml-1 px-1.5 py-0.5 rounded-full text-[10px] bg-[#D1C5F4] font-black">
                {summary.completedSessions}
              </span>
            )}
          </motion.button>
        )}
      </div>

      {/* Focus Timer Launch Modal */}
      <AnimatePresence>
        {isOpen && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 z-50 flex items-center justify-center p-4"
            style={{ background: 'rgba(0,0,0,0.35)' }}
            onClick={() => setIsOpen(false)}
          >
            <motion.div
              initial={{ scale: 0.9, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.9, opacity: 0 }}
              className="w-full max-w-md rounded-3xl p-6 sm:p-7"
              style={{
                background: '#FFFFFF',
                boxShadow: '0 20px 60px rgba(0,0,0,0.18)',
              }}
              onClick={e => e.stopPropagation()}
            >
              <div className="flex justify-between items-start mb-4">
                <div className="flex items-center gap-2.5">
                  <div className="w-10 h-10 rounded-2xl bg-[#D1C5F4] flex items-center justify-center">
                    <Timer size={20} color="#302E35" />
                  </div>
                  <div>
                    <h2 className="text-lg font-bold text-[#302E35]">Start Focus Session</h2>
                    <p className="text-xs text-[#77727D]">Deep work interval synced with QuestDSA</p>
                  </div>
                </div>
                <button
                  onClick={() => setIsOpen(false)}
                  className="p-1.5 rounded-xl hover:bg-black/5 cursor-pointer text-[#77727D]"
                >
                  <X size={18} />
                </button>
              </div>

              {summary && (
                <div className="grid grid-cols-2 gap-3 mb-5 p-3.5 rounded-2xl bg-[#F8F5EF]">
                  <div>
                    <div className="text-[11px] font-semibold text-[#77727D]">Completed Sessions</div>
                    <div className="text-lg font-black text-[#302E35]">{summary.completedSessions}</div>
                  </div>
                  <div>
                    <div className="text-[11px] font-semibold text-[#77727D]">Total Focus Time</div>
                    <div className="text-lg font-black text-[#302E35]">
                      {Math.round(summary.totalFocusSeconds / 60)} mins
                    </div>
                  </div>
                </div>
              )}

              <div className="space-y-4">
                <div>
                  <label className="text-xs font-semibold text-[#77727D] mb-1.5 block">
                    Target Question (Optional)
                  </label>
                  <select
                    value={selectedQuestionId || ''}
                    onChange={e => setSelectedQuestionId(e.target.value ? Number(e.target.value) : undefined)}
                    className="w-full px-3.5 py-2.5 rounded-2xl text-sm outline-none bg-[#F8F5EF]"
                    style={{ boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)' }}
                  >
                    <option value="">General Problem Solving</option>
                    {state.questions.slice(0, 50).map(q => (
                      <option key={q.id} value={q.id}>
                        #{q.id} {q.problem} ({q.difficulty})
                      </option>
                    ))}
                  </select>
                </div>

                <div className="flex gap-2 pt-2 justify-end">
                  <ClayButton
                    color="#F2F0EA"
                    onClick={() => setIsOpen(false)}
                  >
                    Cancel
                  </ClayButton>
                  <ClayButton
                    color="#D1C5F4"
                    onClick={handleStartSession}
                    disabled={isSubmitting}
                  >
                    <Play size={14} className="inline mr-1" />
                    Start Focusing
                  </ClayButton>
                </div>
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </>
  );
}
