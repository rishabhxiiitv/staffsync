import { Outlet, useLocation } from 'react-router-dom';
import Sidebar from '../Sidebar/Sidebar';

const TITLES = {
  '/':                  'Dashboard',
  '/employees':         'Employees',
  '/departments':       'Departments',
  '/attendance/my':     'My Attendance',
  '/attendance/team':   'Team Attendance',
  '/leave/my':          'My Leave',
  '/leave/manage':      'Manage Leave',
  '/payroll/my':        'My Payroll',
  '/payroll/manage':    'Payroll Management',
  '/reports':           'Reports & Analytics',
};

export default function Layout() {
  const { pathname } = useLocation();
  const title = TITLES[pathname] ?? 'StaffSync';

  return (
    <div className="app-shell">
      <Sidebar />
      <div className="main-area">
        <header className="topbar">
          <span className="topbar-title">{title}</span>
          <div className="topbar-actions">
            <span className="text-muted text-sm">{new Date().toLocaleDateString('en-IN', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' })}</span>
          </div>
        </header>
        <main className="page-content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
