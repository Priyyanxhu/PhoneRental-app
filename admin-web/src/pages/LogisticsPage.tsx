import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Truck, Search, MapPin, CheckCircle2, Clock, ShieldCheck,
  Package, ArrowUpRight, ArrowDownLeft, Send, Copy, RefreshCw, Download,
  Phone, User, Plus, Trash2, Edit3, Printer,
  Building, Home, X, Check, FileText
} from 'lucide-react';
import { api } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';
import { Modal } from '@/components/ui/Modal';
import { PageHeader, StatCard, Tabs } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';
import { cn } from '@/lib/utils';

type TrackingStep = {
  title?: string;
  status?: string;
  time?: string;
  timestamp?: string;
  done?: boolean;
  completed?: boolean;
};

type TrackingData = {
  waybill: string;
  courier?: string;
  carrier?: string;
  currentStatus?: string;
  status?: string;
  statusDescription?: string;
  expectedDelivery?: string;
  estimatedDelivery?: string;
  riderName?: string;
  riderPhone?: string;
  timeline?: TrackingStep[];
  steps?: TrackingStep[];
  consignee?: any;
};

export type ContactPhone = {
  phone: string;
  label: string;
};

export type DeliveryAddress = {
  label: string;
  address: string;
  landmark?: string;
  city?: string;
  state?: string;
  pincode: string;
};

export type Shipment = {
  id?: string;
  contract_id?: string | null;
  shipment_id?: number | string | null;
  shiprocket_order_id?: number | string | null;
  waybill: string;
  parcel_tag: string;
  booking_id: string;
  customer_name: string;
  customer_phone: string;
  pincode: string;
  phone_model: string;
  direction: 'outbound' | 'reverse_pickup' | 'forward';
  courier: string;
  status: string;
  created_at: string;
  delivery_address: string;
  landmark?: string;
  city?: string;
  state?: string;
  delivery_notes?: string;
  recipient_names: string[];
  contact_phones: ContactPhone[];
  delivery_addresses: DeliveryAddress[];
};

