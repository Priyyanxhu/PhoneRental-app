import { useEffect, useMemo, useState } from 'react';
import { Download, History, RefreshCw, ScrollText, ShieldCheck, UserRound } from 'lucide-react';
import { api } from '@/lib/api';
import { Card } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Badge, Table, Td, Th } from '@/components/ui/basic';
import { SearchInput, Select } from '@/components/ui/Fields';
import { EmptyState, PageHeader, StatCard, StatSkeleton, TableSkeleton } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';

type AuditLog = {
  id: string;
  actor_id?: string | null;
  action: string;
  entity_type: string;
  entity_id: string;
  metadata?: Record<string, any> | string | null;
  created_at: string;
  actor_name?: string;
  actor_email?: string;
  actor_role?: string;
};

const fmt = (value?: string | null) =>
  value ? new Date(value).toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '—';

const actionTone = (action: string): 'success' | 'warning' | 'danger' | 'info' | 'violet' | 'default' => {
  if (action.includes('delete') || action.includes('ban')) return 'danger';
  if (action.includes('broadcast') || action.includes('sent')) return 'violet';
  if (action.includes('approved') || action.includes('resolved') || action.includes('completed')) return 'success';
  if (action.includes('payout') || action.includes('payment')) return 'info';
  if (action.includes('rejected') || action.includes('cancelled')) return 'warning';
  return 'default';
};

