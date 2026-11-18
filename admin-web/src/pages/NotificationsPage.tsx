import { useEffect, useMemo, useState } from 'react';
import {
  BellRing, Building2, CheckCheck, MapPin, RefreshCw, Send, Sparkles, Users, Megaphone, UserRound,
} from 'lucide-react';
import { api } from '@/lib/api';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge } from '@/components/ui/basic';
import { Label, SearchInput, Select, Textarea } from '@/components/ui/Fields';
import { EmptyState, PageHeader, StatCard, StatSkeleton } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';

type NotificationLog = {
  id: string;
  user_id: string;
  title: string;
  body?: string | null;
  type: string;
  read_at?: string | null;
  created_at: string;
  user_name?: string;
  user_email?: string;
};

type AdminUser = { id: string; full_name: string; email: string; city?: string | null; area?: string | null; is_admin?: boolean };

type AudienceArea = { area: string; users: number };
type AudienceCity = { city: string; users: number; areas: AudienceArea[] };
type Audience = { total_users: number; unspecified_users: number; cities: AudienceCity[] };

type NotificationTarget = 'all' | 'city' | 'area' | 'user';

const TEMPLATES = [
  { label: 'Rent reminder', title: 'Rent due tomorrow', body: 'Your monthly rent is due tomorrow. Pay from the app to avoid late fees.', type: 'payment' },
  { label: 'New catalog', title: 'New flagships just landed', body: 'Explore the latest iPhone, Galaxy and Pixel models now available for rent with zero deposit.', type: 'marketing' },
  { label: 'Maintenance', title: 'Scheduled maintenance tonight', body: 'PhoneRent will be briefly unavailable tonight from 1:00–1:30 AM IST while we upgrade escrow systems.', type: 'system' },
  { label: 'KYC nudge', title: 'Complete your KYC', body: 'Finish your identity verification to unlock rentals and instant payouts. It takes under two minutes.', type: 'security' },
];

const typeVariant = (type: string): 'success' | 'warning' | 'danger' | 'info' | 'violet' | 'default' => {
  if (type === 'payment') return 'success';
  if (type === 'payout') return 'info';
  if (type === 'security') return 'danger';
  if (type === 'marketing') return 'violet';
  if (type === 'system') return 'warning';
  return 'default';
};

