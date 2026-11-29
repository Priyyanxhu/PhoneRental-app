import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Shield, Truck,
  Save, CheckCircle2, Database, RefreshCw, Plus, Users, Cpu, Layers, DollarSign, X, ExternalLink
} from 'lucide-react';
import { api } from '@/lib/api';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input, Badge, Table, Th, Td } from '@/components/ui/basic';
import { Modal } from '@/components/ui/Modal';
import { useToast } from '@/components/ui/Toast';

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

const ALL_PERMISSIONS = [
  { id: 'dashboard', label: 'Dashboard & Analytics' },
  { id: 'audits', label: 'Device Verification' },
  { id: 'inventory', label: 'Device Inventory' },
  { id: 'catalog', label: 'Master Phone Catalog' },
  { id: 'pricing_matrix', label: 'Dynamic Rent Matrix' },
  { id: 'contracts', label: 'Rental Contracts & Lock-in' },
  { id: 'logistics', label: 'Logistics & Tracking' },
  { id: 'finance', label: 'Finance & Payouts' },
  { id: 'disputes', label: 'Disputes & Claims' },
  { id: 'support', label: 'Support & Bot Hub' },
  { id: 'users_kyc', label: 'Users & KYC Verification' },
  { id: 'roles_management', label: 'Admin Roles & RBAC' },
  { id: 'settings_rbac', label: 'Platform Settings & Rules' },
];

