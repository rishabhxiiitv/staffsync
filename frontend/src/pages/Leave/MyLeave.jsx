import { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchMyLeaves, fetchMyBalance, applyLeave, cancelLeave } from '../../store/slices/leaveSlice';

const LEAVE_TYPES = ['ANNUAL', 'SICK', 'CASUAL', 'UNPAID', 'MATERNITY', 'PATERNITY'];
const STATUS_BADGE = { PENDING: 'badge-warning', APPROVED: 'badge-success', REJECTED: 'badge-danger', CANCELLED: 'badge-gray' };

const emptyForm = { leaveType: 'ANNUAL', startDate: '', endDate: '', reason: '' };

export default function MyLeave() {
  const dispatch = useDispatch();
  const { myLeaves, balance, loading, error } = useSelector((s) => s.leave);

  const [page,     setPage]     = useState(0);
  const [applyOpen, setApplyOpen] = useState(false);
  const [form,     setForm]     = useState(emptyForm);
  const [saving,   setSaving]   = useState(false);
  const [success,  setSuccess]  = useState('');

  useEffect(() => {
    dispatch(fetchMyBalance());
    dispatch(fetchMyLeaves({ page, size: 10 }));
  }, [dispatch, page]);

  const handle = (e) => setForm((p) => ({ ...p, [e.target.name]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    setSaving(true);
    const res = await dispatch(applyLeave(form));
    setSaving(false);
    if (!res.error) {
      setApplyOpen(false);
      setForm(emptyForm);
      setSuccess('Leave request submitted successfully!');
      setTimeout(() => setSuccess(''), 4000);
    }
  };

  const cancel = async (id) => {
    if (!window.confirm('Cancel this leave request?')) return;
    dispatch(cancelLeave(id));
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="page-title">My Leave</div>
          <div className="page-subtitle">Track your leave balance and requests</div>
        </div>
        <button className="btn btn-primary" onClick={() => setApplyOpen(true)}>+ Apply Leave</button>
      </div>

      {success && <div className="alert alert-success" style={{ marginBottom: 16 }}>{success}</div>}
      {error   && <div className="alert alert-error"   style={{ marginBottom: 16 }}>{error}</div>}

      {/* Balance cards */}
      <div className="balance-grid">
        {balance.map((b) => (
          <div key={b.id} className="balance-card">
            <div className="b-type">{b.leaveType}</div>
            <div className="b-remaining">{b.remainingDays}</div>
            <div className="b-total">{b.usedDays} used / {b.totalDays} total</div>
          </div>
        ))}
      </div>

      {/* Leave history */}
      <div className="card" style={{ padding: 0 }}>
        <div className="card-header" style={{ padding: '16px 20px' }}>
          <span className="card-title">Leave Requests</span>
        </div>
        {loading ? (
          <div className="loading-center"><div className="spinner" /></div>
        ) : myLeaves?.content?.length === 0 ? (
          <div className="empty-state"><div className="empty-icon">📅</div><p>No leave requests yet</p></div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Type</th><th>Dates</th><th>Days</th><th>Reason</th><th>Status</th><th>Applied</th><th></th></tr>
              </thead>
              <tbody>
                {myLeaves?.content?.map((l) => (
                  <tr key={l.id}>
                    <td><span className="badge badge-purple">{l.leaveType}</span></td>
                    <td className="text-sm">{l.startDate} → {l.endDate}</td>
                    <td className="fw-600">{l.totalDays}d</td>
                    <td className="text-sm text-muted" style={{ maxWidth: 200 }}>{l.reason}</td>
                    <td><span className={`badge ${STATUS_BADGE[l.status]}`}>{l.status}</span></td>
                    <td className="text-sm text-muted">{l.appliedAt?.split('T')[0]}</td>
                    <td>
                      {l.status === 'PENDING' && (
                        <button className="btn btn-ghost btn-xs" style={{ color: 'var(--danger)' }} onClick={() => cancel(l.id)}>Cancel</button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {myLeaves && myLeaves.totalPages > 1 && (
          <div className="pagination" style={{ padding: '12px 16px' }}>
            <button className="page-btn" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>‹</button>
            <span className="page-info">{page + 1} / {myLeaves.totalPages}</span>
            <button className="page-btn" disabled={page >= myLeaves.totalPages - 1} onClick={() => setPage((p) => p + 1)}>›</button>
          </div>
        )}
      </div>

      {/* Apply modal */}
      {applyOpen && (
        <div className="modal-overlay" onClick={() => setApplyOpen(false)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <span className="modal-title">Apply for Leave</span>
              <button className="close-btn" onClick={() => setApplyOpen(false)}>×</button>
            </div>
            <form onSubmit={submit}>
              <div className="modal-body">
                <div className="form-group">
                  <label className="form-label">Leave Type *</label>
                  <select name="leaveType" className="form-control" value={form.leaveType} onChange={handle}>
                    {LEAVE_TYPES.map((t) => <option key={t} value={t}>{t}</option>)}
                  </select>
                </div>
                <div className="form-row form-row-2">
                  <div className="form-group">
                    <label className="form-label">Start Date *</label>
                    <input name="startDate" type="date" required className="form-control" value={form.startDate} onChange={handle} />
                  </div>
                  <div className="form-group">
                    <label className="form-label">End Date *</label>
                    <input name="endDate" type="date" required className="form-control" value={form.endDate} onChange={handle} />
                  </div>
                </div>
                <div className="form-group">
                  <label className="form-label">Reason *</label>
                  <textarea name="reason" required rows={3} className="form-control" placeholder="Briefly explain the reason…" value={form.reason} onChange={handle} />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setApplyOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Submitting…' : 'Submit Request'}</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
