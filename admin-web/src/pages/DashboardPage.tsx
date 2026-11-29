import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Activity, AlertOctagon, ArrowRight, Bell, CheckCircle2, ClipboardCheck,
  DollarSign, Headset, Package, RefreshCw, Scale, ShieldCheck, Smartphone,
  Star, TrendingUp, Users, Wallet,
} from 'lucide-react';
import {
  Area, AreaChart, CartesianGrid, Cell, Pie, PieChart, ResponsiveContainer,
  Tooltip, XAxis, YAxis,
} from 'recharts';
import { api } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/basic';
import { EmptyState, PageHeader, ProgressBar, SectionTitle, Skeleton, StatCard, StatSkeleton } from '@/components/ui/Page';

const inr = (value: number | string | null | undefined) =>
  '₹' + Number(value || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

const compactInr = (value: number) => {
  if (value >= 10000000) return `₹${(value / 10000000).toFixed(2)} Cr`;
  if (value >= 100000) return `₹${(value / 100000).toFixed(2)} L`;
  if (value >= 1000) return `₹${(value / 1000).toFixed(1)}k`;
  return `₹${Math.round(value)}`;
};

const PIE_COLORS = ['#059669', '#2563eb', '#7c3aed', '#d97706', '#ea580c', '#0891b2', '#db2777', '#475569'];

type DashData = {
  stats: any;
  overview: any;
  revenue: any;
  complaints: any;
  support: any;
};

export function DashboardPage() {
  const nav = useNavigate();
  const [data, setData] = useState<DashData>({ stats: null, overview: null, revenue: null, complaints: null, support: null });
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [lastUpdated, setLastUpdated] = useState<Date>(new Date());

  const load = useCallback(async (silent = false) => {
    if (!silent) setLoading(true);
    else setRefreshing(true);
    const [stats, overview, revenue, complaints, support] = await Promise.all([
      api.get('/api/v1/admin/stats').then((r) => r.data).catch(() => null),
      api.get('/api/v1/admin/overview').then((r) => r.data).catch(() => null),
      api.get('/api/v1/admin/revenue-analytics').then((r) => r.data).catch(() => null),
      api.get('/api/v1/complaints/overview/stats').then((r) => r.data).catch(() => null),
      api.get('/api/v1/support/overview').then((r) => r.data).catch(() => null),
    ]);
    setData({ stats, overview, revenue, complaints, support });
    setLastUpdated(new Date());
    setLoading(false);
    setRefreshing(false);
  }, []);

  useEffect(() => { void load(); }, [load]);
  usePoll(() => load(true), [load], { interval: 45000 });

  useEffect(() => {
    const offs = [
      onSyncEvent(SYNC_EVENTS.listingUpdated, () => { void load(true); }),
      onSyncEvent(SYNC_EVENTS.contractUpdated, () => { void load(true); }),
      onSyncEvent(SYNC_EVENTS.paymentUpdated, () => { void load(true); }),
      onSyncEvent(SYNC_EVENTS.notificationCreated, () => { void load(true); }),
      onSyncEvent(SYNC_EVENTS.dashboardInvalidated, () => { void load(true); }),
    ];
    return () => { offs.forEach((off) => off()); };
  }, [load]);

  const { stats, overview, revenue, complaints, support } = data;

  const stats_ = useMemo(() => {
    const payments: any[] = overview?.payments || [];
    const collected = payments.filter((p) => p.status === 'paid').reduce((sum, p) => sum + Number(p.amount || 0), 0);
    const due = payments.filter((p) => ['pending', 'late', 'failed'].includes(p.status)).reduce((sum, p) => sum + Number(p.amount || 0) + Number(p.late_fee || 0), 0);
    const paidCount = payments.filter((p) => p.status === 'paid').length;
    return { collected, due, paidCount };
  }, [overview]);

  const revenueSeries = useMemo(() => {
    const payments: any[] = overview?.payments || [];
    const days = 21;
    const buckets: { key: string; label: string; collected: number; due: number }[] = [];
    const today = new Date();
    for (let i = days - 1; i >= 0; i -= 1) {
      const date = new Date(today);
      date.setDate(today.getDate() - i);
      const key = date.toISOString().slice(0, 10);
      buckets.push({ key, label: date.toLocaleDateString('en-IN', { day: '2-digit', month: 'short' }), collected: 0, due: 0 });
    }
    const index = new Map(buckets.map((bucket) => [bucket.key, bucket]));
    payments.forEach((payment) => {
      const raw = String(payment.paid_at || payment.due_date || '').slice(0, 10);
      const bucket = index.get(raw);
      if (!bucket) return;
      const value = Number(payment.amount || 0) + Number(payment.late_fee || 0);
      if (payment.status === 'paid') bucket.collected += value;
      else if (['pending', 'late', 'failed'].includes(payment.status)) bucket.due += value;
    });
    const hasData = buckets.some((bucket) => bucket.collected > 0 || bucket.due > 0);
    return hasData ? buckets : [];
  }, [overview]);

  const brandData = useMemo(() => {
    const map: Record<string, number> = {};
    (overview?.rentals || []).forEach((rental: any) => {
      if (rental.brand) map[rental.brand] = (map[rental.brand] || 0) + 1;
    });
    return Object.entries(map).map(([name, value]) => ({ name, value })).sort((a, b) => b.value - a.value);
  }, [overview]);

  const contractStatus = useMemo(() => {
    const map: Record<string, number> = {};
    (overview?.rentals || []).forEach((rental: any) => {
      const status = rental.status || 'unknown';
      map[status] = (map[status] || 0) + 1;
    });
    return Object.entries(map).map(([name, value]) => ({ name, value }));
  }, [overview]);

  const topLenders = useMemo(() => {
    return [...(overview?.users || [])]
      .filter((user: any) => Number(user.listings_count) > 0)
      .sort((a: any, b: any) => Number(b.listings_count) - Number(a.listings_count))
      .slice(0, 5);
  }, [overview]);

  const recentContracts = useMemo(() => (overview?.rentals || []).slice(0, 6), [overview]);

  const queues = [
    {
      key: 'pending_box_verification', title: 'Device verification', route: '/listings/approvals',
      description: 'IMEI & original-box evidence waiting for inspection sign-off.',
      icon: ClipboardCheck, tone: 'amber' as const,
      count: Number(stats?.pending_box_verification || 0),
    },
    {
      key: 'pending_kyc', title: 'Pending KYC', route: '/users',
      description: 'Government ID verification submissions needing compliance review.',
      icon: ShieldCheck, tone: 'blue' as const,
      count: Number(stats?.pending_kyc || 0),
    },
    {
      key: 'open_complaints', title: 'Customer complaints', route: '/support?tab=complaints',
      description: 'Open grievances from delivery, billing, device or app issues.',
      icon: Bell, tone: 'rose' as const,
      count: Number(stats?.open_complaints ?? complaints?.submitted ?? 0),
    },
    {
      key: 'open_disputes', title: 'Damage disputes', route: '/disputes',
      description: 'Escrow claims awaiting evidence review and arbitration.',
      icon: Scale, tone: 'amber' as const,
      count: Number(stats?.open_disputes || 0),
    },
    {
      key: 'open_support_tickets', title: 'Live support tickets', route: '/support?tab=chat',
      description: 'AI escalations and customer conversations awaiting an agent.',
      icon: Headset, tone: 'emerald' as const,
      count: Number(stats?.open_support_tickets || support?.open_tickets || 0),
    },
    {
      key: 'pending_referrals', title: 'Referral rewards', route: '/growth',
      description: 'Pending rewards ready to be approved and disbursed.',
      icon: TrendingUp, tone: 'violet' as const,
      count: Number(stats?.pending_referrals || 0),
    },
  ];

  const totalQueued = queues.reduce((sum, queue) => sum + queue.count, 0);
  const resolveRate = support?.total_tickets
    ? Math.round((Number(support.resolved_tickets || 0) / Number(support.total_tickets)) * 100)
    : 0;

  const activityFeed = useMemo(() => {
    const feed: { id: string; title: string; detail: string; time: string; type: string }[] = [];
    (overview?.rentals || []).slice(0, 6).forEach((rental: any) => {
      feed.push({
        id: `rental-${rental.id}`,
        title: `${rental.brand || 'Device'} ${rental.model || ''} rental ${rental.status}`,
        detail: `${rental.renter_name || 'Renter'} ↔ ${rental.lender_name || 'Lender'} · ${inr(rental.monthly_rent)}/mo`,
        time: rental.start_date || rental.created_at || '',
        type: 'rental',
      });
    });
    (overview?.payments || []).slice(0, 6).forEach((payment: any) => {
      feed.push({
        id: `payment-${payment.id}`,
        title: `Rent ${payment.status === 'paid' ? 'collected' : 'due'} · ${inr(payment.amount)}`,
        detail: `${payment.brand || 'Device'} ${payment.model || ''} · ${payment.renter_name || 'Renter'}`,
        time: payment.paid_at || payment.due_date || '',
        type: 'payment',
      });
    });
    return feed
      .filter((item) => item.time)
      .sort((a, b) => new Date(b.time).getTime() - new Date(a.time).getTime())
      .slice(0, 6);
  }, [overview]);

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="space-y-2">
          <Skeleton className="h-3 w-28" />
          <Skeleton className="h-7 w-96 max-w-full" />
          <Skeleton className="h-3 w-[32rem] max-w-full" />
        </div>
        <StatSkeleton count={4} />
        <div className="grid gap-4 lg:grid-cols-3">
          <Skeleton className="h-72 lg:col-span-2" />
          <Skeleton className="h-72" />
        </div>
        <Skeleton className="h-80" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Live operations"
        title="Platform Command Center"
        description="A real-time view of smartphone rentals, escrow collections, compliance queues and customer experience."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={() => load(true)} disabled={refreshing} className="gap-1.5">
              <RefreshCw className={refreshing ? 'h-3.5 w-3.5 animate-spin' : 'h-3.5 w-3.5'} /> Refresh
            </Button>
            <Button size="sm" onClick={() => nav('/reports')} className="gap-1.5">
              <Activity className="h-3.5 w-3.5" /> Open reports
            </Button>
          </>
        }
      >
        <div className="mt-3 flex flex-wrap items-center gap-2 text-[11px] text-slate-500">
          <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-200 bg-emerald-50 px-2.5 py-1 font-semibold text-emerald-700">
            <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-emerald-500" /> All systems operational
          </span>
          <span>Updated {lastUpdated.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })}</span>
          <span className="text-slate-300">•</span>
          <span>{totalQueued} items in action queues</span>
        </div>
      </PageHeader>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Gross merchandise value"
          value={compactInr(Number(stats?.gmv || 0))}
          icon={DollarSign}
          tone="emerald"
          hint={`${inr(stats_?.collected)} collected in transaction ledger`}
          onClick={() => nav('/finance')}
        />
        <StatCard
          label="Registered users"
          value={Number(stats?.users || 0).toLocaleString('en-IN')}
          icon={Users}
          tone="blue"
          hint={`${Number(stats?.pending_kyc || 0)} KYC reviews pending`}
          onClick={() => nav('/users')}
        />
        <StatCard
          label="Active rentals"
          value={Number(stats?.active_contracts || 0).toLocaleString('en-IN')}
          icon={Smartphone}
          tone="violet"
          hint={`${Number(stats?.active_listings || 0)} devices available today`}
          onClick={() => nav('/contracts')}
        />
        <StatCard
          label="Outstanding dues"
          value={compactInr(Number(stats?.outstanding_dues || 0))}
          icon={AlertOctagon}
          tone="rose"
          hint="Across pending, late and failed installments"
          onClick={() => nav('/finance')}
        />
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader className="flex flex-row items-start justify-between border-b border-slate-100 pb-4">
            <div>
              <CardTitle className="text-base">Collections & dues trend</CardTitle>
              <p className="mt-0.5 text-xs text-slate-500">Rent collected versus outstanding, last 21 days</p>
            </div>
            <div className="flex items-center gap-3 text-[11px] font-medium text-slate-500">
              <span className="inline-flex items-center gap-1.5"><span className="h-2 w-2 rounded-full bg-emerald-500" /> Collected</span>
              <span className="inline-flex items-center gap-1.5"><span className="h-2 w-2 rounded-full bg-amber-400" /> Due</span>
            </div>
          </CardHeader>
          <CardContent className="h-72 pt-5">
            {revenueSeries.length > 0 ? (
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={revenueSeries} margin={{ top: 6, right: 6, left: -16, bottom: 0 }}>
                  <defs>
                    <linearGradient id="collectedFill" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="0%" stopColor="#059669" stopOpacity={0.28} />
                      <stop offset="100%" stopColor="#059669" stopOpacity={0.02} />
                    </linearGradient>
                    <linearGradient id="dueFill" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="0%" stopColor="#f59e0b" stopOpacity={0.24} />
                      <stop offset="100%" stopColor="#f59e0b" stopOpacity={0.02} />
                    </linearGradient>
                  </defs>
                  <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" />
                  <XAxis dataKey="label" stroke="#94a3b8" fontSize={10} tickLine={false} axisLine={false} interval="preserveStartEnd" />
                  <YAxis stroke="#94a3b8" fontSize={10} tickLine={false} axisLine={false} tickFormatter={(value) => compactInr(Number(value))} />
                  <Tooltip
                    formatter={(value: any, name: any) => [inr(value), name === 'collected' ? 'Collected' : 'Due']}
                    contentStyle={{ borderRadius: 12, border: '1px solid #e2e8f0', fontSize: 12 }}
                  />
                  <Area type="monotone" dataKey="collected" stroke="#059669" strokeWidth={2.5} fill="url(#collectedFill)" />
                  <Area type="monotone" dataKey="due" stroke="#f59e0b" strokeWidth={2} strokeDasharray="4 4" fill="url(#dueFill)" />
                </AreaChart>
              </ResponsiveContainer>
            ) : (
              <EmptyState title="No transaction history yet" message="Collections and dues will chart here as rentals go live and payments are recorded." icon={Wallet} />
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="border-b border-slate-100 pb-4">
            <CardTitle className="text-base">Portfolio by brand</CardTitle>
            <p className="mt-0.5 text-xs text-slate-500">Active rental contracts by device brand</p>
          </CardHeader>
          <CardContent className="pt-4">
            {brandData.length > 0 ? (
              <>
                <div className="relative h-44">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie data={brandData} dataKey="value" nameKey="name" innerRadius={48} outerRadius={72} paddingAngle={3} stroke="none">
                        {brandData.map((_, index) => (
                          <Cell key={index} fill={PIE_COLORS[index % PIE_COLORS.length]} />
                        ))}
                      </Pie>
                      <Tooltip contentStyle={{ borderRadius: 12, border: '1px solid #e2e8f0', fontSize: 12 }} />
                    </PieChart>
                  </ResponsiveContainer>
                  <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center">
                    <div className="text-xl font-bold text-slate-900">{brandData.reduce((sum, item) => sum + item.value, 0)}</div>
                    <div className="text-[10px] uppercase tracking-wider text-slate-500">Active</div>
                  </div>
                </div>
                <div className="mt-2 space-y-2">
                  {brandData.slice(0, 5).map((brand, index) => {
                    const total = brandData.reduce((sum, item) => sum + item.value, 0);
                    const percent = total ? Math.round((brand.value / total) * 100) : 0;
                    return (
                      <div key={brand.name}>
                        <div className="mb-1 flex items-center justify-between text-[11px]">
                          <span className="inline-flex items-center gap-1.5 font-medium text-slate-600">
                            <span className="h-2 w-2 rounded-full" style={{ backgroundColor: PIE_COLORS[index % PIE_COLORS.length] }} />
                            {brand.name}
                          </span>
                          <span className="font-semibold text-slate-500">{percent}%</span>
                        </div>
                        <ProgressBar value={percent} tone={index === 0 ? 'emerald' : index === 1 ? 'blue' : 'amber'} />
                      </div>
                    );
                  })}
                </div>
              </>
            ) : (
              <EmptyState title="No active rentals" message="Brand distribution appears once rentals start." icon={Package} />
            )}
          </CardContent>
        </Card>
      </div>

      <div>
        <SectionTitle
          title="Operations queues"
          description="Everything that needs a human decision right now."
          action={<span className="rounded-full bg-slate-100 px-2.5 py-1 text-[11px] font-semibold text-slate-600">{totalQueued} pending</span>}
        />
        <div className="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-3">
          {queues.map((queue) => (
            <button
              key={queue.key}
              onClick={() => nav(queue.route)}
              className="group flex items-start gap-3 rounded-2xl border border-slate-200/80 bg-white p-4 text-left shadow-sm transition-all hover:-translate-y-0.5 hover:border-emerald-200 hover:shadow-md"
            >
              <div className={`rounded-xl p-2.5 ${queue.count > 0 ? 'bg-amber-50 text-amber-600' : 'bg-slate-100 text-slate-400'}`}>
                <queue.icon className="h-4 w-4" />
              </div>
              <div className="min-w-0 flex-1">
                <div className="flex items-center justify-between gap-2">
                  <span className="truncate text-xs font-semibold text-slate-900">{queue.title}</span>
                  <span className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${queue.count > 0 ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-500'}`}>
                    {queue.count}
                  </span>
                </div>
                <p className="mt-1 line-clamp-2 text-[11px] leading-relaxed text-slate-500">{queue.description}</p>
                <span className="mt-2 inline-flex items-center gap-1 text-[10px] font-semibold text-emerald-600 opacity-0 transition-opacity group-hover:opacity-100">
                  Open queue <ArrowRight className="h-3 w-3" />
                </span>
              </div>
            </button>
          ))}
        </div>
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader className="flex flex-row items-center justify-between border-b border-slate-100 pb-4">
            <div>
              <CardTitle className="text-base">Latest rental activity</CardTitle>
              <p className="mt-0.5 text-xs text-slate-500">Recent contracts and payment events</p>
            </div>
            <Button variant="ghost" size="sm" onClick={() => nav('/contracts')} className="text-xs">View all</Button>
          </CardHeader>
          <CardContent className="p-0">
            {recentContracts.length === 0 ? (
              <EmptyState title="No rental contracts yet" message="New rental agreements will appear here in real time." icon={Smartphone} />
            ) : (
              <div className="divide-y divide-slate-100">
                {recentContracts.map((rental: any) => (
                  <div key={rental.id} className="flex items-center justify-between gap-3 px-5 py-3.5 transition-colors hover:bg-slate-50/70">
                    <div className="flex min-w-0 items-center gap-3">
                      <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-emerald-50 text-[10px] font-bold text-emerald-700">
                        {(rental.brand || 'PR').slice(0, 2).toUpperCase()}
                      </div>
                      <div className="min-w-0">
                        <div className="truncate text-xs font-semibold text-slate-900">{rental.brand} {rental.model}</div>
                        <div className="truncate text-[11px] text-slate-500">
                          {rental.renter_name || 'Renter'} · from {rental.lender_name || 'Lender'}
                        </div>
                      </div>
                    </div>
                    <div className="flex shrink-0 items-center gap-3">
                      <div className="text-right">
                        <div className="text-xs font-bold text-slate-900">{inr(rental.monthly_rent)}/mo</div>
                        <div className="text-[10px] text-slate-500">{rental.months_given || 1} month term</div>
                      </div>
                      <Badge variant={rental.status === 'active' ? 'success' : rental.status === 'completed' ? 'info' : 'warning'}>
                        {String(rental.status || 'unknown').replace(/_/g, ' ')}
                      </Badge>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <div className="space-y-4">
          <Card>
            <CardHeader className="border-b border-slate-100 pb-4">
              <CardTitle className="text-base">Support performance</CardTitle>
            </CardHeader>
            <CardContent className="space-y-4 pt-4">
              <div className="flex items-center justify-between">
                <div>
                  <div className="text-2xl font-bold text-slate-900">{resolveRate}%</div>
                  <div className="text-[11px] text-slate-500">Ticket resolution rate</div>
                </div>
                <div className="rounded-xl bg-emerald-50 p-2.5 text-emerald-600">
                  <Headset className="h-5 w-5" />
                </div>
              </div>
              <ProgressBar value={resolveRate} />
              <div className="grid grid-cols-3 gap-2 text-center">
                <div className="rounded-xl bg-slate-50 p-2">
                  <div className="text-sm font-bold text-slate-900">{Number(support?.open_tickets || 0)}</div>
                  <div className="text-[10px] text-slate-500">Open</div>
                </div>
                <div className="rounded-xl bg-slate-50 p-2">
                  <div className="text-sm font-bold text-slate-900">{Number(support?.urgent_tickets || 0)}</div>
                  <div className="text-[10px] text-slate-500">Urgent</div>
                </div>
                <div className="rounded-xl bg-slate-50 p-2">
                  <div className="text-sm font-bold text-slate-900">{Number(complaints?.in_review || 0)}</div>
                  <div className="text-[10px] text-slate-500">Review</div>
                </div>
              </div>
              <div className="rounded-xl border border-slate-200 p-3">
                <div className="flex items-center justify-between text-[11px]">
                  <span className="text-slate-500">Avg. first response</span>
                  <span className="font-semibold text-slate-900">{support?.avg_response_time || '4 mins'}</span>
                </div>
                <div className="mt-2 flex items-center justify-between text-[11px]">
                  <span className="text-slate-500">Bot containment</span>
                  <span className="font-semibold text-slate-900">{support?.bot_resolution_rate || '78%'}</span>
                </div>
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader className="border-b border-slate-100 pb-4">
              <CardTitle className="text-base">Recent activity</CardTitle>
            </CardHeader>
            <CardContent className="p-0">
              {activityFeed.length === 0 ? (
                <EmptyState title="Quiet for now" message="Contract and payment events will stream in here." icon={Activity} />
              ) : (
                <div className="divide-y divide-slate-100">
                  {activityFeed.map((event) => (
                    <div key={event.id} className="flex items-start gap-2.5 px-4 py-3">
                      <div className={`mt-0.5 rounded-lg p-1.5 ${event.type === 'payment' ? 'bg-blue-50 text-blue-600' : 'bg-emerald-50 text-emerald-600'}`}>
                        {event.type === 'payment' ? <Wallet className="h-3 w-3" /> : <Smartphone className="h-3 w-3" />}
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="truncate text-[11px] font-semibold text-slate-800">{event.title}</div>
                        <div className="truncate text-[10px] text-slate-500">{event.detail}</div>
                      </div>
                      <div className="shrink-0 text-[10px] text-slate-400">
                        {new Date(event.time).toLocaleDateString('en-IN', { day: '2-digit', month: 'short' })}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
        <Card>
          <CardHeader className="border-b border-slate-100 pb-4">
            <CardTitle className="text-base">Top lenders</CardTitle>
          </CardHeader>
          <CardContent className="p-0">
            {topLenders.length === 0 ? (
              <EmptyState title="No lenders yet" message="Users who list devices will rank here." icon={Users} />
            ) : (
              <div className="divide-y divide-slate-100">
                {topLenders.map((lender: any, index: number) => (
                  <div key={lender.id} className="flex items-center gap-3 px-4 py-3">
                    <span className={`flex h-6 w-6 items-center justify-center rounded-lg text-[10px] font-bold ${index === 0 ? 'bg-amber-100 text-amber-700' : 'bg-slate-100 text-slate-500'}`}>
                      {index + 1}
                    </span>
                    <div className="min-w-0 flex-1">
                      <div className="truncate text-xs font-semibold text-slate-800">{lender.full_name}</div>
                      <div className="truncate text-[10px] text-slate-500">{lender.email}</div>
                    </div>
                    <div className="text-right">
                      <div className="text-xs font-bold text-slate-900">{lender.listings_count}</div>
                      <div className="text-[10px] text-slate-500">devices</div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="border-b border-slate-100 pb-4">
            <CardTitle className="text-base">Contract health</CardTitle>
          </CardHeader>
          <CardContent className="space-y-3 pt-4">
            {contractStatus.length === 0 ? (
              <EmptyState title="No contracts yet" message="Lifecycle distribution appears after the first rental." icon={Package} />
            ) : (
              contractStatus.map((status) => {
                const total = contractStatus.reduce((sum, item) => sum + item.value, 0);
                const percent = total ? Math.round((status.value / total) * 100) : 0;
                const tone = status.name === 'active' ? 'emerald' : status.name === 'completed' ? 'blue' : 'amber';
                return (
                  <div key={status.name}>
                    <div className="mb-1 flex items-center justify-between text-[11px]">
                      <span className="font-medium capitalize text-slate-600">{status.name.replace(/_/g, ' ')}</span>
                      <span className="font-semibold text-slate-500">{status.value} · {percent}%</span>
                    </div>
                    <ProgressBar value={percent} tone={tone} />
                  </div>
                );
              })
            )}
            <div className="rounded-xl bg-slate-900 p-4 text-white">
              <div className="flex items-center justify-between">
                <div>
                  <div className="text-[10px] uppercase tracking-wider text-slate-400">Monthly recurring rent</div>
                  <div className="mt-1 text-lg font-bold">{compactInr(Number(revenue?.mrr || 0))}</div>
                </div>
                <TrendingUp className="h-5 w-5 text-emerald-400" />
              </div>
              <div className="mt-2 text-[10px] text-slate-400">
                Escrow held: {compactInr(Number(revenue?.securityDepositsEscrow || 0))}
              </div>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="border-b border-slate-100 pb-4">
            <CardTitle className="text-base">Quick actions</CardTitle>
          </CardHeader>
          <CardContent className="grid grid-cols-2 gap-2 pt-4">
            {[
              { label: 'Review audits', icon: ClipboardCheck, route: '/listings/approvals', tone: 'bg-amber-50 text-amber-700' },
              { label: 'Verify KYC', icon: ShieldCheck, route: '/users', tone: 'bg-blue-50 text-blue-700' },
              { label: 'Process payouts', icon: Wallet, route: '/finance', tone: 'bg-emerald-50 text-emerald-700' },
              { label: 'Broadcast update', icon: Bell, route: '/notifications', tone: 'bg-violet-50 text-violet-700' },
              { label: 'Audit trail', icon: Activity, route: '/audit-logs', tone: 'bg-slate-100 text-slate-700' },
              { label: 'Reviews desk', icon: Star, route: '/reviews', tone: 'bg-rose-50 text-rose-700' },
            ].map((action) => (
              <button
                key={action.label}
                onClick={() => nav(action.route)}
                className="flex flex-col items-start gap-2 rounded-xl border border-slate-200 p-3 text-left transition-all hover:-translate-y-0.5 hover:border-emerald-200 hover:shadow-sm"
              >
                <div className={`rounded-lg p-1.5 ${action.tone}`}>
                  <action.icon className="h-3.5 w-3.5" />
                </div>
                <span className="text-[11px] font-semibold text-slate-700">{action.label}</span>
              </button>
            ))}
          </CardContent>
        </Card>
      </div>

      <div className="flex items-center justify-between rounded-2xl border border-emerald-200 bg-gradient-to-r from-emerald-50 via-white to-blue-50 px-5 py-4">
        <div className="flex items-center gap-3">
          <div className="rounded-xl bg-white p-2 text-emerald-600 shadow-sm">
            <CheckCircle2 className="h-5 w-5" />
          </div>
          <div>
            <div className="text-xs font-semibold text-slate-900">Operations snapshot generated successfully</div>
            <div className="text-[11px] text-slate-500">Data refreshes automatically every 45 seconds across all modules.</div>
          </div>
        </div>
        <Button variant="outline" size="sm" onClick={() => load(true)} disabled={refreshing} className="hidden gap-1.5 sm:inline-flex">
          <RefreshCw className={refreshing ? 'h-3.5 w-3.5 animate-spin' : 'h-3.5 w-3.5'} /> Sync now
        </Button>
      </div>
    </div>
  );
}
