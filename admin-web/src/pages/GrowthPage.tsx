import { useEffect, useMemo, useState } from 'react';
import {
  CheckCircle2, Gift, RefreshCw, ShieldCheck, TrendingUp, UserPlus, Wallet,
} from 'lucide-react';
import { api } from '@/lib/api';
import { Card } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge, Table, Td, Th } from '@/components/ui/basic';
import { SearchInput, Select } from '@/components/ui/Fields';
import { EmptyState, PageHeader, StatCard, StatSkeleton, TableSkeleton, Tabs } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';

type Referral = {
  id: string;
  referrer_id: string;
  referee_id?: string | null;
  code: string;
  status: string;
  reward_amount: number | string;
  created_at: string;
  referrer_name?: string;
  referrer_email?: string;
  referee_name?: string;
  referee_email?: string;
};

type ReferralSummary = { total: number; pending: number; completed: number; reward_liability: number };

type Policy = {
  id: string;
  contract_id: string;
  status: string;
  coverage_amount: number | string;
  premium_amount: number | string;
  created_at: string;
  brand?: string;
  model?: string;
  imei?: string;
  renter_name?: string;
  lender_name?: string;
  contract_status?: string;
};

type InsuranceSummary = { total: number; active: number; coverage: number; premium: number };

const inr = (value: number | string | null | undefined) =>
  '₹' + Number(value || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

const fmt = (value?: string | null) =>
  value ? new Date(value).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }) : '—';

const referralVariant = (status: string): 'success' | 'warning' | 'danger' | 'default' => {
  if (['completed', 'rewarded', 'paid'].includes(status)) return 'success';
  if (status === 'cancelled') return 'danger';
  if (status === 'pending') return 'warning';
  return 'default';
};

const policyVariant = (status: string): 'success' | 'warning' | 'danger' | 'info' | 'default' => {
  if (status === 'active') return 'success';
  if (status === 'claimed') return 'info';
  if (status === 'expired') return 'warning';
  if (status === 'cancelled') return 'danger';
  return 'default';
};

