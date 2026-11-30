import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Banknote, Check, CheckCircle2, Copy, Eye, FileText, Mail,
  MapPin, Phone, RefreshCw, Search, ShieldCheck, Smartphone,
  Truck, User, X,
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Badge, Input, Table, Td, Th } from '@/components/ui/basic';
import { Button } from '@/components/ui/Button';
import { Card, CardContent } from '@/components/ui/Card';
import { EmptyState, PageHeader, StatCard, Tabs } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';
import { cn } from '@/lib/utils';

type PendingVerificationItem = {
  id: string;
  brand: string;
  model: string;
  imei: string;
  box_photo_url?: string | null;
  invoice_pdf_url?: string | null;
  box_verification_status: string;
  base_monthly_rent: number | string;
  rental_months?: number;
  purchase_price: number | string;
  condition_grade: string;
  created_at: string;
  lender_id: string;
  user_code?: string;
  parcel_tag?: string;
  lender_name?: string;
  lender_phone?: string;
  lender_email?: string;
  upi_id?: string | null;
};

type FaultyReturn = {
  id: string;
  brand: string;
  model: string;
  lender_name?: string;
  return_status?: string | null;
  return_reason?: string | null;
  return_recipient?: string | null;
  return_address?: string | null;
  return_pincode?: string | null;
  return_cod_amount?: number | string | null;
  return_cod_status?: string | null;
  return_waybill?: string | null;
};

type ApprovalTab = 'pending' | 'with_pdf' | 'rejected_returns';

const inr = (n: number | string | null | undefined) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

const fmtDate = (value?: string | null) => {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
};

