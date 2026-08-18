package com.cybersafety.guardian.features.sos;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.AppPrefs;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Nav;
import com.cybersafety.guardian.core.NetworkUtils;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.data.Incident;
import com.cybersafety.guardian.data.IncidentRepository;
import com.cybersafety.guardian.data.OfflineQueue;
import com.cybersafety.guardian.features.incidents.IncidentDetailActivity;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SosActivity extends BaseActivity {
    private boolean silent;
    private String source;
    private TextView title,status,countdown;
    private LinearLayout content;
    private CountDownTimer timer;
    private Incident incident;

    @Override protected void onCreate(Bundle state){super.onCreate(state);silent=getIntent().getBooleanExtra("silent",false);source=getIntent().getStringExtra("source");if(source==null)source="app_button";showPreparing();}
    private void showPreparing(){
        LinearLayout root=Ui.column(this);root.setPadding(Ui.dp(this,24),Ui.dp(this,32),Ui.dp(this,24),Ui.dp(this,30));root.setGravity(Gravity.CENTER);root.setBackground(Ui.gradient(silent?0xFF0A1422:0xFF4B1020,silent?0xFF162943:0xFFB82648,0));
        title=Ui.text(this,silent?getString(R.string.silent_sos):getString(R.string.sos),27,Color.WHITE,true);title.setGravity(Gravity.CENTER);root.addView(title);
        root.addView(Ui.space(this,18));countdown=Ui.text(this,"3",72,Color.WHITE,true);countdown.setGravity(Gravity.CENTER);root.addView(countdown);
        status=Ui.text(this,silent?getString(R.string.silent_preparing):getString(R.string.sos_preparing),14,0xFFE5ECF5,false);status.setGravity(Gravity.CENTER);status.setPadding(8,12,8,18);root.addView(status);
        ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setMax(3);p.setProgress(0);root.addView(p,new LinearLayout.LayoutParams(-1,Ui.dp(this,8)));
        Button cancel=Ui.outlineButton(this,getString(R.string.cancel_accidental),Color.WHITE);cancel.setOnClickListener(v->{if(timer!=null)timer.cancel();finish();});root.addView(cancel);
        TextView note=Ui.text(this,getString(R.string.sos_payload_note),12,0xFFCAD4E2,false);note.setGravity(Gravity.CENTER);note.setPadding(0,14,0,0);root.addView(note);setContentView(root);
        timer=new CountDownTimer(silent?1600:3200,800){public void onTick(long ms){long n=Math.max(1,(ms+799)/800);countdown.setText(String.valueOf(n));p.setProgress((int)(3-Math.min(3,n)));}public void onFinish(){activate();}}.start();
    }
    private void activate(){
        boolean online=NetworkUtils.isOnline(this);String loc=AppPrefs.lastLocation(this);if(loc==null||loc.trim().isEmpty())loc=getString(R.string.sos_acquiring);
        String sync=online?"synced":"queued";incident=IncidentRepository.get(this).createPhysical(silent,source,loc,sync);
        if(!online)new OfflineQueue(this).enqueue("SOS_TRIGGER","{\"incidentId\":\""+incident.id+"\",\"silent\":"+silent+"}");
        else {
            // Parse real GPS from stored location string
            // EmergencyLocationService stores as: "lat, lng (±Xm)" or "lat,lng"
            double sosLat = 0.0, sosLng = 0.0;
            String locStr = AppPrefs.lastLocation(this);
            if (locStr != null && locStr.contains(",")) {
                try {
                    // Strip accuracy suffix like " (±15m)" if present
                    String coords = locStr.replaceAll("\\(.*\\)", "").trim();
                    String[] parts = coords.split(",");
                    if (parts.length >= 2) {
                        sosLat = Double.parseDouble(parts[0].trim());
                        sosLng = Double.parseDouble(parts[1].trim());
                    }
                } catch (NumberFormatException ignored) {}
            }
            final double finalLat = sosLat, finalLng = sosLng;
            com.cybersafety.guardian.core.ApiClient.triggerSos(finalLat, finalLng, silent, new com.cybersafety.guardian.core.ApiClient.ApiCallback() {
                @Override public void onSuccess(org.json.JSONObject response) {
                    android.util.Log.d("SosActivity", "SOS synced to backend: lat=" + finalLat + " lng=" + finalLng);
                    try {
                        String backendId = response.getString("incidentId");
                        com.cybersafety.guardian.ieecs.EmergencyTriggerManager.getInstance().handleTrigger(SosActivity.this, source, "USER_PREF", "DEVICE_ID", backendId);
                    } catch (Exception e) {
                        com.cybersafety.guardian.ieecs.EmergencyTriggerManager.getInstance().handleTrigger(SosActivity.this, source, "USER_PREF", "DEVICE_ID", null);
                    }
                }
                @Override public void onError(Exception e) {
                    android.util.Log.e("SosActivity", "Failed to sync SOS", e);
                    com.cybersafety.guardian.ieecs.EmergencyTriggerManager.getInstance().handleTrigger(SosActivity.this, source, "USER_PREF", "DEVICE_ID", null);
                }
            });
        }
        AppPrefs.setActiveIncident(this,true);AppPrefs.setActiveIncidentId(this,incident.id);
        
        // Preserve original EmergencyLocationService logic
        Intent service=new Intent(this,EmergencyLocationService.class);service.putExtra("incident_id",incident.id);service.putExtra("silent",silent);try{startForegroundService(service);}catch(Exception ignored){}
        
        if(!online) {
            com.cybersafety.guardian.ieecs.EmergencyTriggerManager.getInstance().handleTrigger(this, source, "USER_PREF", "DEVICE_ID", null);
        }
        showActive(online);
    }
    private void showActive(boolean online){
        LinearLayout screen=Ui.screen(this,silent?getString(R.string.silent_active):getString(R.string.emergency_active),silent?getString(R.string.sos_discreet):String.format(getString(R.string.sos_incident_short), incident.shortId()));content=Ui.contentOf(screen);
        LinearLayout banner=Ui.card(this);banner.setBackground(Ui.gradient(silent?0xFF10263F:0xFFFFEEF1,silent?0xFF193554:0xFFFFD8E0,20));TextView check=Ui.text(this,online?"✓":"↻",42,online?Ui.SUCCESS:Ui.WARNING,true);check.setGravity(Gravity.CENTER);banner.addView(check);TextView sent=Ui.text(this,online?getString(R.string.alert_accepted):getString(R.string.alert_queued),21,silent?Color.WHITE:Ui.TEXT,true);sent.setGravity(Gravity.CENTER);banner.addView(sent);TextView sub=Ui.text(this,online?getString(R.string.tracking_started):getString(R.string.queued_retry),13,silent?0xFFD5E2EF:Ui.MUTED,false);sub.setGravity(Gravity.CENTER);banner.addView(sub);content.addView(banner);
        LinearLayout details=Ui.card(this);details.addView(Ui.keyValue(this,getString(R.string.sos_ref),incident.id));details.addView(Ui.keyValue(this,getString(R.string.sos_trigger),source.replace('_',' ')));details.addView(Ui.keyValue(this,getString(R.string.sos_mode),silent?getString(R.string.sos_silent_val):getString(R.string.sos_standard_val)));details.addView(Ui.keyValue(this,getString(R.string.sos_network),online?getString(R.string.sos_backend_ok):getString(R.string.sos_queued_retrying)));details.addView(Ui.keyValue(this,getString(R.string.sos_last_loc),AppPrefs.lastLocation(this)));details.addView(Ui.keyValue(this,getString(R.string.sos_guardians),IncidentRepository.get(this).listContacts().isEmpty()?getString(R.string.sos_guardians_none):getString(R.string.sos_guardians_sim)));content.addView(details);
        Button timeline=Ui.button(this,getString(R.string.open_timeline),Ui.PRIMARY);timeline.setOnClickListener(v->Nav.openWith(this,IncidentDetailActivity.class,"incident_id",incident.id));content.addView(timeline);
        Button checkin=Ui.button(this,getString(R.string.start_deadman),Ui.WARNING);checkin.setOnClickListener(v->Nav.openWith(this,DeadManActivity.class,"incident_id",incident.id));content.addView(checkin);
        Button chat=Ui.outlineButton(this,getString(R.string.secure_messages),Ui.PRIMARY);chat.setOnClickListener(v->Nav.openWith(this,EmergencyChatActivity.class,"incident_id",incident.id));content.addView(chat);
        if(!online){Button sms=Ui.button(this,getString(R.string.prepare_sms),Ui.DANGER);sms.setOnClickListener(v->prepareSms());content.addView(sms);}
        Button call=Ui.outlineButton(this,getString(R.string.call_112),Ui.DANGER);call.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:112")));}catch(Exception e){}});content.addView(call);
        Button falseAlarm=Ui.outlineButton(this,getString(R.string.false_alarm),Ui.MUTED);falseAlarm.setOnClickListener(v->confirmCancel());content.addView(falseAlarm);setContentView(screen);
    }
    private void prepareSms(){String number=IncidentRepository.get(this).listContacts().isEmpty()?"":IncidentRepository.get(this).listContacts().get(0).phone;String body=String.format(getString(R.string.sos_sms_body), incident.id, AppPrefs.lastLocation(this), new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.getDefault()).format(new Date()), silent);Intent i=new Intent(Intent.ACTION_SENDTO);i.setData(Uri.parse("smsto:"+Uri.encode(number)));i.putExtra("sms_body",body);try{startActivity(i);}catch(Exception e){Ui.info(this,getString(R.string.sos_sms_err_title),getString(R.string.sos_sms_err_msg));}}
    private void confirmCancel(){new AlertDialog.Builder(this).setTitle(getString(R.string.sos_cancel_title)).setMessage(getString(R.string.sos_cancel_msg)).setNegativeButton(getString(R.string.sos_keep_active),null).setPositiveButton(getString(R.string.sos_im_safe),(d,w)->{
        stopService(new Intent(this,EmergencyLocationService.class));
        stopService(new Intent(this,com.cybersafety.guardian.ieecs.EmergencyEvidenceService.class));
        com.cybersafety.guardian.ieecs.EmergencyTriggerManager.getInstance().resetSessionState();
        incident.status="closed";
        IncidentRepository.get(this).saveIncident(incident);
        AppPrefs.setActiveIncident(this,false);
        AppPrefs.setActiveIncidentId(this,"");
        finish();
    }).show();}
    @Override public void onBackPressed(){if(incident==null)super.onBackPressed();else new AlertDialog.Builder(this).setTitle(getString(R.string.sos_remains_active)).setMessage(getString(R.string.sos_remains_msg)).setPositiveButton(getString(R.string.sos_leave),(d,w)->super.onBackPressed()).setNegativeButton(getString(R.string.sos_stay),null).show();}
}
