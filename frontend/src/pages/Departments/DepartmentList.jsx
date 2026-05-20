import { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchDepartments, createDepartment, updateDepartment, deactivateDepartment } from '../../store/slices/departmentSlice';

const emptyForm = { name: '', code: '', description: '' };

export default function DepartmentList() {
  const dispatch = useDispatch();
  const { list, loading, error } = useSelector((s) => s.departments);

  const [modal,  setModal]  = useState(null);
  const [form,   setForm]   = useState(emptyForm);
  const [saving, setSaving] = useState(false);

  useEffect(() => { dispatch(fetchDepartments()); }, [dispatch]);

  const openCreate = () => { setForm(emptyForm); setModal('create'); };
  const openEdit   = (d)  => { setForm({ name: d.name, code: d.code, description: d.description ?? '' }); setModal(d); };
  const closeModal = ()   => setModal(null);
  const handle     = (e)  => setForm((p) => ({ ...p, [e.target.name]: e.target.value }));

  const save = async (e) => {
    e.preventDefault();
    setSaving(true);
    if (modal === 'create') await dispatch(createDepartment(form));
    else                    await dispatch(updateDepartment({ id: modal.id, data: form }));
    setSaving(false);
    closeModal();
  };

  const remove = (id) => {
    if (!window.confirm('Deactivate this department?')) return;
    dispatch(deactivateDepartment(id));
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <div className="page-title">Departments</div>
          <div className="page-subtitle">{list.length} active departments</div>
        </div>
        <button className="btn btn-primary" onClick={openCreate}>+ New Department</button>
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
                  <th>Department</th>
                  <th>Code</th>
                  <th>Description</th>
                  <th>Employees</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {list.length === 0 && (
                  <tr><td colSpan={5} style={{ textAlign: 'center', color: 'var(--gray-400)', padding: 40 }}>No departments yet</td></tr>
                )}
                {list.map((d) => (
                  <tr key={d.id}>
                    <td className="fw-600">{d.name}</td>
                    <td><span className="badge badge-gray">{d.code}</span></td>
                    <td className="text-sm text-muted">{d.description ?? '—'}</td>
                    <td>{d.employeeCount ?? 0}</td>
                    <td>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <button className="btn btn-ghost btn-xs" onClick={() => openEdit(d)}>Edit</button>
                        <button className="btn btn-ghost btn-xs" style={{ color: 'var(--danger)' }} onClick={() => remove(d.id)}>Delete</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {modal && (
        <div className="modal-overlay" onClick={closeModal}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <span className="modal-title">{modal === 'create' ? 'New Department' : `Edit — ${modal.name}`}</span>
              <button className="close-btn" onClick={closeModal}>×</button>
            </div>
            <form onSubmit={save}>
              <div className="modal-body">
                <div className="form-group">
                  <label className="form-label">Department Name *</label>
                  <input name="name" required className="form-control" placeholder="e.g. Engineering" value={form.name} onChange={handle} />
                </div>
                <div className="form-group">
                  <label className="form-label">Code *</label>
                  <input name="code" required className="form-control" placeholder="e.g. ENG" value={form.code} onChange={handle} />
                </div>
                <div className="form-group">
                  <label className="form-label">Description</label>
                  <textarea name="description" rows={3} className="form-control" placeholder="Optional description" value={form.description} onChange={handle} />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={closeModal}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving…' : modal === 'create' ? 'Create' : 'Save'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
