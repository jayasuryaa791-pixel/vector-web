import { afterEach, describe, expect, it, vi } from 'vitest';
import { api, ApiError, identity } from '../api/client';

function respond(status: number, body: unknown) {
  return vi.fn().mockResolvedValue(new Response(body === null ? null : JSON.stringify(body), { status }));
}

afterEach(() => { vi.unstubAllGlobals(); localStorage.clear(); });

describe('api client', () => {
  it('calls the documented endpoint with JSON and returns the parsed body', async () => {
    const f = respond(201, { id: 'a'.repeat(32), name: 'A' });
    vi.stubGlobal('fetch', f);
    const p = await api.createProfile('A', 'CSE', 3);
    expect(p.id).toBe('a'.repeat(32));
    const [url, init] = f.mock.calls[0];
    expect(url).toBe('/api/v1/profiles');
    expect(init.method).toBe('POST');
    expect(init.headers['Content-Type']).toBe('application/json');
    expect(JSON.parse(init.body)).toEqual({ name: 'A', branch: 'CSE', semester: 3 });
  });

  it('sends assessment answers as option indices only', async () => {
    const f = respond(200, { profile: {} });
    vi.stubGlobal('fetch', f);
    await api.submit('b'.repeat(32), 'full', { 'sc-1': 2, 'ws-1': 0 });
    expect(JSON.parse(f.mock.calls[0][1].body)).toEqual({ mode: 'full', answers: { 'sc-1': 2, 'ws-1': 0 } });
  });

  it('turns API errors into ApiError with code and message', async () => {
    vi.stubGlobal('fetch', respond(409, { error: { code: 'too_many_roadmaps', message: 'You can follow up to 3 roadmaps.' } }));
    const e = await api.follow('c'.repeat(32), 'cloud').catch(x => x);
    expect(e).toBeInstanceOf(ApiError);
    expect(e.status).toBe(409);
    expect(e.code).toBe('too_many_roadmaps');
    expect(e.message).toContain('up to 3');
  });

  it('reports a network failure as status 0 with a clear message', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));
    const e = await api.meta().catch(x => x);
    expect(e.isNetwork).toBe(true);
    expect(e.message).toMatch(/backend is running/);
  });

  it('handles a server error without a JSON body', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('<html>proxy error</html>', { status: 502 })));
    const e = await api.meta().catch(x => x);
    expect(e.status).toBe(502);
    expect(e.message).toMatch(/server had a problem/);
  });

  it('escapes path segments', async () => {
    const f = respond(200, {});
    vi.stubGlobal('fetch', f);
    await api.role('../x', 'd'.repeat(32));
    expect(f.mock.calls[0][0]).toBe('/api/v1/roles/..%2Fx?profileId=' + 'd'.repeat(32));
  });
});

describe('identity', () => {
  it('stores a valid id and ignores malformed ones', () => {
    identity.set('e'.repeat(32));
    expect(identity.get()).toBe('e'.repeat(32));
    localStorage.setItem('vector.profileId', '../../etc');
    expect(identity.get()).toBeNull();
    identity.clear();
    expect(identity.get()).toBeNull();
  });
});
