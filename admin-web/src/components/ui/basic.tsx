import { cn } from '@/lib/utils';
export function Input({ className, ...props }: React.InputHTMLAttributes<HTMLInputElement>) { return <input className={cn('h-10 w-full rounded-md border border-slate-300 px-3 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500', className)} {...props} />; }
export function Badge({ className, variant = 'default', ...props }: React.HTMLAttributes<HTMLSpanElement> & { variant?: 'default'|'success'|'warning'|'danger'|'outline' }) {
  const v = { default: 'bg-slate-100 text-slate-700', success: 'bg-green-100 text-green-700', warning: 'bg-amber-100 text-amber-700', danger: 'bg-red-100 text-red-700', outline: 'border border-slate-300 text-slate-700' };
  return <span className={cn('inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium', v[variant], className)} {...props} />;
}
export function Table({ className, ...props }: React.TableHTMLAttributes<HTMLTableElement>) { return <table className={cn('w-full text-sm', className)} {...props} />; }
export function Th({ className, ...props }: React.ThHTMLAttributes<HTMLTableCellElement>) { return <th className={cn('px-4 py-3 text-left font-medium text-slate-500 bg-slate-50', className)} {...props} />; }
export function Td({ className, ...props }: React.TdHTMLAttributes<HTMLTableCellElement>) { return <td className={cn('px-4 py-3 border-t border-slate-100', className)} {...props} />; }
