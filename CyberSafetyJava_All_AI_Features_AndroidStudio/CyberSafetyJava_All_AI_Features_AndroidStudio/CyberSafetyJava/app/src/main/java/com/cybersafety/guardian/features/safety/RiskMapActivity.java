package com.cybersafety.guardian.features.safety;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Nav;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.features.scan.ExposureScannerActivity;
import com.cybersafety.guardian.features.scan.LinkScannerActivity;
import java.util.Locale;

public class RiskMapActivity extends BaseActivity implements LocationListener {
    private WebView webView;
    private TextView locationTextView;
    private LocationManager locationManager;
    private EditText searchInput;
    private double currentLat = 23.0225;
    private double currentLng = 72.5714;
    private float currentAcc = 100.0f;

    // Map HTML — public so MapFullscreenActivity can reuse it without duplication
    public static final String MAP_HTML =
        "<!DOCTYPE html>\n" +
        "<html>\n" +
        "<head>\n" +
        "    <meta name='viewport' content='width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes' />\n" +
        "    <link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css' />\n" +
        "    <script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>\n" +
        "    <style>\n" +
        "        * { box-sizing: border-box; }\n" +
        "        body { margin: 0; padding: 0; background-color: #EAF0F7; }\n" +
        "        html, body { height: 100%; }\n" +
        "        #map { height: 100%; width: 100%; position: absolute; top: 0; left: 0; }\n" +
        "        .leaflet-control-attribution { display: none !important; }\n" +
        "\n" +
        "        /* Pulsing user locator dot */\n" +
        "        .pulse-marker {\n" +
        "            background: #2D68C4;\n" +
        "            border: 2px solid #FFFFFF;\n" +
        "            border-radius: 50%;\n" +
        "            height: 16px;\n" +
        "            width: 16px;\n" +
        "            box-shadow: 0 0 0 0 rgba(45, 104, 196, 0.7);\n" +
        "            animation: pulse 1.8s infinite;\n" +
        "        }\n" +
        "        @keyframes pulse {\n" +
        "            0% { transform: scale(0.9); box-shadow: 0 0 0 0 rgba(45, 104, 196, 0.7); }\n" +
        "            70% { transform: scale(1); box-shadow: 0 0 0 14px rgba(45, 104, 196, 0); }\n" +
        "            100% { transform: scale(0.9); box-shadow: 0 0 0 0 rgba(45, 104, 196, 0); }\n" +
        "        }\n" +
        "\n" +
        "        /* Recenter button — bottom right */\n" +
        "        #recenter-btn {\n" +
        "            position: absolute;\n" +
        "            bottom: 16px;\n" +
        "            right: 14px;\n" +
        "            z-index: 1000;\n" +
        "            background: white;\n" +
        "            border-radius: 50%;\n" +
        "            width: 40px;\n" +
        "            height: 40px;\n" +
        "            display: flex;\n" +
        "            align-items: center;\n" +
        "            justify-content: center;\n" +
        "            box-shadow: 0 2px 8px rgba(0,0,0,0.18);\n" +
        "            font-size: 20px;\n" +
        "            color: #102034;\n" +
        "            cursor: pointer;\n" +
        "            border: 1px solid #E4E9F1;\n" +
        "            user-select: none;\n" +
        "            -webkit-user-select: none;\n" +
        "        }\n" +
        "        #recenter-btn:active { background: #F0F4F8; }\n" +
        "\n" +
        "        /* Smaller, cleaner zoom buttons */\n" +
        "        .leaflet-control-zoom {\n" +
        "            border: 1px solid #E4E9F1 !important;\n" +
        "            border-radius: 10px !important;\n" +
        "            overflow: hidden;\n" +
        "            box-shadow: 0 2px 8px rgba(0,0,0,0.12) !important;\n" +
        "        }\n" +
        "        .leaflet-control-zoom a {\n" +
        "            width: 32px !important;\n" +
        "            height: 32px !important;\n" +
        "            line-height: 32px !important;\n" +
        "            font-size: 16px !important;\n" +
        "            font-weight: bold !important;\n" +
        "            color: #102034 !important;\n" +
        "            background: white !important;\n" +
        "        }\n" +
        "        .leaflet-control-zoom a:hover { background: #F5F7FB !important; }\n" +
        "        .leaflet-control-layers-toggle {\n" +
        "            width: 32px !important;\n" +
        "            height: 32px !important;\n" +
        "        }\n" +
        "    </style>\n" +
        "</head>\n" +
        "<body>\n" +
        "    <div id='map'></div>\n" +
        "    <div id='recenter-btn' onclick='recenterMap()'>⌖</div>\n" +
        "    <script>\n" +
        "        // Enable touch gestures: dragging, pinch-to-zoom\n" +
        "        var map = L.map('map', {\n" +
        "            zoomControl: false,\n" +
        "            dragging: true,\n" +
        "            touchZoom: true,\n" +
        "            scrollWheelZoom: true,\n" +
        "            doubleClickZoom: true,\n" +
        "            tap: true\n" +
        "        }).setView([23.0225, 72.5714], 14);\n" +
        "\n" +
        "        L.DomEvent.disableClickPropagation(document.getElementById('recenter-btn'));\n" +
        "\n" +
        "        // Small zoom control — bottom left\n" +
        "        L.control.zoom({ position: 'bottomleft' }).addTo(map);\n" +
        "\n" +
        "        // Base layers\n" +
        "        var lightLayer = L.tileLayer('https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png', { maxZoom: 19 });\n" +
        "        var satelliteLayer = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', { maxZoom: 19 });\n" +
        "        lightLayer.addTo(map);\n" +
        "\n" +
        "        var baseMaps = { 'Map View': lightLayer, 'Satellite': satelliteLayer };\n" +
        "        L.control.layers(baseMaps, null, { position: 'bottomleft', collapsed: true }).addTo(map);\n" +
        "\n" +
        "        var marker = null, accuracyCircle = null, zonesAdded = false;\n" +
        "        var userLat = 23.0225, userLng = 72.5714;\n" +
        "\n" +
        "        var pulseIcon = L.divIcon({\n" +
        "            className: 'pulse-marker-container',\n" +
        "            html: '<div class=\"pulse-marker\"></div>',\n" +
        "            iconSize: [16, 16],\n" +
        "            iconAnchor: [8, 8]\n" +
        "        });\n" +
        "\n" +
        "        function setLocation(lat, lng, accuracy) {\n" +
        "            userLat = lat; userLng = lng;\n" +
        "            var latlng = [lat, lng];\n" +
        "            if (!zonesAdded) map.setView(latlng, 15);\n" +
        "            if (marker) marker.setLatLng(latlng);\n" +
        "            else marker = L.marker(latlng, { icon: pulseIcon }).addTo(map);\n" +
        "            if (accuracyCircle) accuracyCircle.setLatLng(latlng).setRadius(accuracy);\n" +
        "            else accuracyCircle = L.circle(latlng, { color: '#2D68C4', fillColor: '#2D68C4', fillOpacity: 0.12, radius: accuracy, weight: 1 }).addTo(map);\n" +
        "            if (!zonesAdded) {\n" +
        "                var zones = [\n" +
        "                    { center: [lat+0.003, lng+0.003], radius: 280, color: '#F0445E', label: 'High Risk Area (Discreet Routing Advised)' },\n" +
        "                    { center: [lat-0.003, lng-0.002], radius: 380, color: '#F2A93B', label: 'Medium Risk Area (Heightened Awareness)' },\n" +
        "                    { center: [lat+0.002, lng-0.004], radius: 200, color: '#1AA981', label: 'Safe Gathering Zone (Active Responders Nearby)' }\n" +
        "                ];\n" +
        "                zones.forEach(function(z) {\n" +
        "                    L.circle(z.center, { color: z.color, fillColor: z.color, fillOpacity: 0.38, radius: z.radius, weight: 3 }).addTo(map).bindPopup('<b>' + z.label + '</b>');\n" +
        "                });\n" +
        "                zonesAdded = true;\n" +
        "            }\n" +
        "        }\n" +
        "\n" +
        "        function recenterMap() { map.setView([userLat, userLng], 15); }\n" +
        "\n" +
        "        function searchAddress(q) {\n" +
        "            if (!q || !q.trim()) return;\n" +
        "            fetch('https://nominatim.openstreetmap.org/search?format=json&q=' + encodeURIComponent(q.trim()))\n" +
        "                .then(function(r){ return r.json(); })\n" +
        "                .then(function(data) {\n" +
        "                    if (data && data.length > 0) {\n" +
        "                        var lat = parseFloat(data[0].lat), lng = parseFloat(data[0].lon);\n" +
        "                        map.setView([lat, lng], 15);\n" +
        "                        L.popup().setLatLng([lat, lng]).setContent('<b>' + data[0].display_name + '</b>').openOn(map);\n" +
        "                    } else {\n" +
        "                        L.popup().setLatLng(map.getCenter()).setContent('<b>Location not found</b>').openOn(map);\n" +
        "                    }\n" +
        "                })\n" +
        "                .catch(function(e){\n" +
        "                    L.popup().setLatLng(map.getCenter()).setContent('<b>Search failed. Check connection.</b>').openOn(map);\n" +
        "                });\n" +
        "        }\n" +
        "    </script>\n" +
        "</body>\n" +
        "</html>";

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        // ── Root screen layout ──────────────────────────────────────────────
        LinearLayout screen = Ui.screen(this, getString(R.string.map_title), getString(R.string.map_subtitle));
        LinearLayout c = Ui.contentOf(screen);
        // Remove default padding so map fills full width nicely
        c.setPadding(0, 0, 0, Ui.dp(this, 32));

