import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  Check, ChevronDown, ChevronUp, Copy, ExternalLink, FileCode2,
  FileSignature, FileText, Layers, Plus, RefreshCw, RotateCcw,
  Save, Scale, Shield, Smartphone, Sparkles, Trash2,
} from 'lucide-react';
import { api, API_BASE } from '@/lib/api';
import { usePoll } from '@/lib/polling';
import { emitLocalSync, onSyncEvent, SYNC_EVENTS } from '@/lib/realtime';
import { Badge, Input } from '@/components/ui/basic';
import { Button } from '@/components/ui/Button';
import { Card, CardContent } from '@/components/ui/Card';
import { EmptyState, PageHeader, Skeleton } from '@/components/ui/Page';
import { useToast } from '@/components/ui/Toast';
import { cn } from '@/lib/utils';

type LegalSlug = 'privacy' | 'terms' | 'rental-contracts';

interface LegalPageRecord {
  id: number | string;
  slug: LegalSlug;
  title: string;
  subtitle: string;
  content: string;
  cta_text: string;
  cta_link: string;
  is_published: boolean;
  updated_at?: string;
}

interface LegalPageDraft {
  title: string;
  subtitle: string;
  content: string;
  cta_text: string;
  is_published: boolean;
}

interface ClauseSection {
  id: string;
  heading: string;
  body: string;
}

interface ParsedLegalMarkdown {
  docHeading: string;
  introText: string;
  sections: ClauseSection[];
}

const DOC_META: Record<LegalSlug, {
  label: string;
  shortLabel: string;
  badge: string;
  helper: string;
  androidRoute: string;
  icon: typeof Shield;
  accent: string;
  activeBg: string;
}> = {
  privacy: {
    label: 'Privacy Policy',
    shortLabel: 'Privacy',
    badge: 'Data & KYC',
    helper: 'Controls data collection, KYC verification storage, and lender privacy disclosures shown in the Android app & web.',
    androidRoute: 'Android: Settings / Onboarding -> Privacy Policy',
    icon: Shield,
    accent: 'text-emerald-600',
    activeBg: 'border-emerald-500 bg-emerald-50/70 ring-2 ring-emerald-500/20',
  },
  terms: {
    label: 'Terms & Conditions',
    shortLabel: 'Terms',
    badge: 'Lock-in & Payout Rules',
    helper: 'Defines minimum 5-month lock-in rules, QC approval, monthly rent payout cycle, and termination terms.',
    androidRoute: 'Android: Settings / Submission -> Terms of Service',
    icon: Scale,
    accent: 'text-blue-600',
    activeBg: 'border-blue-500 bg-blue-50/70 ring-2 ring-blue-500/20',
  },
  'rental-contracts': {
    label: '5-Month Agreement Contract',
    shortLabel: '5-Month Contract',
    badge: 'Lender Agreement',
    helper: 'Exact 5-month phone lending contract agreed to before device pickup. Supports dynamic {name}, {unique_id}, and {upi} placeholders for every user.',
    androidRoute: 'Android: Lend Your Phone -> Agreement Preview & Sign',
    icon: FileSignature,
    accent: 'text-violet-600',
    activeBg: 'border-violet-500 bg-violet-50/70 ring-2 ring-violet-500/20',
  },
};

const ORDERED_SLUGS: LegalSlug[] = ['privacy', 'terms', 'rental-contracts'];

function toDraft(page: LegalPageRecord): LegalPageDraft {
  return {
    title: page.title || '',
    subtitle: page.subtitle || '',
    content: page.content || '',
    cta_text: page.cta_text || '',
    is_published: page.is_published !== false,
  };
}

function isDraftEqual(a?: LegalPageDraft | null, b?: LegalPageDraft | null): boolean {
  if (!a || !b) return false;
  return (
    a.title === b.title &&
    a.subtitle === b.subtitle &&
    a.content === b.content &&
    a.cta_text === b.cta_text &&
    a.is_published === b.is_published
  );
}

/**
 * Parses legal markdown into an optional H1 docHeading, intro paragraph, and
 * structured `###` (or `##`) sections matching Android `legalSectionsFromMarkdown`.
 */
