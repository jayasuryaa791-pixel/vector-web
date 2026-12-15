import { afterEach, describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AssessmentTake } from '../pages/AssessmentPage';
import { ProfileProvider } from '../profile';
import { RequireProfile } from '../App';

// The page talks to fetch; here fetch is replaced by a tiny fake server so the
// component's behaviour can be checked in isolation. The real API is exercised by e2e/flow_test.py.
const ID = 'f'.repeat(32);
const profile = { id: ID, name: 'T', branch: { code: 'CSE', label: 'CSE', fullName: 'CS', computing: true }, semester: 1, weeklyHours: 6,
  hasAssessment: false, assessedOn: null, hasSkillCheck: false, skills: {}, traits: {}, trackedRoles: [], savedOpportunities: [], recentResources: [] };
const questions = { mode: 'full', count: 2, notice: '', questions: [
  { id: 'q1', type: 'scenario', category: 'Scenario', prompt: 'First?', hint: '', options: [{ index: 0, text: 'A' }, { index: 1, text: 'B' }] },
  { id: 'q2', type: 'workStyle', category: 'Work style', prompt: 'Second?', hint: '', options: [{ index: 0, text: 'C' }, { index: 1, text: 'D' }] } ] };

afterEach(() => { vi.unstubAllGlobals(); localStorage.clear(); sessionStorage.clear(); });

describe('AssessmentTake', () => {
  it('requires an answer before moving on, and submits indices to the API', async () => {
    localStorage.setItem('vector.profileId', ID);
    const calls: { url: string; body?: string }[] = [];
    vi.stubGlobal('fetch', vi.fn(async (url: string, init?: RequestInit) => {
      calls.push({ url, body: init?.body as string | undefined });
      if (url.endsWith('/meta')) return new Response(JSON.stringify({ branches: [], workTraits: [], skillAreas: [] }));
      if (url.includes('/assessment?')) return new Response(JSON.stringify(questions));
      if (url.endsWith('/assessment')) return new Response(JSON.stringify({ profile: { ...profile, hasAssessment: true } }));
      return new Response(JSON.stringify(profile));
    }));
    render(<MemoryRouter initialEntries={['/assessment/take']}><ProfileProvider>
      <Routes><Route path="/assessment/take" element={<RequireProfile><AssessmentTake /></RequireProfile>} /><Route path="/results" element={<p>results page</p>} /></Routes>
    </ProfileProvider></MemoryRouter>);
    await screen.findByText('First?');
    expect(screen.getByRole('button', { name: 'Next' })).toBeDisabled();
    await userEvent.click(screen.getByRole('radio', { name: 'B' }));
    expect(screen.getByRole('radio', { name: 'B' })).toHaveAttribute('aria-checked', 'true');
    await userEvent.click(screen.getByRole('button', { name: 'Next' }));
    await screen.findByText('Second?');
    await userEvent.click(screen.getByRole('radio', { name: 'C' }));
    await userEvent.click(screen.getByRole('button', { name: 'See my results' }));
    await screen.findByText('results page');
    const submit = calls.find(c => c.url === `/api/v1/profiles/${ID}/assessment`);
    expect(JSON.parse(submit!.body!)).toEqual({ mode: 'full', answers: { q1: 1, q2: 0 } });
    await waitFor(() => expect(sessionStorage.getItem(`vector.draft.${ID}.full`)).toBeNull());
  });
});
