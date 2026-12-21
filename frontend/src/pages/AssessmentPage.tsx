import { useEffect, useMemo, useState, type CSSProperties } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api/client';
import type { Answer, Question } from '../api/types';
import { useProfile, useStudent } from '../profile';
import { useAsync } from '../lib/useAsync';
import { ErrorState, InlineError, Loading } from '../components/States';
import { Note, PageHead, Progress } from '../components/ui';
import { formatDate } from '../lib/domain';

export function AssessmentIntro() {
  const p = useStudent();
  const q = useAsync(() => api.questions(p.id, 'full'), [p.id]);
  if (q.loading) return <Loading label="Preparing your questions" />;
  if (q.error) return <ErrorState error={q.error} onRetry={q.reload} />;
  const qs = q.data!;
  const sections = countSections(qs.questions.map(x => x.category));
  return (
    <>
      <PageHead title="What kind of work pulls you in?" lead={`${qs.count} questions about real situations, how you like to work, the subjects you’ve studied and the time you have. About ${Math.max(2, Math.round(qs.count / 3))} minutes. There are no right answers.`}
        actions={<>{p.hasAssessment && <Link className="btn btn-ghost" to="/results">Back to my results ({formatDate(p.assessedOn)})</Link>}
          <Link className="btn btn-primary" to="/assessment/take">{p.hasAssessment ? 'Retake the assessment' : 'Start'}</Link></>} />
      <div className="grid g-main-rail">
        <div className="grid g-3" style={{ gap: 32 }}>
          <Point title="Situations, not personality">You’ll pick what you’d actually do in scenarios like a crashed fest site or choosing a mini-project.</Point>
          <Point title="Skills come separately">After your results, an optional 2-minute skill check sets where your roadmap starts. Skills never lower a match, so beginners aren’t steered away from anything.</Point>
          <Point title="Results with reasons">Each suggestion says why it fits, what might not suit you, which skills are missing and how confident the result is.</Point>
        </div>
        <aside className="rail">
          <div className="overline" style={{ marginBottom: 8 }}>What you’ll be asked</div>
          <ul className="sections">{sections.map(([c, n]) => <li key={c}><span>{c}</span><span className="caption">{n}</span></li>)}</ul>
          <div style={{ marginTop: 16 }}><Note title="What this is not" tone="caution">{qs.notice}</Note></div>
        </aside>
      </div>
    </>
  );
}

function countSections(cats: string[]): [string, number][] {
  const m = new Map<string, number>();
  for (const c of cats) { const k = c.startsWith('Your subjects') ? 'Your subjects' : c; m.set(k, (m.get(k) ?? 0) + 1); }
  return [...m.entries()];
}

function Point({ title, children }: { title: string; children: React.ReactNode }) {
  return <div className="hair-top" style={{ paddingTop: 14 }}><h3 className="display" style={{ fontSize: 17, marginBottom: 6 }}>{title}</h3><p className="small" style={{ margin: 0 }}>{children}</p></div>;
}

function draftKey(id: string, mode: string) { return `vector.draft.${id}.${mode}`; }

