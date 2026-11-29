import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  CheckSquare, Search, CheckCircle2, XCircle,
  ExternalLink, Smartphone, ShieldCheck, User,
  RotateCcw, Truck, Banknote, MapPin
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input, Badge } from '@/components/ui/basic';
import { PageHeader } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';

type PendingBoxItem = {
  id: string;
  brand: string;
  model: string;
  imei: string;
  box_photo_url?: string | null;
  box_verification_status: string;
  box_verification_note?: string | null;
  base_monthly_rent: number | string;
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
  bank_account_no?: string | null;
};

type FaultyReturn = {
  id: string;
  brand: string;
  model: string;
  lender_name?: string;
  return_status?: string | null;
  return_reason?: string | null;
  return_recipient?: string | null;
  return_phone?: string | null;
  return_address?: string | null;
  return_city?: string | null;
  return_state?: string | null;
  return_pincode?: string | null;
  return_cod_amount?: number | string | null;
  return_cod_status?: string | null;
  return_waybill?: string | null;
  return_booked_at?: string | null;
};

const emptyReturnForm = {
  recipient: '', phone: '', address: '', landmark: '', city: 'Mumbai', state: 'Maharashtra', pincode: ''
};

const returnStatusBadge = (s?: string | null) => {
  switch (s) {
    case 'booked': return { variant: 'info' as const, label: 'Return booked' };
    case 'awaiting_address': return { variant: 'warning' as const, label: 'Address needed' };
    case 'booking_failed': return { variant: 'danger' as const, label: 'Booking failed' };
    case 'delivered': return { variant: 'success' as const, label: 'Delivered' };
    default: return { variant: 'outline' as const, label: s || '—' };
  }
};

const inr = (n: number | string | null | undefined) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

