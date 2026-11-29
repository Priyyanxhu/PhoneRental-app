import { useCallback, useEffect, useMemo, useState, useRef } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  MessageSquare, Send, CheckCircle2, AlertCircle, Clock,
  Bot, Shield, User, Search, Sparkles,
  RefreshCw
} from 'lucide-react';
import { api } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge, Input } from '@/components/ui/basic';
import { PageHeader } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';

type Ticket = {
  id: string;
  user_id: string;
  user_name: string;
  user_email?: string | null;
  user_phone?: string | null;
  subject: string;
  category: string;
  priority: string;
  status: string;
  escalated?: boolean;
  created_at: string;
  updated_at: string;
};

type Message = {
  id: string;
  ticket_id: string;
  sender_role: 'user' | 'admin' | 'bot';
  sender_name: string;
  message: string;
  created_at: string;
};

type OverviewStats = {
  total_tickets: number;
  open_tickets: number;
  in_progress_tickets: number;
  resolved_tickets: number;
  urgent_tickets: number;
  bot_resolution_rate?: string;
  avg_response_time?: string;
};

const TEMPLATES = [
  "Hello! How may I assist you with your rental today?",
  "Your KYC documents have been reviewed and verified. You're ready to rent and list devices!",
  "Your delivery is currently in transit with our certified courier partner. Expect delivery today.",
  "Your security deposit refund has been released from escrow to your linked account.",
  "Your phone has passed our 28-point diagnostic box audit and is now live on the marketplace.",
  "We have escalated this to our regional logistics coordinator and will update you in 30 minutes."
];

