import { useMemo, useState, useEffect } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import {
  Map as MapIcon,
  ChevronDown,
  ChevronUp,
  CircleCheck,
  CircleDashed,
  Lightbulb,
  Clock,
  Sparkles,
  AlertCircle,
  CheckCircle2,
  ArrowRight,
  BarChart2,
  Zap,
  ExternalLink,
  Sliders,
} from 'lucide-react';
import { ClayCard, ClayButton, ClayBadge, ClayProgress, DifficultyBadge } from '../components/ui/ClayComponents';
import { useApp } from '../hooks/useAppState';
import { useAuth } from '../hooks/useAuth';
import { roadmapApi } from '../services/api/roadmapApi';
import type { RoadmapOverviewResponse, RoadmapPreviewResponse, ReplanProposalResponse } from '../services/api/types';

const container = { hidden: {}, show: { transition: { staggerChildren: 0.05 } } };
const item = { hidden: { opacity: 0, y: 12 }, show: { opacity: 1, y: 0 } };

const topicColors = [
  '#F2B8A8', '#B9D8C5', '#D1C5F4', '#F4D99D', '#BBD5ED', '#E58D8D',
  '#A8DADC', '#F3C68F', '#C8B6E2', '#A3E4D7', '#FAD7A0', '#D7BDE2',
  '#A9DFBF', '#EDBB99', '#D2B4DE', '#AED6F1', '#A2D9CE', '#F9E79F',
  '#F5CBA7', '#D5DBDB', '#ABB2B9', '#B2BABB', '#F5B7B1', '#D4E6F1',
  '#D5F5E3', '#FCF3CF', '#EBDEF0', '#E8F8F5'
];

const PRESET_DURATIONS = [
  { days: 15, label: '15 Days', subtitle: 'Hardcore Sprint' },
  { days: 30, label: '30 Days', subtitle: 'Intensive Track' },
  { days: 45, label: '45 Days', subtitle: 'Standard Prep' },
  { days: 60, label: '60 Days', subtitle: 'Balanced Pace' },
  { days: 90, label: '90 Days', subtitle: 'Mastery Path' },
];

