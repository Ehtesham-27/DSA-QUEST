import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';

export default function ProtectedRoute() {
  const { isAuthenticated, isLoading, user } = useAuth();
  const location = useLocation();

  if (isLoading) {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center p-6" style={{ background: '#F8F5EF' }}>
        <div
          className="w-16 h-16 rounded-3xl flex items-center justify-center animate-pulse mb-4 p-2 overflow-hidden"
          style={{
            background: '#FFFFFF',
            boxShadow: '6px 6px 16px rgba(0,0,0,0.06), -3px -3px 10px rgba(255,255,255,0.8)',
            border: '1px solid rgba(0,0,0,0.04)',
          }}
        >
          <img
            src="/assets/questdsa-panda.png"
            alt="QuestDSA Panda"
            className="w-full h-full object-contain"
          />
        </div>
        <p className="text-sm font-semibold tracking-wide" style={{ color: '#77727D' }}>
          Loading QUESTDSA...
        </p>
      </div>
    );
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  // If user has not finished first-time onboarding, redirect to onboarding
  if (user && !user.onboardingComplete && location.pathname !== '/onboarding') {
    return <Navigate to="/onboarding" replace />;
  }

  return <Outlet />;
}
