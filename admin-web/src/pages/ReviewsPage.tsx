import { useEffect, useMemo, useState } from 'react';
import { MessageSquare, RefreshCw, Star, Trash2, TrendingUp, Users } from 'lucide-react';
import { api } from '@/lib/api';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/basic';
import { SearchInput, Select } from '@/components/ui/Fields';
import { Modal } from '@/components/ui/Modal';
import { EmptyState, PageHeader, ProgressBar, StatCard, StatSkeleton, Skeleton, Tabs } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';

type Review = {
  id: string;
  contract_id: string;
  rater_id: string;
  ratee_id: string;
  rating: number;
  review?: string | null;
  category?: string;
  created_at: string;
  rater_name?: string;
  rater_email?: string;
  ratee_name?: string;
  ratee_email?: string;
  brand?: string;
  model?: string;
  imei?: string;
};

type Summary = {
  total: number;
  average: number;
  distribution: Record<string, number>;
};

const fmt = (value?: string | null) =>
  value ? new Date(value).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }) : '—';

function Stars({ value, size = 'sm' }: { value: number; size?: 'sm' | 'md' }) {
  const dimension = size === 'md' ? 'h-4 w-4' : 'h-3 w-3';
  return (
    <div className="flex items-center gap-0.5">
      {[1, 2, 3, 4, 5].map((star) => (
        <Star
          key={star}
          className={`${dimension} ${star <= Math.round(value) ? 'fill-amber-400 text-amber-400' : 'text-slate-300'}`}
        />
      ))}
    </div>
  );
}

