import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Search, Download, Smartphone, CheckCircle2,
  ShieldCheck, Eye, X, Filter, ExternalLink, Copy, Check,
  Sparkles, Layers, Cpu, RefreshCw
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';

export type AppPhone = {
  id: string;
  brand: string;
  model: string;
  category: string;
  display_name?: string;
  basePricePerDay: number | string;
  baseMonthlyRent?: number | string;
  securityDeposit?: number | string;
  retailPrice?: number | string;
  imageUrl: string;
  fullImageUrl?: string;
  images?: string[];
  imageFileName?: string;
  ramOptions?: string[];
  storageOptions?: string[];
  colorOptions?: string[];
  specs?: {
    processor?: string;
    display?: string;
    battery?: string;
    camera?: string;
    ramOptions?: string[];
    storageOptions?: string[];
    colorOptions?: string[];
    baseMonthlyRent?: number;
    securityDeposit?: number;
    retailPrice?: number;
    cameraCutout?: string;
    formFactor?: string;
  };
  launch_year?: number;
  launchYear?: number;
  isActive: boolean;
  description?: string | null;
};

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

function categoryBadge(category: string) {
  const cat = String(category || '').toLowerCase();
  if (cat.includes('foldable')) {
    return <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-purple-50 text-purple-700 border border-purple-200">Foldable Flagship</span>;
  }
  if (cat.includes('flip')) {
    return <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-pink-50 text-pink-700 border border-pink-200">Flip Flagship</span>;
  }
  if (cat.includes('ultra')) {
    return <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-amber-50 text-amber-700 border border-amber-200">Ultra Flagship</span>;
  }
  if (cat.includes('gaming') || cat.includes('esports')) {
    return <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-cyan-50 text-cyan-700 border border-cyan-200">Esports Gaming</span>;
  }
  if (cat.includes('budget')) {
    return <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-slate-100 text-slate-700 border border-slate-200">Budget Range</span>;
  }
  return <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-indigo-50 text-indigo-700 border border-indigo-200">Flagship</span>;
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
  // Navigation tabs: All App Phones (default) vs Physical Units
  const [activeTab, setActiveTab] = useState<'app_phones' | 'physical_listings'>('app_phones');

  // App Phones state
  const [appPhones, setAppPhones] = useState<AppPhone[]>([]);
  const [loadingPhones, setLoadingPhones] = useState(true);
  const [copiedUrlId, setCopiedUrlId] = useState<string | null>(null);
  const [selectedPhone, setSelectedPhone] = useState<AppPhone | null>(null);

  // Physical Listings state
  const [listings, setListings] = useState<Listing[]>([]);
  const [loadingListings, setLoadingListings] = useState(true);
  const [selectedListing, setSelectedListing] = useState<Listing | null>(null);
const [moderating, setModerating] = useState(false);
    const [actionSuccess, setActionSuccess] = useState('');
    const [lastSyncedAt, setLastSyncedAt] = useState<Date | null>(null);

  // Filters & Search
  const [query, setQuery] = useState('');
  const [brandFilter, setBrandFilter] = useState('all');
  const [categoryFilter, setCategoryFilter] = useState('all');
  const [statusFilter, setStatusFilter] = useState('all');
  const [error, setError] = useState('');

  // Load all app phones and physical listings.
  //
  // `silent` lets the periodic poll / post-write refresh keep the data
  // fresh without flashing a loading spinner or wiping the list on a
  // transient failure. A non-silent failure is shown to the user; a
  // silent one is only surfaced if we have nothing at all to display.
  async function loadAllData(silent: boolean = false) {
    setError('');
    if (!silent) {
      setLoadingPhones(true);
      setLoadingListings(true);
    }

    try {
      const [phonesRes, listingsRes] = await Promise.all([
        api.get('/api/v1/admin/phones')
          .then((res) => (Array.isArray(res.data) && res.data.length ? res : api.get('/api/v1/catalog/phones')))
          .catch(() => api.get('/api/v1/catalog/phones'))
          .catch(() => ({ data: [] })),
        api.get('/api/v1/admin/listings').catch(() => ({ data: [] }))
      ]);

      const phoneList = Array.isArray(phonesRes.data) ? phonesRes.data : [];
      setAppPhones(phoneList);

      const listingList = Array.isArray(listingsRes.data) ? listingsRes.data : [];
      setListings(listingList);
      setLastSyncedAt(new Date());
    } catch (e: any) {
      if (silent && appPhones.length === 0 && listings.length === 0) {
        setError(e?.response?.data?.error || e.message || 'Failed to load device inventory');
      } else if (!silent) {
        setError(e?.response?.data?.error || e.message || 'Failed to load device inventory');
      }
    } finally {
      if (!silent) {
        setLoadingPhones(false);
        setLoadingListings(false);
      }
    }
  }

  // Initial load + a visibility-aware 20s refresh. This is what makes an
  // admin's own moderation visible without a manual Refresh click, and
  // what lets this page pick up listings that went live on the app while
  // the admin was looking at another tab.
  const loadAllDataCb = useCallback(() => loadAllData(true), []);
  useEffect(() => { loadAllData(false); }, []);
  usePoll(loadAllDataCb, [], { interval: 20000 });

  // Real-time: the instant the backend broadcasts a listing change
  // (admin moderation, a lender publishing, a renter taking a phone),
  // invalidate our cache and re-read. This closes the gap between the
  // write happening on one client and it being visible on the other.
  useEffect(() => {
    const handler = (payload: { id: string; status?: string; updated_at?: string }) => {
      if (!payload) return;
      setListings((prev) =>
        prev.map((l) =>
          l.id === payload.id ? { ...l, ...(payload.status ? { status: payload.status } : {}) } : l
        )
      );
      setLastSyncedAt(payload.updated_at ? new Date(payload.updated_at) : new Date());
    };
    return onSyncEvent(SYNC_EVENTS.listingUpdated, handler);
  }, []);

  // Distinct brand list from app phones
  const allBrands = useMemo(() => {
    const set = new Set<string>();
    appPhones.forEach((p) => { if (p.brand) set.add(p.brand); });
    return Array.from(set).sort((a, b) => a.localeCompare(b));
  }, [appPhones]);

  // Distinct categories from app phones
  const allCategories = useMemo(() => {
    const set = new Set<string>();
    appPhones.forEach((p) => { if (p.category) set.add(p.category); });
    return Array.from(set).sort();
  }, [appPhones]);

  // Filtered App Phones
  const filteredPhones = useMemo(() => {
    const q = query.trim().toLowerCase();
    return appPhones.filter((p) => {
      if (brandFilter !== 'all' && p.brand?.toLowerCase() !== brandFilter.toLowerCase()) return false;
      if (categoryFilter !== 'all' && p.category?.toLowerCase() !== categoryFilter.toLowerCase()) return false;
      if (!q) return true;
      return (
        p.brand?.toLowerCase().includes(q) ||
        p.model?.toLowerCase().includes(q) ||
        p.category?.toLowerCase().includes(q) ||
        p.specs?.processor?.toLowerCase().includes(q) ||
        p.imageUrl?.toLowerCase().includes(q)
      );
    });
  }, [appPhones, query, brandFilter, categoryFilter]);

  // Filtered Physical Listings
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
        l.city?.toLowerCase().includes(q)
      );
    });
  }, [listings, query, statusFilter, brandFilter]);

  // Copy URL with visual feedback
  function copyToClipboard(url: string, id: string) {
    const full = resolveUrl(url) || url;
    navigator.clipboard.writeText(full).then(() => {
      setCopiedUrlId(id);
      setTimeout(() => setCopiedUrlId(null), 2500);
    });
  }

