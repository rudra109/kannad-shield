// =============================================================
//  Kanad S.H.I.E.L.D. — API Service Layer
//  Owner: Developer 3
//  All HTTP calls to Dev 1's backend services.
// =============================================================

const SOS_BASE        = import.meta.env.VITE_SOS_URL  || '/api';
const CYBER_BASE      = import.meta.env.VITE_CYBER_URL || '/api';
const AI_BASE         = import.meta.env.VITE_AI_URL   || '/api/ai';

function authHeader() {
  const token = localStorage.getItem('police_jwt');
  return token ? { Authorization: `Bearer ${token}` } : {};
}

async function request(url, options = {}) {
  // Auth requests must throw real errors so the login page can show them.
  // Non-auth requests silently fall back to mock data so the dashboard still works.
  const isAuthRequest = url.includes('/auth/');

  try {
    const res = await fetch(url, {
      ...options,
      cache: 'no-store',
      headers: {
        'Content-Type': 'application/json',
        ...authHeader(),
        ...options.headers,
      },
    });
    if (!res.ok) {
      const err = await res.json().catch(() => ({ error: res.statusText }));
      throw new Error(err.detail || err.error || `HTTP ${res.status}`);
    }
    return await res.json();
  } catch (err) {
    if (isAuthRequest) throw err; // propagate to login form

    console.warn(`[API Error] ${url} → ${err.message}`);
    throw err;
  }
}


// ── Auth ──────────────────────────────────────────────────────
export const api = {
  auth: {
    login: (badge_no, password) =>
      request(`${SOS_BASE}/auth/login`, {
        method: 'POST',
        body: JSON.stringify({ badge_no, password, role: 'officer' }),
      }),
    mfaVerify: (totp_code) =>
      request(`${SOS_BASE}/auth/mfa/verify`, {
        method: 'POST',
        body: JSON.stringify({ totp_code }),
      }),
  },

  // ── Police Dashboard ────────────────────────────────────────
  police: {
    listIncidents: (params = {}) => {
      const q = new URLSearchParams(params).toString();
      return request(`${CYBER_BASE}/police/incidents${q ? '?' + q : ''}`);
    },
    getIncident: (id) => request(`${CYBER_BASE}/police/incidents/${id}`),
    updateStatus: (id, status) =>
      request(`${CYBER_BASE}/police/incidents/${id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      }),
    getHeatmap: (hours = 24) => request(`${CYBER_BASE}/police/heatmap?hours=${hours}`),
    getCaseLinks: (id) => request(`${CYBER_BASE}/police/incidents/${id}/case-links`),
    draftFIR: (id) =>
      request(`${CYBER_BASE}/police/fir/${id}/draft`, { method: 'POST' }),
    // ── Mobile-specific feeds ──────────────────────────────────
    // SOS triggers from Android (incident_type = 'physical')
    listSosAlerts: (params = {}) => {
      const q = new URLSearchParams({ ...params, type: 'physical', page_size: 20 }).toString();
      return request(`${CYBER_BASE}/police/incidents?${q}`);
    },
    // FIR reports from Android (incident_type = 'cyber')
    listFirAlerts: (params = {}) => {
      const q = new URLSearchParams({ ...params, type: 'cyber', page_size: 20 }).toString();
      return request(`${CYBER_BASE}/police/incidents?${q}`);
    },
  },

  // ── Incidents (SOS) ─────────────────────────────────────────
  sos: {
    get: (id) => request(`${SOS_BASE}/sos/${id}`),
    updateStatus: (id, status) =>
      request(`${SOS_BASE}/sos/${id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      }),
  },

  // ── Evidence ─────────────────────────────────────────────────
  evidence: {
    list: (incidentId) => request(`${CYBER_BASE}/evidence/${incidentId}`),
    verify: (incidentId) => request(`${CYBER_BASE}/evidence/${incidentId}/verify`),
    upload: (incidentId, file) => {
      const form = new FormData();
      form.append('file', file);
      return fetch(`${CYBER_BASE}/evidence/${incidentId}`, {
        method: 'POST',
        headers: authHeader(),
        body: form,
      }).then((r) => r.json());
    },
  },

  // ── AI Engine (Dev 2) ────────────────────────────────────────
  ai: {
    scanPhishing: (url, incident_id) =>
      request(`${AI_BASE}/phishing/scan`, {
        method: 'POST',
        body: JSON.stringify({ url, incident_id }),
      }),
    scanFakeProfile: (profile_url, incident_id) =>
      request(`${AI_BASE}/fake_profile/scan`, {
        method: 'POST',
        body: JSON.stringify({ profile_url, incident_id }),
      }),
    socialScan: (profile_data) =>
      request(`${AI_BASE}/social/scan`, {
        method: 'POST',
        body: JSON.stringify(profile_data),
      }),
    analyze: (incident_id) =>
      request(`${CYBER_BASE}/police/analyze/${incident_id}`, {
        method: 'POST',
      }),
  },
};

export default api;
