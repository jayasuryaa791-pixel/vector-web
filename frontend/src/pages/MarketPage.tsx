import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import type { CountRow } from '../api/types';
import { useAsync } from '../lib/useAsync';
import { ErrorState, Loading } from '../components/States';
import { Chip, Note, PageHead } from '../components/ui';
import { domainColor, formatDate } from '../lib/domain';

export function MarketPage() {
  const [demo, setDemo] = useState(false);
  const data = useAsync(() => api.market(demo), [demo]);
  if (data.loading && !data.data) return <Loading label="Loading market notes" />;
  if (data.error) return <ErrorState error={data.error} onRetry={data.reload} />;
  const m = data.data!;
  const s = m.statistics;
  const demandOrder = ['HIGH', 'STEADY', 'EMERGING'];
  const demand = [...m.editorialDemand].sort((a, b) => demandOrder.indexOf(a.code) - demandOrder.indexOf(b.code) || a.role.title.localeCompare(b.role.title));

  return (
    <>
      <PageHead title="Market notes" lead="What Vector can and cannot tell you about the job market, with the source of every number." />
      <div className="grid g-main-rail">
        <div>
          {m.meaningful ? (
            <Note title={`Source: ${m.dataset.label} · as of ${formatDate(m.dataset.asOf)}`} tone="blue">{m.dataset.note}</Note>
          ) : (
            <div className="empty" style={{ borderStyle: 'solid' }}>
              <h2 className="display" style={{ fontSize: 21, marginBottom: 6 }}>No market statistics yet</h2>
              <p style={{ marginTop: 0 }}>{m.message} Counts of listings, skills in demand and remote share appear here only after a curator imports a dated snapshot of real listings.</p>
              <label className="row small"><input type="checkbox" checked={demo} onChange={e => setDemo(e.target.checked)} /> Preview this page with demo data (fictional)</label>
            </div>
          )}
          {s && (
            <section style={{ marginTop: 24 }} aria-label="Statistics">
              {s.demo && <div style={{ marginBottom: 14 }}><Note title="Demo preview" tone="caution">These numbers are computed from fictional listings. They show how the page works and say nothing about the real market.</Note></div>}
              <div className="row" style={{ gap: 36, marginBottom: 18 }}>
                <Stat value={s.total} label={`listings${s.demo ? ' (demo)' : ''}`} />
                <Stat value={s.rolesRepresented} label="roles represented" />
                <Stat value={`${s.flexibleSharePercent}%`} label="remote or hybrid" />
              </div>
              <div className="grid g-3" style={{ gap: 32 }}>
                <BarTable title="Listings by role" rows={s.listingsByRole} />
                <BarTable title="Skills mentioned most" rows={s.topSkills} />
                <BarTable title="By kind" rows={s.byKind} />
              </div>
            </section>
          )}
          <section style={{ marginTop: 30 }} aria-labelledby="ed-h">
            <h2 className="section-title" id="ed-h">Editorial notes on each role</h2>
            <p className="small" style={{ marginTop: 0 }}>{m.editorialNote}</p>
            <table className="data">
              <thead><tr><th>Role</th><th>Domain</th><th>Editorial demand</th></tr></thead>
              <tbody>{demand.map(d => (
                <tr key={d.role.id}><td><Link to={`/roles/${d.role.id}`} className="strong">{d.role.title}</Link></td>
                  <td><span className="dom-dot" style={{ background: domainColor(d.role.domain.code) }} />{d.role.domain.label}</td>
                  <td>{d.code === 'HIGH' ? <Chip kind="positive">{d.label}</Chip> : d.code === 'STEADY' ? <Chip kind="neutral">{d.label}</Chip> : <Chip kind="caution">{d.label}</Chip>}</td></tr>
              ))}</tbody>
            </table>
          </section>
        </div>
        <aside className="rail sticky">
          <div className="overline" style={{ marginBottom: 8 }}>Better sources for current information</div>
          <ul className="bullets small">
            <li>Your placement cell’s records of past drives: which companies came, for which roles and branches.</li>
            <li>Seniors one or two years ahead who interned in the role you’re considering.</li>
            <li>The official pages on the <Link to="/opportunities">Opportunities</Link> screen, which list their own dates and rules.</li>
            <li>Company career pages, read for the skills they ask for rather than the number of postings.</li>
          </ul>
          <div className="hair-top" style={{ marginTop: 14, paddingTop: 12 }}>
            <div className="overline" style={{ marginBottom: 4 }}>Current listings dataset</div>
            <div className="strong">{m.dataset.label}</div>
            <div className="small">{m.dataset.demo ? 'Fictional demo data. Not used for statistics.' : `As of ${formatDate(m.dataset.asOf)}`}</div>
          </div>
        </aside>
      </div>
    </>
  );
}

function Stat({ value, label }: { value: number | string; label: string }) {
  return <div><div className="figure-value" style={{ fontSize: 28 }}>{value}</div><div className="caption">{label}</div></div>;
}

function BarTable({ title, rows }: { title: string; rows: CountRow[] }) {
  const max = Math.max(1, ...rows.map(r => r.count));
  return (
    <div>
      <div className="label">{title}</div>
      <table className="data bar-table"><tbody>{rows.map(r => (
        <tr key={r.label}><td>{r.label}</td><td className="bar"><div className="bar-fill" style={{ width: `${(r.count / max) * 100}%` }} /></td><td className="num">{r.count}</td></tr>
      ))}</tbody></table>
    </div>
  );
}
