import { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { motion, AnimatePresence } from 'framer-motion';
import {
  Swords, Shield, Trophy, Clock, CheckCircle2, XCircle, AlertCircle,
  Play, RotateCcw, ArrowLeft, Flag, Code2,
  ListOrdered, History, Terminal
} from 'lucide-react';
import { ClayCard, ClayButton, UserAvatarIcon } from '../components/ui/ClayComponents';
import { useAuth } from '../hooks/useAuth';
import { battleApi } from '../services/api/battleApi';
import type {
  BattleResponse,
  BattleSubmissionResponse,
  BattleParticipantDto,
} from '../services/api/types';

export default function BattleWorkspace() {
  const { id } = useParams<{ id: string }>();
  const battleId = Number(id);
  const navigate = useNavigate();
  const { user } = useAuth();

  // Battle State
  const [battle, setBattle] = useState<BattleResponse | null>(null);
  const [submissions, setSubmissions] = useState<BattleSubmissionResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  // Editor State
  const [code, setCode] = useState('');
  const [activeTab, setActiveTab] = useState<'problem' | 'testcases' | 'submissions'>('problem');
  const [submitting, setSubmitting] = useState(false);
  const [latestSubmission, setLatestSubmission] = useState<BattleSubmissionResponse | null>(null);

  // Timer State
  const [remainingSeconds, setRemainingSeconds] = useState(0);

  // Modal State
  const [showForfeitModal, setShowForfeitModal] = useState(false);
  const [showResultModal, setShowResultModal] = useState(false);

  // Initial Data Fetch
  const fetchBattleData = useCallback(async () => {
    if (!battleId) return;
    try {
      const [battleRes, subsRes] = await Promise.all([
        battleApi.getBattle(battleId),
        battleApi.getSubmissions(battleId).catch(() => []),
      ]);

      setBattle(battleRes);
      setSubmissions(subsRes || []);

      if (battleRes.remainingSeconds > 0) {
        setRemainingSeconds(battleRes.remainingSeconds);
      }

      // If code is empty and problem has starter code, initialize it
      setCode(prev => {
        if (!prev && battleRes.problem?.starterCode) {
          return battleRes.problem.starterCode;
        }
        return prev;
      });

      if (battleRes.status === 'COMPLETED') {
        setShowResultModal(true);
      }
    } catch (err: any) {
      setErrorMsg(err.message || 'Failed to load battle');
    } finally {
      setLoading(false);
    }
  }, [battleId]);

  useEffect(() => {
    fetchBattleData();
  }, [fetchBattleData]);

  // Polling for battle state, opponent updates, and timer
  useEffect(() => {
    if (!battleId) return;

    const interval = setInterval(async () => {
      try {
        const battleRes = await battleApi.getBattle(battleId);
        setBattle(battleRes);
        setRemainingSeconds(battleRes.remainingSeconds);

        if (battleRes.status === 'COMPLETED') {
          setShowResultModal(true);
        }
      } catch (err) {
        // Ignore polling errors
      }
    }, 2000);

    return () => clearInterval(interval);
  }, [battleId]);

  // Client Timer countdown tick
  useEffect(() => {
    if (remainingSeconds <= 0) return;
    const timer = setInterval(() => {
      setRemainingSeconds(prev => Math.max(0, prev - 1));
    }, 1000);
    return () => clearInterval(timer);
  }, [remainingSeconds]);

  // Current user participant info
  const myParticipant: BattleParticipantDto | undefined = battle?.participants?.find(
    p => p.username === user?.username || p.userId === (user as any)?.id
  );

  const opponentParticipant: BattleParticipantDto | undefined = battle?.participants?.find(
    p => p.username !== user?.username && p.userId !== (user as any)?.id
  );

  // Handlers
  const handleReady = async () => {
    try {
      setErrorMsg(null);
      const updated = await battleApi.markReady(battleId);
      setBattle(updated);
      if (updated.remainingSeconds > 0) {
        setRemainingSeconds(updated.remainingSeconds);
      }
    } catch (err: any) {
      setErrorMsg(err.message || 'Failed to mark ready');
    }
  };

  const handleSubmitCode = async () => {
    if (!code.trim() || submitting || !battle) return;

    try {
      setSubmitting(true);
      setErrorMsg(null);
      const res = await battleApi.submitCode(battleId, {
        language: battle.language,
        sourceCode: code,
      });

      setLatestSubmission(res);
      setSubmissions(prev => [res, ...prev]);

      // Refresh battle to get updated scores and check if match completed
      const updatedBattle = await battleApi.getBattle(battleId);
      setBattle(updatedBattle);
      if (updatedBattle.status === 'COMPLETED') {
        setShowResultModal(true);
      }
    } catch (err: any) {
      setErrorMsg(err.message || 'Submission failed');
    } finally {
      setSubmitting(false);
    }
  };

  const handleForfeit = async () => {
    try {
      setShowForfeitModal(false);
      const updated = await battleApi.forfeitBattle(battleId);
      setBattle(updated);
      setShowResultModal(true);
    } catch (err: any) {
      setErrorMsg(err.message || 'Failed to forfeit battle');
    }
  };

  const handleResetCode = () => {
    if (battle?.problem?.starterCode) {
      setCode(battle.problem.starterCode);
    }
  };

  // Format time remaining MM:SS
  const formatTimer = (secs: number) => {
    const mins = Math.floor(secs / 60);
    const s = secs % 60;
    return `${mins}:${s.toString().padStart(2, '0')}`;
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center min-h-[60vh]">
        <div className="w-10 h-10 rounded-full border-3 border-purple-200 border-t-purple-600 animate-spin" />
      </div>
    );
  }

  if (!battle) {
    return (
      <div className="max-w-md mx-auto text-center py-16 space-y-4">
        <AlertCircle className="w-12 h-12 text-red-500 mx-auto" />
        <h2 className="text-xl font-bold text-[#2B2830]">Battle Not Found</h2>
        <p className="text-sm text-[#6B6575]">{errorMsg || 'Could not load battle data.'}</p>
        <ClayButton onClick={() => navigate('/battles')} color="#7E57C2" textColor="#fff" className="text-xs font-bold px-4 py-2">
          Back to Battles
        </ClayButton>
      </div>
    );
  }

  // ===========================================================================
  // PHASE 1: LOBBY (WAITING FOR OPPONENT OR READY)
  // ===========================================================================
  if (battle.status === 'WAITING_FOR_OPPONENT' || battle.status === 'READY') {
    return (
      <div className="max-w-3xl mx-auto space-y-6 py-6">
        <div className="flex items-center gap-3">
          <button
            onClick={() => navigate('/battles')}
            className="p-2 rounded-xl bg-white border border-black/5 hover:bg-black/5 text-[#6B6575]"
          >
            <ArrowLeft className="w-4 h-4" />
          </button>
          <div>
            <h1 className="text-2xl font-black text-[#2B2830]">BATTLE LOBBY</h1>
            <p className="text-xs font-semibold text-[#7E57C2]">
              Match Code: {battle.battleCode.substring(0, 8)} • {battle.mode}
            </p>
          </div>
        </div>

        {errorMsg && (
          <div className="p-4 rounded-2xl bg-red-50 border border-red-200 text-red-700 text-sm font-medium">
            {errorMsg}
          </div>
        )}

        {/* Players Card */}
        <ClayCard className="p-8 space-y-6 text-center">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-6 items-center">
            {/* Player 1 (Creator) */}
            <div className="p-6 rounded-3xl bg-[#FAF8FF] border border-purple-100 flex flex-col items-center space-y-3">
              <div className="w-16 h-16 rounded-2xl bg-purple-200 text-purple-800 flex items-center justify-center shadow-md">
                <UserAvatarIcon avatar={battle.createdBy?.avatar || 'warrior'} size={32} />
              </div>
              <div>
                <div className="font-extrabold text-base text-[#2B2830]">{battle.createdBy?.username}</div>
                <div className="text-xs font-semibold text-purple-700">Challenger</div>
              </div>
              <span
                className={`text-xs font-bold px-3 py-1 rounded-full ${
                  battle.participants?.find(p => p.userId === battle.createdBy.id)?.status === 'READY'
                    ? 'bg-emerald-100 text-emerald-800'
                    : 'bg-amber-100 text-amber-800'
                }`}
              >
                {battle.participants?.find(p => p.userId === battle.createdBy.id)?.status === 'READY'
                  ? '✓ READY'
                  : 'Waiting...'}
              </span>
            </div>

            {/* Player 2 (Opponent) */}
            <div className="p-6 rounded-3xl bg-[#FAF8FF] border border-purple-100 flex flex-col items-center space-y-3">
              <div className="w-16 h-16 rounded-2xl bg-purple-200 text-purple-800 flex items-center justify-center shadow-md">
                <UserAvatarIcon avatar={opponentParticipant?.avatar || 'ninja'} size={32} />
              </div>
              <div>
                <div className="font-extrabold text-base text-[#2B2830]">
                  {opponentParticipant?.username || 'Waiting for Opponent...'}
                </div>
                <div className="text-xs font-semibold text-purple-700">Opponent</div>
              </div>
              <span
                className={`text-xs font-bold px-3 py-1 rounded-full ${
                  opponentParticipant?.status === 'READY'
                    ? 'bg-emerald-100 text-emerald-800'
                    : opponentParticipant
                    ? 'bg-amber-100 text-amber-800'
                    : 'bg-gray-100 text-gray-600'
                }`}
              >
                {opponentParticipant?.status === 'READY'
                  ? '✓ READY'
                  : opponentParticipant
                  ? 'Waiting...'
                  : 'Invited'}
              </span>
            </div>
          </div>

          {/* Match Configuration Preview */}
          <div className="p-4 rounded-2xl bg-white border border-black/5 flex flex-wrap items-center justify-around gap-4 text-xs font-semibold text-[#6B6575]">
            <div>Language: <span className="font-bold text-[#2B2830] uppercase">{battle.language}</span></div>
            <div>Difficulty: <span className="font-bold text-[#2B2830]">{battle.difficulty}</span></div>
            <div>Duration: <span className="font-bold text-[#2B2830]">{Math.round(battle.durationSeconds / 60)} Minutes</span></div>
          </div>

          {/* Action Buttons */}
          <div className="flex flex-col sm:flex-row items-center justify-center gap-3 w-full">
            {myParticipant?.status !== 'READY' ? (
              <ClayButton
                onClick={handleReady}
                color="#7E57C2"
                textColor="#FFFFFF"
                className="text-base font-black px-10 py-3.5 shadow-lg w-full sm:w-auto"
              >
                I AM READY
              </ClayButton>
            ) : (
              <div className="text-sm font-bold text-emerald-700 animate-pulse py-2">
                You are ready! Waiting for opponent to ready up...
              </div>
            )}
            <ClayButton
              onClick={() => navigate('/battles')}
              color="#F3F0FA"
              textColor="#5E4E8C"
              className="text-xs font-bold px-6 py-3 w-full sm:w-auto"
            >
              Back to Arena Hub
            </ClayButton>
          </div>
        </ClayCard>
      </div>
    );
  }

  // ===========================================================================
  // PHASE 2 & 3: IN PROGRESS / COMPLETED WORKSPACE
  // ===========================================================================
  return (
    <div className="h-[calc(100vh-100px)] flex flex-col space-y-3 pb-2">
      {/* Top Bar: Problem Title, Authoritative Timer, Opponent Live Tracker, Forfeit */}
      <div className="flex flex-wrap items-center justify-between gap-3 p-3.5 bg-white rounded-2xl border border-black/5 shadow-sm">
        <div className="flex items-center gap-3">
          <button
            onClick={() => navigate('/battles')}
            className="p-1.5 rounded-xl hover:bg-black/5 text-[#6B6575]"
            title="Leave Workspace"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div>
            <div className="flex items-center gap-2">
              <h1 className="font-black text-base text-[#2B2830]">
                {battle.problem?.title || 'Battle Problem'}
              </h1>
              <span
                className={`text-[10px] font-extrabold px-2 py-0.5 rounded-full ${
                  battle.difficulty === 'EASY'
                    ? 'bg-emerald-100 text-emerald-800'
                    : battle.difficulty === 'MEDIUM'
                    ? 'bg-amber-100 text-amber-800'
                    : 'bg-red-100 text-red-800'
                }`}
              >
                {battle.difficulty}
              </span>
            </div>
            <div className="text-[11px] text-[#6B6575]">
              {battle.problem?.topic} • Language: <span className="font-bold uppercase text-purple-700">{battle.language}</span>
            </div>
          </div>
        </div>

        {/* Center: Authoritative Server Timer */}
        <div className="flex items-center gap-2">
          <div
            className={`flex items-center gap-2 px-4 py-1.5 rounded-2xl font-black text-sm tracking-widest ${
              remainingSeconds < 120
                ? 'bg-red-100 text-red-700 animate-pulse'
                : 'bg-[#FAF8FF] text-[#7E57C2] border border-purple-100'
            }`}
          >
            <Clock className="w-4 h-4" />
            <span>{formatTimer(remainingSeconds)}</span>
          </div>
        </div>

        {/* Right: Opponent Progress & Forfeit */}
        <div className="flex items-center gap-4">
          {opponentParticipant && (
            <div className="flex items-center gap-2 text-xs">
              <div className="w-7 h-7 rounded-xl bg-purple-100 text-purple-800 flex items-center justify-center">
                <UserAvatarIcon avatar={opponentParticipant.avatar} size={14} />
              </div>
              <div className="text-right">
                <div className="font-bold text-[#2B2830] text-[11px]">{opponentParticipant.username}</div>
                <div className="text-[10px] text-purple-700 font-semibold">
                  {opponentParticipant.status === 'SUBMITTED' ? '✓ Solved' : `${opponentParticipant.passedTestCases}/${opponentParticipant.totalTestCases || 6} Tests`}
                </div>
              </div>
            </div>
          )}

          {battle.status === 'IN_PROGRESS' && (
            <button
              onClick={() => setShowForfeitModal(true)}
              className="p-2 rounded-xl text-red-600 hover:bg-red-50 text-xs font-bold transition-colors"
              title="Forfeit Match"
            >
              <Flag className="w-4 h-4" />
            </button>
          )}
        </div>
      </div>

      {/* Main Split Screen */}
      <div className="flex-1 grid grid-cols-1 lg:grid-cols-2 gap-3 min-h-0">
        {/* Left Pane: Problem Description, Test Cases, Submissions */}
        <div className="bg-white rounded-3xl border border-black/5 shadow-sm flex flex-col overflow-hidden">
          {/* Subtabs Header */}
          <div className="flex items-center gap-2 p-2 border-b border-black/5 bg-[#FAF8FF]">
            <button
              onClick={() => setActiveTab('problem')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
                activeTab === 'problem'
                  ? 'bg-[#7E57C2] text-white shadow-sm'
                  : 'text-[#6B6575] hover:bg-black/5'
              }`}
            >
              <Code2 className="w-3.5 h-3.5" />
              <span>Statement</span>
            </button>

            <button
              onClick={() => setActiveTab('testcases')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
                activeTab === 'testcases'
                  ? 'bg-[#7E57C2] text-white shadow-sm'
                  : 'text-[#6B6575] hover:bg-black/5'
              }`}
            >
              <ListOrdered className="w-3.5 h-3.5" />
              <span>Visible Tests ({battle.publicTestCases?.length || 0})</span>
            </button>

            <button
              onClick={() => setActiveTab('submissions')}
              className={`px-3 py-1.5 rounded-xl text-xs font-bold flex items-center gap-1.5 transition-all ${
                activeTab === 'submissions'
                  ? 'bg-[#7E57C2] text-white shadow-sm'
                  : 'text-[#6B6575] hover:bg-black/5'
              }`}
            >
              <History className="w-3.5 h-3.5" />
              <span>History ({submissions.length})</span>
            </button>
          </div>

          {/* Subtab Content */}
          <div className="flex-1 p-5 overflow-y-auto space-y-4 text-sm text-[#302E35]">
            {activeTab === 'problem' && (
              <div className="space-y-4">
                <div>
                  <h3 className="font-extrabold text-sm uppercase text-[#6B6575] mb-1">Description</h3>
                  <div className="whitespace-pre-wrap leading-relaxed text-sm">
                    {battle.problem?.description}
                  </div>
                </div>

                {battle.problem?.constraints && (
                  <div>
                    <h3 className="font-extrabold text-sm uppercase text-[#6B6575] mb-1">Constraints</h3>
                    <pre className="p-3 rounded-2xl bg-gray-50 border border-black/5 text-xs font-mono text-[#302E35] whitespace-pre-wrap">
                      {battle.problem.constraints}
                    </pre>
                  </div>
                )}
              </div>
            )}

            {activeTab === 'testcases' && (
              <div className="space-y-3">
                <p className="text-xs text-[#6B6575]">
                  These are visible sample test cases. Your solution will also be judged against hidden edge test cases upon submission.
                </p>
                {battle.publicTestCases?.map((tc, idx) => (
                  <div key={tc.id} className="p-3.5 rounded-2xl bg-[#FAF8FF] border border-purple-100 space-y-2">
                    <div className="font-bold text-xs text-[#7E57C2]">Sample Case #{idx + 1}</div>
                    <div className="grid grid-cols-2 gap-2 text-xs font-mono">
                      <div>
                        <div className="text-[10px] font-sans font-bold text-[#6B6575] mb-0.5">Input:</div>
                        <div className="p-2 rounded-xl bg-white border border-black/5 overflow-x-auto">
                          {tc.inputData}
                        </div>
                      </div>
                      <div>
                        <div className="text-[10px] font-sans font-bold text-[#6B6575] mb-0.5">Expected Output:</div>
                        <div className="p-2 rounded-xl bg-white border border-black/5 overflow-x-auto text-emerald-700 font-bold">
                          {tc.expectedOutput}
                        </div>
                      </div>
                    </div>
                    {tc.explanation && (
                      <div className="text-[11px] text-[#6B6575] italic">Note: {tc.explanation}</div>
                    )}
                  </div>
                ))}
              </div>
            )}

            {activeTab === 'submissions' && (
              <div className="space-y-2">
                {submissions.length === 0 ? (
                  <div className="text-xs text-[#6B6575] py-8 text-center">No submissions made yet</div>
                ) : (
                  submissions.map((sub, idx) => (
                    <div key={sub.id} className="p-3 rounded-2xl bg-white border border-black/5 flex items-center justify-between text-xs">
                      <div>
                        <div className="font-bold flex items-center gap-2">
                          <span className={sub.verdict === 'ACCEPTED' ? 'text-emerald-600' : 'text-red-600'}>
                            {sub.verdict === 'ACCEPTED' ? '✓ Accepted' : sub.verdict}
                          </span>
                          <span className="text-[#6B6575]">#{submissions.length - idx}</span>
                        </div>
                        <div className="text-[10px] text-[#6B6575]">
                          Passed {sub.passedTestCases}/{sub.totalTestCases} • {sub.runtimeMs}ms
                        </div>
                      </div>
                      <span className="text-[10px] text-[#6B6575]">
                        {new Date(sub.submittedAt).toLocaleTimeString()}
                      </span>
                    </div>
                  ))
                )}
              </div>
            )}
          </div>
        </div>

        {/* Right Pane: Code Editor & Execution Console */}
        <div className="bg-white rounded-3xl border border-black/5 shadow-sm flex flex-col overflow-hidden">
          {/* Editor Header */}
          <div className="flex items-center justify-between p-2.5 border-b border-black/5 bg-[#FAF8FF]">
            <div className="flex items-center gap-2">
              <Terminal className="w-4 h-4 text-purple-700" />
              <span className="text-xs font-black uppercase text-[#2B2830]">Solution Editor</span>
            </div>

            <div className="flex items-center gap-2">
              <button
                onClick={handleResetCode}
                className="p-1.5 rounded-xl hover:bg-black/5 text-[#6B6575] text-xs font-semibold flex items-center gap-1"
                title="Reset starter code"
              >
                <RotateCcw className="w-3.5 h-3.5" />
                <span>Reset</span>
              </button>
            </div>
          </div>

          {/* Code Textarea with Monospace Font */}
          <div className="flex-1 relative bg-[#FAF9F6]">
            <textarea
              value={code}
              onChange={e => setCode(e.target.value)}
              disabled={battle.status !== 'IN_PROGRESS' || submitting}
              spellCheck={false}
              className="w-full h-full p-4 font-mono text-xs sm:text-sm bg-transparent resize-none focus:outline-none text-[#2B2830] leading-relaxed"
              placeholder="// Write your battle solution here..."
              onKeyDown={e => {
                if (e.key === 'Tab') {
                  e.preventDefault();
                  const start = e.currentTarget.selectionStart;
                  const end = e.currentTarget.selectionEnd;
                  setCode(code.substring(0, start) + '    ' + code.substring(end));
                  setTimeout(() => {
                    const el = e.target as HTMLTextAreaElement;
                    el.selectionStart = el.selectionEnd = start + 4;
                  }, 0);
                }
              }}
            />
          </div>

          {/* Submission Feedback Console (if latest submission exists) */}
          {latestSubmission && (
            <div
              className={`p-3 border-t text-xs flex items-center justify-between ${
                latestSubmission.verdict === 'ACCEPTED'
                  ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
                  : 'bg-red-50 border-red-200 text-red-900'
              }`}
            >
              <div className="flex items-center gap-2">
                {latestSubmission.verdict === 'ACCEPTED' ? (
                  <CheckCircle2 className="w-4 h-4 text-emerald-600 flex-shrink-0" />
                ) : (
                  <XCircle className="w-4 h-4 text-red-600 flex-shrink-0" />
                )}
                <div>
                  <div className="font-extrabold">
                    {latestSubmission.verdict === 'ACCEPTED' ? 'All Test Cases Passed!' : latestSubmission.verdict}
                  </div>
                  <div className="text-[10px] opacity-80">
                    Passed {latestSubmission.passedTestCases}/{latestSubmission.totalTestCases} tests • Runtime: {latestSubmission.runtimeMs}ms
                    {latestSubmission.errorMessage && ` • ${latestSubmission.errorMessage}`}
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* Editor Action Footer */}
          <div className="p-3 border-t border-black/5 bg-white flex items-center justify-between">
            <span className="text-[11px] text-[#6B6575]">
              Score: <span className="font-bold text-[#2B2830]">{myParticipant?.score ?? 0}</span>
            </span>

            <ClayButton
              onClick={handleSubmitCode}
              disabled={battle.status !== 'IN_PROGRESS' || submitting}
              color="#7E57C2"
              textColor="#FFFFFF"
              className="text-xs font-bold px-6 py-2.5 flex items-center gap-2 shadow-sm"
            >
              <Play className="w-3.5 h-3.5 fill-current" />
              <span>{submitting ? 'Judging...' : 'Run & Submit Code'}</span>
            </ClayButton>
          </div>
        </div>
      </div>

      {/* Forfeit Confirmation Modal */}
      <AnimatePresence>
        {showForfeitModal && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-sm">
            <motion.div
              initial={{ scale: 0.95, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.95, opacity: 0 }}
              className="w-full max-w-sm bg-white rounded-3xl p-6 shadow-2xl space-y-4 text-center"
            >
              <div className="w-12 h-12 rounded-2xl bg-red-100 text-red-600 flex items-center justify-center mx-auto">
                <Flag className="w-6 h-6" />
              </div>
              <h3 className="text-lg font-black text-[#2B2830]">Forfeit Battle?</h3>
              <p className="text-xs text-[#6B6575]">
                Forfeiting will immediately award the win to your opponent and conclude this battle. Are you sure?
              </p>
              <div className="flex items-center gap-3 pt-2">
                <button
                  onClick={() => setShowForfeitModal(false)}
                  className="w-1/2 py-2.5 rounded-2xl border border-black/10 text-xs font-bold text-[#6B6575]"
                >
                  Keep Fighting
                </button>
                <button
                  onClick={handleForfeit}
                  className="w-1/2 py-2.5 rounded-2xl bg-red-600 hover:bg-red-700 text-white text-xs font-bold shadow-md"
                >
                  Yes, Forfeit
                </button>
              </div>
            </motion.div>
          </div>
        )}

        {/* Final Battle Result Modal */}
        {showResultModal && battle.status === 'COMPLETED' && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-md">
            <motion.div
              initial={{ scale: 0.9, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.9, opacity: 0 }}
              className="w-full max-w-md bg-white rounded-3xl p-6 shadow-2xl border border-purple-100 text-center space-y-5"
            >
              {battle.isDraw ? (
                <div>
                  <div className="w-16 h-16 rounded-2xl bg-amber-100 text-amber-600 flex items-center justify-center mx-auto mb-3 shadow-md">
                    <Shield className="w-8 h-8" />
                  </div>
                  <h2 className="text-2xl font-black text-amber-700">STALEMATE / DRAW!</h2>
                  <p className="text-xs text-[#6B6575]">Both warriors fought with equal precision.</p>
                </div>
              ) : battle.winner?.username === user?.username ? (
                <div>
                  <div className="w-16 h-16 rounded-2xl bg-emerald-100 text-emerald-600 flex items-center justify-center mx-auto mb-3 shadow-md animate-bounce">
                    <Trophy className="w-8 h-8" />
                  </div>
                  <h2 className="text-2xl font-black text-emerald-700">VICTORY!</h2>
                  <p className="text-xs text-[#6B6575]">You conquered the battle arena!</p>
                </div>
              ) : (
                <div>
                  <div className="w-16 h-16 rounded-2xl bg-red-100 text-red-600 flex items-center justify-center mx-auto mb-3 shadow-md">
                    <Swords className="w-8 h-8" />
                  </div>
                  <h2 className="text-2xl font-black text-red-700">DEFEAT</h2>
                  <p className="text-xs text-[#6B6575]">Your opponent solved the problem with higher efficiency.</p>
                </div>
              )}

              {/* Rewards & Rating Summary */}
              <div className="grid grid-cols-2 gap-3 p-4 rounded-2xl bg-[#FAF8FF] border border-purple-100">
                <div>
                  <div className="text-[10px] font-bold text-[#6B6575] uppercase">XP Awarded</div>
                  <div className="text-lg font-black text-purple-700">
                    +{myParticipant?.xpAwarded ?? 25} XP
                  </div>
                </div>
                <div>
                  <div className="text-[10px] font-bold text-[#6B6575] uppercase">Rating Change</div>
                  <div
                    className={`text-lg font-black ${
                      (myParticipant?.ratingDelta ?? 0) >= 0 ? 'text-emerald-600' : 'text-red-600'
                    }`}
                  >
                    {(myParticipant?.ratingDelta ?? 0) > 0 ? `+${myParticipant?.ratingDelta}` : myParticipant?.ratingDelta ?? 0} Elo
                  </div>
                </div>
              </div>

              {/* Actions */}
              <div className="flex items-center gap-3 pt-2">
                <ClayButton
                  onClick={() => navigate('/battles')}
                  color="#7E57C2"
                  textColor="#FFFFFF"
                  className="w-full py-3 text-xs font-black shadow-lg"
                >
                  Return to Battle Arena
                </ClayButton>
              </div>
            </motion.div>
          </div>
        )}
      </AnimatePresence>
    </div>
  );
}
