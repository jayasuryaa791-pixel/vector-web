import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api/client';
import { useProfile, useStudent } from '../profile';
import { InlineError } from '../components/States';
import { Note, PageHead } from '../components/ui';
import { formatDate } from '../lib/domain';
import { useToast } from '../components/Shell';

export function ProfilePage() {
  const p = useStudent();
  const { meta, setProfile, forget } = useProfile();
  const toast = useToast();
  const navigate = useNavigate();
  const [name, setName] = useState(p.name);
  const [branch, setBranch] = useState(p.branch.code);
  const [semester, setSemester] = useState(String(p.semester));
  const [hours, setHours] = useState(String(p.weeklyHours));
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);

  async function save(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const updated = await api.updateProfile(p.id, { name, branch, semester: Number(semester), weeklyHours: Number(hours) });
      setProfile(updated);
      toast('Profile saved');
    } catch (err) { setError(err); } finally { setBusy(false); }
  }
  const input = { font: 'inherit' };

  return (
    <>
      <PageHead title="Profile" lead="Your details shape which subjects you’re asked about and how your roadmaps are paced." />
      <div className="grid g-main-rail" style={{ maxWidth: 1200 }}>
        <form onSubmit={save} className="stack" style={{ '--gap': '16px', maxWidth: 640 } as React.CSSProperties} aria-label="Edit profile">
          <div className="field"><label htmlFor="pname">Name</label><input id="pname" style={input} value={name} onChange={e => setName(e.target.value)} /></div>
          <div className="grid g-3" style={{ gap: 16 }}>
            <div className="field"><label htmlFor="pbranch">Branch</label>
              <select id="pbranch" value={branch} onChange={e => setBranch(e.target.value)}>{(meta?.branches ?? []).map(b => <option key={b.code} value={b.code}>{b.label}</option>)}</select></div>
            <div className="field"><label htmlFor="psem">Semester</label>
              <select id="psem" value={semester} onChange={e => setSemester(e.target.value)}>{[1, 2, 3, 4, 5, 6, 7, 8].map(s => <option key={s} value={s}>{s}</option>)}</select></div>
            <div className="field"><label htmlFor="phours">Hours a week</label>
              <input id="phours" type="number" min={1} max={40} value={hours} onChange={e => setHours(e.target.value)} /></div>
          </div>
          <InlineError error={error} />
          <div className="row"><button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save changes'}</button>
            <Link className="btn btn-ghost" to="/assessment/take?mode=skills">Update skill check</Link></div>
          <p className="small">Changing branch or semester changes which subject questions appear the next time you take the assessment.</p>
        </form>
        <aside className="rail">
          <div className="overline" style={{ marginBottom: 6 }}>Stored for this profile</div>
          <ul className="bullets small">
            <li>Assessment: {p.hasAssessment ? `taken ${formatDate(p.assessedOn)}` : 'not taken'}</li>
            <li>Roadmaps followed: {p.trackedRoles.length}</li>
            <li>Saved opportunities: {p.savedOpportunities.length}</li>
          </ul>
          <div style={{ marginTop: 12 }}><Note title="Prototype" tone="blue">There’s no login. This profile is linked to this browser by a random id.</Note></div>
          <button className="btn btn-ghost" style={{ marginTop: 12 }} onClick={() => { forget(); navigate('/start'); }}>Start a new profile on this device</button>
        </aside>
      </div>
    </>
  );
}
