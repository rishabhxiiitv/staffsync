import { useSelector, useDispatch } from 'react-redux';
import { logout } from '../store/slices/authSlice';

export function useAuth() {
  const dispatch = useDispatch();
  const { user, token } = useSelector((s) => s.auth);

  return {
    user,
    token,
    isLoggedIn: !!token,
    isAdmin:    user?.role === 'ADMIN',
    isManager:  user?.role === 'MANAGER',
    isEmployee: user?.role === 'EMPLOYEE',
    hasRole: (...roles) => roles.includes(user?.role),
    logout: () => dispatch(logout()),
  };
}
