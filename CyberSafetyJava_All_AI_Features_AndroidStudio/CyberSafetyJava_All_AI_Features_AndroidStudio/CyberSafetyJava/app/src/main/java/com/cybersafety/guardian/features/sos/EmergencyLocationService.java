package com.cybersafety.guardian.features.sos;

import android.Manifest;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.IBinder;
import android.os.Looper;
import com.cybersafety.guardian.CyberSafetyApp;
import com.cybersafety.guardian.MainActivity;
import com.cybersafety.guardian.core.AppPrefs;
import com.cybersafety.guardian.data.OfflineQueue;
import java.util.Locale;

public class EmergencyLocationService extends Service implements LocationListener {
    private LocationManager manager;private String incidentId="";private okhttp3.WebSocket webSocket;
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        if(intent!=null)incidentId=intent.getStringExtra("incident_id");
        if(incidentId!=null && !incidentId.isEmpty()) {
            com.cybersafety.guardian.core.ApiClient.getAuthToken(new com.cybersafety.guardian.core.ApiClient.TokenCallback() {
                @Override public void onToken(String token) {
                    webSocket = com.cybersafety.guardian.core.ApiClient.createSosWebSocket(incidentId, token, new okhttp3.WebSocketListener() {
                        @Override public void onOpen(okhttp3.WebSocket webSocket, okhttp3.Response response) {
                            android.util.Log.d("LocationWS", "Connected to WS");
                        }
                        @Override public void onFailure(okhttp3.WebSocket webSocket, Throwable t, okhttp3.Response response) {
                            android.util.Log.e("LocationWS", "WS Error", t);
                        }
                    });
                }
                @Override public void onError(Exception e) {
                    android.util.Log.e("LocationWS", "Auth Error", e);
                }
            });
        }
        boolean silent=intent!=null&&intent.getBooleanExtra("silent",false);
        if(android.os.Build.VERSION.SDK_INT >= 34){
            int type = android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
            if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                type = android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;
            }
            try {
                startForeground(4101, notification(silent), type);
            } catch (SecurityException e) {
                // Fallback for background launches without background-location permission
                int safeType = android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
                if (checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    safeType = android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;
                }
                try {
                    startForeground(4101, notification(silent), safeType);
                } catch (SecurityException ex) {
                    startForeground(4101, notification(silent), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
                }
            }
        }else{
            startForeground(4101,notification(silent));
        }
        startTracking();return START_STICKY;
    }
    private Notification notification(boolean silent){Intent open=new Intent(this,MainActivity.class);PendingIntent pi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);return new Notification.Builder(this,CyberSafetyApp.CHANNEL_EMERGENCY).setSmallIcon(com.cybersafety.guardian.R.drawable.ic_shield).setContentTitle(silent?"Safety service active":"Emergency tracking active").setContentText(silent?"Protected background session":"Location updates are being protected and synchronized").setOngoing(true).setCategory(Notification.CATEGORY_SERVICE).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(pi).build();}
    private void startTracking(){manager=(LocationManager)getSystemService(LOCATION_SERVICE);if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){AppPrefs.setLastLocation(this,"Location permission unavailable");return;}try{manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,8000,8,this,Looper.getMainLooper());manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,12000,20,this,Looper.getMainLooper());Location last=manager.getLastKnownLocation(LocationManager.GPS_PROVIDER);if(last!=null)onLocationChanged(last);}catch(Exception e){AppPrefs.setLastLocation(this,"Location provider unavailable");}}
    @Override public void onLocationChanged(Location l){
        String value=String.format(Locale.US,"%.5f, %.5f (±%.0fm)",l.getLatitude(),l.getLongitude(),l.hasAccuracy()?l.getAccuracy():0);
        AppPrefs.setLastLocation(this,value);
        new OfflineQueue(this).enqueue("LOCATION_POINT","{\"incidentId\":\""+incidentId+"\",\"lat\":"+l.getLatitude()+",\"lng\":"+l.getLongitude()+",\"accuracy\":"+l.getAccuracy()+"}");
        if (webSocket != null) {
            try {
                org.json.JSONObject msg = new org.json.JSONObject();
                msg.put("type", "location_update");
                msg.put("incidentId", incidentId);
                msg.put("lat", l.getLatitude());
                msg.put("lng", l.getLongitude());
                msg.put("ts", System.currentTimeMillis());
                webSocket.send(msg.toString());
            } catch (Exception ignored) {}
        }
    }
    @Override public void onDestroy(){
        if(manager!=null)try{manager.removeUpdates(this);}catch(Exception ignored){}
        if(webSocket!=null) webSocket.close(1000, "Service destroyed");
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return null;}
}