export function AssessmentTake() {
  const p = useStudent();
  const { setProfile } = useProfile();
  const [params] = useSearchParams();
  const mode = params.get('mode') === 'skills' ? 'skills' : 'full';
  const backTo = mode === 'skills' ? (params.get('from') === 'results' ? '/results' : '/roadmap') : '/assessment';
  const navigate = useNavigate();
  const q = useAsync(() => api.questions(p.id, mode), [p.id, mode]);
  const [answers, setAnswers] = useState<Record<string, Answer>>(() => {
    try { return JSON.parse(sessionStorage.getItem(draftKey(p.id, mode)) ?? '{}'); } catch { return {}; }
  });
  const [index, setIndex] = useState(0);
  const [submitError, setSubmitError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);
  const questions = useMemo(() => q.data?.questions ?? [], [q.data]);

  useEffect(() => {
    if (questions.length) {
      const first = questions.findIndex(x => !isAnswered(answers[x.id]));
      setIndex(first === -1 ? questions.length - 1 : first);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [questions]);
  useEffect(() => {
    try { sessionStorage.setItem(draftKey(p.id, mode), JSON.stringify(answers)); } catch { /* ignore */ }
  }, [answers, p.id, mode]);

  const question = questions[index];
  // Keyboard: 1–5 choose an option, Enter goes on.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (!question || e.target instanceof HTMLInputElement || e.metaKey || e.ctrlKey || e.altKey) return;
      const n = Number(e.key);
      if (n >= 1 && n <= question.options.length) setAnswers(a => ({ ...a, [question.id]: choose(question, a[question.id], n - 1) }));
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [question]);

  if (q.loading) return <Loading label="Loading questions" />;
  if (q.error) return <ErrorState error={q.error} onRetry={q.reload} />;
  const chosen = answers[question.id];
  const picked = chosenIndexes(chosen);
  const max = question.maxChoices ?? 1;
  const multi = max > 1;
  const last = index === questions.length - 1;
  const answered = questions.filter(x => isAnswered(answers[x.id])).length;
  const sections = countSections(questions.map(x => x.category));
  const sectionOf = (c: string) => (c.startsWith('Your subjects') ? 'Your subjects' : c);

  async function finish() {
    setBusy(true);
    setSubmitError(null);
    try {
      const valid: Record<string, Answer> = {};
      for (const x of questions) {
        const ix = chosenIndexes(answers[x.id]);
        valid[x.id] = (x.maxChoices ?? 1) > 1 ? ix : ix[0];
      }
      const res = await api.submit(p.id, mode, valid);
      sessionStorage.removeItem(draftKey(p.id, mode));
      setProfile(res.profile);
      navigate(mode === 'skills' ? backTo : '/results', { replace: true });
    } catch (e) {
      setSubmitError(e);
    } finally {
      setBusy(false);
    }
  }

  const long = question.options.some(o => o.text.length > 70) || question.options.length <= 3;
  return (
    <div className="quiz">
      <section aria-label="Question">
        <div className="spread">
          <span className="overline">{mode === 'skills' ? 'Skill check · ' : ''}{question.category}</span>
          <span className="caption">Question {index + 1} of {questions.length}</span>
        </div>
        <div style={{ margin: '10px 0 28px' }}><Progress value={(index + 1) / questions.length} height={3} /></div>
        <h1 className="question-prompt">{question.prompt}</h1>
        {question.hint && <p className="muted" style={{ margin: 0, maxWidth: '75ch' }}>{question.hint}</p>}
        {multi && <p className="caption" style={{ margin: '8px 0 0' }} aria-live="polite">
          {picked.length === 0 ? `Choose up to ${max}.` : `${picked.length} of ${max} chosen.`}
          {picked.length >= max && !picked.includes(question.exclusiveOption ?? -1) ? ' Unselect one to change your choice.' : ''}</p>}
        <div role={multi ? 'group' : 'radiogroup'} aria-label={question.prompt} className={`options ${long ? 'single' : ''}`}>
          {question.options.map(o => {
            const on = picked.includes(o.index);
            const full = multi && !on && picked.length >= max && o.index !== question.exclusiveOption
              && !picked.includes(question.exclusiveOption ?? -1);
            return (
              <button key={o.index} type="button" role={multi ? 'checkbox' : 'radio'} aria-checked={on} className="option"
                disabled={full} onClick={() => setAnswers(a => ({ ...a, [question.id]: choose(question, a[question.id], o.index) }))}>
                {o.text}<kbd aria-hidden="true">{o.index + 1}</kbd>
              </button>
            );
          })}
        </div>
        <div style={{ marginTop: 14 }}><InlineError error={submitError} /></div>
        <div className="spread" style={{ marginTop: 22, maxWidth: long ? 760 : undefined }}>
          <button className="btn btn-secondary" disabled={index === 0} onClick={() => setIndex(i => i - 1)}>Back</button>
          <div className="row">
            <Link className="btn btn-ghost" to={backTo}>Save and leave</Link>
            {last
              ? <button className="btn btn-primary" disabled={!isAnswered(chosen) || busy} onClick={finish}>
                  {busy ? 'Scoring…' : mode === 'skills' ? 'Save' : 'See my results'}</button>
              : <button className="btn btn-primary" disabled={!isAnswered(chosen)} onClick={() => setIndex(i => i + 1)}>Next</button>}
          </div>
        </div>
        <p className="caption" style={{ marginTop: 14 }}>Tip: press 1–{question.options.length} to {multi ? 'select or unselect' : 'choose'}.</p>
      </section>
      <aside className="rail sticky" aria-label="Progress">
        <div className="spread"><span className="overline">Progress</span><span className="caption">{answered} of {questions.length} answered</span></div>
        <ul className="sections" style={{ '--x': 0 } as CSSProperties}>
          {sections.map(([c, n]) => {
            const qsIn = questions.filter(x => sectionOf(x.category) === c);
            const done = qsIn.filter(x => isAnswered(answers[x.id])).length;
            const current = sectionOf(question.category) === c;
            return <li key={c} className={current ? 'current' : done === n ? 'done' : ''}><span>{c}</span><span className="caption">{done}/{n}</span></li>;
          })}
        </ul>
        <p className="small" style={{ marginTop: 14 }}>Your answers are saved in this tab as you go, and scored by the Vector server when you finish.</p>
      </aside>
    </div>
  );
}

/** Indexes chosen for a question; drafts saved before multi-choice existed hold a single number. */
export function chosenIndexes(a: Answer | undefined): number[] {
  if (a === undefined || a === null) return [];
  return Array.isArray(a) ? a : [a];
}

export function isAnswered(a: Answer | undefined): boolean {
  return chosenIndexes(a).length > 0;
}

/**
 * The answer after clicking option `index`. Single-choice questions replace the answer.
 * Multi-choice questions toggle the option, up to `maxChoices`; the exclusive option
 * ("None of these stood out") clears the others, and choosing another option clears it.
 */
export function choose(q: Question, current: Answer | undefined, index: number): Answer {
  const max = q.maxChoices ?? 1;
  if (max <= 1) return index;
  const picked = chosenIndexes(current);
  if (picked.includes(index)) return picked.filter(i => i !== index);
  if (index === q.exclusiveOption) return [index];
  const rest = picked.filter(i => i !== q.exclusiveOption);
  return rest.length >= max ? rest : [...rest, index];
}
