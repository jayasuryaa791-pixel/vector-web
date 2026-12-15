import { useMemo, useState } from 'react';
import { api } from '../api/client';
import type { Opportunity } from '../api/types';
import { useProfile, useStudent } from '../profile';
import { useAsync } from '../lib/useAsync';
import { ErrorState, InlineError, Loading } from '../components/States';
import { Chip, Note, PageHead } from '../components/ui';
import { formatDate } from '../lib/domain';
import { useToast } from '../components/Shell';

export function OpportunitiesPage() {
  const p = useStudent();
  const { setProfile } = useProfile();
  const toast = useToast();
  const [showDemo, setShowDemo] = useState(false);
  const data = useAsync(() => api.opportunities(p.id, showDemo), [p.id, showDemo]);
  const [kinds, setKinds] = useState<Set<string>>(new Set());
  const [onlyNow, setOnlyNow] = useState(false);
  const [onlyMine, setOnlyMine] = useState(false);
  const [onlySaved, setOnlySaved] = useState(false);
  const [q, setQ] = useState('');
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [saveError, setSaveError] = useState<unknown>(null);

  const all = useMemo(() => data.data ? [...data.data.verified, ...data.data.listings] : [], [data.data]);
  const allKinds = useMemo(() => [...new Set(all.map(o => o.kind))].sort(), [all]);
  const rows = all.filter(o =>
    (kinds.size === 0 || kinds.has(o.kind))
    && (!onlyNow || o.forYou?.eligible)
    && (!onlySaved || o.forYou?.saved)
    && (!onlyMine || o.general || (o.role && p.trackedRoles.includes(o.role.id)))
    && (!q || `${o.title} ${o.organisation} ${o.skills.join(' ')} ${o.detail}`.toLowerCase().includes(q.toLowerCase())));

  if (data.loading && !data.data) return <Loading label="Loading opportunities" />;
  if (data.error) return <ErrorState error={data.error} onRetry={data.reload} />;
  const d = data.data!;
  const selected = rows.find(o => o.id === selectedId) ?? rows[0] ?? null;

  async function toggleSave(o: Opportunity) {
    setSaveError(null);
    try {
      const r = await api.setSaved(p.id, o.id, !o.forYou?.saved);
      data.reload();
      setProfile(await api.profile(p.id));
      toast(r.saved ? `Saved “${o.title}”` : `Removed “${o.title}” from saved`);
    } catch (e) { setSaveError(e); }
  }
  const toggleKind = (k: string) => setKinds(s => { const n = new Set(s); if (n.has(k)) n.delete(k); else n.add(k); return n; });

  return (
    <>
      <PageHead title="Opportunities" lead="Programmes and contests checked against their official pages. Job listings appear only when a curator imports real, dated data: Vector has no live job feed."
        actions={<input aria-label="Search opportunities" placeholder="Search title, organisation, skill…" value={q} onChange={e => setQ(e.target.value)}
          style={{ font: 'inherit', fontSize: 13.5, padding: '7px 11px', border: '1px solid var(--border-strong)', borderRadius: 6, background: 'var(--surface)', minWidth: 280 }} />} />
      <div className="opp">
        <aside className="filters" aria-label="Filters">
          <h3 style={{ marginTop: 0 }}>Source</h3>
          <label><input type="checkbox" checked readOnly disabled /> Verified programmes ({d.verified.length})</label>
          {!d.listingsAreDemo && <label><input type="checkbox" checked readOnly disabled /> Imported listings ({d.listings.length})</label>}
          {d.listingsAreDemo && <label><input type="checkbox" checked={showDemo} onChange={e => setShowDemo(e.target.checked)} /> Demo listings (fictional)</label>}
          <h3>Kind</h3>
          {allKinds.map(k => <label key={k}><input type="checkbox" checked={kinds.has(k)} onChange={() => toggleKind(k)} /> {k}</label>)}
          <h3>For me</h3>
          <label><input type="checkbox" checked={onlyNow} onChange={e => setOnlyNow(e.target.checked)} /> Relevant at my semester</label>
          <label><input type="checkbox" checked={onlyMine} onChange={e => setOnlyMine(e.target.checked)} /> Fits my roadmaps</label>
          <label><input type="checkbox" checked={onlySaved} onChange={e => setOnlySaved(e.target.checked)} /> Saved only ({p.savedOpportunities.length})</label>
        </aside>

        <section className="opp-table" aria-label="Opportunity list">
          {d.listingsAreDemo && (
            <div style={{ padding: '0 0 12px 20px' }}>
              <Note title={showDemo ? 'Demo listings are shown' : 'No real job listings loaded'} tone={showDemo ? 'caution' : 'blue'}>
                {showDemo ? 'Rows marked “Demo · fictional” are made-up companies that show how the board works. None are real openings.'
                  : 'Vector doesn’t scrape job sites and won’t show made-up postings as current. A curator can import a dated snapshot of real listings.'}</Note>
            </div>
          )}
          <InlineError error={saveError} />
          <div className="table-wrap">
            <table className="data stack-sm">
              <thead><tr><th style={{ paddingLeft: 20 }}>Opportunity</th><th>Dates</th><th>For you</th><th>Source</th><th className="num">Save</th></tr></thead>
              <tbody>
                {rows.length === 0 && <tr><td colSpan={5} style={{ paddingLeft: 20 }} className="muted">Nothing matches these filters.</td></tr>}
                {rows.map(o => (
                  <tr key={o.id} className={`clickable ${selected?.id === o.id ? 'selected' : ''}`} onClick={() => setSelectedId(o.id)}>
                    <td style={{ paddingLeft: 20 }}><button className="btn-link" style={{ color: 'var(--ink)', textAlign: 'left' }} onClick={() => setSelectedId(o.id)}>{o.title}</button>
                      <div className="small">{o.kind} · {o.organisation}{o.role ? ` · ${o.role.title}` : ''}</div></td>
                    <td className="small" data-label="Dates" style={{ minWidth: 180 }}><span className="clamp-2">{o.provenance.deadline || o.window || '—'}</span></td>
                    <td className="nowrap" data-label="For you">{o.forYou?.eligible ? <Chip kind="positive">Relevant now</Chip> : <Chip>Later</Chip>}</td>
                    <td className="nowrap" data-label="Source">{origin(o)}<div className="caption">{o.provenance.verifiedOn ? `checked ${formatDate(o.provenance.verifiedOn)}` : o.postedOn ? `posted ${formatDate(o.postedOn)}` : 'not a real opening'}</div></td>
                    <td className="num"><button className="btn btn-ghost btn-sm" aria-pressed={!!o.forYou?.saved} aria-label={`${o.forYou?.saved ? 'Unsave' : 'Save'} ${o.title}`}
                      onClick={e => { e.stopPropagation(); toggleSave(o); }}>{o.forYou?.saved ? '★ Saved' : '☆ Save'}</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="small" style={{ paddingLeft: 20 }}>{rows.length} of {all.length} shown · listings dataset: {d.dataset.label}{d.dataset.asOf ? `, as of ${formatDate(d.dataset.asOf)}` : ''}</p>
        </section>

        <aside className="opp-detail" aria-label="Opportunity details">
          {selected ? (
            <div className="rail">
              <div className="row" style={{ marginBottom: 6 }}><span className="overline">{selected.kind}</span>{origin(selected)}</div>
              <h2 className="display" style={{ fontSize: 20, lineHeight: 1.25 }}>{selected.title}</h2>
              <div className="small">{selected.organisation} · {selected.mode}{selected.location ? ` · ${selected.location}` : ''}</div>
              <p className="body">{selected.detail}</p>
              <dl>
                <div><dt>Dates</dt><dd>{selected.provenance.deadline || selected.window || 'Not stated'}</dd></div>
                <div><dt>Who can apply (as the source states)</dt><dd>{selected.provenance.eligibility || 'Not stated by the source'}</dd></div>
                <div><dt>For you</dt><dd>{selected.forYou?.reason.split(' Official rules:')[0]}</dd></div>
                {selected.skills.length > 0 && <div><dt>Useful skills</dt><dd>{selected.skills.join(', ')}</dd></div>}
                <div><dt>Source</dt><dd>{selected.origin.explanation}. {selected.provenance.sourceName}{selected.provenance.verifiedOn ? `, checked ${formatDate(selected.provenance.verifiedOn)}` : ''}</dd></div>
              </dl>
              <div className="row">
                {selected.provenance.applyUrl && <a className="btn btn-primary" href={selected.provenance.applyUrl} target="_blank" rel="noopener noreferrer">
                  {selected.origin.code === 'VERIFIED' ? 'Official page' : 'Apply link'}</a>}
                <button className="btn btn-secondary" onClick={() => toggleSave(selected)}>{selected.forYou?.saved ? '★ Saved' : '☆ Save'}</button>
              </div>
              <p className="small" style={{ marginBottom: 0 }}>Rules and dates change. Always confirm on the official page before applying.</p>
            </div>
          ) : <div className="empty">Select an opportunity to see its details and source.</div>}
        </aside>
      </div>
    </>
  );
}

function origin(o: Opportunity) {
  return o.origin.code === 'VERIFIED' ? <Chip kind="positive">Verified</Chip>
    : o.origin.code === 'IMPORTED' ? <Chip kind="blue">Imported</Chip> : <Chip kind="caution">Demo · fictional</Chip>;
}
