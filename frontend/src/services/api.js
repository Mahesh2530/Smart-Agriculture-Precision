const configuredApiBaseUrl = import.meta.env.VITE_API_BASE_URL?.trim().replace(/\/+$/, '');
const API = configuredApiBaseUrl || (import.meta.env.DEV ? 'http://localhost:8000' : '');
export function getToken() { return sessionStorage.getItem('agri_token'); }
export function setSession(token, role, username) {
  sessionStorage.setItem('agri_token', token);
  sessionStorage.setItem('agri_role', role);
  sessionStorage.setItem('agri_username', username);
}
export function clearSession() { sessionStorage.clear(); }
export async function request(path, options = {}) {
  if (!API) {
    throw new Error('The backend is not connected to this preview. Deploy the API Gateway and set VITE_API_BASE_URL in Netlify.');
  }
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  const token = getToken();
  if (token) headers.Authorization = `Bearer ${token}`;
  const response = await fetch(`${API}${path}`, { ...options, headers });
  const text = await response.text();
  let data; try { data = text ? JSON.parse(text) : null; } catch { data = text; }
  if (!response.ok) throw new Error(data?.message || data?.error || `Request failed (${response.status})`);
  return data;
}
export function decodePayload(token) {
  try { return JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))); }
  catch { return {}; }
}
