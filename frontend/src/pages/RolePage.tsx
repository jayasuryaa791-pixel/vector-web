import { useState, type CSSProperties } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api } from '../api/client';
import { useProfile, useStudent } from '../profile';
import { useAsync } from '../lib/useAsync';
import { ErrorState, InlineError, Loading } from '../components/States';
import { Bullets, Chip, Meter, Note } from '../components/ui';
import { SkillDots, TraitCompare } from '../components/viz';
import { domainColor } from '../lib/domain';
import { useToast } from '../components/Shell';

export function RolePage() {
  const { roleId = '' } = useParams();
  const p = useStudent();
  const { meta, setProfile } = useProfile();
  const toast = useToast();
  const navigate = useNavigate();
  const r = useAsync(() => api.role(roleId, p.id), [roleId, p.id, p.assessedOn, p.hasSkillCheck]);
  const [followError, setFollowError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);

  if (r.loading) return <Loading label="Loading the career profile" />;
  if (r.error) return <ErrorState error={r.error} onRetry={r.reload}><Link className="btn btn-ghost" to="/discover">All roles</Link></ErrorState>;
  const role = r.data!;
  const color = domainColor(role.domain.code);
  const m = role.match;
  const tracking = p.trackedRoles.includes(role.id);
  const gaps = role.gaps ?? [];

  async function follow() {
    setBusy(true);
    setFollowError(null);
    try {
      await api.follow(p.id, role.id);
      setProfile(await api.profile(p.id));
      toast(`Following the ${role.title} roadmap`);
      navigate(`/roadmap/${role.id}`);
    } catch (e) {
      setFollowError(e);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <div className="role-hero" style={{ '--d': color } as CSSProperties}>
        <div style={{ minWidth: 0 }}>
          <div className="crumbs"><Link to="/discover">Discover roles</Link> / {role.domain.label}</div>
          <div className="row" style={{ gap: 14 }}>
            <h1 className="page-title" style={{ fontSize: 34 }}>{role.title}</h1>
            {m && <><Chip kind="accent">{m.band.label}</Chip><Chip>{m.confidence.label}</Chip></>}
          </div>
          <p className="lead">{role.summary}</p>
        </div>
        <div className="row">
          {tracking ? <Link className="btn btn-primary" to={`/roadmap/${role.id}`}>Open roadmap</Link>
            : <button className="btn btn-primary" onClick={follow} disabled={busy}>{busy ? 'Following…' : 'Follow this roadmap'}</button>}
          {!tracking && <Link className="btn btn-secondary" to={`/roadmap/${role.id}`}>Preview roadmap</Link>}
          <Link className="btn btn-ghost" to={`/discover?compare=${role.id}`}>Compare</Link>
        </div>
      </div>
      {followError != null && <div style={{ marginBottom: 16 }}><InlineError error={followError} /></div>}

      <div className="grid g-role">
        <section aria-label="The work">
          <h2 className="section-title">What the work involves</h2>
          <p className="body" style={{ marginTop: 0 }}>{role.dayInLife}</p>
          <Bullets items={role.responsibilities} />
          <h2 className="section-title" style={{ marginTop: 26 }}>{p.hasAssessment ? 'Kind of work: this role and your answers' : 'Kind of work'}</h2>
          <TraitCompare roleTraits={role.traits} studentTraits={p.hasAssessment ? p.traits : undefined} labels={meta?.workTraits ?? []} color={color} />
          <h2 className="section-title" style={{ marginTop: 26 }}>Where it leads</h2>
          <p className="body" style={{ marginTop: 0 }}>Common first job titles: {role.entryTitles.join(', ')}.</p>
          <p className="small">Titles and levels vary between companies. A typical path is a few years as an engineer or analyst, then a choice
            between deeper specialisation and leading people.</p>
        </section>

        <section aria-labelledby="skills-h" className="col-rule">
          <h2 className="section-title" id="skills-h">Skill intelligence</h2>
          <p className="small" style={{ marginTop: 0 }}>{p.hasSkillCheck ? 'Filled dots: where you are today. Outlined: what entry-level roles usually expect.'
            : 'Outlined dots are what entry-level roles usually expect. Do the skill check to see where you stand.'}</p>
          <SkillDots targets={role.skillTargets} skills={p.skills} labels={meta?.skillAreas ?? []} />
          {p.hasSkillCheck && (
            <div style={{ marginTop: 18 }}>
              <div className="label">Your skill gaps {m && <span className="caption">· readiness <Meter value={m.readiness} /></span>}</div>
              {gaps.length === 0 ? <p className="small">None in the areas Vector checks. Focus on projects.</p> : (
                <table className="data"><thead><tr><th>Area</th><th className="num">Level</th></tr></thead>
                  <tbody>{gaps.map(g => <tr key={g.area.code}><td><span className="strong">{g.area.label}</span>
                    {g.stage && <div className="small">Closed in “{g.stage}”</div>}</td><td className="num nowrap">{g.have} → {g.need}</td></tr>)}</tbody></table>
              )}
            </div>
          )}
          <div className="label" style={{ marginTop: 20 }}>Specific skills employers mention</div>
          <div className="chips">{role.skills.map(s => <Chip key={s.name} kind={s.level === 3 ? 'neutral' : 'outline'}>{s.name}</Chip>)}</div>
          <p className="small">Filled: essential. Outlined: important or useful.</p>
          {role.subjects.length > 0 && (
            <>
              <div className="label" style={{ marginTop: 18 }}>VTU subjects that feed into it</div>
              <table className="data"><tbody>{role.subjects.map(s =>
                <tr key={s.id}><td className="nowrap caption">Sem {s.semester}</td><td><span className="strong">{s.name}</span><div className="small">{s.usage}</div></td></tr>)}</tbody></table>
            </>
          )}
        </section>

        <aside className="stack" style={{ '--gap': '16px' } as CSSProperties}>
          {m && (
            <div className="rail">
              <div className="overline" style={{ marginBottom: 6 }}>Your fit</div>
              <p className="small" style={{ marginTop: 0 }}>{m.confidence.reason}</p>
              <Bullets items={m.reasons} />
              {m.concerns.map((c, i) => <div key={i} style={{ marginTop: 10 }}><Note title="Worth knowing" tone="caution">{c}</Note></div>)}
            </div>
          )}
          <div className="rail">
            <div className="overline" style={{ marginBottom: 8 }}>Related roles</div>
            <p className="small" style={{ marginTop: 0 }}>They share many skills, so it’s realistic to move between them.</p>
            {role.related.map(x => (
              <div key={x.id} className="spread hair-top" style={{ padding: '7px 0' }}>
                <Link to={`/roles/${x.id}`} className="strong"><span className="dom-dot" style={{ background: domainColor(x.domain.code) }} />{x.title}</Link>
                <span className="caption">{x.domain.label}</span>
              </div>
            ))}
          </div>
          <div className="rail">
            <div className="overline" style={{ marginBottom: 8 }}>Where this kind of role exists</div>
            <p className="body" style={{ margin: '0 0 6px' }}>{role.employers.join(', ')}.</p>
            <p className="small">{role.employersNote}</p>
            <p className="small" style={{ marginBottom: 0 }}>Editorial demand: <span className="strong">{role.demand.label}</span>. {role.demand.note}</p>
          </div>
        </aside>
      </div>
    </>
  );
}
