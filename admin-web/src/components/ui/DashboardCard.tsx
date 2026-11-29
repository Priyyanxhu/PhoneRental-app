import { type ReactNode } from 'react';
import { cn } from '@/lib/utils';

interface DashboardCardProps {
  title?: string;
  value: ReactNode;
  change?: number | string;
  changeLabel?: string;
  icon?: ReactNode;
  description?: string;
  className?: string;
  children?: ReactNode;
}

export function DashboardCard({
  title,
  value,
  change,
  changeLabel,
  icon,
  description,
  className,
  children,
}: DashboardCardProps) {
  const changeClass = typeof change === 'number' 
    ? (change >= 0 ? 'text-emerald-600' : 'text-rose-600')
    : 'text-slate-600';
  
  return (
    <div className={cn(
      'group relative overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-sm hover:shadow-md transition-all duration-200',
      className
    )}>
      <div className="absolute -inset-px bg-gradient-to-b from-transparent to-slate-50/50 pointer-events-none" />
      <div className="p-6">
        {title && (
          <div className="text-xs font-semibold uppercase tracking-wider text-slate-500 mb-2">
            {title}
          </div>
        )}
        <div className="flex items-start justify-between gap-4">
          <div className="min-w-0 flex-1">
            <div className="text-2xl font-bold text-slate-900 tracking-tight">
              {value}
            </div>
            {description && (
              <p className="mt-1 text-xs text-slate-500">
                {description}
              </p>
            )}
            {typeof change === 'number' && (
              <div className={cn(
                'mt-2 flex items-center gap-1 text-xs font-medium',
                changeClass
              )}>
                {change >= 0 ? '↗' : '↘'} {typeof change === 'number' ? `${Math.abs(change)}%` : change}
                {changeLabel && <span className="text-slate-500"> {changeLabel}</span>}
              </div>
            )}
          </div>
          {icon && (
            <div className="shrink-0 rounded-xl bg-slate-100 p-3 text-slate-600 group-hover:text-emerald-600 transition-colors">
              {icon}
            </div>
          )}
        </div>
        {children && <div className="mt-4">{children}</div>}
      </div>
    </div>
  );
}