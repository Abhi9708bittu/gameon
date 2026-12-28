const STORAGE_KEY = 'gameon.auth';

export function loadSession() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY)) || null;
  } catch {
    return null;
  }
}

export function saveSession(session) {
  if (session) localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
  else localStorage.removeItem(STORAGE_KEY);
}

let onUnauthorized = () => {};
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler;
}

async function request(method, path, body) {
  const session = loadSession();
  const headers = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (session?.token) headers.Authorization = `Bearer ${session.token}`;

  let response;
  try {
    response = await fetch(`/api${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new Error('Cannot reach the server. Is the backend running on port 8080?');
  }

  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    /* non-JSON error body */
  }

  if (!response.ok) {
    // An expired/invalid token on any call other than login ends the session.
    if (response.status === 401 && path !== '/auth/login') onUnauthorized();
    throw new Error(data?.message || `Request failed (${response.status})`);
  }
  return data;
}

function query(params) {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') search.set(key, value);
  });
  const s = search.toString();
  return s ? `?${s}` : '';
}

export const api = {
  login: (email, password) => request('POST', '/auth/login', { email, password }),
  venues: () => request('GET', '/venues'),
  slots: (venueId, date, excludeGameId) =>
    request('GET', `/venues/${venueId}/slots${query({ date, excludeGameId })}`),
  games: (filters = {}) => request('GET', `/games${query(filters)}`),
  game: (id) => request('GET', `/games/${id}`),
  createGame: (payload) => request('POST', '/games', payload),
  updateGame: (id, payload) => request('PUT', `/games/${id}`, payload),
  cancelGame: (id) => request('POST', `/games/${id}/cancel`),
  joinGame: (id) => request('POST', `/games/${id}/join`),
  leaveGame: (id) => request('POST', `/games/${id}/leave`),
  bookings: () => request('GET', '/me/bookings'),
};
