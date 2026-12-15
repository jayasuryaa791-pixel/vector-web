import { useState } from 'react';
import { api } from '../api/client';
import type { ImportOutcome } from '../api/types';
import { useAsync } from '../lib/useAsync';
import { InlineError } from '../components/States';
import { Note, PageHead } from '../components/ui';
import { formatDate } from '../lib/domain';

/**
 * Curator tools. The curator types the token for each action; it is held only in
 * this page's memory, sent in a header, and never stored or logged by the app.
 */
export function CuratorPage() {
  const [token, setToken] = useState('');
  const [csv, setCsv] = useState('');
  const [result, setResult] = useState<ImportOutcome | null>(null);
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);
  const meta = useAsync(() => api.meta(), []);
  const ds = useAsync(() => api.market(false), []);

  async function run(action: () => Promise<void>) {
    setBusy(true); setError(null); setResult(null);
    try { await action(); ds.reload(); } catch (e) { setError(e); } finally { setBusy(false); }
  }

  return (
    <>
      <PageHead title="Curator tools" lead="Replace the demo listings with a dated snapshot of real listings, or go back to the demo set. Verified programmes are never replaced." />
      <div className="grid g-main-rail">
        <div className="stack" style={{ '--gap': '16px' } as React.CSSProperties}>
          {meta.data && !meta.data.curatorEnabled && <Note title="Curator actions are disabled on this server" tone="caution">The server has no curator token configured.</Note>}
          <div className="field" style={{ maxWidth: 420 }}><label htmlFor="token">Curator token</label>
            <input id="token" type="password" autoComplete="off" value={token} onChange={e => setToken(e.target.value)} />
            <span className="caption">Used for this action only. Not saved in the browser.</span></div>
          <div className="field"><label htmlFor="csv">CSV snapshot</label>
            <input type="file" accept=".csv,text/csv" aria-label="Choose a CSV file" onChange={async e => { const f = e.target.files?.[0]; if (f) setCsv(await f.text()); }} />
            <textarea id="csv" rows={10} value={csv} onChange={e => setCsv(e.target.value)} spellCheck={false}
              placeholder="kind,title,organisation,role_id,location,mode,skills,window,posted_on,min_semester,extra,apply_url,deadline,eligibility,source"
              style={{ fontFamily: 'ui-monospace, SFMono-Regular, Menlo, Consolas, monospace', fontSize: 12.5 }} /></div>
          <InlineError error={error} />
          {result && (result.applied
            ? <div className="form-ok" role="status">Imported {result.imported} listings.{result.problems.length ? ` ${result.problems.length} rows were skipped.` : ''}</div>
            : <div className="form-error" role="alert">Nothing was imported. Fix the problems below; the current listings were kept.</div>)}
          {result && result.problems.length > 0 && <table className="data"><thead><tr><th>Problem</th></tr></thead><tbody>{result.problems.map((p, i) => <tr key={i}><td className="small">{p}</td></tr>)}</tbody></table>}
          <div className="row">
            <button className="btn btn-primary" disabled={busy || !token || !csv.trim()} onClick={() => run(async () => setResult(await api.curatorImport(token, csv)))}>Import snapshot</button>
            <button className="btn btn-secondary" disabled={busy || !token} onClick={() => run(async () => { await api.curatorReset(token); setResult(null); })}>Go back to demo listings</button>
          </div>
        </div>
        <aside className="rail">
          <div className="overline" style={{ marginBottom: 6 }}>Current listings dataset</div>
          {ds.data && <><div className="strong">{ds.data.dataset.label}</div><p className="small">{ds.data.dataset.demo ? 'Demo data (fictional), hidden from students by default.' : `As of ${formatDate(ds.data.dataset.asOf)}`}</p></>}
          <Note title="Format" tone="blue">One row per listing. apply_url, deadline, eligibility and source are optional, but students see them exactly as written, so include them. A template is in the project’s backend/test-data folder.</Note>
        </aside>
      </div>
    </>
  );
}
