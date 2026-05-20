import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';

export default function ProtectedRoute({ roles, children }) {
  const { isLoggedIn, user } = useAuth();

  if (!isLoggedIn) return <Navigate to="/login" replace />;

  if (roles && !roles.includes(user?.role)) return <Navigate to="/" replace />;

  return children ?? <Outlet />;
}
