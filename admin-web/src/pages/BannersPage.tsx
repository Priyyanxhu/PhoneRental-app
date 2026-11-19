import { useEffect, useState } from 'react';
import {
  Plus, Edit, Trash2, ArrowRight, Smartphone,
  CheckCircle2, XCircle, MoveRight, Sparkles, Layers,
  ChevronLeft, ChevronRight, Link2,
} from 'lucide-react';
import { api } from '@/lib/api';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/basic';

export interface BannerItem {
  id: string;
  title: string;
  subtitle: string;
  badge?: string;
  bg_color: 'navy' | 'white' | 'green';
  has_arrow: boolean;
  link_type: 'custom_page' | 'route' | 'none';
  link_target: string;
  is_active: boolean;
  sort_order: number;
  image_url: string;
  created_at?: string;
  updated_at?: string;
}

export interface CustomPageItem {
  id: string;
  slug: string;
  title: string;
  subtitle?: string;
  hero_image_url?: string;
  cta_text?: string;
  cta_link?: string;
  is_published: boolean;
}

const BG_COLOR_OPTIONS = [
  {
    key: 'navy',
    name: 'Royal Navy',
    hex: '#0F172A',
    textColor: 'text-white',
    subColor: 'text-slate-300',
    badgeBg: 'bg-emerald-500/25 text-emerald-300 border-emerald-500/40',
    arrowBg: 'bg-white/15 hover:bg-white/25 text-white',
    previewBorder: 'border-slate-800'
  },
  {
    key: 'white',
    name: 'Pure White',
    hex: '#FFFFFF',
    textColor: 'text-slate-900',
    subColor: 'text-slate-600',
    badgeBg: 'bg-slate-100 text-slate-800 border-slate-300',
    arrowBg: 'bg-slate-900 text-white hover:bg-slate-800',
    previewBorder: 'border-slate-200 shadow-sm'
  },
  {
    key: 'green',
    name: 'Escrow Green',
    hex: '#16A34A',
    textColor: 'text-white',
    subColor: 'text-emerald-100',
    badgeBg: 'bg-white/20 text-white border-white/30',
    arrowBg: 'bg-white/20 hover:bg-white/30 text-white',
    previewBorder: 'border-green-600'
  }
];

