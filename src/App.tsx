import { lazy, Suspense } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './state/AuthProvider';
import { AppProvider } from './state/AppProvider';
import ProtectedRoute from './components/layout/ProtectedRoute';
import AppLayout from './components/layout/AppLayout';

// Eager load primary public auth views for instant rendering
import Login from './pages/Login';
import Register from './pages/Register';

// Code-split other routes to optimize bundle size and page load speed
const ForgotPassword = lazy(() => import('./pages/ForgotPassword'));
const Onboarding = lazy(() => import('./pages/Onboarding'));
const Dashboard = lazy(() => import('./pages/Dashboard'));
const Challenge = lazy(() => import('./pages/Challenge'));
const Battles = lazy(() => import('./pages/Battles'));
const BattleWorkspace = lazy(() => import('./pages/BattleWorkspace'));
const Questions = lazy(() => import('./pages/Questions'));
const Missions = lazy(() => import('./pages/Missions'));
const Roadmap = lazy(() => import('./pages/Roadmap'));
const Revision = lazy(() => import('./pages/Revision'));
const Patterns = lazy(() => import('./pages/Patterns'));
const Achievements = lazy(() => import('./pages/Achievements'));
const Analytics = lazy(() => import('./pages/Analytics'));
const Profile = lazy(() => import('./pages/Profile'));
const SettingsPage = lazy(() => import('./pages/Settings'));

function PageFallback() {
  return (
    <div className="flex items-center justify-center min-h-[60vh]">
      <div className="w-9 h-9 rounded-full border-3 border-[#D1C5F4] border-t-[#8A6FD8] animate-spin" />
    </div>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <AppProvider>
        <BrowserRouter>
          <Suspense fallback={<PageFallback />}>
            <Routes>
              {/* Public Authentication Routes */}
              <Route path="/login" element={<Login />} />
              <Route path="/register" element={<Register />} />
              <Route path="/forgot-password" element={<ForgotPassword />} />

              {/* Authenticated Onboarding Experience */}
              <Route path="/onboarding" element={<Onboarding />} />

              {/* Protected Challenge Dashboard Routes */}
              <Route element={<ProtectedRoute />}>
                <Route element={<AppLayout />}>
                  <Route path="/" element={<Dashboard />} />
                  <Route path="/challenge" element={<Challenge />} />
                  <Route path="/battles" element={<Battles />} />
                  <Route path="/battles/:id" element={<BattleWorkspace />} />
                  <Route path="/questions" element={<Questions />} />
                  <Route path="/missions" element={<Missions />} />
                  <Route path="/roadmap" element={<Roadmap />} />
                  <Route path="/revision" element={<Revision />} />
                  <Route path="/patterns" element={<Patterns />} />
                  <Route path="/achievements" element={<Achievements />} />
                  <Route path="/analytics" element={<Analytics />} />
                  <Route path="/profile" element={<Profile />} />
                  <Route path="/settings" element={<SettingsPage />} />
                </Route>
              </Route>

              {/* Fallback Redirect */}
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </Suspense>
        </BrowserRouter>
      </AppProvider>
    </AuthProvider>
  );
}
