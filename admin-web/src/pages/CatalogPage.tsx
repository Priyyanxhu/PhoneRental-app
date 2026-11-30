import { useEffect, useMemo, useState, useCallback } from 'react';
import {
  Smartphone, Plus, Search, Edit, Trash2, CheckCircle2,
  Filter, Copy, Check, Image as ImageIcon, RefreshCw,
  HardDrive, Cpu, Palette, ExternalLink, LayoutGrid, List, Layers, Download
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input, Badge, Table, Td, Th } from '@/components/ui/basic';
import { Modal } from '@/components/ui/Modal';
import { PageHeader, StatCard } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { cn } from '@/lib/utils';

type PhoneModel = {
  id: string;
  brand: string;
  model: string;
  category: string;
  basePricePerDay: number | string;
  baseMonthlyRent?: number | string;
  securityDeposit?: number | string;
  images: string[];
  imageUrl?: string;
  ramOptions?: string[];
  storageOptions?: string[];
  colorOptions?: string[];
  isActive: boolean;
  description?: string | null;
  specs?: {
    ram?: string;
    storage?: string;
    battery?: string;
    display?: string;
    ramOptions?: string[];
    storageOptions?: string[];
    colorOptions?: string[];
    baseMonthlyRent?: number;
    securityDeposit?: number;
  };
  createdAt?: string;
};

type HostedImageItem = {
  fileName: string;
  url: string;
  fullUrl: string;
  label: string;
};

const inr = (n: number | string | null | undefined) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

