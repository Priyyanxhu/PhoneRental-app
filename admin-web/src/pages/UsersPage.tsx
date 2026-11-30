import { useCallback, useEffect, useMemo, useState } from 'react';
import { Check, Copy, Download, Mail, Phone, RefreshCw, Search, Users, X } from 'lucide-react';
import { api } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Badge, Table, Td, Th } from '@/components/ui/basic';
import { Button } from '@/components/ui/Button';
import { Card, CardContent } from '@/components/ui/Card';
import { EmptyState, PageHeader, Skeleton } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';
import { cn } from '@/lib/utils';

type AdminUser = {
  id: string;
  user_code?: string;
  full_name: string;
  email: string;
  phone: string;
  created_at: string;
};

const dateOnly = (d?: string | null) =>
  d
    ? new Date(d).toLocaleDateString('en-IN', {
        day: '2-digit',
        month: 'short',
        year: 'numeric',
      })
    : '—';

function resolveUniqueId(u: AdminUser): string {
  return u.user_code || `PR-USR-${String(u.id || '').toUpperCase().slice(0, 8)}`;
}

export function UsersPage() {
  const toast = useToast();
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  const [query, setQuery] = useState('');
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const load = useCallback(async (silent = false) => {
    if (silent) setRefreshing(true);
    else setLoading(true);
    setError('');
    try {
      const res = await api.get('/api/v1/admin/users');
      setUsers(Array.isArray(res.data) ? res.data : []);
    } catch (e: any) {
      if (!silent) setError(e?.response?.data?.error || e.message || 'Failed to load users');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    void load(false);
  }, [load]);

  usePoll(() => load(true), [load], { interval: 30000, immediate: false });
  useEffect(() => onSyncEvent(SYNC_EVENTS.dashboardInvalidated, () => { void load(true); }), [load]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return users;
    return users.filter((u) => {
      const uid = resolveUniqueId(u).toLowerCase();
      return (
        uid.includes(q) ||
        String(u.full_name || '').toLowerCase().includes(q) ||
        String(u.email || '').toLowerCase().includes(q) ||
        String(u.phone || '').toLowerCase().includes(q)
      );
    });
  }, [users, query]);

  function copyUniqueId(uid: string) {
    navigator.clipboard.writeText(uid).then(() => {
      setCopiedId(uid);
      toast.success('Copied Unique ID', `${uid} copied to clipboard.`);
      window.setTimeout(() => setCopiedId(null), 1800);
    });
  }

  function exportCsv() {
    const esc = (v: unknown) => `"${String(v ?? '').replace(/"/g, '""')}"`;
    const header = ['Unique ID', 'Name', 'Gmail', 'Phone Number', 'Date Joined'];
    const rows = filtered.map((u) => [
      resolveUniqueId(u),
      u.full_name || '',
      u.email || '',
      u.phone || '',
      dateOnly(u.created_at),
    ]);
    const csv = [header.map(esc).join(','), ...rows.map((r) => r.map(esc).join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `phonerent-users-${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Customers"
        title="Users"
        description="Registered users directory showing Unique ID, Name, Gmail, Phone number and Date joined."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={() => void load(true)} disabled={refreshing} className="gap-1.5">
              <RefreshCw className={cn('h-3.5 w-3.5', refreshing && 'animate-spin')} />
              Refresh
            </Button>
            <Button variant="outline" size="sm" onClick={exportCsv} disabled={!filtered.length} className="gap-1.5">
              <Download className="h-3.5 w-3.5" />
              Export CSV ({filtered.length})
            </Button>
          </>
        }
      >
        <div className="mt-3 flex items-center gap-2 text-xs">
          <Badge variant="info" className="gap-1">
            <Users className="h-3 w-3" />
            {users.length} Total Users
          </Badge>
        </div>
      </PageHeader>

      <Card>
        <CardContent className="p-4">
          <div className="relative max-w-md">
            <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search Unique ID, name, Gmail, or phone number..."
              className="w-full h-10 pl-10 pr-9 text-xs bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-emerald-500/20 focus:border-emerald-500 focus:bg-white transition-colors"
            />
            {query && (
              <button
                type="button"
                onClick={() => setQuery('')}
                aria-label="Clear search"
                className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>
        </CardContent>
      </Card>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-xs font-semibold text-rose-700">
          {error}
        </div>
      )}

      {loading ? (
        <Card>
          <CardContent className="p-6 space-y-3">
            <Skeleton className="h-10 w-full" />
            <Skeleton className="h-12 w-full" />
            <Skeleton className="h-12 w-full" />
          </CardContent>
        </Card>
      ) : filtered.length === 0 ? (
        <Card>
          <EmptyState
            icon={Users}
            title={users.length === 0 ? 'No users found' : 'No users match your search'}
            message="Registered app users appear here automatically with their Unique ID, Name, Gmail, Phone number and Date joined."
          />
        </Card>
      ) : (
        <Card>
          <CardContent className="p-0 overflow-x-auto">
            <Table>
              <thead>
                <tr>
                  <Th>Unique ID</Th>
                  <Th>Name</Th>
                  <Th>Gmail</Th>
                  <Th>Phone Number</Th>
                  <Th>Date Joined</Th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((u) => {
                  const uniqueId = resolveUniqueId(u);
                  return (
                    <tr key={u.id} className="hover:bg-slate-50/70 transition-colors">
                      <Td>
                        <span className="inline-flex items-center gap-1.5 rounded-md border border-indigo-200 bg-indigo-50 px-2 py-0.5 font-mono text-xs font-bold text-indigo-800">
                          {uniqueId}
                          <button
                            type="button"
                            onClick={() => copyUniqueId(uniqueId)}
                            className="text-indigo-500 hover:text-indigo-900"
                            title="Copy Unique ID"
                          >
                            {copiedId === uniqueId ? <Check className="w-3 h-3 text-emerald-600" /> : <Copy className="w-3 h-3" />}
                          </button>
                        </span>
                      </Td>
                      <Td className="font-semibold text-slate-900">{u.full_name || '—'}</Td>
                      <Td>
                        <span className="inline-flex items-center gap-1.5 text-slate-700">
                          <Mail className="h-3.5 w-3.5 text-slate-400" />
                          {u.email || '—'}
                        </span>
                      </Td>
                      <Td>
                        <span className="inline-flex items-center gap-1.5 font-mono text-xs font-medium text-slate-800">
                          <Phone className="h-3.5 w-3.5 text-slate-400" />
                          {u.phone || '—'}
                        </span>
                      </Td>
                      <Td className="text-xs font-medium text-slate-600 whitespace-nowrap">
                        {dateOnly(u.created_at)}
                      </Td>
                    </tr>
                  );
                })}
              </tbody>
            </Table>
          </CardContent>
        </Card>
      )}
    </div>
  );
}
