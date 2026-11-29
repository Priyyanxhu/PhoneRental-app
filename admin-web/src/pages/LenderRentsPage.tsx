import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle, Banknote, Calendar, Check, CheckCircle2, ChevronDown,
  ChevronUp, Clock, Coins, Copy, Download, FileCheck2, LayoutGrid,
  List, RefreshCw, Search, ShieldCheck, Smartphone, Sparkles, UserCheck, X,
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { emitLocalSync, onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge, Table, Td, Th } from '@/components/ui/basic';
import {
  EmptyState, PageHeader, ProgressBar, Skeleton, StatCard, StatSkeleton, Tabs,
} from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';
import { cn } from '@/lib/utils';

export interface LenderItem {
  id: string;
  contract_code: string;
  contract_months: number;
  monthly_rent: number;
  start_date: string;
  end_date: string;
  paid_installments: number;
  next_due_date: string;
  current_installment_no: number;
  total_contract_amount: number;
  total_paid_so_far: number;
  remaining_amount: number;
  diff_days: number;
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
    kyc_status: string;
    city: string;
  };
  device: {
    listing_id: string;
    device_code: string;
    brand: string;
    model: string;
    specs: string;
    color: string;
    imei: string;
    photo_url: string;
    condition_grade: string;
    purchase_price: number;
    original_box_verified: boolean;
  };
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

type FilterTab = 'all' | 'due_today' | 'due_soon' | 'upcoming' | 'completed';
type ViewMode = 'cards' | 'table';

