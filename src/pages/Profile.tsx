import { useState, useMemo } from 'react';
import { motion } from 'framer-motion';
import {
  Calendar, Flame, Zap, Trophy,
  LogOut, CheckCircle2, ShieldCheck, Edit3, Target, UserRound
} from 'lucide-react';
import {
  ClayCard, ClayButton, ClayProgress, ClayBadge,
  ClayIconBox, UserAvatarIcon
} from '../components/ui/ClayComponents';
import { useAuth } from '../hooks/useAuth';
import { useApp } from '../hooks/useAppState';
import { getTotalXP, getCurrentLevel } from '../services/xpService';
import { getStreakInfo } from '../services/achievementService';
import { AVATAR_OPTIONS, type AvatarId } from '../types/auth';

const container = { hidden: {}, show: { transition: { staggerChildren: 0.05 } } };
const item = { hidden: { opacity: 0, y: 15 }, show: { opacity: 1, y: 0 } };

export default function Profile() {
  const { user, updateProfile, logout } = useAuth();
  const { state } = useApp();
  const { questions, xpTransactions, streakHistory, achievements } = state;

  const [isEditing, setIsEditing] = useState(false);
  const [fullName, setFullName] = useState(user?.fullName || '');
  const [avatar, setAvatar] = useState<AvatarId>((user?.avatar as AvatarId) || 'warrior');
  const [dailyGoal, setDailyGoal] = useState(user?.dailyGoal || 6);
  const [saveSuccess, setSaveSuccess] = useState(false);

  const totalXP = useMemo(() => getTotalXP(xpTransactions), [xpTransactions]);
  const level = useMemo(() => getCurrentLevel(totalXP), [totalXP]);
  const streak = useMemo(() => getStreakInfo(streakHistory), [streakHistory]);
  const solvedCount = useMemo(() => questions.filter(q => q.status === 'Done').length, [questions]);
  const unlockedAchievements = useMemo(() => achievements.filter(a => a.unlocked).length, [achievements]);

  const activeAvatarObj = AVATAR_OPTIONS.find(a => a.id === (user?.avatar || 'warrior')) || AVATAR_OPTIONS[0];

  async function handleSave() {
    await updateProfile({
      fullName: fullName.trim(),
      avatar,
      dailyGoal,
    });
    setIsEditing(false);
    setSaveSuccess(true);
    setTimeout(() => setSaveSuccess(false), 3000);
  }

  if (!user) return null;

  return (
    <motion.div variants={container} initial="hidden" animate="show" className="space-y-6 max-w-4xl mx-auto">
      {/* Header */}
      <motion.div variants={item} className="flex justify-between items-center flex-wrap gap-4">
        <div className="flex items-center gap-3">
          <ClayIconBox icon={UserRound} color="#F2B8A8" size={24} boxSize="w-12 h-12" />
          <div>
            <h1 className="text-3xl font-bold" style={{ color: '#302E35' }}>
              Warrior Profile
            </h1>
            <p className="text-sm mt-1" style={{ color: '#77727D' }}>
              Your personal DSA battle credentials & stats
            </p>
          </div>
        </div>
        <div className="flex gap-2">
          {!isEditing ? (
            <ClayButton size="sm" color="#BBD5ED" onClick={() => setIsEditing(true)}>
              <Edit3 size={14} className="inline mr-1" /> Edit Profile
            </ClayButton>
          ) : (
            <ClayButton size="sm" color="#B9D8C5" onClick={handleSave}>
              <CheckCircle2 size={14} className="inline mr-1" /> Save Changes
            </ClayButton>
          )}
          <ClayButton size="sm" color="#E58D8D" textColor="#fff" onClick={logout}>
            <LogOut size={14} className="inline mr-1" /> Sign Out
          </ClayButton>
        </div>
      </motion.div>

      {saveSuccess && (
        <motion.div
          initial={{ opacity: 0, y: -10 }}
          animate={{ opacity: 1, y: 0 }}
          className="p-3.5 rounded-2xl text-xs font-semibold flex items-center gap-2"
          style={{ background: '#B9D8C555', color: '#1B5E20', border: '1px solid #69B99066' }}
        >
          <CheckCircle2 size={16} />
          Profile updated successfully!
        </motion.div>
      )}

      {/* Main Hero Card */}
      <motion.div variants={item}>
        <ClayCard className="!p-8">
          <div className="flex flex-col sm:flex-row items-center sm:items-start gap-6 text-center sm:text-left">
            {/* Avatar Badge */}
            <div
              className="w-24 h-24 rounded-3xl flex items-center justify-center flex-shrink-0 shadow-lg relative"
              style={{
                background: activeAvatarObj.color,
                boxShadow: '0 8px 24px rgba(0,0,0,0.08), inset 0 2px 4px rgba(255,255,255,0.7)',
              }}
            >
              <UserAvatarIcon avatar={user.avatar || 'warrior'} size={44} strokeWidth={2} />
              <div
                className="absolute -bottom-2 -right-2 px-2 py-0.5 rounded-lg text-[10px] font-bold"
                style={{ background: '#302E35', color: '#fff' }}
              >
                Lv.{level.level}
              </div>
            </div>

            <div className="flex-1 min-w-0">
              <div className="flex items-center justify-center sm:justify-start gap-3 flex-wrap mb-1">
                <h2 className="text-2xl font-bold" style={{ color: '#302E35' }}>
                  {user.fullName}
                </h2>
                <ClayBadge color="#D1C5F4">{level.name}</ClayBadge>
              </div>

              <p className="text-xs font-medium" style={{ color: '#77727D' }}>
                @{user.username} • {user.email}
              </p>

              <div className="flex items-center justify-center sm:justify-start gap-4 mt-3 text-xs" style={{ color: '#77727D' }}>
                <span className="flex items-center gap-1.5">
                  <Calendar size={14} /> Member since {user?.createdAt && !isNaN(new Date(user.createdAt).getTime()) ? new Date(user.createdAt).toLocaleDateString() : 'Recently'}
                </span>
                <span className="flex items-center gap-1.5">
                  <Target size={14} /> Goal: {user.dailyGoal || 6} Qs/day
                </span>
              </div>
            </div>
          </div>

          {/* Level Progress */}
          <div className="mt-6 pt-6 border-t border-black/5">
            <div className="flex justify-between items-center text-xs mb-1.5 font-semibold">
              <span style={{ color: '#302E35' }}>Level {level.level}: {level.name}</span>
              <span style={{ color: '#77727D' }}>{level.xpInLevel} / {level.xpForNext || '∞'} XP ({Math.round(level.progress * 100)}%)</span>
            </div>
            <ClayProgress value={level.progress * 100} color="#D1C5F4" height={10} />
          </div>
        </ClayCard>
      </motion.div>

      {/* Edit Form (if active) */}
      {isEditing && (
        <motion.div variants={item}>
          <ClayCard>
            <h3 className="font-bold text-base mb-4" style={{ color: '#302E35' }}>
              Edit Your Profile Information
            </h3>
            <div className="space-y-4">
              <div>
                <label className="text-xs font-bold block mb-1.5" style={{ color: '#302E35' }}>
                  Full Name
                </label>
                <input
                  type="text"
                  value={fullName}
                  onChange={e => setFullName(e.target.value)}
                  className="w-full px-3.5 py-2.5 rounded-2xl text-sm outline-none"
                  style={{ background: '#F8F5EF', boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)' }}
                />
              </div>

              <div>
                <label className="text-xs font-bold block mb-2" style={{ color: '#302E35' }}>
                  Choose Avatar
                </label>
                <div className="grid grid-cols-3 sm:grid-cols-6 gap-2.5">
                  {AVATAR_OPTIONS.map(av => (
                    <button
                      key={av.id}
                      type="button"
                      onClick={() => setAvatar(av.id)}
                      className={`p-2.5 rounded-2xl text-center border-2 transition-all cursor-pointer ${
                        avatar === av.id ? 'border-[#302E35] scale-105 shadow-md' : 'border-transparent'
                      }`}
                      style={{ background: av.color }}
                    >
                      <div className="flex items-center justify-center py-1 mb-1">
                        <UserAvatarIcon avatar={av.id} size={24} />
                      </div>
                      <div className="text-[10px] font-bold text-[#302E35]">{av.label}</div>
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <label className="text-xs font-bold block mb-1.5" style={{ color: '#302E35' }}>
                  Daily Solving Target
                </label>
                <div className="flex gap-2">
                  {[4, 6, 8].map(count => (
                    <button
                      key={count}
                      type="button"
                      onClick={() => setDailyGoal(count)}
                      className={`px-4 py-2 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                        dailyGoal === count ? 'bg-[#302E35] text-white' : 'bg-[#F8F5EF] text-[#302E35]'
                      }`}
                    >
                      {count} questions
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </ClayCard>
        </motion.div>
      )}

      {/* Stats Grid */}
      <motion.div variants={item} className="grid grid-cols-2 md:grid-cols-4 gap-4">
        {[
          { label: 'Total XP Points', value: totalXP, icon: Zap, color: '#D1C5F4' },
          { label: 'Questions Solved', value: `${solvedCount} / ${questions.length}`, icon: Trophy, color: '#B9D8C5' },
          { label: 'Active Streak', value: `${streak.current} Days`, icon: Flame, color: '#F4D99D' },
          { label: 'Badges Unlocked', value: `${unlockedAchievements} / 9`, icon: Trophy, color: '#F2B8A8' },
        ].map(stat => (
          <ClayCard key={stat.label} color={stat.color} className="text-center !p-4">
            <stat.icon size={22} className="mx-auto mb-1 text-[#302E35]" />
            <div className="text-xl font-bold text-[#302E35]">{stat.value}</div>
            <div className="text-xs text-[#302E35] opacity-75">{stat.label}</div>
          </ClayCard>
        ))}
      </motion.div>

      {/* Account Security Information */}
      <motion.div variants={item}>
        <ClayCard className="!p-5">
          <div className="flex items-start gap-3">
            <ShieldCheck size={22} className="text-emerald-600 flex-shrink-0 mt-0.5" />
            <div className="text-xs space-y-1 text-[#77727D]">
              <span className="font-bold text-[#302E35] block text-sm">Account Encryption & Privacy</span>
              <p>
                Your password is protected via browser-native <strong>PBKDF2 with SHA-256 (100,000 iterations)</strong> and a unique 16-byte cryptographic salt.
              </p>
              <p>
                Your questions, challenge timeline, revisions, and notes are strictly partitioned under ID <code>user_{user.id}</code> in IndexedDB, completely isolated from any other user profiles on this computer.
              </p>
            </div>
          </div>
        </ClayCard>
      </motion.div>
    </motion.div>
  );
}
