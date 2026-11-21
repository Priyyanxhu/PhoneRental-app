import { useEffect, useMemo, useState } from 'react';
import {
  Plus, Edit2, Trash2, HelpCircle, CheckCircle2,
  XCircle, Search, RefreshCw, ChevronDown, ChevronUp,
  Tag, Layers, Sparkles, AlertCircle
} from 'lucide-react';
import { api } from '@/lib/api';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/basic';
import { useToast } from '@/components/ui/Toast';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';

export interface FaqItem {
  id: string;
  question: string;
  answer: string;
  category: string;
  sort_order: number;
  is_active: boolean;
  created_at?: string;
  updated_at?: string;
}

export interface FaqStats {
  total: number;
  active: number;
  inactive: number;
  categories: number;
}

const CATEGORIES = [
  'Renting',
  'Payments',
  'Damages',
  'Lending',
  'Delivery',
  'Verification',
  'General',
];

const CATEGORY_COLORS: Record<string, { bg: string; text: string; border: string }> = {
  Renting: { bg: 'bg-blue-50', text: 'text-blue-700', border: 'border-blue-200' },
  Payments: { bg: 'bg-emerald-50', text: 'text-emerald-700', border: 'border-emerald-200' },
  Damages: { bg: 'bg-rose-50', text: 'text-rose-700', border: 'border-rose-200' },
  Lending: { bg: 'bg-purple-50', text: 'text-purple-700', border: 'border-purple-200' },
  Delivery: { bg: 'bg-amber-50', text: 'text-amber-700', border: 'border-amber-200' },
  Verification: { bg: 'bg-cyan-50', text: 'text-cyan-700', border: 'border-cyan-200' },
  General: { bg: 'bg-slate-50', text: 'text-slate-700', border: 'border-slate-200' },
};

