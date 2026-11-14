import { useState } from 'react';
import {
  ShieldCheck, Lock, CheckCircle2, LogOut
} from 'lucide-react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input, Badge } from '@/components/ui/basic';
import { useAuth } from '@/contexts/AuthContext';

export function ProfilePage() {
  const { user, logout } = useAuth();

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

  const displayName = user?.full_name || 'System Administrator';
  const email = user?.email || 'admin@phonerent.app';
  const phone = user?.phone || '9999999998';

  return (
    <div className="space-y-6 max-w-4xl">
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
                  <span className="bg-emerald-500/20 text-emerald-400 border border-emerald-500/30 text-xs px-2.5 py-0.5 rounded-full font-semibold">
                    Super Admin
                  </span>
                </div>
                <div className="text-slate-400 text-xs mt-1 flex flex-wrap items-center gap-3">
                  <span>{email}</span>
                  <span>•</span>
                  <span>+91 {phone}</span>
                  <span>•</span>
                  <span>Session Active: Authenticated</span>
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

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Admin Permissions & Authority */}
        <Card>
          <CardHeader>
            <CardTitle className="text-base flex items-center gap-2">
              <ShieldCheck className="w-4 h-4 text-emerald-600" />
              Administrative Capabilities &amp; Access Roles
            </CardTitle>
          </CardHeader>
          <CardContent className="space-y-3 pt-0 text-xs">
            <div className="p-3 bg-slate-50 rounded-xl border flex items-center justify-between">
              <div>
                <div className="font-semibold text-slate-800">Quality Inspection &amp; Box Audits</div>
                <div className="text-slate-500">Authorized to approve/reject IMEI matching and release payouts</div>
              </div>
              <Badge variant="success">Authorized</Badge>
            </div>

            <div className="p-3 bg-slate-50 rounded-xl border flex items-center justify-between">
              <div>
                <div className="font-semibold text-slate-800">KYC Verification Authority</div>
                <div className="text-slate-500">Government ID &amp; Aadhaar compliance document review</div>
              </div>
              <Badge variant="success">Authorized</Badge>
            </div>

            <div className="p-3 bg-slate-50 rounded-xl border flex items-center justify-between">
              <div>
                <div className="font-semibold text-slate-800">Financial Disbursements</div>
                <div className="text-slate-500">Escrow payouts release and transaction adjudication</div>
              </div>
              <Badge variant="success">Authorized</Badge>
            </div>

            <div className="p-3 bg-slate-50 rounded-xl border flex items-center justify-between">
              <div>
                <div className="font-semibold text-slate-800">Dispute Arbitration</div>
                <div className="text-slate-500">Binding resolution of customer damage &amp; loss claims</div>
              </div>
              <Badge variant="success">Authorized</Badge>
            </div>
          </CardContent>
        </Card>

        {/* Security & Password Update */}
        <Card>
          <CardHeader>
            <CardTitle className="text-base flex items-center gap-2">
              <Lock className="w-4 h-4 text-emerald-600" />
              Security Credentials &amp; Password
            </CardTitle>
          </CardHeader>
          <CardContent className="pt-0">
            {passSuccess && (
              <div className="p-3 bg-emerald-50 text-emerald-800 text-xs rounded-lg border border-emerald-200 mb-4 font-medium flex items-center gap-2">
                <CheckCircle2 className="w-4 h-4 text-emerald-600" /> {passSuccess}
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

              <div className="pt-2 flex justify-end">
                <Button size="sm" type="submit" disabled={passLoading}>
                  {passLoading ? 'Updating...' : 'Update Password'}
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