export function AuditLogsPage() {
  const toast = useToast();
  const [logs, setLogs] = useState<AuditLog[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [query, setQuery] = useState('');
  const [actionFilter, setActionFilter] = useState('all');
  const [expanded, setExpanded] = useState<string | null>(null);

  async function load(silent = false) {
    if (silent) setRefreshing(true);
    else setLoading(true);
    try {
      const res = await api.get('/api/v1/admin/audit-logs');
      setLogs(Array.isArray(res.data) ? res.data : []);
    } catch {
      setLogs([]);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  const actions = useMemo(() => Array.from(new Set(logs.map((log) => log.action))).sort(), [logs]);
  const entityTypes = useMemo(() => Array.from(new Set(logs.map((log) => log.entity_type))).sort(), [logs]);

  const today = new Date().toDateString();
  const stats = useMemo(() => {
    const todayCount = logs.filter((log) => new Date(log.created_at).toDateString() === today).length;
    const actors = new Set(logs.map((log) => log.actor_id || 'system')).size;
    const sensitive = logs.filter((log) => /delete|ban|payout|payment|role/i.test(log.action)).length;
    return { total: logs.length, todayCount, actors, sensitive, entityTypes: entityTypes.length };
  }, [logs, entityTypes.length, today]);

  const filtered = useMemo(() => {
    const term = query.trim().toLowerCase();
    return logs.filter((log) => {
      if (actionFilter !== 'all' && log.action !== actionFilter) return false;
      if (!term) return true;
      return [log.action, log.entity_type, log.entity_id, log.actor_name, log.actor_email]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(term));
    });
  }, [logs, query, actionFilter]);

  function exportCsv() {
    const rows = [
      ['timestamp', 'actor', 'email', 'action', 'entity_type', 'entity_id', 'metadata'],
      ...filtered.map((log) => [
        log.created_at,
        log.actor_name || 'System',
        log.actor_email || '',
        log.action,
        log.entity_type,
        log.entity_id,
        typeof log.metadata === 'string' ? log.metadata : JSON.stringify(log.metadata || {}),
      ]),
    ];
    const csv = rows.map((row) => row.map((value) => `"${String(value ?? '').replace(/"/g, '""')}"`).join(',')).join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `phonerent-audit-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
    toast.success('Audit trail exported', `${filtered.length} records downloaded as CSV.`);
  }

  if (loading) {
    return (
      <div className="space-y-5">
        <StatSkeleton count={4} />
        <Card><TableSkeleton rows={9} /></Card>
      </div>
    );
  }

  return (
    <div className="space-y-5">
      <PageHeader
        eyebrow="Governance"
        title="Administrative Audit Trail"
        description="An immutable record of sensitive admin, payout, moderation and notification actions across the platform."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={() => load(true)} disabled={refreshing} className="gap-1.5">
              <RefreshCw className={refreshing ? 'h-3.5 w-3.5 animate-spin' : 'h-3.5 w-3.5'} /> Refresh
            </Button>
            <Button size="sm" onClick={exportCsv} className="gap-1.5">
              <Download className="h-3.5 w-3.5" /> Export CSV
            </Button>
          </>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Audit records" value={stats.total} icon={ScrollText} tone="slate" hint="Most recent 250 sensitive actions" />
        <StatCard label="Actions today" value={stats.todayCount} icon={History} tone="blue" hint="Since midnight IST" />
        <StatCard label="Distinct actors" value={stats.actors} icon={UserRound} tone="violet" hint="Admins plus system automations" />
        <StatCard label="High-risk actions" value={stats.sensitive} icon={ShieldCheck} tone="rose" hint="Deletions, bans, payouts and roles" />
      </div>

      <Card>
        <div className="flex flex-col gap-3 border-b border-slate-100 p-4 lg:flex-row lg:items-center lg:justify-between">
          <div>
            <div className="text-sm font-semibold text-slate-900">Activity ledger</div>
            <div className="text-[11px] text-slate-500">{stats.entityTypes} entity types · newest first</div>
          </div>
          <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
            <SearchInput className="sm:w-72" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search actor, action or entity id…" />
            <Select value={actionFilter} onChange={(event) => setActionFilter(event.target.value)} className="sm:w-44">
              <option value="all">All actions</option>
              {actions.map((action) => <option key={action} value={action}>{action}</option>)}
            </Select>
          </div>
        </div>

        {filtered.length === 0 ? (
          <EmptyState
            title="No audit records yet"
            message="Sensitive admin actions will be captured automatically as the team operates the platform."
            icon={ShieldCheck}
          />
        ) : (
          <div className="overflow-x-auto">
            <Table>
              <thead>
                <tr>
                  <Th>Actor</Th>
                  <Th>Action</Th>
                  <Th>Entity</Th>
                  <Th>Metadata</Th>
                  <Th>Timestamp</Th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((log) => {
                  const metadata = typeof log.metadata === 'string'
                    ? log.metadata
                    : JSON.stringify(log.metadata || {});
                  const isExpanded = expanded === log.id;
                  return (
                    <tr key={log.id} className="align-top transition-colors hover:bg-slate-50/70">
                      <Td>
                        <div className="flex items-center gap-2">
                          <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-slate-100 text-[10px] font-bold text-slate-500">
                            {(log.actor_name || 'S').charAt(0).toUpperCase()}
                          </div>
                          <div className="min-w-0">
                            <div className="truncate text-xs font-semibold text-slate-900">{log.actor_name || 'System'}</div>
                            <div className="truncate text-[10px] text-slate-500">{log.actor_email || 'Automation'}</div>
                          </div>
                        </div>
                      </Td>
                      <Td><Badge variant={actionTone(log.action)}>{log.action}</Badge></Td>
                      <Td>
                        <div className="text-xs font-medium capitalize text-slate-700">{log.entity_type.replace(/_/g, ' ')}</div>
                        <div className="font-mono text-[10px] text-slate-400">{log.entity_id?.slice(0, 18)}</div>
                      </Td>
                      <Td>
                        <button onClick={() => setExpanded(isExpanded ? null : log.id)} className="max-w-xs text-left">
                          <code className={`block whitespace-pre-wrap break-all font-mono text-[10px] text-slate-500 ${isExpanded ? '' : 'line-clamp-2'}`}>
                            {metadata === '{}' ? '—' : metadata}
                          </code>
                          {metadata.length > 60 && (
                            <span className="mt-1 inline-block text-[10px] font-semibold text-emerald-600">
                              {isExpanded ? 'Show less' : 'Show more'}
                            </span>
                          )}
                        </button>
                      </Td>
                      <Td><span className="whitespace-nowrap text-[11px] text-slate-500">{fmt(log.created_at)}</span></Td>
                    </tr>
                  );
                })}
              </tbody>
            </Table>
          </div>
        )}
        <div className="flex items-center justify-between border-t border-slate-100 px-4 py-3 text-[11px] text-slate-500">
          <span>Showing {filtered.length} of {logs.length} audit records</span>
          <span className="hidden items-center gap-1.5 font-medium text-slate-400 sm:inline-flex">
            <ShieldCheck className="h-3.5 w-3.5" /> Records are append-only and cannot be edited
          </span>
        </div>
      </Card>
    </div>
  );
}