function parseLegalMarkdown(markdown: string, fallbackTitle: string): ParsedLegalMarkdown {
  const lines = String(markdown || '').replace(/\r\n/g, '\n').split('\n');
  let docHeading = fallbackTitle;
  const introLines: string[] = [];
  const sections: ClauseSection[] = [];
  let currentHeading: string | null = null;
  let currentLines: string[] = [];
  let seenDocHeading = false;

  const flushSection = () => {
    if (currentHeading !== null) {
      sections.push({
        id: `sec-${sections.length + 1}`,
        heading: currentHeading,
        body: currentLines.join('\n').trim(),
      });
    }
  };

  for (const rawLine of lines) {
    const line = rawLine;
    const trimmed = line.trim();
    if (!seenDocHeading && currentHeading === null && trimmed.startsWith('# ') && !trimmed.startsWith('##')) {
      docHeading = trimmed.slice(2).trim() || fallbackTitle;
      seenDocHeading = true;
      continue;
    }
    if (trimmed.startsWith('### ') || trimmed.startsWith('## ')) {
      flushSection();
      currentHeading = trimmed.replace(/^#{2,3}\s+/, '').trim();
      currentLines = [];
      continue;
    }
    if (currentHeading !== null) {
      currentLines.push(line);
    } else {
      introLines.push(line);
    }
  }
  flushSection();

  return {
    docHeading,
    introText: introLines.join('\n').trim(),
    sections,
  };
}

function serializeLegalMarkdown(parsed: ParsedLegalMarkdown): string {
  const chunks: string[] = [];
  if (parsed.docHeading.trim()) {
    chunks.push(`# ${parsed.docHeading.trim()}`);
  }
  if (parsed.introText.trim()) {
    chunks.push(parsed.introText.trim());
  }
  for (const sec of parsed.sections) {
    const head = sec.heading.trim() || 'Untitled Clause';
    const body = sec.body.trim();
    chunks.push(body ? `### ${head}\n${body}` : `### ${head}`);
  }
  return chunks.join('\n\n').trim() + '\n';
}

function formatUpdatedAt(value?: string): string {
  if (!value) return 'Never edited';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return 'Recently updated';
  return d.toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

function renderInlineTokensHighlight(text: string, sampleName: string, sampleUniqueId: string, sampleUpi: string): React.ReactNode {
  const tokenRegex = /(\{name\}|\{user_name\}|\{unique_id\}|\{user_code\}|\{upi\})/gi;
  const parts = text.split(tokenRegex);
  if (parts.length === 1) return text;
  return parts.map((part, idx) => {
    const low = part.toLowerCase();
    if (low === '{upi}') {
      return (
        <span key={idx} className="inline-flex items-center rounded bg-violet-100 px-1.5 py-0.5 font-mono text-[11px] font-semibold text-violet-800">
          {sampleUpi.trim() || 'user@upi'}
        </span>
      );
    }
    if (low === '{name}' || low === '{user_name}') {
      return (
        <span key={idx} className="inline-flex items-center rounded bg-emerald-100 px-1.5 py-0.5 text-[11px] font-bold text-emerald-800">
          {sampleName.trim() || 'Rahul Sharma'}
        </span>
      );
    }
    if (low === '{unique_id}' || low === '{user_code}') {
      return (
        <span key={idx} className="inline-flex items-center rounded bg-blue-100 px-1.5 py-0.5 font-mono text-[11px] font-bold text-blue-800">
          {sampleUniqueId.trim() || 'PR-USR-11111111'}
        </span>
      );
    }
    return <span key={idx}>{part}</span>;
  });
}

export function LegalPoliciesPage() {
  const toast = useToast();
  const [pagesBySlug, setPagesBySlug] = useState<Partial<Record<LegalSlug, LegalPageRecord>>>({});
  const [drafts, setDrafts] = useState<Partial<Record<LegalSlug, LegalPageDraft>>>({});
  const [activeSlug, setActiveSlug] = useState<LegalSlug>('privacy');
  const [editorMode, setEditorMode] = useState<'clauses' | 'markdown'>('clauses');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [resetting, setResetting] = useState(false);
  const [confirmReset, setConfirmReset] = useState(false);
  const [copiedUrl, setCopiedUrl] = useState(false);
  const [sampleName, setSampleName] = useState('Rahul Sharma');
  const [sampleUniqueId, setSampleUniqueId] = useState('PR-USR-11111111');
  const [sampleUpi, setSampleUpi] = useState('rahul.sharma@okaxis');
  const lastFocusedBodyRef = useRef<{ index: number | null }>({ index: null });

  const loadPages = useCallback(async (quiet = false) => {
    if (!quiet) setLoading(true);
    try {
      const { data } = await api.get<{ pages: LegalPageRecord[] }>('/api/v1/admin/legal-pages');
      const incoming = Array.isArray(data?.pages) ? data.pages : [];
      const nextMap: Partial<Record<LegalSlug, LegalPageRecord>> = {};
      for (const p of incoming) {
        if (ORDERED_SLUGS.includes(p.slug)) {
          nextMap[p.slug] = p;
        }
      }

      setPagesBySlug((prevPages) => {
        setDrafts((prevDrafts) => {
          const updatedDrafts: Partial<Record<LegalSlug, LegalPageDraft>> = { ...prevDrafts };
          for (const slug of ORDERED_SLUGS) {
            const fresh = nextMap[slug];
            if (!fresh) continue;
            const prevServer = prevPages[slug];
            const prevDraft = prevDrafts[slug];
            const wasDirty = prevServer && prevDraft && !isDraftEqual(toDraft(prevServer), prevDraft);
            if (!prevDraft || !wasDirty) {
              updatedDrafts[slug] = toDraft(fresh);
            }
          }
          return updatedDrafts;
        });
        return nextMap;
      });
    } catch (err: any) {
      if (!quiet) {
        toast.error('Failed to load policies', err?.response?.data?.message || 'Unable to fetch legal documents.');
      }
    } finally {
      if (!quiet) setLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    loadPages(false);
  }, [loadPages]);

  usePoll(() => loadPages(true), [loadPages], { interval: 45000, immediate: false });

  useEffect(() => {
    const off = onSyncEvent(SYNC_EVENTS.pagesUpdated, () => {
      loadPages(true);
    });
    return off;
  }, [loadPages]);

  useEffect(() => {
    setConfirmReset(false);
    setCopiedUrl(false);
    lastFocusedBodyRef.current.index = null;
  }, [activeSlug]);

  const activeServerPage = pagesBySlug[activeSlug];
  const activeDraft = drafts[activeSlug];

  const isSlugDirty = useCallback(
    (slug: LegalSlug) => {
      const serverPage = pagesBySlug[slug];
      const draft = drafts[slug];
      if (!serverPage || !draft) return false;
      return !isDraftEqual(toDraft(serverPage), draft);
    },
    [pagesBySlug, drafts]
  );

  const activeDirty = isSlugDirty(activeSlug);

  const parsedContent = useMemo(
    () => parseLegalMarkdown(activeDraft?.content || '', activeDraft?.title || DOC_META[activeSlug].label),
    [activeDraft?.content, activeDraft?.title, activeSlug]
  );

  const updateActiveDraft = useCallback(
    (patch: Partial<LegalPageDraft>) => {
      setDrafts((prev) => {
        const current = prev[activeSlug] || (activeServerPage ? toDraft(activeServerPage) : {
          title: DOC_META[activeSlug].label,
          subtitle: '',
          content: '',
          cta_text: '',
          is_published: true,
        });
        return {
          ...prev,
          [activeSlug]: { ...current, ...patch },
        };
      });
    },
    [activeSlug, activeServerPage]
  );

  const applyParsedUpdate = useCallback(
    (updater: (current: ParsedLegalMarkdown) => ParsedLegalMarkdown) => {
      const next = updater(parsedContent);
      updateActiveDraft({ content: serializeLegalMarkdown(next) });
    },
    [parsedContent, updateActiveDraft]
  );

  const handleUpdateSection = (index: number, patch: Partial<ClauseSection>) => {
    applyParsedUpdate((cur) => ({
      ...cur,
      sections: cur.sections.map((sec, idx) => (idx === index ? { ...sec, ...patch } : sec)),
    }));
  };

  const handleMoveSection = (index: number, direction: -1 | 1) => {
    const target = index + direction;
    if (target < 0 || target >= parsedContent.sections.length) return;
    applyParsedUpdate((cur) => {
      const next = [...cur.sections];
      const [moved] = next.splice(index, 1);
      next.splice(target, 0, moved);
      return { ...cur, sections: next };
    });
  };

  const handleDeleteSection = (index: number) => {
    applyParsedUpdate((cur) => ({
      ...cur,
      sections: cur.sections.filter((_, idx) => idx !== index),
    }));
  };

  const handleAddSection = () => {
    applyParsedUpdate((cur) => ({
      ...cur,
      sections: [
        ...cur.sections,
        {
          id: `sec-${Date.now()}`,
          heading: `${cur.sections.length + 1}. New Clause Heading`,
          body: 'Write clear terms or bullet points (- Item 1) here.',
        },
      ],
    }));
  };

  const handleInsertToken = (token: '{name}' | '{unique_id}' | '{upi}') => {
    const targetIndex = lastFocusedBodyRef.current.index;
    if (editorMode === 'clauses' && targetIndex !== null && parsedContent.sections[targetIndex]) {
      const sec = parsedContent.sections[targetIndex];
      const sep = sec.body && !sec.body.endsWith(' ') && !sec.body.endsWith('\n') ? ' ' : '';
      handleUpdateSection(targetIndex, { body: `${sec.body}${sep}${token}` });
      toast.success(`Inserted ${token}`, `Added ${token} into "${sec.heading}"`);
      return;
    }
    navigator.clipboard?.writeText(token).catch(() => {});
    toast.info(`Copied ${token}`, `Paste ${token} inside any clause — Android & Admin Legal Proof auto-fill each user's real details.`);
  };

  const handleDiscard = () => {
    if (!activeServerPage) return;
    setDrafts((prev) => ({ ...prev, [activeSlug]: toDraft(activeServerPage) }));
    toast.info('Changes discarded', `Restored last saved ${DOC_META[activeSlug].label}.`);
  };

  const handleSave = async () => {
    if (!activeDraft) return;
    if (!activeDraft.title.trim()) {
      toast.error('Title required', 'Please enter a document title before saving.');
      return;
    }
    if (!activeDraft.content.trim()) {
      toast.error('Content required', 'Please add at least one clause or markdown body before saving.');
      return;
    }
    setSaving(true);
    try {
      const { data } = await api.put<LegalPageRecord>(`/api/v1/admin/legal-pages/${activeSlug}`, {
        title: activeDraft.title.trim(),
        subtitle: activeDraft.subtitle.trim(),
        content: activeDraft.content,
        cta_text: activeDraft.cta_text.trim(),
        is_published: activeDraft.is_published,
      });
      setPagesBySlug((prev) => ({ ...prev, [activeSlug]: data }));
      setDrafts((prev) => ({ ...prev, [activeSlug]: toDraft(data) }));
      emitLocalSync(SYNC_EVENTS.pagesUpdated, { slug: activeSlug });
      toast.success(
        `${DOC_META[activeSlug].label} published`,
        'Live in the Android app & hosted legal web page immediately.'
      );
    } catch (err: any) {
      toast.error('Failed to save policy', err?.response?.data?.message || 'Could not update policy document.');
    } finally {
      setSaving(false);
    }
  };

  const handleResetToDefault = async () => {
    setResetting(true);
    try {
      const { data } = await api.post<{ success: boolean; page: LegalPageRecord }>(
        `/api/v1/admin/legal-pages/${activeSlug}/reset`
      );
      const resetPage = data?.page;
      if (resetPage) {
        setPagesBySlug((prev) => ({ ...prev, [activeSlug]: resetPage }));
        setDrafts((prev) => ({ ...prev, [activeSlug]: toDraft(resetPage) }));
      }
      setConfirmReset(false);
      emitLocalSync(SYNC_EVENTS.pagesUpdated, { slug: activeSlug });
      toast.success('Restored default template', `${DOC_META[activeSlug].label} reset to factory Phone-In copy.`);
    } catch (err: any) {
      toast.error('Reset failed', err?.response?.data?.message || 'Could not restore default copy.');
    } finally {
      setResetting(false);
    }
  };

  const hostedUrl = `${API_BASE}/${activeSlug}`;

  const handleCopyHostedUrl = async () => {
    try {
      await navigator.clipboard.writeText(hostedUrl);
      setCopiedUrl(true);
      toast.success('Copied public URL', hostedUrl);
      window.setTimeout(() => setCopiedUrl(false), 2000);
    } catch {
      toast.info('Hosted URL', hostedUrl);
    }
  };

  const meta = DOC_META[activeSlug];

  return (
    <div className="space-y-6">
      <PageHeader
        title="App Policies & 5-Month Agreement"
        description="Edit your app's Privacy Policy, Terms & Conditions, and 5-Month Phone Lending Contract. Changes go live immediately across Android and web."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={() => loadPages(false)} disabled={loading || saving}>
              <RefreshCw className={cn('h-3.5 w-3.5', loading && 'animate-spin')} />
              Refresh
            </Button>
            <Button variant="outline" size="sm" onClick={handleCopyHostedUrl}>
              {copiedUrl ? <Check className="h-3.5 w-3.5 text-emerald-600" /> : <Copy className="h-3.5 w-3.5" />}
              {copiedUrl ? 'Copied URL' : 'Copy Public Link'}
            </Button>
            <a
              href={hostedUrl}
              target="_blank"
              rel="noreferrer"
              className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 text-xs font-semibold text-slate-700 shadow-sm transition hover:border-slate-400 hover:bg-slate-50"
            >
              <ExternalLink className="h-3.5 w-3.5" />
              Open Web Page
            </a>
          </>
        }
      />

      {/* Document selector tabs */}
      <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
        {ORDERED_SLUGS.map((slug) => {
          const itemMeta = DOC_META[slug];
          const Icon = itemMeta.icon;
          const record = pagesBySlug[slug];
          const isActive = activeSlug === slug;
          const dirty = isSlugDirty(slug);
          const sectionCount = parseLegalMarkdown(
            drafts[slug]?.content || record?.content || '',
            itemMeta.label
          ).sections.length;

          return (
            <button
              key={slug}
              type="button"
              onClick={() => setActiveSlug(slug)}
              className={cn(
                'flex flex-col justify-between rounded-2xl border bg-white p-4 text-left shadow-sm transition-all',
                isActive ? itemMeta.activeBg : 'border-slate-200 hover:border-slate-300 hover:bg-slate-50/70'
              )}
            >
              <div className="flex items-start justify-between gap-3">
                <div className="flex items-center gap-2.5">
                  <div className={cn('flex h-10 w-10 items-center justify-center rounded-xl bg-white shadow-sm ring-1 ring-slate-200/80', itemMeta.accent)}>
                    <Icon className="h-5 w-5" />
                  </div>
                  <div>
                    <p className="text-sm font-bold text-slate-900">{itemMeta.label}</p>
                    <p className="text-[11px] font-medium text-slate-500">{itemMeta.badge}</p>
                  </div>
                </div>
                <div className="flex items-center gap-1.5">
                  {dirty && <Badge variant="warning">Unsaved</Badge>}
                  <Badge variant={drafts[slug]?.is_published !== false ? 'success' : 'outline'}>
                    {drafts[slug]?.is_published !== false ? 'Live' : 'Draft'}
                  </Badge>
                </div>
              </div>
              <div className="mt-3 flex items-center justify-between text-[11px] text-slate-500">
                <span>{sectionCount} {sectionCount === 1 ? 'clause' : 'clauses'}</span>
                <span className="truncate font-mono">/{slug}</span>
              </div>
            </button>
          );
        })}
      </div>

      {loading && !activeDraft ? (
        <div className="grid grid-cols-1 gap-6 xl:grid-cols-12">
          <div className="space-y-4 xl:col-span-7">
            <Skeleton className="h-40 w-full rounded-2xl" />
            <Skeleton className="h-80 w-full rounded-2xl" />
          </div>
          <div className="xl:col-span-5">
            <Skeleton className="h-[520px] w-full rounded-2xl" />
          </div>
        </div>
      ) : !activeDraft ? (
        <EmptyState
          icon={FileText}
          title="Policy document not loaded"
          message="Click Refresh to fetch legal policy records from the server."
          action={<Button onClick={() => loadPages(false)}>Reload Policies</Button>}
        />
      ) : (
        <div className="grid grid-cols-1 gap-6 xl:grid-cols-12">
          {/* Left column: Metadata & Clause/Markdown Editor */}
          <div className="space-y-4 xl:col-span-7">
            <Card>
              <CardContent className="p-5 space-y-4">
                <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 pb-4">
                  <div>
                    <div className="flex items-center gap-2">
                      <h2 className="text-base font-bold text-slate-900">{meta.label}</h2>
                      <Badge variant={activeDirty ? 'warning' : 'success'}>
                        {activeDirty ? 'Unsaved Edits' : 'Synced'}
                      </Badge>
                    </div>
                    <p className="mt-1 text-xs text-slate-500">{meta.helper}</p>
                    <p className="mt-1 text-[11px] font-medium text-slate-400">
                      Last saved: {formatUpdatedAt(activeServerPage?.updated_at)}
                    </p>
                  </div>

                  <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-semibold text-slate-700">
                    <input
                      type="checkbox"
                      checked={activeDraft.is_published}
                      onChange={(e) => updateActiveDraft({ is_published: e.target.checked })}
                      className="h-4 w-4 rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
                    />
                    Published in App & Web
                  </label>
                </div>

                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">Document Title</label>
                    <Input
                      value={activeDraft.title}
                      onChange={(e) => updateActiveDraft({ title: e.target.value })}
                      placeholder="e.g. Privacy Policy"
                    />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">Subtitle / Effective Date</label>
                    <Input
                      value={activeDraft.subtitle}
                      onChange={(e) => updateActiveDraft({ subtitle: e.target.value })}
                      placeholder="e.g. Updated November 2026"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">Main Document Heading (# H1)</label>
                    <Input
                      value={parsedContent.docHeading}
                      onChange={(e) => applyParsedUpdate((cur) => ({ ...cur, docHeading: e.target.value }))}
                      placeholder="Shown at top of hosted web page"
                    />
                  </div>
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-slate-600">Web Page Button Label</label>
                    <Input
                      value={activeDraft.cta_text}
                      onChange={(e) => updateActiveDraft({ cta_text: e.target.value })}
                      placeholder="e.g. Back to Platform"
                    />
                  </div>
                </div>

                {/* Mode switcher + dynamic variable bar */}
                <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                  <div className="inline-flex rounded-xl bg-slate-100 p-1">
                    <button
                      type="button"
                      onClick={() => setEditorMode('clauses')}
                      className={cn(
                        'inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition',
                        editorMode === 'clauses' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600 hover:text-slate-900'
                      )}
                    >
                      <Layers className="h-3.5 w-3.5" />
                      Structured Clauses ({parsedContent.sections.length})
                    </button>
                    <button
                      type="button"
                      onClick={() => setEditorMode('markdown')}
                      className={cn(
                        'inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition',
                        editorMode === 'markdown' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600 hover:text-slate-900'
                      )}
                    >
                      <FileCode2 className="h-3.5 w-3.5" />
                      Markdown Source
                    </button>
                  </div>

                  {activeSlug === 'rental-contracts' && (
                    <div className="flex flex-wrap items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => handleInsertToken('{name}')}
                        className="inline-flex items-center gap-1 rounded-lg border border-emerald-200 bg-emerald-50 px-2.5 py-1.5 text-xs font-semibold text-emerald-700 transition hover:bg-emerald-100"
                      >
                        <Sparkles className="h-3 w-3" />
                        + {'{name}'}
                      </button>
                      <button
                        type="button"
                        onClick={() => handleInsertToken('{unique_id}')}
                        className="inline-flex items-center gap-1 rounded-lg border border-blue-200 bg-blue-50 px-2.5 py-1.5 text-xs font-semibold text-blue-700 transition hover:bg-blue-100"
                      >
                        + {'{unique_id}'}
                      </button>
                      <button
                        type="button"
                        onClick={() => handleInsertToken('{upi}')}
                        className="inline-flex items-center gap-1 rounded-lg border border-violet-200 bg-violet-50 px-2.5 py-1.5 text-xs font-semibold text-violet-700 transition hover:bg-violet-100"
                      >
                        + {'{upi}'}
                      </button>
                    </div>
                  )}
                </div>
              </CardContent>
            </Card>

            {editorMode === 'clauses' ? (
              <div className="space-y-3">
                {parsedContent.sections.length === 0 ? (
                  <Card>
                    <CardContent className="p-6 text-center">
                      <p className="text-sm font-semibold text-slate-800">No structured clauses found</p>
                      <p className="mt-1 text-xs text-slate-500">
                        Add a clause card below or switch to Markdown Source to edit freeform text.
                      </p>
                      <Button size="sm" className="mt-3" onClick={handleAddSection}>
                        <Plus className="h-3.5 w-3.5" />
                        Add First Clause
                      </Button>
                    </CardContent>
                  </Card>
                ) : (
                  parsedContent.sections.map((sec, idx) => (
                    <Card key={sec.id} className="overflow-hidden border-slate-200/90">
                      <div className="flex items-center justify-between gap-2 border-b border-slate-100 bg-slate-50/70 px-4 py-2.5">
                        <div className="flex items-center gap-2 min-w-0 flex-1">
                          <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-md bg-slate-900 text-[11px] font-bold text-white">
                            {String(idx + 1).padStart(2, '0')}
                          </span>
                          <Input
                            value={sec.heading}
                            onChange={(e) => handleUpdateSection(idx, { heading: e.target.value })}
                            placeholder="Clause heading..."
                            className="h-8 bg-white text-xs font-semibold"
                          />
                        </div>
                        <div className="flex items-center gap-1 shrink-0">
                          <button
                            type="button"
                            onClick={() => handleMoveSection(idx, -1)}
                            disabled={idx === 0}
                            title="Move clause up"
                            className="flex h-7 w-7 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 hover:bg-slate-100 disabled:opacity-35"
                          >
                            <ChevronUp className="h-3.5 w-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => handleMoveSection(idx, 1)}
                            disabled={idx === parsedContent.sections.length - 1}
                            title="Move clause down"
                            className="flex h-7 w-7 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 hover:bg-slate-100 disabled:opacity-35"
                          >
                            <ChevronDown className="h-3.5 w-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => handleDeleteSection(idx)}
                            title="Delete clause"
                            className="flex h-7 w-7 items-center justify-center rounded-lg border border-rose-200 bg-rose-50 text-rose-600 hover:bg-rose-100"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      </div>
                      <CardContent className="p-4">
                        <textarea
                          rows={4}
                          value={sec.body}
                          onFocus={() => { lastFocusedBodyRef.current.index = idx; }}
                          onChange={(e) => handleUpdateSection(idx, { body: e.target.value })}
                          placeholder={'Write clause paragraphs here.\nUse "- " at the start of a line for bullet points.'}
                          className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2.5 text-sm leading-relaxed text-slate-700 shadow-sm outline-none transition placeholder:text-slate-400 focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
                        />
                      </CardContent>
                    </Card>
                  ))
                )}

                <div className="flex items-center justify-between gap-3 pt-1">
                  <Button variant="outline" size="sm" onClick={handleAddSection}>
                    <Plus className="h-4 w-4" />
                    Add New Clause
                  </Button>
                  <p className="text-[11px] text-slate-400">
                    Tip: Start lines with <code className="rounded bg-slate-100 px-1 py-0.5">- </code> for bullet points in the app.
                  </p>
                </div>
              </div>
            ) : (
              <Card>
                <CardContent className="p-4 space-y-3">
                  <div className="flex items-center justify-between text-xs text-slate-500">
                    <span>Markdown (`# Title`, `### Clause Heading`, `- Bullet`)</span>
                    <span className="font-mono">{activeDraft.content.length} chars</span>
                  </div>
                  <textarea
                    rows={18}
                    value={activeDraft.content}
                    onChange={(e) => updateActiveDraft({ content: e.target.value })}
                    className="w-full rounded-xl border border-slate-300 bg-slate-950 p-4 font-mono text-xs leading-relaxed text-slate-100 outline-none focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/30"
                  />
                </CardContent>
              </Card>
            )}

            {/* Save / Reset Footer Bar */}
            <Card className="border-slate-200/90 bg-slate-50/70">
              <CardContent className="flex flex-wrap items-center justify-between gap-3 p-4">
                <div className="flex flex-wrap items-center gap-2">
                  {!confirmReset ? (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => setConfirmReset(true)}
                      disabled={saving || resetting}
                    >
                      <RotateCcw className="h-3.5 w-3.5" />
                      Reset to Default
                    </Button>
                  ) : (
                    <div className="flex items-center gap-2 rounded-lg border border-amber-300 bg-amber-50 px-2.5 py-1">
                      <span className="text-xs font-semibold text-amber-900">Restore factory copy?</span>
                      <Button
                        variant="destructive"
                        size="sm"
                        onClick={handleResetToDefault}
                        disabled={resetting}
                      >
                        {resetting ? 'Resetting...' : 'Confirm Reset'}
                      </Button>
                      <Button variant="ghost" size="sm" onClick={() => setConfirmReset(false)} disabled={resetting}>
                        Cancel
                      </Button>
                    </div>
                  )}

                  {activeDirty && (
                    <Button variant="ghost" size="sm" onClick={handleDiscard} disabled={saving || resetting}>
                      Discard Changes
                    </Button>
                  )}
                </div>

                <Button onClick={handleSave} disabled={saving || resetting}>
                  <Save className="h-4 w-4" />
                  {saving ? 'Publishing...' : 'Save & Publish Live'}
                </Button>
              </CardContent>
            </Card>
          </div>

          {/* Right column: Live Android App & Web Preview */}
          <div className="xl:col-span-5">
            <div className="sticky top-6 space-y-4">
              <Card className="overflow-hidden border-slate-200/90">
                <div className="flex items-center justify-between border-b border-slate-100 bg-slate-900 px-4 py-3 text-white">
                  <div className="flex items-center gap-2">
                    <Smartphone className="h-4 w-4 text-emerald-400" />
                    <div>
                      <p className="text-xs font-bold">Live Android App Preview</p>
                      <p className="text-[10px] text-slate-400">{meta.androidRoute}</p>
                    </div>
                  </div>
                  <Badge variant={activeDraft.is_published ? 'success' : 'warning'}>
                    {activeDraft.is_published ? 'App Synced' : 'Unpublished Draft'}
                  </Badge>
                </div>

                <CardContent className="p-4 space-y-4 bg-slate-50/50">
                  {activeSlug === 'rental-contracts' && (
                    <div className="grid grid-cols-1 gap-2 rounded-xl border border-violet-200 bg-violet-50/70 p-2.5 sm:grid-cols-3">
                      <div>
                        <span className="mb-1 block text-[10px] font-bold uppercase text-violet-800">Preview {'{name}'}</span>
                        <Input
                          value={sampleName}
                          onChange={(e) => setSampleName(e.target.value)}
                          className="h-7 bg-white text-xs"
                          placeholder="Rahul Sharma"
                        />
                      </div>
                      <div>
                        <span className="mb-1 block text-[10px] font-bold uppercase text-violet-800">Preview {'{unique_id}'}</span>
                        <Input
                          value={sampleUniqueId}
                          onChange={(e) => setSampleUniqueId(e.target.value)}
                          className="h-7 bg-white font-mono text-xs"
                          placeholder="PR-USR-11111111"
                        />
                      </div>
                      <div>
                        <span className="mb-1 block text-[10px] font-bold uppercase text-violet-800">Preview {'{upi}'}</span>
                        <Input
                          value={sampleUpi}
                          onChange={(e) => setSampleUpi(e.target.value)}
                          className="h-7 bg-white font-mono text-xs"
                          placeholder="user@okaxis"
                        />
                      </div>
                    </div>
                  )}

                  <div className="max-h-[560px] overflow-y-auto rounded-2xl border border-slate-200 bg-white p-4 shadow-inner space-y-4">
                    <div className="border-b border-slate-100 pb-3">
                      <h3 className="text-base font-bold text-slate-900">
                        {activeDraft.title || parsedContent.docHeading || meta.label}
                      </h3>
                      {activeDraft.subtitle && (
                        <p className="mt-0.5 text-xs font-medium text-slate-500">{activeDraft.subtitle}</p>
                      )}
                    </div>

                    {parsedContent.introText && (
                      <p className="text-xs leading-relaxed text-slate-600">
                        {renderInlineTokensHighlight(parsedContent.introText, sampleName, sampleUniqueId, sampleUpi)}
                      </p>
                    )}

                    {parsedContent.sections.length === 0 ? (
                      <p className="text-xs italic text-slate-400">
                        No `###` clause headings yet. Sections added on the left appear here exactly as users read them on mobile.
                      </p>
                    ) : (
                      <div className="space-y-3">
                        {parsedContent.sections.map((sec, idx) => {
                          const lines = sec.body.split('\n').map((l) => l.trim()).filter(Boolean);
                          return (
                            <div key={sec.id || idx} className="rounded-xl border border-slate-200/80 bg-slate-50/70 p-3">
                              <p className="text-xs font-bold text-slate-900">{sec.heading}</p>
                              <div className="mt-1.5 space-y-1 text-xs leading-relaxed text-slate-600">
                                {lines.map((line, lineIdx) => {
                                  const isBullet = line.startsWith('- ') || line.startsWith('* ');
                                  const cleanLine = isBullet ? line.slice(2).trim() : line;
                                  return isBullet ? (
                                    <div key={lineIdx} className="flex items-start gap-1.5 pl-1">
                                      <span className="mt-1.5 h-1 w-1 shrink-0 rounded-full bg-emerald-600" />
                                      <span>{renderInlineTokensHighlight(cleanLine, sampleName, sampleUniqueId, sampleUpi)}</span>
                                    </div>
                                  ) : (
                                    <p key={lineIdx}>{renderInlineTokensHighlight(cleanLine, sampleName, sampleUniqueId, sampleUpi)}</p>
                                  );
                                })}
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    )}
                  </div>

                  <div className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-[11px] text-slate-500 flex items-center justify-between gap-2">
                    <span className="truncate font-mono">{hostedUrl}</span>
                    <span className="shrink-0 font-semibold text-emerald-700">GET /api/v1/pages/{activeSlug}</span>
                  </div>
                </CardContent>
              </Card>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
