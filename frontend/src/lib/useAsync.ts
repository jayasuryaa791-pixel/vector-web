import { useCallback, useEffect, useRef, useState } from 'react';

export interface AsyncState<T> {
  data: T | undefined;
  error: unknown;
  loading: boolean;
  reload: () => void;
  setData: (d: T) => void;
}

/** Runs an async loader whenever its dependencies change. Ignores results from stale runs. */
export function useAsync<T>(load: () => Promise<T>, deps: unknown[]): AsyncState<T> {
  const [data, setData] = useState<T>();
  const [error, setError] = useState<unknown>();
  const [loading, setLoading] = useState(true);
  const [tick, setTick] = useState(0);
  const run = useRef(0);
  // eslint-disable-next-line react-hooks/exhaustive-deps
  const loader = useCallback(load, deps);

  useEffect(() => {
    const id = ++run.current;
    setLoading(true);
    setError(undefined);
    loader().then(
      d => { if (id === run.current) { setData(d); setLoading(false); } },
      e => { if (id === run.current) { setError(e); setLoading(false); } },
    );
  }, [loader, tick]);

  return { data, error, loading, reload: () => setTick(t => t + 1), setData };
}
