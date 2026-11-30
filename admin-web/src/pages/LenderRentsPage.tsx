import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle, Banknote, Calendar, Check, CheckCircle2, ChevronDown,
  ChevronUp, Clock, Coins, Copy, Download, Edit3, Eye, FileCheck2,
  FileSignature, LayoutGrid, List, MapPin, PackageCheck, Phone,
  Printer, RefreshCw, Search, ShieldCheck, Smartphone, Sparkles,
  Truck, UserCheck, X,
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { emitLocalSync, onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge, Input, Table, Td, Th } from '@/components/ui/basic';
import {
  EmptyState, PageHeader, ProgressBar, Skeleton, StatCard, StatSkeleton, Tabs,
} from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';
import { cn } from '@/lib/utils';

export interface LenderOriginAddress {
  source: string;
  recipient: string;
  phone: string;
  address: string;
  landmark: string;
  city: string;
  state: string;
  pincode: string;
  waybill: string | null;
  formatted_address: string;
  has_dispatchable_address: boolean;
}

export interface LenderReturnDispatch {
  status: string | null;
  reason: string | null;
  recipient: string;
  phone: string;
  address: string;
  landmark: string;
  city: string;
  state: string;
  pincode: string;
  waybill: string | null;
  order_id: string | null;
  booked_at: string | null;
}

export interface LenderLegalProof {
  agreement_title: string;
  agreement_subtitle: string;
  contract_hash: string;
  accepted: boolean;
  signed_at: string;
  signed_by_name: string;
  signed_by_unique_id: string;
  signed_by_phone: string;
  signed_upi_id: string;
  voluntary_declaration: string;
  personalized_markdown: string;
  rendered_sections: Array<{ heading: string; body: string }>;
}

export interface LenderItem {
  id: string;
  contract_code: string;
  submitted_at?: string;
  verified_at?: string | null;
  custody_status?: string;
  contract_months: number;
  monthly_rent: number;
  start_date: string;
  end_date: string;
  paid_installments: number;
  remaining_installments: number;
  next_due_date: string;
  current_installment_no: number;
  total_contract_amount: number;
  total_paid_so_far: number;
  remaining_amount: number;
  diff_days: number;
  days_remaining_in_agreement: number;
  is_ending_soon: boolean;
  is_tenure_ended: boolean;
  needs_return_dispatch: boolean;
  urgency: 'overdue' | 'due_today' | 'due_soon' | 'upcoming' | 'completed';
  is_overdue: boolean;
  is_due_today: boolean;
  is_due_soon: boolean;
  is_completed: boolean;
  lender: {
    id: string;
    user_code: string;
    name: string;
    email: string;
    phone: string;
    upi_id: string;
    bank_name: string;
    bank_account_no: string;
    ifsc_code: string;
    account_holder_name?: string;
    kyc_status: string;
    kyc_document_no?: string;
    kyc_verified_at?: string | null;
    city: string;
    area?: string;
  };
  device: {
    listing_id: string;
    device_code: string;
    parcel_tag?: string;
    brand: string;
    model: string;
    specs: string;
    color: string;
    imei: string;
    serial_number?: string;
    purchase_date?: string;
    photo_url: string;
    box_photo_url?: string;
    condition_grade: string;
    purchase_price: number;
    original_box_verified: boolean;
    box_verified_at?: string | null;
    box_verification_note?: string;
    listing_status?: string;
  };
  pickup_origin: LenderOriginAddress;
  return_dispatch?: LenderReturnDispatch;
  legal_proof?: LenderLegalProof;
  history: Array<{
    installment_no: number;
    amount: number;
    due_date: string;
    paid_date: string;
    payment_method: string;
    upi_id: string;
    utr_number: string;
    admin_notes?: string;
  }>;
}

export interface LenderRentStats {
  total_lenders: number;
  active_lenders: number;
  overdue_count: number;
  due_soon_count: number;
  completed_count: number;
  ending_soon_count?: number;
  return_booked_count?: number;
  has_critical_due: boolean;
  total_monthly_liability: number;
  total_paid_all_time: number;
}

export interface PaymentAlert {
  type: 'danger' | 'warning';
  title: string;
  message: string;
  lender_id: string;
  contract_id: string;
}

type FilterTab = 'all' | 'due_today' | 'due_soon' | 'ending_soon' | 'upcoming' | 'completed';
type ViewMode = 'cards' | 'table';

