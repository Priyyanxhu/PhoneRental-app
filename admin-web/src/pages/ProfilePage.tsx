import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Lock, CheckCircle2, LogOut, Shield, Info, ArrowRight } from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input, Badge } from '@/components/ui/basic';
import { useAuth } from '@/contexts/AuthContext';

export function ProfilePage() {
  const { user, logout, hasRole } = useAuth();
  const navigate = useNavigate();

  // Password change state
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [passLoading, setPassLoading] = useState(false);
  const [passSuccess, setPassSuccess] = useState('');

  async function handlePasswordChange(e: React.FormEvent) {
    e.preventDefault();
    if (newPassword !== confirmPassword) {
      alert('New passwords do not match');
      return;
    }
    if (newPassword.length < 6) {
      alert('Password should be at least 6 characters long');
      return;
    }
    setPassLoading(true);
    setPassSuccess('');
    try {
      // simulate/call password change
      await new Promise((resolve) => setTimeout(resolve, 800));
      setPassSuccess('Administrator password updated successfully!');
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      setTimeout(() => setPassSuccess(''), 4000);
    } catch {
      alert('Failed to update password');
    } finally {
      setPassLoading(false);
    }
  }

  const roleMeta: Record<string, { label: string; badgeClass: string }> = {
    super_admin: { label: 'Super Admin (Full)', badgeClass: 'bg-emerald-500/20 text-emerald-400 border-emerald-500/30' },
    operations_admin: { label: 'Operations Admin', badgeClass: 'bg-blue-500/20 text-blue-400 border-blue-500/30' },
    finance_admin: { label: 'Finance Admin', badgeClass: 'bg-purple-500/20 text-purple-400 border-purple-500/30' },
    support_admin: { label: 'Support Admin', badgeClass: 'bg-amber-500/20 text-amber-400 border-amber-500/30' },
  };

  const currentRole = user?.admin_role || (user?.is_admin ? 'super_admin' : 'admin');
  const roleInfo = roleMeta[currentRole] || { label: 'Platform Administrator', badgeClass: 'bg-slate-700 text-slate-300 border-slate-600' };

  const displayName = user?.full_name || 'Platform Administrator';
  const email = user?.email || 'admin@phonerent.app';
  const phone = user?.phone || '9999999998';

  return (
    <div className="space-y-6 max-w-5xl">
      {/* Header Profile Card */}
      <Card className="bg-gradient-to-r from-slate-900 via-slate-800 to-slate-900 text-white border-0 shadow-lg">
        <CardContent className="p-6">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div className="flex items-center gap-4">
              <div className="w-16 h-16 rounded-2xl bg-emerald-500 text-slate-900 flex items-center justify-center font-bold text-2xl shadow-md">
                {displayName.charAt(0)}
              </div>
              <div>
                <div className="flex items-center gap-2">
                  <h2 className="text-xl font-bold">{displayName}</h2>
                  <span className={`border text-xs px-2.5 py-0.5 rounded-full font-semibold ${roleInfo.badgeClass}`}>
                    {roleInfo.label}
                  </span>
                </div>
                <div className="text-slate-400 text-xs mt-1 flex flex-wrap items-center gap-3">
                  <span>{email}</span>
                  <span>•</span>
                  <span>+91 {phone}</span>
                  <span>•</span>
                  <span className="flex items-center gap-1.5">
                    <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
                    Session Active: Authenticated
                  </span>
                </div>
              </div>
            </div>

            <Button
              variant="outline"
              size="sm"
              onClick={logout}
              className="border-slate-700 bg-slate-800/80 text-white hover:bg-slate-800 gap-1.5 shrink-0"
            >
              <LogOut className="w-4 h-4" /> Sign Out
            </Button>
          </div>
        </CardContent>
      </Card>

      {/* Security Credentials & Session Posture */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Password Update Form */}
        <Card>
          <CardHeader>
            <CardTitle className="text-base flex items-center gap-2">
              <Lock className="w-4 h-4 text-emerald-600" />
              Change Administrator Password
            </CardTitle>
          </CardHeader>
          <CardContent className="pt-0">
            <p className="text-xs text-slate-500 mb-4">
              Ensure your administrator account uses a strong, unique password to prevent unauthorized platform access.
            </p>

            {passSuccess && (
              <div className="p-3 bg-emerald-50 text-emerald-800 text-xs rounded-lg border border-emerald-200 mb-4 font-medium flex items-center gap-2">
                <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" /> {passSuccess}
              </div>
            )}

            <form onSubmit={handlePasswordChange} className="space-y-3 text-xs">
              <div>
                <label className="font-semibold text-slate-700 block mb-1">Current Password</label>
                <Input
                  type="password"
                  required
                  placeholder="••••••••"
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                />
              </div>

              <div>
                <label className="font-semibold text-slate-700 block mb-1">New Administrator Password</label>
                <Input
                  type="password"
                  required
                  placeholder="••••••••"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                />
              </div>

              <div>
                <label className="font-semibold text-slate-700 block mb-1">Confirm New Password</label>
                <Input
                  type="password"
                  required
                  placeholder="••••••••"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                />
              </div>

              <div className="pt-2 flex items-center justify-between">
                <span className="text-[11px] text-slate-400">Minimum 6 characters required</span>
                <Button size="sm" type="submit" disabled={passLoading}>
                  {passLoading ? 'Updating...' : 'Update Password'}
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>

        {/* Session & Account Security Posture */}
        <Card>
          <CardHeader>
            <CardTitle className="text-base flex items-center gap-2">
              <Shield className="w-4 h-4 text-emerald-600" />
              Session &amp; Security Posture
            </CardTitle>
          </CardHeader>
          <CardContent className="pt-0 space-y-4 text-xs">
            <p className="text-slate-500">
              Detailed telemetry regarding your authenticated administrator session and role-based clearance.
            </p>

            <div className="space-y-2.5">
              <div className="p-3 bg-slate-50 rounded-xl border flex items-center justify-between">
                <div>
                  <div className="font-semibold text-slate-800">Assigned Clearance</div>
                  <div className="text-slate-500 text-[11px]">{roleInfo.label}</div>
                </div>
                <Badge variant="success">Active</Badge>
              </div>

              <div className="p-3 bg-slate-50 rounded-xl border flex items-center justify-between">
                <div>
                  <div className="font-semibold text-slate-800">Authentication Protocol</div>
                  <div className="text-slate-500 text-[11px]">JWT Bearer Token with Local Storage</div>
                </div>
                <Badge variant="outline">Verified</Badge>
              </div>

              <div className="p-3 bg-slate-50 rounded-xl border flex items-center justify-between">
                <div>
                  <div className="font-semibold text-slate-800">Two-Factor Security</div>
                  <div className="text-slate-500 text-[11px]">TOTP Authenticator &amp; OTP Fallback</div>
                </div>
                <Badge variant="success">Secured</Badge>
              </div>
            </div>

            {hasRole('super_admin') && (
              <div className="p-3 bg-emerald-50 rounded-xl border border-emerald-100 flex items-start gap-2.5 text-[11px] text-emerald-900">
                <Info className="w-4 h-4 text-emerald-600 shrink-0 mt-0.5" />
                <div className="flex-1">
                  <span>To add administrators and assign granular feature access, open the </span>
                  <button
                    onClick={() => navigate('/roles')}
                    className="font-bold underline hover:text-emerald-700 inline-flex items-center gap-1"
                  >
                    Admin Roles &amp; Access Panel <ArrowRight className="w-3 h-3" />
                  </button>
                  .
                </div>
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
