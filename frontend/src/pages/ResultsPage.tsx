import type { CSSProperties } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api/client';
import type { Match, Profile } from '../api/types';
import { useProfile, useStudent } from '../profile';
import { useAsync } from '../lib/useAsync';
import { ErrorState, Loading } from '../components/States';
import { Bullets, Chip, Meter, Note, PageHead, Progress } from '../components/ui';
import { domainColor, formatDate } from '../lib/domain';

export function ResultsPage() {
  const p = useStudent();
  const { meta } = useProfile();
  const [params, setParams] = useSearchParams();
  const r = useAsync(() => api.recommendations(p.id), [p.id, p.assessedOn]);
  if (!p.hasAssessment) {
    return (
      <>
        <PageHead title="Results" />
        <div className="empty" style={{ maxWidth: 640 }}>
          <h2 className="display" style={{ fontSize: 22, marginBottom: 6 }}>No results yet</h2>
          <p>Take the assessment and Vector will rank thirteen roles, explain why, and show what you’d need to learn.</p>
          <Link className="btn btn-primary" to="/assessment">Take the assessment</Link>
        </div>
      </>
    );
  }
  if (r.loading) return <Loading label="Loading your results" />;
  if (r.error) return <ErrorState error={r.error} onRetry={r.reload} />;
  const recs = r.data!.recommendations;
  const selectedId = params.get('role') ?? recs[0].role.id;
  const idx = Math.max(0, recs.findIndex(m => m.role.id === selectedId));
  const m = recs[idx];
  const traits = Object.entries(p.traits).sort((a, b) => b[1] - a[1]);

  return (
    <>
      <PageHead title="Your results" lead={`Ranked from your answers on ${formatDate(r.data!.assessedOn)}. These are leads to explore, not a verdict.`}
        actions={<><Link className="btn btn-ghost" to="/assessment">Retake</Link><Link className="btn btn-secondary" to={`/discover?compare=${recs.slice(0, 3).map(x => x.role.id).join(',')}`}>Compare top three</Link></>} />
      {!p.hasSkillCheck && <SkillCheckPrompt />}
      <div className="grid g-list-detail-rail">
        <section aria-label="All roles, ranked">
          <div className="spread" style={{ marginBottom: 8 }}><span className="overline">All 13 roles, ranked</span><span className="caption">{p.hasSkillCheck ? 'fit · ready' : 'fit'}</span></div>
          <div className="rank-list" role="listbox" aria-label="Ranked roles">
            {recs.map((x, i) => (
              <button key={x.role.id} className="rank-item" role="option" aria-selected={i === idx}
                onClick={() => { setParams({ role: x.role.id }, { replace: true }); revealDetail(); }}>
                <span className="rank-n">{i + 1}</span>
                <span style={{ minWidth: 0 }}><span className="rank-title">{x.role.title}</span>
                  <span className="caption rank-meta"><span className="dom-dot" style={{ background: domainColor(x.role.domain.code) }} />{x.role.domain.label} · {x.confidence.label}</span></span>
                <span className="row" style={{ gap: 8, flexWrap: 'nowrap' }}><Chip kind={i < 3 ? 'accent' : 'outline'}>{x.band.label}</Chip>{p.hasSkillCheck && <Meter value={x.readiness} />}</span>
              </button>
            ))}
          </div>
          <p className="small">{p.hasSkillCheck
            ? '“Ready” is how much of the usual entry-level skill target you already meet. It never changes fit.'
            : 'Readiness appears once you’ve done the skill check. It never changes fit.'}</p>
        </section>
        <MatchDetail m={m} rank={idx + 1} p={p} />
        <aside className="results-aside">
          <div className="rail">
            <Note title="How to read this" tone="blue">Fit compares the kind of work you chose in scenarios and work-style questions with what each role
              actually involves. Subjects and branch count a little; an editorial demand rating very little. Current skills don’t affect fit.
              A short questionnaire can’t measure aptitude.</Note>
          </div>
          <div className="rail">
            <h2 className="section-title" style={{ fontSize: 16 }}>What your answers lean towards</h2>
            {traits.map(([code, v]) => (
              <div key={code} style={{ marginBottom: 8 }}>
                <div style={{ fontSize: 12.5, marginBottom: 3 }}>{meta?.workTraits.find(t => t.code === code)?.label ?? code}</div>
                <Progress value={v} height={5} color="var(--ink)" />
              </div>
            ))}
          </div>
          {!p.hasSkillCheck ? (
          <div className="rail">
            <h2 className="section-title" style={{ fontSize: 16 }}>Your skill check</h2>
            <p className="small">Not taken yet. It takes about two minutes and unlocks skill gaps, readiness and the right starting point for your roadmap.</p>
            <p className="small" style={{ marginBottom: 6 }}>{p.weeklyHours} hours a week for learning.</p>
            <Link to="/assessment/take?mode=skills&from=results" className="btn-link">Take the skill check</Link>
          </div>
          ) : (
          <div className="rail">
            <h2 className="section-title" style={{ fontSize: 16 }}>Your skill check</h2>
            {(meta?.skillAreas ?? []).map(a => (
              <div key={a.code} className="spread" style={{ padding: '2px 0', fontSize: 12.5 }}>
                <span>{a.label}</span><span className="strong">{p.skills[a.code] ?? 0} / 3</span>
              </div>
            ))}
            <p className="small" style={{ marginBottom: 6 }}>{p.weeklyHours} hours a week for learning.</p>
            <Link to="/assessment/take?mode=skills&from=results" className="btn-link">Update skills and time only</Link>
          </div>
          )}
        </aside>
      </div>
    </>
  );
}

