// =============================================================
//  App — Sentinel HUD Layout Controller
//  Clean structure: HUDLayout, HUDNavigation live here.
//  All page/scanner components are in their own files.
// =============================================================
import { useState, useEffect, useRef, createContext, useContext } from 'react';
import {
  BrowserRouter, Routes, Route, Navigate,
  useNavigate, useLocation,
} from 'react-router-dom';
import {
  ShieldAlert, ListFilter, FileSearch, LogOut,
  Activity, UserSearch, Lock, TrendingUp, AlertOctagon, FileText,
  Radio, Layers, BarChart2, Bell, Microscope, BookOpen, Smartphone,
  Zap, ChevronLeft, ChevronRight,
} from 'lucide-react';

// Context Providers
import { AuthProvider, useAuth } from './contexts/AuthContext.jsx';

// Pages
import LandingPage         from './pages/LandingPage.jsx';
import LoginPage           from './pages/LoginPage.jsx';
import DashboardPage       from './pages/DashboardPage.jsx';
import EvidenceVaultPage   from './pages/EvidenceVaultPage.jsx';
import CrimePatternPage    from './pages/CrimePatternPage.jsx';
import SuspectRegistryPage from './pages/SuspectRegistryPage.jsx';
import FIRManagementPage   from './pages/FIRManagementPage.jsx';
import DispatchPage        from './pages/DispatchPage.jsx';
import InvestigationPage   from './pages/InvestigationPage.jsx';
import AnalyticsPage       from './pages/AnalyticsPage.jsx';
import AlertsPage          from './pages/AlertsPage.jsx';
import ForensicsPage       from './pages/ForensicsPage.jsx';
import AuditPage           from './pages/AuditPage.jsx';
import TrainingPage        from './pages/TrainingPage.jsx';
import PhishingScanner     from './pages/PhishingScanner.jsx';
import SocialScannerPage   from './pages/SocialScannerPage.jsx';

// Components
import LiveMap       from './components/LiveMap.jsx';
import RedZonePanel  from './components/RedZonePanel.jsx';
import MobileAlertsPanel from './components/MobileAlertsPanel.jsx';
import HUDMetrics    from './components/HUDMetrics.jsx';

// Services
import api from './services/api.js';

// ── Shared Contexts ────────────────────────────────────────────
export const LiveIncidentContext = createContext(null);
export const SosBadgeContext     = createContext({ sosBadge: 0, setSosBadge: () => {} });

// ── Protected Route Guard ──────────────────────────────────────
function ProtectedRoute({ children }) {
  const { officer } = useAuth();
  return officer ? children : <Navigate to="/login" replace />;
}

// ── SOS Toast Notification ─────────────────────────────────────
function SosToast({ incident, onDismiss }) {
  if (!incident) return null;
  return (
    <div
      className="animate-in"
      style={{
        position: 'fixed', top: 24, left: '50%', transform: 'translateX(-50%)',
        zIndex: 9999, background: 'rgba(239,68,68,0.15)', border: '1px solid rgba(239,68,68,0.6)',
        borderRadius: 12, padding: '12px 20px', display: 'flex', alignItems: 'center', gap: 12,
        backdropFilter: 'blur(20px)', boxShadow: '0 8px 32px rgba(239,68,68,0.3)',
        minWidth: 320, maxWidth: 500,
      }}
    >
      <Zap size={20} color="var(--critical)" />
      <div style={{ flex: 1 }}>
        <div style={{ fontWeight: 900, fontSize: '0.85rem', color: 'var(--critical)', marginBottom: 2 }}>
          🚨 NEW SOS ALERT FROM ANDROID APP
        </div>
        <div style={{ fontSize: '0.75rem', color: 'var(--text-secondary)' }}>
          {(incident.category || 'Emergency').replace(/_/g, ' ')} ·{' '}
          {incident.lat && incident.lng && incident.lat !== 0
            ? `${Number(incident.lat).toFixed(4)}, ${Number(incident.lng).toFixed(4)}`
            : 'Location pending'
          }
        </div>
      </div>
      <button
        className="hud-btn hud-btn-ghost"
        style={{ padding: '4px 8px', fontSize: '0.65rem', borderColor: 'rgba(239,68,68,0.4)' }}
        onClick={onDismiss}
      >
        Dismiss
      </button>
    </div>
  );
}

