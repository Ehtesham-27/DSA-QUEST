import { useState, useEffect } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  Eye, EyeOff, User as UserIcon, Lock,
  ShieldCheck, AlertCircle, ArrowRight
} from 'lucide-react';
import { ClayCard, ClayButton, UserAvatarIcon } from '../components/ui/ClayComponents';
import MigrationModal from '../components/ui/MigrationModal';
import GoogleSignInButton from '../components/ui/GoogleSignInButton';
import AccountLinkingModal from '../components/ui/AccountLinkingModal';
import { useAuth } from '../hooks/useAuth';
import { getAllUsers } from '../services/userDatabase';
import type { User } from '../types/auth';

export default function Login() {
  const navigate = useNavigate();
  const location = useLocation();
  const { login, googleLogin } = useAuth();

  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [savedProfiles, setSavedProfiles] = useState<User[]>([]);
  const [showMigrationModal, setShowMigrationModal] = useState(false);

  // Google Account Linking state
  const [pendingGoogleToken, setPendingGoogleToken] = useState<string | null>(null);
  const [linkingEmail, setLinkingEmail] = useState<string>('');
  const [showLinkingModal, setShowLinkingModal] = useState(false);
  const [isLinking, setIsLinking] = useState(false);
  const [linkingError, setLinkingError] = useState<string | null>(null);

  // Check if any registered user profiles exist on this device
  useEffect(() => {
    getAllUsers().then(users => {
      setSavedProfiles(users);
    });
  }, []);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setErrorMessage(null);

    if (!identifier.trim()) {
      setErrorMessage('Please enter your email or username.');
      return;
    }
    if (!password) {
      setErrorMessage('Please enter your password.');
      return;
    }

    setIsSubmitting(true);
    try {
      await login(identifier, password, rememberMe);
      const destination = (location.state as any)?.from?.pathname || '/';
      navigate(destination, { replace: true });
    } catch (err: any) {
      setErrorMessage(err.message || 'Login failed. Please check your credentials.');
    } finally {
      setIsSubmitting(false);
    }
  }

  async function handleGoogleSuccess(idToken: string) {
    setErrorMessage(null);
    setIsSubmitting(true);
    try {
      await googleLogin(idToken);
      const destination = (location.state as any)?.from?.pathname || '/';
      navigate(destination, { replace: true });
    } catch (err: any) {
      if (err.status === 409 || err.errors?.code === 'ACCOUNT_LINKING_REQUIRED') {
        setPendingGoogleToken(idToken);
        setLinkingEmail(err.errors?.email || 'your account');
        setShowLinkingModal(true);
      } else {
        setErrorMessage(err.message || 'Google sign-in failed. Please try again.');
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
      const destination = (location.state as any)?.from?.pathname || '/';
      navigate(destination, { replace: true });
    } catch (err: any) {
      setLinkingError(err.message || 'Incorrect password. Could not link account.');
      throw err;
    } finally {
      setIsLinking(false);
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-4 md:p-8" style={{ background: '#F8F5EF' }}>
      <div className="w-full max-w-4xl grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
        
        {/* Left Column: Brand & Hero Graphic */}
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
              Welcome Back, <br />
              <span style={{ color: '#D1C5F4', textShadow: '2px 2px 0px rgba(48,46,53,0.1)' }}>
                Champion
              </span>
            </h1>
            <p className="mt-3 text-sm leading-relaxed" style={{ color: '#77727D' }}>
              Resume your curated DSA problem roadmap. Your streak, XP score, revision cards and completed missions are waiting.
            </p>
          </div>

          {/* Quick Profile Switcher if any profiles exist */}
          {savedProfiles.length > 0 && (
            <div className="w-full p-4 rounded-2xl text-left" style={{ background: '#fff', boxShadow: '4px 4px 14px rgba(0,0,0,0.03)' }}>
              <div className="flex items-center justify-between mb-2">
                <span className="text-xs font-bold text-[#77727D] uppercase tracking-wider">
                  Profiles on this device ({savedProfiles.length}):
                </span>
                <button
                  type="button"
                  onClick={() => setShowMigrationModal(true)}
                  className="text-[11px] font-bold text-[#7E57C2] hover:underline cursor-pointer"
                >
                  Migrate to Cloud
                </button>
              </div>
              <div className="space-y-1.5 max-h-36 overflow-y-auto">
                {savedProfiles.map(p => (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => {
                      setIdentifier(p.username);
                      setErrorMessage(null);
                    }}
                    className="w-full flex items-center justify-between p-2 rounded-xl text-left hover:bg-[#F8F5EF] transition-all cursor-pointer"
                  >
                    <div className="flex items-center gap-2.5">
                      <div
                        className="w-8 h-8 rounded-xl flex items-center justify-center flex-shrink-0"
                        style={{ background: '#F8F5EF', boxShadow: 'inset 0 1px 2px rgba(0,0,0,0.06)' }}
                      >
                        <UserAvatarIcon avatar={p.avatar} size={16} />
                      </div>
                      <div>
                        <div className="text-xs font-bold text-[#302E35]">{p.fullName}</div>
                        <div className="text-[10px] text-[#77727D]">@{p.username}</div>
                      </div>
                    </div>
                    <span className="text-[10px] text-[#D1C5F4] font-semibold">Select</span>
                  </button>
                ))}
              </div>
            </div>
          )}

          {/* Security Notice */}
          <div
            className="p-3.5 rounded-2xl text-left flex items-start gap-2.5 text-xs border border-black/5"
            style={{ background: 'rgba(209, 197, 244, 0.25)' }}
          >
            <ShieldCheck size={18} className="flex-shrink-0 mt-0.5 text-[#302E35]" />
            <div style={{ color: '#302E35' }}>
              <span className="font-bold block mb-0.5">Local Encrypted Authentication</span>
              Passwords verified using client-side <strong>PBKDF2-SHA256</strong>. Full user data isolation in IndexedDB.
            </div>
          </div>
        </motion.div>

        {/* Right Column: Login Card */}
        <motion.div
          initial={{ opacity: 0, y: 30 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5, delay: 0.1 }}
          className="lg:col-span-7"
        >
          <ClayCard className="!p-7 sm:!p-9">
            <div className="mb-6">
              <h2 className="text-2xl font-bold" style={{ color: '#302E35' }}>Sign In to Your Mission</h2>
              <p className="text-xs mt-1" style={{ color: '#77727D' }}>
                New warrior?{' '}
                <Link to="/register" className="font-bold underline" style={{ color: '#302E35' }}>
                  Register a new account here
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
              {/* Username or Email */}
              <div>
                <label className="text-xs font-bold block mb-1.5" style={{ color: '#302E35' }}>
                  Username or Email
                </label>
                <div className="relative">
                  <UserIcon size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#77727D]" />
                  <input
                    type="text"
                    required
                    placeholder="Username or email address"
                    value={identifier}
                    onChange={e => setIdentifier(e.target.value)}
                    className="w-full pl-10 pr-3.5 py-2.5 rounded-2xl text-sm outline-none transition-all"
                    style={{
                      background: '#F8F5EF',
                      color: '#302E35',
                      boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
                    }}
                  />
                </div>
              </div>

              {/* Password */}
              <div>
                <div className="flex justify-between items-center mb-1.5">
                  <label className="text-xs font-bold" style={{ color: '#302E35' }}>
                    Password
                  </label>
                  <Link
                    to="/forgot-password"
                    className="text-xs font-semibold text-[#77727D] hover:text-[#302E35] transition-colors"
                  >
                    Forgot password?
                  </Link>
                </div>
                <div className="relative">
                  <Lock size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#77727D]" />
                  <input
                    type={showPassword ? 'text' : 'password'}
                    required
                    placeholder="••••••••"
                    value={password}
                    onChange={e => setPassword(e.target.value)}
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
                    className="absolute right-3.5 top-1/2 -translate-y-1/2 text-[#77727D] hover:text-[#302E35] cursor-pointer"
                  >
                    {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                  </button>
                </div>
              </div>

              {/* Remember Me */}
              <div className="flex items-center justify-between pt-1">
                <label className="flex items-center gap-2 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={rememberMe}
                    onChange={e => setRememberMe(e.target.checked)}
                    className="rounded accent-[#D1C5F4] cursor-pointer"
                  />
                  <span className="text-xs font-medium" style={{ color: '#77727D' }}>
                    Remember me on this browser
                  </span>
                </label>
              </div>

              {/* Submit CTA */}
              <div className="pt-3">
                <ClayButton
                  type="submit"
                  size="lg"
                  color="#D1C5F4"
                  textColor="#302E35"
                  disabled={isSubmitting}
                  className="w-full flex items-center justify-center gap-2 !py-3.5 !rounded-2xl"
                >
                  <span>{isSubmitting ? 'Authenticating...' : 'Sign In to Dashboard'}</span>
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
                text="signin_with"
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

      <MigrationModal
        isOpen={showMigrationModal}
        onClose={() => setShowMigrationModal(false)}
        onSuccess={() => navigate('/')}
      />
    </div>
  );
}
