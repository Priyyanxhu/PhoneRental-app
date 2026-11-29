import { useEffect, useState } from 'react';
import {
  ShieldCheck, Plus, CheckCircle2, X, Key,
  Mail, Phone, AlertCircle, Shield,
  Search, Check, Trash2, Ban
} from 'lucide-react';
import { api } from '@/lib/api';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input, Badge, Table, Th, Td } from '@/components/ui/basic';
import { Modal } from '@/components/ui/Modal';
import { useToast } from '@/components/ui/Toast';
import { useAuth } from '@/contexts/AuthContext';

export interface AdminMember {
  id: string;
  email: string;
  phone: string;
  full_name: string;
  is_admin: boolean;
  admin_role: string;
  admin_permissions?: string[];
  is_banned?: boolean;
  created_at: string;
}

export const FEATURE_MODULES = [
  {
    id: 'dashboard',
    label: 'Dashboard & Analytics',
    category: 'Core',
    description: 'Executive overview, platform statistics, revenue counters, and real-time operational feeds.',
  },
  {
    id: 'audits',
    label: 'Device Verification',
    category: 'Operations',
    description: 'Inspect lender packaging, review unboxing video proofs, verify IMEI scans, and approve warehouse intake.',
  },
  {
    id: 'inventory',
    label: 'Device Inventory & Listings',
    category: 'Operations',
    description: 'Manage active smartphone listings, stock statuses, lender devices, and audit states.',
  },
  {
    id: 'catalog',
    label: 'Master Phone Catalog',
    category: 'Catalog',
    description: 'Create and update standard smartphone models, official specs, brand categories, and images.',
  },
  {
    id: 'pricing_matrix',
    label: 'Dynamic Rent Matrix',
    category: 'Pricing',
    description: 'Adjust base rental prices per MRP segment, RAM bonus tiers, and storage ROM increment rules.',
  },
  {
    id: 'contracts',
    label: 'Rental Contracts & Lock-in',
    category: 'Operations',
    description: 'Lifecycle tracking of rental agreements, minimum lock-in periods, security OTPs, and return dates.',
  },
  {
    id: 'logistics',
    label: 'Logistics & Live Tracking',
    category: 'Logistics',
    description: 'Coordinate courier dispatch (Shiprocket/BlueDart), barcode seals, and doorstep delivery telemetry.',
  },
  {
    id: 'finance',
    label: 'Finance, Escrow & Payouts',
    category: 'Finance',
    description: 'Platform commissions, escrow custody balances, lender rental payouts, and refund processing.',
  },
  {
    id: 'disputes',
    label: 'Disputes & Damage Claims',
    category: 'Support',
    description: 'Arbitrate damage compensation claims, courier transit issues, and security deposit withholding.',
  },
  {
    id: 'support',
    label: 'Customer Support & Bot Hub',
    category: 'Support',
    description: 'Live customer chat, AI assistant escalations, ticket resolution, and canned support macros.',
  },
  {
    id: 'users_kyc',
    label: 'Users & KYC Verification',
    category: 'Compliance',
    description: 'Review Aadhaar & PAN government IDs, verify onboarding eligibility, and review account activity.',
  },
  {
    id: 'roles_management',
    label: 'Admin Roles & RBAC Management',
    category: 'Governance',
    description: 'Add team administrators, define custom access roles, and assign granular feature permissions.',
  },
  {
    id: 'settings_rbac',
    label: 'Platform Rules & Settings',
    category: 'Governance',
    description: 'Platform commission rates, warehouse hub address, courier partner, and system database seeds.',
  },
];

const ROLE_PRESETS: Record<string, { label: string; perms: string[]; badgeClass: string }> = {
  super_admin: {
    label: 'Super Admin',
    perms: FEATURE_MODULES.map((m) => m.id),
    badgeClass: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  },
  operations_admin: {
    label: 'Operations Admin',
    perms: ['dashboard', 'audits', 'inventory', 'catalog', 'pricing_matrix', 'contracts', 'logistics', 'users_kyc'],
    badgeClass: 'bg-blue-100 text-blue-800 border-blue-200',
  },
  finance_admin: {
    label: 'Finance Admin',
    perms: ['dashboard', 'contracts', 'finance', 'pricing_matrix'],
    badgeClass: 'bg-purple-100 text-purple-800 border-purple-200',
  },
  support_admin: {
    label: 'Support Admin',
    perms: ['dashboard', 'disputes', 'support', 'users_kyc'],
    badgeClass: 'bg-amber-100 text-amber-800 border-amber-200',
  },
  custom: {
    label: 'Custom Role',
    perms: ['dashboard'],
    badgeClass: 'bg-slate-100 text-slate-800 border-slate-200',
  },
};

