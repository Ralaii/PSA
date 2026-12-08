import { Navigate, useOutletContext } from 'react-router';
import { homeFor } from './constant/role';

/** "/": sends each role to its home. Rendered inside ProtectedRoute, so the user is loaded. */
export default function RoleRedirect() {
  const { user } = useOutletContext();
  return <Navigate to={homeFor(user.role)} replace />;
}
