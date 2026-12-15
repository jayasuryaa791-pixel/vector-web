import type { CSSProperties, ReactNode } from 'react';

export function BrandMark({ size = 22 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 22 22" aria-hidden="true">
      <rect width="22" height="22" rx="7.3" fill="var(--ink)" />
      <path d="M6.5 15.5 L15.5 6.5 M9 6.5 H15.5 V13" stroke="#fff" strokeWidth="2.1" fill="none" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

type ChipKind = 'accent' | 'outline' | 'positive' | 'caution' | 'neutral' | 'blue';
export function Chip({ kind = 'outline', children }: { kind?: ChipKind; children: ReactNode }) {
  return <span className={`chip chip-${kind}`}>{children}</span>;
}

export function Note({ title, tone = 'accent', children }: { title?: string; tone?: 'accent' | 'blue' | 'caution'; children: ReactNode }) {
  return (
    <div className={`note ${tone}`}>
      {title && <div className="note-title">{title}</div>}
      <div className="small">{children}</div>
    </div>
  );
}

export function Bullets({ items }: { items: string[] }) {
  return <ul className="bullets">{items.map((t, i) => <li key={i}>{t}</li>)}</ul>;
}

export function Progress({ value, height = 4, color }: { value: number; height?: number; color?: string }) {
  const pct = Math.max(0, Math.min(100, Math.round(value * 100)));
  return (
    <div className="progress" style={{ '--h': `${height}px`, '--bar': color } as CSSProperties}
      role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={pct}>
      <span style={{ width: `${pct}%` }} />
    </div>
  );
}

export function PageHead({ title, lead, actions, crumbs }: { title: string; lead?: ReactNode; actions?: ReactNode; crumbs?: ReactNode }) {
  return (
    <div className="page-head">
      <div style={{ minWidth: 0 }}>
        {crumbs && <div className="crumbs">{crumbs}</div>}
        <h1 className="page-title">{title}</h1>
        {lead && <p className="lead">{lead}</p>}
      </div>
      {actions && <div className="row">{actions}</div>}
    </div>
  );
}

export function Meter({ value }: { value: number }) {
  return <span className="meter" role="img" aria-label={`${Math.round(value * 100)}%`}><span style={{ width: `${Math.round(value * 100)}%` }} /></span>;
}
