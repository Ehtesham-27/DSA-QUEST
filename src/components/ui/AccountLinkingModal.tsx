import { useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { Lock, Eye, EyeOff, ShieldAlert, X } from 'lucide-react';
import { ClayCard, ClayButton } from './ClayComponents';

interface AccountLinkingModalProps {
  isOpen: boolean;
  email: string;
  onConfirm: (password: string) => Promise<void>;
  onCancel: () => void;
  isSubmitting?: boolean;
  error?: string | null;
}

export default function AccountLinkingModal({
  isOpen,
  email,
  onConfirm,
  onCancel,
  isSubmitting = false,
  error = null,
}: AccountLinkingModalProps) {
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [localError, setLocalError] = useState<string | null>(null);

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLocalError(null);
    if (!password) {
      setLocalError('Please enter your account password.');
      return;
    }
    try {
      await onConfirm(password);
    } catch (err: any) {
      setLocalError(err.message || 'Failed to link account. Please verify your password.');
    }
  };

  const activeError = error || localError;

  return (
    <AnimatePresence>
      <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-xs">
        <motion.div
          initial={{ opacity: 0, scale: 0.95, y: 10 }}
          animate={{ opacity: 1, scale: 1, y: 0 }}
          exit={{ opacity: 0, scale: 0.95, y: 10 }}
          className="w-full max-w-md"
        >
          <ClayCard className="p-6 relative bg-white rounded-3xl shadow-2xl border border-[#E2D9F3]">
            <button
              onClick={onCancel}
              className="absolute top-4 right-4 p-1.5 rounded-full text-[#77727D] hover:text-[#302E35] hover:bg-[#F8F5EF] transition-all"
            >
              <X className="w-5 h-5" />
            </button>

            <div className="flex items-center gap-3 mb-4">
              <div className="w-12 h-12 rounded-2xl bg-[#D1C5F4]/30 flex items-center justify-center text-[#7E57C2]">
                <ShieldAlert className="w-6 h-6" />
              </div>
              <div>
                <h3 className="text-lg font-bold text-[#302E35]">Link Google Account</h3>
                <p className="text-xs text-[#77727D]">Authentication required for account security</p>
              </div>
            </div>

            <p className="text-sm text-[#77727D] mb-4 leading-relaxed">
              An account with email <span className="font-semibold text-[#302E35]">{email}</span> already exists.
              To securely link your Google account to your QUESTDSA profile, please verify your account password.
            </p>

            {activeError && (
              <div className="mb-4 p-3 rounded-2xl bg-red-50 border border-red-200 text-xs text-red-600 flex items-start gap-2">
                <span>{activeError}</span>
              </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold text-[#302E35] mb-1.5">
                  Account Password
                </label>
                <div className="relative">
                  <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-[#77727D]">
                    <Lock className="w-4 h-4" />
                  </div>
                  <input
                    type={showPassword ? 'text' : 'password'}
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="Enter your existing password"
                    className="w-full pl-10 pr-10 py-2.5 bg-[#F8F5EF] border border-[#E2D9F3] rounded-2xl text-sm text-[#302E35] focus:outline-none focus:ring-2 focus:ring-[#7E57C2]/40 transition-all"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword(!showPassword)}
                    className="absolute inset-y-0 right-0 pr-3.5 flex items-center text-[#77727D] hover:text-[#302E35]"
                  >
                    {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                  </button>
                </div>
              </div>

              <div className="flex items-center gap-3 pt-2">
                <ClayButton
                  type="button"
                  color="#F8F5EF"
                  textColor="#77727D"
                  onClick={onCancel}
                  className="flex-1 py-2 text-sm rounded-2xl"
                >
                  Cancel
                </ClayButton>
                <ClayButton
                  type="submit"
                  color="#D1C5F4"
                  textColor="#302E35"
                  disabled={isSubmitting}
                  className="flex-1 py-2 text-sm rounded-2xl"
                >
                  {isSubmitting ? 'Verifying...' : 'Link & Continue'}
                </ClayButton>
              </div>
            </form>
          </ClayCard>
        </motion.div>
      </div>
    </AnimatePresence>
  );
}
