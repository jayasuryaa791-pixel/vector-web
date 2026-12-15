import type { CSSProperties } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { useStudent } from '../profile';
import { useAsync } from '../lib/useAsync';
import { ErrorState, Loading } from '../components/States';
import { Chip, Meter, PageHead, Progress } from '../components/ui';
import { domainColor, formatDate } from '../lib/domain';

export function TodayPage() {
  const p = useStudent();
  const data = useAsync(async () => {
    const [rec, maps, opp] = await Promise.all([
      p.hasAssessment ? api.recommendations(p.id) : Promise.resolve(null),
      api.roadmaps(p.id),
      api.opportunities(p.id, false),
    ]);
    return { rec, maps, opp };
  }, [p.id, p.assessedOn, p.trackedRoles.join(','), p.savedOpportunities.join(',')]);
  const hour = new Date().getHours();
  const greet = hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening';

  return (
    <>
      <PageHead title={`${greet}, ${p.name.split(' ')[0]}.`} lead={`${p.branch.fullName} · Semester ${p.semester} · ${p.weeklyHours} hours a week for learning`}
        actions={<><Link className="btn btn-secondary" to="/discover">Discover roles</Link>
          {p.hasAssessment ? <Link className="btn btn-primary" to="/roadmap">Continue roadmap</Link> : <Link className="btn btn-primary" to="/assessment">Take the assessment</Link>}</>} />
      {data.loading ? <Loading /> : data.error ? <ErrorState error={data.error} onRetry={data.reload} /> : (
        <div className="grid g-3">
          <section aria-labelledby="dir-h">
            <h2 className="section-title" id="dir-h">Your direction</h2>
            {!data.data!.rec ? (
              <div className="empty">
                <p style={{ marginTop: 0 }}>There are at least thirteen quite different roles behind “software engineer”. Answer {''}
                  questions about situations, work style and what you can already do, and Vector will rank them for you.</p>
                <Link className="btn btn-primary" to="/assessment">Take the assessment</Link>
              </div>
            ) : (
              <>
                <table className="data">
                  <thead><tr><th>#</th><th>Role</th><th>Fit</th><th className="num">Ready</th></tr></thead>
                  <tbody>
                    {data.data!.rec.recommendations.slice(0, 6).map((m, i) => (
                      <tr key={m.role.id}>
                        <td className="caption">{i + 1}</td>
                        <td><span className="dom-dot" style={{ background: domainColor(m.role.domain.code) }} />
                          <Link to={`/roles/${m.role.id}`} className="strong">{m.role.title}</Link></td>
                        <td><Chip kind={i < 3 ? 'accent' : 'outline'}>{m.band.label}</Chip></td>
                        <td className="num"><Meter value={m.readiness} /></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                <p className="small">From your assessment on {formatDate(p.assessedOn)}. <Link to="/results">See the reasoning</Link></p>
              </>
            )}
          </section>
          <section aria-labelledby="learn-h">
            <h2 className="section-title" id="learn-h">Continue learning</h2>
            {data.data!.maps.roadmaps.length === 0
              ? <div className="empty">You’re not following a roadmap yet. Open a role and choose “Follow this roadmap”.</div>
              : data.data!.maps.roadmaps.map(r => (
                <div key={r.role.id} className="hair-top" style={{ padding: '12px 0' }}>
                  <div className="spread"><Link to={`/roadmap/${r.role.id}`} className="display" style={{ fontSize: 17, color: 'var(--ink)' }}>{r.role.title}</Link>
                    <span className="caption">{r.finishedCount} of {r.stageCount} stages</span></div>
                  <div style={{ margin: '8px 0' }}><Progress value={r.progress} color={domainColor(r.role.domain.code)} /></div>
                  {r.current ? (
                    <div className="spread">
                      <div style={{ minWidth: 0 }}><div className="strong">Up next: {r.current.title}</div>
                        <div className="small">{r.current.whenLabel} · start with {r.current.firstResource}</div></div>
                      <Link className="btn btn-secondary btn-sm" to={`/roadmap/${r.role.id}/${r.current.id}`}>Open</Link>
                    </div>
                  ) : <p className="small">Core path complete.</p>}
                </div>
              ))}
          </section>
          <section aria-labelledby="up-h">
            <h2 className="section-title" id="up-h">Verified programmes</h2>
            <table className="data" style={{ '--x': 0 } as CSSProperties}>
              <tbody>
                {data.data!.opp.verified.slice(0, 6).map(o => (
                  <tr key={o.id}>
                    <td><div className="strong">{o.title}{o.forYou?.saved && <span className="caption"> · saved</span>}</div>
                      <div className="small">{o.provenance.deadline}</div></td>
                  </tr>
                ))}
              </tbody>
            </table>
            <p className="small">Checked on official pages, {formatDate(data.data!.opp.verified[0]?.provenance.verifiedOn)}. <Link to="/opportunities">All opportunities</Link></p>
          </section>
        </div>
      )}
    </>
  );
}
