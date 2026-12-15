import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useProfile } from '../profile';
import { BrandMark } from './ui';

const ToastCtx = createContext<(msg: string) => void>(() => {});
export const useToast = () => useContext(ToastCtx);

interface NavDef { to: string; label: string; end?: boolean; icon: string; short?: string; secondary?: boolean }
const GROUPS: { label: string; items: NavDef[] }[] = [
  { label: 'Direction', items: [
    { to: '/', label: 'Today', end: true, icon: 'M3 10.5 12 4l9 6.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z' },
    { to: '/discover', label: 'Discover roles', short: 'Discover', icon: 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zm3.5 5.5-2 5-5 2 2-5z' },
    { to: '/assessment', label: 'Assessment', secondary: true, icon: 'M9 5h11M9 12h11M9 19h11M4 5h.01M4 12h.01M4 19h.01' },
    { to: '/results', label: 'Results', icon: 'M5 20V11M12 20V5M19 20v-6' },
  ] },
  { label: 'Learning', items: [
    { to: '/roadmap', label: 'Roadmap', icon: 'M6 3v18M6 6c4 0 4 4 8 4h4M6 14c4 0 4 4 8 4h4' },
  ] },
  { label: 'Evidence', items: [
    { to: '/opportunities', label: 'Opportunities', icon: 'M4 7h16v12H4zM9 7V5h6v2' },
    { to: '/subjects', label: 'Subjects', secondary: true, icon: 'M5 4h10l4 4v12H5zM9 12h6M9 16h6' },
    { to: '/market', label: 'Market notes', secondary: true, icon: 'M4 19h16M7 16V9M12 16V5M17 16v-4' },
  ] },
];
const ALL = GROUPS.flatMap(g => g.items);

function Icon({ d }: { d: string }) {
  return <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"
    strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d={d} /></svg>;
}

export function Shell() {
  const { profile, forget } = useProfile();
  const [menu, setMenu] = useState<null | 'side' | 'top'>(null);
  const [drawer, setDrawer] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const timer = useRef<number>(0);
  const navigate = useNavigate();
  const loc = useLocation();

  const show = useCallback((msg: string) => {
    setToast(msg);
    window.clearTimeout(timer.current);
    timer.current = window.setTimeout(() => setToast(null), 3200);
  }, []);
  useEffect(() => { setMenu(null); setDrawer(false); }, [loc.pathname, loc.search]);
  useEffect(() => { window.scrollTo(0, 0); }, [loc.pathname]);
  useEffect(() => {
    const close = (e: KeyboardEvent) => { if (e.key === 'Escape') { setMenu(null); setDrawer(false); } };
    window.addEventListener('keydown', close);
    return () => window.removeEventListener('keydown', close);
  }, []);

  const initials = (profile?.name ?? '').split(/\s+/).filter(Boolean).slice(0, 2).map(p => p[0].toUpperCase()).join('');
  const menuItems = profile && (
    <>
      <div className="caption" style={{ padding: '6px 10px' }}>{profile.name} · {profile.branch.label} · Semester {profile.semester}</div>
      {ALL.filter(n => n.secondary).map(n => <button key={n.to} role="menuitem" className="tablet-only" onClick={() => navigate(n.to)}>{n.label}</button>)}
      <hr className="tablet-only" />
      <button role="menuitem" onClick={() => navigate('/profile')}>Edit profile</button>
      <button role="menuitem" onClick={() => navigate('/assessment/take?mode=skills')}>Update skills and weekly time</button>
      <button role="menuitem" onClick={() => navigate('/curator')}>Curator tools</button>
      <button role="menuitem" onClick={() => { forget(); navigate('/start'); }}>Start a new profile on this device</button>
    </>
  );

  return (
    <ToastCtx.Provider value={show}>
      <div className="app">
        <aside className="sidebar" aria-label="Sidebar">
          <Link to="/" className="brand" aria-label="Vector home"><BrandMark size={24} /><span className="brand-name">Vector</span></Link>
          <nav aria-label="Main">
            {GROUPS.map(g => (
              <div className="nav-group" key={g.label}>
                <div className="nav-label">{g.label}</div>
                {g.items.map(n => (
                  <NavLink key={n.to} to={n.to} end={n.end} className="nav-item"><Icon d={n.icon} />{n.label}
                    {n.to === '/roadmap' && profile && profile.trackedRoles.length > 0 && <span className="nav-badge">{profile.trackedRoles.length}</span>}
                  </NavLink>
                ))}
              </div>
            ))}
          </nav>
          {profile && (
            <div className="sidebar-foot" style={{ position: 'relative' }}>
              <button className="who" aria-haspopup="menu" aria-expanded={menu === 'side'} onClick={() => setMenu(m => m === 'side' ? null : 'side')}>
                <span className="avatar">{initials}</span>
                <span><span className="who-name">{profile.name}</span><br /><span className="caption">{profile.branch.label} · Semester {profile.semester} · {profile.weeklyHours} h/week</span></span>
              </button>
              {menu === 'side' && <div className="menu" role="menu" style={{ bottom: 52, left: 0 }}>{menuItems}</div>}
              <div className="prototype-note">Prototype · no login. Your profile is tied to this browser.</div>
            </div>
          )}
        </aside>

        <header className="topbar">
          <Link to="/" className="brand" aria-label="Vector home"><BrandMark /><span className="brand-name">Vector</span></Link>
          <nav className="topnav" aria-label="Main">
            {ALL.filter(n => !n.secondary).map(n => <NavLink key={n.to} to={n.to} end={n.end} className="nav-item">{n.short ?? n.label}</NavLink>)}
          </nav>
          {profile && (
            <div style={{ position: 'relative' }} className="row top-avatar">
              <button className="avatar" style={{ border: 0, cursor: 'pointer' }} aria-label="Profile menu" aria-haspopup="menu"
                aria-expanded={menu === 'top'} onClick={() => setMenu(m => m === 'top' ? null : 'top')}>{initials}</button>
              {menu === 'top' && <div className="menu" role="menu" style={{ top: 42, right: 0 }}>{menuItems}</div>}
            </div>
          )}
          <button className="btn btn-secondary menu-btn" aria-expanded={drawer} aria-controls="drawer" onClick={() => setDrawer(d => !d)}>Menu</button>
        </header>
        {drawer && (
          <nav id="drawer" className="drawer" aria-label="Main">
            {ALL.map(n => <NavLink key={n.to} to={n.to} end={n.end} className="nav-item"><Icon d={n.icon} />{n.label}</NavLink>)}
          </nav>
        )}
        <main className="main"><Outlet /></main>
      </div>
      {toast && <div className="toast" role="status">{toast}</div>}
    </ToastCtx.Provider>
  );
}
