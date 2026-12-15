import { useState, type CSSProperties } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import type { SubjectInfo } from '../api/types';
import { useProfile, useStudent } from '../profile';
import { useAsync } from '../lib/useAsync';
import { ErrorState, Loading } from '../components/States';
import { PageHead } from '../components/ui';
import { domainColor } from '../lib/domain';

const DOMAIN_ORDER = ['SOFTWARE', 'DATA_AI', 'INFRASTRUCTURE', 'SECURITY', 'HARDWARE', 'PRODUCT_QUALITY'];

export function SubjectsPage() {
  const p = useStudent();
  const { meta } = useProfile();
  const [branch, setBranch] = useState(p.branch.code);
  const [sel, setSel] = useState<SubjectInfo | null>(null);
  const data = useAsync(async () => {
    const [roles, ...sems] = await Promise.all([api.roles(), ...[1, 2, 3, 4, 5, 6, 7, 8].map(s => api.subjects(branch, s))]);
    return { roles: roles.roles, subjects: sems.flatMap(s => s.subjects) };
  }, [branch]);
  if (data.loading) return <Loading label="Loading subjects" />;
  if (data.error) return <ErrorState error={data.error} onRetry={data.reload} />;
  const roles = [...data.data!.roles].sort((a, b) => DOMAIN_ORDER.indexOf(a.domain.code) - DOMAIN_ORDER.indexOf(b.domain.code));
  const subjects = data.data!.subjects;
  const current = sel && subjects.some(s => s.id === sel.id) ? sel : subjects[0] ?? null;

  return (
    <>
      <PageHead title="Subjects" lead="How the VTU subjects in your branch feed into each role. Hover a dot to see how a subject is used; select a row for details."
        actions={<label className="row small">Branch
          <select value={branch} onChange={e => setBranch(e.target.value)} aria-label="Branch"
            style={{ font: 'inherit', padding: '6px 10px', borderRadius: 6, border: '1px solid var(--border-strong)', background: 'var(--surface)' }}>
            {(meta?.branches ?? []).map(b => <option key={b.code} value={b.code}>{b.label} · {b.fullName}</option>)}
          </select></label>} />
      <div className="grid g-main-rail">
        <div className="table-wrap">
          <table className="data matrix" aria-label="Subjects and the roles they feed">
            <thead><tr><th>Subject</th>
              {roles.map(r => <th key={r.id} className="rot" title={r.title}><div style={{ color: p.trackedRoles.includes(r.id) ? 'var(--accent)' : undefined }}>
                <span className="dom-dot" style={{ background: domainColor(r.domain.code) }} />{r.title}</div></th>)}</tr></thead>
            <tbody>
              {[1, 2, 3, 4, 5, 6, 7, 8].map(sem => {
                const list = subjects.filter(s => s.semester === sem);
                if (!list.length) return null;
                return [
                  <tr key={`h${sem}`} className="sem-row"><td colSpan={roles.length + 1}>Semester {sem}{sem === p.semester && branch === p.branch.code ? ' · you are here' : ''}</td></tr>,
                  ...list.map(s => (
                    <tr key={s.id} className={`clickable ${current?.id === s.id ? 'selected' : ''}`} onClick={() => setSel(s)}>
                      <td><button className="btn-link" style={{ color: 'var(--ink)', fontWeight: current?.id === s.id ? 600 : 500 }} onClick={() => setSel(s)}>{s.name}</button></td>
                      {roles.map(r => {
                        const use = s.roles.find(x => x.role.id === r.id);
                        return <td key={r.id} className="cell" title={use ? `${r.title}: ${use.usage}` : undefined}>
                          {use && <span className="cell-dot" style={{ '--d': domainColor(r.domain.code) } as CSSProperties} aria-label={`${s.name} feeds ${r.title}`} />}</td>;
                      })}
                    </tr>
                  )),
                ];
              })}
            </tbody>
          </table>
          {subjects.length === 0 && <div className="empty">No subjects listed for this branch.</div>}
        </div>
        <aside className="rail sticky" aria-label="Subject details">
          {current ? (
            <>
              <div className="overline">Semester {current.semester}</div>
              <h2 className="display" style={{ fontSize: 20, margin: '4px 0 6px' }}>{current.name}</h2>
              <p className="body" style={{ marginTop: 0 }}>{current.summary}</p>
              <div className="label">Where it’s used</div>
              {current.roles.length === 0 ? <p className="small">Not linked to a specific role.</p> : current.roles.map(x => (
                <div key={x.role.id} className="hair-top" style={{ padding: '8px 0' }}>
                  <Link to={`/roles/${x.role.id}`} className="strong"><span className="dom-dot" style={{ background: domainColor(x.role.domain.code) }} />{x.role.title}</Link>
                  <div className="small">{x.usage}</div>
                </div>
              ))}
            </>
          ) : <p className="small">Select a subject.</p>}
        </aside>
      </div>
    </>
  );
}
