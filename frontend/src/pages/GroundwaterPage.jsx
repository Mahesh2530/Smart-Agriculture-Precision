import { useState } from 'react';
import { RefreshCw } from 'lucide-react';
import { request } from '../services/api';

export default function GroundwaterPage() {
  const [groundwater, setGroundwater] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [state, setState] = useState('Andhra Pradesh');
  const [district, setDistrict] = useState('');

  async function loadGroundwater(e) {
    e?.preventDefault();
    setLoading(true);
    setError('');
    try {
      const q = new URLSearchParams({ state, limit: '100' });
      if (district.trim()) q.set('district', district.trim());
      const data = await request(`/api/groundwater/readings?${q}`);
      setGroundwater(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  const records = groundwater?.result?.records || [];

  return (
    <section className="panel">
      <div className="panel-heading">
        <div>
          <span className="eyebrow">WATER RESOURCE INTELLIGENCE</span>
          <h2>Groundwater explorer</h2>
          <p className="muted">Search official monitoring records by state and district.</p>
        </div>
        <span className="source-tag">NWIC DATA SOURCE</span>
      </div>
      <form className="filters" onSubmit={loadGroundwater}>
        <label>
          State
          <input value={state} onChange={e => setState(e.target.value)} placeholder="Andhra Pradesh" />
        </label>
        <label>
          District
          <input value={district} onChange={e => setDistrict(e.target.value)} placeholder="Optional district" />
        </label>
        <button className="primary" disabled={loading}>
          <RefreshCw size={16} />{loading ? 'Loading…' : 'Fetch readings'}
        </button>
      </form>
      {error && <div className="notice">{error}</div>}
      {groundwater && (
        <div className="results">
          <div className="results-head">
            <b>Government API response</b>
            <span>{records.length} records in this response</span>
          </div>
          {records.length ? (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>{Object.keys(records[0]).slice(0, 6).map(k => <th key={k}>{k}</th>)}</tr>
                </thead>
                <tbody>
                  {records.slice(0, 20).map((row, i) => (
                    <tr key={i}>{Object.keys(records[0]).slice(0, 6).map(k => <td key={k}>{String(row[k] ?? '—')}</td>)}</tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <pre className="json-view">{JSON.stringify(groundwater.result || groundwater, null, 2)}</pre>
          )}
        </div>
      )}
      <p className="disclaimer">
        Groundwater readings are shown as published by the source. Crop suitability needs additional soil, rainfall and crop-water information; do not treat groundwater depth alone as a crop recommendation.
      </p>
    </section>
  );
}
