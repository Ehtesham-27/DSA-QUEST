import { useMemo, useState } from 'react';
import { motion } from 'framer-motion';
import {
  Target, CalendarDays, LockKeyhole, CircleCheck, AlertCircle, CircleDashed,
  ChevronDown, ChevronUp, ExternalLink
} from 'lucide-react';
import { ClayCard, ClayButton, ClayProgress, DifficultyBadge, StatusBadge } from '../components/ui/ClayComponents';
import { useApp } from '../hooks/useAppState';
import { getChallengeDay, getDayStatus, getDayProgress, generateChallengeAssignments } from '../services/challengeService';

const container = { hidden: {}, show: { transition: { staggerChildren: 0.04 } } };
const item = { hidden: { opacity: 0, y: 15 }, show: { opacity: 1, y: 0 } };

const statusColors: Record<string, string> = {
  locked: '#E8E5DF',
  upcoming: '#BBD5ED',
  active: '#F4D99D',
  completed: '#B9D8C5',
  missed: '#F2B8A8',
};

const statusIcons: Record<string, any> = {
  locked: LockKeyhole,
  upcoming: CalendarDays,
  active: CircleDashed,
  completed: CircleCheck,
  missed: AlertCircle,
};

export default function Challenge() {
  const { state, updateQuestionStatus } = useApp();
  const { questions, challenge } = state;
  const [expandedDay, setExpandedDay] = useState<number | null>(null);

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

  const days = useMemo(() => {
    return effectiveAssignments.map(a => {
      const dayQuestions = a.questionIds.map(id => questions.find(q => q.id === id)!).filter(Boolean);
      const status = getDayStatus(a.day, currentDay, dayQuestions, challenge.startDate, totalDays);
      const progress = getDayProgress(dayQuestions);
      return { ...a, questions: dayQuestions, status, progress };
    });
  }, [effectiveAssignments, questions, currentDay, challenge.startDate, totalDays]);

  return (
    <motion.div variants={container} initial="hidden" animate="show" className="space-y-6">
      <motion.div variants={item} className="flex items-center gap-3">
        <div
          className="w-12 h-12 rounded-2xl flex items-center justify-center flex-shrink-0"
          style={{
            background: '#F4D99D',
            boxShadow: '0 4px 12px rgba(244,217,157,0.5), inset 0 1px 2px rgba(255,255,255,0.7)',
          }}
        >
          <Target size={24} color="#302E35" strokeWidth={2} />
        </div>
        <div>
          <h1 className="text-3xl font-bold" style={{ color: '#302E35' }}>Daily Plan</h1>
          <p className="mt-0.5 text-sm" style={{ color: '#77727D' }}>
            {challenge.startDate
              ? `Day ${currentDay} of ${totalDays} • Started ${new Date(challenge.startDate).toLocaleDateString()}`
              : 'Set a start date in Settings to begin your roadmap.'}
          </p>
        </div>
      </motion.div>

      {/* Summary */}
      <motion.div variants={item} className="grid grid-cols-2 md:grid-cols-4 gap-4">
        {[
          { label: 'Completed Days', value: days.filter(d => d.status === 'completed').length, color: '#B9D8C5', icon: CircleCheck },
          { label: 'Active Days', value: days.filter(d => d.status === 'active').length, color: '#F4D99D', icon: CircleDashed },
          { label: 'Missed Days', value: days.filter(d => d.status === 'missed').length, color: '#F2B8A8', icon: AlertCircle },
          { label: 'Upcoming', value: days.filter(d => d.status === 'locked' || d.status === 'upcoming').length, color: '#BBD5ED', icon: CalendarDays },
        ].map(s => (
          <ClayCard key={s.label} color={s.color} className="text-center !p-4">
            <s.icon size={20} strokeWidth={2} className="mx-auto mb-1 text-[#302E35]" />
            <div className="text-2xl font-bold" style={{ color: '#302E35' }}>{s.value}</div>
            <div className="text-xs font-medium" style={{ color: '#302E35', opacity: 0.75 }}>{s.label}</div>
          </ClayCard>
        ))}
      </motion.div>

      {/* Day Grid */}
      <motion.div variants={item} className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {days.map(day => {
          const Icon = statusIcons[day.status] || LockKeyhole;
          const isExpanded = expandedDay === day.day;

          return (
            <ClayCard
              key={day.day}
              color={statusColors[day.status]}
              hoverable
              onClick={() => setExpandedDay(isExpanded ? null : day.day)}
              className="cursor-pointer"
            >
              <div className="flex items-center justify-between mb-2">
                <div className="flex items-center gap-2">
                  <div className="w-7 h-7 rounded-lg bg-white/60 flex items-center justify-center">
                    <Icon size={16} strokeWidth={2} style={{ color: '#302E35' }} />
                  </div>
                  <span className="font-bold text-sm" style={{ color: '#302E35' }}>Day {day.day}</span>
                </div>
                <div className="flex items-center gap-2">
                  <span className="text-xs font-semibold" style={{ color: '#302E35' }}>
                    {day.progress.completed}/{day.progress.total}
                  </span>
                  {isExpanded ? <ChevronUp size={14} strokeWidth={2} /> : <ChevronDown size={14} strokeWidth={2} />}
                </div>
              </div>

              <ClayProgress
                value={day.progress.percentage}
                color={day.status === 'completed' ? '#69B990' : '#302E35'}
                height={6}
              />

              {isExpanded && (
                <motion.div
                  initial={{ height: 0, opacity: 0 }}
                  animate={{ height: 'auto', opacity: 1 }}
                  exit={{ height: 0, opacity: 0 }}
                  className="mt-3 space-y-2"
                >
                  {day.questions.map(q => (
                    <div
                      key={q.id}
                      className="flex items-center justify-between p-2 rounded-xl"
                      style={{ background: 'rgba(255,255,255,0.6)' }}
                    >
                      <div className="flex-1 min-w-0 mr-3">
                        <div className="flex items-center gap-1.5 flex-wrap">
                          <span className="text-xs font-semibold" style={{ color: '#302E35' }}>
                            #{q.id} {q.problem}
                          </span>
                          <DifficultyBadge difficulty={q.difficulty} />
                        </div>
                      </div>
                      <div className="flex items-center gap-1.5 flex-shrink-0">
                        <StatusBadge status={q.status} />
                        {q.link && (
                          <a
                            href={q.link}
                            target="_blank"
                            rel="noopener noreferrer"
                            onClick={(e) => e.stopPropagation()}
                            className="p-1 rounded-lg hover:bg-black/5 text-[#77727D] hover:text-[#302E35] transition-colors"
                            title="Open on LeetCode"
                          >
                            <ExternalLink size={13} strokeWidth={2} />
                          </a>
                        )}
                        {q.status !== 'Done' && (day.status === 'active' || day.status === 'missed') && (
                          <ClayButton
                            size="sm"
                            color="#69B990"
                            textColor="#fff"
                            onClick={(e) => {
                              e?.stopPropagation();
                              updateQuestionStatus(q.id, 'Done');
                            }}
                          >
                            <CircleCheck size={12} strokeWidth={2} /> Done
                          </ClayButton>
                        )}
                      </div>
                    </div>
                  ))}
                </motion.div>
              )}
            </ClayCard>
          );
        })}
      </motion.div>
    </motion.div>
  );
}
