import { createContext, useCallback, useContext, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { AlertTriangle, CheckCircle2, Info, X, XCircle } from 'lucide-react';
import { cn } from '@/lib/utils';

type ToastVariant = 'success' | 'error' | 'info' | 'warning';

type ToastItem = {
  id: number;
  title: string;
  message?: string;
  variant: ToastVariant;
};

type ToastApi = {
  toast: (title: string, message?: string, variant?: ToastVariant) => void;
  success: (title: string, message?: string) => void;
  error: (title: string, message?: string) => void;
  info: (title: string, message?: string) => void;
  warning: (title: string, message?: string) => void;
};

const ToastContext = createContext<ToastApi | undefined>(undefined);

const styles: Record<ToastVariant, { icon: typeof CheckCircle2; shell: string; iconWrap: string }> = {
  success: { icon: CheckCircle2, shell: 'border-emerald-200 bg-white', iconWrap: 'bg-emerald-50 text-emerald-600' },
  error: { icon: XCircle, shell: 'border-rose-200 bg-white', iconWrap: 'bg-rose-50 text-rose-600' },
  warning: { icon: AlertTriangle, shell: 'border-amber-200 bg-white', iconWrap: 'bg-amber-50 text-amber-600' },
  info: { icon: Info, shell: 'border-blue-200 bg-white', iconWrap: 'bg-blue-50 text-blue-600' },
};

export function ToastProvider({ children }: { children: ReactNode }) {
  const [items, setItems] = useState<ToastItem[]>([]);
  const nextId = useRef(1);

  const remove = useCallback((id: number) => {
    setItems((prev) => prev.filter((i) => i.id !== id));
  }, []);

  const toast = useCallback(
    (title: string, message?: string, variant: ToastVariant = 'info') => {
      const id = nextId.current++;
      setItems((prev) => [...prev.slice(-4), { id, title, message, variant }]);
      window.setTimeout(() => remove(id), 4800);
    },
    [remove]
  );

  const api: ToastApi = {
    toast,
    success: (title, message) => toast(title, message, 'success'),
    error: (title, message) => toast(title, message, 'error'),
    info: (title, message) => toast(title, message, 'info'),
    warning: (title, message) => toast(title, message, 'warning'),
  };

  return (
    <ToastContext.Provider value={api}>
      {children}
      <div className="pointer-events-none fixed bottom-4 right-4 z-[100] flex w-[calc(100vw-2rem)] max-w-sm flex-col gap-2">
        {items.map((item) => {
          const style = styles[item.variant];
          const Icon = style.icon;
          return (
            <div
              key={item.id}
              className={cn(
                'pointer-events-auto flex items-start gap-3 rounded-xl border p-3.5 shadow-lg shadow-slate-900/5 animate-in',
                style.shell
              )}
            >
              <div className={cn('mt-0.5 rounded-lg p-1.5', style.iconWrap)}>
                <Icon className="h-4 w-4" />
              </div>
              <div className="min-w-0 flex-1">
                <div className="text-xs font-semibold text-slate-900">{item.title}</div>
                {item.message && <div className="mt-0.5 text-xs leading-relaxed text-slate-500">{item.message}</div>}
              </div>
              <button onClick={() => remove(item.id)} className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600">
                <X className="h-3.5 w-3.5" />
              </button>
            </div>
          );
        })}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast() {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error('useToast must be used inside ToastProvider');
  return ctx;
}