export function FaqsPage() {
  const toast = useToast();
  const [faqs, setFaqs] = useState<FaqItem[]>([]);
  const [stats, setStats] = useState<FaqStats | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  // Filters
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCategory, setSelectedCategory] = useState<string>('All');
  const [statusFilter, setStatusFilter] = useState<'All' | 'Active' | 'Draft'>('All');

  // Expanded accordion state for preview
  const [expandedIds, setExpandedIds] = useState<Set<string>>(new Set());

  // Modal State
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingFaq, setEditingFaq] = useState<FaqItem | null>(null);
  const [saving, setSaving] = useState(false);

  // Form State
  const [formQuestion, setFormQuestion] = useState('');
  const [formAnswer, setFormAnswer] = useState('');
  const [formCategory, setFormCategory] = useState('Renting');
  const [formSortOrder, setFormSortOrder] = useState('10');
  const [formIsActive, setFormIsActive] = useState(true);

  // Delete Confirmation State
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [deleting, setDeleting] = useState(false);

  async function loadData(silent = false) {
    if (silent) setRefreshing(true);
    else setLoading(true);

    try {
      const res = await api.get('/api/v1/admin/faqs');
      const list = res.data.faqs || [];
      setFaqs(list);
      setStats(res.data.stats || {
        total: list.length,
        active: list.filter((f: FaqItem) => f.is_active).length,
        inactive: list.filter((f: FaqItem) => !f.is_active).length,
        categories: Array.from(new Set(list.map((f: FaqItem) => f.category))).length,
      });
    } catch (err: any) {
      toast.error('Failed to load FAQs', err?.response?.data?.error || 'Could not fetch knowledge base.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }

  useEffect(() => {
    loadData();

    const unsubPages = onSyncEvent(SYNC_EVENTS.pagesUpdated, () => {
      loadData(true);
    });

    return () => {
      if (unsubPages) unsubPages();
    };
  }, [loadData]);

  function toggleExpand(id: string) {
    setExpandedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  function openCreateModal(defaultCategory?: string) {
    setEditingFaq(null);
    setFormQuestion('');
    setFormAnswer('');
    setFormCategory(defaultCategory && CATEGORIES.includes(defaultCategory) ? defaultCategory : 'Renting');
    setFormSortOrder(String(faqs.length + 1));
    setFormIsActive(true);
    setIsModalOpen(true);
  }

  function openEditModal(faq: FaqItem) {
    setEditingFaq(faq);
    setFormQuestion(faq.question);
    setFormAnswer(faq.answer);
    setFormCategory(faq.category || 'Renting');
    setFormSortOrder(String(faq.sort_order ?? 10));
    setFormIsActive(faq.is_active !== false);
    setIsModalOpen(true);
  }

  async function handleSaveFaq(e: React.FormEvent) {
    e.preventDefault();
    if (!formQuestion.trim()) {
      toast.warning('Question required', 'Please provide a clear question.');
      return;
    }
    if (!formAnswer.trim()) {
      toast.warning('Answer required', 'Please provide an answer for this question.');
      return;
    }

    setSaving(true);
    try {
      const payload = {
        question: formQuestion.trim(),
        answer: formAnswer.trim(),
        category: formCategory,
        sort_order: parseInt(formSortOrder, 10) || 10,
        is_active: formIsActive,
      };

      if (editingFaq) {
        const res = await api.put(`/api/v1/admin/faqs/${editingFaq.id}`, payload);
        setFaqs((prev) => prev.map((item) => (item.id === editingFaq.id ? { ...item, ...res.data } : item)));
        toast.success('FAQ Updated', 'The question and answer have been updated.');
      } else {
        const res = await api.post('/api/v1/admin/faqs', payload);
        setFaqs((prev) => [...prev, res.data]);
        toast.success('FAQ Published', 'New FAQ is now live in the customer knowledge base.');
      }

      setIsModalOpen(false);
      loadData(true);
    } catch (err: any) {
      toast.error('Save Failed', err?.response?.data?.error || 'Could not save FAQ.');
    } finally {
      setSaving(false);
    }
  }

  async function handleToggleStatus(faq: FaqItem) {
    try {
      const updatedStatus = !faq.is_active;
      const res = await api.put(`/api/v1/admin/faqs/${faq.id}`, { is_active: updatedStatus });
      setFaqs((prev) => prev.map((item) => (item.id === faq.id ? { ...item, ...res.data } : item)));
      toast.success(
        updatedStatus ? 'FAQ Activated' : 'FAQ Deactivated',
        `Question is now ${updatedStatus ? 'visible to app users' : 'hidden as draft'}.`
      );
      loadData(true);
    } catch (err: any) {
      toast.error('Update Failed', err?.response?.data?.error || 'Could not toggle FAQ status.');
    }
  }

  async function handleDeleteFaq() {
    if (!deletingId) return;
    setDeleting(true);
    try {
      await api.delete(`/api/v1/admin/faqs/${deletingId}`);
      setFaqs((prev) => prev.filter((item) => item.id !== deletingId));
      toast.success('FAQ Deleted', 'The question has been removed from the platform.');
      setDeletingId(null);
      loadData(true);
    } catch (err: any) {
      toast.error('Delete Failed', err?.response?.data?.error || 'Could not delete FAQ.');
    } finally {
      setDeleting(false);
    }
  }

  const filteredFaqs = useMemo(() => {
    const q = searchQuery.toLowerCase().trim();
    return faqs.filter((faq) => {
      if (selectedCategory !== 'All' && faq.category !== selectedCategory) return false;
      if (statusFilter === 'Active' && !faq.is_active) return false;
      if (statusFilter === 'Draft' && faq.is_active) return false;
      if (!q) return true;
      return (
        faq.question.toLowerCase().includes(q) ||
        faq.answer.toLowerCase().includes(q) ||
        faq.category.toLowerCase().includes(q)
      );
    });
  }, [faqs, searchQuery, selectedCategory, statusFilter]);

  return (
    <div className="space-y-6">
      {/* Page Header */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-bold tracking-tight text-slate-900">FAQ & Knowledge Base Manager</h1>
            <Badge variant="success">Live in App</Badge>
          </div>
          <p className="text-sm text-slate-500 mt-1">
            Create, update and organize instant self-service answers for customers across Android App & Web.
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <Button
            variant="outline"
            size="sm"
            onClick={() => loadData(true)}
            disabled={refreshing}
            className="flex items-center gap-1.5 text-xs text-slate-600"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${refreshing ? 'animate-spin' : ''}`} />
            Refresh
          </Button>

          <Button
            size="sm"
            onClick={() => openCreateModal()}
            className="flex items-center gap-2 bg-blue-600 hover:bg-blue-700 text-white shadow-sm"
          >
            <Plus className="w-4 h-4" />
            Add New FAQ
          </Button>
        </div>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <Card className="border-slate-200/80 shadow-sm">
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Total Questions</div>
              <div className="text-2xl font-bold text-slate-900 mt-0.5">{stats?.total ?? faqs.length}</div>
            </div>
            <div className="p-2.5 bg-blue-50 text-blue-600 rounded-xl">
              <HelpCircle className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card className="border-slate-200/80 shadow-sm">
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Active (In App)</div>
              <div className="text-2xl font-bold text-emerald-600 mt-0.5">{stats?.active ?? faqs.filter(f => f.is_active).length}</div>
            </div>
            <div className="p-2.5 bg-emerald-50 text-emerald-600 rounded-xl">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card className="border-slate-200/80 shadow-sm">
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Drafts / Inactive</div>
              <div className="text-2xl font-bold text-slate-600 mt-0.5">{stats?.inactive ?? faqs.filter(f => !f.is_active).length}</div>
            </div>
            <div className="p-2.5 bg-slate-100 text-slate-500 rounded-xl">
              <XCircle className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card className="border-slate-200/80 shadow-sm">
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Topic Categories</div>
              <div className="text-2xl font-bold text-purple-600 mt-0.5">{stats?.categories ?? CATEGORIES.length}</div>
            </div>
            <div className="p-2.5 bg-purple-50 text-purple-600 rounded-xl">
              <Layers className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Filter and Search Bar */}
      <Card className="border-slate-200/80 shadow-sm">
        <div className="p-4 space-y-3">
          <div className="flex flex-col md:flex-row items-center gap-3">
            {/* Search Input */}
            <div className="relative flex-1 w-full">
              <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search FAQs by question, answer text, or keyword..."
                className="w-full pl-9 pr-4 py-2 text-sm bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500/20 focus:border-blue-500 transition-colors"
              />
            </div>

            {/* Status Filter */}
            <div className="flex items-center gap-1.5 bg-slate-100 p-1 rounded-lg border border-slate-200 w-full md:w-auto">
              {(['All', 'Active', 'Draft'] as const).map((status) => (
                <button
                  key={status}
                  onClick={() => setStatusFilter(status)}
                  className={`px-3 py-1.5 text-xs font-semibold rounded-md transition-all ${
                    statusFilter === status
                      ? 'bg-white text-slate-900 shadow-sm'
                      : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  {status}
                </button>
              ))}
            </div>
          </div>

          {/* Category Pills Filter */}
          <div className="flex items-center gap-1.5 overflow-x-auto pt-1 pb-0.5 text-xs">
            <span className="text-slate-400 font-medium mr-1 flex items-center gap-1">
              <Tag className="w-3.5 h-3.5" /> Category:
            </span>
            {['All', ...CATEGORIES].map((cat) => {
              const count = cat === 'All' ? faqs.length : faqs.filter((f) => f.category === cat).length;
              const isSelected = selectedCategory === cat;
              return (
                <button
                  key={cat}
                  onClick={() => setSelectedCategory(cat)}
                  className={`px-3 py-1.5 rounded-full text-xs font-medium whitespace-nowrap transition-all flex items-center gap-1.5 ${
                    isSelected
                      ? 'bg-blue-600 text-white shadow-sm'
                      : 'bg-slate-100 text-slate-600 hover:bg-slate-200/80'
                  }`}
                >
                  <span>{cat}</span>
                  <span className={`text-[10px] px-1.5 py-0.2 rounded-full font-bold ${
                    isSelected ? 'bg-blue-700 text-white' : 'bg-slate-200 text-slate-700'
                  }`}>
                    {count}
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      </Card>

      {/* FAQs List */}
      {loading ? (
        <Card className="p-12 text-center border-slate-200">
          <RefreshCw className="w-8 h-8 text-blue-500 animate-spin mx-auto mb-3" />
          <p className="text-sm text-slate-500 font-medium">Loading FAQs knowledge base...</p>
        </Card>
      ) : filteredFaqs.length === 0 ? (
        <Card className="p-12 text-center border-slate-200">
          <div className="w-12 h-12 bg-slate-100 rounded-full flex items-center justify-center mx-auto mb-3 text-slate-400">
            <HelpCircle className="w-6 h-6" />
          </div>
          <h3 className="text-base font-semibold text-slate-800">No FAQs match your search</h3>
          <p className="text-sm text-slate-500 mt-1 max-w-sm mx-auto">
            Try adjusting your search keywords or category filters, or click below to publish a new FAQ.
          </p>
          <Button
            size="sm"
            onClick={() => openCreateModal(selectedCategory !== 'All' ? selectedCategory : undefined)}
            className="mt-4 bg-blue-600 hover:bg-blue-700 text-white"
          >
            <Plus className="w-4 h-4 mr-1.5" />
            Add FAQ in this category
          </Button>
        </Card>
      ) : (
        <div className="space-y-3">
          {filteredFaqs.map((faq, index) => {
            const isExpanded = expandedIds.has(faq.id);
            const style = CATEGORY_COLORS[faq.category] || CATEGORY_COLORS.General;

            return (
              <Card
                key={faq.id}
                className={`border transition-all ${
                  faq.is_active ? 'border-slate-200/90 shadow-xs' : 'border-slate-200/60 bg-slate-50/50 opacity-80'
                }`}
              >
                <div className="p-4 sm:p-5">
                  <div className="flex items-start justify-between gap-4">
                    <div className="flex-1 cursor-pointer" onClick={() => toggleExpand(faq.id)}>
                      <div className="flex items-center gap-2 flex-wrap mb-2">
                        <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-full border ${style.bg} ${style.text} ${style.border}`}>
                          {faq.category}
                        </span>

                        <span className="text-[11px] text-slate-400 font-medium">
                          Order #{faq.sort_order ?? index + 1}
                        </span>

                        {faq.is_active ? (
                          <span className="inline-flex items-center gap-1 text-[11px] text-emerald-700 bg-emerald-50 px-2 py-0.5 rounded-full font-medium">
                            <span className="w-1.5 h-1.5 rounded-full bg-emerald-500" />
                            Live in App
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1 text-[11px] text-slate-500 bg-slate-100 px-2 py-0.5 rounded-full font-medium">
                            <span className="w-1.5 h-1.5 rounded-full bg-slate-400" />
                            Draft / Hidden
                          </span>
                        )}
                      </div>

                      <h3 className="text-base font-bold text-slate-900 leading-snug flex items-center justify-between">
                        <span>{faq.question}</span>
                      </h3>

                      {/* Collapsible Answer */}
                      <div className={`mt-2 text-sm text-slate-600 leading-relaxed ${isExpanded ? '' : 'line-clamp-2'}`}>
                        {faq.answer}
                      </div>

                      <div className="mt-2.5 flex items-center gap-1 text-xs text-blue-600 font-semibold hover:text-blue-700">
                        {isExpanded ? (
                          <>
                            <span>Show less</span>
                            <ChevronUp className="w-3.5 h-3.5" />
                          </>
                        ) : (
                          <>
                            <span>Read full answer</span>
                            <ChevronDown className="w-3.5 h-3.5" />
                          </>
                        )}
                      </div>
                    </div>

                    {/* Action Buttons */}
                    <div className="flex items-center gap-1.5 shrink-0 pt-1">
                      <button
                        onClick={() => handleToggleStatus(faq)}
                        title={faq.is_active ? 'Hide from app' : 'Publish to app'}
                        className={`p-2 rounded-lg text-xs font-semibold border transition-colors ${
                          faq.is_active
                            ? 'text-emerald-700 bg-emerald-50 border-emerald-200 hover:bg-emerald-100'
                            : 'text-slate-600 bg-slate-100 border-slate-200 hover:bg-slate-200'
                        }`}
                      >
                        {faq.is_active ? 'Active' : 'Draft'}
                      </button>

                      <button
                        onClick={() => openEditModal(faq)}
                        title="Edit Question & Answer"
                        className="p-2 rounded-lg text-slate-600 hover:text-blue-600 hover:bg-blue-50 border border-slate-200 transition-colors"
                      >
                        <Edit2 className="w-4 h-4" />
                      </button>

                      <button
                        onClick={() => setDeletingId(faq.id)}
                        title="Delete FAQ"
                        className="p-2 rounded-lg text-slate-400 hover:text-rose-600 hover:bg-rose-50 border border-slate-200 transition-colors"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                </div>
              </Card>
            );
          })}
        </div>
      )}

      {/* Add / Edit FAQ Modal */}
      {isModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/50 backdrop-blur-xs">
          <div className="bg-white rounded-2xl shadow-xl border border-slate-200 w-full max-w-xl max-h-[90vh] overflow-y-auto animate-in fade-in zoom-in-95 duration-150">
            <form onSubmit={handleSaveFaq}>
              <div className="p-6 border-b border-slate-100">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <div className="p-2 bg-blue-50 text-blue-600 rounded-xl">
                      <Sparkles className="w-5 h-5" />
                    </div>
                    <div>
                      <h2 className="text-lg font-bold text-slate-900">
                        {editingFaq ? 'Edit FAQ' : 'Add New FAQ'}
                      </h2>
                      <p className="text-xs text-slate-500">
                        {editingFaq
                          ? 'Update the question, answer explanation, or category.'
                          : 'Publish a new question and answer to the mobile app.'}
                      </p>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() => setIsModalOpen(false)}
                    className="text-slate-400 hover:text-slate-600 text-sm font-semibold p-1"
                  >
                    ✕
                  </button>
                </div>
              </div>

              <div className="p-6 space-y-4">
                {/* Category & Sort Order */}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                      Topic Category
                    </label>
                    <select
                      value={formCategory}
                      onChange={(e) => setFormCategory(e.target.value)}
                      className="w-full px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500/20 focus:border-blue-500 font-medium"
                    >
                      {CATEGORIES.map((c) => (
                        <option key={c} value={c}>
                          {c}
                        </option>
                      ))}
                    </select>
                  </div>

                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                      Display Priority Order
                    </label>
                    <input
                      type="number"
                      value={formSortOrder}
                      onChange={(e) => setFormSortOrder(e.target.value)}
                      placeholder="1, 2, 3..."
                      className="w-full px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500/20 focus:border-blue-500"
                    />
                    <p className="text-[11px] text-slate-400 mt-1">Lower numbers appear first.</p>
                  </div>
                </div>

                {/* Question */}
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                    Customer Question
                  </label>
                  <input
                    type="text"
                    value={formQuestion}
                    onChange={(e) => setFormQuestion(e.target.value)}
                    placeholder="e.g. Is the security deposit refundable?"
                    className="w-full px-3.5 py-2.5 text-sm bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500/20 focus:border-blue-500 font-medium"
                    required
                  />
                </div>

                {/* Answer */}
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                    Comprehensive Answer
                  </label>
                  <textarea
                    rows={5}
                    value={formAnswer}
                    onChange={(e) => setFormAnswer(e.target.value)}
                    placeholder="Provide a clear, detailed explanation that resolves the customer's query completely..."
                    className="w-full px-3.5 py-2.5 text-sm bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500/20 focus:border-blue-500 leading-relaxed"
                    required
                  />
                </div>

                {/* Live in App Switch */}
                <div className="flex items-center justify-between p-3.5 bg-slate-50 border border-slate-200 rounded-xl">
                  <div>
                    <div className="text-sm font-bold text-slate-900">Publish Immediately</div>
                    <div className="text-xs text-slate-500">Make this answer visible right away in the Android app & web.</div>
                  </div>
                  <label className="relative inline-flex items-center cursor-pointer">
                    <input
                      type="checkbox"
                      checked={formIsActive}
                      onChange={(e) => setFormIsActive(e.target.checked)}
                      className="sr-only peer"
                    />
                    <div className="w-11 h-6 bg-slate-200 peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-slate-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-blue-600"></div>
                  </label>
                </div>
              </div>

              <div className="p-6 border-t border-slate-100 flex items-center justify-end gap-3 bg-slate-50/50">
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => setIsModalOpen(false)}
                  disabled={saving}
                >
                  Cancel
                </Button>

                <Button
                  type="submit"
                  disabled={saving}
                  className="bg-blue-600 hover:bg-blue-700 text-white min-w-[120px]"
                >
                  {saving ? 'Saving...' : editingFaq ? 'Update FAQ' : 'Publish FAQ'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Delete Confirmation Modal */}
      {deletingId && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/50 backdrop-blur-xs">
          <div className="bg-white rounded-2xl shadow-xl border border-slate-200 w-full max-w-md p-6 animate-in fade-in zoom-in-95 duration-150">
            <div className="flex items-center gap-3 text-rose-600 mb-3">
              <div className="p-2.5 bg-rose-50 rounded-xl">
                <AlertCircle className="w-6 h-6" />
              </div>
              <div>
                <h3 className="text-base font-bold text-slate-900">Delete FAQ</h3>
                <p className="text-xs text-slate-500">This action cannot be undone.</p>
              </div>
            </div>

            <p className="text-sm text-slate-600 leading-relaxed mb-6">
              Are you sure you want to permanently remove this FAQ from the customer knowledge base?
            </p>

            <div className="flex items-center justify-end gap-3">
              <Button
                variant="outline"
                size="sm"
                onClick={() => setDeletingId(null)}
                disabled={deleting}
              >
                Cancel
              </Button>
              <Button
                size="sm"
                onClick={handleDeleteFaq}
                disabled={deleting}
                className="bg-rose-600 hover:bg-rose-700 text-white"
              >
                {deleting ? 'Deleting...' : 'Yes, Delete FAQ'}
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

