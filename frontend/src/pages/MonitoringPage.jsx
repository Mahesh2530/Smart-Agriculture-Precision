import { useEffect, useState } from 'react';
import { RefreshCw, Droplets, Plus, CloudSun, Activity, Leaf } from 'lucide-react';
import { request } from '../services/api';

export default function MonitoringPage() {
  const [farms, setFarms] = useState([]);
  const [farmId, setFarmId] = useState('');
  const [sensors, setSensors] = useState([]);
  const [readings, setReadings] = useState([]);
  const [crops, setCrops] = useState([]);
  const [weather, setWeather] = useState([]);
  const [irrigation, setIrrigation] = useState([]);
  const [telemetry, setTelemetry] = useState([]);

  const [sensorForm, setSensorForm] = useState({ sensorType: 'SOIL_MOISTURE', sensorName: '', location: '' });
  const [readingForm, setReadingForm] = useState({ sensorId: '', value: '28', unit: '%' });
  const [cropForm, setCropForm] = useState({ cropName: '', cropType: '', growthStage: 'Vegetative', requiredSoilMoisture: '45', optimalTemperature: '26' });
  const [weatherForm, setWeatherForm] = useState({ temperature: '29', humidity: '62', rainfall: '1.5', windSpeed: '8', weatherCondition: 'Partly Cloudy' });
  const [telemetryForm, setTelemetryForm] = useState({ fieldId: '', sensorId: 'T-01', soilMoisture: '32', temperature: '28', humidity: '60', waterLevel: '14' });

  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);

  async function loadFarms() {
    try {
      const data = await request('/api/farms');
      const list = Array.isArray(data) ? data : [];
      setFarms(list);
      if (list.length > 0 && !farmId) {
        setFarmId(String(list[0].id));
      }
    } catch (err) {
      setError(err.message);
    }
  }

  async function loadFarmMonitoring(targetFarmId, targetFieldId) {
    setError('');
    setBusy(true);
    try {
      const allSensors = await request('/api/sensors');
      const sensorList = Array.isArray(allSensors) ? allSensors : [];
      setSensors(sensorList);
      if (targetFarmId) {
        const farmSensors = sensorList.filter(s => String(s.farmId) === String(targetFarmId));
        if (!farmSensors.some(sensor => String(sensor.id) === readingForm.sensorId)) {
          setReadingForm(prev => ({ ...prev, sensorId: farmSensors.length ? String(farmSensors[0].id) : '' }));
        }
        const [rData, cData, wData, iData] = await Promise.all([
          request(`/api/sensors/farm/${targetFarmId}/latest`),
          request(`/api/crops/farm/${targetFarmId}`),
          request(`/api/weather/farm/${targetFarmId}`),
          request(`/api/irrigation/farm/${targetFarmId}`),
        ]);
        setReadings(Array.isArray(rData) ? rData : []);
        setCrops(Array.isArray(cData) ? cData : []);
        setWeather(Array.isArray(wData) ? wData : []);
        setIrrigation(Array.isArray(iData) ? iData : []);
      } else {
        setReadings([]);
        setCrops([]);
        setWeather([]);
        setIrrigation([]);
      }
      if (targetFieldId) {
        const tData = await request(`/api/telemetry/field/${targetFieldId}`);
        setTelemetry(Array.isArray(tData) ? tData : []);
      } else {
        setTelemetry([]);
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  useEffect(() => {
    loadFarms();
  }, []);

  useEffect(() => {
    loadFarmMonitoring(farmId, telemetryForm.fieldId);
  }, [farmId]);

  async function addSensor(e) {
    e.preventDefault();
    setError(''); setMessage('');
    try {
      const created = await request('/api/sensors', {
        method: 'POST',
        body: JSON.stringify({
          farmId: Number(farmId),
          sensorType: sensorForm.sensorType,
          sensorName: sensorForm.sensorName.trim() || null,
          location: sensorForm.location.trim() || null,
        }),
      });
      setMessage(`Registered sensor #${created.id}.`);
      setSensorForm({ sensorType: 'SOIL_MOISTURE', sensorName: '', location: '' });
      setReadingForm(prev => ({ ...prev, sensorId: String(created.id) }));
      await loadFarmMonitoring(farmId, telemetryForm.fieldId);
    } catch (err) {
      setError(err.message);
    }
  }

  async function addReading(e) {
    e.preventDefault();
    setError(''); setMessage('');
    try {
      await request('/api/sensors/readings', {
        method: 'POST',
        body: JSON.stringify({
          sensorId: Number(readingForm.sensorId),
          value: Number(readingForm.value),
          unit: readingForm.unit.trim(),
        }),
      });
      setMessage('Sensor reading recorded.');
      await loadFarmMonitoring(farmId, telemetryForm.fieldId);
    } catch (err) {
      setError(err.message);
    }
  }

  async function addCrop(e) {
    e.preventDefault();
    setError(''); setMessage('');
    try {
      const created = await request('/api/crops', {
        method: 'POST',
        body: JSON.stringify({
          farmId: Number(farmId),
          cropName: cropForm.cropName.trim(),
          cropType: cropForm.cropType.trim() || null,
          growthStage: cropForm.growthStage.trim() || null,
          requiredSoilMoisture: Number(cropForm.requiredSoilMoisture),
          optimalTemperature: Number(cropForm.optimalTemperature),
        }),
      });
      setMessage(`Added crop "${created.cropName}" (#${created.id}).`);
      setCropForm({ cropName: '', cropType: '', growthStage: 'Vegetative', requiredSoilMoisture: '45', optimalTemperature: '26' });
      await loadFarmMonitoring(farmId, telemetryForm.fieldId);
    } catch (err) {
      setError(err.message);
    }
  }

  async function addWeather(e) {
    e.preventDefault();
    setError(''); setMessage('');
    try {
      await request('/api/weather', {
        method: 'POST',
        body: JSON.stringify({
          farmId: Number(farmId),
          temperature: Number(weatherForm.temperature),
          humidity: Number(weatherForm.humidity),
          rainfall: Number(weatherForm.rainfall),
          windSpeed: Number(weatherForm.windSpeed),
          weatherCondition: weatherForm.weatherCondition.trim(),
        }),
      });
      setMessage('Weather observation saved.');
      await loadFarmMonitoring(farmId, telemetryForm.fieldId);
    } catch (err) {
      setError(err.message);
    }
  }

  async function generateIrrigation() {
    setError(''); setMessage('');
    try {
      const rec = await request(`/api/irrigation/recommend?farmId=${encodeURIComponent(farmId)}`, { method: 'POST' });
      setMessage(`Irrigation recommendation: ${rec.irrigationStatus} (${rec.recommendedAmount} L)`);
      await loadFarmMonitoring(farmId, telemetryForm.fieldId);
    } catch (err) {
      setError(err.message);
    }
  }

  async function addTelemetry(e) {
    e.preventDefault();
    setError(''); setMessage('');
    try {
      await request('/api/telemetry', {
        method: 'POST',
        body: JSON.stringify({
          fieldId: Number(telemetryForm.fieldId),
          sensorId: telemetryForm.sensorId.trim(),
          soilMoisture: Number(telemetryForm.soilMoisture),
          temperature: Number(telemetryForm.temperature),
          humidity: Number(telemetryForm.humidity),
          waterLevel: Number(telemetryForm.waterLevel),
        }),
      });
      setMessage('Telemetry packet saved.');
      await loadFarmMonitoring(farmId, telemetryForm.fieldId);
    } catch (err) {
      setError(err.message);
    }
  }

  const farmSensors = sensors.filter(s => String(s.farmId) === String(farmId));

  return (
    <>
      <section className="panel">
        <div className="panel-heading">
          <div>
            <span className="eyebrow">LIVE FIELD OPERATIONS</span>
            <h2>Sensors, crops, weather, irrigation &amp; telemetry</h2>
            <p className="muted">Choose a farm to record observations and generate irrigation advice.</p>
          </div>
          <div className="inline-actions">
            <select value={farmId} onChange={e => setFarmId(e.target.value)} aria-label="Select farm">
              <option value="">Select a farm…</option>
              {farms.map(f => (
                <option key={f.id} value={f.id}>#{f.id} · {f.farmName}</option>
              ))}
            </select>
            <button className="secondary" type="button" onClick={() => loadFarmMonitoring(farmId, telemetryForm.fieldId)} disabled={busy}>
              <RefreshCw size={15} /> {busy ? 'Loading…' : 'Refresh'}
            </button>
          </div>
        </div>
        {message && <div className="notice success">{message}</div>}
        {error && <div className="notice">{error}</div>}
      </section>

      {farmId && (
        <div className="monitoring-grid">
          <section className="panel">
            <h3><Activity size={16} /> Sensors &amp; Readings (8082)</h3>
            <form className="compact-form" onSubmit={addSensor}>
              <input required placeholder="Sensor Type (SOIL_MOISTURE)" value={sensorForm.sensorType} onChange={e => setSensorForm({ ...sensorForm, sensorType: e.target.value })} />
              <input placeholder="Sensor Name" value={sensorForm.sensorName} onChange={e => setSensorForm({ ...sensorForm, sensorName: e.target.value })} />
              <button className="primary" type="submit"><Plus size={14} /> Add sensor</button>
            </form>

            <form className="compact-form" onSubmit={addReading} style={{ marginTop: 12 }}>
              <select required value={readingForm.sensorId} onChange={e => setReadingForm({ ...readingForm, sensorId: e.target.value })}>
                <option value="">Select sensor…</option>
                {farmSensors.map(s => <option key={s.id} value={s.id}>#{s.id} · {s.sensorName || s.sensorType}</option>)}
              </select>
              <input type="number" step="0.1" required placeholder="Value" value={readingForm.value} onChange={e => setReadingForm({ ...readingForm, value: e.target.value })} />
              <input required placeholder="Unit (%)" value={readingForm.unit} onChange={e => setReadingForm({ ...readingForm, unit: e.target.value })} />
              <button className="primary" type="submit" disabled={!farmSensors.length}>Log reading</button>
            </form>

            <div className="mini-list">
              <b>Latest readings ({readings.length})</b>
              {readings.slice(0, 5).map(r => (
                <div key={r.id} className="mini-row">Sensor #{r.sensorId}: <b>{r.value} {r.unit}</b></div>
              ))}
              {!readings.length && <span className="muted">No readings for this farm yet.</span>}
            </div>
          </section>

          <section className="panel">
            <h3><Leaf size={16} /> Crops (8084)</h3>
            <form className="compact-form" onSubmit={addCrop}>
              <input required placeholder="Crop Name (Paddy)" value={cropForm.cropName} onChange={e => setCropForm({ ...cropForm, cropName: e.target.value })} />
              <input placeholder="Crop Type (Grain)" value={cropForm.cropType} onChange={e => setCropForm({ ...cropForm, cropType: e.target.value })} />
              <input type="number" step="0.1" required placeholder="Required Moisture %" value={cropForm.requiredSoilMoisture} onChange={e => setCropForm({ ...cropForm, requiredSoilMoisture: e.target.value })} />
              <button className="primary" type="submit"><Plus size={14} /> Add crop</button>
            </form>
            <div className="mini-list">
              <b>Crops on farm ({crops.length})</b>
              {crops.map(c => (
                <div key={c.id} className="mini-row">#{c.id} · <b>{c.cropName}</b> · Target moisture: {c.requiredSoilMoisture ?? '—'}%</div>
              ))}
              {!crops.length && <span className="muted">No crops added for this farm yet.</span>}
            </div>
          </section>

          <section className="panel">
            <h3><CloudSun size={16} /> Weather (8083)</h3>
            <form className="compact-form" onSubmit={addWeather}>
              <input type="number" step="0.1" placeholder="Temp °C" value={weatherForm.temperature} onChange={e => setWeatherForm({ ...weatherForm, temperature: e.target.value })} />
              <input type="number" step="0.1" min="0" placeholder="Rainfall mm" value={weatherForm.rainfall} onChange={e => setWeatherForm({ ...weatherForm, rainfall: e.target.value })} />
              <input placeholder="Condition" value={weatherForm.weatherCondition} onChange={e => setWeatherForm({ ...weatherForm, weatherCondition: e.target.value })} />
              <button className="primary" type="submit"><Plus size={14} /> Save weather</button>
            </form>
            <div className="mini-list">
              <b>Recent weather ({weather.length})</b>
              {weather.slice(0, 4).map(w => (
                <div key={w.id} className="mini-row">{w.weatherCondition || 'Observed'} · {w.temperature ?? '—'}°C · Rain {w.rainfall ?? '—'} mm</div>
              ))}
              {!weather.length && <span className="muted">No weather observations yet.</span>}
            </div>
          </section>

          <section className="panel">
            <div className="panel-heading" style={{ marginBottom: 12 }}>
              <h3 style={{ margin: 0 }}><Droplets size={16} /> Smart Irrigation (8085)</h3>
              <button className="primary" type="button" onClick={generateIrrigation}>Generate advice</button>
            </div>
            <p className="muted" style={{ fontSize: 12, marginTop: 0 }}>
              Requires at least one <code>%</code> sensor reading, weather rainfall, and a crop with target moisture.
            </p>
            <div className="mini-list">
              {irrigation.slice(0, 5).map(rec => (
                <div key={rec.id} className="mini-row">
                  <b>{rec.irrigationStatus}</b> · {rec.recommendedAmount} L — {rec.recommendation}
                </div>
              ))}
              {!irrigation.length && <span className="muted">No recommendations generated yet.</span>}
            </div>
          </section>
        </div>
      )}

      <section className="panel" style={{ marginTop: 18 }}>
        <h3><Activity size={16} /> Field Telemetry (8087)</h3>
        <form className="compact-form" onSubmit={addTelemetry}>
          <input type="number" min="1" required placeholder="Field ID" value={telemetryForm.fieldId} onChange={e => setTelemetryForm({ ...telemetryForm, fieldId: e.target.value })} />
          <input placeholder="Sensor ID" value={telemetryForm.sensorId} onChange={e => setTelemetryForm({ ...telemetryForm, sensorId: e.target.value })} />
          <input type="number" step="0.1" placeholder="Moisture" value={telemetryForm.soilMoisture} onChange={e => setTelemetryForm({ ...telemetryForm, soilMoisture: e.target.value })} />
          <input type="number" step="0.1" placeholder="Water Level" value={telemetryForm.waterLevel} onChange={e => setTelemetryForm({ ...telemetryForm, waterLevel: e.target.value })} />
          <button className="primary" type="submit"><Plus size={14} /> Send telemetry</button>
        </form>
        <div className="mini-list">
          <b>Field #{telemetryForm.fieldId} telemetry ({telemetry.length})</b>
          {telemetry.slice(0, 5).map(t => (
            <div key={t.telemetryId} className="mini-row">Sensor {t.sensorId || '—'} · Moisture {t.soilMoisture ?? '—'} · Water level {t.waterLevel ?? '—'}</div>
          ))}
          {!telemetry.length && <span className="muted">No telemetry records for this field ID yet.</span>}
        </div>
      </section>
    </>
  );
}
