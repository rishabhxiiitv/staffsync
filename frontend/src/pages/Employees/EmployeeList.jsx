import { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchEmployees, createEmployee, updateEmployee, deactivateEmployee } from '../../store/slices/employeeSlice';
import { fetchDepartments } from '../../store/slices/departmentSlice';
import { useAuth } from '../../hooks/useAuth';

const ROLES = ['EMPLOYEE', 'MANAGER', 'ADMIN'];

const emptyForm = { firstName: '', lastName: '', email: '', phone: '', designation: '', role: 'EMPLOYEE', departmentId: '', joinDate: '', salary: '' };

export default function EmployeeList() {
  const dispatch    = useDispatch();
  const { isAdmin } = useAuth();
  const { list, loading, error } = useSelector((s) => s.employees);
  const departments = useSelector((s) => s.departments.list);

  const [search, setSearch] = useState('');
  const [deptFilter, setDeptFilter] = useState('');
  const [page, setPage]   = useState(0);
  const [modal, setModal] = useState(null);   // null | 'create' | employee-obj
  const [form,  setForm]  = useState(emptyForm);
  const [saving, setSaving] = useState(false);

  useEffect(() => { dispatch(fetchDepartments()); }, [dispatch]);

  useEffect(() => {
    dispatch(fetchEmployees({ search, departmentId: deptFilter || undefined, page, size: 15 }));
  }, [dispatch, search, deptFilter, page]);

  const openCreate = () => { setForm(emptyForm); setModal('create'); };
  const openEdit   = (emp) => {
    setForm({
      firstName: emp.firstName, lastName: emp.lastName, email: emp.email,
      phone: emp.phone ?? '', designation: emp.designation ?? '',
      role: emp.role, departmentId: emp.departmentId ?? '',
      joinDate: emp.joinDate ?? '', salary: emp.salary ?? '',
    });
    setModal(emp);
  };
  const closeModal = () => setModal(null);

  const handle = (e) => setForm((p) => ({ ...p, [e.target.name]: e.target.value }));

  const save = async (e) => {
    e.preventDefault();
    setSaving(true);
    const payload = { ...form, departmentId: form.departmentId || null, salary: form.salary || null };
    if (modal === 'create') {
      await dispatch(createEmployee(payload));
    } else {
      await dispatch(updateEmployee({ id: modal.id, data: payload }));
    }
    setSaving(false);
    closeModal();
  };

  const deactivate = async (id) => {
    if (!window.confirm('Deactivate this employee?')) return;
    dispatch(deactivateEmployee(id));
  };

  const roleBadge = (r) => ({ ADMIN: 'badge-danger', MANAGER: 'badge-warning', EMPLOYEE: 'badge-info' }[r] || 'badge-gray');

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="page-title">Employees</div>
          <div className="page-subtitle">{list?.totalElements ?? 0} total employees</div>
        </div>
        {isAdmin && <button className="btn btn-primary" onClick={openCreate}>+ Add Employee</button>}
      </div>

      <div className="filters-bar">
        <input className="form-control" placeholder="Search name, email, ID…" value={search}
          onChange={(e) => { setSearch(e.target.value); setPage(0); }} style={{ minWidth: 220 }} />
        <select className="form-control" value={deptFilter} onChange={(e) => { setDeptFilter(e.target.value); setPage(0); }}>
          <option value="">All Departments</option>
          {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
        </select>
      </div>

      {error && <div className="alert alert-error" style={{ marginBottom: 12 }}>{error}</div>}

      <div className="card" style={{ padding: 0 }}>
        {loading ? (
          <div className="loading-center"><div className="spinner spinner-lg" /></div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>ID</th>
                  <th>Department</th>
                  <th>Designation</th>
                  <th>Role</th>
                  <th>Join Date</th>
                  {isAdmin && <th>Salary</th>}
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {list?.content?.length === 0 && (
                  <tr><td colSpan={8} style={{ textAlign: 'center', color: 'var(--gray-400)', padding: 40 }}>No employees found</td></tr>
                )}
                {list?.content?.map((emp) => (
                  <tr key={emp.id}>
                    <td>
                      <div className="fw-600">{emp.fullName}</div>
                      <div className="text-sm text-muted">{emp.email}</div>
                    </td>
                    <td className="text-sm text-muted">{emp.employeeId}</td>
                    <td>{emp.departmentName ?? '—'}</td>
                    <td className="text-sm">{emp.designation ?? '—'}</td>
                    <td><span className={`badge ${roleBadge(emp.role)}`}>{emp.role}</span></td>
                    <td className="text-sm text-muted">{emp.joinDate ?? '—'}</td>
                    {isAdmin && <td className="text-sm">{emp.salary ? `₹${Number(emp.salary).toLocaleString('en-IN')}` : '—'}</td>}
                    <td>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <button className="btn btn-ghost btn-xs" onClick={() => openEdit(emp)}>Edit</button>
                        {isAdmin && (
                          <button className="btn btn-ghost btn-xs" style={{ color: 'var(--danger)' }} onClick={() => deactivate(emp.id)}>
                            Deactivate
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {list && list.totalPages > 1 && (
          <div className="pagination" style={{ padding: '12px 16px' }}>
            <button className="page-btn" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>‹</button>
            <span className="page-info">Page {page + 1} of {list.totalPages}</span>
            <button className="page-btn" disabled={page >= list.totalPages - 1} onClick={() => setPage((p) => p + 1)}>›</button>
          </div>
        )}
      </div>

      {/* ─── Create / Edit Modal ─── */}
      {modal && (
        <div className="modal-overlay" onClick={closeModal}>
          <div className="modal modal-lg" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <span className="modal-title">{modal === 'create' ? 'Add Employee' : `Edit — ${modal.fullName}`}</span>
              <button className="close-btn" onClick={closeModal}>×</button>
            </div>
            <form onSubmit={save}>
              <div className="modal-body">
                <div className="form-row form-row-2">
                  <div className="form-group">
                    <label className="form-label">First Name *</label>
                    <input name="firstName" required className="form-control" value={form.firstName} onChange={handle} />
                  </div>
                  <div className="form-group">
                    <label className="form-label">Last Name *</label>
                    <input name="lastName" required className="form-control" value={form.lastName} onChange={handle} />
                  </div>
                </div>
                <div className="form-row form-row-2">
                  <div className="form-group">
                    <label className="form-label">Work Email *</label>
                    <input name="email" type="email" required className="form-control" value={form.email} onChange={handle} disabled={modal !== 'create'} />
                  </div>
                  <div className="form-group">
                    <label className="form-label">Phone</label>
                    <input name="phone" className="form-control" value={form.phone} onChange={handle} />
                  </div>
                </div>
                <div className="form-row form-row-2">
                  <div className="form-group">
                    <label className="form-label">Designation</label>
                    <input name="designation" className="form-control" placeholder="e.g. Senior Engineer" value={form.designation} onChange={handle} />
                  </div>
                  <div className="form-group">
                    <label className="form-label">Role</label>
                    <select name="role" className="form-control" value={form.role} onChange={handle}>
                      {ROLES.map((r) => <option key={r} value={r}>{r}</option>)}
                    </select>
                  </div>
                </div>
                <div className="form-row form-row-2">
                  <div className="form-group">
                    <label className="form-label">Department</label>
                    <select name="departmentId" className="form-control" value={form.departmentId} onChange={handle}>
                      <option value="">None</option>
                      {departments.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
                    </select>
                  </div>
                  <div className="form-group">
                    <label className="form-label">Join Date</label>
                    <input name="joinDate" type="date" className="form-control" value={form.joinDate} onChange={handle} />
                  </div>
                </div>
                <div className="form-row form-row-2">
                  <div className="form-group">
                    <label className="form-label">Monthly Salary (₹)</label>
                    <input name="salary" type="number" min="0" className="form-control" placeholder="e.g. 75000" value={form.salary} onChange={handle} />
                  </div>
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={closeModal}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving…' : modal === 'create' ? 'Create Employee' : 'Save Changes'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
