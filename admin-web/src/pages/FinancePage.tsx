import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Wallet, Download, Clock, Building, TrendingUp, PieChart,
  RefreshCw, AlertCircle, CheckCircle2, ArrowRight, Search
} from 'lucide-react';
import { api } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { emitLocalSync, onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';
import { useToast } from '@/components/ui/Toast';

type Payout = {
  id: string;
  lender_id: string;
  amount: number | string;
  status: string;
  gateway_ref?: string | null;
  created_at: string;
  lender_name?: string;
  lender_email?: string;
  lender_phone?: string;
  lender_user_code?: string;
  upi_id?: string | null;
  bank_account_no?: string | null;
  ifsc_code?: string | null;
  account_holder_name?: string | null;
};

type LenderCommitment = {
  id: string;
  monthly_rent: number;
  paid_installments: number;
  contract_months: number;
  total_paid_so_far: number;
  is_overdue: boolean;
  is_due_today: boolean;
  is_due_soon: boolean;
  is_completed: boolean;
  device: {
    brand: string;
    model: string;
  };
};

type LenderRentStats = {
  total_lenders: number;
  active_lenders: number;
  overdue_count: number;
  due_soon_count: number;
  completed_count: number;
  total_monthly_liability: number;
  total_paid_all_time: number;
};

const inr = (n: number | string | null | undefined) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

const escapeCell = (value: unknown) => {
  const text = String(value ?? '');
  return /[",\r\n]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text;
};

export function FinancePage() {
  const nav = useNavigate();
  const toast = useToast();
  const [activeTab, setActiveTab] = useState<'payouts' | 'commitments'>('payouts');

  const [payouts, setPayouts] = useState<Payout[]>([]);
  const [payoutLoading, setPayoutLoading] = useState(true);
  const [payoutQuery, setPayoutQuery] = useState('');
  const [payoutStatusFilter, setPayoutStatusFilter] = useState('all');
  const [selectedPayout, setSelectedPayout] = useState<Payout | null>(null);
  const [utrRef, setUtrRef] = useState('');
  const [processingPayout, setProcessingPayout] = useState(false);
  const [payoutSuccess, setPayoutSuccess] = useState('');

  const [commitments, setCommitments] = useState<LenderCommitment[]>([]);
  const [lenderStats, setLenderStats] = useState<LenderRentStats | null>(null);

  const refreshFinance = useCallback(async (silent = false) => {
    if (!silent) setPayoutLoading(true);
    try {
      const [payoutsRes, lenderRes] = await Promise.all([
        api.get('/api/v1/admin/payouts').catch(() => ({ data: [] })),
        api.get('/api/v1/admin/lender-rents').catch(() => ({ data: { lenders: [], stats: null } })),
      ]);
      setPayouts(Array.isArray(payoutsRes.data) ? payoutsRes.data : []);
      setCommitments(Array.isArray(lenderRes.data?.lenders) ? lenderRes.data.lenders : []);
      setLenderStats(lenderRes.data?.stats || null);
    } finally {
      if (!silent) setPayoutLoading(false);
    }
  }, []);

  useEffect(() => {
    void refreshFinance(false);
  }, [refreshFinance]);

  usePoll(() => refreshFinance(true), [refreshFinance], { interval: 30000 });

  useEffect(() => {
    const offs = [
      onSyncEvent(SYNC_EVENTS.paymentUpdated, () => { void refreshFinance(true); }),
      onSyncEvent(SYNC_EVENTS.listingUpdated, () => { void refreshFinance(true); }),
      onSyncEvent(SYNC_EVENTS.dashboardInvalidated, () => { void refreshFinance(true); }),
    ];
    return () => { offs.forEach((off) => off()); };
  }, [refreshFinance]);

  const filteredPayouts = useMemo(() => {
    const q = payoutQuery.trim().toLowerCase();
    return payouts.filter((p) => {
      if (payoutStatusFilter !== 'all' && p.status !== payoutStatusFilter) return false;
      if (!q) return true;
      return (
        p.id?.toLowerCase().includes(q) ||
        p.lender_name?.toLowerCase().includes(q) ||
        p.lender_email?.toLowerCase().includes(q) ||
        p.lender_user_code?.toLowerCase().includes(q) ||
        p.upi_id?.toLowerCase().includes(q) ||
        p.gateway_ref?.toLowerCase().includes(q)
      );
    });
  }, [payouts, payoutQuery, payoutStatusFilter]);

  const stats = useMemo(() => {
    const pendingList = payouts.filter((p) => p.status === 'pending');
    const approvedList = payouts.filter((p) => p.status === 'approved' || p.status === 'completed');
    const pendingAmount = pendingList.reduce((sum, p) => sum + Number(p.amount || 0), 0);
    const settledAmount = approvedList.reduce((sum, p) => sum + Number(p.amount || 0), 0);
    return {
      monthlyLiability: lenderStats?.total_monthly_liability ?? 0,
      activeLenders: lenderStats?.active_lenders ?? 0,
      overdueCount: lenderStats?.overdue_count ?? 0,
      totalDisbursed: Math.max(settledAmount, lenderStats?.total_paid_all_time ?? 0),
      pendingCount: pendingList.length,
      pendingAmount,
    };
  }, [payouts, lenderStats]);

  const brandShare = useMemo(() => {
    const counts = new Map<string, { count: number; monthlyLiability: number }>();
    for (const c of commitments) {
      const brand = c.device?.brand || 'Other';
      const prev = counts.get(brand) || { count: 0, monthlyLiability: 0 };
      prev.count += 1;
      if (!c.is_completed) prev.monthlyLiability += Number(c.monthly_rent || 0);
      counts.set(brand, prev);
    }
    const total = commitments.length || 1;
    return Array.from(counts.entries())
      .map(([brand, info]) => ({
        brand,
        count: info.count,
        monthlyLiability: info.monthlyLiability,
        percentage: Math.round((info.count / total) * 100),
      }))
      .sort((a, b) => b.count - a.count);
  }, [commitments]);

  async function handleProcessPayout(status: 'approved' | 'rejected') {
    if (!selectedPayout) return;
    setProcessingPayout(true);
    setPayoutSuccess('');
    try {
      await api.post(`/api/v1/admin/payouts/${selectedPayout.id}/process`, {
        status,
        note: utrRef.trim() || `UPI/IMPS Ref: TXN${Date.now().toString().slice(-8)}`,
      });
      setPayoutSuccess(`Payout marked as ${status}!`);
      toast.success(`Payout ${status}`, 'Lender payout ledger updated.');
      emitLocalSync(SYNC_EVENTS.paymentUpdated, { entity: 'payout', id: selectedPayout.id });
      setTimeout(() => {
        setSelectedPayout(null);
        setUtrRef('');
        setPayoutSuccess('');
        void refreshFinance(true);
      }, 800);
    } catch (e: any) {
      toast.error('Failed to process payout', e?.response?.data?.error || 'Could not update payout');
    } finally {
      setProcessingPayout(false);
    }
  }

  function exportPayoutsCsv() {
    const header = ['Payout ID', 'Lender Name', 'User Code', 'Email', 'Amount (INR)', 'UPI / Account', 'Status', 'Gateway / UTR Ref', 'Created At'];
    const rows = filteredPayouts.map((p) => [
      p.id || '',
      p.lender_name || '',
      p.lender_user_code || '',
      p.lender_email || '',
      Number(p.amount || 0),
      p.upi_id || p.bank_account_no || '',
      p.status || '',
      p.gateway_ref || '',
      p.created_at || '',
    ]);
    const csv = [header.map(escapeCell).join(','), ...rows.map((r) => r.map(escapeCell).join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent_lender_payouts_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="bg-gradient-to-r from-slate-900 via-slate-800 to-emerald-950 p-6 rounded-2xl text-white shadow-xl flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
        <div>
          <div className="inline-flex items-center gap-2 px-2.5 py-1 rounded-full bg-emerald-500/20 text-emerald-400 text-xs font-semibold mb-2">
            <Wallet className="w-3.5 h-3.5" /> Lender Disbursements &amp; Payout Treasury
          </div>
          <h1 className="text-2xl font-bold tracking-tight">Lender Payouts &amp; Settlement Ledger</h1>
          <p className="text-slate-300 text-xs mt-1 max-w-2xl">
            Track monthly rent payout commitments to smartphone owners, settle UPI/bank disbursement requests, and export settlement logs.
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={() => { void refreshFinance(false); }}
            className="text-white border-slate-700 bg-slate-800/80 hover:bg-slate-700 gap-1.5"
          >
            <RefreshCw className="w-3.5 h-3.5" /> Refresh
          </Button>
          <Button
            size="sm"
            onClick={exportPayoutsCsv}
            disabled={!filteredPayouts.length}
            className="bg-emerald-500 hover:bg-emerald-600 text-slate-950 font-bold gap-1.5"
          >
            <Download className="w-3.5 h-3.5" /> Export Payouts CSV
          </Button>
        </div>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <Card className="border-emerald-100 bg-gradient-to-br from-white to-emerald-50/30">
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Total Disbursed to Lenders</div>
              <div className="text-2xl font-black text-emerald-700 mt-0.5">{inr(stats.totalDisbursed)}</div>
              <div className="text-[10px] text-emerald-600 font-semibold mt-1">Approved Settlements</div>
            </div>
            <div className="p-2.5 bg-emerald-100 rounded-xl text-emerald-700">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card className="border-indigo-100 bg-gradient-to-br from-white to-indigo-50/30">
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Monthly Payout Commitment</div>
              <div className="text-2xl font-black text-indigo-700 mt-0.5">{inr(stats.monthlyLiability)}</div>
              <div className="text-[10px] text-indigo-600 font-semibold mt-1">
                {stats.activeLenders} Active Phone Lenders
              </div>
            </div>
            <div className="p-2.5 bg-indigo-100 rounded-xl text-indigo-700">
              <TrendingUp className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card className="border-amber-100 bg-gradient-to-br from-white to-amber-50/30">
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Pending Payout Requests</div>
              <div className="text-2xl font-black text-amber-700 mt-0.5">{stats.pendingCount}</div>
              <div className="text-[10px] text-amber-700 font-semibold mt-1">
                {inr(stats.pendingAmount)} awaiting approval
              </div>
            </div>
            <div className="p-2.5 bg-amber-100 rounded-xl text-amber-700">
              <Clock className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card
          onClick={() => nav('/lender-rents')}
          className={`cursor-pointer transition-all hover:shadow-md ${
            stats.overdueCount > 0 ? 'border-rose-300 bg-rose-50/40' : 'border-slate-200'
          }`}
        >
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Due Today / Overdue Rents</div>
              <div className={`text-2xl font-black mt-0.5 ${stats.overdueCount > 0 ? 'text-rose-600' : 'text-slate-900'}`}>
                {stats.overdueCount}
              </div>
              <div className="text-[10px] text-slate-600 font-semibold mt-1 flex items-center gap-1">
                Open Phone Lenders <ArrowRight className="w-3 h-3" />
              </div>
            </div>
            <div className={`p-2.5 rounded-xl ${stats.overdueCount > 0 ? 'bg-rose-100 text-rose-600' : 'bg-slate-100 text-slate-600'}`}>
              <AlertCircle className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Tabs */}
      <div className="flex border-b border-slate-200">
        <button
          onClick={() => setActiveTab('payouts')}
          className={`px-5 py-3 text-sm font-semibold border-b-2 transition-all flex items-center gap-2 ${
            activeTab === 'payouts' ? 'border-emerald-600 text-emerald-700' : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          <Building className="w-4 h-4" /> Payout Requests &amp; Ledger ({payouts.length})
          {stats.pendingCount > 0 && (
            <span className="px-1.5 py-0.5 text-[10px] font-bold rounded-full bg-amber-100 text-amber-800">
              {stats.pendingCount}
            </span>
          )}
        </button>

        <button
          onClick={() => setActiveTab('commitments')}
          className={`px-5 py-3 text-sm font-semibold border-b-2 transition-all flex items-center gap-2 ${
            activeTab === 'commitments' ? 'border-emerald-600 text-emerald-700' : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          <PieChart className="w-4 h-4" /> Monthly Commitments Breakdown ({commitments.length})
        </button>
      </div>

      {/* TAB 1: PAYOUT REQUESTS & SETTLEMENTS */}
      {activeTab === 'payouts' && (
        <div className="space-y-4">
          <Card>
            <CardContent className="p-4 flex flex-col sm:flex-row gap-3 items-center justify-between">
              <div className="relative flex-1 w-full">
                <Search className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
                <Input
                  placeholder="Search by lender name, email, UPI ID, or UTR reference..."
                  value={payoutQuery}
                  onChange={(e) => setPayoutQuery(e.target.value)}
                  className="pl-9"
                />
              </div>
              <select
                value={payoutStatusFilter}
                onChange={(e) => setPayoutStatusFilter(e.target.value)}
                className="h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
              >
                <option value="all">All Statuses</option>
                <option value="pending">Pending</option>
                <option value="approved">Approved / Settled</option>
                <option value="rejected">Rejected</option>
              </select>
            </CardContent>
          </Card>

          <Card>
            <CardContent className="p-0">
              {payoutLoading ? (
                <div className="p-8 text-center text-slate-500 text-sm">Loading lender payouts...</div>
              ) : !filteredPayouts.length ? (
                <div className="p-8 text-center text-slate-500 text-sm">
                  No payout records found. Monthly disbursements recorded in Phone Lenders or payout requests appear here.
                </div>
              ) : (
                <div className="overflow-x-auto">
                  <Table>
                    <thead>
                      <tr>
                        <Th>Payout ID</Th>
                        <Th>Lender Name &amp; Code</Th>
                        <Th>Rent Amount</Th>
                        <Th>Settlement Channel</Th>
                        <Th>Status</Th>
                        <Th>Date</Th>
                        <Th className="text-right">UTR / Action</Th>
                      </tr>
                    </thead>
                    <tbody>
                      {filteredPayouts.map((p) => (
                        <tr key={p.id} className="hover:bg-slate-50">
                          <Td className="font-mono text-xs">{p.id.slice(0, 8)}...</Td>
                          <Td>
                            <div className="font-bold text-slate-900">{p.lender_name || 'Lender'}</div>
                            <div className="text-xs text-slate-500">{p.lender_user_code || p.lender_email}</div>
                          </Td>
                          <Td className="font-bold text-emerald-700">{inr(p.amount)}</Td>
                          <Td className="font-mono text-xs">{p.upi_id || p.bank_account_no || 'Not provided'}</Td>
                          <Td>
                            <Badge variant={p.status === 'approved' || p.status === 'completed' ? 'success' : p.status === 'pending' ? 'warning' : 'danger'}>
                              {p.status.toUpperCase()}
                            </Badge>
                          </Td>
                          <Td className="text-xs text-slate-600">{p.created_at?.slice(0, 10)}</Td>
                          <Td className="text-right">
                            {p.status === 'pending' ? (
                              <Button size="sm" onClick={() => setSelectedPayout(p)} className="bg-emerald-600 hover:bg-emerald-700">
                                Disburse
                              </Button>
                            ) : (
                              <span className="text-xs text-slate-500 font-mono">{p.gateway_ref || 'SETTLED'}</span>
                            )}
                          </Td>
                        </tr>
                      ))}
                    </tbody>
                  </Table>
                </div>
              )}
            </CardContent>
          </Card>
        </div>
      )}

      {/* TAB 2: MONTHLY COMMITMENTS BREAKDOWN */}
      {activeTab === 'commitments' && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <Card className="p-5 space-y-4">
            <div className="flex items-center justify-between border-b pb-3">
              <div className="flex items-center gap-2 font-bold text-slate-900 text-sm">
                <PieChart className="w-4 h-4 text-emerald-600" />
                Active Lender Fleet by Brand
              </div>
              <Badge variant="outline">{commitments.length} Units</Badge>
            </div>

            {brandShare.length === 0 ? (
              <div className="py-8 text-center text-xs text-slate-500">
                No verified user-lent devices yet. Approved devices from Device Verification will summarize here.
              </div>
            ) : (
              <div className="space-y-3.5">
                {brandShare.map((b) => (
                  <div key={b.brand} className="space-y-1">
                    <div className="flex justify-between text-xs font-semibold">
                      <span className="text-slate-800">{b.brand}</span>
                      <span className="text-slate-600">
                        {b.count} devices • {inr(b.monthlyLiability)}/mo ({b.percentage}%)
                      </span>
                    </div>
                    <div className="w-full bg-slate-100 rounded-full h-2 overflow-hidden">
                      <div className="h-full rounded-full bg-emerald-600" style={{ width: `${b.percentage}%` }} />
                    </div>
                  </div>
                ))}
              </div>
            )}
          </Card>

          <Card className="p-5 space-y-4">
            <div className="flex items-center justify-between border-b pb-3">
              <div className="flex items-center gap-2 font-bold text-slate-900 text-sm">
                <Wallet className="w-4 h-4 text-indigo-600" />
                Disbursement Schedule Health
              </div>
              <Button size="sm" variant="outline" onClick={() => nav('/lender-rents')} className="gap-1.5 text-xs">
                Manage Monthly Payouts <ArrowRight className="w-3.5 h-3.5" />
              </Button>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div className="p-3.5 bg-rose-50/70 rounded-xl border border-rose-200">
                <div className="text-[11px] text-rose-700 font-semibold">Overdue / Due Today</div>
                <div className="text-2xl font-black text-rose-700 mt-1">{lenderStats?.overdue_count ?? 0}</div>
              </div>
              <div className="p-3.5 bg-amber-50/70 rounded-xl border border-amber-200">
                <div className="text-[11px] text-amber-700 font-semibold">Due Within 5 Days</div>
                <div className="text-2xl font-black text-amber-700 mt-1">{lenderStats?.due_soon_count ?? 0}</div>
              </div>
              <div className="p-3.5 bg-emerald-50/70 rounded-xl border border-emerald-200">
                <div className="text-[11px] text-emerald-700 font-semibold">Paid Across Schedules</div>
                <div className="text-2xl font-black text-emerald-700 mt-1">{inr(lenderStats?.total_paid_all_time ?? 0)}</div>
              </div>
              <div className="p-3.5 bg-slate-50 rounded-xl border border-slate-200">
                <div className="text-[11px] text-slate-600 font-semibold">Completed Commitments</div>
                <div className="text-2xl font-black text-slate-900 mt-1">{lenderStats?.completed_count ?? 0}</div>
              </div>
            </div>
          </Card>
        </div>
      )}

      {/* Disburse Payout Modal */}
      {selectedPayout && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl space-y-4 my-8">
            <div className="flex items-center justify-between border-b pb-3">
              <h3 className="text-lg font-bold text-slate-900">Authorize Lender Disbursement</h3>
              <button onClick={() => setSelectedPayout(null)} className="text-slate-400 hover:text-slate-600 text-xl font-bold">
                ×
              </button>
            </div>

            {payoutSuccess && (
              <div className="p-3 bg-emerald-50 text-emerald-800 rounded-lg text-xs font-medium border border-emerald-200">
                {payoutSuccess}
              </div>
            )}

            <div className="p-3.5 bg-slate-50 border rounded-xl space-y-1.5 text-xs">
              <div>Lender: <strong>{selectedPayout.lender_name}</strong> ({selectedPayout.lender_user_code})</div>
              <div>Disbursement Amount: <strong className="text-emerald-700 font-bold text-sm">{inr(selectedPayout.amount)}</strong></div>
              <div>Destination: <strong className="font-mono">{selectedPayout.upi_id || selectedPayout.bank_account_no || 'Not provided'}</strong></div>
            </div>

            <div className="space-y-2">
              <label className="text-xs font-semibold text-slate-700 block">
                Banking UTR / Payment Gateway Reference Number
              </label>
              <Input
                value={utrRef}
                onChange={(e) => setUtrRef(e.target.value)}
                placeholder="E.g. UPI9482019482"
                className="font-mono text-xs"
              />
            </div>

            <div className="border-t pt-4 flex justify-end gap-2">
              <Button
                variant="destructive"
                size="sm"
                disabled={processingPayout}
                onClick={() => handleProcessPayout('rejected')}
              >
                Reject Payout
              </Button>
              <Button
                size="sm"
                disabled={processingPayout}
                onClick={() => handleProcessPayout('approved')}
                className="bg-emerald-600 hover:bg-emerald-700"
              >
                {processingPayout ? 'Authorizing...' : 'Authorize Disbursement'}
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
