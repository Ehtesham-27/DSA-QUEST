import { useState, useMemo, useEffect } from 'react';
import { motion } from 'framer-motion';
import { Search, Star, Brain, ChevronDown, ChevronUp } from 'lucide-react';
import { ClayCard, ClayButton, ClayBadge } from '../components/ui/ClayComponents';
import { useApp } from '../hooks/useAppState';
import { getPatterns } from '../services/api/catalogApi';
import type { PatternResponse } from '../services/api/types';

const container = { hidden: {}, show: { transition: { staggerChildren: 0.04 } } };
const item = { hidden: { opacity: 0, y: 15 }, show: { opacity: 1, y: 0 } };

export default function Patterns() {
  const { state, dispatch } = useApp();
  const { patterns } = state;
  const [apiPatterns, setApiPatterns] = useState<PatternResponse[] | null>(null);
  const [search, setSearch] = useState('');
  const [filterTopic, setFilterTopic] = useState('');
  const [expandedId, setExpandedId] = useState<number | null>(null);
  const [showFavOnly, setShowFavOnly] = useState(false);

  useEffect(() => {
    getPatterns()
      .then(res => {
        if (res && res.length > 0) {
          setApiPatterns(res);
        }
      })
      .catch(() => {
        // Fallback to local state.patterns
      });
  }, []);

  const displayPatterns = useMemo(() => {
    if (apiPatterns && apiPatterns.length > 0) {
      const favMap = new Map(patterns.map(p => [p.pattern, p.isFavorite]));
      return apiPatterns.map(ap => ({
        id: ap.id,
        topic: ap.topic || (ap as any).topicName || 'General',
        pattern: ap.pattern || '',
        recognitionClues: ap.recognitionClues || '',
        coreIdea: ap.coreIdea || '',
        typicalComplexity: ap.typicalComplexity || 'O(n)',
        isFavorite: !!favMap.get(ap.pattern),
      }));
    }
    return patterns;
  }, [apiPatterns, patterns]);

  const topics = useMemo(() => {
    const validTopics = displayPatterns.map(p => p.topic).filter(Boolean);
    return Array.from(new Set(validTopics)).sort();
  }, [displayPatterns]);

  const filtered = useMemo(() => {
    let result = [...displayPatterns];
    if (search) {
      const s = search.toLowerCase();
      result = result.filter(p =>
        (p.pattern || '').toLowerCase().includes(s) ||
        (p.topic || '').toLowerCase().includes(s) ||
        (p.coreIdea || '').toLowerCase().includes(s) ||
        (p.recognitionClues || '').toLowerCase().includes(s)
      );
    }
    if (filterTopic) result = result.filter(p => p.topic === filterTopic);
    if (showFavOnly) result = result.filter(p => p.isFavorite);
    return result;
  }, [displayPatterns, search, filterTopic, showFavOnly]);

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
          <Brain size={24} color="#302E35" strokeWidth={2} />
        </div>
        <div>
          <h1 className="text-3xl font-bold" style={{ color: '#302E35' }}>Pattern Library</h1>
          <p className="mt-0.5 text-sm" style={{ color: '#77727D' }}>
            All 29 core algorithmic patterns from the authentic cheatsheet.
          </p>
        </div>
      </motion.div>

      {/* Filters */}
      <motion.div variants={item}>
        <ClayCard>
          <div className="flex flex-wrap gap-3">
            <div className="relative flex-1 min-w-[200px]">
              <Search size={16} strokeWidth={2} className="absolute left-3.5 top-1/2 -translate-y-1/2" style={{ color: '#77727D' }} />
              <input
                type="text"
                placeholder="Search recognition clues, patterns, or complexity..."
                value={search}
                onChange={e => setSearch(e.target.value)}
                className="w-full pl-10 pr-4 py-2.5 rounded-2xl text-sm outline-none"
                style={{ background: '#F8F5EF', boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)' }}
              />
            </div>
            <select
              value={filterTopic}
              onChange={e => setFilterTopic(e.target.value)}
              className="px-3.5 py-2.5 rounded-2xl text-sm outline-none cursor-pointer"
              style={{ background: '#F8F5EF', boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)' }}
            >
              <option value="">All Topics</option>
              {topics.map(t => <option key={t} value={t}>{t}</option>)}
            </select>
            <ClayButton
              size="sm"
              color={showFavOnly ? '#F4D99D' : '#F8F5EF'}
              onClick={() => setShowFavOnly(!showFavOnly)}
            >
              <Star size={14} strokeWidth={2} fill={showFavOnly ? '#E9B95B' : 'none'} color={showFavOnly ? '#E9B95B' : '#77727D'} />
              <span>{showFavOnly ? 'Showing Favorites' : 'Favorites'}</span>
            </ClayButton>
          </div>
        </ClayCard>
      </motion.div>

      {/* Pattern Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {filtered.map(p => {
          const isExpanded = expandedId === p.id;
          return (
            <motion.div key={p.id} variants={item}>
              <ClayCard
                hoverable
                onClick={() => setExpandedId(isExpanded ? null : p.id)}
                className="cursor-pointer"
              >
                <div className="flex items-start justify-between gap-3 mb-2">
                  <div className="flex items-center gap-2.5 min-w-0">
                    <div className="w-8 h-8 rounded-xl bg-[#D1C5F4] flex items-center justify-center flex-shrink-0">
                      <Brain size={16} color="#302E35" strokeWidth={2} />
                    </div>
                    <div className="min-w-0">
                      <h3 className="font-bold text-sm truncate" style={{ color: '#302E35' }}>{p.pattern}</h3>
                      <ClayBadge color="#BBD5ED">{p.topic}</ClayBadge>
                    </div>
                  </div>
                  <div className="flex items-center gap-1.5 flex-shrink-0">
                    <button
                      type="button"
                      onClick={e => {
                        e.stopPropagation();
                        dispatch({ type: 'TOGGLE_PATTERN_FAVORITE', payload: p.id });
                      }}
                      className="p-1.5 rounded-lg hover:bg-black/5 cursor-pointer"
                      title={p.isFavorite ? 'Remove from favorites' : 'Add to favorites'}
                    >
                      <Star size={16} strokeWidth={2} fill={p.isFavorite ? '#E9B95B' : 'none'} color={p.isFavorite ? '#E9B95B' : '#77727D'} />
                    </button>
                    {isExpanded ? <ChevronUp size={16} strokeWidth={2} /> : <ChevronDown size={16} strokeWidth={2} />}
                  </div>
                </div>

                <p className="text-xs mb-2 leading-relaxed" style={{ color: '#77727D' }}>
                  <strong className="text-[#302E35]">Spot it when:</strong> {p.recognitionClues}
                </p>

                {isExpanded && (
                  <motion.div
                    initial={{ height: 0, opacity: 0 }}
                    animate={{ height: 'auto', opacity: 1 }}
                    className="mt-3 space-y-2 pt-2 border-t border-black/5"
                  >
                    <div className="p-3 rounded-2xl" style={{ background: '#F8F5EF' }}>
                      <label className="text-[11px] font-bold uppercase tracking-wider block mb-1 text-[#77727D]">Core Idea</label>
                      <p className="text-xs leading-relaxed" style={{ color: '#302E35' }}>{p.coreIdea}</p>
                    </div>
                    <div className="p-3 rounded-2xl flex items-center justify-between" style={{ background: '#F8F5EF' }}>
                      <label className="text-[11px] font-bold uppercase tracking-wider text-[#77727D]">Typical Complexity</label>
                      <span className="text-xs font-mono font-bold px-2.5 py-1 rounded-xl bg-white shadow-xs" style={{ color: '#302E35' }}>
                        {p.typicalComplexity}
                      </span>
                    </div>
                  </motion.div>
                )}
              </ClayCard>
            </motion.div>
          );
        })}
      </div>
    </motion.div>
  );
}
