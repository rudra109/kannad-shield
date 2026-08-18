// =============================================================
//  SocialScannerPage — Social Media Exposure Analysis Tool
//  Extracted from App.jsx for cleaner code organization
// =============================================================
import { useState } from 'react';
import { UserSearch, Activity } from 'lucide-react';

const CHECKS = [
  { key: 'phone_visible',               label: 'Phone number is public' },
  { key: 'address_or_location_tagged',  label: 'Location or address tagged' },
  { key: 'school_or_workplace_visible', label: 'Workplace or school visible' },
  { key: 'friends_list_public',         label: 'Friends list is public' },
];

export default function SocialScannerPage() {
  const [profileData, setProfileData] = useState({
    phone_visible: false,
    address_or_location_tagged: false,
    school_or_workplace_visible: false,
    friends_list_public: false,
    photo_reverse_search_hits: 0,
  });
  const [result, setResult]   = useState(null);
  const [loading, setLoading] = useState(false);

  async function scan() {
    setLoading(true);
    try {
      const res = await fetch('/api/ai/social/scan', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${localStorage.getItem('police_jwt')}`,
        },
        body: JSON.stringify(profileData),
      });
      setResult(await res.json());
    } catch {
      const score =
        (profileData.phone_visible ? 25 : 0) +
        (profileData.address_or_location_tagged ? 30 : 0) +
        (profileData.school_or_workplace_visible ? 15 : 0) +
        (profileData.friends_list_public ? 10 : 0) +
        profileData.photo_reverse_search_hits * 2;
      setResult({
        privacy_exposure_score: Math.min(score, 100),
        recommendations: [
          'Enable strict privacy settings on all platforms',
          'Remove location tags from public posts',
          'Set profile to private',
        ],
      });
    } finally {
      setLoading(false);
    }
  }

  function toggle(key, checked) {
    setProfileData((p) => ({ ...p, [key]: checked }));
  }

  const score = result?.privacy_exposure_score || 0;
  const tier  = score >= 60 ? 'high' : score >= 30 ? 'medium' : 'low';
  const color = tier === 'high' ? 'var(--critical)' : tier === 'medium' ? 'var(--warn)' : 'var(--safe)';

  return (
    <div
      className="hud-panel animate-in"
      style={{ position: 'absolute', top: 24, right: 24, bottom: 46, width: 440, display: 'flex', flexDirection: 'column' }}
    >
      <div className="hud-panel-header">
        <div className="hud-panel-title"><UserSearch size={14} /> Social Exposure Scan</div>
      </div>

      <div style={{ padding: 24, flex: 1, overflowY: 'auto' }}>
        <p style={{ fontSize: '0.8rem', color: 'var(--text-secondary)', marginBottom: 20 }}>
          Analyse a public profile for privacy exposure risks and vulnerabilities.
        </p>

        {/* Checkboxes */}
        {CHECKS.map((item) => (
          <label
            key={item.key}
            style={{
              display: 'flex', alignItems: 'center', gap: 12, marginBottom: 12, cursor: 'pointer',
              padding: '12px 14px', borderRadius: 8,
              background: profileData[item.key] ? 'var(--critical-dim)' : 'rgba(0,0,0,0.04)',
              border: `1px solid ${profileData[item.key] ? 'rgba(239,68,68,0.4)' : 'var(--hud-border)'}`,
              transition: 'all 0.15s',
            }}
          >
            <input
              type="checkbox"
              checked={profileData[item.key]}
              onChange={(e) => toggle(item.key, e.target.checked)}
              style={{ accentColor: 'var(--critical)', width: 16, height: 16 }}
            />
            <span style={{
              fontSize: '0.8rem', fontWeight: 600,
              color: profileData[item.key] ? 'var(--critical)' : 'var(--text-secondary)',
            }}>
              {item.label}
            </span>
          </label>
        ))}

        {/* Numeric input */}
        <div style={{ marginTop: 12, marginBottom: 20 }}>
          <label style={{ display: 'block', fontSize: '0.75rem', fontWeight: 700, color: 'var(--text-secondary)', marginBottom: 8 }}>
            Photo reverse-search hits (0–10)
          </label>
          <input
            type="number"
            className="hud-input"
            min={0}
            max={10}
            value={profileData.photo_reverse_search_hits}
            onChange={(e) => setProfileData((p) => ({ ...p, photo_reverse_search_hits: parseInt(e.target.value) || 0 }))}
          />
        </div>

        <button className="hud-btn hud-btn-primary" style={{ width: '100%' }} onClick={scan} disabled={loading}>
          {loading ? <span className="spinner" /> : <><Activity size={15} /> Run Analysis</>}
        </button>

        {/* Result */}
        {result && (
          <div className="animate-in" style={{ borderTop: '1px solid var(--hud-border)', paddingTop: 24, marginTop: 24 }}>
            <div style={{ textAlign: 'center', marginBottom: 24 }}>
              <div style={{ fontSize: '4rem', fontWeight: 900, color, fontFamily: 'var(--font-mono)', lineHeight: 1 }}>
                {score}
              </div>
              <div style={{ fontSize: '0.68rem', color, fontWeight: 800, textTransform: 'uppercase', letterSpacing: '0.1em', marginTop: 8 }}>
                {tier === 'high' ? 'HIGH EXPOSURE RISK' : tier === 'medium' ? 'MODERATE RISK' : 'LOW EXPOSURE'}
              </div>
            </div>

            {result.recommendations?.length > 0 && (
              <div>
                <div style={{ fontSize: '0.65rem', fontWeight: 800, color: 'var(--text-secondary)', textTransform: 'uppercase', letterSpacing: '0.1em', marginBottom: 12 }}>
                  Recommendations
                </div>
                {result.recommendations.map((r, i) => (
                  <div key={i} style={{ display: 'flex', gap: 10, padding: '8px 0', borderBottom: '1px solid rgba(0,0,0,0.06)', fontSize: '0.8rem', color: 'var(--text-secondary)' }}>
                    <span style={{ color: 'var(--accent)', fontWeight: 800 }}>→</span> {r}
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