function resolveUrl(url?: string | null) {
  if (!url) return null;
  if (/^https?:\/\//i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

export function ApprovalsPage() {
  const toast = useToast();
  const [items, setItems] = useState<PendingBoxItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [query, setQuery] = useState('');
  const [selected, setSelected] = useState<PendingBoxItem | null>(null);

  // Audit form state
  const [auditNote, setAuditNote] = useState('');
  const [grade, setGrade] = useState('excellent');
  const [acting, setActing] = useState(false);
  const [resultFeedback, setResultFeedback] = useState<any>(null);

  // Faulty return (COD) form used when the admin rejects a device
  const [showReturnForm, setShowReturnForm] = useState(false);
  const [codAmount, setCodAmount] = useState('99');
  const [ret, setRet] = useState(emptyReturnForm);
  const [faultyReturns, setFaultyReturns] = useState<FaultyReturn[]>([]);
  const [collecting, setCollecting] = useState('');

  const loadReturns = useCallback(async () => {
    try {
      const r = await api.get('/api/v1/admin/listings');
      const rows = Array.isArray(r.data) ? r.data : [];
      setFaultyReturns(rows.filter((x: FaultyReturn) => x.return_status));
    } catch {
      /* returns list is optional */
    }
  }, []);

  async function markCodCollected(listingId: string) {
    setCollecting(listingId);
    try {
      await api.post(`/api/v1/admin/listings/${listingId}/return-cod`);
      await loadReturns();
      toast.success('COD marked as collected');
    } catch (e: any) {
      toast.error('COD update failed', e?.response?.data?.error || 'Could not mark COD as collected');
    } finally {
      setCollecting('');
    }
  }

  const load = useCallback(async (silent = false) => {
    if (!silent) setLoading(true);
    setError('');
    try {
      const r = await api.get('/api/v1/admin/box/pending');
      const data = Array.isArray(r.data) ? r.data : [];
      setItems(data);
      setSelected((prev) => {
        if (!data.length) return null;
        if (prev) {
          const match = data.find((x: PendingBoxItem) => x.id === prev.id);
          if (match) return match;
        }
        return data[0];
      });
      await loadReturns();
    } catch (e: any) {
      if (!silent) {
        setError(e?.response?.data?.error || e.message || 'Failed to load box approvals');
      }
    } finally {
      if (!silent) setLoading(false);
    }
  }, [loadReturns]);

  useEffect(() => {
    void load(false);
  }, [load]);

  usePoll(() => load(true), [load], { interval: 20000 });

  useEffect(() => {
    return onSyncEvent(SYNC_EVENTS.listingUpdated, () => {
      void load(true);
    });
  }, [load]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return items.filter((it) => {
      if (!q) return true;
      return (
        it.brand?.toLowerCase().includes(q) ||
        it.model?.toLowerCase().includes(q) ||
        it.imei?.toLowerCase().includes(q) ||
        it.parcel_tag?.toLowerCase().includes(q) ||
        it.lender_name?.toLowerCase().includes(q)
      );
    });
  }, [items, query]);

  async function handleAuditAction(actionStatus: 'approved' | 'rejected' | 'needs_reupload') {
    if (!selected) return;
    if (actionStatus === 'rejected') {
      const cleanPhone = ret.phone.trim().replace(/\D/g, '');
      if (ret.address.trim().length < 5) {
        toast.warning('Return address required', 'Please enter at least 5 characters for the street address.');
        return;
      }
      if (!/^\d{6}$/.test(ret.pincode.trim())) {
        toast.warning('Valid pincode required', 'Please enter a 6-digit pincode for the COD return shipment.');
        return;
      }
      if (cleanPhone.length !== 10) {
        toast.warning('Valid phone required', 'Please enter a 10-digit mobile number for the courier.');
        return;
      }
    }
    setActing(true);
    setResultFeedback(null);
    try {
      const r = await api.post(`/api/v1/admin/listings/${selected.id}/box-verification`, {
        status: actionStatus,
        note: auditNote || `Verified condition: ${grade}.`,
        ...(actionStatus === 'rejected'
          ? {
              cod_amount: Number(codAmount) || 0,
              return: {
                recipient: ret.recipient.trim() || null,
                phone: ret.phone.trim() || null,
                address: ret.address.trim(),
                landmark: ret.landmark.trim() || null,
                city: ret.city.trim() || null,
                state: ret.state.trim() || null,
                pincode: ret.pincode.trim()
              }
            }
          : {})
      });

      if (actionStatus === 'approved') {
        await api.post(`/api/v1/admin/listings/${selected.id}/moderate`, { status: 'active' }).catch(() => {});
      }

      setResultFeedback(r.data);
      setAuditNote('');
      if (actionStatus === 'rejected') setShowReturnForm(false);
      toast.success(
        actionStatus === 'approved'
          ? 'Device approved & activated'
          : actionStatus === 'needs_reupload'
            ? 'Re-upload requested'
            : 'Device rejected & COD return queued',
        r.data?.message
      );
      setTimeout(() => {
        void load(true);
      }, 1000);
    } catch (e: any) {
      toast.error('Audit action failed', e?.response?.data?.error || 'Action failed');
    } finally {
      setActing(false);
    }
  }

  function startReject() {
    if (!selected) return;
    setRet({
      ...emptyReturnForm,
      recipient: selected.lender_name || '',
      phone: (selected.lender_phone || '').replace(/\D/g, '').slice(0, 10)
    });
    setShowReturnForm(true);
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Original Box & IMEI Verification Audit"
        description="Mandatory P0 verification: inspect original phone box photos and verify IMEI before activating the listing."
        actions={(
          <div className="flex items-center gap-2">
            {error && <span className="text-xs text-red-600">{error}</span>}
            <Badge variant="warning" className="text-xs px-3 py-1 font-semibold">
              {items.length} Submissions Pending
            </Badge>
            <Button variant="outline" size="sm" onClick={() => void load(false)} className="gap-1.5">
              <RotateCcw className="w-3.5 h-3.5" /> Refresh
            </Button>
          </div>
        )}
      />

      {resultFeedback && (
        <div className="p-4 bg-emerald-50 border border-emerald-200 rounded-xl text-emerald-900 text-sm flex items-start gap-3">
          <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
          <div>
            <div className="font-semibold">{resultFeedback.message || 'Audit action completed successfully!'}</div>
            {resultFeedback.payout_initiated && (
              <div className="text-xs text-emerald-700 mt-1">
                💰 Payout of {inr(resultFeedback.payout_initiated.amount)} has been scheduled for lender.
              </div>
            )}
            {resultFeedback.return_shipment && (
              <div className="text-xs text-emerald-700 mt-1">
                📦 Return courier order generated! Waybill AWB: {resultFeedback.return_shipment.waybill}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Main Inspection Split Workstation */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* Left Column: Submissions Queue */}
        <div className="lg:col-span-5 space-y-3">
          <Card>
            <CardContent className="p-3">
              <div className="relative">
                <Search className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
                <Input
                  placeholder="Search IMEI, model, lender..."
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  className="pl-9 h-9 text-xs"
                />
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardContent className="p-0 max-h-[calc(100vh-280px)] overflow-y-auto divide-y divide-slate-100">
              {loading ? (
                <div className="p-8 text-center text-slate-500 text-sm">Loading audit queue...</div>
              ) : !filtered.length ? (
                <div className="p-8 text-center text-slate-500 text-sm">
                  {items.length === 0 ? '🎉 All submitted boxes have been verified!' : 'No submissions match your search.'}
                </div>
              ) : (
                filtered.map((it) => {
                  const isSel = selected?.id === it.id;
                  return (
                    <button
                      key={it.id}
                      onClick={() => { setSelected(it); setResultFeedback(null); }}
                      className={`w-full text-left p-4 transition-all flex items-start gap-3 ${
                        isSel ? 'bg-emerald-50/70 border-l-4 border-emerald-600' : 'hover:bg-slate-50'
                      }`}
                    >
                      <div className="w-12 h-12 rounded-lg bg-slate-100 border overflow-hidden shrink-0 flex items-center justify-center">
                        {it.box_photo_url ? (
                          <img src={resolveUrl(it.box_photo_url) || ''} alt="box" className="w-full h-full object-cover" />
                        ) : (
                          <Smartphone className="w-5 h-5 text-slate-400" />
                        )}
                      </div>
                      <div className="flex-1 min-w-0">
                        <div className="flex items-center justify-between">
                          <span className="font-semibold text-sm text-slate-900 truncate">
                            {it.brand} {it.model}
                          </span>
                          <span className="text-xs font-bold text-emerald-700">{inr(it.base_monthly_rent)}/mo</span>
                        </div>
                        <div className="text-xs text-slate-500 font-mono mt-0.5 truncate">
                          IMEI: {it.imei}
                        </div>
                        <div className="flex items-center justify-between text-[11px] text-slate-400 mt-1">
                          <span>{it.lender_name || 'Lender'}</span>
                          <span className="font-mono">{it.parcel_tag || ''}</span>
                        </div>
                      </div>
                    </button>
                  );
                })
              )}
            </CardContent>
          </Card>
        </div>

        {/* Right Column: In-depth Verification Workstation */}
        <div className="lg:col-span-7">
          {selected ? (
            <Card className="shadow-sm border-slate-200">
              <CardContent className="p-6 space-y-6">
                {/* Header */}
                <div className="flex items-start justify-between border-b pb-4">
                  <div>
                    <div className="flex items-center gap-2">
                      <h3 className="text-xl font-bold text-slate-900">{selected.brand} {selected.model}</h3>
                      <Badge variant="warning">Awaiting Quality Audit</Badge>
                    </div>
                    <div className="text-xs text-slate-500 font-mono mt-1 flex items-center gap-2">
                      <span>Parcel Tag: <strong className="text-slate-800">{selected.parcel_tag || selected.id.slice(0, 8).toUpperCase()}</strong></span>
                      <span>•</span>
                      <span>Submitted: {new Date(selected.created_at).toLocaleDateString('en-IN')}</span>
                    </div>
                  </div>
                </div>

                {/* Box Photo Zoom Viewport */}
                <div>
                  <div className="flex items-center justify-between mb-2">
                    <label className="text-xs font-semibold text-slate-500 uppercase tracking-wide flex items-center gap-1.5">
                      <ShieldCheck className="w-4 h-4 text-emerald-600" />
                      Original Box IMEI Sticker Photo
                    </label>
                    {selected.box_photo_url && (
                      <a
                        href={resolveUrl(selected.box_photo_url) || ''}
                        target="_blank"
                        rel="noreferrer"
                        className="text-xs text-emerald-600 hover:text-emerald-700 font-medium flex items-center gap-1"
                      >
                        <ExternalLink className="w-3.5 h-3.5" /> Full Resolution (Zoom)
                      </a>
                    )}
                  </div>

                  <div className="w-full aspect-video bg-slate-900 rounded-xl overflow-hidden border border-slate-200 flex items-center justify-center relative shadow-inner">
                    {selected.box_photo_url ? (
                      <img
                        src={resolveUrl(selected.box_photo_url) || ''}
                        alt="Original Box Proof"
                        className="max-h-full max-w-full object-contain"
                      />
                    ) : (
                      <span className="text-slate-400 text-sm">No photo provided</span>
                    )}
                    <div className="absolute top-3 left-3 bg-slate-900/80 backdrop-blur-sm text-white px-3 py-1 rounded-md text-xs font-mono">
                      Declared IMEI: <strong className="text-emerald-400">{selected.imei}</strong>
                    </div>
                  </div>
                </div>

                {/* Audit Checklist & Verification Metadata */}
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 bg-slate-50 p-4 rounded-xl border border-slate-200 text-xs">
                  <div>
                    <div className="text-slate-500 font-medium">Declared IMEI</div>
                    <div className="font-mono font-bold text-slate-900 mt-0.5">{selected.imei}</div>
                  </div>
                  <div>
                    <div className="text-slate-500 font-medium">Lender Stated Condition</div>
                    <div className="font-semibold text-slate-900 mt-0.5 capitalize">{selected.condition_grade || 'Good'}</div>
                  </div>
                  <div>
                    <div className="text-slate-500 font-medium">Original Invoice Price</div>
                    <div className="font-semibold text-slate-900 mt-0.5">{inr(selected.purchase_price)}</div>
                  </div>
                  <div>
                    <div className="text-slate-500 font-medium">Base Monthly Rent</div>
                    <div className="font-bold text-emerald-700 mt-0.5">{inr(selected.base_monthly_rent)}/mo</div>
                  </div>
                </div>

                {/* Lender & Payout Destination Details */}
                <div className="p-4 border border-slate-200 rounded-xl space-y-2 bg-white text-xs">
                  <div className="font-semibold text-slate-900 text-sm flex items-center gap-1.5">
                    <User className="w-4 h-4 text-slate-500" />
                    Lender Payout Destination
                  </div>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 pt-1">
                    <div>Lender: <strong>{selected.lender_name || 'N/A'}</strong></div>
                    <div>Phone: <strong>{selected.lender_phone || 'N/A'}</strong></div>
                    <div>UPI ID: <strong className="font-mono text-emerald-700">{selected.upi_id || 'Not set'}</strong></div>
                    <div>Bank A/C: <strong className="font-mono">{selected.bank_account_no || 'Not set'}</strong></div>
                  </div>
                </div>

                {/* Faulty return result / COD summary */}
                {resultFeedback && (
                  <div className="p-4 rounded-xl border bg-emerald-50 border-emerald-200 text-xs space-y-1">
                    <div className="font-semibold text-emerald-800 flex items-center gap-1.5">
                      <Truck className="w-4 h-4" /> {resultFeedback.message}
                    </div>
                    {resultFeedback.return_shipment && (
                      <div className="text-slate-700">
                        AWB: <strong className="font-mono">{resultFeedback.return_shipment.waybill || 'pending'}</strong>
                        {' · '}COD: <strong>{inr(resultFeedback.return_shipment.cod_amount)}</strong>
                        {' · '}status: <span className="capitalize">{resultFeedback.return_shipment.status}</span>
                      </div>
                    )}
                  </div>
                )}

                {/* Audit Controls & Decision Action Form */}
                <div className="border-t pt-5 space-y-4">
                  <h4 className="font-semibold text-slate-900 text-sm">Quality Audit Decision</h4>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                      <label className="text-xs font-medium text-slate-600 block mb-1">
                        Inspector Verified Condition Grade
                      </label>
                      <select
                        value={grade}
                        onChange={(e) => setGrade(e.target.value)}
                        className="w-full h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
                      >
                        <option value="pristine">Pristine (Flawless, like-new)</option>
                        <option value="excellent">Excellent (Barely visible micro-wear)</option>
                        <option value="good">Good (Light visible scratches, 100% working)</option>
                        <option value="fair">Fair (Noticeable cosmetic marks)</option>
                      </select>
                    </div>

                    <div>
                      <label className="text-xs font-medium text-slate-600 block mb-1">
                        Audit Note / Remarks (Shared with Lender)
                      </label>
                      <Input
                        placeholder="E.g. Original IMEI sticker verified."
                        value={auditNote}
                        onChange={(e) => setAuditNote(e.target.value)}
                      />
                    </div>
                  </div>

                  {/* Faulty return + COD form (shown on Reject & Return) */}
                  {showReturnForm && (
                    <div className="border border-rose-200 bg-rose-50 rounded-xl p-4 space-y-3">
                      <div className="flex items-center justify-between gap-2">
                        <div className="text-xs font-semibold text-rose-700 flex items-center gap-1.5">
                          <Banknote className="w-4 h-4" />
                          Faulty phone → return to user, delivery charge collected as COD
                        </div>
                        <label className="flex items-center gap-1.5 text-xs text-slate-600 font-medium">
                          <input
                            type="checkbox"
                            checked
                            readOnly
                            className="accent-rose-600"
                          />
                          COD return shipment
                        </label>
                      </div>

                      <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                        <div>
                          <label className="text-xs font-medium text-slate-600 block mb-1">COD amount (₹, paid on delivery)</label>
                          <Input
                            type="number"
                            min={0}
                            max={5000}
                            value={codAmount}
                            onChange={(e) => setCodAmount(e.target.value)}
                            className="h-10"
                          />
                        </div>
                        <div>
                          <label className="text-xs font-medium text-slate-600 block mb-1">Receiver name</label>
                          <Input
                            value={ret.recipient}
                            onChange={(e) => setRet({ ...ret, recipient: e.target.value })}
                            className="h-10"
                          />
                        </div>
                        <div>
                          <label className="text-xs font-medium text-slate-600 block mb-1">Receiver phone</label>
                          <Input
                            value={ret.phone}
                            onChange={(e) => setRet({ ...ret, phone: e.target.value.replace(/\D/g, '').slice(0, 10) })}
                            className="h-10"
                          />
                        </div>
                      </div>

                      <div>
                        <label className="text-xs font-medium text-slate-600 block mb-1">Return address (flat/house, street)</label>
                        <Input
                          placeholder="e.g. 402 Lotus Residency, Link Road"
                          value={ret.address}
                          onChange={(e) => setRet({ ...ret, address: e.target.value })}
                          className="h-10"
                        />
                      </div>

                      <div className="grid grid-cols-1 sm:grid-cols-4 gap-3">
                        <div>
                          <label className="text-xs font-medium text-slate-600 block mb-1">Landmark</label>
                          <Input
                            value={ret.landmark}
                            onChange={(e) => setRet({ ...ret, landmark: e.target.value })}
                            className="h-10"
                          />
                        </div>
                        <div>
                          <label className="text-xs font-medium text-slate-600 block mb-1">City</label>
                          <Input
                            value={ret.city}
                            onChange={(e) => setRet({ ...ret, city: e.target.value })}
                            className="h-10"
                          />
                        </div>
                        <div>
                          <label className="text-xs font-medium text-slate-600 block mb-1">State</label>
                          <Input
                            value={ret.state}
                            onChange={(e) => setRet({ ...ret, state: e.target.value })}
                            className="h-10"
                          />
                        </div>
                        <div>
                          <label className="text-xs font-medium text-slate-600 block mb-1">Pincode</label>
                          <Input
                            value={ret.pincode}
                            onChange={(e) => setRet({ ...ret, pincode: e.target.value.replace(/\D/g, '').slice(0, 6) })}
                            className="h-10"
                          />
                        </div>
                      </div>

                      <div className="flex items-center justify-end gap-2 pt-1">
                        <Button
                          type="button"
                          variant="ghost"
                          size="sm"
                          disabled={acting}
                          onClick={() => setShowReturnForm(false)}
                        >
                          Cancel
                        </Button>
                        <Button
                          type="button"
                          variant="destructive"
                          size="sm"
                          disabled={acting}
                          onClick={() => handleAuditAction('rejected')}
                          className="gap-1.5"
                        >
                          <XCircle className="w-3.5 h-3.5" />
                          {acting ? 'Booking return…' : `Confirm & book COD return${codAmount ? ` (₹${Number(codAmount) || 0})` : ''}`}
                        </Button>
                      </div>
                    </div>
                  )}

                  <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
                    <div className="text-xs text-slate-500">
                      Approving activates listing on marketplace and dispatches 1st month rent payout to lender.
                    </div>
                    <div className="flex items-center gap-2">
                      <Button
                        type="button"
                        variant="destructive"
                        disabled={acting || showReturnForm}
                        onClick={startReject}
                        className="gap-1.5"
                      >
                        <XCircle className="w-4 h-4" /> Reject &amp; Return
                      </Button>
                      <Button
                        type="button"
                        variant="outline"
                        disabled={acting}
                        onClick={() => handleAuditAction('needs_reupload')}
                      >
                        Request Re-upload
                      </Button>
                      <Button
                        type="button"
                        disabled={acting}
                        onClick={() => handleAuditAction('approved')}
                        className="bg-emerald-600 hover:bg-emerald-700 gap-1.5"
                      >
                        <CheckCircle2 className="w-4 h-4" /> Approve
                      </Button>
                    </div>
                  </div>
                </div>
              </CardContent>
            </Card>
          ) : (
            <Card>
              <CardContent className="p-12 text-center text-slate-400">
                <CheckSquare className="w-12 h-12 mx-auto mb-3 opacity-30" />
                <p className="text-sm font-medium">Select a submission from the queue to start quality audit</p>
              </CardContent>
            </Card>
          )}
        </div>
      </div>

      {/* Faulty returns — COD collected from the receiver on delivery */}
      <Card className="shadow-sm border-slate-200">
        <CardContent className="p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="font-semibold text-slate-900 flex items-center gap-2 text-sm">
              <Truck className="w-4 h-4 text-rose-600" />
              Faulty returns (delivery charge collected as COD)
            </h3>
            <Badge variant="info">{faultyReturns.length}</Badge>
          </div>
          {faultyReturns.length === 0 ? (
            <p className="text-xs text-slate-400">No faulty returns yet — reject a device from the audit queue to send it back COD.</p>
          ) : (
            <div className="space-y-2">
              {faultyReturns.map((r) => (
                <div
                  key={r.id}
                  className="flex flex-wrap items-center justify-between gap-3 border border-slate-200 rounded-lg px-3 py-2.5 text-xs bg-white"
                >
                  <div className="min-w-0 space-y-0.5">
                    <div className="font-semibold text-slate-800">
                      {r.brand} {r.model}
                      <span className="text-slate-400 font-mono font-normal"> · {r.id.slice(0, 8).toUpperCase()}</span>
                    </div>
                    <div className="text-slate-500 flex items-center gap-1">
                      <MapPin className="w-3 h-3" />
                      {r.return_recipient || '—'}
                      {r.return_address ? `, ${r.return_address}` : ''}
                      {r.return_pincode ? ` · ${r.return_pincode}` : ''}
                    </div>
                    <div className="text-slate-500">{r.return_reason || 'Phone found faulty'}</div>
                  </div>
                  <div className="flex items-center gap-4">
                    <div className="text-right">
                      <Badge {...returnStatusBadge(r.return_status)} />
                      <div className="mt-1 text-slate-600">
                        AWB <strong className="font-mono">{r.return_waybill || '—'}</strong>
                      </div>
                      <div className="font-semibold text-slate-800">
                        COD {inr(r.return_cod_amount)}
                        <span className={r.return_cod_status === 'collected' ? 'text-emerald-600' : 'text-amber-600'}>
                          {' · '}{r.return_cod_status === 'collected' ? 'collected' : 'pending'}
                        </span>
                      </div>
                    </div>
                    {r.return_cod_status === 'pending' && (
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={collecting === r.id}
                        onClick={() => markCodCollected(r.id)}
                        className="gap-1.5"
                      >
                        <Banknote className="w-3.5 h-3.5" />
                        {collecting === r.id ? 'Saving…' : 'Mark COD collected'}
                      </Button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
