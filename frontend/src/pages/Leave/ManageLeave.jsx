import { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchAllLeaves, fetchTeamLeaves, processLeave } from '../../store/slices/leaveSlice';
import { useAuth } from '../../hooks/useAuth';

const STATUS_BADGE = { PENDING: 'badge-warning', APPROVED: 'badge-success', REJECTED: 'badge-danger', CANCELLED: 'badge-gray' };

export default function ManageLeave() {
  const dispatch   = useDispatch();
  const { isAdmin } = useAuth();
  const { allLeaves, teamLeaves, loading, error } = useSelector((s) => s.leave);

  const leaves = isAdmin ? allLeaves : teamLeaves;

  const [status, setStatus] = useState('PENDING');
  const [page,   setPage]   = useState(0);
  const [modal,  setModal]  = useState(null);   // leave request obj
  const [action, setAction] = useState('APPROVED');
  const [comments, setComments] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (isAdmin) dispatch(fetchAllLeaves({ status: status || '', page, size: 15 }));
    else         dispatch(fetchTeamLeaves({ page, size: 15 }));
  }, [dispatch, isAdmin, status, page]);

  const openModal  = (l) => { setModal(l); setAction('APPROVED'); setComments(''); };
  const closeModal = ()  => setModal(null);

  const submit = async () => {
    setSaving(true);
    await dispatch(processLeave({ id: modal.id, data: { status: action, comments } }));
    setSaving(false);
    closeModal();
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="page-title">{isAdmin ? 'All Leave Requests' : 'Team Leave Requests'}</div>
          <div className="page-subtitle">{leaves?.totalElements ?? 0} total</div>
        </div>
        {isAdmin && (
          <select className="form-control" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }} style={{ width: 'auto' }}>
            <option value="">All Statuses</option>
            <option value="PENDING">Pending</option>
            <option value="APPROVED">Approved</option>
            <option value="REJECTED">Rejected</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
        )}
      </div>

      {error && <div className="alert alert-error" style={{ marginBottom: 12 }}>{error}</div>}

      <div className="card" style={{ padding: 0 }}>
        {loading ? (
          <div className="loading-center"><div className="spinner spinner-lg" /></div>
        ) : leaves?.content?.length === 0 ? (
          <div className="empty-state"><div className="empty-icon">✅</div><p>No leave requests found</p></div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr><th>Employee</th><th>Type</th><th>Dates</th><th>Days</th><th>Reason</th><th>Status</th><th>Applied</th><th></th></tr>
              </thead>
              <tbody>
                {leaves?.content?.map((l) => (
                  <tr key={l.id}>
                    <td>
                      <div className="fw-600">{l.employeeName}</div>
                      <div className="text-sm text-muted">{l.employeeCode}</div>
                    </td>
                    <td><span className="badge badge-purple">{l.leaveType}</span></td>
                    <td className="text-sm">{l.startDate} → {l.endDate}</td>
                    <td className="fw-600">{l.totalDays}d</td>
                    <td className="text-sm text-muted" style={{ maxWidth: 180 }}>{l.reason}</td>
                    <td><span className={`badge ${STATUS_BADGE[l.status]}`}>{l.status}</span></td>
                    <td className="text-sm text-muted">{l.appliedAt?.split('T')[0]}</td>
                    <td>
                      {l.status === 'PENDING' && (
                        <button className="btn btn-primary btn-xs" onClick={() => openModal(l)}>Review</button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {leaves && leaves.totalPages > 1 && (
          <div className="pagination" style={{ padding: '12px 16px' }}>
            <button className="page-btn" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>‹</button>
            <span className="page-info">{page + 1} / {leaves.totalPages}</span>
            <button className="page-btn" disabled={page >= leaves.totalPages - 1} onClick={() => setPage((p) => p + 1)}>›</button>
          </div>
        )}
      </div>

      {/* Review modal */}
      {modal && (
        <div className="modal-overlay" onClick={closeModal}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <span className="modal-title">Review Leave Request</span>
              <button className="close-btn" onClick={closeModal}>×</button>
            </div>
            <div className="modal-body">
              <div style={{ background: 'var(--gray-50)', borderRadius: 8, padding: 14, fontSize: 13 }}>
                <div><strong>Employee:</strong> {modal.employeeName} ({modal.employeeCode})</div>
                <div style={{ marginTop: 4 }}><strong>Type:</strong> {modal.leaveType} · <strong>Days:</strong> {modal.totalDays}</div>
                <div style={{ marginTop: 4 }}><strong>Dates:</strong> {modal.startDate} → {modal.endDate}</div>
                <div style={{ marginTop: 4 }}><strong>Reason:</strong> {modal.reason}</div>
              </div>
              <div className="form-group">
                <label className="form-label">Decision *</label>
                <div style={{ display: 'flex', gap: 10 }}>
                  {['APPROVED', 'REJECTED'].map((v) => (
                    <label key={v} style={{ display: 'flex', alignItems: 'center', gap: 6, cursor: 'pointer', fontSize: 13 }}>
                      <input type="radio" name="action" value={v} checked={action === v} onChange={() => setAction(v)} />
                      <span className={`badge ${v === 'APPROVED' ? 'badge-success' : 'badge-danger'}`}>{v}</span>
                    </label>
                  ))}
                </div>
              </div>
              <div className="form-group">
                <label className="form-label">Comments</label>
                <textarea rows={3} className="form-control" placeholder="Optional review comments…" value={comments} onChange={(e) => setComments(e.target.value)} />
              </div>
            </div>
            <div className="modal-footer">
              <button className="btn btn-secondary" onClick={closeModal}>Cancel</button>
              <button className={`btn ${action === 'APPROVED' ? 'btn-success' : 'btn-danger'}`} onClick={submit} disabled={saving}>
                {saving ? 'Saving…' : action === 'APPROVED' ? '✓ Approve' : '✗ Reject'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
