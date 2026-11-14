import { useEffect, useMemo, useState } from 'react';
import {
  FileText, Search, Eye, X, CheckCircle2, Clock,
  User, DollarSign, ShieldCheck, KeyRound
} from 'lucide-react';
import { api } from '@/lib/api';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';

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
};

const inr = (n: number | string | null | undefined) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

export function ContractsPage() {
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

  async function load() {
    setLoading(true);
    setError('');
    try {
      const r = await api.get('/api/v1/admin/rentals');
      setContracts(Array.isArray(r.data) ? r.data : []);
    } catch (e: any) {
      setError(e?.response?.data?.error || e.message || 'Failed to load contracts');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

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
      setCheckoutOtp('');
      load();
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Handover verification failed. Check OTP token.');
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
      setCheckinOtp('');
      load();
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Return check-in failed. Check OTP token.');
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
      setInspectNotes('');
      load();
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Inspection submission failed');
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
                          <Button size="sm" variant="outline" onClick={() => { setSelected(c); setActionSuccess(''); }} className="gap-1.5">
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
                <div>Name: <strong>{selected.lender_name}</strong></div>
                <div>User Code: <strong className="font-mono">{selected.lender_user_code || 'PR-USR-8921'}</strong></div>
                <div>Phone: <strong>{selected.lender_phone || '9820123456'}</strong></div>
                <div>Payout Account: <strong className="font-mono text-emerald-700">{selected.lender_upi || 'Configured'}</strong></div>
              </div>

              <div className="p-4 border rounded-xl space-y-1.5 text-xs bg-slate-50">
                <div className="font-semibold text-slate-800 text-sm flex items-center gap-1.5">
                  <User className="w-4 h-4 text-blue-600" /> Renter (Current Custodian)
                </div>
                <div>Name: <strong>{selected.renter_name}</strong></div>
                <div>User Code: <strong className="font-mono">{selected.renter_user_code || 'PR-USR-1092'}</strong></div>
                <div>Phone: <strong>{selected.renter_phone || '9833445566'}</strong></div>
                <div>Custody Status: <strong>{selected.checked_out_at ? 'Delivered & Handover Confirmed' : 'Pending Doorstep Handover'}</strong></div>
              </div>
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