// ── Bottom Navigation Dock ─────────────────────────────────────
// Each item toggles: click to open its panel, click again to close (→ /dashboard)
function HUDNavigation() {
  const { officer, logout } = useAuth();
  const { sosBadge } = useContext(SosBadgeContext);
  const navigate  = useNavigate();
  const location  = useLocation();

  const navItems = [
    // Phase 1–2
    { to: '/incidents',   id: 'nav-incidents',   icon: <ListFilter size={14} />,      label: 'Queue'     },
    { to: '/evidence',    id: 'nav-evidence',    icon: <Lock size={14} />,            label: 'Evidence'  },
    { to: '/patterns',    id: 'nav-patterns',    icon: <TrendingUp size={14} />,      label: 'Patterns'  },
    { to: '/suspects',    id: 'nav-suspects',    icon: <AlertOctagon size={14} />,    label: 'Registry'  },
    { to: '/fir',         id: 'nav-fir',         icon: <FileText size={14} />,        label: 'FIR'       },
    // Phase 3
    { to: '/dispatch',    id: 'nav-dispatch',    icon: <Radio size={14} />,           label: 'Dispatch'  },
    { to: '/investigate', id: 'nav-investigate', icon: <Layers size={14} />,          label: 'Timeline'  },
    // Phase 4
    { to: '/analytics',   id: 'nav-analytics',   icon: <BarChart2 size={14} />,       label: 'Analytics' },
    { to: '/alerts',      id: 'nav-alerts',      icon: <Bell size={14} />,            label: 'Alerts'    },
    // Phase 5
    { to: '/forensics',   id: 'nav-forensics',   icon: <Microscope size={14} />,      label: 'Forensics' },
    { to: '/audit',       id: 'nav-audit',       icon: <Lock size={14} />,            label: 'Audit'     },
    // Phase 6
    { to: '/phishing',    id: 'nav-phishing',    icon: <FileSearch size={14} />,      label: 'URL Scan'  },
    { to: '/social',      id: 'nav-social',      icon: <UserSearch size={14} />,      label: 'Exposure'  },
    { to: '/training',    id: 'nav-training',    icon: <BookOpen size={14} />,        label: 'Training'  },
  ];

  // Toggle logic:
  // • If already on this route  → go to /dashboard (close the panel)
  // • If on a different route   → navigate to this route (open the panel)
  // • Special: /dashboard is the "home" / map-only view — clicking it always goes there
  function handleNav(to) {
    if (to === '/dashboard') {
      navigate('/dashboard');
    } else if (location.pathname === to) {
      navigate('/dashboard'); // toggle OFF
    } else {
      navigate(to);           // toggle ON
    }
  }

  return (
    <nav className="hud-dock animate-in">
      {navItems.map((item) => {
        const isActive = location.pathname === item.to;
        return (
          <button
            key={item.to}
            id={item.id}
            className={`hud-dock-item${isActive ? ' active' : ''}`}
            onClick={() => handleNav(item.to)}
            title={isActive ? `Close ${item.label}` : `Open ${item.label}`}
          >
            {item.icon} {item.label}
          </button>
        );
      })}

      {/* Divider */}
      <div style={{ width: 1, height: 24, background: 'var(--hud-border)', margin: '0 6px', flexShrink: 0 }} />

      {/* Mobile SOS Alerts — toggle like other items */}
      <button
        id="nav-mobile-alerts"
        className={`hud-dock-item${location.pathname === '/mobile-alerts' ? ' active' : ''}`}
        style={{ position: 'relative' }}
        onClick={() => handleNav('/mobile-alerts')}
        title={location.pathname === '/mobile-alerts' ? 'Close Mobile Alerts' : 'Open Mobile Alerts'}
      >
        <Smartphone size={14} /> Mobile
        {sosBadge > 0 && (
          <span style={{
            position: 'absolute', top: 2, right: 2,
            width: 14, height: 14, borderRadius: '50%',
            background: 'var(--critical)', color: '#fff',
            fontSize: '0.5rem', fontWeight: 900,
            display: 'flex', alignItems: 'center', justifyContent: 'center',
            animation: 'pulse 1s ease-in-out infinite alternate',
            pointerEvents: 'none',
          }}>
            {sosBadge > 9 ? '9+' : sosBadge}
          </span>
        )}
      </button>

      {/* Divider */}
      <div style={{ width: 1, height: 24, background: 'var(--hud-border)', margin: '0 6px', flexShrink: 0 }} />

      {/* Officer badge */}
      <div style={{
        display: 'flex', alignItems: 'center', gap: 6,
        padding: '0 10px 0 4px', fontSize: '0.7rem', fontWeight: 800,
        color: 'var(--text-secondary)', fontFamily: 'var(--font-mono)',
        flexShrink: 0,
      }}>
        {officer?.badge_no || 'OP-GUEST'}
      </div>

      {/* Logout */}
      <button className="hud-dock-item" onClick={logout} title="Sign Out" style={{ flexShrink: 0 }}>
        <LogOut size={14} />
      </button>
    </nav>
  );
}

