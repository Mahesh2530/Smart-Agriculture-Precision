import { useEffect, useState } from 'react';
import { Plus, Trash2, RefreshCw, Pencil } from 'lucide-react';
import { request } from '../services/api';

const EMPTY_FORM = {
  farmerId: '1',
  farmName: '',
  location: '',
  area: '',
  cropType: '',
  plantingDate: '',
  status: 'ACTIVE',
};

export default function FarmsPage() {
  const [farms, setFarms] = useState([]);
  const [form, setForm] = useState(EMPTY_FORM);
  const [editingId, setEditingId] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  async function loadFarms() {
    setLoading(true);
    setError('');
    try {
      const data = await request('/api/farms');
      setFarms(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadFarms();
  }, []);

  function startEdit(farm) {
    setEditingId(farm.id);
    setForm({
      farmerId: String(farm.farmerId ?? '1'),
      farmName: farm.farmName ?? '',
      location: farm.location ?? '',
      area: farm.area != null ? String(farm.area) : '',
      cropType: farm.cropType ?? '',
      plantingDate: farm.plantingDate ?? '',
      status: farm.status ?? 'ACTIVE',
    });
    setMessage('');
    setError('');
  }

  function resetForm() {
    setEditingId(null);
    setForm(EMPTY_FORM);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setMessage('');
    const payload = {
      farmerId: Number(form.farmerId),
      farmName: form.farmName.trim(),
      location: form.location.trim() || null,
      area: form.area !== '' ? Number(form.area) : null,
      cropType: form.cropType.trim() || null,
      plantingDate: form.plantingDate || null,
      status: form.status || 'ACTIVE',
    };
    try {
      if (editingId != null) {
        await request(`/api/farms/${editingId}`, { method: 'PUT', body: JSON.stringify(payload) });
        setMessage(`Updated farm #${editingId}.`);
      } else {
        const created = await request('/api/farms', { method: 'POST', body: JSON.stringify(payload) });
        setMessage(`Created farm "${created.farmName}" (#${created.id}).`);
      }
      resetForm();
      await loadFarms();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleDelete(id) {
    setError('');
    setMessage('');
    try {
      await request(`/api/farms/${id}`, { method: 'DELETE' });
      setMessage(`Deleted farm #${id}.`);
      if (editingId === id) resetForm();
      await loadFarms();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <>
      <section className="panel">
        <div className="panel-heading">
          <div>
            <span className="eyebrow">FARM SERVICE · PORT 8081</span>
            <h2>{editingId != null ? `Edit farm #${editingId}` : 'Register a farm'}</h2>
            <p className="muted">Create, update, or remove farms tracked by the platform.</p>
          </div>
          <button className="secondary" type="button" onClick={loadFarms} disabled={loading}>
            <RefreshCw size={15} /> {loading ? 'Loading…' : 'Reload'}
          </button>
        </div>

        <form className="form-grid" onSubmit={handleSubmit}>
          <label>
            Farmer ID
            <input type="number" min="1" required value={form.farmerId} onChange={e => setForm({ ...form, farmerId: e.target.value })} />
          </label>
          <label>
            Farm Name
            <input required maxLength={120} placeholder="Green Valley Plot" value={form.farmName} onChange={e => setForm({ ...form, farmName: e.target.value })} />
          </label>
          <label>
            Location
            <input placeholder="Anantapur" value={form.location} onChange={e => setForm({ ...form, location: e.target.value })} />
          </label>
          <label>
            Area (acres)
            <input type="number" step="0.1" min="0" placeholder="12.5" value={form.area} onChange={e => setForm({ ...form, area: e.target.value })} />
          </label>
          <label>
            Crop Type
            <input placeholder="Rice / Cotton" value={form.cropType} onChange={e => setForm({ ...form, cropType: e.target.value })} />
          </label>
          <label>
            Planting Date
            <input type="date" value={form.plantingDate} onChange={e => setForm({ ...form, plantingDate: e.target.value })} />
          </label>
          <div className="form-actions">
            <button className="primary" type="submit">
              <Plus size={16} /> {editingId != null ? 'Save changes' : 'Add farm'}
            </button>
            {editingId != null && (
              <button className="secondary" type="button" onClick={resetForm}>Cancel</button>
            )}
          </div>
        </form>

        {message && <div className="notice success">{message}</div>}
        {error && <div className="notice">{error}</div>}
      </section>

      <section className="panel" style={{ marginTop: 18 }}>
        <div className="results-head">
          <b>Registered farms</b>
          <span>{farms.length} total</span>
        </div>
        {farms.length ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Farmer ID</th>
                  <th>Name</th>
                  <th>Location</th>
                  <th>Area</th>
                  <th>Crop Type</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {farms.map(f => (
                  <tr key={f.id}>
                    <td>{f.id}</td>
                    <td>{f.farmerId}</td>
                    <td>{f.farmName}</td>
                    <td>{f.location || '—'}</td>
                    <td>{f.area ?? '—'}</td>
                    <td>{f.cropType || '—'}</td>
                    <td>{f.status || 'ACTIVE'}</td>
                    <td className="action-cell">
                      <button type="button" className="icon-btn" title="Edit" onClick={() => startEdit(f)}><Pencil size={14} /></button>
                      <button type="button" className="icon-btn danger" title="Delete" onClick={() => handleDelete(f.id)}><Trash2 size={14} /></button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <p className="muted">No farms found yet.</p>
        )}
      </section>
    </>
  );
}
