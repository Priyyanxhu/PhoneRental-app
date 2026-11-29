import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertOctagon, CheckCircle2, XCircle, Search, Eye, X,
  ExternalLink, User, Scale
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Card, CardContent } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Table, Th, Td, Input, Badge } from '@/components/ui/basic';
import { useToast } from '@/components/ui/Toast';

type Dispute = {
  id: string;
  contract_id: string;
  raised_by: string;
  against_id: string;
  reason: string;
  evidence_urls?: string[];
  status: string;
  resolution?: string | null;
  resolved_by?: string | null;
  resolved_at?: string | null;
  created_at: string;
  monthly_rent?: number | string;
  contract_status?: string;
  start_date?: string;
  lock_in_end_date?: string;
  phone_brand?: string;
  phone_model?: string;
  imei?: string;
  parcel_tag?: string;
  raised_by_name?: string;
  raised_by_email?: string;
  raised_by_phone?: string;
  raised_by_user_code?: string;
  against_name?: string;
  against_email?: string;
  against_phone?: string;
  against_user_code?: string;
};

const inr = (n: number | string | null | undefined) =>
  '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

function resolveUrl(url?: string | null) {
  if (!url) return null;
  if (/^https?:\/\//i.test(url)) return url;
  return API_BASE.replace(/\/$/, '') + (url.startsWith('/') ? url : '/' + url);
}

export function DisputesPage() {
  const toast = useToast();
  const [disputes, setDisputes] = useState<Dispute[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [query, setQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [selected, setSelected] = useState<Dispute | null>(null);

  // Resolution form state
  const [outcome, setOutcome] = useState<'resolved' | 'rejected'>('resolved');
  const [resolutionText, setResolutionText] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [actionMessage, setActionMessage] = useState('');

  const load = useCallback(async (silent = false) => {
    if (!silent) setLoading(true);
    setError('');
    try {
      const r = await api.get('/api/v1/admin/disputes');
      setDisputes(Array.isArray(r.data) ? r.data : []);
    } catch (e: any) {
      if (!silent) setError(e?.response?.data?.error || e.message || 'Failed to load disputes');
    } finally {
      if (!silent) setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load(false);
  }, [load]);

  usePoll(() => load(true), [load], { interval: 25000 });

  useEffect(() => {
    const offs = [
      onSyncEvent(SYNC_EVENTS.contractUpdated, () => { void load(true); }),
      onSyncEvent(SYNC_EVENTS.dashboardInvalidated, () => { void load(true); }),
    ];
    return () => { offs.forEach((off) => off()); };
  }, [load]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return disputes.filter((d) => {
      if (statusFilter !== 'all' && d.status !== statusFilter) return false;
      if (!q) return true;
      return (
        d.reason?.toLowerCase().includes(q) ||
        d.phone_brand?.toLowerCase().includes(q) ||
        d.phone_model?.toLowerCase().includes(q) ||
        d.raised_by_name?.toLowerCase().includes(q) ||
        d.against_name?.toLowerCase().includes(q) ||
        d.parcel_tag?.toLowerCase().includes(q) ||
        d.imei?.toLowerCase().includes(q)
      );
    });
  }, [disputes, query, statusFilter]);

  const stats = useMemo(() => {
    const total = disputes.length;
    const open = disputes.filter((d) => d.status === 'open').length;
    const resolved = disputes.filter((d) => d.status === 'resolved').length;
    const rejected = disputes.filter((d) => d.status === 'rejected').length;
    return { total, open, resolved, rejected };
  }, [disputes]);

  async function handleResolve(e: React.FormEvent) {
    e.preventDefault();
    if (!selected) return;
    setSubmitting(true);
    setActionMessage('');
    try {
      await api.post(`/api/v1/admin/disputes/${selected.id}/resolve`, {
        outcome,
        resolution: resolutionText,
      });
      setActionMessage(`Dispute successfully marked as ${outcome}.`);
      setSelected((prev) => prev ? { ...prev, status: outcome, resolution: resolutionText } : null);
      toast.success(`Dispute marked ${outcome}`);
      void load(true);
    } catch (e: any) {
      toast.error('Dispute resolution failed', e?.response?.data?.error || 'Failed to resolve dispute');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="space-y-6">
      {/* KPI Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Total Disputes</div>
              <div className="text-2xl font-bold text-slate-900 mt-0.5">{stats.total}</div>
            </div>
            <div className="p-2.5 bg-slate-100 rounded-xl text-slate-700">
              <Scale className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Open Claims</div>
              <div className="text-2xl font-bold text-amber-600 mt-0.5">{stats.open}</div>
            </div>
            <div className="p-2.5 bg-amber-50 rounded-xl text-amber-600">
              <AlertOctagon className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Resolved</div>
              <div className="text-2xl font-bold text-emerald-600 mt-0.5">{stats.resolved}</div>
            </div>
            <div className="p-2.5 bg-emerald-50 rounded-xl text-emerald-600">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="p-4 flex items-center justify-between">
            <div>
              <div className="text-xs text-slate-500 font-medium">Rejected / Dismissed</div>
              <div className="text-2xl font-bold text-slate-600 mt-0.5">{stats.rejected}</div>
            </div>
            <div className="p-2.5 bg-slate-100 rounded-xl text-slate-500">
              <XCircle className="w-5 h-5" />
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Filter and Search Bar */}
      <Card>
        <CardContent className="p-4">
          <div className="flex flex-col md:flex-row gap-3 items-center justify-between">
            <div className="relative flex-1 w-full">
              <Search className="w-4 h-4 absolute left-3 top-3 text-slate-400" />
              <Input
                placeholder="Search claims by device, complainant, reason, IMEI..."
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                className="pl-9"
              />
            </div>
            <div className="flex items-center gap-2 shrink-0">
              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                className="h-10 border border-slate-300 rounded-md px-3 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500"
              >
                <option value="all">All Disputes</option>
                <option value="open">Open Only</option>
                <option value="resolved">Resolved</option>
                <option value="rejected">Rejected</option>
              </select>
            </div>
          </div>
        </CardContent>
      </Card>

      {/* Disputes Table */}
      <Card>
        <CardContent className="p-0">
          <div className="p-4 border-b flex items-center justify-between">
            <h2 className="font-semibold text-slate-900">Disputes &amp; Claims Desk ({filtered.length})</h2>
            {error && <span className="text-xs text-red-600">{error}</span>}
          </div>
          {loading ? (
            <div className="p-8 text-center text-slate-500 text-sm">Loading disputes...</div>
          ) : !filtered.length ? (
            <div className="p-8 text-center text-slate-500 text-sm">No disputes found</div>
          ) : (
            <div className="overflow-x-auto">
              <Table>
                <thead>
                  <tr>
                    <Th>Dispute ID</Th>
                    <Th>Device Involved</Th>
                    <Th>Complainant (Raised By)</Th>
                    <Th>Respondent</Th>
                    <Th>Reason / Summary</Th>
                    <Th>Status</Th>
                    <Th>Date</Th>
                    <Th className="text-right">Action</Th>
                  </tr>
                </thead>
                <tbody>
                  {filtered.map((d) => (
                    <tr key={d.id} className="hover:bg-slate-50/70 transition-colors">
                      <Td className="font-mono text-xs font-semibold text-slate-700">
                        {d.id.slice(0, 8).toUpperCase()}
                      </Td>
                      <Td>
                        <div className="font-medium text-slate-900">{d.phone_brand} {d.phone_model}</div>
                        <div className="text-xs text-slate-500 font-mono">{d.parcel_tag || d.imei || ''}</div>
                      </Td>
                      <Td>
                        <div className="font-medium text-slate-900 text-xs">{d.raised_by_name || 'Complainant'}</div>
                        <div className="text-[11px] text-slate-500 font-mono">{d.raised_by_user_code || ''}</div>
                      </Td>
                      <Td>
                        <div className="font-medium text-slate-900 text-xs">{d.against_name || 'Respondent'}</div>
                        <div className="text-[11px] text-slate-500 font-mono">{d.against_user_code || ''}</div>
                      </Td>
                      <Td className="max-w-[280px]">
                        <p className="text-xs text-slate-700 truncate" title={d.reason}>{d.reason}</p>
                        {d.evidence_urls && d.evidence_urls.length > 0 && (
                          <span className="text-[10px] text-blue-600 font-medium">📷 {d.evidence_urls.length} photo evidence</span>
                        )}
                      </Td>
                      <Td>
                        {d.status === 'open' ? (
                          <Badge variant="warning">Open Claim</Badge>
                        ) : d.status === 'resolved' ? (
                          <Badge variant="success">Resolved</Badge>
                        ) : (
                          <Badge variant="danger">Rejected</Badge>
                        )}
                      </Td>
                      <Td className="text-xs text-slate-500">
                        {new Date(d.created_at).toLocaleDateString('en-IN')}
                      </Td>
                      <Td className="text-right">
                        <Button
                          size="sm"
                          variant={d.status === 'open' ? 'default' : 'outline'}
                          onClick={() => {
                            setSelected(d);
                            setResolutionText(d.resolution || '');
                            setActionMessage('');
                          }}
                          className="gap-1.5"
                        >
                          <Eye className="w-3.5 h-3.5" /> Investigate
                        </Button>
                      </Td>
                    </tr>
                  ))}
                </tbody>
              </Table>
            </div>
          )}
        </CardContent>
      </Card>

      {/* Dispute Investigation & Resolution Modal */}
      {selected && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl max-w-3xl w-full p-6 shadow-2xl space-y-6 my-8 max-h-[90vh] overflow-y-auto">
            {/* Header */}
            <div className="flex items-start justify-between border-b pb-4">
              <div>
                <div className="flex items-center gap-2">
                  <h3 className="text-xl font-bold text-slate-900">Dispute Investigation</h3>
                  {selected.status === 'open' ? (
                    <Badge variant="warning">Open Claim</Badge>
                  ) : selected.status === 'resolved' ? (
                    <Badge variant="success">Resolved</Badge>
                  ) : (
                    <Badge variant="danger">Rejected</Badge>
                  )}
                </div>
                <div className="text-xs text-slate-500 mt-1">
                  Dispute Ref: <span className="font-mono font-semibold">{selected.id}</span> · Filed {new Date(selected.created_at).toLocaleString('en-IN')}
                </div>
              </div>
              <button
                onClick={() => setSelected(null)}
                className="p-1 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {actionMessage && (
              <div className="p-3 bg-emerald-50 text-emerald-800 rounded-lg text-xs font-medium border border-emerald-200">
                {actionMessage}
              </div>
            )}

            {/* Device & Contract Snapshot */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 bg-slate-50 p-4 rounded-xl border border-slate-200 text-xs">
              <div>
                <div className="text-slate-500 font-medium">Device</div>
                <div className="font-semibold text-slate-900 mt-0.5">{selected.phone_brand} {selected.phone_model}</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">IMEI / Parcel</div>
                <div className="font-mono text-slate-900 mt-0.5">{selected.parcel_tag || selected.imei}</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">Contract Terms</div>
                <div className="text-slate-900 font-semibold mt-0.5">{inr(selected.monthly_rent)}/mo rent</div>
              </div>
              <div>
                <div className="text-slate-500 font-medium">Contract Ref</div>
                <div className="font-mono text-emerald-700 mt-0.5">{selected.contract_id.slice(0, 8)}...</div>
              </div>
            </div>

            {/* Complainant vs Respondent Cards */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="p-4 border rounded-xl space-y-2 text-xs bg-red-50/20 border-red-200">
                <div className="font-semibold text-red-700 text-sm flex items-center gap-1.5">
                  <User className="w-4 h-4" /> Complainant (Raised By)
                </div>
                <div>Name: <strong>{selected.raised_by_name || 'N/A'}</strong></div>
                <div>User Code: <strong className="font-mono">{selected.raised_by_user_code || ''}</strong></div>
                <div>Phone: <strong>{selected.raised_by_phone || 'N/A'}</strong></div>
                <div>Email: <strong>{selected.raised_by_email || 'N/A'}</strong></div>
              </div>

              <div className="p-4 border rounded-xl space-y-2 text-xs bg-slate-50">
                <div className="font-semibold text-slate-800 text-sm flex items-center gap-1.5">
                  <User className="w-4 h-4" /> Respondent (Against Party)
                </div>
                <div>Name: <strong>{selected.against_name || 'N/A'}</strong></div>
                <div>User Code: <strong className="font-mono">{selected.against_user_code || ''}</strong></div>
                <div>Phone: <strong>{selected.against_phone || 'N/A'}</strong></div>
                <div>Email: <strong>{selected.against_email || 'N/A'}</strong></div>
              </div>
            </div>

            {/* Claim Reason */}
            <div>
              <label className="text-xs font-semibold text-slate-500 uppercase tracking-wide block mb-1.5">
                Complainant's Stated Reason
              </label>
              <div className="p-4 bg-slate-50 border border-slate-200 rounded-xl text-sm text-slate-800 leading-relaxed">
                "{selected.reason}"
              </div>
            </div>

            {/* Photo Evidence Gallery */}
            <div>
              <label className="text-xs font-semibold text-slate-500 uppercase tracking-wide block mb-2">
                Photo Evidence Attached ({selected.evidence_urls?.length || 0})
              </label>
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                {selected.evidence_urls && selected.evidence_urls.length > 0 ? (
                  selected.evidence_urls.map((img, i) => (
                    <div key={i} className="aspect-video bg-slate-100 rounded-xl overflow-hidden border relative group">
                      <img src={resolveUrl(img) || ''} alt="Evidence" className="w-full h-full object-cover" />
                      <a
                        href={resolveUrl(img) || ''}
                        target="_blank"
                        rel="noreferrer"
                        className="absolute inset-0 bg-slate-900/60 opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center text-white text-xs font-medium gap-1"
                      >
                        <ExternalLink className="w-3.5 h-3.5" /> View Photo
                      </a>
                    </div>
                  ))
                ) : (
                  <div className="col-span-full p-4 text-xs text-slate-400 bg-slate-50 rounded-lg text-center">
                    No photo evidence attached with this complaint.
                  </div>
                )}
              </div>
            </div>

            {/* Resolution Form / Existing Resolution */}
            {selected.status === 'open' ? (
              <form onSubmit={handleResolve} className="border-t pt-5 space-y-4">
                <h4 className="font-semibold text-slate-900 text-sm">Adjudicate Dispute Resolution</h4>
                <div className="grid grid-cols-2 gap-3">
                  <label
                    onClick={() => setOutcome('resolved')}
                    className={`p-3 border rounded-xl cursor-pointer flex items-center gap-2 text-xs font-medium ${
                      outcome === 'resolved' ? 'border-emerald-600 bg-emerald-50 text-emerald-800' : 'hover:bg-slate-50'
                    }`}
                  >
                    <CheckCircle2 className="w-4 h-4 text-emerald-600" />
                    <span>Uphold Claim (Resolve &amp; Settle)</span>
                  </label>
                  <label
                    onClick={() => setOutcome('rejected')}
                    className={`p-3 border rounded-xl cursor-pointer flex items-center gap-2 text-xs font-medium ${
                      outcome === 'rejected' ? 'border-red-600 bg-red-50 text-red-800' : 'hover:bg-slate-50'
                    }`}
                  >
                    <XCircle className="w-4 h-4 text-red-600" />
                    <span>Dismiss / Reject Claim</span>
                  </label>
                </div>

                <div>
                  <label className="text-xs text-slate-600 block mb-1">
                    Official Admin Settlement Note (Escrow adjustment / penalty details):
                  </label>
                  <textarea
                    rows={3}
                    required
                    placeholder="E.g., Minor cosmetic scratch verified. Security deposit adjusted by ₹1,000 for screen buffer. Remainder released to renter."
                    value={resolutionText}
                    onChange={(e) => setResolutionText(e.target.value)}
                    className="w-full border border-slate-300 rounded-lg p-3 text-xs focus:ring-2 focus:ring-emerald-500 focus:outline-none"
                  />
                </div>

                <div className="flex justify-end gap-2">
                  <Button type="button" variant="outline" size="sm" onClick={() => setSelected(null)}>
                    Cancel
                  </Button>
                  <Button type="submit" size="sm" disabled={submitting}>
                    {submitting ? 'Submitting...' : 'Submit Resolution'}
                  </Button>
                </div>
              </form>
            ) : (
              <div className="border-t pt-4">
                <div className="text-xs font-semibold text-slate-500 uppercase tracking-wide mb-1">
                  Official Admin Resolution
                </div>
                <div className="p-3 bg-emerald-50 border border-emerald-200 rounded-xl text-xs text-emerald-900">
                  {selected.resolution || 'Resolved according to platform standard operating procedure.'}
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
