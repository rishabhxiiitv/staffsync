import { useState } from 'react';
import { useAuth } from '../../hooks/useAuth';
import * as reportSvc from '../../services/reportService';
import { useFetch } from '../../hooks/useFetch';

const MONTHS = ['', 'January', 'February', 'March', 'April', 'May', 'June',
                    'July', 'August', 'September', 'October', 'November', 'December'];

function fmt(n) {
  return n != null ? `₹${Number(n).toLocaleString('en-IN', { minimumFractionDigits: 2 })}` : '—';
}

function triggerDownload(blob, filename) {
  const url = URL.createObjectURL(blob);
  const a   = document.createElement('a');
  a.href = url; a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}

export default function Reports() {
  const { isAdmin } = useAuth();
  const now = new Date();

  const [year,  setYear]  = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [syncing,   setSyncing]   = useState(false);
  const [syncMsg,   setSyncMsg]   = useState('');
  const [dlLoading, setDlLoading] = useState({});

  // Summaries auto-fetched when year/month change
  const { data: payrollSummary,    loading: pLoading }  = useFetch(() => isAdmin ? reportSvc.getPayrollSummary(year, month) : Promise.resolve([]),    [year, month]);
  const { data: attendanceSummary, loading: aLoading }  = useFetch(() => reportSvc.getAttendanceSummary(year, month), [year, month]);

  const download = async (key, fetchFn, filename) => {
    setDlLoading((p) => ({ ...p, [key]: true }));
    try {
      const blob = await fetchFn(year, month);
      triggerDownload(blob, filename);
    } catch {
      alert('Download failed. Please try again.');
    } finally {
      setDlLoading((p) => ({ ...p, [key]: false }));
    }
  };

  const syncAttendance = async () => {
    setSyncing(true);
    try {
      await reportSvc.syncAttendance(year, month);
      setSyncMsg('Attendance sync triggered — data will be ready shortly.');
      setTimeout(() => setSyncMsg(''), 5000);
    } catch {
      setSyncMsg('Sync failed.');
    } finally {
      setSyncing(false);
    }
  };

  const monthLabel = `${MONTHS[month]} ${year}`;

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="page-title">Reports & Analytics</div>
          <div className="page-subtitle">Department-level summaries from SQL Server analytics store</div>
        </div>
        <div style={{ display: 'flex', gap: 8 }}>
          <select className="form-control" value={month} onChange={(e) => setMonth(+e.target.value)} style={{ width: 'auto' }}>
            {MONTHS.slice(1).map((m, i) => <option key={i} value={i + 1}>{m}</option>)}
          </select>
          <select className="form-control" value={year} onChange={(e) => setYear(+e.target.value)} style={{ width: 'auto' }}>
            {[now.getFullYear(), now.getFullYear() - 1].map((y) => <option key={y} value={y}>{y}</option>)}
          </select>
        </div>
      </div>

      {syncMsg && <div className="alert alert-info" style={{ marginBottom: 16 }}>{syncMsg}</div>}

      {/* ─── Payroll Reports (ADMIN only) ─── */}
      {isAdmin && (
        <div className="report-section">
          <div className="report-section-title">💰 Payroll Report — {monthLabel}</div>

          <div className="download-btns" style={{ marginBottom: 20 }}>
            <button className="btn btn-danger" onClick={() => download('payPdf', reportSvc.downloadPayrollPdf, `payroll-${year}-${String(month).padStart(2,'0')}.pdf`)} disabled={dlLoading.payPdf}>
              {dlLoading.payPdf ? 'Generating…' : '⬇ Download PDF'}
            </button>
            <button className="btn btn-secondary" onClick={() => download('payCsv', reportSvc.downloadPayrollCsv, `payroll-${year}-${String(month).padStart(2,'0')}.csv`)} disabled={dlLoading.payCsv}>
              {dlLoading.payCsv ? 'Generating…' : '⬇ Download CSV'}
            </button>
          </div>

          {pLoading ? (
            <div className="loading-center"><div className="spinner" /></div>
          ) : !payrollSummary || payrollSummary.length === 0 ? (
            <div className="alert alert-info">No payroll summary data available. Process payroll first to populate analytics.</div>
          ) : (
            <div className="card" style={{ padding: 0 }}>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr><th>Department</th><th>Employees</th><th>Total Basic</th><th>Allowances</th><th>Deductions</th><th>Total Net Pay</th></tr>
                  </thead>
                  <tbody>
                    {payrollSummary.map((s) => (
                      <tr key={s.departmentId}>
                        <td className="fw-600">{s.departmentName}</td>
                        <td>{s.totalEmployees}</td>
                        <td>{fmt(s.totalBasicSalary)}</td>
                        <td style={{ color: 'var(--success)' }}>+{fmt(s.totalAllowances)}</td>
                        <td style={{ color: 'var(--danger)' }}>-{fmt(s.totalDeductions)}</td>
                        <td className="fw-600" style={{ color: 'var(--primary)' }}>{fmt(s.totalNetPay)}</td>
                      </tr>
                    ))}
                    <tr style={{ fontWeight: 700, background: 'var(--gray-50)' }}>
                      <td>TOTAL</td>
                      <td>{payrollSummary.reduce((s, r) => s + r.totalEmployees, 0)}</td>
                      <td>{fmt(payrollSummary.reduce((s, r) => s + r.totalBasicSalary, 0))}</td>
                      <td>{fmt(payrollSummary.reduce((s, r) => s + r.totalAllowances, 0))}</td>
                      <td>{fmt(payrollSummary.reduce((s, r) => s + r.totalDeductions, 0))}</td>
                      <td style={{ color: 'var(--primary)' }}>{fmt(payrollSummary.reduce((s, r) => s + r.totalNetPay, 0))}</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      )}

      {/* ─── Attendance Reports ─── */}
      <div className="report-section">
        <div className="report-section-title">📊 Attendance Report — {monthLabel}</div>

        <div style={{ display: 'flex', gap: 10, alignItems: 'center', marginBottom: 20, flexWrap: 'wrap' }}>
          <div className="download-btns">
            <button className="btn btn-danger" onClick={() => download('attPdf', reportSvc.downloadAttendancePdf, `attendance-${year}-${String(month).padStart(2,'0')}.pdf`)} disabled={dlLoading.attPdf}>
              {dlLoading.attPdf ? 'Generating…' : '⬇ Download PDF'}
            </button>
            <button className="btn btn-secondary" onClick={() => download('attCsv', reportSvc.downloadAttendanceCsv, `attendance-${year}-${String(month).padStart(2,'0')}.csv`)} disabled={dlLoading.attCsv}>
              {dlLoading.attCsv ? 'Generating…' : '⬇ Download CSV'}
            </button>
          </div>
          {isAdmin && (
            <button className="btn btn-warning btn-sm" onClick={syncAttendance} disabled={syncing}>
              {syncing ? '⏳ Syncing…' : '🔄 Sync Attendance Data'}
            </button>
          )}
        </div>

        {aLoading ? (
          <div className="loading-center"><div className="spinner" /></div>
        ) : !attendanceSummary || attendanceSummary.length === 0 ? (
          <div className="alert alert-info">
            No attendance summary data. {isAdmin ? 'Click "Sync Attendance Data" to compute and store summaries.' : 'Ask your admin to sync attendance data.'}
          </div>
        ) : (
          <div className="card" style={{ padding: 0 }}>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr><th>Department</th><th>Present</th><th>Absent</th><th>WFH</th><th>Half-Day</th><th>On Leave</th><th>Attendance %</th></tr>
                </thead>
                <tbody>
                  {attendanceSummary.map((s) => (
                    <tr key={s.departmentId}>
                      <td className="fw-600">{s.departmentName}</td>
                      <td><span className="badge badge-success">{s.totalPresentCount}</span></td>
                      <td><span className="badge badge-danger">{s.totalAbsentCount}</span></td>
                      <td><span className="badge badge-info">{s.totalWfhCount}</span></td>
                      <td><span className="badge badge-warning">{s.totalHalfDayCount}</span></td>
                      <td><span className="badge badge-purple">{s.totalOnLeaveCount}</span></td>
                      <td>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                          <div style={{ flex: 1, height: 6, background: 'var(--gray-200)', borderRadius: 3, overflow: 'hidden', minWidth: 60 }}>
                            <div style={{ height: '100%', width: `${s.avgAttendanceRate}%`, background: s.avgAttendanceRate >= 80 ? 'var(--success)' : s.avgAttendanceRate >= 60 ? 'var(--warning)' : 'var(--danger)', borderRadius: 3 }} />
                          </div>
                          <span className="fw-600">{s.avgAttendanceRate?.toFixed(1)}%</span>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
