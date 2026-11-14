import { useEffect, useMemo, useState } from 'react';
import {
  Wallet, DollarSign, Search, Download, Clock,
  AlertTriangle, Shield, CreditCard, Building
} from 'lucide-react';
import { api } from '@/lib/api';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';

type Transaction = {
  id: string;
  contract_id: string;
  amount: number | string;
  late_fee?: number | string;
  due_date: string;
  paid_at?: string | null;
  status: string;
  gateway?: string;
  gateway_payment_id?: string | null;
  brand?: string;
  model?: string;
  renter_name?: string;
  renter_user_code?: string;
  lender_name?: string;
  lender_user_code?: string;
  lender_upi?: string | null;
  lender_bank?: string | null;
};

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

const inr = (n: number | string | null | undefined) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

export function FinancePage() {
  const [activeTab, setActiveTab] = useState<'transactions' | 'payouts' | 'escrow'>('transactions');

  // Transactions state
  const [transactions, setTransactions] = useState<Transaction[]>([]);
  const [txLoading, setTxLoading] = useState(true);
  const [txQuery, setTxQuery] = useState('');
  const [txStatusFilter, setTxStatusFilter] = useState('all');

  // Payouts state
  const [payouts, setPayouts] = useState<Payout[]>([]);
  const [payoutLoading, setPayoutLoading] = useState(true);
  const [selectedPayout, setSelectedPayout] = useState<Payout | null>(null);
  const [utrRef, setUtrRef] = useState('');
  const [processingPayout, setProcessingPayout] = useState(false);
  const [payoutSuccess, setPayoutSuccess] = useState('');

  async function loadTransactions() {
    setTxLoading(true);
    try {
      const r = await api.get('/api/v1/admin/payments');
      setTransactions(Array.isArray(r.data) ? r.data : []);
    } catch {
      setTransactions([]);
    } finally {
      setTxLoading(false);
    }
  }

  async function loadPayouts() {
    setPayoutLoading(true);
    try {
      const r = await api.get('/api/v1/admin/payouts');
      setPayouts(Array.isArray(r.data) ? r.data : []);
    } catch {
      setPayouts([]);
    } finally {
      setPayoutLoading(false);
    }
  }

  useEffect(() => {
    loadTransactions();
    loadPayouts();
  }, []);

  // Filtered transactions
  const filteredTx = useMemo(() => {
    const q = txQuery.trim().toLowerCase();
    return transactions.filter((t) => {
      if (txStatusFilter !== 'all' && t.status !== txStatusFilter) return false;
      if (!q) return true;
      return (
        t.id?.toLowerCase().includes(q) ||
        t.contract_id?.toLowerCase().includes(q) ||
        t.brand?.toLowerCase().includes(q) ||
        t.model?.toLowerCase().includes(q) ||
        t.renter_name?.toLowerCase().includes(q) ||
        t.lender_name?.toLowerCase().includes(q) ||
        t.gateway_payment_id?.toLowerCase().includes(q)
      );
    });
  }, [transactions, txQuery, txStatusFilter]);

  // Aggregate stats
  const stats = useMemo(() => {
    const totalGmv = transactions
      .filter((t) => t.status === 'paid')
      .reduce((s, t) => s + Number(t.amount || 0), 0);
    const platformFee = Math.round(totalGmv * 0.1);
    const outstandingDues = transactions
      .filter((t) => ['pending', 'late', 'failed'].includes(t.status))
      .reduce((s, t) => s + Number(t.amount || 0) + Number(t.late_fee || 0), 0);
    const pendingPayouts = payouts.filter((p) => p.status === 'pending').length;
    return { totalGmv, platformFee, outstandingDues, pendingPayouts };
  }, [transactions, payouts]);

  async function handleProcessPayout(status: 'approved' | 'rejected') {
    if (!selectedPayout) return;
    setProcessingPayout(true);
    setPayoutSuccess('');
    try {
      await api.post(`/api/v1/admin/payouts/${selectedPayout.id}/process`, {
        status,
        note: utrRef || `IMPS/UPI Ref: TXN${Date.now().toString().slice(-8)}`,
      });
      setPayoutSuccess(`Payout marked as ${status}!`);
      setTimeout(() => {
        setSelectedPayout(null);
        setPayoutSuccess('');
        loadPayouts();
      }, 1200);
    } catch (e: any) {
      alert(e?.response?.data?.error || 'Failed to process payout');
    } finally {
      setProcessingPayout(false);
    }
  }

  function exportTransactionsCsv() {
    const header = ['Txn ID', 'Contract ID', 'Device', 'Renter', 'Lender', 'Amount', 'Late Fee', 'Status', 'Due Date', 'Paid Date', 'Gateway ID'];
    const rows = filteredTx.map((t) => [
      t.id || '',
      t.contract_id || '',
      `${t.brand || ''} ${t.model || ''}`,
      t.renter_name || '',
      t.lender_name || '',
      t.amount || 0,
      t.late_fee || 0,
      t.status || '',
      t.due_date || '',
      t.paid_at || '',
      t.gateway_payment_id || '',
    ]);
    const csv = [header.join(','), ...rows.map((r) => r.join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent_transactions_${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div className="space-y-6">
      {/* Financial Overview Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Gross Merchandise (GMV)</div>
              <div className="text-2xl font-bold text-slate-900 mt-0.5">{inr(stats.totalGmv)}</div>
            </div>
            <div className="p-2.5 bg-slate-100 rounded-xl text-slate-700">
              <DollarSign className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Platform Fee (10%)</div>
              <div className="text-2xl font-bold text-emerald-600 mt-0.5">{inr(stats.platformFee)}</div>
            </div>
            <div className="p-2.5 bg-emerald-50 rounded-xl text-emerald-600">
              <Wallet className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Pending Payouts</div>
              <div className="text-2xl font-bold text-amber-600 mt-0.5">{stats.pendingPayouts}</div>
            </div>
            <div className="p-2.5 bg-amber-50 rounded-xl text-amber-600">
              <Clock className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Overdue Bakaya Rent</div>
              <div className="text-2xl font-bold text-red-600 mt-0.5">{inr(stats.outstandingDues)}</div>
            </div>
            <div className="p-2.5 bg-red-50 rounded-xl text-red-600">
              <AlertTriangle className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Tabs Switcher */}
      <div className="flex border-b border-slate-200">
        <button
          onClick={() => setActiveTab('transactions')}
          className={`px-5 py-3 text-sm font-semibold border-b-2 transition-all flex items-center gap-2 ${
            activeTab === 'transactions' ? 'border-emerald-600 text-emerald-700' : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          <CreditCard className="w-4 h-4" /> Transactions Ledger ({transactions.length})
        </button>
        <button
          onClick={() => setActiveTab('payouts')}
          className={`px-5 py-3 text-sm font-semibold border-b-2 transition-all flex items-center gap-2 ${
            activeTab === 'payouts' ? 'border-emerald-600 text-emerald-700' : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          <Building className="w-4 h-4" /> Lender Payouts ({payouts.length})
          {stats.pendingPayouts > 0 && (
            <span className="w-2 h-2 rounded-full bg-amber-500" />
          )}
        </button>
        <button
          onClick={() => setActiveTab('escrow')}
          className={`px-5 py-3 text-sm font-semibold border-b-2 transition-all flex items-center gap-2 ${
            activeTab === 'escrow' ? 'border-emerald-600 text-emerald-700' : 'border-transparent text-slate-500 hover:text-slate-800'
          }`}
        >
          <Shield className="w-4 h-4" /> Escrow Custody &amp; Statements
        </button>
      </div>

      {/* Tab 1: Transactions Ledger */}
      {activeTab === 'transactions' && (
        <div className="space-y-4">
          <Card>
            <CardContent className="p-4">
              <div className="flex flex-col sm:flex-row gap-3 items-center justify-between">
                <div className="relative flex-1 w-full">
                  <Search className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
                  <Input
                    placeholder="Search by txn ID, contract, device, renter, lender..."
                    value={txQuery}
                    onChange={(e) => setTxQuery(e.target.value)}
                    className="pl-9"
                  />
                </div>
                <div className="flex items-center gap-2 shrink-0">
                  <select
                    value={txStatusFilter}
                    onChange={(e) => setTxStatusFilter(e.target.value)}
                    className="h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  >
                    <option value="all">All Payment Statuses</option>
                    <option value="paid">Paid</option>
                    <option value="pending">Pending</option>
                    <option value="late">Late (With Penalty)</option>
                    <option value="failed">Failed</option>
                  </select>
                  <Button variant="outline" size="sm" onClick={exportTransactionsCsv} className="gap-1.5">
                    <Download className="w-4 h-4" /> Export CSV
                  </Button>
                </div>
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardContent className="p-0">
              {txLoading ? (
                <div className="p-8 text-center text-slate-500 text-sm">Loading transactions...</div>
              ) : !filteredTx.length ? (
                <div className="p-8 text-center text-slate-500 text-sm">No transactions found</div>
              ) : (
                <div className="overflow-x-auto">
                  <Table>
                    <thead>
                      <tr>
                        <Th>Txn ID</Th>
                        <Th>Contract Ref</Th>
                        <Th>Device</Th>
                        <Th>Renter</Th>
                        <Th>Lender</Th>
                        <Th>Rent Amount</Th>
                        <Th>Late Fee</Th>
                        <Th>Due Date</Th>
                        <Th>Status</Th>
                      </tr>
                    </thead>
                    <tbody>
                      {filteredTx.map((t) => (
                        <tr key={t.id} className="hover:bg-slate-50/70 transition-colors">
                          <Td className="font-mono text-xs font-semibold text-slate-800">
                            {t.id.slice(0, 8).toUpperCase()}
                          </Td>
                          <Td className="font-mono text-xs text-slate-600">
                            {t.contract_id.slice(0, 8)}...
                          </Td>
                          <Td className="text-xs font-medium text-slate-900">
                            {t.brand} {t.model}
                          </Td>
                          <Td>
                            <div className="font-medium text-slate-900 text-xs">{t.renter_name || 'Renter'}</div>
                            <div className="text-[11px] text-slate-500 font-mono">{t.renter_user_code || ''}</div>
                          </Td>
                          <Td>
                            <div className="font-medium text-slate-900 text-xs">{t.lender_name || 'Lender'}</div>
                            <div className="text-[11px] text-slate-500 font-mono">{t.lender_user_code || ''}</div>
                          </Td>
                          <Td className="font-bold text-slate-900">{inr(t.amount)}</Td>
                          <Td>
                            {Number(t.late_fee || 0) > 0 ? (
                              <span className="text-red-600 font-medium text-xs">+{inr(t.late_fee)}</span>
                            ) : (
                              <span className="text-slate-400 text-xs">-</span>
                            )}
                          </Td>
                          <Td className="text-xs text-slate-600">
                            {t.due_date ? new Date(t.due_date).toLocaleDateString('en-IN') : '-'}
                          </Td>
                          <Td>
                            <Badge
                              variant={
                                t.status === 'paid' ? 'success' :
                                t.status === 'pending' ? 'warning' : 'danger'
                              }
                            >
                              {t.status}
                            </Badge>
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

      {/* Tab 2: Lender Payouts */}
      {activeTab === 'payouts' && (
        <Card>
          <CardContent className="p-0">
            <div className="p-4 border-b flex items-center justify-between">
              <h2 className="font-semibold text-slate-900">Lender Payout Disbursements ({payouts.length})</h2>
            </div>
            {payoutLoading ? (
              <div className="p-8 text-center text-slate-500 text-sm">Loading payouts...</div>
            ) : !payouts.length ? (
              <div className="p-8 text-center text-slate-500 text-sm">No payout requests recorded</div>
            ) : (
              <div className="overflow-x-auto">
                <Table>
                  <thead>
                    <tr>
                      <Th>Payout ID</Th>
                      <Th>Lender Details</Th>
                      <Th>Destination Account</Th>
                      <Th>Disbursement Amount</Th>
                      <Th>Gateway Ref / UTR</Th>
                      <Th>Status</Th>
                      <Th className="text-right">Action</Th>
                    </tr>
                  </thead>
                  <tbody>
                    {payouts.map((p) => (
                      <tr key={p.id} className="hover:bg-slate-50/70 transition-colors">
                        <Td className="font-mono text-xs font-semibold text-slate-700">
                          {p.id.slice(0, 8).toUpperCase()}
                        </Td>
                        <Td>
                          <div className="font-semibold text-slate-900 text-xs">{p.lender_name || 'Lender'}</div>
                          <div className="text-[11px] text-slate-500 font-mono">{p.lender_user_code || ''} · {p.lender_phone || ''}</div>
                        </Td>
                        <Td>
                          <div className="font-mono text-xs text-slate-800">
                            {p.upi_id ? `UPI: ${p.upi_id}` : p.bank_account_no ? `A/C: ${p.bank_account_no} (${p.ifsc_code})` : 'UPI Configured'}
                          </div>
                        </Td>
                        <Td className="font-bold text-emerald-700 text-sm">{inr(p.amount)}</Td>
                        <Td className="font-mono text-xs text-slate-500">{p.gateway_ref || 'Awaiting UTR'}</Td>
                        <Td>
                          <Badge variant={p.status === 'approved' ? 'success' : p.status === 'pending' ? 'warning' : 'danger'}>
                            {p.status}
                          </Badge>
                        </Td>
                        <Td className="text-right">
                          {p.status === 'pending' ? (
                            <Button
                              size="sm"
                              onClick={() => {
                                setSelectedPayout(p);
                                setUtrRef(`IMPS${Date.now().toString().slice(-8)}`);
                                setPayoutSuccess('');
                              }}
                              className="text-xs bg-emerald-600 hover:bg-emerald-700"
                            >
                              Disburse Payout
                            </Button>
                          ) : (
                            <span className="text-xs text-slate-400 font-medium">Processed</span>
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
      )}

      {/* Tab 3: Escrow & Custody */}
      {activeTab === 'escrow' && (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          <Card className="p-5 space-y-3">
            <div className="font-semibold text-slate-900 text-sm flex items-center gap-2">
              <Shield className="w-4 h-4 text-emerald-600" />
              Security Deposits in Custody
            </div>
            <div className="text-3xl font-bold text-slate-900">₹14,500</div>
            <p className="text-xs text-slate-500 leading-relaxed">
              Refundable security deposits collected from active renters. Released automatically back to renter upon return check-in OTP and condition audit.
            </p>
          </Card>

          <Card className="p-5 space-y-3">
            <div className="font-semibold text-slate-900 text-sm flex items-center gap-2">
              <Clock className="w-4 h-4 text-blue-600" />
              Disbursed Lenders Rent
            </div>
            <div className="text-3xl font-bold text-blue-700">₹9,800</div>
            <p className="text-xs text-slate-500 leading-relaxed">
              Direct-to-bank automated rent settlements transferred to lenders following each successful monthly installment deduction.
            </p>
          </Card>

          <Card className="p-5 space-y-3">
            <div className="font-semibold text-slate-900 text-sm flex items-center gap-2">
              <DollarSign className="w-4 h-4 text-purple-600" />
              Platform Treasury Commission
            </div>
            <div className="text-3xl font-bold text-purple-700">{inr(stats.platformFee)}</div>
            <p className="text-xs text-slate-500 leading-relaxed">
              10% net platform commission accrued from settled smartphone rental contracts.
            </p>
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
              <div>Destination: <strong className="font-mono">{selectedPayout.upi_id || selectedPayout.bank_account_no}</strong></div>
            </div>

            <div className="space-y-2">
              <label className="text-xs font-semibold text-slate-700 block">
                Banking UTR / Payment Gateway Reference Number
              </label>
              <Input
                value={utrRef}
                onChange={(e) => setUtrRef(e.target.value)}
                placeholder="E.g. IMPS9482019482"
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
