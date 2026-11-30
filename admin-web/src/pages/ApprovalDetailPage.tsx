import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  AlertCircle, ArrowLeft, Banknote, Check, CheckCircle2, Coins, Copy,
  Download, ExternalLink, FileText, Mail, MapPin, Phone, RefreshCw,
  RotateCcw, ShieldCheck, Smartphone, Truck, UserCheck, XCircle,
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { emitLocalSync, onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Badge, Input } from '@/components/ui/basic';
import { Button } from '@/components/ui/Button';
import { Card, CardContent } from '@/components/ui/Card';
import { PageHeader, Skeleton } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';
import { cn } from '@/lib/utils';

type VerificationDetail = {
  id: string;
  parcel_tag?: string;
  user_code?: string;
  brand: string;
  model: string;
  imei: string;
  serial_number?: string | null;
  purchase_date?: string | null;
  purchase_price: number | string;
  condition_grade: string;
  base_monthly_rent: number | string;
  rental_months?: number;
  storage_gb?: number | string | null;
  battery_health_pct?: number | string | null;
  photos?: string[];
  box_photo_url?: string | null;
  invoice_pdf_url?: string | null;
  box_verification_status: string;
  box_verification_note?: string | null;
  box_verified_at?: string | null;
  status: string;
  agreement_accepted?: boolean;
  agreement_signer_name?: string | null;
  created_at: string;
  updated_at?: string;
  lender_id: string;
  lender_name?: string;
  lender_email?: string;
  lender_phone?: string;
  kyc_status?: string;
  upi_id?: string;
  bank_name?: string;
  bank_account_no?: string;
  ifsc_code?: string;
  origin_address?: {
    recipient: string;
    phone: string;
    address: string;
    landmark: string;
    city: string;
    state: string;
    pincode: string;
    formatted_address: string;
    has_dispatchable_address: boolean;
  };
  return_status?: string | null;
  return_reason?: string | null;
  return_waybill?: string | null;
  return_cod_amount?: number | string | null;
  return_booked_at?: string | null;
};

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
  if (/^(https?:\/\/|data:)/i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

function isPdfUrl(url?: string | null) {
  if (!url) return false;
  return /\.pdf($|\?)/i.test(url) || url.toLowerCase().includes('application/pdf');
}

export function ApprovalDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const toast = useToast();

  const [detail, setDetail] = useState<VerificationDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [copiedKey, setCopiedKey] = useState<string | null>(null);

  const [grade, setGrade] = useState('excellent');
  const [auditNote, setAuditNote] = useState('');
  const [acting, setActing] = useState(false);

  const [showRejectPanel, setShowRejectPanel] = useState(false);
  const [codAmount, setCodAmount] = useState('0');
  const [retForm, setRetForm] = useState({
    recipient: '',
    phone: '',
    address: '',
    landmark: '',
    city: 'Mumbai',
    state: 'Maharashtra',
    pincode: '',
  });
  const [actionResult, setActionResult] = useState<any>(null);

  const loadDetail = useCallback(async (silent = false) => {
    if (!id) return;
    if (!silent) setLoading(true);
    setError('');
    try {
      const r = await api.get(`/api/v1/admin/listings/${id}/verification`);
      const d = r.data as VerificationDetail;
      setDetail(d);
      if (!silent) {
        setGrade(d.condition_grade || 'excellent');
        const orig = d.origin_address;
        setRetForm({
          recipient: orig?.recipient || d.lender_name || '',
          phone: (orig?.phone || d.lender_phone || '').replace(/\D/g, '').slice(-10),
          address: orig?.address || '',
          landmark: orig?.landmark || '',
          city: orig?.city || 'Mumbai',
          state: orig?.state || 'Maharashtra',
          pincode: orig?.pincode || '',
        });
      }
    } catch (e: any) {
      if (!silent) {
        setError(e?.response?.data?.error || 'Could not load device verification details');
      }
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    void loadDetail(false);
  }, [loadDetail]);

  useEffect(() => {
    return onSyncEvent(SYNC_EVENTS.listingUpdated, (payload) => {
      if (!payload?.id || payload.id === id) void loadDetail(true);
    });
  }, [id, loadDetail]);

  function copyValue(val: string, key: string, label: string) {
    if (!val) return;
    navigator.clipboard.writeText(val).then(() => {
      setCopiedKey(key);
      toast.success('Copied', `${label} copied to clipboard.`);
      window.setTimeout(() => setCopiedKey(null), 1800);
    });
  }

  async function handleDecision(actionStatus: 'approved' | 'rejected' | 'needs_reupload') {
    if (!detail) return;
    if (actionStatus === 'rejected') {
      const cleanPhone = retForm.phone.trim().replace(/\D/g, '');
      if (retForm.address.trim().length < 5) {
        toast.warning('Return address required', 'Enter at least 5 characters for the owner return street address.');
        return;
      }
      if (!/^\d{6}$/.test(retForm.pincode.trim())) {
        toast.warning('Valid pincode required', 'Enter a 6-digit Indian pincode.');
        return;
      }
      if (cleanPhone.length !== 10) {
        toast.warning('Valid mobile number required', 'Enter a 10-digit mobile number for the return delivery.');
        return;
      }
    }

    setActing(true);
    setActionResult(null);
    try {
      const res = await api.post(`/api/v1/admin/listings/${detail.id}/box-verification`, {
        status: actionStatus,
        note: auditNote.trim() || `Verified condition: ${grade}.`,
        ...(actionStatus === 'rejected'
          ? {
              cod_amount: Number(codAmount) || 0,
              return: {
                recipient: retForm.recipient.trim() || detail.lender_name,
                phone: retForm.phone.trim(),
                address: retForm.address.trim(),
                landmark: retForm.landmark.trim() || null,
                city: retForm.city.trim(),
                state: retForm.state.trim(),
                pincode: retForm.pincode.trim(),
              },
            }
          : {}),
      });

      if (actionStatus === 'approved') {
        await api.post(`/api/v1/admin/listings/${detail.id}/moderate`, { status: 'active' }).catch(() => {});
      }

      setActionResult(res.data);
      setShowRejectPanel(false);
      emitLocalSync(SYNC_EVENTS.listingUpdated, { id: detail.id });
      emitLocalSync(SYNC_EVENTS.dashboardInvalidated, { entity: 'device_verification' });
      toast.success(
        actionStatus === 'approved'
          ? 'Device Approved & Monthly Rent Activated'
          : actionStatus === 'needs_reupload'
            ? 'Proof Re-upload Requested'
            : 'Device Rejected & Returning to User',
        res.data?.message
      );
      await loadDetail(true);
    } catch (e: any) {
      toast.error('Verification action failed', e?.response?.data?.error || 'Could not save verification decision.');
    } finally {
      setActing(false);
    }
  }

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-10 w-64" />
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          <Skeleton className="h-80 lg:col-span-5" />
          <Skeleton className="h-80 lg:col-span-7" />
        </div>
      </div>
    );
  }

  if (error || !detail) {
    return (
      <div className="space-y-4">
        <Button variant="outline" size="sm" onClick={() => navigate('/listings/approvals')} className="gap-1.5">
          <ArrowLeft className="h-4 w-4" /> Back to Device Verification
        </Button>
        <Card className="border-rose-200 bg-rose-50/70">
          <CardContent className="p-6 flex items-center gap-3 text-rose-900">
            <AlertCircle className="h-5 w-5 text-rose-600 shrink-0" />
            <div>
              <div className="font-bold text-sm">Could not load submission details</div>
              <div className="text-xs opacity-85 mt-0.5">{error || 'Listing record was not found.'}</div>
            </div>
          </CardContent>
        </Card>
      </div>
    );
  }

  const invoiceUrl = resolveUrl(detail.invoice_pdf_url);
  const boxPhotoUrl = resolveUrl(detail.box_photo_url);
  const invoiceIsPdf = isPdfUrl(detail.invoice_pdf_url);
  const isApproved = detail.box_verification_status === 'approved';
  const isRejected = detail.box_verification_status === 'rejected' || detail.status === 'rejected';
  const userCode = detail.user_code || `PR-USR-${String(detail.lender_id || '').toUpperCase().slice(0, 8)}`;

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Device Verification • Detailed Audit"
        title={`${detail.brand} ${detail.model}`}
        description={`Verify IMEI number, inspect uploaded Phone Invoice PDF, and approve monthly rent payouts or reject & return device to ${detail.lender_name || 'owner'}.`}
        actions={(
          <div className="flex flex-wrap items-center gap-2">
            <Button variant="outline" size="sm" onClick={() => navigate('/listings/approvals')} className="gap-1.5">
              <ArrowLeft className="h-3.5 w-3.5" /> Back to Queue
            </Button>
            <Button variant="outline" size="sm" onClick={() => void loadDetail(true)} className="gap-1.5">
              <RefreshCw className="h-3.5 w-3.5" /> Refresh
            </Button>
            {isApproved && (
              <Button size="sm" onClick={() => navigate('/lender-rents')} className="gap-1.5 bg-emerald-600 hover:bg-emerald-700">
                <Coins className="h-3.5 w-3.5" /> Open Phone Lenders
              </Button>
            )}
          </div>
        )}
      >
        <div className="mt-3 flex flex-wrap items-center gap-2 text-xs">
          <Badge variant={isApproved ? 'success' : isRejected ? 'danger' : 'warning'}>
            {isApproved ? 'Approved & Monthly Rent Active' : isRejected ? 'Rejected — Returning to User' : 'Pending Admin Verification'}
          </Badge>
          <span className="inline-flex items-center gap-1 rounded-md border border-indigo-200 bg-indigo-50 px-2.5 py-0.5 font-mono text-[11px] font-bold text-indigo-800">
            {userCode}
          </span>
          <span className="rounded-md border border-slate-200 bg-white px-2.5 py-0.5 font-mono text-[11px] text-slate-600">
            IMEI: <strong className="text-slate-900">{detail.imei}</strong>
          </span>
          <span className="rounded-md border border-slate-200 bg-white px-2.5 py-0.5 font-mono text-[11px] text-slate-600">
            Submitted: {fmtDate(detail.created_at)}
          </span>
        </div>
      </PageHeader>

      {actionResult && (
        <div className={cn(
          'rounded-2xl border p-4 flex items-start justify-between gap-4 text-sm',
          isRejected ? 'border-rose-200 bg-rose-50 text-rose-950' : 'border-emerald-200 bg-emerald-50 text-emerald-950'
        )}>
          <div className="flex items-start gap-3">
            {isRejected ? (
              <Truck className="h-5 w-5 text-rose-600 shrink-0 mt-0.5" />
            ) : (
              <CheckCircle2 className="h-5 w-5 text-emerald-600 shrink-0 mt-0.5" />
            )}
            <div>
              <div className="font-bold text-sm">{actionResult.message}</div>
              {actionResult.return_shipment?.waybill && (
                <div className="text-xs mt-1 font-mono">
                  Return Tracking Ref: <strong>{actionResult.return_shipment.waybill}</strong>
                </div>
              )}
            </div>
          </div>
          {isApproved && (
            <Button size="sm" onClick={() => navigate('/lender-rents')} className="shrink-0 bg-emerald-600 hover:bg-emerald-700 text-xs">
              Manage Monthly Rent →
            </Button>
          )}
        </div>
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12 items-start">
        {/* LEFT COLUMN: Customer Details, IMEI Specs, Lease Financial & Origin Address */}
        <div className="lg:col-span-5 space-y-5">
          {/* Customer Identity Card */}
          <Card className="border-slate-200/90 overflow-hidden">
            <div className="border-b border-slate-100 bg-slate-50/70 px-5 py-3.5 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <UserCheck className="h-4 w-4 text-indigo-600" />
                <h2 className="text-sm font-bold text-slate-900">Customer Details</h2>
              </div>
              <button
                type="button"
                onClick={() => copyValue(userCode, 'uid', 'Unique ID')}
                className="inline-flex items-center gap-1 rounded-md border border-indigo-200 bg-indigo-50 px-2 py-0.5 font-mono text-[11px] font-bold text-indigo-800 hover:bg-indigo-100"
              >
                {userCode}
                {copiedKey === 'uid' ? <Check className="h-3 w-3 text-emerald-600" /> : <Copy className="h-3 w-3" />}
              </button>
            </div>
            <CardContent className="p-5 space-y-3 text-xs">
              <dl className="space-y-2.5">
                <div className="flex justify-between gap-3">
                  <dt className="text-slate-500">Unique ID</dt>
                  <dd className="font-mono font-bold text-indigo-700">{userCode}</dd>
                </div>
                <div className="flex justify-between gap-3">
                  <dt className="text-slate-500">Full Name</dt>
                  <dd className="font-semibold text-slate-900">{detail.lender_name || '—'}</dd>
                </div>
                <div className="flex justify-between gap-3">
                  <dt className="text-slate-500">Gmail / Email</dt>
                  <dd className="inline-flex items-center gap-1.5 font-medium text-slate-800 break-all text-right">
                    <Mail className="h-3.5 w-3.5 text-slate-400 shrink-0" />
                    {detail.lender_email || '—'}
                  </dd>
                </div>
                <div className="flex justify-between gap-3">
                  <dt className="text-slate-500">Phone Number</dt>
                  <dd className="inline-flex items-center gap-1.5 font-mono font-semibold text-slate-900">
                    <Phone className="h-3.5 w-3.5 text-slate-400" />
                    {detail.lender_phone || '—'}
                  </dd>
                </div>
                <div className="flex justify-between gap-3">
                  <dt className="text-slate-500">Payout UPI ID</dt>
                  <dd className="font-mono font-semibold text-emerald-700">{detail.upi_id || 'Not set'}</dd>
                </div>
                {detail.bank_account_no && (
                  <div className="flex justify-between gap-3">
                    <dt className="text-slate-500">Bank Account</dt>
                    <dd className="font-mono text-slate-700">{detail.bank_account_no}</dd>
                  </div>
                )}
              </dl>

              {detail.origin_address && (
                <div className="mt-3 rounded-xl border border-slate-200 bg-slate-50 p-3.5 space-y-1">
                  <div className="flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-wider text-slate-500">
                    <MapPin className="h-3.5 w-3.5 text-rose-500" />
                    Pickup / Return Address (Used if Rejected)
                  </div>
                  <p className="text-xs font-semibold text-slate-900">
                    {detail.origin_address.recipient || detail.lender_name}
                    {detail.origin_address.phone ? ` · ${detail.origin_address.phone}` : ''}
                  </p>
                  <p className="text-xs text-slate-600 leading-relaxed">
                    {detail.origin_address.formatted_address}
                  </p>
                </div>
              )}
            </CardContent>
          </Card>

          {/* Device & IMEI Summary Card */}
          <Card className="border-slate-200/90 overflow-hidden">
            <div className="border-b border-slate-100 bg-slate-50/70 px-5 py-3.5 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <Smartphone className="h-4 w-4 text-emerald-600" />
                <h2 className="text-sm font-bold text-slate-900">Submitted Device &amp; IMEI</h2>
              </div>
              <span className="font-mono text-[11px] font-semibold text-slate-500">{detail.parcel_tag}</span>
            </div>
            <CardContent className="p-5 space-y-4">
              {/* Highlighted IMEI Box */}
              <div className="rounded-xl border border-emerald-200 bg-emerald-50/70 p-3.5 flex items-center justify-between gap-3">
                <div>
                  <div className="text-[10px] font-bold uppercase tracking-wider text-emerald-800">
                    User Declared IMEI Number
                  </div>
                  <div className="mt-0.5 font-mono text-lg font-black tracking-wider text-slate-900">
                    {detail.imei}
                  </div>
                </div>
                <Button
                  type="button"
                  size="sm"
                  variant="outline"
                  onClick={() => copyValue(detail.imei, 'imei', 'IMEI Number')}
                  className="bg-white h-8 text-xs gap-1"
                >
                  {copiedKey === 'imei' ? <Check className="h-3.5 w-3.5 text-emerald-600" /> : <Copy className="h-3.5 w-3.5" />}
                  Copy
                </Button>
              </div>

              <div className="grid grid-cols-2 gap-3 text-xs">
                <div className="rounded-lg border border-slate-200 bg-slate-50/60 p-3">
                  <div className="text-[10px] font-semibold uppercase text-slate-400">Monthly Rent</div>
                  <div className="mt-0.5 text-base font-black text-emerald-700">{inr(detail.base_monthly_rent)}/mo</div>
                </div>
                <div className="rounded-lg border border-slate-200 bg-slate-50/60 p-3">
                  <div className="text-[10px] font-semibold uppercase text-slate-400">Agreement Term</div>
                  <div className="mt-0.5 text-base font-black text-slate-900">{detail.rental_months || 5} Months</div>
                </div>
                <div className="rounded-lg border border-slate-200 bg-slate-50/60 p-3">
                  <div className="text-[10px] font-semibold uppercase text-slate-400">Invoice Value</div>
                  <div className="mt-0.5 font-bold text-slate-900">{inr(detail.purchase_price)}</div>
                </div>
                <div className="rounded-lg border border-slate-200 bg-slate-50/60 p-3">
                  <div className="text-[10px] font-semibold uppercase text-slate-400">Purchase Date</div>
                  <div className="mt-0.5 font-bold text-slate-900">{fmtDate(detail.purchase_date)}</div>
                </div>
              </div>

              <dl className="space-y-2 text-xs border-t border-slate-100 pt-3">
                <div className="flex justify-between">
                  <dt className="text-slate-500">Condition Stated</dt>
                  <dd className="font-semibold capitalize text-slate-900">{detail.condition_grade || 'Excellent'}</dd>
                </div>
                {detail.serial_number && (
                  <div className="flex justify-between">
                    <dt className="text-slate-500">Serial Number</dt>
                    <dd className="font-mono text-slate-800">{detail.serial_number}</dd>
                  </div>
                )}
                {detail.agreement_signer_name && (
                  <div className="flex justify-between">
                    <dt className="text-slate-500">Agreement Consent</dt>
                    <dd className="font-semibold text-emerald-700">Signed by {detail.agreement_signer_name}</dd>
                  </div>
                )}
              </dl>
            </CardContent>
          </Card>
        </div>

        {/* RIGHT COLUMN: Invoice PDF / Proof Viewer & Approve / Reject Workstation */}
        <div className="lg:col-span-7 space-y-5">
          {/* Phone Invoice PDF Viewer Card */}
          <Card className="border-slate-200/90 overflow-hidden">
            <div className="border-b border-slate-100 bg-slate-50/70 px-5 py-3.5 flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <FileText className="h-4 w-4 text-blue-600" />
                <div>
                  <h2 className="text-sm font-bold text-slate-900">Phone Purchase Invoice PDF / Bill Proof</h2>
                  <p className="text-[11px] text-slate-500">Verify invoice price, purchase date, owner name &amp; matching IMEI before approving</p>
                </div>
              </div>
              {invoiceUrl && (
                <div className="flex items-center gap-2">
                  <a
                    href={invoiceUrl}
                    download
                    className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                  >
                    <Download className="h-3.5 w-3.5" /> Download
                  </a>
                  <a
                    href={invoiceUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1 rounded-lg bg-slate-900 px-2.5 py-1.5 text-xs font-semibold text-white hover:bg-slate-800"
                  >
                    <ExternalLink className="h-3.5 w-3.5" /> Open Full View
                  </a>
                </div>
              )}
            </div>

            <CardContent className="p-5">
              {invoiceUrl ? (
                invoiceIsPdf ? (
                  <div className="overflow-hidden rounded-xl border border-slate-200 bg-slate-100">
                    <iframe
                      src={invoiceUrl}
                      title="Phone Invoice PDF"
                      className="h-[460px] w-full bg-white"
                    />
                  </div>
                ) : (
                  <div className="flex items-center justify-center rounded-xl border border-slate-200 bg-slate-900 p-3 max-h-[460px] overflow-hidden">
                    <img
                      src={invoiceUrl}
                      alt="Uploaded Invoice Proof"
                      className="max-h-[420px] max-w-full object-contain rounded-lg"
                    />
                  </div>
                )
              ) : (
                <div className="rounded-xl border border-dashed border-amber-300 bg-amber-50/70 p-8 text-center space-y-2">
                  <FileText className="mx-auto h-8 w-8 text-amber-600" />
                  <div className="text-sm font-bold text-slate-900">Invoice PDF not uploaded yet</div>
                  <p className="text-xs text-slate-600 max-w-md mx-auto">
                    Wait for the user to attach their purchase invoice PDF / bill photo from the Android app, or request re-upload below.
                  </p>
                </div>
              )}
            </CardContent>
          </Card>

          {/* Original Box IMEI Photo (if provided alongside Invoice PDF) */}
          {boxPhotoUrl && (
            <Card className="border-slate-200/90 overflow-hidden">
              <div className="border-b border-slate-100 bg-slate-50/70 px-5 py-3 flex items-center justify-between">
                <span className="inline-flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-slate-600">
                  <ShieldCheck className="h-4 w-4 text-emerald-600" />
                  Original Box IMEI Sticker Photo
                </span>
                <a
                  href={boxPhotoUrl}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-700 hover:underline"
                >
                  <ExternalLink className="h-3.5 w-3.5" /> Zoom Image
                </a>
              </div>
              <CardContent className="p-4">
                <div className="flex items-center justify-center rounded-xl bg-slate-900 p-3 max-h-[280px] overflow-hidden">
                  <img src={boxPhotoUrl} alt="Original Box Photo" className="max-h-[250px] max-w-full object-contain" />
                </div>
              </CardContent>
            </Card>
          )}

          {/* Admin Approval / Reject & Return Decision Panel */}
          <Card className="border-slate-200/90 overflow-hidden shadow-sm">
            <div className="border-b border-slate-100 bg-slate-50/80 px-5 py-3.5">
              <h2 className="text-sm font-bold text-slate-900">Admin Verification Decision</h2>
              <p className="text-[11px] text-slate-500">
                Approve starts monthly rent payout ({inr(detail.base_monthly_rent)}/mo). Reject immediately queues return back to {detail.lender_name || 'user'}.
              </p>
            </div>

            <CardContent className="p-5 space-y-5">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="text-xs font-semibold text-slate-600 block mb-1.5">
                    Inspector Verified Condition
                  </label>
                  <select
                    value={grade}
                    onChange={(e) => setGrade(e.target.value)}
                    disabled={isApproved || acting}
                    className="w-full h-10 border border-slate-200 rounded-xl px-3 text-xs font-medium bg-slate-50 focus:bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                  >
                    <option value="pristine">Pristine (Flawless)</option>
                    <option value="excellent">Excellent (Micro-wear only)</option>
                    <option value="good">Good (100% functional)</option>
                    <option value="fair">Fair (Visible wear)</option>
                  </select>
                </div>

                <div>
                  <label className="text-xs font-semibold text-slate-600 block mb-1.5">
                    Audit Remarks / Rejection Reason
                  </label>
                  <Input
                    placeholder="e.g. IMEI matched with Invoice PDF / Mismatch found"
                    value={auditNote}
                    onChange={(e) => setAuditNote(e.target.value)}
                    disabled={isApproved || acting}
                    className="h-10 text-xs rounded-xl"
                  />
                </div>
              </div>

              {/* Return Address Form when Rejecting */}
              {showRejectPanel && (
                <div className="rounded-2xl border border-rose-200 bg-rose-50/80 p-4 space-y-3">
                  <div className="flex items-center justify-between gap-2">
                    <div className="text-xs font-bold text-rose-800 flex items-center gap-1.5">
                      <Truck className="h-4 w-4" />
                      Reject Phone → Return Shipment to User Address
                    </div>
                    <Badge variant="danger">Returns to User</Badge>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                    <div>
                      <label className="text-[11px] font-semibold text-slate-600 block mb-1">Owner Name</label>
                      <Input value={retForm.recipient} onChange={(e) => setRetForm({ ...retForm, recipient: e.target.value })} className="h-9 text-xs bg-white" />
                    </div>
                    <div>
                      <label className="text-[11px] font-semibold text-slate-600 block mb-1">Mobile (10 digits)</label>
                      <Input value={retForm.phone} onChange={(e) => setRetForm({ ...retForm, phone: e.target.value.replace(/\D/g, '').slice(0, 10) })} className="h-9 text-xs font-mono bg-white" />
                    </div>
                    <div>
                      <label className="text-[11px] font-semibold text-slate-600 block mb-1">Return COD (₹ optional)</label>
                      <Input type="number" min={0} max={5000} value={codAmount} onChange={(e) => setCodAmount(e.target.value)} className="h-9 text-xs bg-white" />
                    </div>
                  </div>

                  <div>
                    <label className="text-[11px] font-semibold text-slate-600 block mb-1">Full Return Street Address *</label>
                    <Input value={retForm.address} onChange={(e) => setRetForm({ ...retForm, address: e.target.value })} placeholder="Flat / Street / Area" className="h-9 text-xs bg-white" />
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                    <div>
                      <label className="text-[11px] font-semibold text-slate-600 block mb-1">City *</label>
                      <Input value={retForm.city} onChange={(e) => setRetForm({ ...retForm, city: e.target.value })} className="h-9 text-xs bg-white" />
                    </div>
                    <div>
                      <label className="text-[11px] font-semibold text-slate-600 block mb-1">State</label>
                      <Input value={retForm.state} onChange={(e) => setRetForm({ ...retForm, state: e.target.value })} className="h-9 text-xs bg-white" />
                    </div>
                    <div>
                      <label className="text-[11px] font-semibold text-slate-600 block mb-1">Pincode *</label>
                      <Input value={retForm.pincode} onChange={(e) => setRetForm({ ...retForm, pincode: e.target.value.replace(/\D/g, '').slice(0, 6) })} className="h-9 text-xs font-mono bg-white" />
                    </div>
                  </div>

                  <div className="flex items-center justify-end gap-2 pt-1">
                    <Button type="button" size="sm" variant="ghost" disabled={acting} onClick={() => setShowRejectPanel(false)}>
                      Cancel
                    </Button>
                    <Button
                      type="button"
                      size="sm"
                      variant="destructive"
                      disabled={acting}
                      onClick={() => void handleDecision('rejected')}
                      className="gap-1.5 font-bold"
                    >
                      <XCircle className="h-4 w-4" />
                      {acting ? 'Initiating Return...' : 'Confirm Reject & Return Phone to User'}
                    </Button>
                  </div>
                </div>
              )}

              {isRejected && detail.return_waybill && (
                <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-xs text-rose-900 flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2 font-semibold">
                    <Banknote className="h-4 w-4 text-rose-600" />
                    Phone Rejected &amp; Return Queued ({detail.return_status || 'booked'})
                  </div>
                  <span className="font-mono font-bold">Ref: {detail.return_waybill}</span>
                </div>
              )}

              {!isApproved && !isRejected && (
                <div className="flex flex-wrap items-center justify-between gap-3 pt-2 border-t border-slate-100">
                  <Button
                    type="button"
                    variant="outline"
                    disabled={acting}
                    onClick={() => void handleDecision('needs_reupload')}
                    className="gap-1.5 text-xs"
                  >
                    <RotateCcw className="h-3.5 w-3.5" /> Request Proof Re-upload
                  </Button>

                  <div className="flex flex-wrap items-center gap-2.5">
                    <Button
                      type="button"
                      variant="destructive"
                      disabled={acting || showRejectPanel}
                      onClick={() => setShowRejectPanel(true)}
                      className="gap-1.5 font-bold"
                    >
                      <XCircle className="h-4 w-4" /> Reject &amp; Return Phone
                    </Button>
                    <Button
                      type="button"
                      disabled={acting}
                      onClick={() => void handleDecision('approved')}
                      className="bg-emerald-600 hover:bg-emerald-700 gap-1.5 font-bold"
                    >
                      <CheckCircle2 className="h-4 w-4" /> Approve &amp; Start Monthly Rent
                    </Button>
                  </div>
                </div>
              )}
            </CardContent>
          </Card>
        </div>
      </div>
    </div>
  );
}
