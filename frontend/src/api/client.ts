import type {
  Answer, Meta, Profile, QuestionSet, Recommendations, Match, RoleDetail, Roadmap, RoadmapList,
  RoleListItem, OpportunityList, Market, SubjectInfo, ImportOutcome,
} from './types';

/** An error returned by the API, or a network failure (status 0). */
export class ApiError extends Error {
  constructor(public status: number, public code: string, message: string) {
    super(message);
    this.name = 'ApiError';
  }
  get isNetwork() { return this.status === 0; }
  get isNotFound() { return this.status === 404; }
}

const BASE = '/api/v1';

async function request<T>(method: string, path: string, body?: unknown, raw?: { text: string; type: string; headers: Record<string, string> }): Promise<T> {
  let res: Response;
  try {
    res = await fetch(BASE + path, raw ? {
      method, headers: { Accept: 'application/json', 'Content-Type': raw.type, ...raw.headers }, body: raw.text,
    } : {
      method,
      headers: body === undefined ? { Accept: 'application/json' }
        : { Accept: 'application/json', 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, 'network', "Can't reach the Vector server. Check that the backend is running, then try again.");
  }
  if (res.status === 204) return undefined as T;
  let data: unknown = null;
  const text = await res.text();
  if (text) {
    try { data = JSON.parse(text); } catch { data = null; }
  }
  if (!res.ok) {
    const err = (data as { error?: { code?: string; message?: string } } | null)?.error;
    throw new ApiError(res.status, err?.code ?? 'http_' + res.status,
      err?.message ?? (res.status >= 500 ? 'The server had a problem. Please try again.' : 'Request failed.'));
  }
  return data as T;
}

const enc = encodeURIComponent;

export const api = {
  meta: () => request<Meta>('GET', '/meta'),
  createProfile: (name: string, branch: string, semester: number) =>
    request<Profile>('POST', '/profiles', { name, branch, semester }),
  profile: (id: string) => request<Profile>('GET', `/profiles/${enc(id)}`),
  updateProfile: (id: string, patch: Partial<{ name: string; branch: string; semester: number; weeklyHours: number }>) =>
    request<Profile>('PATCH', `/profiles/${enc(id)}`, patch),
  questions: (id: string, mode: 'full' | 'skills') =>
    request<QuestionSet>('GET', `/profiles/${enc(id)}/assessment?mode=${mode}`),
  submit: (id: string, mode: 'full' | 'skills', answers: Record<string, Answer>) =>
    request<{ profile: Profile; recommendations?: Match[] }>('POST', `/profiles/${enc(id)}/assessment`, { mode, answers }),
  recommendations: (id: string) => request<Recommendations>('GET', `/profiles/${enc(id)}/recommendations`),
  role: (roleId: string, profileId?: string) =>
    request<RoleDetail>('GET', `/roles/${enc(roleId)}` + (profileId ? `?profileId=${enc(profileId)}` : '')),
  roadmaps: (id: string) => request<RoadmapList>('GET', `/profiles/${enc(id)}/roadmaps`),
  follow: (id: string, roleId: string) => request<RoadmapList>('POST', `/profiles/${enc(id)}/roadmaps`, { roleId }),
  unfollow: (id: string, roleId: string) => request<RoadmapList>('DELETE', `/profiles/${enc(id)}/roadmaps/${enc(roleId)}`),
  roadmap: (id: string, roleId: string) => request<Roadmap>('GET', `/profiles/${enc(id)}/roadmaps/${enc(roleId)}`),
  setStage: (id: string, stageId: string, done: boolean) =>
    request<{ stageId: string; done: boolean }>('PUT', `/profiles/${enc(id)}/stages/${enc(stageId)}`, { done }),
  setCriterion: (id: string, stageId: string, index: number, ticked: boolean) =>
    request<{ ticked: boolean }>('PUT', `/profiles/${enc(id)}/criteria/${enc(stageId)}/${index}`, { ticked }),
  resourceOpened: (id: string, resourceId: string) =>
    request<unknown>('POST', `/profiles/${enc(id)}/resources/${enc(resourceId)}/opened`),
  roles: () => request<{ roles: RoleListItem[] }>('GET', '/roles'),
  opportunities: (profileId: string, includeDemo: boolean) =>
    request<OpportunityList>('GET', `/opportunities?profileId=${enc(profileId)}&includeDemo=${includeDemo}`),
  setSaved: (id: string, opportunityId: string, saved: boolean) =>
    request<{ saved: boolean }>('PUT', `/profiles/${enc(id)}/saved/${enc(opportunityId)}`, { saved }),
  market: (demo: boolean) => request<Market>('GET', `/market?demo=${demo}`),
  subjects: (branch: string, semester: number) =>
    request<{ subjects: SubjectInfo[] }>('GET', `/subjects?branch=${enc(branch)}&semester=${semester}`),
  /** The curator token is typed by the curator, kept in memory for the request, and never stored. */
  curatorImport: (token: string, csv: string) =>
    request<ImportOutcome>('POST', '/curator/import', undefined, { text: csv, type: 'text/csv', headers: { 'X-Curator-Token': token } }),
  curatorReset: (token: string) =>
    request<void>('POST', '/curator/reset', undefined, { text: '', type: 'text/plain', headers: { 'X-Curator-Token': token } }),
};

/**
 * PROTOTYPE identity: the profile id lives in this browser's localStorage.
 * There is no login; anyone with the id can use the profile.
 */
const KEY = 'vector.profileId';
export const identity = {
  get: (): string | null => {
    try {
      const v = localStorage.getItem(KEY);
      return v && /^[0-9a-f]{32}$/.test(v) ? v : null;
    } catch { return null; }
  },
  set: (id: string) => { try { localStorage.setItem(KEY, id); } catch { /* storage unavailable */ } },
  clear: () => { try { localStorage.removeItem(KEY); } catch { /* storage unavailable */ } },
};
