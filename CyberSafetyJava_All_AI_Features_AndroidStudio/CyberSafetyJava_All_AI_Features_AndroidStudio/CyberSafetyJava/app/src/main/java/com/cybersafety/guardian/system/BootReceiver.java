package com.cybersafety.guardian.system;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.cybersafety.guardian.core.AppPrefs;
import com.cybersafety.guardian.features.settings.ShakeTriggerService;
import com.cybersafety.guardian.features.sos.EmergencyLocationService;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){OfflineSyncJobService.schedule(c);if(AppPrefs.shakeEnabled(c)){try{c.startForegroundService(new Intent(c,ShakeTriggerService.class));}catch(Exception ignored){}}if(AppPrefs.activeIncident(c)){Intent svc=new Intent(c,EmergencyLocationService.class);svc.putExtra("incident_id",AppPrefs.activeIncidentId(c));try{c.startForegroundService(svc);}catch(Exception ignored){}}}
}
