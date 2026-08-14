import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const Register = () => {
  const [formData, setFormData] = useState({
    name: '',
    email: '',
    password: '',
    roles: 'ROLE_USER',
  });
  const [loading, setLoading] = useState(false);
  const { register } = useAuth();
  const navigate = useNavigate();

  const handleChange = (e) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    const success = await register(formData);
    setLoading(false);
    if (success) navigate('/login');
  };

  return (
    <div
      className="flex min-h-screen items-center justify-center p-4"
      style={{ background: 'radial-gradient(circle at 80% 20%, var(--color-primary-soft), transparent 45%), var(--color-bg)' }}
    >
      <div className="w-full max-w-md rounded-2xl p-8" style={{ background: 'var(--color-surface)', border: '1px solid var(--color-border)', boxShadow: 'var(--shadow-lg)' }}>
        <div className="mb-8 text-center">
          <div className="mb-3 text-4xl">🏛️</div>
          <h1 className="text-2xl font-bold">Create your account</h1>
          <p className="mt-1 text-sm" style={{ color: 'var(--color-ink-muted)' }}>Join Smart Campus</p>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="label">Full name</label>
            <input
              type="text"
              name="name"
              value={formData.name}
              onChange={handleChange}
              className="input-field"
              placeholder="John Doe"
              required
            />
          </div>

          <div>
            <label className="label">Email</label>
            <input
              type="email"
              name="email"
              value={formData.email}
              onChange={handleChange}
              className="input-field"
              placeholder="you@example.com"
              required
            />
          </div>

          <div>
            <label className="label">Password</label>
            <input
              type="password"
              name="password"
              value={formData.password}
              onChange={handleChange}
              className="input-field"
              placeholder="••••••••"
              required
            />
          </div>

          <div>
            <label className="label">Role</label>
            <select name="roles" value={formData.roles} onChange={handleChange} className="input-field">
              <option value="ROLE_USER">User — book resources</option>
              <option value="ROLE_TECHNICIAN">Technician — manage tickets</option>
            </select>
            <p className="mt-1.5 text-xs" style={{ color: 'var(--color-ink-faint)' }}>
              Admin accounts can only be created by a system administrator.
            </p>
          </div>

          <button type="submit" disabled={loading} className="btn btn-primary w-full py-3 text-base">
            {loading ? 'Creating account…' : 'Sign up'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm" style={{ color: 'var(--color-ink-muted)' }}>
          Already have an account?{' '}
          <Link to="/login" className="font-semibold" style={{ color: 'var(--color-primary)' }}>
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
};

export default Register;