function resolveUrl(url?: string | null) {
  if (!url) return null;
  if (/^https?:\/\//i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

const COMMON_RAM_PRESETS = ['4 GB', '6 GB', '8 GB', '12 GB', '16 GB', '24 GB'];
const COMMON_STORAGE_PRESETS = ['64 GB', '128 GB', '256 GB', '512 GB', '1 TB', '2 TB'];
const COMMON_COLOR_PRESETS = [
  'Natural Titanium', 'Desert Titanium', 'Black Titanium', 'White Titanium',
  'Titanium Silverblue', 'Titanium Black', 'Silver Shadow', 'Midnight Ocean',
  'Obsidian Black', 'Porcelain White', 'Emerald Green', 'Phantom Black', 'Cool Blue'
];

export function CatalogPage() {
  const [phones, setPhones] = useState<PhoneModel[]>([]);
  const [hostedImages, setHostedImages] = useState<HostedImageItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [query, setQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('all');
  const [brandFilter, setBrandFilter] = useState('all'); // Add brand filter
  const [viewMode, setViewMode] = useState<'cards' | 'table'>('cards');
  const [copiedUrlId, setCopiedUrlId] = useState<string | null>(null);

  // Add / Edit Modal state
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState({
    brand: 'Apple',
    model: '',
    category: 'Flagship',
    basePricePerDay: 100,
    baseMonthlyRent: 3000,
    securityDeposit: 6000,
    imageUrl: '/images/phones/phone_iphone16_pro.png',
    description: '',
    battery: '4500 mAh',
    display: '6.5" OLED 120Hz',
    ramOptions: ['8 GB', '12 GB'],
    storageOptions: ['128 GB', '256 GB', '512 GB'],
    colorOptions: ['Natural Titanium', 'Desert Titanium', 'Black Titanium'],
    isActive: true,
  });

  const [customRamInput, setCustomRamInput] = useState('');
  const [customStorageInput, setCustomStorageInput] = useState('');
  const [customColorInput, setCustomColorInput] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<{ id: string; name: string } | null>(null);
  const [deleting, setDeleting] = useState(false);
  const toast = useToast();

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [phonesRes, imagesRes] = await Promise.all([
        api.get('/api/v1/admin/phones'),
        api.get('/api/v1/admin/phone-images').catch(() => ({ data: [] }))
      ]);
      setPhones(Array.isArray(phonesRes.data) ? phonesRes.data : []);
      setHostedImages(Array.isArray(imagesRes.data) ? imagesRes.data : []);
    } catch (e: any) {
      setError(e?.response?.data?.error || e.message || 'Failed to load catalog');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();

    const unsubscribe = onSyncEvent(SYNC_EVENTS.catalogUpdated, (payload) => {
      if (payload?.entity === 'phone') {
        loadData();
      }
    });

    return unsubscribe;
  }, [loadData]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return phones.filter((p) => {
      if (categoryFilter !== 'all' && p.category?.toLowerCase() !== categoryFilter.toLowerCase()) return false;
      if (brandFilter !== 'all') {
        if (brandFilter === 'find_series') {
          if (!p.model?.toLowerCase().includes('find') && !p.category?.toLowerCase().includes('find')) return false;
        } else if (brandFilter === 'Apple') {
          if (!p.brand?.toLowerCase().includes('apple')) return false;
        } else if (!p.brand?.toLowerCase().includes(brandFilter.toLowerCase().replace('_', ''))) {
          return false;
        }
      }
      if (!q) return true;
      return (
        p.brand?.toLowerCase().includes(q) ||
        p.model?.toLowerCase().includes(q) ||
        p.category?.toLowerCase().includes(q)
      );
    });
  }, [phones, query, categoryFilter, brandFilter]);

  const phonesByBrand = useMemo(() => {
    const grouped: Record<string, typeof filtered> = {};
    filtered.forEach((p) => {
      const brand = p.brand || 'Unknown';
      if (!grouped[brand]) grouped[brand] = [];
      grouped[brand].push(p);
    });
    return grouped;
  }, [filtered]);

  const stats = useMemo(() => {
    const total = phones.length;
    const flagships = phones.filter((p) => p.category?.toLowerCase() === 'flagship').length;
    const midRange = phones.filter((p) => p.category?.toLowerCase() === 'mid-range').length;
    const active = phones.filter((p) => p.isActive).length;
    return { total, flagships, midRange, active };
  }, [phones]);

  const brandCounts = useMemo(() => {
    const map: Record<string, number> = { all: phones.length };
    phones.forEach((p) => {
      const b = (p.brand || '').trim();
      if (b) map[b] = (map[b] || 0) + 1;
    });
    return map;
  }, [phones]);

  function exportCatalogCsv() {
    const esc = (v: unknown) => `"${String(v ?? '').replace(/"/g, '""')}"`;
    const header = ['Brand', 'Model', 'Tier', 'Daily Rent (INR)', 'Monthly Rent (INR)', 'Deposit (INR)', 'RAM Options', 'Storage Options', 'Colors', 'Status'];
    const rows = filtered.map((p) => {
      const daily = Number(p.basePricePerDay || 0);
      const monthly = Number(p.baseMonthlyRent || p.specs?.baseMonthlyRent || daily * 30);
      const deposit = Number(p.securityDeposit || p.specs?.securityDeposit || daily * 60);
      return [
        p.brand,
        p.model,
        p.category,
        daily,
        monthly,
        deposit,
        (p.ramOptions || p.specs?.ramOptions || []).join(' | '),
        (p.storageOptions || p.specs?.storageOptions || []).join(' | '),
        (p.colorOptions || p.specs?.colorOptions || []).join(' | '),
        p.isActive ? 'Active' : 'Inactive',
      ];
    });
    const csv = [header.map(esc).join(','), ...rows.map((r) => r.map(esc).join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent_master_catalog_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  function copyToClipboard(url: string, id: string) {
    const fullUrl = resolveUrl(url) || url;
    navigator.clipboard.writeText(fullUrl);
    setCopiedUrlId(id);
    setTimeout(() => setCopiedUrlId(null), 2000);
  }

  function handleDelete(id: string, modelName: string) {
    setDeleteTarget({ id, name: modelName });
  }

  async function confirmDelete() {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await api.delete(`/api/v1/admin/phones/${deleteTarget.id}`);
      toast.success('Model removed', `"${deleteTarget.name}" removed from catalog.`);
      setDeleteTarget(null);
      loadData();
    } catch (err: any) {
      toast.error('Delete failed', err?.response?.data?.error || 'Failed to delete phone model');
    } finally {
      setDeleting(false);
    }
  }

  function openCreateModal() {
    setEditingId(null);
    setForm({
      brand: 'Apple',
      model: '',
      category: 'Flagship',
      basePricePerDay: 100,
      baseMonthlyRent: 3000,
      securityDeposit: 6000,
      imageUrl: hostedImages[0]?.url || '/images/phones/phone_iphone16_pro.png',
      description: '',
      battery: '4500 mAh',
      display: '6.5" OLED 120Hz',
      ramOptions: ['8 GB', '12 GB'],
      storageOptions: ['128 GB', '256 GB', '512 GB'],
      colorOptions: ['Natural Titanium', 'Desert Titanium', 'Black Titanium'],
      isActive: true,
    });
    setCustomRamInput('');
    setCustomStorageInput('');
    setCustomColorInput('');
    setIsModalOpen(true);
  }

  function openEditModal(p: PhoneModel) {
    setEditingId(p.id);
    const daily = Number(p.basePricePerDay || 100);
    const monthly = Number(p.baseMonthlyRent || p.specs?.baseMonthlyRent || daily * 30);
    const deposit = Number(p.securityDeposit || p.specs?.securityDeposit || daily * 60);

    const ramList = p.ramOptions || p.specs?.ramOptions || (p.specs?.ram ? [p.specs.ram] : ['8 GB']);
    const storageList = p.storageOptions || p.specs?.storageOptions || (p.specs?.storage ? p.specs.storage.split('/').map(s => s.trim()) : ['128 GB', '256 GB']);
    const colorList = p.colorOptions || p.specs?.colorOptions || ['Default Color'];
    const imgUrl = (Array.isArray(p.images) && p.images[0]) || p.imageUrl || '/images/phones/phone_apple.png';

    setForm({
      brand: p.brand || '',
      model: p.model || '',
      category: p.category || 'Flagship',
      basePricePerDay: daily,
      baseMonthlyRent: monthly,
      securityDeposit: deposit,
      imageUrl: imgUrl,
      description: p.description || '',
      battery: p.specs?.battery || '4500 mAh',
      display: p.specs?.display || '6.5" OLED 120Hz',
      ramOptions: ramList,
      storageOptions: storageList,
      colorOptions: colorList,
      isActive: Boolean(p.isActive),
    });
    setCustomRamInput('');
    setCustomStorageInput('');
    setCustomColorInput('');
    setIsModalOpen(true);
  }

  function toggleRamOption(ram: string) {
    if (form.ramOptions.includes(ram)) {
      if (form.ramOptions.length === 1) return;
      setForm({ ...form, ramOptions: form.ramOptions.filter((r) => r !== ram) });
    } else {
      setForm({ ...form, ramOptions: [...form.ramOptions, ram] });
    }
  }

  function addCustomRam() {
    const val = customRamInput.trim();
    if (!val) return;
    const formatted = val.toUpperCase().includes('GB') ? val.toUpperCase() : `${val} GB`;
    if (!form.ramOptions.includes(formatted)) {
      setForm({ ...form, ramOptions: [...form.ramOptions, formatted] });
    }
    setCustomRamInput('');
  }

  function toggleStorageOption(storage: string) {
    if (form.storageOptions.includes(storage)) {
      if (form.storageOptions.length === 1) return;
      setForm({ ...form, storageOptions: form.storageOptions.filter((s) => s !== storage) });
    } else {
      setForm({ ...form, storageOptions: [...form.storageOptions, storage] });
    }
  }

  function addCustomStorage() {
    const val = customStorageInput.trim();
    if (!val) return;
    const formatted = val.toUpperCase().includes('GB') || val.toUpperCase().includes('TB') ? val.toUpperCase() : `${val} GB`;
    if (!form.storageOptions.includes(formatted)) {
      setForm({ ...form, storageOptions: [...form.storageOptions, formatted] });
    }
    setCustomStorageInput('');
  }

  function addColorOption(color: string) {
    const val = (color || customColorInput).trim();
    if (!val) return;
    if (!form.colorOptions.includes(val)) {
      setForm({ ...form, colorOptions: [...form.colorOptions, val] });
    }
    setCustomColorInput('');
  }

  function removeColorOption(color: string) {
    if (form.colorOptions.length === 1) return;
    setForm({ ...form, colorOptions: form.colorOptions.filter((c) => c !== color) });
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setSubmitting(true);
    const daily = Number(form.basePricePerDay) || 100;
    const monthly = Number(form.baseMonthlyRent) || (daily * 30);
    const deposit = Number(form.securityDeposit) || (daily * 60);

    const payload = {
      brand: form.brand.trim(),
      model: form.model.trim(),
      category: form.category,
      basePricePerDay: daily,
      baseMonthlyRent: monthly,
      securityDeposit: deposit,
      images: [form.imageUrl],
      imageUrl: form.imageUrl,
      ramOptions: form.ramOptions,
      storageOptions: form.storageOptions,
      colorOptions: form.colorOptions,
      description: form.description || null,
      isActive: form.isActive,
      specs: {
        ram: form.ramOptions.join(' / '),
        storage: form.storageOptions.join(' / '),
        battery: form.battery,
        display: form.display,
        ramOptions: form.ramOptions,
        storageOptions: form.storageOptions,
        colorOptions: form.colorOptions,
        baseMonthlyRent: monthly,
        securityDeposit: deposit,
        imageUrl: form.imageUrl
      },
    };

    try {
      if (editingId) {
        await api.put(`/api/v1/admin/phones/${editingId}`, payload);
      } else {
        await api.post('/api/v1/admin/phones', payload);
      }
      setIsModalOpen(false);
      toast.success(editingId ? 'Smartphone updated' : 'Smartphone published', `${form.brand} ${form.model} saved to catalog.`);
      loadData();
    } catch (err: any) {
      toast.error('Save failed', err?.response?.data?.error || 'Failed to save smartphone model');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Catalog & Variant Engine"
        title="Master Device Catalog"
        description="Configure smartphone models, rent tiers, RAM/ROM/color presets, and hosted images synced dynamically to the Android app."
        actions={(
          <div className="flex flex-wrap items-center gap-2">
            <Button variant="outline" size="sm" onClick={() => void loadData()} disabled={loading} className="gap-1.5">
              <RefreshCw className={cn('h-3.5 w-3.5', loading && 'animate-spin')} />
              Refresh
            </Button>
            <Button variant="outline" size="sm" onClick={exportCatalogCsv} disabled={!filtered.length} className="gap-1.5">
              <Download className="h-3.5 w-3.5" />
              Export CSV ({filtered.length})
            </Button>
            <Button onClick={openCreateModal} size="sm" className="bg-emerald-600 hover:bg-emerald-700 font-semibold gap-1.5">
              <Plus className="w-4 h-4" /> Add Smartphone
            </Button>
          </div>
        )}
      >
        <div className="mt-3 flex flex-wrap items-center gap-2 text-[11px]">
          <Badge variant="success" className="gap-1 font-semibold">
            <CheckCircle2 className="h-3 w-3" />
            {stats.active} Live in Android App
          </Badge>
          <span className="rounded-full border border-slate-200 bg-white px-2.5 py-0.5 font-medium text-slate-600">
            Brands Active: <strong className="text-slate-900">{Math.max(0, Object.keys(brandCounts).length - 1)}</strong>
          </span>
          <span className="rounded-full border border-slate-200 bg-white px-2.5 py-0.5 font-medium text-slate-600">
            Hosted Photos: <strong className="text-slate-900">{hostedImages.length}</strong>
          </span>
        </div>
      </PageHeader>

      {/* Structured KPI Row */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Catalog Models"
          value={stats.total}
          icon={Smartphone}
          tone="slate"
          hint={`${stats.active} active models`}
          onClick={() => { setBrandFilter('all'); setCategoryFilter('all'); }}
        />
        <StatCard
          label="Flagship Tier"
          value={stats.flagships}
          icon={Layers}
          tone="emerald"
          hint="Click to filter flagships"
          onClick={() => setCategoryFilter('Flagship')}
        />
        <StatCard
          label="Mid-Range Tier"
          value={stats.midRange}
          icon={CheckCircle2}
          tone="blue"
          hint="Click to filter mid-range"
          onClick={() => setCategoryFilter('Mid-Range')}
        />
        <StatCard
          label="Hosted Device Photos"
          value={hostedImages.length}
          icon={ImageIcon}
          tone="violet"
          hint="Served via /images/phones"
        />
      </div>

      {/* Filter & Search Toolbar */}
      <Card>
        <CardContent className="p-4 space-y-4">
          <div className="flex flex-col lg:flex-row gap-3 lg:items-center justify-between">
            <div className="flex flex-1 flex-col sm:flex-row gap-3">
              <div className="relative flex-1 max-w-xl">
                <Search className="w-4 h-4 absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400" />
                <Input
                  placeholder={`Search ${brandFilter === 'all' ? 'all brands' : brandFilter} models, specs, categories...`}
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  className="pl-10 h-10 rounded-xl bg-slate-50 border-slate-200 focus:bg-white text-xs"
                />
              </div>

              <div className="flex items-center gap-2">
                <Filter className="w-4 h-4 text-slate-400 shrink-0" />
                <select
                  value={categoryFilter}
                  onChange={(e) => setCategoryFilter(e.target.value)}
                  className="h-10 border border-slate-200 rounded-xl px-3.5 text-xs font-medium bg-slate-50 focus:bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                >
                  <option value="all">All Tiers</option>
                  <option value="Flagship">Flagship</option>
                  <option value="Mid-Range">Mid-Range</option>
                  <option value="Budget">Budget</option>
                </select>
              </div>
            </div>

            <div className="flex items-center gap-1 rounded-xl bg-slate-100/80 p-1 self-start lg:self-auto">
              <button
                type="button"
                onClick={() => setViewMode('cards')}
                className={cn(
                  'inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition-all',
                  viewMode === 'cards' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-500 hover:text-slate-800'
                )}
              >
                <LayoutGrid className="w-3.5 h-3.5" />
                Cards
              </button>
              <button
                type="button"
                onClick={() => setViewMode('table')}
                className={cn(
                  'inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition-all',
                  viewMode === 'table' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-500 hover:text-slate-800'
                )}
              >
                <List className="w-3.5 h-3.5" />
                Table
              </button>
            </div>
          </div>

          {/* Sleek Brand Pills Strip */}
          <div className="flex flex-wrap gap-2 pt-1 border-t border-slate-100">
            {[
              'all', 'Apple', 'Samsung', 'Google', 'OnePlus', 'Xiaomi',
              'Vivo', 'Oppo', 'Realme', 'iQOO', 'Motorola', 'Nothing',
              'Asus ROG', 'POCO', 'Infinix', 'Tecno', 'Lava',
            ].map((brandId) => {
              const count = brandId === 'all' ? stats.total : (brandCounts[brandId] || 0);
              const isSelected = brandFilter === brandId;
              return (
                <button
                  key={brandId}
                  type="button"
                  onClick={() => setBrandFilter(brandId)}
                  className={cn(
                    'inline-flex items-center gap-1.5 rounded-full border px-3 py-1.5 text-xs font-semibold transition-all',
                    isSelected
                      ? 'border-slate-900 bg-slate-900 text-white shadow-xs'
                      : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                  )}
                >
                  <span>{brandId === 'all' ? 'All Brands' : brandId}</span>
                  <span
                    className={cn(
                      'rounded-full px-1.5 py-0.2 text-[10px] font-bold tabular-nums',
                      isSelected ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-500'
                    )}
                  >
                    {count}
                  </span>
                </button>
              );
            })}
          </div>
        </CardContent>
      </Card>

      {/* Catalog Models View */}
      <Card>
        <CardContent className="p-0">
          <div className="px-5 py-3.5 border-b border-slate-100 flex items-center justify-between bg-slate-50/70">
            <div>
              <h2 className="text-sm font-bold text-slate-900">Master Phone Models ({filtered.length})</h2>
              <p className="text-[11px] text-slate-500">Live pricing, hosted photo links &amp; variant presets for lender onboarding</p>
            </div>
            {error && <span className="text-xs font-medium text-rose-600">{error}</span>}
          </div>

          {loading ? (
            <div className="p-12 text-center text-slate-500 text-sm">Loading dynamic catalog...</div>
          ) : !filtered.length ? (
            <div className="p-12 text-center text-slate-500 text-sm">No phone models match your current filter.</div>
          ) : viewMode === 'table' ? (
            <div className="overflow-x-auto">
              <Table>
                <thead>
                  <tr>
                    <Th>Phone Model</Th>
                    <Th>Tier</Th>
                    <Th>Daily / Monthly</Th>
                    <Th>Deposit</Th>
                    <Th>Variants</Th>
                    <Th>Status</Th>
                    <Th className="text-right">Actions</Th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.map((p) => {
                    const daily = Number(p.basePricePerDay || 0);
                    const monthly = Number(p.baseMonthlyRent || p.specs?.baseMonthlyRent || daily * 30);
                    const deposit = Number(p.securityDeposit || p.specs?.securityDeposit || daily * 60);
                    const imgPath = p.imageUrl || (Array.isArray(p.images) && p.images[0]) || '/images/phones/phone_apple.png';
                    const fullImgUrl = resolveUrl(imgPath) || '';
                    const ramList = p.ramOptions || p.specs?.ramOptions || (p.specs?.ram ? [p.specs.ram] : ['8 GB']);
                    const storageList = p.storageOptions || p.specs?.storageOptions || ['128 GB', '256 GB'];
                    return (
                      <tr key={p.id} className="hover:bg-slate-50/70">
                        <Td>
                          <div className="flex items-center gap-3">
                            <img src={fullImgUrl} alt={p.model} className="w-10 h-10 rounded-lg border border-slate-200 object-contain bg-slate-50 p-0.5 shrink-0" />
                            <div>
                              <div className="font-semibold text-xs text-slate-900">{p.brand} {p.model}</div>
                              <div className="text-[11px] text-slate-500 line-clamp-1">{p.description || 'Standard catalog profile'}</div>
                            </div>
                          </div>
                        </Td>
                        <Td>
                          <Badge variant="outline">{p.category}</Badge>
                        </Td>
                        <Td>
                          <div className="text-xs font-bold text-emerald-700 tabular-nums">{inr(monthly)}/mo</div>
                          <div className="text-[11px] text-slate-500 tabular-nums">{inr(daily)}/day</div>
                        </Td>
                        <Td className="text-xs font-semibold text-slate-700 tabular-nums">{inr(deposit)}</Td>
                        <Td className="text-[11px] text-slate-600">
                          <div>{ramList.join(' / ')}</div>
                          <div className="text-slate-400">{storageList.join(' / ')}</div>
                        </Td>
                        <Td>
                          <Badge variant={p.isActive ? 'success' : 'outline'}>
                            {p.isActive ? 'Active' : 'Inactive'}
                          </Badge>
                        </Td>
                        <Td className="text-right">
                          <div className="inline-flex items-center gap-1.5">
                            <Button size="sm" variant="outline" onClick={() => openEditModal(p)} className="h-7 px-2.5 text-xs gap-1">
                              <Edit className="w-3 h-3" /> Edit
                            </Button>
                            <Button size="sm" variant="destructive" onClick={() => handleDelete(p.id, `${p.brand} ${p.model}`)} className="h-7 px-2 text-xs">
                              <Trash2 className="w-3 h-3" />
                            </Button>
                          </div>
                        </Td>
                      </tr>
                    );
                  })}
                </tbody>
              </Table>
            </div>
          ) : (
            <div className="space-y-7 p-5">
              {Object.entries(phonesByBrand)
                .sort(([a], [b]) => a.localeCompare(b))
                .map(([brand, brandPhones]) => {
                  return (
                    <div key={brand} className="space-y-3.5">
                      <div className="flex items-center justify-between border-b border-slate-100 pb-2">
                        <div className="flex items-center gap-2">
                          <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-slate-100 text-slate-700">
                            <Smartphone className="w-4 h-4" />
                          </div>
                          <h3 className="text-base font-bold text-slate-900">{brand}</h3>
                          <Badge variant="outline" className="text-[10px]">{brandPhones.length} models</Badge>
                        </div>
                      </div>
                      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
                        {brandPhones.map((p) => {
                          const daily = Number(p.basePricePerDay || 0);
                          const monthly = Number(p.baseMonthlyRent || p.specs?.baseMonthlyRent || daily * 30);
                          const deposit = Number(p.securityDeposit || p.specs?.securityDeposit || daily * 60);

                          const imgPath = p.imageUrl || (Array.isArray(p.images) && p.images[0]) || '/images/phones/phone_apple.png';
                          const fullImgUrl = resolveUrl(imgPath) || '';

                          const ramList = p.ramOptions || p.specs?.ramOptions || (p.specs?.ram ? [p.specs.ram] : ['8 GB']);
                          const storageList = p.storageOptions || p.specs?.storageOptions || (p.specs?.storage ? p.specs.storage.split('/').map((s: string) => s.trim()) : ['128 GB', '256 GB']);
                          const colorList = p.colorOptions || p.specs?.colorOptions || ['Default Color'];

                          const isCopied = copiedUrlId === p.id;

                          return (
                            <div
                              key={p.id}
                              className="group bg-white rounded-2xl border border-slate-200/90 p-5 shadow-2xs hover:shadow-md hover:border-slate-300 transition-all flex flex-col justify-between gap-4"
                            >
                              <div className="flex items-start gap-3.5">
                                <div className="w-16 h-16 rounded-xl border border-slate-200 shrink-0 flex items-center justify-center overflow-hidden bg-slate-50 p-1">
                                  <img
                                    src={fullImgUrl}
                                    alt={p.model}
                                    className="w-full h-full object-contain group-hover:scale-105 transition-transform"
                                    onError={(e) => {
                                      (e.target as HTMLImageElement).src = 'data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="%2394a3b8" stroke-width="2"><rect width="14" height="20" x="5" y="2" rx="2" ry="2"/><path d="M12 18h.01"/></svg>';
                                    }}
                                  />
                                </div>
                                <div className="flex-1 min-w-0">
                                  <div className="flex items-start justify-between gap-2">
                                    <h3 className="font-bold text-slate-900 text-sm leading-snug line-clamp-1">{p.brand} {p.model}</h3>
                                    <Badge variant={p.isActive ? 'success' : 'outline'} className="shrink-0">
                                      {p.isActive ? 'Live' : 'Hidden'}
                                    </Badge>
                                  </div>
                                  <div className="text-[11px] text-slate-500 line-clamp-1 mt-0.5">{p.description || 'Standard Device Entry'}</div>
                                  <div className="flex items-center gap-1.5 mt-1.5">
                                    <span className="text-[10px] font-bold text-indigo-700 bg-indigo-50 border border-indigo-100 px-2 py-0.5 rounded-full">
                                      {p.category}
                                    </span>
                                  </div>
                                </div>
                              </div>

                              {/* Pricing Strip */}
                              <div className="bg-slate-50/90 rounded-xl p-3 grid grid-cols-3 gap-2 text-center border border-slate-100">
                                <div>
                                  <div className="text-[10px] text-slate-400 font-semibold uppercase tracking-wide">Daily</div>
                                  <div className="text-xs font-bold text-slate-900 mt-0.5 tabular-nums">{inr(daily)}</div>
                                </div>
                                <div className="border-x border-slate-200">
                                  <div className="text-[10px] text-slate-400 font-semibold uppercase tracking-wide">Monthly</div>
                                  <div className="text-xs font-black text-emerald-700 mt-0.5 tabular-nums">{inr(monthly)}</div>
                                </div>
                                <div>
                                  <div className="text-[10px] text-slate-400 font-semibold uppercase tracking-wide">Deposit</div>
                                  <div className="text-xs font-bold text-slate-700 mt-0.5 tabular-nums">{inr(deposit)}</div>
                                </div>
                              </div>

                              {/* Specs / Variants */}
                              <div className="space-y-2 text-xs">
                                <div className="flex items-center justify-between gap-2">
                                  <span className="text-slate-500 font-medium text-[11px]">RAM</span>
                                  <div className="flex flex-wrap gap-1 justify-end">
                                    {ramList.slice(0, 4).map((ram, i) => (
                                      <span key={i} className="text-[10px] font-semibold bg-blue-50 text-blue-700 px-1.5 py-0.5 rounded border border-blue-200/80">
                                        {ram}
                                      </span>
                                    ))}
                                  </div>
                                </div>
                                <div className="flex items-center justify-between gap-2">
                                  <span className="text-slate-500 font-medium text-[11px]">Storage</span>
                                  <div className="flex flex-wrap gap-1 justify-end">
                                    {storageList.slice(0, 4).map((st, i) => (
                                      <span key={i} className="text-[10px] font-semibold bg-violet-50 text-violet-700 px-1.5 py-0.5 rounded border border-violet-200/80">
                                        {st}
                                      </span>
                                    ))}
                                  </div>
                                </div>
                                <div className="flex items-center justify-between gap-2">
                                  <span className="text-slate-500 font-medium text-[11px]">Colors</span>
                                  <div className="flex flex-wrap gap-1 justify-end">
                                    {colorList.slice(0, 3).map((c, i) => (
                                      <span key={i} className="text-[10px] bg-slate-100 text-slate-700 px-1.5 py-0.5 rounded border border-slate-200 font-medium">
                                        {c}
                                      </span>
                                    ))}
                                    {colorList.length > 3 && (
                                      <span className="text-[10px] text-slate-400 font-semibold px-1">+{colorList.length - 3}</span>
                                    )}
                                  </div>
                                </div>
                              </div>

                              {/* Image URL & Actions */}
                              <div className="pt-2.5 border-t border-slate-100 flex items-center justify-between gap-2">
                                <div className="flex items-center gap-1 bg-slate-50 rounded-lg p-1 border border-slate-200 flex-1 min-w-0">
                                  <span className="font-mono text-[10px] text-slate-600 truncate select-all px-1" title={fullImgUrl}>
                                    {imgPath}
                                  </span>
                                  <button
                                    type="button"
                                    onClick={() => copyToClipboard(fullImgUrl, p.id)}
                                    title="Copy full image URL"
                                    className={`p-1 rounded transition-colors shrink-0 ${isCopied ? 'bg-emerald-600 text-white' : 'hover:bg-slate-200 text-slate-600'}`}
                                  >
                                    {isCopied ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
                                  </button>
                                  <a
                                    href={fullImgUrl}
                                    target="_blank"
                                    rel="noreferrer"
                                    className="p-1 rounded hover:bg-slate-200 text-slate-600 transition-colors shrink-0"
                                    title="Open image in new tab"
                                  >
                                    <ExternalLink className="w-3.5 h-3.5" />
                                  </a>
                                </div>

                                <div className="flex items-center gap-1.5 shrink-0">
                                  <Button size="sm" variant="outline" onClick={() => openEditModal(p)} className="h-8 px-2.5 gap-1 text-xs">
                                    <Edit className="w-3.5 h-3.5" /> Edit
                                  </Button>
                                  <Button size="sm" variant="destructive" onClick={() => handleDelete(p.id, `${p.brand} ${p.model}`)} className="h-8 px-2.5 text-xs">
                                    <Trash2 className="w-3.5 h-3.5" />
                                  </Button>
                                </div>
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    </div>
                  );
                })}
            </div>
          )}
        </CardContent>
      </Card>

      {/* Add / Edit Smartphone Modal */}
      {isModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-2xl w-full p-6 shadow-2xl space-y-5 my-8 max-h-[92vh] overflow-y-auto border border-slate-100">
            <div className="flex items-center justify-between border-b pb-3">
              <div>
                <h3 className="text-lg font-bold text-slate-900">
                  {editingId ? 'Edit Smartphone Model & Questions' : 'Add New Smartphone Model'}
                </h3>
                <p className="text-xs text-slate-500">
                  Variants defined here will be queried during lender device registration.
                </p>
              </div>
              <button
                onClick={() => setIsModalOpen(false)}
                className="p-1 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100"
              >
                <span className="text-2xl font-bold leading-none">×</span>
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4 text-xs">
              {/* Brand & Model */}
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="font-bold text-slate-700 block mb-1">Brand Name *</label>
                  <Input
                    placeholder="e.g. Apple, Samsung, Google, OnePlus"
                    value={form.brand}
                    onChange={(e) => setForm({ ...form, brand: e.target.value })}
                    required
                  />
                </div>
                <div>
                  <label className="font-bold text-slate-700 block mb-1">Model Name *</label>
                  <Input
                    placeholder="e.g. iPhone 16 Pro Max, Galaxy S25 Ultra"
                    value={form.model}
                    onChange={(e) => setForm({ ...form, model: e.target.value })}
                    required
                  />
                </div>
              </div>

              {/* Tier & Pricing */}
              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="font-bold text-slate-700 block mb-1">Tier Category</label>
                  <select
                    value={form.category}
                    onChange={(e) => setForm({ ...form, category: e.target.value })}
                    className="w-full h-10 border border-slate-300 rounded-md px-3 text-xs bg-white focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  >
                    <option value="Flagship">Flagship</option>
                    <option value="Mid-Range">Mid-Range</option>
                    <option value="Budget">Budget</option>
                  </select>
                </div>
                <div>
                  <label className="font-bold text-slate-700 block mb-1">Daily Rent (₹/day) *</label>
                  <Input
                    type="number"
                    min="10"
                    placeholder="100"
                    value={form.basePricePerDay}
                    onChange={(e) => {
                      const daily = Number(e.target.value);
                      setForm({
                        ...form,
                        basePricePerDay: daily,
                        baseMonthlyRent: daily * 30,
                        securityDeposit: daily * 60,
                      });
                    }}
                    required
                  />
                </div>
                <div>
                  <label className="font-bold text-slate-700 block mb-1">Monthly Rent (₹/mo)</label>
                  <Input
                    type="number"
                    min="300"
                    value={form.baseMonthlyRent}
                    onChange={(e) => setForm({ ...form, baseMonthlyRent: Number(e.target.value) })}
                    required
                  />
                </div>
              </div>

              {/* Hosted Image Selector */}
              <div className="bg-slate-50 p-3.5 rounded-xl border border-slate-200 space-y-2">
                <label className="font-bold text-slate-800 flex items-center justify-between">
                  <span className="flex items-center gap-1.5">
                    <ImageIcon className="w-4 h-4 text-emerald-600" /> Server-Hosted Device Image URL
                  </span>
                  <span className="text-[10px] text-slate-500 font-normal">
                    Select from 87 backend images or provide custom path
                  </span>
                </label>

                <div className="flex gap-3 items-center">
                  <div className="w-14 h-14 bg-white rounded-xl border border-slate-200 shrink-0 flex items-center justify-center overflow-hidden shadow-sm">
                    <img
                      src={resolveUrl(form.imageUrl) || ''}
                      alt="Preview"
                      className="w-full h-full object-cover"
                      onError={(e) => {
                        (e.target as HTMLImageElement).src = 'data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="%2394a3b8" stroke-width="2"><rect width="14" height="20" x="5" y="2" rx="2" ry="2"/><path d="M12 18h.01"/></svg>';
                      }}
                    />
                  </div>
                  <div className="flex-1 space-y-1.5">
                    <select
                      value={form.imageUrl}
                      onChange={(e) => setForm({ ...form, imageUrl: e.target.value })}
                      className="w-full h-9 border border-slate-300 rounded-md px-2 text-xs bg-white font-mono"
                    >
                      {hostedImages.map((img) => (
                        <option key={img.fileName} value={img.url}>
                          {img.label} ({img.url})
                        </option>
                      ))}
                    </select>
                    <Input
                      placeholder="Custom URL or relative path: /images/phones/..."
                      value={form.imageUrl}
                      onChange={(e) => setForm({ ...form, imageUrl: e.target.value })}
                      className="h-8 text-xs font-mono"
                    />
                  </div>
                </div>
              </div>

              {/* 1. RAM Variants Selector */}
              <div className="border border-slate-200 rounded-xl p-3.5 space-y-2">
                <label className="font-bold text-slate-800 flex items-center gap-1.5">
                  <Cpu className="w-4 h-4 text-blue-600" />
                  1. RAM Variants (Asked to User on App) *
                </label>
                <div className="flex flex-wrap gap-1.5">
                  {COMMON_RAM_PRESETS.map((ram) => {
                    const isSelected = form.ramOptions.includes(ram);
                    return (
                      <button
                        type="button"
                        key={ram}
                        onClick={() => toggleRamOption(ram)}
                        className={`px-2.5 py-1 rounded-lg text-xs font-semibold border transition-all ${
                          isSelected
                            ? 'bg-blue-600 text-white border-blue-600 shadow-sm'
                            : 'bg-white text-slate-700 border-slate-300 hover:bg-slate-50'
                        }`}
                      >
                        {isSelected ? `✓ ${ram}` : `+ ${ram}`}
                      </button>
                    );
                  })}
                </div>
                <div className="flex gap-2 pt-1">
                  <Input
                    placeholder="Custom RAM (e.g. 18 GB)"
                    value={customRamInput}
                    onChange={(e) => setCustomRamInput(e.target.value)}
                    className="h-8 text-xs max-w-xs"
                  />
                  <Button type="button" size="sm" variant="outline" onClick={addCustomRam} className="h-8">
                    Add
                  </Button>
                </div>
              </div>

              {/* 2. ROM / Storage Variants Selector */}
              <div className="border border-slate-200 rounded-xl p-3.5 space-y-2">
                <label className="font-bold text-slate-800 flex items-center gap-1.5">
                  <HardDrive className="w-4 h-4 text-purple-600" />
                  2. Storage / ROM Variants (Asked to User on App) *
                </label>
                <div className="flex flex-wrap gap-1.5">
                  {COMMON_STORAGE_PRESETS.map((st) => {
                    const isSelected = form.storageOptions.includes(st);
                    return (
                      <button
                        type="button"
                        key={st}
                        onClick={() => toggleStorageOption(st)}
                        className={`px-2.5 py-1 rounded-lg text-xs font-semibold border transition-all ${
                          isSelected
                            ? 'bg-purple-600 text-white border-purple-600 shadow-sm'
                            : 'bg-white text-slate-700 border-slate-300 hover:bg-slate-50'
                        }`}
                      >
                        {isSelected ? `✓ ${st}` : `+ ${st}`}
                      </button>
                    );
                  })}
                </div>
                <div className="flex gap-2 pt-1">
                  <Input
                    placeholder="Custom Storage (e.g. 256 GB)"
                    value={customStorageInput}
                    onChange={(e) => setCustomStorageInput(e.target.value)}
                    className="h-8 text-xs max-w-xs"
                  />
                  <Button type="button" size="sm" variant="outline" onClick={addCustomStorage} className="h-8">
                    Add
                  </Button>
                </div>
              </div>

              {/* 3. Color Variants Selector */}
              <div className="border border-slate-200 rounded-xl p-3.5 space-y-2">
                <label className="font-bold text-slate-800 flex items-center gap-1.5">
                  <Palette className="w-4 h-4 text-emerald-600" />
                  3. Color Options (Asked to User on App) *
                </label>
                {/* Active Color Chips */}
                <div className="flex flex-wrap gap-1.5 min-h-[30px] p-2 bg-slate-50 rounded-lg border border-slate-200">
                  {form.colorOptions.map((c) => (
                    <span
                      key={c}
                      className="inline-flex items-center gap-1 bg-white text-slate-800 text-xs px-2 py-1 rounded-md border shadow-2xs font-medium"
                    >
                      {c}
                      <button
                        type="button"
                        onClick={() => removeColorOption(c)}
                        className="text-slate-400 hover:text-red-600 font-bold ml-0.5"
                      >
                        ×
                      </button>
                    </span>
                  ))}
                </div>
                {/* Color presets & Custom */}
                <div className="space-y-1.5 pt-1">
                  <div className="text-[10px] text-slate-500 font-medium">Quick Add Presets:</div>
                  <div className="flex flex-wrap gap-1">
                    {COMMON_COLOR_PRESETS.map((cp) => (
                      <button
                        type="button"
                        key={cp}
                        onClick={() => addColorOption(cp)}
                        className="text-[10px] px-2 py-0.5 rounded bg-slate-100 text-slate-700 hover:bg-emerald-50 hover:text-emerald-700 border"
                      >
                        + {cp}
                      </button>
                    ))}
                  </div>
                  <div className="flex gap-2 pt-1">
                    <Input
                      placeholder="Add another color (e.g. Amber Yellow)"
                      value={customColorInput}
                      onChange={(e) => setCustomColorInput(e.target.value)}
                      className="h-8 text-xs"
                    />
                    <Button type="button" size="sm" variant="outline" onClick={() => addColorOption('')} className="h-8">
                      Add Color
                    </Button>
                  </div>
                </div>
              </div>

              {/* Hardware & Description */}
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="font-bold text-slate-700 block mb-1">Battery (mAh)</label>
                  <Input
                    placeholder="4500 mAh"
                    value={form.battery}
                    onChange={(e) => setForm({ ...form, battery: e.target.value })}
                  />
                </div>
                <div>
                  <label className="font-bold text-slate-700 block mb-1">Display</label>
                  <Input
                    placeholder='6.7" OLED 120Hz'
                    value={form.display}
                    onChange={(e) => setForm({ ...form, display: e.target.value })}
                  />
                </div>
              </div>

              <div>
                <label className="font-bold text-slate-700 block mb-1">Marketing &amp; Condition Description</label>
                <textarea
                  rows={2}
                  placeholder="Key features, chipset, cameras, build..."
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                  className="w-full border border-slate-300 rounded-md p-2 text-xs focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                />
              </div>

              {/* Active Toggle */}
              <div className="flex items-center gap-2 pt-1 bg-emerald-50/70 p-3 rounded-lg border border-emerald-100">
                <input
                  type="checkbox"
                  id="isActive"
                  checked={form.isActive}
                  onChange={(e) => setForm({ ...form, isActive: e.target.checked })}
                  className="rounded text-emerald-600 focus:ring-emerald-500 h-4 w-4"
                />
                <label htmlFor="isActive" className="text-xs font-semibold text-slate-800">
                  Published &amp; Live for Lender Device Registration &amp; Customer Search
                </label>
              </div>

              {/* Form Footer */}
              <div className="border-t pt-4 flex items-center justify-between">
                <div>
                  {editingId && (
                    <Button
                      type="button"
                      variant="destructive"
                      size="sm"
                      onClick={() => {
                        const m = phones.find((x) => x.id === editingId);
                        setIsModalOpen(false);
                        if (m) handleDelete(m.id, `${m.brand} ${m.model}`);
                      }}
                    >
                      Delete
                    </Button>
                  )}
                </div>
                <div className="flex gap-2">
                  <Button type="button" variant="outline" size="sm" onClick={() => setIsModalOpen(false)}>
                    Cancel
                  </Button>
                  <Button type="submit" size="sm" disabled={submitting} className="bg-emerald-600 hover:bg-emerald-700 font-bold">
                    {submitting ? 'Saving...' : editingId ? 'Update Smartphone' : 'Publish Smartphone'}
                  </Button>
                </div>
              </div>
            </form>
          </div>
        </div>
      )}

      <Modal
        open={Boolean(deleteTarget)}
        onClose={() => !deleting && setDeleteTarget(null)}
        title="Delete Smartphone Model"
        description={`Remove "${deleteTarget?.name || ''}" from the catalog? Customer rental search and phone listing will no longer display it.`}
        variant="warning"
        size="sm"
        footer={(
          <div className="flex items-center justify-end gap-2">
            <Button variant="outline" size="sm" disabled={deleting} onClick={() => setDeleteTarget(null)}>
              Cancel
            </Button>
            <Button variant="destructive" size="sm" disabled={deleting} onClick={confirmDelete}>
              {deleting ? 'Deleting...' : 'Delete Model'}
            </Button>
          </div>
        )}
      >
        <p className="text-xs text-slate-600">
          Existing active contracts using this model are unaffected, but no new listings can select it.
        </p>
      </Modal>
    </div>
  );
}