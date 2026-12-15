import { useEffect, useState, type CSSProperties } from 'react';
import { Link, Navigate, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api/client';
import type { Roadmap, Stage } from '../api/types';
import { useProfile, useStudent } from '../profile';
import { useAsync } from '../lib/useAsync';
import { useMedia } from '../lib/useMedia';
import { ErrorState, InlineError, Loading } from '../components/States';
import { Bullets, Chip, PageHead } from '../components/ui';
import { capitalise, formatDate } from '../lib/domain';
import { useToast } from '../components/Shell';

export function RoadmapIndex() {
  const p = useStudent();
  const r = useAsync(async () => ({
    maps: await api.roadmaps(p.id),
    rec: p.hasAssessment ? await api.recommendations(p.id) : null,
  }), [p.id]);
  if (r.loading) return <Loading label="Loading your roadmaps" />;
  if (r.error) return <ErrorState error={r.error} onRetry={r.reload} />;
  if (r.data!.maps.roadmaps.length > 0) return <Navigate to={`/roadmap/${r.data!.maps.roadmaps[0].role.id}`} replace />;
  return (
    <>
      <PageHead title="Roadmap" lead="Follow a role and Vector builds a learning route paced to your semester, your skills and your week." />
      <div className="empty" style={{ maxWidth: 760 }}>
        <h2 className="display" style={{ fontSize: 21, marginBottom: 6 }}>You’re not following any roadmap yet.</h2>
        <p>Preview one of your top roles. You can follow up to three; stages they share, like Git or SQL, count for all of them.</p>
        <div className="row">
          {r.data!.rec ? r.data!.rec.recommendations.slice(0, 3).map(m =>
            <Link key={m.role.id} className="btn btn-secondary" to={`/roadmap/${m.role.id}`}>Preview {m.role.title}</Link>)
            : <Link className="btn btn-primary" to="/assessment">Take the assessment</Link>}
          <Link className="btn btn-ghost" to="/discover">Browse all roles</Link>
        </div>
      </div>
    </>
  );
}

export function RoadmapPage() {
  const { roleId = '', stageId } = useParams();
  const p = useStudent();
  const { setProfile } = useProfile();
  const toast = useToast();
  const navigate = useNavigate();
  const phone = useMedia('(max-width: 699px)');
  const data = useAsync(async () => {
    const [roadmap, list] = await Promise.all([api.roadmap(p.id, roleId), api.roadmaps(p.id)]);
    return { roadmap, list };
  }, [p.id, roleId]);
  const [actionError, setActionError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);
  useEffect(() => { setActionError(null); }, [roleId, stageId]);

  if (data.loading && !data.data) return <Loading label="Building your roadmap" />;
  if (data.error && !data.data) return <ErrorState error={data.error} onRetry={data.reload}><Link className="btn btn-ghost" to="/roadmap">All roadmaps</Link></ErrorState>;
  const { roadmap, list } = data.data!;
  if (stageId && !roadmap.stages.some(s => s.id === stageId)) {
    return <ErrorState error={new Error('That stage is not part of this roadmap.')}><Link className="btn btn-primary" to={`/roadmap/${roleId}`}>Back to the roadmap</Link></ErrorState>;
  }
  const selected = roadmap.stages.find(s => s.id === stageId)
    ?? roadmap.stages.find(s => s.id === roadmap.currentStageId) ?? roadmap.stages[0];
  const showRoute = !phone || !stageId;
  const showStage = !phone || !!stageId;

  async function act(change: () => Promise<unknown>, message?: string, after?: (r: Roadmap) => void): Promise<void> {
    setBusy(true);
    setActionError(null);
    try {
      await change();
      const [roadmap2, list2, profile2] = await Promise.all([api.roadmap(p.id, roleId), api.roadmaps(p.id), api.profile(p.id)]);
      data.setData({ roadmap: roadmap2, list: list2 });
      setProfile(profile2);
      if (message) toast(message);
      after?.(roadmap2);
    } catch (e) {
      setActionError(e);
    } finally {
      setBusy(false);
    }
  }

  const h = roadmap.weeklyHours;
  const nextHours = (d: number) => d > 0 ? Math.min(40, h < 10 ? h + 1 : h + 2) : Math.max(1, h <= 10 ? h - 1 : h - 2);

  return (
    <>
      <div className="rm-head">
        <div style={{ minWidth: 0 }}>
          <div className="crumbs"><Link to="/roadmap">Roadmap</Link> / <Link to={`/roles/${roleId}`}>{roadmap.role.title}</Link></div>
          <h1 className="page-title">{roadmap.role.title} roadmap</h1>
          <nav className="rm-tabs" aria-label="Followed roadmaps">
            {list.roadmaps.map(r => (
              <Link key={r.role.id} to={`/roadmap/${r.role.id}`} className="rm-tab" aria-current={r.role.id === roadmap.role.id ? 'page' : undefined}>
                {r.role.title}<span style={{ opacity: .7 }}>{Math.round(r.progress * 100)}%</span></Link>
            ))}
            {!roadmap.tracked && <span className="chip chip-caution" style={{ padding: '4px 12px' }}>Preview · not followed</span>}
          </nav>
        </div>
        <div className="figures">
          <Figure value={`${roadmap.finishedCount} / ${roadmap.stageCount}`} caption="stages done or covered" />
          <Figure value={roadmap.weeksNeeded === 0 ? 'Done' : `~${roadmap.weeksNeeded} wk`} caption={`${roadmap.remainingHours} h of core work left`} />
          <Figure value={roadmap.weeksNeeded === 0 ? '—' : capitalise(roadmap.finishLabel.replace('around ', ''))}
            caption={roadmap.fitsBeforeGraduation ? 'estimated finish' : 'finish · past graduation'} />
          <div>
            <div className="pace"><button className="btn btn-secondary btn-sm" aria-label="Fewer hours per week" disabled={busy || h <= 1} onClick={() => act(() => api.updateProfile(p.id, { weeklyHours: nextHours(-1) }), `Pace set to ${nextHours(-1)} hours a week`)}>−</button>
              <span className="figure-value">{h} h/wk</span>
              <button className="btn btn-secondary btn-sm" aria-label="More hours per week" disabled={busy || h >= 40} onClick={() => act(() => api.updateProfile(p.id, { weeklyHours: nextHours(1) }), `Pace set to ${nextHours(1)} hours a week`)}>+</button></div>
            <div className="caption">your pace · <Link to="/assessment/take?mode=skills">update skills</Link></div>
          </div>
        </div>
      </div>
      <div className="spread" style={{ padding: '10px 0', borderBottom: '1px solid var(--border)' }}>
        <div className="row">
          {!roadmap.tracked ? (
            <><span className="small">You’re previewing this roadmap. Follow it to track progress.</span>
              <button className="btn btn-primary btn-sm" disabled={busy} onClick={() => act(() => api.follow(p.id, roleId), `Following the ${roadmap.role.title} roadmap`)}>Follow this roadmap</button></>
          ) : (
            <><Link className="btn-link" to={`/roles/${roleId}`}>Career profile</Link><span className="caption">·</span>
              <button className="btn-link" disabled={busy} onClick={() => act(() => api.unfollow(p.id, roleId), 'Stopped following', () => navigate('/roadmap'))}>Stop following</button></>
          )}
        </div>
        <span className="caption">Resources checked {formatDate(roadmap.resourcesVerifiedOn)}</span>
      </div>
      {actionError != null && <div style={{ margin: '12px 0' }}><InlineError error={actionError} /></div>}

      <div className="workspace">
        {showRoute && (
          <section className="route-panel" aria-label="The route">
            <div className="stack" style={{ '--gap': '6px', marginBottom: 14 } as CSSProperties}>
              {roadmap.notes.map((n, i) => <div key={i} className="note accent"><div className="small">{n}</div></div>)}
            </div>
            <div className="overline" style={{ marginBottom: 8 }}>The route · {roadmap.stages.length} stages</div>
            <ol className="journey">
              {roadmap.stages.map(s => {
                const finished = s.status.code === 'DONE' || s.status.code === 'COVERED';
                const isSel = !phone && s.id === selected.id;
                return (
                  <li key={s.id} className={`${finished ? 'finished' : ''} s-${s.status.code}`}>
                    <Link to={`/roadmap/${roleId}/${s.id}`} className={`stop ${isSel ? 'selected' : ''}`} aria-current={isSel ? 'step' : undefined}>
                      <span className="stop-node">{finished && <svg viewBox="0 0 10 10" aria-hidden="true"><path d="M2 5.2 4.2 7.3 8 3" fill="none"
                        stroke={s.status.code === 'DONE' ? '#fff' : 'var(--ink)'} strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" /></svg>}</span>
                      <span className="stop-title">{s.title}</span>
                      <span className="stop-sub">{stopSub(s)}</span>
                    </Link>
                  </li>
                );
              })}
            </ol>
          </section>
        )}
        {showStage && (
          <StageView key={selected.id} stage={selected} roadmap={roadmap} busy={busy} phone={phone}
            onTick={(i, t) => act(() => api.setCriterion(p.id, selected.id, i, t))}
            onDone={done => act(() => api.setStage(p.id, selected.id, done), done ? `“${selected.title}” marked complete` : 'Marked as not done',
              r2 => { if (done && r2.currentStageId) navigate(`/roadmap/${roleId}/${r2.currentStageId}`, { replace: phone }); })}
            onOpen={rid => { api.resourceOpened(p.id, rid).then(() => api.profile(p.id)).then(setProfile).catch(() => {}); }} />
        )}
      </div>
    </>
  );
}

function stopSub(s: Stage): string {
  switch (s.status.code) {
    case 'DONE': return 'Done';
    case 'COVERED': return 'Already covered · skim and confirm';
    case 'OPTIONAL': return `Optional · ${s.hours} h`;
    default: return `${s.whenLabel} · ${s.hours} h`;
  }
}

function Figure({ value, caption }: { value: string; caption: string }) {
  return <div><div className="figure-value">{value}</div><div className="caption">{caption}</div></div>;
}

function StageView({ stage, roadmap, busy, phone, onTick, onDone, onOpen }: {
  stage: Stage; roadmap: Roadmap; busy: boolean; phone: boolean;
  onTick: (index: number, ticked: boolean) => Promise<void>; onDone: (done: boolean) => void; onOpen: (resourceId: string) => void;
}) {
  const [confirming, setConfirming] = useState(false);
  const recent = useStudent().recentResources;
  const recentIds = new Set(recent.map(r => r.id));
  const [pending, setPending] = useState<Record<number, boolean>>({});
  const isTicked = (i: number, server: boolean) => pending[i] ?? server;
  function tick(i: number, value: boolean) {
    setPending(p => ({ ...p, [i]: value }));
    onTick(i, value).finally(() => setPending(p => { const n = { ...p }; delete n[i]; return n; }));
  }
  const color = stage.status.code === 'CURRENT' ? 'var(--accent)' : stage.status.code === 'DONE' || stage.status.code === 'COVERED' ? 'var(--positive)' : 'var(--muted)';
  const ticked = stage.criteria.filter(c => isTicked(c.index, c.ticked)).length;
  const resources = [...stage.resources].sort((a, b) => order(a.cost.code) - order(b.cost.code));

  const actions = !roadmap.tracked ? <p className="small">Follow this roadmap to track progress.</p>
    : stage.status.code === 'DONE' ? (
      <div className="row"><Chip kind="positive">Completed</Chip><button className="btn-link" disabled={busy} onClick={() => onDone(false)}>Mark as not done</button></div>
    ) : stage.status.code === 'COVERED' ? (
      <div className="stack" style={{ '--gap': '6px' } as CSSProperties}><button className="btn btn-primary" style={{ width: '100%' }} disabled={busy} onClick={() => onDone(true)}>I already know this</button>
        <span className="caption">Confirm after skimming the checklist.</span></div>
    ) : confirming ? (
      <div className="confirm stack" role="alertdialog" aria-label="Confirm completion" style={{ '--gap': '8px' } as CSSProperties}>
        <span className="small" style={{ color: 'var(--caution)' }}>You’ve ticked {ticked} of {stage.criteria.length} completion points. Mark the stage complete anyway?</span>
        <div className="row"><button className="btn btn-primary btn-sm" disabled={busy} onClick={() => { setConfirming(false); onDone(true); }}>Yes, mark complete</button>
          <button className="btn btn-ghost btn-sm" onClick={() => setConfirming(false)}>Cancel</button></div>
      </div>
    ) : (
      <button className="btn btn-primary" style={{ width: '100%' }} disabled={busy}
        onClick={() => ticked < stage.criteria.length ? setConfirming(true) : onDone(true)}>Mark stage complete</button>
    );

  return (
    <>
      <article className="stage-panel" aria-labelledby="stage-title">
        {phone && <Link to={`/roadmap/${roadmap.role.id}`} className="btn-link" style={{ display: 'inline-block', marginBottom: 12 }}>← All stages</Link>}
        <div className="status-line" style={{ color }}>{stage.status.label} · {stage.whenLabel}</div>
        <h2 id="stage-title" className="page-title" style={{ fontSize: 28, margin: '4px 0 8px' }}>{stage.title}</h2>
        <p className="lead" style={{ margin: 0, maxWidth: '85ch' }}>{stage.careerLink}</p>
        <div className="row" style={{ margin: '12px 0 4px' }}>
          <Chip>About {stage.hours} hours</Chip>
          {stage.area.assessed && <Chip>{stage.area.label} → level {stage.level}</Chip>}
          {stage.optional && <Chip kind="caution">Optional</Chip>}
          {stage.prerequisites.length > 0 && <span className="caption">Builds on: {stage.prerequisites.map(x => x.title).join(', ')}</span>}
        </div>
        {stage.missingPrerequisites.length > 0 && <p className="small">Not finished yet: {stage.missingPrerequisites.join(', ')}. You can read ahead, but it will be easier afterwards.</p>}
        {stage.adaptationNote && <div className="note accent" style={{ marginTop: 8 }}><div className="small">{stage.adaptationNote}</div></div>}

        <h3 className="section-title" style={{ marginTop: 26 }}>Learn, in this order</h3>
        <ol className="numbered">{stage.concepts.map((c, i) => <li key={i}>{capitalise(c)}</li>)}</ol>

        <h3 className="section-title" style={{ marginTop: 26 }}>Resources</h3>
        <table className="data stack-sm">
          <thead><tr><th>Type</th><th>Resource</th><th>Cost</th><th /></tr></thead>
          <tbody>
            {resources.map(r => (
              <tr key={r.id}>
                <td className="nowrap caption" data-label="Type">{r.type.label}</td>
                <td><div className="strong">{r.title}{recentIds.has(r.id) && <span className="caption" style={{ fontWeight: 400 }}> · opened before</span>}</div>
                  <div className="small">{r.provider}{r.note ? ` · ${r.note}` : ''}</div></td>
                <td className="nowrap"><Chip kind={r.cost.code === 'FREE' ? 'positive' : r.cost.code === 'PAID' ? 'caution' : 'outline'}>{r.cost.label}</Chip></td>
                <td className="num"><a className="btn btn-secondary btn-sm" href={r.url} target="_blank" rel="noopener noreferrer" onClick={() => onOpen(r.id)}
                  aria-label={`Open ${r.title} (opens in a new tab)`}>Open</a></td>
              </tr>
            ))}
          </tbody>
        </table>
        <p className="small">Free resources first. Each link was opened and checked on {formatDate(stage.resources[0]?.verifiedOn)}; sites change.</p>

        <div className="grid g-2" style={{ gap: 32, marginTop: 22 }}>
          <div><h3 className="section-title">Practise</h3><Bullets items={stage.exercises} /></div>
          <div><h3 className="section-title">Build</h3>
            <div className="strong" style={{ fontSize: 14.5 }}>{stage.project}</div>
            <p className="body" style={{ marginTop: 4 }}>Deliverable: {stage.deliverable}</p></div>
        </div>
        {stage.vtuLink && <p className="small" style={{ marginTop: 18 }}>Related VTU coursework: {stage.vtuLink}.</p>}
      </article>

      <aside className="stage-rail" aria-label="Completion">
        <div className="overline" style={{ marginBottom: 6 }}>You’re done when</div>
        <div>
          {stage.criteria.map(c => (
            <label key={c.index} className="check">
              <input type="checkbox" checked={isTicked(c.index, c.ticked)} disabled={!roadmap.tracked} onChange={e => tick(c.index, e.target.checked)} />
              <span style={{ fontSize: 13.5 }}>{c.text}</span>
            </label>
          ))}
        </div>
        <div className="caption" style={{ margin: '8px 0 12px' }}>{ticked} of {stage.criteria.length} completion points ticked</div>
        {actions}
        {recent.length > 0 && (
          <div style={{ marginTop: 26 }}>
            <div className="overline" style={{ marginBottom: 6 }}>Recently opened</div>
            {recent.map(r => <div key={r.id} style={{ padding: '3px 0', fontSize: 13 }}><a href={r.url} target="_blank" rel="noopener noreferrer">{r.title}</a></div>)}
          </div>
        )}
      </aside>
    </>
  );
}

function order(cost: string) { return cost === 'FREE' ? 0 : cost === 'FREEMIUM' ? 1 : 2; }
