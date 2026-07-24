// =============================================================
//  MobileAlertsPanel — Real-time SOS & FIR from Android App
//  Shows incidents that originated from the mobile app,
//  with live auto-refresh and a notification flash on new arrivals.
// =============================================================
import { useState, useEffect, useRef } from 'react';
import { Smartphone, MapPin, Zap, FileText, RefreshCw, Bell, BellOff, ExternalLink, Clock } from 'lucide-react';
import api from '../services/api.js';

function timeSince(iso) {
  const diff = Date.now() - new Date(iso).getTime();
  const s = Math.floor(diff / 1000);
  if (s < 60) return `${s}s ago`;
  const m = Math.floor(s / 60);
  if (m < 60) return `${m}m ago`;
  const h = Math.floor(m / 60);
  if (h < 24) return `${h}h ago`;
  return `${Math.floor(h / 24)}d ago`;
}

function getSevClass(score) {
  return score >= 70 ? 'critical' : score >= 40 ? 'warn' : 'safe';
}

function getSevColor(score) {
  return score >= 70 ? 'var(--critical)' : score >= 40 ? 'var(--warn)' : 'var(--safe)';
}

function mapsLink(lat, lng) {
  if (!lat || !lng || (lat === 0 && lng === 0)) return null;
  return `https://www.google.com/maps?q=${lat},${lng}`;
}

// ── Individual Alert Card ──────────────────────────────────────
function AlertCard({ inc, onAssign }) {
  const isSOS = inc.incident_type === 'physical';
  const sc = getSevClass(inc.severity);
  const color = getSevColor(inc.severity);
  const mapUrl = mapsLink(inc.lat, inc.lng);

  return (
    <div
      className="animate-in"
      style={{
        padding: '14px 18px',
        borderBottom: '1px solid var(--hud-border)',
        borderLeft: `3px solid ${isSOS ? 'var(--critical)' : 'var(--accent)'}`,
        background: isSOS ? 'rgba(239,68,68,0.04)' : 'rgba(99,102,241,0.04)',
        position: 'relative',
      }}
    >
      {/* Badge row */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <span style={{
            display: 'inline-flex', alignItems: 'center', gap: 4,
            padding: '2px 8px', borderRadius: 20, fontSize: '0.6rem', fontWeight: 800,
            background: isSOS ? 'rgba(239,68,68,0.15)' : 'rgba(99,102,241,0.15)',
            color: isSOS ? 'var(--critical)' : 'var(--accent)',
            border: `1px solid ${isSOS ? 'rgba(239,68,68,0.4)' : 'rgba(99,102,241,0.4)'}`,
            textTransform: 'uppercase', letterSpacing: '0.08em',
          }}>
            {isSOS ? <><Zap size={9} /> SOS</> : <><FileText size={9} /> FIR</>}
          </span>
          <span style={{
            display: 'inline-flex', alignItems: 'center', gap: 4,
            padding: '2px 8px', borderRadius: 20, fontSize: '0.6rem', fontWeight: 800,
            background: 'rgba(0,0,0,0.2)', color: color,
            border: `1px solid ${color}40`,
          }}>
            <Smartphone size={9} /> ANDROID
          </span>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 4, fontSize: '0.65rem', color: 'var(--text-secondary)', fontWeight: 700 }}>
          <Clock size={10} />
          {timeSince(inc.created_at)}
        </div>
      </div>

      {/* Severity bar */}
      <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 8 }}>
        <div style={{
          height: 4, flex: 1, borderRadius: 2,
          background: 'rgba(255,255,255,0.08)',
          overflow: 'hidden',
        }}>
          <div style={{ width: `${inc.severity || 0}%`, height: '100%', background: color, borderRadius: 2 }} />
        </div>
        <span style={{ fontSize: '0.68rem', fontWeight: 800, color, minWidth: 28, textAlign: 'right' }}>
          {inc.severity}
        </span>
      </div>

      {/* Description */}
      <div style={{ fontSize: '0.8rem', color: 'var(--text-primary)', marginBottom: 8, lineHeight: 1.5 }}>
        <strong style={{ textTransform: 'capitalize' }}>
          {(inc.category || '').replace(/_/g, ' ')}
        </strong>
        {inc.description ? ` — ${inc.description.slice(0, 100)}${inc.description.length > 100 ? '…' : ''}` : ''}
      </div>

      {/* Location + actions */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <div style={{ fontSize: '0.7rem', color: 'var(--text-secondary)', display: 'flex', alignItems: 'center', gap: 4 }}>
          <MapPin size={11} />
          {mapUrl ? (
            <a href={mapUrl} target="_blank" rel="noreferrer" style={{ color: 'var(--accent)', textDecoration: 'none', display: 'flex', alignItems: 'center', gap: 3 }}>
              {Number(inc.lat).toFixed(4)}, {Number(inc.lng).toFixed(4)}
              <ExternalLink size={9} />
            </a>
          ) : (
            <span>Location pending</span>
          )}
        </div>
        <div style={{ display: 'flex', gap: 6 }}>
          <span style={{
            padding: '2px 8px', borderRadius: 4, fontSize: '0.6rem', fontWeight: 700,
            background: 'rgba(255,255,255,0.05)', color: 'var(--text-secondary)',
          }}>
            {(inc.status || '').replace(/_/g, ' ')}
          </span>
          {inc.status === 'open' || inc.status === 'dispatched' ? (
            <button
              className="hud-btn hud-btn-primary"
              style={{ padding: '2px 10px', fontSize: '0.6rem' }}
              onClick={() => onAssign(inc.id)}
            >
              Assign
            </button>
          ) : null}
        </div>
      </div>

      {/* Reporter */}
      {(inc.reporter_name || inc.reporter_phone) && (
        <div style={{ marginTop: 6, fontSize: '0.68rem', color: 'var(--text-secondary)' }}>
          👤 {inc.reporter_name || 'Anonymous'} {inc.reporter_phone ? `· ${inc.reporter_phone}` : ''}
        </div>
      )}
    </div>
  );
}