const fmt = (value?: string | null) =>
  value ? new Date(value).toLocaleString('en-IN', { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit' }) : '—';

export function NotificationsPage() {
  const toast = useToast();
  const [logs, setLogs] = useState<NotificationLog[]>([]);
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [audience, setAudience] = useState<Audience>({ total_users: 0, unspecified_users: 0, cities: [] });
  const [audienceLoading, setAudienceLoading] = useState(true);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [sending, setSending] = useState(false);
  const [target, setTarget] = useState<NotificationTarget>('all');
  const [city, setCity] = useState('');
  const [area, setArea] = useState('');
  const [userId, setUserId] = useState('');
  const [title, setTitle] = useState('');
  const [message, setMessage] = useState('');
  const [category, setCategory] = useState('system');
  const [query, setQuery] = useState('');
  const [typeFilter, setTypeFilter] = useState('all');

  async function load(silent = false) {
    if (silent) setRefreshing(true);
    else setLoading(true);
    try {
      const res = await api.get('/api/v1/admin/notifications');
      setLogs(Array.isArray(res.data) ? res.data : []);
    } catch {
      setLogs([]);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }

  async function loadAudience() {
    setAudienceLoading(true);
    try {
      const res = await api.get('/api/v1/admin/notifications/audience');
      setAudience({
        total_users: Number(res.data?.total_users || 0),
        unspecified_users: Number(res.data?.unspecified_users || 0),
        cities: Array.isArray(res.data?.cities) ? res.data.cities : [],
      });
    } catch {
      setAudience({ total_users: 0, unspecified_users: 0, cities: [] });
    } finally {
      setAudienceLoading(false);
    }
  }

  useEffect(() => {
    load();
    loadAudience();
  }, []);

  useEffect(() => {
    if (target !== 'user' || users.length > 0) return;
    api.get('/api/v1/admin/users')
      .then((res) => setUsers(Array.isArray(res.data) ? res.data.filter((user: AdminUser) => !user.is_admin) : []))
      .catch(() => setUsers([]));
  }, [target, users.length]);

  const stats = useMemo(() => {
    const unread = logs.filter((log) => !log.read_at).length;
    const read = logs.length - unread;
    const types = new Set(logs.map((log) => log.type));
    return {
      total: logs.length,
      unread,
      readRate: logs.length ? Math.round((read / logs.length) * 100) : 0,
      types: types.size,
      last: logs[0]?.created_at,
    };
  }, [logs]);

  const filtered = useMemo(() => {
    const term = query.trim().toLowerCase();
    return logs.filter((log) => {
      if (typeFilter !== 'all' && log.type !== typeFilter) return false;
      if (!term) return true;
      return [log.title, log.body, log.user_name, log.user_email]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(term));
    });
  }, [logs, query, typeFilter]);

  const selectedCity = useMemo(
    () => audience.cities.find((entry) => entry.city.toLowerCase() === city.toLowerCase()),
    [audience.cities, city]
  );

  const areaOptions = selectedCity?.areas || [];

  const reach = useMemo(() => {
    if (target === 'all') return audience.total_users;
    if (target === 'city') return selectedCity?.users || 0;
    if (target === 'area') return areaOptions.find((entry) => entry.area.toLowerCase() === area.toLowerCase())?.users || 0;
    return userId ? 1 : 0;
  }, [target, audience.total_users, selectedCity, areaOptions, area, userId]);

  function changeTarget(value: NotificationTarget) {
    setTarget(value);
    if (value === 'all') {
      setCity('');
      setArea('');
    }
    if (value === 'city') setArea('');
  }

  const selectedUser = useMemo(() => users.find((entry) => entry.id === userId), [users, userId]);

  async function send() {
    if (!title.trim() || !message.trim()) {
      toast.warning('Missing content', 'Add a title and message before sending.');
      return;
    }
    if (target === 'city' && !city) {
      toast.warning('Choose a city', 'Select the city that should receive this notification.');
      return;
    }
    if (target === 'area' && (!city || !area)) {
      toast.warning('Choose a city and area', 'Select both the city and the locality for this notification.');
      return;
    }
    if (target === 'user' && !userId) {
      toast.warning('Choose a recipient', 'Select a user to deliver this notification to.');
      return;
    }
    if (reach === 0) {
      toast.warning('No reachable customers', 'There are no customers matching the selected audience.');
      return;
    }
    setSending(true);
    try {
      const res = await api.post('/api/v1/admin/notifications/broadcast', {
        target,
        city: target === 'city' || target === 'area' ? city : undefined,
        area: target === 'area' ? area : undefined,
        userId: target === 'user' ? userId : undefined,
        title: title.trim(),
        message: message.trim(),
        category,
      });
      toast.success('Notification sent', res.data?.message || 'The notification was delivered successfully.');
      setTitle('');
      setMessage('');
      load(true);
    } catch (error: any) {
      toast.error('Could not send notification', error?.response?.data?.error || 'Please try again.');
    } finally {
      setSending(false);
    }
  }

  function applyTemplate(template: typeof TEMPLATES[number]) {
    setTitle(template.title);
    setMessage(template.body);
    setCategory(template.type);
  }

  return (
    <div className="space-y-5">
      <PageHeader
        eyebrow="Customer engagement"
        title="Notification Center"
        description="Send in-app notifications to the whole app, a city, a locality, or a single customer account."
        actions={
          <Button variant="outline" size="sm" onClick={() => load(true)} disabled={refreshing} className="gap-1.5">
            <RefreshCw className={refreshing ? 'h-3.5 w-3.5 animate-spin' : 'h-3.5 w-3.5'} /> Refresh log
          </Button>
        }
      />

      {loading ? (
        <StatSkeleton count={4} />
      ) : (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard label="Notifications delivered" value={stats.total} icon={BellRing} tone="emerald" hint="Most recent 200 deliveries" />
          <StatCard label="Unread" value={stats.unread} icon={Megaphone} tone="amber" hint="Awaiting customer engagement" />
          <StatCard label="Read rate" value={`${stats.readRate}%`} icon={CheckCheck} tone="blue" hint="Across the visible delivery log" />
          <StatCard label="Last dispatch" value={stats.last ? fmt(stats.last) : '—'} icon={Sparkles} tone="violet" hint={`${stats.types} notification categories in use`} />
        </div>
      )}

      <div className="grid grid-cols-1 gap-4 xl:grid-cols-5">
        <Card className="xl:col-span-3">
          <CardHeader className="border-b border-slate-100 pb-4">
            <CardTitle className="text-base">Compose broadcast</CardTitle>
            <p className="mt-0.5 text-xs text-slate-500">Messages are delivered to the in-app notification feed instantly.</p>
          </CardHeader>
          <CardContent className="space-y-4 pt-4">
            <div className="flex flex-wrap gap-2">
              {TEMPLATES.map((template) => (
                <button
                  key={template.label}
                  onClick={() => applyTemplate(template)}
                  className="rounded-full border border-slate-200 bg-white px-3 py-1 text-[11px] font-medium text-slate-600 transition-colors hover:border-emerald-300 hover:bg-emerald-50 hover:text-emerald-700"
                >
                  {template.label}
                </button>
              ))}
            </div>

            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label hint={`${reach.toLocaleString('en-IN')} reachable`}>Audience</Label>
                <Select value={target} onChange={(event) => changeTarget(event.target.value as NotificationTarget)}>
                  <option value="all">Whole app — all customers</option>
                  <option value="city">City / metro</option>
                  <option value="area">Area / locality</option>
                  <option value="user">Individual customer</option>
                </Select>
              </div>
              <div className="space-y-1">
                <Label>Category</Label>
                <Select value={category} onChange={(event) => setCategory(event.target.value)}>
                  <option value="system">System</option>
                  <option value="payment">Payments</option>
                  <option value="payout">Payouts</option>
                  <option value="rental">Rentals</option>
                  <option value="security">Security</option>
                  <option value="marketing">Marketing</option>
                  <option value="logistics">Logistics</option>
                </Select>
              </div>
            </div>

            {(target === 'city' || target === 'area') && (
              <div className="grid gap-3 sm:grid-cols-2">
                <div className="space-y-1">
                  <Label hint={audienceLoading ? 'Loading…' : `${audience.cities.length} cities`}>
                    <span className="inline-flex items-center gap-1"><MapPin className="h-3 w-3" /> City</span>
                  </Label>
                  <Select
                    value={city}
                    onChange={(event) => {
                      setCity(event.target.value);
                      setArea('');
                    }}
                    disabled={audienceLoading || audience.cities.length === 0}
                  >
                    <option value="">
                      {audienceLoading ? 'Loading cities…' : audience.cities.length ? 'Select a city…' : 'No saved cities yet'}
                    </option>
                    {audience.cities.map((entry) => (
                      <option key={entry.city} value={entry.city}>{entry.city} · {entry.users} customers</option>
                    ))}
                  </Select>
                </div>

                {target === 'area' && (
                  <div className="space-y-1">
                    <Label hint={!city ? 'Select a city first' : `${areaOptions.length} localities`}>
                      <span className="inline-flex items-center gap-1"><Building2 className="h-3 w-3" /> Area / locality</span>
                    </Label>
                    <Select
                      value={area}
                      onChange={(event) => setArea(event.target.value)}
                      disabled={!city || areaOptions.length === 0}
                    >
                      <option value="">
                        {!city ? 'Choose a city first' : areaOptions.length ? 'Select an area…' : 'No saved areas in this city'}
                      </option>
                      {areaOptions.map((entry) => (
                        <option key={entry.area} value={entry.area}>{entry.area} · {entry.users} customers</option>
                      ))}
                    </Select>
                  </div>
                )}
              </div>
            )}

            {(target === 'city' || target === 'area') && (
              <div className="flex items-start gap-2 rounded-lg bg-blue-50 px-3 py-2 text-[10px] leading-relaxed text-blue-700">
                <MapPin className="mt-0.5 h-3 w-3 shrink-0" />
                <span>
                  {target === 'city'
                    ? 'City sends include customers whose saved profile or primary listing city matches.'
                    : 'Area sends require a saved locality on the customer profile, so only customers with a matching area are reached.'}
                  {audience.unspecified_users > 0 && ` ${audience.unspecified_users} customers without a saved city cannot be targeted by location.`}
                </span>
              </div>
            )}

            {target === 'area' && city && areaOptions.length === 0 && (
              <div className="rounded-lg bg-amber-50 px-3 py-2 text-[10px] text-amber-700">
                No customer in {city} has a saved locality yet. Use City targeting to reach everyone in {city}, or update customer profiles first.
              </div>
            )}

            {target === 'user' && (
              <div className="space-y-1">
                <Label hint="Excludes admin team">Recipient</Label>
                <Select value={userId} onChange={(event) => setUserId(event.target.value)}>
                  <option value="">Select a customer…</option>
                  {users.map((user) => (
                    <option key={user.id} value={user.id}>
                      {user.full_name || 'User'} · {user.email}{user.city ? ` · ${user.city}${user.area ? `, ${user.area}` : ''}` : ''}
                    </option>
                  ))}
                </Select>
              </div>
            )}

            <div className="space-y-1">
              <Label hint={`${title.length}/120`}>Title</Label>
              <input
                value={title}
                maxLength={120}
                onChange={(event) => setTitle(event.target.value)}
                placeholder="e.g. Rent due tomorrow"
                className="h-10 w-full rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700 shadow-sm outline-none transition placeholder:text-slate-400 focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
              />
            </div>

            <div className="space-y-1">
              <Label hint={`${message.length}/500`}>Message</Label>
              <Textarea
                rows={5}
                maxLength={500}
                value={message}
                onChange={(event) => setMessage(event.target.value)}
                placeholder="Write a clear, actionable notification for customers…"
              />
            </div>

            <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-slate-50 p-3">
              <div className="flex min-w-0 items-center gap-2 text-[11px] text-slate-500">
                {target === 'city' ? <MapPin className="h-3.5 w-3.5 shrink-0" /> : target === 'area' ? <Building2 className="h-3.5 w-3.5 shrink-0" /> : target === 'user' ? <UserRound className="h-3.5 w-3.5 shrink-0" /> : <Users className="h-3.5 w-3.5 shrink-0" />}
                <span className="truncate">
                  {target === 'all' && `Delivering to ${reach.toLocaleString('en-IN')} customers across the app`}
                  {target === 'city' && (city ? `Delivering to ${reach.toLocaleString('en-IN')} customers in ${city}` : 'Select a city to calculate the reach')}
                  {target === 'area' && (area ? `Delivering to ${reach.toLocaleString('en-IN')} customers in ${area}, ${city}` : 'Select a city and area to calculate the reach')}
                  {target === 'user' && (selectedUser ? `Delivering to ${selectedUser.full_name || selectedUser.email}` : 'Select an individual customer')}
                </span>
              </div>
              <Button onClick={send} disabled={sending || reach === 0} className="gap-1.5">
                <Send className="h-3.5 w-3.5" /> {sending ? 'Sending…' : `Send to ${reach.toLocaleString('en-IN')}`}
              </Button>
            </div>
          </CardContent>
        </Card>

        <Card className="xl:col-span-2">
          <CardHeader className="border-b border-slate-100 pb-4">
            <CardTitle className="text-base">Delivery log</CardTitle>
            <p className="mt-0.5 text-xs text-slate-500">Latest notifications across the platform.</p>
          </CardHeader>
          <div className="flex flex-col gap-2 border-b border-slate-100 p-3 sm:flex-row">
            <SearchInput className="flex-1" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search title or recipient…" />
            <Select value={typeFilter} onChange={(event) => setTypeFilter(event.target.value)} className="sm:w-32">
              <option value="all">All types</option>
              <option value="payment">Payment</option>
              <option value="payout">Payout</option>
              <option value="rental">Rental</option>
              <option value="security">Security</option>
              <option value="marketing">Marketing</option>
              <option value="system">System</option>
            </Select>
          </div>
          <div className="max-h-[560px] overflow-y-auto">
            {filtered.length === 0 ? (
              <EmptyState title="No notifications yet" message="Send your first broadcast to see delivery logs here." icon={BellRing} />
            ) : (
              <div className="divide-y divide-slate-100">
                {filtered.map((log) => (
                  <div key={log.id} className="p-4 transition-colors hover:bg-slate-50/60">
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0">
                        <div className="truncate text-xs font-semibold text-slate-900">{log.title}</div>
                        <div className="mt-0.5 line-clamp-2 text-[11px] leading-relaxed text-slate-500">{log.body || 'No message body'}</div>
                      </div>
                      <Badge variant={typeVariant(log.type)}>{log.type}</Badge>
                    </div>
                    <div className="mt-2 flex items-center justify-between text-[10px] text-slate-400">
                      <span className="truncate">{log.user_name || 'User'} · {log.user_email || '—'}</span>
                      <span className="shrink-0">{log.read_at ? `Read ${fmt(log.read_at)}` : `Sent ${fmt(log.created_at)}`}</span>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
          <div className="border-t border-slate-100 px-4 py-2.5 text-[10px] text-slate-400">
            Showing {filtered.length} of {logs.length} deliveries
          </div>
        </Card>
      </div>
    </div>
  );
}