export function SettingsPage() {
  const navigate = useNavigate();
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

  // Dynamic Rent Matrix State
  const [rentMatrix, setRentMatrix] = useState({
    tier_under_30k: 1000,
    tier_30k_40k: 1500,
    tier_40k_50k: 2000,
    tier_50k_60k: 2500,
    tier_above_60k: 3000,
    ram_bonus_12gb: 150,
    ram_bonus_16gb: 300,
    storage_bonus_256gb: 200,
    storage_bonus_512gb: 450,
    storage_bonus_1tb: 750,
  });

  const [savingMatrix, setSavingMatrix] = useState(false);
  const [matrixSuccess, setMatrixSuccess] = useState(false);

  const [saving, setSaving] = useState(false);
  const [savedSuccess, setSavedSuccess] = useState(false);
  const [admins, setAdmins] = useState<AdminMember[]>([]);
  const [loadingAdmins, setLoadingAdmins] = useState(false);
  const [syncingData, setSyncingData] = useState(false);
  const [syncSuccess, setSyncSuccess] = useState('');

  // New Admin Modal State
  const [showAddAdminModal, setShowAddAdminModal] = useState(false);
  const [newAdmin, setNewAdmin] = useState({
    full_name: '',
    email: '',
    password: '',
    phone: '',
    role: 'operations_admin',
    permissions: ['dashboard', 'audits', 'inventory', 'catalog', 'pricing_matrix', 'contracts'],
  });
  const [creatingAdmin, setCreatingAdmin] = useState(false);
  const [createAdminError, setCreateAdminError] = useState('');

  // Edit Permissions Modal State
  const [editingAdmin, setEditingAdmin] = useState<AdminMember | null>(null);
  const [editRole, setEditRole] = useState('operations_admin');
  const [editPermissions, setEditPermissions] = useState<string[]>([]);
  const [updatingRole, setUpdatingRole] = useState(false);
  const toast = useToast();
  const [revokeAdminId, setRevokeAdminId] = useState<string | null>(null);
  const [revokingAdmin, setRevokingAdmin] = useState(false);

  async function handleSyncRealData() {
    setSyncingData(true);
    setSyncSuccess('');
    try {
      await api.post('/api/v1/admin/seed');
      setSyncSuccess('Platform database populated with 98 phones, active listings, real contracts, and audits!');
      toast.success('Platform data synced');
      loadAdmins();
      setTimeout(() => setSyncSuccess(''), 5000);
    } catch (err: any) {
      toast.error('Sync failed', err?.response?.data?.error || 'Failed to sync platform data');
    } finally {
      setSyncingData(false);
    }
  }

  async function loadSettings() {
    try {
      const r = await api.get('/api/v1/admin/settings');
      if (r.data) setForm((prev) => ({ ...prev, ...r.data }));
    } catch {
      // Use defaults if unavailable
    }
  }

  async function loadRentMatrix() {
    try {
      const r = await api.get('/api/v1/admin/rent-matrix');
      if (r.data) setRentMatrix((prev) => ({ ...prev, ...r.data }));
    } catch {
      // Use defaults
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

  useEffect(() => {
    loadSettings();
    loadRentMatrix();
    loadAdmins();
  }, []);

  async function handleSaveSettings(e: React.FormEvent) {
    e.preventDefault();
    setSaving(true);
    setSavedSuccess(false);
    try {
      await api.put('/api/v1/admin/settings', form);
      setSavedSuccess(true);
      toast.success('Platform settings saved');
      setTimeout(() => setSavedSuccess(false), 3000);
    } catch (err: any) {
      toast.error('Save failed', err?.response?.data?.error || 'Failed to save settings');
    } finally {
      setSaving(false);
    }
  }

  async function handleSaveRentMatrix(e: React.FormEvent) {
    e.preventDefault();
    setSavingMatrix(true);
    setMatrixSuccess(false);
    try {
      await api.put('/api/v1/admin/rent-matrix', rentMatrix);
      setMatrixSuccess(true);
      toast.success('Rent matrix updated');
      setTimeout(() => setMatrixSuccess(false), 3000);
    } catch (err: any) {
      toast.error('Save failed', err?.response?.data?.error || 'Failed to save rent matrix settings');
    } finally {
      setSavingMatrix(false);
    }
  }

  async function handleCreateAdmin(e: React.FormEvent) {
    e.preventDefault();
    setCreatingAdmin(true);
    setCreateAdminError('');
    try {
      await api.post('/api/v1/admin/admins', newAdmin);
      setShowAddAdminModal(false);
      setNewAdmin({
        full_name: '',
        email: '',
        password: '',
        phone: '',
        role: 'operations_admin',
        permissions: ['dashboard', 'audits', 'inventory', 'catalog', 'pricing_matrix', 'contracts'],
      });
      loadAdmins();
    } catch (err: any) {
      setCreateAdminError(err?.response?.data?.error || 'Failed to create new team member');
    } finally {
      setCreatingAdmin(false);
    }
  }

  async function handleSaveEditedPermissions(e: React.FormEvent) {
    e.preventDefault();
    if (!editingAdmin) return;
    setUpdatingRole(true);
    try {
      await api.post(`/api/v1/admin/users/${editingAdmin.id}/role`, {
        role: editRole,
        permissions: editPermissions,
        is_admin: true,
      });
      setEditingAdmin(null);
      toast.success('Permissions updated');
      loadAdmins();
    } catch (err: any) {
      toast.error('Update failed', err?.response?.data?.error || 'Failed to update admin permissions');
    } finally {
      setUpdatingRole(false);
    }
  }

  async function handleAdminRoleChange(id: string, newRole: string) {
    if (newRole === 'revoke') {
      setRevokeAdminId(id);
      return;
    }
    try {
      await api.post(`/api/v1/admin/users/${id}/role`, { role: newRole, is_admin: true });
      toast.success('Admin role updated');
      loadAdmins();
    } catch (err: any) {
      toast.error('Role update failed', err?.response?.data?.error || 'Failed to update admin role');
    }
  }

  async function confirmRevokeAdmin() {
    if (!revokeAdminId) return;
    setRevokingAdmin(true);
    try {
      await api.post(`/api/v1/admin/users/${revokeAdminId}/role`, { is_admin: false, role: null });
      toast.success('Admin privileges revoked');
      setRevokeAdminId(null);
      loadAdmins();
    } catch (err: any) {
      toast.error('Revoke failed', err?.response?.data?.error || 'Failed to revoke admin privileges');
    } finally {
      setRevokingAdmin(false);
    }
  }

  function togglePermission(permId: string, currentList: string[], setList: (arr: string[]) => void) {
    if (currentList.includes(permId)) {
      setList(currentList.filter((p) => p !== permId));
    } else {
      setList([...currentList, permId]);
    }
  }

  return (
    <div className="space-y-6 max-w-5xl">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Platform Settings &amp; RBAC Management</h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Configure dynamic rent matrix per price segment &amp; RAM/ROM variants, contract lock-ins, and team member permissions.
          </p>
        </div>
        {savedSuccess && (
          <div className="flex items-center gap-2 bg-emerald-50 text-emerald-700 px-3 py-1.5 rounded-lg text-xs font-semibold border border-emerald-200">
            <CheckCircle2 className="w-4 h-4 text-emerald-600" /> Platform settings updated!
          </div>
        )}
        {syncSuccess && (
          <div className="flex items-center gap-2 bg-emerald-50 text-emerald-700 px-3 py-1.5 rounded-lg text-xs font-semibold border border-emerald-200">
            <CheckCircle2 className="w-4 h-4 text-emerald-600" /> {syncSuccess}
          </div>
        )}
      </div>

      {/* 1. DYNAMIC LEASE RENT & VARIANT PRICING MATRIX */}
      <Card className="border-emerald-500/30 bg-emerald-950/5">
        <CardHeader className="flex flex-row items-center justify-between">
          <CardTitle className="text-base flex items-center gap-2 text-emerald-900">
            <DollarSign className="w-5 h-5 text-emerald-600" />
            Dynamic Lease Rent &amp; RAM/ROM Variant Pricing Matrix
          </CardTitle>
          {matrixSuccess && (
            <Badge className="bg-emerald-500 text-white font-semibold">
              ✓ Rent Matrix Saved
            </Badge>
          )}
        </CardHeader>
        <CardContent className="space-y-6 pt-0">
          <form onSubmit={handleSaveRentMatrix} className="space-y-5">
            {/* Purchase Price Segment Base Rates */}
            <div>
              <h4 className="text-xs font-bold text-slate-900 uppercase tracking-wider mb-3 flex items-center gap-2">
                <Cpu className="w-4 h-4 text-emerald-600" />
                Base Monthly Rent by Smartphone Purchase Price Tier (5-Month Lease)
              </h4>
              <div className="grid grid-cols-1 sm:grid-cols-3 md:grid-cols-5 gap-3">
                <div className="bg-white p-3 rounded-xl border border-slate-200">
                  <label className="text-[11px] font-semibold text-slate-600 block mb-1">Below ₹30,000</label>
                  <Input
                    type="number"
                    value={rentMatrix.tier_under_30k}
                    onChange={(e) => setRentMatrix({ ...rentMatrix, tier_under_30k: Number(e.target.value) })}
                    required
                  />
                  <span className="text-[10px] text-slate-400 mt-1 block">₹/mo base</span>
                </div>
                <div className="bg-white p-3 rounded-xl border border-slate-200">
                  <label className="text-[11px] font-semibold text-slate-600 block mb-1">₹30,000 – ₹40,000</label>
                  <Input
                    type="number"
                    value={rentMatrix.tier_30k_40k}
                    onChange={(e) => setRentMatrix({ ...rentMatrix, tier_30k_40k: Number(e.target.value) })}
                    required
                  />
                  <span className="text-[10px] text-slate-400 mt-1 block">₹/mo base</span>
                </div>
                <div className="bg-white p-3 rounded-xl border border-slate-200">
                  <label className="text-[11px] font-semibold text-slate-600 block mb-1">₹40,000 – ₹50,000</label>
                  <Input
                    type="number"
                    value={rentMatrix.tier_40k_50k}
                    onChange={(e) => setRentMatrix({ ...rentMatrix, tier_40k_50k: Number(e.target.value) })}
                    required
                  />
                  <span className="text-[10px] text-slate-400 mt-1 block">₹/mo base</span>
                </div>
                <div className="bg-white p-3 rounded-xl border border-slate-200">
                  <label className="text-[11px] font-semibold text-slate-600 block mb-1">₹50,000 – ₹60,000</label>
                  <Input
                    type="number"
                    value={rentMatrix.tier_50k_60k}
                    onChange={(e) => setRentMatrix({ ...rentMatrix, tier_50k_60k: Number(e.target.value) })}
                    required
                  />
                  <span className="text-[10px] text-slate-400 mt-1 block">₹/mo base</span>
                </div>
                <div className="bg-white p-3 rounded-xl border border-slate-200">
                  <label className="text-[11px] font-semibold text-slate-600 block mb-1">Above ₹60,000</label>
                  <Input
                    type="number"
                    value={rentMatrix.tier_above_60k}
                    onChange={(e) => setRentMatrix({ ...rentMatrix, tier_above_60k: Number(e.target.value) })}
                    required
                  />
                  <span className="text-[10px] text-slate-400 mt-1 block">₹/mo base</span>
                </div>
              </div>
            </div>

            {/* RAM & ROM Variant Bonus Increments */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {/* RAM Upgrades */}
              <div className="bg-white p-4 rounded-xl border border-slate-200 space-y-3">
                <h4 className="text-xs font-bold text-slate-900 uppercase tracking-wider flex items-center gap-2">
                  <Layers className="w-4 h-4 text-emerald-600" />
                  RAM Variant Upgrade Bonus
                </h4>
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="text-[11px] font-semibold text-slate-600 block mb-1">12 GB RAM Bonus</label>
                    <Input
                      type="number"
                      value={rentMatrix.ram_bonus_12gb}
                      onChange={(e) => setRentMatrix({ ...rentMatrix, ram_bonus_12gb: Number(e.target.value) })}
                      required
                    />
                    <span className="text-[10px] text-emerald-600 mt-1 block">+₹/mo bonus</span>
                  </div>
                  <div>
                    <label className="text-[11px] font-semibold text-slate-600 block mb-1">16 GB / 24 GB RAM Bonus</label>
                    <Input
                      type="number"
                      value={rentMatrix.ram_bonus_16gb}
                      onChange={(e) => setRentMatrix({ ...rentMatrix, ram_bonus_16gb: Number(e.target.value) })}
                      required
                    />
                    <span className="text-[10px] text-emerald-600 mt-1 block">+₹/mo bonus</span>
                  </div>
                </div>
              </div>

              {/* Storage (ROM) Upgrades */}
              <div className="bg-white p-4 rounded-xl border border-slate-200 space-y-3">
                <h4 className="text-xs font-bold text-slate-900 uppercase tracking-wider flex items-center gap-2">
                  <Database className="w-4 h-4 text-emerald-600" />
                  Storage (ROM) Variant Upgrade Bonus
                </h4>
                <div className="grid grid-cols-3 gap-2">
                  <div>
                    <label className="text-[11px] font-semibold text-slate-600 block mb-1">256 GB ROM</label>
                    <Input
                      type="number"
                      value={rentMatrix.storage_bonus_256gb}
                      onChange={(e) => setRentMatrix({ ...rentMatrix, storage_bonus_256gb: Number(e.target.value) })}
                      required
                    />
                    <span className="text-[10px] text-emerald-600 mt-1 block">+₹/mo bonus</span>
                  </div>
                  <div>
                    <label className="text-[11px] font-semibold text-slate-600 block mb-1">512 GB ROM</label>
                    <Input
                      type="number"
                      value={rentMatrix.storage_bonus_512gb}
                      onChange={(e) => setRentMatrix({ ...rentMatrix, storage_bonus_512gb: Number(e.target.value) })}
                      required
                    />
                    <span className="text-[10px] text-emerald-600 mt-1 block">+₹/mo bonus</span>
                  </div>
                  <div>
                    <label className="text-[11px] font-semibold text-slate-600 block mb-1">1 TB ROM</label>
                    <Input
                      type="number"
                      value={rentMatrix.storage_bonus_1tb}
                      onChange={(e) => setRentMatrix({ ...rentMatrix, storage_bonus_1tb: Number(e.target.value) })}
                      required
                    />
                    <span className="text-[10px] text-emerald-600 mt-1 block">+₹/mo bonus</span>
                  </div>
                </div>
              </div>
            </div>

            <div className="flex justify-end">
              <Button type="submit" disabled={savingMatrix} className="bg-emerald-600 hover:bg-emerald-700 text-white">
                <Save className="w-4 h-4 mr-2" />
                {savingMatrix ? 'Updating Matrix...' : 'Save & Apply Rent Pricing Matrix'}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>

      {/* 2. TEAM & ROLE-BASED ACCESS CONTROL (RBAC) */}
      <Card>
        <CardHeader className="flex flex-row items-center justify-between">
          <div>
            <CardTitle className="text-base flex items-center gap-2">
              <Users className="w-4 h-4 text-emerald-600" />
              Team Members &amp; Granular RBAC Permissions
            </CardTitle>
            <p className="text-xs text-slate-500 mt-0.5">
              Add new team members and assign specific feature permissions (Dashboard, Catalog, Pricing Matrix, Audits, Payouts).
            </p>
          </div>
          <div className="flex items-center gap-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => navigate('/roles')}
              className="text-xs gap-1.5 border-slate-300 hover:bg-slate-50"
            >
              <ExternalLink className="w-3.5 h-3.5 text-emerald-600" />
              Full RBAC Hub
            </Button>
            <Button onClick={() => setShowAddAdminModal(true)} className="bg-slate-900 hover:bg-slate-800 text-white text-xs">
              <Plus className="w-4 h-4 mr-1.5" /> Add Team Member
            </Button>
          </div>
        </CardHeader>
        <CardContent className="pt-0">
          {loadingAdmins ? (
            <div className="py-8 text-center text-xs text-slate-400">Loading admin users...</div>
          ) : (
            <Table>
              <thead>
                <tr>
                  <Th>Admin Member</Th>
                  <Th>Assigned Role</Th>
                  <Th>Feature Access Permissions</Th>
                  <Th className="text-right">Actions</Th>
                </tr>
              </thead>
              <tbody>
                {admins.map((u) => {
                  const roleLabel =
                    u.admin_role === 'super_admin'
                      ? 'Super Admin (Full)'
                      : u.admin_role === 'operations_admin'
                      ? 'Operations Admin'
                      : u.admin_role === 'finance_admin'
                      ? 'Finance Admin'
                      : u.admin_role === 'support_admin'
                      ? 'Support Admin'
                      : 'Custom Role';

                  const perms = Array.isArray(u.admin_permissions) ? u.admin_permissions : [];

                  return (
                    <tr key={u.id} className="border-t border-slate-100 hover:bg-slate-50/50">
                      <Td>
                        <div className="font-semibold text-slate-900 text-xs">{u.full_name || 'Admin'}</div>
                        <div className="text-[11px] text-slate-500">{u.email}</div>
                      </Td>
                      <Td>
                        <Badge
                          className={
                            u.admin_role === 'super_admin'
                              ? 'bg-emerald-100 text-emerald-800'
                              : u.admin_role === 'finance_admin'
                              ? 'bg-purple-100 text-purple-800'
                              : u.admin_role === 'support_admin'
                              ? 'bg-amber-100 text-amber-800'
                              : 'bg-blue-100 text-blue-800'
                          }
                        >
                          {roleLabel}
                        </Badge>
                      </Td>
                      <Td>
                        <div className="flex flex-wrap gap-1 max-w-md">
                          {u.admin_role === 'super_admin' ? (
                            <span className="text-[10px] font-bold px-2 py-0.5 rounded bg-emerald-50 text-emerald-700 border border-emerald-200">
                              ✓ All Platform Features (100% Access)
                            </span>
                          ) : perms.length === 0 ? (
                            <span className="text-[10px] text-slate-400">Default Role Access</span>
                          ) : (
                            perms.map((p) => {
                              const text = ALL_PERMISSIONS.find((item) => item.id === p)?.label || p;
                              return (
                                <span key={p} className="text-[10px] bg-slate-100 text-slate-700 font-medium px-1.5 py-0.5 rounded">
                                  {text}
                                </span>
                              );
                            })
                          )}
                        </div>
                      </Td>
                      <Td className="text-right">
                        <div className="flex justify-end gap-2">
                          <button
                            onClick={() => {
                              setEditingAdmin(u);
                              setEditRole(u.admin_role || 'operations_admin');
                              setEditPermissions(Array.isArray(u.admin_permissions) ? u.admin_permissions : []);
                            }}
                            className="text-xs text-blue-600 font-semibold hover:underline"
                          >
                            Edit Permissions
                          </button>
                          {u.admin_role !== 'super_admin' && (
                            <button
                              onClick={() => handleAdminRoleChange(u.id, 'revoke')}
                              className="text-xs text-red-600 font-semibold hover:underline"
                            >
                              Remove Admin
                            </button>
                          )}
                        </div>
                      </Td>
                    </tr>
                  );
                })}
              </tbody>
            </Table>
          )}
        </CardContent>
      </Card>

      {/* 3. CORE MARKETPLACE SETTINGS */}
      <form onSubmit={handleSaveSettings} className="space-y-6">
        <Card>
          <CardHeader>
            <CardTitle className="text-base flex items-center gap-2">
              <Shield className="w-4 h-4 text-emerald-600" />
              Contract Lock-in &amp; Platform Rules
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
                  Mandatory contract period. Neither party can terminate before this.
                </span>
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">
                  Platform Fee / Owner Commission (%)
                </label>
                <Input
                  type="number"
                  min="0"
                  max="50"
                  value={form.platform_commission_percent}
                  onChange={(e) => setForm({ ...form, platform_commission_percent: Number(e.target.value) })}
                  required
                />
                <span className="text-[11px] text-slate-500 mt-1 block">
                  Commission retained by platform owner on gross monthly rent.
                </span>
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-2">
              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">
                  Age Threshold for 30% Depreciation Discount (Months)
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
                  Phones older than this age receive automatic 30% rent reduction.
                </span>
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">
                  Late Payment Fee per Day (₹)
                </label>
                <Input
                  type="number"
                  min="0"
                  value={form.late_fee_per_day}
                  onChange={(e) => setForm({ ...form, late_fee_per_day: Number(e.target.value) })}
                  required
                />
                <span className="text-[11px] text-slate-500 mt-1 block">
                  Daily penalty charged to renter after grace period.
                </span>
              </div>
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle className="text-base flex items-center gap-2">
              <Truck className="w-4 h-4 text-emerald-600" />
              Warehouse &amp; Logistics Hub
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-4 pt-0">
            <div>
              <label className="text-xs font-semibold text-slate-700 block mb-1">
                Central Quality Audit Warehouse Address
              </label>
              <Input
                value={form.inspection_hub_address}
                onChange={(e) => setForm({ ...form, inspection_hub_address: e.target.value })}
                required
              />
              <span className="text-[11px] text-slate-500 mt-1 block">
                Destination address where lenders ship phones for box verification &amp; IMEI audit.
              </span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">Hub Pincode</label>
                <Input
                  value={form.inspection_hub_pincode}
                  onChange={(e) => setForm({ ...form, inspection_hub_pincode: e.target.value })}
                  required
                />
              </div>
              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">Logistics &amp; Courier Partner</label>
                <Input
                  value={form.courier_partner}
                  onChange={(e) => setForm({ ...form, courier_partner: e.target.value })}
                  required
                />
              </div>
            </div>
          </CardContent>
        </Card>

        {/* Database & System Seed */}
        <Card className="border-slate-800 bg-slate-950 text-slate-100">
          <CardHeader>
            <CardTitle className="text-base flex items-center gap-2 text-white">
              <Database className="w-4 h-4 text-emerald-400" />
              Platform Database &amp; Real Data Syncer
            </CardTitle>
          </CardHeader>
          <CardContent className="pt-0 space-y-3">
            <p className="text-xs text-slate-400">
              Populate or re-sync the platform with 98 flagship phone models, authentic images, real listings, active contracts, and audit requests.
            </p>
            <div className="flex items-center gap-3">
              <Button
                type="button"
                onClick={handleSyncRealData}
                disabled={syncingData}
                className="bg-emerald-500 hover:bg-emerald-600 text-slate-950 font-bold text-xs"
              >
                <RefreshCw className={`w-3.5 h-3.5 mr-1.5 ${syncingData ? 'animate-spin' : ''}`} />
                {syncingData ? 'Syncing 98 Phone Models...' : 'Sync Real Phone Catalog & Data'}
              </Button>
            </div>
          </CardContent>
        </Card>

        {/* Save Button */}
        <div className="flex justify-end">
          <Button type="submit" disabled={saving} className="bg-emerald-600 hover:bg-emerald-700 text-white">
            <Save className="w-4 h-4 mr-2" />
            {saving ? 'Saving Settings...' : 'Save Platform Rules'}
          </Button>
        </div>
      </form>

      {/* MODAL 1: ADD NEW ADMIN / TEAM MEMBER WITH GRANULAR PERMISSIONS */}
      {showAddAdminModal && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-lg w-full p-6 space-y-5 border border-slate-200 shadow-2xl">
            <div className="flex items-center justify-between border-b pb-3">
              <div>
                <h3 className="text-lg font-bold text-slate-900">Add New Team Member / Admin</h3>
                <p className="text-xs text-slate-500">Create login credentials and set feature access permissions.</p>
              </div>
              <button onClick={() => setShowAddAdminModal(false)} className="p-1 rounded-lg text-slate-400 hover:bg-slate-100">
                <X className="w-5 h-5" />
              </button>
            </div>

            {createAdminError && (
              <div className="p-3 rounded-lg bg-red-50 text-red-700 text-xs font-semibold border border-red-200">
                {createAdminError}
              </div>
            )}

            <form onSubmit={handleCreateAdmin} className="space-y-4">
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700 block mb-1">Full Name *</label>
                  <Input
                    value={newAdmin.full_name}
                    onChange={(e) => setNewAdmin({ ...newAdmin, full_name: e.target.value })}
                    placeholder="e.g. Rahul Sharma"
                    required
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700 block mb-1">Phone Number</label>
                  <Input
                    value={newAdmin.phone}
                    onChange={(e) => setNewAdmin({ ...newAdmin, phone: e.target.value })}
                    placeholder="e.g. 9876543210"
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700 block mb-1">Work Email *</label>
                  <Input
                    type="email"
                    value={newAdmin.email}
                    onChange={(e) => setNewAdmin({ ...newAdmin, email: e.target.value })}
                    placeholder="rahul@phonerent.app"
                    required
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700 block mb-1">Password *</label>
                  <Input
                    type="password"
                    value={newAdmin.password}
                    onChange={(e) => setNewAdmin({ ...newAdmin, password: e.target.value })}
                    placeholder="••••••••"
                    required
                  />
                </div>
              </div>

              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">Assigned Role</label>
                <select
                  value={newAdmin.role}
                  onChange={(e) => setNewAdmin({ ...newAdmin, role: e.target.value })}
                  className="w-full text-xs p-2.5 rounded-lg border border-slate-300 bg-white"
                >
                  <option value="operations_admin">Operations Admin (Listings &amp; Audits)</option>
                  <option value="finance_admin">Finance Admin (Payouts &amp; Escrow)</option>
                  <option value="support_admin">Support Admin (KYC, Disputes &amp; Tickets)</option>
                  <option value="super_admin">Super Admin (Full Access)</option>
                </select>
              </div>

              {/* Granular Permission Checkboxes */}
              <div>
                <label className="text-xs font-bold text-slate-900 block mb-2">
                  Granular Feature Access Permissions (Kon-Kon Se Features Ka Access Milega)
                </label>
                <div className="grid grid-cols-2 gap-2 bg-slate-50 p-3 rounded-xl border border-slate-200 max-h-48 overflow-y-auto">
                  {ALL_PERMISSIONS.map((perm) => {
                    const checked = newAdmin.permissions.includes(perm.id);
                    return (
                      <label key={perm.id} className="flex items-center gap-2 text-xs text-slate-700 cursor-pointer">
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={() => togglePermission(perm.id, newAdmin.permissions, (p) => setNewAdmin({ ...newAdmin, permissions: p }))}
                          className="rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
                        />
                        <span>{perm.label}</span>
                      </label>
                    );
                  })}
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t">
                <Button type="button" onClick={() => setShowAddAdminModal(false)} variant="outline" className="text-xs">
                  Cancel
                </Button>
                <Button type="submit" disabled={creatingAdmin} className="bg-emerald-600 hover:bg-emerald-700 text-white text-xs">
                  {creatingAdmin ? 'Creating...' : 'Create Admin Member'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* MODAL 2: EDIT EXISTING ADMIN PERMISSIONS */}
      {editingAdmin && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-lg w-full p-6 space-y-5 border border-slate-200 shadow-2xl">
            <div className="flex items-center justify-between border-b pb-3">
              <div>
                <h3 className="text-lg font-bold text-slate-900">Edit Permissions: {editingAdmin.full_name}</h3>
                <p className="text-xs text-slate-500">{editingAdmin.email}</p>
              </div>
              <button onClick={() => setEditingAdmin(null)} className="p-1 rounded-lg text-slate-400 hover:bg-slate-100">
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSaveEditedPermissions} className="space-y-4">
              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1">Role</label>
                <select
                  value={editRole}
                  onChange={(e) => setEditRole(e.target.value)}
                  className="w-full text-xs p-2.5 rounded-lg border border-slate-300 bg-white"
                >
                  <option value="operations_admin">Operations Admin</option>
                  <option value="finance_admin">Finance Admin</option>
                  <option value="support_admin">Support Admin</option>
                  <option value="super_admin">Super Admin (Full Access)</option>
                </select>
              </div>

              <div>
                <label className="text-xs font-bold text-slate-900 block mb-2">
                  Feature Access Permissions
                </label>
                <div className="grid grid-cols-2 gap-2 bg-slate-50 p-3 rounded-xl border border-slate-200 max-h-48 overflow-y-auto">
                  {ALL_PERMISSIONS.map((perm) => {
                    const checked = editPermissions.includes(perm.id);
                    return (
                      <label key={perm.id} className="flex items-center gap-2 text-xs text-slate-700 cursor-pointer">
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={() => togglePermission(perm.id, editPermissions, setEditPermissions)}
                          className="rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
                        />
                        <span>{perm.label}</span>
                      </label>
                    );
                  })}
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t">
                <Button type="button" onClick={() => setEditingAdmin(null)} variant="outline" className="text-xs">
                  Cancel
                </Button>
                <Button type="submit" disabled={updatingRole} className="bg-emerald-600 hover:bg-emerald-700 text-white text-xs">
                  {updatingRole ? 'Updating...' : 'Save Permissions'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      <Modal
        open={Boolean(revokeAdminId)}
        onClose={() => !revokingAdmin && setRevokeAdminId(null)}
        title="Revoke Admin Privileges"
        description="Are you sure you want to revoke admin privileges for this user? They will lose access immediately."
        variant="warning"
        size="sm"
        footer={(
          <div className="flex items-center justify-end gap-2">
            <Button variant="outline" size="sm" disabled={revokingAdmin} onClick={() => setRevokeAdminId(null)}>
              Cancel
            </Button>
            <Button variant="destructive" size="sm" disabled={revokingAdmin} onClick={confirmRevokeAdmin}>
              {revokingAdmin ? 'Revoking...' : 'Revoke Privileges'}
            </Button>
          </div>
        )}
      >
        <p className="text-xs text-slate-600">
          Their customer rental/lender account remains active, but all admin console access is removed.
        </p>
      </Modal>
    </div>
  );
}
