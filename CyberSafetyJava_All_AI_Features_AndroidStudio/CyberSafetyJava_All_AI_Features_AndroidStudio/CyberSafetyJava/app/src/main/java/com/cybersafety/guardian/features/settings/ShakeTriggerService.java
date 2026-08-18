package com.cybersafety.guardian.features.settings;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.IBinder;
import android.os.SystemClock;
import com.cybersafety.guardian.CyberSafetyApp;
import com.cybersafety.guardian.core.AppPrefs;
import com.cybersafety.guardian.features.sos.SosActivity;

public class ShakeTriggerService extends Service implements SensorEventListener {
    private SensorManager sm;private long lastShake=0;private int hits=0;
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(android.os.Build.VERSION.SDK_INT >= 34){
            startForeground(4202,notification(),android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        }else{
            startForeground(4202,notification());
        }
        sm=(SensorManager)getSystemService(SENSOR_SERVICE);Sensor a=sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);if(a!=null)sm.registerListener(this,a,SensorManager.SENSOR_DELAY_UI);return START_STICKY;
    }
    private Notification notification(){Intent open=new Intent(this,VoiceTriggerActivity.class);PendingIntent pi=PendingIntent.getActivity(this,2,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);return new Notification.Builder(this,CyberSafetyApp.CHANNEL_STATUS).setSmallIcon(com.cybersafety.guardian.R.drawable.ic_shield).setContentTitle("Shake SOS armed").setContentText("Intentional repeated shake pattern detection is active").setOngoing(true).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(pi).build();}
    @Override public void onSensorChanged(SensorEvent e){
        float x=e.values[0],y=e.values[1],z=e.values[2];
        float g=(float)Math.sqrt(x*x+y*y+z*z)/SensorManager.GRAVITY_EARTH;
        long now=SystemClock.elapsedRealtime();
        if(g>2.65f){
            if(now-lastShake<900)hits++;else hits=1;
            lastShake=now;
            if(hits>=3&&AppPrefs.shakeEnabled(this)){
                hits=0;
                // Module 5 Integration: Start IEECS collection instantly in the background
                com.cybersafety.guardian.ieecs.EmergencyTriggerManager.getInstance().handleTrigger(this, "shake", "USER_PREF", "DEVICE_ID", null);
                
                Intent i=new Intent(this,SosActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                i.putExtra("silent",AppPrefs.silentShake(this));
                i.putExtra("source","shake");
                startActivity(i);
            }
        }
    }
    @Override public void onAccuracyChanged(Sensor sensor,int accuracy){}
    @Override public void onDestroy(){if(sm!=null)sm.unregisterListener(this);super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