// ── Main HUD Layout ────────────────────────────────────────────
function HUDLayout({ children }) {
  // Left panel collapse state — persists across route changes
  const [leftPanelOpen, setLeftPanelOpen] = useState(true);

  // Live stats & SOS state
  const [liveIncident, setLiveIncident] = useState(null);
  const [sosBadge, setSosBadge]         = useState(0);
  const [sosToast, setSosToast]         = useState(null);
  const prevSosIds = useRef(new Set());
  const [stats, setStats] = useState({
    open: 10, high: 9, resolved: 4, escalated: 3,
    reports: 245, evidence: 156, avg_resp_time: '4m 32s', convict_rate: '78%',
  });

  // ── Fetch headline stats (30-second refresh) ─────────────────
  useEffect(() => {
    const fetchStats = async () => {
      try {
        const [open, high] = await Promise.all([
          api.police.listIncidents({ status: 'open', page_size: 1 }),
          api.police.listIncidents({ min_severity: 70, page_size: 1 }),
        ]);
        setStats((prev) => ({ ...prev, open: open?.total || 10, high: high?.total || 9 }));
      } catch {}
    };
    fetchStats();
    const iv = setInterval(fetchStats, 30000);
    return () => clearInterval(iv);
  }, []);

  // ── SOS polling + WebSocket push ─────────────────────────────
  useEffect(() => {
    const fetchSos = async () => {
      try {
        const res = await api.police.listSosAlerts({ status: 'open,dispatched' });
        const incidents = res?.incidents || [];
        setSosBadge(incidents.length);
        const currentIds = new Set(incidents.map((i) => i.id));
        const newOnes    = incidents.filter((i) => !prevSosIds.current.has(i.id));
        if (newOnes.length > 0 && prevSosIds.current.size > 0) {
          setSosToast(newOnes[0]);
          setTimeout(() => setSosToast(null), 8000);
        }
        prevSosIds.current = currentIds;
      } catch {}
    };

    fetchSos();
    const iv = setInterval(fetchSos, 2000);

    // WebSocket for instant push
    const wsProto = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const ws = new WebSocket(`${wsProto}//${window.location.host}/ws/track?incidentId=GLOBAL_FEED`);
    ws.onmessage = (event) => {
      try {
        const msg = JSON.parse(event.data);
        if (msg.type === 'sos_triggered' || msg.type === 'status_update') {
          fetchSos();
          window.dispatchEvent(new CustomEvent('instant_refresh'));
        }
      } catch {}
    };

    return () => {
      clearInterval(iv);
      ws.close();
    };
  }, []);

  return (
    <SosBadgeContext.Provider value={{ sosBadge, setSosBadge }}>
      <LiveIncidentContext.Provider value={{ liveIncident, setLiveIncident }}>

        {/* SOS Toast */}
        {sosToast && <SosToast incident={sosToast} onDismiss={() => setSosToast(null)} />}

        {/* Layer 0 — Full-screen Live Map */}
        <div style={{ position: 'fixed', inset: 0, zIndex: 0 }}>
          <LiveMap showHeatmap liveIncident={liveIncident} />
        </div>

        {/* Layer 1 — HUD Overlay */}
        <div className="hud-container">

          {/* ── Left Panel Toggle Button ── */}
          <button
            id="btn-toggle-left-panel"
            className={`panel-toggle-btn${leftPanelOpen ? ' open' : ''}`}
            onClick={() => setLeftPanelOpen((v) => !v)}
            title={leftPanelOpen ? 'Hide left panel' : 'Show left panel'}
          >
            {leftPanelOpen
              ? <ChevronLeft size={14} strokeWidth={2.5} />
              : <ChevronRight size={14} strokeWidth={2.5} />
            }
          </button>

          {/* ── Left Panel: Metrics + RedZone ── */}
          <div className={`left-panel-wrapper${leftPanelOpen ? '' : ' collapsed'}`}>
            {/* Top metrics widget */}
            <HUDMetrics stats={stats} />

            {/* Red Zone / girls tracker panel */}
            <div style={{ pointerEvents: 'auto' }}>
              <RedZonePanel />
            </div>
          </div>

          {/* ── Main Content Area: Active Route Panel ── */}
          {children}

          {/* ── Bottom Navigation Dock ── */}
          <HUDNavigation />

        </div>
      </LiveIncidentContext.Provider>
    </SosBadgeContext.Provider>
  );
}

// ── Root App ───────────────────────────────────────────────────
export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/"      element={<LandingPage />} />
          <Route path="/login" element={<LoginPage />} />

          <Route
            path="/*"
            element={
              <ProtectedRoute>
                <HUDLayout>
                  <Routes>
                    <Route path="/dashboard"      element={<DashboardPage />} />
                    <Route path="/incidents"      element={<DashboardPage activeTabOverride="queue" />} />
                    <Route path="/evidence"       element={<EvidenceVaultPage />} />
                    <Route path="/patterns"       element={<CrimePatternPage />} />
                    <Route path="/suspects"       element={<SuspectRegistryPage />} />
                    <Route path="/fir"            element={<FIRManagementPage />} />
                    <Route path="/dispatch"       element={<DispatchPage />} />
                    <Route path="/investigate"    element={<InvestigationPage />} />
                    <Route path="/analytics"      element={<AnalyticsPage />} />
                    <Route path="/alerts"         element={<AlertsPage />} />
                    <Route path="/forensics"      element={<ForensicsPage />} />
                    <Route path="/audit"          element={<AuditPage />} />
                    <Route path="/phishing"       element={<PhishingScanner />} />
                    <Route path="/social"         element={<SocialScannerPage />} />
                    <Route path="/training"       element={<TrainingPage />} />
                    <Route path="/mobile-alerts"  element={
                      <MobileAlertsPanel style={{ position: 'absolute', top: 24, right: 24, bottom: 46, width: 460 }} />
                    } />
                    <Route path="*" element={<Navigate to="/dashboard" replace />} />
                  </Routes>
                </HUDLayout>
              </ProtectedRoute>
            }
          />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
