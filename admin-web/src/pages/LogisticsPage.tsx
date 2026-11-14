import { useEffect, useState } from 'react';
import {
  Truck, Search, MapPin, CheckCircle2, Clock, ShieldCheck,
  Package, ArrowUpRight, ArrowDownLeft, Send,
  Phone, User
} from 'lucide-react';
import { api } from '@/lib/api';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';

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
};

type Shipment = {
  waybill: string;
  parcel_tag: string;
  booking_id: string;
  customer_name: string;
  customer_phone: string;
  pincode: string;
  phone_model: string;
  direction: 'outbound' | 'reverse_pickup';
  courier: string;
  status: string;
  created_at: string;
};

export function LogisticsPage() {
  // Live tracker state
  const [waybillInput, setWaybillInput] = useState('SRK928471924');
  const [trackingData, setTrackingData] = useState<TrackingData | null>(null);
  const [trackingLoading, setTrackingLoading] = useState(false);
  const [trackingError, setTrackingError] = useState('');

  // Pincode checker state
  const [pincodeInput, setPincodeInput] = useState('400001');
  const [pincodeResult, setPincodeResult] = useState<any>(null);
  const [pincodeLoading, setPincodeLoading] = useState(false);

  // Dispatch shipment modal
  const [isDispatchModalOpen, setIsDispatchModalOpen] = useState(false);
  const [dispatchForm, setDispatchForm] = useState({
    bookingId: '',
    customerName: '',
    customerPhone: '',
    deliveryAddress: '',
    pincode: '400001',
    phoneModel: 'Apple iPhone 15 Pro',
    isReversePickup: false,
  });
  const [dispatching, setDispatching] = useState(false);
  const [dispatchSuccess, setDispatchSuccess] = useState<any>(null);

  // Sample and recent shipments list
  const [shipments, setShipments] = useState<Shipment[]>([
    {
      waybill: 'SRK928471924',
      parcel_tag: 'PR-PKT-11111111',
      booking_id: 'BK-IP15P-8921',
      customer_name: 'Amit Sharma',
      customer_phone: '9833445566',
      pincode: '400051',
      phone_model: 'Apple iPhone 15 Pro',
      direction: 'outbound',
      courier: 'Shiprocket (Delhivery Express)',
      status: 'IN_TRANSIT',
      created_at: '2026-11-13T10:30:00Z',
    },
    {
      waybill: 'SRK847291039',
      parcel_tag: 'PR-PKT-22222222',
      booking_id: 'BK-S24U-3948',
      customer_name: 'Priya Nair',
      customer_phone: '9822334455',
      pincode: '411001',
      phone_model: 'Samsung Galaxy S24 Ultra',
      direction: 'outbound',
      courier: 'Shiprocket (BlueDart Air)',
      status: 'OUT_FOR_DELIVERY',
      created_at: '2026-11-12T14:15:00Z',
    },
    {
      waybill: 'SRK710294821',
      parcel_tag: 'PR-PKT-77777777',
      booking_id: 'RET-IP14-1928',
      customer_name: 'Rahul Verma',
      customer_phone: '9820123456',
      pincode: '400001',
      phone_model: 'Apple iPhone 14',
      direction: 'reverse_pickup',
      courier: 'Shiprocket (Shadowfax Local)',
      status: 'DELIVERED',
      created_at: '2026-11-10T09:00:00Z',
    },
  ]);

  // Initial auto-track
  useEffect(() => {
    trackWaybill('SRK928471924');
    checkPincode('400001');
  }, []);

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

  async function handleDispatch(e: React.FormEvent) {
    e.preventDefault();
    setDispatching(true);
    setDispatchSuccess(null);
    try {
      const r = await api.post('/api/delivery/create-shipment', dispatchForm);
      setDispatchSuccess(r.data);
      const newShipment: Shipment = {
        waybill: r.data.waybill || 'SRK' + Date.now().toString().slice(-8),
        parcel_tag: 'PR-PKT-' + Date.now().toString(36).slice(-6).toUpperCase(),
        booking_id: dispatchForm.bookingId || 'BK-' + Date.now().toString(36),
        customer_name: dispatchForm.customerName,
        customer_phone: dispatchForm.customerPhone,
        pincode: dispatchForm.pincode,
        phone_model: dispatchForm.phoneModel,
        direction: dispatchForm.isReversePickup ? 'reverse_pickup' : 'outbound',
        courier: r.data.carrier || 'Shiprocket Express Logistics',
        status: r.data.status || 'MANIFESTED',
        created_at: new Date().toISOString(),
      };
      setShipments([newShipment, ...shipments]);
      setWaybillInput(newShipment.waybill);
      trackWaybill(newShipment.waybill);
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Failed to dispatch shipment');
    } finally {
      setDispatching(false);
    }
  }

  return (
    <div className="space-y-6">
      {/* KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Active Shipments</div>
              <div className="text-2xl font-bold text-slate-900 mt-0.5">14</div>
            </div>
            <div className="p-2.5 bg-slate-100 rounded-xl text-slate-700">
              <Truck className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">In Transit</div>
              <div className="text-2xl font-bold text-blue-600 mt-0.5">8</div>
            </div>
            <div className="p-2.5 bg-blue-50 rounded-xl text-blue-600">
              <Clock className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Out for Delivery (OTP)</div>
              <div className="text-2xl font-bold text-amber-600 mt-0.5">4</div>
            </div>
            <div className="p-2.5 bg-amber-50 rounded-xl text-amber-600">
              <Package className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Delivered (30d)</div>
              <div className="text-2xl font-bold text-emerald-600 mt-0.5">86</div>
            </div>
            <div className="p-2.5 bg-emerald-50 rounded-xl text-emerald-600">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Live Waybill Tracking & Serviceability Tools */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Left: Live AWB Tracking Console */}
        <div className="lg:col-span-8 space-y-4">
          <Card>
            <CardHeader className="pb-3">
              <CardTitle className="text-base flex items-center justify-between">
                <span className="flex items-center gap-2">
                  <Truck className="w-4 h-4 text-emerald-600" /> Live Shiprocket &amp; Delhivery AWB Tracker
                </span>
                <Button size="sm" onClick={() => setIsDispatchModalOpen(true)} className="gap-1.5 text-xs">
                  <Send className="w-3.5 h-3.5" /> Dispatch Shipment
                </Button>
              </CardTitle>
            </CardHeader>
            <CardContent className="space-y-4 pt-0">
              <div className="flex gap-2">
                <div className="relative flex-1">
                  <Search className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
                  <Input
                    placeholder="Enter Waybill AWB (e.g. SRK928471924, DLHV...)"
                    value={waybillInput}
                    onChange={(e) => setWaybillInput(e.target.value)}
                    className="pl-9 font-mono text-xs"
                  />
                </div>
                <Button onClick={() => trackWaybill(waybillInput)} disabled={trackingLoading} size="sm">
                  {trackingLoading ? 'Tracking...' : 'Track AWB'}
                </Button>
              </div>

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
                    <div className="text-right sm:text-right">
                      <div className="text-xs text-slate-500">Expected Doorstep Delivery</div>
                      <div className="text-sm font-semibold text-emerald-700">
                        {trackingData.expectedDelivery || trackingData.estimatedDelivery ? (
                          new Date(trackingData.estimatedDelivery || trackingData.expectedDelivery || '').toLocaleDateString('en-IN', { weekday: 'short', month: 'short', day: 'numeric' })
                        ) : 'Tomorrow by 2:00 PM'}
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
      <Card>
        <CardContent className="p-0">
          <div className="p-4 border-b flex items-center justify-between">
            <h2 className="font-semibold text-slate-900">Recent Courier Dispatches ({shipments.length})</h2>
          </div>
          <div className="overflow-x-auto">
            <Table>
              <thead>
                <tr>
                  <Th>Waybill AWB</Th>
                  <Th>Parcel Tag</Th>
                  <Th>Direction</Th>
                  <Th>Customer</Th>
                  <Th>Phone Model</Th>
                  <Th>Courier Partner</Th>
                  <Th>Status</Th>
                  <Th className="text-right">Action</Th>
                </tr>
              </thead>
              <tbody>
                {shipments.map((s) => (
                  <tr key={s.waybill} className="hover:bg-slate-50/70 transition-colors">
                    <Td className="font-mono text-xs font-bold text-slate-900">{s.waybill}</Td>
                    <Td className="font-mono text-xs text-slate-600">{s.parcel_tag}</Td>
                    <Td>
                      {s.direction === 'reverse_pickup' ? (
                        <span className="inline-flex items-center gap-1 text-xs text-purple-700 font-medium">
                          <ArrowDownLeft className="w-3.5 h-3.5" /> Reverse Pickup
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 text-xs text-blue-700 font-medium">
                          <ArrowUpRight className="w-3.5 h-3.5" /> Delivery Handover
                        </span>
                      )}
                    </Td>
                    <Td>
                      <div className="font-medium text-slate-900 text-xs">{s.customer_name}</div>
                      <div className="text-[11px] text-slate-500">{s.customer_phone} · PIN {s.pincode}</div>
                    </Td>
                    <Td className="text-xs text-slate-700 font-medium">{s.phone_model}</Td>
                    <Td className="text-xs text-slate-500">{s.courier}</Td>
                    <Td>
                      <Badge
                        variant={
                          s.status === 'DELIVERED' ? 'success' :
                          s.status === 'OUT_FOR_DELIVERY' ? 'warning' : 'default'
                        }
                      >
                        {s.status}
                      </Badge>
                    </Td>
                    <Td className="text-right">
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={() => {
                          setWaybillInput(s.waybill);
                          trackWaybill(s.waybill);
                          window.scrollTo({ top: 0, behavior: 'smooth' });
                        }}
                        className="text-xs"
                      >
                        Track
                      </Button>
                    </Td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </div>
        </CardContent>
      </Card>

      {/* Dispatch Shipment Modal */}
      {isDispatchModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-lg w-full p-6 shadow-2xl space-y-4 my-8">
            <div className="flex items-center justify-between border-b pb-3">
              <h3 className="text-lg font-bold text-slate-900">Dispatch Courier Order</h3>
              <button onClick={() => { setIsDispatchModalOpen(false); setDispatchSuccess(null); }} className="text-slate-400 hover:text-slate-600 text-xl font-bold">
                ×
              </button>
            </div>

            {dispatchSuccess && (
              <div className="p-3 bg-emerald-50 text-emerald-800 rounded-lg text-xs font-medium border border-emerald-200">
                Shipment order created! Generated Waybill: <strong className="font-mono">{dispatchSuccess.waybill}</strong>
              </div>
            )}

            <form onSubmit={handleDispatch} className="space-y-3 text-xs">
              <div>
                <label className="font-semibold text-slate-700 block mb-1">Customer / Recipient Name</label>
                <Input
                  required
                  placeholder="Full Name"
                  value={dispatchForm.customerName}
                  onChange={(e) => setDispatchForm({ ...dispatchForm, customerName: e.target.value })}
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">Phone Number</label>
                  <Input
                    required
                    placeholder="98XXXXXXXX"
                    value={dispatchForm.customerPhone}
                    onChange={(e) => setDispatchForm({ ...dispatchForm, customerPhone: e.target.value })}
                  />
                </div>
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">6-Digit PIN Code</label>
                  <Input
                    required
                    maxLength={6}
                    placeholder="400001"
                    value={dispatchForm.pincode}
                    onChange={(e) => setDispatchForm({ ...dispatchForm, pincode: e.target.value })}
                  />
                </div>
              </div>

              <div>
                <label className="font-semibold text-slate-700 block mb-1">Delivery Address</label>
                <Input
                  required
                  placeholder="Building, Flat No, Street, Landmark"
                  value={dispatchForm.deliveryAddress}
                  onChange={(e) => setDispatchForm({ ...dispatchForm, deliveryAddress: e.target.value })}
                />
              </div>

              <div>
                <label className="font-semibold text-slate-700 block mb-1">Smartphone Model</label>
                <Input
                  required
                  placeholder="Apple iPhone 15 Pro"
                  value={dispatchForm.phoneModel}
                  onChange={(e) => setDispatchForm({ ...dispatchForm, phoneModel: e.target.value })}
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
                  Reverse Pickup (Return from Renter or Inspection Return to Lender)
                </label>
              </div>

              <div className="border-t pt-4 flex justify-end gap-2">
                <Button type="button" variant="outline" size="sm" onClick={() => setIsDispatchModalOpen(false)}>
                  Cancel
                </Button>
                <Button type="submit" size="sm" disabled={dispatching}>
                  {dispatching ? 'Generating AWB...' : 'Generate AWB & Dispatch'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
