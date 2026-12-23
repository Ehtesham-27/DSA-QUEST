import { useMemo, useState, useEffect } from 'react';
import { motion } from 'framer-motion';
import { ChartPie, Timer, CheckCircle2, Flame, Zap, BookOpen, Layers } from 'lucide-react';
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer,
  PieChart, Pie, Cell, LineChart, Line, CartesianGrid, Legend, Area, AreaChart
} from 'recharts';
import { ClayCard, ClayIconBox } from '../components/ui/ClayComponents';
import { ChartErrorBoundary } from '../components/ui/ChartErrorBoundary';
import { useApp } from '../hooks/useAppState';
import { analyticsApi } from '../services/api/analyticsApi';
import type { FocusAnalyticsResponse, AnalyticsOverviewResponse } from '../services/api/types';

const container = { hidden: {}, show: { transition: { staggerChildren: 0.06 } } };
const item = { hidden: { opacity: 0, y: 15 }, show: { opacity: 1, y: 0 } };

export default function Analytics() {
  const { state } = useApp();
  const { questions = [], xpTransactions = [], streakHistory = [], revisions = [] } = state || {};
  const [focusStats, setFocusStats] = useState<FocusAnalyticsResponse | null>(null);
  const [overviewStats, setOverviewStats] = useState<AnalyticsOverviewResponse | null>(null);

  useEffect(() => {
    let isMounted = true;
    Promise.all([
      analyticsApi.getFocus().catch(() => null),
      analyticsApi.getOverview().catch(() => null),
    ]).then(([focus, overview]) => {
      if (isMounted) {
        if (focus) setFocusStats(focus);
        if (overview) setOverviewStats(overview);
      }
    });

    return () => {
      isMounted = false;
    };
  }, []);

  // Topic progress
  const topicData = useMemo(() => {
    if (!questions || !Array.isArray(questions)) return [];
    const map = new Map<string, { done: number; total: number }>();
    questions.forEach(q => {
      if (!q) return;
      const topic = (q.topic || 'General').trim();
      if (!map.has(topic)) map.set(topic, { done: 0, total: 0 });
      const t = map.get(topic)!;
      t.total++;
      if (q.status === 'Done') t.done++;
    });
    return Array.from(map.entries())
      .sort((a, b) => b[1].total - a[1].total)
      .map(([topic, { done, total }]) => ({
        topic: topic.length > 12 ? topic.slice(0, 12) + '…' : topic,
        fullTopic: topic,
        done,
        remaining: Math.max(0, total - done),
        total,
      }));
  }, [questions]);

  // Difficulty distribution
  const diffData = useMemo(() => {
    const counts: Record<string, { done: number; total: number }> = {
      Easy: { done: 0, total: 0 },
      Medium: { done: 0, total: 0 },
      Hard: { done: 0, total: 0 },
    };
    if (questions && Array.isArray(questions)) {
      questions.forEach(q => {
        if (!q) return;
        const raw = String(q.difficulty || '').trim().toLowerCase();
        const normalized = raw === 'hard' ? 'Hard' : raw === 'medium' ? 'Medium' : 'Easy';
        counts[normalized].total++;
        if (q.status === 'Done') counts[normalized].done++;
      });
    }
    return Object.entries(counts).map(([diff, { done, total }]) => ({
      name: diff,
      done,
      remaining: Math.max(0, total - done),
      total,
    }));
  }, [questions]);

  // Questions solved per day
  const solvedPerDay = useMemo(() => {
    if (!streakHistory || !Array.isArray(streakHistory)) return [];
    return [...streakHistory]
      .filter(r => r && r.date)
      .sort((a, b) => String(a.date).localeCompare(String(b.date)))
      .slice(-30)
      .map(r => ({
        date: String(r.date).length >= 5 ? String(r.date).slice(5) : String(r.date),
        solved: Number(r.questionsCompleted) || 0,
      }));
  }, [streakHistory]);

  // XP over time
  const xpOverTime = useMemo(() => {
    if (!xpTransactions || !Array.isArray(xpTransactions)) return [];
    const sorted = [...xpTransactions]
      .filter(t => t && t.timestamp)
      .sort((a, b) => String(a.timestamp).localeCompare(String(b.timestamp)));
    let cumulative = 0;
    const dailyXP = new Map<string, number>();
    sorted.forEach(t => {
      cumulative += Number(t.amount) || 0;
      const datePart = String(t.timestamp).split('T')[0] || '';
      const date = datePart.length >= 5 ? datePart.slice(5) : datePart;
      dailyXP.set(date, cumulative);
    });
    return Array.from(dailyXP.entries()).map(([date, xp]) => ({ date, xp }));
  }, [xpTransactions]);

  // Challenge completion pie
  const completionData = useMemo(() => {
    if (!questions || !Array.isArray(questions) || questions.length === 0) {
      return [
        { name: 'Done', value: 0, color: '#69B990' },
        { name: 'In Progress', value: 0, color: '#E9B95B' },
        { name: 'Not Started', value: 0, color: '#E8E5DF' },
      ];
    }
    const done = questions.filter(q => q && q.status === 'Done').length;
    const inProgress = questions.filter(q => q && q.status === 'In Progress').length;
    const notStarted = questions.filter(q => !q || q.status === 'Not Started' || !q.status).length;
    return [
      { name: 'Done', value: done, color: '#69B990' },
      { name: 'In Progress', value: inProgress, color: '#E9B95B' },
      { name: 'Not Started', value: notStarted, color: '#E8E5DF' },
    ];
  }, [questions]);

  // Streak chart
  const streakData = useMemo(() => {
    if (!streakHistory || !Array.isArray(streakHistory)) return [];
    return [...streakHistory]
      .filter(r => r && r.date)
      .sort((a, b) => String(a.date).localeCompare(String(b.date)))
      .slice(-30)
      .map(r => ({
        date: String(r.date).length >= 5 ? String(r.date).slice(5) : String(r.date),
        questions: Number(r.questionsCompleted) || 0,
      }));
  }, [streakHistory]);

  // Revision Stats Data
  const revisionData = useMemo(() => {
    if (!revisions || !Array.isArray(revisions)) return [];
    const completed = revisions.filter(r => r && r.status === 'Completed').length;
    const scheduled = revisions.filter(r => r && r.status === 'Scheduled').length;
    const toRevise = revisions.filter(r => r && r.status === 'To Revise').length;
    return [
      { name: 'Completed', value: completed, color: '#69B990' },
      { name: 'Scheduled', value: scheduled, color: '#BBD5ED' },
      { name: 'To Revise', value: toRevise, color: '#F4D99D' },
    ];
  }, [revisions]);

  // KPI Metrics (blend backend overview if present with local fallback)
  const totalSolved = overviewStats?.totalQuestionsSolved ?? questions.filter(q => q && q.status === 'Done').length;
  const totalQuestions = overviewStats?.totalQuestionsCatalog ?? (questions.length || 403);
  const completionPct = totalQuestions > 0 ? Math.round((totalSolved / totalQuestions) * 100) : 0;
  const currentStreak = overviewStats?.currentStreak ?? (streakHistory.length > 0 ? streakHistory[streakHistory.length - 1]?.questionsCompleted > 0 ? 1 : 0 : 0);
  const totalXp = overviewStats?.totalXp ?? xpTransactions.reduce((acc, t) => acc + (t.amount || 0), 0);
  const totalRevisions = overviewStats?.completedRevisions ?? revisions.filter(r => r.status === 'Completed').length;

  return (
    <motion.div variants={container} initial="hidden" animate="show" className="space-y-6">
      {/* Header */}
      <motion.div variants={item} className="flex items-center gap-3">
        <ClayIconBox icon={ChartPie} color="#BBD5ED" size={24} boxSize="w-12 h-12" />
        <div>
          <h1 className="text-3xl font-bold" style={{ color: '#302E35' }}>Analytics</h1>
          <p className="mt-1" style={{ color: '#77727D' }}>
            Your DSA performance at a glance.
          </p>
        </div>
      </motion.div>

      {/* KPI Cards Row */}
      <motion.div variants={item} className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <ClayCard className="p-4">
          <div className="flex items-center justify-between">
            <div>
              <div className="text-xs font-semibold text-[#77727D] uppercase tracking-wider">Solved</div>
              <div className="text-2xl font-bold text-[#302E35] mt-1">
                {totalSolved} <span className="text-sm font-normal text-[#77727D]">/ {totalQuestions}</span>
              </div>
              <div className="text-xs text-emerald-600 font-medium mt-1">{completionPct}% completed</div>
            </div>
            <ClayIconBox icon={CheckCircle2} color="#69B990" size={20} boxSize="w-10 h-10" />
          </div>
        </ClayCard>

        <ClayCard className="p-4">
          <div className="flex items-center justify-between">
            <div>
              <div className="text-xs font-semibold text-[#77727D] uppercase tracking-wider">Streak</div>
              <div className="text-2xl font-bold text-[#302E35] mt-1">
                {currentStreak} <span className="text-sm font-normal text-[#77727D]">days</span>
              </div>
              <div className="text-xs text-[#77727D] font-medium mt-1">
                Best: {overviewStats?.maxStreak ?? currentStreak} days
              </div>
            </div>
            <ClayIconBox icon={Flame} color="#F2B8A8" size={20} boxSize="w-10 h-10" />
          </div>
        </ClayCard>

        <ClayCard className="p-4">
          <div className="flex items-center justify-between">
            <div>
              <div className="text-xs font-semibold text-[#77727D] uppercase tracking-wider">Total XP</div>
              <div className="text-2xl font-bold text-[#302E35] mt-1">{totalXp.toLocaleString()}</div>
              <div className="text-xs text-purple-600 font-medium mt-1">
                {overviewStats?.levelTitle || 'Novice Coder'}
              </div>
            </div>
            <ClayIconBox icon={Zap} color="#D1C5F4" size={20} boxSize="w-10 h-10" />
          </div>
        </ClayCard>

        <ClayCard className="p-4">
          <div className="flex items-center justify-between">
            <div>
              <div className="text-xs font-semibold text-[#77727D] uppercase tracking-wider">Revisions</div>
              <div className="text-2xl font-bold text-[#302E35] mt-1">{totalRevisions}</div>
              <div className="text-xs text-[#77727D] font-medium mt-1">Mastered concepts</div>
            </div>
            <ClayIconBox icon={BookOpen} color="#F4D99D" size={20} boxSize="w-10 h-10" />
          </div>
        </ClayCard>
      </motion.div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Overall Completion */}
        <motion.div variants={item}>
          <ClayCard>
            <h3 className="font-semibold mb-4" style={{ color: '#302E35' }}>Overall Completion</h3>
            <ChartErrorBoundary fallbackTitle="Overall Completion Chart">
              <ResponsiveContainer width="100%" height={220}>
                <PieChart>
                  <Pie
                    data={completionData}
                    cx="50%"
                    cy="50%"
                    innerRadius={50}
                    outerRadius={80}
                    dataKey="value"
                    paddingAngle={3}
                  >
                    {completionData.map(entry => (
                      <Cell key={entry.name} fill={entry.color} />
                    ))}
                  </Pie>
                  <Tooltip />
                  <Legend />
                </PieChart>
              </ResponsiveContainer>
            </ChartErrorBoundary>
          </ClayCard>
        </motion.div>

        {/* Difficulty Breakdown */}
        <motion.div variants={item}>
          <ClayCard>
            <h3 className="font-semibold mb-4" style={{ color: '#302E35' }}>Difficulty Breakdown</h3>
            <ChartErrorBoundary fallbackTitle="Difficulty Chart">
              <ResponsiveContainer width="100%" height={220}>
                <BarChart data={diffData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="rgba(0,0,0,0.06)" />
                  <XAxis dataKey="name" tick={{ fill: '#77727D', fontSize: 12 }} />
                  <YAxis tick={{ fill: '#77727D', fontSize: 12 }} />
                  <Tooltip />
                  <Bar dataKey="done" fill="#69B990" name="Done" radius={[8, 8, 0, 0]} />
                  <Bar dataKey="remaining" fill="#E8E5DF" name="Remaining" radius={[8, 8, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </ChartErrorBoundary>
          </ClayCard>
        </motion.div>

        {/* Topic Progress */}
        <motion.div variants={item} className="lg:col-span-2">
          <ClayCard>
            <div className="flex items-center gap-2 mb-4">
              <Layers size={18} color="#BBD5ED" />
              <h3 className="font-semibold" style={{ color: '#302E35' }}>Topic-wise Progress</h3>
            </div>
            {topicData.length === 0 ? (
              <p className="text-sm text-center py-8 text-[#77727D]">No topic data loaded yet.</p>
            ) : (
              <ChartErrorBoundary fallbackTitle="Topic Progress Chart">
                <ResponsiveContainer width="100%" height={Math.max(300, topicData.length * 28)}>
                  <BarChart data={topicData} layout="vertical" margin={{ left: 10, right: 20 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="rgba(0,0,0,0.06)" />
                    <XAxis type="number" tick={{ fill: '#77727D', fontSize: 12 }} />
                    <YAxis
                      type="category"
                      dataKey="topic"
                      width={120}
                      tick={{ fill: '#77727D', fontSize: 11 }}
                    />
                    <Tooltip
                      formatter={(val, name) => [
                        `${val} questions`,
                        name === 'done' ? 'Done' : 'Remaining',
                      ]}
                      labelFormatter={label => {
                        const matched = topicData.find(t => t.topic === label);
                        return matched ? matched.fullTopic : label;
                      }}
                    />
                    <Bar dataKey="done" fill="#69B990" name="Done" stackId="a" radius={[0, 0, 0, 0]} />
                    <Bar dataKey="remaining" fill="#E8E5DF" name="Remaining" stackId="a" radius={[0, 6, 6, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </ChartErrorBoundary>
            )}
          </ClayCard>
        </motion.div>

        {/* Questions Per Day */}
        <motion.div variants={item}>
          <ClayCard>
            <h3 className="font-semibold mb-4" style={{ color: '#302E35' }}>Questions Solved Per Day</h3>
            {solvedPerDay.length === 0 ? (
              <p className="text-sm text-center py-8" style={{ color: '#77727D' }}>
                No activity data yet. Start solving questions!
              </p>
            ) : (
              <ChartErrorBoundary fallbackTitle="Questions Solved Chart">
                <ResponsiveContainer width="100%" height={200}>
                  <BarChart data={solvedPerDay}>
                    <CartesianGrid strokeDasharray="3 3" stroke="rgba(0,0,0,0.06)" />
                    <XAxis dataKey="date" tick={{ fill: '#77727D', fontSize: 10 }} />
                    <YAxis tick={{ fill: '#77727D', fontSize: 12 }} />
                    <Tooltip />
                    <Bar dataKey="solved" fill="#D1C5F4" name="Solved" radius={[8, 8, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </ChartErrorBoundary>
            )}
          </ClayCard>
        </motion.div>

        {/* XP Over Time */}
        <motion.div variants={item}>
          <ClayCard>
            <h3 className="font-semibold mb-4" style={{ color: '#302E35' }}>XP Growth</h3>
            {xpOverTime.length === 0 ? (
              <p className="text-sm text-center py-8" style={{ color: '#77727D' }}>
                No XP data yet. Complete questions to earn XP!
              </p>
            ) : (
              <ChartErrorBoundary fallbackTitle="XP Growth Chart">
                <ResponsiveContainer width="100%" height={200}>
                  <AreaChart data={xpOverTime}>
                    <CartesianGrid strokeDasharray="3 3" stroke="rgba(0,0,0,0.06)" />
                    <XAxis dataKey="date" tick={{ fill: '#77727D', fontSize: 10 }} />
                    <YAxis tick={{ fill: '#77727D', fontSize: 12 }} />
                    <Tooltip />
                    <Area type="monotone" dataKey="xp" fill="#D1C5F4" stroke="#8A6FD8" name="Total XP" />
                  </AreaChart>
                </ResponsiveContainer>
              </ChartErrorBoundary>
            )}
          </ClayCard>
        </motion.div>

        {/* Revision Stats */}
        <motion.div variants={item}>
          <ClayCard>
            <h3 className="font-semibold mb-4" style={{ color: '#302E35' }}>Revision Completion</h3>
            {revisions.length === 0 ? (
              <p className="text-sm text-center py-8" style={{ color: '#77727D' }}>
                No revisions yet. Add questions to revision from the Questions page.
              </p>
            ) : (
              <ChartErrorBoundary fallbackTitle="Revision Completion Chart">
                <ResponsiveContainer width="100%" height={200}>
                  <PieChart>
                    <Pie
                      data={revisionData}
                      cx="50%"
                      cy="50%"
                      innerRadius={40}
                      outerRadius={70}
                      dataKey="value"
                      paddingAngle={3}
                    >
                      {revisionData.map(entry => (
                        <Cell key={entry.name} fill={entry.color} />
                      ))}
                    </Pie>
                    <Tooltip />
                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              </ChartErrorBoundary>
            )}
          </ClayCard>
        </motion.div>

        {/* Streak History */}
        <motion.div variants={item}>
          <ClayCard>
            <h3 className="font-semibold mb-4" style={{ color: '#302E35' }}>Daily Activity</h3>
            {streakData.length === 0 ? (
              <p className="text-sm text-center py-8" style={{ color: '#77727D' }}>
                No streak data yet. Start your daily missions!
              </p>
            ) : (
              <ChartErrorBoundary fallbackTitle="Daily Activity Chart">
                <ResponsiveContainer width="100%" height={200}>
                  <LineChart data={streakData}>
                    <CartesianGrid strokeDasharray="3 3" stroke="rgba(0,0,0,0.06)" />
                    <XAxis dataKey="date" tick={{ fill: '#77727D', fontSize: 10 }} />
                    <YAxis tick={{ fill: '#77727D', fontSize: 12 }} />
                    <Tooltip />
                    <Line type="monotone" dataKey="questions" stroke="#F2B8A8" strokeWidth={2} name="Questions" dot={{ fill: '#F2B8A8' }} />
                  </LineChart>
                </ResponsiveContainer>
              </ChartErrorBoundary>
            )}
          </ClayCard>
        </motion.div>

        {/* Focus Sessions Analytics */}
        <motion.div variants={item} className="lg:col-span-2">
          <ClayCard>
            <div className="flex items-center gap-2 mb-4">
              <Timer size={18} color="#D1C5F4" />
              <h3 className="font-semibold" style={{ color: '#302E35' }}>Focus Sessions & Deep Work</h3>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div className="p-4 rounded-2xl bg-[#F8F5EF] text-center">
                <div className="text-xs text-[#77727D] font-semibold mb-1">Total Focus Sessions</div>
                <div className="text-2xl font-bold text-[#302E35]">{focusStats?.totalSessions ?? 0}</div>
              </div>
              <div className="p-4 rounded-2xl bg-[#F8F5EF] text-center">
                <div className="text-xs text-[#77727D] font-semibold mb-1">Total Focus Time</div>
                <div className="text-2xl font-bold text-[#302E35]">
                  {Math.round((focusStats?.totalDurationSeconds ?? 0) / 60)} mins
                </div>
              </div>
              <div className="p-4 rounded-2xl bg-[#F8F5EF] text-center">
                <div className="text-xs text-[#77727D] font-semibold mb-1">Average Session Duration</div>
                <div className="text-2xl font-bold text-[#302E35]">
                  {Math.round((focusStats?.averageDurationSeconds ?? 0) / 60)} mins
                </div>
              </div>
            </div>
          </ClayCard>
        </motion.div>
      </div>
    </motion.div>
  );
}
