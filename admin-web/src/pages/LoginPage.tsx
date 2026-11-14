import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldCheck, Lock, Mail, ArrowRight } from 'lucide-react';
import { useAuth } from '@/contexts/AuthContext';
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

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    setErr('');
    setLoading(true);
    try {
      await login(email, password);
      nav('/dashboard');
    } catch (e: any) {
      setErr(e?.response?.data?.error || e.message || 'Login failed. Check your admin credentials.');
    } finally {
      setLoading(false);
    }
  }

  function fillDemoAdmin() {
    setEmail('admin@phonerent.app');
    setPassword('admin123');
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
                <label className="text-xs font-medium text-slate-400 flex items-center gap-1.5">
                  <Lock className="w-3.5 h-3.5 text-slate-500" /> Password
                </label>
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
    </div>
  );
}
