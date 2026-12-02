import { useMemo } from 'react';
import { motion } from 'framer-motion';
import { Link } from 'react-router-dom';
import {
  Trophy, Flame, Zap, Target, Code2, CircleCheck, CircleDashed,
  ChevronRight, Sparkles, LayoutDashboard
} from 'lucide-react';
import { ClayCard, ClayButton, ClayProgress, DifficultyBadge } from '../components/ui/ClayComponents';
import { useApp } from '../hooks/useAppState';
import { getTotalXP, getCurrentLevel } from '../services/xpService';
import { getStreakInfo } from '../services/achievementService';
import { getChallengeDay, getDayProgress, generateChallengeAssignments } from '../services/challengeService';

const container = { hidden: {}, show: { transition: { staggerChildren: 0.06 } } };
const item = { hidden: { opacity: 0, y: 20 }, show: { opacity: 1, y: 0 } };

export default function Dashboard() {
  const { state } = useApp();
  const { questions, challenge, xpTransactions, streakHistory, activityLog } = state;

  const totalXP = useMemo(() => getTotalXP(xpTransactions), [xpTransactions]);
  const level = useMemo(() => getCurrentLevel(totalXP), [totalXP]);
  const streak = useMemo(() => getStreakInfo(streakHistory), [streakHistory]);
  const totalDays = challenge.totalDays || 30;
  const currentDay = useMemo(() => {
    const cd = getChallengeDay(challenge.startDate);
    return cd < 1 ? 1 : cd;
  }, [challenge.startDate]);

  const effectiveAssignments = useMemo(() => {
    if (challenge.assignments && challenge.assignments.length === totalDays) {
      return challenge.assignments;
    }
    return generateChallengeAssignments(questions, totalDays);
  }, [challenge.assignments, totalDays, questions]);

  const solved = questions.filter(q => q.status === 'Done').length;
  const inProgress = questions.filter(q => q.status === 'In Progress').length;
  const remaining = questions.length - solved;
  const pct = questions.length > 0 ? Math.round((solved / questions.length) * 100) : 0;

  // Topic progress
  const topicProgress = useMemo(() => {
    const map = new Map<string, { total: number; done: number }>();
    questions.forEach(q => {
      if (!map.has(q.topic)) map.set(q.topic, { total: 0, done: 0 });
      const t = map.get(q.topic)!;
      t.total++;
      if (q.status === 'Done') t.done++;
    });
    return Array.from(map.entries()).map(([topic, { total, done }]) => ({
      topic,
      total,
      done,
      pct: Math.round((done / total) * 100),
    }));
  }, [questions]);

  // Current day assignment
  const currentDayAssignment = useMemo(() => {
    return effectiveAssignments.find(a => a.day === currentDay) || effectiveAssignments[0];
  }, [effectiveAssignments, currentDay]);
  const currentDayQuestions = currentDayAssignment
    ? currentDayAssignment.questionIds.map(id => questions.find(q => q.id === id)!).filter(Boolean)
    : [];
  const dayProgress = getDayProgress(currentDayQuestions);

  // Activity heatmap data (last 30 days)
  const heatmapData = useMemo(() => {
    const days: { date: string; count: number }[] = [];
    for (let i = 29; i >= 0; i--) {
      const d = new Date();
      d.setDate(d.getDate() - i);
      const dateStr = d.toISOString().split('T')[0];
      const record = streakHistory.find(r => r.date === dateStr);
      days.push({ date: dateStr, count: record?.questionsCompleted || 0 });
    }
    return days;
  }, [streakHistory]);

  const topicColors = ['#F2B8A8', '#B9D8C5', '#D1C5F4', '#F4D99D', '#BBD5ED', '#E58D8D',
    '#F2B8A8', '#B9D8C5', '#D1C5F4', '#F4D99D', '#BBD5ED', '#E58D8D'];

  return (
    <motion.div variants={container} initial="hidden" animate="show" className="space-y-6">
      {/* Header */}
      <motion.div variants={item} className="flex items-center gap-3">
        <div
          className="w-12 h-12 rounded-2xl flex items-center justify-center flex-shrink-0"
          style={{
            background: '#D1C5F4',
            boxShadow: '0 4px 12px rgba(209,197,244,0.5), inset 0 1px 2px rgba(255,255,255,0.7)',
          }}
        >
          <LayoutDashboard size={24} color="#302E35" strokeWidth={2} />
        </div>
        <div>
          <h1 className="text-3xl font-bold" style={{ color: '#302E35' }}>
            Your DSA Quest Begins!
          </h1>
          <p className="text-sm mt-0.5" style={{ color: '#77727D' }}>
            Every problem solved brings you closer to mastery.
          </p>
        </div>
      </motion.div>

      {/* Stats Row */}
      <motion.div variants={item} className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-4">
        {[
          { label: 'Total', value: questions.length, icon: Code2, color: '#BBD5ED' },
          { label: 'Solved', value: solved, icon: CircleCheck, color: '#B9D8C5' },
          { label: 'In Progress', value: inProgress, icon: CircleDashed, color: '#F4D99D' },
          { label: 'Remaining', value: remaining, icon: Target, color: '#F2B8A8' },
          { label: 'Streak', value: `${streak.current} Days`, icon: Flame, color: '#F4D99D' },
          { label: 'Total XP', value: totalXP, icon: Zap, color: '#D1C5F4' },
        ].map(stat => (
          <ClayCard key={stat.label} color={stat.color} className="text-center !p-4">
            <div
              className="w-9 h-9 rounded-xl flex items-center justify-center mx-auto mb-2"
              style={{
                background: 'rgba(255, 255, 255, 0.6)',
                boxShadow: '0 2px 6px rgba(0,0,0,0.04)',
              }}
            >
              <stat.icon size={18} strokeWidth={2} style={{ color: '#302E35' }} />
            </div>
            <div className="text-2xl font-bold" style={{ color: '#302E35' }}>{stat.value}</div>
            <div className="text-xs mt-0.5 font-medium" style={{ color: '#302E35', opacity: 0.75 }}>{stat.label}</div>
          </ClayCard>
        ))}
      </motion.div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Overall Progress */}
        <motion.div variants={item} className="lg:col-span-1">
          <ClayCard>
            <div className="flex items-center gap-2 mb-4">
              <div className="w-7 h-7 rounded-lg bg-[#B9D8C5] flex items-center justify-center">
                <Trophy size={16} color="#302E35" strokeWidth={2} />
              </div>
              <h3 className="font-semibold text-sm" style={{ color: '#302E35' }}>Overall Progress</h3>
            </div>
            <div className="flex justify-center mb-4">
              <div className="relative w-32 h-32">
                <svg viewBox="0 0 36 36" className="w-full h-full -rotate-90">
                  <path
                    d="M18 2.0845 a 15.9155 15.9155 0 0 1 0 31.831 a 15.9155 15.9155 0 0 1 0 -31.831"
                    fill="none"
                    stroke="rgba(0,0,0,0.06)"
                    strokeWidth="3"
                  />
                  <motion.path
                    d="M18 2.0845 a 15.9155 15.9155 0 0 1 0 31.831 a 15.9155 15.9155 0 0 1 0 -31.831"
                    fill="none"
                    stroke="#69B990"
                    strokeWidth="3"
                    strokeLinecap="round"
                    initial={{ strokeDasharray: '0, 100' }}
                    animate={{ strokeDasharray: `${pct}, 100` }}
                    transition={{ duration: 1.2, ease: 'easeOut' }}
                  />
                </svg>
                <div className="absolute inset-0 flex flex-col items-center justify-center">
                  <span className="text-2xl font-bold" style={{ color: '#302E35' }}>{pct}%</span>
                  <span className="text-xs font-medium" style={{ color: '#77727D' }}>{solved}/{questions.length}</span>
                </div>
              </div>
            </div>
            <div className="text-center">
              <span className="text-xs font-bold px-3 py-1.5 rounded-xl inline-flex items-center gap-1.5" style={{ background: '#D1C5F4', color: '#302E35' }}>
                <Target size={14} strokeWidth={2} />
                Day {currentDay > 0 ? currentDay : '1'} of {totalDays}
              </span>
            </div>
            {/* Level */}
            <div className="mt-4 p-3 rounded-2xl" style={{ background: '#F8F5EF' }}>
              <div className="flex justify-between items-center text-xs mb-1 font-semibold">
                <span className="flex items-center gap-1" style={{ color: '#302E35' }}>
                  <Zap size={14} strokeWidth={2} className="text-[#302E35]" />
                  Lv.{level.level} {level.name}
                </span>
                <span style={{ color: '#77727D' }}>{level.xpInLevel}/{level.xpForNext || '∞'} XP</span>
              </div>
              <ClayProgress value={level.progress * 100} color="#D1C5F4" height={8} />
            </div>
          </ClayCard>
        </motion.div>

        {/* Daily Mission */}
        <motion.div variants={item} className="lg:col-span-1">
          <ClayCard color="#F2B8A8">
            <div className="flex items-center gap-2 mb-3">
              <div className="w-7 h-7 rounded-lg bg-white/70 flex items-center justify-center">
                <Target size={16} strokeWidth={2} color="#302E35" />
              </div>
              <h3 className="font-semibold text-sm" style={{ color: '#302E35' }}>Daily Mission</h3>
            </div>
            {currentDay > 0 && currentDayAssignment ? (
              <>
                <div className="text-xs font-semibold mb-2" style={{ color: '#302E35' }}>
                  Day {currentDay} — {dayProgress.completed}/{dayProgress.total} completed
                </div>
                <ClayProgress value={dayProgress.percentage} color="#69B990" height={8} className="mb-3" />
                <div className="space-y-2 max-h-32 overflow-y-auto">
                  {currentDayQuestions.slice(0, 3).map(q => (
                    <div key={q.id} className="flex items-center gap-2 text-xs">
                      {q.status === 'Done' ? (
                        <CircleCheck size={14} className="text-emerald-700 flex-shrink-0" strokeWidth={2} />
                      ) : (
                        <CircleDashed size={14} className="text-[#77727D] flex-shrink-0" strokeWidth={2} />
                      )}
                      <span className={`truncate flex-1 ${q.status === 'Done' ? 'line-through opacity-60' : ''}`}>
                        {q.problem}
                      </span>
                      <DifficultyBadge difficulty={q.difficulty} />
                    </div>
                  ))}
                  {currentDayQuestions.length > 3 && (
                    <span className="text-xs font-medium" style={{ color: '#77727D' }}>
                      +{currentDayQuestions.length - 3} more questions
                    </span>
                  )}
                </div>
                <Link to="/missions" className="block mt-3">
                  <ClayButton color="#fff" className="w-full">
                    {dayProgress.completed > 0 ? 'Continue' : 'Start'} Mission
                    <ChevronRight size={14} strokeWidth={2} className="inline ml-1" />
                  </ClayButton>
                </Link>
              </>
            ) : (
              <div className="text-sm" style={{ color: '#302E35' }}>
                {challenge.startDate
                  ? 'Roadmap complete or not started!'
                  : 'Set a start date in Settings or select a plan in Roadmap to begin.'}
              </div>
            )}
          </ClayCard>
        </motion.div>

        {/* Recent Activity */}
        <motion.div variants={item} className="lg:col-span-1">
          <ClayCard>
            <div className="flex items-center gap-2 mb-3">
              <div className="w-7 h-7 rounded-lg bg-[#F4D99D] flex items-center justify-center">
                <Sparkles size={16} strokeWidth={2} color="#302E35" />
              </div>
              <h3 className="font-semibold text-sm" style={{ color: '#302E35' }}>Recent Activity</h3>
            </div>
            {activityLog.length === 0 ? (
              <p className="text-sm" style={{ color: '#77727D' }}>No activity yet. Start solving!</p>
            ) : (
              <div className="space-y-2 max-h-48 overflow-y-auto">
                {activityLog.slice(0, 8).map(act => (
                  <div key={act.id} className="flex items-start gap-2.5 text-xs py-1.5 border-b border-black/5">
                    <div
                      className="w-6 h-6 rounded-lg flex items-center justify-center flex-shrink-0 mt-0.5"
                      style={{
                        background: act.type === 'achievement' ? '#F4D99D' : act.type === 'xp-award' ? '#D1C5F4' : '#B9D8C5',
                      }}
                    >
                      {act.type === 'achievement' ? (
                        <Trophy size={13} strokeWidth={2} color="#302E35" />
                      ) : act.type === 'xp-award' ? (
                        <Zap size={13} strokeWidth={2} color="#302E35" />
                      ) : (
                        <CircleCheck size={13} strokeWidth={2} color="#302E35" />
                      )}
                    </div>
                    <div>
                      <p className="font-medium" style={{ color: '#302E35' }}>{act.description}</p>
                      <p className="text-[10px]" style={{ color: '#77727D' }}>
                        {new Date(act.timestamp).toLocaleString()}
                      </p>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </ClayCard>
        </motion.div>
      </div>

      {/* Activity Heatmap */}
      <motion.div variants={item}>
        <ClayCard>
          <div className="flex items-center gap-2 mb-3">
            <div className="w-7 h-7 rounded-lg bg-[#BBD5ED] flex items-center justify-center">
              <Flame size={16} strokeWidth={2} color="#302E35" />
            </div>
            <h3 className="font-semibold text-sm" style={{ color: '#302E35' }}>Activity Heatmap (Last 30 Days)</h3>
          </div>
          <div className="flex gap-1.5 flex-wrap">
            {heatmapData.map(d => {
              const intensity = d.count === 0 ? 0 : Math.min(d.count / 6, 1);
              return (
                <div
                  key={d.date}
                  title={`${d.date}: ${d.count} questions solved`}
                  className="w-6 h-6 rounded-lg transition-transform hover:scale-110 cursor-pointer"
                  style={{
                    background: d.count === 0
                      ? 'rgba(0,0,0,0.05)'
                      : `rgba(105, 185, 144, ${0.3 + intensity * 0.7})`,
                    boxShadow: d.count > 0
                      ? 'inset 0 1px 2px rgba(255,255,255,0.3)'
                      : 'inset 0 1px 2px rgba(0,0,0,0.05)',
                  }}
                />
              );
            })}
          </div>
        </ClayCard>
      </motion.div>

      {/* Topic Progress */}
      <motion.div variants={item}>
        <ClayCard>
          <div className="flex items-center gap-2 mb-4">
            <div className="w-7 h-7 rounded-lg bg-[#D1C5F4] flex items-center justify-center">
              <Code2 size={16} strokeWidth={2} color="#302E35" />
            </div>
            <h3 className="font-semibold text-sm" style={{ color: '#302E35' }}>Topic Progress</h3>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-3">
            {topicProgress.map((tp, i) => (
              <div key={tp.topic} className="p-3 rounded-2xl" style={{ background: `${topicColors[i % topicColors.length]}33` }}>
                <div className="flex justify-between items-center mb-1">
                  <span className="text-sm font-medium" style={{ color: '#302E35' }}>{tp.topic}</span>
                  <span className="text-xs font-semibold" style={{ color: '#77727D' }}>{tp.done}/{tp.total}</span>
                </div>
                <ClayProgress value={tp.pct} color={topicColors[i % topicColors.length]} height={6} />
              </div>
            ))}
          </div>
        </ClayCard>
      </motion.div>
    </motion.div>
  );
}
