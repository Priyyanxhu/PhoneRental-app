import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Banknote, Check, CheckCircle2, Coins, Copy, Download,
  ExternalLink, Eye, FileSignature, FileText, History, Mail, MapPin,
  PackageCheck, Phone, RefreshCw, Search, ShieldCheck, Smartphone,
  Truck, UserCheck, X, XCircle,
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Badge, Table, Td, Th } from '@/components/ui/basic';
import { Button } from '@/components/ui/Button';
import { Card, CardContent } from '@/components/ui/Card';
import { EmptyState, PageHeader, StatCard, StatSkeleton, Skeleton, Tabs } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';
import { cn } from '@/lib/utils';
import type { LenderItem } from '@/pages/LenderRentsPage';

type HistoryStage = 'in_custody' | 'completed' | 'returned_to_owner' | 'rejected_returned' | 'pending_verification';
type HistoryTab = 'all' | HistoryStage;

interface DeviceHistoryEntry extends LenderItem {
  history_stage?: HistoryStage;
  device: LenderItem['device'] & {
    invoice_pdf_url?: string;
  };
  return_destination?: {
    recipient: string;
    phone: string;
    address: string;
    landmark: string;
    city: string;
    state: string;
    pincode: string;
    formatted_address: string;
    is_custom_updated?: boolean;
    updated_at?: string | null;
  };
}

interface HistoryStats {
  total_devices: number;
  in_custody_count: number;
  completed_count: number;
  returned_count: number;
  rejected_count: number;
  pending_count: number;
  total_disbursed_all_time: number;
}

