import { useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';

const NAV = [
  { label: 'Dashboard',         path: '/',                   icon: '⊞',  roles: null },
  { section: 'People' },
  { label: 'Employees',         path: '/employees',          icon: '👥', roles: ['ADMIN', 'MANAGER'] },
  { label: 'Departments',       path: '/departments',        icon: '🏢', roles: ['ADMIN'] },
  { section: 'My Work' },
  { label: 'My Attendance',     path: '/attendance/my',      icon: '⏱', roles: null },
  { label: 'My Leave',          path: '/leave/my',           icon: '📅', roles: null },
  { label: 'My Payroll',        path: '/payroll/my',         icon: '💰', roles: null },
  { section: 'Management' },
  { label: 'Team Attendance',   path: '/attendance/team',    icon: '📊', roles: ['ADMIN', 'MANAGER'] },
  { label: 'Manage Leave',      path: '/leave/manage',       icon: '✅', roles: ['ADMIN', 'MANAGER'] },
  { label: 'Payroll Management',path: '/payroll/manage',     icon: '💳', roles: ['ADMIN'] },
  { label: 'Reports',           path: '/reports',            icon: '📈', roles: ['ADMIN', 'MANAGER'] },
];

export default function Sidebar() {
  const navigate  = useNavigate();
  const location  = useLocation();
  const { user, hasRole, logout } = useAuth();

  const initials = user
    ? (user.firstName?.[0] ?? '') + (user.lastName?.[0] ?? '')
    : '?';

  return (
    <aside className="sidebar">
      <div className="sidebar-logo">
        <div className="logo-text">StaffSync</div>
        <div className="logo-sub">HR Management System</div>
      </div>

      <nav className="sidebar-nav">
        {NAV.map((item, i) => {
          if (item.section) {
            return <div key={i} className="sidebar-section">{item.section}</div>;
          }
          if (item.roles && !hasRole(...item.roles)) return null;

          const isActive = item.path === '/'
            ? location.pathname === '/'
            : location.pathname.startsWith(item.path);

          return (
            <button
              key={item.path}
              className={`nav-item ${isActive ? 'active' : ''}`}
              onClick={() => navigate(item.path)}
            >
              <span className="nav-icon">{item.icon}</span>
              {item.label}
            </button>
          );
        })}
      </nav>

      <div className="sidebar-footer">
        <div className="sidebar-user">
          <div className="avatar">{initials}</div>
          <div className="user-info">
            <div className="user-name">{user?.firstName} {user?.lastName}</div>
            <div className="user-role">{user?.role}</div>
          </div>
        </div>
        <button
          className="nav-item"
          onClick={logout}
          style={{ marginTop: 4 }}
        >
          <span className="nav-icon">🚪</span>
          Sign Out
        </button>
      </div>
    </aside>
  );
}