// ── Main Panel ─────────────────────────────────────────────────
export default function MobileAlertsPanel({ style = {} }) {
  const [sosAlerts, setSosAlerts]   = useState([]);
  const [firAlerts, setFirAlerts]   = useState([]);
  const [loading, setLoading]       = useState(true);
  const [activeTab, setActiveTab]   = useState('sos'); // 'sos' | 'fir'
  const [muted, setMuted]           = useState(false);
  const [newBadge, setNewBadge]     = useState(false);
  const prevSosCount = useRef(0);
  const prevFirCount = useRef(0);

  const fetchAlerts = async () => {
    try {
      const [sosRes, firRes] = await Promise.all([
        api.police.listIncidents({ type: 'physical', page_size: 20, page: 1 }),
        api.police.listIncidents({ type: 'cyber', page_size: 20, page: 1 }),
      ]);
      const newSos = sosRes?.incidents || [];
      const newFir = firRes?.incidents || [];

      // Detect newly arrived alerts (more than before)
      if (newSos.length > prevSosCount.current || newFir.length > prevFirCount.current) {
        if (!muted && (prevSosCount.current > 0 || prevFirCount.current > 0)) {
          setNewBadge(true);
          setTimeout(() => setNewBadge(false), 5000);
        }
      }
      prevSosCount.current = newSos.length;
      prevFirCount.current = newFir.length;

      setSosAlerts(newSos);
      setFirAlerts(newFir);
    } catch (e) {
      console.error('[MobileAlertsPanel] fetch error', e);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchAlerts();
    const iv = setInterval(fetchAlerts, 8000); // fast 8s poll for mobile alerts
    return () => clearInterval(iv);
  }, [muted]);

  const handleAssign = async (incidentId) => {
    try {
      await api.police.updateStatus(incidentId, 'under_review');
      fetchAlerts();
    } catch (e) {
      alert('Could not update status: ' + e.message);
    }
  };

  const displayed = activeTab === 'sos' ? sosAlerts : firAlerts;

  return (
    <div className="hud-panel animate-in" style={{ display: 'flex', flexDirection: 'column', overflow: 'hidden', ...style }}>
      
      {/* Header */}
      <div className="hud-panel-header" style={{ flexShrink: 0 }}>
        <div className="hud-panel-title" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <Smartphone size={14} />
          Mobile Alerts
          {newBadge && (
            <span style={{
              padding: '1px 6px', borderRadius: 10, background: 'var(--critical)',
              color: '#fff', fontSize: '0.55rem', fontWeight: 900, letterSpacing: '0.06em',
              animation: 'pulse 0.5s ease-in-out infinite alternate',
            }}>
              NEW
            </span>
          )}
        </div>
        <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
          <button
            className="hud-btn hud-btn-ghost"
            style={{ padding: '4px 8px', fontSize: '0.6rem' }}
            onClick={() => setMuted(m => !m)}
            title={muted ? 'Enable alerts' : 'Mute alerts'}
          >
            {muted ? <BellOff size={12} /> : <Bell size={12} />}
          </button>
          <button
            className="hud-btn hud-btn-ghost"
            style={{ padding: '4px 8px', fontSize: '0.6rem' }}
            onClick={() => { setLoading(true); fetchAlerts(); }}
          >
            <RefreshCw size={12} className={loading ? 'spin' : ''} />
          </button>
        </div>
      </div>

      {/* Tab switcher */}
      <div style={{ display: 'flex', padding: '8px 16px', gap: 8, borderBottom: '1px solid var(--hud-border)', flexShrink: 0 }}>
        <button
          className={`hud-btn ${activeTab === 'sos' ? 'hud-btn-primary' : 'hud-btn-ghost'}`}
          style={{ flex: 1, padding: '5px 0', fontSize: '0.65rem', borderColor: activeTab === 'sos' ? 'rgba(239,68,68,0.5)' : undefined }}
          onClick={() => setActiveTab('sos')}
        >
          <Zap size={11} />
          SOS Triggers
          <span style={{
            marginLeft: 6, padding: '0 6px', borderRadius: 10,
            background: sosAlerts.length > 0 ? 'rgba(239,68,68,0.2)' : 'rgba(255,255,255,0.08)',
            color: sosAlerts.length > 0 ? 'var(--critical)' : 'var(--text-secondary)',
            fontSize: '0.6rem', fontWeight: 900,
          }}>
            {sosAlerts.length}
          </span>
        </button>
        <button
          className={`hud-btn ${activeTab === 'fir' ? 'hud-btn-primary' : 'hud-btn-ghost'}`}
          style={{ flex: 1, padding: '5px 0', fontSize: '0.65rem' }}
          onClick={() => setActiveTab('fir')}
        >
          <FileText size={11} />
          FIR Reports
          <span style={{
            marginLeft: 6, padding: '0 6px', borderRadius: 10,
            background: firAlerts.length > 0 ? 'rgba(99,102,241,0.2)' : 'rgba(255,255,255,0.08)',
            color: firAlerts.length > 0 ? 'var(--accent)' : 'var(--text-secondary)',
            fontSize: '0.6rem', fontWeight: 900,
          }}>
            {firAlerts.length}
          </span>
        </button>
      </div>

      {/* Content */}
      <div style={{ flex: 1, overflowY: 'auto' }}>
        {loading && displayed.length === 0 ? (
          <div className="empty-state"><span className="spinner" /></div>
        ) : displayed.length === 0 ? (
          <div className="empty-state">
            <Smartphone size={32} />
            <div className="empty-state-title">
              {activeTab === 'sos' ? 'No SOS Triggers' : 'No FIR Reports'}
            </div>
            <div className="empty-state-sub">
              {activeTab === 'sos'
                ? 'SOS events from the Android app appear here in real-time.'
                : 'Cybercrime FIR submissions from the Android app appear here.'}
            </div>
          </div>
        ) : (
          displayed.map(inc => (
            <AlertCard key={inc.id} inc={inc} onAssign={handleAssign} />
          ))
        )}
      </div>

      {/* Footer status */}
      <div style={{
        padding: '8px 16px', borderTop: '1px solid var(--hud-border)',
        fontSize: '0.6rem', color: 'var(--text-secondary)', fontWeight: 600,
        display: 'flex', justifyContent: 'space-between', alignItems: 'center',
        flexShrink: 0,
      }}>
        <span>📡 Polling every 8s · Backend: PostgreSQL (Docker)</span>
        <span style={{ color: muted ? 'var(--warn)' : 'var(--safe)' }}>
          {muted ? '🔕 Muted' : '🔔 Live'}
        </span>
      </div>
    </div>
  );
}
