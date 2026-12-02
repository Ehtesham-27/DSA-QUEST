import { useState } from 'react';
import { NavLink, Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  LayoutDashboard, Target, Code2, CalendarDays, Map, RefreshCw,
  Brain, Trophy, ChartPie, Settings2, ChevronLeft, ChevronRight, Swords,
  UserRound, LogOut, Sparkles, Shield, BookOpen, Zap
} from 'lucide-react';
import { useAuth } from '../../hooks/useAuth';
import { AVATAR_OPTIONS } from '../../types/auth';

const navItems = [
  { to: '/', icon: LayoutDashboard, label: 'Overview' },
  { to: '/challenge', icon: Target, label: 'Daily Plan' },
  { to: '/battles', icon: Swords, label: 'Code Battles' },
  { to: '/questions', icon: Code2, label: 'All Questions' },
  { to: '/missions', icon: CalendarDays, label: 'Daily Missions' },
  { to: '/roadmap', icon: Map, label: 'Topic Roadmap' },
  { to: '/revision', icon: RefreshCw, label: 'Revision Room' },
  { to: '/patterns', icon: Brain, label: 'Pattern Library' },
  { to: '/achievements', icon: Trophy, label: 'Achievements' },
  { to: '/analytics', icon: ChartPie, label: 'Analytics' },
  { to: '/profile', icon: UserRound, label: 'Profile' },
  { to: '/settings', icon: Settings2, label: 'Settings' },
];

function getAvatarIcon(id?: string) {
  switch (id) {
    case 'wizard': return Sparkles;
    case 'ninja': return Zap;
    case 'archer': return Target;
    case 'paladin': return Shield;
    case 'scholar': return BookOpen;
    default: return Swords;
  }
}

export default function Sidebar() {
  const [collapsed, setCollapsed] = useState(false);
  const { user, logout } = useAuth();

  const avatarObj = AVATAR_OPTIONS.find(a => a.id === user?.avatar) || AVATAR_OPTIONS[0];
  const AvatarIcon = getAvatarIcon(user?.avatar);

  return (
    <>
      {/* Sidebar */}
      <aside
        className={`fixed left-0 top-0 h-full z-50 flex flex-col transition-all duration-300 ${
          collapsed ? 'w-[72px]' : 'w-[240px]'
        }`}
        style={{
          background: '#F2F0EA',
          borderRight: '1px solid rgba(0,0,0,0.06)',
          boxShadow: '4px 0 20px rgba(0,0,0,0.04)',
        }}
      >
        {/* Logo */}
        <Link to="/" className="flex items-center gap-3 px-4 py-5 min-h-[72px] group">
          <div
            className="flex items-center justify-center w-10 h-10 rounded-2xl flex-shrink-0 overflow-hidden p-0.5 transition-transform group-hover:scale-105"
            style={{
              background: '#FFFFFF',
              boxShadow: '0 4px 12px rgba(0,0,0,0.06), inset 0 1px 2px rgba(255,255,255,0.8)',
              border: '1px solid rgba(0,0,0,0.04)',
            }}
          >
            <img
              src="/assets/questdsa-panda.png"
              alt="QuestDSA Panda"
              className="w-full h-full object-contain rounded-xl"
            />
          </div>
          {!collapsed && (
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              className="flex flex-col"
            >
              <span className="text-sm font-extrabold tracking-wide" style={{ color: '#302E35' }}>
                QUEST<span style={{ color: '#7E57C2' }}>DSA</span>
              </span>
              <span className="text-[10px] uppercase font-semibold tracking-wider" style={{ color: '#77727D' }}>
                Personalized DSA Roadmap
              </span>
            </motion.div>
          )}
        </Link>

        {/* Nav items */}
        <nav className="flex-1 px-3 py-2 space-y-1 overflow-y-auto">
          {navItems.map(item => (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded-2xl transition-all duration-200 group ${
                  isActive
                    ? 'shadow-md'
                    : 'hover:bg-white/50'
                }`
              }
              style={({ isActive }) =>
                isActive
                  ? {
                      background: '#fff',
                      boxShadow: '0 4px 14px rgba(0,0,0,0.06), inset 0 1px 2px rgba(255,255,255,0.8)',
                      color: '#302E35',
                    }
                  : { color: '#77727D' }
              }
            >
              <item.icon size={18} strokeWidth={2} className="flex-shrink-0" />
              {!collapsed && (
                <span className="text-sm font-medium truncate">{item.label}</span>
              )}
            </NavLink>
          ))}
        </nav>

        {/* User Card at bottom of sidebar */}
        {user && (
          <div className="p-3 border-t border-black/5">
            <div
              className={`p-2 rounded-2xl flex items-center gap-2.5 ${
                collapsed ? 'justify-center' : 'justify-between'
              }`}
              style={{
                background: '#fff',
                boxShadow: '0 2px 8px rgba(0,0,0,0.04)',
              }}
            >
              <Link to="/profile" className="flex items-center gap-2 min-w-0 flex-1">
                <div
                  className="w-8 h-8 rounded-xl flex items-center justify-center flex-shrink-0 transition-transform hover:scale-105"
                  style={{ background: avatarObj.color }}
                  title={user.fullName}
                >
                  <AvatarIcon size={16} color="#302E35" strokeWidth={2} />
                </div>
                {!collapsed && (
                  <div className="min-w-0 flex-1 text-left">
                    <div className="text-xs font-bold truncate text-[#302E35]">
                      {user.fullName}
                    </div>
                    <div className="text-[10px] text-[#77727D] truncate">
                      @{user.username}
                    </div>
                  </div>
                )}
              </Link>
              {!collapsed && (
                <button
                  type="button"
                  onClick={logout}
                  title="Sign Out"
                  className="p-1.5 rounded-xl hover:bg-black/5 text-[#77727D] hover:text-[#E58D8D] transition-colors cursor-pointer"
                >
                  <LogOut size={16} strokeWidth={2} />
                </button>
              )}
            </div>
          </div>
        )}

        {/* Collapse button */}
        <button
          onClick={() => setCollapsed(!collapsed)}
          className="flex items-center justify-center m-3 p-2 rounded-2xl transition-all hover:bg-white/60 cursor-pointer"
          style={{ color: '#77727D' }}
        >
          {collapsed ? <ChevronRight size={18} strokeWidth={2} /> : <ChevronLeft size={18} strokeWidth={2} />}
          {!collapsed && <span className="ml-2 text-xs font-medium">Collapse</span>}
        </button>
      </aside>

      {/* Spacer for content */}
      <div className={`flex-shrink-0 transition-all duration-300 ${collapsed ? 'w-[72px]' : 'w-[240px]'}`} />
    </>
  );
}
