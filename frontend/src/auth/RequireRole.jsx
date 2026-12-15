import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from './AuthContext.jsx';
import { hasAnyRole } from './roles.js';
import AccessDenied from '../pages/common/AccessDenied.jsx';

/** Route guard. This is a usability measure; the backend enforces every permission again. */
export default function RequireRole({ roles, children }) {
  const { user } = useAuth();
  const location = useLocation();

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  if (roles && !hasAnyRole(user, roles)) {
    return <AccessDenied />;
  }
  return children;
}
