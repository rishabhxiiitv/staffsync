import { useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchAllPayroll, runProcessMonthly, runApproveMonthly, runMarkPaid } from '../../store/slices/payrollSlice';

const MONTHS = ['', 'January', 'February', 'March', 'April', 'May', 'June',
                    'July', 'August', 'September', 'October', 'November', 'December'];
const STATUS_BADGE = { DRAFT: 'badge-gray', PROCESSED: 'badge-info', PAID: 'badge-success' };

function fmt(n) {
  return n != null ? `₹${Number(n).toLocaleString('en-IN', { minimumFractionDigits: 2 })}` : '—';
}

export default function ManagePayroll() {
  const dispatch = useDispatch();
  const { allPayroll, loading, processing, error } = useSelector((s) => s.payroll);

  const now = new Date();
  const [year,  setYear]  = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [page,  setPage]  = useState(0);
  const [toast, setToast] = useState('');

  const notify = (msg) => { setToast(msg); setTimeout(() => setToast(''), 4000); };

  useEffect(() => {
    dispatch(fetchAllPayroll({ year, month, page, size: 20 }));
  }, [dispatch, year, month, page]);

  const processAll = async () => {
    if (!window.confirm(`Process payroll for all employees for ${MONTHS[month]} ${year}?`)) return;
    const res = await dispatch(runProcessMonthly({ year, month }));
    if (!res.error) notify(`Payroll generated for ${res.payload?.length ?? 0} employees.`);
  };

  const approveAll = async () => {
    if (!window.confirm('Approve all DRAFT payrolls for this month?')) return;
    const res = await dispatch(runApproveMonthly({ year, month }));
    if (!res.error) notify(`${res.payload?.approved ?? 0} payrolls approved.`);
  };

  const markPaid = async (id) => {
    const res = await dispatch(runMarkPaid(id));
    if (!res.error) notify('Marked as PAID.');
  };

  const records  = allPayroll?.content ?? [];
  const draftCount = records.filter((r) => r.status === 'DRAFT').length;
  const processedCount = records.filter((r) => r.status === 'PROCESSED').length;
  const totalNet = records.reduce((s, r) => s + (r.netPay ?? 0), 0);

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="page-title">Payroll Management</div>
          <div className="page-subtitle">{MONTHS[month]} {year}</div>
        </div>
        <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
          <select className="form-control" value={month} onChange={(e) => { setMonth(+e.target.value); setPage(0); }} style={{ width: 'auto' }}>
            {MONTHS.slice(1).map((m, i) => <option key={i} value={i + 1}>{m}</option>)}
          </select>
          <select className="form-control" value={year} onChange={(e) => { setYear(+e.target.value); setPage(0); }} style={{ width: 'auto' }}>
            {[now.getFullYear(), now.getFullYear() - 1].map((y) => <option key={y} value={y}>{y}</option>)}
          </select>
        </div>
      </div>

      {toast && <div className="alert alert-success" style={{ marginBottom: 16 }}>{toast}</div>}
      {error && <div className="alert alert-error"   style={{ marginBottom: 16 }}>{error}</div>}

      {/* Summary bar */}
      {records.length > 0 && (
        <div className="stat-grid" style={{ gridTemplateColumns: 'repeat(4, 1fr)', marginBottom: 20 }}>
          {[
            { label: 'Total Employees', value: allPayroll?.totalElements ?? records.length, icon: '👥', color: '#e0e7ff' },
            { label: 'Draft',           value: draftCount,      icon: '📝', color: '#fef3c7' },
            { label: 'Processed',       value: processedCount,  icon: '✅', color: '#d1fae5' },
            { label: 'Total Net Pay',   value: fmt(totalNet),   icon: '💰', color: '#ede9fe' },
          ].map((s) => (
            <div key={s.label} className="stat-card">
              <div className="stat-icon" style={{ background: s.color }}>{s.icon}</div>
              <div className="stat-value" style={{ fontSize: typeof s.value === 'string' ? 16 : 26 }}>{s.value}</div>
              <div className="stat-label">{s.label}</div>
            </div>
          ))}
        </div>
      )}

      {/* Actions */}
      <div className="card" style={{ marginBottom: 20 }}>
        <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', alignItems: 'center' }}>
          <button className="btn btn-primary" onClick={processAll} disabled={processing}>
            {processing ? <><span className="spinner" /> Processing…</> : '⚙️ Process Payroll'}
          </button>
          {draftCount > 0 && (
            <button className="btn btn-success" onClick={approveAll} disabled={processing}>
              ✅ Approve All Drafts ({draftCount})
            </button>
          )}
          <span className="text-muted text-sm">
            Process generates/refreshes DRAFT payrolls for all active employees. Approve moves them to PROCESSED.
          </span>
        </div>
      </div>

      {/* Table */}
      <div className="card" style={{ padding: 0 }}>
        {loading ? (
          <div className="loading-center"><div className="spinner spinner-lg" /></div>
        ) : records.length === 0 ? (
          <div className="empty-state">
            <div className="empty-icon">💳</div>
            <p>No payroll records yet. Click "Process Payroll" to generate.</p>
          </div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>Department</th>
                  <th>Basic</th>
                  <th>Allowances</th>
                  <th>Deductions</th>
                  <th>Net Pay</th>
                  <th>Days</th>
                  <th>Status</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {records.map((p) => (
                  <tr key={p.id}>
                    <td>
                      <div className="fw-600">{p.employeeName}</div>
                      <div className="text-sm text-muted">{p.employeeCode}</div>
                    </td>
                    <td className="text-sm">{p.departmentName ?? '—'}</td>
                    <td className="text-sm">{fmt(p.basicSalary)}</td>
                    <td className="text-sm" style={{ color: 'var(--success)' }}>+{fmt(p.allowances)}</td>
                    <td className="text-sm" style={{ color: 'var(--danger)' }}>-{fmt(p.deductions)}</td>
                    <td className="fw-600">{fmt(p.netPay)}</td>
                    <td className="text-sm">{p.presentDays}/{p.workingDays}</td>
                    <td><span className={`badge ${STATUS_BADGE[p.status]}`}>{p.status}</span></td>
                    <td>
                      {p.status === 'PROCESSED' && (
                        <button className="btn btn-success btn-xs" onClick={() => markPaid(p.id)}>Mark Paid</button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {allPayroll && allPayroll.totalPages > 1 && (
          <div className="pagination" style={{ padding: '12px 16px' }}>
            <button className="page-btn" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>‹</button>
            <span className="page-info">{page + 1} / {allPayroll.totalPages}</span>
            <button className="page-btn" disabled={page >= allPayroll.totalPages - 1} onClick={() => setPage((p) => p + 1)}>›</button>
          </div>
        )}
      </div>
    </div>
  );
}
