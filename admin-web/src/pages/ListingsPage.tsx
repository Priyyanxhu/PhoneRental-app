import { useEffect, useMemo, useState } from 'react';
import {
  Search, Download, Smartphone, CheckCircle2, AlertTriangle,
  Clock, ShieldCheck, Eye, X, Filter, ExternalLink
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';

type Listing = {
  id: string;
  brand: string;
  model: string;
  imei: string;
  serial_number?: string | null;
  purchase_date: string;
  purchase_price: number | string;
  condition_grade: string;
  base_monthly_rent: number | string;
  buyout_price?: number | string | null;
  storage_gb?: number | null;
  battery_health_pct?: number | null;
  city?: string | null;
  photos?: string[];
  box_photo_url?: string | null;
  box_verification_status?: string;
  box_verification_note?: string | null;
  status: string;
  is_manual_entry?: boolean;
  created_at: string;
  parcel_tag?: string;
  lender_user_code?: string;
  lender_name?: string;
  lender_phone?: string;
  lender_email?: string;
  upi_id?: string | null;
  bank_account_no?: string | null;
  ifsc_code?: string | null;
  account_holder_name?: string | null;
  active_contract_id?: string | null;
  active_contract_status?: string | null;
  active_renter_name?: string | null;
};

const inr = (n: number | string | null | undefined) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

function resolveUrl(url?: string | null) {
  if (!url) return null;
  if (/^https?:\/\//i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

function statusBadge(status: string) {
  switch (status) {
    case 'active':
      return <Badge variant="success">Active</Badge>;
    case 'rented':
      return <Badge variant="default" className="bg-blue-100 text-blue-700">Rented</Badge>;
    case 'pending_box_verification':
      return <Badge variant="warning">Audit Pending</Badge>;
    case 'draft':
      return <Badge variant="outline">Draft</Badge>;
    case 'returned':
      return <Badge variant="default" className="bg-purple-100 text-purple-700">Returned</Badge>;
    case 'sold':
      return <Badge variant="default" className="bg-emerald-100 text-emerald-800">Sold / Buyout</Badge>;
    case 'rejected':
      return <Badge variant="danger">Rejected</Badge>;
    case 'inactive':
      return <Badge variant="outline" className="text-slate-400">Inactive</Badge>;
    default:
      return <Badge variant="default">{status}</Badge>;
  }
}

function conditionBadge(grade: string) {
  const g = String(grade || '').toLowerCase();
  if (g === 'pristine') return <Badge variant="success" className="bg-emerald-50 text-emerald-700 border border-emerald-200">Pristine</Badge>;
  if (g === 'excellent') return <Badge variant="success">Excellent</Badge>;
  if (g === 'good') return <Badge variant="default" className="bg-blue-50 text-blue-700">Good</Badge>;
  return <Badge variant="warning">Fair</Badge>;
}

export function ListingsPage() {
  const [listings, setListings] = useState<Listing[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [query, setQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [brandFilter, setBrandFilter] = useState('all');
  const [selected, setSelected] = useState<Listing | null>(null);
  const [moderating, setModerating] = useState(false);
  const [actionSuccess, setActionSuccess] = useState('');

  async function load() {
    setLoading(true);
    setError('');
    try {
      const r = await api.get('/api/v1/admin/listings');
      setListings(Array.isArray(r.data) ? r.data : []);
    } catch (e: any) {
      setError(e?.response?.data?.error || e.message || 'Failed to load listings');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  const brands = useMemo(() => {
    const set = new Set<string>();
    listings.forEach((l) => { if (l.brand) set.add(l.brand); });
    return Array.from(set).sort();
  }, [listings]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return listings.filter((l) => {
      if (statusFilter !== 'all' && l.status !== statusFilter) return false;
      if (brandFilter !== 'all' && l.brand !== brandFilter) return false;
      if (!q) return true;
      return (
        l.brand?.toLowerCase().includes(q) ||
        l.model?.toLowerCase().includes(q) ||
        l.imei?.toLowerCase().includes(q) ||
        l.parcel_tag?.toLowerCase().includes(q) ||
        l.lender_name?.toLowerCase().includes(q) ||
        l.city?.toLowerCase().includes(q)
      );
    });
  }, [listings, query, statusFilter, brandFilter]);

  const stats = useMemo(() => {
    const total = listings.length;
    const active = listings.filter((l) => l.status === 'active').length;
    const rented = listings.filter((l) => l.status === 'rented').length;
    const pending = listings.filter((l) => l.status === 'pending_box_verification' || l.box_verification_status === 'pending').length;
    return { total, active, rented, pending };
  }, [listings]);

  async function handleModerate(newStatus: string) {
    if (!selected) return;
    setModerating(true);
    setActionSuccess('');
    try {
      await api.post(`/api/v1/admin/listings/${selected.id}/moderate`, { status: newStatus });
      setActionSuccess(`Listing updated to ${newStatus}`);
      setSelected((prev) => prev ? { ...prev, status: newStatus } : null);
      load();
    } catch (e: any) {
      alert(e?.response?.data?.error || 'Action failed');
    } finally {
      setModerating(false);
    }
  }

  function exportCsv() {
    const header = ['Parcel Tag', 'Brand', 'Model', 'IMEI', 'Condition', 'Base Rent', 'Status', 'Lender Name', 'Lender Phone', 'City', 'Created At'];
    const rows = filtered.map((l) => [
      l.parcel_tag || '',
      l.brand || '',
      l.model || '',
      `"${l.imei || ''}"`,
      l.condition_grade || '',
      l.base_monthly_rent || 0,
      l.status || '',
      l.lender_name || '',
      l.lender_phone || '',
      l.city || '',
      l.created_at || '',
    ]);
    const csv = [header.join(','), ...rows.map((r) => r.join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent_listings_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  // Calculate age and dynamic discount
  function getAgeDiscountInfo(purchaseDateStr: string, baseRent: number | string) {
    const pDate = new Date(purchaseDateStr);
    const now = new Date();
    const months = Math.max(0, (now.getFullYear() - pDate.getFullYear()) * 12 + (now.getMonth() - pDate.getMonth()));
    const rent = Number(baseRent || 0);
    const isDiscounted = months > 8;
    const effectiveRent = isDiscounted ? Math.round(rent * 0.7) : rent;
    return { months, isDiscounted, effectiveRent };
  }

  return (
    <div className="space-y-6">
      {/* KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Total Inventory</div>
              <div className="text-2xl font-bold text-slate-900 mt-0.5">{stats.total}</div>
            </div>
            <div className="p-2.5 bg-slate-100 rounded-xl text-slate-700">
              <Smartphone className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Active (Available)</div>
              <div className="text-2xl font-bold text-emerald-600 mt-0.5">{stats.active}</div>
            </div>
            <div className="p-2.5 bg-emerald-50 rounded-xl text-emerald-600">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Rented Devices</div>
              <div className="text-2xl font-bold text-blue-600 mt-0.5">{stats.rented}</div>
            </div>
            <div className="p-2.5 bg-blue-50 rounded-xl text-blue-600">
              <Clock className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Audit Pending</div>
              <div className="text-2xl font-bold text-amber-600 mt-0.5">{stats.pending}</div>
            </div>
            <div className="p-2.5 bg-amber-50 rounded-xl text-amber-600">
              <AlertTriangle className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Filter and Search Bar */}
      <Card>
        <CardContent className="p-4">
          <div className="flex flex-col md:flex-row gap-3 items-center justify-between">
            <div className="flex flex-1 flex-wrap gap-3 items-center w-full">
              <div className="relative flex-1 min-w-[240px]">
                <Search className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
                <Input
                  placeholder="Search brand, model, IMEI, parcel tag, lender..."
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  className="pl-9"
                />
              </div>
              <div className="flex items-center gap-2">
                <Filter className="w-4 h-4 text-slate-400" />
                <select
                  value={statusFilter}
                  onChange={(e) => setStatusFilter(e.target.value)}
                  className="h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
                >
                  <option value="all">All Statuses</option>
                  <option value="active">Active (Available)</option>
                  <option value="rented">Rented</option>
                  <option value="pending_box_verification">Pending Audit</option>
                  <option value="draft">Draft</option>
                  <option value="returned">Returned</option>
                  <option value="sold">Sold</option>
                  <option value="rejected">Rejected</option>
                  <option value="inactive">Inactive</option>
                </select>
                <select
                  value={brandFilter}
                  onChange={(e) => setBrandFilter(e.target.value)}
                  className="h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
                >
                  <option value="all">All Brands</option>
                  {brands.map((b) => (
                    <option key={b} value={b}>{b}</option>
                  ))}
                </select>
              </div>
            </div>
            <Button variant="outline" size="sm" onClick={exportCsv} className="gap-2 shrink-0">
              <Download className="w-4 h-4" /> Export CSV
            </Button>
          </div>
        </CardContent>
      </Card>

      {/* Listings Table */}
      <Card>
        <CardContent className="p-0">
          <div className="p-4 border-b flex items-center justify-between">
            <h2 className="font-semibold text-slate-900">Device Inventory ({filtered.length})</h2>
            {error && <span className="text-xs text-red-600">{error}</span>}
          </div>
          {loading ? (
            <div className="p-8 text-center text-slate-500 text-sm">Loading inventory...</div>
          ) : !filtered.length ? (
            <div className="p-8 text-center text-slate-500 text-sm">No listings found matching criteria</div>
          ) : (
            <div className="overflow-x-auto">
              <Table>
                <thead>
                  <tr>
                    <Th>Parcel Tag</Th>
                    <Th>Device Details</Th>
                    <Th>IMEI &amp; Specs</Th>
                    <Th>Lender</Th>
                    <Th>Monthly Rent</Th>
                    <Th>Condition</Th>
                    <Th>Status</Th>
                    <Th className="text-right">Action</Th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.map((l) => {
                    const { months, isDiscounted, effectiveRent } = getAgeDiscountInfo(l.purchase_date, l.base_monthly_rent);
                    const photo = l.photos?.[0] || l.box_photo_url;
                    return (
                      <tr key={l.id} className="hover:bg-slate-50/70 transition-colors">
                        <Td className="font-mono text-xs font-semibold text-slate-700">
                          {l.parcel_tag || '-'}
                        </Td>
                        <Td>
                          <div className="flex items-center gap-3">
                            <div className="w-10 h-10 rounded-lg bg-slate-100 border border-slate-200 overflow-hidden flex items-center justify-center shrink-0">
                              {photo ? (
                                <img src={resolveUrl(photo) || ''} alt={l.model} className="w-full h-full object-cover" />
                              ) : (
                                <Smartphone className="w-5 h-5 text-slate-400" />
                              )}
                            </div>
                            <div>
                              <div className="font-medium text-slate-900 flex items-center gap-2">
                                <Smartphone className="w-4 h-4 text-slate-600 shrink-0" />
                                <span>{l.brand} {l.model}</span>
                              </div>
                              <div className="text-xs text-slate-500 flex items-center gap-2">
                                <span>{l.storage_gb ? `${l.storage_gb}GB` : 'Standard'}</span>
                                {l.city && <span>• {l.city}</span>}
                              </div>
                            </div>
                          </div>
                        </Td>
                        <Td>
                          <div className="font-mono text-xs text-slate-800">{l.imei}</div>
                          <div className="text-[11px] text-slate-500 flex items-center gap-2 mt-0.5">
                            {l.battery_health_pct ? <span>🔋 {l.battery_health_pct}%</span> : null}
                            <span>Age: {months}m</span>
                          </div>
                        </Td>
                        <Td>
                          <div className="font-medium text-slate-900 text-xs">{l.lender_name || '-'}</div>
                          <div className="text-[11px] text-slate-500 font-mono">{l.lender_user_code || ''}</div>
                        </Td>
                        <Td>
                          <div className="font-semibold text-slate-900">{inr(effectiveRent)}/mo</div>
                          {isDiscounted ? (
                            <span className="text-[10px] text-amber-700 font-medium bg-amber-50 border border-amber-200 rounded px-1.5 py-0.2">
                              30% Age Discount
                            </span>
                          ) : (
                            <span className="text-[10px] text-slate-400">Standard rate</span>
                          )}
                        </Td>
                        <Td>{conditionBadge(l.condition_grade)}</Td>
                        <Td>{statusBadge(l.status)}</Td>
                        <Td className="text-right">
                          <Button size="sm" variant="outline" onClick={() => setSelected(l)} className="gap-1.5">
                            <Eye className="w-3.5 h-3.5" /> Inspect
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

      {/* Listing Detail & Moderation Modal */}
      {selected && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-3xl w-full p-6 shadow-2xl space-y-6 my-8 max-h-[90vh] overflow-y-auto">
            {/* Header */}
            <div className="flex items-start justify-between border-b pb-4">
              <div>
                <div className="flex items-center gap-2">
                  <h3 className="text-xl font-bold text-slate-900">{selected.brand} {selected.model}</h3>
                  {statusBadge(selected.status)}
                </div>
                <div className="text-xs text-slate-500 mt-1 flex items-center gap-3">
                  <span className="font-mono font-semibold">{selected.parcel_tag || '-'}</span>
                  <span>• Listed {new Date(selected.created_at).toLocaleDateString('en-IN')}</span>
                </div>
              </div>
              <button
                onClick={() => { setSelected(null); setActionSuccess(''); }}
                className="p-1 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {actionSuccess && (
              <div className="p-3 bg-emerald-50 text-emerald-800 rounded-lg text-xs font-medium border border-emerald-200">
                {actionSuccess}
              </div>
            )}

            {/* Photos & Box Proof */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label className="text-xs font-semibold text-slate-500 uppercase tracking-wide block mb-2">
                  Original Box Verification Photo
                </label>
                <div className="aspect-video bg-slate-100 rounded-xl overflow-hidden border border-slate-200 flex items-center justify-center relative">
                  {selected.box_photo_url ? (
                    <img
                      src={resolveUrl(selected.box_photo_url) || ''}
                      alt="Original Box Proof"
                      className="w-full h-full object-cover"
                    />
                  ) : (
                    <span className="text-xs text-slate-400">No Box Photo Uploaded</span>
                  )}
                  {selected.box_photo_url && (
                    <a
                      href={resolveUrl(selected.box_photo_url) || ''}
                      target="_blank"
                      rel="noreferrer"
                      className="absolute bottom-2 right-2 bg-slate-900/80 text-white text-[11px] px-2 py-1 rounded-md flex items-center gap-1 hover:bg-slate-900"
                    >
                      <ExternalLink className="w-3 h-3" /> Full View
                    </a>
                  )}
                </div>
                <div className="text-xs text-slate-500 mt-1.5 flex items-center gap-1.5">
                  <ShieldCheck className="w-3.5 h-3.5 text-emerald-600" />
                  <span>Box Audit: <strong className="capitalize">{selected.box_verification_status || 'unsubmitted'}</strong></span>
                </div>
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-500 uppercase tracking-wide block mb-2">
                  Device Gallery
                </label>
                <div className="aspect-video bg-slate-100 rounded-xl overflow-hidden border border-slate-200 flex items-center justify-center">
                  {selected.photos && selected.photos.length > 0 ? (
                    <img
                      src={resolveUrl(selected.photos[0]) || ''}
                      alt="Device"
                      className="w-full h-full object-cover"
                    />
                  ) : (
                    <span className="text-xs text-slate-400">No Device Photo</span>
                  )}
                </div>
                <div className="text-xs text-slate-500 mt-1.5">
                  {selected.photos?.length || 0} photo(s) submitted
                </div>
              </div>
            </div>

            {/* Hardware & Rental Specifications */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 bg-slate-50 p-4 rounded-xl border border-slate-200 text-xs">
              <div>
                <div className="text-slate-500 font-medium">IMEI Number</div>
                <div className="font-mono font-semibold text-slate-900 mt-0.5">{selected.imei}</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">Serial Number</div>
                <div className="font-mono text-slate-900 mt-0.5">{selected.serial_number || 'N/A'}</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">Storage &amp; Battery</div>
                <div className="text-slate-900 font-semibold mt-0.5">
                  {selected.storage_gb ? `${selected.storage_gb}GB` : '-'} · {selected.battery_health_pct ? `${selected.battery_health_pct}% Health` : '-'}
                </div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">Condition Grade</div>
                <div className="mt-0.5">{conditionBadge(selected.condition_grade)}</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">Purchase Date</div>
                <div className="text-slate-900 font-medium mt-0.5">{new Date(selected.purchase_date).toLocaleDateString('en-IN')}</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">Original Invoice Price</div>
                <div className="text-slate-900 font-semibold mt-0.5">{inr(selected.purchase_price)}</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">Base Monthly Rent</div>
                <div className="text-emerald-700 font-bold mt-0.5">{inr(selected.base_monthly_rent)}/mo</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">Post-Contract Buyout</div>
                <div className="text-slate-900 font-semibold mt-0.5">{selected.buyout_price ? inr(selected.buyout_price) : 'Not for sale'}</div>
              </div>
            </div>

            {/* Lender & Contract Details */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="p-4 border rounded-xl space-y-2 text-xs">
                <div className="font-semibold text-slate-900 text-sm">Lender / Customer Information</div>
                <div>Name: <strong>{selected.lender_name || '-'}</strong></div>
                <div>User Code: <strong className="font-mono">{selected.lender_user_code || '-'}</strong></div>
                <div>Phone: <strong>{selected.lender_phone || 'N/A'}</strong></div>
                <div>Email: <strong>{selected.lender_email || 'N/A'}</strong></div>
                <div>Linked Payout: <strong>{selected.upi_id || selected.bank_account_no || 'Pending setup'}</strong></div>
              </div>

              <div className="p-4 border rounded-xl space-y-2 text-xs">
                <div className="font-semibold text-slate-900 text-sm">Contract &amp; Rental Status</div>
                <div>Current State: <strong>{selected.status.toUpperCase()}</strong></div>
                {selected.active_contract_id ? (
                  <>
                    <div>Active Contract: <strong className="font-mono text-emerald-700">{selected.active_contract_id.slice(0, 8)}...</strong></div>
                    <div>Active Renter: <strong>{selected.active_renter_name || 'Renter'}</strong></div>
                  </>
                ) : (
                  <div className="text-slate-500">No active rental contract attached. Ready for marketplace matching.</div>
                )}
                {selected.city && <div>Warehouse / Location: <strong>{selected.city}</strong></div>}
              </div>
            </div>

            {/* DEDICATED UPI PAYOUT SECTION FOR ADMIN */}
            <div className="p-4 bg-emerald-50 border-2 border-emerald-500 rounded-xl space-y-3">
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <div className="w-8 h-8 rounded-lg bg-emerald-600 text-white flex items-center justify-center font-black text-xs shadow-sm">
                    UPI
                  </div>
                  <div>
                    <h4 className="font-bold text-slate-900 text-sm">Customer UPI Payout Account</h4>
                    <p className="text-[11px] text-slate-600">Use this linked VPA to disburse monthly lease payouts directly to the customer</p>
                  </div>
                </div>
                <span className="text-[10px] bg-emerald-600 text-white font-extrabold px-2.5 py-1 rounded-full uppercase tracking-wider">
                  Primary Account
                </span>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2 text-xs border-t border-emerald-200/80">
                <div>
                  <span className="text-slate-500 font-medium block">UPI ID (VPA):</span>
                  <span className="font-mono text-sm font-extrabold text-emerald-950 bg-white px-2.5 py-1 rounded border border-emerald-300 inline-block mt-1 shadow-xs">
                    {selected.upi_id || 'Not linked yet'}
                  </span>
                </div>
                <div>
                  <span className="text-slate-500 font-medium block">Account Holder Name:</span>
                  <span className="font-bold text-slate-900 inline-block mt-1 text-sm">
                    {selected.account_holder_name || selected.lender_name || 'Customer'}
                  </span>
                </div>
                {selected.bank_account_no && (
                  <>
                    <div>
                      <span className="text-slate-500 font-medium block">Bank Account No:</span>
                      <span className="font-mono font-bold text-slate-900">{selected.bank_account_no}</span>
                    </div>
                    <div>
                      <span className="text-slate-500 font-medium block">IFSC Code:</span>
                      <span className="font-mono font-bold text-slate-900">{selected.ifsc_code || '-'}</span>
                    </div>
                  </>
                )}
              </div>

              <div className="flex items-center gap-2 pt-1">
                <Button
                  size="sm"
                  className="bg-emerald-600 hover:bg-emerald-700 text-white font-bold text-xs"
                  onClick={() => {
                    if (selected.upi_id) {
                      navigator.clipboard.writeText(selected.upi_id);
                      alert("UPI ID copied to clipboard: " + selected.upi_id);
                    } else {
                      alert("No UPI ID linked by user");
                    }
                  }}
                >
                  Copy UPI ID
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  className="border-emerald-600 text-emerald-800 font-bold text-xs hover:bg-emerald-100"
                  onClick={() => {
                    alert("Initiated payout of " + inr(selected.base_monthly_rent) + " to " + (selected.upi_id || selected.lender_name));
                  }}
                >
                  Mark Rent Paid via UPI
                </Button>
              </div>
            </div>

            {/* Moderation Controls */}
            <div className="border-t pt-4 flex flex-wrap items-center justify-between gap-3">
              <div className="text-xs text-slate-500">
                Administrative Moderation Actions
              </div>
              <div className="flex gap-2">
                {selected.status !== 'active' && (
                  <Button
                    size="sm"
                    disabled={moderating}
                    onClick={() => handleModerate('active')}
                    className="bg-emerald-600 hover:bg-emerald-700"
                  >
                    Activate / Publish
                  </Button>
                )}
                {selected.status === 'active' && (
                  <Button
                    size="sm"
                    variant="outline"
                    disabled={moderating}
                    onClick={() => handleModerate('inactive')}
                  >
                    Pause / Deactivate
                  </Button>
                )}
                <Button
                  size="sm"
                  variant="destructive"
                  disabled={moderating}
                  onClick={() => handleModerate('rejected')}
                >
                  Reject Listing
                </Button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
