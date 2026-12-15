import type { CSSProperties } from 'react';
import type { Coded } from '../api/types';

/** How much each kind of work the role involves (bar), with the student's answers as a marker. */
export function TraitCompare({ roleTraits, studentTraits, labels, color }: {
  roleTraits: Record<string, number>; studentTraits?: Record<string, number>; labels: Coded[]; color: string;
}) {
  const rows = labels
    .filter(t => (roleTraits[t.code] ?? 0) >= 0.3 || (studentTraits?.[t.code] ?? 0) >= 0.6)
    .sort((a, b) => (roleTraits[b.code] ?? 0) - (roleTraits[a.code] ?? 0));
  const hasYou = !!studentTraits && Object.keys(studentTraits).length > 0;
  return (
    <div style={{ '--d': color } as CSSProperties}>
      {rows.map(t => {
        const r = roleTraits[t.code] ?? 0;
        const s = studentTraits?.[t.code];
        return (
          <div className="trait-row" key={t.code}>
            <span className="body">{t.label}</span>
            <div className="trait-bar" aria-label={`${t.label}: role ${Math.round(r * 100)}%${s !== undefined ? `, your answers ${Math.round(s * 100)}%` : ''}`}>
              <span className="fill" style={{ width: `${r * 100}%` }} />
              {hasYou && s !== undefined && <span className="you" style={{ left: `${s * 100}%` }} />}
            </div>
          </div>
        );
      })}
      <div className="legend">
        <span><i />how much the role involves</span>
        {hasYou && <span><b />your answers</span>}
      </div>
    </div>
  );
}

/** Entry-level targets as three dots per area: outlined = expected, filled = where the student is. */
export function SkillDots({ targets, skills, labels }: {
  targets: Record<string, number>; skills: Record<string, number>; labels: Coded[];
}) {
  const rows = Object.entries(targets).sort((a, b) => b[1] - a[1]);
  const label = (code: string) => labels.find(l => l.code === code)?.label ?? code;
  return (
    <div>
      {rows.map(([code, need]) => {
        const have = skills[code] ?? 0;
        const togo = need - have;
        return (
          <div className="dots-row" key={code}>
            <span className="body">{label(code)}</span>
            <span className="dots" aria-label={`${label(code)}: level ${have} of ${need} expected`}>
              {[1, 2, 3].map(i => <span key={i} className={`dot ${i <= have ? 'have' : i <= need ? 'need' : ''}`} />)}
            </span>
            <span className={togo <= 0 ? 'status-met' : 'status-togo'}>
              {togo <= 0 ? 'met' : `${togo} level${togo === 1 ? '' : 's'} to go`}
            </span>
          </div>
        );
      })}
    </div>
  );
}
