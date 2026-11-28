import { useEffect, useState } from 'react';
import { Tractor, CloudSun, Droplets, Sprout, RefreshCw, ShieldCheck, Activity } from 'lucide-react';
import { request } from '../services/api';

export default function OverviewPage({ username, role, admin, onNavigate }) {
  const [farms, setFarms] = useState([]);
  const [sensors, setSensors] = useState([]);
  const [crops, setCrops] = useState([]);
  const [selectedFarmId, setSelectedFarmId] = useState('');
  const [dashboard, setDashboard] = useState(null);
  const [adminStatus, setAdminStatus] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  async function loadSummary() {
    setLoading(true);
    setError('');
    try {
      const [farmsData, sensorsData, cropsData] = await Promise.all([
        request('/api/farms').catch(() => []),
        request('/api/sensors').catch(() => []),
        request('/api/crops').catch(() => []),
      ]);
      const farmList = Array.isArray(farmsData) ? farmsData : [];
      setFarms(farmList);
      setSensors(Array.isArray(sensorsData) ? sensorsData : []);
      setCrops(Array.isArray(cropsData) ? cropsData : []);
      if (farmList.length > 0 && !selectedFarmId) {
        setSelectedFarmId(String(farmList[0].id));
      }
      if (admin) {
        try {
          const msg = await request('/api/admin/test');
          setAdminStatus(typeof msg === 'string' ? msg : JSON.stringify(msg));
        } catch (err) {
          setAdminStatus(err.message);
        }
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  async function loadDashboard(farmId) {
    if (!farmId) {
      setDashboard(null);
      return;
    }
    try {
      const data = await request(`/api/analytics/farm/${farmId}/dashboard`);
      setDashboard(data);
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => {
    loadSummary();
  }, [admin]);

  useEffect(() => {
    loadDashboard(selectedFarmId);
  }, [selectedFarmId]);

  return (
    <>
      <section className="welcome">
        <div>
          <p className="eyebrow">GOOD DAY, {username.toUpperCase()}</p>
          <h2>Grow smarter with better insights.</h2>
          <p>Monitor farm conditions, irrigation intelligence, weather, and groundwater across all microservices.</p>
          {admin && adminStatus && (
            <p className="admin-badge-note">
              <ShieldCheck size={14} /> {adminStatus}
            </p>
          )}
        </div>
        <div className="welcome-icon"><Sprout size={54} /></div>
      </section>

      {error && <div className="notice">{error}</div>}

      <section className="metric-grid">
        <article className="metric clickable" onClick={() => onNavigate('farms')}>
          <span className="metric-icon green"><Tractor /></span>
          <span className="muted">Farm management</span>
          <strong>{farms.length} {farms.length === 1 ? 'registered farm' : 'registered farms'}</strong>
          <small>Farm service · Port 8081 · Open Farms</small>
        </article>
        <article className="metric clickable" onClick={() => onNavigate('monitoring')}>
          <span className="metric-icon blue"><CloudSun /></span>
          <span className="muted">Sensors &amp; crops</span>
          <strong>{sensors.length} sensors · {crops.length} crops</strong>
          <small>Sensor (8082) · Crop (8084) · Open Monitoring</small>
        </article>
        <article className="metric clickable" onClick={() => onNavigate('groundwater')}>
          <span className="metric-icon aqua"><Droplets /></span>
          <span className="muted">Groundwater data</span>
          <strong>Government monitoring</strong>
          <small>National Water Data Portal · Port 8088</small>
        </article>
      </section>

      <section className="panel">
        <div className="panel-heading">
          <div>
            <span className="eyebrow">ANALYTICS AGGREGATOR · PORT 8086</span>
            <h2>Farm analytics dashboard</h2>
            <p className="muted">Aggregated view from Sensor, Weather, Crop, and Irrigation services.</p>
          </div>
          <div className="inline-actions">
            <select value={selectedFarmId} onChange={e => setSelectedFarmId(e.target.value)} aria-label="Select farm">
              <option value="">Select a farm…</option>
              {farms.map(f => (
                <option key={f.id} value={f.id}>#{f.id} · {f.farmName} ({f.location || 'No location'})</option>
              ))}
            </select>
            <button className="primary" type="button" onClick={() => { loadSummary(); loadDashboard(selectedFarmId); }} disabled={loading}>
              <RefreshCw size={15} /> {loading ? 'Refreshing…' : 'Refresh'}
            </button>
          </div>
        </div>

        {!farms.length ? (
          <div className="empty-box">
            <Activity size={20} />
            <span>No farms registered yet. Go to <b>Farms</b> to create your first farm and start monitoring.</span>
          </div>
        ) : dashboard ? (
          <div className="analytics-grid">
            <div className="subcard">
              <h4>Sensor readings</h4>
              {Array.isArray(dashboard.sensorReadings) ? (
                <p><b>{dashboard.sensorReadings.length}</b> latest readings</p>
              ) : (
                <p className="muted">{dashboard.sensorReadings?.message || 'Unavailable'}</p>
              )}
            </div>
            <div className="subcard">
              <h4>Weather</h4>
              {dashboard.weather && dashboard.weather.available !== false ? (
                <p>{dashboard.weather.weatherCondition || 'Recorded'} · {dashboard.weather.temperature ?? '—'}°C · Rain {dashboard.weather.rainfall ?? '—'} mm</p>
              ) : (
                <p className="muted">{dashboard.weather?.message || 'No weather data yet'}</p>
              )}
            </div>
            <div className="subcard">
              <h4>Crops</h4>
              {Array.isArray(dashboard.crops) ? (
                <p><b>{dashboard.crops.length}</b> crops configured</p>
              ) : (
                <p className="muted">{dashboard.crops?.message || 'Unavailable'}</p>
              )}
            </div>
            <div className="subcard">
              <h4>Irrigation</h4>
              {dashboard.irrigation && dashboard.irrigation.available !== false ? (
                <p><b>{dashboard.irrigation.irrigationStatus}</b> ({dashboard.irrigation.recommendedAmount ?? 0} L)</p>
              ) : (
                <p className="muted">{dashboard.irrigation?.message || 'No recommendation yet'}</p>
              )}
            </div>
          </div>
        ) : (
          <p className="muted">Select a farm above to load its analytics dashboard.</p>
        )}
      </section>
    </>
  );
}
