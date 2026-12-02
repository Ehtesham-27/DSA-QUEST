import { useState, useMemo } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  Eye, EyeOff, Check, X, ShieldCheck, User as UserIcon,
  Mail, Lock, Sparkles, Trophy, Flame, Target, AlertCircle, ArrowRight
} from 'lucide-react';
import { ClayCard, ClayButton } from '../components/ui/ClayComponents';
import GoogleSignInButton from '../components/ui/GoogleSignInButton';
import AccountLinkingModal from '../components/ui/AccountLinkingModal';
import { useAuth } from '../hooks/useAuth';
import {
  evaluatePasswordStrength,
  isValidEmail,
  isValidUsername
} from '../services/authCrypto';
import { findUserByUsernameOrEmail } from '../services/userDatabase';

export default function Register() {
  const navigate = useNavigate();
  const { register, googleLogin } = useAuth();

  const [formData, setFormData] = useState({
    fullName: '',
    username: '',
    email: '',
    password: '',
    confirmPassword: '',
    termsAccepted: false,
  });

  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [usernameStatus, setUsernameStatus] = useState<'idle' | 'checking' | 'available' | 'taken'>('idle');

  // Google Account Linking state
  const [pendingGoogleToken, setPendingGoogleToken] = useState<string | null>(null);
  const [linkingEmail, setLinkingEmail] = useState<string>('');
  const [showLinkingModal, setShowLinkingModal] = useState(false);
  const [isLinking, setIsLinking] = useState(false);
  const [linkingError, setLinkingError] = useState<string | null>(null);

  // Password strength calculation
  const pwdStrength = useMemo(() => {
    return evaluatePasswordStrength(formData.password);
  }, [formData.password]);

  // Handle username blur for uniqueness check
  async function handleUsernameBlur() {
    if (!formData.username || !isValidUsername(formData.username)) {
      setUsernameStatus('idle');
      return;
    }
    setUsernameStatus('checking');
    try {
      const existing = await findUserByUsernameOrEmail(formData.username);
      setUsernameStatus(existing ? 'taken' : 'available');
    } catch {
      setUsernameStatus('idle');
    }
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setErrorMessage(null);

    // Form validations
    if (!formData.fullName.trim()) {
      setErrorMessage('Please enter your full name.');
      return;
    }
    if (!isValidUsername(formData.username)) {
      setErrorMessage('Username must be 3-20 characters long and contain only letters, numbers, hyphens, or underscores.');
      return;
    }
    if (!isValidEmail(formData.email)) {
      setErrorMessage('Please provide a valid email address.');
      return;
    }
    if (pwdStrength.score < 2) {
      setErrorMessage('Please choose a stronger password (at least 8 characters with letters and numbers).');
      return;
    }
    if (formData.password !== formData.confirmPassword) {
      setErrorMessage('Passwords do not match. Please re-enter.');
      return;
    }
    if (!formData.termsAccepted) {
      setErrorMessage('You must accept the terms & conditions to create an account.');
      return;
    }

    setIsSubmitting(true);
    try {
      await register({
        fullName: formData.fullName,
        username: formData.username,
        email: formData.email,
        password: formData.password,
      });

      // Redirect directly to first-time onboarding
      navigate('/onboarding');
    } catch (err: any) {
      setErrorMessage(err.message || 'Registration failed. Please try again.');
    } finally {
      setIsSubmitting(false);
    }
  }

  async function handleGoogleSuccess(idToken: string) {
    setErrorMessage(null);
    setIsSubmitting(true);
    try {
      await googleLogin(idToken);
      navigate('/onboarding');
    } catch (err: any) {
      if (err.status === 409 || err.errors?.code === 'ACCOUNT_LINKING_REQUIRED') {
        setPendingGoogleToken(idToken);
        setLinkingEmail(err.errors?.email || 'your account');
        setShowLinkingModal(true);
      } else {
        setErrorMessage(err.message || 'Google registration failed. Please try again.');
      }
    } finally {
      setIsSubmitting(false);
    }
  }

  async function handleConfirmLinking(linkPassword: string) {
    if (!pendingGoogleToken) return;
    setIsLinking(true);
    setLinkingError(null);
    try {
      await googleLogin(pendingGoogleToken, linkPassword);
      setShowLinkingModal(false);
      navigate('/');
    } catch (err: any) {
      setLinkingError(err.message || 'Incorrect password. Could not link account.');
      throw err;
    } finally {
      setIsLinking(false);
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-4 md:p-8" style={{ background: '#F8F5EF' }}>
      <div className="w-full max-w-5xl grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
        
        {/* Left Column: 3D Clay Illustration & Gamified Pitch */}
        <motion.div
          initial={{ opacity: 0, x: -30 }}
          animate={{ opacity: 1, x: 0 }}
          transition={{ duration: 0.5 }}
          className="lg:col-span-5 flex flex-col items-center lg:items-start text-center lg:text-left space-y-6"
        >
          {/* Official QuestDSA Logo & Branding */}
          <div className="flex flex-col items-center lg:items-start gap-2.5">
            <div
              className="w-24 h-24 sm:w-28 sm:h-28 rounded-3xl p-2.5 flex items-center justify-center overflow-hidden"
              style={{
                background: '#FFFFFF',
                boxShadow: '0 8px 24px rgba(209,197,244,0.35), inset 0 2px 4px rgba(255,255,255,0.9)',
                border: '1px solid rgba(0,0,0,0.04)',
              }}
            >
              <img
                src="/assets/questdsa-logo.png"
                alt="QuestDSA Logo"
                className="w-full h-full object-contain"
              />
            </div>
            <span className="text-xs font-bold uppercase tracking-wider text-[#7E57C2] px-2.5 py-0.5 rounded-full bg-[#D1C5F4]/30">
              Personalized DSA Roadmap
            </span>
          </div>

          <div>
            <h1 className="text-3xl sm:text-4xl font-extrabold leading-tight" style={{ color: '#302E35' }}>
              Level Up Your <br />
              <span style={{ color: '#D1C5F4', textShadow: '2px 2px 0px rgba(48,46,53,0.1)' }}>
                DSA Mastery
              </span>
            </h1>
            <p className="mt-3 text-sm leading-relaxed" style={{ color: '#77727D' }}>
              Transform your problem solving with a personalized, adaptive roadmap. Conquer 403 curated problems across 28 topics, gain XP, earn clay achievement badges, and track your revision like a pro.
            </p>
          </div>

          {/* Gamified Mission Perks */}
          <div className="w-full space-y-3">
            {[
              { icon: Target, title: '403 Curated Missions', subtitle: 'Arrays to Dynamic Programming across 28 syllabus topics', color: '#BBD5ED' },
              { icon: Flame, title: 'Streak & XP Engine', subtitle: 'Earn bonus XP and maintain your daily battle streak', color: '#F4D99D' },
              { icon: Trophy, title: 'Clay Badges & Levels', subtitle: 'Unlock 9 illustrated achievements & reach DSA Master', color: '#B9D8C5' },
            ].map((perk, i) => (
              <motion.div
                key={perk.title}
                initial={{ opacity: 0, y: 15 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: 0.1 * (i + 1) }}
                className="flex items-center gap-3 p-3.5 rounded-2xl"
                style={{
                  background: 'rgba(255, 255, 255, 0.7)',
                  boxShadow: '4px 4px 12px rgba(0,0,0,0.03), inset 0 1px 2px rgba(255,255,255,0.8)',
                }}
              >
                <div
                  className="w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0"
                  style={{ background: perk.color }}
                >
                  <perk.icon size={20} color="#302E35" />
                </div>
                <div className="text-left">
                  <div className="text-xs font-bold" style={{ color: '#302E35' }}>{perk.title}</div>
                  <div className="text-[11px]" style={{ color: '#77727D' }}>{perk.subtitle}</div>
                </div>
              </motion.div>
            ))}
          </div>

          {/* Security Notice */}
          <div
            className="p-3.5 rounded-2xl text-left flex items-start gap-2.5 text-xs border border-black/5"
            style={{ background: 'rgba(209, 197, 244, 0.25)' }}
          >
            <ShieldCheck size={18} className="flex-shrink-0 mt-0.5 text-[#302E35]" />
            <div style={{ color: '#302E35' }}>
              <span className="font-bold block mb-0.5">Local-Only Encrypted Auth</span>
              Passwords hashed via client-side <strong>PBKDF2-SHA256 (100k rounds)</strong>. Each profile keeps its own fully isolated IndexedDB store.
            </div>
          </div>
        </motion.div>

        {/* Right Column: Claymorphism Registration Card */}
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5, delay: 0.1 }}
          className="lg:col-span-7"
        >
          <ClayCard className="!p-7 sm:!p-9">
            <div className="mb-6">
              <div className="flex items-center gap-2 mb-1">
                <Sparkles size={20} className="text-[#E9B95B]" />
                <h2 className="text-2xl font-bold" style={{ color: '#302E35' }}>Create Your Quest Account</h2>
              </div>
              <p className="text-xs" style={{ color: '#77727D' }}>
                Join the challenge. Already have a profile?{' '}
                <Link to="/login" className="font-bold underline" style={{ color: '#302E35' }}>
                  Log in here
                </Link>
              </p>
            </div>

            {errorMessage && (
              <motion.div
                initial={{ opacity: 0, y: -10 }}
                animate={{ opacity: 1, y: 0 }}
                className="mb-4 p-3 rounded-2xl flex items-center gap-2 text-xs font-medium"
                style={{ background: '#E58D8D33', color: '#882222', border: '1px solid #E58D8D66' }}
              >
                <AlertCircle size={16} className="flex-shrink-0" />
                <span>{errorMessage}</span>
              </motion.div>
            )}

            <form onSubmit={handleSubmit} className="space-y-4">
              {/* Full Name & Username */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="text-xs font-bold block mb-1.5" style={{ color: '#302E35' }}>
                    Full Name <span className="text-red-500">*</span>
                  </label>
                  <div className="relative">
                    <UserIcon size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#77727D]" />
                    <input
                      type="text"
                      required
                      placeholder="Ada Lovelace"
                      value={formData.fullName}
                      onChange={e => setFormData({ ...formData, fullName: e.target.value })}
                      className="w-full pl-10 pr-3.5 py-2.5 rounded-2xl text-sm outline-none transition-all"
                      style={{
                        background: '#F8F5EF',
                        color: '#302E35',
                        boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
                      }}
                    />
                  </div>
                </div>

                <div>
                  <label className="text-xs font-bold block mb-1.5 flex justify-between" style={{ color: '#302E35' }}>
                    <span>Username <span className="text-red-500">*</span></span>
                    {usernameStatus === 'available' && <span className="inline-flex items-center gap-1 text-emerald-600 font-semibold text-[10px]"><Check size={12} strokeWidth={2.5} /> Available</span>}
                    {usernameStatus === 'taken' && <span className="inline-flex items-center gap-1 text-rose-500 font-semibold text-[10px]"><X size={12} strokeWidth={2.5} /> Taken</span>}
                  </label>
                  <div className="relative">
                    <span className="absolute left-3.5 top-1/2 -translate-y-1/2 text-xs font-bold text-[#77727D]">@</span>
                    <input
                      type="text"
                      required
                      placeholder="adalovelace"
                      value={formData.username}
                      onBlur={handleUsernameBlur}
                      onChange={e => {
                        setFormData({ ...formData, username: e.target.value.toLowerCase().replace(/\s+/g, '') });
                        setUsernameStatus('idle');
                      }}
                      className="w-full pl-8 pr-3.5 py-2.5 rounded-2xl text-sm outline-none transition-all"
                      style={{
                        background: '#F8F5EF',
                        color: '#302E35',
                        boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
                      }}
                    />
                  </div>
                </div>
              </div>

              {/* Email Address */}
              <div>
                <label className="text-xs font-bold block mb-1.5" style={{ color: '#302E35' }}>
                  Email Address <span className="text-red-500">*</span>
                </label>
                <div className="relative">
                  <Mail size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#77727D]" />
                  <input
                    type="email"
                    required
                    placeholder="ada@algorithm.org"
                    value={formData.email}
                    onChange={e => setFormData({ ...formData, email: e.target.value })}
                    className="w-full pl-10 pr-3.5 py-2.5 rounded-2xl text-sm outline-none transition-all"
                    style={{
                      background: '#F8F5EF',
                      color: '#302E35',
                      boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
                    }}
                  />
                </div>
              </div>

              {/* Password & Confirm Password */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="text-xs font-bold block mb-1.5" style={{ color: '#302E35' }}>
                    Password <span className="text-red-500">*</span>
                  </label>
                  <div className="relative">
                    <Lock size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#77727D]" />
                    <input
                      type={showPassword ? 'text' : 'password'}
                      required
                      placeholder="••••••••"
                      value={formData.password}
                      onChange={e => setFormData({ ...formData, password: e.target.value })}
                      className="w-full pl-10 pr-10 py-2.5 rounded-2xl text-sm outline-none transition-all"
                      style={{
                        background: '#F8F5EF',
                        color: '#302E35',
                        boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
                      }}
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword(!showPassword)}
                      className="absolute right-3.5 top-1/2 -translate-y-1/2 text-[#77727D] hover:text-[#302E35]"
                    >
                      {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                    </button>
                  </div>
                </div>

                <div>
                  <label className="text-xs font-bold block mb-1.5" style={{ color: '#302E35' }}>
                    Confirm Password <span className="text-red-500">*</span>
                  </label>
                  <div className="relative">
                    <Lock size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#77727D]" />
                    <input
                      type={showConfirmPassword ? 'text' : 'password'}
                      required
                      placeholder="••••••••"
                      value={formData.confirmPassword}
                      onChange={e => setFormData({ ...formData, confirmPassword: e.target.value })}
                      className="w-full pl-10 pr-10 py-2.5 rounded-2xl text-sm outline-none transition-all"
                      style={{
                        background: '#F8F5EF',
                        color: '#302E35',
                        boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
                      }}
                    />
                    <button
                      type="button"
                      onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                      className="absolute right-3.5 top-1/2 -translate-y-1/2 text-[#77727D] hover:text-[#302E35]"
                    >
                      {showConfirmPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                    </button>
                  </div>
                </div>
              </div>

              {/* Password Strength Indicator */}
              {formData.password && (
                <div className="p-3 rounded-2xl space-y-2" style={{ background: '#F8F5EF' }}>
                  <div className="flex justify-between items-center text-xs">
                    <span className="font-semibold" style={{ color: '#77727D' }}>Password Strength:</span>
                    <span className="font-bold" style={{ color: pwdStrength.color }}>{pwdStrength.label}</span>
                  </div>
                  {/* Progress bar */}
                  <div className="w-full h-2 rounded-full overflow-hidden bg-black/5">
                    <div
                      className="h-full rounded-full transition-all duration-300"
                      style={{
                        width: `${Math.max(15, (pwdStrength.score + 1) * 20)}%`,
                        background: pwdStrength.color,
                      }}
                    />
                  </div>
                  {/* Criteria Checklist */}
                  <div className="grid grid-cols-2 gap-1.5 text-[11px] pt-1" style={{ color: '#77727D' }}>
                    <div className="flex items-center gap-1.5">
                      {pwdStrength.hasMinLength ? <Check size={12} className="text-emerald-600" /> : <X size={12} className="text-gray-400" />}
                      <span>8+ characters</span>
                    </div>
                    <div className="flex items-center gap-1.5">
                      {pwdStrength.hasUppercase ? <Check size={12} className="text-emerald-600" /> : <X size={12} className="text-gray-400" />}
                      <span>Uppercase letter</span>
                    </div>
                    <div className="flex items-center gap-1.5">
                      {pwdStrength.hasNumber ? <Check size={12} className="text-emerald-600" /> : <X size={12} className="text-gray-400" />}
                      <span>Number</span>
                    </div>
                    <div className="flex items-center gap-1.5">
                      {pwdStrength.hasSpecial ? <Check size={12} className="text-emerald-600" /> : <X size={12} className="text-gray-400" />}
                      <span>Special symbol</span>
                    </div>
                  </div>
                </div>
              )}

              {/* Terms & Conditions Checkbox */}
              <label className="flex items-start gap-2.5 pt-1 cursor-pointer">
                <input
                  type="checkbox"
                  required
                  checked={formData.termsAccepted}
                  onChange={e => setFormData({ ...formData, termsAccepted: e.target.checked })}
                  className="mt-1 rounded accent-[#D1C5F4] cursor-pointer"
                />
                <span className="text-xs leading-relaxed" style={{ color: '#77727D' }}>
                  I commit to consistent daily DSA practice according to my personalized roadmap and agree to the honor code & terms.
                </span>
              </label>

              {/* Submit CTA */}
              <div className="pt-2">
                <ClayButton
                  type="submit"
                  size="lg"
                  color="#D1C5F4"
                  textColor="#302E35"
                  disabled={isSubmitting}
                  className="w-full flex items-center justify-center gap-2 !py-3.5 !rounded-2xl"
                >
                  <span>{isSubmitting ? 'Creating Profile...' : 'Begin My Personalized Quest'}</span>
                  <ArrowRight size={18} />
                </ClayButton>
              </div>

              {/* Or Divider */}
              <div className="flex items-center my-4">
                <div className="flex-1 border-t border-[#E2D9F3]" />
                <span className="px-3 text-xs uppercase font-semibold text-[#77727D]">Or</span>
                <div className="flex-1 border-t border-[#E2D9F3]" />
              </div>

              {/* Google Sign-In */}
              <GoogleSignInButton
                text="signup_with"
                disabled={isSubmitting}
                onSuccess={handleGoogleSuccess}
                onError={(err) => setErrorMessage(err)}
              />
            </form>
          </ClayCard>
        </motion.div>
      </div>

      <AccountLinkingModal
        isOpen={showLinkingModal}
        email={linkingEmail}
        onConfirm={handleConfirmLinking}
        onCancel={() => setShowLinkingModal(false)}
        isSubmitting={isLinking}
        error={linkingError}
      />
    </div>
  );
}
