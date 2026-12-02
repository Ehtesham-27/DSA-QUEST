import { motion } from 'framer-motion';
import type { ReactNode } from 'react';
import { Swords, Sparkles, Zap, Target, Shield, BookOpen } from 'lucide-react';

interface ClayCardProps {
  children: ReactNode;
  className?: string;
  color?: string;
  onClick?: (e: React.MouseEvent<HTMLDivElement>) => void;
  hoverable?: boolean;
  style?: React.CSSProperties;
}

export const AVATAR_ICONS: Record<string, React.ComponentType<{ size?: number; color?: string; className?: string; strokeWidth?: number }>> = {
  warrior: Swords,
  wizard: Sparkles,
  ninja: Zap,
  archer: Target,
  paladin: Shield,
  scholar: BookOpen,
};

export function UserAvatarIcon({
  avatar,
  size = 20,
  color = '#302E35',
  className = '',
  strokeWidth = 2,
}: {
  avatar: string;
  size?: number;
  color?: string;
  className?: string;
  strokeWidth?: number;
}) {
  const Icon = AVATAR_ICONS[avatar] || Swords;
  return <Icon size={size} color={color} className={className} strokeWidth={strokeWidth} />;
}

export function ClayCard({ children, className = '', color = '#fff', onClick, hoverable = false, style }: ClayCardProps) {
  return (
    <motion.div
      className={`rounded-3xl p-5 ${className}`}
      style={{
        background: color,
        boxShadow: `
          6px 6px 16px rgba(0,0,0,0.06),
          -2px -2px 10px rgba(255,255,255,0.8),
          inset 0 1px 3px rgba(255,255,255,0.6),
          inset 0 -1px 2px rgba(0,0,0,0.04)
        `,
        cursor: onClick ? 'pointer' : 'default',
        ...style,
      }}
      onClick={onClick}
      whileHover={hoverable ? { y: -2, boxShadow: '8px 8px 20px rgba(0,0,0,0.08), -2px -2px 12px rgba(255,255,255,0.9), inset 0 1px 3px rgba(255,255,255,0.6)' } : undefined}
      whileTap={onClick ? { scale: 0.98 } : undefined}
      transition={{ duration: 0.2 }}
    >
      {children}
    </motion.div>
  );
}

interface ClayButtonProps {
  children: ReactNode;
  onClick?: (e: React.MouseEvent<HTMLButtonElement>) => void;
  color?: string;
  textColor?: string;
  className?: string;
  disabled?: boolean;
  size?: 'sm' | 'md' | 'lg';
  type?: 'button' | 'submit';
}

export function ClayButton({
  children, onClick, color = '#D1C5F4', textColor = '#302E35',
  className = '', disabled = false, size = 'md', type = 'button'
}: ClayButtonProps) {
  const sizeClasses = {
    sm: 'px-3 py-1.5 text-xs rounded-xl',
    md: 'px-5 py-2.5 text-sm rounded-2xl',
    lg: 'px-7 py-3.5 text-base rounded-3xl',
  };

  return (
    <motion.button
      type={type}
      onClick={onClick}
      disabled={disabled}
      className={`font-semibold cursor-pointer inline-flex items-center justify-center gap-1.5 ${sizeClasses[size]} ${className} ${disabled ? 'opacity-50 cursor-not-allowed' : ''}`}
      style={{
        background: color,
        color: textColor,
        boxShadow: `
          4px 4px 12px rgba(0,0,0,0.08),
          -2px -2px 8px rgba(255,255,255,0.6),
          inset 0 1px 2px rgba(255,255,255,0.5),
          inset 0 -1px 1px rgba(0,0,0,0.05)
        `,
        border: 'none',
      }}
      whileHover={!disabled ? {
        y: -1,
        boxShadow: '5px 5px 16px rgba(0,0,0,0.1), -2px -2px 10px rgba(255,255,255,0.7), inset 0 1px 2px rgba(255,255,255,0.5)',
      } : undefined}
      whileTap={!disabled ? {
        y: 1,
        boxShadow: '2px 2px 6px rgba(0,0,0,0.06), inset 0 2px 4px rgba(0,0,0,0.08)',
      } : undefined}
      transition={{ duration: 0.15 }}
    >
      {children}
    </motion.button>
  );
}

export function ClayBadge({ children, color = '#B9D8C5', className = '' }: { children: ReactNode; color?: string; className?: string }) {
  return (
    <span
      className={`inline-flex items-center px-2.5 py-1 rounded-xl text-xs font-semibold ${className}`}
      style={{
        background: color,
        color: '#302E35',
        boxShadow: 'inset 0 1px 2px rgba(255,255,255,0.4), 2px 2px 6px rgba(0,0,0,0.05)',
      }}
    >
      {children}
    </span>
  );
}

export function ClayProgress({ value, max = 100, color = '#69B990', height = 10, className = '' }: {
  value: number; max?: number; color?: string; height?: number; className?: string;
}) {
  const pct = Math.min(100, Math.max(0, (value / max) * 100));
  return (
    <div
      className={`rounded-full overflow-hidden ${className}`}
      style={{
        height,
        background: 'rgba(0,0,0,0.06)',
        boxShadow: 'inset 0 2px 4px rgba(0,0,0,0.08)',
      }}
    >
      <motion.div
        className="h-full rounded-full"
        style={{
          background: color,
          boxShadow: `inset 0 1px 2px rgba(255,255,255,0.3), 0 1px 3px rgba(0,0,0,0.1)`,
        }}
        initial={{ width: 0 }}
        animate={{ width: `${pct}%` }}
        transition={{ duration: 0.8, ease: 'easeOut' }}
      />
    </div>
  );
}

export function ClayIconBox({
  icon: Icon,
  color = '#D1C5F4',
  size = 20,
  boxSize = 'w-10 h-10',
  className = '',
  strokeWidth = 2,
  style,
}: {
  icon: React.ComponentType<{ size?: number; color?: string; strokeWidth?: number; className?: string }>;
  color?: string;
  size?: number;
  boxSize?: string;
  className?: string;
  strokeWidth?: number;
  style?: React.CSSProperties;
}) {
  return (
    <div
      className={`rounded-2xl flex items-center justify-center flex-shrink-0 transition-transform duration-200 hover:scale-105 ${boxSize} ${className}`}
      style={{
        background: color,
        boxShadow: '0 4px 12px rgba(0,0,0,0.06), inset 0 1px 2px rgba(255,255,255,0.7)',
        ...style,
      }}
    >
      <Icon size={size} color="#302E35" strokeWidth={strokeWidth} />
    </div>
  );
}

export function DifficultyBadge({ difficulty }: { difficulty: string }) {
  const colors: Record<string, string> = {
    Easy: '#B9D8C5',
    Medium: '#F4D99D',
    Hard: '#E58D8D',
  };
  return <ClayBadge color={colors[difficulty] || '#BBD5ED'}>{difficulty}</ClayBadge>;
}

export function StatusBadge({ status }: { status: string }) {
  const colors: Record<string, string> = {
    Done: '#B9D8C5',
    'In Progress': '#F4D99D',
    'Not Started': '#E8E5DF',
  };
  return <ClayBadge color={colors[status] || '#E8E5DF'}>{status}</ClayBadge>;
}
