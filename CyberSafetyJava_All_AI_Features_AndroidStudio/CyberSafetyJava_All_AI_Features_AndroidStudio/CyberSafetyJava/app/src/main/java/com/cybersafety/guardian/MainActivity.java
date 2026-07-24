package com.cybersafety.guardian;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cybersafety.guardian.core.AppPrefs;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Nav;
import com.cybersafety.guardian.core.NetworkUtils;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.data.Incident;
import com.cybersafety.guardian.data.IncidentRepository;
import com.cybersafety.guardian.data.OfflineQueue;
import com.cybersafety.guardian.features.incidents.IncidentDetailActivity;
import com.cybersafety.guardian.features.incidents.IncidentListActivity;
import com.cybersafety.guardian.features.report.CyberReportActivity;
import com.cybersafety.guardian.features.safety.AwarenessActivity;
import com.cybersafety.guardian.features.safety.RiskMapActivity;
import com.cybersafety.guardian.features.scan.LinkScannerActivity;
import com.cybersafety.guardian.features.settings.NotificationsActivity;
import com.cybersafety.guardian.features.settings.SettingsActivity;
import com.cybersafety.guardian.features.sos.SosActivity;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends BaseActivity {
    private LinearLayout content;
    private boolean firstResume = true;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        if(!AppPrefs.onboardingDone(this)){
            startActivity(new Intent(this,OnboardingActivity.class));
            finish();
            return;
        }
        render();
    }
    @Override protected void onResume(){
        super.onResume();
        if(AppPrefs.onboardingDone(this)) {
            if (firstResume) {
                firstResume = false;
            } else {
                render();
            }
        }
    }
    private void render(){
        LinearLayout root=Ui.column(this);root.setBackgroundColor(Ui.SURFACE);
        try {
            LinearLayout top=Ui.column(this);top.setPadding(Ui.dp(this,20),Ui.dp(this,17),Ui.dp(this,20),Ui.dp(this,18));top.setBackground(Ui.gradient(Ui.NAVY,0xFF1D3150,0));
            LinearLayout titleRow=Ui.row(this);LinearLayout names=Ui.column(this);
            names.addView(Ui.text(this,getString(R.string.app_name),25,Color.WHITE,true));
            names.addView(Ui.text(this,getString(R.string.app_subtitle),12,0xFFC2CEE0,false));
            titleRow.addView(names,new LinearLayout.LayoutParams(0,-2,1));
            
            ImageView profileWidget = new ImageView(this);
            profileWidget.setScaleType(ImageView.ScaleType.CENTER_CROP);
            java.io.File profileFile = new java.io.File(getFilesDir(), "profile_pic.jpg");
            if (profileFile.exists() && profileFile.length() > 0) {
                android.graphics.Bitmap bmp = Ui.decodeSampledBitmapFromFile(profileFile.getAbsolutePath(), 128, 128);
                if (bmp != null) {
                    profileWidget.setImageBitmap(Ui.circle(bmp));
                } else {
                    profileWidget.setImageDrawable(Ui.defaultAvatarDrawable(this));
                }
            } else {
                profileWidget.setImageDrawable(Ui.defaultAvatarDrawable(this));
            }
            profileWidget.setContentDescription("Profile and Settings");
            Ui.rippleRound(profileWidget);
            profileWidget.setOnClickListener(v -> Nav.open(this, com.cybersafety.guardian.features.settings.ProfileActivity.class));
            titleRow.addView(profileWidget, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
            top.addView(titleRow);
            root.addView(top);
            
            content=Ui.column(this);content.setPadding(Ui.dp(this,18),Ui.dp(this,13),Ui.dp(this,18),Ui.dp(this,110));
            addReadiness();addSos();addActiveIncident();addQuickActions();addIncidents();
            root.addView(Ui.scroll(this,content),new LinearLayout.LayoutParams(-1,0,1));
            root.addView(bottomBar());
        } catch (Exception e) {
            android.util.Log.e("MainActivity", "Render error", e);
            TextView err = new TextView(this);
            err.setText("Render Error:\n" + e.toString() + "\n\n" + android.util.Log.getStackTraceString(e));
            err.setTextColor(Color.RED);
            err.setBackgroundColor(Color.WHITE);
            err.setPadding(40, 40, 40, 40);
            err.setTextSize(14);
            root.addView(err);
        }
        setContentView(root);
    }
    private void addReadiness(){
        LinearLayout c=Ui.card(this);LinearLayout r=Ui.row(this);
        r.addView(Ui.text(this,getString(R.string.safety_readiness),16,Ui.TEXT,true),new LinearLayout.LayoutParams(0,-2,1));
        r.addView(Ui.chip(this,readinessScore()+"% " + getString(R.string.readiness_ready).toUpperCase(),readinessScore()>=75?Ui.SUCCESS:Ui.WARNING));
        c.addView(r);
        
        boolean loc=checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
        boolean online=NetworkUtils.isOnline(this);
        int contacts=IncidentRepository.get(this).listContacts().size();
        
        c.addView(Ui.keyValue(this,getString(R.string.location),loc?getString(R.string.readiness_ready):getString(R.string.readiness_permission_needed)));
        c.addView(Ui.keyValue(this,getString(R.string.connection),online?getString(R.string.readiness_online):getString(R.string.readiness_offline_fallback)));
        c.addView(Ui.keyValue(this,getString(R.string.trusted_contacts),String.format(getString(R.string.trusted_contacts_count), contacts)));
        c.addView(Ui.keyValue(this,getString(R.string.offline_queue),String.format(getString(R.string.offline_queue_count), new OfflineQueue(this).count())));
        content.addView(c);
    }
    private int readinessScore(){int score=25;if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)score+=30;if(NetworkUtils.isOnline(this))score+=15;if(!IncidentRepository.get(this).listContacts().isEmpty())score+=20;if(AppPrefs.shakeEnabled(this))score+=10;return Math.min(100,score);}
    private void addSos(){
        LinearLayout card=Ui.column(this);card.setPadding(Ui.dp(this,18),Ui.dp(this,20),Ui.dp(this,18),Ui.dp(this,20));card.setBackground(Ui.gradient(0xFFFF5A70,0xFFD92F53,30));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,Ui.dp(this,8),0,Ui.dp(this,8));card.setLayoutParams(cp);
        TextView status=Ui.text(this,getString(R.string.emergency_sos),13,0xFFFFE8EC,true);status.setGravity(Gravity.CENTER);card.addView(status);
        Button sos=new Button(this);sos.setText(getString(R.string.sos));sos.setTextSize(37);sos.setTextColor(Ui.DANGER);sos.setTypeface(null,android.graphics.Typeface.BOLD);sos.setAllCaps(false);sos.setBackground(Ui.round(Color.WHITE,100,0x55FFFFFF,4));sos.setContentDescription("Tap for emergency SOS. Long press for silent SOS.");
        Ui.rippleRound(sos);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(Ui.dp(this, 152),Ui.dp(this, 152));p.gravity=Gravity.CENTER;p.setMargins(0,Ui.dp(this,10),0,Ui.dp(this,8));card.addView(sos,p);
        TextView instruction=Ui.text(this,getString(R.string.tap_hold_sos),14,Color.WHITE,true);instruction.setGravity(Gravity.CENTER);card.addView(instruction);
        TextView note=Ui.text(this,getString(R.string.cancel_window_note),12,0xFFFFD7DE,false);note.setGravity(Gravity.CENTER);card.addView(note);
        sos.setOnClickListener(v->openSos(false,"app_button"));sos.setOnLongClickListener(v->{openSos(true,"long_press");return true;});content.addView(card);
    }
    private void openSos(boolean silent,String source){Intent i=new Intent(this,SosActivity.class);i.putExtra("silent",silent);i.putExtra("source",source);startActivity(i);}
    private void addActiveIncident(){
        if(!AppPrefs.activeIncident(this))return;
        LinearLayout c=Ui.actionCard(this,"!",getString(R.string.active_emergency_title),getString(R.string.active_emergency_sub),Ui.DANGER,v->Nav.openWith(this,IncidentDetailActivity.class,"incident_id",AppPrefs.activeIncidentId(this)));
        content.addView(c);
    }
    private void addQuickActions(){
        content.addView(Ui.section(this,getString(R.string.quick_actions)));LinearLayout row=Ui.row(this);
        row.addView(smallAction(getString(R.string.cyber_report),getString(R.string.cyber_report_subtitle),Ui.PRIMARY,v->Nav.open(this,CyberReportActivity.class)),new LinearLayout.LayoutParams(0,-2,1));
        View spacer=new View(this);row.addView(spacer,new LinearLayout.LayoutParams(Ui.dp(this,10),1));
        row.addView(smallAction(getString(R.string.scan_link),getString(R.string.scan_link_subtitle),Ui.WARNING,v->Nav.open(this,LinkScannerActivity.class)),new LinearLayout.LayoutParams(0,-2,1));content.addView(row);
        content.addView(Ui.actionCard(this,"◫",getString(R.string.map_title),getString(R.string.action_risk_map_sub),Ui.SUCCESS,v->Nav.open(this,RiskMapActivity.class)));
    }
    private LinearLayout smallAction(String title,String subtitle,int accent,View.OnClickListener listener){LinearLayout c=Ui.card(this);c.setMinimumHeight(Ui.dp(this,138));TextView icon=Ui.text(this,accent==Ui.PRIMARY?"＋":"⌕",26,accent,true);c.addView(icon);c.addView(Ui.text(this,title,15,Ui.TEXT,true));c.addView(Ui.text(this,subtitle,11,Ui.MUTED,false));c.setOnClickListener(listener);return c;}
    private void addIncidents(){
        content.addView(Ui.section(this,getString(R.string.recent_incidents)));
        List<Incident> list=IncidentRepository.get(this).listIncidents();
        if(list.isEmpty()){content.addView(Ui.caption(this,getString(R.string.no_incidents_desc)));return;}
        int max=Math.min(3,list.size());
        for(int n=0;n<max;n++){
            Incident i=list.get(n);LinearLayout c=Ui.card(this);LinearLayout r=Ui.row(this);
            TextView icon=Ui.text(this,i.type.equals("physical")?"!":"#",20,i.type.equals("physical")?Ui.DANGER:Ui.PRIMARY,true);
            icon.setGravity(Gravity.CENTER);r.addView(icon,new LinearLayout.LayoutParams(Ui.dp(this,42),Ui.dp(this,42)));
            LinearLayout labels=Ui.column(this);labels.setPadding(10,0,0,0);
            labels.addView(Ui.text(this,i.title,15,Ui.TEXT,true));
            labels.addView(Ui.text(this,new SimpleDateFormat("dd MMM, HH:mm",Locale.getDefault()).format(new Date(i.createdAt))+"  •  "+i.shortId(),11,Ui.MUTED,false));
            r.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            r.addView(Ui.chip(this,i.statusLabel(),statusColor(i.status)));c.addView(r);
            c.setOnClickListener(v->Nav.openWith(this,IncidentDetailActivity.class,"incident_id",i.id));
            content.addView(c);
        }
    }
    private int statusColor(String status){if("resolved".equals(status)||"closed".equals(status))return Ui.SUCCESS;if("dispatched".equals(status)||"en_route".equals(status))return Ui.WARNING;return Ui.PRIMARY;}
    private LinearLayout bottomBar(){
        LinearLayout b=Ui.row(this);b.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
        b.setPadding(Ui.dp(this,14),Ui.dp(this,7),Ui.dp(this,14),Ui.dp(this,9));b.setBackgroundColor(Color.WHITE);b.setElevation(Ui.dp(this,10));
        b.addView(navItem("⌂",getString(R.string.home),v->{}));
        b.addView(navItem("＋",getString(R.string.report),v->Nav.open(this,CyberReportActivity.class)));
        b.addView(navItem("≡",getString(R.string.incidents),v->Nav.open(this,IncidentListActivity.class)));
        b.addView(navItem("✓",getString(R.string.safety),v->Nav.open(this,AwarenessActivity.class)));
        b.addView(navItem("⚙",getString(R.string.settings),v->Nav.open(this,SettingsActivity.class)));
        return b;
    }
    private TextView navItem(String icon,String label,View.OnClickListener listener){
        TextView t=Ui.text(this,icon+"\n"+label,11,Color.BLACK,true);
        t.setGravity(Gravity.CENTER);Ui.ripple(t);t.setOnClickListener(listener);
        t.setLayoutParams(new LinearLayout.LayoutParams(0,Ui.dp(this,62),1));return t;
    }
    private void showAllIncidents(){
        List<Incident> list=IncidentRepository.get(this).listIncidents();
        String[] labels=new String[list.size()];
        for(int i=0;i<list.size();i++)labels[i]=list.get(i).title+" — "+list.get(i).statusLabel();
        new AlertDialog.Builder(this).setTitle(getString(R.string.all_incidents_title))
            .setItems(labels,(d,w)->Nav.openWith(this,IncidentDetailActivity.class,"incident_id",list.get(w).id))
            .setNegativeButton(getString(R.string.close),null).show();
    }
}
