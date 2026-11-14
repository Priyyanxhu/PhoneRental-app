import { useEffect, useMemo, useState } from 'react';
import {
  Smartphone, Plus, Search, Edit, Trash2, CheckCircle2,
  Filter
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';

type PhoneModel = {
  id: string;
  brand: string;
  model: string;
  category: string;
  basePricePerDay: number | string;
  images: string[];
  isActive: boolean;
  description?: string | null;
  specs?: {
    ram?: string;
    storage?: string;
    battery?: string;
    display?: string;
  };
  createdAt?: string;
};

const inr = (n: number | string | null | undefined) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

function resolveUrl(url?: string | null) {
  if (!url) return null;
  if (/^https?:\/\//i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

export function CatalogPage() {
  const [phones, setPhones] = useState<PhoneModel[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [query, setQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('all');

  // Add / Edit Modal state
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState({
    brand: '',
    model: '',
    category: 'Flagship',
    basePricePerDay: 100,
    images: '',
    description: '',
    ram: '8GB',
    storage: '128GB / 256GB',
    battery: '4500 mAh',
    display: '6.5" OLED 120Hz',
    isActive: true,
  });
  const [submitting, setSubmitting] = useState(false);

  async function load() {
    setLoading(true);
    setError('');
    try {
      const r = await api.get('/api/v1/admin/phones');
      setPhones(Array.isArray(r.data) ? r.data : []);
    } catch (e: any) {
      setError(e?.response?.data?.error || e.message || 'Failed to load catalog');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return phones.filter((p) => {
      if (categoryFilter !== 'all' && p.category?.toLowerCase() !== categoryFilter.toLowerCase()) return false;
      if (!q) return true;
      return (
        p.brand?.toLowerCase().includes(q) ||
        p.model?.toLowerCase().includes(q) ||
        p.category?.toLowerCase().includes(q)
      );
    });
  }, [phones, query, categoryFilter]);

  const stats = useMemo(() => {
    const total = phones.length;
    const flagships = phones.filter((p) => p.category?.toLowerCase() === 'flagship').length;
    const midRange = phones.filter((p) => p.category?.toLowerCase() === 'mid-range').length;
    const active = phones.filter((p) => p.isActive).length;
    return { total, flagships, midRange, active };
  }, [phones]);

  async function handleDelete(id: string, modelName: string) {
    if (!window.confirm(`Are you sure you want to delete "${modelName}" from the catalog? This will remove it from customer rental search.`)) {
      return;
    }
    try {
      await api.delete(`/api/v1/admin/phones/${id}`);
      load();
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Failed to delete phone model');
    }
  }

  function openCreateModal() {
    setEditingId(null);
    setForm({
      brand: 'Apple',
      model: '',
      category: 'Flagship',
      basePricePerDay: 100,
      images: '',
      description: '',
      ram: '8GB',
      storage: '128GB / 256GB',
      battery: '4500 mAh',
      display: '6.5" OLED 120Hz',
      isActive: true,
    });
    setIsModalOpen(true);
  }

  function openEditModal(p: PhoneModel) {
    setEditingId(p.id);
    setForm({
      brand: p.brand || '',
      model: p.model || '',
      category: p.category || 'Flagship',
      basePricePerDay: Number(p.basePricePerDay || 0),
      images: Array.isArray(p.images) ? p.images.join(', ') : '',
      description: p.description || '',
      ram: p.specs?.ram || '8GB',
      storage: p.specs?.storage || '128GB / 256GB',
      battery: p.specs?.battery || '4500 mAh',
      display: p.specs?.display || '6.5" OLED 120Hz',
      isActive: Boolean(p.isActive),
    });
    setIsModalOpen(true);
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setSubmitting(true);
    const payload = {
      brand: form.brand,
      model: form.model,
      category: form.category,
      basePricePerDay: Number(form.basePricePerDay) || 0,
      images: form.images.split(',').map((s) => s.trim()).filter(Boolean),
      description: form.description || null,
      isActive: form.isActive,
      specs: {
        ram: form.ram,
        storage: form.storage,
        battery: form.battery,
        display: form.display,
      },
    };

    try {
      if (editingId) {
        await api.put(`/api/v1/admin/phones/${editingId}`, payload);
      } else {
        await api.post('/api/v1/admin/phones', payload);
      }
      setIsModalOpen(false);
      load();
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Failed to save model');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="space-y-6">
      {/* KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Master Catalog Models</div>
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
              <div className="text-xs text-slate-500 font-medium">Flagship Tier</div>
              <div className="text-2xl font-bold text-emerald-600 mt-0.5">{stats.flagships}</div>
            </div>
            <div className="p-2.5 bg-emerald-50 rounded-xl text-emerald-600">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Mid-Range Tier</div>
              <div className="text-2xl font-bold text-blue-600 mt-0.5">{stats.midRange}</div>
            </div>
            <div className="p-2.5 bg-blue-50 rounded-xl text-blue-600">
              <Smartphone className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Published / Active</div>
              <div className="text-2xl font-bold text-purple-600 mt-0.5">{stats.active}</div>
            </div>
            <div className="p-2.5 bg-purple-50 rounded-xl text-purple-600">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Action Bar & Search */}
      <Card>
        <CardContent className="p-4">
          <div className="flex flex-col sm:flex-row gap-3 items-center justify-between">
            <div className="flex flex-1 gap-3 items-center w-full">
              <div className="relative flex-1">
                <Search className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
                <Input
                  placeholder="Search catalog models by brand, model, specs..."
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  className="pl-9"
                />
              </div>
              <div className="flex items-center gap-2">
                <Filter className="w-4 h-4 text-slate-400" />
                <select
                  value={categoryFilter}
                  onChange={(e) => setCategoryFilter(e.target.value)}
                  className="h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
                >
                  <option value="all">All Categories</option>
                  <option value="Flagship">Flagship</option>
                  <option value="Mid-Range">Mid-Range</option>
                  <option value="Budget">Budget</option>
                </select>
              </div>
            </div>
            <Button onClick={openCreateModal} className="gap-2 shrink-0">
              <Plus className="w-4 h-4" /> Add Model
            </Button>
          </div>
        </CardContent>
      </Card>

      {/* Catalog Models Table */}
      <Card>
        <CardContent className="p-0">
          <div className="p-4 border-b flex items-center justify-between">
            <h2 className="font-semibold text-slate-900">Registered Phone Models ({filtered.length})</h2>
            {error && <span className="text-xs text-red-600">{error}</span>}
          </div>
          {loading ? (
            <div className="p-8 text-center text-slate-500 text-sm">Loading catalog...</div>
          ) : !filtered.length ? (
            <div className="p-8 text-center text-slate-500 text-sm">No phone models found matching search</div>
          ) : (
            <div className="overflow-x-auto">
              <Table>
                <thead>
                  <tr>
                    <Th>Model &amp; Brand</Th>
                    <Th>Tier Category</Th>
                    <Th>Daily Guidance Rate</Th>
                    <Th>Monthly Guidance Rate</Th>
                    <Th>Hardware Specifications</Th>
                    <Th>Status</Th>
                    <Th className="text-right">Actions</Th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.map((p) => {
                    const daily = Number(p.basePricePerDay || 0);
                    const monthly = daily * 30;
                    const img = p.images?.[0];
                    return (
                      <tr key={p.id} className="hover:bg-slate-50/70 transition-colors">
                        <Td>
                          <div className="flex items-center gap-3">
                            <div className="w-10 h-10 rounded-lg bg-slate-100 border overflow-hidden flex items-center justify-center shrink-0">
                              {img ? (
                                <img src={resolveUrl(img) || ''} alt={p.model} className="w-full h-full object-cover" />
                              ) : (
                                <Smartphone className="w-5 h-5 text-slate-400" />
                              )}
                            </div>
                            <div>
                              <div className="font-semibold text-slate-900">{p.brand} {p.model}</div>
                              <div className="text-xs text-slate-500 truncate max-w-xs">{p.description || 'Standard catalog entry'}</div>
                            </div>
                          </div>
                        </Td>
                        <Td>
                          <Badge
                            variant={p.category === 'Flagship' ? 'success' : p.category === 'Mid-Range' ? 'default' : 'outline'}
                          >
                            {p.category}
                          </Badge>
                        </Td>
                        <Td className="font-semibold text-slate-900">{inr(daily)}/day</Td>
                        <Td className="font-bold text-emerald-700">{inr(monthly)}/mo</Td>
                        <Td>
                          <div className="text-xs text-slate-600 space-y-0.5">
                            <div>{p.specs?.ram || '8GB RAM'} · {p.specs?.storage || '128GB'}</div>
                            <div className="text-slate-400 text-[11px]">{p.specs?.display || 'OLED Display'}</div>
                          </div>
                        </Td>
                        <Td>
                          <Badge variant={p.isActive ? 'success' : 'outline'}>
                            {p.isActive ? 'Active' : 'Inactive'}
                          </Badge>
                        </Td>
                        <Td className="text-right">
                          <div className="flex items-center justify-end gap-2">
                            <Button size="sm" variant="outline" onClick={() => openEditModal(p)} className="gap-1.5">
                              <Edit className="w-3.5 h-3.5" /> Edit
                            </Button>
                            <Button size="sm" variant="destructive" onClick={() => handleDelete(p.id, `${p.brand} ${p.model}`)} className="gap-1.5">
                              <Trash2 className="w-3.5 h-3.5" /> Delete
                            </Button>
                          </div>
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

      {/* Add / Edit Modal */}
      {isModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-xl w-full p-6 shadow-2xl space-y-6 my-8 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b pb-4">
              <h3 className="text-lg font-bold text-slate-900">
                {editingId ? 'Edit Smartphone Model' : 'Add New Smartphone Model'}
              </h3>
              <button onClick={() => setIsModalOpen(false)} className="p-1 rounded-lg text-slate-400 hover:text-slate-600">
                <Trash2 className="w-5 h-5 hidden" />
                <span className="text-xl font-bold">×</span>
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4 text-xs">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">Brand</label>
                  <Input
                    placeholder="E.g. Apple, Samsung, Google"
                    value={form.brand}
                    onChange={(e) => setForm({ ...form, brand: e.target.value })}
                    required
                  />
                </div>
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">Model Name</label>
                  <Input
                    placeholder="E.g. iPhone 16 Pro, Galaxy S25"
                    value={form.model}
                    onChange={(e) => setForm({ ...form, model: e.target.value })}
                    required
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">Tier Category</label>
                  <select
                    value={form.category}
                    onChange={(e) => setForm({ ...form, category: e.target.value })}
                    className="w-full h-10 border border-slate-300 rounded-md px-3 text-sm bg-white"
                  >
                    <option value="Flagship">Flagship</option>
                    <option value="Mid-Range">Mid-Range</option>
                    <option value="Budget">Budget</option>
                  </select>
                </div>
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">Base Daily Guidance Rate (₹)</label>
                  <Input
                    type="number"
                    min="10"
                    placeholder="100"
                    value={form.basePricePerDay}
                    onChange={(e) => setForm({ ...form, basePricePerDay: Number(e.target.value) })}
                    required
                  />
                </div>
              </div>

              <div>
                <label className="font-semibold text-slate-700 block mb-1">Product Description</label>
                <textarea
                  rows={2}
                  placeholder="Key features: chipset, cameras, materials..."
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                  className="w-full border border-slate-300 rounded-md p-2.5 text-xs focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">RAM</label>
                  <Input
                    placeholder="8GB / 12GB"
                    value={form.ram}
                    onChange={(e) => setForm({ ...form, ram: e.target.value })}
                  />
                </div>
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">Storage Options</label>
                  <Input
                    placeholder="128GB / 256GB / 512GB"
                    value={form.storage}
                    onChange={(e) => setForm({ ...form, storage: e.target.value })}
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">Battery</label>
                  <Input
                    placeholder="4500 mAh"
                    value={form.battery}
                    onChange={(e) => setForm({ ...form, battery: e.target.value })}
                  />
                </div>
                <div>
                  <label className="font-semibold text-slate-700 block mb-1">Display</label>
                  <Input
                    placeholder='6.7" AMOLED 120Hz'
                    value={form.display}
                    onChange={(e) => setForm({ ...form, display: e.target.value })}
                  />
                </div>
              </div>

              <div>
                <label className="font-semibold text-slate-700 block mb-1">Image URLs (comma separated)</label>
                <Input
                  placeholder="https://images.unsplash.com/..., https://..."
                  value={form.images}
                  onChange={(e) => setForm({ ...form, images: e.target.value })}
                />
              </div>

              <div className="flex items-center gap-2 pt-1">
                <input
                  type="checkbox"
                  id="isActive"
                  checked={form.isActive}
                  onChange={(e) => setForm({ ...form, isActive: e.target.checked })}
                  className="rounded text-emerald-600 focus:ring-emerald-500 h-4 w-4"
                />
                <label htmlFor="isActive" className="text-xs font-medium text-slate-700">
                  Published &amp; Active for Lender Selection
                </label>
              </div>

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
                      Delete Model
                    </Button>
                  )}
                </div>
                <div className="flex gap-2">
                  <Button type="button" variant="outline" size="sm" onClick={() => setIsModalOpen(false)}>
                    Cancel
                  </Button>
                  <Button type="submit" size="sm" disabled={submitting}>
                    {submitting ? 'Saving...' : editingId ? 'Update Model' : 'Create Model'}
                  </Button>
                </div>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
