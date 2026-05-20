import { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchTeamAttendance } from '../../store/slices/attendanceSlice';

const STATUS_BADGE = { PRESENT: 'badge-success', WFH: 'badge-info', ABSENT: 'badge-danger', HALF_DAY: 'badge-warning', ON_LEAVE: 'badge-purple' };

export default function TeamAttendance() {
  const dispatch = useDispatch();
  const { teamRecords, loading } = useSelector((s) => s.attendance);
  const [date, setDate] = useState(new Date().toISOString().split('T')[0]);

  useEffect(() => { dispatch(fetchTeamAttendance(date)); }, [dispatch, date]);

  const counts = teamRecords.reduce((acc, r) => {
    acc[r.status] = (acc[r.status] || 0) + 1;
    return acc;
  }, {});

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="page-title">Team Attendance</div>
          <div className="page-subtitle">{teamRecords.length} records</div>
        </div>
        <input type="date" className="form-control" value={date} onChange={(e) => setDate(e.target.value)} style={{ width: 'auto' }} />
      </div>

      {/* Summary pills */}
      {teamRecords.length > 0 && (
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginBottom: 20 }}>
          {Object.entries(counts).map(([status, count]) => (
            <div key={status} style={{ display: 'flex', alignItems: 'center', gap: 6, background: 'var(--white)', border: '1px solid var(--gray-200)', borderRadius: 8, padding: '8px 14px' }}>
              <span className={`badge ${STATUS_BADGE[status] || 'badge-gray'}`}>{status}</span>
              <span className="fw-600">{count}</span>
            </div>
          ))}
        </div>
      )}

      <div className="card" style={{ padding: 0 }}>
        {loading ? (
          <div className="loading-center"><div className="spinner spinner-lg" /></div>
        ) : teamRecords.length === 0 ? (
          <div className="empty-state"><div className="empty-icon">📊</div><p>No attendance data for {date}</p></div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Employee</th><th>Status</th><th>Check In</th><th>Check Out</th><th>Hours</th><th>Notes</th></tr>
              </thead>
              <tbody>
                {teamRecords.map((r) => (
                  <tr key={r.id}>
                    <td>
                      <div className="fw-600">{r.employeeName}</div>
                      <div className="text-sm text-muted">{r.employeeCode}</div>
                    </td>
                    <td><span className={`badge ${STATUS_BADGE[r.status] || 'badge-gray'}`}>{r.status}</span></td>
                    <td className="text-sm">{r.checkInTime ?? '—'}</td>
                    <td className="text-sm">{r.checkOutTime ?? '—'}</td>
                    <td className="text-sm">{r.workHours ? `${r.workHours.toFixed(1)}h` : '—'}</td>
                    <td className="text-sm text-muted">{r.notes ?? ''}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
