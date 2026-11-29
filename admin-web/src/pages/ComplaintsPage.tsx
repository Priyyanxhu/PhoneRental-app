import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertCircle, CheckCircle2, Clock, Maximize2, MessageSquareWarning, Paperclip, RefreshCw,
  Send, ShieldAlert, Filter, Inbox, X,
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { emitLocalSync, onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge, Table, Td, Th } from '@/components/ui/basic';
import { Select, SearchInput, Textarea, Label } from '@/components/ui/Fields';
import { Modal } from '@/components/ui/Modal';
import { EmptyState, PageHeader, StatCard, StatSkeleton, TableSkeleton, Tabs } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';

type Complaint = {
  id: string;
  user_id: string;
  user_name?: string;
  user_email?: string;
  subject: string;
  category: string;
  description: string;
  priority: string;
  status: string;
  admin_reply?: string | null;
  image_url?: string | null;
  created_at: string;
  updated_at?: string;
};

type ComplaintStats = {
  total_complaints: number;
  submitted: number;
  in_review: number;
  resolved: number;
  rejected: number;
};

const CATEGORY_LABELS: Record<string, string> = {
  delivery: 'Delivery',
  billing: 'Billing',
  device: 'Device',
  app_bug: 'App bug',
  lender: 'Lender',
  customer_service: 'Customer service',
  fraud: 'Fraud',
  other: 'Other',
  general: 'General',
};

const QUICK_REPLIES: { label: string; text: string; suggestedStatus?: 'in_review' | 'resolved' }[] = [
  {
    label: 'Courier escalated',
    text: 'We have escalated this shipment to our logistics partner and requested priority tracking updates within 4 hours.',
    suggestedStatus: 'in_review',
  },
  {
    label: 'Refund initiated',
    text: 'Your billing adjustment / refund has been approved and will reflect in your linked account within 24–48 hours.',
    suggestedStatus: 'resolved',
  },
  {
    label: 'Inspection follow-up',
    text: 'Our quality operations team is reviewing your device diagnostic report and will schedule a replacement if required.',
    suggestedStatus: 'in_review',
  },
  {
    label: 'Resolved & verified',
    text: 'We have resolved the reported issue on our end. Please reach out via Live Support Chat if you need further help.',
    suggestedStatus: 'resolved',
  },
];

const statusVariant = (status: string): 'success' | 'warning' | 'danger' | 'info' | 'default' => {
  if (status === 'resolved') return 'success';
  if (status === 'rejected') return 'danger';
  if (status === 'in_review') return 'info';
  if (status === 'submitted') return 'warning';
  return 'default';
};

const priorityVariant = (priority: string): 'success' | 'warning' | 'danger' | 'default' => {
  if (priority === 'urgent') return 'danger';
  if (priority === 'high') return 'warning';
  if (priority === 'low') return 'success';
  return 'default';
};

const fmt = (value?: string | null) =>
  value ? new Date(value).toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '—';

