import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Search, Download, X, CheckCircle2, XCircle, Users, ShieldCheck, ShieldAlert,
  Wallet, Smartphone, FileText, ExternalLink, Mail, Phone, CalendarClock, BadgeCheck,
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';
import { Modal } from '@/components/ui/Modal';
import { useToast } from '@/components/ui/Toast';

type AdminUser = {
  id: string;
  full_name: string;
  email: string;
  phone: string;
  role: string;
  kyc_status: string;
  is_admin: boolean;
  admin_role?: string;
  admin_permissions?: string[];
  is_banned?: boolean;
  ban_reason?: string | null;
  created_at: string;
  updated_at?: string | null;
  user_code?: string;
  upi_id?: string | null;
  bank_account_no?: string | null;
  ifsc_code?: string | null;
  account_holder_name?: string | null;
  listings_count?: number;
  contracts_as_lender?: number;
  contracts_as_renter?: number;
  rent_received?: number | string;
  rent_paid?: number | string;
  rent_due?: number | string;
  kyc_document_no?: string | null;
  kyc_document_url?: string | null;
  kyc_selfie_url?: string | null;
  kyc_verified_at?: string | null;
  kyc_rejection_reason?: string | null;
  mfa_enabled?: boolean;
};

const inr = (n: number | string | null | undefined) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 2 });

const dateTime = (d?: string | null) => (d ? new Date(d).toLocaleString('en-IN', {
  day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit',
}) : '-');

const dateOnly = (d?: string | null) => (d ? new Date(d).toLocaleDateString('en-IN', {
  day: '2-digit', month: 'short', year: 'numeric',
}) : '-');

