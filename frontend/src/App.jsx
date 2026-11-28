import { useMemo, useState } from 'react';
import { Sprout, ShieldCheck, Droplets, LogOut, LayoutDashboard, Tractor, Activity, LockKeyhole, UserRound } from 'lucide-react';
import { request, setSession, clearSession, decodePayload } from './services/api';
import OverviewPage from './pages/OverviewPage';
import FarmsPage from './pages/FarmsPage';
import MonitoringPage from './pages/MonitoringPage';
import GroundwaterPage from './pages/GroundwaterPage';

function Auth({ onLogin }) {
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ username: '', password: '', email: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const change = e => setForm({ ...form, [e.target.name]: e.target.value });

  async function submit(e) {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      if (mode === 'register') {
        await request('/api/auth/register', { method: 'POST', body: JSON.stringify(form) });
        setMode('login');
        setError('Account created. Please sign in.');
      } else {
        const result = await request('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify({ username: form.username, password: form.password }),
        });
        const claims = decodePayload(result.token);
        const role = String(claims.role || '').toUpperCase();
        if (!['ADMIN', 'FARMER'].includes(role)) {
          throw new Error('The account has no supported role. Contact the administrator.');
        }
        setSession(result.token, role, claims.sub || form.username);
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
        <h1>{mode === 'login' ? 'Welcome back' : 'Create farmer account'}</h1>
        <p className="muted">Connect farm operations, weather and groundwater insights.</p>
        <div className="tabs">
          <button type="button" className={mode === 'login' ? 'active' : ''} onClick={() => { setMode('login'); setError(''); }}>Sign in</button>
          <button type="button" className={mode === 'register' ? 'active' : ''} onClick={() => { setMode('register'); setError(''); }}>Register</button>
        </div>
        <form onSubmit={submit}>
          {mode === 'register' && (
            <label>Email<input name="email" type="email" required value={form.email} onChange={change} placeholder="you@example.com" /></label>
          )}
          <label>Username<input name="username" required minLength="3" value={form.username} onChange={change} placeholder="Enter username" /></label>
          <label>Password<input name="password" type="password" required minLength="8" value={form.password} onChange={change} placeholder="At least 8 characters" /></label>
          {error && <div className="notice">{error}</div>}
          <button className="primary full" disabled={busy}>
            {busy ? 'Please wait…' : mode === 'login' ? 'Sign in securely' : 'Create farmer account'}
          </button>
        </form>
        <div className="secure-note"><LockKeyhole size={14} /> JWT secured access · Admin and Farmer roles</div>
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
