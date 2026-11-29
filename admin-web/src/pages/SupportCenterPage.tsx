import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Headset, MessageSquareWarning } from 'lucide-react';
import { api } from '@/lib/api';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { PageHeader } from '@/components/ui/Page';
import { SupportPage } from '@/pages/SupportPage';
import { ComplaintsPage } from '@/pages/ComplaintsPage';
import { cn } from '@/lib/utils';

type DeskTab = 'chat' | 'complaints';

export function SupportCenterPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const rawTab = searchParams.get('tab');
  const activeTab: DeskTab = rawTab === 'complaints' ? 'complaints' : 'chat';

  const [openTickets, setOpenTickets] = useState<number | null>(null);
  const [openComplaints, setOpenComplaints] = useState<number | null>(null);

  const loadCounts = useCallback(() => {
    api
      .get('/api/v1/admin/stats')
      .then((res) => {
        if (res.data) {
          setOpenTickets(Number(res.data.open_support_tickets ?? 0));
          setOpenComplaints(Number(res.data.open_complaints ?? 0));
        }
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    loadCounts();
  }, [activeTab, loadCounts]);

  useEffect(() => {
    const offs = [
      onSyncEvent(SYNC_EVENTS.notificationCreated, loadCounts),
      onSyncEvent(SYNC_EVENTS.dashboardInvalidated, loadCounts),
    ];
    return () => { offs.forEach((off) => off()); };
  }, [loadCounts]);

  function switchTab(next: DeskTab) {
    const nextParams = new URLSearchParams(searchParams);
    nextParams.set('tab', next);
    if (next === 'complaints') {
      nextParams.delete('user');
    }
    setSearchParams(nextParams, { replace: true });
  }

  return (
    <div className="space-y-5">
      <PageHeader
        eyebrow="Customer care"
        title="Support & Complaints"
        description="Handle live AI support conversations, agent escalations, and structured customer complaints from one unified queue."
      />

      <div className="inline-flex rounded-xl border border-slate-200 bg-slate-100/80 p-1">
        <button
          type="button"
          onClick={() => switchTab('chat')}
          className={cn(
            'flex items-center gap-2 rounded-lg px-4 py-2 text-xs font-semibold transition-all',
            activeTab === 'chat'
              ? 'bg-white text-slate-900 shadow-sm'
              : 'text-slate-600 hover:text-slate-900'
          )}
        >
          <Headset className="h-4 w-4 text-emerald-600" />
          <span>Live Support Chat</span>
          {openTickets !== null && openTickets > 0 && (
            <span className="rounded-full bg-emerald-100 px-2 py-0.5 text-[10px] font-bold text-emerald-700">
              {openTickets}
            </span>
          )}
        </button>

        <button
          type="button"
          onClick={() => switchTab('complaints')}
          className={cn(
            'flex items-center gap-2 rounded-lg px-4 py-2 text-xs font-semibold transition-all',
            activeTab === 'complaints'
              ? 'bg-white text-slate-900 shadow-sm'
              : 'text-slate-600 hover:text-slate-900'
          )}
        >
          <MessageSquareWarning className="h-4 w-4 text-rose-600" />
          <span>Complaints &amp; Grievances</span>
          {openComplaints !== null && openComplaints > 0 && (
            <span className="rounded-full bg-rose-100 px-2 py-0.5 text-[10px] font-bold text-rose-700">
              {openComplaints}
            </span>
          )}
        </button>
      </div>

      {activeTab === 'complaints' ? <ComplaintsPage embedded /> : <SupportPage embedded />}
    </div>
  );
}