function docUrl(url?: string | null) {
  if (!url) return null;
  if (/^https?:\/\//i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

function kycVariant(status: string): 'success' | 'warning' | 'danger' | 'default' {
  if (status === 'verified') return 'success';
  if (status === 'pending') return 'warning';
  if (status === 'rejected') return 'danger';
  return 'default';
}

function payoutAccount(u: AdminUser) {
  if (u.upi_id) return u.upi_id;
  if (u.bank_account_no) return `A/C ${u.bank_account_no}${u.ifsc_code ? ` · ${u.ifsc_code}` : ''}`;
  return null;
}

export function UsersPage() {
  const nav = useNavigate();
  const toast = useToast();
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [query, setQuery] = useState('');
  const [kycFilter, setKycFilter] = useState('all');
  const [roleFilter, setRoleFilter] = useState('all');
  const [selected, setSelected] = useState<AdminUser | null>(null);
  const [fullData, setFullData] = useState<{
    listings: any[];
    contracts: any[];
    payouts: any[];
    tickets: any[];
  } | null>(null);
  const [loadingFull, setLoadingFull] = useState(false);
  const [banTarget, setBanTarget] = useState<AdminUser | null>(null);
  const [banReason, setBanReason] = useState('Suspicious activity or violation of rental terms');
  const [banSubmitting, setBanSubmitting] = useState(false);
  const [kycRejectTarget, setKycRejectTarget] = useState<AdminUser | null>(null);
  const [kycRejectReason, setKycRejectReason] = useState('Documents unclear or mismatched — please re-upload Aadhaar/PAN and selfie');
  const [kycSubmitting, setKycSubmitting] = useState(false);

  async function openUserDrawer(u: AdminUser) {
    setSelected(u);
    setLoadingFull(true);
    setFullData(null);
    try {
      const res = await api.get(`/api/v1/admin/users/${u.id}/full`);
      setFullData(res.data);
    } catch (_) {
      setFullData({ listings: [], contracts: [], payouts: [], tickets: [] });
    } finally {
      setLoadingFull(false);
    }
  }

  async function assignRole(userId: string, role: string) {
    try {
      await api.post(`/api/v1/admin/users/${userId}/role`, { role, is_admin: true });
      setSelected((prev) => prev && prev.id === userId ? { ...prev, is_admin: true, admin_role: role } : prev);
      toast.success('Admin role assigned', `Role updated to ${role}.`);
      void load(true);
    } catch (err: any) {
      toast.error('Role update failed', err?.response?.data?.error || 'Failed to update admin role');
    }
  }

  async function revokeAdmin(userId: string) {
    try {
      await api.post(`/api/v1/admin/users/${userId}/role`, { is_admin: false, role: null });
      setSelected((prev) => prev && prev.id === userId ? { ...prev, is_admin: false, admin_role: undefined } : prev);
      toast.success('Admin access revoked');
      void load(true);
    } catch (err: any) {
      toast.error('Revoke failed', err?.response?.data?.error || 'Failed to revoke admin privileges');
    }
  }

  function openBanModal(user: AdminUser) {
    setBanTarget(user);
    setBanReason(user.ban_reason || 'Suspicious activity or violation of rental terms');
  }

  async function submitToggleBan() {
    if (!banTarget) return;
    const nextBanned = !banTarget.is_banned;
    const reason = nextBanned ? (banReason.trim() || 'Suspicious activity or violation of rental terms') : null;
    setBanSubmitting(true);
    try {
      await api.post(`/api/v1/admin/users/${banTarget.id}/ban`, { is_banned: nextBanned, reason });
      setSelected((prev) => prev && prev.id === banTarget.id ? { ...prev, is_banned: nextBanned, ban_reason: reason } : prev);
      toast.success(nextBanned ? 'User account suspended' : 'User suspension lifted');
      setBanTarget(null);
      void load(true);
    } catch (err: any) {
      toast.error('Status update failed', err?.response?.data?.error || 'Failed to update user suspension status');
    } finally {
      setBanSubmitting(false);
    }
  }

  const load = useCallback(async (silent = false) => {
    if (!silent) setLoading(true);
    setError('');
    try {
      const [u, k] = await Promise.all([
        api.get('/api/v1/admin/users'),
        api.get('/api/v1/admin/kyc/pending').catch(() => ({ data: [] })),
      ]);
      const list: AdminUser[] = Array.isArray(u.data) ? u.data : [];
      const pending: AdminUser[] = Array.isArray(k.data) ? k.data : [];
      const byId = new Map(list.map((x) => [x.id, x]));
      pending.forEach((p) => {
        const existing = byId.get(p.id);
        byId.set(p.id, existing ? { ...existing, ...p } : p);
      });
      setUsers(Array.from(byId.values()));
    } catch (e: any) {
      if (!silent) setError(e?.response?.data?.error || e.message || 'Failed to load users');
    } finally {
      if (!silent) setLoading(false);
    }
  }, []);

  useEffect(() => { void load(false); }, [load]);
  usePoll(() => load(true), [load], { interval: 25000 });
  useEffect(() => onSyncEvent(SYNC_EVENTS.dashboardInvalidated, () => { void load(true); }), [load]);

  const summary = useMemo(() => {
    const total = users.length;
    const verified = users.filter((u) => u.kyc_status === 'verified').length;
    const pending = users.filter((u) => u.kyc_status === 'pending').length;
    const admins = users.filter((u) => u.is_admin).length;
    const listings = users.reduce((s, u) => s + Number(u.listings_count || 0), 0);
    const dues = users.reduce((s, u) => s + Number(u.rent_due || 0), 0);
    return { total, verified, pending, admins, listings, dues };
  }, [users]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return users.filter((u) => {
      if (kycFilter !== 'all' && u.kyc_status !== kycFilter) return false;
      if (roleFilter !== 'all' && u.role !== roleFilter) return false;
      if (!q) return true;
      const haystack = [
        u.id, u.user_code, u.full_name, u.email, u.phone, u.role, u.kyc_status,
        u.upi_id, u.bank_account_no, u.ifsc_code, u.account_holder_name, u.kyc_document_no,
      ].filter(Boolean).join(' ').toLowerCase();
      return haystack.includes(q);
    });
  }, [users, query, kycFilter, roleFilter]);

  async function review(userId: string, status: string, reason?: string | null) {
    setKycSubmitting(true);
    try {
      await api.post(`/api/v1/admin/kyc/${userId}/review`, { status, ...(reason ? { reason } : {}) });
      setSelected((prev) => (prev && prev.id === userId ? { ...prev, kyc_status: status, kyc_rejection_reason: reason || null } : prev));
      toast.success(status === 'verified' ? 'KYC approved' : 'KYC rejected');
      if (status === 'rejected') setKycRejectTarget(null);
      void load(true);
    } catch (err: any) {
      toast.error('KYC update failed', err?.response?.data?.error || 'Could not update KYC status');
    } finally {
      setKycSubmitting(false);
    }
  }

  function exportCsv() {
    const cols: { key: keyof AdminUser; label: string }[] = [
      { key: 'user_code', label: 'User Code' },
      { key: 'id', label: 'User ID' },
      { key: 'full_name', label: 'Full Name' },
      { key: 'email', label: 'Email' },
      { key: 'phone', label: 'Phone' },
      { key: 'role', label: 'Role' },
      { key: 'is_admin', label: 'Is Admin' },
      { key: 'kyc_status', label: 'KYC Status' },
      { key: 'kyc_document_no', label: 'KYC Document No' },
      { key: 'kyc_document_url', label: 'KYC Document URL' },
      { key: 'kyc_selfie_url', label: 'KYC Selfie URL' },
      { key: 'kyc_verified_at', label: 'KYC Verified At' },
      { key: 'kyc_rejection_reason', label: 'KYC Rejection Reason' },
      { key: 'upi_id', label: 'UPI ID' },
      { key: 'bank_account_no', label: 'Bank Account No' },
      { key: 'ifsc_code', label: 'IFSC Code' },
      { key: 'account_holder_name', label: 'Account Holder Name' },
      { key: 'listings_count', label: 'Listings' },
      { key: 'contracts_as_lender', label: 'Contracts As Lender' },
      { key: 'contracts_as_renter', label: 'Contracts As Renter' },
      { key: 'rent_received', label: 'Rent Received' },
      { key: 'rent_paid', label: 'Rent Paid' },
      { key: 'rent_due', label: 'Rent Due' },
      { key: 'mfa_enabled', label: 'MFA Enabled' },
      { key: 'created_at', label: 'Created At' },
      { key: 'updated_at', label: 'Updated At' },
    ];
    const esc = (v: unknown) => `"${String(v ?? '').replace(/"/g, '""')}"`;
    const lines = [
      cols.map((c) => esc(c.label)).join(','),
      ...filtered.map((u) => cols.map((c) => esc(u[c.key])).join(',')),
    ];
    const blob = new Blob([lines.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent-users-${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
        {[
          { label: 'Total Users', value: summary.total, icon: Users, color: 'text-slate-700' },
          { label: 'Verified KYC', value: summary.verified, icon: ShieldCheck, color: 'text-emerald-600' },
          { label: 'Pending KYC', value: summary.pending, icon: ShieldAlert, color: 'text-amber-600' },
          { label: 'Admin Accounts', value: summary.admins, icon: BadgeCheck, color: 'text-indigo-600' },
          { label: 'Total Listings', value: summary.listings, icon: Smartphone, color: 'text-sky-600' },
          { label: 'Outstanding Dues', value: inr(summary.dues), icon: Wallet, color: 'text-red-600' },
        ].map((k) => (
          <Card key={k.label}><CardContent className="p-4 flex items-start justify-between">
            <div>
              <div className="text-xs text-slate-500">{k.label}</div>
              <div className={`text-xl font-bold mt-1 ${k.color}`}>{k.value}</div>
            </div>
            <k.icon className={`w-5 h-5 ${k.color}`} />
          </CardContent></Card>
        ))}
      </div>

      <Card><CardContent className="p-0">
        <div className="p-4 border-b flex flex-col lg:flex-row lg:items-center gap-3">
          <div className="flex-1">
            <h2 className="font-semibold">All Users — Full Profile Data</h2>
            <p className="text-xs text-slate-500 mt-0.5">
              Showing {filtered.length} of {users.length} users with identity, KYC, payout, listings, contracts and rent ledger.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <div className="relative">
              <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <Input
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder="Search name, email, phone, ID, UPI..."
                className="pl-9 w-64"
              />
            </div>
            <select
              value={kycFilter}
              onChange={(e) => setKycFilter(e.target.value)}
              className="h-10 rounded-md border border-slate-300 px-3 text-sm bg-white"
            >
              <option value="all">All KYC</option>
              <option value="verified">Verified</option>
              <option value="pending">Pending</option>
              <option value="rejected">Rejected</option>
            </select>
            <select
              value={roleFilter}
              onChange={(e) => setRoleFilter(e.target.value)}
              className="h-10 rounded-md border border-slate-300 px-3 text-sm bg-white"
            >
              <option value="all">All Roles</option>
              <option value="both">Both</option>
              <option value="lender">Lender</option>
              <option value="renter">Renter</option>
              <option value="admin">Admin</option>
            </select>
            <Button variant="outline" onClick={exportCsv} disabled={!filtered.length}>
              <Download className="w-4 h-4" /> Export CSV
            </Button>
            <Button variant="outline" onClick={() => void load(false)}>Refresh</Button>
          </div>
        </div>

        {error && <div className="px-4 py-3 text-sm text-red-600 bg-red-50">{error}</div>}

        <div className="overflow-auto">
          <Table>
            <thead>
              <tr>
                <Th>User</Th>
                <Th>Contact</Th>
                <Th>Role</Th>
                <Th>KYC</Th>
                <Th>Payout Account</Th>
                <Th className="text-right">Listings</Th>
                <Th className="text-right">Contracts (L / R)</Th>
                <Th className="text-right">Rent Received</Th>
                <Th className="text-right">Rent Paid</Th>
                <Th className="text-right">Dues</Th>
                <Th>Joined</Th>
                <Th></Th>
              </tr>
            </thead>
            <tbody>
              {loading && (
                <tr><Td colSpan={12} className="text-center text-slate-500 py-10">Loading users...</Td></tr>
              )}
              {!loading && !filtered.length && (
                <tr><Td colSpan={12} className="text-center text-slate-500 py-10">No users found</Td></tr>
              )}
              {!loading && filtered.map((u) => (
                <tr key={u.id} className="hover:bg-slate-50">
                  <Td>
                    <div className="font-medium flex items-center gap-2">
                      {u.full_name || 'Unnamed user'}
                      {u.is_admin && (
                        <span className={`text-[10px] font-semibold px-1.5 py-0.5 rounded ${
                          u.admin_role === 'super_admin' ? 'bg-emerald-100 text-emerald-800' :
                          u.admin_role === 'operations_admin' ? 'bg-blue-100 text-blue-800' :
                          u.admin_role === 'finance_admin' ? 'bg-purple-100 text-purple-800' :
                          u.admin_role === 'support_admin' ? 'bg-amber-100 text-amber-800' :
                          'bg-emerald-100 text-emerald-800'
                        }`}>
                          {u.admin_role === 'super_admin' ? 'Super Admin' :
                           u.admin_role === 'operations_admin' ? 'Ops Admin' :
                           u.admin_role === 'finance_admin' ? 'Finance' :
                           u.admin_role === 'support_admin' ? 'Support' : 'Admin'}
                        </span>
                      )}
                      {u.is_banned && <Badge variant="danger">SUSPENDED</Badge>}
                    </div>
                    <div className="text-xs text-slate-500 font-mono">{u.user_code || u.id.slice(0, 8)}</div>
                  </Td>
                  <Td>
                    <div className="flex items-center gap-1.5 text-slate-700"><Mail className="w-3.5 h-3.5 text-slate-400" />{u.email}</div>
                    <div className="flex items-center gap-1.5 text-xs text-slate-500 mt-0.5"><Phone className="w-3 h-3" />{u.phone || '-'}</div>
                  </Td>
                  <Td><span className="capitalize">{u.role}</span></Td>
                  <Td><Badge variant={kycVariant(u.kyc_status)}>{u.kyc_status}</Badge></Td>
                  <Td>
                    {payoutAccount(u)
                      ? <div className="text-xs"><div className="text-slate-700">{payoutAccount(u)}</div>{u.account_holder_name && <div className="text-slate-500">{u.account_holder_name}</div>}</div>
                      : <span className="text-xs text-slate-400">Not linked</span>}
                  </Td>
                  <Td className="text-right">{u.listings_count ?? 0}</Td>
                  <Td className="text-right">
                    <span className="inline-flex items-center justify-center rounded bg-slate-100 px-2 py-0.5 text-xs">
                      {u.contracts_as_lender ?? 0} / {u.contracts_as_renter ?? 0}
                    </span>
                  </Td>
                  <Td className="text-right text-emerald-700 whitespace-nowrap">{inr(u.rent_received)}</Td>
                  <Td className="text-right text-slate-700 whitespace-nowrap">{inr(u.rent_paid)}</Td>
                  <Td className={`text-right font-medium whitespace-nowrap ${Number(u.rent_due || 0) > 0 ? 'text-red-600' : 'text-slate-500'}`}>
                    {inr(u.rent_due)}
                  </Td>
                  <Td className="text-xs text-slate-500 whitespace-nowrap">{dateOnly(u.created_at)}</Td>
                  <Td>
                    <Button size="sm" variant="outline" onClick={() => openUserDrawer(u)}>View Full Data</Button>
                  </Td>
                </tr>
              ))}
            </tbody>
          </Table>
        </div>
      </CardContent></Card>

      {selected && (
        <div className="fixed inset-0 z-50 flex justify-end">
          <div className="absolute inset-0 bg-slate-900/40" onClick={() => setSelected(null)} />
          <aside className="relative w-full max-w-xl h-full bg-white shadow-2xl overflow-y-auto">
            <div className="sticky top-0 bg-white border-b px-6 py-4 flex items-start justify-between">
              <div>
                <h3 className="text-lg font-semibold flex items-center gap-2">
                  {selected.full_name || 'Unnamed user'}
                  {selected.is_admin && <Badge variant="success">admin</Badge>}
                </h3>
                <p className="text-xs text-slate-500 font-mono">{selected.user_code || selected.id}</p>
              </div>
              <button onClick={() => setSelected(null)} className="text-slate-400 hover:text-slate-700">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="p-6 space-y-6">
              <section>
                <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500 mb-3">Identity & Account</h4>
                <dl className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
                  <Detail label="Full Name" value={selected.full_name} />
                  <Detail label="Email" value={selected.email} />
                  <Detail label="Phone" value={selected.phone} />
                  <Detail label="Role" value={selected.role} />
                  <Detail label="User ID" value={selected.id} mono />
                  <Detail label="Admin" value={selected.is_admin ? 'Yes' : 'No'} />
                  <Detail label="MFA Enabled" value={selected.mfa_enabled ? 'Yes' : 'No'} />
                  <Detail label="Joined" value={dateTime(selected.created_at)} />
                  <Detail label="Last Updated" value={dateTime(selected.updated_at)} />
                </dl>
              </section>

              <section>
                <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500 mb-3">KYC Verification</h4>
                <div className="rounded-lg border p-4 space-y-3">
                  <div className="flex items-center justify-between">
                    <span className="text-sm text-slate-600">Status</span>
                    <Badge variant={kycVariant(selected.kyc_status)}>{selected.kyc_status}</Badge>
                  </div>
                  <dl className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
                    <Detail label="Document No" value={selected.kyc_document_no} />
                    <Detail label="Verified At" value={dateTime(selected.kyc_verified_at)} />
                  </dl>
                  {selected.kyc_rejection_reason && (
                    <div className="text-sm text-red-600">Rejection reason: {selected.kyc_rejection_reason}</div>
                  )}
                  <div className="flex flex-wrap gap-4 text-sm">
                    <DocLink label="View KYC Document" url={selected.kyc_document_url} />
                    <DocLink label="View KYC Selfie" url={selected.kyc_selfie_url} />
                  </div>
                  {selected.kyc_status !== 'verified' && (
                    <div className="flex gap-2 pt-1">
                      <Button size="sm" disabled={kycSubmitting} onClick={() => void review(selected.id, 'verified')}>
                        <CheckCircle2 className="w-4 h-4" /> Approve KYC
                      </Button>
                      <Button
                        size="sm"
                        variant="destructive"
                        disabled={kycSubmitting}
                        onClick={() => {
                          setKycRejectTarget(selected);
                          setKycRejectReason(selected.kyc_rejection_reason || 'Documents unclear or mismatched — please re-upload Aadhaar/PAN and selfie');
                        }}
                      >
                        <XCircle className="w-4 h-4" /> Reject KYC
                      </Button>
                    </div>
                  )}
                </div>
              </section>

              <section>
                <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500 mb-3">Payout Account</h4>
                <dl className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
                  <Detail label="UPI ID" value={selected.upi_id} />
                  <Detail label="Account Holder" value={selected.account_holder_name} />
                  <Detail label="Bank Account No" value={selected.bank_account_no} mono />
                  <Detail label="IFSC Code" value={selected.ifsc_code} mono />
                </dl>
              </section>

              <section>
                <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500 mb-3">
                  Role-Based Admin Control &amp; Account Status
                </h4>
                <div className="rounded-xl border border-slate-200 p-4 bg-slate-50 space-y-4">
                  {selected.is_banned && (
                    <div className="p-3 bg-red-50 border border-red-200 rounded-lg text-xs text-red-700">
                      <span className="font-bold">Account Suspended:</span> {selected.ban_reason || 'Administrative penalty'}
                    </div>
                  )}

                  <div className="space-y-2">
                    <label className="text-xs font-semibold text-slate-700 block">
                      Admin Access &amp; Role Delegation (RBAC)
                    </label>
                    <div className="flex flex-wrap items-center gap-2">
                      <select
                        value={selected.is_admin ? (selected.admin_role || 'operations_admin') : 'none'}
                        onChange={(e) => {
                          const val = e.target.value;
                          if (val === 'none') {
                            revokeAdmin(selected.id);
                          } else {
                            assignRole(selected.id, val);
                          }
                        }}
                        className="h-9 text-xs rounded-lg border border-slate-300 px-3 bg-white font-medium text-slate-800"
                      >
                        <option value="none">No Admin Access (Regular User)</option>
                        <option value="super_admin">Super Administrator (Full Master Control)</option>
                        <option value="operations_admin">Operations Admin (Device Verification &amp; Inventory)</option>
                        <option value="finance_admin">Finance Admin (Payouts &amp; Transactions)</option>
                        <option value="support_admin">Support Admin (KYC &amp; Disputes)</option>
                      </select>
                      {selected.is_admin && (
                        <Button size="sm" variant="outline" onClick={() => revokeAdmin(selected.id)}>
                          Revoke Admin
                        </Button>
                      )}
                    </div>
                  </div>

                  <div className="pt-2 border-t border-slate-200 flex flex-wrap gap-2">
                    <Button
                      size="sm"
                      variant={selected.is_banned ? "outline" : "destructive"}
                      onClick={() => openBanModal(selected)}
                    >
                      {selected.is_banned ? "Lift Suspension (Unban User)" : "Suspend / Ban User Account"}
                    </Button>
                    <button
                      type="button"
                      onClick={() => nav(`/support?user=${selected.id}`)}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold bg-emerald-100 text-emerald-800 hover:bg-emerald-200 transition-colors"
                    >
                      <Mail className="w-3.5 h-3.5" /> Support Conversation
                    </button>
                  </div>
                </div>
              </section>

              <section>
                <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500 mb-3">Activity & Rent Ledger</h4>
                <div className="grid grid-cols-2 gap-3">
                  <Stat label="Listings" value={selected.listings_count ?? 0} />
                  <Stat label="Contracts as Lender" value={selected.contracts_as_lender ?? 0} />
                  <Stat label="Contracts as Renter" value={selected.contracts_as_renter ?? 0} />
                  <Stat label="Rent Received" value={inr(selected.rent_received)} tone="emerald" />
                  <Stat label="Rent Paid" value={inr(selected.rent_paid)} />
                  <Stat label="Outstanding Due" value={inr(selected.rent_due)} tone={Number(selected.rent_due || 0) > 0 ? 'red' : 'slate'} />
                </div>
              </section>

              {/* User Listings & Inventory */}
              <section>
                <div className="flex items-center justify-between mb-3">
                  <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                    Smartphones Listed by User ({fullData?.listings?.length ?? 0})
                  </h4>
                </div>
                {loadingFull ? (
                  <div className="text-xs text-slate-400 py-3">Loading user listings...</div>
                ) : !fullData?.listings?.length ? (
                  <div className="text-xs text-slate-400 bg-slate-50 rounded-lg p-3 text-center">No devices listed by this user</div>
                ) : (
                  <div className="space-y-2">
                    {fullData.listings.map((l: any) => (
                      <div key={l.id} className="p-3 border rounded-xl bg-slate-50 flex items-center justify-between">
                        <div className="flex items-center gap-3">
                          <div className="w-9 h-9 rounded-lg bg-white border flex items-center justify-center overflow-hidden">
                            {l.photos?.[0] || l.box_photo_url ? (
                              <img src={docUrl(l.photos?.[0] || l.box_photo_url) || ''} alt={l.model} className="w-full h-full object-cover" />
                            ) : (
                              <Smartphone className="w-4 h-4 text-slate-400" />
                            )}
                          </div>
                          <div>
                            <div className="text-xs font-bold text-slate-900">{l.brand} {l.model}</div>
                            <div className="text-[11px] text-slate-500 font-mono">IMEI: {l.imei || '-'}</div>
                          </div>
                        </div>
                        <div className="text-right">
                          <div className="text-xs font-bold text-emerald-700">{inr(l.base_monthly_rent)}/mo</div>
                          <Badge variant={l.status === 'rented' ? 'success' : l.status === 'active' ? 'default' : 'warning'}>
                            {l.status}
                          </Badge>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </section>

              {/* User Contracts */}
              <section>
                <div className="flex items-center justify-between mb-3">
                  <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                    Rental Contracts ({fullData?.contracts?.length ?? 0})
                  </h4>
                </div>
                {loadingFull ? (
                  <div className="text-xs text-slate-400 py-3">Loading user contracts...</div>
                ) : !fullData?.contracts?.length ? (
                  <div className="text-xs text-slate-400 bg-slate-50 rounded-lg p-3 text-center">No active or historical contracts</div>
                ) : (
                  <div className="space-y-2">
                    {fullData.contracts.map((c: any) => (
                      <div key={c.id} className="p-3 border rounded-xl bg-slate-50 flex items-center justify-between">
                        <div>
                          <div className="text-xs font-bold text-slate-900">Contract #{c.id.slice(0, 8)}</div>
                          <div className="text-[11px] text-slate-500">
                            Started {dateOnly(c.start_date)} · Lock-in to {dateOnly(c.lock_in_end_date)}
                          </div>
                        </div>
                        <div className="text-right">
                          <div className="text-xs font-bold text-slate-900">{inr(c.monthly_rent)}/mo</div>
                          <Badge variant={c.status === 'active' ? 'success' : 'default'}>{c.status}</Badge>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </section>

              {/* Support Inquiries */}
              <section>
                <div className="flex items-center justify-between mb-3">
                  <h4 className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                    Customer Support Tickets ({fullData?.tickets?.length ?? 0})
                  </h4>
                </div>
                {loadingFull ? (
                  <div className="text-xs text-slate-400 py-3">Loading tickets...</div>
                ) : !fullData?.tickets?.length ? (
                  <div className="text-xs text-slate-400 bg-slate-50 rounded-lg p-3 text-center">No support tickets recorded</div>
                ) : (
                  <div className="space-y-2">
                    {fullData.tickets.map((t: any) => (
                      <div key={t.id} className="p-3 border rounded-xl bg-slate-50 flex items-center justify-between">
                        <div>
                          <div className="text-xs font-bold text-slate-900">{t.subject}</div>
                          <div className="text-[11px] text-slate-500 font-mono">#{t.id} · {dateTime(t.created_at)}</div>
                        </div>
                        <div className="text-right">
                          <Badge variant={t.status === 'resolved' ? 'success' : t.status === 'open' ? 'warning' : 'default'}>
                            {t.status}
                          </Badge>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </section>
            </div>
          </aside>
        </div>
      )}

      <Modal
        open={Boolean(banTarget)}
        onClose={() => !banSubmitting && setBanTarget(null)}
        title={banTarget?.is_banned ? 'Lift Account Suspension' : 'Suspend User Account'}
        description={banTarget?.is_banned
          ? `Reactivate "${banTarget?.full_name}" so they can sign in and rent/list again?`
          : `Enter the moderation reason for suspending "${banTarget?.full_name || ''}".`}
        variant={banTarget?.is_banned ? 'info' : 'warning'}
        size="sm"
        footer={(
          <div className="flex items-center justify-end gap-2">
            <Button variant="outline" size="sm" disabled={banSubmitting} onClick={() => setBanTarget(null)}>
              Cancel
            </Button>
            <Button
              variant={banTarget?.is_banned ? 'default' : 'destructive'}
              size="sm"
              disabled={banSubmitting}
              onClick={submitToggleBan}
            >
              {banSubmitting ? 'Saving...' : banTarget?.is_banned ? 'Lift Suspension' : 'Confirm Suspension'}
            </Button>
          </div>
        )}
      >
        {!banTarget?.is_banned && (
          <div className="space-y-2">
            <label className="text-xs font-medium text-slate-700 block">Suspension Reason</label>
            <Input
              value={banReason}
              onChange={(e) => setBanReason(e.target.value)}
              placeholder="Suspicious activity or violation of rental terms"
            />
          </div>
        )}
      </Modal>

      <Modal
        open={Boolean(kycRejectTarget)}
        onClose={() => !kycSubmitting && setKycRejectTarget(null)}
        title="Reject KYC Submission"
        description={`Provide clear feedback for "${kycRejectTarget?.full_name || ''}" on why KYC is rejected.`}
        variant="warning"
        size="sm"
        footer={(
          <div className="flex items-center justify-end gap-2">
            <Button variant="outline" size="sm" disabled={kycSubmitting} onClick={() => setKycRejectTarget(null)}>
              Cancel
            </Button>
            <Button
              variant="destructive"
              size="sm"
              disabled={kycSubmitting}
              onClick={() => kycRejectTarget && void review(kycRejectTarget.id, 'rejected', kycRejectReason.trim() || null)}
            >
              {kycSubmitting ? 'Rejecting...' : 'Reject KYC'}
            </Button>
          </div>
        )}
      >
        <div className="space-y-2">
          <label className="text-xs font-medium text-slate-700 block">Rejection Reason</label>
          <textarea
            rows={3}
            value={kycRejectReason}
            onChange={(e) => setKycRejectReason(e.target.value)}
            className="w-full rounded-lg border border-slate-300 p-2.5 text-xs focus:outline-none focus:ring-2 focus:ring-rose-500"
            placeholder="e.g. Blurry Aadhaar photo or name mismatch"
          />
        </div>
      </Modal>
    </div>
  );
}

function Detail({ label, value, mono }: { label: string; value?: string | number | null; mono?: boolean }) {
  return (
    <div>
      <dt className="text-xs text-slate-500">{label}</dt>
      <dd className={`text-slate-800 break-words ${mono ? 'font-mono text-xs' : ''}`}>{value === null || value === undefined || value === '' ? '-' : value}</dd>
    </div>
  );
}

function DocLink({ label, url }: { label: string; url?: string | null }) {
  const href = docUrl(url);
  if (!href) return <span className="text-slate-400 text-xs">{label}: not uploaded</span>;
  return (
    <a href={href} target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-1 text-emerald-600 text-xs hover:underline">
      <ExternalLink className="w-3.5 h-3.5" /> {label}
    </a>
  );
}

function Stat({ label, value, tone = 'slate' }: { label: string; value: string | number; tone?: 'slate' | 'emerald' | 'red' }) {
  const tones = { slate: 'text-slate-800', emerald: 'text-emerald-700', red: 'text-red-600' };
  return (
    <div className="rounded-lg bg-slate-50 border p-3">
      <div className="text-xs text-slate-500 flex items-center gap-1">
        {label === 'Listings' && <Smartphone className="w-3 h-3" />}
        {label.startsWith('Contracts') && <FileText className="w-3 h-3" />}
        {label.startsWith('Rent') && <Wallet className="w-3 h-3" />}
        {label.startsWith('Outstanding') && <CalendarClock className="w-3 h-3" />}
        {label}
      </div>
      <div className={`text-lg font-bold mt-1 ${tones[tone]}`}>{value}</div>
    </div>
  );
}
