import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  BarChart3, Download, PieChart, RefreshCw, TrendingUp, Users, Wallet, Smartphone, FileText,
} from 'lucide-react';
import {
  Bar, BarChart, CartesianGrid, Cell, Pie, PieChart as RePieChart, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';
import { api } from '@/lib/api';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/basic';
import { ProgressBar } from '@/components/ui/Page';
import { EmptyState, PageHeader, StatCard, StatSkeleton, Skeleton } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';

const inr = (value: number | string | null | undefined) =>
  '₹' + Number(value || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

const compactInr = (value: number) => {
  if (value >= 10000000) return `₹${(value / 10000000).toFixed(2)} Cr`;
  if (value >= 100000) return `₹${(value / 100000).toFixed(2)} L`;
  if (value >= 1000) return `₹${(value / 1000).toFixed(1)}k`;
  return `₹${Math.round(value)}`;
};

const COLORS = ['#059669', '#2563eb', '#7c3aed', '#d97706', '#ea580c', '#0891b2', '#db2777', '#475569'];

export function ReportsPage() {
  const nav = useNavigate();
  const toast = useToast();
  const [stats, setStats] = useState<any>(null);
  const [overview, setOverview] = useState<any>(null);
  const [revenue, setRevenue] = useState<any>(null);
  const [support, setSupport] = useState<any>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  async function load(silent = false) {
    if (silent) setRefreshing(true);
    else setLoading(true);
    const [statsRes, overviewRes, revenueRes, supportRes] = await Promise.all([
      api.get('/api/v1/admin/stats').then((r) => r.data).catch(() => null),
      api.get('/api/v1/admin/overview').then((r) => r.data).catch(() => null),
      api.get('/api/v1/admin/revenue-analytics').then((r) => r.data).catch(() => null),
      api.get('/api/v1/support/overview').then((r) => r.data).catch(() => null),
    ]);
    setStats(statsRes);
    setOverview(overviewRes);
    setRevenue(revenueRes);
    setSupport(supportRes);
    setLoading(false);
    setRefreshing(false);
  }

  useEffect(() => {
    load();
  }, []);

  const monthly = useMemo(() => {
    const payments: any[] = overview?.payments || [];
    const buckets: { key: string; label: string; collected: number; due: number; contracts: number }[] = [];
    const now = new Date();
    for (let i = 5; i >= 0; i -= 1) {
      const date = new Date(now.getFullYear(), now.getMonth() - i, 1);
      buckets.push({
        key: `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`,
        label: date.toLocaleDateString('en-IN', { month: 'short' }),
        collected: 0,
        due: 0,
        contracts: 0,
      });
    }
    const index = new Map(buckets.map((bucket) => [bucket.key, bucket]));
    payments.forEach((payment) => {
      const raw = String(payment.paid_at || payment.due_date || '').slice(0, 7);
      const bucket = index.get(raw);
      if (!bucket) return;
      const amount = Number(payment.amount || 0) + Number(payment.late_fee || 0);
      if (payment.status === 'paid') bucket.collected += amount;
      else if (['pending', 'late', 'failed'].includes(payment.status)) bucket.due += amount;
    });
    (overview?.rentals || []).forEach((rental: any) => {
      const raw = String(rental.start_date || rental.created_at || '').slice(0, 7);
      const bucket = index.get(raw);
      if (bucket) bucket.contracts += 1;
    });
    return buckets;
  }, [overview]);

  const brandShare = useMemo(() => {
    if (Array.isArray(revenue?.brandShare) && revenue.brandShare.length) return revenue.brandShare;
    const map: Record<string, number> = {};
    (overview?.rentals || []).forEach((rental: any) => {
      if (rental.brand) map[rental.brand] = (map[rental.brand] || 0) + 1;
    });
    const total = Object.values(map).reduce((sum, value) => sum + value, 0);
    return Object.entries(map)
      .map(([brand, count]) => ({ brand, count, percentage: total ? Math.round((count / total) * 100) : 0 }))
      .sort((a, b) => b.count - a.count);
  }, [overview, revenue]);

  const funnel = [
    { label: 'Registered users', value: Number(stats?.users || 0), icon: Users, tone: 'blue' as const },
    { label: 'Devices listed', value: Number(stats?.listings || 0), icon: Smartphone, tone: 'violet' as const },
    { label: 'Devices available', value: Number(stats?.active_listings || 0), icon: Smartphone, tone: 'emerald' as const },
    { label: 'Contracts signed', value: Number(stats?.contracts || 0), icon: FileText, tone: 'amber' as const },
    { label: 'Live rentals', value: Number(stats?.active_contracts || 0), icon: TrendingUp, tone: 'emerald' as const },
  ];

  const resolveRate = support?.total_tickets
    ? Math.round((Number(support.resolved_tickets || 0) / Number(support.total_tickets)) * 100)
    : 0;

  const payoutMix = [
    { label: 'Disbursed', value: Number(revenue?.payoutsDisbursed || 0), tone: 'emerald' as const },
    { label: 'Pending', value: Number(revenue?.payoutsPending || 0), tone: 'amber' as const },
    { label: 'Outstanding dues', value: Number(revenue?.outstandingDues || 0), tone: 'rose' as const },
  ];

  function exportReport() {
    const rows: string[][] = [
      ['metric', 'value'],
      ['gross_gmv', String(revenue?.grossGmv || 0)],
      ['platform_fee', String(revenue?.platformFee || 0)],
      ['mrr', String(revenue?.mrr || 0)],
      ['security_deposits_escrow', String(revenue?.securityDepositsEscrow || 0)],
      ['payouts_disbursed', String(revenue?.payoutsDisbursed || 0)],
      ['payouts_pending', String(revenue?.payoutsPending || 0)],
      ['outstanding_dues', String(revenue?.outstandingDues || 0)],
      ['active_contracts', String(revenue?.activeContractCount || 0)],
      [],
      ['month', 'collected', 'due', 'contracts'],
      ...monthly.map((row) => [row.label, String(row.collected), String(row.due), String(row.contracts)]),
      [],
      ['brand', 'listings', 'share_percent'],
      ...brandShare.map((row: any) => [row.brand, String(row.count), String(row.percentage)]),
    ];
    const csv = rows.map((row) => row.map((value: string) => `"${String(value ?? '').replace(/"/g, '""')}"`).join(',')).join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `phonerent-business-report-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
    toast.success('Report exported', 'Business performance report downloaded as CSV.');
  }

  if (loading) {
    return (
      <div className="space-y-5">
        <StatSkeleton count={4} />
        <div className="grid gap-4 lg:grid-cols-3">
          <Skeleton className="h-80 lg:col-span-2" />
          <Skeleton className="h-80" />
        </div>
        <Skeleton className="h-96" />
      </div>
    );
  }

  return (
    <div className="space-y-5">
      <PageHeader
        eyebrow="Business intelligence"
        title="Reports & Business Insights"
        description="Revenue performance, portfolio composition and operational throughput in one executive view."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={() => load(true)} disabled={refreshing} className="gap-1.5">
              <RefreshCw className={refreshing ? 'h-3.5 w-3.5 animate-spin' : 'h-3.5 w-3.5'} /> Refresh
            </Button>
            <Button size="sm" onClick={exportReport} className="gap-1.5">
              <Download className="h-3.5 w-3.5" /> Export report
            </Button>
          </>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Gross GMV" value={compactInr(Number(revenue?.grossGmv || stats?.gmv || 0))} icon={DollarIcon} tone="emerald" hint="Collected transaction value" />
        <StatCard label="Monthly recurring rent" value={compactInr(Number(revenue?.mrr || 0))} icon={TrendingUp} tone="blue" hint={`${Number(revenue?.activeContractCount || 0)} active contracts`} />
        <StatCard label="Platform commission" value={compactInr(Number(revenue?.platformFee || 0))} icon={Wallet} tone="violet" hint="10% of paid transaction volume" />
        <StatCard label="Escrow deposits held" value={compactInr(Number(revenue?.securityDepositsEscrow || 0))} icon={ShieldIcon} tone="amber" hint="Refundable security deposits" />
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader className="flex flex-row items-start justify-between border-b border-slate-100 pb-4">
            <div>
              <CardTitle className="text-base">Monthly collections</CardTitle>
              <p className="mt-0.5 text-xs text-slate-500">Collected rent versus dues over the last six months</p>
            </div>
            <div className="flex items-center gap-3 text-[11px] text-slate-500">
              <span className="inline-flex items-center gap-1.5"><span className="h-2 w-2 rounded-full bg-emerald-500" /> Collected</span>
              <span className="inline-flex items-center gap-1.5"><span className="h-2 w-2 rounded-full bg-amber-400" /> Due</span>
            </div>
          </CardHeader>
          <CardContent className="h-80 pt-5">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={monthly} margin={{ top: 4, right: 8, left: -12, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" />
                <XAxis dataKey="label" stroke="#94a3b8" fontSize={11} tickLine={false} axisLine={false} />
                <YAxis stroke="#94a3b8" fontSize={10} tickLine={false} axisLine={false} tickFormatter={(value) => compactInr(Number(value))} />
                <Tooltip
                  formatter={(value: any, name: any) => [inr(value), name === 'collected' ? 'Collected' : 'Due']}
                  contentStyle={{ borderRadius: 12, border: '1px solid #e2e8f0', fontSize: 12 }}
                />
                <Bar dataKey="collected" fill="#059669" radius={[6, 6, 0, 0]} maxBarSize={32} />
                <Bar dataKey="due" fill="#fbbf24" radius={[6, 6, 0, 0]} maxBarSize={32} />
              </BarChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="border-b border-slate-100 pb-4">
            <CardTitle className="text-base">Brand portfolio</CardTitle>
            <p className="mt-0.5 text-xs text-slate-500">Listings by manufacturer</p>
          </CardHeader>
          <CardContent className="pt-4">
            {brandShare.length === 0 ? (
              <EmptyState title="No catalog data" message="Brand share appears when devices are listed." icon={PieChart} />
            ) : (
              <>
                <div className="h-40">
                  <ResponsiveContainer width="100%" height="100%">
                    <RePieChart>
                      <Pie data={brandShare.slice(0, 6)} dataKey="count" nameKey="brand" innerRadius={42} outerRadius={66} paddingAngle={3} stroke="none">
                        {brandShare.slice(0, 6).map((_: any, index: number) => (
                          <Cell key={index} fill={COLORS[index % COLORS.length]} />
                        ))}
                      </Pie>
                      <Tooltip contentStyle={{ borderRadius: 12, border: '1px solid #e2e8f0', fontSize: 12 }} />
                    </RePieChart>
                  </ResponsiveContainer>
                </div>
                <div className="mt-3 space-y-2">
                  {brandShare.slice(0, 5).map((brand: any, index: number) => (
                    <div key={brand.brand} className="flex items-center gap-2">
                      <span className="h-2 w-2 rounded-full" style={{ backgroundColor: COLORS[index % COLORS.length] }} />
                      <span className="flex-1 truncate text-[11px] font-medium text-slate-600">{brand.brand}</span>
                      <span className="text-[11px] font-semibold text-slate-500">{brand.percentage}%</span>
                    </div>
                  ))}
                </div>
              </>
            )}
          </CardContent>
        </Card>
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader className="border-b border-slate-100 pb-4">
            <CardTitle className="text-base">Platform funnel</CardTitle>
            <p className="mt-0.5 text-xs text-slate-500">From registered users to live rentals</p>
          </CardHeader>
          <CardContent className="space-y-4 pt-4">
            {funnel.map((step) => {
              const max = funnel[0].value || 1;
              return (
                <div key={step.label}>
                  <div className="mb-1 flex items-center justify-between text-[11px]">
                    <span className="inline-flex items-center gap-1.5 font-medium text-slate-600">
                      <step.icon className="h-3.5 w-3.5 text-slate-400" /> {step.label}
                    </span>
                    <span className="font-bold text-slate-900">{step.value.toLocaleString('en-IN')}</span>
                  </div>
                  <ProgressBar value={Math.round((step.value / max) * 100)} tone={step.tone === 'violet' ? 'blue' : step.tone} />
                </div>
              );
            })}
            <div className="grid grid-cols-2 gap-2 pt-2">
              <div className="rounded-xl bg-slate-50 p-3">
                <div className="text-[10px] uppercase tracking-wider text-slate-500">Conversion to rental</div>
                <div className="mt-1 text-lg font-bold text-slate-900">
                  {stats?.users ? Math.round((Number(stats.active_contracts || 0) / Number(stats.users)) * 100) : 0}%
                </div>
              </div>
              <div className="rounded-xl bg-slate-50 p-3">
                <div className="text-[10px] uppercase tracking-wider text-slate-500">Inventory utilisation</div>
                <div className="mt-1 text-lg font-bold text-slate-900">
                  {stats?.listings ? Math.round((Number(stats.active_contracts || 0) / Number(stats.listings)) * 100) : 0}%
                </div>
              </div>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="border-b border-slate-100 pb-4">
            <CardTitle className="text-base">Payout & dues position</CardTitle>
            <p className="mt-0.5 text-xs text-slate-500">Lender disbursements and outstanding rent</p>
          </CardHeader>
          <CardContent className="space-y-4 pt-4">
            {payoutMix.map((row) => (
              <div key={row.label} className="flex items-center justify-between rounded-xl border border-slate-200 px-4 py-3">
                <div>
                  <div className="text-[11px] font-medium text-slate-500">{row.label}</div>
                  <div className="text-base font-bold text-slate-900">{inr(row.value)}</div>
                </div>
                <Badge variant={row.tone === 'emerald' ? 'success' : row.tone === 'amber' ? 'warning' : 'danger'}>
                  {row.tone === 'emerald' ? 'Settled' : row.tone === 'amber' ? 'In queue' : 'Recoverable'}
                </Badge>
              </div>
            ))}
            <div className="rounded-xl bg-slate-900 p-4 text-white">
              <div className="flex items-center justify-between">
                <div>
                  <div className="text-[10px] uppercase tracking-wider text-slate-400">Support resolution</div>
                  <div className="mt-1 text-lg font-bold">{resolveRate}% of tickets resolved</div>
                </div>
                <BarChart3 className="h-5 w-5 text-emerald-400" />
              </div>
              <div className="mt-2 text-[10px] text-slate-400">
                {Number(support?.open_tickets || 0)} open · {Number(support?.urgent_tickets || 0)} urgent · avg response {support?.avg_response_time || '4 mins'}
              </div>
            </div>
            <Button variant="outline" size="sm" onClick={() => nav('/finance')} className="w-full">Open finance ledger</Button>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between border-b border-slate-100 pb-4">
          <div>
            <CardTitle className="text-base">Monthly operating summary</CardTitle>
            <p className="mt-0.5 text-xs text-slate-500">Contracts and cash movement by month</p>
          </div>
          <Button variant="ghost" size="sm" onClick={() => nav('/contracts')}>View contracts</Button>
        </CardHeader>
        <CardContent className="overflow-x-auto p-0">
          <table className="w-full text-sm">
            <thead>
              <tr className="bg-slate-50/80 text-left text-[11px] uppercase tracking-wider text-slate-500">
                <th className="px-5 py-3 font-semibold">Month</th>
                <th className="px-5 py-3 font-semibold">New contracts</th>
                <th className="px-5 py-3 font-semibold">Rent collected</th>
                <th className="px-5 py-3 font-semibold">Rent due</th>
                <th className="px-5 py-3 text-right font-semibold">Collection rate</th>
              </tr>
            </thead>
            <tbody>
              {monthly.map((row) => {
                const total = row.collected + row.due;
                const rate = total ? Math.round((row.collected / total) * 100) : 0;
                return (
                  <tr key={row.key} className="border-t border-slate-100 hover:bg-slate-50/60">
                    <td className="px-5 py-3 text-xs font-semibold text-slate-900">{row.label}</td>
                    <td className="px-5 py-3 text-xs text-slate-600">{row.contracts}</td>
                    <td className="px-5 py-3 text-xs font-semibold text-emerald-700">{inr(row.collected)}</td>
                    <td className="px-5 py-3 text-xs text-amber-700">{inr(row.due)}</td>
                    <td className="px-5 py-3 text-right">
                      <span className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${rate >= 80 ? 'bg-emerald-100 text-emerald-700' : rate >= 50 ? 'bg-amber-100 text-amber-700' : 'bg-rose-100 text-rose-700'}`}>
                        {rate}%
                      </span>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </CardContent>
      </Card>
    </div>
  );
}

function DollarIcon({ className }: { className?: string }) {
  return <Wallet className={className} />;
}

function ShieldIcon({ className }: { className?: string }) {
  return <FileText className={className} />;
}
