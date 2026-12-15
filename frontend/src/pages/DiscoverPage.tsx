import { useMemo, useState, type CSSProperties } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api/client';
import type { Match, RoleDetail } from '../api/types';
import { useProfile, useStudent } from '../profile';
import { useAsync } from '../lib/useAsync';
import { ErrorState, Loading } from '../components/States';
import { Chip, Meter, PageHead } from '../components/ui';
import { CareerMap } from '../components/CareerMap';
import { domainColor } from '../lib/domain';

type SortKey = 'rank' | 'title' | 'readiness' | 'domain';

export function DiscoverPage() {
  const p = useStudent();
  const { meta } = useProfile();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const compareIds = (params.get('compare') ?? '').split(',').filter(Boolean).slice(0, 4);
  const [domain, setDomain] = useState<string | null>(null);
  const [sort, setSort] = useState<SortKey>('rank');
  const [selected, setSelected] = useState<string | null>(null);

  const data = useAsync(async () => {
    const [roles, rec, market] = await Promise.all([api.roles(), api.recommendations(p.id), api.market(false)]);
    return { roles: roles.roles, rec, market };
  }, [p.id, p.assessedOn]);
  const compare = useAsync(() => Promise.all(compareIds.map(id => api.role(id, p.id))), [compareIds.join(','), p.id]);

  const rows = useMemo(() => {
    if (!data.data) return [];
    const byId: Record<string, Match> = {};
    data.data.rec.recommendations.forEach(m => { byId[m.role.id] = m; });
    const demand: Record<string, string> = {};
    data.data.market.editorialDemand.forEach(d => { demand[d.role.id] = d.label.replace(/\s*demand$/i, ''); });
    const rank: Record<string, number> = {};
    data.data.rec.recommendations.forEach((m, i) => { rank[m.role.id] = i + 1; });
    let list = data.data.roles.map(r => ({ role: r, match: byId[r.id], rank: rank[r.id], demand: demand[r.id] }));
    if (domain) list = list.filter(x => x.role.domain.code === domain);
    const cmp: Record<SortKey, (a: typeof list[0], b: typeof list[0]) => number> = {
      rank: (a, b) => a.rank - b.rank,
      title: (a, b) => a.role.title.localeCompare(b.role.title),
      readiness: (a, b) => (b.match?.readiness ?? 0) - (a.match?.readiness ?? 0),
      domain: (a, b) => a.role.domain.label.localeCompare(b.role.domain.label) || a.rank - b.rank,
    };
    return [...list].sort(cmp[sort]);
  }, [data.data, domain, sort]);

  if (data.loading) return <Loading label="Loading roles" />;
  if (data.error) return <ErrorState error={data.error} onRetry={data.reload} />;
  const { roles, rec } = data.data!;
  const assessed = rec.assessed;
  const fit: Record<string, number> = {};
  if (assessed) rec.recommendations.forEach(m => { fit[m.role.id] = m.score; });
  const top = assessed ? rec.recommendations.map(m => m.role.id) : [];
  const domainLabels = Object.fromEntries((meta?.domains ?? []).map(d => [d.code, d.label]));

  function toggleCompare(id: string) {
    const next = compareIds.includes(id) ? compareIds.filter(x => x !== id) : [...compareIds, id].slice(-4);
    setParams(next.length ? { compare: next.join(',') } : {}, { replace: true });
  }
  const th = (key: SortKey, label: string, cls = '') =>
    <th className={cls} aria-sort={sort === key ? 'ascending' : undefined}><button onClick={() => setSort(key)}>{label}{sort === key ? ' ↓' : ''}</button></th>;

  return (
    <>
      <PageHead title="Discover roles" lead={assessed
        ? 'Thirteen roles in six domains. On the map, distance reflects how closely each role matches the kind of work you said you enjoy. The table lets you sort, filter and compare.'
        : 'Thirteen roles in six domains and how they connect. Take the assessment and the map and table will arrange themselves around your answers.'}
        actions={!assessed && <Link className="btn btn-primary" to="/assessment">Take the assessment</Link>} />
      <div className="grid g-map-table">
        <section className="map" aria-label="Career map">
          <CareerMap roles={roles} fit={fit} top={top} selected={selected} domainLabels={domainLabels}
            onSelect={id => { setSelected(id); navigate(`/roles/${id}`); }} />
          <p className="small" style={{ textAlign: 'center', margin: '4px 0 0' }}>{assessed ? 'Distance reflects your answers, not your ability. Lines join roles that share many skills.'
            : 'Lines join roles that share many skills, which makes them easier to move between.'}</p>
        </section>
        <section aria-label="All roles">
          <div className="spread" style={{ marginBottom: 10 }}>
            <div className="chips" role="group" aria-label="Filter by domain">
              <button className="filter-chip" aria-pressed={domain === null} onClick={() => setDomain(null)}>All domains</button>
              {(meta?.domains ?? []).map(d => (
                <button key={d.code} className="filter-chip" aria-pressed={domain === d.code} onClick={() => setDomain(domain === d.code ? null : d.code)}>
                  <span className="dom-dot" style={{ background: domainColor(d.code), marginRight: 6 }} />{d.label}</button>
              ))}
            </div>
            <span className="caption">Select up to 4 to compare</span>
          </div>
          <div className="table-wrap">
            <table className="data stack-sm" aria-label="Role comparison">
              <thead><tr><th><span className="sr-only">Compare</span></th>{th('rank', '#', 'num')}{th('title', 'Role')}
                <th>Fit</th>{th('readiness', 'Ready')}<th className="wide-only">Biggest gap</th><th>Demand*</th></tr></thead>
              <tbody>
                {rows.map(({ role, match, rank, demand }) => (
                  <tr key={role.id} className={compareIds.includes(role.id) ? 'selected' : ''}>
                    <td><input type="checkbox" aria-label={`Compare ${role.title}`} checked={compareIds.includes(role.id)} onChange={() => toggleCompare(role.id)} /></td>
                    <td className="num caption">{assessed ? rank : '—'}</td>
                    <td style={{ minWidth: 170 }}><Link to={`/roles/${role.id}`} className="strong">{role.title}</Link>
                      <div className="caption nowrap"><span className="dom-dot" style={{ background: domainColor(role.domain.code) }} />{role.domain.label}{p.trackedRoles.includes(role.id) ? ' · following' : ''}</div></td>
                    <td data-label="Fit" className="nowrap">{assessed && match ? <><Chip kind={rank <= 3 ? 'accent' : 'outline'}>{match.band.label}</Chip><div className="caption" style={{ marginTop: 3 }}>{match.confidence.label}</div></> : <span className="caption">—</span>}</td>
                    <td data-label="Ready">{match ? <Meter value={match.readiness} /> : '—'}</td>
                    <td className="small wide-only" data-label="Biggest gap">{match?.gaps[0] ? `${match.gaps[0].area.label} ${match.gaps[0].have}→${match.gaps[0].need}` : '—'}</td>
                    <td className="caption nowrap" data-label="Demand">{demand}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="small">*Editorial demand: a judgement by the app’s authors, not a statistic. “Ready” is the share of the usual entry-level skill target you already meet.</p>
        </section>
      </div>
      {compareIds.length > 0 && (
        <section className="compare" aria-labelledby="cmp-h">
          <div className="spread"><h2 className="section-title" id="cmp-h">Side-by-side comparison</h2>
            <button className="btn btn-ghost btn-sm" onClick={() => setParams({}, { replace: true })}>Clear comparison</button></div>
          {compare.loading ? <Loading /> : compare.error ? <ErrorState error={compare.error} onRetry={compare.reload} />
            : <CompareTable roles={compare.data!} traitLabels={meta?.workTraits ?? []} areaLabels={meta?.skillAreas ?? []} />}
        </section>
      )}
    </>
  );
}

function CompareTable({ roles, traitLabels, areaLabels }: { roles: RoleDetail[]; traitLabels: { code: string; label: string }[]; areaLabels: { code: string; label: string }[] }) {
  const areas = areaLabels.filter(a => roles.some(r => r.skillTargets[a.code]));
  return (
    <div className="table-wrap">
      <table className="data">
        <thead><tr><th style={{ width: 210 }}>Aspect</th>{roles.map(r => <th key={r.id}>
          <span className="dom-dot" style={{ background: domainColor(r.domain.code) }} /><Link to={`/roles/${r.id}`}>{r.title}</Link></th>)}</tr></thead>
        <tbody>
          <tr><td className="strong">Your fit</td>{roles.map(r => <td key={r.id}>{r.match ? <><Chip kind="accent">{r.match.band.label}</Chip> <span className="caption">{r.match.confidence.label}</span></> : '—'}</td>)}</tr>
          <tr><td className="strong">In one line</td>{roles.map(r => <td key={r.id} className="small">{r.summary}</td>)}</tr>
          <tr className="sem-row"><td colSpan={roles.length + 1} className="overline">Kind of work (how much the role involves)</td></tr>
          {traitLabels.map(t => (
            <tr key={t.code}><td>{t.label}</td>{roles.map(r => <td key={r.id} style={{ '--d': domainColor(r.domain.code) } as CSSProperties}>
              <div className="trait-bar" style={{ maxWidth: 180 }}><span className="fill" style={{ width: `${(r.traits[t.code] ?? 0) * 100}%` }} /></div></td>)}</tr>
          ))}
          <tr className="sem-row"><td colSpan={roles.length + 1} className="overline">Entry-level skill targets (0–3)</td></tr>
          {areas.map(a => (
            <tr key={a.code}><td>{a.label}</td>{roles.map(r => <td key={r.id} className="caption">{r.skillTargets[a.code] ? `${r.skillTargets[a.code]} / 3` : '—'}</td>)}</tr>
          ))}
          <tr className="sem-row"><td colSpan={roles.length + 1} className="overline">Path</td></tr>
          <tr><td>First job titles</td>{roles.map(r => <td key={r.id} className="small">{r.entryTitles.join(', ')}</td>)}</tr>
          <tr><td>Skills to close</td>{roles.map(r => <td key={r.id} className="small">{(r.gaps ?? []).map(g => `${g.area.label} ${g.have}→${g.need}`).join(', ') || 'None in checked areas'}</td>)}</tr>
          <tr><td>Editorial demand</td>{roles.map(r => <td key={r.id} className="caption">{r.demand.label}</td>)}</tr>
          <tr><td />{roles.map(r => <td key={r.id}><Link className="btn btn-secondary btn-sm" to={`/roadmap/${r.id}`}>Roadmap</Link></td>)}</tr>
        </tbody>
      </table>
    </div>
  );
}
