import { useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';

const DEMO_USERS = [
  { name: 'Aarav Mehta', email: 'aarav@gameon.dev' },
  { name: 'Priya Nair', email: 'priya@gameon.dev' },
  { name: 'Rohan Das', email: 'rohan@gameon.dev' },
  { name: 'Meera Iyer', email: 'meera@gameon.dev' },
];
const DEMO_PASSWORD = 'password123';

export default function Login() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  if (user) return <Navigate to="/" replace />;

  async function submit(e) {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      await login(email, password);
      navigate(location.state?.from || '/', { replace: true });
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  }

  return (
    <div className="login-wrap">
      <form className="card login-card" onSubmit={submit}>
        <h1 className="brand brand-lg">
          Game<span>On</span>
        </h1>
        <p className="muted">Find a game, book a slot, play.</p>

        <label className="field">
          <span>Email</span>
          <input
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="you@gameon.dev"
            autoComplete="username"
            required
            autoFocus
          />
        </label>
        <label className="field">
          <span>Password</span>
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
            required
          />
        </label>

        {error && <div className="alert alert-error">{error}</div>}

        <button className="btn btn-primary btn-block" disabled={busy}>
          {busy ? 'Signing in…' : 'Sign in'}
        </button>

        <div className="demo">
          <div className="demo-title">Demo accounts (password: {DEMO_PASSWORD})</div>
          <div className="demo-list">
            {DEMO_USERS.map((u) => (
              <button
                type="button"
                key={u.email}
                className="chip"
                onClick={() => {
                  setEmail(u.email);
                  setPassword(DEMO_PASSWORD);
                  setError('');
                }}
              >
                {u.name}
              </button>
            ))}
          </div>
        </div>
      </form>
    </div>
  );
}