export function SupportPage({ embedded = false }: { embedded?: boolean }) {
  const toast = useToast();
  const [searchParams] = useSearchParams();
  const filterUserParam = searchParams.get('user');

  const [tickets, setTickets] = useState<Ticket[]>([]);
  const [stats, setStats] = useState<OverviewStats | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [selectedTicket, setSelectedTicket] = useState<Ticket | null>(null);
  const [messages, setMessages] = useState<Message[]>([]);
  const [loadingMessages, setLoadingMessages] = useState(false);
  const [replyText, setReplyText] = useState('');
  const [sending, setSending] = useState(false);

  // Filters
  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [priorityFilter, setPriorityFilter] = useState('all');

  const messagesEndRef = useRef<HTMLDivElement>(null);
  const selectedIdRef = useRef<string | null>(null);
  selectedIdRef.current = selectedTicket?.id ?? null;

  const selectTicket = useCallback(async (t: Ticket, silent = false) => {
    setSelectedTicket(t);
    if (!silent) setLoadingMessages(true);
    try {
      const res = await api.get(`/api/v1/support/tickets/${t.id}`);
      setMessages(res.data.messages || []);
    } catch {
      if (!silent) setMessages([]);
    } finally {
      if (!silent) setLoadingMessages(false);
    }
  }, []);

  const loadData = useCallback(async (silent = false) => {
    if (silent) setRefreshing(true);
    else setLoading(true);
    try {
      const [tRes, sRes] = await Promise.all([
        api.get('/api/v1/support/tickets'),
        api.get('/api/v1/support/overview').catch(() => ({ data: null }))
      ]);
      const list: Ticket[] = Array.isArray(tRes.data) ? tRes.data : [];
      setTickets(list);
      setStats(sRes.data);

      const currentId = selectedIdRef.current;
      if (list.length > 0 && !currentId) {
        if (filterUserParam) {
          const match = list.find((t) => t.user_id === filterUserParam);
          if (match) {
            void selectTicket(match);
            return;
          }
        }
        void selectTicket(list[0]);
      } else if (currentId) {
        const refreshedSelected = list.find((t) => t.id === currentId);
        if (refreshedSelected) {
          setSelectedTicket(refreshedSelected);
          if (silent) void selectTicket(refreshedSelected, true);
        }
      }
    } catch (e: any) {
      if (!silent) {
        toast.error('Failed to Load Tickets', e?.response?.data?.error || 'Could not fetch support tickets.');
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [filterUserParam, selectTicket, toast]);

  useEffect(() => {
    void loadData(false);
  }, [loadData]);

  usePoll(() => loadData(true), [loadData], { interval: 20000 });

  useEffect(() => {
    const u1 = onSyncEvent(SYNC_EVENTS.notificationCreated, () => void loadData(true));
    const u2 = onSyncEvent(SYNC_EVENTS.dashboardInvalidated, () => void loadData(true));
    return () => { u1(); u2(); };
  }, [loadData]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  async function handleSendReply(e: React.FormEvent) {
    e.preventDefault();
    if (!replyText.trim() || !selectedTicket || sending) return;

    setSending(true);
    try {
      const res = await api.post(`/api/v1/support/tickets/${selectedTicket.id}/messages`, {
        message: replyText.trim()
      });
      setMessages((prev) => [...prev, res.data]);
      setReplyText('');
      toast.success('Reply Sent', 'Your response has been added to this ticket.');

      // Mark in_progress if currently open
      if (selectedTicket.status === 'open') {
        void updateTicketStatus(selectedTicket.id, 'in_progress');
      }
    } catch (err: any) {
      toast.error('Failed to Send', err?.response?.data?.error || 'Could not send message. Please try again.');
    } finally {
      setSending(false);
    }
  }

  async function updateTicketStatus(id: string, newStatus: string) {
    try {
      await api.patch(`/api/v1/support/tickets/${id}`, {
        status: newStatus,
        priority: selectedTicket?.priority || 'medium'
      });
      setSelectedTicket((prev) => prev && prev.id === id ? { ...prev, status: newStatus } : prev);
      setTickets((prev) => prev.map((t) => t.id === id ? { ...t, status: newStatus } : t));
      toast.success('Ticket Updated', `Status set to ${newStatus.replace(/_/g, ' ')}.`);
    } catch (err: any) {
      toast.error('Update Failed', err?.response?.data?.error || 'Could not update ticket status.');
    }
  }

  async function updateTicketPriority(id: string, newPriority: string) {
    try {
      await api.patch(`/api/v1/support/tickets/${id}`, {
        status: selectedTicket?.status || 'open',
        priority: newPriority
      });
      setSelectedTicket((prev) => prev && prev.id === id ? { ...prev, priority: newPriority } : prev);
      setTickets((prev) => prev.map((t) => t.id === id ? { ...t, priority: newPriority } : t));
      toast.success('Priority Updated', `Ticket priority changed to ${newPriority}.`);
    } catch (err: any) {
      toast.error('Update Failed', err?.response?.data?.error || 'Could not update ticket priority.');
    }
  }

  const filteredTickets = useMemo(() => {
    const q = searchQuery.toLowerCase().trim();
    return tickets.filter((t) => {
      if (statusFilter !== 'all' && t.status !== statusFilter) return false;
      if (priorityFilter !== 'all' && t.priority !== priorityFilter) return false;
      if (!q) return true;
      return (
        t.subject.toLowerCase().includes(q) ||
        t.user_name.toLowerCase().includes(q) ||
        t.id.toLowerCase().includes(q) ||
        (t.user_email && t.user_email.toLowerCase().includes(q))
      );
    });
  }, [tickets, statusFilter, priorityFilter, searchQuery]);

  return (
    <div className="space-y-6">
      {!embedded ? (
        <PageHeader
          eyebrow="Customer experience"
          title="Support Desk & AI Escalations"
          description="Respond to live user conversations, assign priorities, and close escalated tickets."
          actions={
            <Button size="sm" variant="outline" onClick={() => loadData(true)} disabled={refreshing} className="gap-1.5">
              <RefreshCw className={refreshing ? 'w-3.5 h-3.5 animate-spin' : 'w-3.5 h-3.5'} /> Refresh
            </Button>
          }
        />
      ) : (
        <div className="flex justify-end">
          <Button size="sm" variant="outline" onClick={() => loadData(true)} disabled={refreshing} className="gap-1.5">
            <RefreshCw className={refreshing ? 'w-3.5 h-3.5 animate-spin' : 'w-3.5 h-3.5'} /> Refresh
          </Button>
        </div>
      )}
      {/* KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-5 gap-4">
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Total Support Tickets</div>
              <div className="text-2xl font-bold text-slate-900 mt-0.5">{stats?.total_tickets ?? tickets.length}</div>
            </div>
            <div className="p-2.5 bg-slate-100 rounded-xl text-slate-700">
              <MessageSquare className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Pending / Open</div>
              <div className="text-2xl font-bold text-amber-600 mt-0.5">{stats?.open_tickets ?? 0}</div>
            </div>
            <div className="p-2.5 bg-amber-50 rounded-xl text-amber-600">
              <AlertCircle className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">In Progress</div>
              <div className="text-2xl font-bold text-blue-600 mt-0.5">{stats?.in_progress_tickets ?? 0}</div>
            </div>
            <div className="p-2.5 bg-blue-50 rounded-xl text-blue-600">
              <Clock className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Resolved</div>
              <div className="text-2xl font-bold text-emerald-600 mt-0.5">{stats?.resolved_tickets ?? 0}</div>
            </div>
            <div className="p-2.5 bg-emerald-50 rounded-xl text-emerald-600">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">AI Bot Resolution</div>
              <div className="text-2xl font-bold text-purple-600 mt-0.5">{stats?.bot_resolution_rate ?? '78%'}</div>
            </div>
            <div className="p-2.5 bg-purple-50 rounded-xl text-purple-600">
              <Sparkles className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Main Support Workspace */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 min-h-[680px]">
        {/* Left Column: Tickets List */}
        <div className="lg:col-span-5 flex flex-col space-y-3">
          <Card className="flex-1 flex flex-col">
            <div className="p-4 border-b space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="font-bold text-slate-900 text-sm flex items-center gap-2">
                  <MessageSquare className="w-4 h-4 text-emerald-600" />
                  Support Inquiries ({filteredTickets.length})
                </h3>
                <Button size="sm" variant="outline" onClick={() => loadData(true)} className="h-8 gap-1 text-xs">
                  <RefreshCw className="w-3.5 h-3.5" /> Refresh
                </Button>
              </div>

              {/* Search & Filters */}
              <div className="space-y-2">
                <div className="relative">
                  <Search className="w-3.5 h-3.5 absolute left-3 top-2.5 text-slate-400" />
                  <Input
                    placeholder="Search by user, ticket ID, or issue..."
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    className="pl-8 text-xs h-9"
                  />
                </div>
                <div className="flex gap-2">
                  <select
                    value={statusFilter}
                    onChange={(e) => setStatusFilter(e.target.value)}
                    className="flex-1 h-8 text-xs border border-slate-300 rounded-md px-2 bg-white"
                  >
                    <option value="all">All Statuses</option>
                    <option value="open">Open</option>
                    <option value="in_progress">In Progress</option>
                    <option value="resolved">Resolved</option>
                  </select>
                  <select
                    value={priorityFilter}
                    onChange={(e) => setPriorityFilter(e.target.value)}
                    className="flex-1 h-8 text-xs border border-slate-300 rounded-md px-2 bg-white"
                  >
                    <option value="all">All Priorities</option>
                    <option value="urgent">Urgent</option>
                    <option value="high">High</option>
                    <option value="medium">Medium</option>
                    <option value="low">Low</option>
                  </select>
                </div>
              </div>
            </div>

            {/* List Body */}
            <div className="flex-1 overflow-y-auto divide-y max-h-[580px]">
              {loading ? (
                <div className="p-8 text-center text-xs text-slate-400">Loading support tickets...</div>
              ) : !filteredTickets.length ? (
                <div className="p-8 text-center text-xs text-slate-400">No support tickets found</div>
              ) : (
                filteredTickets.map((t) => {
                  const isSelected = selectedTicket?.id === t.id;
                  return (
                    <div
                      key={t.id}
                      onClick={() => selectTicket(t)}
                      className={`p-3.5 cursor-pointer transition-colors hover:bg-slate-50 ${
                        isSelected ? 'bg-emerald-50/60 border-l-4 border-l-emerald-600' : ''
                      }`}
                    >
                      <div className="flex items-center justify-between mb-1">
                        <span className="font-semibold text-xs text-slate-900 truncate max-w-[180px]">
                          {t.user_name}
                        </span>
                        <span className="text-[10px] text-slate-400 font-mono">
                          {new Date(t.updated_at || t.created_at).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })}
                        </span>
                      </div>
                      <div className="text-xs text-slate-700 font-medium line-clamp-1 mb-2">
                        {t.subject}
                      </div>
                      <div className="flex items-center gap-1.5 flex-wrap">
                        <Badge variant={t.status === 'resolved' ? 'success' : t.status === 'open' ? 'warning' : 'default'} className="text-[10px] px-1.5 py-0.5">
                          {t.status}
                        </Badge>
                        {t.priority === 'urgent' && (
                          <span className="text-[10px] bg-red-100 text-red-700 font-bold px-1.5 py-0.5 rounded-full">
                            URGENT
                          </span>
                        )}
                        <span className="text-[10px] bg-slate-100 text-slate-600 px-1.5 py-0.5 rounded capitalize">
                          {t.category}
                        </span>
                        <span className="text-[10px] text-slate-400 font-mono ml-auto">
                          #{t.id}
                        </span>
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          </Card>
        </div>

        {/* Right Column: Live Conversation & Admin Console */}
        <div className="lg:col-span-7 flex flex-col">
          {selectedTicket ? (
            <Card className="flex-1 flex flex-col h-full">
              {/* Header */}
              <div className="p-4 border-b bg-slate-50/60 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <h3 className="font-bold text-slate-900 text-sm">{selectedTicket.subject}</h3>
                    <Badge variant={selectedTicket.status === 'resolved' ? 'success' : selectedTicket.status === 'open' ? 'warning' : 'default'}>
                      {selectedTicket.status}
                    </Badge>
                  </div>
                  <div className="text-xs text-slate-500 mt-0.5 flex items-center gap-2">
                    <span>From: <strong className="text-slate-700">{selectedTicket.user_name}</strong></span>
                    {selectedTicket.user_phone && <span>· {selectedTicket.user_phone}</span>}
                    {selectedTicket.user_email && <span>· {selectedTicket.user_email}</span>}
                  </div>
                </div>

                <div className="flex items-center gap-2 shrink-0">
                  <select
                    value={selectedTicket.status}
                    onChange={(e) => updateTicketStatus(selectedTicket.id, e.target.value)}
                    className="h-8 text-xs border border-slate-300 rounded-lg px-2 bg-white font-medium"
                  >
                    <option value="open">Open</option>
                    <option value="in_progress">In Progress</option>
                    <option value="resolved">Resolved</option>
                  </select>

                  <select
                    value={selectedTicket.priority}
                    onChange={(e) => updateTicketPriority(selectedTicket.id, e.target.value)}
                    className="h-8 text-xs border border-slate-300 rounded-lg px-2 bg-white font-medium"
                  >
                    <option value="low">Low Priority</option>
                    <option value="medium">Medium Priority</option>
                    <option value="high">High Priority</option>
                    <option value="urgent">Urgent</option>
                  </select>

                  {selectedTicket.status !== 'resolved' && (
                    <Button
                      size="sm"
                      onClick={() => updateTicketStatus(selectedTicket.id, 'resolved')}
                      className="h-8 gap-1 bg-emerald-600 hover:bg-emerald-700 text-xs"
                    >
                      <CheckCircle2 className="w-3.5 h-3.5" /> Resolve
                    </Button>
                  )}
                </div>
              </div>

              {/* Message Thread */}
              <div className="flex-1 p-4 overflow-y-auto space-y-3.5 max-h-[440px] bg-slate-50/30">
                {loadingMessages ? (
                  <div className="text-center text-xs text-slate-400 py-10">Loading messages...</div>
                ) : !messages.length ? (
                  <div className="text-center text-xs text-slate-400 py-10">No messages in this inquiry thread</div>
                ) : (
                  messages.map((m) => {
                    const isBot = m.sender_role === 'bot';
                    const isAdmin = m.sender_role === 'admin';

                    return (
                      <div
                        key={m.id}
                        className={`flex gap-3 max-w-[85%] ${
                          isAdmin ? 'ml-auto flex-row-reverse' : 'mr-auto'
                        }`}
                      >
                        {/* Avatar */}
                        <div
                          className={`w-7 h-7 rounded-full flex items-center justify-center shrink-0 text-white text-xs ${
                            isAdmin
                              ? 'bg-emerald-600'
                              : isBot
                              ? 'bg-purple-600'
                              : 'bg-slate-700'
                          }`}
                        >
                          {isAdmin ? <Shield className="w-3.5 h-3.5" /> : isBot ? <Bot className="w-3.5 h-3.5" /> : <User className="w-3.5 h-3.5" />}
                        </div>

                        {/* Content */}
                        <div
                          className={`p-3.5 rounded-2xl text-xs space-y-1 ${
                            isAdmin
                              ? 'bg-emerald-600 text-white rounded-tr-none shadow-sm'
                              : isBot
                              ? 'bg-purple-50 text-slate-900 border border-purple-200 rounded-tl-none shadow-sm'
                              : 'bg-white text-slate-900 border border-slate-200 rounded-tl-none shadow-sm'
                          }`}
                        >
                          <div className="flex items-center justify-between gap-3 text-[10px] opacity-80">
                            <span className="font-bold">
                              {isAdmin ? 'PhoneRent Support Team' : isBot ? 'PhoneRent AI Assistant' : m.sender_name || 'Customer'}
                            </span>
                            <span>{new Date(m.created_at).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })}</span>
                          </div>
                          <div className="whitespace-pre-wrap leading-relaxed">{m.message}</div>
                        </div>
                      </div>
                    );
                  })
                )}
                <div ref={messagesEndRef} />
              </div>

              {/* Quick Template Replies */}
              <div className="px-4 py-2 border-t bg-slate-50 flex items-center gap-2 overflow-x-auto text-xs">
                <span className="text-[11px] font-semibold text-slate-400 shrink-0">Quick Templates:</span>
                {TEMPLATES.map((tmpl, idx) => (
                  <button
                    key={idx}
                    type="button"
                    onClick={() => setReplyText(tmpl)}
                    className="px-2.5 py-1 rounded-md bg-white border border-slate-200 text-slate-600 text-[11px] hover:border-emerald-500 hover:text-emerald-700 transition-colors shrink-0 truncate max-w-[200px]"
                  >
                    {tmpl}
                  </button>
                ))}
              </div>

              {/* Composer */}
              <form onSubmit={handleSendReply} className="p-3 border-t bg-white flex items-end gap-2">
                <textarea
                  value={replyText}
                  onChange={(e) => setReplyText(e.target.value)}
                  placeholder={`Reply to ${selectedTicket.user_name} as Senior Support Agent...`}
                  rows={2}
                  className="flex-1 p-2.5 text-xs border border-slate-300 rounded-xl resize-none focus:outline-none focus:ring-2 focus:ring-emerald-500"
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' && !e.shiftKey) {
                      e.preventDefault();
                      handleSendReply(e);
                    }
                  }}
                />
                <Button type="submit" disabled={!replyText.trim() || sending} className="gap-1.5 h-11 px-4 bg-emerald-600 hover:bg-emerald-700">
                  <Send className="w-3.5 h-3.5" /> Send Reply
                </Button>
              </form>
            </Card>
          ) : (
            <Card className="flex-1 flex items-center justify-center p-8 text-center text-slate-400">
              <div>
                <MessageSquare className="w-12 h-12 text-slate-300 mx-auto mb-3" />
                <h4 className="font-semibold text-slate-700">Select an inquiry thread</h4>
                <p className="text-xs text-slate-500 mt-1">Choose a support conversation on the left to review or respond.</p>
              </div>
            </Card>
          )}
        </div>
      </div>
    </div>
  );
}
