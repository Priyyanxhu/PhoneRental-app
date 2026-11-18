import { cn } from '@/lib/utils';
export function Input({ className, ...props }: React.InputHTMLAttributes<HTMLInputElement>) { return <input className={cn('h-10 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700 shadow-sm outline-none transition placeholder:text-slate-400 focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20', className)} {...props} />; }
export function Badge({ className, variant = 'default', ...props }: React.HTMLAttributes<HTMLSpanElement> & { variant?: 'default'|'success'|'warning'|'danger'|'outline'|'info'|'violet' }) {
  const v = {
    default: 'bg-slate-100 text-slate-700 ring-1 ring-inset ring-slate-200/60',
    success: 'bg-emerald-100 text-emerald-700 ring-1 ring-inset ring-emerald-200/60',
    warning: 'bg-amber-100 text-amber-700 ring-1 ring-inset ring-amber-200/60',
    danger: 'bg-rose-100 text-rose-700 ring-1 ring-inset ring-rose-200/60',
    outline: 'border border-slate-300 text-slate-700',
    info: 'bg-blue-100 text-blue-700 ring-1 ring-inset ring-blue-200/60',
    violet: 'bg-violet-100 text-violet-700 ring-1 ring-inset ring-violet-200/60',
  };
  return <span className={cn('inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-semibold', v[variant], className)} {...props} />;
}
export function Table({ className, ...props }: React.TableHTMLAttributes<HTMLTableElement>) { return <table className={cn('w-full text-sm', className)} {...props} />; }
export function Th({ className, ...props }: React.ThHTMLAttributes<HTMLTableCellElement>) { return <th className={cn('bg-slate-50/80 px-4 py-3 text-left text-[11px] font-semibold uppercase tracking-wider text-slate-500', className)} {...props} />; }
export function Td({ className, ...props }: React.TdHTMLAttributes<HTMLTableCellElement>) { return <td className={cn('border-t border-slate-100 px-4 py-3 text-slate-600', className)} {...props} />; }
