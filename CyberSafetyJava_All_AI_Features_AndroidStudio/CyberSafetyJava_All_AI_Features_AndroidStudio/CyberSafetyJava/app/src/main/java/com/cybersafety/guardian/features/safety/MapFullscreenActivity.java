package com.cybersafety.guardian.features.safety;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Ui;
import java.util.Locale;

/**
 * MapFullscreenActivity — shows the Leaflet map taking the full screen.
 * A small overlay close button sits in the top-left corner.
 * Subscribes to location updates to keep the map centered.
 */
public class MapFullscreenActivity extends BaseActivity implements LocationListener {

    private WebView webView;
    private LocationManager locationManager;
    private double currentLat = 23.0225;
    private double currentLng = 72.5714;
    private float currentAcc = 100.0f;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        // Immersive full-screen flags
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.BLACK);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        // Root = FrameLayout so we can overlay the close button on top of the map
        android.widget.FrameLayout root = new android.widget.FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        // WebView — full screen
        webView = new WebView(this);
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setBuiltInZoomControls(false);
        webView.getSettings().setDisplayZoomControls(false);
        webView.getSettings().setSupportZoom(true);
        webView.getSettings().setUseWideViewPort(true);
        webView.getSettings().setLoadWithOverviewMode(true);
        webView.getSettings().setUserAgentString(
                "CyberShieldSafetyApp/1.0 (com.cybersafety.guardian; mobile)");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                view.evaluateJavascript(String.format(Locale.US, "javascript:setLocation(%.6f, %.6f, %.1f)", currentLat, currentLng, currentAcc), null);
            }
        });
        webView.setWebChromeClient(new android.webkit.WebChromeClient());
        webView.setBackgroundColor(0xFFEAF0F7);
        webView.loadDataWithBaseURL(
                "https://appassets.android.invalid",
                RiskMapActivity.MAP_HTML, "text/html", "UTF-8", null);

        root.addView(webView, new android.widget.FrameLayout.LayoutParams(-1, -1));

        // Close / exit fullscreen button — top-left overlay
        TextView closeBtn = new TextView(this);
        closeBtn.setText(getString(R.string.map_exit_fullscreen));
        closeBtn.setTextColor(Color.WHITE);
        closeBtn.setTextSize(14);
        closeBtn.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        closeBtn.setBackground(Ui.round(
                Color.argb(180, 7, 17, 31), Ui.dp(this, 20),
                Color.TRANSPARENT, 0));
        closeBtn.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        closeBtn.setOnClickListener(v -> finish());

        android.widget.FrameLayout.LayoutParams closeBtnParams =
                new android.widget.FrameLayout.LayoutParams(-2, -2);
        closeBtnParams.topMargin  = Ui.dp(this, 20);
        closeBtnParams.leftMargin = Ui.dp(this, 16);
        root.addView(closeBtn, closeBtnParams);

        setContentView(root);
    }

    private void startLocationUpdates() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            // If permissions were denied, show default zone
            webView.post(() -> webView.evaluateJavascript("javascript:setLocation(23.0225, 72.5714, 150.0)", null));
            return;
        }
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

    @Override
    protected void onResume() {
        super.onResume();
        startLocationUpdates();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopLocationUpdates();
    }

    @Override
    public void onLocationChanged(Location loc) {
        currentLat = loc.getLatitude();
        currentLng = loc.getLongitude();
        currentAcc = loc.getAccuracy();
        webView.post(() -> webView.evaluateJavascript(
            String.format(Locale.US, "javascript:setLocation(%.6f, %.6f, %.1f)", currentLat, currentLng, currentAcc), null));
    }

    @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
    @Override public void onProviderEnabled(String provider) {}
    @Override public void onProviderDisabled(String provider) {}

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN |
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }
}
