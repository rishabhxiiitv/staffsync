import { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import { loginUser, clearError } from '../../store/slices/authSlice';
import './Login.css';

export default function Login() {
  const dispatch  = useDispatch();
  const navigate  = useNavigate();
  const { loading, error, token } = useSelector((s) => s.auth);
  const [form, setForm] = useState({ email: '', password: '' });

  useEffect(() => {
    if (token) navigate('/', { replace: true });
    return () => dispatch(clearError());
  }, [token, navigate, dispatch]);

  const handle = (e) => setForm((p) => ({ ...p, [e.target.name]: e.target.value }));

  const submit = (e) => {
    e.preventDefault();
    dispatch(loginUser(form));
  };

  return (
    <div className="login-page">
      <div className="login-card">
        <div className="login-brand">
          <div className="login-logo">SS</div>
          <h1>StaffSync</h1>
          <p>HR Management System</p>
        </div>

        <form onSubmit={submit} className="login-form">
          <h2>Welcome back</h2>
          <p className="login-sub">Sign in with your work credentials</p>

          {error && <div className="alert alert-error">{error}</div>}

          <div className="form-group">
            <label className="form-label">Work Email</label>
            <input
              name="email" type="email" required
              className="form-control"
              placeholder="you@company.com"
              value={form.email}
              onChange={handle}
            />
          </div>

          <div className="form-group">
            <label className="form-label">Password</label>
            <input
              name="password" type="password" required
              className="form-control"
              placeholder="••••••••"
              value={form.password}
              onChange={handle}
            />
          </div>

          <button type="submit" className="btn btn-primary login-btn" disabled={loading}>
            {loading ? <><span className="spinner" /> Signing in…</> : 'Sign In'}
          </button>
        </form>
      </div>
    </div>
  );
}
