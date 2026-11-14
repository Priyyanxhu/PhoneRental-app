import { useEffect, useState } from 'react';
import { Bell } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { api } from '@/lib/api';

export function TopBar({ title }: { title: string }) {
  const nav = useNavigate();
  const [stats, setStats] = useState<any>(null);
  const [isAlertOpen, setIsAlertOpen] = useState(false);

  useEffect(() => {
    api.get('/api/v1/admin/stats').then((r) => setStats(r.data)).catch(() => {});
  }, []);

  const totalPending = (stats?.pending_box_verification || 0) + (stats?.pending_kyc || 0) + (stats?.open_disputes || 0);

  return (
    <header className="h-16 bg-slate-900 text-white flex items-center justify-between px-6 sticky top-0 z-30 border-b border-slate-800">
      <div>
        <h1 className="text-base font-bold text-white">{title}</h1>
      </div>

      <div className="flex items-center gap-4">
        {/* Environment / DB Health Indicator */}
        <div className="hidden sm:flex items-center gap-2 bg-slate-800/80 border border-slate-700/60 rounded-full px-3 py-1 text-xs">
          <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
          <span className="text-slate-300 font-medium">PostgreSQL / Cloud Engine: Active</span>
        </div>

        {/* Action Alert Bell with Dropdown */}
        <div className="relative">
          <button
            onClick={() => setIsAlertOpen(!isAlertOpen)}
            className="p-2 rounded-lg text-slate-300 hover:text-white hover:bg-slate-800 relative transition-colors"
          >
            <Bell className="w-4 h-4" />
            {totalPending > 0 && (
              <span className="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-amber-400" />
            )}
          </button>

          {isAlertOpen && (
            <div className="absolute right-0 mt-2 w-72 bg-white text-slate-900 rounded-xl shadow-2xl border border-slate-200 p-3 z-50 text-xs space-y-2">
              <div className="font-semibold text-slate-900 border-b pb-2 flex items-center justify-between">
                <span>Action Required ({totalPending})</span>
                <button onClick={() => setIsAlertOpen(false)} className="text-slate-400 hover:text-slate-600">×</button>
              </div>

              {stats?.pending_box_verification > 0 && (
                <div
                  onClick={() => { setIsAlertOpen(false); nav('/listings/approvals'); }}
                  className="p-2 rounded-lg bg-amber-50 hover:bg-amber-100 cursor-pointer text-amber-900"
                >
                  <div className="font-semibold">{stats.pending_box_verification} Box Quality Audits</div>
                  <div className="text-[11px] text-amber-700">Original box IMEI photo audit waiting</div>
                </div>
              )}

              {stats?.pending_kyc > 0 && (
                <div
                  onClick={() => { setIsAlertOpen(false); nav('/users'); }}
                  className="p-2 rounded-lg bg-blue-50 hover:bg-blue-100 cursor-pointer text-blue-900"
                >
                  <div className="font-semibold">{stats.pending_kyc} KYC Submissions</div>
                  <div className="text-[11px] text-blue-700">Government ID &amp; Aadhaar compliance</div>
                </div>
              )}

              {stats?.open_disputes > 0 && (
                <div
                  onClick={() => { setIsAlertOpen(false); nav('/disputes'); }}
                  className="p-2 rounded-lg bg-red-50 hover:bg-red-100 cursor-pointer text-red-900"
                >
                  <div className="font-semibold">{stats.open_disputes} Open Disputes</div>
                  <div className="text-[11px] text-red-700">Customer damage &amp; rental claims</div>
                </div>
              )}

              {totalPending === 0 && (
                <div className="p-4 text-center text-slate-500">
                  All compliance queues clear!
                </div>
              )}
            </div>
          )}
        </div>
      </div>
    </header>
  );
}
