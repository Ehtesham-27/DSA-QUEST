import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  ArrowLeft, Lock, User as UserIcon, CheckCircle2,
  AlertCircle, Info, Eye, EyeOff
} from 'lucide-react';
import { ClayCard, ClayButton } from '../components/ui/ClayComponents';
import { useAuth } from '../hooks/useAuth';
import { evaluatePasswordStrength } from '../services/authCrypto';

export default function ForgotPassword() {
  const navigate = useNavigate();
  const { resetPassword } = useAuth();

  const [identifier, setIdentifier] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  const pwdStrength = evaluatePasswordStrength(newPassword);

  async function handleReset(e: React.FormEvent) {
    e.preventDefault();
    setErrorMessage(null);
    setSuccessMessage(null);

    if (!identifier.trim()) {
      setErrorMessage('Please enter your registered username or email.');
      return;
    }
    if (pwdStrength.score < 2) {
      setErrorMessage('Please choose a stronger password (at least 8 characters with letters and numbers).');
      return;
    }
    if (newPassword !== confirmPassword) {
      setErrorMessage('Passwords do not match. Please re-enter.');
      return;
    }

    setIsSubmitting(true);
    try {
      await resetPassword(identifier, newPassword);
      setSuccessMessage('Password successfully updated with a new PBKDF2 salt! You can now log in.');
      setTimeout(() => {
        navigate('/login');
      }, 2000);
    } catch (err: any) {
      setErrorMessage(err.message || 'Password reset failed.');
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-4 md:p-8" style={{ background: '#F8F5EF' }}>
      <motion.div
        initial={{ opacity: 0, scale: 0.96 }}
        animate={{ opacity: 1, scale: 1 }}
        transition={{ duration: 0.4 }}
        className="w-full max-w-lg"
      >
        <ClayCard className="!p-8 sm:!p-10">
          <div className="flex items-center justify-between mb-6">
            <Link
              to="/login"
              className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#77727D] hover:text-[#302E35] transition-colors"
            >
              <ArrowLeft size={16} /> Back to Sign In
            </Link>
            <div className="w-9 h-9 rounded-xl flex items-center justify-center overflow-hidden p-0.5 bg-white shadow-sm border border-black/5">
              <img
                src="/assets/questdsa-panda.png"
                alt="QuestDSA Panda"
                className="w-full h-full object-contain rounded-lg"
              />
            </div>
          </div>

          <h1 className="text-2xl font-bold mb-2" style={{ color: '#302E35' }}>
            Reset Account Password
          </h1>

          {/* Honest Local-Development Disclosure */}
          <div
            className="p-3.5 rounded-2xl mb-6 text-xs flex items-start gap-2.5 leading-relaxed"
            style={{ background: '#F4D99D44', border: '1px solid #E9B95B66', color: '#664400' }}
          >
            <Info size={18} className="flex-shrink-0 mt-0.5 text-[#E9B95B]" />
            <div>
              <strong className="block mb-0.5">Local-First Architecture Note:</strong>
              QUESTDSA runs client-side with IndexedDB storage; no remote SMTP email server is hooked up. For profiles stored on this device, you can verify your account identifier and directly re-encrypt a new password below.
            </div>
          </div>

          {errorMessage && (
            <div
              className="mb-4 p-3 rounded-2xl flex items-center gap-2 text-xs font-medium"
              style={{ background: '#E58D8D33', color: '#882222', border: '1px solid #E58D8D66' }}
            >
              <AlertCircle size={16} className="flex-shrink-0" />
              <span>{errorMessage}</span>
            </div>
          )}

          {successMessage && (
            <div
              className="mb-4 p-3 rounded-2xl flex items-center gap-2 text-xs font-medium"
              style={{ background: '#B9D8C555', color: '#1B5E20', border: '1px solid #69B99066' }}
            >
              <CheckCircle2 size={16} className="flex-shrink-0" />
              <span>{successMessage}</span>
            </div>
          )}

          <form onSubmit={handleReset} className="space-y-4">
            <div>
              <label className="text-xs font-bold block mb-1.5" style={{ color: '#302E35' }}>
                Account Username or Email
              </label>
              <div className="relative">
                <UserIcon size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#77727D]" />
                <input
                  type="text"
                  required
                  placeholder="Enter your username or email"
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

            <div>
              <label className="text-xs font-bold block mb-1.5" style={{ color: '#302E35' }}>
                New Password
              </label>
              <div className="relative">
                <Lock size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#77727D]" />
                <input
                  type={showPassword ? 'text' : 'password'}
                  required
                  placeholder="Enter new password"
                  value={newPassword}
                  onChange={e => setNewPassword(e.target.value)}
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

            <div>
              <label className="text-xs font-bold block mb-1.5" style={{ color: '#302E35' }}>
                Confirm New Password
              </label>
              <div className="relative">
                <Lock size={16} className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#77727D]" />
                <input
                  type={showPassword ? 'text' : 'password'}
                  required
                  placeholder="Re-enter new password"
                  value={confirmPassword}
                  onChange={e => setConfirmPassword(e.target.value)}
                  className="w-full pl-10 pr-10 py-2.5 rounded-2xl text-sm outline-none transition-all"
                  style={{
                    background: '#F8F5EF',
                    color: '#302E35',
                    boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)',
                  }}
                />
              </div>
            </div>

            <div className="pt-2">
              <ClayButton
                type="submit"
                size="lg"
                color="#F4D99D"
                textColor="#302E35"
                disabled={isSubmitting}
                className="w-full flex items-center justify-center gap-2 !py-3.5 !rounded-2xl"
              >
                <span>{isSubmitting ? 'Updating Hash...' : 'Update Password & Return'}</span>
              </ClayButton>
            </div>
          </form>
        </ClayCard>
      </motion.div>
    </div>
  );
}
