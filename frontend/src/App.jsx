import { useMemo, useState } from 'react';
import { Sprout, ShieldCheck, Droplets, LogOut, LayoutDashboard, Tractor, Activity, LockKeyhole, UserRound } from 'lucide-react';
import { request, setSession, clearSession, decodePayload } from './services/api';
import OverviewPage from './pages/OverviewPage';
import FarmsPage from './pages/FarmsPage';
import MonitoringPage from './pages/MonitoringPage';
import GroundwaterPage from './pages/GroundwaterPage';

function Auth({ onLogin }) {
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({
    username: '',
    password: '',
    email: '',
    otp: '',
    newPassword: '',
  });
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);
  const change = e => setForm(previous => ({ ...previous, [e.target.name]: e.target.value }));

  function changeMode(nextMode) {
    setMode(nextMode);
    setError('');
    setMessage('');
  }

  async function submit(e) {
    e.preventDefault();
    setError('');
    setMessage('');
    setBusy(true);
    try {
      if (mode === 'register') {
        await request('/api/auth/register', {
          method: 'POST',
          body: JSON.stringify({
            username: form.username.trim(),
            email: form.email.trim(),
            password: form.password,
          }),
        });
        changeMode('login');
        setMessage('Account created. Please sign in.');
      } else if (mode === 'forgot') {
        await request('/api/auth/forgot-password', {
          method: 'POST',
          body: JSON.stringify({ email: form.email.trim() }),
        });
        changeMode('reset');
        setMessage('If this email is registered, a reset code has been sent.');
      } else if (mode === 'reset') {
        await request('/api/auth/reset-password', {
          method: 'POST',
          body: JSON.stringify({
            email: form.email.trim(),
            otp: form.otp.trim(),
            newPassword: form.newPassword,
          }),
        });
        changeMode('login');
        setMessage('Password updated. Sign in with your new password.');
      } else {
        const identifier = form.username.trim();
        const credentials = identifier.includes('@')
          ? { email: identifier, password: form.password }
          : { username: identifier, password: form.password };
        const result = await request('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify(credentials),
        });
        const claims = decodePayload(result.token);
        const role = String(claims.role || '').toUpperCase();
        if (!['ADMIN', 'FARMER'].includes(role)) {
          throw new Error('The account has no supported role. Contact the administrator.');
        }
        setSession(result.token, role, claims.sub || identifier);
        onLogin();
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-shell">
      <section className="auth-card">
        <div className="brand-mark"><Sprout size={27} /></div>
        <p className="eyebrow">SMART AGRICULTURE PLATFORM</p>
        <h1>
          {mode === 'login' && 'Welcome back'}
          {mode === 'register' && 'Create farmer account'}
          {mode === 'forgot' && 'Reset your password'}
          {mode === 'reset' && 'Enter your reset code'}
        </h1>
        <p className="muted">
          {mode === 'login' || mode === 'register'
            ? 'Connect farm operations, weather and groundwater insights.'
            : 'We will email a one-time code to verify your account.'}
        </p>
        {(mode === 'login' || mode === 'register') ? (
          <div className="tabs">
            <button type="button" className={mode === 'login' ? 'active' : ''} onClick={() => changeMode('login')}>Sign in</button>
            <button type="button" className={mode === 'register' ? 'active' : ''} onClick={() => changeMode('register')}>Register</button>
          </div>
        ) : (
          <div className="auth-flow-spacer" />
        )}
        <form onSubmit={submit}>
          {(mode === 'register' || mode === 'forgot' || mode === 'reset') && (
            <label>
              Email
              <input name="email" type="email" required value={form.email} onChange={change} placeholder="you@example.com" autoComplete="email" />
            </label>
          )}
          {(mode === 'login' || mode === 'register') && (
            <label>
              {mode === 'login' ? 'Username or email' : 'Username'}
              <input
                name="username"
                required
                minLength={mode === 'register' ? '3' : undefined}
                value={form.username}
                onChange={change}
                placeholder={mode === 'login' ? 'Enter username or email' : 'Choose a username'}
                autoComplete="username"
              />
            </label>
          )}
          {mode === 'login' && (
            <label>
              Password
              <input name="password" type="password" required value={form.password} onChange={change} placeholder="Your password" autoComplete="current-password" />
            </label>
          )}
          {mode === 'register' && (
            <label>
              Password
              <input name="password" type="password" required minLength="8" value={form.password} onChange={change} placeholder="At least 8 characters" autoComplete="new-password" />
            </label>
          )}
          {mode === 'reset' && (
            <>
              <label>
                Six-digit code
                <input name="otp" inputMode="numeric" pattern="[0-9]{6}" maxLength="6" required value={form.otp} onChange={change} placeholder="000000" autoComplete="one-time-code" />
              </label>
              <label>
                New password
                <input name="newPassword" type="password" required minLength="8" maxLength="72" value={form.newPassword} onChange={change} placeholder="At least 8 characters" autoComplete="new-password" />
              </label>
            </>
          )}
          {message && <div className="notice success" role="status">{message}</div>}
          {error && <div className="notice" role="alert">{error}</div>}
          <button className="primary full" disabled={busy}>
            {busy
              ? 'Please wait…'
              : mode === 'login'
                ? 'Sign in securely'
                : mode === 'register'
                  ? 'Create farmer account'
                  : mode === 'forgot'
                    ? 'Send reset code'
                    : 'Update password'}
          </button>
        </form>
        {mode === 'login' && (
          <button className="auth-link" type="button" onClick={() => changeMode('forgot')}>Forgot password?</button>
        )}
        {mode === 'forgot' && (
          <button className="auth-link" type="button" onClick={() => changeMode('login')}>Back to sign in</button>
        )}
        {mode === 'reset' && (
          <button className="auth-link" type="button" onClick={() => changeMode('forgot')}>Request another code</button>
        )}
        {(mode === 'login' || mode === 'register') && (
          <div className="secure-note"><LockKeyhole size={14} /> JWT secured access · Admin and Farmer roles</div>
        )}
      </section>
    </main>
  );
}

