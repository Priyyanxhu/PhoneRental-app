import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  FileText, Search, Eye, X, CheckCircle2, Clock,
  User, DollarSign, ShieldCheck, KeyRound,
  MapPin, RefreshCw, Ban, Pencil, ExternalLink, Truck
} from 'lucide-react';
import { api } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';
import { useToast } from '@/components/ui/Toast';

type Contract = {
  id: string;
  listing_id: string;
  status: string;
  start_date: string;
  end_date?: string | null;
  lock_in_end_date: string;
  monthly_rent: number | string;
  buyout_price?: number | string | null;
  total_paid: number | string;
  amount_paid?: number | string;
  amount_due?: number | string;
  months_given?: number;
  paid_installments?: number;
  due_installments?: number;
  created_at: string;
  checked_out_at?: string | null;
  checked_in_at?: string | null;
  brand: string;
  model: string;
  imei: string;
  parcel_tag?: string;
  lender_id: string;
  lender_name: string;
  lender_phone?: string;
  lender_email?: string;
  lender_upi?: string | null;
  lender_user_code?: string;
  renter_id: string;
  renter_name: string;
  renter_phone?: string;
  renter_email?: string;
  renter_user_code?: string;
  delivery_status?: string | null;
  delivery_recipient?: string | null;
  delivery_phone?: string | null;
  delivery_address?: string | null;
  delivery_landmark?: string | null;
  delivery_city?: string | null;
  delivery_state?: string | null;
  delivery_pincode?: string | null;
  delivery_waybill?: string | null;
  delivery_order_id?: string | null;
  delivery_cancel_reason?: string | null;
};

type DeliveryDetail = {
  contract_id: string;
  status: string;
  recipient?: string | null;
  phone?: string | null;
  address?: string | null;
  landmark?: string | null;
  city?: string | null;
  state?: string | null;
  pincode?: string | null;
  waybill?: string | null;
  order_id?: string | null;
  direction?: string | null;
  cancel_reason?: string | null;
  booked_at?: string | null;
  updated_at?: string | null;
  editable: boolean;
};

const emptyForm = {
  recipient: '', phone: '', address: '', landmark: '', city: '', state: '', pincode: ''
};

const deliveryBadge = (status?: string | null) => {
  switch (status) {
    case 'booked': return { variant: 'success' as const, label: 'Pickup booked' };
    case 'delivered': return { variant: 'success' as const, label: 'Picked up' };
    case 'pending': return { variant: 'warning' as const, label: 'Booking…' };
    case 'awaiting_address': return { variant: 'outline' as const, label: 'Address needed' };
    case 'booking_failed':
    case 'failed': return { variant: 'danger' as const, label: 'Retrying' };
    case 'cancelled': return { variant: 'default' as const, label: 'Cancelled' };
    case 'not_requested': return { variant: 'outline' as const, label: 'Not requested' };
    default: return { variant: 'outline' as const, label: status || '—' };
  }
};

const inr = (n: number | string | null | undefined) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