const inr = (value: number | string | null | undefined) =>
  '₹' + Number(value || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

const fmtDate = (value?: string | null) => {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
};

const fmtDateTime = (value?: string | null) => {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
};

function resolveUrl(url?: string | null) {
  if (!url) return null;
  if (/^(https?:\/\/|data:image\/)/i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

function csvEscape(val: unknown) {
  const s = String(val ?? '');
  return /[",\r\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
}

function escapeHtml(val: unknown): string {
  return String(val ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function urgencyMeta(item: LenderItem): {
  label: string;
  variant: 'danger' | 'warning' | 'success' | 'info' | 'default';
  accentBorder: string;
} {
  if (item.is_completed) {
    return { label: `Settled (${item.contract_months}/${item.contract_months})`, variant: 'info', accentBorder: 'border-l-slate-300' };
  }
  if (item.is_due_today) {
    return { label: 'Due Today', variant: 'danger', accentBorder: 'border-l-rose-500' };
  }
  if (item.is_overdue) {
    return { label: `${Math.abs(item.diff_days)}d Overdue`, variant: 'danger', accentBorder: 'border-l-rose-500' };
  }
  if (item.is_due_soon) {
    return { label: `Due in ${item.diff_days}d`, variant: 'warning', accentBorder: 'border-l-amber-400' };
  }
  return { label: 'On Schedule', variant: 'success', accentBorder: 'border-l-emerald-500' };
}

function agreementDaysLabel(item: LenderItem): { text: string; urgent: boolean; ended: boolean } {
  const d = item.days_remaining_in_agreement;
  if (d < 0) return { text: `Ended ${Math.abs(d)}d ago (Ready for Return)`, urgent: true, ended: true };
  if (d === 0) return { text: 'Ends Today (0 days left)', urgent: true, ended: false };
  if (d <= 2) return { text: `${d} ${d === 1 ? 'day' : 'days'} left — Return Queue`, urgent: true, ended: false };
  return { text: `${d} days remaining`, urgent: false, ended: false };
}

export function LenderRentsPage() {
  const toast = useToast();
  const [lenders, setLenders] = useState<LenderItem[]>([]);
  const [stats, setStats] = useState<LenderRentStats | null>(null);
  const [alerts, setAlerts] = useState<PaymentAlert[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const [searchQuery, setSearchQuery] = useState('');
  const [filterTab, setFilterTab] = useState<FilterTab>('all');
  const [viewMode, setViewMode] = useState<ViewMode>('cards');
  const [showAllAlerts, setShowAllAlerts] = useState(false);

  const [copiedKey, setCopiedKey] = useState<string | null>(null);
  const [expandedHistoryIds, setExpandedHistoryIds] = useState<Set<string>>(new Set());

  // Payment modal
  const [selectedLender, setSelectedLender] = useState<LenderItem | null>(null);
  const [paying, setPaying] = useState(false);
  const [utrNumber, setUtrNumber] = useState('');
  const [paymentNotes, setPaymentNotes] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('UPI');

  // View Details + Legal Proof modal
  const [detailLender, setDetailLender] = useState<LenderItem | null>(null);

  // Return to Original Address / Origin Address Edit modal
  const [returnTarget, setReturnTarget] = useState<LenderItem | null>(null);
  const [returnMode, setReturnMode] = useState<'dispatch' | 'edit_address'>('dispatch');
  const [returnForm, setReturnForm] = useState({
    recipient: '',
    phone: '',
    address: '',
    landmark: '',
    city: '',
    state: 'Maharashtra',
    pincode: '',
    courier_notes: '',
  });
  const [dispatchBusy, setDispatchBusy] = useState(false);
  const [confirmDeliverId, setConfirmDeliverId] = useState<string | null>(null);

  const loadData = useCallback(async (silent = false) => {
    if (silent) setRefreshing(true);
    else setLoading(true);

    try {
      const res = await api.get('/api/v1/admin/lender-rents');
      const incoming = Array.isArray(res.data?.lenders) ? res.data.lenders : [];
      setLenders(incoming);
      setStats(res.data?.stats || null);
      setAlerts(Array.isArray(res.data?.alerts) ? res.data.alerts : []);
      setDetailLender((prev) => (prev ? incoming.find((x: LenderItem) => x.id === prev.id) || null : null));
    } catch (err: any) {
      if (!silent) {
        toast.error('Failed to load phone lenders', err?.response?.data?.error || 'Could not fetch verified custody records.');
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [toast]);

  useEffect(() => {
    void loadData(false);
  }, [loadData]);

  usePoll(() => loadData(true), [loadData], { interval: 30000, immediate: false });

  useEffect(() => {
    const refresh = () => { void loadData(true); };
    const offPay = onSyncEvent(SYNC_EVENTS.paymentUpdated, refresh);
    const offLst = onSyncEvent(SYNC_EVENTS.listingUpdated, refresh);
    const offCtr = onSyncEvent(SYNC_EVENTS.contractUpdated, refresh);
    const offPages = onSyncEvent(SYNC_EVENTS.pagesUpdated, refresh);
    return () => {
      offPay();
      offLst();
      offCtr();
      offPages();
    };
  }, [loadData]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key !== 'Escape') return;
      if (selectedLender && !paying) setSelectedLender(null);
      else if (returnTarget && !dispatchBusy) setReturnTarget(null);
      else if (detailLender) setDetailLender(null);
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [selectedLender, paying, returnTarget, dispatchBusy, detailLender]);

  function copyToClipboard(text: string, key: string, label: string) {
    if (!text) return;
    navigator.clipboard.writeText(text).then(() => {
      setCopiedKey(key);
      toast.success('Copied', `${label} copied to clipboard.`);
      setTimeout(() => setCopiedKey(null), 2000);
    });
  }

  function toggleHistory(id: string) {
    setExpandedHistoryIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  function openPayModal(lender: LenderItem) {
    setSelectedLender(lender);
    setUtrNumber(`UPI${Date.now().toString().slice(-8)}${Math.floor(100 + Math.random() * 900)}`);
    setPaymentNotes(`Month ${lender.current_installment_no} rental payout via UPI.`);
    setPaymentMethod('UPI');
  }

  function openReturnModal(item: LenderItem, mode: 'dispatch' | 'edit_address') {
    const origin = item.pickup_origin;
    setReturnTarget(item);
    setReturnMode(mode);
    setReturnForm({
      recipient: origin?.recipient || item.lender.name || '',
      phone: origin?.phone || item.lender.phone || '',
      address: origin?.address || '',
      landmark: origin?.landmark || '',
      city: origin?.city || item.lender.city || '',
      state: origin?.state || 'Maharashtra',
      pincode: origin?.pincode || '',
      courier_notes: `${item.contract_months}-Month commitment ending — return device to original pickup address.`,
    });
  }

  async function handleConfirmPayment(e: React.FormEvent) {
    e.preventDefault();
    if (!selectedLender) return;

    setPaying(true);
    try {
      const res = await api.post(`/api/v1/admin/lender-rents/${selectedLender.id}/pay`, {
        utr_number: utrNumber.trim(),
        admin_notes: paymentNotes.trim(),
        payment_method: paymentMethod,
      });

      toast.success(
        'Payout Recorded Successfully',
        res.data?.message || 'Next due date has been updated automatically.'
      );

      setSelectedLender(null);
      emitLocalSync(SYNC_EVENTS.dashboardInvalidated, { entity: 'lender_rent_payout' });
      void loadData(true);
    } catch (err: any) {
      toast.error('Payment Failed', err?.response?.data?.error || 'Could not record payment.');
    } finally {
      setPaying(false);
    }
  }

  async function handleSubmitOriginOrDispatch(e: React.FormEvent) {
    e.preventDefault();
    if (!returnTarget) return;

    if (returnForm.address.trim().length < 5) {
      toast.error('Address required', 'Enter the full street address (min 5 characters) from where this phone was picked up.');
      return;
    }
    if (!/^\d{6}$/.test(returnForm.pincode.trim())) {
      toast.error('Invalid Pincode', 'Enter a valid 6-digit Indian pincode.');
      return;
    }

    setDispatchBusy(true);
    try {
      if (returnMode === 'edit_address') {
        const res = await api.put(`/api/v1/admin/lender-rents/${returnTarget.id}/origin-address`, {
          recipient: returnForm.recipient.trim(),
          phone: returnForm.phone.trim(),
          address: returnForm.address.trim(),
          landmark: returnForm.landmark.trim(),
          city: returnForm.city.trim(),
          state: returnForm.state.trim(),
          pincode: returnForm.pincode.trim(),
        });
        toast.success('Origin Address Saved', res.data?.message || 'Updated original pickup/return address.');
      } else {
        const res = await api.post(`/api/v1/admin/lender-rents/${returnTarget.id}/return-dispatch`, {
          action: 'book',
          recipient: returnForm.recipient.trim(),
          phone: returnForm.phone.trim(),
          address: returnForm.address.trim(),
          landmark: returnForm.landmark.trim(),
          city: returnForm.city.trim(),
          state: returnForm.state.trim(),
          pincode: returnForm.pincode.trim(),
          courier_notes: returnForm.courier_notes.trim(),
        });
        toast.success('Return Scheduled to Original Address', res.data?.message || 'Return AWB generated.');
      }
      setReturnTarget(null);
      emitLocalSync(SYNC_EVENTS.listingUpdated, { id: returnTarget.device.listing_id });
      void loadData(true);
    } catch (err: any) {
      toast.error(
        returnMode === 'edit_address' ? 'Update failed' : 'Return booking failed',
        err?.response?.data?.error || 'Please check pickup address & pincode.'
      );
    } finally {
      setDispatchBusy(false);
    }
  }

  async function handleMarkReturned(item: LenderItem) {
    setDispatchBusy(true);
    try {
      const res = await api.post(`/api/v1/admin/lender-rents/${item.id}/return-dispatch`, {
        action: 'mark_delivered',
      });
      toast.success('Device Marked Returned', res.data?.message || 'Device returned to lender at original address.');
      setConfirmDeliverId(null);
      if (detailLender?.id === item.id) setDetailLender(null);
      emitLocalSync(SYNC_EVENTS.listingUpdated, { id: item.device.listing_id });
      void loadData(true);
    } catch (err: any) {
      toast.error('Failed to mark returned', err?.response?.data?.error || 'Could not update custody return status.');
    } finally {
      setDispatchBusy(false);
    }
  }

  function handlePrintLegalProof(item: LenderItem) {
    const proof = item.legal_proof;
    const win = window.open('', '_blank', 'width=860,height=920');
    if (!win) {
      toast.info('Popup blocked', 'Please allow popups to print or save Legal Contract Proof PDF.');
      return;
    }

    const clausesHtml = (proof?.rendered_sections || [])
      .map(
        (sec, idx) => `
          <div style="margin-bottom:14px;padding:12px 14px;border:1px solid #e2e8f0;border-radius:10px;background:#f8fafc;">
            <div style="font-weight:700;color:#0f172a;font-size:13px;margin-bottom:4px;">${idx + 1}. ${escapeHtml(sec.heading)}</div>
            <div style="color:#334155;font-size:12px;line-height:1.6;white-space:pre-line;">${escapeHtml(sec.body)}</div>
          </div>`
      )
      .join('');

    const html = `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <title>Legal Lending Contract Proof - ${escapeHtml(item.lender.user_code)}</title>
  <style>
    body { font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif; color: #0f172a; padding: 32px; max-width: 820px; margin: 0 auto; }
    .hdr { border-bottom: 2px solid #0f172a; padding-bottom: 14px; margin-bottom: 18px; display: flex; justify-content: space-between; align-items: flex-start; }
    .badge { display: inline-block; padding: 4px 10px; background: #ecfdf5; border: 1px solid #a7f3d0; color: #065f46; border-radius: 999px; font-size: 11px; font-weight: 700; }
    .grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; margin-bottom: 16px; }
    .box { border: 1px solid #cbd5e1; border-radius: 10px; padding: 10px 12px; font-size: 12px; }
    .lbl { color: #64748b; font-size: 10px; text-transform: uppercase; font-weight: 700; margin-bottom: 3px; }
    .decl { border: 2px solid #16a34a; background: #f0fdf4; border-radius: 10px; padding: 14px; margin-bottom: 18px; font-size: 12.5px; line-height: 1.6; }
    @media print { body { padding: 14px; } }
  </style>
</head>
<body>
  <div class="hdr">
    <div>
      <div style="font-size:11px;font-weight:800;letter-spacing:0.08em;color:#0d9488;text-transform:uppercase;">PhoneRent Legal Custody Record</div>
      <h1 style="margin:4px 0 4px;font-size:20px;">${escapeHtml(proof?.agreement_title || '5-Month Phone Lending Contract')}</h1>
      <div style="font-size:12px;color:#475569;">Contract Hash: <strong>${escapeHtml(proof?.contract_hash)}</strong> &bull; Record Code: <strong>${escapeHtml(item.contract_code)}</strong></div>
    </div>
    <span class="badge">DIGITALLY CONSENTED &amp; ADMIN VERIFIED</span>
  </div>

  <div class="grid">
    <div class="box"><div class="lbl">Lender Name &amp; Unique ID</div><strong>${escapeHtml(item.lender.name)}</strong> (${escapeHtml(item.lender.user_code)})<br/>Mobile: ${escapeHtml(item.lender.phone || '—')}</div>
    <div class="box"><div class="lbl">Verified Payout UPI / Account</div><strong>${escapeHtml(item.lender.upi_id || item.lender.bank_account_no || '—')}</strong><br/>KYC Status: ${escapeHtml(item.lender.kyc_status)}</div>
    <div class="box"><div class="lbl">Device &amp; IMEI (In Admin Custody)</div><strong>${escapeHtml(item.device.brand)} ${escapeHtml(item.device.model)}</strong><br/>IMEI: ${escapeHtml(item.device.imei)} &bull; Submitted: ${escapeHtml(fmtDate(item.submitted_at || item.start_date))}</div>
    <div class="box"><div class="lbl">Agreement Window &amp; Rent Commitment</div>${item.contract_months} Months (${escapeHtml(fmtDate(item.start_date))} to ${escapeHtml(fmtDate(item.end_date))})<br/>Monthly: <strong>${escapeHtml(inr(item.monthly_rent))}</strong> &bull; Total: <strong>${escapeHtml(inr(item.total_contract_amount))}</strong></div>
  </div>

  <div class="box" style="margin-bottom:16px;">
    <div class="lbl">Original Pickup / Return Address</div>
    ${escapeHtml(item.pickup_origin.formatted_address)}
  </div>

  <div class="decl">
    <div style="font-weight:800;color:#166534;font-size:11px;text-transform:uppercase;margin-bottom:6px;">Voluntary Consent Declaration (Signed By ${escapeHtml(proof?.signed_by_name || item.lender.name)})</div>
    ${escapeHtml(proof?.voluntary_declaration)}
    <div style="margin-top:8px;font-size:11px;color:#334155;">Accepted Timestamp: <strong>${escapeHtml(fmtDateTime(proof?.signed_at))}</strong></div>
  </div>

  <h3 style="font-size:14px;margin:0 0 10px;">Executed Agreement Clauses</h3>
  ${clausesHtml}

  <script>window.onload = function(){ window.print(); };</script>
</body>
</html>`;
    win.document.open();
    win.document.write(html);
    win.document.close();
  }

  const filteredLenders = useMemo(() => {
    const q = searchQuery.toLowerCase().trim();
    return lenders.filter((item) => {
      if (filterTab === 'due_today' && !item.is_due_today && !item.is_overdue) return false;
      if (filterTab === 'due_soon' && !item.is_due_soon) return false;
      if (filterTab === 'ending_soon' && !item.needs_return_dispatch) return false;
      if (filterTab === 'upcoming' && (item.is_due_today || item.is_overdue || item.is_completed)) return false;
      if (filterTab === 'completed' && !item.is_completed) return false;

      if (!q) return true;
      return (
        item.lender.name?.toLowerCase().includes(q) ||
        item.lender.user_code?.toLowerCase().includes(q) ||
        item.lender.id?.toLowerCase().includes(q) ||
        item.lender.email?.toLowerCase().includes(q) ||
        item.lender.phone?.toLowerCase().includes(q) ||
        item.lender.upi_id?.toLowerCase().includes(q) ||
        item.device.brand?.toLowerCase().includes(q) ||
        item.device.model?.toLowerCase().includes(q) ||
        item.device.imei?.toLowerCase().includes(q) ||
        item.pickup_origin?.formatted_address?.toLowerCase().includes(q) ||
        item.contract_code?.toLowerCase().includes(q)
      );
    });
  }, [lenders, searchQuery, filterTab]);

  const endingSoonQueue = useMemo(
    () =>
      lenders
        .filter((l) => l.needs_return_dispatch)
        .sort((a, b) => a.days_remaining_in_agreement - b.days_remaining_in_agreement),
    [lenders]
  );

  const upcomingCount = useMemo(
    () => lenders.filter((l) => !l.is_due_today && !l.is_overdue && !l.is_completed).length,
    [lenders]
  );

  function exportScheduleCsv() {
    const header = [
      'Unique User ID', 'Lender Name', 'Phone', 'Email', 'UPI ID',
      'Contract Code', 'Device Tag', 'Brand', 'Model', 'IMEI',
      'Submitted Date', 'Agreement Months', 'End Date', 'Days Left in Agreement',
      'Monthly Rent (INR)', 'Paid Months', 'Remaining Months', 'Paid Amount (INR)',
      'Total Contract Rent (INR)', 'Remaining Rent (INR)', 'Original Pickup Address', 'Return Status',
    ];
    const rows = filteredLenders.map((l) => [
      l.lender.user_code,
      l.lender.name,
      l.lender.phone,
      l.lender.email,
      l.lender.upi_id || l.lender.bank_account_no || '',
      l.contract_code,
      l.device.device_code,
      l.device.brand,
      l.device.model,
      l.device.imei,
      l.start_date,
      l.contract_months,
      l.end_date,
      l.days_remaining_in_agreement,
      l.monthly_rent,
      l.paid_installments,
      l.remaining_installments,
      l.total_paid_so_far,
      l.total_contract_amount,
      l.remaining_amount,
      l.pickup_origin.formatted_address,
      l.return_dispatch?.status || (l.needs_return_dispatch ? 'ending_soon_queue' : 'in_custody'),
    ]);
    const csv = [header.map(csvEscape).join(','), ...rows.map((r) => r.map(csvEscape).join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent_verified_custody_lenders_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="space-y-2">
          <Skeleton className="h-3 w-32" />
          <Skeleton className="h-7 w-80 max-w-full" />
          <Skeleton className="h-3 w-96 max-w-full" />
        </div>
        <StatSkeleton count={5} />
        <Card className="p-6 space-y-4">
          <Skeleton className="h-10 w-full" />
          <Skeleton className="h-44 w-full" />
          <Skeleton className="h-44 w-full" />
        </Card>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Structured Page Header */}
      <PageHeader
        eyebrow="Verified Custody & Payouts"
        title="Phone Lenders (Verified & In Admin Custody)"
        description="Shows only lenders whose smartphones passed Admin Verification and are currently held in PhoneRent custody. Click View Details on any user for full payout breakdown & signed legal agreement proof."
        actions={
          <>
            <Button
              variant="outline"
              size="sm"
              onClick={() => void loadData(true)}
              disabled={refreshing}
              className="gap-1.5"
            >
              <RefreshCw className={cn('h-3.5 w-3.5', refreshing && 'animate-spin')} />
              Refresh
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={exportScheduleCsv}
              disabled={!filteredLenders.length}
              className="gap-1.5"
            >
              <Download className="h-3.5 w-3.5" />
              Export CSV ({filteredLenders.length})
            </Button>
          </>
        }
      >
        <div className="mt-3 flex flex-wrap items-center gap-2 text-[11px]">
          <Badge variant="success" className="gap-1 font-semibold">
            <ShieldCheck className="h-3 w-3" />
            {lenders.length} Verified Device{lenders.length === 1 ? '' : 's'} In Custody
          </Badge>
          {stats && stats.overdue_count > 0 ? (
            <Badge variant="danger" className="gap-1 font-semibold">
              <AlertCircle className="h-3 w-3" />
              {stats.overdue_count} Payout{stats.overdue_count === 1 ? '' : 's'} Due Now
            </Badge>
          ) : (
            <Badge variant="info" className="gap-1 font-semibold">
              <CheckCircle2 className="h-3 w-3" />
              Payouts On Schedule
            </Badge>
          )}
          {endingSoonQueue.length > 0 && (
            <Badge variant="warning" className="gap-1 font-semibold">
              <Truck className="h-3 w-3" />
              {endingSoonQueue.length} Ending in 1–2 Days (Return Queue)
            </Badge>
          )}
          <span className="rounded-full border border-slate-200 bg-white px-2.5 py-0.5 font-medium text-slate-600">
            Total Disbursed: <strong className="text-slate-900">{inr(stats?.total_paid_all_time ?? 0)}</strong>
          </span>
        </div>
      </PageHeader>

      {/* Attention Banner */}
      {alerts.length > 0 && (
        <div className={cn(
          'rounded-2xl border p-4 transition-all',
          alerts.some((a) => a.type === 'danger')
            ? 'border-rose-200 bg-rose-50/70 text-rose-950'
            : 'border-amber-200 bg-amber-50/70 text-amber-950'
        )}>
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div className="flex items-start gap-3">
              <div className={cn(
                'mt-0.5 rounded-xl p-2 shrink-0',
                alerts.some((a) => a.type === 'danger') ? 'bg-rose-100 text-rose-700' : 'bg-amber-100 text-amber-700'
              )}>
                <AlertCircle className="h-4 w-4" />
              </div>
              <div className="space-y-1">
                <div className="text-xs font-bold">{alerts[0].title}</div>
                <p className="text-xs opacity-90">{alerts[0].message}</p>
              </div>
            </div>
            <div className="flex items-center gap-2 shrink-0">
              {(stats?.overdue_count ?? 0) > 0 && filterTab !== 'due_today' && (
                <Button size="sm" variant="destructive" onClick={() => setFilterTab('due_today')} className="text-xs h-8">
                  Filter Due Now ({stats?.overdue_count})
                </Button>
              )}
              {alerts.length > 1 && (
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => setShowAllAlerts((prev) => !prev)}
                  className="text-xs h-8 bg-white"
                >
                  {showAllAlerts ? 'Hide extra' : `+${alerts.length - 1} more`}
                </Button>
              )}
            </div>
          </div>

          {showAllAlerts && alerts.length > 1 && (
            <div className="mt-3 space-y-2 border-t border-black/5 pt-3">
              {alerts.slice(1).map((alert, idx) => (
                <div key={idx} className="flex items-center justify-between gap-3 rounded-xl bg-white/80 px-3 py-2 text-xs">
                  <div>
                    <span className="font-semibold">{alert.title}: </span>
                    <span className="opacity-85">{alert.message}</span>
                  </div>
                  <Badge variant={alert.type === 'danger' ? 'danger' : 'warning'}>
                    {alert.type === 'danger' ? 'Urgent' : 'Notice'}
                  </Badge>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* 5 KPI Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <StatCard
          label="Due Today / Overdue"
          value={stats?.overdue_count ?? 0}
          icon={AlertCircle}
          tone={(stats?.overdue_count ?? 0) > 0 ? 'rose' : 'slate'}
          hint={(stats?.overdue_count ?? 0) > 0 ? 'Click to filter urgent payouts' : 'Zero overdue payouts'}
          onClick={() => setFilterTab('due_today')}
        />
        <StatCard
          label="Due Within 5 Days"
          value={stats?.due_soon_count ?? 0}
          icon={Clock}
          tone="amber"
          hint="Upcoming rental payout cycle"
          onClick={() => setFilterTab('due_soon')}
        />
        <StatCard
          label="Ending in 1–2 Days"
          value={stats?.ending_soon_count ?? endingSoonQueue.length}
          icon={Truck}
          tone={(stats?.ending_soon_count ?? endingSoonQueue.length) > 0 ? 'amber' : 'slate'}
          hint="Return queue -> original address"
          onClick={() => setFilterTab('ending_soon')}
        />
        <StatCard
          label="Verified In Custody"
          value={stats?.active_lenders ?? 0}
          icon={Smartphone}
          tone="blue"
          hint={`${stats?.completed_count ?? 0} schedules completed`}
          onClick={() => setFilterTab('all')}
        />
        <StatCard
          label="Monthly Liability"
          value={inr(stats?.total_monthly_liability ?? 0)}
          icon={Banknote}
          tone="emerald"
          hint={`Paid to date: ${inr(stats?.total_paid_all_time ?? 0)}`}
        />
      </div>

      {/* Main Split Workspace: Left = Verified Lenders List, Right = Dedicated Ending-Soon (1–2 Days) Return Column */}
      <div className="grid grid-cols-1 gap-6 xl:grid-cols-12 items-start">
        <div className="space-y-4 xl:col-span-8">
          {/* Search & Tabs */}
          <Card>
            <CardContent className="p-4 space-y-3">
              <div className="flex flex-col md:flex-row md:items-center justify-between gap-3">
                <div className="relative flex-1 max-w-xl">
                  <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
                  <input
                    type="text"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="Search Unique ID (PR-USR...), name, phone, UPI ID, model, IMEI, address..."
                    className="w-full h-10 pl-10 pr-9 text-xs bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-emerald-500/20 focus:border-emerald-500 focus:bg-white transition-colors"
                  />
                  {searchQuery && (
                    <button
                      type="button"
                      onClick={() => setSearchQuery('')}
                      aria-label="Clear search"
                      className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600"
                    >
                      <X className="w-3.5 h-3.5" />
                    </button>
                  )}
                </div>

                <div className="flex items-center gap-1 rounded-xl bg-slate-100/80 p-1 self-start md:self-auto">
                  <button
                    type="button"
                    onClick={() => setViewMode('cards')}
                    className={cn(
                      'inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition-all',
                      viewMode === 'cards' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-500 hover:text-slate-800'
                    )}
                  >
                    <LayoutGrid className="w-3.5 h-3.5" />
                    Cards
                  </button>
                  <button
                    type="button"
                    onClick={() => setViewMode('table')}
                    className={cn(
                      'inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition-all',
                      viewMode === 'table' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-500 hover:text-slate-800'
                    )}
                  >
                    <List className="w-3.5 h-3.5" />
                    Table
                  </button>
                </div>
              </div>

              <Tabs<FilterTab>
                value={filterTab}
                onChange={setFilterTab}
                tabs={[
                  { id: 'all', label: 'All Verified Custody', count: lenders.length },
                  { id: 'due_today', label: 'Payout Due Now', count: stats?.overdue_count ?? 0 },
                  { id: 'due_soon', label: 'Due Soon', count: stats?.due_soon_count ?? 0 },
                  { id: 'ending_soon', label: 'Ending 1–2d', count: endingSoonQueue.length },
                  { id: 'upcoming', label: 'On Schedule', count: upcomingCount },
                  { id: 'completed', label: 'Settled', count: stats?.completed_count ?? 0 },
                ]}
              />
            </CardContent>
          </Card>

          {filteredLenders.length === 0 ? (
            <Card>
              <EmptyState
                icon={Coins}
                title={lenders.length === 0 ? 'No admin-verified phones in custody yet' : 'No lenders match this filter'}
                message={
                  lenders.length === 0
                    ? 'Only smartphones verified in Device Verification and currently held by admin appear here automatically.'
                    : 'Try clearing the search query or switching back to All Verified Custody.'
                }
                action={
                  lenders.length > 0 && (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => { setFilterTab('all'); setSearchQuery(''); }}
                    >
                      Reset Filters
                    </Button>
                  )
                }
              />
            </Card>
          ) : viewMode === 'table' ? (
            <Card>
              <CardContent className="p-0 overflow-x-auto">
                <Table>
                  <thead>
                    <tr>
                      <Th>Lender &amp; Unique ID</Th>
                      <Th>Verified Device</Th>
                      <Th>UPI ID</Th>
                      <Th>Tenure / Left</Th>
                      <Th>Rent / Total</Th>
                      <Th className="text-right">Actions</Th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredLenders.map((item) => {
                      const meta = urgencyMeta(item);
                      const agr = agreementDaysLabel(item);
                      const photo = resolveUrl(item.device.photo_url);
                      return (
                        <tr key={item.id} className="hover:bg-slate-50/70 transition-colors">
                          <Td>
                            <div className="font-semibold text-slate-900 text-xs">{item.lender.name}</div>
                            <div className="mt-1 inline-flex items-center gap-1 rounded-md border border-indigo-200 bg-indigo-50 px-1.5 py-0.5 font-mono text-[10px] font-bold text-indigo-800">
                              <span>{item.lender.user_code}</span>
                              <button
                                type="button"
                                onClick={() => copyToClipboard(item.lender.user_code, `tbl-uid-${item.id}`, 'Unique User ID')}
                                className="text-indigo-500 hover:text-indigo-800"
                              >
                                {copiedKey === `tbl-uid-${item.id}` ? <Check className="w-2.5 h-2.5 text-emerald-600" /> : <Copy className="w-2.5 h-2.5" />}
                              </button>
                            </div>
                            <div className="text-[11px] text-slate-500 mt-0.5">{item.lender.phone || '—'}</div>
                          </Td>
                          <Td>
                            <div className="flex items-center gap-2.5">
                              <div className="h-9 w-9 rounded-lg border border-slate-200 bg-slate-100 shrink-0 overflow-hidden flex items-center justify-center">
                                {photo ? (
                                  <img src={photo} alt={item.device.model} className="h-full w-full object-cover" />
                                ) : (
                                  <Smartphone className="h-4 w-4 text-slate-400" />
                                )}
                              </div>
                              <div className="min-w-0">
                                <div className="font-semibold text-slate-900 truncate text-xs">
                                  {item.device.brand} {item.device.model}
                                </div>
                                <div className="text-[10px] text-slate-500 font-mono">
                                  IMEI {item.device.imei}
                                </div>
                              </div>
                            </div>
                          </Td>
                          <Td>
                            <div className="font-mono text-xs font-semibold text-slate-700">
                              {item.lender.upi_id || item.lender.bank_account_no || '—'}
                            </div>
                          </Td>
                          <Td>
                            <div className="text-xs font-semibold text-slate-800">
                              {item.paid_installments}/{item.contract_months} Paid
                            </div>
                            <div className={cn('text-[11px] font-medium mt-0.5', agr.urgent ? 'text-amber-700 font-bold' : 'text-slate-500')}>
                              {agr.text}
                            </div>
                            <Badge variant={meta.variant} className="mt-1">{meta.label}</Badge>
                          </Td>
                          <Td className="whitespace-nowrap">
                            <div className="text-xs font-bold text-slate-900">{inr(item.monthly_rent)}/mo</div>
                            <div className="text-[11px] text-slate-500">Total {inr(item.total_contract_amount)}</div>
                          </Td>
                          <Td className="text-right">
                            <div className="inline-flex items-center gap-1.5">
                              <Button
                                size="sm"
                                variant="outline"
                                onClick={() => setDetailLender(item)}
                                className="gap-1 text-xs h-8"
                              >
                                <Eye className="h-3.5 w-3.5" />
                                View Details
                              </Button>
                              {!item.is_completed && (
                                <Button
                                  size="sm"
                                  variant={item.is_overdue || item.is_due_today ? 'destructive' : 'default'}
                                  onClick={() => openPayModal(item)}
                                  className="gap-1 text-xs h-8"
                                >
                                  <Banknote className="h-3.5 w-3.5" />
                                  Pay M{item.current_installment_no}
                                </Button>
                              )}
                            </div>
                          </Td>
                        </tr>
                      );
                    })}
                  </tbody>
                </Table>
              </CardContent>
            </Card>
          ) : (
            <div className="space-y-4">
              {filteredLenders.map((item) => {
                const isHistoryOpen = expandedHistoryIds.has(item.id);
                const isCritical = item.is_due_today || item.is_overdue;
                const meta = urgencyMeta(item);
                const agr = agreementDaysLabel(item);
                const devicePhoto = resolveUrl(item.device.photo_url);
                const progressPct = item.contract_months
                  ? Math.round((item.paid_installments / item.contract_months) * 100)
                  : 0;

                return (
                  <Card
                    key={item.id}
                    className={cn(
                      'overflow-hidden border border-slate-200/90 border-l-4 transition-shadow hover:shadow-md',
                      meta.accentBorder
                    )}
                  >
                    {/* Card Top Strip with Prominent Unique ID + Custody + View Details */}
                    <div className="flex flex-col md:flex-row md:items-center justify-between gap-3 border-b border-slate-100 bg-slate-50/80 px-5 py-3.5">
                      <div className="flex items-center gap-3.5 min-w-0">
                        <div className="h-12 w-12 rounded-xl border border-slate-200 bg-white shrink-0 overflow-hidden flex items-center justify-center shadow-2xs">
                          {devicePhoto ? (
                            <img src={devicePhoto} alt={item.device.model} className="h-full w-full object-cover" />
                          ) : (
                            <Smartphone className="h-5 w-5 text-slate-400" />
                          )}
                        </div>
                        <div className="min-w-0">
                          <div className="flex items-center gap-2 flex-wrap">
                            <h3 className="text-sm sm:text-base font-bold text-slate-900 truncate">
                              {item.lender.name}
                            </h3>
                            <span className="inline-flex items-center gap-1 rounded-md border border-indigo-200 bg-indigo-50 px-2 py-0.5 font-mono text-[11px] font-bold text-indigo-800">
                              ID: {item.lender.user_code}
                              <button
                                type="button"
                                onClick={() => copyToClipboard(item.lender.user_code, `top-uid-${item.id}`, 'Unique User ID')}
                                className="text-indigo-500 hover:text-indigo-900"
                                title="Copy Unique User ID"
                              >
                                {copiedKey === `top-uid-${item.id}` ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                              </button>
                            </span>
                            <span className="inline-flex items-center gap-1 rounded-full border border-emerald-200 bg-emerald-50 px-2 py-0.5 text-[10px] font-semibold text-emerald-700">
                              <ShieldCheck className="h-3 w-3" /> Verified &amp; With Admin
                            </span>
                          </div>
                          <div className="mt-1 flex flex-wrap items-center gap-x-2.5 gap-y-1 text-[11px] text-slate-500">
                            <span className="font-semibold text-slate-800">{item.device.brand} {item.device.model}</span>
                            <span className="text-slate-300">•</span>
                            <span className="font-mono">IMEI {item.device.imei}</span>
                            <span className="text-slate-300">•</span>
                            <span className="font-mono">{item.contract_code}</span>
                          </div>
                        </div>
                      </div>

                      <div className="flex flex-wrap items-center gap-2 shrink-0 self-start md:self-center">
                        <Badge variant={meta.variant} className="px-2.5 py-1 text-xs font-semibold">
                          {meta.label}
                        </Badge>
                        <Button
                          type="button"
                          size="sm"
                          variant="outline"
                          onClick={() => setDetailLender(item)}
                          className="h-8 gap-1.5 border-slate-300 bg-white text-xs font-bold text-slate-800 hover:bg-slate-100"
                        >
                          <Eye className="h-3.5 w-3.5 text-blue-600" />
                          View Details
                        </Button>
                      </div>
                    </div>

                    {/* Structured 3-Column Body */}
                    <div className="grid grid-cols-1 md:grid-cols-3 divide-y md:divide-y-0 md:divide-x divide-slate-100 bg-white">
                      {/* Zone 1: Lender & Payout VPA */}
                      <div className="p-5 space-y-3">
                        <div className="flex items-center justify-between">
                          <span className="inline-flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-slate-400">
                            <UserCheck className="h-3.5 w-3.5 text-blue-600" />
                            Lender &amp; Unique ID
                          </span>
                          <Badge variant={item.lender.kyc_status === 'verified' ? 'success' : 'warning'}>
                            {item.lender.kyc_status === 'verified' ? 'KYC Verified' : 'KYC Pending'}
                          </Badge>
                        </div>

                        <dl className="space-y-1.5 text-xs">
                          <div className="flex items-center justify-between gap-2">
                            <dt className="text-slate-500">Unique ID</dt>
                            <dd className="inline-flex items-center gap-1 font-mono font-bold text-indigo-700">
                              {item.lender.user_code}
                            </dd>
                          </div>
                          <div className="flex items-center justify-between gap-2">
                            <dt className="text-slate-500">Phone</dt>
                            <dd className="font-semibold text-slate-800">{item.lender.phone || '—'}</dd>
                          </div>
                          <div className="flex items-center justify-between gap-2">
                            <dt className="text-slate-500">Origin City</dt>
                            <dd className="font-medium text-slate-700 truncate">
                              {item.pickup_origin.city || item.lender.city || '—'}
                              {item.pickup_origin.pincode ? ` (${item.pickup_origin.pincode})` : ''}
                            </dd>
                          </div>
                        </dl>

                        <div className="flex items-center justify-between gap-2 rounded-xl border border-emerald-200/80 bg-emerald-50/60 px-3 py-2">
                          <div className="min-w-0">
                            <div className="text-[10px] font-bold uppercase tracking-wider text-emerald-800">UPI / Payout Account</div>
                            <div className="font-mono text-xs font-bold text-emerald-950 truncate">
                              {item.lender.upi_id || item.lender.bank_account_no || 'Not provided'}
                            </div>
                          </div>
                          {item.lender.upi_id && (
                            <Button
                              type="button"
                              size="sm"
                              onClick={() => copyToClipboard(item.lender.upi_id, `upi-${item.id}`, 'UPI ID')}
                              className="h-7 px-2.5 text-[11px] bg-emerald-600 hover:bg-emerald-700 gap-1 shrink-0"
                            >
                              {copiedKey === `upi-${item.id}` ? <Check className="w-3 h-3" /> : <Copy className="w-3 h-3" />}
                              Copy
                            </Button>
                          )}
                        </div>
                      </div>

                      {/* Zone 2: Agreement Timeline & Remaining Days */}
                      <div className="p-5 flex flex-col justify-between space-y-3">
                        <div className="space-y-3">
                          <div className="inline-flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-slate-400">
                            <Calendar className="h-3.5 w-3.5 text-violet-600" />
                            {item.contract_months}-Month Agreement
                          </div>

                          <dl className="space-y-1.5 text-xs">
                            <div className="flex items-center justify-between gap-2">
                              <dt className="text-slate-500">Phone Given On</dt>
                              <dd className="font-semibold text-slate-900">{fmtDate(item.submitted_at || item.start_date)}</dd>
                            </div>
                            <div className="flex items-center justify-between gap-2">
                              <dt className="text-slate-500">End Date</dt>
                              <dd className="font-medium text-slate-700">{fmtDate(item.end_date)}</dd>
                            </div>
                            <div className="flex items-center justify-between gap-2">
                              <dt className="text-slate-500">Agreement Left</dt>
                              <dd className={cn('font-bold', agr.urgent ? 'text-amber-700' : 'text-emerald-700')}>
                                {agr.text}
                              </dd>
                            </div>
                            <div className="flex items-center justify-between gap-2">
                              <dt className="text-slate-500">Total Rent ({item.contract_months}m)</dt>
                              <dd className="font-bold text-slate-900">{inr(item.total_contract_amount)}</dd>
                            </div>
                          </dl>
                        </div>

                        <div className={cn(
                          'flex items-center justify-between rounded-xl border px-3 py-2.5',
                          item.is_completed
                            ? 'border-slate-200 bg-slate-50 text-slate-700'
                            : isCritical
                              ? 'border-rose-200 bg-rose-50/80 text-rose-900'
                              : item.is_due_soon
                                ? 'border-amber-200 bg-amber-50/80 text-amber-900'
                                : 'border-emerald-200 bg-emerald-50/70 text-emerald-900'
                        )}>
                          <div>
                            <div className="text-[10px] font-bold uppercase tracking-wider opacity-75">
                              {item.is_completed ? 'Schedule Status' : 'Next Payout Due'}
                            </div>
                            <div className="text-sm font-bold mt-0.5">
                              {item.is_completed ? `All ${item.contract_months} Months Paid` : fmtDate(item.next_due_date)}
                            </div>
                          </div>
                          {!item.is_completed && (
                            <div className="text-right">
                              <div className="text-[10px] font-medium opacity-75">Monthly Rent</div>
                              <div className="text-sm font-extrabold">{inr(item.monthly_rent)}</div>
                            </div>
                          )}
                        </div>
                      </div>

                      {/* Zone 3: Installment Tracker & Actions */}
                      <div className="p-5 flex flex-col justify-between space-y-4">
                        <div className="space-y-3">
                          <div className="flex items-center justify-between">
                            <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400">
                              Installments
                            </span>
                            <span className="text-xs font-bold text-slate-900">
                              {item.paid_installments} of {item.contract_months} Paid
                            </span>
                          </div>

                          <ProgressBar
                            value={progressPct}
                            tone={item.is_completed ? 'blue' : isCritical ? 'rose' : 'emerald'}
                          />

                          <div className="flex flex-wrap gap-1.5">
                            {Array.from({ length: item.contract_months }).map((_, idx) => {
                              const monthNum = idx + 1;
                              const isPaid = monthNum <= item.paid_installments;
                              const isCurrent = monthNum === item.current_installment_no && !item.is_completed;
                              return (
                                <span
                                  key={monthNum}
                                  title={`Month ${monthNum}: ${isPaid ? 'Paid' : isCurrent ? 'Current Due' : 'Upcoming'}`}
                                  className={cn(
                                    'inline-flex h-7 min-w-[2.25rem] items-center justify-center rounded-lg px-2 text-[11px] font-bold transition-colors',
                                    isPaid
                                      ? 'bg-emerald-500 text-white'
                                      : isCurrent
                                        ? isCritical
                                          ? 'bg-rose-600 text-white ring-2 ring-rose-200'
                                          : 'bg-amber-500 text-white ring-2 ring-amber-200'
                                        : 'bg-slate-100 text-slate-500'
                                  )}
                                >
                                  M{monthNum}{isPaid ? ' ✓' : ''}
                                </span>
                              );
                            })}
                          </div>

                          <div className="flex items-center justify-between text-xs text-slate-500 pt-1">
                            <span>Paid: <strong className="text-emerald-700">{inr(item.total_paid_so_far)}</strong></span>
                            <span>Remaining: <strong className="text-slate-800">{inr(item.remaining_amount)}</strong></span>
                          </div>
                        </div>

                        <div className="flex flex-col gap-2">
                          {item.is_completed ? (
                            <div className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2 text-center text-xs font-semibold text-slate-600">
                              All {item.contract_months} Monthly Payouts Settled
                            </div>
                          ) : (
                            <Button
                              type="button"
                              onClick={() => openPayModal(item)}
                              variant={isCritical ? 'destructive' : 'default'}
                              className="w-full h-9 gap-2 text-xs font-bold shadow-xs"
                            >
                              <Banknote className="h-4 w-4" />
                              Mark Month {item.current_installment_no} Paid ({inr(item.monthly_rent)})
                            </Button>
                          )}
                          <Button
                            type="button"
                            variant="outline"
                            onClick={() => setDetailLender(item)}
                            className="w-full h-8 gap-1.5 text-xs font-semibold text-slate-700"
                          >
                            <FileSignature className="h-3.5 w-3.5 text-violet-600" />
                            View Full Details &amp; Signed Agreement Proof
                          </Button>
                        </div>
                      </div>
                    </div>

                    {/* Collapsible Payment Ledger Footer */}
                    {item.history && item.history.length > 0 && (
                      <div className="border-t border-slate-100 bg-slate-50/50 px-5 py-2.5">
                        <button
                          type="button"
                          onClick={() => toggleHistory(item.id)}
                          className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-600 hover:text-slate-900 transition-colors"
                        >
                          <FileCheck2 className="h-3.5 w-3.5 text-emerald-600" />
                          <span>Payment Ledger ({item.history.length} Recorded Disbursements)</span>
                          {isHistoryOpen ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
                        </button>

                        {isHistoryOpen && (
                          <div className="mt-3 overflow-x-auto rounded-xl border border-slate-200 bg-white">
                            <table className="w-full text-left text-xs">
                              <thead className="border-b border-slate-200 bg-slate-50 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                                <tr>
                                  <th className="px-3 py-2.5">Cycle</th>
                                  <th className="px-3 py-2.5">Amount</th>
                                  <th className="px-3 py-2.5">Paid Date</th>
                                  <th className="px-3 py-2.5">Method</th>
                                  <th className="px-3 py-2.5">UTR / Reference</th>
                                  <th className="px-3 py-2.5">Notes</th>
                                </tr>
                              </thead>
                              <tbody className="divide-y divide-slate-100">
                                {item.history.map((h, hIdx) => (
                                  <tr key={hIdx} className="hover:bg-slate-50/60">
                                    <td className="px-3 py-2.5 font-semibold text-slate-900">Month {h.installment_no}</td>
                                    <td className="px-3 py-2.5 font-bold text-emerald-700">{inr(h.amount)}</td>
                                    <td className="px-3 py-2.5 text-slate-600">{fmtDate(h.paid_date)}</td>
                                    <td className="px-3 py-2.5">
                                      <span className="rounded bg-slate-100 px-2 py-0.5 font-mono text-[11px] font-semibold text-slate-700">
                                        {h.payment_method}
                                      </span>
                                    </td>
                                    <td className="px-3 py-2.5 font-mono font-semibold text-slate-700">{h.utr_number}</td>
                                    <td className="px-3 py-2.5 text-slate-500">{h.admin_notes || '—'}</td>
                                  </tr>
                                ))}
                              </tbody>
                            </table>
                          </div>
                        )}
                      </div>
                    )}
                  </Card>
                );
              })}
            </div>
          )}
        </div>

        {/* Dedicated Right Column: Devices Ending in 1-2 Days -> Return to Original Pickup Address */}
        <aside className="xl:col-span-4 xl:sticky xl:top-6 space-y-4">
          <Card className="overflow-hidden border-amber-200/90 shadow-sm">
            <div className="border-b border-amber-200/80 bg-gradient-to-r from-amber-50 to-orange-50 px-4 py-3.5">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-amber-500 text-white shadow-xs">
                    <Truck className="h-4 w-4" />
                  </div>
                  <div>
                    <h2 className="text-sm font-bold text-slate-900">
                      Ending in 1–2 Days
                    </h2>
                    <p className="text-[11px] font-medium text-amber-900">
                      Auto Return Queue (Original Pickup Address)
                    </p>
                  </div>
                </div>
                <Badge variant={endingSoonQueue.length > 0 ? 'warning' : 'outline'}>
                  {endingSoonQueue.length} Ready
                </Badge>
              </div>
              <p className="mt-2 text-[11px] leading-relaxed text-slate-600">
                Jab kisi phone ka rental period 1–2 din me khatam hone wala ho, wo device automatic yahan usi original address ke saath add hota hai jaha se pickup hua tha.
              </p>
            </div>

            <CardContent className="p-4 space-y-3 max-h-[calc(100vh-14rem)] overflow-y-auto">
              {endingSoonQueue.length === 0 ? (
                <div className="rounded-xl border border-dashed border-slate-200 bg-slate-50/70 p-5 text-center space-y-2">
                  <PackageCheck className="mx-auto h-7 w-7 text-slate-400" />
                  <p className="text-xs font-bold text-slate-800">No devices ending within 1–2 days</p>
                  <p className="text-[11px] leading-relaxed text-slate-500">
                    Devices whose {lenders[0]?.contract_months || 5}-month agreement reaches its final 48 hours automatically queue here with their origin pickup address.
                  </p>
                </div>
              ) : (
                endingSoonQueue.map((item) => {
                  const isBooked = item.return_dispatch?.status === 'booked';
                  const daysLeft = item.days_remaining_in_agreement;
                  const countdownLabel = daysLeft < 0
                    ? `Ended ${Math.abs(daysLeft)}d ago`
                    : daysLeft === 0
                      ? 'Ends Today'
                      : daysLeft === 1
                        ? '1 Day Left'
                        : '2 Days Left';

                  return (
                    <div
                      key={item.id}
                      className={cn(
                        'rounded-xl border p-3.5 space-y-3 transition-all',
                        isBooked
                          ? 'border-emerald-200 bg-emerald-50/40'
                          : 'border-amber-200 bg-white shadow-2xs'
                      )}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div className="min-w-0">
                          <div className="flex items-center gap-1.5 flex-wrap">
                            <span className="text-xs font-bold text-slate-900 truncate">{item.lender.name}</span>
                            <span className="rounded bg-indigo-50 px-1.5 py-0.5 font-mono text-[10px] font-bold text-indigo-700">
                              {item.lender.user_code}
                            </span>
                          </div>
                          <p className="mt-0.5 text-xs font-semibold text-slate-700 truncate">
                            {item.device.brand} {item.device.model}
                          </p>
                          <p className="font-mono text-[10px] text-slate-500">
                            IMEI {item.device.imei} · Ends {fmtDate(item.end_date)}
                          </p>
                        </div>
                        <Badge variant={daysLeft <= 0 ? 'danger' : 'warning'} className="shrink-0">
                          {countdownLabel}
                        </Badge>
                      </div>

                      {/* Exact Origin Pickup Address Box */}
                      <div className="rounded-lg border border-slate-200 bg-slate-50 p-2.5 space-y-1.5">
                        <div className="flex items-center justify-between gap-2">
                          <span className="inline-flex items-center gap-1 text-[10px] font-bold uppercase tracking-wider text-slate-500">
                            <MapPin className="h-3 w-3 text-rose-500" />
                            Origin Return Address
                          </span>
                          <button
                            type="button"
                            onClick={() => openReturnModal(item, 'edit_address')}
                            className="inline-flex items-center gap-1 text-[10px] font-semibold text-blue-600 hover:underline"
                          >
                            <Edit3 className="h-2.5 w-2.5" />
                            Edit Address
                          </button>
                        </div>
                        <p className="text-xs font-semibold text-slate-900 leading-snug">
                          {item.pickup_origin.recipient || item.lender.name}
                          {item.pickup_origin.phone ? ` · ${item.pickup_origin.phone}` : ''}
                        </p>
                        <p className="text-[11px] leading-relaxed text-slate-600">
                          {item.pickup_origin.formatted_address}
                        </p>
                        {!item.pickup_origin.has_dispatchable_address && (
                          <p className="text-[10px] font-semibold text-amber-700">
                            Full street address &amp; 6-digit pincode required before booking courier.
                          </p>
                        )}
                      </div>

                      {isBooked && item.return_dispatch?.waybill && (
                        <div className="flex items-center justify-between rounded-lg border border-emerald-200 bg-emerald-100/60 px-2.5 py-1.5 text-[11px] text-emerald-900">
                          <span className="font-semibold">Return AWB:</span>
                          <span className="font-mono font-bold">{item.return_dispatch.waybill}</span>
                        </div>
                      )}

                      <div className="flex flex-wrap items-center gap-2">
                        <Button
                          type="button"
                          size="sm"
                          variant="outline"
                          onClick={() => setDetailLender(item)}
                          className="h-8 text-[11px] flex-1"
                        >
                          <Eye className="h-3 w-3" />
                          View Details
                        </Button>

                        {!isBooked ? (
                          <Button
                            type="button"
                            size="sm"
                            onClick={() => openReturnModal(item, 'dispatch')}
                            className="h-8 text-[11px] bg-slate-900 hover:bg-slate-800 flex-1"
                          >
                            <Truck className="h-3 w-3" />
                            Book Return
                          </Button>
                        ) : confirmDeliverId === item.id ? (
                          <div className="flex items-center gap-1 w-full pt-1">
                            <Button
                              type="button"
                              size="sm"
                              disabled={dispatchBusy}
                              onClick={() => void handleMarkReturned(item)}
                              className="h-7 text-[11px] bg-emerald-600 hover:bg-emerald-700 flex-1"
                            >
                              {dispatchBusy ? 'Saving...' : 'Confirm Delivered Back'}
                            </Button>
                            <Button
                              type="button"
                              size="sm"
                              variant="ghost"
                              disabled={dispatchBusy}
                              onClick={() => setConfirmDeliverId(null)}
                              className="h-7 text-[11px]"
                            >
                              Cancel
                            </Button>
                          </div>
                        ) : (
                          <Button
                            type="button"
                            size="sm"
                            onClick={() => setConfirmDeliverId(item.id)}
                            className="h-8 text-[11px] bg-emerald-600 hover:bg-emerald-700 flex-1"
                          >
                            <PackageCheck className="h-3 w-3" />
                            Mark Returned
                          </Button>
                        )}
                      </div>
                    </div>
                  );
                })
              )}
            </CardContent>
          </Card>
        </aside>
      </div>

      {/* VIEW DETAILS + FULL LEGAL PROOF MODAL */}
      {detailLender && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-xs p-4"
          onClick={() => setDetailLender(null)}
        >
          <div
            className="w-full max-w-4xl max-h-[90vh] flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            {/* Modal Header */}
            <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 bg-slate-900 px-6 py-4 text-white shrink-0">
              <div className="min-w-0">
                <div className="flex items-center gap-2 flex-wrap">
                  <h2 className="text-base sm:text-lg font-bold truncate">{detailLender.lender.name}</h2>
                  <span className="inline-flex items-center gap-1 rounded-md bg-indigo-500/25 border border-indigo-400/40 px-2 py-0.5 font-mono text-xs font-bold text-indigo-200">
                    Unique ID: {detailLender.lender.user_code}
                    <button
                      type="button"
                      onClick={() => copyToClipboard(detailLender.lender.user_code, 'det-uid', 'Unique User ID')}
                      className="text-indigo-200 hover:text-white"
                    >
                      {copiedKey === 'det-uid' ? <Check className="w-3 h-3 text-emerald-400" /> : <Copy className="w-3 h-3" />}
                    </button>
                  </span>
                  <Badge variant="success">Verified &amp; In Custody</Badge>
                </div>
                <p className="mt-1 text-xs text-slate-300">
                  {detailLender.device.brand} {detailLender.device.model} · IMEI <span className="font-mono">{detailLender.device.imei}</span> · {detailLender.contract_code}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setDetailLender(null)}
                className="rounded-lg p-1.5 text-slate-400 hover:bg-white/10 hover:text-white"
                aria-label="Close details"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {/* Scrollable Body */}
            <div className="flex-1 overflow-y-auto p-6 space-y-6 bg-slate-50/60">
              {/* Top 4 Quick Metric Tiles */}
              <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
                <div className="rounded-xl border border-slate-200 bg-white p-3.5">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400">Har Mahine Ka Rent</div>
                  <div className="mt-1 text-lg font-black text-emerald-700">{inr(detailLender.monthly_rent)}/mo</div>
                  <div className="text-[11px] text-slate-500">{detailLender.contract_months}-Month Agreement</div>
                </div>
                <div className="rounded-xl border border-slate-200 bg-white p-3.5">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400">Total Mahine Ka Rent</div>
                  <div className="mt-1 text-lg font-black text-slate-900">{inr(detailLender.total_contract_amount)}</div>
                  <div className="text-[11px] text-slate-500">
                    Paid {inr(detailLender.total_paid_so_far)} · Left {inr(detailLender.remaining_amount)}
                  </div>
                </div>
                <div className="rounded-xl border border-slate-200 bg-white p-3.5">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400">Kitne Din Aur Baaki</div>
                  <div className={cn('mt-1 text-lg font-black', detailLender.days_remaining_in_agreement <= 2 ? 'text-amber-700' : 'text-blue-700')}>
                    {Math.max(0, detailLender.days_remaining_in_agreement)} Days
                  </div>
                  <div className="text-[11px] text-slate-500">
                    {detailLender.remaining_installments} month(s) remaining to pay
                  </div>
                </div>
                <div className="rounded-xl border border-slate-200 bg-white p-3.5">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400">Kab Phone Diya Hai</div>
                  <div className="mt-1 text-base font-black text-slate-900">{fmtDate(detailLender.submitted_at || detailLender.start_date)}</div>
                  <div className="text-[11px] text-slate-500">Ends on {fmtDate(detailLender.end_date)}</div>
                </div>
              </div>

              {/* Lender Identity, Payout & Device Grid */}
              <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
                {/* User Identity, UPI & Origin Address */}
                <Card>
                  <CardContent className="p-5 space-y-4">
                    <div className="flex items-center justify-between border-b border-slate-100 pb-3">
                      <h3 className="text-sm font-bold text-slate-900 flex items-center gap-2">
                        <UserCheck className="h-4 w-4 text-blue-600" />
                        Lender Identity &amp; Payout Details
                      </h3>
                      <Badge variant={detailLender.lender.kyc_status === 'verified' ? 'success' : 'warning'}>
                        KYC: {detailLender.lender.kyc_status}
                      </Badge>
                    </div>

                    <dl className="space-y-2 text-xs">
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">Unique User ID</dt>
                        <dd className="font-mono font-bold text-indigo-700">{detailLender.lender.user_code}</dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">Full Name</dt>
                        <dd className="font-semibold text-slate-900">{detailLender.lender.name}</dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">Phone Number</dt>
                        <dd className="inline-flex items-center gap-1.5 font-semibold text-slate-900">
                          <Phone className="h-3 w-3 text-slate-400" />
                          {detailLender.lender.phone || '—'}
                        </dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">Email Address</dt>
                        <dd className="font-medium text-slate-700 truncate">{detailLender.lender.email || '—'}</dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">UPI ID</dt>
                        <dd className="inline-flex items-center gap-1.5 font-mono font-bold text-emerald-700">
                          {detailLender.lender.upi_id || 'Not provided'}
                          {detailLender.lender.upi_id && (
                            <button
                              type="button"
                              onClick={() => copyToClipboard(detailLender.lender.upi_id, 'det-upi', 'UPI ID')}
                              className="text-emerald-600 hover:text-emerald-800"
                            >
                              {copiedKey === 'det-upi' ? <Check className="w-3 h-3" /> : <Copy className="w-3 h-3" />}
                            </button>
                          )}
                        </dd>
                      </div>
                      {(detailLender.lender.bank_account_no || detailLender.lender.bank_name) && (
                        <div className="flex justify-between gap-3">
                          <dt className="text-slate-500">Bank Account / IFSC</dt>
                          <dd className="font-mono text-slate-700 text-right">
                            {[detailLender.lender.bank_name, detailLender.lender.bank_account_no, detailLender.lender.ifsc_code].filter(Boolean).join(' · ')}
                          </dd>
                        </div>
                      )}
                      {detailLender.lender.kyc_document_no && (
                        <div className="flex justify-between gap-3">
                          <dt className="text-slate-500">KYC Document No</dt>
                          <dd className="font-mono text-slate-700">{detailLender.lender.kyc_document_no}</dd>
                        </div>
                      )}
                    </dl>

                    <div className="rounded-xl border border-slate-200 bg-slate-50 p-3 space-y-1.5">
                      <div className="flex items-center justify-between">
                        <span className="inline-flex items-center gap-1 text-[10px] font-bold uppercase tracking-wider text-slate-500">
                          <MapPin className="h-3 w-3 text-rose-500" />
                          Original Pickup Address (Return Destination)
                        </span>
                        <button
                          type="button"
                          onClick={() => openReturnModal(detailLender, 'edit_address')}
                          className="text-[11px] font-semibold text-blue-600 hover:underline"
                        >
                          Edit Address
                        </button>
                      </div>
                      <p className="text-xs font-semibold text-slate-800">
                        {detailLender.pickup_origin.recipient || detailLender.lender.name}
                        {detailLender.pickup_origin.phone ? ` · ${detailLender.pickup_origin.phone}` : ''}
                      </p>
                      <p className="text-xs text-slate-600 leading-relaxed">
                        {detailLender.pickup_origin.formatted_address}
                      </p>
                      {detailLender.pickup_origin.waybill && (
                        <p className="font-mono text-[10px] text-slate-500">Pickup AWB: {detailLender.pickup_origin.waybill}</p>
                      )}
                    </div>
                  </CardContent>
                </Card>

                {/* Device Verification, Custody & Rent Schedule Summary */}
                <Card>
                  <CardContent className="p-5 space-y-4">
                    <div className="flex items-center justify-between border-b border-slate-100 pb-3">
                      <h3 className="text-sm font-bold text-slate-900 flex items-center gap-2">
                        <Smartphone className="h-4 w-4 text-emerald-600" />
                        Device, Custody &amp; Agreement Metrics
                      </h3>
                      <Badge variant="success">Box Audit Approved</Badge>
                    </div>

                    <dl className="space-y-2 text-xs">
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">Device Model</dt>
                        <dd className="font-semibold text-slate-900">
                          {detailLender.device.brand} {detailLender.device.model} ({detailLender.device.specs})
                        </dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">IMEI / Serial</dt>
                        <dd className="font-mono font-semibold text-slate-800">
                          {detailLender.device.imei}{detailLender.device.serial_number ? ` · ${detailLender.device.serial_number}` : ''}
                        </dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">Device Tag / Parcel Tag</dt>
                        <dd className="font-mono text-slate-700">
                          {detailLender.device.device_code} · {detailLender.device.parcel_tag || '—'}
                        </dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">Condition / Value</dt>
                        <dd className="font-medium text-slate-700 capitalize">
                          {detailLender.device.condition_grade} · Invoice {inr(detailLender.device.purchase_price)}
                        </dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">Submitted / Verified Date</dt>
                        <dd className="font-medium text-slate-700">
                          {fmtDate(detailLender.submitted_at)} / {fmtDate(detailLender.verified_at || detailLender.start_date)}
                        </dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">Agreement Window</dt>
                        <dd className="font-semibold text-slate-900">
                          {detailLender.contract_months} Months ({fmtDate(detailLender.start_date)} → {fmtDate(detailLender.end_date)})
                        </dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">Remaining Payouts</dt>
                        <dd className="font-bold text-slate-900">
                          {detailLender.remaining_installments} of {detailLender.contract_months} Months ({inr(detailLender.remaining_amount)})
                        </dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-slate-500">Next Payout Date</dt>
                        <dd className="font-semibold text-emerald-700">
                          {detailLender.is_completed ? 'All Settled' : `${fmtDate(detailLender.next_due_date)} (${detailLender.diff_days}d)`}
                        </dd>
                      </div>
                    </dl>

                    <div className="flex flex-wrap items-center gap-2 pt-1">
                      {!detailLender.is_completed && (
                        <Button
                          size="sm"
                          onClick={() => openPayModal(detailLender)}
                          className="gap-1.5 text-xs"
                        >
                          <Banknote className="h-3.5 w-3.5" />
                          Record Month {detailLender.current_installment_no} Payout
                        </Button>
                      )}
                      {detailLender.return_dispatch?.status !== 'booked' && (
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={() => openReturnModal(detailLender, 'dispatch')}
                          className="gap-1.5 text-xs"
                        >
                          <Truck className="h-3.5 w-3.5" />
                          Schedule Return to Origin
                        </Button>
                      )}
                    </div>
                  </CardContent>
                </Card>
              </div>

              {/* FULL LEGAL CONTRACT PROOF (WITH LENDER NAME & VOLUNTARY CONSENT) */}
              <Card className="border-emerald-200/90 overflow-hidden">
                <div className="flex flex-wrap items-center justify-between gap-3 border-b border-emerald-200/80 bg-emerald-50/70 px-5 py-3.5">
                  <div>
                    <div className="flex items-center gap-2">
                      <FileSignature className="h-4 w-4 text-emerald-700" />
                      <h3 className="text-sm font-bold text-slate-900">
                        Executed Legal Contract Proof — Signed By {detailLender.legal_proof?.signed_by_name || detailLender.lender.name}
                      </h3>
                    </div>
                    <p className="mt-0.5 text-[11px] text-emerald-900">
                      Contract Hash: <span className="font-mono font-bold">{detailLender.legal_proof?.contract_hash}</span> · Accepted on {fmtDateTime(detailLender.legal_proof?.signed_at)}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => copyToClipboard(
                        `${detailLender.legal_proof?.voluntary_declaration || ''}\n\n${detailLender.legal_proof?.personalized_markdown || ''}`,
                        'det-contract',
                        'Signed Legal Contract'
                      )}
                      className="h-8 bg-white text-xs gap-1"
                    >
                      {copiedKey === 'det-contract' ? <Check className="h-3.5 w-3.5 text-emerald-600" /> : <Copy className="h-3.5 w-3.5" />}
                      Copy Proof
                    </Button>
                    <Button
                      size="sm"
                      onClick={() => handlePrintLegalProof(detailLender)}
                      className="h-8 bg-slate-900 hover:bg-slate-800 text-xs gap-1.5"
                    >
                      <Printer className="h-3.5 w-3.5" />
                      Print / Save Legal Proof
                    </Button>
                  </div>
                </div>

                <CardContent className="p-5 space-y-4 bg-white">
                  <div className="rounded-xl border-2 border-emerald-500/40 bg-emerald-50/60 p-4 space-y-1.5">
                    <div className="text-[10px] font-black uppercase tracking-wider text-emerald-800">
                      Voluntary Legal Consent Statement (Free Will &amp; Ownership Confirmation)
                    </div>
                    <p className="text-xs leading-relaxed font-semibold text-slate-900">
                      {detailLender.legal_proof?.voluntary_declaration}
                    </p>
                  </div>

                  <div className="space-y-2.5">
                    {(detailLender.legal_proof?.rendered_sections || []).map((sec, sIdx) => (
                      <div key={sIdx} className="rounded-xl border border-slate-200 bg-slate-50/70 p-3.5">
                        <div className="text-xs font-bold text-slate-900">
                          {sIdx + 1}. {sec.heading}
                        </div>
                        <p className="mt-1 text-xs leading-relaxed text-slate-700 whitespace-pre-line">
                          {sec.body}
                        </p>
                      </div>
                    ))}
                  </div>
                </CardContent>
              </Card>
            </div>
          </div>
        </div>
      )}

      {/* RETURN TO ORIGIN ADDRESS / EDIT ADDRESS MODAL */}
      {returnTarget && (
        <div
          className="fixed inset-0 z-[60] flex items-center justify-center bg-slate-900/60 backdrop-blur-xs p-4"
          onClick={() => { if (!dispatchBusy) setReturnTarget(null); }}
        >
          <div
            className="w-full max-w-lg overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <form onSubmit={handleSubmitOriginOrDispatch}>
              <div className="flex items-center justify-between border-b border-slate-100 bg-slate-50 px-6 py-4">
                <div>
                  <h3 className="text-base font-bold text-slate-900">
                    {returnMode === 'edit_address' ? 'Update Original Pickup / Return Address' : 'Book Return Dispatch to Original Address'}
                  </h3>
                  <p className="text-xs text-slate-500">
                    {returnTarget.lender.name} ({returnTarget.lender.user_code}) · {returnTarget.device.brand} {returnTarget.device.model}
                  </p>
                </div>
                <button
                  type="button"
                  disabled={dispatchBusy}
                  onClick={() => setReturnTarget(null)}
                  className="rounded-lg p-1 text-slate-400 hover:bg-slate-200/70"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>

              <div className="space-y-3 p-6">
                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">Recipient Name *</label>
                    <Input
                      value={returnForm.recipient}
                      onChange={(e) => setReturnForm((p) => ({ ...p, recipient: e.target.value }))}
                      required
                    />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">Contact Phone *</label>
                    <Input
                      value={returnForm.phone}
                      onChange={(e) => setReturnForm((p) => ({ ...p, phone: e.target.value }))}
                      required
                    />
                  </div>
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-600">Full Origin Street Address *</label>
                  <Input
                    value={returnForm.address}
                    onChange={(e) => setReturnForm((p) => ({ ...p, address: e.target.value }))}
                    placeholder="House / Flat No., Building, Street"
                    required
                  />
                </div>

                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">Landmark</label>
                    <Input
                      value={returnForm.landmark}
                      onChange={(e) => setReturnForm((p) => ({ ...p, landmark: e.target.value }))}
                      placeholder="Optional"
                    />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">6-Digit Pincode *</label>
                    <Input
                      value={returnForm.pincode}
                      onChange={(e) => setReturnForm((p) => ({ ...p, pincode: e.target.value }))}
                      placeholder="400001"
                      maxLength={6}
                      required
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">City *</label>
                    <Input
                      value={returnForm.city}
                      onChange={(e) => setReturnForm((p) => ({ ...p, city: e.target.value }))}
                      required
                    />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">State *</label>
                    <Input
                      value={returnForm.state}
                      onChange={(e) => setReturnForm((p) => ({ ...p, state: e.target.value }))}
                      required
                    />
                  </div>
                </div>
              </div>

              <div className="flex items-center justify-end gap-2 border-t border-slate-100 bg-slate-50 px-6 py-4">
                <Button type="button" variant="outline" onClick={() => setReturnTarget(null)} disabled={dispatchBusy}>
                  Cancel
                </Button>
                <Button type="submit" disabled={dispatchBusy}>
                  {dispatchBusy
                    ? 'Processing...'
                    : returnMode === 'edit_address'
                      ? 'Save Origin Address'
                      : 'Book Return Dispatch'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Record Payment Disbursement Modal */}
      {selectedLender && (
        <div
          className="fixed inset-0 z-[60] flex items-center justify-center bg-slate-900/55 backdrop-blur-xs p-4"
          onClick={() => { if (!paying) setSelectedLender(null); }}
        >
          <div
            className="w-full max-w-lg overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <form onSubmit={handleConfirmPayment}>
              <div className="flex items-center justify-between border-b border-slate-100 bg-slate-50/70 px-6 py-4">
                <div className="flex items-center gap-3">
                  <div className="rounded-xl bg-emerald-100 p-2 text-emerald-700">
                    <Banknote className="h-5 w-5" />
                  </div>
                  <div>
                    <h2 className="text-base font-bold text-slate-900">Record Monthly Payout</h2>
                    <p className="text-xs text-slate-500">
                      Month {selectedLender.current_installment_no} of {selectedLender.contract_months} · {selectedLender.lender.name} ({selectedLender.lender.user_code})
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  disabled={paying}
                  onClick={() => setSelectedLender(null)}
                  className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-200/60 hover:text-slate-700"
                  aria-label="Close modal"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>

              <div className="space-y-4 p-6">
                <div className="rounded-xl border border-emerald-200 bg-emerald-50/70 p-4 space-y-2">
                  <div className="flex items-center justify-between text-[11px] font-bold uppercase tracking-wider text-emerald-800">
                    <span>Payee Payout Destination</span>
                    <span>{selectedLender.lender.kyc_status === 'verified' ? 'KYC Verified' : 'KYC Pending'}</span>
                  </div>
                  <div className="flex items-center justify-between gap-2 rounded-lg border border-emerald-200 bg-white px-3 py-2.5">
                    <div className="min-w-0">
                      <div className="truncate font-mono text-sm font-bold text-slate-900">
                        {selectedLender.lender.upi_id || selectedLender.lender.bank_account_no || 'UPI / Bank Not Provided'}
                      </div>
                      <div className="text-xs text-slate-500">
                        {selectedLender.lender.name} · {selectedLender.lender.user_code}
                        {selectedLender.lender.phone ? ` · ${selectedLender.lender.phone}` : ''}
                      </div>
                    </div>
                    {selectedLender.lender.upi_id && (
                      <Button
                        type="button"
                        size="sm"
                        onClick={() => copyToClipboard(selectedLender.lender.upi_id, 'modal-upi', 'UPI ID')}
                        className="h-8 gap-1 bg-emerald-600 hover:bg-emerald-700 text-xs shrink-0"
                      >
                        {copiedKey === 'modal-upi' ? <Check className="h-3.5 w-3.5" /> : <Copy className="h-3.5 w-3.5" />}
                        Copy UPI
                      </Button>
                    )}
                  </div>
                </div>

                <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                  <div>
                    <label className="mb-1.5 block text-[11px] font-bold uppercase tracking-wider text-slate-600">
                      Method
                    </label>
                    <select
                      value={paymentMethod}
                      onChange={(e) => setPaymentMethod(e.target.value)}
                      className="h-10 w-full rounded-lg border border-slate-200 bg-slate-50 px-3 text-sm font-medium focus:border-emerald-500 focus:bg-white focus:outline-none"
                    >
                      <option value="UPI">UPI</option>
                      <option value="IMPS">IMPS</option>
                      <option value="NEFT">NEFT</option>
                      <option value="Bank Transfer">Bank Transfer</option>
                    </select>
                  </div>
                  <div className="sm:col-span-2">
                    <label className="mb-1.5 block text-[11px] font-bold uppercase tracking-wider text-slate-600">
                      UTR / Bank Reference Number
                    </label>
                    <input
                      type="text"
                      value={utrNumber}
                      onChange={(e) => setUtrNumber(e.target.value)}
                      placeholder="e.g. UPI489201948210"
                      className="h-10 w-full rounded-lg border border-slate-200 bg-slate-50 px-3 font-mono text-sm focus:border-emerald-500 focus:bg-white focus:outline-none"
                      required
                    />
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
                    <div className="text-xs font-medium text-slate-500">Disbursement Amount</div>
                    <div className="mt-0.5 text-xl font-black text-emerald-700">
                      {inr(selectedLender.monthly_rent)}
                    </div>
                  </div>
                  <div className="rounded-xl border border-slate-200 bg-slate-50 p-3">
                    <div className="text-xs font-medium text-slate-500">Installment Cycle</div>
                    <div className="mt-0.5 text-lg font-bold text-slate-900">
                      Month {selectedLender.current_installment_no} / {selectedLender.contract_months}
                    </div>
                  </div>
                </div>

                <div>
                  <label className="mb-1.5 block text-[11px] font-bold uppercase tracking-wider text-slate-600">
                    Admin Notes (Optional)
                  </label>
                  <input
                    type="text"
                    value={paymentNotes}
                    onChange={(e) => setPaymentNotes(e.target.value)}
                    placeholder="e.g. Disbursed via ICICI Current Account to UPI"
                    className="h-10 w-full rounded-lg border border-slate-200 bg-slate-50 px-3 text-sm focus:border-emerald-500 focus:bg-white focus:outline-none"
                  />
                </div>

                <div className="flex items-start gap-2 rounded-xl border border-blue-200 bg-blue-50/70 p-3 text-xs text-blue-900">
                  <Sparkles className="mt-0.5 h-4 w-4 shrink-0 text-blue-600" />
                  <span>
                    Confirming saves this payout in the lender ledger, notifies the user, and automatically shifts the next due date forward by 1 month.
                  </span>
                </div>
              </div>

              <div className="flex items-center justify-end gap-2.5 border-t border-slate-100 bg-slate-50/70 px-6 py-4">
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => setSelectedLender(null)}
                  disabled={paying}
                >
                  Cancel
                </Button>
                <Button
                  type="submit"
                  disabled={paying}
                  className="min-w-[140px] bg-emerald-600 hover:bg-emerald-700 font-bold"
                >
                  {paying ? 'Recording…' : 'Confirm Paid ✓'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
