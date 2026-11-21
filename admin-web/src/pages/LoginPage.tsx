import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldCheck, Lock, Mail, ArrowRight, KeyRound, X, CheckCircle2 } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
import { api } from '@/lib/api';
import { Button } from '@/components/ui/Button';
import { Input } from '@/components/ui/basic';
import { Card, CardContent, CardHeader } from '@/components/ui/Card';

export function LoginPage() {
  const { login } = useAuth();
  const nav = useNavigate();
  const [email, setEmail] = useState('admin@phonerent.app');
  const [password, setPassword] = useState('admin123');
  const [err, setErr] = useState('');
  const [loading, setLoading] = useState(false);

  // Forgot Password (Brevo Email OTP) state
  const [showForgot, setShowForgot] = useState(false);
  const [fpStep, setFpStep] = useState<'email' | 'reset' | 'done'>('email');
  const [fpEmail, setFpEmail] = useState('');
  const [fpOtp, setFpOtp] = useState('');
  const [fpNewPassword, setFpNewPassword] = useState('');
  const [fpConfirmPassword, setFpConfirmPassword] = useState('');
  const [fpLoading, setFpLoading] = useState(false);
  const [fpError, setFpError] = useState('');
  const [fpMessage, setFpMessage] = useState('');
  const [fpDevOtp, setFpDevOtp] = useState<string | null>(null);

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setErr('');
    setLoading(true);
    try {
      await login(email, password);
      nav('/dashboard');
    } catch (e: any) {
      const serverErr = e?.response?.data?.error;
      const msg = e?.message;
      if (serverErr) {
        setErr(serverErr);
      } else if (msg === 'Network Error' || e?.code === 'ERR_NETWORK') {
        setErr('Unable to connect to backend server. If the service is waking up, please wait a moment and try again.');
      } else {
        setErr(msg || 'Login failed. Check your admin credentials.');
      }
    } finally {
      setLoading(false);
    }
  }

  function fillDemoAdmin() {
    setEmail('admin@phonerent.app');
    setPassword('admin123');
  }

  function openForgotModal() {
    setFpEmail(email);
    setFpOtp('');
    setFpNewPassword('');
    setFpConfirmPassword('');
    setFpError('');
    setFpMessage('');
    setFpDevOtp(null);
    setFpStep('email');
    setShowForgot(true);
  }

  async function handleSendResetCode(e: React.FormEvent) {
    e.preventDefault();
    setFpError('');
    setFpLoading(true);
    try {
      const res = await api.post('/api/v1/users/forgot-password', { email: fpEmail.trim() });
      setFpMessage(res.data?.message || 'A 6-digit password reset code has been sent to your email.');
      setFpDevOtp(res.data?.devOtp || null);
      setFpStep('reset');
    } catch (e: any) {
      setFpError(e?.response?.data?.error || 'Could not send reset code.');
    } finally {
      setFpLoading(false);
    }
  }

  async function handleConfirmReset(e: React.FormEvent) {
    e.preventDefault();
    setFpError('');
    if (fpNewPassword.length < 6) {
      setFpError('New password must be at least 6 characters.');
      return;
    }
    if (fpNewPassword !== fpConfirmPassword) {
      setFpError('Passwords do not match.');
      return;
    }
    setFpLoading(true);
    try {
      const res = await api.post('/api/v1/users/reset-password', {
        email: fpEmail.trim(),
        otp: fpOtp.trim(),
        newPassword: fpNewPassword,
      });
      setFpMessage(res.data?.message || 'Password updated successfully!');
      setEmail(fpEmail.trim());
      setPassword('');
      setFpStep('done');
    } catch (e: any) {
      setFpError(e?.response?.data?.error || 'Invalid or expired reset code.');
    } finally {
      setFpLoading(false);
    }
  }

  return (
    <div className="min-h-screen bg-slate-950 flex flex-col items-center justify-center p-4 relative overflow-hidden">
      {/* Background Glow */}
      <div className="absolute top-1/4 -left-20 w-96 h-96 bg-emerald-600/10 rounded-full blur-3xl pointer-events-none" />
      <div className="absolute bottom-1/4 -right-20 w-96 h-96 bg-blue-600/10 rounded-full blur-3xl pointer-events-none" />

      <div className="w-full max-w-md space-y-6 relative z-10">
        {/* Brand Header */}
        <div className="text-center space-y-2">
          <div className="inline-flex items-center justify-center w-12 h-12 rounded-2xl bg-emerald-500 text-slate-950 font-black text-xl shadow-lg shadow-emerald-500/20 mb-2">
            PR
          </div>
          <h1 className="text-2xl font-bold text-white tracking-tight">PhoneRent Administrator Portal</h1>
          <p className="text-xs text-slate-400">
            P2P Smartphone Rental &amp; Marketplace Management Hub
          </p>
        </div>

        <Card className="border-slate-800 bg-slate-900/90 backdrop-blur-xl shadow-2xl">
          <CardHeader className="pb-2">
            <h2 className="text-sm font-semibold text-slate-200">Sign in with Administrator Credentials</h2>
          </CardHeader>
          <CardContent className="pt-2">
            <form onSubmit={submit} className="space-y-4">
              <div className="space-y-1.5">
                <label className="text-xs font-medium text-slate-400 flex items-center gap-1.5">
                  <Mail className="w-3.5 h-3.5 text-slate-500" /> Admin Email
                </label>
                <Input
                  type="email"
                  placeholder="admin@phonerent.app"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="bg-slate-950/60 border-slate-700 text-white placeholder:text-slate-600 focus:border-emerald-500"
                  required
                />
              </div>

              <div className="space-y-1.5">
                <div className="flex items-center justify-between">
                  <label className="text-xs font-medium text-slate-400 flex items-center gap-1.5">
                    <Lock className="w-3.5 h-3.5 text-slate-500" /> Password
                  </label>
                  <button
                    type="button"
                    onClick={openForgotModal}
                    className="text-[11px] font-medium text-emerald-400 hover:text-emerald-300"
                  >
                    Forgot password?
                  </button>
                </div>
                <Input
                  type="password"
                  placeholder="••••••••"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="bg-slate-950/60 border-slate-700 text-white placeholder:text-slate-600 focus:border-emerald-500"
                  required
                />
              </div>

              {err && (
                <div className="p-3 bg-red-950/50 border border-red-800 text-red-300 text-xs rounded-lg">
                  {err}
                </div>
              )}

              <Button
                type="submit"
                className="w-full bg-emerald-600 hover:bg-emerald-500 text-white font-semibold gap-2 py-2.5 h-11"
                disabled={loading}
              >
                {loading ? 'Authenticating...' : 'Sign In to Portal'}
                {!loading && <ArrowRight className="w-4 h-4" />}
              </Button>

              <div className="border-t border-slate-800/80 pt-3 flex items-center justify-between text-[11px] text-slate-500">
                <span>Default credentials pre-filled</span>
                <button
                  type="button"
                  onClick={fillDemoAdmin}
                  className="text-emerald-400 hover:text-emerald-300 font-medium"
                >
                  Reset to demo admin
                </button>
              </div>
            </form>
          </CardContent>
        </Card>

        {/* Security Notice */}
        <div className="flex items-center justify-center gap-2 text-xs text-slate-500">
          <ShieldCheck className="w-4 h-4 text-emerald-500" />
          <span>Restricted Portal · Role-based access control enabled</span>
        </div>
      </div>

      {/* Forgot Password Modal (Powered by Brevo) */}
      {showForgot && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="w-full max-w-md bg-slate-900 border border-slate-800 rounded-2xl shadow-2xl p-6 space-y-4">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2 text-white font-semibold text-sm">
                <KeyRound className="w-4 h-4 text-emerald-400" />
                <span>Reset Password via Email</span>
              </div>
              <button
                type="button"
                onClick={() => setShowForgot(false)}
                className="text-slate-400 hover:text-white"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {fpStep === 'email' && (
              <form onSubmit={handleSendResetCode} className="space-y-4">
                <p className="text-xs text-slate-400 leading-relaxed">
                  Enter your registered email address. We will send a 6-digit verification code via Brevo.
                </p>
                <Input
                  type="email"
                  placeholder="your.email@example.com"
                  value={fpEmail}
                  onChange={(e) => setFpEmail(e.target.value)}
                  className="bg-slate-950/60 border-slate-700 text-white"
                  required
                />
                {fpError && (
                  <div className="p-2.5 bg-red-950/50 border border-red-800 text-red-300 text-xs rounded-lg">
                    {fpError}
                  </div>
                )}
                <div className="flex justify-end gap-2">
                  <Button type="button" variant="outline" onClick={() => setShowForgot(false)}>
                    Cancel
                  </Button>
                  <Button type="submit" disabled={fpLoading} className="bg-emerald-600 hover:bg-emerald-500 text-white">
                    {fpLoading ? 'Sending...' : 'Send Reset Code'}
                  </Button>
                </div>
              </form>
            )}

            {fpStep === 'reset' && (
              <form onSubmit={handleConfirmReset} className="space-y-3">
                <p className="text-xs text-slate-400 leading-relaxed">{fpMessage}</p>
                {fpDevOtp && (
                  <div className="p-2 bg-blue-950/60 border border-blue-800 text-blue-300 text-xs rounded-lg">
                    Dev Test Code: <strong className="font-mono">{fpDevOtp}</strong>
                  </div>
                )}
                <Input
                  type="text"
                  maxLength={6}
                  placeholder="6-Digit Email Code"
                  value={fpOtp}
                  onChange={(e) => setFpOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                  className="bg-slate-950/60 border-slate-700 text-white font-mono tracking-widest"
                  required
                />
                <Input
                  type="password"
                  placeholder="New Password (min 6 chars)"
                  value={fpNewPassword}
                  onChange={(e) => setFpNewPassword(e.target.value)}
                  className="bg-slate-950/60 border-slate-700 text-white"
                  required
                />
                <Input
                  type="password"
                  placeholder="Confirm New Password"
                  value={fpConfirmPassword}
                  onChange={(e) => setFpConfirmPassword(e.target.value)}
                  className="bg-slate-950/60 border-slate-700 text-white"
                  required
                />
                {fpError && (
                  <div className="p-2.5 bg-red-950/50 border border-red-800 text-red-300 text-xs rounded-lg">
                    {fpError}
                  </div>
                )}
                <div className="flex justify-end gap-2 pt-1">
                  <Button type="button" variant="outline" onClick={() => setFpStep('email')}>
                    Back
                  </Button>
                  <Button type="submit" disabled={fpLoading} className="bg-emerald-600 hover:bg-emerald-500 text-white">
                    {fpLoading ? 'Updating...' : 'Reset Password'}
                  </Button>
                </div>
              </form>
            )}

            {fpStep === 'done' && (
              <div className="space-y-4">
                <div className="p-3 bg-emerald-950/50 border border-emerald-800 text-emerald-300 text-xs rounded-lg flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 shrink-0" />
                  <span>{fpMessage}</span>
                </div>
                <Button
                  type="button"
                  onClick={() => setShowForgot(false)}
                  className="w-full bg-emerald-600 hover:bg-emerald-500 text-white"
                >
                  Back to Sign In
                </Button>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