export function ReviewsPage() {
  const toast = useToast();
  const [reviews, setReviews] = useState<Review[]>([]);
  const [summary, setSummary] = useState<Summary | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [tab, setTab] = useState<'all' | '5' | '4' | '3' | '2' | '1'>('all');
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('all');
  const [pendingDelete, setPendingDelete] = useState<Review | null>(null);
  const [deleting, setDeleting] = useState(false);

  async function load(silent = false) {
    if (silent) setRefreshing(true);
    else setLoading(true);
    try {
      const res = await api.get('/api/v1/admin/ratings');
      if (Array.isArray(res.data)) {
        setReviews(res.data);
        setSummary(null);
      } else {
        setReviews(Array.isArray(res.data?.ratings) ? res.data.ratings : []);
        setSummary(res.data?.summary || null);
      }
    } catch {
      setReviews([]);
      setSummary(null);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  const localSummary = useMemo<Summary>(() => {
    const distribution: Record<string, number> = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
    let total = 0;
    reviews.forEach((review) => {
      const value = Math.max(1, Math.min(5, Math.round(Number(review.rating || 0))));
      distribution[value] = (distribution[value] || 0) + 1;
      total += Number(review.rating || 0);
    });
    return {
      total: reviews.length,
      average: reviews.length ? Math.round((total / reviews.length) * 10) / 10 : 0,
      distribution,
    };
  }, [reviews]);

  const activeSummary = summary || localSummary;
  const positive = Number(activeSummary.distribution['4'] || 0) + Number(activeSummary.distribution['5'] || 0);
  const positiveRate = activeSummary.total ? Math.round((positive / activeSummary.total) * 100) : 0;

  const filtered = useMemo(() => {
    const term = query.trim().toLowerCase();
    return reviews.filter((review) => {
      if (tab !== 'all' && String(Math.round(Number(review.rating))) !== tab) return false;
      if (category !== 'all' && review.category !== category) return false;
      if (!term) return true;
      return [review.rater_name, review.ratee_name, review.review, review.brand, review.model, review.contract_id]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(term));
    });
  }, [reviews, tab, category, query]);

  async function confirmDelete() {
    if (!pendingDelete) return;
    setDeleting(true);
    try {
      await api.delete(`/api/v1/admin/ratings/${pendingDelete.id}`);
      setReviews((prev) => prev.filter((review) => review.id !== pendingDelete.id));
      toast.success('Review removed', 'The review has been deleted from the marketplace profiles.');
      setPendingDelete(null);
    } catch (error: any) {
      toast.error('Could not remove review', error?.response?.data?.error || 'Please try again.');
    } finally {
      setDeleting(false);
    }
  }

  if (loading) {
    return (
      <div className="space-y-5">
        <StatSkeleton count={4} />
        <Skeleton className="h-40" />
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {Array.from({ length: 6 }).map((_, index) => <Skeleton key={index} className="h-44" />)}
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-5">
      <PageHeader
        eyebrow="Trust & safety"
        title="Reviews & Ratings"
        description="Monitor two-sided feedback from completed rentals, protect marketplace trust and remove abusive content."
        actions={
          <Button variant="outline" size="sm" onClick={() => load(true)} disabled={refreshing} className="gap-1.5">
            <RefreshCw className={refreshing ? 'h-3.5 w-3.5 animate-spin' : 'h-3.5 w-3.5'} /> Refresh
          </Button>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Average rating" value={activeSummary.average || '0.0'} icon={Star} tone="amber" hint={`${activeSummary.total} verified rental reviews`} />
        <StatCard label="Positive reviews" value={`${positiveRate}%`} icon={TrendingUp} tone="emerald" hint={`${positive} reviews at 4★ or above`} />
        <StatCard label="5-star reviews" value={Number(activeSummary.distribution['5'] || 0)} icon={TrendingUp} tone="violet" hint="Delight drivers on the platform" />
        <StatCard label="Low ratings" value={Number(activeSummary.distribution['1'] || 0) + Number(activeSummary.distribution['2'] || 0)} icon={MessageSquare} tone="rose" hint="1★ and 2★ reviews requiring follow-up" />
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
        <Card className="lg:col-span-1">
          <CardContent className="space-y-4 p-5">
            <div className="flex items-center justify-between">
              <div>
                <div className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Rating distribution</div>
                <div className="mt-1 text-2xl font-bold text-slate-900">{activeSummary.average}</div>
              </div>
              <Stars value={Number(activeSummary.average)} size="md" />
            </div>
            <div className="space-y-2.5">
              {[5, 4, 3, 2, 1].map((star) => {
                const count = Number(activeSummary.distribution[String(star)] || 0);
                const percent = activeSummary.total ? Math.round((count / activeSummary.total) * 100) : 0;
                return (
                  <div key={star} className="flex items-center gap-3">
                    <span className="w-8 text-[11px] font-medium text-slate-500">{star}★</span>
                    <div className="flex-1"><ProgressBar value={percent} tone={star >= 4 ? 'emerald' : star === 3 ? 'amber' : 'rose'} /></div>
                    <span className="w-8 text-right text-[11px] font-semibold text-slate-600">{count}</span>
                  </div>
                );
              })}
            </div>
          </CardContent>
        </Card>

        <Card className="lg:col-span-2">
          <div className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between">
            <Tabs
              value={tab}
              onChange={setTab}
              tabs={[
                { id: 'all', label: 'All', count: reviews.length },
                { id: '5', label: '5★', count: Number(activeSummary.distribution['5'] || 0) },
                { id: '4', label: '4★', count: Number(activeSummary.distribution['4'] || 0) },
                { id: '3', label: '3★', count: Number(activeSummary.distribution['3'] || 0) },
                { id: '2', label: '2★', count: Number(activeSummary.distribution['2'] || 0) },
                { id: '1', label: '1★', count: Number(activeSummary.distribution['1'] || 0) },
              ]}
            />
            <div className="flex gap-2">
              <SearchInput className="sm:w-56" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search reviewer, device…" />
              <Select value={category} onChange={(event) => setCategory(event.target.value)} className="w-28">
                <option value="all">Category</option>
                <option value="device">Device</option>
                <option value="communication">Communication</option>
                <option value="timeliness">Timeliness</option>
                <option value="overall">Overall</option>
              </Select>
            </div>
          </div>
          <div className="flex items-center gap-5 border-t border-slate-100 px-4 py-3 text-[11px] text-slate-500">
            <span className="inline-flex items-center gap-1.5"><Users className="h-3.5 w-3.5" /> {filtered.length} visible</span>
            <span className="inline-flex items-center gap-1.5"><Star className="h-3.5 w-3.5" /> {activeSummary.total} lifetime</span>
            <span className="hidden sm:inline">Reviews can only be submitted after rental completion.</span>
          </div>
        </Card>
      </div>

      {filtered.length === 0 ? (
        <Card>
          <EmptyState
            title="No reviews in this view"
            message="Reviews appear after completed rentals. Adjust the filters to see more feedback."
            icon={Star}
          />
        </Card>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
          {filtered.map((review) => (
            <Card key={review.id} className="flex flex-col">
              <CardContent className="flex flex-1 flex-col gap-3 p-5">
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-slate-100 text-[11px] font-bold text-slate-600">
                      {(review.rater_name || 'U').charAt(0).toUpperCase()}
                    </div>
                    <div className="min-w-0">
                      <div className="truncate text-xs font-semibold text-slate-900">{review.rater_name || 'Customer'}</div>
                      <div className="text-[10px] text-slate-500">{fmt(review.created_at)}</div>
                    </div>
                  </div>
                  <div className="flex flex-col items-end gap-1">
                    <Stars value={Number(review.rating || 0)} />
                    <Badge variant="outline" className="capitalize">{review.category || 'overall'}</Badge>
                  </div>
                </div>

                <div className="rounded-xl bg-slate-50 p-3 text-[11px] leading-relaxed text-slate-600">
                  {review.review?.trim() || 'No written feedback was provided for this rental.'}
                </div>

                <div className="mt-auto flex items-center justify-between border-t border-slate-100 pt-3">
                  <div className="min-w-0 text-[11px] text-slate-500">
                    <div className="truncate">For <span className="font-semibold text-slate-700">{review.ratee_name || 'User'}</span></div>
                    <div className="truncate">{review.brand ? `${review.brand} ${review.model || ''}` : review.contract_id?.slice(0, 12)}</div>
                  </div>
                  <Button size="sm" variant="ghost" onClick={() => setPendingDelete(review)} className="gap-1 text-rose-600 hover:bg-rose-50 hover:text-rose-700">
                    <Trash2 className="h-3.5 w-3.5" /> Remove
                  </Button>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      <Modal
        open={Boolean(pendingDelete)}
        onClose={() => setPendingDelete(null)}
        title="Remove this review?"
        description="This permanently deletes the review from the marketplace. Use only for abusive or fraudulent content."
        size="sm"
        footer={
          <>
            <Button variant="outline" size="sm" onClick={() => setPendingDelete(null)}>Keep review</Button>
            <Button variant="destructive" size="sm" onClick={confirmDelete} disabled={deleting}>
              {deleting ? 'Removing…' : 'Delete review'}
            </Button>
          </>
        }
      >
        {pendingDelete && (
          <div className="space-y-2 rounded-xl border border-rose-200 bg-rose-50/60 p-4 text-xs text-slate-600">
            <div className="flex items-center gap-2 font-semibold text-slate-900">
              <Stars value={Number(pendingDelete.rating)} /> {pendingDelete.rater_name} → {pendingDelete.ratee_name}
            </div>
            <p className="leading-relaxed">{pendingDelete.review || 'No written feedback.'}</p>
          </div>
        )}
      </Modal>
    </div>
  );
}