export function ContractsPage() {
  const toast = useToast();
  const [contracts, setContracts] = useState<Contract[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [query, setQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [selected, setSelected] = useState<Contract | null>(null);

  // OTP Handover & Return Form state
  const [checkoutOtp, setCheckoutOtp] = useState('');
  const [checkinOtp, setCheckinOtp] = useState('');
  const [inspectGrade, setInspectGrade] = useState('excellent');
  const [inspectNotes, setInspectNotes] = useState('');
  const [submittingAction, setSubmittingAction] = useState(false);
  const [actionSuccess, setActionSuccess] = useState('');

  // Doorstep pickup (Shiprocket) admin controls
  const [delivery, setDelivery] = useState<DeliveryDetail | null>(null);
  const [deliveryBusy, setDeliveryBusy] = useState(false);
  const [editDelivery, setEditDelivery] = useState(false);
  const [confirmCancelDelivery, setConfirmCancelDelivery] = useState(false);
  const [deliveryForm, setDeliveryForm] = useState(emptyForm);
  const [deliveryError, setDeliveryError] = useState('');

  async function loadDelivery(contractId: string) {
    setDelivery(null);
    setDeliveryError('');
    try {
      const r = await api.get(`/api/v1/contracts/${contractId}/delivery`);
      setDelivery(r.data);
      setDeliveryForm({
        recipient: r.data?.recipient || '',
        phone: r.data?.phone || '',
        address: r.data?.address || '',
        landmark: r.data?.landmark || '',
        city: r.data?.city || 'Mumbai',
        state: r.data?.state || 'Maharashtra',
        pincode: r.data?.pincode || ''
      });
    } catch (e: any) {
      setDeliveryError(e?.response?.data?.error || 'Delivery details unavailable');
    }
  }

  async function saveDelivery() {
    if (!selected) return;
    if (!deliveryForm.address.trim() || !/^\d{6}$/.test(deliveryForm.pincode.trim())) {
      setDeliveryError('Full address and a valid 6-digit pincode are required.');
      return;
    }
    setDeliveryBusy(true);
    setDeliveryError('');
    try {
      const r = await api.put(`/api/v1/contracts/${selected.id}/delivery`, {
        delivery: {
          recipient: deliveryForm.recipient.trim() || null,
          phone: deliveryForm.phone.trim() || null,
          address: deliveryForm.address.trim(),
          landmark: deliveryForm.landmark.trim() || null,
          city: deliveryForm.city.trim() || null,
          state: deliveryForm.state.trim() || null,
          pincode: deliveryForm.pincode.trim()
        }
      });
      setActionSuccess(r.data?.delivery_message || 'Pickup address updated and shipment rebooked.');
      setEditDelivery(false);
      await loadDelivery(selected.id);
      load();
    } catch (e: any) {
      setDeliveryError(e?.response?.data?.error || 'Address update failed');
    } finally {
      setDeliveryBusy(false);
    }
  }

  async function cancelDelivery() {
    if (!selected) return;
    setDeliveryBusy(true);
    setDeliveryError('');
    try {
      const r = await api.delete(`/api/v1/contracts/${selected.id}/delivery`, {
        data: { reason: 'Cancelled by PhoneRent admin' }
      });
      setActionSuccess(`Pickup cancelled${r.data?.contract_status ? ` — contract ${r.data.contract_status}` : ''}.`);
      setConfirmCancelDelivery(false);
      await loadDelivery(selected.id);
      load();
    } catch (e: any) {
      setDeliveryError(e?.response?.data?.error || 'Cancellation failed');
    } finally {
      setDeliveryBusy(false);
    }
  }

  async function retryBooking() {
    if (!selected || !delivery) return;
    setDeliveryBusy(true);
    setDeliveryError('');
    try {
      const r = await api.put(`/api/v1/contracts/${selected.id}/delivery`, {
        delivery: {
          recipient: delivery.recipient || null,
          phone: delivery.phone || null,
          address: delivery.address,
          landmark: delivery.landmark || null,
          city: delivery.city || null,
          state: delivery.state || null,
          pincode: delivery.pincode
        }
      });
      setActionSuccess(r.data?.delivery_message || 'Booking retried with the courier.');
      await loadDelivery(selected.id);
    } catch (e: any) {
      setDeliveryError(e?.response?.data?.error || 'Retry failed');
    } finally {
      setDeliveryBusy(false);
    }
  }

  function openContract(c: Contract) {
    setSelected(c);
    setActionSuccess('');
    setDeliveryError('');
    setEditDelivery(false);
    setConfirmCancelDelivery(false);
    loadDelivery(c.id);
  }

  const load = useCallback(async (silent = false) => {
    if (!silent) setLoading(true);
    setError('');
    try {
      const r = await api.get('/api/v1/admin/rentals');
      setContracts(Array.isArray(r.data) ? r.data : []);
    } catch (e: any) {
      if (!silent) setError(e?.response?.data?.error || e.message || 'Failed to load contracts');
    } finally {
      if (!silent) setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load(false);
  }, [load]);

  usePoll(() => load(true), [load], { interval: 25000 });

  useEffect(() => {
    const offs = [
      onSyncEvent(SYNC_EVENTS.contractUpdated, () => { void load(true); }),
      onSyncEvent(SYNC_EVENTS.paymentUpdated, () => { void load(true); }),
      onSyncEvent(SYNC_EVENTS.dashboardInvalidated, () => { void load(true); }),
    ];
    return () => { offs.forEach((off) => off()); };
  }, [load]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return contracts.filter((c) => {
      if (statusFilter !== 'all' && c.status !== statusFilter) return false;
      if (!q) return true;
      return (
        c.brand?.toLowerCase().includes(q) ||
        c.model?.toLowerCase().includes(q) ||
        c.imei?.toLowerCase().includes(q) ||
        c.parcel_tag?.toLowerCase().includes(q) ||
        c.lender_name?.toLowerCase().includes(q) ||
        c.renter_name?.toLowerCase().includes(q) ||
        c.id?.toLowerCase().includes(q)
      );
    });
  }, [contracts, query, statusFilter]);

  const stats = useMemo(() => {
    const total = contracts.length;
    const active = contracts.filter((c) => c.status === 'active').length;
    const completed = contracts.filter((c) => c.status === 'completed' || c.status === 'sold').length;
    const totalCollected = contracts.reduce((s, c) => s + Number(c.amount_paid || c.total_paid || 0), 0);
    return { total, active, completed, totalCollected };
  }, [contracts]);

  // Handover Checkout OTP verification
  async function handleCheckout() {
    if (!selected) return;
    setSubmittingAction(true);
    setActionSuccess('');
    try {
      await api.post(`/api/v1/contracts/${selected.id}/checkout`, { token: checkoutOtp });
      setActionSuccess('Doorstep Handover OTP verified! Device custody transferred to renter.');
      toast.success('Handover OTP verified');
      setCheckoutOtp('');
      void load(true);
    } catch (err: any) {
      toast.error('Handover failed', err?.response?.data?.error || 'Handover verification failed. Check OTP token.');
    } finally {
      setSubmittingAction(false);
    }
  }

  // Return Check-in OTP verification
  async function handleCheckin() {
    if (!selected) return;
    setSubmittingAction(true);
    setActionSuccess('');
    try {
      await api.post(`/api/v1/contracts/${selected.id}/checkin`, { token: checkinOtp });
      setActionSuccess('Return Check-in OTP verified! Phone accepted back into depot.');
      toast.success('Return check-in verified');
      setCheckinOtp('');
      void load(true);
    } catch (err: any) {
      toast.error('Check-in failed', err?.response?.data?.error || 'Return check-in failed. Check OTP token.');
    } finally {
      setSubmittingAction(false);
    }
  }

  // Return Condition Inspection
  async function handleInspection() {
    if (!selected) return;
    setSubmittingAction(true);
    setActionSuccess('');
    try {
      await api.post(`/api/v1/contracts/${selected.id}/inspection`, {
        condition_grade: inspectGrade,
        notes: inspectNotes,
      });
      setActionSuccess(`Return inspection saved (${inspectGrade}). Contract ready for completion.`);
      toast.success('Return inspection saved');
      setInspectNotes('');
      void load(true);
    } catch (err: any) {
      toast.error('Inspection failed', err?.response?.data?.error || 'Inspection submission failed');
    } finally {
      setSubmittingAction(false);
    }
  }

  // Calculate 5-Month Lock-in Status
  function getLockInStatus(startDateStr: string, lockInEndStr: string) {
    const start = new Date(startDateStr);
    const lockInEnd = new Date(lockInEndStr);
    const now = new Date();

    const isLocked = now < lockInEnd;
    const totalLockDays = Math.max(1, (lockInEnd.getTime() - start.getTime()) / (1000 * 3600 * 24));
    const elapsedDays = Math.max(0, (now.getTime() - start.getTime()) / (1000 * 3600 * 24));
    const pct = Math.min(100, Math.round((elapsedDays / totalLockDays) * 100));

    return { isLocked, pct, lockInEnd };
  }

  return (
    <div className="space-y-6">
      {/* KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">All Contracts</div>
              <div className="text-2xl font-bold text-slate-900 mt-0.5">{stats.total}</div>
            </div>
            <div className="p-2.5 bg-slate-100 rounded-xl text-slate-700">
              <FileText className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Active Rentals</div>
              <div className="text-2xl font-bold text-emerald-600 mt-0.5">{stats.active}</div>
            </div>
            <div className="p-2.5 bg-emerald-50 rounded-xl text-emerald-600">
              <Clock className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Completed / Sold</div>
              <div className="text-2xl font-bold text-blue-600 mt-0.5">{stats.completed}</div>
            </div>
            <div className="p-2.5 bg-blue-50 rounded-xl text-blue-600">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Rent Collected</div>
              <div className="text-2xl font-bold text-purple-600 mt-0.5">{inr(stats.totalCollected)}</div>
            </div>
            <div className="p-2.5 bg-purple-50 rounded-xl text-purple-600">
              <DollarSign className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Filter and Search Bar */}
      <Card>
        <CardContent className="p-4">
          <div className="flex flex-col sm:flex-row gap-3 items-center justify-between">
            <div className="relative flex-1 w-full">
              <Search className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
              <Input
                placeholder="Search by device, contract ID, parcel tag, renter, lender..."
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                className="pl-9"
              />
            </div>
            <div className="flex items-center gap-2 shrink-0">
              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                className="h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
              >
                <option value="all">All Statuses</option>
                <option value="active">Active Only</option>
                <option value="pending">Pending Handover</option>
                <option value="completed">Completed</option>
                <option value="sold">Sold / Buyout</option>
                <option value="terminated">Terminated</option>
              </select>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Contracts Table */}
      <Card>
        <CardContent className="p-0">
          <div className="p-4 border-b flex items-center justify-between">
            <h2 className="font-semibold text-slate-900">Rental Contracts ({filtered.length})</h2>
            {error && <span className="text-xs text-red-600">{error}</span>}
          </div>
          {loading ? (
            <div className="p-8 text-center text-slate-500 text-sm">Loading rental contracts...</div>
          ) : !filtered.length ? (
            <div className="p-8 text-center text-slate-500 text-sm">No contracts found</div>
          ) : (
            <div className="overflow-x-auto">
              <Table>
                <thead>
                  <tr>
                    <Th>Contract ID</Th>
                    <Th>Device &amp; Parcel</Th>
                    <Th>Renter</Th>
                    <Th>Lender</Th>
                    <Th>5-Mo Lock-in Status</Th>
                    <Th>Monthly Rent</Th>
                    <Th>Paid / Due</Th>
                    <Th>Doorstep Pickup</Th>
                    <Th>Status</Th>
                    <Th className="text-right">Action</Th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.map((c) => {
                    const { isLocked, pct, lockInEnd } = getLockInStatus(c.start_date, c.lock_in_end_date);
                    return (
                      <tr key={c.id} className="hover:bg-slate-50/70 transition-colors">
                        <Td className="font-mono text-xs font-semibold text-slate-700">
                          {c.id.slice(0, 8).toUpperCase()}
                        </Td>
                        <Td>
                          <div className="font-medium text-slate-900">{c.brand} {c.model}</div>
                          <div className="text-xs text-slate-500 font-mono">{c.parcel_tag || c.imei}</div>
                        </Td>
                        <Td>
                          <div className="font-medium text-slate-900 text-xs">{c.renter_name || 'Renter'}</div>
                          <div className="text-[11px] text-slate-500 font-mono">{c.renter_user_code || ''}</div>
                        </Td>
                        <Td>
                          <div className="font-medium text-slate-900 text-xs">{c.lender_name || 'Lender'}</div>
                          <div className="text-[11px] text-slate-500 font-mono">{c.lender_user_code || ''}</div>
                        </Td>
                        <Td>
                          <div className="w-36 space-y-1">
                            <div className="flex items-center justify-between text-[11px]">
                              <span className={isLocked ? 'text-amber-700 font-medium' : 'text-emerald-700 font-medium'}>
                                {isLocked ? `Locked (${pct}%)` : 'Unlocked ✨'}
                              </span>
                              <span className="text-slate-400 text-[10px]">
                                {lockInEnd.toLocaleDateString('en-IN', { month: 'short', day: 'numeric' })}
                              </span>
                            </div>
                            <div className="w-full h-1.5 bg-slate-200 rounded-full overflow-hidden">
                              <div
                                className={`h-full ${isLocked ? 'bg-amber-500' : 'bg-emerald-500'}`}
                                style={{ width: `${pct}%` }}
                              />
                            </div>
                          </div>
                        </Td>
                        <Td className="font-semibold text-slate-900">{inr(c.monthly_rent)}/mo</Td>
                        <Td>
                          <div className="text-xs font-medium text-emerald-700">{inr(c.amount_paid || c.total_paid)} paid</div>
                          {Number(c.amount_due || 0) > 0 ? (
                            <div className="text-[11px] text-red-600 font-medium">{inr(c.amount_due)} overdue</div>
                          ) : (
                            <div className="text-[11px] text-slate-400">Up to date</div>
                          )}
                        </Td>
                        <Td>
                          <Badge {...deliveryBadge(c.delivery_status)} />
                        </Td>
                        <Td>
                          <Badge
                            variant={
                              c.status === 'active' ? 'success' :
                              c.status === 'completed' ? 'default' :
                              c.status === 'pending' ? 'warning' : 'outline'
                            }
                          >
                            {c.status}
                          </Badge>
                        </Td>
                        <Td className="text-right">
                          <Button size="sm" variant="outline" onClick={() => openContract(c)} className="gap-1.5">
                            <Eye className="w-3.5 h-3.5" /> Manage
                          </Button>
                        </Td>
                      </tr>
                    );
                  })}
                </tbody>
              </Table>
            </div>
          )}
        </CardContent>
      </Card>

      {/* Contract Detail & Lifecycle Action Modal */}
      {selected && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-3xl w-full p-6 shadow-2xl space-y-6 my-8 max-h-[90vh] overflow-y-auto">
            {/* Header */}
            <div className="flex items-start justify-between border-b pb-4">
              <div>
                <div className="flex items-center gap-2">
                  <h3 className="text-xl font-bold text-slate-900">Contract Lifecycle: {selected.brand} {selected.model}</h3>
                  <Badge variant={selected.status === 'active' ? 'success' : 'default'}>{selected.status}</Badge>
                </div>
                <div className="text-xs text-slate-500 mt-1 flex items-center gap-2">
                  <span>Contract Ref: <strong className="font-mono text-slate-800">{selected.id}</strong></span>
                  <span>•</span>
                  <span>Parcel Tag: <strong className="font-mono text-slate-800">{selected.parcel_tag || 'N/A'}</strong></span>
                </div>
              </div>
              <button onClick={() => setSelected(null)} className="p-1 rounded-lg text-slate-400 hover:text-slate-600">
                <X className="w-5 h-5" />
              </button>
            </div>

            {actionSuccess && (
              <div className="p-3 bg-emerald-50 text-emerald-800 rounded-lg text-xs font-medium border border-emerald-200">
                {actionSuccess}
              </div>
            )}

            {/* Financial & Lock-in Overview */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 bg-slate-50 p-4 rounded-xl border border-slate-200 text-xs">
              <div>
                <div className="text-slate-500 font-medium">Monthly Rent</div>
                <div className="font-bold text-emerald-700 text-sm mt-0.5">{inr(selected.monthly_rent)}/mo</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">Start Date</div>
                <div className="font-medium text-slate-900 mt-0.5">{new Date(selected.start_date).toLocaleDateString('en-IN')}</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">5-Month Lock-in Ends</div>
                <div className="font-semibold text-amber-700 mt-0.5">{new Date(selected.lock_in_end_date).toLocaleDateString('en-IN')}</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">Total Paid / Due</div>
                <div className="font-semibold text-slate-900 mt-0.5">
                  {inr(selected.amount_paid || selected.total_paid)} / <span className="text-red-600">{inr(selected.amount_due)}</span>
                </div>
              </div>
            </div>

            {/* Parties */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="p-4 border rounded-xl space-y-1.5 text-xs bg-slate-50">
                <div className="font-semibold text-slate-900 text-sm flex items-center gap-1.5">
                  <User className="w-4 h-4 text-emerald-600" /> Lender (Phone Owner)
                </div>
                <div>Name: <strong>{selected.lender_name || 'N/A'}</strong></div>
                <div>User Code: <strong className="font-mono">{selected.lender_user_code || ''}</strong></div>
                <div>Phone: <strong>{selected.lender_phone || 'N/A'}</strong></div>
                <div>Payout Account: <strong className="font-mono text-emerald-700">{selected.lender_upi || 'Configured'}</strong></div>
              </div>

              <div className="p-4 border rounded-xl space-y-1.5 text-xs bg-slate-50">
                <div className="font-semibold text-slate-800 text-sm flex items-center gap-1.5">
                  <User className="w-4 h-4 text-blue-600" /> Renter (Current Custodian)
                </div>
                <div>Name: <strong>{selected.renter_name || 'N/A'}</strong></div>
                <div>User Code: <strong className="font-mono">{selected.renter_user_code || ''}</strong></div>
                <div>Phone: <strong>{selected.renter_phone || 'N/A'}</strong></div>
                <div>Custody Status: <strong>{selected.checked_out_at ? 'Delivered & Handover Confirmed' : 'Pending Doorstep Handover'}</strong></div>
              </div>
            </div>

            {/* Doorstep Pickup (Shiprocket) Controls */}
            <div className="border rounded-xl p-4 space-y-3 bg-white">
              <div className="flex items-center justify-between gap-2 flex-wrap">
                <h4 className="font-semibold text-slate-900 text-sm flex items-center gap-2">
                  <Truck className="w-4 h-4 text-emerald-600" />
                  Doorstep Pickup (Shiprocket)
                  {delivery && <Badge {...deliveryBadge(delivery.status)} />}
                </h4>
                {delivery && !editDelivery && delivery.editable && (
                  <div className="flex gap-2">
                    <Button size="sm" variant="outline" onClick={() => { setEditDelivery(true); setDeliveryError(''); }}>
                      <Pencil className="w-3.5 h-3.5" /> Edit address
                    </Button>
                    {(delivery.status === 'booking_failed' || delivery.status === 'failed' || delivery.status === 'awaiting_address') && delivery.address && (
                      <Button size="sm" onClick={retryBooking} disabled={deliveryBusy}>
                        <RefreshCw className="w-3.5 h-3.5" /> Retry booking
                      </Button>
                    )}
                    <Button size="sm" variant="destructive" onClick={() => setConfirmCancelDelivery(true)} disabled={deliveryBusy}>
                      <Ban className="w-3.5 h-3.5" /> Cancel pickup
                    </Button>
                  </div>
                )}
              </div>

              {deliveryError && (
                <div className="p-2 bg-rose-50 text-rose-700 rounded-lg text-xs font-medium">{deliveryError}</div>
              )}

              {!delivery ? (
                <div className="text-xs text-slate-500">{deliveryBusy ? 'Loading pickup…' : 'Pickup details unavailable.'}</div>
              ) : (
                <>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs bg-slate-50 p-3 rounded-lg border border-slate-200">
                    <div className="space-y-1">
                      <div className="font-semibold text-slate-800 flex items-center gap-1.5">
                        <MapPin className="w-3.5 h-3.5 text-emerald-600" />
                        {delivery.direction === 'forward' ? 'Delivery address (renter)' : 'Pickup address (owner)'}
                      </div>
                      <div>{delivery.recipient || 'N/A'}{delivery.phone ? ` · ${delivery.phone}` : ''}</div>
                      <div className="text-slate-600">
                        {[
                          delivery.address,
                          delivery.landmark,
                          [delivery.city, delivery.state].filter(Boolean).join(', '),
                          delivery.pincode
                        ].filter(Boolean).join(' · ') || 'No address on file'}
                      </div>
                    </div>
                    <div className="space-y-1">
                      <div className="font-semibold text-slate-800">Shipment</div>
                      <div>AWB: <strong className="font-mono">{delivery.waybill || 'Not assigned yet'}</strong></div>
                      <div className="text-slate-600">Order: <span className="font-mono">{delivery.order_id || '—'}</span></div>
                      {delivery.booked_at && (
                        <div className="text-slate-600">Booked: {new Date(delivery.booked_at).toLocaleString('en-IN')}</div>
                      )}
                      {delivery.status === 'cancelled' && delivery.cancel_reason && (
                        <div className="text-rose-600">Reason: {delivery.cancel_reason}</div>
                      )}
                      {delivery.waybill && (
                        <a
                          href={`https://shiprocket.co/tracking/${delivery.waybill}`}
                          target="_blank"
                          rel="noreferrer"
                          className="inline-flex items-center gap-1 text-emerald-700 font-semibold hover:underline"
                        >
                          Track on Shiprocket <ExternalLink className="w-3 h-3" />
                        </a>
                      )}
                    </div>
                  </div>

                  {editDelivery && (
                    <div className="border rounded-lg p-3 space-y-2 bg-white">
                      <div className="text-xs font-semibold text-slate-700">Edit pickup address (rebooks the courier order)</div>
                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                        <Input
                          placeholder="Receiver name"
                          value={deliveryForm.recipient}
                          onChange={(e) => setDeliveryForm({ ...deliveryForm, recipient: e.target.value })}
                          className="h-9 text-xs"
                        />
                        <Input
                          placeholder="Contact number"
                          value={deliveryForm.phone}
                          onChange={(e) => setDeliveryForm({ ...deliveryForm, phone: e.target.value.replace(/\D/g, '').slice(0, 10) })}
                          className="h-9 text-xs"
                        />
                      </div>
                      <Input
                        placeholder="Flat / House no, Street"
                        value={deliveryForm.address}
                        onChange={(e) => setDeliveryForm({ ...deliveryForm, address: e.target.value })}
                        className="h-9 text-xs"
                      />
                      <Input
                        placeholder="Landmark (optional)"
                        value={deliveryForm.landmark}
                        onChange={(e) => setDeliveryForm({ ...deliveryForm, landmark: e.target.value })}
                        className="h-9 text-xs"
                      />
                      <div className="grid grid-cols-3 gap-2">
                        <Input
                          placeholder="City"
                          value={deliveryForm.city}
                          onChange={(e) => setDeliveryForm({ ...deliveryForm, city: e.target.value })}
                          className="h-9 text-xs"
                        />
                        <Input
                          placeholder="State"
                          value={deliveryForm.state}
                          onChange={(e) => setDeliveryForm({ ...deliveryForm, state: e.target.value })}
                          className="h-9 text-xs"
                        />
                        <Input
                          placeholder="Pincode"
                          value={deliveryForm.pincode}
                          onChange={(e) => setDeliveryForm({ ...deliveryForm, pincode: e.target.value.replace(/\D/g, '').slice(0, 6) })}
                          className="h-9 text-xs"
                        />
                      </div>
                      <div className="flex gap-2 justify-end pt-1">
                        <Button size="sm" variant="ghost" onClick={() => setEditDelivery(false)} disabled={deliveryBusy}>
                          Cancel
                        </Button>
                        <Button size="sm" onClick={saveDelivery} disabled={deliveryBusy}>
                          {deliveryBusy ? 'Rebooking…' : 'Save & rebook pickup'}
                        </Button>
                      </div>
                    </div>
                  )}

                  {confirmCancelDelivery && (
                    <div className="border border-rose-200 bg-rose-50 rounded-lg p-3 space-y-2">
                      <div className="text-xs font-semibold text-rose-700">
                        Cancel this courier pickup? A still-pending rental will also be terminated and the listing reactivated.
                      </div>
                      <div className="flex gap-2 justify-end">
                        <Button size="sm" variant="ghost" onClick={() => setConfirmCancelDelivery(false)} disabled={deliveryBusy}>
                          Keep pickup
                        </Button>
                        <Button size="sm" variant="destructive" onClick={cancelDelivery} disabled={deliveryBusy}>
                          {deliveryBusy ? 'Cancelling…' : 'Yes, cancel pickup'}
                        </Button>
                      </div>
                    </div>
                  )}
                </>
              )}
            </div>

            {/* OTP Handover Verification Desk */}
            <div className="border rounded-xl p-4 space-y-3 bg-white">
              <h4 className="font-semibold text-slate-900 text-sm flex items-center gap-2">
                <KeyRound className="w-4 h-4 text-emerald-600" />
                Delivery Handover &amp; Return OTP Verification
              </h4>
              <p className="text-xs text-slate-500">
                Verify the 6-digit cryptographic security OTP when courier delivers phone to renter or retrieves it upon return.
              </p>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-1">
                <div className="p-3 border rounded-lg space-y-2">
                  <div className="text-xs font-semibold text-slate-700">1. Handover Checkout OTP (Delivery)</div>
                  <div className="flex gap-2">
                    <Input
                      placeholder="6-digit OTP (e.g. 892019)"
                      value={checkoutOtp}
                      onChange={(e) => setCheckoutOtp(e.target.value)}
                      className="h-9 text-xs"
                    />
                    <Button
                      size="sm"
                      disabled={submittingAction || !checkoutOtp}
                      onClick={handleCheckout}
                      className="shrink-0"
                    >
                      Verify
                    </Button>
                  </div>
                  {selected.checked_out_at && (
                    <div className="text-[11px] text-emerald-700 flex items-center gap-1 font-medium">
                      <CheckCircle2 className="w-3.5 h-3.5" /> Handover checked out at {new Date(selected.checked_out_at).toLocaleDateString('en-IN')}
                    </div>
                  )}
                </div>

                <div className="p-3 border rounded-lg space-y-2">
                  <div className="text-xs font-semibold text-slate-700">2. Return Check-in OTP (Return)</div>
                  <div className="flex gap-2">
                    <Input
                      placeholder="6-digit OTP (e.g. 348201)"
                      value={checkinOtp}
                      onChange={(e) => setCheckinOtp(e.target.value)}
                      className="h-9 text-xs"
                    />
                    <Button
                      size="sm"
                      variant="outline"
                      disabled={submittingAction || !checkinOtp}
                      onClick={handleCheckin}
                      className="shrink-0"
                    >
                      Verify
                    </Button>
                  </div>
                  {selected.checked_in_at && (
                    <div className="text-[11px] text-emerald-700 flex items-center gap-1 font-medium">
                      <CheckCircle2 className="w-3.5 h-3.5" /> Return checked in at {new Date(selected.checked_in_at).toLocaleDateString('en-IN')}
                    </div>
                  )}
                </div>
              </div>
            </div>

            {/* Return Inspection Form */}
            <div className="border rounded-xl p-4 space-y-3 bg-white">
              <h4 className="font-semibold text-slate-900 text-sm flex items-center gap-2">
                <ShieldCheck className="w-4 h-4 text-emerald-600" />
                Return Quality Inspection Audit
              </h4>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div>
                  <label className="text-xs text-slate-600 block mb-1">Return Condition Grade</label>
                  <select
                    value={inspectGrade}
                    onChange={(e) => setInspectGrade(e.target.value)}
                    className="w-full h-9 border border-slate-300 rounded-md px-2 text-xs bg-white"
                  >
                    <option value="pristine">Pristine</option>
                    <option value="excellent">Excellent</option>
                    <option value="good">Good</option>
                    <option value="fair">Fair (Minor marks)</option>
                    <option value="poor">Poor (Damage penalty applies)</option>
                  </select>
                </div>
                <div className="sm:col-span-2">
                  <label className="text-xs text-slate-600 block mb-1">Audit Notes / Wear and Tear</label>
                  <div className="flex gap-2">
                    <Input
                      placeholder="E.g. Clean return, original charger & box intact."
                      value={inspectNotes}
                      onChange={(e) => setInspectNotes(e.target.value)}
                      className="h-9 text-xs"
                    />
                    <Button
                      size="sm"
                      disabled={submittingAction}
                      onClick={handleInspection}
                      className="shrink-0"
                    >
                      Save Audit
                    </Button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