export default function Roadmap() {
  const { state, refreshAllData, setActiveRoadmapState } = useApp();
  const { questions, roadmap } = state;
  const { isAuthenticated } = useAuth();

  // Active Roadmap State
  const [activeRoadmap, setActiveRoadmap] = useState<RoadmapOverviewResponse | null>(null);

  // Configuration & Preview State
  const [selectedDays, setSelectedDays] = useState<number>(30);
  const [isCustomDays, setIsCustomDays] = useState(false);
  const [customDaysInput, setCustomDaysInput] = useState<string>('30');
  const [previewData, setPreviewData] = useState<RoadmapPreviewResponse | null>(null);
  const [loadingPreview, setLoadingPreview] = useState(false);
  const [creatingRoadmap, setCreatingRoadmap] = useState(false);
  const [showPreviewModal, setShowPreviewModal] = useState(false);

  // Adaptive Replanning State
  const [replanProposal, setReplanProposal] = useState<ReplanProposalResponse | null>(null);
  const [loadingProposal, setLoadingProposal] = useState(false);
  const [showReplanModal, setShowReplanModal] = useState(false);
  const [extendDaysChoice, setExtendDaysChoice] = useState<number>(10);
  const [replanReason, setReplanReason] = useState<string>('Adjusting pace to ensure thorough understanding');
  const [acceptingReplan, setAcceptingReplan] = useState(false);
  const [replanSuccessMessage, setReplanSuccessMessage] = useState<string | null>(null);

  // Curriculum Expansion
  const [expandedTopic, setExpandedTopic] = useState<number | null>(null);

  // Load Active Roadmap from Backend
  const fetchActiveRoadmap = async () => {
    if (!isAuthenticated) return;
    try {
      const active = await roadmapApi.getActiveRoadmap();
      setActiveRoadmap(active);
    } catch {
      setActiveRoadmap(null);
    }
  };

  useEffect(() => {
    fetchActiveRoadmap();
  }, [isAuthenticated]);

  // Request Preview for Selected Duration
  const handlePreview = async (days: number) => {
    setLoadingPreview(true);
    try {
      const res = await roadmapApi.previewSchedule({
        durationDays: days,
        startDate: new Date().toISOString().split('T')[0],
      });
      setPreviewData(res);
      setShowPreviewModal(true);
    } catch (err) {
      console.error('Failed to load schedule preview:', err);
      // Fallback local preview
      const dailyAvg = +(403 / days).toFixed(1);
      setPreviewData({
        durationDays: days,
        totalQuestions: 403,
        dailyAverage: dailyAvg,
        topicDistribution: {},
        difficultyDistribution: { Easy: 135, Medium: 215, Hard: 53 },
        schedule: [
          { dayNumber: 1, date: new Date().toISOString().split('T')[0], totalQuestions: Math.ceil(dailyAvg), topics: ['Arrays'] },
          { dayNumber: days, date: new Date(Date.now() + days * 86400000).toISOString().split('T')[0], totalQuestions: Math.floor(dailyAvg), topics: ['Dynamic Programming'] }
        ]
      });
      setShowPreviewModal(true);
    } finally {
      setLoadingPreview(false);
    }
  };

  // Create Active Roadmap
  const handleCreateRoadmap = async () => {
    const days = previewData?.durationDays || (isCustomDays ? parseInt(customDaysInput, 10) || 30 : selectedDays);
    const startDateStr = new Date().toISOString().split('T')[0];
    setActiveRoadmapState(days, startDateStr);
    setCreatingRoadmap(true);
    try {
      const created = await roadmapApi.createRoadmap({
        name: `Personalized ${days}-Day DSA Plan`,
        durationDays: days,
        startDate: startDateStr,
      });
      setActiveRoadmap(created);
      await refreshAllData();
      setShowPreviewModal(false);
      setReplanSuccessMessage(`Your personalized ${days}-day roadmap has been initialized!`);
      setTimeout(() => setReplanSuccessMessage(null), 5000);
    } catch (err) {
      console.error('Failed to create roadmap:', err);
      // If offline or unauthenticated, simulate locally
      const finishDate = new Date(Date.now() + days * 86400000).toISOString().split('T')[0];
      const localOverview: RoadmapOverviewResponse = {
        id: 1,
        name: `Personalized ${days}-Day DSA Sprint`,
        startDate: startDateStr,
        durationDays: days,
        targetEndDate: finishDate,
        projectedFinishDate: finishDate,
        status: 'ACTIVE',
        scheduleVersion: 1,
        totalQuestions: questions.length || 403,
        completedQuestions: questions.filter(q => q.status === 'Done').length,
        progressPercentage: Math.round((questions.filter(q => q.status === 'Done').length / (questions.length || 403)) * 100),
        paceStatus: 'ON_TRACK',
        daysAheadOrBehind: 0,
        dailyTarget: Math.round((questions.length || 403) / days) || 1,
        createdAt: new Date().toISOString(),
        updatedAt: new Date().toISOString(),
      };
      setActiveRoadmapState(days, startDateStr);
      setActiveRoadmap(localOverview);
      setShowPreviewModal(false);
    } finally {
      setCreatingRoadmap(false);
    }
  };

  // Trigger Replan Proposal Fetch
  const handleCheckReplan = async () => {
    if (!activeRoadmap) return;
    setLoadingProposal(true);
    try {
      const proposal = await roadmapApi.getReplanProposal(activeRoadmap.id);
      setReplanProposal(proposal);
      setExtendDaysChoice(proposal.daysBehindOrAhead > 0 ? proposal.daysBehindOrAhead + 3 : 7);
      setShowReplanModal(true);
    } catch (err) {
      console.error('Failed to get replan proposal:', err);
      // Local fallback proposal
      setReplanProposal({
        roadmapId: activeRoadmap.id,
        statusAssessment: activeRoadmap.paceStatus === 'BEHIND' ? 'BEHIND' : 'ON_TRACK',
        daysBehindOrAhead: activeRoadmap.daysAheadOrBehind,
        recommendedAction: 'Extend roadmap by 7-10 days to balance daily workload',
        proposalMessage: 'Based on your current solved velocity, extending your roadmap ensures consistent practice without burnout.',
        revisedDurationDays: activeRoadmap.durationDays + 10,
        revisedDailyTarget: Math.max(1, Math.round(activeRoadmap.totalQuestions / (activeRoadmap.durationDays + 10))),
      });
      setShowReplanModal(true);
    } finally {
      setLoadingProposal(false);
    }
  };

  // Accept Adaptive Replan
  const handleAcceptReplan = async () => {
    if (!activeRoadmap) return;
    setAcceptingReplan(true);
    try {
      const updated = await roadmapApi.acceptReplan(activeRoadmap.id, {
        extendDays: extendDaysChoice,
        reason: replanReason,
        revisedDailyTarget: Math.max(1, Math.round(activeRoadmap.totalQuestions / (activeRoadmap.durationDays + extendDaysChoice))),
      });
      setActiveRoadmap(updated);
      setActiveRoadmapState(updated.durationDays, updated.startDate);
      await refreshAllData();
      setShowReplanModal(false);
      setReplanSuccessMessage(`Roadmap successfully replanned! Version updated to v${updated.scheduleVersion}.`);
      setTimeout(() => setReplanSuccessMessage(null), 5000);
    } catch (err) {
      console.error('Failed to accept replan:', err);
      // Fallback local update
      const newDuration = activeRoadmap.durationDays + extendDaysChoice;
      setActiveRoadmapState(newDuration, activeRoadmap.startDate);
      setActiveRoadmap(prev => prev ? ({
        ...prev,
        durationDays: newDuration,
        scheduleVersion: prev.scheduleVersion + 1,
        dailyTarget: Math.max(1, Math.round(prev.totalQuestions / newDuration)),
        paceStatus: 'ON_TRACK',
      }) : null);
      setShowReplanModal(false);
      setReplanSuccessMessage(`Roadmap adjusted by +${extendDaysChoice} days.`);
      setTimeout(() => setReplanSuccessMessage(null), 5000);
    } finally {
      setAcceptingReplan(false);
    }
  };

  // 28 Topics Aggregated Data
  const topicData = useMemo(() => {
    return roadmap.map((r, i) => {
      const topicQs = questions.filter(q => q.topic === r.topic);
      const done = topicQs.filter(q => q.status === 'Done').length;
      const total = topicQs.length;
      const pct = total > 0 ? Math.round((done / total) * 100) : 0;

      // Group by section
      const sectionMap = new Map<string, typeof topicQs>();
      topicQs.forEach(q => {
        if (!sectionMap.has(q.section)) sectionMap.set(q.section, []);
        sectionMap.get(q.section)!.push(q);
      });

      return {
        ...r,
        questions: topicQs,
        done,
        total,
        pct,
        sectionMap: sectionMap,
        color: topicColors[i % topicColors.length],
      };
    });
  }, [questions, roadmap]);

  const totalSolved = useMemo(() => questions.filter(q => q.status === 'Done').length, [questions]);
  const totalQuestionsCount = questions.length || 403;

  return (
    <motion.div variants={container} initial="hidden" animate="show" className="space-y-6">
      {/* Header */}
      <motion.div variants={item} className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div
            className="w-12 h-12 rounded-2xl flex items-center justify-center flex-shrink-0"
            style={{
              background: '#B9D8C5',
              boxShadow: '0 4px 12px rgba(185,216,197,0.5), inset 0 1px 2px rgba(255,255,255,0.7)',
            }}
          >
            <MapIcon size={24} color="#302E35" strokeWidth={2} />
          </div>
          <div>
            <h1 className="text-3xl font-bold" style={{ color: '#302E35' }}>Hybrid Personalized Roadmap</h1>
            <p className="mt-0.5 text-sm" style={{ color: '#77727D' }}>
              Adaptive duration scheduling & master progression across all 28 topics (403 problems).
            </p>
          </div>
        </div>
      </motion.div>

      {/* Success Banner */}
      <AnimatePresence>
        {replanSuccessMessage && (
          <motion.div
            initial={{ opacity: 0, y: -10 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -10 }}
            className="p-4 rounded-2xl bg-emerald-50 border border-emerald-200 text-emerald-800 flex items-center gap-2 text-sm font-medium"
          >
            <CheckCircle2 size={18} className="text-emerald-600 flex-shrink-0" />
            <span>{replanSuccessMessage}</span>
          </motion.div>
        )}
      </AnimatePresence>

      {/* ACTIVE ROADMAP DASHBOARD (If initialized) */}
      {activeRoadmap && (
        <motion.div variants={item}>
          <ClayCard className="border-2 border-[#B9D8C5] shadow-md !p-5">
            <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 mb-4">
              <div>
                <div className="flex items-center gap-2 flex-wrap mb-1">
                  <h2 className="text-xl font-bold text-[#302E35]">{activeRoadmap.name}</h2>
                  <ClayBadge color="#D1C5F4">v{activeRoadmap.scheduleVersion}</ClayBadge>
                  {activeRoadmap.paceStatus === 'ON_TRACK' && (
                    <ClayBadge color="#B9D8C5" className="text-emerald-800">
                      <CheckCircle2 size={12} className="inline mr-1" /> On Track
                    </ClayBadge>
                  )}
                  {activeRoadmap.paceStatus === 'AHEAD' && (
                    <ClayBadge color="#BBD5ED" className="text-blue-800">
                      <Zap size={12} className="inline mr-1" /> Ahead ({Math.abs(activeRoadmap.paceVariance ?? (activeRoadmap as any).daysAheadOrBehind ?? 0)}d)
                    </ClayBadge>
                  )}
                  {activeRoadmap.paceStatus === 'BEHIND' && (
                    <ClayBadge color="#F2B8A8" className="text-rose-800">
                      <AlertCircle size={12} className="inline mr-1" /> Behind ({Math.abs(activeRoadmap.paceVariance ?? (activeRoadmap as any).daysAheadOrBehind ?? 0)}d)
                    </ClayBadge>
                  )}
                </div>
                <p className="text-xs text-[#77727D]">
                  Started {activeRoadmap.startDate} • Target Finish: {activeRoadmap.targetEndDate} • Projected: {activeRoadmap.projectedFinishDate || activeRoadmap.targetEndDate || 'On Track'}
                </p>
              </div>

              <div className="flex items-center gap-2">
                <ClayButton
                  size="sm"
                  color="#F8F5EF"
                  onClick={handleCheckReplan}
                  disabled={loadingProposal}
                  className="font-medium"
                >
                  <Sliders size={14} className="mr-1" />
                  {loadingProposal ? 'Assessing...' : 'Adaptive Replan'}
                </ClayButton>
                <ClayButton
                  size="sm"
                  color="#B9D8C5"
                  onClick={() => handlePreview(activeRoadmap.durationDays)}
                >
                  <BarChart2 size={14} className="mr-1" />
                  View Schedule
                </ClayButton>
              </div>
            </div>

            {/* Progress Bar & Summary Stats */}
            <div className="space-y-2">
              <div className="flex justify-between text-xs font-semibold text-[#302E35]">
                <span>Overall Completion</span>
                <span>{activeRoadmap.completedQuestions} / {activeRoadmap.totalQuestions} ({activeRoadmap.progressPercentage}%)</span>
              </div>
              <ClayProgress value={activeRoadmap.progressPercentage} color="#B9D8C5" height={10} />
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 mt-4 pt-4 border-t border-black/5 text-center">
              <div className="p-2 rounded-xl bg-[#F8F5EF]">
                <span className="text-[11px] text-[#77727D] block">Duration</span>
                <span className="text-sm font-bold text-[#302E35]">{activeRoadmap.durationDays} Days</span>
              </div>
              <div className="p-2 rounded-xl bg-[#F8F5EF]">
                <span className="text-[11px] text-[#77727D] block">Daily Target</span>
                <span className="text-sm font-bold text-[#302E35]">
                  ~{activeRoadmap.todayPlannedCount || (activeRoadmap as any).dailyTarget || Math.ceil(activeRoadmap.totalQuestions / (activeRoadmap.durationDays || 30))} Qs/day
                </span>
              </div>
              <div className="p-2 rounded-xl bg-[#F8F5EF]">
                <span className="text-[11px] text-[#77727D] block">Remaining</span>
                <span className="text-sm font-bold text-[#302E35]">
                  {Math.max(0, activeRoadmap.totalQuestions - activeRoadmap.completedQuestions)} Qs
                </span>
              </div>
              <div className="p-2 rounded-xl bg-[#F8F5EF]">
                <span className="text-[11px] text-[#77727D] block">Target Date</span>
                <span className="text-sm font-bold text-[#302E35]">{activeRoadmap.targetEndDate}</span>
              </div>
            </div>
          </ClayCard>
        </motion.div>
      )}

      {/* DURATION CONFIGURATION / GENERATOR CARD */}
      <motion.div variants={item}>
        <ClayCard className="!p-5">
          <div className="flex items-center gap-2 mb-3">
            <Sparkles size={18} className="text-amber-500" />
            <h2 className="text-lg font-bold text-[#302E35]">
              {activeRoadmap ? 'Customize or Switch Roadmap Duration' : 'Choose Your Preparation Duration'}
            </h2>
          </div>
          <p className="text-xs text-[#77727D] mb-4">
            Select a tailored duration to deterministically distribute all 403 problems across topics, algorithms, and patterns without compromising topic order.
          </p>

          {/* Preset Buttons */}
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-5 gap-3 mb-4">
            {PRESET_DURATIONS.map(preset => {
              const isSelected = !isCustomDays && selectedDays === preset.days;
              return (
                <button
                  key={preset.days}
                  type="button"
                  onClick={() => {
                    setIsCustomDays(false);
                    setSelectedDays(preset.days);
                  }}
                  className={`p-3 rounded-2xl text-left transition-all cursor-pointer ${
                    isSelected
                      ? 'bg-[#B9D8C5] shadow-md border-2 border-emerald-600/30'
                      : 'bg-[#F8F5EF] hover:bg-black/5 border border-transparent'
                  }`}
                >
                  <div className="font-bold text-sm text-[#302E35]">{preset.label}</div>
                  <div className="text-[11px] text-[#77727D] mt-0.5">{preset.subtitle}</div>
                  <div className="text-[11px] font-semibold text-emerald-800 mt-2">
                    ~{(403 / preset.days).toFixed(1)} Qs/day
                  </div>
                </button>
              );
            })}
          </div>

          {/* Custom Duration Input & Action Buttons */}
          <div className="flex flex-wrap items-center gap-3 pt-2">
            <button
              type="button"
              onClick={() => setIsCustomDays(true)}
              className={`px-3 py-2 rounded-xl text-xs font-semibold transition-all cursor-pointer ${
                isCustomDays ? 'bg-[#D1C5F4] text-[#302E35]' : 'bg-[#F8F5EF] text-[#77727D] hover:bg-black/5'
              }`}
            >
              Custom Days
            </button>
            {isCustomDays && (
              <div className="flex items-center gap-2">
                <input
                  type="number"
                  min="10"
                  max="180"
                  value={customDaysInput}
                  onChange={e => setCustomDaysInput(e.target.value)}
                  className="w-20 px-3 py-1.5 rounded-xl text-xs font-bold outline-none text-center bg-[#F8F5EF] shadow-inner"
                />
                <span className="text-xs text-[#77727D]">days (10 - 180)</span>
              </div>
            )}

            <div className="ml-auto flex items-center gap-2">
              <ClayButton
                size="sm"
                color="#F8F5EF"
                onClick={() => handlePreview(isCustomDays ? parseInt(customDaysInput, 10) || 30 : selectedDays)}
                disabled={loadingPreview}
              >
                <Clock size={14} className="mr-1" />
                {loadingPreview ? 'Calculating...' : 'Preview Schedule'}
              </ClayButton>
              <ClayButton
                size="sm"
                color="#B9D8C5"
                onClick={handleCreateRoadmap}
                disabled={creatingRoadmap}
              >
                <Sparkles size={14} className="mr-1" />
                {creatingRoadmap ? 'Setting Up...' : activeRoadmap ? 'Switch to this Plan' : 'Activate Roadmap'}
              </ClayButton>
            </div>
          </div>
        </ClayCard>
      </motion.div>

      {/* SECTION: 28-TOPIC CURRICULUM MASTER JOURNEY */}
      <motion.div variants={item} className="pt-2">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h2 className="text-xl font-bold text-[#302E35]">Master Curriculum Path</h2>
            <p className="text-xs text-[#77727D]">
              All 28 progressive DSA stages from the comprehensive catalog ({totalSolved}/{totalQuestionsCount} completed)
            </p>
          </div>
          <ClayBadge color="#B9D8C5">{topicData.length} Stages</ClayBadge>
        </div>

        {/* Vertical Timeline */}
        <div className="relative">
          <div
            className="absolute left-6 top-0 bottom-0 w-1 rounded-full"
            style={{ background: 'rgba(0,0,0,0.06)' }}
          />

          <div className="space-y-4">
            {topicData.map(topic => {
              const isExpanded = expandedTopic === topic.step;
              const isComplete = topic.pct === 100;

              return (
                <motion.div key={topic.step} variants={item} className="relative pl-14">
                  {/* Timeline dot */}
                  <div
                    className="absolute left-4 top-5 w-5 h-5 rounded-full flex items-center justify-center z-10"
                    style={{
                      background: isComplete ? '#69B990' : topic.color,
                      boxShadow: `0 2px 8px ${topic.color}66`,
                    }}
                  >
                    {isComplete ? (
                      <CircleCheck size={13} color="#fff" strokeWidth={2.5} />
                    ) : (
                      <span className="text-[10px] font-bold text-white">{topic.step}</span>
                    )}
                  </div>

                  <ClayCard
                    hoverable
                    onClick={() => setExpandedTopic(isExpanded ? null : topic.step)}
                    className="cursor-pointer"
                    style={{ borderLeft: `4px solid ${topic.color}` }}
                  >
                    <div className="flex items-center justify-between mb-2">
                      <div className="min-w-0 pr-3">
                        <h3 className="font-bold text-sm sm:text-base truncate" style={{ color: '#302E35' }}>
                          Step {topic.step}: {topic.topic}
                        </h3>
                        <p className="text-xs truncate" style={{ color: '#77727D' }}>{topic.sections}</p>
                      </div>
                      <div className="flex items-center gap-2 flex-shrink-0">
                        <span className="text-xs sm:text-sm font-semibold" style={{ color: '#302E35' }}>
                          {topic.done}/{topic.total}
                        </span>
                        {isExpanded ? <ChevronUp size={16} strokeWidth={2} /> : <ChevronDown size={16} strokeWidth={2} />}
                      </div>
                    </div>

                    <ClayProgress value={topic.pct} color={topic.color} height={8} />

                    {topic.whyThisOrder && (
                      <div className="flex items-start gap-1.5 text-xs mt-2.5 font-medium" style={{ color: '#77727D' }}>
                        <Lightbulb size={14} strokeWidth={2} className="flex-shrink-0 mt-0.5 text-amber-600" />
                        <span>{topic.whyThisOrder}</span>
                      </div>
                    )}

                    {isExpanded && (
                      <motion.div
                        initial={{ height: 0, opacity: 0 }}
                        animate={{ height: 'auto', opacity: 1 }}
                        className="mt-4 space-y-3 pt-3 border-t border-black/5"
                      >
                        {Array.from(topic.sectionMap.entries()).map(([section, sectionQs]) => (
                          <div key={section}>
                            <h4 className="text-xs font-bold uppercase tracking-wider mb-2" style={{ color: '#302E35' }}>
                              {section} ({sectionQs.filter(q => q.status === 'Done').length}/{sectionQs.length})
                            </h4>
                            <div className="space-y-1.5">
                              {sectionQs.map(q => (
                                <div
                                  key={q.id}
                                  className="flex items-center gap-2.5 p-2 rounded-xl text-xs"
                                  style={{ background: 'rgba(255,255,255,0.6)' }}
                                >
                                  {q.status === 'Done' ? (
                                    <CircleCheck size={14} className="text-emerald-700 flex-shrink-0" strokeWidth={2} />
                                  ) : (
                                    <CircleDashed size={14} className="text-[#77727D] flex-shrink-0" strokeWidth={2} />
                                  )}
                                  <span
                                    className={`flex-1 font-medium truncate ${q.status === 'Done' ? 'line-through opacity-60' : ''}`}
                                    style={{ color: '#302E35' }}
                                  >
                                    #{q.id} {q.problem}
                                  </span>
                                  {q.pattern && (
                                    <ClayBadge color="#D1C5F4" className="hidden sm:inline-flex text-[10px]">
                                      {q.pattern}
                                    </ClayBadge>
                                  )}
                                  <DifficultyBadge difficulty={q.difficulty} />
                                  {q.link && (
                                    <a
                                      href={q.link}
                                      target="_blank"
                                      rel="noopener noreferrer"
                                      onClick={e => e.stopPropagation()}
                                      className="p-1 rounded-lg hover:bg-black/5 text-[#77727D] hover:text-[#302E35]"
                                      title="Open LeetCode"
                                    >
                                      <ExternalLink size={12} />
                                    </a>
                                  )}
                                </div>
                              ))}
                            </div>
                          </div>
                        ))}
                      </motion.div>
                    )}
                  </ClayCard>
                </motion.div>
              );
            })}
          </div>
        </div>
      </motion.div>

      {/* SCHEDULE PREVIEW MODAL */}
      <AnimatePresence>
        {showPreviewModal && previewData && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs">
            <motion.div
              initial={{ scale: 0.95, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.95, opacity: 0 }}
              className="bg-white rounded-3xl p-6 max-w-xl w-full max-h-[85vh] overflow-y-auto shadow-2xl space-y-4"
            >
              <div className="flex items-center justify-between pb-3 border-b border-black/5">
                <div>
                  <h3 className="text-lg font-bold text-[#302E35]">
                    {previewData.durationDays}-Day Schedule Preview
                  </h3>
                  <p className="text-xs text-[#77727D]">
                    403 problems evenly distributed at ~{previewData.dailyAverage} per day
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setShowPreviewModal(false)}
                  className="p-1.5 rounded-xl hover:bg-black/5 text-[#77727D]"
                >
                  ✕
                </button>
              </div>

              {/* Metric Highlights */}
              <div className="grid grid-cols-3 gap-3 text-center">
                <div className="p-3 rounded-2xl bg-[#F8F5EF]">
                  <span className="text-[11px] text-[#77727D] block">Duration</span>
                  <span className="text-base font-bold text-[#302E35]">{previewData.durationDays} Days</span>
                </div>
                <div className="p-3 rounded-2xl bg-[#B9D8C5]/30">
                  <span className="text-[11px] text-[#77727D] block">Daily Target</span>
                  <span className="text-base font-bold text-emerald-800">~{previewData.dailyAverage} Qs</span>
                </div>
                <div className="p-3 rounded-2xl bg-[#D1C5F4]/30">
                  <span className="text-[11px] text-[#77727D] block">Catalog</span>
                  <span className="text-base font-bold text-purple-900">403 Total</span>
                </div>
              </div>

              {/* Difficulty breakdown */}
              {previewData.difficultyDistribution && (
                <div className="p-3 rounded-2xl bg-[#F8F5EF] space-y-2">
                  <span className="text-xs font-bold text-[#302E35] block">Difficulty Distribution</span>
                  <div className="flex gap-2">
                    <span className="px-2.5 py-1 rounded-xl bg-emerald-100 text-emerald-800 text-xs font-semibold">
                      Easy: {previewData.difficultyDistribution.Easy || 0}
                    </span>
                    <span className="px-2.5 py-1 rounded-xl bg-amber-100 text-amber-800 text-xs font-semibold">
                      Medium: {previewData.difficultyDistribution.Medium || 0}
                    </span>
                    <span className="px-2.5 py-1 rounded-xl bg-rose-100 text-rose-800 text-xs font-semibold">
                      Hard: {previewData.difficultyDistribution.Hard || 0}
                    </span>
                  </div>
                </div>
              )}

              {/* Schedule Milestones or Topic Breakdown */}
              <div className="space-y-2">
                <span className="text-xs font-bold text-[#302E35] block">
                  {previewData.schedule && previewData.schedule.length > 0 ? 'Schedule Milestones' : 'Topic Workload Breakdown'}
                </span>
                <div className="max-h-48 overflow-y-auto space-y-1.5 pr-1">
                  {previewData.schedule && previewData.schedule.length > 0 ? (
                    previewData.schedule.slice(0, 10).map(s => (
                      <div key={s.dayNumber} className="flex items-center justify-between p-2 rounded-xl bg-[#F8F5EF] text-xs">
                        <div className="flex items-center gap-2">
                          <span className="font-bold text-emerald-700">Day {s.dayNumber}</span>
                          <span className="text-[#77727D]">{s.date}</span>
                        </div>
                        <div className="flex items-center gap-2">
                          <span className="text-[#302E35] font-medium">{s.topics.join(', ')}</span>
                          <ClayBadge color="#BBD5ED">{s.totalQuestions} Qs</ClayBadge>
                        </div>
                      </div>
                    ))
                  ) : previewData.topicDistribution ? (
                    Object.entries(previewData.topicDistribution).slice(0, 14).map(([topic, count]) => (
                      <div key={topic} className="flex items-center justify-between p-2 rounded-xl bg-[#F8F5EF] text-xs">
                        <span className="font-bold text-[#302E35]">{topic}</span>
                        <ClayBadge color="#BBD5ED">{count} Problems</ClayBadge>
                      </div>
                    ))
                  ) : null}
                  {previewData.schedule && previewData.schedule.length > 10 && (
                    <p className="text-center text-[11px] text-[#77727D] py-1">
                      + {previewData.schedule.length - 10} more scheduled days through completion
                    </p>
                  )}
                  {!previewData.schedule && previewData.topicDistribution && Object.keys(previewData.topicDistribution).length > 14 && (
                    <p className="text-center text-[11px] text-[#77727D] py-1">
                      + {Object.keys(previewData.topicDistribution).length - 14} more topics scheduled
                    </p>
                  )}
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-3 border-t border-black/5">
                <ClayButton size="sm" color="#F8F5EF" onClick={() => setShowPreviewModal(false)}>
                  Close
                </ClayButton>
                <ClayButton size="sm" color="#B9D8C5" onClick={handleCreateRoadmap} disabled={creatingRoadmap}>
                  {creatingRoadmap ? 'Activating...' : 'Activate This Roadmap'}
                </ClayButton>
              </div>
            </motion.div>
          </div>
        )}
      </AnimatePresence>

      {/* ADAPTIVE REPLAN MODAL */}
      <AnimatePresence>
        {showReplanModal && replanProposal && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs">
            <motion.div
              initial={{ scale: 0.95, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.95, opacity: 0 }}
              className="bg-white rounded-3xl p-6 max-w-lg w-full shadow-2xl space-y-4"
            >
              <div className="flex items-center justify-between pb-3 border-b border-black/5">
                <div className="flex items-center gap-2">
                  <Sliders size={20} className="text-purple-600" />
                  <h3 className="text-lg font-bold text-[#302E35]">Adaptive Schedule Replanning</h3>
                </div>
                <button
                  type="button"
                  onClick={() => setShowReplanModal(false)}
                  className="p-1.5 rounded-xl hover:bg-black/5 text-[#77727D]"
                >
                  ✕
                </button>
              </div>

              {/* Assessment Card */}
              <div className="p-3.5 rounded-2xl bg-amber-50 border border-amber-200 text-amber-900 space-y-1 text-xs">
                <div className="font-bold flex items-center gap-1.5">
                  <AlertCircle size={15} className="text-amber-700" />
                  Status Assessment: {replanProposal.statusAssessment}
                </div>
                <p className="leading-relaxed">{replanProposal.proposalMessage}</p>
              </div>

              {/* Recommendation Options */}
              <div className="space-y-3">
                <label className="text-xs font-bold text-[#302E35] block">
                  Select Days Extension:
                </label>
                <div className="grid grid-cols-4 gap-2">
                  {[5, 10, 15, 20].map(days => (
                    <button
                      key={days}
                      type="button"
                      onClick={() => setExtendDaysChoice(days)}
                      className={`p-2.5 rounded-xl text-center text-xs font-bold transition-all cursor-pointer ${
                        extendDaysChoice === days
                          ? 'bg-[#B9D8C5] text-emerald-950 border border-emerald-600/40 shadow-xs'
                          : 'bg-[#F8F5EF] text-[#77727D] hover:bg-black/5'
                      }`}
                    >
                      +{days} Days
                    </button>
                  ))}
                </div>

                {activeRoadmap && (
                  <div className="p-3 rounded-2xl bg-[#F8F5EF] flex items-center justify-between text-xs">
                    <div>
                      <span className="text-[#77727D] block">Revised Duration</span>
                      <span className="font-bold text-[#302E35]">
                        {activeRoadmap.durationDays + extendDaysChoice} Days
                      </span>
                    </div>
                    <ArrowRight size={16} className="text-[#77727D]" />
                    <div>
                      <span className="text-[#77727D] block">New Target Pace</span>
                      <span className="font-bold text-emerald-700">
                        ~{Math.max(1, Math.round(activeRoadmap.totalQuestions / (activeRoadmap.durationDays + extendDaysChoice)))} Qs/day
                      </span>
                    </div>
                  </div>
                )}

                <div>
                  <label className="text-[11px] font-semibold text-[#77727D] block mb-1">
                    Reason for Adjustment (Optional log note):
                  </label>
                  <input
                    type="text"
                    value={replanReason}
                    onChange={e => setReplanReason(e.target.value)}
                    className="w-full px-3 py-2 rounded-xl text-xs outline-none bg-[#F8F5EF] shadow-inner text-[#302E35]"
                    placeholder="e.g., Balancing university midterms or demanding interview schedule"
                  />
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-3 border-t border-black/5">
                <ClayButton size="sm" color="#F8F5EF" onClick={() => setShowReplanModal(false)}>
                  Keep Current Plan
                </ClayButton>
                <ClayButton size="sm" color="#B9D8C5" onClick={handleAcceptReplan} disabled={acceptingReplan}>
                  {acceptingReplan ? 'Applying Replan...' : 'Accept Adaptive Replan'}
                </ClayButton>
              </div>
            </motion.div>
          </div>
        )}
      </AnimatePresence>
    </motion.div>
  );
}
