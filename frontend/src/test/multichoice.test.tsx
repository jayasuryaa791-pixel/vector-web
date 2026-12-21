import { afterEach, describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AssessmentTake, choose, chosenIndexes } from '../pages/AssessmentPage';
import { ResultsPage } from '../pages/ResultsPage';
import { ProfileProvider } from '../profile';
import { RequireProfile } from '../App';
import type { Question } from '../api/types';

const ID = 'e'.repeat(32);
const profile = { id: ID, name: 'T', branch: { code: 'CSE', label: 'CSE', fullName: 'CS', computing: true }, semester: 4, weeklyHours: 6,
  hasAssessment: false, assessedOn: null, hasSkillCheck: false, skills: {}, traits: {}, trackedRoles: [], savedOpportunities: [], recentResources: [] };
const subjects: Question = { id: 'subjects-enjoyed', type: 'subjectPreference', category: 'Your subjects', prompt: 'Which subjects have you enjoyed studying so far?',
  hint: '', maxChoices: 3, exclusiveOption: 4,
  options: ['DSA', 'DBMS', 'OS', 'Maths', 'None of these stood out'].map((text, index) => ({ index, text })) };

afterEach(() => { vi.unstubAllGlobals(); localStorage.clear(); sessionStorage.clear(); });

function fakeServer(questions: unknown, extra: (url: string) => Response | null = () => null) {
  const calls: { url: string; body?: string }[] = [];
  vi.stubGlobal('fetch', vi.fn(async (url: string, init?: RequestInit) => {
    calls.push({ url, body: init?.body as string | undefined });
    const r = extra(url);
    if (r) return r;
    if (url.endsWith('/meta')) return new Response(JSON.stringify({ branches: [], workTraits: [], skillAreas: [] }));
    if (url.includes('/assessment?')) return new Response(JSON.stringify(questions));
    if (url.endsWith('/assessment')) return new Response(JSON.stringify({ profile: { ...profile, hasAssessment: true } }));
    return new Response(JSON.stringify(profile));
  }));
  return calls;
}

describe('choose()', () => {
  it('replaces the answer for single-choice questions', () => {
    const single: Question = { ...subjects, maxChoices: 1, exclusiveOption: null };
    expect(choose(single, 2, 0)).toBe(0);
  });
  it('toggles up to three subjects and keeps "None" on its own', () => {
    let a = choose(subjects, undefined, 0);
    a = choose(subjects, a, 2);
    a = choose(subjects, a, 3);
    expect(a).toEqual([0, 2, 3]);
    expect(choose(subjects, a, 1)).toEqual([0, 2, 3]);       // a fourth pick is ignored
    expect(choose(subjects, a, 2)).toEqual([0, 3]);          // picking again unselects
    expect(choose(subjects, a, 4)).toEqual([4]);             // "None" clears the others
    expect(choose(subjects, [4], 1)).toEqual([1]);           // a subject clears "None"
  });
  it('reads drafts saved as a single number', () => {
    expect(chosenIndexes(2)).toEqual([2]);
    expect(chosenIndexes(undefined)).toEqual([]);
  });
});

describe('Subject question in the assessment', () => {
  it('lets the student pick up to three subjects and submits them as a list', async () => {
    localStorage.setItem('vector.profileId', ID);
    const calls = fakeServer({ mode: 'full', count: 1, notice: '', questions: [subjects] });
    render(<MemoryRouter initialEntries={['/assessment/take']}><ProfileProvider>
      <Routes><Route path="/assessment/take" element={<RequireProfile><AssessmentTake /></RequireProfile>} /><Route path="/results" element={<p>results page</p>} /></Routes>
    </ProfileProvider></MemoryRouter>);
    await screen.findByText('Which subjects have you enjoyed studying so far?');
    expect(screen.getByText('Choose up to 3.')).toBeInTheDocument();
    const box = (name: string) => screen.getByRole('checkbox', { name });
    await userEvent.click(box('DSA'));
    await userEvent.click(box('OS'));
    await userEvent.click(box('Maths'));
    expect(screen.getByText(/3 of 3 chosen/)).toBeInTheDocument();
    expect(box('DBMS')).toBeDisabled();
    await userEvent.click(box('None of these stood out'));
    expect(box('DSA')).toHaveAttribute('aria-checked', 'false');
    expect(box('None of these stood out')).toHaveAttribute('aria-checked', 'true');
    await userEvent.click(box('DBMS'));
    await userEvent.click(box('OS'));
    await userEvent.click(screen.getByRole('button', { name: 'See my results' }));
    await screen.findByText('results page');
    const submit = calls.find(c => c.url === `/api/v1/profiles/${ID}/assessment`);
    expect(JSON.parse(submit!.body!)).toEqual({ mode: 'full', answers: { 'subjects-enjoyed': [1, 2] } });
  });
});

describe('Skill check on the Results page', () => {
  const match = { role: { id: 'backend', title: 'Backend Engineer', domain: { code: 'SOFTWARE', label: 'Software Engineering' } }, score: 0.8,
    band: { code: 'STRONG', label: 'Strong fit' }, confidence: { code: 'MEDIUM', label: 'Medium confidence', advice: '', reason: 'Because.' },
    reasons: ['A reason'], concerns: [], gaps: [], readiness: 0, alternatives: [] };
  const recs = (url: string) => url.endsWith('/recommendations')
    ? new Response(JSON.stringify({ assessed: true, assessedOn: '2026-12-21', recommendations: [match] })) : null;

  function renderResults(p: object) {
    localStorage.setItem('vector.profileId', ID);
    fakeServer({}, url => recs(url) ?? (url.endsWith(`/profiles/${ID}`) ? new Response(JSON.stringify(p)) : null));
    render(<MemoryRouter initialEntries={['/results']}><ProfileProvider>
      <Routes><Route path="/results" element={<RequireProfile><ResultsPage /></RequireProfile>} /></Routes>
    </ProfileProvider></MemoryRouter>);
  }

  it('invites students without a skill check to take it, without calling results incomplete', async () => {
    renderResults({ ...profile, hasAssessment: true, assessedOn: '2026-12-21' });
    expect(await screen.findByRole('heading', { name: 'Add a quick skill check to personalise your plan' })).toBeInTheDocument();
    expect(screen.getByText(/Your role matches are ready as they are/)).toBeInTheDocument();
    const links = screen.getAllByRole('link', { name: 'Take the skill check' });
    expect(links.length).toBeGreaterThan(0);
    links.forEach(l => expect(l).toHaveAttribute('href', '/assessment/take?mode=skills&from=results'));
    expect(screen.getByText('Readiness: shown after the skill check')).toBeInTheDocument();
  });

  it('shows skill levels instead once the skill check is done', async () => {
    renderResults({ ...profile, hasAssessment: true, assessedOn: '2026-12-21', hasSkillCheck: true, skills: { PROGRAMMING: 2 } });
    await screen.findByRole('heading', { name: 'Backend Engineer' });
    expect(screen.queryByRole('heading', { name: 'Add a quick skill check to personalise your plan' })).toBeNull();
    expect(screen.getByText('Entry-level readiness')).toBeInTheDocument();
  });
});
