import { useMemo, useState } from 'react';
import type { RoleListItem } from '../api/types';
import { domainColor } from '../lib/domain';

/**
 * The career map from the desktop app, redrawn as SVG. Each domain owns a
 * direction around "you"; the closer a role sits to the centre, the closer it is
 * to the kind of work the student said they enjoy. Without an assessment every
 * role sits at the same distance. Lines join related roles. Fit values come from the API.
 */
const DOMAINS = ['SOFTWARE', 'DATA_AI', 'INFRASTRUCTURE', 'SECURITY', 'HARDWARE', 'PRODUCT_QUALITY'];
const W = 640, H = 580, CX = W / 2, CY = H / 2 + 4, R = 205;

export function CareerMap({ roles, fit, top, selected, onSelect, domainLabels }: {
  roles: RoleListItem[]; fit: Record<string, number>; top: string[]; selected: string | null;
  onSelect: (id: string) => void; domainLabels: Record<string, string>;
}) {
  const [hover, setHover] = useState<string | null>(null);
  const hasFit = Object.keys(fit).length > 0;
  const pos = useMemo(() => {
    const out: Record<string, { x: number; y: number }> = {};
    for (const d of DOMAINS) {
      const list = roles.filter(r => r.domain.code === d);
      const base = (-90 + DOMAINS.indexOf(d) * 60) * Math.PI / 180;
      list.forEach((r, i) => {
        const spread = list.length === 1 ? 0 : (-15 + 30 * i / (list.length - 1)) * Math.PI / 180;
        const f = fit[r.id];
        const t = f === undefined ? null : Math.max(0, Math.min(1, (f - 0.42) / (0.86 - 0.42)));
        const dist = t === null ? 0.68 : 0.36 + 0.64 * (1 - t);
        out[r.id] = { x: CX + Math.cos(base + spread) * R * dist, y: CY + Math.sin(base + spread) * R * dist };
      });
    }
    return out;
  }, [roles, fit]);
  const focus = hover ?? selected;
  const edges: [string, string][] = [];
  for (const r of roles) for (const rel of r.related) if (r.id < rel && pos[rel]) edges.push([r.id, rel]);
  const placed: { x: number; y: number; w: number; h: number }[] = [];
  const nodeBoxes = Object.entries(pos).map(([id, p]) => ({ id, x: p.x - 10, y: p.y - 10, w: 20, h: 20 }));
  const hits = (b: { x: number; y: number; w: number; h: number }, self: string) =>
    b.x < 2 || b.x + b.w > W - 2 || placed.some(o => b.x < o.x + o.w && b.x + b.w > o.x && b.y < o.y + o.h && b.y + b.h > o.y)
    || nodeBoxes.some(o => o.id !== self && b.x < o.x + o.w && b.x + b.w > o.x && b.y < o.y + o.h && b.y + b.h > o.y);

  return (
    <svg viewBox={`-70 0 ${W + 140} ${H}`} role="img" aria-label="Career map: roles arranged by domain; closer to the centre means a closer match to your answers">
      {[0.36, 0.68, 1].map((k, i) => <circle key={k} cx={CX} cy={CY} r={R * k} fill="none" stroke={i === 2 ? 'var(--border-strong)' : 'var(--border)'} />)}
      {hasFit && ['closest', 'nearby', 'further'].map((t, i) =>
        <text key={t} x={CX + 4} y={CY + R * [0.36, 0.68, 1][i] - 5} fontSize="10.5" fill="var(--faint)">{t}</text>)}
      {DOMAINS.map((d, i) => {
        const a = (-90 + i * 60) * Math.PI / 180;
        const lx = CX + Math.cos(a) * R * 1.16, ly = CY + Math.sin(a) * R * 1.16;
        const anchor = Math.cos(a) > 0.3 ? 'start' : Math.cos(a) < -0.3 ? 'end' : 'middle';
        return (
          <g key={d}>
            <line x1={CX} y1={CY} x2={CX + Math.cos(a) * R * 1.04} y2={CY + Math.sin(a) * R * 1.04} stroke={domainColor(d)} strokeOpacity=".28" strokeDasharray="2 4" />
            <text x={lx} y={ly + 4} textAnchor={anchor} fontSize="11.5" fontWeight="600" letterSpacing=".07em" fill={domainColor(d)}>
              {(domainLabels[d] ?? d).toUpperCase()}</text>
          </g>
        );
      })}
      {edges.map(([a, b]) => {
        const p = pos[a], q = pos[b];
        const mx = (p.x + q.x) / 2, my = (p.y + q.y) / 2;
        const lit = a === focus || b === focus;
        return <path key={a + b} d={`M${p.x},${p.y} Q${mx + (CX - mx) * 0.35},${my + (CY - my) * 0.35} ${q.x},${q.y}`} fill="none"
          stroke={lit ? 'var(--ink)' : 'var(--border-strong)'} strokeOpacity={lit ? 0.6 : 0.55} strokeWidth={lit ? 1.4 : 1} />;
      })}
      {hasFit && top[0] && pos[top[0]] && <Arrow to={pos[top[0]]} />}
      <circle cx={CX} cy={CY} r="5" fill="var(--ink)" />
      <text x={CX} y={CY + 20} textAnchor="middle" fontSize="11.5" fontWeight="600" fill="var(--ink)">you</text>
      {roles.map(r => {
        const p = pos[r.id];
        const rank = hasFit ? top.indexOf(r.id) : -1;
        const isTop = rank >= 0 && rank < 3;
        const isSel = r.id === selected;
        const nr = isTop ? 8 : 6;
        const label = r.title;
        const w = label.length * (isTop || isSel ? 7.6 : 7.1) + (isTop ? 20 : 0), h = 17;
        const right = p.x >= CX - 2;
        const cands = [
          { x: right ? p.x + nr + 7 : p.x - nr - 7 - w, y: p.y + 4 },
          { x: right ? p.x - nr - 7 - w : p.x + nr + 7, y: p.y + 4 },
          { x: p.x - w / 2, y: p.y - nr - 6 },
          { x: p.x - w / 2, y: p.y + nr + 15 },
        ];
        let pick = cands[0];
        for (const c of cands) { if (!hits({ x: c.x - 2, y: c.y - 13, w: w + 4, h }, r.id)) { pick = c; break; } }
        placed.push({ x: pick.x - 2, y: pick.y - 13, w: w + 4, h });
        return (
          <g key={r.id} style={{ cursor: 'pointer' }} tabIndex={0} role="button" aria-label={`${r.title}${isTop ? `, rank ${rank + 1}` : ''}`}
            onMouseEnter={() => setHover(r.id)} onMouseLeave={() => setHover(null)} onClick={() => onSelect(r.id)}
            onKeyDown={e => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); onSelect(r.id); } }}>
            {isSel && <circle cx={p.x} cy={p.y} r={nr + 4} fill="none" stroke="var(--accent)" strokeWidth="2" />}
            <circle cx={p.x} cy={p.y} r={nr} fill={domainColor(r.domain.code)} />
            <circle cx={p.x} cy={p.y} r={16} fill="transparent" />
            <rect x={pick.x - 2} y={pick.y - 13} width={w + 4} height={h} fill="var(--canvas)" opacity=".85" />
            <text x={pick.x} y={pick.y} fontSize="13" fontWeight={isTop || isSel ? 600 : 400} fill={isSel || hover === r.id || isTop ? 'var(--ink)' : 'var(--text)'}>
              {label}{isTop && <tspan fill="var(--accent)" fontSize="10.5" dx="5">#{rank + 1}</tspan>}</text>
          </g>
        );
      })}
    </svg>
  );
}

function Arrow({ to }: { to: { x: number; y: number } }) {
  const a = Math.atan2(to.y - CY, to.x - CX);
  const len = Math.hypot(to.x - CX, to.y - CY) - 13;
  if (len < 14) return null;
  const ex = CX + Math.cos(a) * len, ey = CY + Math.sin(a) * len;
  const hx1 = ex - Math.cos(a - 0.42) * 11, hy1 = ey - Math.sin(a - 0.42) * 11;
  const hx2 = ex - Math.cos(a + 0.42) * 11, hy2 = ey - Math.sin(a + 0.42) * 11;
  return <g fill="var(--accent)" stroke="var(--accent)">
    <line x1={CX} y1={CY} x2={ex - Math.cos(a) * 6} y2={ey - Math.sin(a) * 6} strokeWidth="2.2" strokeLinecap="round" />
    <path d={`M${ex},${ey} L${hx1},${hy1} L${hx2},${hy2} Z`} stroke="none" />
  </g>;
}
