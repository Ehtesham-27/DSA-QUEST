import { motion } from 'framer-motion';
import {
  LockKeyhole, Trophy, Swords, CircleCheck, Flame,
  Zap, Target, Code2, ChartNoAxesCombined, RefreshCw, Crown
} from 'lucide-react';
import { ClayCard, ClayIconBox } from '../components/ui/ClayComponents';
import { useApp } from '../hooks/useAppState';

const container = { hidden: {}, show: { transition: { staggerChildren: 0.08 } } };
const item = { hidden: { opacity: 0, scale: 0.9 }, show: { opacity: 1, scale: 1 } };

const achievementIcons: Record<string, React.ComponentType<{ size?: number; color?: string; strokeWidth?: number }>> = {
  'first-blood': Swords,
  'perfect-day': CircleCheck,
  'seven-day-warrior': Flame,
  'speed-runner': Zap,
  'hard-mode': Target,
  'array-conqueror': Code2,
  'halfway-hero': ChartNoAxesCombined,
  'revision-champion': RefreshCw,
  'dsa-master': Crown,
};

const achievementColors: Record<string, string> = {
  'first-blood': '#F2B8A8',
  'perfect-day': '#F4D99D',
  'seven-day-warrior': '#E58D8D',
  'speed-runner': '#BBD5ED',
  'hard-mode': '#D1C5F4',
  'array-conqueror': '#B9D8C5',
  'halfway-hero': '#F2B8A8',
  'revision-champion': '#BBD5ED',
  'dsa-master': '#F4D99D',
};

export default function Achievements() {
  const { state } = useApp();
  const { achievements = [] } = state || {};

  const unlocked = achievements.filter(a => a.unlocked).length;

  return (
    <motion.div variants={container} initial="hidden" animate="show" className="space-y-6">
      <motion.div variants={item} className="flex items-center gap-3">
        <ClayIconBox icon={Trophy} color="#F4D99D" size={24} boxSize="w-12 h-12" />
        <div>
          <h1 className="text-3xl font-bold" style={{ color: '#302E35' }}>Achievements</h1>
          <p className="mt-1" style={{ color: '#77727D' }}>
            {unlocked}/{achievements.length} unlocked — keep pushing!
          </p>
        </div>
      </motion.div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {achievements.map(a => {
          const IconComp = achievementIcons[a.id] || Trophy;
          return (
            <motion.div key={a.id} variants={item}>
              <ClayCard
                color={a.unlocked ? achievementColors[a.id] || '#B9D8C5' : '#E8E5DF'}
                className="text-center relative overflow-hidden"
              >
                {!a.unlocked && (
                  <div className="absolute top-3 right-3 px-2 py-1 rounded-xl bg-black/5 flex items-center gap-1 z-10 text-[10px] font-semibold text-[#77727D]">
                    <LockKeyhole size={12} />
                    <span>Locked</span>
                  </div>
                )}

                {/* Badge */}
                <div
                  className="w-16 h-16 rounded-3xl flex items-center justify-center mx-auto mb-3"
                  style={{
                    background: a.unlocked
                      ? 'rgba(255,255,255,0.65)'
                      : 'rgba(0,0,0,0.05)',
                    boxShadow: a.unlocked
                      ? '0 4px 12px rgba(0,0,0,0.08), inset 0 1px 3px rgba(255,255,255,0.7), inset 0 -1px 2px rgba(0,0,0,0.04)'
                      : 'inset 0 2px 4px rgba(0,0,0,0.06)',
                  }}
                >
                  <IconComp size={28} color={a.unlocked ? '#302E35' : '#77727D'} strokeWidth={1.8} />
                </div>

                <h3 className="font-bold mb-1" style={{ color: '#302E35' }}>{a.name}</h3>
                <p className="text-xs mb-2" style={{ color: '#302E35', opacity: 0.7 }}>
                  {a.description}
                </p>

                {a.unlocked && a.unlockedAt && (
                  <span className="text-[10px]" style={{ color: '#302E35', opacity: 0.5 }}>
                    Unlocked {new Date(a.unlockedAt).toLocaleDateString()}
                  </span>
                )}
              </ClayCard>
            </motion.div>
          );
        })}
      </div>
    </motion.div>
  );
}
