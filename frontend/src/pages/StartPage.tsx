import { useState, type FormEvent } from 'react';
import { Navigate } from 'react-router-dom';
import { api, ApiError } from '../api/client';
import { useProfile } from '../profile';
import { ErrorState, InlineError, Loading } from '../components/States';
import { Note } from '../components/ui';

export function StartPage() {
  const { meta, status, error, retry, setProfile } = useProfile();
  const [name, setName] = useState('');
  const [branch, setBranch] = useState('');
  const [semester, setSemester] = useState('');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [serverError, setServerError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);
  const [created, setCreated] = useState(false);

  if (status === 'loading') return <Loading label="Connecting to Vector" />;
  if (status === 'error' || !meta) return <ErrorState error={error} onRetry={retry} />;
  if (created) return <Navigate to="/assessment" replace />;
  if (status === 'ready') return <Navigate to="/" replace />;

  async function submit(e: FormEvent) {
    e.preventDefault();
    const errs: Record<string, string> = {};
    if (!name.trim()) errs.name = 'Please enter your name.';
    if (!branch) errs.branch = 'Choose your branch.';
    if (!semester) errs.semester = 'Choose your semester.';
    setFieldErrors(errs);
    setServerError(null);
    if (Object.keys(errs).length) return;
    setBusy(true);
    try {
      const p = await api.createProfile(name, branch, Number(semester));
      setCreated(true);
      setProfile(p);
    } catch (err) {
      if (err instanceof ApiError && err.code === 'invalid_name') setFieldErrors({ name: err.message });
      else setServerError(err);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="start">
      <section>
        <div className="overline" style={{ marginBottom: 12 }}>Career direction for VTU engineering students</div>
        <h1 className="page-title" style={{ fontSize: 40, maxWidth: '16ch' }}>Find the role behind “software engineer”.</h1>
        <p className="lead" style={{ marginTop: 14, maxWidth: '62ch' }}>Vector maps thirteen distinct engineering roles, shows which ones match the kind of work you enjoy,
          explains why, and gives you a checked, semester-paced learning route for the one you choose.</p>
        <div className="start-points">
          <div><h3>Evidence, not a quiz score</h3><p className="small">Scenario and work-style questions are matched to what each role actually involves, with reasons and an honest confidence level.</p></div>
          <div><h3>Roadmaps with real resources</h3><p className="small">Seventy stages with concepts, projects, completion criteria and 97 resources checked on 15 Dec 2026.</p></div>
          <div><h3>Verified opportunities</h3><p className="small">Programmes checked on their official pages. No invented job postings or market statistics.</p></div>
        </div>
      </section>
      <form onSubmit={submit} noValidate className="rail stack" style={{ '--gap': '14px', padding: 26 } as React.CSSProperties} aria-label="Create your profile">
        <h2 className="section-title" style={{ fontSize: 20 }}>Create your profile</h2>
        <div className="field">
          <label htmlFor="name">Your name</label>
          <input id="name" value={name} onChange={e => setName(e.target.value)} autoComplete="given-name"
            aria-invalid={!!fieldErrors.name} aria-describedby={fieldErrors.name ? 'name-err' : undefined} />
          {fieldErrors.name && <span id="name-err" className="field-error">{fieldErrors.name}</span>}
        </div>
        <div className="field">
          <label htmlFor="branch">Branch</label>
          <select id="branch" value={branch} onChange={e => setBranch(e.target.value)} aria-invalid={!!fieldErrors.branch}>
            <option value="">Choose…</option>
            {meta.branches.map(b => <option key={b.code} value={b.code}>{b.label} · {b.fullName}</option>)}
          </select>
          {fieldErrors.branch && <span className="field-error">{fieldErrors.branch}</span>}
        </div>
        <div className="field">
          <label htmlFor="semester">Semester</label>
          <select id="semester" value={semester} onChange={e => setSemester(e.target.value)} aria-invalid={!!fieldErrors.semester}>
            <option value="">Choose…</option>
            {[1, 2, 3, 4, 5, 6, 7, 8].map(s => <option key={s} value={s}>Semester {s}</option>)}
          </select>
          {fieldErrors.semester && <span className="field-error">{fieldErrors.semester}</span>}
        </div>
        <InlineError error={serverError} />
        <button className="btn btn-primary" type="submit" disabled={busy} style={{ width: '100%', minHeight: 40 }}>{busy ? 'Creating…' : 'Create my profile'}</button>
        <Note title="Prototype" tone="blue">There’s no login yet. Your profile is linked to this browser only, and anyone with its id could open it. Don’t enter anything private.</Note>
      </form>
    </div>
  );
}