const TABS = [
  { id: 'overview', label: 'Overview', icon: LayoutDashboard },
  { id: 'farms', label: 'Farms', icon: Tractor },
  { id: 'monitoring', label: 'Monitoring', icon: Activity },
  { id: 'groundwater', label: 'Groundwater', icon: Droplets },
];

function App() {
  const [logged, setLogged] = useState(Boolean(sessionStorage.getItem('agri_token')));
  const [activeTab, setActiveTab] = useState('overview');
  const role = sessionStorage.getItem('agri_role') || '';
  const username = sessionStorage.getItem('agri_username') || 'User';
  const admin = role === 'ADMIN';

  const title = useMemo(() => {
    if (activeTab === 'farms') return 'Farm management';
    if (activeTab === 'monitoring') return 'Field monitoring & irrigation';
    if (activeTab === 'groundwater') return 'Groundwater explorer';
    return admin ? 'Administration overview' : 'Farmer overview';
  }, [activeTab, admin]);

  if (!logged) return <Auth onLogin={() => setLogged(true)} />;

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="side-brand">
          <span className="brand-mark small"><Sprout size={21} /></span>
          <span>AgriSmart<small>FARM INTELLIGENCE</small></span>
        </div>
        <div className="nav-label">WORKSPACE</div>
        {TABS.map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            type="button"
            className={`nav-item ${activeTab === id ? 'selected' : ''}`}
            onClick={() => setActiveTab(id)}
          >
            <Icon size={17} /> {label}
          </button>
        ))}
        <div className="sidebar-bottom">
          <div className="profile">
            <div className="avatar"><UserRound size={18} /></div>
            <div><b>{username}</b><small>{role}</small></div>
          </div>
          <button className="logout" type="button" onClick={() => { clearSession(); setLogged(false); }}>
            <LogOut size={16} /> Sign out
          </button>
        </div>
      </aside>
      <main className="main">
        <header className="topbar">
          <div>
            <span className="eyebrow">SMART AGRICULTURE / WORKSPACE</span>
            <h1>{title}</h1>
          </div>
          <span className={`role-pill ${admin ? 'admin' : ''}`}><ShieldCheck size={15} />{role}</span>
        </header>

        {activeTab === 'overview' && <OverviewPage username={username} role={role} admin={admin} onNavigate={setActiveTab} />}
        {activeTab === 'farms' && <FarmsPage />}
        {activeTab === 'monitoring' && <MonitoringPage />}
        {activeTab === 'groundwater' && <GroundwaterPage />}

        <footer>AgriSmart · Smart Agriculture Monitoring System <span>Role-based access enabled</span></footer>
      </main>
    </div>
  );
}

export default App;