export function LogisticsPage() {
  // Live tracker state
  const [waybillInput, setWaybillInput] = useState('');
  const [trackingData, setTrackingData] = useState<TrackingData | null>(null);
  const [trackingLoading, setTrackingLoading] = useState(false);
  const [trackingError, setTrackingError] = useState('');

  // Toast notifications
  const toast = useToast();

  // Pincode checker state
  const [pincodeInput, setPincodeInput] = useState('');
  const [pincodeResult, setPincodeResult] = useState<any>(null);
  const [pincodeLoading, setPincodeLoading] = useState(false);

  // Shipments list & filter state
  const [shipments, setShipments] = useState<Shipment[]>([]);
  const [listLoading, setListLoading] = useState(true);
  const [listQuery, setListQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [cancelTarget, setCancelTarget] = useState<Shipment | null>(null);
  const [cancelling, setCancelling] = useState(false);
  const [pipelineBusy, setPipelineBusy] = useState('');
  const [copiedWaybill, setCopiedWaybill] = useState<string | null>(null);

  // Dispatch shipment modal
  const [isDispatchModalOpen, setIsDispatchModalOpen] = useState(false);
  const [dispatching, setDispatching] = useState(false);
  const [dispatchSuccess, setDispatchSuccess] = useState<any>(null);

  // Form with MULTIPLE names, MULTIPLE phone numbers, and MULTIPLE addresses
  const [dispatchForm, setDispatchForm] = useState({
    bookingId: '',
    customerName: '',
    alternateNames: [] as string[],
    customerPhone: '',
    alternatePhones: [] as { phone: string; label: string }[],
    deliveryAddress: '',
    landmark: '',
    city: 'Mumbai',
    state: 'Maharashtra',
    pincode: '',
    alternateAddresses: [] as DeliveryAddress[],
    phoneModel: '',
    deliveryNotes: '',
    isReversePickup: false,
  });

  // Modal for Viewing & Editing Consignee Details for an existing shipment
  const [activeConsigneeShipment, setActiveConsigneeShipment] = useState<Shipment | null>(null);
  const [editConsigneeData, setEditConsigneeData] = useState<{
    recipient_names: string[];
    contact_phones: ContactPhone[];
    delivery_addresses: DeliveryAddress[];
    delivery_notes: string;
    landmark: string;
    city: string;
    state: string;
  }>({
    recipient_names: [],
    contact_phones: [],
    delivery_addresses: [],
    delivery_notes: '',
    landmark: '',
    city: '',
    state: '',
  });
  const [savingConsignee, setSavingConsignee] = useState(false);
  const [consigneeSaveSuccess, setConsigneeSaveSuccess] = useState('');

  // Temp inputs for adding new fields inside the edit modal
  const [newRecipientNameInput, setNewRecipientNameInput] = useState('');
  const [newPhoneInput, setNewPhoneInput] = useState({ phone: '', label: 'Alternate Mobile' });
  const [newAddressInput, setNewAddressInput] = useState<DeliveryAddress>({
    label: 'Office / Alternate Address',
    address: '',
    landmark: '',
    city: '',
    state: '',
    pincode: '',
  });

  const loadShipments = useCallback(async (silent = false) => {
    if (!silent) setListLoading(true);
    try {
      const res = await api.get('/api/delivery/shipments');
      if (Array.isArray(res.data)) {
        setShipments(res.data);
      }
    } catch {
      // Keep existing state on background poll failure
    } finally {
      if (!silent) setListLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadShipments(false);
  }, [loadShipments]);

  usePoll(loadShipments, [loadShipments], { interval: 25000 });

  useEffect(() => {
    const offs = [
      onSyncEvent(SYNC_EVENTS.contractUpdated, () => { void loadShipments(); }),
      onSyncEvent(SYNC_EVENTS.listingUpdated, () => { void loadShipments(); }),
      onSyncEvent(SYNC_EVENTS.dashboardInvalidated, () => { void loadShipments(); }),
    ];
    return () => { offs.forEach((off) => off()); };
  }, [loadShipments]);

  async function trackWaybill(wb: string) {
    if (!wb.trim()) return;
    setTrackingLoading(true);
    setTrackingError('');
    try {
      const r = await api.get(`/api/delivery/track/${wb.trim()}`);
      setTrackingData(r.data);
    } catch (e: any) {
      setTrackingError(e?.response?.data?.error || 'Tracking lookup failed');
    } finally {
      setTrackingLoading(false);
    }
  }

  async function checkPincode(pin: string) {
    if (!pin.trim() || pin.trim().length !== 6) return;
    setPincodeLoading(true);
    try {
      const r = await api.get(`/api/delivery/serviceability/${pin.trim()}`);
      setPincodeResult(r.data);
    } catch {
      setPincodeResult(null);
    } finally {
      setPincodeLoading(false);
    }
  }

  // Handle Dispatch Order submission with multiple names, phones, addresses
  async function handleDispatch(e: React.FormEvent) {
    e.preventDefault();
    setDispatching(true);
    setDispatchSuccess(null);
    try {
      const payload = {
        bookingId: dispatchForm.bookingId || 'BK-' + Date.now().toString(36),
        customerName: dispatchForm.customerName.trim(),
        alternateNames: dispatchForm.alternateNames.filter(Boolean),
        customerPhone: dispatchForm.customerPhone.trim(),
        alternatePhones: dispatchForm.alternatePhones.filter((p) => p.phone.trim()),
        deliveryAddress: dispatchForm.deliveryAddress.trim(),
        landmark: dispatchForm.landmark.trim(),
        city: dispatchForm.city.trim(),
        state: dispatchForm.state.trim(),
        pincode: dispatchForm.pincode.trim(),
        alternateAddresses: dispatchForm.alternateAddresses.filter((a) => a.address.trim()),
        phoneModel: dispatchForm.phoneModel.trim(),
        deliveryNotes: dispatchForm.deliveryNotes.trim(),
        isReversePickup: dispatchForm.isReversePickup,
      };

      const r = await api.post('/api/delivery/create-shipment', payload);
      setDispatchSuccess(r.data);

      const created = r.data.shipment || {
        waybill: r.data.waybill || 'SRK' + Date.now().toString().slice(-9),
        parcel_tag: 'PR-PKT-' + Date.now().toString(36).slice(-6).toUpperCase(),
        booking_id: payload.bookingId,
        customer_name: payload.customerName,
        customer_phone: payload.customerPhone,
        pincode: payload.pincode,
        phone_model: payload.phoneModel,
        direction: payload.isReversePickup ? 'reverse_pickup' : 'outbound',
        courier: r.data.carrier || 'Shiprocket Express Logistics',
        status: r.data.status || 'MANIFESTED',
        created_at: new Date().toISOString(),
        delivery_address: payload.deliveryAddress,
        landmark: payload.landmark,
        city: payload.city,
        state: payload.state,
        delivery_notes: payload.deliveryNotes,
        recipient_names: [payload.customerName, ...payload.alternateNames],
        contact_phones: [
          { phone: payload.customerPhone, label: 'Primary Contact' },
          ...payload.alternatePhones,
        ],
        delivery_addresses: [
          {
            label: 'Primary Delivery Address',
            address: payload.deliveryAddress,
            landmark: payload.landmark,
            city: payload.city,
            state: payload.state,
            pincode: payload.pincode,
          },
          ...payload.alternateAddresses,
        ],
      };

      setShipments([created, ...shipments]);
      setWaybillInput(created.waybill);
      trackWaybill(created.waybill);

      // Reset form
      setDispatchForm({
        bookingId: '',
        customerName: '',
        alternateNames: [],
        customerPhone: '',
        alternatePhones: [],
        deliveryAddress: '',
        landmark: '',
        city: '',
        state: '',
        pincode: '',
        alternateAddresses: [],
        phoneModel: '',
        deliveryNotes: '',
        isReversePickup: false,
      });
      toast.success(
        r.data?.carrier_booked === false ? 'Shipment queued (offline mode)' : 'Shipment dispatched',
        `Waybill ${created.waybill} recorded.`
      );
      void loadShipments(true);
    } catch (err: any) {
      toast.error('Dispatch failed', err?.response?.data?.error || 'Failed to dispatch shipment');
    } finally {
      setDispatching(false);
    }
  }

  // Open Consignee Modal for a specific shipment
  function openConsigneeModal(s: Shipment) {
    setActiveConsigneeShipment(s);
    setEditConsigneeData({
      recipient_names: s.recipient_names ? [...s.recipient_names] : [s.customer_name],
      contact_phones: s.contact_phones ? [...s.contact_phones] : [{ phone: s.customer_phone, label: 'Primary' }],
      delivery_addresses: s.delivery_addresses ? [...s.delivery_addresses] : [
        {
          label: 'Primary Delivery Address',
          address: s.delivery_address || 'Address on file',
          landmark: s.landmark || '',
          city: s.city || '',
          state: s.state || '',
          pincode: s.pincode,
        },
      ],
      delivery_notes: s.delivery_notes || '',
      landmark: s.landmark || '',
      city: s.city || '',
      state: s.state || '',
    });
    setConsigneeSaveSuccess('');
  }

  // Save updated consignee info (names, phone numbers, addresses) to backend
  async function handleSaveConsignee() {
    if (!activeConsigneeShipment) return;
    setSavingConsignee(true);
    setConsigneeSaveSuccess('');
    try {
      const res = await api.put(`/api/delivery/shipments/${activeConsigneeShipment.waybill}/consignee`, editConsigneeData);
      const updated = res.data.shipment || {
        ...activeConsigneeShipment,
        ...editConsigneeData,
        customer_name: editConsigneeData.recipient_names[0] || activeConsigneeShipment.customer_name,
        customer_phone: editConsigneeData.contact_phones[0]?.phone || activeConsigneeShipment.customer_phone,
        delivery_address: editConsigneeData.delivery_addresses[0]?.address || activeConsigneeShipment.delivery_address,
        pincode: editConsigneeData.delivery_addresses[0]?.pincode || activeConsigneeShipment.pincode,
      };

      setShipments((prev) => prev.map((item) => (item.waybill === updated.waybill ? updated : item)));
      setActiveConsigneeShipment(updated);
      setConsigneeSaveSuccess('Shiprocket consignee & delivery destination updated successfully!');
      toast.success('Consignee updated', `Waybill ${updated.waybill} details saved.`);
      trackWaybill(updated.waybill);
    } catch (err: any) {
      toast.error('Update failed', err?.response?.data?.error || 'Failed to update consignee details');
    } finally {
      setSavingConsignee(false);
    }
  }

  async function handleCancelShipment() {
    if (!cancelTarget) return;
    setCancelling(true);
    try {
      const orderId = cancelTarget.shiprocket_order_id || cancelTarget.booking_id;
      const res = await api.post('/api/delivery/cancel', { orderId });
      toast.success('Shipment cancelled', res.data?.message || `Order ${orderId} cancelled.`);
      setCancelTarget(null);
      await loadShipments(true);
      if (trackingData?.waybill === cancelTarget.waybill) {
        void trackWaybill(cancelTarget.waybill);
      }
    } catch (err: any) {
      toast.error('Cancellation failed', err?.response?.data?.error || 'Could not cancel shipment');
    } finally {
      setCancelling(false);
    }
  }

  async function handleCarrierAction(s: Shipment, action: 'assign_awb' | 'pickup' | 'label') {
    if (!s.shipment_id) {
      toast.info('Local queued record', 'No external Shiprocket shipment ID is linked to this dispatch yet.');
      return;
    }
    setPipelineBusy(`${action}:${s.waybill}`);
    try {
      if (action === 'assign_awb') {
        const res = await api.post('/api/delivery/assign-awb', { shipmentId: s.shipment_id });
        toast.success('AWB requested', res.data?.awbCode ? `Assigned AWB ${res.data.awbCode}` : (res.data?.message || 'Carrier notified'));
        await loadShipments(true);
      } else if (action === 'pickup') {
        const res = await api.post('/api/delivery/schedule-pickup', { shipmentId: s.shipment_id });
        toast.success('Pickup scheduled', res.data?.pickupScheduledDate || 'Courier pickup requested');
        await loadShipments(true);
      } else {
        const res = await api.post('/api/delivery/documents/label', { shipmentId: s.shipment_id });
        if (res.data?.labelUrl) {
          window.open(res.data.labelUrl, '_blank', 'noopener,noreferrer');
        } else {
          toast.info('Shipping label unavailable', res.data?.error || 'Carrier label is not generated yet.');
        }
      }
    } catch (err: any) {
      toast.error('Carrier action failed', err?.response?.data?.error || 'Could not reach carrier');
    } finally {
      setPipelineBusy('');
    }
  }

  const kpis = useMemo(() => {
    const norm = (s: Shipment) => String(s.status || '').toUpperCase();
    const active = shipments.filter((s) => !['DELIVERED', 'CANCELLED'].includes(norm(s))).length;
    const inTransit = shipments.filter((s) => /TRANSIT|PICKED|SHIPPED/.test(norm(s))).length;
    const outForDelivery = shipments.filter((s) => /OUT_FOR_DELIVERY|OFD/.test(norm(s))).length;
    const delivered = shipments.filter((s) => norm(s) === 'DELIVERED').length;
    return { active, inTransit, outForDelivery, delivered };
  }, [shipments]);

  const filteredShipments = useMemo(() => {
    const q = listQuery.trim().toLowerCase();
    return shipments.filter((s) => {
      const upper = String(s.status || '').toUpperCase();
      if (statusFilter === 'active' && ['DELIVERED', 'CANCELLED'].includes(upper)) return false;
      if (statusFilter === 'reverse_pickup' && s.direction !== 'reverse_pickup') return false;
      if (statusFilter === 'forward' && s.direction === 'reverse_pickup') return false;
      if (statusFilter === 'delivered' && upper !== 'DELIVERED') return false;
      if (statusFilter === 'cancelled' && upper !== 'CANCELLED') return false;
      if (!q) return true;
      return [s.waybill, s.parcel_tag, s.booking_id, s.customer_name, s.customer_phone, s.phone_model, s.pincode, s.courier]
        .filter(Boolean)
        .some((v) => String(v).toLowerCase().includes(q));
    });
  }, [shipments, listQuery, statusFilter]);

  const shipmentTabCounts = useMemo(() => {
    const norm = (s: Shipment) => String(s.status || '').toUpperCase();
    return {
      all: shipments.length,
      active: shipments.filter((s) => !['DELIVERED', 'CANCELLED'].includes(norm(s))).length,
      forward: shipments.filter((s) => s.direction !== 'reverse_pickup').length,
      reverse_pickup: shipments.filter((s) => s.direction === 'reverse_pickup').length,
      delivered: shipments.filter((s) => norm(s) === 'DELIVERED').length,
      cancelled: shipments.filter((s) => norm(s) === 'CANCELLED').length,
    };
  }, [shipments]);

  function copyWaybill(wb: string) {
    if (!wb) return;
    navigator.clipboard.writeText(wb).then(() => {
      setCopiedWaybill(wb);
      toast.success('Copied AWB', `${wb} copied to clipboard.`);
      window.setTimeout(() => setCopiedWaybill(null), 1800);
    });
  }

  function exportShipmentsCsv() {
    const esc = (v: unknown) => `"${String(v ?? '').replace(/"/g, '""')}"`;
    const header = ['Waybill', 'Parcel Tag', 'Direction', 'Customer', 'Phone', 'Address', 'Pincode', 'Device Model', 'Courier', 'Status'];
    const rows = filteredShipments.map((s) => [
      s.waybill,
      s.parcel_tag,
      s.direction,
      s.customer_name,
      s.customer_phone,
      s.delivery_address,
      s.pincode,
      s.phone_model,
      s.courier,
      s.status,
    ]);
    const csv = [header.map(esc).join(','), ...rows.map((r) => r.map(esc).join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent_logistics_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  // Find currently tracked shipment if in local list
  const currentTrackedShipment = shipments.find((s) => s.waybill === waybillInput.trim()) ||
    (trackingData?.consignee ? {
      ...trackingData.consignee,
      waybill: trackingData.waybill,
      courier: trackingData.courier || 'Shiprocket Logistics',
      status: trackingData.currentStatus || 'IN_TRANSIT',
    } : shipments[0]);

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Courier & Custody Dispatch"
        title="Logistics & Live AWB Tracking"
        description="Track live Shiprocket courier milestones, verify pincode serviceability, manage consignee handover info, and trigger doorstep pickups."
        actions={(
          <div className="flex flex-wrap items-center gap-2">
            <Button variant="outline" size="sm" onClick={() => void loadShipments(false)} disabled={listLoading} className="gap-1.5 text-xs">
              <RefreshCw className={cn('w-3.5 h-3.5', listLoading && 'animate-spin')} /> {listLoading ? 'Syncing...' : 'Refresh'}
            </Button>
            <Button variant="outline" size="sm" onClick={exportShipmentsCsv} disabled={!filteredShipments.length} className="gap-1.5 text-xs">
              <Download className="w-3.5 h-3.5" /> Export CSV ({filteredShipments.length})
            </Button>
            <Button size="sm" onClick={() => setIsDispatchModalOpen(true)} className="gap-1.5 text-xs bg-emerald-600 hover:bg-emerald-700 text-white font-semibold">
              <Send className="w-3.5 h-3.5" /> Dispatch Shipment
            </Button>
          </div>
        )}
      >
        <div className="mt-3 flex flex-wrap items-center gap-2 text-[11px]">
          <Badge variant="info" className="gap-1 font-semibold">
            <Truck className="h-3 w-3" />
            {shipments.length} Total Dispatches
          </Badge>
          <span className="rounded-full border border-slate-200 bg-white px-2.5 py-0.5 font-medium text-slate-600">
            Reverse Pickups: <strong className="text-slate-900">{shipmentTabCounts.reverse_pickup}</strong>
          </span>
          <span className="rounded-full border border-slate-200 bg-white px-2.5 py-0.5 font-medium text-slate-600">
            OTP Handover Pending: <strong className="text-amber-700">{kpis.outForDelivery}</strong>
          </span>
        </div>
      </PageHeader>

      {/* Interactive Live KPI Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Active Shipments"
          value={kpis.active}
          icon={Truck}
          tone="slate"
          hint="Click to view in-flight orders"
          onClick={() => setStatusFilter('active')}
        />
        <StatCard
          label="In Transit"
          value={kpis.inTransit}
          icon={Clock}
          tone="blue"
          hint="Moving between hubs"
          onClick={() => setStatusFilter('all')}
        />
        <StatCard
          label="Out for Delivery (OTP)"
          value={kpis.outForDelivery}
          icon={Package}
          tone="amber"
          hint="Awaiting 6-digit handover OTP"
          onClick={() => setStatusFilter('active')}
        />
        <StatCard
          label="Delivered"
          value={kpis.delivered}
          icon={CheckCircle2}
          tone="emerald"
          hint="Successfully handed over"
          onClick={() => setStatusFilter('delivered')}
        />
      </div>

      {/* Live Waybill Tracking & Serviceability Tools */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Left: Live AWB Tracking Console */}
        <div className="lg:col-span-8 space-y-4">
          <Card className="overflow-hidden border-slate-200/90">
            <CardHeader className="pb-3 border-b border-slate-100 bg-slate-50/70">
              <CardTitle className="text-sm font-bold flex items-center justify-between gap-2">
                <span className="flex items-center gap-2">
                  <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-emerald-100 text-emerald-700">
                    <Truck className="w-4 h-4" />
                  </div>
                  Live Shiprocket &amp; Delhivery AWB Tracker
                </span>
                <Button size="sm" onClick={() => setIsDispatchModalOpen(true)} className="gap-1.5 text-xs bg-slate-900 hover:bg-slate-800 text-white">
                  <Send className="w-3.5 h-3.5" /> New Dispatch
                </Button>
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-4 pt-4">
              <div className="flex flex-col sm:flex-row gap-2">
                <div className="relative flex-1">
                  <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                  <Input
                    placeholder="Enter Waybill AWB (e.g. SRK928471924, DLHV...)"
                    value={waybillInput}
                    onChange={(e) => setWaybillInput(e.target.value)}
                    className="pl-9 h-10 font-mono text-xs bg-slate-50 focus:bg-white rounded-xl"
                  />
                </div>
                <Button onClick={() => trackWaybill(waybillInput)} disabled={trackingLoading} className="h-10 px-4">
                  {trackingLoading ? 'Tracking...' : 'Track AWB'}
                </Button>
              </div>

              {shipments.length > 0 && (
                <div className="flex flex-wrap items-center gap-1.5 text-[11px]">
                  <span className="text-slate-400 font-medium mr-1">Quick Track:</span>
                  {shipments.slice(0, 4).map((s) => (
                    <button
                      key={s.waybill}
                      type="button"
                      onClick={() => {
                        setWaybillInput(s.waybill);
                        void trackWaybill(s.waybill);
                      }}
                      className={cn(
                        'rounded-md border px-2 py-0.5 font-mono text-[10px] font-semibold transition-colors',
                        waybillInput.trim() === s.waybill
                          ? 'border-emerald-500 bg-emerald-50 text-emerald-800'
                          : 'border-slate-200 bg-slate-50 text-slate-600 hover:bg-slate-100'
                      )}
                    >
                      {s.waybill}
                    </button>
                  ))}
                </div>
              )}

              {trackingError && (
                <div className="p-3 bg-red-50 text-red-700 text-xs rounded-lg border border-red-200">
                  {trackingError}
                </div>
              )}

              {trackingData && (
                <div className="border border-slate-200 rounded-xl p-5 space-y-5 bg-slate-50/50">
                  {/* Summary bar */}
                  <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-slate-200 pb-4">
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="font-mono font-bold text-slate-900 text-base">{trackingData.waybill}</span>
                        <Badge variant="success">
                          {trackingData.currentStatus || trackingData.status || 'IN_TRANSIT'}
                        </Badge>
                      </div>
                      <div className="text-xs text-slate-500 mt-1">
                        Carrier: <strong>{trackingData.courier || trackingData.carrier || 'Shiprocket Logistics'}</strong>
                      </div>
                    </div>
                    <div className="text-left sm:text-right">
                      <div className="text-xs text-slate-500">Expected Doorstep Delivery</div>
                      <div className="text-sm font-semibold text-emerald-700">
                        {trackingData.expectedDelivery || trackingData.estimatedDelivery ? (
                          new Date(trackingData.estimatedDelivery || trackingData.expectedDelivery || '').toLocaleDateString('en-IN', { weekday: 'short', month: 'short', day: 'numeric' })
                        ) : 'ETA pending'}
                      </div>
                    </div>
                  </div>

                  {/* Rider Contact Card */}
                  {trackingData.riderName && (
                    <div className="flex items-center justify-between p-3 bg-white rounded-lg border border-slate-200 text-xs">
                      <div className="flex items-center gap-2.5">
                        <User className="w-4 h-4 text-slate-500" />
                        <div>
                          <div className="font-semibold text-slate-800">{trackingData.riderName} (Delivery Agent)</div>
                          <div className="text-slate-500">Doorstep OTP verification required</div>
                        </div>
                      </div>
                      <a
                        href={`tel:${trackingData.riderPhone}`}
                        className="flex items-center gap-1.5 text-emerald-700 font-semibold bg-emerald-50 px-2.5 py-1 rounded-md border border-emerald-200"
                      >
                        <Phone className="w-3.5 h-3.5" /> {trackingData.riderPhone}
                      </a>
                    </div>
                  )}

                  {/* ======================================================== */}
                  {/* SHIPROCKET CONSIGNEE & DESTINATION DETAILS DISPLAY CARD */}
                  {/* ======================================================== */}
                  {currentTrackedShipment && (
                    <div className="bg-white rounded-xl border border-emerald-200 p-4 space-y-3.5 shadow-xs">
                      <div className="flex items-center justify-between border-b pb-2.5">
                        <div className="flex items-center gap-2">
                          <div className="w-7 h-7 rounded-lg bg-emerald-100 text-emerald-800 flex items-center justify-center font-bold text-xs">
                            <MapPin className="w-4 h-4 text-emerald-700" />
                          </div>
                          <div>
                            <h4 className="text-xs font-bold text-slate-900">
                              Shiprocket Consignee &amp; Handover Destination
                            </h4>
                            <p className="text-[11px] text-slate-500">
                              Delivery personnel has the following recipient, contact, and address records:
                            </p>
                          </div>
                        </div>

                        <div className="flex flex-wrap items-center gap-1.5">
                          {currentTrackedShipment.shipment_id && (
                            <>
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={pipelineBusy === `assign_awb:${currentTrackedShipment.waybill}`}
                                onClick={() => void handleCarrierAction(currentTrackedShipment as Shipment, 'assign_awb')}
                                className="h-7 text-xs gap-1"
                              >
                                Assign AWB
                              </Button>
                              <Button
                                size="sm"
                                variant="outline"
                                disabled={pipelineBusy === `pickup:${currentTrackedShipment.waybill}`}
                                onClick={() => void handleCarrierAction(currentTrackedShipment as Shipment, 'pickup')}
                                className="h-7 text-xs gap-1"
                              >
                                Pickup
                              </Button>
                            </>
                          )}
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => openConsigneeModal(currentTrackedShipment)}
                            className="h-7 text-xs gap-1 border-emerald-300 text-emerald-700 hover:bg-emerald-50"
                          >
                            <Edit3 className="w-3 h-3" /> Edit / Add Info
                          </Button>
                        </div>
                      </div>

                      {/* Recipient Names & Contacts Grid */}
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
                        {/* 1. Recipient Names */}
                        <div className="space-y-1.5 bg-slate-50 p-3 rounded-lg border border-slate-100">
                          <div className="text-[11px] font-bold text-slate-700 flex items-center gap-1.5">
                            <User className="w-3.5 h-3.5 text-emerald-600" />
                            Recipient Person(s)
                          </div>
                          <div className="space-y-1">
                            {(currentTrackedShipment.recipient_names || [currentTrackedShipment.customer_name]).map((name: string, idx: number) => (
                              <div key={idx} className="flex items-center gap-1.5 font-semibold text-slate-800 text-xs">
                                <span className="w-1.5 h-1.5 rounded-full bg-emerald-500" />
                                <span>{name}</span>
                                {idx === 0 && (
                                  <Badge className="bg-emerald-100 text-emerald-800 text-[9px] px-1.5 py-0">Primary</Badge>
                                )}
                              </div>
                            ))}
                          </div>
                        </div>

                        {/* 2. Phone Numbers */}
                        <div className="space-y-1.5 bg-slate-50 p-3 rounded-lg border border-slate-100">
                          <div className="text-[11px] font-bold text-slate-700 flex items-center gap-1.5">
                            <Phone className="w-3.5 h-3.5 text-emerald-600" />
                            Contact Phone Numbers
                          </div>
                          <div className="space-y-1">
                            {(currentTrackedShipment.contact_phones || [{ phone: currentTrackedShipment.customer_phone, label: 'Primary Contact' }]).map((cp: ContactPhone, idx: number) => (
                              <div key={idx} className="flex items-center justify-between text-xs">
                                <div className="flex items-center gap-1.5">
                                  <span className="w-1.5 h-1.5 rounded-full bg-blue-500" />
                                  <span className="font-mono font-semibold text-slate-900">+91 {cp.phone}</span>
                                  <span className="text-[10px] text-slate-500">({cp.label})</span>
                                </div>
                                <a
                                  href={`tel:${cp.phone}`}
                                  className="text-[10px] text-emerald-600 font-bold hover:underline"
                                >
                                  Call
                                </a>
                              </div>
                            ))}
                          </div>
                        </div>
                      </div>

                      {/* 3. Delivery Addresses */}
                      <div className="space-y-2 bg-slate-50 p-3 rounded-lg border border-slate-100 text-xs">
                        <div className="text-[11px] font-bold text-slate-700 flex items-center gap-1.5">
                          <MapPin className="w-3.5 h-3.5 text-emerald-600" />
                          Delivery Addresses on File ({(currentTrackedShipment.delivery_addresses || []).length || 1})
                        </div>
                        <div className="space-y-2">
                          {(currentTrackedShipment.delivery_addresses || [
                            {
                              label: 'Primary Delivery Address',
                              address: currentTrackedShipment.delivery_address || 'Address on file',
                              landmark: currentTrackedShipment.landmark,
                              city: currentTrackedShipment.city || 'Mumbai',
                              state: currentTrackedShipment.state || 'Maharashtra',
                              pincode: currentTrackedShipment.pincode,
                            },
                          ]).map((addr: DeliveryAddress, idx: number) => (
                            <div key={idx} className="p-2.5 bg-white rounded-md border border-slate-200">
                              <div className="flex items-center justify-between mb-0.5">
                                <span className="font-bold text-[11px] text-slate-800 flex items-center gap-1">
                                  {addr.label.includes('Office') ? <Building className="w-3 h-3 text-blue-600" /> : <Home className="w-3 h-3 text-emerald-600" />}
                                  {addr.label}
                                </span>
                                <Badge className="text-[9px] bg-slate-100 text-slate-700">PIN: {addr.pincode}</Badge>
                              </div>
                              <p className="text-slate-600 text-xs leading-relaxed">
                                {addr.address}
                                {addr.landmark && <span className="text-slate-500"> (Landmark: {addr.landmark})</span>}
                                {addr.city && <span>, {addr.city}</span>}
                                {addr.state && <span>, {addr.state}</span>}
                              </p>
                            </div>
                          ))}
                        </div>
                      </div>

                      {/* 4. Special Instructions & OTP Requirement */}
                      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 p-2.5 bg-amber-50 rounded-lg border border-amber-200 text-amber-900 text-xs">
                        <div className="flex items-start gap-2">
                          <ShieldCheck className="w-4 h-4 text-amber-700 shrink-0 mt-0.5" />
                          <div>
                            <span className="font-bold">Courier Instruction: </span>
                            <span>{currentTrackedShipment.delivery_notes || 'Handover strictly upon 6-digit OTP verification.'}</span>
                          </div>
                        </div>
                        <div className="font-mono text-[11px] bg-amber-100/80 px-2 py-0.5 rounded text-amber-950 font-bold shrink-0">
                          Seal Tag: {currentTrackedShipment.parcel_tag}
                        </div>
                      </div>
                    </div>
                  )}

                  {/* Visual Step-by-Step Progress Timeline */}
                  <div>
                    <h4 className="text-xs font-semibold text-slate-700 uppercase tracking-wide mb-3">
                      Shipment Journey Milestones
                    </h4>
                    <div className="space-y-4 relative pl-6 before:absolute before:left-2 before:top-2 before:bottom-2 before:w-0.5 before:bg-slate-200">
                      {(trackingData.timeline || trackingData.steps || []).map((step, idx) => {
                        const isDone = step.done || step.completed;
                        return (
                          <div key={idx} className="relative flex items-start gap-3">
                            <div
                              className={`absolute -left-6 top-0.5 w-4 h-4 rounded-full border-2 bg-white flex items-center justify-center ${
                                isDone ? 'border-emerald-600 bg-emerald-600 text-white' : 'border-slate-300'
                              }`}
                            >
                              {isDone && <CheckCircle2 className="w-3 h-3 text-white" />}
                            </div>
                            <div className="flex-1">
                              <div className={`text-xs font-medium ${isDone ? 'text-slate-900 font-semibold' : 'text-slate-400'}`}>
                                {step.title || step.status}
                              </div>
                              <div className="text-[11px] text-slate-400">
                                {step.time || (step.timestamp ? new Date(step.timestamp).toLocaleString('en-IN') : 'Pending')}
                              </div>
                            </div>
                          </div>
                        );
                      })}
                    </div>
                  </div>
                </div>
              )}
            </CardContent>
          </Card>
        </div>

        {/* Right: Pincode Serviceability Tool */}
        <div className="lg:col-span-4 space-y-4">
          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-base flex items-center gap-2">
                <MapPin className="w-4 h-4 text-emerald-600" /> Pincode Serviceability
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-4 pt-0">
              <div className="flex gap-2">
                <Input
                  placeholder="6-digit PIN (e.g. 400001)"
                  maxLength={6}
                  value={pincodeInput}
                  onChange={(e) => setPincodeInput(e.target.value)}
                  className="font-mono text-xs"
                />
                <Button size="sm" onClick={() => checkPincode(pincodeInput)} disabled={pincodeLoading}>
                  Check
                </Button>
              </div>

              {pincodeResult && (
                <div className="p-4 bg-slate-50 border rounded-xl space-y-2.5 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-slate-900">PIN Code {pincodeResult.pincode}</span>
                    <Badge variant={pincodeResult.isServiceable ? 'success' : 'danger'}>
                      {pincodeResult.isServiceable ? 'Serviceable' : 'Unavailable'}
                    </Badge>
                  </div>
                  <div className="text-slate-600">
                    Courier Partner: <strong>{pincodeResult.courierPartner || 'Shiprocket Express'}</strong>
                  </div>
                  <div className="text-slate-600">
                    Estimated Transit: <strong>{pincodeResult.estimatedDays || 2} Business Days</strong>
                  </div>
                  <div className="flex items-center gap-1.5 text-emerald-700 font-medium">
                    <ShieldCheck className="w-3.5 h-3.5" />
                    <span>Transit Insurance &amp; Tamper Bag Included</span>
                  </div>
                </div>
              )}
            </CardContent>
          </Card>

          {/* Logistics SOP Alert */}
          <Card className="bg-emerald-950 text-white border-0">
            <CardContent className="p-4 space-y-2 text-xs">
              <div className="font-semibold text-emerald-400 flex items-center gap-1.5">
                <ShieldCheck className="w-4 h-4" /> Tamper-Proof Custody Protocol
              </div>
              <p className="text-emerald-100/80 leading-relaxed text-[11px]">
                All smartphone shipments are transported in sealed tamper-proof envelopes with unique barcoded security seals. Handover is completed only upon renter verification of the 6-digit OTP.
              </p>
            </CardContent>
          </Card>
        </div>
      </div>

      {/* Recent Shipments Directory */}
      <Card className="overflow-hidden border-slate-200/90">
        <CardContent className="p-0">
          <div className="p-4 border-b border-slate-100 bg-slate-50/60 space-y-3">
            <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
              <div>
                <h2 className="text-sm font-bold text-slate-900">Courier Dispatches ({filteredShipments.length} / {shipments.length})</h2>
                <p className="text-[11px] text-slate-500">
                  Inspect live status, update consignee destinations, trigger carrier pickups/labels, or cancel active orders.
                </p>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <div className="relative w-64">
                  <Search className="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                  <Input
                    placeholder="Search AWB, name, pincode..."
                    value={listQuery}
                    onChange={(e) => setListQuery(e.target.value)}
                    className="pl-8 h-9 text-xs bg-white rounded-xl"
                  />
                </div>
                <Button
                  size="sm"
                  onClick={() => setIsDispatchModalOpen(true)}
                  className="gap-1.5 text-xs h-9 bg-emerald-600 hover:bg-emerald-700 text-white"
                >
                  <Plus className="w-3.5 h-3.5" /> New Dispatch
                </Button>
              </div>
            </div>
            <Tabs
              value={statusFilter}
              onChange={setStatusFilter}
              tabs={[
                { id: 'all', label: 'All Dispatches', count: shipmentTabCounts.all },
                { id: 'active', label: 'Active', count: shipmentTabCounts.active },
                { id: 'forward', label: 'Forward Handover', count: shipmentTabCounts.forward },
                { id: 'reverse_pickup', label: 'Reverse Pickup', count: shipmentTabCounts.reverse_pickup },
                { id: 'delivered', label: 'Delivered', count: shipmentTabCounts.delivered },
                { id: 'cancelled', label: 'Cancelled', count: shipmentTabCounts.cancelled },
              ]}
            />
          </div>
          <div className="overflow-x-auto">
            <Table>
              <thead>
                <tr>
                  <Th>Waybill &amp; Tag</Th>
                  <Th>Direction</Th>
                  <Th>Customer &amp; Contacts</Th>
                  <Th>Delivery Address</Th>
                  <Th>Device &amp; Courier</Th>
                  <Th>Status</Th>
                  <Th className="text-right">Actions</Th>
                </tr>
              </thead>
              <tbody>
                {filteredShipments.length === 0 ? (
                  <tr>
                    <td colSpan={7} className="p-8 text-center text-xs text-slate-500">
                      {listLoading ? 'Loading dispatches...' : 'No courier dispatches match your current search or filter.'}
                    </td>
                  </tr>
                ) : filteredShipments.map((s) => {
                  const names = s.recipient_names || [s.customer_name];
                  const phones = s.contact_phones || [{ phone: s.customer_phone, label: 'Primary' }];
                  const addresses = s.delivery_addresses || [
                    { label: 'Primary', address: s.delivery_address, pincode: s.pincode },
                  ];

                  return (
                    <tr key={s.waybill} className="hover:bg-slate-50/70 transition-colors">
                      <Td>
                        <div className="inline-flex items-center gap-1.5 rounded-md border border-slate-200 bg-slate-50 px-2 py-0.5 font-mono text-xs font-bold text-slate-900">
                          <span>{s.waybill}</span>
                          <button
                            type="button"
                            onClick={() => copyWaybill(s.waybill)}
                            className="text-slate-400 hover:text-slate-700"
                            title="Copy AWB"
                          >
                            {copiedWaybill === s.waybill ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                          </button>
                        </div>
                        <div className="font-mono text-[10px] text-slate-400 mt-1">{s.parcel_tag}</div>
                      </Td>
                      <Td>
                        {s.direction === 'reverse_pickup' ? (
                          <span className="inline-flex items-center gap-1 rounded-full border border-purple-200 bg-purple-50 px-2.5 py-0.5 text-[11px] text-purple-700 font-semibold">
                            <ArrowDownLeft className="w-3 h-3" /> Reverse Pickup
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1 rounded-full border border-blue-200 bg-blue-50 px-2.5 py-0.5 text-[11px] text-blue-700 font-semibold">
                            <ArrowUpRight className="w-3 h-3" /> Handover
                          </span>
                        )}
                      </Td>

                      <Td>
                        <div className="font-semibold text-slate-900 text-xs flex items-center gap-1.5">
                          {s.customer_name}
                          {names.length > 1 && (
                            <span className="text-[10px] bg-slate-100 text-slate-600 px-1.5 py-0.2 rounded font-semibold" title={`Alternate names: ${names.slice(1).join(', ')}`}>
                              +{names.length - 1}
                            </span>
                          )}
                        </div>
                        <div className="text-[11px] font-mono text-slate-500 mt-0.5">
                          +91 {s.customer_phone}
                          {phones.length > 1 && (
                            <span className="ml-1 text-[10px] bg-blue-50 text-blue-700 font-semibold px-1 py-0.2 rounded font-sans">
                              +{phones.length - 1}
                            </span>
                          )}
                        </div>
                      </Td>

                      <Td>
                        <div className="text-xs text-slate-700 max-w-xs truncate" title={s.delivery_address}>
                          {s.delivery_address || 'Address on file'}
                        </div>
                        <div className="text-[11px] text-slate-500 font-mono">
                          PIN {s.pincode}
                          {addresses.length > 1 && (
                            <span className="ml-1.5 text-[10px] bg-emerald-50 text-emerald-700 font-semibold px-1.5 py-0.2 rounded font-sans">
                              +{addresses.length - 1} addr
                            </span>
                          )}
                        </div>
                      </Td>

                      <Td>
                        <div className="text-xs text-slate-800 font-semibold">{s.phone_model}</div>
                        <div className="text-[11px] text-slate-500 mt-0.5">{s.courier}</div>
                      </Td>
                      <Td>
                        <Badge
                          variant={
                            s.status === 'DELIVERED' ? 'success' :
                            s.status === 'CANCELLED' ? 'danger' :
                            s.status === 'OUT_FOR_DELIVERY' ? 'warning' : 'default'
                          }
                        >
                          {s.status}
                        </Badge>
                      </Td>
                      <Td className="text-right">
                        <div className="flex items-center justify-end gap-1.5 flex-wrap">
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => openConsigneeModal(s)}
                            className="text-xs gap-1 h-7 border-slate-300 hover:bg-slate-100"
                          >
                            <FileText className="w-3 h-3 text-emerald-600" />
                            Consignee
                          </Button>
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => {
                              setWaybillInput(s.waybill);
                              trackWaybill(s.waybill);
                              window.scrollTo({ top: 0, behavior: 'smooth' });
                            }}
                            className="text-xs h-7"
                          >
                            Track
                          </Button>
                          {s.shipment_id && !['DELIVERED', 'CANCELLED'].includes(String(s.status || '').toUpperCase()) && (
                            <Button
                              size="sm"
                              variant="outline"
                              disabled={pipelineBusy === `label:${s.waybill}`}
                              onClick={() => void handleCarrierAction(s, 'label')}
                              className="text-xs h-7 gap-1"
                              title="Open Shiprocket Shipping Label"
                            >
                              <Printer className="w-3 h-3" /> Label
                            </Button>
                          )}
                          {!['DELIVERED', 'CANCELLED'].includes(String(s.status || '').toUpperCase()) && (
                            <Button
                              size="sm"
                              variant="destructive"
                              onClick={() => setCancelTarget(s)}
                              className="text-xs h-7"
                            >
                              Cancel
                            </Button>
                          )}
                        </div>
                      </Td>
                    </tr>
                  );
                })}
              </tbody>
            </Table>
          </div>
        </CardContent>
      </Card>

      {/* ======================================================== */}
      {/* MODAL 1: DISPATCH SHIPMENT (WITH MULTIPLE NAMES, PHONES, ADDRESSES) */}
      {/* ======================================================== */}
      {isDispatchModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-2xl w-full p-6 shadow-2xl space-y-4 my-8 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b pb-3">
              <div>
                <h3 className="text-lg font-bold text-slate-900 flex items-center gap-2">
                  <Send className="w-5 h-5 text-emerald-600" />
                  Dispatch Courier Order to Shiprocket
                </h3>
                <p className="text-xs text-slate-500">
                  Provide primary and alternate contact names, phone numbers, and delivery addresses for the courier team.
                </p>
              </div>
              <button
                onClick={() => { setIsDispatchModalOpen(false); setDispatchSuccess(null); }}
                className="text-slate-400 hover:text-slate-600 text-xl font-bold p-1"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {dispatchSuccess && (
              <div className="p-3 bg-emerald-50 text-emerald-800 rounded-lg text-xs font-medium border border-emerald-200">
                Shipment order created! Generated Waybill: <strong className="font-mono">{dispatchSuccess.waybill}</strong>
              </div>
            )}

            <form onSubmit={handleDispatch} className="space-y-4 text-xs">
              {/* Device and Booking Info */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">Smartphone Model *</label>
                  <Input
                    required
                    placeholder="e.g. Apple iPhone 15 Pro (256 GB)"
                    value={dispatchForm.phoneModel}
                    onChange={(e) => setDispatchForm({ ...dispatchForm, phoneModel: e.target.value })}
                  />
                </div>
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">Order / Booking ID</label>
                  <Input
                    placeholder="e.g. BK-IP15P-8921"
                    value={dispatchForm.bookingId}
                    onChange={(e) => setDispatchForm({ ...dispatchForm, bookingId: e.target.value })}
                  />
                </div>
              </div>

              {/* SECTION 1: RECIPIENT NAMES (PRIMARY + OPTION TO ADD MULTIPLE) */}
              <div className="p-3.5 bg-slate-50 rounded-xl border border-slate-200 space-y-2.5">
                <div className="flex items-center justify-between">
                  <label className="font-bold text-slate-900 flex items-center gap-1.5">
                    <User className="w-4 h-4 text-emerald-600" />
                    Recipient Name(s) *
                  </label>
                  <button
                    type="button"
                    onClick={() =>
                      setDispatchForm((prev) => ({
                        ...prev,
                        alternateNames: [...prev.alternateNames, ''],
                      }))
                    }
                    className="text-emerald-700 hover:text-emerald-800 font-semibold text-[11px] flex items-center gap-1 bg-emerald-50 px-2 py-0.5 rounded border border-emerald-200"
                  >
                    <Plus className="w-3 h-3" /> Add Alternate Recipient Name
                  </button>
                </div>

                <div>
                  <label className="text-[11px] font-semibold text-slate-600 block mb-1">Primary Recipient Full Name *</label>
                  <Input
                    required
                    placeholder="e.g. Amit Sharma (Primary Renter)"
                    value={dispatchForm.customerName}
                    onChange={(e) => setDispatchForm({ ...dispatchForm, customerName: e.target.value })}
                  />
                </div>

                {dispatchForm.alternateNames.map((altName, idx) => (
                  <div key={idx} className="flex items-center gap-2">
                    <Input
                      placeholder={`Alternate Recipient ${idx + 1} (e.g. Spouse / Colleague / Security)`}
                      value={altName}
                      onChange={(e) => {
                        const updated = [...dispatchForm.alternateNames];
                        updated[idx] = e.target.value;
                        setDispatchForm({ ...dispatchForm, alternateNames: updated });
                      }}
                      className="flex-1"
                    />
                    <button
                      type="button"
                      onClick={() => {
                        setDispatchForm({
                          ...dispatchForm,
                          alternateNames: dispatchForm.alternateNames.filter((_, i) => i !== idx),
                        });
                      }}
                      className="p-2 text-red-500 hover:bg-red-50 rounded-lg"
                      title="Remove name"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                ))}
              </div>

              {/* SECTION 2: PHONE NUMBERS (PRIMARY + OPTION TO ADD MULTIPLE) */}
              <div className="p-3.5 bg-slate-50 rounded-xl border border-slate-200 space-y-2.5">
                <div className="flex items-center justify-between">
                  <label className="font-bold text-slate-900 flex items-center gap-1.5">
                    <Phone className="w-4 h-4 text-emerald-600" />
                    Contact Phone Numbers *
                  </label>
                  <button
                    type="button"
                    onClick={() =>
                      setDispatchForm((prev) => ({
                        ...prev,
                        alternatePhones: [...prev.alternatePhones, { phone: '', label: 'Alternate Mobile' }],
                      }))
                    }
                    className="text-emerald-700 hover:text-emerald-800 font-semibold text-[11px] flex items-center gap-1 bg-emerald-50 px-2 py-0.5 rounded border border-emerald-200"
                  >
                    <Plus className="w-3 h-3" /> Add Another Phone Number
                  </button>
                </div>

                <div>
                  <label className="text-[11px] font-semibold text-slate-600 block mb-1">Primary Mobile Number (Used for OTP) *</label>
                  <Input
                    required
                    placeholder="9833445566"
                    value={dispatchForm.customerPhone}
                    onChange={(e) => setDispatchForm({ ...dispatchForm, customerPhone: e.target.value })}
                  />
                </div>

                {dispatchForm.alternatePhones.map((altPhone, idx) => (
                  <div key={idx} className="grid grid-cols-12 gap-2 items-center">
                    <div className="col-span-4">
                      <Input
                        placeholder="Label (e.g. WhatsApp / Office)"
                        value={altPhone.label}
                        onChange={(e) => {
                          const updated = [...dispatchForm.alternatePhones];
                          updated[idx].label = e.target.value;
                          setDispatchForm({ ...dispatchForm, alternatePhones: updated });
                        }}
                      />
                    </div>
                    <div className="col-span-7">
                      <Input
                        placeholder="Alternate Phone (e.g. 9820112233)"
                        value={altPhone.phone}
                        onChange={(e) => {
                          const updated = [...dispatchForm.alternatePhones];
                          updated[idx].phone = e.target.value;
                          setDispatchForm({ ...dispatchForm, alternatePhones: updated });
                        }}
                      />
                    </div>
                    <div className="col-span-1 flex justify-center">
                      <button
                        type="button"
                        onClick={() => {
                          setDispatchForm({
                            ...dispatchForm,
                            alternatePhones: dispatchForm.alternatePhones.filter((_, i) => i !== idx),
                          });
                        }}
                        className="p-1.5 text-red-500 hover:bg-red-50 rounded-lg"
                        title="Remove phone"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>

              {/* SECTION 3: DELIVERY ADDRESSES (PRIMARY + OPTION TO ADD MULTIPLE) */}
              <div className="p-3.5 bg-slate-50 rounded-xl border border-slate-200 space-y-2.5">
                <div className="flex items-center justify-between">
                  <label className="font-bold text-slate-900 flex items-center gap-1.5">
                    <MapPin className="w-4 h-4 text-emerald-600" />
                    Delivery Addresses *
                  </label>
                  <button
                    type="button"
                    onClick={() =>
                      setDispatchForm((prev) => ({
                        ...prev,
                        alternateAddresses: [
                          ...prev.alternateAddresses,
                          {
                            label: 'Office / Workplace (Alternate Address)',
                            address: '',
                            landmark: '',
                            city: 'Mumbai',
                            state: 'Maharashtra',
                            pincode: '400051',
                          },
                        ],
                      }))
                    }
                    className="text-emerald-700 hover:text-emerald-800 font-semibold text-[11px] flex items-center gap-1 bg-emerald-50 px-2 py-0.5 rounded border border-emerald-200"
                  >
                    <Plus className="w-3 h-3" /> Add Alternate Address
                  </button>
                </div>

                {/* Primary Address */}
                <div className="p-3 bg-white rounded-lg border border-slate-200 space-y-2">
                  <div className="font-semibold text-slate-800 text-[11px] flex items-center justify-between">
                    <span>Primary Doorstep Delivery Address</span>
                    <Badge className="text-[9px] bg-emerald-100 text-emerald-800">Default</Badge>
                  </div>
                  <Input
                    required
                    placeholder="Building Name, Flat / Floor No, Street, Road"
                    value={dispatchForm.deliveryAddress}
                    onChange={(e) => setDispatchForm({ ...dispatchForm, deliveryAddress: e.target.value })}
                  />
                  <div className="grid grid-cols-3 gap-2">
                    <Input
                      placeholder="Landmark"
                      value={dispatchForm.landmark}
                      onChange={(e) => setDispatchForm({ ...dispatchForm, landmark: e.target.value })}
                    />
                    <Input
                      placeholder="City"
                      value={dispatchForm.city}
                      onChange={(e) => setDispatchForm({ ...dispatchForm, city: e.target.value })}
                    />
                    <Input
                      required
                      maxLength={6}
                      placeholder="Pincode"
                      value={dispatchForm.pincode}
                      onChange={(e) => setDispatchForm({ ...dispatchForm, pincode: e.target.value })}
                    />
                  </div>
                </div>

                {/* Alternate Addresses */}
                {dispatchForm.alternateAddresses.map((altAddr, idx) => (
                  <div key={idx} className="p-3 bg-white rounded-lg border border-slate-200 space-y-2 relative">
                    <div className="flex items-center justify-between">
                      <Input
                        placeholder="Address Label (e.g. Office / Relative's House)"
                        value={altAddr.label}
                        onChange={(e) => {
                          const updated = [...dispatchForm.alternateAddresses];
                          updated[idx].label = e.target.value;
                          setDispatchForm({ ...dispatchForm, alternateAddresses: updated });
                        }}
                        className="font-semibold text-xs h-8 max-w-xs"
                      />
                      <button
                        type="button"
                        onClick={() => {
                          setDispatchForm({
                            ...dispatchForm,
                            alternateAddresses: dispatchForm.alternateAddresses.filter((_, i) => i !== idx),
                          });
                        }}
                        className="text-red-500 hover:bg-red-50 p-1 rounded"
                        title="Remove address"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                    <Input
                      placeholder="Full alternate address"
                      value={altAddr.address}
                      onChange={(e) => {
                        const updated = [...dispatchForm.alternateAddresses];
                        updated[idx].address = e.target.value;
                        setDispatchForm({ ...dispatchForm, alternateAddresses: updated });
                      }}
                    />
                    <div className="grid grid-cols-3 gap-2">
                      <Input
                        placeholder="Landmark"
                        value={altAddr.landmark || ''}
                        onChange={(e) => {
                          const updated = [...dispatchForm.alternateAddresses];
                          updated[idx].landmark = e.target.value;
                          setDispatchForm({ ...dispatchForm, alternateAddresses: updated });
                        }}
                      />
                      <Input
                        placeholder="City"
                        value={altAddr.city || ''}
                        onChange={(e) => {
                          const updated = [...dispatchForm.alternateAddresses];
                          updated[idx].city = e.target.value;
                          setDispatchForm({ ...dispatchForm, alternateAddresses: updated });
                        }}
                      />
                      <Input
                        maxLength={6}
                        placeholder="Pincode"
                        value={altAddr.pincode}
                        onChange={(e) => {
                          const updated = [...dispatchForm.alternateAddresses];
                          updated[idx].pincode = e.target.value;
                          setDispatchForm({ ...dispatchForm, alternateAddresses: updated });
                        }}
                      />
                    </div>
                  </div>
                ))}
              </div>

              {/* SECTION 4: COURIER DELIVERY INSTRUCTIONS */}
              <div>
                <label className="font-semibold text-slate-700 block mb-1">
                  Courier Delivery Notes &amp; OTP Protocol
                </label>
                <textarea
                  rows={2}
                  value={dispatchForm.deliveryNotes}
                  onChange={(e) => setDispatchForm({ ...dispatchForm, deliveryNotes: e.target.value })}
                  placeholder="e.g. Ring bell twice, deliver between 10am-6pm. OTP verification required."
                  className="w-full p-2.5 rounded-lg border border-slate-300 text-xs focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                />
              </div>

              <div className="flex items-center gap-2 pt-1">
                <input
                  type="checkbox"
                  id="reverse"
                  checked={dispatchForm.isReversePickup}
                  onChange={(e) => setDispatchForm({ ...dispatchForm, isReversePickup: e.target.checked })}
                  className="rounded text-emerald-600 focus:ring-emerald-500 h-4 w-4"
                />
                <label htmlFor="reverse" className="text-xs text-slate-700 font-medium">
                  Reverse Pickup (Return smartphone from Renter or Inspection Return to Lender)
                </label>
              </div>

              <div className="border-t pt-4 flex justify-end gap-2">
                <Button type="button" variant="outline" size="sm" onClick={() => setIsDispatchModalOpen(false)}>
                  Cancel
                </Button>
                <Button type="submit" size="sm" disabled={dispatching} className="bg-emerald-600 hover:bg-emerald-700 text-white">
                  {dispatching ? 'Generating AWB...' : 'Generate AWB & Dispatch'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ========================================================================= */}
      {/* MODAL 2: VIEW & EDIT SHIPROCKET CONSIGNEE DETAILS FOR EXISTING SHIPMENT */}
      {/* ========================================================================= */}
      {activeConsigneeShipment && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-2xl w-full p-6 shadow-2xl space-y-4 my-8 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b pb-3">
              <div>
                <div className="flex items-center gap-2">
                  <h3 className="text-lg font-bold text-slate-900">
                    Shiprocket Consignee &amp; Delivery Destination
                  </h3>
                  <Badge className="bg-emerald-100 text-emerald-800 font-mono text-xs">
                    {activeConsigneeShipment.waybill}
                  </Badge>
                </div>
                <p className="text-xs text-slate-500 mt-0.5">
                  Shiprocket parcel delivery records: Recipient details, multiple phone numbers, and addresses.
                </p>
              </div>
              <button
                onClick={() => setActiveConsigneeShipment(null)}
                className="text-slate-400 hover:text-slate-600 text-xl font-bold p-1"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {consigneeSaveSuccess && (
              <div className="p-3 bg-emerald-50 text-emerald-800 text-xs rounded-lg border border-emerald-200 flex items-center gap-2 font-medium">
                <Check className="w-4 h-4 text-emerald-600" />
                <span>{consigneeSaveSuccess}</span>
              </div>
            )}

            {/* Shipment Meta Card */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5 p-3 bg-slate-50 rounded-xl border border-slate-200 text-xs">
              <div>
                <span className="text-[10px] text-slate-400 font-semibold uppercase block">Phone Model</span>
                <span className="font-bold text-slate-900 text-[11px] truncate block">{activeConsigneeShipment.phone_model}</span>
              </div>
              <div>
                <span className="text-[10px] text-slate-400 font-semibold uppercase block">Booking ID</span>
                <span className="font-mono text-slate-700 text-[11px]">{activeConsigneeShipment.booking_id}</span>
              </div>
              <div>
                <span className="text-[10px] text-slate-400 font-semibold uppercase block">Tamper Seal Tag</span>
                <span className="font-mono text-slate-700 text-[11px]">{activeConsigneeShipment.parcel_tag}</span>
              </div>
              <div>
                <span className="text-[10px] text-slate-400 font-semibold uppercase block">Courier Status</span>
                <Badge variant={activeConsigneeShipment.status === 'DELIVERED' ? 'success' : 'default'} className="text-[10px]">
                  {activeConsigneeShipment.status}
                </Badge>
              </div>
            </div>

            {/* VIEW MODE VS EDIT MODE */}
            <div className="space-y-4">
              {/* 1. RECIPIENT NAMES */}
              <div className="p-4 bg-slate-50/70 rounded-xl border border-slate-200 space-y-3">
                <div className="flex items-center justify-between">
                  <h4 className="text-xs font-bold text-slate-900 flex items-center gap-1.5">
                    <User className="w-4 h-4 text-emerald-600" />
                    Authorized Recipient Name(s) ({editConsigneeData.recipient_names.length})
                  </h4>
                  <span className="text-[11px] text-slate-500">Handover permitted to these persons</span>
                </div>

                <div className="space-y-1.5">
                  {editConsigneeData.recipient_names.map((name, idx) => (
                    <div key={idx} className="flex items-center justify-between p-2.5 bg-white rounded-lg border border-slate-200 text-xs">
                      <div className="flex items-center gap-2">
                        <span className="w-2 h-2 rounded-full bg-emerald-500" />
                        <span className="font-semibold text-slate-900">{name}</span>
                        {idx === 0 && <Badge className="text-[9px] bg-emerald-100 text-emerald-800">Primary</Badge>}
                      </div>
                      {editConsigneeData.recipient_names.length > 1 && (
                        <button
                          type="button"
                          onClick={() => {
                            setEditConsigneeData({
                              ...editConsigneeData,
                              recipient_names: editConsigneeData.recipient_names.filter((_, i) => i !== idx),
                            });
                          }}
                          className="text-red-500 hover:text-red-700 text-xs p-1"
                          title="Remove name"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      )}
                    </div>
                  ))}
                </div>

                {/* Inline add new recipient name */}
                <div className="flex gap-2 pt-1">
                  <Input
                    placeholder="Add another recipient name (e.g. Spouse / Colleague / Security Desk)"
                    value={newRecipientNameInput}
                    onChange={(e) => setNewRecipientNameInput(e.target.value)}
                    className="text-xs"
                  />
                  <Button
                    type="button"
                    size="sm"
                    variant="outline"
                    onClick={() => {
                      if (!newRecipientNameInput.trim()) return;
                      setEditConsigneeData({
                        ...editConsigneeData,
                        recipient_names: [...editConsigneeData.recipient_names, newRecipientNameInput.trim()],
                      });
                      setNewRecipientNameInput('');
                    }}
                    className="shrink-0 text-xs gap-1"
                  >
                    <Plus className="w-3.5 h-3.5" /> Add Name
                  </Button>
                </div>
              </div>

              {/* 2. PHONE NUMBERS */}
              <div className="p-4 bg-slate-50/70 rounded-xl border border-slate-200 space-y-3">
                <div className="flex items-center justify-between">
                  <h4 className="text-xs font-bold text-slate-900 flex items-center gap-1.5">
                    <Phone className="w-4 h-4 text-emerald-600" />
                    Contact Phone Numbers ({editConsigneeData.contact_phones.length})
                  </h4>
                  <span className="text-[11px] text-slate-500">Used for courier arrival call &amp; OTP</span>
                </div>

                <div className="space-y-1.5">
                  {editConsigneeData.contact_phones.map((cp, idx) => (
                    <div key={idx} className="flex items-center justify-between p-2.5 bg-white rounded-lg border border-slate-200 text-xs">
                      <div className="flex items-center gap-2">
                        <span className="w-2 h-2 rounded-full bg-blue-500" />
                        <span className="font-mono font-bold text-slate-900">+91 {cp.phone}</span>
                        <Badge className="text-[9px] bg-slate-100 text-slate-700">{cp.label}</Badge>
                      </div>
                      <div className="flex items-center gap-2">
                        <a
                          href={`tel:${cp.phone}`}
                          className="text-[11px] text-emerald-600 font-bold hover:underline"
                        >
                          Call
                        </a>
                        {editConsigneeData.contact_phones.length > 1 && (
                          <button
                            type="button"
                            onClick={() => {
                              setEditConsigneeData({
                                ...editConsigneeData,
                                contact_phones: editConsigneeData.contact_phones.filter((_, i) => i !== idx),
                              });
                            }}
                            className="text-red-500 hover:text-red-700 text-xs p-1"
                            title="Remove phone"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>

                {/* Inline add new phone */}
                <div className="grid grid-cols-12 gap-2 pt-1">
                  <div className="col-span-4">
                    <Input
                      placeholder="Label (e.g. WhatsApp)"
                      value={newPhoneInput.label}
                      onChange={(e) => setNewPhoneInput({ ...newPhoneInput, label: e.target.value })}
                      className="text-xs"
                    />
                  </div>
                  <div className="col-span-6">
                    <Input
                      placeholder="10-digit phone number"
                      value={newPhoneInput.phone}
                      onChange={(e) => setNewPhoneInput({ ...newPhoneInput, phone: e.target.value })}
                      className="text-xs"
                    />
                  </div>
                  <div className="col-span-2">
                    <Button
                      type="button"
                      size="sm"
                      variant="outline"
                      onClick={() => {
                        if (!newPhoneInput.phone.trim()) return;
                        setEditConsigneeData({
                          ...editConsigneeData,
                          contact_phones: [
                            ...editConsigneeData.contact_phones,
                            { phone: newPhoneInput.phone.trim(), label: newPhoneInput.label.trim() || 'Alternate Phone' },
                          ],
                        });
                        setNewPhoneInput({ phone: '', label: 'Alternate Mobile' });
                      }}
                      className="w-full text-xs"
                    >
                      <Plus className="w-3.5 h-3.5" /> Add
                    </Button>
                  </div>
                </div>
              </div>

              {/* 3. DELIVERY ADDRESSES */}
              <div className="p-4 bg-slate-50/70 rounded-xl border border-slate-200 space-y-3">
                <div className="flex items-center justify-between">
                  <h4 className="text-xs font-bold text-slate-900 flex items-center gap-1.5">
                    <MapPin className="w-4 h-4 text-emerald-600" />
                    Delivery Addresses ({editConsigneeData.delivery_addresses.length})
                  </h4>
                  <span className="text-[11px] text-slate-500">Destination addresses provided to courier</span>
                </div>

                <div className="space-y-2">
                  {editConsigneeData.delivery_addresses.map((addr, idx) => (
                    <div key={idx} className="p-3 bg-white rounded-lg border border-slate-200 text-xs space-y-1">
                      <div className="flex items-center justify-between">
                        <span className="font-bold text-slate-900 text-xs flex items-center gap-1">
                          {addr.label.includes('Office') ? <Building className="w-3.5 h-3.5 text-blue-600" /> : <Home className="w-3.5 h-3.5 text-emerald-600" />}
                          {addr.label}
                        </span>
                        <div className="flex items-center gap-2">
                          <Badge className="text-[9px] bg-slate-100 text-slate-800">PIN: {addr.pincode}</Badge>
                          {editConsigneeData.delivery_addresses.length > 1 && (
                            <button
                              type="button"
                              onClick={() => {
                                setEditConsigneeData({
                                  ...editConsigneeData,
                                  delivery_addresses: editConsigneeData.delivery_addresses.filter((_, i) => i !== idx),
                                });
                              }}
                              className="text-red-500 hover:text-red-700 text-xs p-1"
                              title="Remove address"
                            >
                              <Trash2 className="w-3.5 h-3.5" />
                            </button>
                          )}
                        </div>
                      </div>
                      <p className="text-slate-600 text-xs leading-relaxed">
                        {addr.address}
                        {addr.landmark && <span className="text-slate-500"> (Landmark: {addr.landmark})</span>}
                        {addr.city && <span>, {addr.city}</span>}
                        {addr.state && <span>, {addr.state}</span>}
                      </p>
                    </div>
                  ))}
                </div>

                {/* Form to add an alternate delivery address */}
                <div className="p-3 bg-white rounded-xl border border-dashed border-slate-300 space-y-2">
                  <span className="text-[11px] font-bold text-slate-700 block">
                    + Add Another Delivery Address (e.g. Office / Relative)
                  </span>
                  <div className="grid grid-cols-2 gap-2">
                    <Input
                      placeholder="Label (e.g. Office / Workplace)"
                      value={newAddressInput.label}
                      onChange={(e) => setNewAddressInput({ ...newAddressInput, label: e.target.value })}
                      className="text-xs"
                    />
                    <Input
                      maxLength={6}
                      placeholder="6-digit Pincode *"
                      value={newAddressInput.pincode}
                      onChange={(e) => setNewAddressInput({ ...newAddressInput, pincode: e.target.value })}
                      className="text-xs"
                    />
                  </div>
                  <Input
                    placeholder="Building, Flat, Street Address *"
                    value={newAddressInput.address}
                    onChange={(e) => setNewAddressInput({ ...newAddressInput, address: e.target.value })}
                    className="text-xs"
                  />
                  <div className="grid grid-cols-3 gap-2">
                    <Input
                      placeholder="Landmark"
                      value={newAddressInput.landmark || ''}
                      onChange={(e) => setNewAddressInput({ ...newAddressInput, landmark: e.target.value })}
                      className="text-xs"
                    />
                    <Input
                      placeholder="City"
                      value={newAddressInput.city || ''}
                      onChange={(e) => setNewAddressInput({ ...newAddressInput, city: e.target.value })}
                      className="text-xs"
                    />
                    <Button
                      type="button"
                      size="sm"
                      onClick={() => {
                        if (!newAddressInput.address.trim() || !/^\d{6}$/.test(newAddressInput.pincode.trim())) {
                          toast.warning('Address required', 'Full street address and a 6-digit pincode are required.');
                          return;
                        }
                        setEditConsigneeData({
                          ...editConsigneeData,
                          delivery_addresses: [...editConsigneeData.delivery_addresses, { ...newAddressInput }],
                        });
                        setNewAddressInput({
                          label: 'Alternate Address',
                          address: '',
                          landmark: '',
                          city: 'Mumbai',
                          state: 'Maharashtra',
                          pincode: '400001',
                        });
                      }}
                      className="text-xs bg-slate-900 text-white"
                    >
                      <Plus className="w-3.5 h-3.5 mr-1" /> Add Address
                    </Button>
                  </div>
                </div>
              </div>

              {/* 4. DELIVERY NOTES */}
              <div className="p-3.5 bg-slate-50 rounded-xl border border-slate-200">
                <label className="text-xs font-bold text-slate-800 block mb-1">
                  Courier Handover &amp; OTP Instructions
                </label>
                <textarea
                  rows={2}
                  value={editConsigneeData.delivery_notes}
                  onChange={(e) => setEditConsigneeData({ ...editConsigneeData, delivery_notes: e.target.value })}
                  className="w-full p-2.5 rounded-lg border border-slate-300 text-xs focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  placeholder="e.g. Call before arrival. Handover strictly upon OTP verification."
                />
              </div>
            </div>

            {/* Footer Buttons */}
            <div className="border-t pt-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => {
                  window.print();
                }}
                className="text-xs gap-1.5"
              >
                <Printer className="w-3.5 h-3.5" /> Print Shipping Manifest
              </Button>

              <div className="flex items-center gap-2 justify-end">
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() => setActiveConsigneeShipment(null)}
                >
                  Close
                </Button>
                <Button
                  type="button"
                  size="sm"
                  disabled={savingConsignee}
                  onClick={handleSaveConsignee}
                  className="bg-emerald-600 hover:bg-emerald-700 text-white text-xs gap-1"
                >
                  {savingConsignee ? 'Saving Changes...' : 'Save & Update Shiprocket Records'}
                </Button>
              </div>
            </div>
          </div>
        </div>
      )}

      <Modal
        open={Boolean(cancelTarget)}
        onClose={() => !cancelling && setCancelTarget(null)}
        title="Cancel Courier Shipment"
        description={`Cancel shipment ${cancelTarget?.waybill || ''} (${cancelTarget?.phone_model || ''}) with Shiprocket and release any pending order?`}
        variant="warning"
        size="sm"
        footer={(
          <div className="flex items-center justify-end gap-2">
            <Button variant="outline" size="sm" disabled={cancelling} onClick={() => setCancelTarget(null)}>
              Keep Shipment
            </Button>
            <Button variant="destructive" size="sm" disabled={cancelling} onClick={handleCancelShipment}>
              {cancelling ? 'Cancelling...' : 'Confirm Cancel'}
            </Button>
          </div>
        )}
      >
        <p className="text-xs text-slate-600">
          If the parcel has already been collected by the courier, Shiprocket will reject cancellation and preserve tracking.
        </p>
      </Modal>
    </div>
  );
}
