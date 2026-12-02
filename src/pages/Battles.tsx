import { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { motion, AnimatePresence } from 'framer-motion';
import {
  Swords, Shield, Trophy, Flame, Users, Clock, Play, Plus, X,
  AlertCircle, CheckCircle2, Sparkles, RefreshCw
} from 'lucide-react';
import { ClayCard, ClayButton, UserAvatarIcon } from '../components/ui/ClayComponents';
import { battleApi } from '../services/api/battleApi';
import type {
  BattleResponse,
  BattleInvitationResponse,
  BattleLeaderboardEntry,
  UserRatingStatsResponse,
  BattleDifficulty,
} from '../services/api/types';

export default function Battles() {
  const navigate = useNavigate();

  // State
  const [stats, setStats] = useState<UserRatingStatsResponse | null>(null);
  const [history, setHistory] = useState<BattleResponse[]>([]);
  const [leaderboard, setLeaderboard] = useState<BattleLeaderboardEntry[]>([]);
  const [incomingInvites, setIncomingInvites] = useState<BattleInvitationResponse[]>([]);
  const [outgoingInvites, setOutgoingInvites] = useState<BattleInvitationResponse[]>([]);
  const [activeBattle, setActiveBattle] = useState<BattleResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  // Matchmaking Queue State
  const [isQueued, setIsQueued] = useState(false);
  const [queueElapsed, setQueueElapsed] = useState(0);

  // Dialog States
  const [showMatchmakingModal, setShowMatchmakingModal] = useState(false);
  const [showChallengeModal, setShowChallengeModal] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  // Form states for Matchmaking
  const [mmLanguage, setMmLanguage] = useState('python');
  const [mmDifficulty, setMmDifficulty] = useState<BattleDifficulty>('EASY');
  const [mmDuration, setMmDuration] = useState(900);

  // Form states for Friend Challenge
  const [friendUsername, setFriendUsername] = useState('');
  const [challengeLanguage, setChallengeLanguage] = useState('python');
  const [challengeDifficulty, setChallengeDifficulty] = useState<BattleDifficulty>('EASY');
  const [challengeDuration, setChallengeDuration] = useState(900);
  const [submittingChallenge, setSubmittingChallenge] = useState(false);

  // Load all initial data
  const loadData = useCallback(async () => {
    try {
      setRefreshing(true);
      const [statsRes, historyRes, lbRes, incRes, outRes, mmStatus] = await Promise.all([
        battleApi.getMyStats().catch(() => null),
        battleApi.getBattleHistory(0, 10).catch(() => ({ content: [] })),
        battleApi.getLeaderboard(0, 10).catch(() => ({ content: [] })),
        battleApi.getIncomingInvitations().catch(() => []),
        battleApi.getOutgoingInvitations().catch(() => []),
        battleApi.getMatchmakingStatus().catch(() => null),
      ]);

      if (statsRes) setStats(statsRes);
      if (historyRes?.content) setHistory(historyRes.content);
      if (lbRes?.content) setLeaderboard(lbRes.content);
      if (incRes) setIncomingInvites(incRes);
      if (outRes) setOutgoingInvites(outRes);

      if (mmStatus?.queued) {
        setIsQueued(true);
      } else {
        setIsQueued(false);
      }

      // Check if there is an active battle in history
      const active = historyRes?.content?.find((b: BattleResponse) =>
        b.status === 'READY' || b.status === 'IN_PROGRESS' || b.status === 'WAITING_FOR_OPPONENT'
      );
      setActiveBattle(active || null);

    } catch (e) {
      console.error('Failed to load battle data', e);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [navigate]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  // Polling for matchmaking queue and incoming invitations
  useEffect(() => {
    const interval = setInterval(async () => {
      try {
        if (isQueued) {
          setQueueElapsed(prev => prev + 2);
          const mmStatus = await battleApi.getMatchmakingStatus();
          if (mmStatus?.matched && mmStatus.battleId) {
            setIsQueued(false);
            navigate(`/battles/${mmStatus.battleId}`);
          } else if (!mmStatus?.queued) {
            setIsQueued(false);
          }
        }

        // Periodically poll incoming invites
        const incRes = await battleApi.getIncomingInvitations();
        setIncomingInvites(incRes || []);
      } catch (e) {
        // Ignore polling errors
      }
    }, 2000);

    return () => clearInterval(interval);
  }, [isQueued, navigate]);

  // Handlers
  const handleStartMatchmaking = async () => {
    try {
      setErrorMsg(null);
      const res = await battleApi.joinMatchmaking({
        language: mmLanguage,
        difficulty: mmDifficulty,
        durationSeconds: mmDuration,
      });

      setShowMatchmakingModal(false);
      if (res.matched && res.battleId) {
        navigate(`/battles/${res.battleId}`);
      } else {
        setIsQueued(true);
        setQueueElapsed(0);
        setSuccessMsg('Entered matchmaking pool! Searching for opponent...');
      }
    } catch (err: any) {
      setErrorMsg(err.message || 'Failed to join matchmaking queue');
    }
  };

  const handleCancelMatchmaking = async () => {
    try {
      await battleApi.leaveMatchmaking();
      setIsQueued(false);
      setSuccessMsg('Cancelled matchmaking');
    } catch (err: any) {
      setErrorMsg(err.message || 'Failed to leave queue');
    }
  };

  const handleSendChallenge = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!friendUsername.trim()) {
      setErrorMsg('Please enter a username');
      return;
    }

    try {
      setSubmittingChallenge(true);
      setErrorMsg(null);
      const battle = await battleApi.createInvitation({
        inviteeUsername: friendUsername.trim(),
        difficulty: challengeDifficulty,
        language: challengeLanguage,
        durationSeconds: challengeDuration,
      });

      setShowChallengeModal(false);
      setFriendUsername('');
      setSuccessMsg(`Challenge invitation sent to ${friendUsername.trim()}!`);
      loadData();
      navigate(`/battles/${battle.id}`);
    } catch (err: any) {
      setErrorMsg(err.message || 'Failed to send challenge');
    } finally {
      setSubmittingChallenge(false);
    }
  };

  const handleAcceptInvite = async (inviteId: number) => {
    try {
      setErrorMsg(null);
      const battle = await battleApi.acceptInvitation(inviteId);
      navigate(`/battles/${battle.id}`);
    } catch (err: any) {
      setErrorMsg(err.message || 'Failed to accept invitation');
    }
  };

  const handleDeclineInvite = async (inviteId: number) => {
    try {
      await battleApi.declineInvitation(inviteId);
      setIncomingInvites(prev => prev.filter(i => i.id !== inviteId));
      setSuccessMsg('Invitation declined');
    } catch (err: any) {
      setErrorMsg(err.message || 'Failed to decline invitation');
    }
  };

  const handleCancelInvite = async (inviteId: number) => {
    try {
      await battleApi.cancelInvitation(inviteId);
      setOutgoingInvites(prev => prev.filter(i => i.id !== inviteId));
      setSuccessMsg('Invitation cancelled');
    } catch (err: any) {
      setErrorMsg(err.message || 'Failed to cancel invitation');
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center min-h-[60vh]">
        <div className="w-10 h-10 rounded-full border-3 border-purple-200 border-t-purple-600 animate-spin" />
      </div>
    );
  }

  return (
    <div className="max-w-7xl mx-auto space-y-6 pb-12">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-3">
            <div className="w-12 h-12 rounded-2xl bg-[#E8E0F8] flex items-center justify-center text-[#7E57C2] shadow-sm">
              <Swords className="w-6 h-6" />
            </div>
            <div>
              <h1 className="text-2xl font-black tracking-tight" style={{ color: '#2B2830' }}>
                CODE BATTLES
              </h1>
              <p className="text-sm font-semibold" style={{ color: '#7E57C2' }}>
                1v1 Real-Time Algorithm Showdowns & Competitive Elo Rating
              </p>
            </div>
          </div>
        </div>

        <div className="flex items-center gap-3">
          <button
            onClick={() => loadData()}
            className="p-2.5 rounded-2xl bg-white border border-black/5 hover:bg-black/5 text-[#6B6575] transition-colors"
            title="Refresh"
          >
            <RefreshCw className={`w-4 h-4 ${refreshing ? 'animate-spin' : ''}`} />
          </button>

          <ClayButton
            onClick={() => setShowMatchmakingModal(true)}
            color="#7E57C2"
            textColor="#FFFFFF"
            className="flex items-center gap-2 font-bold px-5 py-2.5"
          >
            <Play className="w-4 h-4 fill-current" />
            <span>Quick Match</span>
          </ClayButton>

          <ClayButton
            onClick={() => setShowChallengeModal(true)}
            color="#FFFFFF"
            textColor="#302E35"
            className="flex items-center gap-2 font-bold px-5 py-2.5 border border-black/5"
          >
            <Plus className="w-4 h-4" />
            <span>Challenge Friend</span>
          </ClayButton>
        </div>
      </div>

      {/* Alert Banners */}
      <AnimatePresence>
        {errorMsg && (
          <motion.div
            initial={{ opacity: 0, y: -10 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -10 }}
            className="flex items-center justify-between p-4 rounded-2xl bg-red-50 border border-red-200 text-red-700 text-sm font-medium"
          >
            <div className="flex items-center gap-2">
              <AlertCircle className="w-5 h-5 flex-shrink-0" />
              <span>{errorMsg}</span>
            </div>
            <button onClick={() => setErrorMsg(null)} className="p-1 hover:bg-red-100 rounded-lg">
              <X className="w-4 h-4" />
            </button>
          </motion.div>
        )}

        {successMsg && (
          <motion.div
            initial={{ opacity: 0, y: -10 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -10 }}
            className="flex items-center justify-between p-4 rounded-2xl bg-emerald-50 border border-emerald-200 text-emerald-700 text-sm font-medium"
          >
            <div className="flex items-center gap-2">
              <CheckCircle2 className="w-5 h-5 flex-shrink-0" />
              <span>{successMsg}</span>
            </div>
            <button onClick={() => setSuccessMsg(null)} className="p-1 hover:bg-emerald-100 rounded-lg">
              <X className="w-4 h-4" />
            </button>
          </motion.div>
        )}

        {/* Live Matchmaking Queue Banner */}
        {isQueued && (
          <motion.div
            initial={{ opacity: 0, scale: 0.98 }}
            animate={{ opacity: 1, scale: 1 }}
            className="p-5 rounded-3xl bg-gradient-to-r from-[#7E57C2] to-[#5E35B1] text-white shadow-xl flex items-center justify-between"
          >
            <div className="flex items-center gap-4">
              <div className="w-12 h-12 rounded-2xl bg-white/20 flex items-center justify-center animate-spin">
                <Swords className="w-6 h-6" />
              </div>
              <div>
                <div className="font-extrabold text-lg">Searching for an opponent...</div>
                <div className="text-sm text-purple-100 font-medium">
                  Queue time: {Math.floor(queueElapsed / 60)}:{(queueElapsed % 60).toString().padStart(2, '0')} • Fair rating matching (±300)
                </div>
              </div>
            </div>

            <button
              onClick={handleCancelMatchmaking}
              className="px-4 py-2 rounded-xl bg-white/10 hover:bg-white/20 text-white text-sm font-bold transition-all border border-white/20"
            >
              Cancel Queue
            </button>
          </motion.div>
        )}

        {/* Active Battle In Progress Banner */}
        {activeBattle && !isQueued && (
          <motion.div
            initial={{ opacity: 0, y: -10 }}
            animate={{ opacity: 1, y: 0 }}
            className="p-4 rounded-3xl bg-amber-50 border border-amber-200 text-amber-900 flex items-center justify-between"
          >
            <div className="flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-amber-200 text-amber-900 flex items-center justify-center font-bold">
                <Clock className="w-5 h-5 animate-pulse" />
              </div>
              <div>
                <div className="font-bold text-sm">You have an active battle in progress!</div>
                <div className="text-xs text-amber-700 font-medium">
                  Status: {activeBattle.status} • {activeBattle.problem?.title || 'Battle Problem'}
                </div>
              </div>
            </div>
            <ClayButton
              onClick={() => navigate(`/battles/${activeBattle.id}`)}
              color="#F59E0B"
              textColor="#FFFFFF"
              className="font-bold text-xs px-4 py-2"
            >
              Resume Battle
            </ClayButton>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Top Stats Overview Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {/* Rating Card */}
        <ClayCard className="flex items-center gap-4 border border-purple-100 bg-gradient-to-br from-white to-[#FAF8FF]">
          <div className="w-14 h-14 rounded-2xl bg-[#E8E0F8] flex items-center justify-center text-[#7E57C2]">
            <Trophy className="w-7 h-7" />
          </div>
          <div className="flex-1">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold uppercase tracking-wider text-[#6B6575]">Competitive Elo</span>
              <span className="text-[10px] font-black uppercase px-2 py-0.5 rounded-full bg-purple-100 text-[#7E57C2] border border-purple-200">
                {stats?.tier || (stats?.rating ? (stats.rating >= 2000 ? 'MASTER' : stats.rating >= 1800 ? 'DIAMOND' : stats.rating >= 1600 ? 'PLATINUM' : stats.rating >= 1400 ? 'GOLD' : stats.rating >= 1200 ? 'SILVER' : 'BRONZE') : 'SILVER')}
              </span>
            </div>
            <div className="text-2xl font-black text-[#2B2830]">
              {stats?.rating ?? 1200}
            </div>
            <div className="text-xs font-semibold text-[#7E57C2]">
              Peak: {stats?.peakRating ?? 1200}
            </div>
          </div>
        </ClayCard>

        {/* Win Rate Card */}
        <ClayCard className="flex items-center gap-4 border border-emerald-100 bg-gradient-to-br from-white to-[#F6FCF8]">
          <div className="w-14 h-14 rounded-2xl bg-emerald-100 flex items-center justify-center text-emerald-700">
            <Shield className="w-7 h-7" />
          </div>
          <div>
            <div className="text-xs font-bold uppercase tracking-wider text-[#6B6575]">Win Rate</div>
            <div className="text-2xl font-black text-[#2B2830]">
              {stats?.winRate ?? 0}%
            </div>
            <div className="text-xs font-semibold text-emerald-700">
              {stats?.wins ?? 0}W - {stats?.losses ?? 0}L - {stats?.draws ?? 0}D
            </div>
          </div>
        </ClayCard>

        {/* Win Streak Card */}
        <ClayCard className="flex items-center gap-4 border border-amber-100 bg-gradient-to-br from-white to-[#FFFDF5]">
          <div className="w-14 h-14 rounded-2xl bg-amber-100 flex items-center justify-center text-amber-700">
            <Flame className="w-7 h-7" />
          </div>
          <div>
            <div className="text-xs font-bold uppercase tracking-wider text-[#6B6575]">Win Streak</div>
            <div className="text-2xl font-black text-[#2B2830]">
              {stats?.winStreak ?? 0}
            </div>
            <div className="text-xs font-semibold text-amber-700">
              Best Streak: {stats?.highestWinStreak ?? 0}
            </div>
          </div>
        </ClayCard>

        {/* Reward Card */}
        <ClayCard className="flex items-center gap-4 border border-blue-100 bg-gradient-to-br from-white to-[#F5FAFF]">
          <div className="w-14 h-14 rounded-2xl bg-blue-100 flex items-center justify-center text-blue-700">
            <Sparkles className="w-7 h-7" />
          </div>
          <div>
            <div className="text-xs font-bold uppercase tracking-wider text-[#6B6575]">Rewards / Match</div>
            <div className="text-2xl font-black text-[#2B2830]">
              +75 XP
            </div>
            <div className="text-xs font-semibold text-blue-700">
              Win (+75) • Draw (+40) • Loss (+25)
            </div>
          </div>
        </ClayCard>
      </div>

      {/* Pending Invitations Section (if any) */}
      {(incomingInvites.length > 0 || outgoingInvites.length > 0) && (
        <div className="space-y-4">
          <h2 className="text-lg font-black tracking-tight" style={{ color: '#2B2830' }}>
            Battle Invitations
          </h2>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {/* Incoming */}
            <ClayCard className="space-y-3">
              <div className="flex items-center justify-between pb-2 border-b border-black/5">
                <span className="font-bold text-sm text-[#2B2830]">Incoming Challenges ({incomingInvites.length})</span>
                <span className="text-xs text-[#7E57C2] font-semibold">10m expiry</span>
              </div>

              {incomingInvites.length === 0 ? (
                <div className="text-xs text-[#6B6575] py-4 text-center">No pending incoming challenges</div>
              ) : (
                <div className="space-y-2">
                  {incomingInvites.map(inv => (
                    <div key={inv.id} className="p-3 rounded-2xl bg-[#FAF8FF] border border-purple-100 flex items-center justify-between">
                      <div className="flex items-center gap-3">
                        <div className="w-9 h-9 rounded-xl bg-purple-200 text-purple-800 flex items-center justify-center">
                          <UserAvatarIcon avatar={inv.inviterAvatar} size={18} />
                        </div>
                        <div>
                          <div className="text-sm font-bold text-[#2B2830]">{inv.inviterUsername}</div>
                          <div className="text-xs text-[#6B6575]">
                            {inv.difficulty} • {inv.language} • {Math.round(inv.durationSeconds / 60)} min
                          </div>
                        </div>
                      </div>

                      <div className="flex items-center gap-2">
                        <ClayButton
                          onClick={() => handleAcceptInvite(inv.id)}
                          color="#7E57C2"
                          textColor="#FFFFFF"
                          className="text-xs font-bold px-3 py-1.5"
                        >
                          Accept
                        </ClayButton>
                        <button
                          onClick={() => handleDeclineInvite(inv.id)}
                          className="p-1.5 rounded-xl hover:bg-black/5 text-[#6B6575]"
                          title="Decline"
                        >
                          <X className="w-4 h-4" />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </ClayCard>

            {/* Outgoing */}
            <ClayCard className="space-y-3">
              <div className="flex items-center justify-between pb-2 border-b border-black/5">
                <span className="font-bold text-sm text-[#2B2830]">Sent Challenges ({outgoingInvites.length})</span>
                <span className="text-xs text-[#6B6575] font-semibold">Waiting for response</span>
              </div>

              {outgoingInvites.length === 0 ? (
                <div className="text-xs text-[#6B6575] py-4 text-center">No outgoing challenges sent</div>
              ) : (
                <div className="space-y-2">
                  {outgoingInvites.map(inv => (
                    <div key={inv.id} className="p-3 rounded-2xl bg-white border border-black/5 flex items-center justify-between">
                      <div className="flex items-center gap-3">
                        <div className="w-9 h-9 rounded-xl bg-gray-100 text-gray-700 flex items-center justify-center">
                          <UserAvatarIcon avatar={inv.inviteeAvatar} size={18} />
                        </div>
                        <div>
                          <div className="text-sm font-bold text-[#2B2830]">{inv.inviteeUsername}</div>
                          <div className="text-xs text-[#6B6575]">
                            {inv.difficulty} • {inv.language} • {Math.round(inv.durationSeconds / 60)} min
                          </div>
                        </div>
                      </div>

                      <button
                        onClick={() => handleCancelInvite(inv.id)}
                        className="text-xs font-bold text-red-600 hover:text-red-700 px-3 py-1.5 rounded-xl hover:bg-red-50"
                      >
                        Cancel
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </ClayCard>
          </div>
        </div>
      )}

      {/* Main Grid: Match History & Leaderboard */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Match History (2 Columns) */}
        <div className="lg:col-span-2 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-black tracking-tight" style={{ color: '#2B2830' }}>
              Recent Battle History
            </h2>
            <span className="text-xs font-semibold text-[#6B6575]">Last 10 Battles</span>
          </div>

          {history.length === 0 ? (
            <ClayCard className="text-center py-12 space-y-3">
              <div className="w-12 h-12 rounded-2xl bg-[#E8E0F8] text-[#7E57C2] mx-auto flex items-center justify-center">
                <Swords className="w-6 h-6" />
              </div>
              <div className="text-base font-bold text-[#2B2830]">No battles fought yet</div>
              <div className="text-xs text-[#6B6575] max-w-sm mx-auto">
                Step into the arena! Join public matchmaking or challenge a friend to test your DSA speed and accuracy.
              </div>
              <ClayButton
                onClick={() => setShowMatchmakingModal(true)}
                color="#7E57C2"
                textColor="#FFFFFF"
                className="text-xs font-bold px-4 py-2 mt-2"
              >
                Start First Battle
              </ClayButton>
            </ClayCard>
          ) : (
            <div className="space-y-3">
              {history.map(battle => {
                const isWinner = battle.winner?.id === stats?.userId;
                const isDraw = battle.isDraw;
                const opponent = battle.participants?.find(p => p.userId !== stats?.userId);
                const userParticipant = battle.participants?.find(p => p.userId === stats?.userId);

                return (
                  <ClayCard
                    key={battle.id}
                    className="p-4 hover:border-purple-200 transition-all cursor-pointer"
                    onClick={() => navigate(`/battles/${battle.id}`)}
                  >
                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                      <div className="flex items-center gap-3">
                        {/* Result Badge */}
                        <div
                          className={`w-12 h-12 rounded-2xl flex flex-col items-center justify-center font-black text-xs ${
                            battle.status === 'IN_PROGRESS' || battle.status === 'READY'
                              ? 'bg-amber-100 text-amber-800 animate-pulse'
                              : isWinner
                              ? 'bg-emerald-100 text-emerald-800'
                              : isDraw
                              ? 'bg-amber-100 text-amber-800'
                              : 'bg-red-100 text-red-800'
                          }`}
                        >
                          <span>
                            {battle.status === 'IN_PROGRESS' || battle.status === 'READY'
                              ? 'LIVE'
                              : isWinner
                              ? 'WIN'
                              : isDraw
                              ? 'DRAW'
                              : 'LOSS'}
                          </span>
                          {userParticipant?.ratingDelta !== undefined && userParticipant?.ratingDelta !== 0 && (
                            <span className="text-[10px]">
                              {userParticipant.ratingDelta > 0 ? `+${userParticipant.ratingDelta}` : userParticipant.ratingDelta}
                            </span>
                          )}
                        </div>

                        <div>
                          <div className="text-sm font-bold text-[#2B2830] flex items-center gap-2">
                            <span>vs {opponent?.username || 'Opponent'}</span>
                            <span className="text-[10px] px-2 py-0.5 rounded-full bg-black/5 font-semibold text-[#6B6575]">
                              {battle.mode}
                            </span>
                          </div>
                          <div className="text-xs text-[#6B6575] mt-0.5">
                            {battle.problem?.title || 'Battle Problem'} • {battle.difficulty} • {battle.language}
                          </div>
                        </div>
                      </div>

                      <div className="flex items-center justify-between sm:justify-end gap-4 text-xs text-[#6B6575]">
                        <div className="text-right">
                          <div className="font-bold text-[#2B2830]">
                            {userParticipant?.passedTestCases ?? 0}/{userParticipant?.totalTestCases ?? 6} Tests
                          </div>
                          <div>Score: {userParticipant?.score ?? 0}</div>
                        </div>
                        <div className="text-right">
                          <div className="font-semibold text-purple-700">+{userParticipant?.xpAwarded ?? 0} XP</div>
                          <div>{new Date(battle.createdAt).toLocaleDateString()}</div>
                        </div>
                      </div>
                    </div>
                  </ClayCard>
                );
              })}
            </div>
          )}
        </div>

        {/* Competitive Leaderboard (1 Column) */}
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-black tracking-tight" style={{ color: '#2B2830' }}>
              Top Warriors
            </h2>
            <span className="text-xs font-semibold text-[#7E57C2]">Global Elo</span>
          </div>

          <ClayCard className="p-0 overflow-hidden divide-y divide-black/5">
            {leaderboard.length === 0 ? (
              <div className="text-xs text-[#6B6575] py-8 text-center">No ranked warriors yet</div>
            ) : (
              leaderboard.map((player, idx) => (
                <div
                  key={`${player.userId}-${idx}`}
                  className={`p-3.5 flex items-center justify-between ${
                    player.userId === stats?.userId ? 'bg-purple-50/70 font-bold' : ''
                  }`}
                >
                  <div className="flex items-center gap-3">
                    <span
                      className={`w-6 text-center text-xs font-black ${
                        idx === 0
                          ? 'text-amber-500'
                          : idx === 1
                          ? 'text-slate-400'
                          : idx === 2
                          ? 'text-amber-700'
                          : 'text-[#6B6575]'
                      }`}
                    >
                      #{player.rank || idx + 1}
                    </span>

                    <div className="w-8 h-8 rounded-xl bg-purple-100 text-purple-700 flex items-center justify-center">
                      <UserAvatarIcon avatar={player.avatar} size={16} />
                    </div>

                    <div>
                      <div className="text-xs font-bold text-[#2B2830]">
                        {player.username}
                        {player.userId === stats?.userId && (
                          <span className="ml-1 text-[10px] text-purple-700 font-extrabold">(You)</span>
                        )}
                      </div>
                      <div className="text-[10px] text-[#6B6575]">
                        {player.wins}W • Streak: {player.winStreak}🔥
                      </div>
                    </div>
                  </div>

                  <div className="text-right">
                    <div className="text-sm font-black text-[#7E57C2]">{player.rating}</div>
                    <div className="text-[10px] text-[#6B6575]">Elo</div>
                  </div>
                </div>
              ))
            )}
          </ClayCard>
        </div>
      </div>

      {/* Matchmaking Setup Modal */}
      <AnimatePresence>
        {showMatchmakingModal && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-sm">
            <motion.div
              initial={{ scale: 0.95, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.95, opacity: 0 }}
              className="w-full max-w-md bg-white rounded-3xl p-6 shadow-2xl border border-black/5 space-y-5"
            >
              <div className="flex items-center justify-between pb-3 border-b border-black/5">
                <div className="flex items-center gap-2">
                  <div className="w-9 h-9 rounded-xl bg-purple-100 text-purple-700 flex items-center justify-center">
                    <Swords className="w-5 h-5" />
                  </div>
                  <h3 className="text-lg font-black text-[#2B2830]">Quick Match Setup</h3>
                </div>
                <button onClick={() => setShowMatchmakingModal(false)} className="p-1 rounded-lg hover:bg-black/5">
                  <X className="w-5 h-5 text-[#6B6575]" />
                </button>
              </div>

              <div className="space-y-4">
                {/* Language Select */}
                <div>
                  <label className="block text-xs font-bold uppercase text-[#6B6575] mb-1.5">Programming Language</label>
                  <div className="grid grid-cols-2 gap-2">
                    {[
                      { id: 'python', label: 'Python 3' },
                      { id: 'java', label: 'Java 17' },
                      { id: 'cpp', label: 'C++ 17' },
                      { id: 'javascript', label: 'JavaScript' },
                    ].map(lang => (
                      <button
                        key={lang.id}
                        type="button"
                        onClick={() => setMmLanguage(lang.id)}
                        className={`p-2.5 rounded-xl text-xs font-bold border transition-all ${
                          mmLanguage === lang.id
                            ? 'bg-[#7E57C2] text-white border-[#7E57C2]'
                            : 'bg-white text-[#302E35] border-black/10 hover:border-purple-300'
                        }`}
                      >
                        {lang.label}
                      </button>
                    ))}
                  </div>
                </div>

                {/* Difficulty Select */}
                <div>
                  <label className="block text-xs font-bold uppercase text-[#6B6575] mb-1.5">Problem Difficulty</label>
                  <div className="grid grid-cols-3 gap-2">
                    {(['EASY', 'MEDIUM', 'HARD'] as BattleDifficulty[]).map(diff => (
                      <button
                        key={diff}
                        type="button"
                        onClick={() => setMmDifficulty(diff)}
                        className={`p-2 rounded-xl text-xs font-bold border transition-all ${
                          mmDifficulty === diff
                            ? diff === 'EASY'
                              ? 'bg-emerald-600 text-white border-emerald-600'
                              : diff === 'MEDIUM'
                              ? 'bg-amber-600 text-white border-amber-600'
                              : 'bg-red-600 text-white border-red-600'
                            : 'bg-white text-[#302E35] border-black/10 hover:border-black/20'
                        }`}
                      >
                        {diff}
                      </button>
                    ))}
                  </div>
                </div>

                {/* Duration Select */}
                <div>
                  <label className="block text-xs font-bold uppercase text-[#6B6575] mb-1.5">Battle Duration</label>
                  <div className="grid grid-cols-3 gap-2">
                    {[
                      { sec: 900, label: '15 Minutes' },
                      { sec: 1800, label: '30 Minutes' },
                      { sec: 3600, label: '60 Minutes' },
                    ].map(d => (
                      <button
                        key={d.sec}
                        type="button"
                        onClick={() => setMmDuration(d.sec)}
                        className={`p-2 rounded-xl text-xs font-bold border transition-all ${
                          mmDuration === d.sec
                            ? 'bg-[#7E57C2] text-white border-[#7E57C2]'
                            : 'bg-white text-[#302E35] border-black/10 hover:border-black/20'
                        }`}
                      >
                        {d.label}
                      </button>
                    ))}
                  </div>
                </div>
              </div>

              <div className="flex items-center gap-3 pt-3">
                <button
                  type="button"
                  onClick={() => setShowMatchmakingModal(false)}
                  className="w-1/2 py-2.5 rounded-2xl border border-black/10 text-xs font-bold text-[#6B6575] hover:bg-black/5"
                >
                  Cancel
                </button>
                <ClayButton
                  onClick={handleStartMatchmaking}
                  color="#7E57C2"
                  textColor="#FFFFFF"
                  className="w-1/2 py-2.5 text-xs font-bold"
                >
                  Find Opponent
                </ClayButton>
              </div>
            </motion.div>
          </div>
        )}

        {/* Friend Challenge Modal */}
        {showChallengeModal && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-sm">
            <motion.div
              initial={{ scale: 0.95, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.95, opacity: 0 }}
              className="w-full max-w-md bg-white rounded-3xl p-6 shadow-2xl border border-black/5 space-y-5"
            >
              <div className="flex items-center justify-between pb-3 border-b border-black/5">
                <div className="flex items-center gap-2">
                  <div className="w-9 h-9 rounded-xl bg-purple-100 text-purple-700 flex items-center justify-center">
                    <Users className="w-5 h-5" />
                  </div>
                  <h3 className="text-lg font-black text-[#2B2830]">Challenge a Friend</h3>
                </div>
                <button onClick={() => setShowChallengeModal(false)} className="p-1 rounded-lg hover:bg-black/5">
                  <X className="w-5 h-5 text-[#6B6575]" />
                </button>
              </div>

              <form onSubmit={handleSendChallenge} className="space-y-4">
                <div>
                  <label className="block text-xs font-bold uppercase text-[#6B6575] mb-1.5">Friend's QUESTDSA Username</label>
                  <input
                    type="text"
                    required
                    value={friendUsername}
                    onChange={e => setFriendUsername(e.target.value)}
                    placeholder="e.g. warrior99"
                    className="w-full px-4 py-2.5 rounded-2xl border border-black/10 bg-[#FAF8FF] text-sm font-semibold text-[#2B2830] focus:outline-none focus:border-[#7E57C2]"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold uppercase text-[#6B6575] mb-1.5">Programming Language</label>
                  <div className="grid grid-cols-2 gap-2">
                    {[
                      { id: 'python', label: 'Python 3' },
                      { id: 'java', label: 'Java 17' },
                      { id: 'cpp', label: 'C++ 17' },
                      { id: 'javascript', label: 'JavaScript' },
                    ].map(lang => (
                      <button
                        key={lang.id}
                        type="button"
                        onClick={() => setChallengeLanguage(lang.id)}
                        className={`p-2.5 rounded-xl text-xs font-bold border transition-all ${
                          challengeLanguage === lang.id
                            ? 'bg-[#7E57C2] text-white border-[#7E57C2]'
                            : 'bg-white text-[#302E35] border-black/10 hover:border-purple-300'
                        }`}
                      >
                        {lang.label}
                      </button>
                    ))}
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-bold uppercase text-[#6B6575] mb-1.5">Difficulty</label>
                  <div className="grid grid-cols-3 gap-2">
                    {(['EASY', 'MEDIUM', 'HARD'] as BattleDifficulty[]).map(diff => (
                      <button
                        key={diff}
                        type="button"
                        onClick={() => setChallengeDifficulty(diff)}
                        className={`p-2 rounded-xl text-xs font-bold border transition-all ${
                          challengeDifficulty === diff
                            ? diff === 'EASY'
                              ? 'bg-emerald-600 text-white border-emerald-600'
                              : diff === 'MEDIUM'
                              ? 'bg-amber-600 text-white border-amber-600'
                              : 'bg-red-600 text-white border-red-600'
                            : 'bg-white text-[#302E35] border-black/10 hover:border-black/20'
                        }`}
                      >
                        {diff}
                      </button>
                    ))}
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-bold uppercase text-[#6B6575] mb-1.5">Duration</label>
                  <div className="grid grid-cols-3 gap-2">
                    {[
                      { sec: 900, label: '15 Min' },
                      { sec: 1800, label: '30 Min' },
                      { sec: 3600, label: '60 Min' },
                    ].map(d => (
                      <button
                        key={d.sec}
                        type="button"
                        onClick={() => setChallengeDuration(d.sec)}
                        className={`p-2 rounded-xl text-xs font-bold border transition-all ${
                          challengeDuration === d.sec
                            ? 'bg-[#7E57C2] text-white border-[#7E57C2]'
                            : 'bg-white text-[#302E35] border-black/10 hover:border-black/20'
                        }`}
                      >
                        {d.label}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="flex items-center gap-3 pt-3">
                  <button
                    type="button"
                    onClick={() => setShowChallengeModal(false)}
                    className="w-1/2 py-2.5 rounded-2xl border border-black/10 text-xs font-bold text-[#6B6575] hover:bg-black/5"
                  >
                    Cancel
                  </button>
                  <ClayButton
                    type="submit"
                    color="#7E57C2"
                    textColor="#FFFFFF"
                    className="w-1/2 py-2.5 text-xs font-bold"
                  >
                    {submittingChallenge ? 'Sending...' : 'Send Challenge'}
                  </ClayButton>
                </div>
              </form>
            </motion.div>
          </div>
        )}
      </AnimatePresence>
    </div>
  );
}
