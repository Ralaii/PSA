import { Navigate } from 'react-router';
import { useMe } from '../hooks/useMe';
import { ROLE_HOME } from './constant/role';
import SpinnerOverlay from '../components/ui/SpinnerOverlay';

export default function RoleRedirect() {
  const { data: me, isLoading } = useMe();
  if (isLoading) return <SpinnerOverlay />;
  return <Navigate to={ROLE_HOME[me.role] ?? "/login"} replace />;
}