import { useEffect, useRef } from 'react';
import type { ReactNode } from 'react';
import { createPortal } from 'react-dom';
import { X, AlertCircle, CheckCircle2, HelpCircle } from 'lucide-react';
import { cn } from '@/lib/utils';

export type ModalVariant = 'default' | 'success' | 'error' | 'warning' | 'info';

interface ModalProps {
  open: boolean;
  onClose: () => void;
  title?: string;
  description?: string;
  children: ReactNode;
  footer?: ReactNode;
  size?: 'sm' | 'md' | 'lg' | 'xl';
  variant?: ModalVariant;
  closable?: boolean;
  closeOnOverlayClick?: boolean;
}

const variantConfigs: Record<ModalVariant, { icon: ReactNode; gradient: string; border: string }> = {
  default: {
    icon: null,
    gradient: 'from-transparent to-slate-50/50',
    border: 'border-slate-200/80',
  },
  success: {
    icon: <CheckCircle2 className="h-5 w-5 text-emerald-500" />,
    gradient: 'from-transparent to-emerald-50/30',
    border: 'border-emerald-200/50',
  },
  error: {
    icon: <AlertCircle className="h-5 w-5 text-rose-500" />,
    gradient: 'from-transparent to-rose-50/30',
    border: 'border-rose-200/50',
  },
  warning: {
    icon: <AlertCircle className="h-5 w-5 text-amber-500" />,
    gradient: 'from-transparent to-amber-50/30',
    border: 'border-amber-200/50',
  },
  info: {
    icon: <HelpCircle className="h-5 w-5 text-blue-500" />,
    gradient: 'from-transparent to-blue-50/30',
    border: 'border-blue-200/50',
  },
};

export function Modal({
  open,
  onClose,
  title,
  description,
  children,
  footer,
  size = 'md',
  variant = 'default',
  closable = true,
  closeOnOverlayClick = true,
}: ModalProps) {
  const overlayRef = useRef<HTMLDivElement>(null);
  const modalRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;

    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape' && closable) {
        event.preventDefault();
        onClose();
      }
    };

    document.addEventListener('keydown', onKey);
    const previous = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    return () => {
      document.removeEventListener('keydown', onKey);
      document.body.style.overflow = previous;
    };
  }, [open, onClose, closable]);

  if (!open) return null;

  const widths = { sm: 'max-w-md', md: 'max-w-xl', lg: 'max-w-3xl', xl: 'max-w-5xl' };
  const config = variantConfigs[variant];

  return createPortal(
    <div 
      ref={overlayRef}
      className="fixed inset-0 z-[90] flex items-end justify-center p-4 sm:items-center sm:p-4"
    >
      <div 
        className="absolute inset-0 bg-slate-950/60 backdrop-blur-sm"
        onClick={closeOnOverlayClick ? onClose : undefined}
      />
      <div
        ref={modalRef}
        role="dialog"
        aria-modal="true"
        className={cn(
          'relative flex max-h-[92vh] w-full flex-col overflow-hidden rounded-2xl border bg-white shadow-2xl animate-slide-up',
          config.border,
          widths[size]
        )}
      >
        {(title || config.icon) && (
          <div className="flex items-start justify-between gap-4 border-b border-slate-100 px-5 py-4">
            <div className="flex items-start gap-3">
              {config.icon && <div className="flex-shrink-0">{config.icon}</div>}
              <div>
                {title && <h2 className="text-base font-semibold text-slate-900">{title}</h2>}
                {description && <p className="mt-0.5 text-xs text-slate-500">{description}</p>}
              </div>
            </div>
            {closable && (
              <button
                onClick={onClose}
                className="rounded-lg p-1.5 text-slate-400 transition-all hover:bg-slate-100 hover:text-slate-600"
                aria-label="Close dialog"
              >
                <X className="h-4 w-4" />
              </button>
            )}
          </div>
        )}
        <div className="flex-1 overflow-y-auto px-5 py-4">{children}</div>
        {footer && (
          <div className="flex flex-wrap items-center justify-end gap-2 border-t border-slate-100 bg-slate-50/60 px-5 py-3">
            {footer}
          </div>
        )}
      </div>
    </div>,
    document.body
  );
}