function resolveUrl(url?: string | null) {
  if (!url) return null;
  if (/^https?:\/\//i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

const returnStatusBadge = (s?: string | null) => {
  switch (s) {
    case 'booked': return { variant: 'info' as const, label: 'Return booked' };
    case 'awaiting_address': return { variant: 'warning' as const, label: 'Address needed' };
    case 'booking_failed': return { variant: 'danger' as const, label: 'Booking failed' };
    case 'delivered': return { variant: 'success' as const, label: 'Delivered' };
    default: return { variant: 'outline' as const, label: s || '—' };
  }
};

export function ApprovalsPage() {
  const toast = useToast();
  const navigate = useNavigate();

  const [items, setItems] = useState<PendingVerificationItem[]>([]);
  const [faultyReturns, setFaultyReturns] = useState<FaultyReturn[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  const [query, setQuery] = useState('');
  const [activeTab, setActiveTab] = useState<ApprovalTab>('pending');
  const [copiedId, setCopiedId] = useState<string | null>(null);
  const [collecting, setCollecting] = useState('');

  const load = useCallback(async (silent = false) => {
    if (silent) setRefreshing(true);
    else setLoading(true);
    setError('');
    try {
      const [pendingRes, allRes] = await Promise.all([
        api.get('/api/v1/admin/box/pending'),
        api.get('/api/v1/admin/listings').catch(() => ({ data: [] })),
      ]);
      const data = Array.isArray(pendingRes.data) ? pendingRes.data : [];
      const allListings = Array.isArray(allRes.data) ? allRes.data : [];
      setItems(data);
      setFaultyReturns(allListings.filter((x: FaultyReturn) => Boolean(x.return_status)));
    } catch (e: any) {
      if (!silent) {
        setError(e?.response?.data?.error || e.message || 'Failed to load device verifications');
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    void load(false);
  }, [load]);

  usePoll(() => load(true), [load], { interval: 20000, immediate: false });

  useEffect(() => {
    return onSyncEvent(SYNC_EVENTS.listingUpdated, () => {
      void load(true);
    });
  }, [load]);

  function copyUniqueId(uid: string) {
    navigator.clipboard.writeText(uid).then(() => {
      setCopiedId(uid);
      toast.success('Copied Unique ID', `${uid} copied.`);
      window.setTimeout(() => setCopiedId(null), 1800);
    });
  }

  async function markCodCollected(listingId: string) {
    setCollecting(listingId);
    try {
      await api.post(`/api/v1/admin/listings/${listingId}/return-cod`);
      await load(true);
      toast.success('COD marked as collected');
    } catch (e: any) {
      toast.error('COD update failed', e?.response?.data?.error || 'Could not update COD status.');
    } finally {
      setCollecting('');
    }
  }

  const withInvoiceCount = useMemo(
    () => items.filter((it) => Boolean(it.invoice_pdf_url)).length,
    [items]
  );

  const filteredPending = useMemo(() => {
    const q = query.trim().toLowerCase();
    return items.filter((it) => {
      if (activeTab === 'with_pdf' && !it.invoice_pdf_url) return false;
      if (!q) return true;
      const uid = (it.user_code || `PR-USR-${String(it.lender_id || '').toUpperCase().slice(0, 8)}`).toLowerCase();
      return (
        uid.includes(q) ||
        it.lender_name?.toLowerCase().includes(q) ||
        it.lender_email?.toLowerCase().includes(q) ||
        it.lender_phone?.toLowerCase().includes(q) ||
        it.imei?.toLowerCase().includes(q) ||
        it.brand?.toLowerCase().includes(q) ||
        it.model?.toLowerCase().includes(q) ||
        it.parcel_tag?.toLowerCase().includes(q)
      );
    });
  }, [items, query, activeTab]);

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Verification Queue & Proof Review"
        title="Device Verification"
        description="Inspect IMEI numbers, purchase invoice PDFs, and customer identity before approving monthly rent payouts or returning rejected devices."
        actions={(
          <div className="flex items-center gap-2">
            {error && <span className="text-xs font-medium text-rose-600">{error}</span>}
            <Button variant="outline" size="sm" onClick={() => void load(true)} disabled={refreshing} className="gap-1.5">
              <RefreshCw className={cn('w-3.5 h-3.5', refreshing && 'animate-spin')} /> Refresh
            </Button>
          </div>
        )}
      >
        <div className="mt-3 flex flex-wrap items-center gap-2 text-[11px]">
          <Badge variant={items.length > 0 ? 'warning' : 'success'} className="gap-1 font-semibold">
            <ShieldCheck className="h-3 w-3" />
            {items.length} Verification{items.length === 1 ? '' : 's'} Pending
          </Badge>
          <span className="rounded-full border border-slate-200 bg-white px-2.5 py-0.5 font-medium text-slate-600">
            With Invoice PDF: <strong className="text-blue-700">{withInvoiceCount}</strong>
          </span>
          <span className="rounded-full border border-slate-200 bg-white px-2.5 py-0.5 font-medium text-slate-600">
            Rejected Returns Tracked: <strong className="text-slate-900">{faultyReturns.length}</strong>
          </span>
        </div>
      </PageHeader>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <StatCard
          label="Pending Device Audits"
          value={items.length}
          icon={Smartphone}
          tone={items.length > 0 ? 'amber' : 'slate'}
          hint="Click View Details to inspect IMEI & PDF"
          onClick={() => setActiveTab('pending')}
        />
        <StatCard
          label="Invoice PDF Uploaded"
          value={withInvoiceCount}
          icon={FileText}
          tone="blue"
          hint="Ready for bill & IMEI cross-check"
          onClick={() => setActiveTab('with_pdf')}
        />
        <StatCard
          label="Rejected Returns Queue"
          value={faultyReturns.length}
          icon={Truck}
          tone="rose"
          hint="Phones queued/shipped back to owner"
          onClick={() => setActiveTab('rejected_returns')}
        />
      </div>

      {/* Filter & Search Bar */}
      <Card>
        <CardContent className="p-4 space-y-3">
          <div className="relative max-w-xl">
            <Search className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400" />
            <Input
              placeholder="Search Unique ID (PR-USR...), Name, Gmail, Phone, IMEI, Phone Model..."
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              className="pl-10 pr-9 h-10 text-xs rounded-xl bg-slate-50 focus:bg-white"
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

          <Tabs<ApprovalTab>
            value={activeTab}
            onChange={setActiveTab}
            tabs={[
              { id: 'pending', label: 'Pending Verification', count: items.length },
              { id: 'with_pdf', label: 'Invoice PDF Uploaded', count: withInvoiceCount },
              { id: 'rejected_returns', label: 'Rejected / Faulty Returns', count: faultyReturns.length },
            ]}
          />
        </CardContent>
      </Card>

      {activeTab === 'rejected_returns' ? (
        <Card className="overflow-hidden border-slate-200/90">
          <CardContent className="p-0">
            <div className="border-b border-slate-100 bg-slate-50/70 px-5 py-3.5 flex items-center justify-between">
              <div>
                <h2 className="text-sm font-bold text-slate-900">Rejected &amp; Faulty Device Returns ({faultyReturns.length})</h2>
                <p className="text-[11px] text-slate-500">Rejected phones shipped back to the user&apos;s address</p>
              </div>
              <Badge variant="outline">{faultyReturns.length}</Badge>
            </div>
            {faultyReturns.length === 0 ? (
              <EmptyState
                icon={Truck}
                title="No rejected returns recorded"
                message="When an admin rejects a phone during verification, its return dispatch appears here."
              />
            ) : (
              <div className="divide-y divide-slate-100">
                {faultyReturns.map((r) => (
                  <div key={r.id} className="flex flex-wrap items-center justify-between gap-4 px-5 py-4 text-xs hover:bg-slate-50/70">
                    <div className="min-w-0 space-y-1">
                      <div className="font-bold text-slate-900 text-sm">
                        {r.brand} {r.model}
                        <span className="ml-2 font-mono text-[11px] font-normal text-slate-400">#{r.id.slice(0, 8).toUpperCase()}</span>
                      </div>
                      <div className="text-slate-600 flex items-center gap-1.5">
                        <MapPin className="w-3.5 h-3.5 text-rose-500 shrink-0" />
                        <span>
                          {r.return_recipient || r.lender_name || 'Owner'}
                          {r.return_address ? `, ${r.return_address}` : ''}
                          {r.return_pincode ? ` - ${r.return_pincode}` : ''}
                        </span>
                      </div>
                      <div className="text-slate-500">{r.return_reason || 'Rejected during quality verification'}</div>
                    </div>

                    <div className="flex items-center gap-3">
                      <div className="text-right space-y-0.5">
                        <Badge {...returnStatusBadge(r.return_status)} />
                        <div className="font-mono text-[11px] text-slate-600">
                          Ref/AWB: <strong>{r.return_waybill || 'Pending'}</strong>
                        </div>
                        {Number(r.return_cod_amount || 0) > 0 && (
                          <div className="font-semibold text-slate-800">
                            COD {inr(r.return_cod_amount)} · {r.return_cod_status || 'pending'}
                          </div>
                        )}
                      </div>
                      {r.return_cod_status === 'pending' && Number(r.return_cod_amount || 0) > 0 && (
                        <Button
                          size="sm"
                          variant="outline"
                          disabled={collecting === r.id}
                          onClick={() => void markCodCollected(r.id)}
                          className="gap-1.5 text-xs"
                        >
                          <Banknote className="w-3.5 h-3.5" />
                          {collecting === r.id ? 'Saving…' : 'Mark COD Collected'}
                        </Button>
                      )}
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={() => navigate(`/listings/approvals/${r.id}`)}
                        className="gap-1 text-xs"
                      >
                        <Eye className="w-3.5 h-3.5" /> View Details
                      </Button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      ) : loading ? (
        <Card>
          <CardContent className="p-12 text-center text-sm text-slate-500">
            Loading verification submissions...
          </CardContent>
        </Card>
      ) : filteredPending.length === 0 ? (
        <Card>
          <EmptyState
            icon={CheckCircle2}
            title={items.length === 0 ? 'All submitted devices have been verified' : 'No submissions match your search'}
            message="Users submitting their IMEI number and purchase invoice PDF from the Android app appear here automatically."
          />
        </Card>
      ) : (
        <Card className="overflow-hidden border-slate-200/90">
          <div className="border-b border-slate-100 bg-slate-50/70 px-5 py-3 flex items-center justify-between">
            <div className="text-xs font-bold text-slate-800">
              Pending Submissions ({filteredPending.length})
            </div>
            <span className="text-[11px] text-slate-500">Click &ldquo;View Details&rdquo; to inspect IMEI, Invoice PDF &amp; Approve/Reject</span>
          </div>

          <div className="overflow-x-auto">
            <Table>
              <thead>
                <tr>
                  <Th>Customer Unique ID</Th>
                  <Th>Name &amp; Contact (Gmail / Phone)</Th>
                  <Th>Device &amp; IMEI Number</Th>
                  <Th>Uploaded Proof</Th>
                  <Th>Rent / Price</Th>
                  <Th>Submitted</Th>
                  <Th className="text-right">Action</Th>
                </tr>
              </thead>
              <tbody>
                {filteredPending.map((it) => {
                  const uid = it.user_code || `PR-USR-${String(it.lender_id || '').toUpperCase().slice(0, 8)}`;
                  const invoiceHref = resolveUrl(it.invoice_pdf_url);
                  const boxHref = resolveUrl(it.box_photo_url);

                  return (
                    <tr key={it.id} className="hover:bg-slate-50/80 transition-colors">
                      <Td>
                        <div className="inline-flex items-center gap-1.5 rounded-lg border border-indigo-200 bg-indigo-50 px-2.5 py-1 font-mono text-xs font-bold text-indigo-800">
                          <span>{uid}</span>
                          <button
                            type="button"
                            onClick={() => copyUniqueId(uid)}
                            className="text-indigo-500 hover:text-indigo-900"
                            title="Copy Unique ID"
                          >
                            {copiedId === uid ? <Check className="h-3 w-3 text-emerald-600" /> : <Copy className="h-3 w-3" />}
                          </button>
                        </div>
                        {it.parcel_tag && (
                          <div className="mt-1 font-mono text-[10px] text-slate-400">{it.parcel_tag}</div>
                        )}
                      </Td>

                      <Td>
                        <div className="flex items-center gap-1.5 text-xs font-bold text-slate-900">
                          <User className="h-3.5 w-3.5 text-slate-400 shrink-0" />
                          <span>{it.lender_name || '—'}</span>
                        </div>
                        <div className="mt-1 flex items-center gap-1.5 text-[11px] text-slate-600">
                          <Mail className="h-3 w-3 text-slate-400 shrink-0" />
                          <span>{it.lender_email || '—'}</span>
                        </div>
                        <div className="mt-0.5 flex items-center gap-1.5 font-mono text-[11px] text-slate-600">
                          <Phone className="h-3 w-3 text-slate-400 shrink-0" />
                          <span>{it.lender_phone || '—'}</span>
                        </div>
                      </Td>

                      <Td>
                        <div className="text-xs font-bold text-slate-900">{it.brand} {it.model}</div>
                        <div className="mt-1 inline-flex items-center gap-1 rounded bg-slate-100 px-2 py-0.5 font-mono text-[11px] font-semibold text-slate-800">
                          IMEI: {it.imei}
                        </div>
                      </Td>

                      <Td>
                        <div className="flex flex-wrap items-center gap-1.5">
                          {invoiceHref ? (
                            <Badge variant="info" className="gap-1">
                              <FileText className="h-3 w-3" /> Invoice PDF Ready
                            </Badge>
                          ) : (
                            <Badge variant="outline">No Invoice PDF</Badge>
                          )}
                          {boxHref && (
                            <Badge variant="success" className="gap-1">
                              <ShieldCheck className="h-3 w-3" /> Box Photo
                            </Badge>
                          )}
                        </div>
                      </Td>

                      <Td>
                        <div className="text-xs font-black text-emerald-700">{inr(it.base_monthly_rent)}/mo</div>
                        <div className="text-[11px] text-slate-500">Invoice {inr(it.purchase_price)}</div>
                      </Td>

                      <Td className="text-xs text-slate-600">
                        {fmtDate(it.created_at)}
                      </Td>

                      <Td className="text-right">
                        <Button
                          size="sm"
                          onClick={() => navigate(`/listings/approvals/${it.id}`)}
                          className="gap-1.5 text-xs font-bold bg-slate-900 hover:bg-slate-800"
                        >
                          <Eye className="h-3.5 w-3.5" />
                          View Details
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
    </div>
  );
}