        // ── Search bar — ABOVE the map (native Android view, no overlap) ────
        LinearLayout searchRow = Ui.row(this);
        searchRow.setBackground(Ui.round(Color.WHITE, Ui.dp(this, 24), Ui.DIVIDER, 1));
        searchRow.setElevation(Ui.dp(this, 3));
        LinearLayout.LayoutParams srParams = new LinearLayout.LayoutParams(-1, -2);
        srParams.setMargins(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 6));
        searchRow.setLayoutParams(srParams);
        searchRow.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);

        searchInput = new EditText(this);
        searchInput.setHint(getString(R.string.map_search_hint));
        searchInput.setTextSize(14);
        searchInput.setTextColor(Ui.TEXT);
        searchInput.setHintTextColor(Ui.MUTED);
        searchInput.setBackground(null);
        searchInput.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12));
        searchInput.setSingleLine(true);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                triggerSearch();
                return true;
            }
            return false;
        });

        TextView searchIcon = Ui.text(this, "⌕", 22, Ui.PRIMARY, true);
        searchIcon.setGravity(Gravity.CENTER);
        searchIcon.setPadding(0, 0, Ui.dp(this, 10), 0);
        searchIcon.setOnClickListener(v -> triggerSearch());

        searchRow.addView(searchInput, new LinearLayout.LayoutParams(0, -2, 1));
        searchRow.addView(searchIcon, new LinearLayout.LayoutParams(-2, Ui.dp(this, 48)));
        c.addView(searchRow);

        // ── WebView map — below the search bar, no overlap ──────────────────
        webView = new WebView(this);
        webView.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null); // GPU accelerated
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setDatabaseEnabled(true);
        webView.getSettings().setBuiltInZoomControls(false);   // hide native zoom UI
        webView.getSettings().setDisplayZoomControls(false);
        webView.getSettings().setSupportZoom(true);
        webView.getSettings().setUseWideViewPort(true);
        webView.getSettings().setLoadWithOverviewMode(true);
        webView.getSettings().setUserAgentString("CyberShieldSafetyApp/1.0 (com.cybersafety.guardian; mobile)");
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new android.webkit.WebChromeClient());
        webView.setBackgroundColor(0xFFEAF0F7);
        webView.loadDataWithBaseURL("https://appassets.android.invalid", MAP_HTML, "text/html", "UTF-8", null);

        // Map height = 75 % of screen height
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int mapH    = (int) (screenH * 0.75f);

        // Map container — rounded card, no inner padding
        LinearLayout mapCard = new LinearLayout(this);
        mapCard.setOrientation(LinearLayout.VERTICAL);
        mapCard.setBackground(Ui.round(Color.WHITE, Ui.dp(this, 18), Ui.DIVIDER, 1));
        mapCard.setClipToOutline(true);
        mapCard.setElevation(Ui.dp(this, 2));
        LinearLayout.LayoutParams mapCardParams = new LinearLayout.LayoutParams(-1, -2);
        mapCardParams.setMargins(Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 14), 0);
        mapCard.setLayoutParams(mapCardParams);
        mapCard.addView(webView, new LinearLayout.LayoutParams(-1, mapH));
        c.addView(mapCard);

        // Fullscreen button row — sits below map card, above legend
        LinearLayout fsRow = Ui.row(this);
        LinearLayout.LayoutParams fsRowP = new LinearLayout.LayoutParams(-1, -2);
        fsRowP.setMargins(Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 4));
        fsRow.setLayoutParams(fsRowP);
        fsRow.setGravity(android.view.Gravity.END);
        TextView fsBtn = Ui.text(this, "⛶  Full screen map", 13, Ui.PRIMARY, true);
        fsBtn.setBackground(Ui.round(
                android.graphics.Color.argb(20, 108, 99, 255), Ui.dp(this, 20),
                Ui.PRIMARY, 1));
        fsBtn.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        fsBtn.setText(getString(R.string.map_fullscreen));
        fsBtn.setOnClickListener(v -> {
            Intent fsIntent = new Intent(this, MapFullscreenActivity.class);
            startActivity(fsIntent);
        });
        fsRow.addView(fsBtn);
        c.addView(fsRow);


        // ── Legend card ──────────────────────────────────────────────────────
        LinearLayout legend = buildPaddedCard();
        legend.addView(Ui.keyValue(this, getString(R.string.map_legend_low), getString(R.string.map_legend_low_sub)));
        legend.addView(Ui.keyValue(this, getString(R.string.map_legend_medium), getString(R.string.map_legend_medium_sub)));
        legend.addView(Ui.keyValue(this, getString(R.string.map_legend_high), getString(R.string.map_legend_high_sub)));
        c.addView(legend);

        // ── Advisory card ────────────────────────────────────────────────────
        LinearLayout advisory = buildPaddedCard();
        locationTextView = Ui.text(this, getString(R.string.map_acquiring), 13, Ui.MUTED, false);
        locationTextView.setPadding(0, 0, 0, Ui.dp(this, 8));
        advisory.addView(locationTextView);
        advisory.addView(Ui.text(this, getString(R.string.map_area_status), 16, Ui.WARNING, true));
        advisory.addView(Ui.caption(this, getString(R.string.map_status_note)));
        c.addView(advisory);

        // ── Quick action cards ───────────────────────────────────────────────
        LinearLayout scanLink = buildActionCardPadded("⌕", getString(R.string.action_scan_link), getString(R.string.action_scan_link_sub), Ui.WARNING, v -> Nav.open(this, LinkScannerActivity.class));
        LinearLayout exposure = buildActionCardPadded("◎", getString(R.string.privacy_consent), getString(R.string.privacy_consent_sub), Ui.PRIMARY, v -> Nav.open(this, ExposureScannerActivity.class));
        LinearLayout awareness = buildActionCardPadded("✓", getString(R.string.action_awareness), getString(R.string.action_awareness_sub), Ui.SUCCESS, v -> Nav.open(this, AwarenessActivity.class));
        c.addView(scanLink);
        c.addView(exposure);
        c.addView(awareness);

        setContentView(screen);
        checkLocationPermission();
    }

    private void triggerSearch() {
        String query = searchInput.getText().toString().trim();
        if (query.isEmpty()) return;
        // Hide keyboard
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
        // Call JS search function
        String safeQuery = query.replace("'", "\\'");
        webView.post(() -> webView.evaluateJavascript(
            "javascript:searchAddress('" + safeQuery + "')", null));
    }

    /** Card with horizontal padding for full-width look */
    private LinearLayout buildPaddedCard() {
        LinearLayout card = Ui.card(this);
        LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) card.getLayoutParams();
        p.setMargins(Ui.dp(this, 14), Ui.dp(this, 5), Ui.dp(this, 14), Ui.dp(this, 5));
        card.setLayoutParams(p);
        return card;
    }

    /** Action card with corrected horizontal margin */
    private LinearLayout buildActionCardPadded(String icon, String title, String subtitle, int accent, android.view.View.OnClickListener listener) {
        LinearLayout card = Ui.actionCard(this, icon, title, subtitle, accent, listener);
        LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) card.getLayoutParams();
        p.setMargins(Ui.dp(this, 14), Ui.dp(this, 5), Ui.dp(this, 14), Ui.dp(this, 5));
        card.setLayoutParams(p);
        return card;
    }

    // ── Location handling ────────────────────────────────────────────────────

    private void checkLocationPermission() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 201);
        } else {
            startLocationUpdates();
        }
    }

    private void startLocationUpdates() {
        try {
            Location last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (last == null) last = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (last != null) onLocationChanged(last);
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000, 1.0f, this);
            locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2000, 1.0f, this);
        } catch (SecurityException ignored) {}
    }

    private void stopLocationUpdates() {
        try { locationManager.removeUpdates(this); } catch (Exception ignored) {}
    }

    @Override protected void onResume() {
        super.onResume();
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates();
        }
    }

    @Override protected void onPause() {
        super.onPause();
        stopLocationUpdates();
    }

    @Override public void onLocationChanged(Location loc) {
        currentLat = loc.getLatitude();
        currentLng = loc.getLongitude();
        currentAcc = loc.getAccuracy();
        String coords = String.format(Locale.US, "GPS Coordinate: %.5f, %.5f (±%.0fm)", currentLat, currentLng, currentAcc);
        locationTextView.setText(coords);
        locationTextView.setTextColor(Ui.TEXT);
        webView.post(() -> webView.evaluateJavascript(
            String.format(Locale.US, "javascript:setLocation(%.6f, %.6f, %.1f)", currentLat, currentLng, currentAcc), null));
    }

    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
    @Override public void onProviderEnabled(String provider) {}
    @Override public void onProviderDisabled(String provider) {}

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 201 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates();
        } else {
            locationTextView.setText("Location access disabled. Showing default safe zone.");
            locationTextView.setTextColor(Ui.DANGER);
            webView.post(() -> webView.evaluateJavascript("javascript:setLocation(23.0225, 72.5714, 150.0)", null));
        }
    }
}
