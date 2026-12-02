import { useMemo, useEffect } from 'react';
import { motion } from 'framer-motion';
import {
  Target, Zap, ExternalLink, CircleCheck, Sparkles, Trophy,
  RotateCcw, Clock, CalendarDays
} from 'lucide-react';
import { ClayCard, ClayButton, ClayProgress, DifficultyBadge } from '../components/ui/ClayComponents';
import { useApp } from '../hooks/useAppState';
import { getChallengeDay, getDayProgress, generateChallengeAssignments } from '../services/challengeService';
import { getXPForDifficulty } from '../services/xpService';

const container = { hidden: {}, show: { transition: { staggerChildren: 0.08 } } };
const item = { hidden: { opacity: 0, y: 20 }, show: { opacity: 1, y: 0 } };

export default function Missions() {
  const { state, updateQuestionStatus, refreshAllData } = useApp();
  const { questions, challenge } = state;

  useEffect(() => {
    refreshAllData();
  }, [refreshAllData]);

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

  const currentDayAssignment = useMemo(() => {
    return effectiveAssignments.find(a => a.day === currentDay) || effectiveAssignments[0];
  }, [effectiveAssignments, currentDay]);

  const dayQuestions = useMemo(() => {
    if (!currentDayAssignment) return [];
    return currentDayAssignment.questionIds.map(id => questions.find(q => q.id === id)!).filter(Boolean);
  }, [currentDayAssignment, questions]);

  const progress = getDayProgress(dayQuestions);
  const allDone = progress.completed === progress.total && progress.total > 0;

  if (!challenge.startDate) {
    return (
      <div className="text-center py-20">
        <div className="w-14 h-14 rounded-2xl bg-[#F4D99D] flex items-center justify-center mx-auto mb-3">
          <Clock size={28} color="#302E35" strokeWidth={2} />
        </div>
        <h2 className="text-xl font-bold mb-2" style={{ color: '#302E35' }}>Roadmap Not Started</h2>
        <p style={{ color: '#77727D' }}>Set a start date in Settings or activate a Personalized Roadmap to begin your daily missions.</p>
      </div>
    );
  }

  if (currentDay > totalDays) {
    return (
      <div className="text-center py-20">
        <div className="w-14 h-14 rounded-2xl bg-[#B9D8C5] flex items-center justify-center mx-auto mb-3">
          <Trophy size={28} color="#302E35" strokeWidth={2} />
        </div>
        <h2 className="text-xl font-bold mb-2" style={{ color: '#302E35' }}>Roadmap Complete!</h2>
        <p style={{ color: '#77727D' }}>You've completed your {totalDays}-day personalized roadmap! Check your progress in Analytics.</p>
      </div>
    );
  }

  return (
    <motion.div variants={container} initial="hidden" animate="show" className="space-y-6">
      {/* Header */}
      <motion.div variants={item} className="flex items-center gap-3">
        <div
          className="w-12 h-12 rounded-2xl flex items-center justify-center flex-shrink-0"
          style={{
            background: '#F2B8A8',
            boxShadow: '0 4px 12px rgba(242,184,168,0.5), inset 0 1px 2px rgba(255,255,255,0.7)',
          }}
        >
          <CalendarDays size={24} color="#302E35" strokeWidth={2} />
        </div>
        <div>
          <h1 className="text-3xl font-bold" style={{ color: '#302E35' }}>Daily Missions</h1>
          <p className="mt-0.5 text-sm" style={{ color: '#77727D' }}>
            Day {currentDay} of {totalDays} — Complete today's missions to earn XP and bonuses!
          </p>
        </div>
      </motion.div>

      {/* Day progress */}
      <motion.div variants={item}>
        <ClayCard color={allDone ? '#B9D8C5' : '#F4D99D'}>
          <div className="flex items-center gap-3 mb-3">
            <div className="w-10 h-10 rounded-xl bg-white/70 flex items-center justify-center flex-shrink-0">
              {allDone ? (
                <Trophy size={20} strokeWidth={2} color="#302E35" />
              ) : (
                <Target size={20} strokeWidth={2} color="#302E35" />
              )}
            </div>
            <div>
              <h3 className="font-bold text-lg" style={{ color: '#302E35' }}>
                {allDone ? 'All Missions Complete!' : `Mission Day ${currentDay}`}
              </h3>
              <span className="text-xs font-semibold" style={{ color: '#302E35', opacity: 0.75 }}>
                {progress.completed}/{progress.total} questions solved • {progress.percentage}% completed
              </span>
            </div>
          </div>
          <ClayProgress value={progress.percentage} color="#69B990" height={10} />
          {allDone && (
            <motion.div
              initial={{ opacity: 0, scale: 0.9 }}
              animate={{ opacity: 1, scale: 1 }}
              className="mt-3 p-2.5 rounded-xl bg-white/60 text-center flex items-center justify-center gap-2 text-xs font-bold"
              style={{ color: '#302E35' }}
            >
              <Sparkles size={16} strokeWidth={2} className="text-amber-600" />
              <span>+50 XP Daily Target Bonus Earned!</span>
            </motion.div>
          )}
        </ClayCard>
      </motion.div>

      {/* Mission cards */}
      <motion.div variants={item} className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {dayQuestions.map((q, i) => {
          const isDone = q.status === 'Done';
          const xpReward = getXPForDifficulty(q.difficulty);

          return (
            <motion.div key={q.id} variants={item}>
              <ClayCard
                color={isDone ? '#B9D8C5' : '#fff'}
                hoverable
                className="relative overflow-hidden"
              >
                {isDone && (
                  <div className="absolute top-3 right-3">
                    <CircleCheck size={22} className="text-emerald-700" strokeWidth={2} />
                  </div>
                )}

                <div className="flex items-center gap-2 mb-2">
                  <span className="text-xs font-mono font-bold" style={{ color: '#77727D' }}>
                    Mission {i + 1}
                  </span>
                  <DifficultyBadge difficulty={q.difficulty} />
                  <span className="text-xs font-bold inline-flex items-center gap-1" style={{ color: '#302E35' }}>
                    <Zap size={13} strokeWidth={2} className="text-purple-600" /> {xpReward} XP
                  </span>
                </div>

                <h4 className="font-semibold text-sm mb-1" style={{ color: '#302E35' }}>
                  {q.problem}
                </h4>
                <p className="text-xs mb-3.5" style={{ color: '#77727D' }}>
                  {q.topic} • {q.keyIdea}
                </p>

                <div className="flex items-center gap-2">
                  {isDone ? (
                    <ClayButton size="sm" color="#E8E5DF" onClick={() => updateQuestionStatus(q.id, 'Not Started')}>
                      <RotateCcw size={13} strokeWidth={2} /> Undo
                    </ClayButton>
                  ) : (
                    <ClayButton size="sm" color="#69B990" textColor="#fff" onClick={() => updateQuestionStatus(q.id, 'Done')}>
                      <CircleCheck size={13} strokeWidth={2} /> Complete
                    </ClayButton>
                  )}
                  {q.link && (
                    <a href={q.link} target="_blank" rel="noopener noreferrer">
                      <ClayButton size="sm" color="#BBD5ED">
                        <ExternalLink size={12} strokeWidth={2} /> LeetCode
                      </ClayButton>
                    </a>
                  )}
                </div>
              </ClayCard>
            </motion.div>
          );
        })}
      </motion.div>
    </motion.div>
  );
}
