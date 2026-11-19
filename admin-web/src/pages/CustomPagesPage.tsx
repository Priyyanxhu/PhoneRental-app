import { useEffect, useState } from 'react';
import {
  Plus, Edit, Trash2, Eye, ArrowRight,
  CheckCircle2, XCircle, BookOpen
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { Card } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/basic';

export interface CustomPageItem {
  id: string;
  slug: string;
  title: string;
  subtitle?: string;
  hero_image_url?: string;
  content: string;
  cta_text?: string;
  cta_link?: string;
  is_published: boolean;
  created_at?: string;
  updated_at?: string;
}

function resolveUrl(url?: string | null) {
  if (!url) return '';
  if (/^https?:\/\//i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

function slugify(text: string) {
  return text
    .toLowerCase()
    .trim()
    .replace(/[^\w\s-]/g, '')
    .replace(/[\s_-]+/g, '-')
    .replace(/^-+|-+$/g, '');
}

export function CustomPagesPage() {
  const [pages, setPages] = useState<CustomPageItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);

  // Preview drawer / modal
  const [previewPage, setPreviewPage] = useState<CustomPageItem | null>(null);

  // Form State
  const [formData, setFormData] = useState<{
    title: string;
    slug: string;
    subtitle: string;
    hero_image_url: string;
    content: string;
    cta_text: string;
    cta_link: string;
    is_published: boolean;
  }>({
    title: '',
    slug: '',
    subtitle: '',
    hero_image_url: '/images/phones/phone_iphone16_promax.png',
    content: '',
    cta_text: 'Explore Flagship Phones',
    cta_link: 'selection',
    is_published: true,
  });

  const fetchPages = async () => {
    try {
      setLoading(true);
      setError('');
      const res = await api.get('/api/v1/admin/pages');
      setPages(res.data || []);
    } catch (err: any) {
      setError(err?.response?.data?.error || 'Failed to load dedicated pages');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchPages();
  }, []);

  const handleOpenAdd = () => {
    setEditingId(null);
    setFormData({
      title: 'Monsoon Special Rental Fest',
      slug: 'monsoon-sale',
      subtitle: 'Exclusive seasonal discounts on certified Grade A+ smartphones with zero deposit.',
      hero_image_url: '/images/phones/phone_iphone16_promax.png',
      content: `# Welcome to Monsoon Mega Rental Fest\n\nUpgrade to the latest flagship without buying! Experience Apple iPhone 16 Pro Max, Samsung Galaxy S25 Ultra, and OnePlus 13 with full peace of mind.\n\n### Exclusive Perks:\n- **Instant ₹500 Discount**: Applied on all 3+ month rentals with coupon code **MONSOON500**.\n- **Zero Hidden Charges**: Transparent monthly rental with no security deposit required for KYC-verified users.\n- **Free Doorstep Dispatch**: 24-hour delivery across Mumbai, Delhi, Bengaluru, and Pune.\n- **Complimentary PhoneRent Shield**: Up to ₹10,000 accidental damage coverage included on every order.\n\n### How It Works:\n1. Choose your favorite phone from the catalog.\n2. Complete quick 2-minute Aadhaar verification.\n3. Receive your phone sealed and sanitized at your doorstep.`,
      cta_text: 'Explore Flagship Phones',
      cta_link: 'selection',
      is_published: true,
    });
    setIsModalOpen(true);
  };

  const openLegalPreset = (
    slug: string,
    preset: { title: string; subtitle: string; content: string; cta_text: string; cta_link: string }
  ) => {
    const existing = pages.find((page) => page.slug === slug);
    if (existing) {
      handleOpenEdit(existing);
      return;
    }
    setEditingId(null);
    setFormData({
      title: preset.title,
      slug,
      subtitle: preset.subtitle,
      hero_image_url: '/images/phones/phone_iphone16_promax.png',
      content: preset.content,
      cta_text: preset.cta_text,
      cta_link: preset.cta_link,
      is_published: true,
    });
    setIsModalOpen(true);
  };

  const handleOpenTermsEdit = () => {
    openLegalPreset('terms', {
      title: 'Terms of Service',
      subtitle: 'PhoneRent 5-Month Lease Master Terms & Escrow Contract Rules (Indian IT Act 2000)',
      content: `# PhoneRent Terms of Service\n\n### 1. Eligibility & User Consent\nUsers must be 18 or older and submit accurate account and hardware information before renting or hosting smartphones.\n\n### 2. Mandatory 5-Month Lease Term\nBy listing or renting a smartphone, you agree to a mandatory minimum 5-month lock-in lease period under Section 10A of the Indian IT Act 2000 & Indian Contract Act 1872.\n\n### 3. Box & IMEI Hardware Audit\nListed phones must belong to the host and match their declared IMEI, serial number, and condition grade.\n\n### 4. Escrow & Rent Payout Guarantee\nApp Owner guarantees monthly lease rent payouts transferred to linked bank accounts on the 1st of every month. Deposits are held safely in escrow.`,
      cta_text: 'Accept & Continue',
      cta_link: 'profile',
    });
  };

  const handleOpenPrivacyEdit = () => {
    openLegalPreset('privacy', {
      title: 'Privacy Policy',
      subtitle: 'PhoneRent Data Protection & Security Policy (DPDP Act 2023)',
      content: `# PhoneRent Privacy Policy\n\n### 1. Information Collected\nWe collect your name, email, phone number, device IMEI and box verification photos, rental contract records, and payment status references.\n\n### 2. How Data Is Used\nData is used strictly to authenticate accounts, verify listed devices, execute escrow rental contracts, and send transactional alerts.\n\n### 3. Security & Encrypted Storage\nAll network traffic uses HTTPS encryption, passwords are stored with salted bcrypt hashes, and device backup extraction is disabled.\n\n### 4. Account Deletion\nYou can permanently delete your account inside Profile > Delete Account Permanently. Accounts with active contracts or held escrow must settle before deletion.`,
      cta_text: 'Got It',
      cta_link: 'profile',
    });
  };

  const handleOpenRentalContractsEdit = () => {
    openLegalPreset('rental-contracts', {
      title: 'Rental & Contract Agreement',
      subtitle: '5-Month Rental Agreement Terms with Escrow Protection and Lock-in Periods',
      content: `# PhoneRent Rental & Contract Agreement\n\n### 1. Minimum 5-Month Lease Term\nBy listing or renting a smartphone, you agree to a mandatory minimum 5-month lock-in lease period under Section 10A of the Indian IT Act 2000 & Indian Contract Act 1872.\n\n### 2. Lock-in Period Commitment\nThe lock-in begins on the device handover date. During lock-in, early termination incurs a penalty equal to 50% of remaining monthly payments. The penalty is automatically deducted from the escrow deposit upon contract termination.\n\n### 3. Escrow Protection\nMonthly rent and security deposit are held in escrow until verified handoff. Lender receives payments only after device is confirmed delivered and IMEI matches. Renters cannot terminate without lender consent during lock-in. Escrow release requires both parties to confirm device condition.\n\n### 4. Buyout Options\nAfter 3 months, renters may request early buyout at 1.5x monthly rent. Buyout payment must be made in full via UPI/bank transfer. Device is released to lender upon successful buyout verification. Buyout cancels remaining rental obligations.\n\n### 5. Return & Condition Requirements\nDevice must be returned in working condition (normal wear excepted). IMEI must match original listing. Original box and charger preferred but not mandatory. Damage beyond normal wear incurs additional penalties from escrow.\n\n### 6. Dispute Resolution\nCondition or payment disputes must be filed through the Escrow Support desk. Disputes must be raised before escrow release. Mediation is available 24/7 via toll-free helpline or WhatsApp.`,
      cta_text: 'I Understand & Agree',
      cta_link: 'profile',
    });
  };

  const handleOpenEdit = (page: CustomPageItem) => {
    setEditingId(page.id);
    setFormData({
      title: page.title,
      slug: page.slug,
      subtitle: page.subtitle || '',
      hero_image_url: page.hero_image_url || '/images/phones/phone_iphone16_promax.png',
      content: page.content || '',
      cta_text: page.cta_text || 'Explore Now',
      cta_link: page.cta_link || 'selection',
      is_published: page.is_published,
    });
    setIsModalOpen(true);
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Are you sure you want to delete this dedicated page? Banners linked to this page will need updating.')) return;
    try {
      await api.delete(`/api/v1/admin/pages/${id}`);
      fetchPages();
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Failed to delete page');
    }
  };

  const handleTogglePublished = async (page: CustomPageItem) => {
    try {
      await api.put(`/api/v1/admin/pages/${page.id}`, {
        is_published: !page.is_published
      });
      fetchPages();
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Failed to toggle published status');
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      if (editingId) {
        await api.put(`/api/v1/admin/pages/${editingId}`, formData);
      } else {
        await api.post('/api/v1/admin/pages', formData);
      }
      setIsModalOpen(false);
      fetchPages();
    } catch (err: any) {
      const status = err?.response?.status;
      if (status === 409 && !editingId) {
        try {
          const res = await api.get('/api/v1/admin/pages');
          const existing = (res.data || []).find((page: CustomPageItem) => page.slug === formData.slug);
          if (existing) {
            await api.put(`/api/v1/admin/pages/${existing.id}`, formData);
            setIsModalOpen(false);
            fetchPages();
            return;
          }
        } catch {
          // fall through to the alert below
        }
      }
      alert(err?.response?.data?.error || 'Failed to save page');
    }
  };

  return (
    <div className="space-y-8 p-6 max-w-7xl mx-auto">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-slate-200 pb-5">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-bold text-slate-900">Custom Dedicated Pages</h1>
            <Badge variant="outline" className="border-blue-500 text-blue-600 bg-blue-50 font-semibold">
              App Page Builder
            </Badge>
          </div>
          <p className="text-sm text-slate-500 mt-1">
            Build custom dedicated landing pages in the app (promotions, offers, escrow terms) that your home banners link directly into.
            Edits to Privacy Policy, Terms &amp; Conditions, and the 5-Month Contract Agreement appear in the Android app and on
            the hosted /privacy, /terms and /rental-contracts pages.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Button onClick={handleOpenTermsEdit} variant="outline" className="border-slate-300 text-slate-700 text-xs">
            📜 Edit Terms &amp; Conditions
          </Button>
          <Button onClick={handleOpenPrivacyEdit} variant="outline" className="border-slate-300 text-slate-700 text-xs">
            🔒 Edit Privacy Policy
          </Button>
          <Button onClick={handleOpenRentalContractsEdit} variant="outline" className="border-slate-300 text-slate-700 text-xs">
            📋 Edit 5-Month Contract Agreement
          </Button>
          <Button onClick={handleOpenAdd} className="bg-emerald-600 hover:bg-emerald-700 text-white shadow-sm text-xs">
            <Plus className="w-4 h-4 mr-1" />
            Create Dedicated Page
          </Button>
        </div>
      </div>

      {error && (
        <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-lg text-sm">
          {error}
        </div>
      )}

      {/* Pages Grid */}
      <div className="space-y-4">
        {loading ? (
          <div className="py-12 text-center text-slate-500 text-sm">
            Loading custom pages...
          </div>
        ) : pages.length === 0 ? (
          <Card className="p-12 text-center border-dashed border-2 border-slate-300">
            <BookOpen className="w-12 h-12 text-slate-400 mx-auto mb-3" />
            <h3 className="text-base font-semibold text-slate-700">No dedicated pages created yet</h3>
            <p className="text-sm text-slate-500 mt-1 max-w-sm mx-auto">
              Build your first dedicated page to link your home banners to seasonal promotions, policy guides, or partner programs.
            </p>
            <Button onClick={handleOpenAdd} className="mt-4 bg-emerald-600 text-white">
              <Plus className="w-4 h-4 mr-1" /> Create Dedicated Page
            </Button>
          </Card>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {pages.map((page) => (
              <Card
                key={page.id}
                className="overflow-hidden border border-slate-200 shadow-sm hover:shadow-md transition-all flex flex-col justify-between"
              >
                <div>
                  {/* Hero banner header */}
                  <div className="h-32 bg-gradient-to-r from-slate-900 via-slate-800 to-emerald-950 p-4 flex flex-col justify-between relative overflow-hidden">
                    {page.hero_image_url && (
                      <img
                        src={resolveUrl(page.hero_image_url)}
                        alt={page.title}
                        className="absolute right-0 bottom-0 h-28 object-contain opacity-40 pointer-events-none"
                      />
                    )}
                    <div className="flex items-center justify-between z-10">
                      <span className="text-[11px] font-mono font-bold bg-white/20 text-white px-2 py-0.5 rounded-full backdrop-blur-xs">
                        /{page.slug}
                      </span>
                      <button
                        onClick={() => handleTogglePublished(page)}
                        className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[11px] font-semibold backdrop-blur-xs ${
                          page.is_published ? 'bg-emerald-500/80 text-white' : 'bg-slate-700/80 text-slate-300'
                        }`}
                      >
                        {page.is_published ? <CheckCircle2 className="w-3 h-3" /> : <XCircle className="w-3 h-3" />}
                        {page.is_published ? 'Published' : 'Draft'}
                      </button>
                    </div>

                    <h3 className="text-base font-bold text-white z-10 leading-snug line-clamp-1">
                      {page.title}
                    </h3>
                  </div>

                  {/* Body Content Preview */}
                  <div className="p-4 space-y-2">
                    {page.subtitle && (
                      <p className="text-xs text-slate-600 line-clamp-2">
                        {page.subtitle}
                      </p>
                    )}
                    <div className="bg-slate-50 p-2.5 rounded-lg border border-slate-100 text-[11px] font-mono text-slate-500 line-clamp-3">
                      {page.content}
                    </div>
                  </div>
                </div>

                {/* Footer Actions */}
                <div className="p-4 border-t border-slate-100 bg-white flex items-center justify-between">
                  <button
                    onClick={() => setPreviewPage(page)}
                    className="text-xs font-semibold text-emerald-600 hover:text-emerald-700 inline-flex items-center gap-1"
                  >
                    <Eye className="w-3.5 h-3.5" /> Preview App View
                  </button>
                  <div className="flex items-center gap-2">
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => handleOpenEdit(page)}
                      className="text-slate-700 hover:bg-slate-50"
                    >
                      <Edit className="w-3.5 h-3.5" />
                    </Button>
                    <Button
                      variant="destructive"
                      size="sm"
                      onClick={() => handleDelete(page.id)}
                      className="bg-red-50 text-red-600 hover:bg-red-100 border border-red-200"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </Button>
                  </div>
                </div>
              </Card>
            ))}
          </div>
        )}
      </div>

      {/* Page Modal (Create / Edit) */}
      {isModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-2xl w-full shadow-2xl border border-slate-200 overflow-hidden my-8">
            <div className="flex items-center justify-between border-b border-slate-100 px-6 py-4 bg-slate-50">
              <h2 className="text-lg font-bold text-slate-900">
                {editingId ? 'Edit Dedicated Page' : 'Create New Dedicated Page'}
              </h2>
              <button
                onClick={() => setIsModalOpen(false)}
                className="text-slate-400 hover:text-slate-600 rounded-lg p-1"
              >
                ✕
              </button>
            </div>

            <form onSubmit={handleSubmit} className="p-6 space-y-4">
              {/* Title & Slug */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-bold text-slate-700 mb-1">
                    Page Title *
                  </label>
                  <input
                    type="text"
                    required
                    value={formData.title}
                    onChange={(e) => {
                      const newTitle = e.target.value;
                      setFormData({
                        ...formData,
                        title: newTitle,
                        slug: editingId ? formData.slug : slugify(newTitle)
                      });
                    }}
                    placeholder="e.g. Monsoon Mega Rental Fest"
                    className="w-full h-10 px-3 rounded-lg border border-slate-300 text-sm focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-700 mb-1">
                    URL Slug * (Used for Banner Linking)
                  </label>
                  <div className="flex items-center">
                    <span className="h-10 px-3 flex items-center bg-slate-100 border border-r-0 border-slate-300 rounded-l-lg text-xs font-mono text-slate-500">
                      /page/
                    </span>
                    <input
                      type="text"
                      required
                      value={formData.slug}
                      onChange={(e) => setFormData({ ...formData, slug: slugify(e.target.value) })}
                      placeholder="monsoon-sale"
                      className="w-full h-10 px-3 rounded-r-lg border border-slate-300 text-sm font-mono focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                    />
                  </div>
                </div>
              </div>

              {/* Subtitle */}
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">
                  Tagline / Subtitle
                </label>
                <input
                  type="text"
                  value={formData.subtitle}
                  onChange={(e) => setFormData({ ...formData, subtitle: e.target.value })}
                  placeholder="e.g. Save ₹500/mo on certified Grade A+ smartphones with zero deposit."
                  className="w-full h-10 px-3 rounded-lg border border-slate-300 text-sm focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                />
              </div>

              {/* Hero Image URL */}
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">
                  Hero Image Path / URL
                </label>
                <input
                  type="text"
                  value={formData.hero_image_url}
                  onChange={(e) => setFormData({ ...formData, hero_image_url: e.target.value })}
                  placeholder="/images/phones/phone_iphone16_promax.png"
                  className="w-full h-10 px-3 rounded-lg border border-slate-300 text-sm font-mono focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                />
              </div>

              {/* Page Content Body (Markdown / Sections) */}
              <div>
                <div className="flex items-center justify-between mb-1">
                  <label className="block text-xs font-bold text-slate-700">
                    Content Body (Markdown Supported) *
                  </label>
                  <span className="text-[11px] text-slate-400">Supports # Headings, - Bullet lists, **Bold**</span>
                </div>
                <textarea
                  required
                  rows={8}
                  value={formData.content}
                  onChange={(e) => setFormData({ ...formData, content: e.target.value })}
                  placeholder="# Welcome to Monsoon Mega Rental Fest&#10;&#10;Upgrade to the latest flagship without buying!...&#10;&#10;### Exclusive Perks:&#10;- Instant ₹500 Discount with coupon MONSOON500&#10;- Zero Security Deposit for verified users"
                  className="w-full p-3 rounded-lg border border-slate-300 text-sm font-mono leading-relaxed focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                />
              </div>

              {/* CTA Button Label & Link */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 p-4 bg-slate-50 rounded-xl border border-slate-200">
                <div>
                  <label className="block text-xs font-bold text-slate-700 mb-1">
                    Bottom Action Button (CTA) Label
                  </label>
                  <input
                    type="text"
                    value={formData.cta_text}
                    onChange={(e) => setFormData({ ...formData, cta_text: e.target.value })}
                    placeholder="e.g. Explore Flagship Phones"
                    className="w-full h-10 px-3 rounded-lg border border-slate-300 text-sm focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-700 mb-1">
                    CTA Action Target
                  </label>
                  <input
                    type="text"
                    value={formData.cta_link}
                    onChange={(e) => setFormData({ ...formData, cta_link: e.target.value })}
                    placeholder="e.g. selection, catalog, support"
                    className="w-full h-10 px-3 rounded-lg border border-slate-300 text-sm focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>
              </div>

              {/* Published Toggle */}
              <div className="flex items-center pt-2">
                <label className="inline-flex items-center gap-2 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={formData.is_published}
                    onChange={(e) => setFormData({ ...formData, is_published: e.target.checked })}
                    className="w-4 h-4 rounded text-emerald-600 focus:ring-emerald-500"
                  />
                  <span className="text-xs font-bold text-slate-800">Publish Immediately (Visible in Mobile App)</span>
                </label>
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
                  {editingId ? 'Save Changes' : 'Create Dedicated Page'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Live Phone Screen Preview Modal */}
      {previewPage && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm">
          <div className="bg-white rounded-3xl max-w-sm w-full shadow-2xl border-4 border-slate-800 overflow-hidden">
            {/* Phone Top Notch */}
            <div className="bg-slate-900 text-white px-5 py-3 flex items-center justify-between text-xs">
              <span className="font-semibold">09:41</span>
              <div className="w-16 h-4 bg-black rounded-full mx-auto" />
              <button
                onClick={() => setPreviewPage(null)}
                className="text-slate-400 hover:text-white"
              >
                ✕
              </button>
            </div>

            {/* Mobile App Bar */}
            <div className="bg-white border-b border-slate-100 px-4 py-3 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="text-slate-700 font-bold text-sm">← Back</span>
              </div>
              <span className="text-xs font-semibold text-slate-800 truncate max-w-[150px]">
                {previewPage.title}
              </span>
              <span />
            </div>

            {/* Scrollable Mobile View */}
            <div className="p-4 max-h-[500px] overflow-y-auto space-y-4 bg-slate-50 text-slate-900">
              {/* Hero Banner */}
              <div className="bg-gradient-to-br from-slate-900 to-slate-800 rounded-2xl p-4 text-white relative overflow-hidden">
                <span className="text-[10px] uppercase font-bold tracking-wider px-2 py-0.5 rounded-full bg-emerald-500/20 text-emerald-400 border border-emerald-500/30">
                  SPECIAL CAMPAIGN
                </span>
                <h2 className="text-lg font-bold mt-2 leading-tight">
                  {previewPage.title}
                </h2>
                {previewPage.subtitle && (
                  <p className="text-xs text-slate-300 mt-1">
                    {previewPage.subtitle}
                  </p>
                )}
              </div>

              {/* Formatted Markdown Content */}
              <div className="bg-white rounded-2xl p-4 border border-slate-200 text-xs text-slate-700 leading-relaxed whitespace-pre-line space-y-2">
                {previewPage.content}
              </div>

              {/* Bottom CTA Button */}
              {previewPage.cta_text && (
                <div className="sticky bottom-0 pt-2 bg-slate-50">
                  <button className="w-full py-3 px-4 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white font-bold text-sm shadow-md flex items-center justify-center gap-2">
                    {previewPage.cta_text}
                    <ArrowRight className="w-4 h-4" />
                  </button>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
