import { useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { fetchTodayAtt } from '../../store/slices/attendanceSlice';
import { fetchMyBalance } from '../../store/slices/leaveSlice';
import { fetchMyPayroll } from '../../store/slices/payrollSlice';
import { fetchEmployees } from '../../store/slices/employeeSlice';
import { fetchAllLeaves } from '../../store/slices/leaveSlice';

const MONTH_NAMES = ['', 'Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

function statusBadge(status) {
  const map = { PRESENT: 'badge-success', WFH: 'badge-info', ABSENT: 'badge-danger', HALF_DAY: 'badge-warning', ON_LEAVE: 'badge-purple', PAID: 'badge-success', PROCESSED: 'badge-info', DRAFT: 'badge-gray', PENDING: 'badge-warning', APPROVED: 'badge-success', REJECTED: 'badge-danger' };
  return <span className={`badge ${map[status] || 'badge-gray'}`}>{status}</span>;
}

export default function Dashboard() {
  const dispatch   = useDispatch();
  const navigate   = useNavigate();
  const { user, isAdmin, isManager, hasRole } = useAuth();
  const today      = useSelector((s) => s.attendance.today);
  const balance    = useSelector((s) => s.leave.balance);
  const myPayroll  = useSelector((s) => s.payroll.myPayroll);
  const employees  = useSelector((s) => s.employees.list);
  const allLeaves  = useSelector((s) => s.leave.allLeaves);

  const now = new Date();

  useEffect(() => {
    dispatch(fetchTodayAtt());
    dispatch(fetchMyBalance());
    dispatch(fetchMyPayroll(now.getFullYear()));
    if (hasRole('ADMIN', 'MANAGER')) {
      dispatch(fetchEmployees({ page: 0, size: 5 }));
      dispatch(fetchAllLeaves({ status: 'PENDING', page: 0, size: 5 }));
    }
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const latestPayslip = myPayroll?.[0];
  const annualLeave   = balance.find((b) => b.leaveType === 'ANNUAL');
  const totalEmp      = employees?.totalElements ?? 0;
  const pendingLeaves = allLeaves?.totalElements ?? 0;

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="page-title">Good {greeting()}, {user?.firstName}! 👋</div>
          <div className="page-subtitle">{user?.designation} · {user?.departmentName ?? 'No Department'}</div>
        </div>
      </div>

      {/* ─── Stat cards ─── */}
      <div className="stat-grid">
        <div className="stat-card">
          <div className="stat-icon" style={{ background: '#e0e7ff' }}>⏱</div>
          <div className="stat-value">{today ? statusBadge(today.status) : <span className="badge badge-gray">NOT MARKED</span>}</div>
          <div className="stat-label">Today's Attendance</div>
          <div className="stat-sub">{today?.checkInTime ? `In: ${today.checkInTime}` : 'Not checked in'}</div>
        </div>

        <div className="stat-card">
          <div className="stat-icon" style={{ background: '#d1fae5' }}>📅</div>
          <div className="stat-value">{annualLeave?.remainingDays ?? '—'}</div>
          <div className="stat-label">Annual Leave Remaining</div>
          <div className="stat-sub">of {annualLeave?.totalDays ?? 0} days</div>
        </div>

        <div className="stat-card">
          <div className="stat-icon" style={{ background: '#fef3c7' }}>💰</div>
          <div className="stat-value">
            {latestPayslip ? `₹${latestPayslip.netPay?.toLocaleString('en-IN')}` : '—'}
          </div>
          <div className="stat-label">Last Payslip</div>
          <div className="stat-sub">{latestPayslip ? `${MONTH_NAMES[latestPayslip.month]} ${latestPayslip.year}` : 'No records'}</div>
        </div>

        {hasRole('ADMIN', 'MANAGER') && (
          <div className="stat-card">
            <div className="stat-icon" style={{ background: '#ede9fe' }}>👥</div>
            <div className="stat-value">{totalEmp}</div>
            <div className="stat-label">Total Employees</div>
            <div className="stat-sub">Active headcount</div>
          </div>
        )}

        {hasRole('ADMIN', 'MANAGER') && (
          <div className="stat-card">
            <div className="stat-icon" style={{ background: '#fee2e2' }}>📋</div>
            <div className="stat-value">{pendingLeaves}</div>
            <div className="stat-label">Pending Leave Requests</div>
            <div className="stat-sub" style={{ color: pendingLeaves > 0 ? 'var(--warning)' : 'var(--gray-400)' }}>
              {pendingLeaves > 0 ? 'Needs review' : 'All clear'}
            </div>
          </div>
        )}
      </div>

      {/* ─── Quick actions ─── */}
      <div className="card" style={{ marginBottom: 24 }}>
        <div className="card-header">
          <span className="card-title">Quick Actions</span>
        </div>
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
          <button className="btn btn-primary btn-sm" onClick={() => navigate('/attendance/my')}>
            {today ? '⏱ View Attendance' : '⏱ Check In'}
          </button>
          <button className="btn btn-secondary btn-sm" onClick={() => navigate('/leave/my')}>
            📅 Apply Leave
          </button>
          <button className="btn btn-secondary btn-sm" onClick={() => navigate('/payroll/my')}>
            💰 View Payslips
          </button>
          {hasRole('ADMIN', 'MANAGER') && (
            <button className="btn btn-secondary btn-sm" onClick={() => navigate('/leave/manage')}>
              ✅ Review Leave Requests
            </button>
          )}
          {isAdmin && (
            <button className="btn btn-secondary btn-sm" onClick={() => navigate('/payroll/manage')}>
              💳 Process Payroll
            </button>
          )}
          {hasRole('ADMIN', 'MANAGER') && (
            <button className="btn btn-secondary btn-sm" onClick={() => navigate('/reports')}>
              📈 View Reports
            </button>
          )}
        </div>
      </div>

      {/* ─── Pending leaves table (manager/admin) ─── */}
      {hasRole('ADMIN', 'MANAGER') && allLeaves?.content?.length > 0 && (
        <div className="card">
          <div className="card-header">
            <span className="card-title">Pending Leave Requests</span>
            <button className="btn btn-ghost btn-sm" onClick={() => navigate('/leave/manage')}>View all →</button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>Type</th>
                  <th>Dates</th>
                  <th>Days</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {allLeaves.content.slice(0, 5).map((l) => (
                  <tr key={l.id}>
                    <td className="fw-600">{l.employeeName}</td>
                    <td>{l.leaveType}</td>
                    <td className="text-sm">{l.startDate} → {l.endDate}</td>
                    <td>{l.totalDays}d</td>
                    <td>{statusBadge(l.status)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}

function greeting() {
  const h = new Date().getHours();
  if (h < 12) return 'morning';
  if (h < 17) return 'afternoon';
  return 'evening';
}
