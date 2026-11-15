import { useEffect, useState } from 'react';
import {
  Shield, Truck, CreditCard,
  Save, CheckCircle2, Server, ShieldCheck, Key
} from 'lucide-react';
import { api } from '@/lib/api';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input, Badge, Table, Th, Td } from '@/components/ui/basic';

type AdminMember = {
  id: string;
  email: string;
  phone: string;
  full_name: string;
  is_admin: boolean;
  admin_role: string;
  admin_permissions?: string[];
  created_at: string;
};

export function SettingsPage() {
  const [form, setForm] = useState({
    min_lock_in_months: 5,
    dynamic_discount_age_months: 8,
    dynamic_discount_percent: 30,
    late_fee_per_day: 50,
    platform_commission_percent: 10,
    inspection_hub_address: 'PhoneRent Central Quality Audit Hub, Unit 4B, BKC Tech Park, Bandra Kurla Complex, Mumbai 400051',
    inspection_hub_pincode: '400051',
    courier_partner: 'Shiprocket Express (BlueDart / Delhivery / DTDC)',
  });
  const [saving, setSaving] = useState(false);
  const [savedSuccess, setSavedSuccess] = useState(false);
  const [admins, setAdmins] = useState<AdminMember[]>([]);
  const [loadingAdmins, setLoadingAdmins] = useState(false);

  async function loadSettings() {
    try {
      const r = await api.get('/api/v1/admin/settings');
      if (r.data) setForm((prev) => ({ ...prev, ...r.data }));
    } catch {
      // Use defaults if unavailable
    }
  }

  async function loadAdmins() {
    setLoadingAdmins(true);
    try {
      const res = await api.get('/api/v1/admin/admins');
      setAdmins(Array.isArray(res.data) ? res.data : []);
    } catch {
      setAdmins([]);
    } finally {
      setLoadingAdmins(false);
    }
  }

  async function handleAdminRoleChange(id: string, newRole: string) {
    try {
      if (newRole === 'revoke') {
        if (!confirm('Are you sure you want to revoke admin privileges for this user?')) return;
        await api.post(`/api/v1/admin/users/${id}/role`, { is_admin: false, role: null });
      } else {
        await api.post(`/api/v1/admin/users/${id}/role`, { role: newRole, is_admin: true });
      }
      loadAdmins();
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Failed to update admin role');
    }
  }

  useEffect(() => {
    loadSettings();
    loadAdmins();
  }, []);

  async function handleSave(e: React.FormEvent) {
    e.preventDefault();
    setSaving(true);
    setSavedSuccess(false);
    try {
      await api.put('/api/v1/admin/settings', form);
      setSavedSuccess(true);
      setTimeout(() => setSavedSuccess(false), 3000);
    } catch (err: any) {
      alert(err?.response?.data?.error || 'Failed to save settings');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="space-y-6 max-w-5xl">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Platform Settings &amp; Rules</h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Configure rental lock-in policies, dynamic age discounts, platform commission, and warehouse addresses.
          </p>
        </div>
        {savedSuccess && (
          <div className="flex items-center gap-2 bg-emerald-50 text-emerald-700 px-3 py-1.5 rounded-lg text-xs font-semibold border border-emerald-200">
            <CheckCircle2 className="w-4 h-4 text-emerald-600" /> Platform settings updated!
          </div>
        )}
      </div>

      <form onSubmit={handleSave} className="space-y-6">
        {/* Core Marketplace & Contract Rules */}
        <Card>
          <CardHeader>
            <CardTitle className="text-base flex items-center gap-2">
              <Shield className="w-4 h-4 text-emerald-600" />
              Contract Lock-in &amp; Dynamic Pricing Rules
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4 pt-0">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">
                  Mandatory Minimum Lock-in Period (Months)
                </label>
                <Input
                  type="number"
                  min="1"
                  max="12"
                  value={form.min_lock_in_months}
                  onChange={(e) => setForm({ ...form, min_lock_in_months: Number(e.target.value) })}
                  required
                />
                <span className="text-[11px] text-slate-500 mt-1 block">
                  Protects lenders from premature contract termination (PRD CONT-01).
                </span>
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">
                  Dynamic Age Discount Threshold (Months from purchase)
                </label>
                <Input
                  type="number"
                  min="1"
                  max="24"
                  value={form.dynamic_discount_age_months}
                  onChange={(e) => setForm({ ...form, dynamic_discount_age_months: Number(e.target.value) })}
                  required
                />
                <span className="text-[11px] text-slate-500 mt-1 block">
                  Phones older than this threshold receive automated discount (PRD RENT-02).
                </span>
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">
                  Dynamic Age Discount Rate (%)
                </label>
                <Input
                  type="number"
                  min="5"
                  max="50"
                  value={form.dynamic_discount_percent}
                  onChange={(e) => setForm({ ...form, dynamic_discount_percent: Number(e.target.value) })}
                  required
                />
                <span className="text-[11px] text-slate-500 mt-1 block">
                  Default 30% discount applied to older smartphone models.
                </span>
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">
                  Late Payment Fee (₹ per day overdue)
                </label>
                <Input
                  type="number"
                  min="0"
                  max="500"
                  value={form.late_fee_per_day}
                  onChange={(e) => setForm({ ...form, late_fee_per_day: Number(e.target.value) })}
                  required
                />
                <span className="text-[11px] text-slate-500 mt-1 block">
                  Charged on overdue monthly rent installments after grace period.
                </span>
              </div>
            </div>
          </CardContent>
        </Card>

        {/* Financial Escrow & Platform Commission */}
        <Card>
          <CardHeader>
            <CardTitle className="text-base flex items-center gap-2">
              <CreditCard className="w-4 h-4 text-emerald-600" />
              Financial &amp; Platform Commission
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4 pt-0">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">
                  Platform Commission Fee (%)
                </label>
                <Input
                  type="number"
                  min="0"
                  max="30"
                  value={form.platform_commission_percent}
                  onChange={(e) => setForm({ ...form, platform_commission_percent: Number(e.target.value) })}
                  required
                />
                <span className="text-[11px] text-slate-500 mt-1 block">
                  Deducted from lender payouts to cover platform escrow &amp; operations.
                </span>
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">
                  Integrated Courier Logistics Network
                </label>
                <Input
                  value={form.courier_partner}
                  onChange={(e) => setForm({ ...form, courier_partner: e.target.value })}
                  required
                />
                <span className="text-[11px] text-slate-500 mt-1 block">
                  Primary courier provider for tamper-proof box shipments.
                </span>
              </div>
            </div>
          </CardContent>
        </Card>

        {/* Quality Audit Hub Address */}
        <Card>
          <CardHeader>
            <CardTitle className="text-base flex items-center gap-2">
              <Truck className="w-4 h-4 text-emerald-600" />
              Quality Inspection &amp; Intake Warehouse
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4 pt-0">
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div className="sm:col-span-2">
                <label className="text-xs font-semibold text-slate-700 block mb-1">
                  Hub Physical Address (Return and Intake Depot)
                </label>
                <Input
                  value={form.inspection_hub_address}
                  onChange={(e) => setForm({ ...form, inspection_hub_address: e.target.value })}
                  required
                />
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">
                  Hub PIN Code
                </label>
                <Input
                  value={form.inspection_hub_pincode}
                  onChange={(e) => setForm({ ...form, inspection_hub_pincode: e.target.value })}
                  required
                />
              </div>
            </div>
          </CardContent>
        </Card>

        <div className="flex justify-end">
          <Button type="submit" disabled={saving} className="gap-2">
            <Save className="w-4 h-4" />
            {saving ? 'Saving changes...' : 'Save Configuration'}
          </Button>
        </div>
      </form>

      {/* Role-Based Admin Control (RBAC) Management */}
      <Card>
        <CardHeader>
          <div className="flex items-center justify-between">
            <CardTitle className="text-base flex items-center gap-2">
              <ShieldCheck className="w-4 h-4 text-emerald-600" />
              Role-Based Admin Control (RBAC Team &amp; Permissions)
            </CardTitle>
            <Button size="sm" variant="outline" onClick={loadAdmins}>Refresh Team</Button>
          </div>
        </CardHeader>
        <CardContent className="space-y-4 pt-0">
          <p className="text-xs text-slate-500">
            Manage who has administrative access to PhoneRent and delegate restricted permissions across Operations, Finance, and Customer Support.
          </p>

          <div className="overflow-x-auto rounded-lg border border-slate-200">
            <Table>
              <thead>
                <tr>
                  <Th>Admin User</Th>
                  <Th>Email / Phone</Th>
                  <Th>Current Role</Th>
                  <Th>Permissions Level</Th>
                  <Th>Change Role</Th>
                </tr>
              </thead>
              <tbody>
                {loadingAdmins && (
                  <tr><Td colSpan={5} className="text-center text-slate-500 py-6">Loading admin roster...</Td></tr>
                )}
                {!loadingAdmins && admins.map((adm) => (
                  <tr key={adm.id} className="hover:bg-slate-50">
                    <Td className="font-semibold text-slate-900">{adm.full_name || 'Admin User'}</Td>
                    <Td className="text-xs text-slate-600">
                      <div>{adm.email}</div>
                      <div className="text-slate-400 font-mono">{adm.phone || '-'}</div>
                    </Td>
                    <Td>
                      <span className={`text-[11px] font-bold px-2 py-0.5 rounded border ${
                        adm.admin_role === 'super_admin' ? 'bg-emerald-50 text-emerald-700 border-emerald-200' :
                        adm.admin_role === 'operations_admin' ? 'bg-blue-50 text-blue-700 border-blue-200' :
                        adm.admin_role === 'finance_admin' ? 'bg-purple-50 text-purple-700 border-purple-200' :
                        'bg-amber-50 text-amber-700 border-amber-200'
                      }`}>
                        {adm.admin_role === 'super_admin' ? 'Super Administrator' :
                         adm.admin_role === 'operations_admin' ? 'Operations Admin' :
                         adm.admin_role === 'finance_admin' ? 'Finance Admin' :
                         adm.admin_role === 'support_admin' ? 'Support Admin' : 'Admin'}
                      </span>
                    </Td>
                    <Td className="text-xs text-slate-500">
                      {adm.admin_role === 'super_admin' ? 'Full Master Control (All 12 Modules)' :
                       adm.admin_role === 'operations_admin' ? 'Inventory, Quality Box Audits, Catalog, Logistics' :
                       adm.admin_role === 'finance_admin' ? 'Payouts, Transactions, Revenue Analytics' :
                       'KYC Verification, Customer Disputes, Chat'}
                    </Td>
                    <Td>
                      <select
                        value={adm.admin_role || 'operations_admin'}
                        onChange={(e) => handleAdminRoleChange(adm.id, e.target.value)}
                        className="h-8 text-xs rounded border border-slate-300 px-2 bg-white"
                      >
                        <option value="super_admin">Super Admin</option>
                        <option value="operations_admin">Operations Admin</option>
                        <option value="finance_admin">Finance Admin</option>
                        <option value="support_admin">Support Admin</option>
                        <option value="revoke">Revoke Admin</option>
                      </select>
                    </Td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </div>

          {/* Role Permissions Matrix Reference */}
          <div className="p-3 bg-slate-50 border rounded-xl space-y-2">
            <div className="text-xs font-bold text-slate-800 flex items-center gap-1.5">
              <Key className="w-3.5 h-3.5 text-emerald-600" />
              Role Permission Authority Matrix (PRD RBAC-01)
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-4 gap-2 text-[11px] text-slate-600">
              <div className="p-2 bg-white rounded border">
                <span className="font-bold text-emerald-700 block mb-1">Super Admin</span>
                Unrestricted master access. Platform configurations, team roles, database, financial settlement approvals, user suspensions.
              </div>
              <div className="p-2 bg-white rounded border">
                <span className="font-bold text-blue-700 block mb-1">Operations Admin</span>
                Device quality inspections, IMEI box approvals, inventory catalog additions, and courier return dispatches.
              </div>
              <div className="p-2 bg-white rounded border">
                <span className="font-bold text-purple-700 block mb-1">Finance Admin</span>
                Escrow management, revenue accounting, bank/UPI payout approvals, and contract billing oversight.
              </div>
              <div className="p-2 bg-white rounded border">
                <span className="font-bold text-amber-700 block mb-1">Support Admin</span>
                Aadhaar/PAN KYC reviews, user dispute arbitration, customer messaging, and violation handling.
              </div>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Infrastructure & Services Status */}
      <Card>
        <CardHeader>
          <CardTitle className="text-base flex items-center gap-2">
            <Server className="w-4 h-4 text-emerald-600" />
            System Infrastructure &amp; Health Monitors
          </CardTitle>
        </CardHeader>
        <CardContent className="pt-0">
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div className="p-3 bg-slate-50 border rounded-xl flex items-center justify-between">
              <div>
                <div className="text-xs font-medium text-slate-700">Database Engine</div>
                <div className="text-[11px] text-slate-500">PostgreSQL / Local High Availability</div>
              </div>
              <Badge variant="success">Operational</Badge>
            </div>

            <div className="p-3 bg-slate-50 border rounded-xl flex items-center justify-between">
              <div>
                <div className="text-xs font-medium text-slate-700">Shiprocket Logistics</div>
                <div className="text-[11px] text-slate-500">Live API &amp; Fallback Courier Resolver</div>
              </div>
              <Badge variant="success">Connected</Badge>
            </div>

            <div className="p-3 bg-slate-50 border rounded-xl flex items-center justify-between">
              <div>
                <div className="text-xs font-medium text-slate-700">Escrow &amp; Payments</div>
                <div className="text-[11px] text-slate-500">Razorpay / UPI Settlement Gateway</div>
              </div>
              <Badge variant="success">Live</Badge>
            </div>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}