const inr = (value: number | string | null | undefined) =>
  '₹' + Number(value || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

const fmtDate = (value?: string | null) => {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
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

  const [selectedLender, setSelectedLender] = useState<LenderItem | null>(null);
  const [paying, setPaying] = useState(false);
  const [utrNumber, setUtrNumber] = useState('');
  const [paymentNotes, setPaymentNotes] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('UPI');

  const loadData = useCallback(async (silent = false) => {
    if (silent) setRefreshing(true);
    else setLoading(true);

    try {
      const res = await api.get('/api/v1/admin/lender-rents');
      setLenders(Array.isArray(res.data?.lenders) ? res.data.lenders : []);
      setStats(res.data?.stats || null);
      setAlerts(Array.isArray(res.data?.alerts) ? res.data.alerts : []);
    } catch (err: any) {
      if (!silent) {
        toast.error('Failed to load lender payouts', err?.response?.data?.error || 'Could not fetch records.');
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [toast]);

  useEffect(() => {
    void loadData(false);
  }, [loadData]);

  usePoll(() => loadData(true), [loadData], { interval: 30000 });

  useEffect(() => {
    const refresh = () => { void loadData(true); };
    const offPay = onSyncEvent(SYNC_EVENTS.paymentUpdated, refresh);
    const offLst = onSyncEvent(SYNC_EVENTS.listingUpdated, refresh);
    const offCtr = onSyncEvent(SYNC_EVENTS.contractUpdated, refresh);
    return () => {
      offPay();
      offLst();
      offCtr();
    };
  }, [loadData]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && selectedLender && !paying) {
        setSelectedLender(null);
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [selectedLender, paying]);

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

  const filteredLenders = useMemo(() => {
    const q = searchQuery.toLowerCase().trim();
    return lenders.filter((item) => {
      if (filterTab === 'due_today' && !item.is_due_today && !item.is_overdue) return false;
      if (filterTab === 'due_soon' && !item.is_due_soon) return false;
      if (filterTab === 'upcoming' && (item.is_due_today || item.is_overdue || item.is_completed)) return false;
      if (filterTab === 'completed' && !item.is_completed) return false;

      if (!q) return true;
      return (
        item.lender.name?.toLowerCase().includes(q) ||
        item.lender.email?.toLowerCase().includes(q) ||
        item.lender.phone?.toLowerCase().includes(q) ||
        item.lender.upi_id?.toLowerCase().includes(q) ||
        item.lender.user_code?.toLowerCase().includes(q) ||
        item.device.brand?.toLowerCase().includes(q) ||
        item.device.model?.toLowerCase().includes(q) ||
        item.device.imei?.toLowerCase().includes(q) ||
        item.contract_code?.toLowerCase().includes(q)
      );
    });
  }, [lenders, searchQuery, filterTab]);

  const upcomingCount = useMemo(
    () => lenders.filter((l) => !l.is_due_today && !l.is_overdue && !l.is_completed).length,
    [lenders]
  );

  function exportScheduleCsv() {
    const header = [
      'Contract Code', 'Device Tag', 'Brand', 'Model', 'IMEI', 'Lender Name', 'User Code',
      'Phone', 'Email', 'UPI ID', 'Monthly Rent (INR)', 'Term (Months)', 'Paid Months',
      'Paid Amount (INR)', 'Remaining (INR)', 'Next Due Date', 'Status',
    ];
    const rows = filteredLenders.map((l) => [
      l.contract_code,
      l.device.device_code,
      l.device.brand,
      l.device.model,
      l.device.imei,
      l.lender.name,
      l.lender.user_code,
      l.lender.phone,
      l.lender.email,
      l.lender.upi_id || l.lender.bank_account_no || '',
      l.monthly_rent,
      l.contract_months,
      l.paid_installments,
      l.total_paid_so_far,
      l.remaining_amount,
      l.is_completed ? 'Settled' : l.next_due_date,
      urgencyMeta(l).label,
    ]);
    const csv = [header.map(csvEscape).join(','), ...rows.map((r) => r.map(csvEscape).join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent_lender_payouts_${new Date().toISOString().slice(0, 10)}.csv`;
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
        <StatSkeleton count={4} />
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
        eyebrow="Acquisition & Payouts"
        title="Phone Lenders & Monthly Payouts"
        description="Structured payout tracker for smartphone owners. Review verified UPI accounts, monitor due dates, and record monthly rent disbursements."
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
          {stats && stats.overdue_count > 0 ? (
            <Badge variant="danger" className="gap-1 font-semibold">
              <AlertCircle className="h-3 w-3" />
              {stats.overdue_count} Payout{stats.overdue_count === 1 ? '' : 's'} Due Now
            </Badge>
          ) : (
            <Badge variant="success" className="gap-1 font-semibold">
              <CheckCircle2 className="h-3 w-3" />
              All Payouts On Schedule
            </Badge>
          )}
          <span className="rounded-full border border-slate-200 bg-white px-2.5 py-0.5 font-medium text-slate-600">
            Total Disbursed: <strong className="text-slate-900">{inr(stats?.total_paid_all_time ?? 0)}</strong>
          </span>
        </div>
      </PageHeader>

      {/* Compact Attention Banner (when critical or upcoming alerts exist) */}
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
                    {alert.type === 'danger' ? 'Due Now' : 'Upcoming'}
                  </Badge>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* 4 Structured KPI Stat Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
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
          hint="Upcoming rental cycle"
          onClick={() => setFilterTab('due_soon')}
        />
        <StatCard
          label="Active Phone Lenders"
          value={stats?.active_lenders ?? 0}
          icon={Smartphone}
          tone="blue"
          hint={`${stats?.completed_count ?? 0} schedules completed`}
          onClick={() => setFilterTab('all')}
        />
        <StatCard
          label="Monthly Payout Liability"
          value={inr(stats?.total_monthly_liability ?? 0)}
          icon={Banknote}
          tone="emerald"
          hint={`Paid to date: ${inr(stats?.total_paid_all_time ?? 0)}`}
        />
      </div>

      {/* Unified Filter & View Bar */}
      <Card>
        <CardContent className="p-4 space-y-3">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-3">
            <div className="relative flex-1 max-w-xl">
              <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search lender name, email, phone, UPI ID, model, IMEI, or contract..."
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
                Detailed Cards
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
                Table View
              </button>
            </div>
          </div>

          <Tabs<FilterTab>
            value={filterTab}
            onChange={setFilterTab}
            tabs={[
              { id: 'all', label: 'All Lenders', count: lenders.length },
              { id: 'due_today', label: 'Action Needed', count: stats?.overdue_count ?? 0 },
              { id: 'due_soon', label: 'Due Soon', count: stats?.due_soon_count ?? 0 },
              { id: 'upcoming', label: 'On Schedule', count: upcomingCount },
              { id: 'completed', label: 'Settled', count: stats?.completed_count ?? 0 },
            ]}
          />
        </CardContent>
      </Card>

      {/* Main Content Area */}
      {filteredLenders.length === 0 ? (
        <Card>
          <EmptyState
            icon={Coins}
            title={lenders.length === 0 ? 'No active phone lender commitments yet' : 'No lenders match this filter'}
            message={
              lenders.length === 0
                ? 'Customer-submitted smartphones approved in Device Verification appear here automatically with their monthly payout schedules.'
                : 'Try clearing the search query or switching to All Lenders.'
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
        /* Structured Compact Table View */
        <Card>
          <CardContent className="p-0 overflow-x-auto">
            <Table>
              <thead>
                <tr>
                  <Th>Device &amp; Contract</Th>
                  <Th>Lender &amp; Payout VPA</Th>
                  <Th>Progress</Th>
                  <Th>Next Due</Th>
                  <Th>Monthly Rent</Th>
                  <Th>Status</Th>
                  <Th className="text-right">Action</Th>
                </tr>
              </thead>
              <tbody>
                {filteredLenders.map((item) => {
                  const meta = urgencyMeta(item);
                  const photo = resolveUrl(item.device.photo_url);
                  const pct = item.contract_months ? Math.round((item.paid_installments / item.contract_months) * 100) : 0;
                  return (
                    <tr key={item.id} className="hover:bg-slate-50/70 transition-colors">
                      <Td>
                        <div className="flex items-center gap-3">
                          <div className="h-10 w-10 rounded-lg border border-slate-200 bg-slate-100 shrink-0 overflow-hidden flex items-center justify-center">
                            {photo ? (
                              <img src={photo} alt={item.device.model} className="h-full w-full object-cover" />
                            ) : (
                              <Smartphone className="h-4 w-4 text-slate-400" />
                            )}
                          </div>
                          <div className="min-w-0">
                            <div className="font-semibold text-slate-900 truncate">
                              {item.device.brand} {item.device.model}
                            </div>
                            <div className="text-[11px] text-slate-500 font-mono">
                              {item.contract_code} · IMEI {item.device.imei}
                            </div>
                          </div>
                        </div>
                      </Td>
                      <Td>
                        <div className="font-semibold text-slate-900 text-xs">{item.lender.name}</div>
                        <div className="flex items-center gap-1.5 text-[11px] font-mono text-slate-600 mt-0.5">
                          <span>{item.lender.upi_id || item.lender.bank_account_no || 'No UPI'}</span>
                          {item.lender.upi_id && (
                            <button
                              type="button"
                              onClick={() => copyToClipboard(item.lender.upi_id, `tbl-upi-${item.id}`, 'UPI ID')}
                              className="text-slate-400 hover:text-emerald-600"
                              title="Copy UPI"
                            >
                              {copiedKey === `tbl-upi-${item.id}` ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                            </button>
                          )}
                        </div>
                      </Td>
                      <Td>
                        <div className="w-32 space-y-1">
                          <div className="flex justify-between text-[11px] font-medium text-slate-600">
                            <span>{item.paid_installments}/{item.contract_months} mo</span>
                            <span>{pct}%</span>
                          </div>
                          <ProgressBar
                            value={pct}
                            tone={item.is_completed ? 'blue' : (item.is_due_today || item.is_overdue) ? 'rose' : 'emerald'}
                          />
                        </div>
                      </Td>
                      <Td className="text-xs font-medium text-slate-800 whitespace-nowrap">
                        {item.is_completed ? 'Settled' : fmtDate(item.next_due_date)}
                      </Td>
                      <Td className="font-bold text-slate-900 whitespace-nowrap">
                        {inr(item.monthly_rent)}/mo
                      </Td>
                      <Td>
                        <Badge variant={meta.variant}>{meta.label}</Badge>
                      </Td>
                      <Td className="text-right">
                        {item.is_completed ? (
                          <span className="text-xs font-medium text-slate-400">Completed</span>
                        ) : (
                          <Button
                            size="sm"
                            variant={item.is_overdue || item.is_due_today ? 'destructive' : 'default'}
                            onClick={() => openPayModal(item)}
                            className="gap-1 text-xs"
                          >
                            <Banknote className="h-3.5 w-3.5" />
                            Pay M{item.current_installment_no}
                          </Button>
                        )}
                      </Td>
                    </tr>
                  );
                })}
              </tbody>
            </Table>
          </CardContent>
        </Card>
      ) : (
        /* Structured 3-Zone Card View */
        <div className="space-y-4">
          {filteredLenders.map((item) => {
            const isHistoryOpen = expandedHistoryIds.has(item.id);
            const isCritical = item.is_due_today || item.is_overdue;
            const meta = urgencyMeta(item);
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
                {/* Card Top Strip */}
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-3 border-b border-slate-100 bg-slate-50/70 px-5 py-3.5">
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
                          {item.device.brand} {item.device.model}
                        </h3>
                        <span className="text-xs text-slate-500">({item.device.specs})</span>
                        {item.device.original_box_verified && (
                          <span className="inline-flex items-center gap-1 rounded-full border border-emerald-200 bg-emerald-50 px-2 py-0.5 text-[10px] font-semibold text-emerald-700">
                            <ShieldCheck className="h-3 w-3" /> Box Verified
                          </span>
                        )}
                      </div>
                      <div className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-1 text-[11px] text-slate-500">
                        <span className="inline-flex items-center gap-1 font-mono">
                          <span className="font-sans font-medium text-slate-400">IMEI</span>
                          <span className="font-semibold text-slate-700">{item.device.imei}</span>
                          <button
                            type="button"
                            onClick={() => copyToClipboard(item.device.imei, `imei-${item.id}`, 'IMEI')}
                            className="text-slate-400 hover:text-emerald-600"
                            title="Copy IMEI"
                          >
                            {copiedKey === `imei-${item.id}` ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                          </button>
                        </span>
                        <span className="text-slate-300">•</span>
                        <span>Tag <span className="font-mono font-semibold text-slate-700">{item.device.device_code}</span></span>
                        <span className="text-slate-300">•</span>
                        <span>Contract <span className="font-mono font-semibold text-slate-700">{item.contract_code}</span></span>
                      </div>
                    </div>
                  </div>

                  <div className="flex items-center gap-2.5 shrink-0 self-start md:self-center">
                    <Badge variant={meta.variant} className="px-2.5 py-1 text-xs font-semibold">
                      {meta.label}
                    </Badge>
                    <div className="text-right">
                      <div className="text-sm font-bold text-slate-900">{inr(item.monthly_rent)}/mo</div>
                    </div>
                  </div>
                </div>

                {/* Structured 3-Column Body */}
                <div className="grid grid-cols-1 md:grid-cols-3 divide-y md:divide-y-0 md:divide-x divide-slate-100 bg-white">
                  {/* Zone 1: Lender & Payout Account */}
                  <div className="p-5 space-y-3">
                    <div className="flex items-center justify-between">
                      <span className="inline-flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-slate-400">
                        <UserCheck className="h-3.5 w-3.5 text-blue-600" />
                        Lender &amp; Payout VPA
                      </span>
                      <Badge variant={item.lender.kyc_status === 'verified' ? 'success' : 'warning'}>
                        {item.lender.kyc_status === 'verified' ? 'KYC Verified' : 'KYC Pending'}
                      </Badge>
                    </div>

                    <dl className="space-y-1.5 text-xs">
                      <div className="flex items-center justify-between gap-2">
                        <dt className="text-slate-500">Name</dt>
                        <dd className="font-semibold text-slate-900 text-right truncate">{item.lender.name}</dd>
                      </div>
                      <div className="flex items-center justify-between gap-2">
                        <dt className="text-slate-500">User ID</dt>
                        <dd className="inline-flex items-center gap-1 font-mono font-semibold text-slate-700">
                          {item.lender.user_code}
                          <button
                            type="button"
                            onClick={() => copyToClipboard(item.lender.user_code, `uid-${item.id}`, 'User ID')}
                            className="text-slate-400 hover:text-emerald-600"
                          >
                            {copiedKey === `uid-${item.id}` ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                          </button>
                        </dd>
                      </div>
                      <div className="flex items-center justify-between gap-2">
                        <dt className="text-slate-500">Phone</dt>
                        <dd className="font-medium text-slate-800">{item.lender.phone || '—'}</dd>
                      </div>
                      <div className="flex items-center justify-between gap-2">
                        <dt className="text-slate-500">Email</dt>
                        <dd className="inline-flex items-center gap-1 font-medium text-slate-800 min-w-0">
                          <span className="truncate">{item.lender.email || '—'}</span>
                          {item.lender.email && (
                            <button
                              type="button"
                              onClick={() => copyToClipboard(item.lender.email, `mail-${item.id}`, 'Email')}
                              className="text-slate-400 hover:text-emerald-600 shrink-0"
                            >
                              {copiedKey === `mail-${item.id}` ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                            </button>
                          )}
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

                  {/* Zone 2: Commitment Schedule */}
                  <div className="p-5 flex flex-col justify-between space-y-3">
                    <div className="space-y-3">
                      <div className="inline-flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-slate-400">
                        <Calendar className="h-3.5 w-3.5 text-violet-600" />
                        {item.contract_months}-Month Schedule
                      </div>

                      <dl className="space-y-2 text-xs">
                        <div className="flex items-center justify-between gap-2">
                          <dt className="text-slate-500">Submitted On</dt>
                          <dd className="font-semibold text-slate-900">{fmtDate(item.start_date)}</dd>
                        </div>
                        <div className="flex items-center justify-between gap-2">
                          <dt className="text-slate-500">Tenure Window</dt>
                          <dd className="font-medium text-slate-700">
                            {fmtDate(item.start_date)} → {fmtDate(item.end_date)}
                          </dd>
                        </div>
                        <div className="flex items-center justify-between gap-2">
                          <dt className="text-slate-500">Monthly Payout</dt>
                          <dd className="font-bold text-slate-900">{inr(item.monthly_rent)} / mo</dd>
                        </div>
                        <div className="flex items-center justify-between gap-2">
                          <dt className="text-slate-500">Total Commitment</dt>
                          <dd className="font-semibold text-slate-700">{inr(item.total_contract_amount)}</dd>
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
                          <div className="text-[10px] font-medium opacity-75">Amount Due</div>
                          <div className="text-sm font-extrabold">{inr(item.monthly_rent)}</div>
                        </div>
                      )}
                    </div>
                  </div>

                  {/* Zone 3: Installment Tracker & Pay CTA */}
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

                    {item.is_completed ? (
                      <div className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2.5 text-center text-xs font-semibold text-slate-600">
                        All {item.contract_months} Monthly Payouts Settled
                      </div>
                    ) : (
                      <Button
                        type="button"
                        onClick={() => openPayModal(item)}
                        variant={isCritical ? 'destructive' : 'default'}
                        className="w-full h-10 gap-2 text-xs font-bold shadow-xs"
                      >
                        <Banknote className="h-4 w-4" />
                        Mark Month {item.current_installment_no} Paid ({inr(item.monthly_rent)})
                      </Button>
                    )}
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

      {/* Record Payment Disbursement Modal */}
      {selectedLender && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/55 backdrop-blur-xs p-4"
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
                      Month {selectedLender.current_installment_no} of {selectedLender.contract_months} · {selectedLender.lender.name}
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
                        {selectedLender.lender.name}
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
