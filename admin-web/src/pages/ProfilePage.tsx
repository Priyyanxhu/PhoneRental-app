import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Lock, CheckCircle2, LogOut, Shield, Info, ArrowRight, DollarSign } from 'lucide-react';
import { api } from '@/lib/api';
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
  const [passError, setPassError] = useState('');

  async function handlePasswordChange(e: React.FormEvent) {
    e.preventDefault();
    setPassSuccess('');
    setPassError('');
    if (newPassword !== confirmPassword) {
      setPassError('New passwords do not match');
      return;
    }
    if (newPassword.length < 6) {
      setPassError('Password should be at least 6 characters long');
      return;
    }
    setPassLoading(true);
    try {
      // Real API call to change password
      const response = await api.put('/api/v1/admin/password', {
        currentPassword,
        newPassword,
      });

      if (response.data.success) {
        setPassSuccess('Administrator password updated successfully!');
        setCurrentPassword('');
        setNewPassword('');
        setConfirmPassword('');
      } else {
        setPassError(response.data.error || response.data.message || 'Failed to update password');
      }
    } catch (err: any) {
      setPassError(err?.response?.data?.error || 'Failed to update password');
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

  const hasPaymentAccess = hasRole('finance_admin') || hasRole('super_admin');

  const [paymentSetupData, setPaymentSetupData] = useState({
    payment_method: 'upi',
    upi_id: '',
    upi_name: '',
    account_number: '',
    ifsc_code: '',
    bank_name: '',
    account_holder_name: '',
    currentPassword: '',
    primary: true
  });

  const [saving, setSaving] = useState(false);
  const [saveMessage, setSaveMessage] = useState<string | null>(null);
  const [saveError, setSaveError] = useState<string | null>(null);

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
            {passError && (
              <div className="p-3 bg-red-50 text-red-800 text-xs rounded-lg border border-red-200 mb-4 font-medium">
                {passError}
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

        {/* Payment Method Configuration */}
        {hasPaymentAccess && (
          <Card>
            <CardHeader>
              <CardTitle className="text-base flex items-center gap-2">
                <DollarSign className="w-4 h-4 text-emerald-600" />
                Payment Method Configuration
              </CardTitle>
            </CardHeader>
            <CardContent className="pt-0">
              <p className="text-xs text-slate-500 mb-4">
                Configure UPI or bank account details for receiving payouts. This will be used for platform settlements.
              </p>

              <div className="space-y-3 mb-4">
                <div className="grid grid-cols-2 gap-3">
                  <Button
                    variant={paymentSetupData.payment_method === 'upi' ? 'default' : 'outline'}
                    size="sm"
                    onClick={() => setPaymentSetupData(prev => ({ ...prev, payment_method: 'upi' }))}
                    className="text-xs"
                  >
                    UPI Payment
                  </Button>
                  <Button
                    variant={paymentSetupData.payment_method === 'bank' ? 'default' : 'outline'}
                    size="sm"
                    onClick={() => setPaymentSetupData(prev => ({ ...prev, payment_method: 'bank' }))}
                    className="text-xs"
                  >
                    Bank Transfer
                  </Button>
                </div>
              </div>

              {/* UPI Form */}
              {paymentSetupData.payment_method === 'upi' && (
                <div className="space-y-3 text-xs">
                  <div>
                    <label className="font-semibold text-slate-700 block mb-1">UPI ID (VPA)</label>
                    <Input
                      type="text"
                      required
                      placeholder="username@paytm or username@phonepe"
                      value={paymentSetupData.upi_id}
                      onChange={(e) => setPaymentSetupData(prev => ({ ...prev, upi_id: e.target.value }))}
                    />
                  </div>

                  <div>
                    <label className="font-semibold text-slate-700 block mb-1">Account Holder Name</label>
                    <Input
                      type="text"
                      required
                      placeholder="Full name as on bank account"
                      value={paymentSetupData.upi_name}
                      onChange={(e) => setPaymentSetupData(prev => ({ ...prev, upi_name: e.target.value }))}
                    />
                  </div>
                </div>
              )}

              {/* Bank Form */}
              {paymentSetupData.payment_method === 'bank' && (
                <div className="space-y-3 text-xs">
                  <div>
                    <label className="font-semibold text-slate-700 block mb-1">Account Number</label>
                    <Input
                      type="text"
                      required
                      placeholder="16-digit account number"
                      value={paymentSetupData.account_number}
                      onChange={(e) => setPaymentSetupData(prev => ({ ...prev, account_number: e.target.value }))}
                    />
                  </div>

                  <div>
                    <label className="font-semibold text-slate-700 block mb-1">IFSC Code</label>
                    <Input
                      type="text"
                      required
                      placeholder="4 letter bank code + 6 digit branch code"
                      value={paymentSetupData.ifsc_code}
                      onChange={(e) => setPaymentSetupData(prev => ({ ...prev, ifsc_code: e.target.value }))}
                    />
                  </div>

                  <div>
                    <label className="font-semibold text-slate-700 block mb-1">Bank Name</label>
                    <Input
                      type="text"
                      required
                      placeholder="e.g., State Bank of India"
                      value={paymentSetupData.bank_name}
                      onChange={(e) => setPaymentSetupData(prev => ({ ...prev, bank_name: e.target.value }))}
                    />
                  </div>

                  <div>
                    <label className="font-semibold text-slate-700 block mb-1">Account Holder Name</label>
                    <Input
                      type="text"
                      required
                      placeholder="Full name as on bank account"
                      value={paymentSetupData.account_holder_name}
                      onChange={(e) => setPaymentSetupData(prev => ({ ...prev, account_holder_name: e.target.value }))}
                    />
                  </div>
                </div>
              )}

              <div className="mt-3 text-xs">
                <label className="font-semibold text-slate-700 block mb-1">Confirm Current Admin Password</label>
                <Input
                  type="password"
                  required
                  placeholder="Enter your current password to save payout settings"
                  value={paymentSetupData.currentPassword}
                  onChange={(e) => setPaymentSetupData(prev => ({ ...prev, currentPassword: e.target.value }))}
                />
              </div>

              <Button
                size="sm"
                onClick={async () => {
                  setSaving(true);
                  setSaveMessage(null);
                  setSaveError(null);

                  try {
                    if (!paymentSetupData.currentPassword.trim()) {
                      setSaveError('Please enter your current password to confirm this change');
                      setSaving(false);
                      return;
                    }
                    // Validate based on payment method
                    if (paymentSetupData.payment_method === 'upi') {
                      if (!paymentSetupData.upi_id || !paymentSetupData.upi_name) {
                        setSaveError('Please fill all UPI details');
                        setSaving(false);
                        return;
                      }
                    } else if (paymentSetupData.payment_method === 'bank') {
                      if (!paymentSetupData.account_number || !paymentSetupData.ifsc_code ||
                          !paymentSetupData.bank_name || !paymentSetupData.account_holder_name) {
                        setSaveError('Please fill all bank details');
                        setSaving(false);
                        return;
                      }
                    }

                    // Real API call to backend
                    const response = await api.put('/api/v1/admin/payout-account', {
                      upi_id: paymentSetupData.payment_method === 'upi' ? paymentSetupData.upi_id : undefined,
                      bank_account_no: paymentSetupData.payment_method === 'bank' ? paymentSetupData.account_number : undefined,
                      ifsc_code: paymentSetupData.payment_method === 'bank' ? paymentSetupData.ifsc_code : undefined,
                      account_holder_name: paymentSetupData.payment_method === 'upi' ? paymentSetupData.upi_name : paymentSetupData.account_holder_name,
                      currentPassword: paymentSetupData.currentPassword,
                    });

                    if (response.data.success) {
                      setSaveMessage('Payment method configuration saved successfully!');

                      // Reset form after successful save
                      setPaymentSetupData({
                        payment_method: 'upi',
                        upi_id: '',
                        upi_name: '',
                        account_number: '',
                        ifsc_code: '',
                        bank_name: '',
                        account_holder_name: '',
                        currentPassword: '',
                        primary: true
                      });
                    } else {
                      setSaveError(response.data.error || 'Failed to save payment method');
                    }
                  } catch (err: any) {
                    setSaveError(err?.response?.data?.error || 'Failed to save payment method. Please try again.');
                  } finally {
                    setSaving(false);
                  }
                }}
                disabled={saving || !paymentSetupData.currentPassword.trim() || (!paymentSetupData.upi_id && !paymentSetupData.account_number)}
                className="mt-4"
              >
                {saving ? 'Saving...' : 'Save Payment Method'}
              </Button>
              {saveMessage && (
                <div className="mt-2 p-2 bg-emerald-50 text-emerald-800 text-xs rounded-lg border border-emerald-200 font-medium">
                  {saveMessage}
                </div>
              )}
              {saveError && (
                <div className="mt-2 p-2 bg-red-50 text-red-800 text-xs rounded-lg border border-red-200 font-medium">
                  {saveError}
                </div>
              )}
            </CardContent>
          </Card>
        )}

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