const inr = (v: number | string | null | undefined) =>
  '₹' + Number(v || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

const fmtDate = (v?: string | null) => {
  if (!v) return '—';
  const d = new Date(v);
  if (Number.isNaN(d.getTime())) return String(v);
  return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
};

const fmtDateTime = (v?: string | null) => {
  if (!v) return '—';
  const d = new Date(v);
  if (Number.isNaN(d.getTime())) return String(v);
  return d.toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
};

function resolveUrl(url?: string | null) {
  if (!url) return null;
  if (/^(https?:\/\/|data:)/i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

function stageBadgeMeta(stage?: HistoryStage): { label: string; variant: 'success' | 'info' | 'warning' | 'danger' | 'outline' } {
  switch (stage) {
    case 'in_custody':
      return { label: 'In Custody (Active)', variant: 'success' };
    case 'completed':
      return { label: 'Tenure Settled', variant: 'info' };
    case 'returned_to_owner':
      return { label: 'Returned to Owner', variant: 'outline' };
    case 'rejected_returned':
      return { label: 'Rejected & Returned', variant: 'danger' };
    case 'pending_verification':
      return { label: 'Pending Audit', variant: 'warning' };
    default:
      return { label: 'Recorded', variant: 'outline' };
  }
}

export function DeviceHistoryPage() {
  const toast = useToast();
  const [items, setItems] = useState<DeviceHistoryEntry[]>([]);
  const [stats, setStats] = useState<HistoryStats | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');

  const [activeTab, setActiveTab] = useState<HistoryTab>('all');
  const [query, setQuery] = useState('');
  const [copiedKey, setCopiedKey] = useState<string | null>(null);
  const [selectedEntry, setSelectedEntry] = useState<DeviceHistoryEntry | null>(null);

  const loadHistory = useCallback(async (silent = false) => {
    if (silent) setRefreshing(true);
    else setLoading(true);
    setError('');
    try {
      const res = await api.get('/api/v1/admin/device-history');
      const incoming = Array.isArray(res.data?.history) ? res.data.history : [];
      setItems(incoming);
      setStats(res.data?.stats || null);
      setSelectedEntry((prev) => (prev ? incoming.find((x: DeviceHistoryEntry) => x.id === prev.id) || null : null));
    } catch (e: any) {
      if (!silent) {
        setError(e?.response?.data?.error || 'Could not load complete rental device history.');
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    void loadHistory(false);
  }, [loadHistory]);

  usePoll(() => loadHistory(true), [loadHistory], { interval: 30000, immediate: false });

  useEffect(() => {
    const refresh = () => { void loadHistory(true); };
    const off1 = onSyncEvent(SYNC_EVENTS.listingUpdated, refresh);
    const off2 = onSyncEvent(SYNC_EVENTS.paymentUpdated, refresh);
    const off3 = onSyncEvent(SYNC_EVENTS.dashboardInvalidated, refresh);
    return () => { off1(); off2(); off3(); };
  }, [loadHistory]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && selectedEntry) setSelectedEntry(null);
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [selectedEntry]);

  function copyValue(text: string, key: string, label: string) {
    if (!text) return;
    navigator.clipboard.writeText(text).then(() => {
      setCopiedKey(key);
      toast.success('Copied', `${label} copied to clipboard.`);
      window.setTimeout(() => setCopiedKey(null), 1800);
    });
  }

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return items.filter((it) => {
      if (activeTab !== 'all' && it.history_stage !== activeTab) return false;
      if (!q) return true;
      return (
        it.lender.user_code?.toLowerCase().includes(q) ||
        it.lender.name?.toLowerCase().includes(q) ||
        it.lender.email?.toLowerCase().includes(q) ||
        it.lender.phone?.toLowerCase().includes(q) ||
        it.lender.upi_id?.toLowerCase().includes(q) ||
        it.device.brand?.toLowerCase().includes(q) ||
        it.device.model?.toLowerCase().includes(q) ||
        it.device.imei?.toLowerCase().includes(q) ||
        it.contract_code?.toLowerCase().includes(q) ||
        it.pickup_origin?.formatted_address?.toLowerCase().includes(q)
      );
    });
  }, [items, activeTab, query]);

  function exportHistoryCsv() {
    const esc = (v: unknown) => `"${String(v ?? '').replace(/"/g, '""')}"`;
    const header = [
      'Stage', 'Unique ID', 'Lender Name', 'Gmail', 'Phone', 'UPI ID',
      'Contract Code', 'Device', 'IMEI', 'Submitted Date', 'Verified Date',
      'Agreement Months', 'Start Date', 'End Date', 'Monthly Rent (INR)',
      'Months Paid', 'Total Paid (INR)', 'Remaining Rent (INR)',
      'Pickup Address', 'Return Address', 'Return Status', 'Return Waybill',
    ];
    const rows = filtered.map((d) => [
      stageBadgeMeta(d.history_stage).label,
      d.lender.user_code,
      d.lender.name,
      d.lender.email,
      d.lender.phone,
      d.lender.upi_id || '',
      d.contract_code,
      `${d.device.brand} ${d.device.model}`,
      d.device.imei,
      fmtDate(d.submitted_at),
      fmtDate(d.verified_at),
      d.contract_months,
      d.start_date,
      d.end_date,
      d.monthly_rent,
      `${d.paid_installments}/${d.contract_months}`,
      d.total_paid_so_far,
      d.remaining_amount,
      d.pickup_origin?.formatted_address || '',
      d.return_destination?.formatted_address || '',
      d.return_dispatch?.status || '—',
      d.return_dispatch?.waybill || '',
    ]);
    const csv = [header.map(esc).join(','), ...rows.map((r) => r.map(esc).join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent_all_device_history_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-80" />
        <StatSkeleton count={5} />
        <Card className="p-6 space-y-4">
          <Skeleton className="h-10 w-full" />
          <Skeleton className="h-52 w-full" />
        </Card>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Complete Lifecycle Archive"
        title="Rented Device History (All Records)"
        description="Complete historical ledger of every phone submitted on rent — active custody, settled tenures, returned devices, and rejected entries with payout UTRs & addresses."
        actions={(
          <div className="flex flex-wrap items-center gap-2">
            {error && <span className="text-xs text-rose-600 font-medium">{error}</span>}
            <Button variant="outline" size="sm" onClick={() => void loadHistory(true)} disabled={refreshing} className="gap-1.5">
              <RefreshCw className={cn('h-3.5 w-3.5', refreshing && 'animate-spin')} />
              Refresh
            </Button>
            <Button variant="outline" size="sm" onClick={exportHistoryCsv} disabled={!filtered.length} className="gap-1.5">
              <Download className="h-3.5 w-3.5" />
              Export History CSV ({filtered.length})
            </Button>
          </div>
        )}
      >
        <div className="mt-3 flex flex-wrap items-center gap-2 text-[11px]">
          <Badge variant="info" className="gap-1 font-semibold">
            <History className="h-3 w-3" />
            {stats?.total_devices ?? items.length} Total Historical Devices
          </Badge>
          <span className="rounded-full border border-slate-200 bg-white px-2.5 py-0.5 font-medium text-slate-600">
            Total Disbursed All Time: <strong className="text-emerald-700">{inr(stats?.total_disbursed_all_time ?? 0)}</strong>
          </span>
        </div>
      </PageHeader>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <StatCard
          label="All Submitted Devices"
          value={stats?.total_devices ?? items.length}
          icon={History}
          tone="slate"
          hint="Click to view complete history"
          onClick={() => setActiveTab('all')}
        />
        <StatCard
          label="Active In Custody"
          value={stats?.in_custody_count ?? 0}
          icon={ShieldCheck}
          tone="emerald"
          hint="Verified & paying monthly rent"
          onClick={() => setActiveTab('in_custody')}
        />
        <StatCard
          label="Completed / Settled"
          value={stats?.completed_count ?? 0}
          icon={CheckCircle2}
          tone="blue"
          hint="All contract payouts settled"
          onClick={() => setActiveTab('completed')}
        />
        <StatCard
          label="Returned to Owner"
          value={stats?.returned_count ?? 0}
          icon={PackageCheck}
          tone="violet"
          hint="Delivered back after tenure"
          onClick={() => setActiveTab('returned_to_owner')}
        />
        <StatCard
          label="Rejected / Pending"
          value={(stats?.rejected_count ?? 0) + (stats?.pending_count ?? 0)}
          icon={XCircle}
          tone="rose"
          hint={`${stats?.rejected_count ?? 0} rejected · ${stats?.pending_count ?? 0} pending`}
          onClick={() => setActiveTab('rejected_returned')}
        />
      </div>

      {/* Search & Lifecycle Tabs */}
      <Card>
        <CardContent className="p-4 space-y-3">
          <div className="relative max-w-xl">
            <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search Unique ID (PR-USR...), Name, Gmail, Phone, IMEI, Model, Contract Code..."
              className="w-full h-10 pl-10 pr-9 text-xs bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-emerald-500/20 focus:border-emerald-500 focus:bg-white transition-colors"
            />
            {query && (
              <button
                type="button"
                onClick={() => setQuery('')}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>

          <Tabs<HistoryTab>
            value={activeTab}
            onChange={setActiveTab}
            tabs={[
              { id: 'all', label: 'All History', count: stats?.total_devices ?? items.length },
              { id: 'in_custody', label: 'In Custody', count: stats?.in_custody_count ?? 0 },
              { id: 'completed', label: 'Settled', count: stats?.completed_count ?? 0 },
              { id: 'returned_to_owner', label: 'Returned to Owner', count: stats?.returned_count ?? 0 },
              { id: 'rejected_returned', label: 'Rejected & Returned', count: stats?.rejected_count ?? 0 },
              { id: 'pending_verification', label: 'Pending Audit', count: stats?.pending_count ?? 0 },
            ]}
          />
        </CardContent>
      </Card>

      {filtered.length === 0 ? (
        <Card>
          <EmptyState
            icon={Coins}
            title={items.length === 0 ? 'No historical devices found' : 'No history entries match this filter'}
            message="Every phone ever submitted by lenders appears here across its complete rental and return lifecycle."
          />
        </Card>
      ) : (
        <Card className="overflow-hidden border-slate-200/90">
          <div className="overflow-x-auto">
            <Table>
              <thead>
                <tr>
                  <Th>Customer &amp; Unique ID</Th>
                  <Th>Device &amp; IMEI</Th>
                  <Th>Lifecycle Status</Th>
                  <Th>Dates &amp; Term</Th>
                  <Th>Rent Disbursed</Th>
                  <Th>Origin / Return Address</Th>
                  <Th className="text-right">Details</Th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((item) => {
                  const stageMeta = stageBadgeMeta(item.history_stage);
                  const photo = resolveUrl(item.device.photo_url);
                  const invoiceHref = resolveUrl(item.device.invoice_pdf_url);

                  return (
                    <tr key={item.id} className="hover:bg-slate-50/75 transition-colors">
                      <Td>
                        <div className="font-bold text-slate-900 text-xs">{item.lender.name}</div>
                        <div className="mt-1 inline-flex items-center gap-1 rounded border border-indigo-200 bg-indigo-50 px-1.5 py-0.5 font-mono text-[10px] font-bold text-indigo-800">
                          <span>{item.lender.user_code}</span>
                          <button
                            type="button"
                            onClick={() => copyValue(item.lender.user_code, `hist-uid-${item.id}`, 'Unique ID')}
                            className="text-indigo-500 hover:text-indigo-900"
                          >
                            {copiedKey === `hist-uid-${item.id}` ? <Check className="w-2.5 h-2.5 text-emerald-600" /> : <Copy className="w-2.5 h-2.5" />}
                          </button>
                        </div>
                        <div className="text-[11px] text-slate-500 mt-1">{item.lender.email || '—'}</div>
                        <div className="font-mono text-[11px] text-slate-600">{item.lender.phone || '—'}</div>
                      </Td>

                      <Td>
                        <div className="flex items-center gap-2.5">
                          <div className="h-10 w-10 rounded-lg border border-slate-200 bg-slate-100 shrink-0 overflow-hidden flex items-center justify-center">
                            {photo ? (
                              <img src={photo} alt={item.device.model} className="h-full w-full object-cover" />
                            ) : (
                              <Smartphone className="h-4 w-4 text-slate-400" />
                            )}
                          </div>
                          <div>
                            <div className="font-bold text-slate-900 text-xs">{item.device.brand} {item.device.model}</div>
                            <div className="font-mono text-[11px] text-slate-600 mt-0.5">IMEI: {item.device.imei}</div>
                            <div className="flex items-center gap-1.5 mt-1">
                              <span className="font-mono text-[10px] text-slate-400">{item.contract_code}</span>
                              {invoiceHref && (
                                <a
                                  href={invoiceHref}
                                  target="_blank"
                                  rel="noreferrer"
                                  className="inline-flex items-center gap-0.5 rounded bg-blue-50 px-1.5 py-0.5 text-[10px] font-semibold text-blue-700 hover:underline"
                                >
                                  <FileText className="h-2.5 w-2.5" /> Invoice PDF
                                </a>
                              )}
                            </div>
                          </div>
                        </div>
                      </Td>

                      <Td>
                        <Badge variant={stageMeta.variant}>{stageMeta.label}</Badge>
                        {item.return_dispatch?.waybill && (
                          <div className="mt-1 font-mono text-[10px] text-slate-500">
                            Return AWB: <strong className="text-slate-700">{item.return_dispatch.waybill}</strong>
                          </div>
                        )}
                      </Td>

                      <Td>
                        <div className="text-xs font-semibold text-slate-800">{item.contract_months} Months</div>
                        <div className="text-[11px] text-slate-500 mt-0.5">Submitted: {fmtDate(item.submitted_at)}</div>
                        <div className="text-[11px] text-slate-500">
                          Window: {item.start_date} → {item.end_date}
                        </div>
                      </Td>

                      <Td>
                        <div className="text-xs font-black text-emerald-700">{inr(item.total_paid_so_far)} paid</div>
                        <div className="text-[11px] text-slate-500">
                          {item.paid_installments}/{item.contract_months} mos · {inr(item.monthly_rent)}/mo
                        </div>
                        <div className="text-[11px] text-slate-400">
                          UPI: <span className="font-mono">{item.lender.upi_id || '—'}</span>
                        </div>
                      </Td>

                      <Td>
                        <div className="text-[11px] text-slate-700 max-w-[220px] truncate" title={item.pickup_origin?.formatted_address}>
                          {item.return_destination?.formatted_address || item.pickup_origin?.formatted_address || '—'}
                        </div>
                        {item.return_destination?.is_custom_updated && (
                          <span className="inline-block mt-1 rounded bg-emerald-50 border border-emerald-200 px-1.5 py-0.5 text-[10px] font-semibold text-emerald-700">
                            Updated by user in app
                          </span>
                        )}
                      </Td>

                      <Td className="text-right">
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={() => setSelectedEntry(item)}
                          className="gap-1.5 text-xs font-semibold"
                        >
                          <Eye className="h-3.5 w-3.5" />
                          View All Details
                        </Button>
                      </Td>
                    </tr>
                  );
                })}
              </tbody>
            </Table>
          </div>
        </Card>
      )}

      {/* FULL HISTORICAL DETAIL MODAL */}
      {selectedEntry && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-xs p-4"
          onClick={() => setSelectedEntry(null)}
        >
          <div
            className="w-full max-w-4xl max-h-[90vh] flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-4 border-b border-slate-100 bg-slate-50/90 px-6 py-4">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <span className="rounded-md bg-indigo-600 px-2 py-0.5 font-mono text-xs font-bold text-white">
                    {selectedEntry.lender.user_code}
                  </span>
                  <h2 className="text-lg font-extrabold text-slate-900">
                    {selectedEntry.lender.name} — {selectedEntry.device.brand} {selectedEntry.device.model}
                  </h2>
                  <Badge variant={stageBadgeMeta(selectedEntry.history_stage).variant}>
                    {stageBadgeMeta(selectedEntry.history_stage).label}
                  </Badge>
                </div>
                <p className="mt-1 text-xs text-slate-500 font-mono">
                  Contract {selectedEntry.contract_code} · IMEI {selectedEntry.device.imei} · Submitted {fmtDateTime(selectedEntry.submitted_at)}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setSelectedEntry(null)}
                className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-200/70 hover:text-slate-700"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="overflow-y-auto p-6 space-y-5">
              {/* Top Financial Summary */}
              <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
                <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
                  <div className="text-[10px] font-bold uppercase text-slate-400">Monthly Rent</div>
                  <div className="mt-1 text-lg font-black text-emerald-700">{inr(selectedEntry.monthly_rent)}/mo</div>
                  <div className="text-[11px] text-slate-500">{selectedEntry.contract_months} Months Term</div>
                </div>
                <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
                  <div className="text-[10px] font-bold uppercase text-slate-400">Total Paid So Far</div>
                  <div className="mt-1 text-lg font-black text-slate-900">{inr(selectedEntry.total_paid_so_far)}</div>
                  <div className="text-[11px] text-slate-500">{selectedEntry.paid_installments} payouts recorded</div>
                </div>
                <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
                  <div className="text-[10px] font-bold uppercase text-slate-400">Total Agreement</div>
                  <div className="mt-1 text-lg font-black text-slate-900">{inr(selectedEntry.total_contract_amount)}</div>
                  <div className="text-[11px] text-slate-500">Invoice: {inr(selectedEntry.device.purchase_price)}</div>
                </div>
                <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5">
                  <div className="text-[10px] font-bold uppercase text-slate-400">Verified / End Dates</div>
                  <div className="mt-1 text-xs font-bold text-slate-900">
                    Verified: {fmtDate(selectedEntry.verified_at)}
                  </div>
                  <div className="text-[11px] text-slate-500">Ends: {fmtDate(selectedEntry.end_date)}</div>
                </div>
              </div>

              {/* Customer, Device, Proofs, Addresses */}
              <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
                <Card>
                  <CardContent className="p-4 space-y-3 text-xs">
                    <h3 className="font-bold text-slate-900 flex items-center gap-1.5 border-b pb-2">
                      <UserCheck className="h-4 w-4 text-indigo-600" /> Lender Identity &amp; Payout Info
                    </h3>
                    <dl className="space-y-1.5">
                      <div className="flex justify-between"><dt className="text-slate-500">Unique ID</dt><dd className="font-mono font-bold text-indigo-700">{selectedEntry.lender.user_code}</dd></div>
                      <div className="flex justify-between"><dt className="text-slate-500">Name</dt><dd className="font-semibold text-slate-900">{selectedEntry.lender.name}</dd></div>
                      <div className="flex justify-between"><dt className="text-slate-500">Gmail</dt><dd className="inline-flex items-center gap-1 font-medium text-slate-700"><Mail className="h-3 w-3 text-slate-400" />{selectedEntry.lender.email}</dd></div>
                      <div className="flex justify-between"><dt className="text-slate-500">Phone</dt><dd className="inline-flex items-center gap-1 font-mono font-semibold text-slate-900"><Phone className="h-3 w-3 text-slate-400" />{selectedEntry.lender.phone}</dd></div>
                      <div className="flex justify-between"><dt className="text-slate-500">UPI ID</dt><dd className="font-mono font-bold text-emerald-700">{selectedEntry.lender.upi_id || '—'}</dd></div>
                      {selectedEntry.lender.bank_account_no && (
                        <div className="flex justify-between"><dt className="text-slate-500">Bank Account</dt><dd className="font-mono text-slate-700">{selectedEntry.lender.bank_account_no}</dd></div>
                      )}
                    </dl>

                    <div className="rounded-lg border border-slate-200 bg-slate-50 p-3 space-y-1">
                      <div className="text-[10px] font-bold uppercase text-slate-500 flex items-center gap-1">
                        <MapPin className="h-3 w-3 text-rose-500" /> Original Pickup Address
                      </div>
                      <p className="font-semibold text-slate-900">{selectedEntry.pickup_origin?.formatted_address || '—'}</p>
                    </div>
                    {selectedEntry.return_destination && (
                      <div className="rounded-lg border border-slate-200 bg-slate-50 p-3 space-y-1">
                        <div className="text-[10px] font-bold uppercase text-slate-500 flex items-center gap-1">
                          <Truck className="h-3 w-3 text-emerald-600" /> Return Destination Address
                        </div>
                        <p className="font-semibold text-slate-900">{selectedEntry.return_destination.formatted_address}</p>
                        {selectedEntry.return_dispatch?.waybill && (
                          <p className="font-mono text-[11px] text-emerald-700">
                            Return Ref: {selectedEntry.return_dispatch.waybill} ({selectedEntry.return_dispatch.status})
                          </p>
                        )}
                      </div>
                    )}
                  </CardContent>
                </Card>

                <Card>
                  <CardContent className="p-4 space-y-3 text-xs">
                    <h3 className="font-bold text-slate-900 flex items-center gap-1.5 border-b pb-2">
                      <Smartphone className="h-4 w-4 text-emerald-600" /> Device, Verification &amp; Documents
                    </h3>
                    <dl className="space-y-1.5">
                      <div className="flex justify-between"><dt className="text-slate-500">Device</dt><dd className="font-semibold text-slate-900">{selectedEntry.device.brand} {selectedEntry.device.model}</dd></div>
                      <div className="flex justify-between"><dt className="text-slate-500">IMEI Number</dt><dd className="font-mono font-bold text-slate-900">{selectedEntry.device.imei}</dd></div>
                      <div className="flex justify-between"><dt className="text-slate-500">Condition Grade</dt><dd className="capitalize font-semibold">{selectedEntry.device.condition_grade}</dd></div>
                      <div className="flex justify-between"><dt className="text-slate-500">Audit Note</dt><dd className="text-slate-700 text-right">{selectedEntry.device.box_verification_note || '—'}</dd></div>
                    </dl>

                    <div className="flex flex-wrap gap-2 pt-2">
                      {resolveUrl(selectedEntry.device.invoice_pdf_url) && (
                        <a
                          href={resolveUrl(selectedEntry.device.invoice_pdf_url) || ''}
                          target="_blank"
                          rel="noreferrer"
                          className="inline-flex items-center gap-1.5 rounded-lg border border-blue-200 bg-blue-50 px-3 py-1.5 text-xs font-semibold text-blue-700 hover:bg-blue-100"
                        >
                          <FileText className="h-3.5 w-3.5" /> Open Invoice PDF <ExternalLink className="h-3 w-3" />
                        </a>
                      )}
                      {resolveUrl(selectedEntry.device.box_photo_url) && (
                        <a
                          href={resolveUrl(selectedEntry.device.box_photo_url) || ''}
                          target="_blank"
                          rel="noreferrer"
                          className="inline-flex items-center gap-1.5 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-700 hover:bg-emerald-100"
                        >
                          <ShieldCheck className="h-3.5 w-3.5" /> View Box Photo <ExternalLink className="h-3 w-3" />
                        </a>
                      )}
                    </div>
                  </CardContent>
                </Card>
              </div>

              {/* Monthly Rent Disbursement History */}
              <Card>
                <CardContent className="p-4 space-y-3">
                  <div className="flex items-center justify-between">
                    <h3 className="text-sm font-bold text-slate-900 flex items-center gap-1.5">
                      <Banknote className="h-4 w-4 text-emerald-600" />
                      Monthly Rent Payout History ({selectedEntry.history.length})
                    </h3>
                    <span className="text-xs font-semibold text-emerald-700">
                      Total Paid: {inr(selectedEntry.total_paid_so_far)}
                    </span>
                  </div>
                  {selectedEntry.history.length === 0 ? (
                    <p className="text-xs text-slate-500">No monthly rent installments were paid for this device.</p>
                  ) : (
                    <div className="overflow-x-auto rounded-xl border border-slate-200">
                      <table className="w-full text-left text-xs">
                        <thead className="bg-slate-50 text-[10px] uppercase text-slate-500">
                          <tr>
                            <th className="px-3 py-2">Month</th>
                            <th className="px-3 py-2">Amount</th>
                            <th className="px-3 py-2">Paid Date</th>
                            <th className="px-3 py-2">Method</th>
                            <th className="px-3 py-2">UTR / Reference</th>
                            <th className="px-3 py-2">Notes</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100">
                          {selectedEntry.history.map((h) => (
                            <tr key={h.installment_no}>
                              <td className="px-3 py-2 font-semibold">Month {h.installment_no}</td>
                              <td className="px-3 py-2 font-bold text-emerald-700">{inr(h.amount)}</td>
                              <td className="px-3 py-2 text-slate-600">{fmtDateTime(h.paid_date)}</td>
                              <td className="px-3 py-2 font-mono">{h.payment_method}</td>
                              <td className="px-3 py-2 font-mono font-semibold text-slate-800">{h.utr_number}</td>
                              <td className="px-3 py-2 text-slate-500">{h.admin_notes || '—'}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}
                </CardContent>
              </Card>

              {/* Signed Legal Agreement Proof */}
              {selectedEntry.legal_proof && (
                <Card className="border-emerald-200/80">
                  <CardContent className="p-4 space-y-2.5 text-xs">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-1.5 font-bold text-slate-900">
                        <FileSignature className="h-4 w-4 text-emerald-700" />
                        Legal Agreement Proof — Signed by {selectedEntry.legal_proof.signed_by_name}
                      </div>
                      <span className="font-mono text-[11px] text-slate-500">
                        {selectedEntry.legal_proof.contract_hash}
                      </span>
                    </div>
                    <p className="rounded-lg bg-emerald-50/70 border border-emerald-200 p-3 font-medium text-slate-800 leading-relaxed">
                      {selectedEntry.legal_proof.voluntary_declaration}
                    </p>
                  </CardContent>
                </Card>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