function MatchDetail({ m, rank, p }: { m: Match; rank: number; p: Profile }) {
  const tracking = p.trackedRoles.includes(m.role.id);
  const color = domainColor(m.role.domain.code);
  return (
    <article className="result col-rule" aria-labelledby="match-title" style={{ '--d': color } as CSSProperties}>
      <div className="match-head">
        <span className="big-rank">{rank}</span>
        <div>
          <div className="overline" style={{ color }}>{m.role.domain.label}</div>
          <h2 className="role-title" id="match-title">{m.role.title}</h2>
        </div>
      </div>
      <div className="row" style={{ margin: '14px 0 6px' }}><Chip kind="accent">{m.band.label}</Chip><Chip>{m.confidence.label}</Chip>
        {p.hasSkillCheck
          ? <><span className="caption">Entry-level readiness</span><Meter value={m.readiness} /></>
          : <span className="caption">Readiness: shown after the skill check</span>}</div>
      <p className="small" style={{ margin: 0, maxWidth: '80ch' }}>{m.confidence.reason} {m.confidence.advice}</p>
      <div className="facets">
        <div><div className="label">Why it fits</div>
          <Bullets items={m.reasons.length ? m.reasons : ['Your answers are broadly compatible with this work, without one strong signal.']} /></div>
        <div><div className="label caution">What might not suit you</div>
          {m.concerns.length ? <Bullets items={m.concerns} /> : <p className="small" style={{ margin: 0 }}>No clear mismatches in your answers.</p>}</div>
        <div><div className="label">Skills to build</div>
          {!p.hasSkillCheck ? <p className="small" style={{ margin: 0 }}>The skill check shows which skills you’d need for this role and where its roadmap covers them. <Link to="/assessment/take?mode=skills&from=results">Take it now</Link></p>
            : m.gaps.length === 0 ? <p className="small" style={{ margin: 0 }}>You already meet the usual entry-level targets in the areas we check.</p>
            : <Bullets items={m.gaps.map(g => `${g.area.label}: level ${g.have} → ${g.need}${g.stage ? `, covered in “${g.stage}”` : ''}`)} />}</div>
        <div><div className="label">Also consider</div>
          {m.alternatives.length ? <div className="chips">{m.alternatives.map(a =>
            <Link key={a.id} className="btn btn-secondary btn-sm" to={`/roles/${a.id}`}>{a.title}</Link>)}</div>
            : <p className="small" style={{ margin: 0 }}>No closely related roles.</p>}</div>
      </div>
      <div className="row" style={{ marginTop: 22 }}>
        <Link className="btn btn-primary" to={`/roles/${m.role.id}`}>Read the career profile</Link>
        <Link className="btn btn-secondary" to={`/roadmap/${m.role.id}`}>{tracking ? 'Open roadmap' : 'Preview roadmap'}</Link>
      </div>
    </article>
  );
}

/** In the single-column layout the detail sits below the list; bring it into view after a pick. */
function revealDetail() {
  requestAnimationFrame(() => {
    const el = document.querySelector('article.result');
    if (el && el.getBoundingClientRect().top > window.innerHeight * 0.6) el.scrollIntoView({ behavior: 'smooth', block: 'start' });
  });
}

/** Shown on Results until the separate skill check is done. Results are complete without it. */
function SkillCheckPrompt() {
  return (
    <section className="next-step" aria-labelledby="next-step-title">
      <div>
        <div className="overline">Optional next step · about 2 minutes</div>
        <h2 className="section-title" id="next-step-title">Add a quick skill check to personalise your plan</h2>
        <p className="small" style={{ margin: 0, maxWidth: '78ch' }}>Your role matches are ready as they are. Eight short questions about what you can
          already do unlock the skill gaps for each role, your entry-level readiness, and where your roadmap starts, so it skips what you already know.</p>
      </div>
      <Link className="btn btn-primary" to="/assessment/take?mode=skills&from=results">Take the skill check</Link>
    </section>
  );
}
