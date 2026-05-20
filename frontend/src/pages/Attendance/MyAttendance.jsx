import { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { checkIn, checkOut, fetchTodayAtt, fetchMyAttendance } from '../../store/slices/attendanceSlice';

const STATUS_BADGE = { PRESENT: 'badge-success', WFH: 'badge-info', ABSENT: 'badge-danger', HALF_DAY: 'badge-warning', ON_LEAVE: 'badge-purple' };
const MONTHS = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];

export default function MyAttendance() {
  const dispatch = useDispatch();
  const { today, myRecords, loading, error } = useSelector((s) => s.attendance);

  const now  = new Date();
  const [year,  setYear]  = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [time,  setTime]  = useState(new Date().toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', second: '2-digit' }));
  const [notes, setNotes] = useState('');

  useEffect(() => { dispatch(fetchTodayAtt()); }, [dispatch]);
  useEffect(() => {
    dispatch(fetchMyAttendance({ year, month }));
  }, [dispatch, year, month]);

  useEffect(() => {
    const t = setInterval(() => setTime(new Date().toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', second: '2-digit' })), 1000);
    return () => clearInterval(t);
  }, []);

  const handleCheckIn = () => dispatch(checkIn({ notes }));
  const handleCheckOut = () => dispatch(checkOut());

  const checkedIn  = today?.checkInTime && !today?.checkOutTime;
  const checkedOut = today?.checkInTime &&  today?.checkOutTime;

  return (
    <div>
      {/* Check-in widget */}
      <div className="checkin-widget">
        <div className="time-display">{time}</div>
        <div className="date-display">{now.toLocaleDateString('en-IN', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' })}</div>

        {!today && !checkedIn && (
          <>
            <input
              className="form-control" placeholder="Work notes (optional)"
              value={notes} onChange={(e) => setNotes(e.target.value)}
              style={{ maxWidth: 320, margin: '0 auto 16px', background: 'rgba(255,255,255,.15)', color: '#fff', borderColor: 'rgba(255,255,255,.3)' }}
            />
            <button className="btn-checkin" onClick={handleCheckIn} disabled={loading}>
              {loading ? 'Checking in…' : '⏱ Check In'}
            </button>
          </>
        )}

        {checkedIn && (
          <>
            <div className="status-text">Checked in at <strong>{today.checkInTime}</strong></div>
            <button className="btn-checkin" onClick={handleCheckOut} disabled={loading} style={{ marginTop: 12 }}>
              {loading ? 'Checking out…' : '⏹ Check Out'}
            </button>
          </>
        )}

        {checkedOut && (
          <div>
            <div className="status-text">✅ {today.checkInTime} → {today.checkOutTime}</div>
            <div className="status-text" style={{ marginTop: 4 }}>Work hours: <strong>{today.workHours?.toFixed(1)}h</strong> · <span className={`badge ${STATUS_BADGE[today.status]}`}>{today.status}</span></div>
          </div>
        )}

        {error && <div style={{ marginTop: 10, color: '#fca5a5', fontSize: 13 }}>{error}</div>}
      </div>

      {/* Monthly records */}
      <div className="card">
        <div className="card-header">
          <span className="card-title">Attendance History</span>
          <div style={{ display: 'flex', gap: 8 }}>
            <select className="form-control" value={month} onChange={(e) => setMonth(+e.target.value)} style={{ width: 'auto' }}>
              {MONTHS.map((m, i) => <option key={i} value={i + 1}>{m}</option>)}
            </select>
            <select className="form-control" value={year} onChange={(e) => setYear(+e.target.value)} style={{ width: 'auto' }}>
              {[now.getFullYear(), now.getFullYear() - 1].map((y) => <option key={y} value={y}>{y}</option>)}
            </select>
          </div>
        </div>

        {loading ? (
          <div className="loading-center"><div className="spinner" /></div>
        ) : myRecords.length === 0 ? (
          <div className="empty-state"><div className="empty-icon">📅</div><p>No attendance records for this period</p></div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Date</th><th>Status</th><th>Check In</th><th>Check Out</th><th>Hours</th><th>Notes</th></tr>
              </thead>
              <tbody>
                {myRecords.map((r) => (
                  <tr key={r.id}>
                    <td className="fw-600">{r.date}</td>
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
