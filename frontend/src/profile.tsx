import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { api, ApiError, identity } from './api/client';
import type { Meta, Profile } from './api/types';

interface ProfileState {
  profile: Profile | null;
  meta: Meta | null;
  status: 'loading' | 'ready' | 'none' | 'error';
  error: unknown;
  setProfile: (p: Profile) => void;
  refresh: () => Promise<void>;
  forget: () => void;
  retry: () => void;
}

const Ctx = createContext<ProfileState | null>(null);

export function ProfileProvider({ children }: { children: ReactNode }) {
  const [profile, setProfileState] = useState<Profile | null>(null);
  const [meta, setMeta] = useState<Meta | null>(null);
  const [status, setStatus] = useState<ProfileState['status']>('loading');
  const [error, setError] = useState<unknown>(null);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let alive = true;
    setStatus('loading');
    (async () => {
      try {
        const m = await api.meta();
        if (!alive) return;
        setMeta(m);
        const id = identity.get();
        if (!id) { setStatus('none'); return; }
        try {
          const p = await api.profile(id);
          if (alive) { setProfileState(p); setStatus('ready'); }
        } catch (e) {
          if (e instanceof ApiError && e.isNotFound) { identity.clear(); if (alive) setStatus('none'); }
          else throw e;
        }
      } catch (e) {
        if (alive) { setError(e); setStatus('error'); }
      }
    })();
    return () => { alive = false; };
  }, [attempt]);

  const setProfile = useCallback((p: Profile) => {
    identity.set(p.id);
    setProfileState(p);
    setStatus('ready');
  }, []);

  const refresh = useCallback(async () => {
    const id = identity.get();
    if (id) setProfileState(await api.profile(id));
  }, []);

  const forget = useCallback(() => {
    identity.clear();
    setProfileState(null);
    setStatus('none');
  }, []);

  return (
    <Ctx.Provider value={{ profile, meta, status, error, setProfile, refresh, forget, retry: () => setAttempt(a => a + 1) }}>
      {children}
    </Ctx.Provider>
  );
}

export function useProfile(): ProfileState {
  const v = useContext(Ctx);
  if (!v) throw new Error('useProfile must be inside ProfileProvider');
  return v;
}

/** For pages that need a profile: guaranteed non-null once rendered inside RequireProfile. */
export function useStudent(): Profile {
  const { profile } = useProfile();
  if (!profile) throw new Error('No profile');
  return profile;
}
