import { useState, useEffect } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { CloudUpload, CheckCircle2, AlertCircle, X, ArrowRight, ShieldCheck, Database } from 'lucide-react';
import { ClayButton, UserAvatarIcon } from './ClayComponents';
import { checkLocalMigrationStatus, migrateLocalUserToCloud, type MigrationResult } from '../../services/migrationService';
import { useAuth } from '../../hooks/useAuth';
import { useApp } from '../../hooks/useAppState';
import type { User } from '../../types/auth';

interface MigrationModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSuccess?: () => void;
}

export default function MigrationModal({ isOpen, onClose, onSuccess }: MigrationModalProps) {
  const { login } = useAuth();
  const { refreshAllData } = useApp();

  const [unmigratedUsers, setUnmigratedUsers] = useState<User[]>([]);
  const [selectedUser, setSelectedUser] = useState<User | null>(null);
  const [password, setPassword] = useState('');
  const [isMigrating, setIsMigrating] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [migrationResult, setMigrationResult] = useState<MigrationResult | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    let active = true;
    checkLocalMigrationStatus().then(({ unmigratedUsers }) => {
      if (!active) return;
      setUnmigratedUsers(unmigratedUsers);
      setSelectedUser(previous => previous ?? unmigratedUsers[0] ?? null);
    });
    return () => { active = false; };
  }, [isOpen]);

  async function handleStartMigration(e: React.FormEvent) {
    e.preventDefault();
    if (!selectedUser) return;
    if (!password) {
      setErrorMsg('Please enter your account password to verify ownership.');
      return;
    }

    setIsMigrating(true);
    setErrorMsg(null);

    try {
      const result = await migrateLocalUserToCloud(selectedUser, password);
      setMigrationResult(result);
      // Log in to cloud session
      await login(selectedUser.username, password);
      await refreshAllData();
      if (onSuccess) onSuccess();
    } catch (err: any) {
      setErrorMsg(err.message || 'Migration failed. Please check your password and try again.');
    } finally {
      setIsMigrating(false);
    }
  }

  if (!isOpen) return null;

  function handleClose() {
    setErrorMsg(null);
    setMigrationResult(null);
    setPassword('');
    onClose();
  }

  return (
    <AnimatePresence>
      <div
        className="fixed inset-0 z-50 flex items-center justify-center p-4"
        style={{ background: 'rgba(0,0,0,0.4)' }}
        onClick={handleClose}
      >
        <motion.div
          initial={{ scale: 0.9, opacity: 0 }}
          animate={{ scale: 1, opacity: 1 }}
          exit={{ scale: 0.9, opacity: 0 }}
          className="w-full max-w-lg rounded-3xl p-6 sm:p-8"
          style={{ background: '#FFFFFF', boxShadow: '0 25px 70px rgba(0,0,0,0.2)' }}
          onClick={e => e.stopPropagation()}
        >
          {/* Header */}
          <div className="flex justify-between items-start mb-5">
            <div className="flex items-center gap-3">
              <div className="w-12 h-12 rounded-2xl bg-[#D1C5F4] flex items-center justify-center">
                <CloudUpload size={24} color="#302E35" />
              </div>
              <div>
                <h2 className="text-xl font-bold text-[#302E35]">Cloud Migration</h2>
                <p className="text-xs text-[#77727D]">Sync local IndexedDB progress to QuestDSA Cloud</p>
              </div>
            </div>
            <button onClick={handleClose} className="p-1.5 rounded-xl hover:bg-black/5 cursor-pointer text-[#77727D]">
              <X size={18} />
            </button>
          </div>

          {migrationResult ? (
            <div className="space-y-4">
              <div className="p-4 rounded-2xl bg-[#B9D8C5] text-[#302E35] flex items-start gap-3">
                <CheckCircle2 size={20} className="flex-shrink-0 mt-0.5" />
                <div>
                  <div className="font-bold text-sm">Migration Complete!</div>
                  <div className="text-xs mt-1">{migrationResult.message}</div>
                </div>
              </div>

              {migrationResult.conflicts.length > 0 && (
                <div className="p-3.5 rounded-2xl bg-[#F8F5EF] text-xs space-y-1">
                  <div className="font-bold text-[#77727D]">Conflict Resolution Notes:</div>
                  {migrationResult.conflicts.map((c, i) => (
                    <div key={i} className="text-[#302E35]">• {c}</div>
                  ))}
                </div>
              )}

              <div className="pt-2 flex justify-end">
                <ClayButton color="#D1C5F4" onClick={handleClose}>
                  Continue to QuestDSA
                </ClayButton>
              </div>
            </div>
          ) : unmigratedUsers.length === 0 ? (
            <div className="text-center py-6">
              <Database size={36} className="mx-auto text-[#77727D] mb-2" />
              <div className="font-bold text-[#302E35] mb-1">No Local Data Found</div>
              <p className="text-xs text-[#77727D]">All accounts are already synchronized with QuestDSA Cloud.</p>
              <div className="mt-4">
                <ClayButton color="#F8F5EF" onClick={handleClose}>Close</ClayButton>
              </div>
            </div>
          ) : (
            <form onSubmit={handleStartMigration} className="space-y-4">
              <div className="p-3.5 rounded-2xl bg-[#F8F5EF] text-xs text-[#77727D] flex items-start gap-2.5">
                <ShieldCheck size={18} className="flex-shrink-0 text-[#69B990]" />
                <div>
                  Your local progress and notes in IndexedDB will be preserved as a permanent backup and safely mirrored to the QuestDSA cloud backend.
                </div>
              </div>

              {/* Select Local User Account */}
              <div>
                <label className="text-xs font-bold text-[#302E35] mb-1.5 block">
                  Select Local Account
                </label>
                <div className="space-y-2">
                  {unmigratedUsers.map(u => (
                    <div
                      key={u.id}
                      onClick={() => setSelectedUser(u)}
                      className={`p-3 rounded-2xl border-2 flex items-center justify-between cursor-pointer transition-all ${
                        selectedUser?.id === u.id ? 'border-[#302E35] bg-[#F8F5EF]' : 'border-black/5 hover:border-black/10'
                      }`}
                    >
                      <div className="flex items-center gap-2.5">
                        <UserAvatarIcon avatar={u.avatar} size={28} />
                        <div>
                          <div className="text-sm font-bold text-[#302E35]">{u.fullName || u.username}</div>
                          <div className="text-xs text-[#77727D]">@{u.username} • {u.email}</div>
                        </div>
                      </div>
                      <span className="text-xs font-semibold text-[#77727D]">Local User</span>
                    </div>
                  ))}
                </div>
              </div>

              {/* Enter Password */}
              <div>
                <label className="text-xs font-bold text-[#302E35] mb-1.5 block">
                  Account Password
                </label>
                <input
                  type="password"
                  value={password}
                  onChange={e => setPassword(e.target.value)}
                  placeholder="Enter your local account password"
                  className="w-full px-3.5 py-2.5 rounded-2xl text-sm outline-none bg-[#F8F5EF]"
                  style={{ boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.06)' }}
                  required
                />
              </div>

              {errorMsg && (
                <div className="p-3 rounded-2xl bg-[#F2B8A8] text-xs font-semibold text-[#302E35] flex items-center gap-2">
                  <AlertCircle size={15} />
                  {errorMsg}
                </div>
              )}

              <div className="pt-2 flex justify-end gap-2">
                <ClayButton color="#F2F0EA" onClick={handleClose} type="button">
                  Cancel
                </ClayButton>
                <ClayButton color="#D1C5F4" type="submit" disabled={isMigrating}>
                  {isMigrating ? (
                    'Migrating Data...'
                  ) : (
                    <>
                      Start Migration <ArrowRight size={14} className="inline ml-1" />
                    </>
                  )}
                </ClayButton>
              </div>
            </form>
          )}
        </motion.div>
      </div>
    </AnimatePresence>
  );
}