export function RolesManagementPage() {
  const { user: currentUser } = useAuth();
  const [admins, setAdmins] = useState<AdminMember[]>([]);
  const [loading, setLoading] = useState(true);
  const [searchQuery, setSearchQuery] = useState('');
  const [roleFilter, setRoleFilter] = useState('all');
  const [actionSuccess, setActionSuccess] = useState('');

  // Modal 1: Add New Admin
  const [showAddModal, setShowAddModal] = useState(false);
  const [creating, setCreating] = useState(false);
  const [createError, setCreateError] = useState('');
  const [newAdmin, setNewAdmin] = useState({
    full_name: '',
    email: '',
    phone: '',
    password: '',
    role: 'operations_admin',
    permissions: ROLE_PRESETS.operations_admin.perms,
  });

  // Modal 2: Edit Feature Access & Role
  const [editingAdmin, setEditingAdmin] = useState<AdminMember | null>(null);
  const [editRole, setEditRole] = useState('operations_admin');
  const [editPermissions, setEditPermissions] = useState<string[]>([]);
  const [updating, setUpdating] = useState(false);
  const [updateError, setUpdateError] = useState('');
  const toast = useToast();
  const [confirmAction, setConfirmAction] = useState<{
    type: 'revoke' | 'ban';
    adminId: string;
    adminName: string;
    currentBanned?: boolean;
  } | null>(null);
  const [confirmSubmitting, setConfirmSubmitting] = useState(false);

  async function loadAdmins() {
    setLoading(true);
    try {
      const res = await api.get('/api/v1/admin/admins');
      setAdmins(Array.isArray(res.data) ? res.data : []);
    } catch {
      setAdmins([]);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadAdmins();
  }, []);

  // Quick feedback notification
  function showBanner(msg: string) {
    setActionSuccess(msg);
    setTimeout(() => setActionSuccess(''), 4000);
  }

  // Handle Add Admin submission
  async function handleCreateAdmin(e: React.FormEvent) {
    e.preventDefault();
    setCreating(true);
    setCreateError('');
    try {
      await api.post('/api/v1/admin/admins', {
        full_name: newAdmin.full_name.trim(),
        email: newAdmin.email.trim(),
        phone: newAdmin.phone.trim(),
        password: newAdmin.password,
        role: newAdmin.role,
        permissions: newAdmin.role === 'super_admin' ? ['*'] : newAdmin.permissions,
      });
      setShowAddModal(false);
      setNewAdmin({
        full_name: '',
        email: '',
        phone: '',
        password: '',
        role: 'operations_admin',
        permissions: ROLE_PRESETS.operations_admin.perms,
      });
      showBanner(`New administrator "${newAdmin.full_name || newAdmin.email}" created successfully!`);
      loadAdmins();
    } catch (err: any) {
      setCreateError(err?.response?.data?.error || 'Failed to create new administrator account');
    } finally {
      setCreating(false);
    }
  }

  // Handle Edit Permissions submission
  async function handleSaveEditedPermissions(e: React.FormEvent) {
    e.preventDefault();
    if (!editingAdmin) return;
    setUpdating(true);
    setUpdateError('');
    try {
      const permsToSave = editRole === 'super_admin' ? ['*'] : editPermissions;
      await api.post(`/api/v1/admin/users/${editingAdmin.id}/role`, {
        role: editRole,
        permissions: permsToSave,
        is_admin: true,
      });
      setEditingAdmin(null);
      showBanner(`Permissions updated successfully for ${editingAdmin.full_name || editingAdmin.email}`);
      loadAdmins();
    } catch (err: any) {
      setUpdateError(err?.response?.data?.error || 'Failed to update feature permissions');
    } finally {
      setUpdating(false);
    }
  }

  // Toggle user admin revocation
  function handleRevokeAdmin(adminId: string, adminName: string) {
    setConfirmAction({ type: 'revoke', adminId, adminName });
  }

  // Toggle suspension
  function handleToggleBan(adminId: string, currentBanned: boolean, adminName: string) {
    setConfirmAction({ type: 'ban', adminId, adminName, currentBanned });
  }

  async function executeConfirmAction() {
    if (!confirmAction) return;
    setConfirmSubmitting(true);
    try {
      if (confirmAction.type === 'revoke') {
        await api.post(`/api/v1/admin/users/${confirmAction.adminId}/role`, {
          is_admin: false,
          role: null,
          permissions: [],
        });
        showBanner(`Admin privileges revoked for ${confirmAction.adminName}`);
        toast.success('Admin access revoked', confirmAction.adminName);
      } else {
        const action = confirmAction.currentBanned ? 'activate' : 'suspend';
        await api.post(`/api/v1/admin/users/${confirmAction.adminId}/ban`, {
          is_banned: !confirmAction.currentBanned,
          reason: !confirmAction.currentBanned ? 'Suspended by Super Administrator' : null,
        });
        showBanner(`Administrator "${confirmAction.adminName}" has been ${action === 'suspend' ? 'suspended' : 'reactivated'}`);
        toast.success(action === 'suspend' ? 'Admin suspended' : 'Admin reactivated', confirmAction.adminName);
      }
      setConfirmAction(null);
      loadAdmins();
    } catch (err: any) {
      toast.error('Action failed', err?.response?.data?.error || 'Could not update administrator status');
    } finally {
      setConfirmSubmitting(false);
    }
  }

  // Permission selection helper
  function togglePermission(permId: string, list: string[], setList: (arr: string[]) => void) {
    if (list.includes(permId)) {
      setList(list.filter((p) => p !== permId));
    } else {
      setList([...list, permId]);
    }
  }

  // Apply Role Preset
  function applyRolePreset(roleKey: string, setRole: (r: string) => void, setPerms: (p: string[]) => void) {
    setRole(roleKey);
    const preset = ROLE_PRESETS[roleKey];
    if (preset) {
      setPerms([...preset.perms]);
    }
  }

  // Filter admins
  const filteredAdmins = admins.filter((a) => {
    const q = searchQuery.toLowerCase().trim();
    const matchSearch =
      !q ||
      (a.full_name || '').toLowerCase().includes(q) ||
      (a.email || '').toLowerCase().includes(q) ||
      (a.phone || '').includes(q);
    const matchRole = roleFilter === 'all' || a.admin_role === roleFilter;
    return matchSearch && matchRole;
  });

  // Calculate summary counts
  const totalCount = admins.length;
  const superCount = admins.filter((a) => a.admin_role === 'super_admin').length;
  const opsCount = admins.filter((a) => a.admin_role === 'operations_admin').length;
  const finCount = admins.filter((a) => a.admin_role === 'finance_admin').length;
  const suppCount = admins.filter((a) => a.admin_role === 'support_admin').length;

  return (
    <div className="space-y-6 max-w-7xl">
      {/* Top Header Banner */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-xl font-bold text-slate-900">Role-Based Access Control (RBAC) &amp; Admin Users</h1>
            <Badge className="bg-emerald-100 text-emerald-800 border-emerald-300">
              Super Admin Control
            </Badge>
          </div>
          <p className="text-xs text-slate-500 mt-1 max-w-3xl">
            Super Administrator can invite new admin members, assign operational roles, and selectively grant or revoke access to individual platform features.
          </p>
        </div>

        <Button
          onClick={() => setShowAddModal(true)}
          className="bg-emerald-600 hover:bg-emerald-700 text-white text-xs gap-2 shrink-0 shadow-sm"
        >
          <Plus className="w-4 h-4" /> Add New Admin User
        </Button>
      </div>

      {/* Success Notification Alert */}
      {actionSuccess && (
        <div className="p-3 bg-emerald-50 text-emerald-800 text-xs rounded-xl border border-emerald-200 font-medium flex items-center gap-2.5 animate-fadeIn">
          <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
          <span>{actionSuccess}</span>
        </div>
      )}

      {/* Stats Cards */}
      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-3">
        <Card className="border-slate-200">
          <CardContent className="p-3.5 flex items-center justify-between">
            <div>
              <div className="text-[11px] font-semibold text-slate-500">Total Admins</div>
              <div className="text-xl font-bold text-slate-900 mt-0.5">{totalCount}</div>
            </div>
            <div className="w-8 h-8 rounded-lg bg-slate-100 text-slate-600 flex items-center justify-center font-bold text-sm">
              {totalCount}
            </div>
          </CardContent>
        </Card>

        <Card className="border-slate-200">
          <CardContent className="p-3.5 flex items-center justify-between">
            <div>
              <div className="text-[11px] font-semibold text-emerald-700">Super Admins</div>
              <div className="text-xl font-bold text-emerald-700 mt-0.5">{superCount}</div>
            </div>
            <div className="w-8 h-8 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center font-bold text-sm">
              <ShieldCheck className="w-4 h-4" />
            </div>
          </CardContent>
        </Card>

        <Card className="border-slate-200">
          <CardContent className="p-3.5 flex items-center justify-between">
            <div>
              <div className="text-[11px] font-semibold text-blue-700">Operations Admins</div>
              <div className="text-xl font-bold text-blue-700 mt-0.5">{opsCount}</div>
            </div>
            <div className="w-8 h-8 rounded-lg bg-blue-50 text-blue-600 flex items-center justify-center font-bold text-sm">
              OP
            </div>
          </CardContent>
        </Card>

        <Card className="border-slate-200">
          <CardContent className="p-3.5 flex items-center justify-between">
            <div>
              <div className="text-[11px] font-semibold text-purple-700">Finance Admins</div>
              <div className="text-xl font-bold text-purple-700 mt-0.5">{finCount}</div>
            </div>
            <div className="w-8 h-8 rounded-lg bg-purple-50 text-purple-600 flex items-center justify-center font-bold text-sm">
              ₹
            </div>
          </CardContent>
        </Card>

        <Card className="border-slate-200">
          <CardContent className="p-3.5 flex items-center justify-between">
            <div>
              <div className="text-[11px] font-semibold text-amber-700">Support Admins</div>
              <div className="text-xl font-bold text-amber-700 mt-0.5">{suppCount}</div>
            </div>
            <div className="w-8 h-8 rounded-lg bg-amber-50 text-amber-600 flex items-center justify-center font-bold text-sm">
              CS
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Admins Table Card */}
      <Card>
        <CardHeader className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b">
          <div>
            <CardTitle className="text-base flex items-center gap-2">
              <Shield className="w-4 h-4 text-emerald-600" />
              Active Admin Personnel &amp; Feature Access Rights
            </CardTitle>
            <p className="text-xs text-slate-500 mt-0.5">
              Click &quot;Edit Permissions&quot; to customize feature checkboxes for any admin.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <div className="relative">
              <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <Input
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search name, email, phone..."
                className="pl-8 text-xs h-8 w-48 sm:w-56"
              />
            </div>

            <select
              value={roleFilter}
              onChange={(e) => setRoleFilter(e.target.value)}
              className="text-xs h-8 px-2.5 rounded-lg border border-slate-300 bg-white text-slate-700 font-medium"
            >
              <option value="all">All Roles</option>
              <option value="super_admin">Super Admin</option>
              <option value="operations_admin">Operations Admin</option>
              <option value="finance_admin">Finance Admin</option>
              <option value="support_admin">Support Admin</option>
            </select>
          </div>
        </CardHeader>

        <CardContent className="pt-0">
          {loading ? (
            <div className="py-12 text-center text-xs text-slate-400">Loading administrators directory...</div>
          ) : filteredAdmins.length === 0 ? (
            <div className="py-12 text-center text-xs text-slate-500">
              No administrators found matching your search.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <Table>
                <thead>
                  <tr>
                    <Th>Administrator</Th>
                    <Th>Assigned Role</Th>
                    <Th>Granted Feature Access</Th>
                    <Th>Status</Th>
                    <Th className="text-right">Actions</Th>
                  </tr>
                </thead>
                <tbody>
                  {filteredAdmins.map((a) => {
                    const isSelf = currentUser?.id === a.id;
                    const isSuper = a.admin_role === 'super_admin';
                    const roleConfig = ROLE_PRESETS[a.admin_role] || ROLE_PRESETS.custom;
                    const perms = Array.isArray(a.admin_permissions) ? a.admin_permissions : [];

                    return (
                      <tr key={a.id} className="border-t border-slate-100 hover:bg-slate-50/60 transition-colors">
                        <Td>
                          <div className="flex items-center gap-3">
                            <div className="w-9 h-9 rounded-xl bg-slate-900 text-white flex items-center justify-center font-bold text-xs shrink-0 shadow-sm">
                              {(a.full_name || a.email || 'A').charAt(0).toUpperCase()}
                            </div>
                            <div>
                              <div className="font-bold text-slate-900 text-xs flex items-center gap-1.5">
                                {a.full_name || 'Admin Personnel'}
                                {isSelf && (
                                  <span className="text-[10px] bg-slate-100 text-slate-600 px-1.5 py-0.2 rounded font-normal">
                                    You
                                  </span>
                                )}
                              </div>
                              <div className="text-[11px] text-slate-500 flex items-center gap-2 mt-0.5">
                                <span>{a.email}</span>
                                {a.phone && (
                                  <>
                                    <span>•</span>
                                    <span>{a.phone}</span>
                                  </>
                                )}
                              </div>
                            </div>
                          </div>
                        </Td>

                        <Td>
                          <Badge className={`${roleConfig.badgeClass} text-[11px] font-semibold border`}>
                            {roleConfig.label}
                          </Badge>
                        </Td>

                        <Td>
                          <div className="flex flex-wrap gap-1 max-w-lg">
                            {isSuper ? (
                              <span className="text-[11px] font-bold px-2 py-0.5 rounded-md bg-emerald-50 text-emerald-700 border border-emerald-200 flex items-center gap-1">
                                <CheckCircle2 className="w-3 h-3 text-emerald-600" />
                                All Platform Features (100% Unrestricted Access)
                              </span>
                            ) : perms.length === 0 ? (
                              <span className="text-[11px] text-slate-400 italic">No features assigned</span>
                            ) : (
                              perms.map((p) => {
                                const mod = FEATURE_MODULES.find((m) => m.id === p);
                                return (
                                  <span
                                    key={p}
                                    title={mod?.description}
                                    className="text-[10px] bg-slate-100 text-slate-700 font-medium px-1.5 py-0.5 rounded border border-slate-200"
                                  >
                                    {mod?.label || p}
                                  </span>
                                );
                              })
                            )}
                          </div>
                        </Td>

                        <Td>
                          {a.is_banned ? (
                            <Badge className="bg-red-100 text-red-700 border-red-200">Suspended</Badge>
                          ) : (
                            <Badge className="bg-emerald-100 text-emerald-700 border-emerald-200">Active</Badge>
                          )}
                        </Td>

                        <Td className="text-right">
                          <div className="flex items-center justify-end gap-1.5">
                            <Button
                              size="sm"
                              variant="outline"
                              onClick={() => {
                                setEditingAdmin(a);
                                setEditRole(a.admin_role || 'operations_admin');
                                setEditPermissions(
                                  a.admin_role === 'super_admin'
                                    ? FEATURE_MODULES.map((m) => m.id)
                                    : Array.isArray(a.admin_permissions)
                                    ? a.admin_permissions
                                    : []
                                );
                              }}
                              className="h-7 text-xs gap-1 border-slate-300 text-slate-700 hover:bg-slate-100"
                            >
                              <Key className="w-3 h-3 text-emerald-600" />
                              Edit Permissions
                            </Button>

                            {!isSelf && !isSuper && (
                              <>
                                <Button
                                  size="sm"
                                  variant="ghost"
                                  onClick={() => handleToggleBan(a.id, Boolean(a.is_banned), a.full_name || a.email)}
                                  className={`h-7 text-xs px-2 ${
                                    a.is_banned
                                      ? 'text-emerald-600 hover:bg-emerald-50'
                                      : 'text-amber-600 hover:bg-amber-50'
                                  }`}
                                  title={a.is_banned ? 'Reactivate Admin' : 'Suspend Admin'}
                                >
                                  <Ban className="w-3.5 h-3.5" />
                                </Button>

                                <Button
                                  size="sm"
                                  variant="ghost"
                                  onClick={() => handleRevokeAdmin(a.id, a.full_name || a.email)}
                                  className="h-7 text-xs px-2 text-red-600 hover:bg-red-50"
                                  title="Revoke Admin Access"
                                >
                                  <Trash2 className="w-3.5 h-3.5" />
                                </Button>
                              </>
                            )}
                          </div>
                        </Td>
                      </tr>
                    );
                  })}
                </tbody>
              </Table>
            </div>
          )}
        </CardContent>
      </Card>

      {/* ======================================================== */}
      {/* MODAL 1: ADD NEW ADMIN WITH GRANULAR FEATURE PERMISSIONS */}
      {/* ======================================================== */}
      {showAddModal && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-3 sm:p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-2xl w-full p-6 space-y-5 border border-slate-200 shadow-2xl my-8">
            <div className="flex items-center justify-between border-b pb-3">
              <div>
                <h3 className="text-lg font-bold text-slate-900 flex items-center gap-2">
                  <Plus className="w-5 h-5 text-emerald-600" />
                  Add New Administrator / Team Member
                </h3>
                <p className="text-xs text-slate-500 mt-0.5">
                  Create administrative login credentials and choose exactly which platform features this person can access.
                </p>
              </div>
              <button
                onClick={() => setShowAddModal(false)}
                className="p-1 rounded-lg text-slate-400 hover:bg-slate-100 hover:text-slate-700"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {createError && (
              <div className="p-3 rounded-lg bg-red-50 text-red-700 text-xs font-semibold border border-red-200 flex items-center gap-2">
                <AlertCircle className="w-4 h-4 text-red-600 shrink-0" />
                <span>{createError}</span>
              </div>
            )}

            <form onSubmit={handleCreateAdmin} className="space-y-4">
              {/* Personal Details */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700 block mb-1">Full Name *</label>
                  <Input
                    value={newAdmin.full_name}
                    onChange={(e) => setNewAdmin({ ...newAdmin, full_name: e.target.value })}
                    placeholder="e.g. Ramesh Patel"
                    required
                  />
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700 block mb-1">Phone Number</label>
                  <div className="relative">
                    <Phone className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                    <Input
                      value={newAdmin.phone}
                      onChange={(e) => setNewAdmin({ ...newAdmin, phone: e.target.value })}
                      placeholder="9876543210"
                      className="pl-8"
                    />
                  </div>
                </div>
              </div>

              {/* Login Credentials */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="text-xs font-semibold text-slate-700 block mb-1">Work Email Address *</label>
                  <div className="relative">
                    <Mail className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                    <Input
                      type="email"
                      value={newAdmin.email}
                      onChange={(e) => setNewAdmin({ ...newAdmin, email: e.target.value })}
                      placeholder="ramesh@phonerent.app"
                      className="pl-8"
                      required
                    />
                  </div>
                </div>
                <div>
                  <label className="text-xs font-semibold text-slate-700 block mb-1">Login Password *</label>
                  <Input
                    type="password"
                    value={newAdmin.password}
                    onChange={(e) => setNewAdmin({ ...newAdmin, password: e.target.value })}
                    placeholder="Min 6 characters"
                    required
                  />
                </div>
              </div>

              {/* Role Selection */}
              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1.5">
                  Administrative Clearance Role
                </label>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
                  {[
                    { key: 'operations_admin', label: 'Operations Admin' },
                    { key: 'finance_admin', label: 'Finance Admin' },
                    { key: 'support_admin', label: 'Support Admin' },
                    { key: 'super_admin', label: 'Super Admin (Full)' },
                  ].map((r) => (
                    <button
                      key={r.key}
                      type="button"
                      onClick={() =>
                        applyRolePreset(
                          r.key,
                          (val) => setNewAdmin((prev) => ({ ...prev, role: val })),
                          (perms) => setNewAdmin((prev) => ({ ...prev, permissions: perms }))
                        )
                      }
                      className={`p-2 rounded-xl border text-xs font-semibold text-left transition-all ${
                        newAdmin.role === r.key
                          ? 'border-emerald-600 bg-emerald-50 text-emerald-900 shadow-sm'
                          : 'border-slate-200 bg-white text-slate-700 hover:border-slate-300'
                      }`}
                    >
                      <div className="flex items-center justify-between">
                        <span>{r.label}</span>
                        {newAdmin.role === r.key && <Check className="w-3 h-3 text-emerald-600" />}
                      </div>
                    </button>
                  ))}
                </div>
              </div>

              {/* Feature Access Checkboxes */}
              <div className="pt-2 border-t border-slate-200 space-y-2.5">
                <div className="flex items-center justify-between">
                  <div>
                    <label className="text-xs font-bold text-slate-900 block">
                      Feature Access Permissions ({newAdmin.permissions.length} selected)
                    </label>
                    <span className="text-[11px] text-slate-500">
                      Super Admin can toggle individual features for this person below:
                    </span>
                  </div>

                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() =>
                        setNewAdmin((prev) => ({
                          ...prev,
                          permissions: FEATURE_MODULES.map((m) => m.id),
                        }))
                      }
                      className="text-[11px] text-emerald-700 font-semibold px-2 py-0.5 rounded bg-emerald-50 hover:bg-emerald-100"
                    >
                      Select All
                    </button>
                    <button
                      type="button"
                      onClick={() =>
                        setNewAdmin((prev) => ({
                          ...prev,
                          permissions: [],
                        }))
                      }
                      className="text-[11px] text-slate-600 font-semibold px-2 py-0.5 rounded bg-slate-100 hover:bg-slate-200"
                    >
                      Clear All
                    </button>
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 max-h-60 overflow-y-auto p-1 border rounded-xl bg-slate-50/50">
                  {FEATURE_MODULES.map((mod) => {
                    const isChecked =
                      newAdmin.role === 'super_admin' || newAdmin.permissions.includes(mod.id);

                    return (
                      <label
                        key={mod.id}
                        className={`flex items-start gap-2.5 p-2 rounded-lg border cursor-pointer transition-colors ${
                          isChecked
                            ? 'bg-white border-emerald-300 shadow-xs'
                            : 'bg-white/60 border-slate-200 opacity-70'
                        }`}
                      >
                        <input
                          type="checkbox"
                          checked={isChecked}
                          disabled={newAdmin.role === 'super_admin'}
                          onChange={() =>
                            togglePermission(
                              mod.id,
                              newAdmin.permissions,
                              (arr) => setNewAdmin((prev) => ({ ...prev, permissions: arr }))
                            )
                          }
                          className="mt-0.5 w-4 h-4 rounded text-emerald-600 focus:ring-emerald-500"
                        />
                        <div className="flex-1 min-w-0">
                          <div className="text-xs font-semibold text-slate-900 flex items-center justify-between">
                            <span>{mod.label}</span>
                            <span className="text-[9px] text-slate-400 uppercase tracking-wider font-normal">
                              {mod.category}
                            </span>
                          </div>
                          <p className="text-[10px] text-slate-500 line-clamp-1 mt-0.5">
                            {mod.description}
                          </p>
                        </div>
                      </label>
                    );
                  })}
                </div>
              </div>

              {/* Buttons */}
              <div className="flex items-center justify-end gap-3 pt-4 border-t border-slate-100">
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => setShowAddModal(false)}
                  className="text-xs"
                >
                  Cancel
                </Button>
                <Button
                  type="submit"
                  disabled={creating}
                  className="bg-emerald-600 hover:bg-emerald-700 text-white text-xs"
                >
                  {creating ? 'Creating Administrator...' : 'Create Admin Account'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ======================================================== */}
      {/* MODAL 2: EDIT FEATURE ACCESS PERMISSIONS (SUPER ADMIN)   */}
      {/* ======================================================== */}
      {editingAdmin && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-3 sm:p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-2xl w-full p-6 space-y-5 border border-slate-200 shadow-2xl my-8">
            <div className="flex items-center justify-between border-b pb-3">
              <div>
                <h3 className="text-lg font-bold text-slate-900 flex items-center gap-2">
                  <Key className="w-5 h-5 text-emerald-600" />
                  Edit Feature Permissions: {editingAdmin.full_name || editingAdmin.email}
                </h3>
                <p className="text-xs text-slate-500 mt-0.5">
                  Super Admin can select or remove individual feature permissions for this user.
                </p>
              </div>
              <button
                onClick={() => setEditingAdmin(null)}
                className="p-1 rounded-lg text-slate-400 hover:bg-slate-100 hover:text-slate-700"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {updateError && (
              <div className="p-3 rounded-lg bg-red-50 text-red-700 text-xs font-semibold border border-red-200 flex items-center gap-2">
                <AlertCircle className="w-4 h-4 text-red-600 shrink-0" />
                <span>{updateError}</span>
              </div>
            )}

            <form onSubmit={handleSaveEditedPermissions} className="space-y-4">
              {/* User Summary Card */}
              <div className="p-3 bg-slate-50 rounded-xl border border-slate-200 flex items-center justify-between text-xs">
                <div>
                  <div className="font-bold text-slate-900">{editingAdmin.full_name || 'Admin Member'}</div>
                  <div className="text-slate-500 text-[11px]">{editingAdmin.email} • +91 {editingAdmin.phone || 'N/A'}</div>
                </div>
                <Badge className={ROLE_PRESETS[editingAdmin.admin_role]?.badgeClass || 'bg-slate-100 text-slate-800'}>
                  Current: {ROLE_PRESETS[editingAdmin.admin_role]?.label || editingAdmin.admin_role}
                </Badge>
              </div>

              {/* Assigned Role */}
              <div>
                <label className="text-xs font-semibold text-slate-700 block mb-1.5">
                  Change Clearance Role
                </label>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
                  {[
                    { key: 'operations_admin', label: 'Operations Admin' },
                    { key: 'finance_admin', label: 'Finance Admin' },
                    { key: 'support_admin', label: 'Support Admin' },
                    { key: 'super_admin', label: 'Super Admin (Full)' },
                  ].map((r) => (
                    <button
                      key={r.key}
                      type="button"
                      onClick={() =>
                        applyRolePreset(
                          r.key,
                          setEditRole,
                          setEditPermissions
                        )
                      }
                      className={`p-2 rounded-xl border text-xs font-semibold text-left transition-all ${
                        editRole === r.key
                          ? 'border-emerald-600 bg-emerald-50 text-emerald-900 shadow-sm'
                          : 'border-slate-200 bg-white text-slate-700 hover:border-slate-300'
                      }`}
                    >
                      <div className="flex items-center justify-between">
                        <span>{r.label}</span>
                        {editRole === r.key && <Check className="w-3 h-3 text-emerald-600" />}
                      </div>
                    </button>
                  ))}
                </div>
              </div>

              {/* Granular Feature Checkboxes */}
              <div className="pt-2 border-t border-slate-200 space-y-2.5">
                <div className="flex items-center justify-between">
                  <div>
                    <label className="text-xs font-bold text-slate-900 block">
                      Feature Access Permissions ({editPermissions.length} / {FEATURE_MODULES.length} Granted)
                    </label>
                    <span className="text-[11px] text-slate-500">
                      Check each feature this administrator is permitted to access:
                    </span>
                  </div>

                  <div className="flex items-center gap-1.5">
                    <button
                      type="button"
                      onClick={() => setEditPermissions(FEATURE_MODULES.map((m) => m.id))}
                      className="text-[11px] text-emerald-700 font-semibold px-2 py-0.5 rounded bg-emerald-50 hover:bg-emerald-100"
                    >
                      Select All
                    </button>
                    <button
                      type="button"
                      onClick={() => setEditPermissions([])}
                      className="text-[11px] text-slate-600 font-semibold px-2 py-0.5 rounded bg-slate-100 hover:bg-slate-200"
                    >
                      Clear All
                    </button>
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 max-h-64 overflow-y-auto p-1.5 border rounded-xl bg-slate-50/50">
                  {FEATURE_MODULES.map((mod) => {
                    const isChecked =
                      editRole === 'super_admin' || editPermissions.includes(mod.id);

                    return (
                      <label
                        key={mod.id}
                        className={`flex items-start gap-2.5 p-2 rounded-lg border cursor-pointer transition-colors ${
                          isChecked
                            ? 'bg-white border-emerald-300 shadow-xs'
                            : 'bg-white/60 border-slate-200 opacity-60'
                        }`}
                      >
                        <input
                          type="checkbox"
                          checked={isChecked}
                          disabled={editRole === 'super_admin'}
                          onChange={() =>
                            togglePermission(mod.id, editPermissions, setEditPermissions)
                          }
                          className="mt-0.5 w-4 h-4 rounded text-emerald-600 focus:ring-emerald-500"
                        />
                        <div className="flex-1 min-w-0">
                          <div className="text-xs font-semibold text-slate-900 flex items-center justify-between">
                            <span>{mod.label}</span>
                            <span className="text-[9px] text-slate-400 uppercase tracking-wider font-normal">
                              {mod.category}
                            </span>
                          </div>
                          <p className="text-[10px] text-slate-500 line-clamp-1 mt-0.5">
                            {mod.description}
                          </p>
                        </div>
                      </label>
                    );
                  })}
                </div>
              </div>

              {/* Action Buttons */}
              <div className="flex items-center justify-end gap-3 pt-4 border-t border-slate-100">
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => setEditingAdmin(null)}
                  className="text-xs"
                >
                  Cancel
                </Button>
                <Button
                  type="submit"
                  disabled={updating}
                  className="bg-emerald-600 hover:bg-emerald-700 text-white text-xs"
                >
                  {updating ? 'Saving Changes...' : 'Save Feature Access'}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      <Modal
        open={Boolean(confirmAction)}
        onClose={() => !confirmSubmitting && setConfirmAction(null)}
        title={confirmAction?.type === 'revoke'
          ? 'Revoke Administrator Privileges'
          : confirmAction?.currentBanned ? 'Reactivate Administrator Account' : 'Suspend Administrator Account'}
        description={confirmAction?.type === 'revoke'
          ? `Revoke admin access for "${confirmAction?.adminName || ''}"? They will lose console access immediately.`
          : `${confirmAction?.currentBanned ? 'Reactivate' : 'Suspend'} administrator "${confirmAction?.adminName || ''}"?`}
        variant="warning"
        size="sm"
        footer={(
          <div className="flex items-center justify-end gap-2">
            <Button variant="outline" size="sm" disabled={confirmSubmitting} onClick={() => setConfirmAction(null)}>
              Cancel
            </Button>
            <Button
              variant={confirmAction?.type === 'ban' && confirmAction.currentBanned ? 'default' : 'destructive'}
              size="sm"
              disabled={confirmSubmitting}
              onClick={executeConfirmAction}
            >
              {confirmSubmitting
                ? 'Updating...'
                : confirmAction?.type === 'revoke'
                  ? 'Revoke Access'
                  : confirmAction?.currentBanned ? 'Reactivate' : 'Suspend Admin'}
            </Button>
          </div>
        )}
      >
        <p className="text-xs text-slate-600">
          This change takes effect immediately across active admin portal sessions.
        </p>
      </Modal>
    </div>
  );
}
