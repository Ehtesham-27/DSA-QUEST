import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Calendar, Target, CheckCircle2 } from 'lucide-react';
import { ClayCard, ClayButton, UserAvatarIcon } from '../components/ui/ClayComponents';
import { challengeApi } from '../services/api/challengeApi';
import { useAuth } from '../hooks/useAuth';
import { useApp } from '../hooks/useAppState';
import { AVATAR_OPTIONS, type AvatarId } from '../types/auth';

export default function Onboarding() {
  const navigate = useNavigate();
  const { user, updateProfile } = useAuth();
  const { dispatch } = useApp();

  const [startDate, setStartDate] = useState(() => new Date().toISOString().split('T')[0]);
  const [dailyGoal, setDailyGoal] = useState(6); // Default 6 questions
  const [selectedAvatar, setSelectedAvatar] = useState<AvatarId>('warrior');
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleCompleteOnboarding() {
    setIsSubmitting(true);
    try {
      // 1. Update user profile
      await updateProfile({
        avatar: selectedAvatar,
        dailyGoal,
        challengeStartDate: startDate,
        onboardingComplete: true,
      });

      // 2. Synchronize challenge settings on backend
      await challengeApi.updateSettings({
        challengeStartDate: startDate,
        dailyGoal,
      }).catch(() => null);

      // 3. Set challenge start date in app state
      dispatch({ type: 'SET_CHALLENGE_START', payload: startDate });

      // 4. Navigate to main dashboard
      navigate('/');
    } catch (err) {
      console.error('Failed to complete onboarding:', err);
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-4 md:p-8" style={{ background: '#F8F5EF' }}>
      <motion.div
        initial={{ opacity: 0, scale: 0.95 }}
        animate={{ opacity: 1, scale: 1 }}
        transition={{ duration: 0.4 }}
        className="w-full max-w-3xl"
      >
        <ClayCard className="!p-8 sm:!p-12 text-center">
          {/* Top Graphic */}
          <div
            className="w-24 h-24 rounded-3xl mx-auto flex items-center justify-center mb-5 p-2 overflow-hidden"
            style={{
              background: '#FFFFFF',
              boxShadow: '0 10px 25px rgba(209,197,244,0.4), inset 0 2px 4px rgba(255,255,255,0.9)',
              border: '1px solid rgba(0,0,0,0.04)',
            }}
          >
            <img
              src="/assets/questdsa-panda.png"
              alt="QuestDSA Panda"
              className="w-full h-full object-contain"
            />
          </div>

          <h1 className="text-3xl sm:text-4xl font-extrabold mb-2" style={{ color: '#302E35' }}>
            Welcome to QUESTDSA{user?.fullName ? `, ${user.fullName.split(' ')[0]}!` : '!'}
          </h1>
          <p className="text-sm sm:text-base mb-8 max-w-xl mx-auto" style={{ color: '#77727D' }}>
            Your personalized journey to becoming a better problem solver starts now. Customize your hero setup below.
          </p>

          <div className="space-y-8 text-left max-w-2xl mx-auto">
            {/* Step 1: Choose Your Hero Avatar */}
            <div>
              <label className="text-sm font-bold block mb-3 flex items-center gap-2" style={{ color: '#302E35' }}>
                <span className="w-6 h-6 rounded-full bg-[#D1C5F4] text-xs flex items-center justify-center font-bold text-[#302E35]">1</span>
                <span>Choose Your Hero Avatar</span>
              </label>

              <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                {AVATAR_OPTIONS.map(av => {
                  const isSelected = selectedAvatar === av.id;
                  return (
                    <motion.div
                      key={av.id}
                      whileHover={{ y: -2 }}
                      whileTap={{ scale: 0.97 }}
                      onClick={() => setSelectedAvatar(av.id)}
                      className={`p-3.5 rounded-2xl cursor-pointer border-2 transition-all relative ${
                        isSelected ? 'border-[#302E35]' : 'border-transparent'
                      }`}
                      style={{
                        background: isSelected ? av.color : '#fff',
                        boxShadow: isSelected
                          ? '0 6px 16px rgba(0,0,0,0.1), inset 0 1px 2px rgba(255,255,255,0.6)'
                          : '4px 4px 12px rgba(0,0,0,0.03)',
                      }}
                    >
                      {isSelected && (
                        <div className="absolute top-2 right-2">
                          <CheckCircle2 size={16} className="text-[#302E35]" />
                        </div>
                      )}
                      <div
                        className="w-10 h-10 rounded-xl flex items-center justify-center mb-2"
                        style={{
                          background: isSelected ? 'rgba(255,255,255,0.7)' : av.color,
                          boxShadow: '0 2px 6px rgba(0,0,0,0.06)'
                        }}
                      >
                        <UserAvatarIcon avatar={av.id} size={22} />
                      </div>
                      <div className="text-xs font-bold" style={{ color: '#302E35' }}>{av.label}</div>
                      <div className="text-[10px] mt-0.5 line-clamp-1" style={{ color: '#77727D' }}>{av.desc}</div>
                    </motion.div>
                  );
                })}
              </div>
            </div>

            {/* Step 2: Challenge Start Date */}
            <div>
              <label className="text-sm font-bold block mb-2 flex items-center gap-2" style={{ color: '#302E35' }}>
                <span className="w-6 h-6 rounded-full bg-[#B9D8C5] text-xs flex items-center justify-center font-bold text-[#302E35]">2</span>
                <span>Choose Challenge Start Date</span>
              </label>
              <div className="relative max-w-sm">
                <Calendar size={18} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#77727D]" />
                <input
                  type="date"
                  value={startDate}
                  onChange={e => setStartDate(e.target.value)}
                  className="w-full pl-10 pr-4 py-2.5 rounded-2xl text-sm outline-none cursor-pointer"
                  style={{
                    background: '#F8F5EF',
                    color: '#302E35',
                    boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
                  }}
                />
              </div>
              <p className="text-[11px] mt-1.5" style={{ color: '#77727D' }}>
                Day 01 will begin on this date. You can always catch up on missed days without penalties.
              </p>
            </div>

            {/* Step 3: Daily Solving Goal */}
            <div>
              <label className="text-sm font-bold block mb-2 flex items-center gap-2" style={{ color: '#302E35' }}>
                <span className="w-6 h-6 rounded-full bg-[#F4D99D] text-xs flex items-center justify-center font-bold text-[#302E35]">3</span>
                <span>Daily Solving Goal</span>
              </label>

              <div className="flex items-center gap-3">
                {[4, 6, 8].map(count => (
                  <button
                    key={count}
                    type="button"
                    onClick={() => setDailyGoal(count)}
                    className={`px-4 py-2.5 rounded-2xl text-xs font-bold transition-all cursor-pointer ${
                      dailyGoal === count ? 'shadow-md scale-105' : 'opacity-70 hover:opacity-100'
                    }`}
                    style={{
                      background: dailyGoal === count ? '#302E35' : '#F8F5EF',
                      color: dailyGoal === count ? '#fff' : '#302E35',
                      boxShadow: dailyGoal === count
                        ? '0 4px 12px rgba(48,46,53,0.25)'
                        : 'inset 0 2px 4px rgba(0,0,0,0.05)',
                    }}
                  >
                    {count} Questions / Day
                  </button>
                ))}
              </div>
              <p className="text-[11px] mt-1.5" style={{ color: '#77727D' }}>
                Adaptive pacing: choose a comfortable daily goal, and switch roadmap durations anytime from 15 to 90 days.
              </p>
            </div>
          </div>

          {/* CTA */}
          <div className="pt-8 max-w-md mx-auto">
            <ClayButton
              size="lg"
              color="#69B990"
              textColor="#fff"
              disabled={isSubmitting}
              onClick={handleCompleteOnboarding}
              className="w-full flex items-center justify-center gap-2 !py-4 !text-base !rounded-2xl"
            >
              <Target size={20} />
              <span>{isSubmitting ? 'Starting Roadmap...' : 'Start Your Personalized Roadmap'}</span>
            </ClayButton>
          </div>
        </ClayCard>
      </motion.div>
    </div>
  );
}
