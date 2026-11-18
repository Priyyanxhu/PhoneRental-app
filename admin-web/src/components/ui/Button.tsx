import type { ButtonHTMLAttributes } from 'react';
import { cn } from '@/lib/utils';

export function Button({ className, variant = 'default', size = 'default', ...props }: ButtonHTMLAttributes<HTMLButtonElement> & { variant?: 'default'|'outline'|'ghost'|'destructive'|'soft'; size?: 'default'|'sm'|'lg'|'icon' }) {
  const base = 'inline-flex items-center justify-center gap-2 rounded-lg text-sm font-semibold transition-all focus:outline-none focus:ring-2 focus:ring-emerald-500/40 focus:ring-offset-1 disabled:opacity-50 disabled:pointer-events-none';
  const variants = {
    default: 'bg-emerald-600 text-white shadow-sm hover:bg-emerald-700 active:bg-emerald-800',
    outline: 'border border-slate-300 bg-white text-slate-700 shadow-sm hover:border-slate-400 hover:bg-slate-50',
    ghost: 'text-slate-600 hover:bg-slate-100 hover:text-slate-900',
    destructive: 'bg-rose-600 text-white shadow-sm hover:bg-rose-700',
    soft: 'bg-emerald-50 text-emerald-700 hover:bg-emerald-100',
  };
  const sizes = { default: 'h-10 px-4 py-2', sm: 'h-8 px-3 text-xs', lg: 'h-11 px-6', icon: 'h-9 w-9' };
  return <button className={cn(base, variants[variant], sizes[size], className)} {...props} />;
}