export function GrowthPage() {
  const toast = useToast();
  const [tab, setTab] = useState<'referrals' | 'insurance'>('referrals');
  const [referrals, setReferrals] = useState<Referral[]>([]);
  const [referralSummary, setReferralSummary] = useState<ReferralSummary | null>(null);
  const [policies, setPolicies] = useState<Policy[]>([]);
  const [insuranceSummary, setInsuranceSummary] = useState<InsuranceSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [query, setQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [working, setWorking] = useState<string | null>(null);

  async function load(silent = false) {
    if (silent) setRefreshing(true);
    else setLoading(true);
    const [referralsRes, insuranceRes] = await Promise.all([
      api.get('/api/v1/admin/referrals').catch(() => ({ data: null })),
      api.get('/api/v1/admin/insurance').catch(() => ({ data: null })),
    ]);
    if (Array.isArray(referralsRes.data)) {
      setReferrals(referralsRes.data);
      setReferralSummary(null);
    } else {
      setReferrals(Array.isArray(referralsRes.data?.referrals) ? referralsRes.data.referrals : []);
      setReferralSummary(referralsRes.data?.summary || null);
    }
    if (Array.isArray(insuranceRes.data)) {
      setPolicies(insuranceRes.data);
      setInsuranceSummary(null);
    } else {
      setPolicies(Array.isArray(insuranceRes.data?.policies) ? insuranceRes.data.policies : []);
      setInsuranceSummary(insuranceRes.data?.summary || null);
    }
    setLoading(false);
    setRefreshing(false);
  }

  useEffect(() => {
    load();
  }, []);

  const referralStats = useMemo(() => {
    const total = referralSummary?.total ?? referrals.length;
    const pending = referralSummary?.pending ?? referrals.filter((item) => item.status === 'pending').length;
    const completed = referralSummary?.completed ?? referrals.filter((item) => ['completed', 'rewarded', 'paid'].includes(item.status)).length;
    const liability = referralSummary?.reward_liability ?? referrals.filter((item) => item.status === 'pending').reduce((sum, item) => sum + Number(item.reward_amount || 0), 0);
    return { total, pending, completed, liability };
  }, [referrals, referralSummary]);

  const insuranceStats = useMemo(() => {
    const total = insuranceSummary?.total ?? policies.length;
    const active = insuranceSummary?.active ?? policies.filter((item) => item.status === 'active').length;
    const coverage = insuranceSummary?.coverage ?? policies.filter((item) => item.status === 'active').reduce((sum, item) => sum + Number(item.coverage_amount || 0), 0);
    const premium = insuranceSummary?.premium ?? policies.filter((item) => item.status === 'active').reduce((sum, item) => sum + Number(item.premium_amount || 0), 0);
    return { total, active, coverage, premium };
  }, [policies, insuranceSummary]);

  const filteredReferrals = useMemo(() => {
    const term = query.trim().toLowerCase();
    return referrals.filter((item) => {
      if (statusFilter !== 'all' && item.status !== statusFilter) return false;
      if (!term) return true;
      return [item.referrer_name, item.referrer_email, item.referee_name, item.referee_email, item.code]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(term));
    });
  }, [referrals, query, statusFilter]);

  const filteredPolicies = useMemo(() => {
    const term = query.trim().toLowerCase();
    return policies.filter((item) => {
      if (statusFilter !== 'all' && item.status !== statusFilter) return false;
      if (!term) return true;
      return [item.brand, item.model, item.renter_name, item.lender_name, item.imei, item.contract_id]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(term));
    });
  }, [policies, query, statusFilter]);

  async function updateReferral(id: string, status: string) {
    setWorking(id);
    try {
      await api.patch(`/api/v1/admin/referrals/${id}`, { status });
      setReferrals((prev) => prev.map((item) => (item.id === id ? { ...item, status } : item)));
      toast.success('Referral updated', `Reward marked as ${status}.`);
    } catch (error: any) {
      toast.error('Could not update referral', error?.response?.data?.error || 'Please try again.');
    } finally {
      setWorking(null);
    }
  }

  async function updatePolicy(id: string, status: string) {
    setWorking(id);
    try {
      await api.patch(`/api/v1/admin/insurance/${id}`, { status });
      setPolicies((prev) => prev.map((item) => (item.id === id ? { ...item, status } : item)));
      toast.success('Policy updated', `Protection policy is now ${status}.`);
    } catch (error: any) {
      toast.error('Could not update policy', error?.response?.data?.error || 'Please try again.');
    } finally {
      setWorking(null);
    }
  }

  if (loading) {
    return (
      <div className="space-y-5">
        <StatSkeleton count={4} />
        <Card><TableSkeleton rows={7} /></Card>
      </div>
    );
  }

  return (
    <div className="space-y-5">
      <PageHeader
        eyebrow="Finance & growth"
        title="Growth, Referrals & Protection"
        description="Reward organic acquisition and monitor device protection coverage attached to active rentals."
        actions={
          <Button variant="outline" size="sm" onClick={() => load(true)} disabled={refreshing} className="gap-1.5">
            <RefreshCw className={refreshing ? 'h-3.5 w-3.5 animate-spin' : 'h-3.5 w-3.5'} /> Refresh
          </Button>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Referral conversions" value={referralStats.completed} icon={UserPlus} tone="emerald" hint={`${referralStats.total} total referral sign-ups`} />
        <StatCard label="Reward liability" value={inr(referralStats.liability)} icon={Gift} tone="amber" hint={`${referralStats.pending} rewards pending approval`} />
        <StatCard label="Active protection" value={insuranceStats.active} icon={ShieldCheck} tone="blue" hint={`${insuranceStats.total} policies issued overall`} />
        <StatCard label="Coverage in force" value={inr(insuranceStats.coverage)} icon={Wallet} tone="violet" hint={`${inr(insuranceStats.premium)} premium collected`} />
      </div>

      <Card>
        <div className="flex flex-col gap-3 border-b border-slate-100 p-4 xl:flex-row xl:items-center xl:justify-between">
          <Tabs
            value={tab}
            onChange={(next) => { setTab(next); setStatusFilter('all'); setQuery(''); }}
            tabs={[
              { id: 'referrals', label: 'Referral programme', count: referrals.length },
              { id: 'insurance', label: 'Device protection', count: policies.length },
            ]}
          />
          <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
            <SearchInput
              className="sm:w-64"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder={tab === 'referrals' ? 'Search referrer, referee or code…' : 'Search device, renter or policy…'}
            />
            <Select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)} className="w-36">
              <option value="all">All statuses</option>
              {tab === 'referrals' ? (
                <>
                  <option value="pending">Pending</option>
                  <option value="completed">Completed</option>
                  <option value="cancelled">Cancelled</option>
                </>
              ) : (
                <>
                  <option value="active">Active</option>
                  <option value="claimed">Claimed</option>
                  <option value="expired">Expired</option>
                  <option value="cancelled">Cancelled</option>
                </>
              )}
            </Select>
          </div>
        </div>

        {tab === 'referrals' ? (
          filteredReferrals.length === 0 ? (
            <EmptyState
              title="No referrals found"
              message="Referral conversions will appear here once users invite friends and redeem codes."
              icon={UserPlus}
            />
          ) : (
            <div className="overflow-x-auto">
              <Table>
                <thead>
                  <tr>
                    <Th>Referrer</Th>
                    <Th>Referred user</Th>
                    <Th>Code</Th>
                    <Th>Reward</Th>
                    <Th>Status</Th>
                    <Th>Created</Th>
                    <Th className="text-right">Action</Th>
                  </tr>
                </thead>
                <tbody>
                  {filteredReferrals.map((referral) => (
                    <tr key={referral.id} className="transition-colors hover:bg-slate-50/70">
                      <Td>
                        <div className="text-xs font-semibold text-slate-900">{referral.referrer_name || 'User'}</div>
                        <div className="text-[11px] text-slate-500">{referral.referrer_email || '—'}</div>
                      </Td>
                      <Td>
                        <div className="text-xs font-medium text-slate-800">{referral.referee_name || 'Not redeemed yet'}</div>
                        <div className="text-[11px] text-slate-500">{referral.referee_email || '—'}</div>
                      </Td>
                      <Td><span className="rounded bg-slate-100 px-2 py-1 font-mono text-[10px] text-slate-600">{referral.code?.slice(0, 12)}</span></Td>
                      <Td><span className="text-xs font-bold text-slate-900">{inr(referral.reward_amount)}</span></Td>
                      <Td><Badge variant={referralVariant(referral.status)}>{referral.status}</Badge></Td>
                      <Td><span className="text-[11px] text-slate-500">{fmt(referral.created_at)}</span></Td>
                      <Td className="text-right">
                        {referral.status === 'pending' ? (
                          <Button size="sm" onClick={() => updateReferral(referral.id, 'completed')} disabled={working === referral.id} className="gap-1">
                            <CheckCircle2 className="h-3.5 w-3.5" /> Approve
                          </Button>
                        ) : (
                          <Button size="sm" variant="ghost" onClick={() => updateReferral(referral.id, 'cancelled')} disabled={working === referral.id} className="text-rose-600 hover:bg-rose-50">
                            Cancel
                          </Button>
                        )}
                      </Td>
                    </tr>
                  ))}
                </tbody>
              </Table>
            </div>
          )
        ) : filteredPolicies.length === 0 ? (
          <EmptyState
            title="No protection policies"
            message="Renters can opt into device protection on active contracts; policies will surface here."
            icon={ShieldCheck}
          />
        ) : (
          <div className="overflow-x-auto">
            <Table>
              <thead>
                <tr>
                  <Th>Device</Th>
                  <Th>Parties</Th>
                  <Th>Coverage</Th>
                  <Th>Premium</Th>
                  <Th>Status</Th>
                  <Th>Issued</Th>
                  <Th className="text-right">Action</Th>
                </tr>
              </thead>
              <tbody>
                {filteredPolicies.map((policy) => (
                  <tr key={policy.id} className="transition-colors hover:bg-slate-50/70">
                    <Td>
                      <div className="text-xs font-semibold text-slate-900">{policy.brand} {policy.model}</div>
                      <div className="font-mono text-[10px] text-slate-500">{policy.imei || policy.contract_id?.slice(0, 14)}</div>
                    </Td>
                    <Td>
                      <div className="text-[11px] text-slate-600">Renter · <span className="font-semibold text-slate-800">{policy.renter_name || '—'}</span></div>
                      <div className="text-[11px] text-slate-600">Lender · <span className="font-semibold text-slate-800">{policy.lender_name || '—'}</span></div>
                    </Td>
                    <Td><span className="text-xs font-bold text-slate-900">{inr(policy.coverage_amount)}</span></Td>
                    <Td><span className="text-xs font-medium text-slate-700">{inr(policy.premium_amount)}</span></Td>
                    <Td><Badge variant={policyVariant(policy.status)}>{policy.status}</Badge></Td>
                    <Td><span className="text-[11px] text-slate-500">{fmt(policy.created_at)}</span></Td>
                    <Td className="text-right">
                      <Select
                        value={policy.status}
                        onChange={(event) => updatePolicy(policy.id, event.target.value)}
                        disabled={working === policy.id}
                        className="ml-auto h-8 w-28 text-[11px]"
                      >
                        <option value="active">Active</option>
                        <option value="claimed">Claimed</option>
                        <option value="expired">Expired</option>
                        <option value="cancelled">Cancelled</option>
                      </Select>
                    </Td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </div>
        )}
        <div className="flex items-center justify-between border-t border-slate-100 px-4 py-3 text-[11px] text-slate-500">
          <span>
            {tab === 'referrals' ? `${filteredReferrals.length} referrals` : `${filteredPolicies.length} policies`} visible
          </span>
          <span className="inline-flex items-center gap-1.5 font-medium text-slate-400">
            <TrendingUp className="h-3.5 w-3.5" /> Growth incentives are settled from the finance ledger
          </span>
        </div>
      </Card>
    </div>
  );
}