export function BannersPage() {
  const [banners, setBanners] = useState<BannerItem[]>([]);
  const [customPages, setCustomPages] = useState<CustomPageItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);

  // Form State
  const [formData, setFormData] = useState<{
    title: string;
    badge: string;
    bg_color: 'navy' | 'white' | 'green';
    image_url: string;
    has_arrow: boolean;
    link_type: 'custom_page' | 'route' | 'none';
    link_target: string;
    is_active: boolean;
    sort_order: number;
  }>({
    title: '',
    badge: '',
    bg_color: 'navy',
    image_url: '/images/phones/phone_iphone16_promax.png',
    has_arrow: true,
    link_type: 'custom_page',
    link_target: '',
    is_active: true,
    sort_order: 1,
  });

  const IMAGE_OPTIONS = [
    { label: 'iPhone 16 Pro Max', url: '/images/phones/phone_iphone16_promax.png' },
    { label: 'iPhone 15 Pro', url: '/images/phones/phone_iphone15pro.png' },
    { label: 'Samsung Galaxy S24 Ultra', url: '/images/phones/phone_galaxys24ultra.png' },
    { label: 'Samsung Galaxy S24+', url: '/images/phones/phone_galaxys24plus.png' },
    { label: 'Google Pixel 8', url: '/images/phones/phone_pixel8.png' },
    { label: 'OnePlus 12', url: '/images/phones/phone_oneplus12.png' },
  ];

  // Simulator / carousel preview state
  const [simIndex, setSimIndex] = useState(0);

  const fetchData = async () => {
    try {
      setLoading(true);
      setError('');
      const [bannersRes, pagesRes] = await Promise.all([
        api.get('/api/v1/admin/banners'),
        api.get('/api/v1/admin/pages').catch(() => ({ data: [] }))
      ]);
      setBanners(bannersRes.data || []);
      setCustomPages(pagesRes.data || []);
    } catch (err: any) {
      setError(err?.response?.data?.error || 'Failed to load banner settings');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, []);

  // Auto-scroll simulation in the preview header
  useEffect(() => {
    if (banners.length <= 1) return;
    const timer = setInterval(() => {
      setSimIndex((prev) => (prev + 1) % banners.length);
    }, 4500);
    return () => clearInterval(timer);
  }, [banners.length]);

  const handleOpenAdd = () => {
    setEditingId(null);
    setFormData({
      title: 'Monsoon Mega Rental Fest',
      badge: 'LIMITED OFFER',
      bg_color: 'navy',
      image_url: '/images/phones/phone_iphone16_promax.png',
      has_arrow: true,
      link_type: customPages.length > 0 ? 'custom_page' : 'route',
      link_target: customPages[0]?.slug || 'selection',
      is_active: true,
      sort_order: banners.length + 1,
    });
    setIsModalOpen(true);
  };

  const handleOpenEdit = (banner: BannerItem) => {
    setEditingId(banner.id);
    setFormData({
      title: banner.title,
      badge: banner.badge || '',
      bg_color: banner.bg_color,
      image_url: banner.image_url || IMAGE_OPTIONS[0].url,
      has_arrow: banner.has_arrow,
      link_type: banner.link_type,
      link_target: banner.link_target,
      is_active: banner.is_active,
      sort_order: banner.sort_order,
    });
    setIsModalOpen(true);
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Are you sure you want to delete this banner?')) return;
    try {
      await api.delete(`/api/v1/admin/banners/${id}`);
      fetchData();
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Failed to delete banner');
    }
  };

  const handleToggleActive = async (banner: BannerItem) => {
    try {
      await api.put(`/api/v1/admin/banners/${banner.id}`, {
        is_active: !banner.is_active
      });
      fetchData();
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Failed to toggle status');
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      if (editingId) {
        await api.put(`/api/v1/admin/banners/${editingId}`, formData);
      } else {
        await api.post('/api/v1/admin/banners', formData);
      }
      setIsModalOpen(false);
      fetchData();
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Failed to save banner');
    }
  };

  const selectedColorMeta = BG_COLOR_OPTIONS.find((c) => c.key === formData.bg_color) || BG_COLOR_OPTIONS[0];

  return (
    <div className="space-y-8 p-6 max-w-7xl mx-auto">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-slate-200 pb-5">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-bold text-slate-900">Home Page Banners</h1>
            <Badge variant="outline" className="border-emerald-500 text-emerald-600 bg-emerald-50 font-semibold">
              Mobile App Dynamic Carousel
            </Badge>
          </div>
          <p className="text-sm text-slate-500 mt-1">
            Create swipable, auto-scrolling promotional banners with customizable Navy, White, or Green backgrounds and custom page linking.
          </p>
        </div>
        <div className="flex items-center gap-3">
          <Button onClick={handleOpenAdd} className="bg-emerald-600 hover:bg-emerald-700 text-white shadow-sm">
            <Plus className="w-4 h-4" />
            Add New Banner
          </Button>
        </div>
      </div>

      {error && (
        <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-lg text-sm">
          {error}
        </div>
      )}

      {/* Live Interactive Mobile Carousel Simulator */}
      {banners.length > 0 && (
        <Card className="border-slate-200 overflow-hidden shadow-sm bg-gradient-to-br from-slate-50 to-slate-100">
          <CardHeader className="border-b border-slate-200 bg-white/70 py-4 flex flex-row items-center justify-between">
            <div>
              <CardTitle className="text-sm font-bold text-slate-800 flex items-center gap-2">
                <Sparkles className="w-4 h-4 text-emerald-600" />
                Live Mobile App Carousel Simulator
              </CardTitle>
              <p className="text-xs text-slate-500">
                Left-to-right swipable • Auto-scrolls every 4.5 seconds • Realtime app preview
              </p>
            </div>
            <div className="flex items-center gap-2">
              <button
                onClick={() => setSimIndex((prev) => (prev - 1 + banners.length) % banners.length)}
                className="p-1.5 rounded-lg border border-slate-200 hover:bg-slate-100 text-slate-600"
              >
                <ChevronLeft className="w-4 h-4" />
              </button>
              <span className="text-xs font-semibold text-slate-600">
                {simIndex + 1} / {banners.length}
              </span>
              <button
                onClick={() => setSimIndex((prev) => (prev + 1) % banners.length)}
                className="p-1.5 rounded-lg border border-slate-200 hover:bg-slate-100 text-slate-600"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          </CardHeader>
          <CardContent className="p-6 flex flex-col items-center">
            {/* Mock Phone Frame */}
            <div className="w-full max-w-md bg-white rounded-3xl p-4 shadow-xl border-4 border-slate-800">
              <div className="text-center pb-2 text-[11px] font-semibold text-slate-400">
                HOME SCREEN PREVIEW
              </div>
              {(() => {
                const b = banners[simIndex] || banners[0];
                const meta = BG_COLOR_OPTIONS.find((c) => c.key === b.bg_color) || BG_COLOR_OPTIONS[0];
                return (
                  <div
                    style={{ backgroundColor: meta.hex }}
                    className={`relative rounded-2xl p-5 border ${meta.previewBorder} transition-all duration-300 shadow-md min-h-[145px] flex flex-col justify-between overflow-hidden`}
                  >
                    {/* Background Glow / Texture */}
                    <div className="absolute -right-6 -bottom-6 w-32 h-32 rounded-full bg-white/5 pointer-events-none" />

                    <div>
                      {b.badge && (
                        <span className={`inline-block text-[10px] font-extrabold uppercase tracking-wider px-2 py-0.5 rounded-full border mb-2 ${meta.badgeBg}`}>
                          {b.badge}
                        </span>
                      )}
                      <h3 className={`text-base font-bold leading-tight ${meta.textColor}`}>
                        {b.title}
                      </h3>
                      <p className={`text-xs mt-1 font-normal line-clamp-2 ${meta.subColor}`}>
                        {b.subtitle}
                      </p>
                    </div>

                    <div className="flex items-center justify-between mt-3 pt-2">
                      <div className="text-[11px] font-semibold opacity-80 flex items-center gap-1.5">
                        <Link2 className="w-3.5 h-3.5" />
                        <span className="underline truncate max-w-[170px]">
                          {b.link_type === 'custom_page' ? `Page: /${b.link_target}` : `Route: ${b.link_target || 'catalog'}`}
                        </span>
                      </div>
                      {b.has_arrow && (
                        <div className={`w-8 h-8 rounded-full flex items-center justify-center transition-transform hover:scale-110 shadow-sm ${meta.arrowBg}`}>
                          <MoveRight className="w-4 h-4" />
                        </div>
                      )}
                    </div>
                  </div>
                );
              })()}

              {/* Dot Indicators */}
              <div className="flex justify-center gap-1.5 mt-3">
                {banners.map((_, idx) => (
                  <div
                    key={idx}
                    onClick={() => setSimIndex(idx)}
                    className={`h-1.5 rounded-full transition-all cursor-pointer ${
                      idx === simIndex ? 'w-6 bg-slate-800' : 'w-1.5 bg-slate-300'
                    }`}
                  />
                ))}
              </div>
            </div>
          </CardContent>
        </Card>
      )}

      {/* Banner Cards Grid */}
      <div>
        <div className="flex items-center justify-between mb-4">
          <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
            <Layers className="w-5 h-5 text-slate-700" />
            Configured Banners ({banners.length})
          </h2>
        </div>

        {loading ? (
          <div className="py-12 text-center text-slate-500 text-sm">
            Loading banners...
          </div>
        ) : banners.length === 0 ? (
          <Card className="p-12 text-center border-dashed border-2 border-slate-300">
            <Smartphone className="w-12 h-12 text-slate-400 mx-auto mb-3" />
            <h3 className="text-base font-semibold text-slate-700">No home banners created yet</h3>
            <p className="text-sm text-slate-500 mt-1 max-w-sm mx-auto">
              Create your first home page banner to feature monsoon offers, zero-deposit escrow perks, or custom dedicated promo pages.
            </p>
            <Button onClick={handleOpenAdd} className="mt-4 bg-emerald-600 text-white">
              <Plus className="w-4 h-4 mr-1" /> Create Banner
            </Button>
          </Card>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {banners.map((banner) => {
              const meta = BG_COLOR_OPTIONS.find((c) => c.key === banner.bg_color) || BG_COLOR_OPTIONS[0];
              return (
                <Card
                  key={banner.id}
                  className={`overflow-hidden border transition-all hover:shadow-md ${banner.is_active ? 'border-slate-300' : 'border-slate-200 opacity-60'}`}
                >
                  {/* Card Visual Top Banner */}
                  <div
                    style={{ backgroundColor: meta.hex }}
                    className={`p-5 min-h-[140px] flex flex-col justify-between relative border-b ${meta.previewBorder}`}
                  >
                    <div>
                      <div className="flex items-center justify-between mb-1.5">
                        {banner.badge ? (
                          <span className={`text-[10px] font-extrabold uppercase tracking-wider px-2 py-0.5 rounded-full border ${meta.badgeBg}`}>
                            {banner.badge}
                          </span>
                        ) : <span />}
                        <span className={`text-[11px] font-medium px-2 py-0.5 rounded-full ${meta.badgeBg}`}>
                          Color: {meta.name}
                        </span>
                      </div>
                      <h3 className={`text-base font-bold leading-tight ${meta.textColor}`}>
                        {banner.title}
                      </h3>
                      <p className={`text-xs mt-1 line-clamp-2 ${meta.subColor}`}>
                        {banner.subtitle}
                      </p>
                    </div>

                    <div className="flex items-center justify-between mt-3 pt-2">
                      <span className={`text-[11px] font-mono truncate max-w-[180px] ${meta.subColor}`}>
                        {banner.link_type === 'custom_page' ? `Page: /${banner.link_target}` : `Route: ${banner.link_target || 'catalog'}`}
                      </span>
                      {banner.has_arrow && (
                        <div className={`w-7 h-7 rounded-full flex items-center justify-center ${meta.arrowBg}`}>
                          <ArrowRight className="w-3.5 h-3.5" />
                        </div>
                      )}
                    </div>
                  </div>

                  {/* Card Details & Actions */}
                  <div className="p-4 bg-white flex flex-col justify-between gap-3">
                    <div className="flex items-center justify-between text-xs text-slate-500">
                      <span className="flex items-center gap-1 font-medium">
                        Order #{banner.sort_order}
                      </span>
                      <button
                        onClick={() => handleToggleActive(banner)}
                        className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-xs font-semibold ${
                          banner.is_active ? 'bg-emerald-100 text-emerald-800' : 'bg-slate-100 text-slate-600'
                        }`}
                      >
                        {banner.is_active ? <CheckCircle2 className="w-3.5 h-3.5" /> : <XCircle className="w-3.5 h-3.5" />}
                        {banner.is_active ? 'Active on App' : 'Disabled'}
                      </button>
                    </div>

                    <div className="flex items-center justify-end gap-2 border-t border-slate-100 pt-3">
                      <Button
                        variant="outline"
                        size="sm"
                        onClick={() => handleOpenEdit(banner)}
                        className="text-slate-700 hover:bg-slate-50"
                      >
                        <Edit className="w-3.5 h-3.5 mr-1" /> Edit
                      </Button>
                      <Button
                        variant="destructive"
                        size="sm"
                        onClick={() => handleDelete(banner.id)}
                        className="bg-red-50 text-red-600 hover:bg-red-100 border border-red-200"
                      >
                        <Trash2 className="w-3.5 h-3.5 mr-1" /> Delete
                      </Button>
                    </div>
                  </div>
                </Card>
              );
            })}
          </div>
        )}
      </div>

      {/* Create / Edit Banner Modal */}
      {isModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-xl w-full shadow-2xl border border-slate-200 overflow-hidden my-8">
            <div className="flex items-center justify-between border-b border-slate-100 px-6 py-4 bg-slate-50">
              <h2 className="text-lg font-bold text-slate-900">
                {editingId ? 'Edit Home Banner' : 'Create New Home Banner'}
              </h2>
              <button
                onClick={() => setIsModalOpen(false)}
                className="text-slate-400 hover:text-slate-600 rounded-lg p-1"
              >
                ✕
              </button>
            </div>

            <form onSubmit={handleSubmit} className="p-6 space-y-5">
              {/* Live Preview Inside Modal */}
              <div className="space-y-3">
                <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-2">
                  Live Banner Preview
                </label>
                <div
                  style={{ backgroundColor: selectedColorMeta.hex }}
                  className={`p-5 rounded-2xl border transition-all duration-300 min-h-[135px] flex flex-col justify-between ${selectedColorMeta.previewBorder}`}
                >
                  <div className="flex items-center gap-3">
                    {formData.image_url && (
                      <img
                        src={formData.image_url}
                        alt="Preview"
                        className="w-16 h-16 object-cover rounded-lg border border-white/20"
                      />
                    )}
                    <div className="flex-1">
                      {formData.badge && (
                        <span className={`inline-block text-[10px] font-extrabold uppercase tracking-wider px-2 py-0.5 rounded-full border mb-1 ${selectedColorMeta.badgeBg}`}>
                          {formData.badge}
                        </span>
                      )}
                      <h4 className={`text-base font-bold leading-tight ${selectedColorMeta.textColor}`}>
                        {formData.title || 'Your Banner Title Here'}
                      </h4>
                    </div>
                  </div>

                  <div className="flex items-center justify-between mt-2 pt-2 border-t border-white/10">
                    <span className={`text-[11px] font-mono truncate max-w-[180px] ${selectedColorMeta.subColor}`}>
                      {formData.link_type === 'custom_page'
                        ? `Page: /${formData.link_target || 'choose-page'}`
                        : `Route: ${formData.link_target || 'selection'}`}
                    </span>
                    {formData.has_arrow && (
                      <div className={`w-7 h-7 rounded-full flex items-center justify-center ${selectedColorMeta.arrowBg}`}>
                        <ArrowRight className="w-3.5 h-3.5" />
                      </div>
                    )}
                  </div>
                </div>
              </div>

              {/* Background Color Selector: Exactly Navy, White, Green */}
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1.5">
                  Banner Background Color (Required - 3 Options)
                </label>
                <div className="grid grid-cols-3 gap-3">
                  {BG_COLOR_OPTIONS.map((opt) => {
                    const isSelected = formData.bg_color === opt.key;
                    return (
                      <button
                        key={opt.key}
                        type="button"
                        onClick={() => setFormData({ ...formData, bg_color: opt.key as any })}
                        className={`flex items-center gap-2.5 p-3 rounded-xl border-2 transition-all text-left ${
                          isSelected
                            ? 'border-emerald-600 ring-2 ring-emerald-500/20 bg-emerald-50/20'
                            : 'border-slate-200 hover:border-slate-300 bg-white'
                        }`}
                      >
                        <span
                          style={{ backgroundColor: opt.hex }}
                          className={`w-6 h-6 rounded-lg border shadow-xs flex-shrink-0 ${
                            opt.key === 'white' ? 'border-slate-300' : 'border-transparent'
                          }`}
                        />
                        <div>
                          <div className="text-xs font-bold text-slate-900">{opt.name}</div>
                          <div className="text-[10px] text-slate-500 font-mono">{opt.key}</div>
                        </div>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Title & Badge */}
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div className="sm:col-span-2">
                  <label className="block text-xs font-bold text-slate-900 mb-1">
                    Banner Title *
                  </label>
                  <input
                    type="text"
                    required
                    value={formData.title}
                    onChange={(e) => setFormData({ ...formData, title: e.target.value })}
                    placeholder="e.g. Monsoon Mega Rental Fest"
                    className="w-full h-10 px-3 rounded-lg border border-slate-300 text-sm focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-900 mb-1">
                    Badge Tag (Optional)
                  </label>
                  <input
                    type="text"
                    value={formData.badge}
                    onChange={(e) => setFormData({ ...formData, badge: e.target.value })}
                    placeholder="e.g. LIMITED OFFER"
                    className="w-full h-10 px-3 rounded-lg border border-slate-300 text-sm focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>
              </div>

              {/* Device Image Selector */}
              <div>
                <label className="block text-xs font-bold text-slate-900 mb-2">
                  Device Image
                </label>
                <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                  {IMAGE_OPTIONS.map((opt) => (
                    <button
                      key={opt.url}
                      type="button"
                      onClick={() => setFormData({ ...formData, image_url: opt.url })}
                      className={`relative rounded-lg border-2 p-2 transition-all ${
                        formData.image_url === opt.url
                          ? 'border-emerald-500 bg-emerald-50'
                          : 'border-slate-200 hover:border-slate-300'
                      }`}
                    >
                      <img
                        src={opt.url}
                        alt={opt.label}
                        className="w-full h-20 object-cover rounded-md"
                      />
                      <span className="text-xs block mt-1 text-slate-600 text-center">{opt.label}</span>
                    </button>
                  ))}
                </div>
              </div>

              {/* Action Arrow & Navigation Link Options */}
              <div className="p-4 bg-slate-50 rounded-xl border border-slate-200 space-y-3">
                <div className="flex items-center justify-between">
                  <div>
                    <span className="text-xs font-bold text-slate-900 block">Show Action Arrow Button</span>
                    <span className="text-[11px] text-slate-500">User taps arrow to navigate to the target page</span>
                  </div>
                  <input
                    type="checkbox"
                    checked={formData.has_arrow}
                    onChange={(e) => setFormData({ ...formData, has_arrow: e.target.checked })}
                    className="w-4 h-4 rounded text-emerald-600 focus:ring-emerald-500"
                  />
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2 border-t border-slate-200">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 mb-1">
                      Link Type
                    </label>
                    <select
                      value={formData.link_type}
                      onChange={(e) => setFormData({ ...formData, link_type: e.target.value as any })}
                      className="w-full h-10 px-3 rounded-lg border border-slate-300 text-sm bg-white focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                    >
                      <option value="custom_page">Link to Custom Dedicated Page</option>
                      <option value="route">Link to App Route (Brand/Catalog)</option>
                      <option value="none">No Link</option>
                    </select>
                  </div>

                  <div>
                    <label className="block text-xs font-bold text-slate-700 mb-1">
                      {formData.link_type === 'custom_page' ? 'Select Dedicated Page *' : 'Target Route *'}
                    </label>
                    {formData.link_type === 'custom_page' ? (
                      customPages.length > 0 ? (
                        <select
                          value={formData.link_target}
                          onChange={(e) => setFormData({ ...formData, link_target: e.target.value })}
                          className="w-full h-10 px-3 rounded-lg border border-slate-300 text-sm bg-white focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                        >
                          {customPages.map((p) => (
                            <option key={p.slug} value={p.slug}>
                              {p.title} (/{p.slug})
                            </option>
                          ))}
                        </select>
                      ) : (
                        <div className="text-xs text-amber-700 bg-amber-50 p-2.5 rounded-lg border border-amber-200">
                          No custom pages created yet. Go to "Dedicated Pages" to build one, or enter slug manually.
                        </div>
                      )
                    ) : (
                      <input
                        type="text"
                        value={formData.link_target}
                        onChange={(e) => setFormData({ ...formData, link_target: e.target.value })}
                        placeholder="e.g. selection, brand/apple, catalog"
                        className="w-full h-10 px-3 rounded-lg border border-slate-300 text-sm focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                      />
                    )}
                  </div>
                </div>
              </div>

              {/* Sort Order & Active */}
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-bold text-slate-700 mb-1">
                    Display Order
                  </label>
                  <input
                    type="number"
                    min="1"
                    value={formData.sort_order}
                    onChange={(e) => setFormData({ ...formData, sort_order: parseInt(e.target.value) || 1 })}
                    className="w-full h-10 px-3 rounded-lg border border-slate-300 text-sm focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>
                <div className="flex items-center pt-5">
                  <label className="inline-flex items-center gap-2 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={formData.is_active}
                      onChange={(e) => setFormData({ ...formData, is_active: e.target.checked })}
                      className="w-4 h-4 rounded text-emerald-600 focus:ring-emerald-500"
                    />
                    <span className="text-xs font-bold text-slate-800">Active (Visible in App)</span>
                  </label>
                </div>
              </div>

              {/* Submit / Cancel */}
              <div className="flex items-center justify-end gap-3 pt-4 border-t border-slate-100">
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => setIsModalOpen(false)}
                >
                  Cancel
                </Button>
                <Button
                  type="submit"
                  className="bg-emerald-600 hover:bg-emerald-700 text-white"
                >
                  {editingId ? 'Save Changes' : 'Create Banner'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
