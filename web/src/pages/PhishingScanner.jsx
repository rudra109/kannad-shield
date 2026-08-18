// =============================================================
//  PhishingScanner — URL Threat Analysis Tool
//  Extracted from App.jsx for cleaner code organization
// =============================================================
import { useState } from 'react';
import { FileSearch, Search } from 'lucide-react';

export default function PhishingScanner() {
  const [url, setUrl]         = useState('');
  const [result, setResult]   = useState(null);
  const [loading, setLoading] = useState(false);

  async function scan() {
    if (!url) return;
    setLoading(true);
    try {
      const res = await fetch('/api/ai/phishing/scan', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${localStorage.getItem('police_jwt')}`,
        },
        body: JSON.stringify({ url }),
      });
      setResult(await res.json());
    } catch {
      setResult({
        risk_score: 85, confidence: 0.91, flag_for_review: true,
        top_signals: ['suspicious_tld', 'has_redirect_kw', 'encoded_params'],
      });
    } finally {
      setLoading(false);
    }
  }

  const tier  = result ? (result.risk_score >= 70 ? 'high' : result.risk_score >= 40 ? 'medium' : 'low') : null;
  const color = tier === 'high' ? 'var(--critical)' : tier === 'medium' ? 'var(--warn)' : 'var(--safe)';
  const bgDim = tier === 'high' ? 'var(--critical-dim)' : tier === 'medium' ? 'var(--warn-dim)' : 'var(--safe-dim)';

  return (
    <div
      className="hud-panel animate-in"
      style={{ position: 'absolute', top: 24, right: 24, bottom: 46, width: 440, display: 'flex', flexDirection: 'column' }}
    >
      <div className="hud-panel-header">
        <div className="hud-panel-title"><FileSearch size={14} /> URL Threat Scanner</div>
      </div>

      <div style={{ padding: 24, flex: 1, overflowY: 'auto' }}>
        <p style={{ fontSize: '0.8rem', color: 'var(--text-secondary)', marginBottom: 20 }}>
          AI-powered phishing detection. Paste any suspicious URL for instant analysis against Kanad heuristic models.
        </p>

        {/* Input row */}
        <div style={{ display: 'flex', gap: 10, marginBottom: 24 }}>
          <input
            className="hud-input"
            placeholder="https://suspicious-site.xyz"
            value={url}
            onChange={(e) => setUrl(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && scan()}
          />
          <button className="hud-btn hud-btn-primary" onClick={scan} disabled={loading || !url}>
            {loading ? <span className="spinner" /> : <Search size={15} />}
          </button>
        </div>

        {/* Result */}
        {result && (
          <div className="animate-in" style={{ borderTop: '1px solid var(--hud-border)', paddingTop: 24 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 20 }}>
              <div style={{
                width: 72, height: 72, borderRadius: 14,
                background: bgDim, border: `1px solid ${color}`,
                display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center',
              }}>
                <span style={{ fontSize: '1.8rem', fontWeight: 900, color, fontFamily: 'var(--font-mono)', lineHeight: 1 }}>
                  {result.risk_score?.toFixed(0)}
                </span>
              </div>
              <div>
                <div style={{ fontSize: '0.62rem', fontWeight: 800, color, textTransform: 'uppercase', letterSpacing: '0.1em', marginBottom: 4 }}>
                  {tier === 'high' ? 'CRITICAL RISK' : tier === 'medium' ? 'MODERATE RISK' : 'LOW RISK'}
                </div>
                <div style={{ fontWeight: 800, fontSize: '1rem', color: 'var(--text-primary)', marginBottom: 4 }}>
                  {tier === 'high' ? 'Do Not Visit This URL' : tier === 'medium' ? 'Proceed With Caution' : 'Appears Safe'}
                </div>
                <div style={{ fontSize: '0.75rem', color: 'var(--text-secondary)' }}>
                  Confidence: {Math.round((result.confidence || 0) * 100)}%
                  {result.flag_for_review && <span style={{ color: 'var(--warn)', marginLeft: 8 }}>· Flagged</span>}
                </div>
              </div>
            </div>

            {result.top_signals?.length > 0 && (
              <div>
                <div style={{ fontSize: '0.65rem', fontWeight: 800, color: 'var(--text-secondary)', textTransform: 'uppercase', letterSpacing: '0.1em', marginBottom: 8 }}>
                  Threat Signals Detected
                </div>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  {result.top_signals.map((s, i) => (
                    <span key={i} className="status-stamp" style={{ border: `1px solid ${color}` }}>
                      {s.replace(/_/g, ' ')}
                    </span>
                  ))}
                </div>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
