import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  BarChart3, Download, PieChart, RefreshCw, TrendingUp, Users, Wallet, Smartphone, ClipboardCheck,
} from 'lucide-react';
import {
  Bar, BarChart, CartesianGrid, Cell, Pie, PieChart as RePieChart, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';
import { api } from '@/lib/api';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/basic';
import { ProgressBar, EmptyState, PageHeader, StatCard, StatSkeleton, Skeleton } from '@/components/ui/Page';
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
  const [lenderData, setLenderData] = useState<{ lenders: any[]; stats: any }>({ lenders: [], stats: null });
  const [payouts, setPayouts] = useState<any[]>([]);
  const [listings, setListings] = useState<any[]>([]);
  const [support, setSupport] = useState<any>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  async function load(silent = false) {
    if (silent) setRefreshing(true);
    else setLoading(true);
    const [statsRes, lenderRes, payoutsRes, listingsRes, supportRes] = await Promise.all([
      api.get('/api/v1/admin/stats').then((r) => r.data).catch(() => null),
      api.get('/api/v1/admin/lender-rents').then((r) => r.data).catch(() => ({ lenders: [], stats: null })),
      api.get('/api/v1/admin/payouts').then((r) => (Array.isArray(r.data) ? r.data : [])).catch(() => []),
      api.get('/api/v1/admin/listings').then((r) => (Array.isArray(r.data) ? r.data : [])).catch(() => []),
      api.get('/api/v1/support/overview').then((r) => r.data).catch(() => null),
    ]);
    setStats(statsRes);
    setLenderData({
      lenders: Array.isArray(lenderRes?.lenders) ? lenderRes.lenders : [],
      stats: lenderRes?.stats || null,
    });
    setPayouts(payoutsRes);
    setListings(listingsRes);
    setSupport(supportRes);
    setLoading(false);
    setRefreshing(false);
  }

  useEffect(() => {
    void load();
  }, []);

  const monthly = useMemo(() => {
    const buckets: { key: string; label: string; disbursed: number; scheduledDue: number; intakeCount: number }[] = [];
    const now = new Date();
    for (let i = 5; i >= 0; i -= 1) {
      const date = new Date(now.getFullYear(), now.getMonth() - i, 1);
      buckets.push({
        key: `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`,
        label: date.toLocaleDateString('en-IN', { month: 'short' }),
        disbursed: 0,
        scheduledDue: 0,
        intakeCount: 0,
      });
    }
    const index = new Map(buckets.map((bucket) => [bucket.key, bucket]));

    listings.forEach((l) => {
      const raw = String(l.created_at || '').slice(0, 7);
      const bucket = index.get(raw);
      if (bucket) bucket.intakeCount += 1;
    });

    payouts.forEach((p) => {
      const raw = String(p.created_at || '').slice(0, 7);
      const bucket = index.get(raw);
      if (!bucket) return;
      if (p.status === 'approved' || p.status === 'completed') {
        bucket.disbursed += Number(p.amount || 0);
      } else if (p.status === 'pending') {
        bucket.scheduledDue += Number(p.amount || 0);
      }
    });

    lenderData.lenders.forEach((item) => {
      if (!item.is_completed) {
        const dueKey = String(item.next_due_date || '').slice(0, 7);
        const bucket = index.get(dueKey);
        if (bucket) bucket.scheduledDue += Number(item.monthly_rent || 0);
      }
    });

    return buckets;
  }, [listings, payouts, lenderData]);

  const brandShare = useMemo(() => {
    const map: Record<string, number> = {};
    const source = lenderData.lenders.length > 0 ? lenderData.lenders.map((l) => l.device) : listings;
    source.forEach((item: any) => {
      const brand = item?.brand;
      if (brand) map[brand] = (map[brand] || 0) + 1;
    });
    const total = Object.values(map).reduce((sum, value) => sum + value, 0);
    return Object.entries(map)
      .map(([brand, count]) => ({ brand, count, percentage: total ? Math.round((count / total) * 100) : 0 }))
      .sort((a, b) => b.count - a.count);
  }, [lenderData.lenders, listings]);

  const verifiedCount = useMemo(
    () => listings.filter((l) => l.box_verification_status === 'approved').length,
    [listings]
  );

  const totalDisbursed = useMemo(() => {
    const payoutApproved = payouts
      .filter((p) => p.status === 'approved' || p.status === 'completed')
      .reduce((sum, p) => sum + Number(p.amount || 0), 0);
    return Math.max(payoutApproved, Number(lenderData.stats?.total_paid_all_time || 0));
  }, [payouts, lenderData.stats]);

  const pendingPayoutAmount = useMemo(
    () => payouts.filter((p) => p.status === 'pending').reduce((sum, p) => sum + Number(p.amount || 0), 0),
    [payouts]
  );

  const funnel = [
    { label: 'Registered users', value: Number(stats?.users || 0), icon: Users, tone: 'blue' as const },
    { label: 'Devices submitted', value: Number(stats?.listings || listings.length || 0), icon: Smartphone, tone: 'violet' as const },
    { label: 'Box & IMEI verified', value: verifiedCount, icon: ClipboardCheck, tone: 'emerald' as const },
    { label: 'Active lender schedules', value: Number(lenderData.stats?.active_lenders || 0), icon: Wallet, tone: 'amber' as const },
  ];

  const resolveRate = support?.total_tickets
    ? Math.round((Number(support.resolved_tickets || 0) / Number(support.total_tickets)) * 100)
    : 0;

  const payoutMix = [
    { label: 'Total disbursed to lenders', value: totalDisbursed, tone: 'emerald' as const },
    { label: 'Pending payout approvals', value: pendingPayoutAmount, tone: 'amber' as const },
    { label: 'Monthly commitment run-rate', value: Number(lenderData.stats?.total_monthly_liability || 0), tone: 'blue' as const },
  ];

  function exportReport() {
    const rows: string[][] = [
      ['metric', 'value'],
      ['registered_users', String(stats?.users || 0)],
      ['devices_submitted', String(stats?.listings || listings.length || 0)],
      ['devices_verified', String(verifiedCount)],
      ['active_lender_commitments', String(lenderData.stats?.active_lenders || 0)],
      ['monthly_payout_liability', String(lenderData.stats?.total_monthly_liability || 0)],
      ['total_disbursed_to_lenders', String(totalDisbursed)],
      ['pending_payout_approvals', String(pendingPayoutAmount)],
      ['overdue_lender_dues', String(lenderData.stats?.overdue_count || 0)],
      [],
      ['month', 'disbursed', 'scheduled_due', 'devices_submitted'],
      ...monthly.map((row) => [row.label, String(row.disbursed), String(row.scheduledDue), String(row.intakeCount)]),
      [],
      ['brand', 'devices', 'share_percent'],
      ...brandShare.map((row) => [row.brand, String(row.count), String(row.percentage)]),
    ];
    const csv = rows.map((row) => row.map((value: string) => `"${String(value ?? '').replace(/"/g, '""')}"`).join(',')).join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `phonerent-intake-payout-report-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
    toast.success('Report exported', 'Device intake & lender payout report downloaded as CSV.');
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
        eyebrow="Operations analytics"
        title="Reports & Insights"
        description="Device intake volume, verification pass rates, brand portfolio and monthly lender payouts."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={() => void load(true)} disabled={refreshing} className="gap-1.5">
              <RefreshCw className={refreshing ? 'h-3.5 w-3.5 animate-spin' : 'h-3.5 w-3.5'} /> Refresh
            </Button>
            <Button size="sm" onClick={exportReport} className="gap-1.5">
              <Download className="h-3.5 w-3.5" /> Export report
            </Button>
          </>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Total paid to lenders" value={compactInr(totalDisbursed)} icon={Wallet} tone="emerald" hint="Cumulative settled rent payouts" />
        <StatCard label="Monthly payout liability" value={compactInr(Number(lenderData.stats?.total_monthly_liability || 0))} icon={TrendingUp} tone="blue" hint={`${Number(lenderData.stats?.active_lenders || 0)} active commitments`} />
        <StatCard label="Verified devices" value={verifiedCount.toLocaleString('en-IN')} icon={ClipboardCheck} tone="violet" hint={`Of ${listings.length} total submissions`} />
        <StatCard label="Due / overdue payouts" value={Number(lenderData.stats?.overdue_count || 0).toLocaleString('en-IN')} icon={Smartphone} tone="amber" hint={`${Number(lenderData.stats?.due_soon_count || 0)} due within 5 days`} />
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader className="flex flex-row items-start justify-between border-b border-slate-100 pb-4">
            <div>
              <CardTitle className="text-base">Monthly lender disbursements</CardTitle>
              <p className="mt-0.5 text-xs text-slate-500">Settled payouts versus upcoming monthly dues over the last six months</p>
            </div>
            <div className="flex items-center gap-3 text-[11px] text-slate-500">
              <span className="inline-flex items-center gap-1.5"><span className="h-2 w-2 rounded-full bg-emerald-500" /> Disbursed</span>
              <span className="inline-flex items-center gap-1.5"><span className="h-2 w-2 rounded-full bg-amber-400" /> Scheduled / Pending</span>
            </div>
          </CardHeader>
          <CardContent className="h-80 pt-5">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={monthly} margin={{ top: 4, right: 8, left: -12, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" />
                <XAxis dataKey="label" stroke="#94a3b8" fontSize={11} tickLine={false} axisLine={false} />
                <YAxis stroke="#94a3b8" fontSize={10} tickLine={false} axisLine={false} tickFormatter={(value) => compactInr(Number(value))} />
                <Tooltip
                  formatter={(value: any, name: any) => [inr(value), name === 'disbursed' ? 'Disbursed' : 'Scheduled / Pending']}
                  contentStyle={{ borderRadius: 12, border: '1px solid #e2e8f0', fontSize: 12 }}
                />
                <Bar dataKey="disbursed" fill="#059669" radius={[6, 6, 0, 0]} maxBarSize={32} />
                <Bar dataKey="scheduledDue" fill="#fbbf24" radius={[6, 6, 0, 0]} maxBarSize={32} />
              </BarChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="border-b border-slate-100 pb-4">
            <CardTitle className="text-base">Device intake by brand</CardTitle>
            <p className="mt-0.5 text-xs text-slate-500">Submitted units across manufacturers</p>
          </CardHeader>
          <CardContent className="pt-4">
            {brandShare.length === 0 ? (
              <EmptyState title="No devices yet" message="Brand breakdown appears once devices are submitted." icon={PieChart} />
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
            <CardTitle className="text-base">Phone acquisition funnel</CardTitle>
            <p className="mt-0.5 text-xs text-slate-500">From user signup to active lender payout schedule</p>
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
                <div className="text-[10px] uppercase tracking-wider text-slate-500">Verification rate</div>
                <div className="mt-1 text-lg font-bold text-slate-900">
                  {listings.length ? Math.round((verifiedCount / listings.length) * 100) : 0}%
                </div>
              </div>
              <div className="rounded-xl bg-slate-50 p-3">
                <div className="text-[10px] uppercase tracking-wider text-slate-500">Submission per user</div>
                <div className="mt-1 text-lg font-bold text-slate-900">
                  {stats?.users ? Math.round((listings.length / Number(stats.users)) * 100) : 0}%
                </div>
              </div>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="border-b border-slate-100 pb-4">
            <CardTitle className="text-base">Lender payout position</CardTitle>
            <p className="mt-0.5 text-xs text-slate-500">Disbursed settlements, approvals queue and monthly obligations</p>
          </CardHeader>
          <CardContent className="space-y-4 pt-4">
            {payoutMix.map((row) => (
              <div key={row.label} className="flex items-center justify-between rounded-xl border border-slate-200 px-4 py-3">
                <div>
                  <div className="text-[11px] font-medium text-slate-500">{row.label}</div>
                  <div className="text-base font-bold text-slate-900">{inr(row.value)}</div>
                </div>
                <Badge variant={row.tone === 'emerald' ? 'success' : row.tone === 'amber' ? 'warning' : 'info'}>
                  {row.tone === 'emerald' ? 'Settled' : row.tone === 'amber' ? 'In queue' : 'Recurring'}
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
            <Button variant="outline" size="sm" onClick={() => nav('/lender-rents')} className="w-full">Open Phone Lenders</Button>
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader className="flex flex-row items-center justify-between border-b border-slate-100 pb-4">
          <div>
            <CardTitle className="text-base">Monthly intake &amp; payout summary</CardTitle>
            <p className="mt-0.5 text-xs text-slate-500">Submitted units and lender payouts by month</p>
          </div>
          <Button variant="ghost" size="sm" onClick={() => nav('/finance')}>View payout ledger</Button>
        </CardHeader>
        <CardContent className="overflow-x-auto p-0">
          <table className="w-full text-sm">
            <thead>
              <tr className="bg-slate-50/80 text-left text-[11px] uppercase tracking-wider text-slate-500">
                <th className="px-5 py-3 font-semibold">Month</th>
                <th className="px-5 py-3 font-semibold">Devices submitted</th>
                <th className="px-5 py-3 font-semibold">Payouts disbursed</th>
                <th className="px-5 py-3 text-right font-semibold">Scheduled / pending</th>
              </tr>
            </thead>
            <tbody>
              {monthly.map((row) => (
                <tr key={row.key} className="border-t border-slate-100 hover:bg-slate-50/60">
                  <td className="px-5 py-3 text-xs font-semibold text-slate-900">{row.label}</td>
                  <td className="px-5 py-3 text-xs text-slate-600">{row.intakeCount}</td>
                  <td className="px-5 py-3 text-xs font-semibold text-emerald-700">{inr(row.disbursed)}</td>
                  <td className="px-5 py-3 text-right text-xs text-amber-700">{inr(row.scheduledDue)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </CardContent>
      </Card>
    </div>
  );
}
