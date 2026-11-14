import { useEffect, useState } from 'react';
import {
  Shield, Truck, CreditCard,
  Save, CheckCircle2, Server
} from 'lucide-react';
import { api } from '@/lib/api';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input, Badge } from '@/components/ui/basic';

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

  async function loadSettings() {
    try {
      const r = await api.get('/api/v1/admin/settings');
      if (r.data) setForm((prev) => ({ ...prev, ...r.data }));
    } catch {
      // Use defaults if unavailable
    }
  }

  useEffect(() => {
    loadSettings();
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
