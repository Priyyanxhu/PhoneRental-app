import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Search, Download, Smartphone, CheckCircle2,
  ShieldCheck, Eye, X, Filter, ExternalLink, Clock, RefreshCw
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';

export type Listing = {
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
  if (/^(https?:\/\/|data:image\/)/i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

function csvEscape(val: unknown) {
  return `"${String(val ?? '').replace(/"/g, '""')}"`;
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
  const [loadingListings, setLoadingListings] = useState(true);
  const [selectedListing, setSelectedListing] = useState<Listing | null>(null);
  const [moderating, setModerating] = useState(false);
  const [actionSuccess, setActionSuccess] = useState('');
  const [lastSyncedAt, setLastSyncedAt] = useState<Date | null>(null);

  const [query, setQuery] = useState('');
  const [brandFilter, setBrandFilter] = useState('all');
  const [statusFilter, setStatusFilter] = useState('all');
  const [error, setError] = useState('');

  // Load physical unit listings.
  //
  // `silent` lets periodic polls refresh data without flashing a loading
  // spinner or surfacing transient errors over already-visible inventory.
  const loadListings = useCallback(async (silent: boolean = false) => {
    if (!silent) {
      setError('');
      setLoadingListings(true);
    }

    try {
      const listingsRes = await api.get('/api/v1/admin/listings');
      const listingList = Array.isArray(listingsRes.data) ? listingsRes.data : [];
      setListings(listingList);
      setLastSyncedAt(new Date());
      setError('');
    } catch (e: any) {
      if (!silent) {
        setError(e?.response?.data?.error || e.message || 'Failed to load device inventory');
      }
    } finally {
      if (!silent) {
        setLoadingListings(false);
      }
    }
  }, []);

  const loadListingsCb = useCallback(() => loadListings(true), [loadListings]);
  useEffect(() => { void loadListings(false); }, [loadListings]);
  usePoll(loadListingsCb, [loadListingsCb], { interval: 20000 });

  useEffect(() => {
    const handler = (payload: { id: string; status?: string; updated_at?: string }) => {
      if (!payload) return;
      setListings((prev) =>
        prev.map((l) =>
          l.id === payload.id ? { ...l, ...(payload.status ? { status: payload.status } : {}) } : l
        )
      );
      setSelectedListing((prev) =>
        prev && prev.id === payload.id && payload.status
          ? { ...prev, status: payload.status }
          : prev
      );
      setLastSyncedAt(payload.updated_at ? new Date(payload.updated_at) : new Date());
    };
    return onSyncEvent(SYNC_EVENTS.listingUpdated, handler);
  }, []);

  const allBrands = useMemo(() => {
    const set = new Set<string>();
    listings.forEach((l) => { if (l.brand) set.add(l.brand); });
    return Array.from(set).sort((a, b) => a.localeCompare(b));
  }, [listings]);

  const filteredListings = useMemo(() => {
    const q = query.trim().toLowerCase();
    return listings.filter((l) => {
      if (statusFilter !== 'all' && l.status !== statusFilter) return false;
      if (brandFilter !== 'all' && l.brand?.toLowerCase() !== brandFilter.toLowerCase()) return false;
      if (!q) return true;
      return (
        l.brand?.toLowerCase().includes(q) ||
        l.model?.toLowerCase().includes(q) ||
        l.imei?.toLowerCase().includes(q) ||
        l.parcel_tag?.toLowerCase().includes(q) ||
        l.lender_name?.toLowerCase().includes(q) ||
        l.lender_user_code?.toLowerCase().includes(q) ||
        l.city?.toLowerCase().includes(q) ||
        l.active_renter_name?.toLowerCase().includes(q)
      );
    });
  }, [listings, query, statusFilter, brandFilter]);

  async function handleModerate(newStatus: string) {
    if (!selectedListing) return;
    const listingId = selectedListing.id;
    const previousStatus = selectedListing.status;
    const previousListings = listings;
    setModerating(true);
    setActionSuccess('');
    setError('');

    setSelectedListing((prev) => prev ? { ...prev, status: newStatus } : null);
    setListings((prev) => prev.map((l) =>
      l.id === listingId ? { ...l, status: newStatus } : l
    ));

    try {
      const { data } = await api.post(
        `/api/v1/admin/listings/${listingId}/moderate`,
        { status: newStatus }
      );
      setActionSuccess(`Listing updated to ${newStatus}`);
      setSelectedListing((prev) => prev ? { ...prev, ...data } : null);
      setListings((prev) => prev.map((l) =>
        l.id === listingId ? { ...l, ...data } : l
      ));
    } catch (e: any) {
      setSelectedListing((prev) => prev ? { ...prev, status: previousStatus } : null);
      setListings(previousListings);
      setError(e?.response?.data?.error || 'Action failed');
    } finally {
      setModerating(false);
    }
  }

  function exportStockCsv() {
    const header = [
      'Parcel Tag', 'Brand', 'Model', 'Storage (GB)', 'City', 'IMEI', 'Serial Number',
      'Battery Health (%)', 'Condition', 'Status', 'Monthly Rent (INR)', 'Buyout Price (INR)',
      'Box Audit', 'Lender Name', 'Lender Code', 'Lender Phone', 'Active Renter', 'Listed At'
    ];
    const rows = filteredListings.map((l) => [
      csvEscape(l.parcel_tag || ''),
      csvEscape(l.brand || ''),
      csvEscape(l.model || ''),
      l.storage_gb ?? '',
      csvEscape(l.city || ''),
      csvEscape(l.imei || ''),
      csvEscape(l.serial_number || ''),
      l.battery_health_pct ?? '',
      csvEscape(l.condition_grade || ''),
      csvEscape(l.status || ''),
      Number(l.base_monthly_rent || 0),
      l.buyout_price != null ? Number(l.buyout_price) : '',
      csvEscape(l.box_verification_status || 'unsubmitted'),
      csvEscape(l.lender_name || ''),
      csvEscape(l.lender_user_code || ''),
      csvEscape(l.lender_phone || ''),
      csvEscape(l.active_renter_name || ''),
      csvEscape(l.created_at || '')
    ]);

    const csv = [header.join(','), ...rows.map((r) => r.join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent_device_inventory_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  const totalUnits = listings.length;
  const activeUnits = useMemo(() => listings.filter((l) => l.status === 'active').length, [listings]);
  const rentedUnits = useMemo(() => listings.filter((l) => l.status === 'rented').length, [listings]);
  const pendingAuditUnits = useMemo(
    () => listings.filter((l) => l.status === 'pending_box_verification').length,
    [listings]
  );

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-white p-4 rounded-2xl border border-slate-200 shadow-sm">
        <div>
          <div className="flex items-center gap-2 flex-wrap">
            <Smartphone className="w-6 h-6 text-emerald-600" />
            <h1 className="text-xl font-bold text-slate-900 tracking-tight">Device Inventory</h1>
            <span className="text-xs font-semibold px-2.5 py-0.5 rounded-full bg-emerald-50 text-emerald-700 border border-emerald-200">
              {totalUnits} Physical Units • {activeUnits} Live
            </span>
          </div>
          <p className="text-xs text-slate-500 mt-1">
            Physical smartphone units uploaded by lenders, IMEI records, box audit status, and rental activity.
            {lastSyncedAt && (
              <span className="ml-2 text-slate-400">
                • Synced {lastSyncedAt.toLocaleTimeString('en-IN')}
              </span>
            )}
          </p>
        </div>

        <Link
          to="/catalog"
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-xs font-semibold border border-slate-200 bg-slate-50 text-slate-700 hover:bg-slate-100 hover:text-slate-900 transition-colors self-start sm:self-auto"
        >
          <span>Open Master Catalog</span>
          <ExternalLink className="w-3.5 h-3.5" />
        </Link>
      </div>

      {error && (
        <div className="p-3 bg-rose-50 border border-rose-200 text-rose-700 rounded-xl text-xs font-medium flex items-center justify-between">
          <span>{error}</span>
          <button
            onClick={() => setError('')}
            className="text-rose-500 hover:text-rose-700 p-0.5"
            aria-label="Dismiss error"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* KPI Summary Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Total Physical Units</div>
              <div className="text-2xl font-bold text-slate-900 mt-0.5">{totalUnits}</div>
              <div className="text-[11px] text-slate-500 font-medium mt-1">
                {allBrands.length} Brands in Fleet
              </div>
            </div>
            <div className="p-2.5 bg-slate-100 rounded-xl text-slate-700">
              <Smartphone className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Live / Active Stock</div>
              <div className="text-2xl font-bold text-emerald-600 mt-0.5">{activeUnits}</div>
              <div className="text-[11px] text-emerald-700 font-semibold mt-1">Available for Rent</div>
            </div>
            <div className="p-2.5 bg-emerald-50 rounded-xl text-emerald-600">
              <ShieldCheck className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Currently Rented</div>
              <div className="text-2xl font-bold text-blue-600 mt-0.5">{rentedUnits}</div>
              <div className="text-[11px] text-blue-700 font-medium mt-1">Active Customer Orders</div>
            </div>
            <div className="p-2.5 bg-blue-50 rounded-xl text-blue-600">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Pending Box Audit</div>
              <div className="text-2xl font-bold text-amber-600 mt-0.5">{pendingAuditUnits}</div>
              <div className="text-[11px] text-amber-700 font-medium mt-1">Awaiting Verification</div>
            </div>
            <div className="p-2.5 bg-amber-50 rounded-xl text-amber-600">
              <Clock className="w-5 h-5" />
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
                  placeholder="Search physical stock by brand, model, IMEI, parcel tag, lender, or city..."
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  className="pl-9 h-10"
                />
              </div>

              <div className="flex items-center gap-2">
                <Filter className="w-4 h-4 text-slate-400" />
                <select
                  value={brandFilter}
                  onChange={(e) => setBrandFilter(e.target.value)}
                  className="h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
                >
                  <option value="all">All Brands ({totalUnits})</option>
                  {allBrands.map((b) => (
                    <option key={b} value={b}>{b}</option>
                  ))}
                </select>
              </div>

              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                className="h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
              >
                <option value="all">All Statuses</option>
                <option value="active">Active</option>
                <option value="rented">Rented</option>
                <option value="pending_box_verification">Pending Audit</option>
                <option value="draft">Draft</option>
                <option value="returned">Returned</option>
                <option value="sold">Sold</option>
                <option value="rejected">Rejected</option>
                <option value="inactive">Inactive</option>
              </select>
            </div>

            <div className="flex items-center gap-2 shrink-0">
              <Button
                variant="outline"
                size="sm"
                onClick={() => { void loadListings(false); }}
                title="Refresh Inventory"
                className="gap-1.5"
              >
                <RefreshCw className="w-3.5 h-3.5" /> Refresh
              </Button>

              <Button
                variant="outline"
                size="sm"
                onClick={exportStockCsv}
                disabled={!filteredListings.length}
                className="gap-2 shrink-0"
              >
                <Download className="w-4 h-4" /> Export Stock CSV ({filteredListings.length})
              </Button>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Physical Listings Table */}
      <Card>
        <CardContent className="p-0">
          <div className="p-4 border-b flex items-center justify-between bg-slate-50/50">
            <div>
              <h2 className="font-semibold text-slate-900">
                Lender Physical Stock &amp; Quality Audits ({filteredListings.length})
              </h2>
              <p className="text-xs text-slate-500">
                User-submitted smartphone units with unique IMEIs, box photos, and moderation status.
              </p>
            </div>
          </div>

          {loadingListings ? (
            <div className="p-8 text-center text-slate-500 text-sm">Loading physical inventory...</div>
          ) : !filteredListings.length ? (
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
                  {filteredListings.map((l) => {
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
                          </div>
                        </Td>
                        <Td>
                          <div className="font-medium text-slate-900 text-xs">{l.lender_name || '-'}</div>
                          <div className="text-[11px] text-slate-500 font-mono">{l.lender_user_code || ''}</div>
                        </Td>
                        <Td>
                          <div className="font-semibold text-slate-900">{inr(l.base_monthly_rent)}/mo</div>
                        </Td>
                        <Td>{conditionBadge(l.condition_grade)}</Td>
                        <Td>
                          <div>{statusBadge(l.status)}</div>
                          {l.status === 'rented' && l.active_renter_name && (
                            <div className="text-[11px] text-slate-500 mt-1">
                              Renter: {l.active_renter_name}
                            </div>
                          )}
                        </Td>
                        <Td className="text-right">
                          <Button size="sm" variant="outline" onClick={() => setSelectedListing(l)} className="gap-1.5">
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

      {/* Physical Listing Moderation Modal */}
      {selectedListing && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-3xl w-full p-6 shadow-2xl space-y-6 my-8 max-h-[90vh] overflow-y-auto">
            <div className="flex items-start justify-between border-b pb-4">
              <div>
                <div className="flex items-center gap-2">
                  <h3 className="text-xl font-bold text-slate-900">{selectedListing.brand} {selectedListing.model}</h3>
                  {statusBadge(selectedListing.status)}
                </div>
                <div className="text-xs text-slate-500 mt-1 flex items-center gap-3">
                  <span className="font-mono font-semibold">{selectedListing.parcel_tag || '-'}</span>
                  <span>• Listed {new Date(selectedListing.created_at).toLocaleDateString('en-IN')}</span>
                </div>
              </div>
              <button
                onClick={() => { setSelectedListing(null); setActionSuccess(''); }}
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

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label className="text-xs font-semibold text-slate-500 uppercase tracking-wide block mb-2">
                  Original Box Verification Photo
                </label>
                <div className="aspect-video bg-slate-100 rounded-xl overflow-hidden border border-slate-200 flex items-center justify-center relative">
                  {selectedListing.box_photo_url ? (
                    <img
                      src={resolveUrl(selectedListing.box_photo_url) || ''}
                      alt="Original Box Proof"
                      className="w-full h-full object-cover"
                    />
                  ) : (
                    <span className="text-xs text-slate-400">No Box Photo Uploaded</span>
                  )}
                  {selectedListing.box_photo_url && (
                    <a
                      href={resolveUrl(selectedListing.box_photo_url) || ''}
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
                  <span>Box Audit: <strong className="capitalize">{selectedListing.box_verification_status || 'unsubmitted'}</strong></span>
                </div>
              </div>

              <div className="space-y-3">
                <div className="p-3 bg-slate-50 rounded-xl border border-slate-200 text-xs space-y-1.5">
                  <div className="text-slate-500 font-medium">Lender Information</div>
                  <div className="font-bold text-slate-900 text-sm">{selectedListing.lender_name || 'Anonymous Lender'}</div>
                  <div className="text-slate-600">{selectedListing.lender_phone} • {selectedListing.lender_email}</div>
                  <div className="font-mono text-slate-500">{selectedListing.lender_user_code}</div>
                </div>

                <div className="p-3 bg-slate-50 rounded-xl border border-slate-200 text-xs space-y-1">
                  <div className="text-slate-500 font-medium">Bank &amp; Payout Details</div>
                  <div>UPI: <strong className="font-mono">{selectedListing.upi_id || 'Not Provided'}</strong></div>
                  <div>A/C: <strong className="font-mono">{selectedListing.bank_account_no || 'Not Provided'}</strong></div>
                </div>
              </div>
            </div>

            <div className="border-t pt-4 flex flex-wrap items-center justify-between gap-3">
              <div className="text-xs text-slate-500">
                Administrative Moderation Actions
              </div>
              <div className="flex gap-2">
                {selectedListing.status !== 'active' && (
                  <Button
                    size="sm"
                    disabled={moderating}
                    onClick={() => handleModerate('active')}
                    className="bg-emerald-600 hover:bg-emerald-700"
                  >
                    Activate / Publish
                  </Button>
                )}
                {selectedListing.status === 'active' && (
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