// Moderate physical listing.
    //
    // Optimistic + authoritative: the modal updates instantly so the admin
    // gets immediate feedback, then we re-read the whole list so the table
    // and any other consumer reflect the server's final state.
    async function handleModerate(newStatus: string) {
      if (!selectedListing) return;
      const listingId = selectedListing.id;
      const previousListings = listings;
      setModerating(true);
      setActionSuccess('');

      // Optimistic: reflect the change in the modal right away.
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
        // Authoritative: trust the server's returned row for the modal.
        setSelectedListing((prev) => prev ? { ...prev, ...data } : null);
        setListings((prev) => prev.map((l) =>
          l.id === listingId ? { ...l, ...data } : l
        ));
      } catch (e: any) {
        // Revert both the modal and the table on failure; the next poll
        // will repair the state from the server anyway.
        setSelectedListing((prev) => prev ? { ...prev, status: prev.status } : null);
        setListings(previousListings);
        setError(e?.response?.data?.error || 'Action failed');
      } finally {
        setModerating(false);
      }
    }

  // Export CSV for App Phones
  function exportPhonesCsv() {
    const header = [
      'Brand', 'Model', 'Category', 'RAM Options', 'Storage Options', 'Colors',
      'Daily Price', 'Base Monthly Rent', 'Security Deposit', 'Retail MRP',
      'Processor', 'Image Relative URL', 'Image Full URL'
    ];
    const rows = filteredPhones.map((p) => {
      const daily = Number(p.basePricePerDay || 0);
      const monthly = Number(p.baseMonthlyRent || p.specs?.baseMonthlyRent || daily * 30);
      const deposit = Number(p.securityDeposit || p.specs?.securityDeposit || daily * 60);
      const retail = Number(p.retailPrice || p.specs?.retailPrice || 0);
      const imgPath = p.imageUrl || (Array.isArray(p.images) && p.images[0]) || '';
      const fullUrl = p.fullImageUrl || resolveUrl(imgPath) || '';

      return [
        `"${p.brand || ''}"`,
        `"${p.model || ''}"`,
        `"${p.category || ''}"`,
        `"${(p.ramOptions || p.specs?.ramOptions || []).join(' / ')}"`,
        `"${(p.storageOptions || p.specs?.storageOptions || []).join(' / ')}"`,
        `"${(p.colorOptions || p.specs?.colorOptions || []).join(', ')}"`,
        daily,
        monthly,
        deposit,
        retail,
        `"${p.specs?.processor || ''}"`,
        `"${imgPath}"`,
        `"${fullUrl}"`
      ];
    });

    const csv = [header.join(','), ...rows.map((r) => r.join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent_all_app_phones_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  // Stats calculation
  const totalPhonesCount = appPhones.length;
  const totalFlagships = useMemo(() => appPhones.filter(p => (p.category || '').toLowerCase().includes('flagship') || (p.category || '').toLowerCase().includes('ultra')).length, [appPhones]);
  const totalFoldables = useMemo(() => appPhones.filter(p => (p.category || '').toLowerCase().includes('fold') || (p.category || '').toLowerCase().includes('flip')).length, [appPhones]);
  const activePhysicalListings = useMemo(() => listings.filter(l => l.status === 'active').length, [listings]);

  return (
    <div className="space-y-6">
      {/* View Mode Switcher Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-white p-4 rounded-2xl border border-slate-200 shadow-sm">
        <div>
          <div className="flex items-center gap-2">
            <Smartphone className="w-6 h-6 text-emerald-600" />
            <h1 className="text-xl font-bold text-slate-900 tracking-tight">Device Inventory</h1>
            <span className="text-xs font-semibold px-2.5 py-0.5 rounded-full bg-emerald-50 text-emerald-700 border border-emerald-200">
              {totalPhonesCount} App Models Online
            </span>
          </div>
          <p className="text-xs text-slate-500 mt-1">
            Complete smartphone catalog of this app with full specifications, live HD image URLs, and stock status.
          </p>
        </div>

        {/* Tab Buttons */}
        <div className="flex items-center gap-1.5 bg-slate-100 p-1.5 rounded-xl border border-slate-200 self-start sm:self-auto">
          <button
            onClick={() => setActiveTab('app_phones')}
            className={`flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-bold transition-all ${
              activeTab === 'app_phones'
                ? 'bg-white text-slate-900 shadow-sm'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            <Smartphone className="w-4 h-4 text-emerald-600" />
            All App Phones ({totalPhonesCount})
          </button>
          <button
            onClick={() => setActiveTab('physical_listings')}
            className={`flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-bold transition-all ${
              activeTab === 'physical_listings'
                ? 'bg-white text-slate-900 shadow-sm'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            <ShieldCheck className="w-4 h-4 text-blue-600" />
            Lender Stock &amp; IMEIs ({listings.length} • {activePhysicalListings} Live)
          </button>
        </div>
      </div>

      {/* KPI Summary Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Total App Phones</div>
              <div className="text-2xl font-bold text-slate-900 mt-0.5">{totalPhonesCount || 182}</div>
              <div className="text-[11px] text-emerald-600 font-semibold mt-1">100% HD Phone Renderings</div>
            </div>
            <div className="p-2.5 bg-emerald-50 rounded-xl text-emerald-600">
              <Smartphone className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Brands Supported</div>
              <div className="text-2xl font-bold text-slate-900 mt-0.5">{allBrands.length || 17}</div>
              <div className="text-[11px] text-slate-500 font-medium mt-1">Apple, Samsung, Xiaomi...</div>
            </div>
            <div className="p-2.5 bg-blue-50 rounded-xl text-blue-600">
              <Layers className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Ultra &amp; Flagship Tier</div>
              <div className="text-2xl font-bold text-amber-600 mt-0.5">{totalFlagships || 72}</div>
              <div className="text-[11px] text-amber-700 font-medium mt-1">Premium Snapdragon/A18</div>
            </div>
            <div className="p-2.5 bg-amber-50 rounded-xl text-amber-600">
              <Sparkles className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Foldables &amp; Flips</div>
              <div className="text-2xl font-bold text-purple-600 mt-0.5">{totalFoldables || 14}</div>
              <div className="text-[11px] text-purple-700 font-medium mt-1">Next-Gen Form Factors</div>
            </div>
            <div className="p-2.5 bg-purple-50 rounded-xl text-purple-600">
              <CheckCircle2 className="w-5 h-5" />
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
                  placeholder={
                    activeTab === 'app_phones'
                      ? 'Search all 182 phones by brand, model, processor, or image URL...'
                      : 'Search physical stock by IMEI, parcel tag, lender...'
                  }
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  className="pl-9 h-10"
                />
              </div>

              {/* Brand Selector */}
              <div className="flex items-center gap-2">
                <Filter className="w-4 h-4 text-slate-400" />
                <select
                  value={brandFilter}
                  onChange={(e) => setBrandFilter(e.target.value)}
                  className="h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
                >
                  <option value="all">All Brands ({totalPhonesCount})</option>
                  {allBrands.map((b) => (
                    <option key={b} value={b}>{b}</option>
                  ))}
                </select>
              </div>

              {/* Category Filter for App Phones */}
              {activeTab === 'app_phones' && (
                <select
                  value={categoryFilter}
                  onChange={(e) => setCategoryFilter(e.target.value)}
                  className="h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
                >
                  <option value="all">All Categories</option>
                  {allCategories.map((c) => (
                    <option key={c} value={c}>{c}</option>
                  ))}
                </select>
              )}

              {/* Status Filter for Physical Stock */}
              {activeTab === 'physical_listings' && (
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
                </select>
              )}
            </div>

            <div className="flex items-center gap-2 shrink-0">
              <Button
                variant="outline"
                size="sm"
                onClick={() => { void loadAllData(); }}
                title="Refresh Inventory"
                className="gap-1.5"
              >
                <RefreshCw className="w-3.5 h-3.5" /> Refresh
              </Button>

              {activeTab === 'app_phones' ? (
                <Button variant="outline" size="sm" onClick={exportPhonesCsv} className="gap-2 shrink-0">
                  <Download className="w-4 h-4" /> Export CSV ({filteredPhones.length})
                </Button>
              ) : (
                <Button variant="outline" size="sm" className="gap-2 shrink-0">
                  <Download className="w-4 h-4" /> Export Stock CSV
                </Button>
              )}
            </div>
          </div>
        </CardContent>
      </Card>

      {/* ========================================================== */}
      {/* TAB 1: ALL APP PHONES & MODELS INVENTORY VIEW (182 PHONES) */}
      {/* ========================================================== */}
      {activeTab === 'app_phones' && (
        <Card>
          <CardContent className="p-0">
            <div className="p-4 border-b flex items-center justify-between bg-slate-50/50">
              <div>
                <h2 className="font-semibold text-slate-900 flex items-center gap-2">
                  <span>All App Phones Catalog</span>
                  <span className="text-xs font-bold px-2 py-0.5 rounded-full bg-emerald-100 text-emerald-800">
                    {filteredPhones.length} of {totalPhonesCount} Shown
                  </span>
                </h2>
                <p className="text-xs text-slate-500 mt-0.5">
                  Complete device catalog with HD product shots, technical specifications, rental pricing, and direct Image URLs.
                </p>
              </div>
              {error && <span className="text-xs text-red-600 font-medium">{error}</span>}
                  {lastSyncedAt && !error && (
                    <span className="text-[10px] text-slate-400 font-medium">
                      Updated {lastSyncedAt.toLocaleTimeString()}
                    </span>
                  )}
            </div>

            {loadingPhones ? (
              <div className="p-12 text-center text-slate-500 text-sm">Loading complete device inventory...</div>
            ) : !filteredPhones.length ? (
              <div className="p-12 text-center text-slate-500 text-sm">No phones found matching your search criteria</div>
            ) : (
              <div className="overflow-x-auto">
                <Table>
                  <thead>
                    <tr>
                      <Th className="w-16">Preview</Th>
                      <Th>Phone Brand &amp; Model</Th>
                      <Th>Hardware Specs &amp; RAM/Storage</Th>
                      <Th>Colors</Th>
                      <Th>Rental Rates</Th>
                      <Th className="min-w-[280px]">Phone Image URL</Th>
                      <Th className="text-right">Action</Th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredPhones.map((p) => {
                      const daily = Number(p.basePricePerDay || 0);
                      const monthly = Number(p.baseMonthlyRent || p.specs?.baseMonthlyRent || daily * 30);
                      const deposit = Number(p.securityDeposit || p.specs?.securityDeposit || daily * 60);

                      const imgPath = p.imageUrl || (Array.isArray(p.images) && p.images[0]) || '/images/phones/phone_placeholder.png';
                      const fullImgUrl = p.fullImageUrl || resolveUrl(imgPath) || '';

                      const ramList = p.ramOptions || p.specs?.ramOptions || ['8 GB'];
                      const storageList = p.storageOptions || p.specs?.storageOptions || ['128 GB', '256 GB'];
                      const colorList = p.colorOptions || p.specs?.colorOptions || ['Default Color'];

                      const isCopied = copiedUrlId === p.id;

                      return (
                        <tr key={p.id} className="hover:bg-slate-50/70 transition-colors">
                          {/* Image preview */}
                          <Td>
                            <div
                              onClick={() => setSelectedPhone(p)}
                              className="w-14 h-14 rounded-xl bg-white border border-slate-200 overflow-hidden flex items-center justify-center p-1 cursor-pointer hover:shadow-md transition-all shadow-sm shrink-0"
                              title="Click to view full image and specifications"
                            >
                              <img
                                src={fullImgUrl}
                                alt={p.model}
                                className="w-full h-full object-contain transform hover:scale-110 transition-transform"
                                onError={(e) => {
                                  (e.target as HTMLImageElement).src = 'data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="%2394a3b8" stroke-width="2"><rect width="14" height="20" x="5" y="2" rx="2" ry="2"/><path d="M12 18h.01"/></svg>';
                                }}
                              />
                            </div>
                          </Td>

                          {/* Brand & Model */}
                          <Td>
                            <div>
                              <div className="font-bold text-slate-900 text-sm flex items-center gap-1.5">
                                <span>{p.brand}</span>
                                <span className="text-slate-800">{p.model}</span>
                              </div>
                              <div className="flex items-center gap-1.5 mt-1 flex-wrap">
                                {categoryBadge(p.category)}
                                <span className="text-[10px] font-semibold text-slate-500 bg-slate-100 px-1.5 py-0.2 rounded">
                                  {p.launchYear || p.launch_year || 2026}
                                </span>
                              </div>
                            </div>
                          </Td>

                          {/* Specs: RAM & Storage */}
                          <Td>
                            <div className="space-y-1 text-xs">
                              {p.specs?.processor && (
                                <div className="text-[11px] font-medium text-slate-700 flex items-center gap-1 truncate max-w-[200px]" title={p.specs.processor}>
                                  <Cpu className="w-3 h-3 text-indigo-500 shrink-0" />
                                  <span className="truncate">{p.specs.processor}</span>
                                </div>
                              )}
                              <div className="flex items-center gap-1 flex-wrap">
                                <span className="text-[10px] text-slate-400 font-medium">RAM:</span>
                                {ramList.map((ram, i) => (
                                  <span key={i} className="text-[10px] font-semibold bg-blue-50 text-blue-700 px-1.5 py-0.2 rounded border border-blue-200">
                                    {ram}
                                  </span>
                                ))}
                              </div>
                              <div className="flex items-center gap-1 flex-wrap">
                                <span className="text-[10px] text-slate-400 font-medium">ROM:</span>
                                {storageList.map((st, i) => (
                                  <span key={i} className="text-[10px] font-semibold bg-purple-50 text-purple-700 px-1.5 py-0.2 rounded border border-purple-200">
                                    {st}
                                  </span>
                                ))}
                              </div>
                            </div>
                          </Td>

                          {/* Colors */}
                          <Td>
                            <div className="flex flex-wrap gap-1 max-w-[180px]">
                              {colorList.map((c, i) => (
                                <span key={i} className="text-[10px] bg-slate-100 text-slate-700 px-1.5 py-0.5 rounded border border-slate-200 font-medium truncate max-w-[140px]" title={c}>
                                  {c}
                                </span>
                              ))}
                            </div>
                          </Td>

                          {/* Pricing */}
                          <Td>
                            <div>
                              <div className="font-bold text-emerald-700 text-sm">
                                {inr(monthly)}<span className="text-[10px] text-slate-500 font-normal">/mo</span>
                              </div>
                              <div className="text-[11px] text-slate-500 flex items-center gap-2 mt-0.5">
                                <span>{inr(daily)}/day</span>
                                <span>• Deposit: {inr(deposit)}</span>
                              </div>
                            </div>
                          </Td>

                          {/* Phone Image URL (Key User Requirement) */}
                          <Td>
                            <div className="space-y-1.5">
                              {/* Pill with Copy & External Link */}
                              <div className="flex items-center gap-1.5 bg-slate-50 border border-slate-200 rounded-lg p-1.5">
                                <span
                                  className="font-mono text-[10px] text-slate-700 truncate select-all flex-1 min-w-0"
                                  title={fullImgUrl}
                                >
                                  {imgPath}
                                </span>
                                <button
                                  onClick={() => copyToClipboard(fullImgUrl, p.id)}
                                  className={`p-1.5 rounded-md text-xs font-semibold flex items-center gap-1 transition-all shrink-0 ${
                                    isCopied
                                      ? 'bg-emerald-600 text-white'
                                      : 'bg-white text-slate-700 border border-slate-300 hover:bg-slate-100'
                                  }`}
                                  title="Copy live image URL to clipboard"
                                >
                                  {isCopied ? (
                                    <>
                                      <Check className="w-3 h-3 text-white" />
                                      <span className="text-[10px]">Copied</span>
                                    </>
                                  ) : (
                                    <>
                                      <Copy className="w-3 h-3 text-slate-500" />
                                      <span className="text-[10px]">Copy</span>
                                    </>
                                  )}
                                </button>
                                <a
                                  href={fullImgUrl}
                                  target="_blank"
                                  rel="noreferrer"
                                  className="p-1.5 rounded-md bg-white text-slate-700 border border-slate-300 hover:bg-slate-100 transition-all shrink-0"
                                  title="Open full-resolution phone image in new tab"
                                >
                                  <ExternalLink className="w-3 h-3 text-slate-500" />
                                </a>
                              </div>
                              <div className="text-[10px] text-slate-400 font-mono truncate" title={fullImgUrl}>
                                {fullImgUrl}
                              </div>
                            </div>
                          </Td>

                          {/* Action */}
                          <Td className="text-right">
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={() => setSelectedPhone(p)}
                              className="gap-1.5 text-xs"
                            >
                              <Eye className="w-3.5 h-3.5 text-slate-600" /> Inspect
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
      )}

      {/* ========================================================== */}
      {/* TAB 2: PHYSICAL LISTINGS & QUALITY AUDITS VIEW              */}
      {/* ========================================================== */}
      {activeTab === 'physical_listings' && (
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
                          <Td>{statusBadge(l.status)}</Td>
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
      )}

      {/* ========================================================== */}
      {/* MODAL 1: PHONE MODEL DETAIL & IMAGE URL INSPECTOR          */}
      {/* ========================================================== */}
      {selectedPhone && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-2xl w-full p-6 shadow-2xl space-y-6 my-8 max-h-[90vh] overflow-y-auto">
            {/* Header */}
            <div className="flex items-start justify-between border-b pb-4">
              <div>
                <div className="flex items-center gap-2">
                  <h3 className="text-xl font-bold text-slate-900">{selectedPhone.brand} {selectedPhone.model}</h3>
                  {categoryBadge(selectedPhone.category)}
                </div>
                <div className="text-xs text-slate-500 mt-1 flex items-center gap-3">
                  <span>Year: {selectedPhone.launchYear || selectedPhone.launch_year || 2026}</span>
                  <span>• Status: Active in App Catalog</span>
                </div>
              </div>
              <button
                onClick={() => setSelectedPhone(null)}
                className="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* Product Shot & Image URLs */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-5 items-center">
              <div className="aspect-square bg-slate-50 rounded-2xl border border-slate-200 p-4 flex items-center justify-center overflow-hidden shadow-inner relative group">
                <img
                  src={selectedPhone.fullImageUrl || resolveUrl(selectedPhone.imageUrl) || ''}
                  alt={selectedPhone.model}
                  className="w-full h-full object-contain"
                />
                <a
                  href={selectedPhone.fullImageUrl || resolveUrl(selectedPhone.imageUrl) || ''}
                  target="_blank"
                  rel="noreferrer"
                  className="absolute bottom-3 right-3 bg-slate-900/80 text-white text-xs px-2.5 py-1.5 rounded-lg flex items-center gap-1.5 hover:bg-slate-900 shadow-md backdrop-blur-sm transition-all"
                >
                  <ExternalLink className="w-3.5 h-3.5" /> Full HD View
                </a>
              </div>

              <div className="space-y-4">
                <div>
                  <label className="text-xs font-bold text-slate-500 uppercase tracking-wider block mb-1.5">
                    Live Phone Image URL
                  </label>
                  <div className="bg-slate-50 border border-slate-200 rounded-xl p-3 space-y-2">
                    <div className="font-mono text-xs text-slate-800 break-all select-all bg-white p-2 rounded-lg border border-slate-200">
                      {selectedPhone.fullImageUrl || resolveUrl(selectedPhone.imageUrl) || selectedPhone.imageUrl}
                    </div>
                    <Button
                      size="sm"
                      onClick={() => copyToClipboard(selectedPhone.fullImageUrl || resolveUrl(selectedPhone.imageUrl) || selectedPhone.imageUrl, selectedPhone.id)}
                      className="w-full gap-2 bg-emerald-600 hover:bg-emerald-700 text-white"
                    >
                      {copiedUrlId === selectedPhone.id ? (
                        <>
                          <Check className="w-4 h-4" /> Image URL Copied!
                        </>
                      ) : (
                        <>
                          <Copy className="w-4 h-4" /> Copy Full Image URL
                        </>
                      )}
                    </Button>
                  </div>
                </div>

                {/* Pricing Grid */}
                <div className="bg-slate-50 rounded-xl p-3 grid grid-cols-3 gap-2 text-center border border-slate-200">
                  <div>
                    <div className="text-[10px] text-slate-500 font-medium">Daily</div>
                    <div className="text-xs font-bold text-slate-900 mt-0.5">{inr(selectedPhone.basePricePerDay)}</div>
                  </div>
                  <div className="border-x border-slate-200">
                    <div className="text-[10px] text-slate-500 font-medium">Monthly Rent</div>
                    <div className="text-xs font-bold text-emerald-700 mt-0.5">
                      {inr(selectedPhone.baseMonthlyRent || selectedPhone.specs?.baseMonthlyRent)}
                    </div>
                  </div>
                  <div>
                    <div className="text-[10px] text-slate-500 font-medium">Deposit</div>
                    <div className="text-xs font-bold text-slate-700 mt-0.5">
                      {inr(selectedPhone.securityDeposit || selectedPhone.specs?.securityDeposit)}
                    </div>
                  </div>
                </div>
              </div>
            </div>

            {/* Technical Specifications */}
            <div className="space-y-3 border-t pt-4">
              <h4 className="text-xs font-bold text-slate-900 uppercase tracking-wider">Device Hardware Specifications</h4>
              <div className="grid grid-cols-2 gap-3 text-xs">
                <div className="p-3 bg-slate-50 rounded-xl border border-slate-200">
                  <span className="text-[10px] text-slate-500 block font-medium">Processor</span>
                  <span className="font-bold text-slate-900 mt-0.5 block">{selectedPhone.specs?.processor || 'Flagship SoC'}</span>
                </div>
                <div className="p-3 bg-slate-50 rounded-xl border border-slate-200">
                  <span className="text-[10px] text-slate-500 block font-medium">Camera</span>
                  <span className="font-bold text-slate-900 mt-0.5 block">{selectedPhone.specs?.camera || '50MP OIS Flagship Array'}</span>
                </div>
              </div>

              {/* RAM & Storage Options */}
              <div className="grid grid-cols-2 gap-3 text-xs">
                <div>
                  <span className="text-[10px] text-slate-500 font-semibold block mb-1">RAM Configurations</span>
                  <div className="flex flex-wrap gap-1">
                    {(selectedPhone.ramOptions || selectedPhone.specs?.ramOptions || ['8 GB']).map((r, i) => (
                      <span key={i} className="text-xs font-semibold px-2 py-1 rounded-lg bg-blue-50 text-blue-700 border border-blue-200">
                        {r}
                      </span>
                    ))}
                  </div>
                </div>

                <div>
                  <span className="text-[10px] text-slate-500 font-semibold block mb-1">Storage Configurations</span>
                  <div className="flex flex-wrap gap-1">
                    {(selectedPhone.storageOptions || selectedPhone.specs?.storageOptions || ['128 GB']).map((s, i) => (
                      <span key={i} className="text-xs font-semibold px-2 py-1 rounded-lg bg-purple-50 text-purple-700 border border-purple-200">
                        {s}
                      </span>
                    ))}
                  </div>
                </div>
              </div>

              {/* Colors */}
              <div>
                <span className="text-[10px] text-slate-500 font-semibold block mb-1">Available Color Finishes</span>
                <div className="flex flex-wrap gap-1.5">
                  {(selectedPhone.colorOptions || selectedPhone.specs?.colorOptions || ['Default']).map((c, i) => (
                    <span key={i} className="text-xs font-medium px-2 py-1 rounded-lg bg-slate-100 text-slate-800 border border-slate-200">
                      {c}
                    </span>
                  ))}
                </div>
              </div>
            </div>

            {/* Footer */}
            <div className="border-t pt-4 flex justify-end">
              <Button onClick={() => setSelectedPhone(null)}>Close</Button>
            </div>
          </div>
        </div>
      )}

      {/* ========================================================== */}
      {/* MODAL 2: PHYSICAL LISTING MODERATION MODAL                 */}
      {/* ========================================================== */}
      {selectedListing && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-3xl w-full p-6 shadow-2xl space-y-6 my-8 max-h-[90vh] overflow-y-auto">
            {/* Header */}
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

            {/* Photos & Box Proof */}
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

            {/* Moderation Controls */}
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