function resolveAttachmentUrl(url?: string | null) {
  if (!url) return null;
  if (/^(https?:\/\/|data:image\/)/i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

export function ComplaintsPage({ embedded = false }: { embedded?: boolean }) {
  const toast = useToast();
  const [complaints, setComplaints] = useState<Complaint[]>([]);
  const [stats, setStats] = useState<ComplaintStats | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [query, setQuery] = useState('');
  const [tab, setTab] = useState<'all' | 'submitted' | 'in_review' | 'resolved' | 'rejected'>('all');
  const [category, setCategory] = useState('all');
  const [priority, setPriority] = useState('all');
  const [selected, setSelected] = useState<Complaint | null>(null);
  const [response, setResponse] = useState('');
  const [replyError, setReplyError] = useState('');
  const [status, setStatus] = useState('in_review');
  const [saving, setSaving] = useState(false);
  const [zoomedImage, setZoomedImage] = useState<string | null>(null);

  const load = useCallback(async (silent = false) => {
    if (silent) setRefreshing(true);
    else setLoading(true);
    try {
      const [listRes, statsRes] = await Promise.all([
        api.get('/api/v1/admin/complaints'),
        api.get('/api/v1/admin/complaints/overview/stats').catch(() => ({ data: null })),
      ]);
      setComplaints(Array.isArray(listRes.data) ? listRes.data : []);
      setStats(statsRes.data);
    } catch {
      setComplaints([]);
      setStats(null);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    void load(false);
  }, [load]);

  usePoll(() => load(true), [load], { interval: 25000 });

  useEffect(() => {
    const onRemote = (payload?: any) => {
      if (payload?.source !== 'complaints_page') void load(true);
    };
    const offs = [
      onSyncEvent(SYNC_EVENTS.notificationCreated, onRemote),
      onSyncEvent(SYNC_EVENTS.dashboardInvalidated, onRemote),
    ];
    return () => { offs.forEach((off) => off()); };
  }, [load]);

  const counts = useMemo(() => ({
    all: complaints.length,
    submitted: complaints.filter((c) => c.status === 'submitted').length,
    in_review: complaints.filter((c) => c.status === 'in_review').length,
    resolved: complaints.filter((c) => c.status === 'resolved').length,
    rejected: complaints.filter((c) => c.status === 'rejected').length,
  }), [complaints]);

  const filtered = useMemo(() => {
    const term = query.trim().toLowerCase();
    return complaints.filter((complaint) => {
      if (tab !== 'all' && complaint.status !== tab) return false;
      if (category !== 'all' && complaint.category !== category) return false;
      if (priority !== 'all' && complaint.priority !== priority) return false;
      if (!term) return true;
      return [complaint.id, complaint.subject, complaint.description, complaint.user_name, complaint.user_email, complaint.category]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(term));
    });
  }, [complaints, query, tab, category, priority]);

  function openComplaint(complaint: Complaint) {
    setSelected(complaint);
    setStatus(complaint.status === 'submitted' ? 'in_review' : complaint.status);
    setResponse(complaint.admin_reply || '');
    setReplyError('');
  }

  async function saveComplaint() {
    if (!selected) return;
    if (!response.trim()) {
      setReplyError('Please write a response for the customer before updating.');
      toast.warning('Add a response', 'Write a reply before updating the complaint.');
      return;
    }
    setReplyError('');
    setSaving(true);
    try {
      const res = await api.patch(`/api/v1/admin/complaints/${selected.id}`, { status, admin_reply: response.trim() });
      setComplaints((prev) => prev.map((item) => (item.id === selected.id ? { ...item, ...res.data } : item)));
      toast.success('Complaint updated', `Status changed to ${status.replace('_', ' ')} and the customer reply was saved.`);
      setSelected(null);
      emitLocalSync(SYNC_EVENTS.dashboardInvalidated, { entity: 'complaint', id: selected.id, status, source: 'complaints_page' });
      void load(true);
    } catch (error: any) {
      toast.error('Could not update complaint', error?.response?.data?.error || 'Please try again.');
    } finally {
      setSaving(false);
    }
  }

  if (loading) {
    return (
      <div className="space-y-5">
        <StatSkeleton count={4} />
        <Card><TableSkeleton rows={8} /></Card>
      </div>
    );
  }

  return (
    <div className="space-y-5">
      {!embedded ? (
        <PageHeader
          eyebrow="Customer care"
          title="Complaints & Grievances"
          description="Investigate customer issues across delivery, billing, device quality and fraud. Every response is tracked for compliance."
          actions={
            <>
              <Button variant="outline" size="sm" onClick={() => load(true)} disabled={refreshing} className="gap-1.5">
                <RefreshCw className={refreshing ? 'h-3.5 w-3.5 animate-spin' : 'h-3.5 w-3.5'} /> Refresh
              </Button>
              <Button size="sm" onClick={() => setTab('submitted')} className="gap-1.5">
                <ShieldAlert className="h-3.5 w-3.5" /> New submissions
              </Button>
            </>
          }
        />
      ) : (
        <div className="flex items-center justify-end gap-2">
          <Button variant="outline" size="sm" onClick={() => load(true)} disabled={refreshing} className="gap-1.5">
            <RefreshCw className={refreshing ? 'h-3.5 w-3.5 animate-spin' : 'h-3.5 w-3.5'} /> Refresh
          </Button>
          <Button size="sm" onClick={() => setTab('submitted')} className="gap-1.5">
            <ShieldAlert className="h-3.5 w-3.5" /> New submissions
          </Button>
        </div>
      )}

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Total complaints" value={stats?.total_complaints ?? complaints.length} icon={Inbox} tone="slate" hint="All-time grievance volume" />
        <StatCard label="Awaiting triage" value={stats?.submitted ?? counts.submitted} icon={AlertCircle} tone="amber" hint="New tickets not yet opened" />
        <StatCard label="In review" value={stats?.in_review ?? counts.in_review} icon={Clock} tone="blue" hint="Assigned to the support desk" />
        <StatCard label="Resolved" value={stats?.resolved ?? counts.resolved} icon={CheckCircle2} tone="emerald" hint="Closed with a customer response" />
      </div>

      <Card>
        <div className="flex flex-col gap-3 border-b border-slate-100 p-4 xl:flex-row xl:items-center xl:justify-between">
          <Tabs
            value={tab}
            onChange={setTab}
            tabs={[
              { id: 'all', label: 'All', count: counts.all },
              { id: 'submitted', label: 'New', count: counts.submitted },
              { id: 'in_review', label: 'In review', count: counts.in_review },
              { id: 'resolved', label: 'Resolved', count: counts.resolved },
              { id: 'rejected', label: 'Rejected', count: counts.rejected },
            ]}
          />
          <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
            <SearchInput className="sm:w-64" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search subject, customer or ID…" />
            <div className="flex items-center gap-2">
              <Filter className="h-3.5 w-3.5 text-slate-400" />
              <Select value={category} onChange={(event) => setCategory(event.target.value)} className="w-32">
                <option value="all">All categories</option>
                {Object.entries(CATEGORY_LABELS).map(([value, label]) => (
                  <option key={value} value={value}>{label}</option>
                ))}
              </Select>
              <Select value={priority} onChange={(event) => setPriority(event.target.value)} className="w-28">
                <option value="all">Priority</option>
                <option value="urgent">Urgent</option>
                <option value="high">High</option>
                <option value="medium">Medium</option>
                <option value="low">Low</option>
              </Select>
            </div>
          </div>
        </div>

        {filtered.length === 0 ? (
          <EmptyState
            title="No complaints match this view"
            message="Try clearing filters, or wait for customers to raise a new grievance."
            icon={MessageSquareWarning}
          />
        ) : (
          <div className="overflow-x-auto">
            <Table>
              <thead>
                <tr>
                  <Th>Complaint</Th>
                  <Th>Customer</Th>
                  <Th>Category</Th>
                  <Th>Priority</Th>
                  <Th>Status</Th>
                  <Th>Raised</Th>
                  <Th className="text-right">Action</Th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((complaint) => (
                  <tr key={complaint.id} className="transition-colors hover:bg-slate-50/70">
                    <Td>
                      <div className="max-w-xs">
                        <div className="truncate text-xs font-semibold text-slate-900">{complaint.subject}</div>
                        <div className="mt-0.5 truncate text-[11px] text-slate-500">{complaint.description}</div>
                        <div className="mt-1 flex items-center gap-2 font-mono text-[10px] text-slate-400">
                          <span>{complaint.id}</span>
                          {complaint.image_url && (
                            <span className="inline-flex items-center gap-0.5 font-sans font-medium text-emerald-600">
                              <Paperclip className="h-3 w-3" /> Photo
                            </span>
                          )}
                        </div>
                      </div>
                    </Td>
                    <Td>
                      <div className="text-xs font-medium text-slate-800">{complaint.user_name || 'Customer'}</div>
                      <div className="text-[11px] text-slate-500">{complaint.user_email || '—'}</div>
                    </Td>
                    <Td><Badge variant="outline">{CATEGORY_LABELS[complaint.category] || complaint.category}</Badge></Td>
                    <Td><Badge variant={priorityVariant(complaint.priority)}>{complaint.priority}</Badge></Td>
                    <Td><Badge variant={statusVariant(complaint.status)}>{complaint.status.replace('_', ' ')}</Badge></Td>
                    <Td><span className="text-[11px] text-slate-500">{fmt(complaint.created_at)}</span></Td>
                    <Td className="text-right">
                      <Button size="sm" variant="outline" onClick={() => openComplaint(complaint)}>
                        Review
                      </Button>
                    </Td>
                  </tr>
                ))}
              </tbody>
            </Table>
          </div>
        )}
        <div className="flex items-center justify-between border-t border-slate-100 px-4 py-3 text-[11px] text-slate-500">
          <span>Showing {filtered.length} of {complaints.length} complaints</span>
          <span className="font-medium text-slate-400">SLA target · first response within 4 hours</span>
        </div>
      </Card>

      <Modal
        open={Boolean(selected)}
        onClose={() => setSelected(null)}
        title={selected?.subject || 'Complaint'}
        description={selected ? `${selected.id} · raised ${fmt(selected.created_at)}` : undefined}
        size="lg"
        footer={
          <>
            <Button variant="outline" size="sm" onClick={() => setSelected(null)}>Cancel</Button>
            <Button size="sm" onClick={saveComplaint} disabled={saving} className="gap-1.5">
              <Send className="h-3.5 w-3.5" /> {saving ? 'Saving…' : 'Send response & update'}
            </Button>
          </>
        }
      >
        {selected && (
          <div className="space-y-5">
            <div className="flex flex-wrap items-center gap-2">
              <Badge variant={statusVariant(selected.status)}>{selected.status.replace('_', ' ')}</Badge>
              <Badge variant={priorityVariant(selected.priority)}>{selected.priority} priority</Badge>
              <Badge variant="outline">{CATEGORY_LABELS[selected.category] || selected.category}</Badge>
            </div>

            <div className="grid gap-3 sm:grid-cols-2">
              <div className="rounded-xl border border-slate-200 bg-slate-50/60 p-3">
                <div className="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Customer</div>
                <div className="mt-1 text-xs font-semibold text-slate-900">{selected.user_name || 'Customer'}</div>
                <div className="text-[11px] text-slate-500">{selected.user_email || 'No email on file'}</div>
              </div>
              <div className="rounded-xl border border-slate-200 bg-slate-50/60 p-3">
                <div className="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Last updated</div>
                <div className="mt-1 text-xs font-semibold text-slate-900">{fmt(selected.updated_at || selected.created_at)}</div>
                <div className="text-[11px] text-slate-500">Customer user id {selected.user_id}</div>
              </div>
            </div>

            <div>
              <div className="mb-1.5 text-[10px] font-semibold uppercase tracking-wider text-slate-500">Complaint description</div>
              <div className="rounded-xl border border-slate-200 bg-white p-3 text-xs leading-relaxed text-slate-700">
                {selected.description}
              </div>
            </div>

            {resolveAttachmentUrl(selected.image_url) && (
              <div>
                <div className="mb-1.5 flex items-center justify-between text-[10px] font-semibold uppercase tracking-wider text-slate-500">
                  <span>Attached screenshot / evidence</span>
                  <span className="font-normal normal-case text-slate-400">Click image to enlarge</span>
                </div>
                <button
                  type="button"
                  onClick={() => setZoomedImage(resolveAttachmentUrl(selected.image_url))}
                  className="group relative block w-full overflow-hidden rounded-xl border border-slate-200 bg-slate-50 p-2 text-left transition hover:border-emerald-300"
                >
                  <img
                    src={resolveAttachmentUrl(selected.image_url) || undefined}
                    alt="Complaint attachment"
                    className="max-h-72 w-full rounded-lg object-contain"
                  />
                  <span className="absolute bottom-3 right-3 inline-flex items-center gap-1 rounded-lg bg-slate-900/75 px-2.5 py-1 text-[11px] font-medium text-white opacity-90 transition group-hover:opacity-100">
                    <Maximize2 className="h-3 w-3" /> Zoom
                  </span>
                </button>
              </div>
            )}

            <div className="space-y-3 rounded-xl border border-emerald-200 bg-emerald-50/40 p-4">
              <div className="grid gap-3 sm:grid-cols-2">
                <div className="space-y-1">
                  <Label>Update status</Label>
                  <Select value={status} onChange={(event) => setStatus(event.target.value)}>
                    <option value="in_review">In review</option>
                    <option value="resolved">Resolved</option>
                    <option value="rejected">Rejected</option>
                  </Select>
                </div>
                <div className="space-y-1">
                  <Label hint="Sent to the customer">Response channel</Label>
                  <div className="flex h-9 items-center rounded-lg border border-slate-200 bg-white px-3 text-xs text-slate-600">
                    In-app support notification
                  </div>
                </div>
              </div>
              <div className="space-y-1.5">
                <Label>Quick reply templates</Label>
                <div className="flex flex-wrap gap-1.5">
                  {QUICK_REPLIES.map((tpl) => (
                    <button
                      key={tpl.label}
                      type="button"
                      onClick={() => {
                        setResponse(tpl.text);
                        setReplyError('');
                        if (tpl.suggestedStatus) setStatus(tpl.suggestedStatus);
                      }}
                      className="rounded-lg border border-emerald-200 bg-white px-2.5 py-1 text-[11px] font-medium text-emerald-700 transition hover:bg-emerald-50"
                    >
                      + {tpl.label}
                    </button>
                  ))}
                </div>
              </div>
              <div className="space-y-1">
                <Label hint="Required">Reply to customer</Label>
                <Textarea
                  rows={4}
                  value={response}
                  onChange={(event) => {
                    setResponse(event.target.value);
                    if (replyError) setReplyError('');
                  }}
                  placeholder="Explain the resolution, next steps and expected timelines…"
                  className={replyError ? 'border-rose-400 focus:border-rose-500 focus:ring-rose-200' : undefined}
                />
                {replyError && (
                  <p className="text-[11px] font-medium text-rose-600">{replyError}</p>
                )}
              </div>
              {selected.admin_reply && selected.admin_reply !== response && (
                <div className="text-[11px] text-slate-500">
                  Previous reply: <span className="text-slate-700">{selected.admin_reply}</span>
                </div>
              )}
            </div>
          </div>
        )}
      </Modal>

      {zoomedImage && (
        <div
          className="fixed inset-0 z-[70] flex items-center justify-center bg-slate-950/85 p-4 backdrop-blur-sm"
          onClick={() => setZoomedImage(null)}
          role="dialog"
          aria-modal="true"
          aria-label="Complaint attachment preview"
        >
          <div className="relative max-h-[90vh] max-w-4xl" onClick={(e) => e.stopPropagation()}>
            <button
              type="button"
              onClick={() => setZoomedImage(null)}
              className="absolute -right-2 -top-2 flex h-8 w-8 items-center justify-center rounded-full bg-white text-slate-800 shadow-lg hover:bg-slate-100"
              aria-label="Close image preview"
            >
              <X className="h-4 w-4" />
            </button>
            <img
              src={zoomedImage}
              alt="Enlarged complaint attachment"
              className="max-h-[85vh] max-w-full rounded-xl bg-white object-contain shadow-2xl"
            />
          </div>
        </div>
      )}
    </div>
  );
}
