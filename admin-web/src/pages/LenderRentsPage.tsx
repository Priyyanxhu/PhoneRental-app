import { useEffect, useMemo, useState } from 'react';
import {
  Coins, CheckCircle2, Clock, AlertTriangle, ShieldCheck,
  Search, RefreshCw, Copy, Check,
  Calendar, Smartphone, Sparkles,
  Banknote, UserCheck, ChevronDown, ChevronUp,
  FileCheck2, AlertCircle
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { emitLocalSync, onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/basic';
import { useToast } from '@/components/ui/Toast';

function resolveUrl(url?: string | null) {
  if (!url) return null;
  if (/^(https?:\/\/|data:image\/)/i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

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

export function LenderRentsPage() {
  const toast = useToast();
  const [lenders, setLenders] = useState<LenderItem[]>([]);
  const [stats, setStats] = useState<LenderRentStats | null>(null);
  const [alerts, setAlerts] = useState<PaymentAlert[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  // Filters
  const [searchQuery, setSearchQuery] = useState('');
  const [filterTab, setFilterTab] = useState<'all' | 'due_today' | 'due_soon' | 'upcoming' | 'completed'>('all');

  // Copy state helper
  const [copiedKey, setCopiedKey] = useState<string | null>(null);

  // History Expanded Accordion
  const [expandedHistoryIds, setExpandedHistoryIds] = useState<Set<string>>(new Set());

  // Payment Modal State
  const [selectedLender, setSelectedLender] = useState<LenderItem | null>(null);
  const [paying, setPaying] = useState(false);
  const [utrNumber, setUtrNumber] = useState('');
  const [paymentNotes, setPaymentNotes] = useState('');
  const [paymentMethod, setPaymentMethod] = useState('UPI');

  async function loadData(silent = false) {
    if (silent) setRefreshing(true);
    else setLoading(true);

    try {
      const res = await api.get('/api/v1/admin/lender-rents');
      setLenders(res.data.lenders || []);
      setStats(res.data.stats || null);
      setAlerts(res.data.alerts || []);
    } catch (err: any) {
      toast.error('Failed to load lender rents', err?.response?.data?.error || 'Could not fetch records.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }

  useEffect(() => { loadData(); }, []);
  usePoll(() => loadData(true), [], { interval: 30000 });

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
  }, []);

  function copyToClipboard(text: string, key: string, label: string) {
    navigator.clipboard.writeText(text);
    setCopiedKey(key);
    toast.success('Copied', `${label} copied to clipboard.`);
    setTimeout(() => setCopiedKey(null), 2000);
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
        'Payment Recorded Successfully!',
        res.data.message || 'Next rent due date has been updated automatically.'
      );

      setSelectedLender(null);
      emitLocalSync(SYNC_EVENTS.dashboardInvalidated, { entity: 'lender_rent_payout' });
      loadData(true);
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
        item.lender.name.toLowerCase().includes(q) ||
        item.lender.email.toLowerCase().includes(q) ||
        item.lender.phone.toLowerCase().includes(q) ||
        item.lender.upi_id.toLowerCase().includes(q) ||
        item.lender.user_code.toLowerCase().includes(q) ||
        item.device.brand.toLowerCase().includes(q) ||
        item.device.model.toLowerCase().includes(q) ||
        item.device.imei.toLowerCase().includes(q) ||
        item.contract_code.toLowerCase().includes(q)
      );
    });
  }, [lenders, searchQuery, filterTab]);

  return (
    <div className="space-y-6">
      {/* Page Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-bold tracking-tight text-slate-900">Lender Rent Payouts & Dues</h1>
            {stats && stats.overdue_count > 0 ? (
              <Badge variant="danger" className="animate-pulse">
                {stats.overdue_count} Dues Critical
              </Badge>
            ) : (
              <Badge variant="success">All Payouts Current</Badge>
            )}
          </div>
          <p className="text-sm text-slate-500 mt-1">
            Dedicated portal for users who lent their smartphones on 5-Month Commitment contracts. Track monthly rent schedules, UPI IDs, and record disbursements.
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <Button
            variant="outline"
            size="sm"
            onClick={() => loadData(true)}
            disabled={refreshing}
            className="flex items-center gap-1.5 text-xs text-slate-600"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${refreshing ? 'animate-spin' : ''}`} />
            Refresh
          </Button>
        </div>
      </div>

      {/* Critical Payment Alerts Banner */}
      {alerts.length > 0 && (
        <div className="space-y-2.5">
          {alerts.map((alert, idx) => (
            <div
              key={idx}
              className={`p-4 rounded-xl border flex items-start gap-3 transition-all ${
                alert.type === 'danger'
                  ? 'bg-rose-50 border-rose-200 text-rose-900 shadow-xs'
                  : 'bg-amber-50 border-amber-200 text-amber-900'
              }`}
            >
              <div className={`p-2 rounded-lg shrink-0 ${alert.type === 'danger' ? 'bg-rose-100 text-rose-700' : 'bg-amber-100 text-amber-700'}`}>
                {alert.type === 'danger' ? <AlertCircle className="w-5 h-5 animate-bounce" /> : <AlertTriangle className="w-5 h-5" />}
              </div>
              <div className="flex-1">
                <div className="font-bold text-sm flex items-center gap-2">
                  <span>{alert.title}</span>
                  {alert.type === 'danger' && (
                    <span className="text-[10px] uppercase tracking-wider font-extrabold bg-rose-600 text-white px-2 py-0.5 rounded-full">
                      Immediate Action Required
                    </span>
                  )}
                  {alert.type === 'warning' && (
                    <span className="text-[10px] uppercase tracking-wider font-bold bg-amber-600 text-white px-2 py-0.5 rounded-full">
                      Date Aa Rahi Hai
                    </span>
                  )}
                </div>
                <div className="text-xs mt-1 leading-relaxed opacity-90">{alert.message}</div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        {/* Due Today / Overdue */}
        <Card className={`border shadow-sm transition-all ${
          stats && stats.overdue_count > 0 ? 'border-rose-300 bg-rose-50/30 ring-1 ring-rose-500/20' : 'border-slate-200/80'
        }`}>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs font-semibold text-slate-500">Due Today / Overdue</div>
              <div className={`text-2xl font-black mt-0.5 ${stats && stats.overdue_count > 0 ? 'text-rose-600' : 'text-slate-800'}`}>
                {stats?.overdue_count ?? 0}
              </div>
              <div className="text-[11px] text-slate-400 mt-0.5">
                {stats && stats.overdue_count > 0 ? 'Highlights sidebar in RED' : 'Zero overdue payments'}
              </div>
            </div>
            <div className={`p-2.5 rounded-xl ${stats && stats.overdue_count > 0 ? 'bg-rose-100 text-rose-600' : 'bg-slate-100 text-slate-500'}`}>
              <AlertCircle className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        {/* Due Soon (Next 3-5 Days) */}
        <Card className="border-slate-200/80 shadow-sm">
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs font-semibold text-slate-500">Due Soon (Next 5 Days)</div>
              <div className="text-2xl font-black text-amber-600 mt-0.5">
                {stats?.due_soon_count ?? 0}
              </div>
              <div className="text-[11px] text-slate-400 mt-0.5">Notification reminder sent</div>
            </div>
            <div className="p-2.5 bg-amber-50 text-amber-600 rounded-xl">
              <Clock className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        {/* Active Lent Phones */}
        <Card className="border-slate-200/80 shadow-sm">
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs font-semibold text-slate-500">Active Lent Phones</div>
              <div className="text-2xl font-black text-blue-600 mt-0.5">
                {stats?.active_lenders ?? 0}
              </div>
              <div className="text-[11px] text-slate-400 mt-0.5">5-month contract programs</div>
            </div>
            <div className="p-2.5 bg-blue-50 text-blue-600 rounded-xl">
              <Smartphone className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        {/* Total Monthly Rent Liability */}
        <Card className="border-slate-200/80 shadow-sm">
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs font-semibold text-slate-500">Monthly Rent Payouts</div>
              <div className="text-2xl font-black text-emerald-600 mt-0.5">
                ₹{(stats?.total_monthly_liability ?? 0).toLocaleString('en-IN')}
              </div>
              <div className="text-[11px] text-slate-400 mt-0.5">Total due across all lenders</div>
            </div>
            <div className="p-2.5 bg-emerald-50 text-emerald-600 rounded-xl">
              <Banknote className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Filter and Search Bar */}
      <Card className="border-slate-200/80 shadow-sm">
        <div className="p-4 space-y-3">
          <div className="flex flex-col md:flex-row items-center gap-3">
            {/* Search Input */}
            <div className="relative flex-1 w-full">
              <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search by Lender Name, Gmail, Phone, UPI ID, Device Model, IMEI, or User ID..."
                className="w-full pl-9 pr-4 py-2.5 text-sm bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500/20 focus:border-blue-500 transition-colors"
              />
            </div>
          </div>

          {/* Quick Filter Tabs */}
          <div className="flex items-center gap-2 overflow-x-auto pt-1 text-xs">
            {[
              { id: 'all', label: 'All Lenders', count: lenders.length },
              { id: 'due_today', label: '🚨 Action Needed (Due Today / Overdue)', count: stats?.overdue_count ?? 0, danger: (stats?.overdue_count ?? 0) > 0 },
              { id: 'due_soon', label: '⏰ Due Soon (Next 5 Days)', count: stats?.due_soon_count ?? 0 },
              { id: 'upcoming', label: '🟢 Current / Upcoming', count: lenders.filter(l => !l.is_due_today && !l.is_overdue && !l.is_completed).length },
              { id: 'completed', label: '🏆 Contract Completed', count: stats?.completed_count ?? 0 },
            ].map((tab) => {
              const isSelected = filterTab === tab.id;
              return (
                <button
                  key={tab.id}
                  onClick={() => setFilterTab(tab.id as any)}
                  className={`px-3.5 py-1.5 rounded-full font-semibold transition-all whitespace-nowrap flex items-center gap-2 ${
                    isSelected
                      ? tab.danger
                        ? 'bg-rose-600 text-white shadow-sm ring-2 ring-rose-400/50'
                        : 'bg-blue-600 text-white shadow-sm'
                      : tab.danger
                      ? 'bg-rose-50 text-rose-700 hover:bg-rose-100 border border-rose-200'
                      : 'bg-slate-100 text-slate-600 hover:bg-slate-200/80'
                  }`}
                >
                  <span>{tab.label}</span>
                  <span className={`text-[10px] px-1.5 py-0.2 rounded-full font-bold ${
                    isSelected
                      ? 'bg-white/20 text-white'
                      : tab.danger
                      ? 'bg-rose-200 text-rose-800'
                      : 'bg-slate-200 text-slate-700'
                  }`}>
                    {tab.count}
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      </Card>

      {/* Lender Rents Grid */}
      {loading ? (
        <Card className="p-12 text-center border-slate-200">
          <RefreshCw className="w-8 h-8 text-blue-500 animate-spin mx-auto mb-3" />
          <p className="text-sm text-slate-500 font-medium">Loading lender contracts and rental payment schedules...</p>
        </Card>
      ) : filteredLenders.length === 0 ? (
        <Card className="p-12 text-center border-slate-200">
          <Coins className="w-10 h-10 text-slate-400 mx-auto mb-3" />
          <h3 className="text-base font-semibold text-slate-800">
            {lenders.length === 0 ? 'No active phone lender commitments yet' : 'No lenders match this filter'}
          </h3>
          <p className="text-sm text-slate-500 mt-1 max-w-md mx-auto">
            {lenders.length === 0
              ? 'Customer-submitted smartphones approved in Device Verification appear here with live monthly rent schedules.'
              : 'Try switching filter tabs or clearing your search term.'}
          </p>
        </Card>
      ) : (
        <div className="space-y-4">
          {filteredLenders.map((item) => {
            const isHistoryOpen = expandedHistoryIds.has(item.id);
            const isCritical = item.is_due_today || item.is_overdue;
            const devicePhoto = resolveUrl(item.device.photo_url);

            return (
              <Card
                key={item.id}
                className={`border transition-all overflow-hidden ${
                  isCritical
                    ? 'border-rose-400 bg-rose-50/20 shadow-md ring-1 ring-rose-400/30'
                    : item.is_due_soon
                    ? 'border-amber-300 bg-amber-50/15'
                    : item.is_completed
                    ? 'border-slate-200 bg-slate-50/60 opacity-90'
                    : 'border-slate-200/90 shadow-xs'
                }`}
              >
                <div className="p-5 space-y-4">
                  {/* Top Bar: Device & Urgency Status */}
                  <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-3 pb-3 border-b border-slate-100">
                    <div className="flex items-center gap-3">
                      <div className="w-14 h-14 rounded-xl border border-slate-200 shadow-xs bg-slate-100 shrink-0 overflow-hidden flex items-center justify-center">
                        {devicePhoto ? (
                          <img
                            src={devicePhoto}
                            alt={item.device.model}
                            className="w-full h-full object-cover"
                          />
                        ) : (
                          <Smartphone className="w-6 h-6 text-slate-400" />
                        )}
                      </div>
                      <div>
                        <div className="flex items-center gap-2 flex-wrap">
                          <span className="font-bold text-slate-900 text-base">
                            {item.device.brand} {item.device.model}
                          </span>
                          <span className="text-xs text-slate-500 font-medium">({item.device.specs})</span>
                          {item.device.original_box_verified && (
                            <span className="text-[10px] font-bold bg-emerald-50 text-emerald-700 px-2 py-0.5 rounded-full border border-emerald-200 flex items-center gap-1">
                              <ShieldCheck className="w-3 h-3" /> Box Verified
                            </span>
                          )}
                        </div>

                        <div className="flex items-center gap-3 text-xs text-slate-500 mt-1 flex-wrap">
                          <span className="flex items-center gap-1">
                            <span className="font-semibold text-slate-700">IMEI:</span>
                            <span className="font-mono">{item.device.imei}</span>
                            <button
                              onClick={() => copyToClipboard(item.device.imei, `imei-${item.id}`, 'IMEI')}
                              className="text-slate-400 hover:text-blue-600 p-0.5"
                              title="Copy IMEI"
                            >
                              {copiedKey === `imei-${item.id}` ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                            </button>
                          </span>

                          <span>•</span>
                          <span>Tag: <span className="font-mono font-semibold text-slate-700">{item.device.device_code}</span></span>
                          <span>•</span>
                          <span>Contract: <span className="font-mono font-semibold text-slate-700">{item.contract_code}</span></span>
                        </div>
                      </div>
                    </div>

                    {/* Status Badge: Saaf Saaf Dikhata Hai Iss Month Ka Rent Baki Hai Ki Nahi */}
                    <div className="flex items-center gap-2 self-start md:self-auto flex-wrap">
                      {item.is_due_today && (
                        <div className="px-3.5 py-1.5 bg-rose-600 text-white text-xs font-black rounded-lg shadow-sm animate-pulse flex items-center gap-1.5">
                          <AlertCircle className="w-4 h-4" />
                          <span>ISS MONTH KA RENT: BAKI HAI (DUE TODAY ₹{item.monthly_rent.toLocaleString('en-IN')})</span>
                        </div>
                      )}

                      {item.is_overdue && (
                        <div className="px-3.5 py-1.5 bg-rose-600 text-white text-xs font-black rounded-lg shadow-sm flex items-center gap-1.5 animate-pulse">
                          <AlertCircle className="w-4 h-4" />
                          <span>ISS MONTH KA RENT: BAKI HAI ({Math.abs(item.diff_days)} Days Overdue)</span>
                        </div>
                      )}

                      {item.is_due_soon && (
                        <div className="px-3.5 py-1.5 bg-amber-500 text-white text-xs font-bold rounded-lg shadow-sm flex items-center gap-1.5">
                          <Clock className="w-4 h-4" />
                          <span>ISS MONTH KA RENT: DATE AA RAHI HAI (Due in {item.diff_days} Days)</span>
                        </div>
                      )}

                      {!isCritical && !item.is_due_soon && !item.is_completed && (
                        <div className="px-3.5 py-1.5 bg-emerald-600 text-white text-xs font-bold rounded-lg shadow-sm flex items-center gap-1.5">
                          <CheckCircle2 className="w-4 h-4" />
                          <span>ISS MONTH KA RENT: CHUKTA (Cycle Paid ✓)</span>
                        </div>
                      )}

                      {item.is_completed && (
                        <div className="px-3.5 py-1.5 bg-purple-700 text-white text-xs font-bold rounded-lg shadow-sm flex items-center gap-1.5">
                          <Sparkles className="w-4 h-4" />
                          <span>ALL {item.contract_months} MONTHS SETTLED (Contract Complete ✓)</span>
                        </div>
                      )}
                    </div>
                  </div>

                  {/* 3-Column Info Grid */}
                  <div className="grid grid-cols-1 md:grid-cols-3 gap-4 pt-1">
                    {/* Column 1: Lender Identity & Bank Details */}
                    <div className="p-3.5 rounded-xl bg-white border border-slate-200/80 space-y-2">
                      <div className="text-xs font-bold text-slate-400 uppercase tracking-wider flex items-center gap-1">
                        <UserCheck className="w-3.5 h-3.5 text-blue-600" />
                        Lender Information
                      </div>

                      <div className="space-y-1.5 text-xs">
                        <div className="flex items-center justify-between">
                          <span className="text-slate-500">Name:</span>
                          <span className="font-bold text-slate-900 text-sm">{item.lender.name}</span>
                        </div>

                        <div className="flex items-center justify-between">
                          <span className="text-slate-500">User ID:</span>
                          <span className="font-mono font-bold text-slate-700 flex items-center gap-1">
                            {item.lender.user_code}
                            <button
                              onClick={() => copyToClipboard(item.lender.user_code, `uid-${item.id}`, 'User ID')}
                              className="text-slate-400 hover:text-blue-600"
                            >
                              {copiedKey === `uid-${item.id}` ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                            </button>
                          </span>
                        </div>

                        <div className="flex items-center justify-between">
                          <span className="text-slate-500">Gmail:</span>
                          <span className="font-semibold text-slate-800 flex items-center gap-1">
                            {item.lender.email}
                            <button
                              onClick={() => copyToClipboard(item.lender.email, `mail-${item.id}`, 'Gmail')}
                              className="text-slate-400 hover:text-blue-600"
                            >
                              {copiedKey === `mail-${item.id}` ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                            </button>
                          </span>
                        </div>

                        <div className="flex items-center justify-between">
                          <span className="text-slate-500">Phone:</span>
                          <span className="font-semibold text-slate-800">{item.lender.phone}</span>
                        </div>

                        {/* Highlighted UPI ID Box */}
                        <div className="mt-2 p-2 bg-emerald-50/70 border border-emerald-200 rounded-lg flex items-center justify-between gap-2">
                          <div className="min-w-0">
                            <div className="text-[10px] font-bold text-emerald-800 uppercase">Payout UPI VPA ID</div>
                            <div className="font-mono font-bold text-emerald-950 text-xs truncate">
                              {item.lender.upi_id || item.lender.bank_account_no || 'Not provided'}
                            </div>
                          </div>
                          {item.lender.upi_id && (
                            <button
                              onClick={() => copyToClipboard(item.lender.upi_id, `upi-${item.id}`, 'UPI ID')}
                              className="px-2 py-1 bg-emerald-600 hover:bg-emerald-700 text-white rounded text-[10px] font-bold flex items-center gap-1 transition-colors shrink-0"
                            >
                              {copiedKey === `upi-${item.id}` ? <Check className="w-3 h-3" /> : <Copy className="w-3 h-3" />}
                              <span>Copy UPI</span>
                            </button>
                          )}
                        </div>
                      </div>
                    </div>

                    {/* Column 2: Contract Schedule & Payment Period */}
                    <div className="p-3.5 rounded-xl bg-white border border-slate-200/80 space-y-2">
                      <div className="text-xs font-bold text-slate-400 uppercase tracking-wider flex items-center gap-1">
                        <Calendar className="w-3.5 h-3.5 text-purple-600" />
                        {item.contract_months}-Month Contract Schedule
                      </div>

                      <div className="space-y-2 text-xs">
                        <div className="flex items-center justify-between p-1.5 bg-slate-50 rounded-lg">
                          <span className="text-slate-600 font-medium">📅 Phone Rent Pe Diya:</span>
                          <span className="font-bold text-slate-900 bg-white px-2 py-0.5 rounded border border-slate-200">
                            {item.start_date}
                          </span>
                        </div>

                        <div className="flex items-center justify-between">
                          <span className="text-slate-500">Contract Tenure:</span>
                          <span className="font-bold text-slate-900">{item.contract_months} Months Lock-in</span>
                        </div>

                        <div className="flex items-center justify-between">
                          <span className="text-slate-500">Payment Period:</span>
                          <span className="font-semibold text-slate-800">
                            {item.start_date} → {item.end_date}
                          </span>
                        </div>

                        <div className="flex items-center justify-between">
                          <span className="text-slate-500">Monthly Rent:</span>
                          <span className="font-extrabold text-slate-900 text-sm">
                            ₹{item.monthly_rent.toLocaleString('en-IN')} <span className="text-xs font-normal text-slate-500">/ month</span>
                          </span>
                        </div>

                        <div className="flex items-center justify-between">
                          <span className="text-slate-500">Total Contract Value:</span>
                          <span className="font-semibold text-slate-700">₹{item.total_contract_amount.toLocaleString('en-IN')}</span>
                        </div>

                        {/* Next Due Date Box */}
                        <div className={`mt-2 p-2.5 rounded-lg border flex items-center justify-between ${
                          isCritical
                            ? 'bg-rose-50 border-rose-300 text-rose-900'
                            : item.is_due_soon
                            ? 'bg-amber-50 border-amber-300 text-amber-900'
                            : 'bg-emerald-50 border-emerald-200 text-emerald-900'
                        }`}>
                          <div>
                            <div className="text-[10px] font-bold uppercase tracking-wider opacity-80">
                              {item.is_completed ? 'Contract Status' : 'Next Rent Kab Dena Hai'}
                            </div>
                            <div className="font-black text-sm">
                              {item.is_completed ? `All ${item.contract_months} Months Settled ✓` : item.next_due_date}
                            </div>
                          </div>
                          {!item.is_completed && (
                            <div className="text-right">
                              <span className="text-[10px] font-bold opacity-75">Rent Amount:</span>
                              <div className="text-sm font-extrabold text-emerald-700">
                                ₹{item.monthly_rent.toLocaleString('en-IN')}
                              </div>
                            </div>
                          )}
                        </div>
                      </div>
                    </div>

                    {/* Column 3: 5-Month Visual Stepper & Disbursement Action */}
                    <div className="p-3.5 rounded-xl bg-white border border-slate-200/80 flex flex-col justify-between space-y-3">
                      <div>
                        <div className="text-xs font-bold text-slate-400 uppercase tracking-wider mb-2 flex items-center justify-between">
                          <span>Installment Progress</span>
                          <span className="font-bold text-slate-900">
                            Month {item.paid_installments} of {item.contract_months} Paid
                          </span>
                        </div>

                        {/* 5-Month Progress Bar */}
                        <div className="grid grid-cols-5 gap-1.5 mb-2">
                          {Array.from({ length: item.contract_months }).map((_, idx) => {
                            const monthNum = idx + 1;
                            const isPaid = monthNum <= item.paid_installments;
                            const isCurrent = monthNum === item.current_installment_no && !item.is_completed;

                            return (
                              <div
                                key={idx}
                                className={`h-8 rounded-lg flex flex-col items-center justify-center text-[10px] font-bold transition-all ${
                                  isPaid
                                    ? 'bg-emerald-500 text-white'
                                    : isCurrent
                                    ? isCritical
                                      ? 'bg-rose-600 text-white ring-2 ring-rose-400 animate-pulse'
                                      : 'bg-amber-500 text-white ring-2 ring-amber-300'
                                    : 'bg-slate-100 text-slate-400'
                                }`}
                                title={`Month ${monthNum}: ${isPaid ? 'Paid' : isCurrent ? 'Due' : 'Upcoming'}`}
                              >
                                <span>M{monthNum}</span>
                                {isPaid && <span className="text-[8px]">✓</span>}
                              </div>
                            );
                          })}
                        </div>

                        <div className="flex items-center justify-between text-[11px] text-slate-500">
                          <span>Paid: ₹{item.total_paid_so_far.toLocaleString('en-IN')}</span>
                          <span>Remaining: ₹{item.remaining_amount.toLocaleString('en-IN')}</span>
                        </div>
                      </div>

                      {/* Pay Button */}
                      <div>
                        {item.is_completed ? (
                          <div className="w-full py-2 bg-slate-100 text-slate-600 text-xs font-bold rounded-lg text-center border border-slate-200">
                            All {item.contract_months} Contract Cycles Paid
                          </div>
                        ) : (
                          <Button
                            onClick={() => openPayModal(item)}
                            className={`w-full py-2.5 font-bold text-xs flex items-center justify-center gap-1.5 shadow-sm transition-all ${
                              isCritical
                                ? 'bg-rose-600 hover:bg-rose-700 text-white ring-2 ring-rose-400/80 animate-pulse'
                                : 'bg-emerald-600 hover:bg-emerald-700 text-white'
                            }`}
                          >
                            <Banknote className="w-4 h-4" />
                            <span>Mark Month {item.current_installment_no} Paid (₹{item.monthly_rent.toLocaleString('en-IN')})</span>
                          </Button>
                        )}
                      </div>
                    </div>
                  </div>

                  {/* Payment History Accordion Toggle */}
                  {item.history && item.history.length > 0 && (
                    <div className="pt-2 border-t border-slate-100">
                      <button
                        onClick={() => toggleHistory(item.id)}
                        className="text-xs font-semibold text-slate-500 hover:text-blue-600 flex items-center gap-1.5 transition-colors"
                      >
                        <FileCheck2 className="w-3.5 h-3.5" />
                        <span>View Past Payment Ledger ({item.history.length} Paid Disbursements)</span>
                        {isHistoryOpen ? <ChevronUp className="w-3.5 h-3.5" /> : <ChevronDown className="w-3.5 h-3.5" />}
                      </button>

                      {isHistoryOpen && (
                        <div className="mt-2.5 overflow-x-auto rounded-lg border border-slate-200 bg-slate-50/50">
                          <table className="w-full text-left text-xs">
                            <thead className="bg-slate-100/80 text-slate-600 font-bold border-b border-slate-200">
                              <tr>
                                <th className="p-2.5">Installment</th>
                                <th className="p-2.5">Amount</th>
                                <th className="p-2.5">Disbursement Date</th>
                                <th className="p-2.5">Payment Method</th>
                                <th className="p-2.5">UTR / Reference No</th>
                                <th className="p-2.5">Admin Note</th>
                              </tr>
                            </thead>
                            <tbody className="divide-y divide-slate-200/60 bg-white">
                              {item.history.map((h, hIdx) => (
                                <tr key={hIdx} className="hover:bg-slate-50">
                                  <td className="p-2.5 font-bold text-slate-900">Month {h.installment_no}</td>
                                  <td className="p-2.5 font-extrabold text-emerald-700">₹{h.amount.toLocaleString('en-IN')}</td>
                                  <td className="p-2.5 text-slate-600">{new Date(h.paid_date).toLocaleDateString('en-IN')}</td>
                                  <td className="p-2.5">
                                    <span className="bg-slate-100 px-2 py-0.5 rounded font-mono text-[11px] font-semibold">
                                      {h.payment_method}
                                    </span>
                                  </td>
                                  <td className="p-2.5 font-mono text-slate-700 font-semibold">{h.utr_number}</td>
                                  <td className="p-2.5 text-slate-500">{h.admin_notes || '—'}</td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      )}
                    </div>
                  )}
                </div>
              </Card>
            );
          })}
        </div>
      )}

      {/* Record Payment Disbursement Modal */}
      {selectedLender && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/50 backdrop-blur-xs">
          <div className="bg-white rounded-2xl shadow-xl border border-slate-200 w-full max-w-lg overflow-hidden animate-in fade-in zoom-in-95 duration-150">
            <form onSubmit={handleConfirmPayment}>
              {/* Modal Header */}
              <div className="p-5 border-b border-slate-100 bg-slate-50/50 flex items-center justify-between">
                <div className="flex items-center gap-2.5">
                  <div className="p-2 bg-emerald-50 text-emerald-600 rounded-xl">
                    <Banknote className="w-5 h-5" />
                  </div>
                  <div>
                    <h2 className="text-base font-bold text-slate-900">Record Rental Disbursement</h2>
                    <p className="text-xs text-slate-500">
                      Disburse Month {selectedLender.current_installment_no} rent to {selectedLender.lender.name}
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setSelectedLender(null)}
                  className="text-slate-400 hover:text-slate-600 text-sm font-semibold p-1"
                >
                  ✕
                </button>
              </div>

              {/* Modal Body */}
              <div className="p-6 space-y-4">
                {/* UPI Payout Card */}
                <div className="p-4 bg-emerald-50/80 border border-emerald-200 rounded-xl space-y-2">
                  <div className="text-[11px] font-bold text-emerald-800 uppercase tracking-wider flex items-center justify-between">
                    <span>Payee Payout Destination</span>
                    <span className="text-emerald-700 font-bold">
                      {selectedLender.lender.kyc_status === 'verified' ? 'KYC Verified' : 'KYC Pending'}
                    </span>
                  </div>

                  <div className="flex items-center justify-between bg-white p-2.5 rounded-lg border border-emerald-200 gap-2">
                    <div className="min-w-0">
                      <div className="font-mono font-bold text-slate-900 text-sm truncate">
                        {selectedLender.lender.upi_id || selectedLender.lender.bank_account_no || 'UPI / Bank Not Provided'}
                      </div>
                      <div className="text-xs text-slate-500">
                        {selectedLender.lender.name}
                        {selectedLender.lender.phone ? ` · ${selectedLender.lender.phone}` : ''}
                      </div>
                    </div>

                    {selectedLender.lender.upi_id && (
                      <button
                        type="button"
                        onClick={() => copyToClipboard(selectedLender.lender.upi_id, 'modal-upi', 'UPI ID')}
                        className="px-2.5 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white rounded-lg text-xs font-bold flex items-center gap-1 shadow-xs transition-colors shrink-0"
                      >
                        <Copy className="w-3.5 h-3.5" />
                        <span>Copy UPI</span>
                      </button>
                    )}
                  </div>
                </div>

                {/* Payment Method & UTR */}
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                      Method
                    </label>
                    <select
                      value={paymentMethod}
                      onChange={(e) => setPaymentMethod(e.target.value)}
                      className="w-full px-3 py-2.5 text-sm bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-emerald-500/20 focus:border-emerald-500 font-medium"
                    >
                      <option value="UPI">UPI</option>
                      <option value="IMPS">IMPS</option>
                      <option value="NEFT">NEFT</option>
                      <option value="Bank Transfer">Bank Transfer</option>
                    </select>
                  </div>
                  <div className="sm:col-span-2">
                    <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                      UTR / Bank Reference Number
                    </label>
                    <input
                      type="text"
                      value={utrNumber}
                      onChange={(e) => setUtrNumber(e.target.value)}
                      placeholder="e.g. UPI489201948210"
                      className="w-full px-3.5 py-2.5 text-sm bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-emerald-500/20 focus:border-emerald-500 font-mono"
                      required
                    />
                  </div>
                </div>

                {/* Amount & Installment */}
                <div className="grid grid-cols-2 gap-3">
                  <div className="p-3 bg-slate-50 border border-slate-200 rounded-xl">
                    <div className="text-xs text-slate-500 font-medium">Disbursement Amount</div>
                    <div className="text-xl font-black text-emerald-700 mt-0.5">
                      ₹{selectedLender.monthly_rent.toLocaleString('en-IN')}
                    </div>
                  </div>

                  <div className="p-3 bg-slate-50 border border-slate-200 rounded-xl">
                    <div className="text-xs text-slate-500 font-medium">Installment Cycle</div>
                    <div className="text-lg font-bold text-slate-900 mt-0.5">
                      Month {selectedLender.current_installment_no} of {selectedLender.contract_months}
                    </div>
                  </div>
                </div>

                {/* Admin Notes */}
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                    Admin Notes (Optional)
                  </label>
                  <input
                    type="text"
                    value={paymentNotes}
                    onChange={(e) => setPaymentNotes(e.target.value)}
                    placeholder="e.g. Paid via ICICI Current Account to GPay"
                    className="w-full px-3.5 py-2 text-sm bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-emerald-500/20 focus:border-emerald-500"
                  />
                </div>

                {/* Auto calculation explanation */}
                <div className="p-3 bg-blue-50 border border-blue-200 rounded-xl text-xs text-blue-900 space-y-1">
                  <div className="font-bold flex items-center gap-1">
                    <Sparkles className="w-3.5 h-3.5 text-blue-600" />
                    Automatic Next Due Calculation:
                  </div>
                  <div>
                    Clicking confirm will automatically advance the Next Due Date by 1 month and update Month {selectedLender.current_installment_no} as Paid.
                  </div>
                </div>
              </div>

              {/* Modal Footer */}
              <div className="p-5 border-t border-slate-100 flex items-center justify-end gap-3 bg-slate-50/50">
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
                  className="bg-emerald-600 hover:bg-emerald-700 text-white min-w-[140px] font-bold"
                >
                  {paying ? 'Recording...' : 'Confirm Paid ✓'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
