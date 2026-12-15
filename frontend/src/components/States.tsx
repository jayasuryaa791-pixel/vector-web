import type { ReactNode } from 'react';
import { ApiError } from '../api/client';

export function Loading({ label = 'Loading' }: { label?: string }) {
  return (
    <div className="state" role="status" aria-live="polite" aria-label={label}>
      <div className="loading-line" style={{ width: '45%', height: 22 }} />
      <div className="loading-line" style={{ width: '80%' }} />
      <div className="loading-line" style={{ width: '70%' }} />
      <span className="caption">{label}…</span>
    </div>
  );
}

export function describeError(error: unknown): { title: string; message: string; code?: string } {
  if (error instanceof ApiError) {
    if (error.isNetwork) return { title: 'Can’t reach the server', message: error.message, code: error.code };
    if (error.status >= 500) return { title: 'Something went wrong on the server', message: error.message, code: error.code };
    if (error.isNotFound) return { title: 'Not found', message: error.message, code: error.code };
    return { title: 'That didn’t work', message: error.message, code: error.code };
  }
  return { title: 'Something went wrong', message: error instanceof Error ? error.message : String(error) };
}

export function ErrorState({ error, onRetry, children }: { error: unknown; onRetry?: () => void; children?: ReactNode }) {
  const d = describeError(error);
  return (
    <div className="state" role="alert">
      <h2 className="display" style={{ fontSize: 22, marginBottom: 8 }}>{d.title}</h2>
      <p className="muted" style={{ margin: '0 0 6px' }}>{d.message}</p>
      {d.code && <p className="caption" style={{ margin: '0 0 16px' }}>Error code: {d.code}</p>}
      <div className="row">
        {onRetry && <button className="btn btn-primary" onClick={onRetry}>Try again</button>}
        {children}
      </div>
    </div>
  );
}

export function InlineError({ error }: { error: unknown }) {
  if (!error) return null;
  const d = describeError(error);
  return <div className="form-error" role="alert">{d.message}</div>;
}
