import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle, Check, CheckCircle2, Clock, Copy, Edit3, Mail, MapPin,
  PackageCheck, Phone, RefreshCw, Search, Smartphone, Truck, UserCheck, X,
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { emitLocalSync, onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Badge, Input } from '@/components/ui/basic';
import { Button } from '@/components/ui/Button';
import { Card, CardContent } from '@/components/ui/Card';
import { EmptyState, PageHeader, Skeleton, StatCard, StatSkeleton, Tabs } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';
import { cn } from '@/lib/utils';
import type { LenderItem } from '@/pages/LenderRentsPage';

interface ExtendedLenderItem extends LenderItem {
  return_window_open?: boolean;
  is_return_due_now?: boolean;
  return_destination?: {
    recipient: string;
    phone: string;
    address: string;
    landmark: string;
    city: string;
    state: string;
    pincode: string;
    formatted_address: string;
    has_dispatchable_address: boolean;
    is_custom_updated: boolean;
    updated_at: string | null;
    source: string;
  };
}

type ReturnTab = 'all' | 'due_now' | 'window_4d' | 'user_updated' | 'booked';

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
  return d.toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
};

function resolveUrl(url?: string | null) {
  if (!url) return null;
  if (/^(https?:\/\/|data:image\/)/i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

function countdownMeta(daysLeft: number): { label: string; variant: 'danger' | 'warning' | 'info' } {
  if (daysLeft < 0) return { label: `Ended ${Math.abs(daysLeft)}d ago`, variant: 'danger' };
  if (daysLeft === 0) return { label: 'Ends Today', variant: 'danger' };
  if (daysLeft <= 2) return { label: `${daysLeft} ${daysLeft === 1 ? 'Day' : 'Days'} Left (Return Now)`, variant: 'warning' };
  return { label: `${daysLeft} Days Left (4-Day Window)`, variant: 'info' };
}

export function DeviceReturnsPage() {
  const toast = useToast();
  const [items, setItems] = useState<ExtendedLenderItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [tab, setTab] = useState<ReturnTab>('all');
  const [search, setSearch] = useState('');
  const [copiedKey, setCopiedKey] = useState<string | null>(null);

  const [dispatchTarget, setDispatchTarget] = useState<ExtendedLenderItem | null>(null);
  const [dispatchMode, setDispatchMode] = useState<'book' | 'edit'>('book');
  const [busy, setBusy] = useState(false);
  const [confirmDeliveredId, setConfirmDeliveredId] = useState<string | null>(null);
  const [form, setForm] = useState({
    recipient: '',
    phone: '',
    address: '',
    landmark: '',
    city: '',
    state: 'Maharashtra',
    pincode: '',
    courier_notes: '',
  });

  const load = useCallback(async (silent = false) => {
    if (silent) setRefreshing(true);
    else setLoading(true);
    try {
      const res = await api.get('/api/v1/admin/lender-rents');
      const all: ExtendedLenderItem[] = Array.isArray(res.data?.lenders) ? res.data.lenders : [];
      const queue = all
        .filter((l) => l.needs_return_dispatch)
        .sort((a, b) => a.days_remaining_in_agreement - b.days_remaining_in_agreement);
      setItems(queue);
    } catch (err: any) {
      if (!silent) {
        toast.error('Failed to load return queue', err?.response?.data?.error || 'Could not fetch returnable devices.');
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [toast]);

  useEffect(() => { void load(false); }, [load]);
  usePoll(() => load(true), [load], { interval: 25000, immediate: false });

  useEffect(() => {
    const refresh = () => { void load(true); };
    const offs = [
      onSyncEvent(SYNC_EVENTS.listingUpdated, refresh),
      onSyncEvent(SYNC_EVENTS.contractUpdated, refresh),
      onSyncEvent(SYNC_EVENTS.paymentUpdated, refresh),
      onSyncEvent(SYNC_EVENTS.dashboardInvalidated, refresh),
    ];
    return () => { offs.forEach((off) => off()); };
  }, [load]);

  function copyValue(val: string, key: string, label: string) {
    if (!val) return;
    navigator.clipboard.writeText(val).then(() => {
      setCopiedKey(key);
      toast.success('Copied', `${label} copied to clipboard.`);
      setTimeout(() => setCopiedKey(null), 2000);
    });
  }

  function openDispatchModal(item: ExtendedLenderItem, mode: 'book' | 'edit') {
    const dest = item.return_destination || item.pickup_origin;
    setDispatchTarget(item);
    setDispatchMode(mode);
    setForm({
      recipient: dest?.recipient || item.lender.name || '',
      phone: dest?.phone || item.lender.phone || '',
      address: dest?.address || '',
      landmark: dest?.landmark || '',
      city: dest?.city || item.lender.city || '',
      state: dest?.state || 'Maharashtra',
      pincode: dest?.pincode || '',
      courier_notes: `${item.contract_months}-Month agreement ending — return device to owner.`,
    });
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!dispatchTarget) return;
    if (form.address.trim().length < 5) {
      toast.error('Address required', 'Enter complete street delivery address (min 5 characters).');
      return;
    }
    if (!/^\d{6}$/.test(form.pincode.trim())) {
      toast.error('Valid Pincode required', 'Enter a 6-digit Indian pincode.');
      return;
    }

    setBusy(true);
    try {
      if (dispatchMode === 'edit') {
        const res = await api.put(`/api/v1/admin/lender-rents/${dispatchTarget.id}/origin-address`, {
          recipient: form.recipient.trim(),
          phone: form.phone.trim(),
          address: form.address.trim(),
          landmark: form.landmark.trim(),
          city: form.city.trim(),
          state: form.state.trim(),
          pincode: form.pincode.trim(),
        });
        toast.success('Return Address Saved', res.data?.message || 'Return address updated.');
      } else {
        const res = await api.post(`/api/v1/admin/lender-rents/${dispatchTarget.id}/return-dispatch`, {
          action: 'book',
          recipient: form.recipient.trim(),
          phone: form.phone.trim(),
          address: form.address.trim(),
          landmark: form.landmark.trim(),
          city: form.city.trim(),
          state: form.state.trim(),
          pincode: form.pincode.trim(),
          courier_notes: form.courier_notes.trim(),
        });
        toast.success('Return Scheduled', res.data?.message || 'Courier return booked for device.');
      }
      setDispatchTarget(null);
      emitLocalSync(SYNC_EVENTS.listingUpdated, { id: dispatchTarget.device.listing_id });
      emitLocalSync(SYNC_EVENTS.dashboardInvalidated, { entity: 'device_returns' });
      void load(true);
    } catch (err: any) {
      toast.error(
        dispatchMode === 'edit' ? 'Failed to update address' : 'Return booking failed',
        err?.response?.data?.error || 'Could not process return action.'
      );
    } finally {
      setBusy(false);
    }
  }

  async function handleMarkDelivered(item: ExtendedLenderItem) {
    setBusy(true);
    try {
      const res = await api.post(`/api/v1/admin/lender-rents/${item.id}/return-dispatch`, {
        action: 'mark_delivered',
      });
      toast.success('Returned to Owner', res.data?.message || 'Device marked delivered back to lender.');
      setConfirmDeliveredId(null);
      emitLocalSync(SYNC_EVENTS.listingUpdated, { id: item.device.listing_id });
      emitLocalSync(SYNC_EVENTS.dashboardInvalidated, { entity: 'device_returns' });
      void load(true);
    } catch (err: any) {
      toast.error('Failed to mark delivered', err?.response?.data?.error || 'Could not update status.');
    } finally {
      setBusy(false);
    }
  }

  const metrics = useMemo(() => {
    const dueNow = items.filter((i) => i.days_remaining_in_agreement <= 2 && i.return_dispatch?.status !== 'booked').length;
    const window4d = items.filter((i) => i.days_remaining_in_agreement > 2 && i.days_remaining_in_agreement <= 4).length;
    const userUpdated = items.filter((i) => i.return_destination?.is_custom_updated).length;
    const booked = items.filter((i) => i.return_dispatch?.status === 'booked').length;
    return { dueNow, window4d, userUpdated, booked };
  }, [items]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return items.filter((item) => {
      if (tab === 'due_now' && !(item.days_remaining_in_agreement <= 2 && item.return_dispatch?.status !== 'booked')) return false;
      if (tab === 'window_4d' && !(item.days_remaining_in_agreement > 2 && item.days_remaining_in_agreement <= 4)) return false;
      if (tab === 'user_updated' && !item.return_destination?.is_custom_updated) return false;
      if (tab === 'booked' && item.return_dispatch?.status !== 'booked') return false;

      if (!q) return true;
      const dest = item.return_destination || item.pickup_origin;
      return [
        item.lender.name,
        item.lender.user_code,
        item.lender.phone,
        item.lender.email,
        item.device.brand,
        item.device.model,
        item.device.imei,
        item.contract_code,
        dest?.formatted_address,
        dest?.pincode,
      ].filter(Boolean).join(' ').toLowerCase().includes(q);
    });
  }, [items, tab, search]);

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-20 w-full rounded-2xl" />
        <StatSkeleton count={4} />
        <Skeleton className="h-64 w-full rounded-2xl" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Return Logistics & Custody"
        title="Device Returns (Return to Original Owner)"
        description="Devices within 4 days of agreement completion automatically enter here. By default they return to the original pickup address, unless the user updates it from the Android App's Devices page."
        actions={
          <Button variant="outline" size="sm" onClick={() => void load(true)} disabled={refreshing} className="gap-1.5">
            <RefreshCw className={cn('h-3.5 w-3.5', refreshing && 'animate-spin')} />
            Refresh Queue
          </Button>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Return Due (0–2d / Ended)"
          value={metrics.dueNow}
          icon={AlertCircle}
          tone={metrics.dueNow > 0 ? 'rose' : 'slate'}
          hint="Ready to dispatch to owner"
          onClick={() => setTab('due_now')}
        />
        <StatCard
          label="4-Day Address Window"
          value={metrics.window4d}
          icon={Clock}
          tone="amber"
          hint="User can edit address in App"
          onClick={() => setTab('window_4d')}
        />
        <StatCard
          label="User Updated Address"
          value={metrics.userUpdated}
          icon={MapPin}
          tone="emerald"
          hint="Changed via Android Devices tab"
          onClick={() => setTab('user_updated')}
        />
        <StatCard
          label="Return Booked"
          value={metrics.booked}
          icon={Truck}
          tone="blue"
          hint="Awaiting final delivery confirmation"
          onClick={() => setTab('booked')}
        />
      </div>

      <Card>
        <CardContent className="p-4 space-y-3">
          <div className="relative max-w-xl">
            <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search Unique ID, owner name, phone, IMEI, model, pincode, or return address..."
              className="w-full h-10 pl-10 pr-9 text-xs bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-emerald-500/20 focus:border-emerald-500 focus:bg-white transition-colors"
            />
            {search && (
              <button
                type="button"
                onClick={() => setSearch('')}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>

          <Tabs<ReturnTab>
            value={tab}
            onChange={setTab}
            tabs={[
              { id: 'all', label: 'All Return Queue', count: items.length },
              { id: 'due_now', label: 'Return Due (0–2d)', count: metrics.dueNow },
              { id: 'window_4d', label: '4-Day Window Open', count: metrics.window4d },
              { id: 'user_updated', label: 'Updated in App', count: metrics.userUpdated },
              { id: 'booked', label: 'Booked / Dispatched', count: metrics.booked },
            ]}
          />
        </CardContent>
      </Card>

      {filtered.length === 0 ? (
        <Card>
          <EmptyState
            icon={PackageCheck}
            title={items.length === 0 ? 'No devices queued for return yet' : 'No matching return devices'}
            message={
              items.length === 0
                ? 'Phones appear here automatically starting 4 days before their lending term ends, paired with their original pickup address (or any updated address from the user app).'
                : 'Clear search or switch to All Return Queue.'
            }
            action={
              items.length > 0 && (
                <Button variant="outline" size="sm" onClick={() => { setTab('all'); setSearch(''); }}>
                  Show All Return Queue
                </Button>
              )
            }
          />
        </Card>
      ) : (
        <div className="space-y-4">
          {filtered.map((item) => {
            const dest = item.return_destination || item.pickup_origin;
            const origin = item.pickup_origin;
            const isBooked = item.return_dispatch?.status === 'booked';
            const countMeta = countdownMeta(item.days_remaining_in_agreement);
            const photo = resolveUrl(item.device.photo_url);

            return (
              <Card key={item.id} className="overflow-hidden border-slate-200/90 hover:shadow-md transition-shadow">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-3 border-b border-slate-100 bg-slate-50/80 px-5 py-3.5">
                  <div className="flex items-center gap-3.5 min-w-0">
                    <div className="h-12 w-12 rounded-xl border border-slate-200 bg-white shrink-0 overflow-hidden flex items-center justify-center">
                      {photo ? (
                        <img src={photo} alt={item.device.model} className="h-full w-full object-cover" />
                      ) : (
                        <Smartphone className="h-5 w-5 text-slate-400" />
                      )}
                    </div>
                    <div className="min-w-0">
                      <div className="flex items-center gap-2 flex-wrap">
                        <h3 className="text-sm sm:text-base font-bold text-slate-900 truncate">
                          {item.device.brand} {item.device.model}
                        </h3>
                        <span className="inline-flex items-center gap-1 rounded-md border border-indigo-200 bg-indigo-50 px-2 py-0.5 font-mono text-[11px] font-bold text-indigo-800">
                          {item.lender.user_code}
                          <button
                            type="button"
                            onClick={() => copyValue(item.lender.user_code, `ret-uid-${item.id}`, 'Unique ID')}
                            className="text-indigo-500 hover:text-indigo-900"
                          >
                            {copiedKey === `ret-uid-${item.id}` ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                          </button>
                        </span>
                      </div>
                      <div className="mt-1 flex flex-wrap items-center gap-x-2.5 text-[11px] text-slate-500">
                        <span className="font-semibold text-slate-800">{item.lender.name}</span>
                        <span>•</span>
                        <span className="font-mono">IMEI {item.device.imei}</span>
                        <span>•</span>
                        <span className="font-mono">{item.contract_code}</span>
                        <span>•</span>
                        <span>Return Date: <strong className="text-slate-800">{fmtDate(item.end_date)}</strong></span>
                      </div>
                    </div>
                  </div>

                  <div className="flex items-center gap-2 shrink-0">
                    <Badge variant={countMeta.variant}>{countMeta.label}</Badge>
                    {isBooked && <Badge variant="success">AWB: {item.return_dispatch?.waybill}</Badge>}
                  </div>
                </div>

                <div className="grid grid-cols-1 lg:grid-cols-12 divide-y lg:divide-y-0 lg:divide-x divide-slate-100 bg-white">
                  {/* Owner Identity */}
                  <div className="p-5 lg:col-span-4 space-y-2.5 text-xs">
                    <div className="inline-flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-slate-400">
                      <UserCheck className="h-3.5 w-3.5 text-blue-600" />
                      Original Owner Details
                    </div>
                    <dl className="space-y-1.5">
                      <div className="flex justify-between gap-2">
                        <dt className="text-slate-500">Name</dt>
                        <dd className="font-semibold text-slate-900">{item.lender.name}</dd>
                      </div>
                      <div className="flex justify-between gap-2">
                        <dt className="text-slate-500">Unique ID</dt>
                        <dd className="font-mono font-bold text-indigo-700">{item.lender.user_code}</dd>
                      </div>
                      <div className="flex justify-between gap-2">
                        <dt className="text-slate-500">Phone</dt>
                        <dd className="inline-flex items-center gap-1 font-medium text-slate-800">
                          <Phone className="h-3 w-3 text-slate-400" />
                          {item.lender.phone || '—'}
                        </dd>
                      </div>
                      <div className="flex justify-between gap-2">
                        <dt className="text-slate-500">Gmail / Email</dt>
                        <dd className="inline-flex items-center gap-1 text-slate-700 truncate">
                          <Mail className="h-3 w-3 text-slate-400" />
                          {item.lender.email || '—'}
                        </dd>
                      </div>
                    </dl>
                  </div>

                  {/* Active Return Delivery Address (Auto Pickup Origin OR User-Edited in App) */}
                  <div className="p-5 lg:col-span-5 space-y-2.5">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="inline-flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-slate-400">
                        <MapPin className="h-3.5 w-3.5 text-rose-500" />
                        Return Delivery Address
                      </span>
                      {dest?.is_custom_updated ? (
                        <Badge variant="success">Updated by User in App</Badge>
                      ) : (
                        <Badge variant="outline">Original Pickup Address (Default)</Badge>
                      )}
                    </div>

                    <div className={cn(
                      'rounded-xl border p-3.5 space-y-1',
                      dest?.is_custom_updated
                        ? 'border-emerald-200 bg-emerald-50/60'
                        : 'border-slate-200 bg-slate-50/70'
                    )}>
                      <p className="text-xs font-bold text-slate-900">
                        {dest?.recipient || item.lender.name}
                        {dest?.phone ? ` · ${dest.phone}` : ''}
                      </p>
                      <p className="text-xs leading-relaxed text-slate-700">
                        {dest?.formatted_address}
                      </p>
                      {dest?.is_custom_updated && dest?.updated_at && (
                        <p className="text-[10px] font-medium text-emerald-800 pt-0.5">
                          User updated in App Devices tab on {fmtDateTime(dest.updated_at)}
                        </p>
                      )}
                      {dest?.is_custom_updated && origin?.formatted_address && (
                        <p className="text-[10px] text-slate-500 border-t border-black/5 pt-1.5 mt-1.5">
                          Original Pickup Address: {origin.formatted_address}
                        </p>
                      )}
                    </div>
                  </div>

                  {/* Admin Return Action Panel */}
                  <div className="p-5 lg:col-span-3 flex flex-col justify-center gap-2.5">
                    {!isBooked ? (
                      <>
                        <Button
                          onClick={() => openDispatchModal(item, 'book')}
                          className="w-full gap-2 text-xs font-bold bg-slate-900 hover:bg-slate-800"
                        >
                          <Truck className="h-4 w-4" />
                          Return Phone to User
                        </Button>
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => openDispatchModal(item, 'edit')}
                          className="w-full gap-1.5 text-xs"
                        >
                          <Edit3 className="h-3.5 w-3.5" />
                          Edit Return Address
                        </Button>
                      </>
                    ) : (
                      <>
                        <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-2.5 text-center space-y-0.5">
                          <div className="text-[10px] font-bold uppercase text-emerald-800">Return Dispatched</div>
                          <div className="font-mono text-xs font-bold text-emerald-950">{item.return_dispatch?.waybill}</div>
                        </div>

                        {confirmDeliveredId === item.id ? (
                          <div className="space-y-1.5">
                            <Button
                              size="sm"
                              disabled={busy}
                              onClick={() => void handleMarkDelivered(item)}
                              className="w-full bg-emerald-600 hover:bg-emerald-700 text-xs font-bold"
                            >
                              <CheckCircle2 className="h-3.5 w-3.5" />
                              {busy ? 'Confirming...' : 'Confirm Delivered to User'}
                            </Button>
                            <Button
                              size="sm"
                              variant="ghost"
                              disabled={busy}
                              onClick={() => setConfirmDeliveredId(null)}
                              className="w-full text-xs"
                            >
                              Cancel
                            </Button>
                          </div>
                        ) : (
                          <Button
                            size="sm"
                            onClick={() => setConfirmDeliveredId(item.id)}
                            className="w-full bg-emerald-600 hover:bg-emerald-700 gap-1.5 text-xs font-bold"
                          >
                            <PackageCheck className="h-4 w-4" />
                            Mark Returned to User
                          </Button>
                        )}
                      </>
                    )}
                  </div>
                </div>
              </Card>
            );
          })}
        </div>
      )}

      {/* Confirm Dispatch / Edit Address Modal */}
      {dispatchTarget && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-xs p-4"
          onClick={() => { if (!busy) setDispatchTarget(null); }}
        >
          <div
            className="w-full max-w-lg overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <form onSubmit={handleSubmit}>
              <div className="flex items-center justify-between border-b border-slate-100 bg-slate-50 px-6 py-4">
                <div>
                  <h3 className="text-base font-bold text-slate-900">
                    {dispatchMode === 'edit' ? 'Edit Return Delivery Address' : 'Confirm Return to Original Owner'}
                  </h3>
                  <p className="text-xs text-slate-500">
                    {dispatchTarget.lender.name} ({dispatchTarget.lender.user_code}) · {dispatchTarget.device.brand} {dispatchTarget.device.model}
                  </p>
                </div>
                <button
                  type="button"
                  disabled={busy}
                  onClick={() => setDispatchTarget(null)}
                  className="rounded-lg p-1 text-slate-400 hover:bg-slate-200/70"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>

              <div className="space-y-3 p-6">
                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">Recipient Name *</label>
                    <Input value={form.recipient} onChange={(e) => setForm((p) => ({ ...p, recipient: e.target.value }))} required />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">Phone Number *</label>
                    <Input value={form.phone} onChange={(e) => setForm((p) => ({ ...p, phone: e.target.value }))} required />
                  </div>
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-slate-600">Street Return Address *</label>
                  <Input value={form.address} onChange={(e) => setForm((p) => ({ ...p, address: e.target.value }))} required />
                </div>

                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">Landmark</label>
                    <Input value={form.landmark} onChange={(e) => setForm((p) => ({ ...p, landmark: e.target.value }))} />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">6-Digit Pincode *</label>
                    <Input value={form.pincode} maxLength={6} onChange={(e) => setForm((p) => ({ ...p, pincode: e.target.value }))} required />
                  </div>
                </div>

                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">City *</label>
                    <Input value={form.city} onChange={(e) => setForm((p) => ({ ...p, city: e.target.value }))} required />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">State *</label>
                    <Input value={form.state} onChange={(e) => setForm((p) => ({ ...p, state: e.target.value }))} required />
                  </div>
                </div>
              </div>

              <div className="flex items-center justify-end gap-2 border-t border-slate-100 bg-slate-50 px-6 py-4">
                <Button type="button" variant="outline" onClick={() => setDispatchTarget(null)} disabled={busy}>
                  Cancel
                </Button>
                <Button type="submit" disabled={busy}>
                  {busy ? 'Processing...' : dispatchMode === 'edit' ? 'Save Address' : 'Confirm & Return Phone'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
