import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import type { ReactNode } from 'react';
import { useProfile } from './profile';
import { Shell } from './components/Shell';
import { ErrorState, Loading } from './components/States';
import { StartPage } from './pages/StartPage';
import { TodayPage } from './pages/TodayPage';
import { AssessmentIntro, AssessmentTake } from './pages/AssessmentPage';
import { ResultsPage } from './pages/ResultsPage';
import { RolePage } from './pages/RolePage';
import { RoadmapIndex, RoadmapPage } from './pages/RoadmapPage';
import { DiscoverPage } from './pages/DiscoverPage';
import { OpportunitiesPage } from './pages/OpportunitiesPage';
import { SubjectsPage } from './pages/SubjectsPage';
import { MarketPage } from './pages/MarketPage';
import { ProfilePage } from './pages/ProfilePage';
import { CuratorPage } from './pages/CuratorPage';

export function RequireProfile({ children }: { children: ReactNode }) {
  const { status, error, retry } = useProfile();
  const loc = useLocation();
  if (status === 'loading') return <Loading label="Loading your profile" />;
  if (status === 'error') return <ErrorState error={error} onRetry={retry} />;
  if (status === 'none') return <Navigate to="/start" replace state={{ from: loc.pathname }} />;
  return <>{children}</>;
}

const guarded = (el: ReactNode) => <RequireProfile>{el}</RequireProfile>;

export default function App() {
  return (
    <Routes>
      <Route element={<Shell />}>
        <Route path="/start" element={<StartPage />} />
        <Route path="/" element={guarded(<TodayPage />)} />
        <Route path="/discover" element={guarded(<DiscoverPage />)} />
        <Route path="/assessment" element={guarded(<AssessmentIntro />)} />
        <Route path="/assessment/take" element={guarded(<AssessmentTake />)} />
        <Route path="/results" element={guarded(<ResultsPage />)} />
        <Route path="/roles/:roleId" element={guarded(<RolePage />)} />
        <Route path="/roadmap" element={guarded(<RoadmapIndex />)} />
        <Route path="/roadmap/:roleId" element={guarded(<RoadmapPage />)} />
        <Route path="/roadmap/:roleId/:stageId" element={guarded(<RoadmapPage />)} />
        <Route path="/opportunities" element={guarded(<OpportunitiesPage />)} />
        <Route path="/subjects" element={guarded(<SubjectsPage />)} />
        <Route path="/market" element={guarded(<MarketPage />)} />
        <Route path="/profile" element={guarded(<ProfilePage />)} />
        <Route path="/curator" element={<CuratorPage />} />
        <Route path="*" element={<div className="state"><h1 className="page-title">Page not found</h1><p className="muted">That address doesn’t exist in Vector.</p><a href="/">Go to Today</a></div>} />
      </Route>
    </Routes>
  );
}
