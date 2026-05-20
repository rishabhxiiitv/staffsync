import { useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchMyPayroll } from '../../store/slices/payrollSlice';

const MONTHS = ['', 'January', 'February', 'March', 'April', 'May', 'June',
                    'July', 'August', 'September', 'October', 'November', 'December'];

const STATUS_BADGE = { DRAFT: 'badge-gray', PROCESSED: 'badge-info', PAID: 'badge-success' };

function fmt(n) {
  return n != null ? `₹${Number(n).toLocaleString('en-IN', { minimumFractionDigits: 2 })}` : '—';
}

export default function MyPayroll() {
  const dispatch = useDispatch();
  const { myPayroll, loading } = useSelector((s) => s.payroll);
  const [year, setYear] = useState(new Date().getFullYear());
  const [detail, setDetail] = useState(null);

  useEffect(() => { dispatch(fetchMyPayroll(year)); }, [dispatch, year]);

  const now = new Date().getFullYear();

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="page-title">My Payroll</div>
          <div className="page-subtitle">{myPayroll.length} payslip{myPayroll.length !== 1 ? 's' : ''} for {year}</div>
        </div>
        <select className="form-control" value={year} onChange={(e) => setYear(+e.target.value)} style={{ width: 'auto' }}>
          {[now, now - 1, now - 2].map((y) => <option key={y} value={y}>{y}</option>)}
        </select>
      </div>

      {loading ? (
        <div className="loading-center"><div className="spinner spinner-lg" /></div>
      ) : myPayroll.length === 0 ? (
        <div className="empty-state"><div className="empty-icon">💰</div><p>No payroll records for {year}</p></div>
      ) : (
        <div className="payslip-grid">
          {myPayroll.map((p) => (
            <div key={p.id} className="payslip-card" style={{ cursor: 'pointer' }} onClick={() => setDetail(p)}>
              <div className="payslip-header">
                <div>
                  <div className="payslip-month">{MONTHS[p.month]}</div>
                  <div className="payslip-year">{p.year}</div>
                </div>
                <span className={`badge ${STATUS_BADGE[p.status]}`}>{p.status}</span>
              </div>
              <div className="payslip-rows">
                <div className="payslip-row">
                  <span className="label">Basic</span>
                  <span className="value">{fmt(p.basicSalary)}</span>
                </div>
                <div className="payslip-row">
                  <span className="label">Allowances</span>
                  <span className="value" style={{ color: 'var(--success)' }}>+{fmt(p.allowances)}</span>
                </div>
                <div className="payslip-row">
                  <span className="label">Deductions</span>
                  <span className="value" style={{ color: 'var(--danger)' }}>-{fmt(p.deductions)}</span>
                </div>
                <div className="payslip-divider" />
                <div className="payslip-net">
                  <span>Net Pay</span>
                  <span>{fmt(p.netPay)}</span>
                </div>
                <div className="payslip-row" style={{ marginTop: 8 }}>
                  <span className="label" style={{ fontSize: 12 }}>Attendance</span>
                  <span className="value" style={{ fontSize: 12 }}>{p.presentDays} / {p.workingDays} days</span>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Detail modal */}
      {detail && (
        <div className="modal-overlay" onClick={() => setDetail(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <span className="modal-title">Payslip — {MONTHS[detail.month]} {detail.year}</span>
              <button className="close-btn" onClick={() => setDetail(null)}>×</button>
            </div>
            <div className="modal-body">
              <div style={{ background: 'var(--gray-50)', borderRadius: 8, padding: 14, fontSize: 13 }}>
                <div className="fw-600" style={{ fontSize: 14, marginBottom: 8 }}>Salary Breakdown</div>
                {[
                  ['Basic (Earned)',   fmt(detail.basicSalary),  'inherit'],
                  ['HRA + Allowances', fmt(detail.allowances),   'var(--success)'],
                  ['PF + Tax',         `-${fmt(detail.deductions)}`, 'var(--danger)'],
                ].map(([l, v, c]) => (
                  <div key={l} style={{ display: 'flex', justifyContent: 'space-between', padding: '5px 0', borderBottom: '1px solid var(--gray-200)' }}>
                    <span className="text-muted">{l}</span>
                    <span className="fw-600" style={{ color: c }}>{v}</span>
                  </div>
                ))}
                <div style={{ display: 'flex', justifyContent: 'space-between', padding: '10px 0 0', fontWeight: 700, fontSize: 15 }}>
                  <span>Net Pay</span>
                  <span style={{ color: 'var(--primary)' }}>{fmt(detail.netPay)}</span>
                </div>
              </div>
              <div style={{ background: 'var(--gray-50)', borderRadius: 8, padding: 14, fontSize: 13 }}>
                <div className="fw-600" style={{ fontSize: 14, marginBottom: 8 }}>Attendance Summary</div>
                {[
                  ['Working Days',     detail.workingDays],
                  ['Present Days',     detail.presentDays],
                  ['Approved Leave',   detail.leaveDays],
                ].map(([l, v]) => (
                  <div key={l} style={{ display: 'flex', justifyContent: 'space-between', padding: '5px 0' }}>
                    <span className="text-muted">{l}</span>
                    <span className="fw-600">{v}</span>
                  </div>
                ))}
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <span className="text-muted text-sm">Status:</span>
                <span className={`badge ${STATUS_BADGE[detail.status]}`}>{detail.status}</span>
                {detail.paidAt && <span className="text-sm text-muted">Paid: {detail.paidAt.split('T')[0]}</span>}
              </div>
            </div>
            <div className="modal-footer">
              <button className="btn btn-secondary" onClick={() => setDetail(null)}>Close</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
