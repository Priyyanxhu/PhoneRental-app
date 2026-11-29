import { type ReactNode } from 'react';
import { cn } from '@/lib/utils';

interface ActionButtonProps {
  onClick?: () => void;
  disabled?: boolean;
  loading?: boolean;
  icon?: ReactNode;
  variant?: 'primary' | 'secondary' | 'outline' | 'ghost' | 'destructive';
  size?: 'sm' | 'md' | 'lg';
  className?: string;
  children: ReactNode;
}

const variants = {
  primary: 'bg-emerald-600 text-white hover:bg-emerald-700 shadow-sm hover:shadow-md',
  secondary: 'bg-slate-100 text-slate-700 hover:bg-slate-200 border border-slate-300',
  outline: 'border border-slate-300 bg-white text-slate-700 hover:bg-slate-50',
  ghost: 'text-slate-600 hover:bg-slate-100 hover:text-slate-900',
  destructive: 'bg-rose-600 text-white hover:bg-rose-700 shadow-sm hover:shadow-md',
};

const sizes = {
  sm: 'h-7 px-3 text-xs font-medium',
  md: 'h-9 px-4 py-2 text-sm font-semibold',
  lg: 'h-11 px-6 text-sm font-semibold',
};

export function ActionButton({
  onClick,
  disabled,
  loading,
  icon,
  variant = 'primary',
  size = 'md',
  className,
  children,
}: ActionButtonProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      disabled={disabled || loading}
      className={cn(
        'inline-flex items-center justify-center gap-2 rounded-lg transition-all duration-200 focus:outline-none focus:ring-2 focus:ring-emerald-500/40 focus:ring-offset-1 disabled:cursor-not-allowed disabled:opacity-50',
        variants[variant],
        sizes[size],
        className
      )}
    >
      {loading && (
        <div className="animate-spin rounded-full w-3.5 h-3.5 border-2 border-current border-t-transparent" />
      )}
      {icon && !loading && <span className="flex items-center justify-center">{icon}</span>}
      <span className="flex items-center gap-1.5">{children}</span>
    </button>
  );
}