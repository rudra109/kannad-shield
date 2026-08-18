// =============================================================
//  HUDMetrics — Top-Left Floating Stats Widget
//  Extracted from App.jsx for cleaner code organization
// =============================================================
import { ShieldAlert } from 'lucide-react';

export default function HUDMetrics({ stats }) {
  const openClass     = (stats?.open || 0) > 10 ? 'critical' : (stats?.open || 0) > 0 ? 'warn' : 'safe';
  const criticalClass = (stats?.high || 0) > 5  ? 'critical' : 'warn';

  return (
    <div className="hud-metrics-widget animate-in">
      {/* Brand Header */}
      <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 8, paddingLeft: 4 }}>
        <div style={{
          width: 32, height: 32, borderRadius: 8,
          background: 'var(--hud-panel)', border: '1px solid var(--hud-border)',
          display: 'flex', alignItems: 'center', justifyContent: 'center',
        }}>
          <ShieldAlert size={16} color="var(--text-primary)" />
        </div>
        <div>
          <div style={{ fontSize: '0.85rem', fontWeight: 900, letterSpacing: '0.05em' }}>
            KANAD S.H.I.E.L.D.
          </div>
          <div style={{ fontSize: '0.65rem', color: 'var(--text-secondary)', textTransform: 'uppercase', letterSpacing: '0.1em' }}>
            Ahmedabad Cyber Command
          </div>
        </div>
      </div>

      {/* Metrics Grid */}
      <div className="hud-metrics-grid">
        <div className="hud-metric-card">
          <div className="hud-metric-label" style={{ color: 'var(--critical)' }}>Open Incidents</div>
          <div className={`hud-metric-value ${openClass}`}>{stats?.open ?? '10'}</div>
        </div>

        <div className="hud-metric-card">
          <div className="hud-metric-label" style={{ color: 'var(--warn)' }}>Critical Risk</div>
          <div className={`hud-metric-value ${criticalClass}`}>{stats?.high ?? '9'}</div>
        </div>

        <div className="hud-metric-card">
          <div className="hud-metric-label" style={{ color: 'var(--safe)' }}>Resolved Today</div>
          <div className="hud-metric-value safe">{stats?.resolved ?? '4'}</div>
        </div>

        <div className="hud-metric-card">
          <div className="hud-metric-label" style={{ color: 'var(--accent)' }}>Escalated to FIR</div>
          <div className="hud-metric-value">{stats?.escalated ?? '3'}</div>
        </div>

        <div className="hud-metric-card">
          <div className="hud-metric-label">Cyber Crime Reports</div>
          <div className="hud-metric-value">{stats?.reports ?? '245'}</div>
        </div>

        <div className="hud-metric-card">
          <div className="hud-metric-label">Evidence Uploaded</div>
          <div className="hud-metric-value">{stats?.evidence ?? '156'}</div>
        </div>

        <div className="hud-metric-card">
          <div className="hud-metric-label">Avg Resp. Time</div>
          <div className="hud-metric-value" style={{ fontSize: '1.2rem', marginTop: 'auto' }}>
            {stats?.avg_resp_time ?? '4m 32s'}
          </div>
        </div>

        <div className="hud-metric-card">
          <div className="hud-metric-label">Convict. Rate</div>
          <div className="hud-metric-value safe" style={{ fontSize: '1.2rem', marginTop: 'auto' }}>
            {stats?.convict_rate ?? '78%'}
          </div>
        </div>
      </div>
    </div>
  );
}
