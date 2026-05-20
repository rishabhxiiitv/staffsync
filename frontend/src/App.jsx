import { Routes, Route, Navigate } from 'react-router-dom';
import ProtectedRoute   from './components/ProtectedRoute/ProtectedRoute';
import Layout           from './components/Layout/Layout';
import Login            from './pages/Login/Login';
import Dashboard        from './pages/Dashboard/Dashboard';
import EmployeeList     from './pages/Employees/EmployeeList';
import DepartmentList   from './pages/Departments/DepartmentList';
import MyAttendance     from './pages/Attendance/MyAttendance';
import TeamAttendance   from './pages/Attendance/TeamAttendance';
import MyLeave          from './pages/Leave/MyLeave';
import ManageLeave      from './pages/Leave/ManageLeave';
import MyPayroll        from './pages/Payroll/MyPayroll';
import ManagePayroll    from './pages/Payroll/ManagePayroll';
import Reports          from './pages/Reports/Reports';

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<Layout />}>
          <Route index element={<Dashboard />} />

          <Route path="/employees" element={
            <ProtectedRoute roles={['ADMIN', 'MANAGER']}><EmployeeList /></ProtectedRoute>
          } />
          <Route path="/departments" element={
            <ProtectedRoute roles={['ADMIN']}><DepartmentList /></ProtectedRoute>
          } />

          <Route path="/attendance/my"   element={<MyAttendance />} />
          <Route path="/attendance/team" element={
            <ProtectedRoute roles={['ADMIN', 'MANAGER']}><TeamAttendance /></ProtectedRoute>
          } />

          <Route path="/leave/my"     element={<MyLeave />} />
          <Route path="/leave/manage" element={
            <ProtectedRoute roles={['ADMIN', 'MANAGER']}><ManageLeave /></ProtectedRoute>
          } />

          <Route path="/payroll/my"     element={<MyPayroll />} />
          <Route path="/payroll/manage" element={
            <ProtectedRoute roles={['ADMIN']}><ManagePayroll /></ProtectedRoute>
          } />

          <Route path="/reports" element={
            <ProtectedRoute roles={['ADMIN', 'MANAGER']}><Reports /></ProtectedRoute>
          } />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
