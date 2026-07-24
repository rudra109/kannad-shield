package com.cybersafety.guardian.features.settings;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import com.cybersafety.guardian.MainActivity;
import com.cybersafety.guardian.OnboardingActivity;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.AppPrefs;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Nav;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.data.OfflineQueue;

public class SettingsActivity extends BaseActivity {
    @Override protected void onCreate(Bundle s){super.onCreate(s);render();}
    private void render(){
        LinearLayout screen=Ui.screen(this, getString(R.string.settings_title), getString(R.string.settings_subtitle));
        LinearLayout c=Ui.contentOf(screen);
        
        c.addView(Ui.section(this, getString(R.string.section_safety_profile)));
        c.addView(Ui.actionCard(this,"◉", getString(R.string.profile_account), getString(R.string.profile_account_sub), Ui.PRIMARY, v->Nav.open(this,ProfileActivity.class)));
        c.addView(Ui.actionCard(this,"◎", getString(R.string.trusted_contacts), getString(R.string.trusted_contacts_sub), Ui.PRIMARY, v->Nav.open(this,ContactsActivity.class)));
        c.addView(Ui.actionCard(this,"◉", getString(R.string.notifications_title), getString(R.string.notifications_sub), Ui.WARNING, v->Nav.open(this,NotificationsActivity.class)));
        c.addView(Ui.actionCard(this,"⌖", getString(R.string.permissions_title), getString(R.string.permissions_sub), Ui.SUCCESS, v->openAppSettings()));
        
        c.addView(Ui.section(this, getString(R.string.section_emergency_triggers)));
        c.addView(Ui.actionCard(this,"◌", getString(R.string.voice_trigger_title), getString(R.string.voice_trigger_sub), Ui.PRIMARY, v->Nav.open(this,VoiceTriggerActivity.class)));
        
        Switch shake=new Switch(this);
        shake.setText(getString(R.string.shake_trigger));
        shake.setTextColor(Ui.TEXT);
        shake.setTextSize(15);
        shake.setPadding(10,14,10,14);
        shake.setChecked(AppPrefs.shakeEnabled(this));
        shake.setOnCheckedChangeListener((b,on)->{
            AppPrefs.setShakeEnabled(this,on);
            Intent i=new Intent(this,ShakeTriggerService.class);
            if(on){
                try{
                    startForegroundService(i);
                    Ui.toast(this, getString(R.string.shake_armed));
                }catch(Exception e){
                    Ui.toast(this, getString(R.string.shake_failed));
                }
            }else stopService(i);
        });
        c.addView(shake);
        
        c.addView(Ui.section(this, getString(R.string.section_language)));
        String[][] langs = {{getString(R.string.language_english),"en"},{getString(R.string.language_hindi),"hi"},{getString(R.string.language_gujarati),"gu"}};
        for (String[] l : langs) {
            String label = l[0] + (AppPrefs.language(this).equals(l[1]) ? "  ✓" : "");
            Button b = Ui.outlineButton(this, label, Ui.PRIMARY);
            b.setOnClickListener(v -> {
                AppPrefs.setLanguage(this, l[1]);
                Intent restart = new Intent(this, MainActivity.class);
                restart.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(restart);
                android.os.Process.killProcess(android.os.Process.myPid());
            });
            c.addView(b);
        }
        
        c.addView(Ui.section(this, getString(R.string.section_data_security)));
        c.addView(Ui.actionCard(this,"▣", getString(R.string.offline_queue), new OfflineQueue(this).count() + getString(R.string.offline_queue_sub), Ui.WARNING, v->Ui.info(this,"Offline synchronization","Priority order: SOS, escalation/check-in, location, emergency chat, cyber report, evidence, profile changes, then awareness data.")));
        c.addView(Ui.actionCard(this,"◈", getString(R.string.privacy_consent), getString(R.string.privacy_consent_sub), Ui.SUCCESS, v->privacyInfo()));
        c.addView(Ui.actionCard(this,"▤", getString(R.string.security_controls), getString(R.string.security_controls_sub), Ui.PRIMARY, v->Ui.info(this,"Security architecture","This starter uses local SharedPreferences for runnable demo data and separates the repository adapter. Production must encrypt drafts and queue payloads, store tokens only in Android Keystore-backed secure storage, and protect sensitive screens.")));
        
        Button reset=Ui.outlineButton(this, getString(R.string.reset_demo), Ui.DANGER);
        reset.setOnClickListener(v->new AlertDialog.Builder(this)
            .setTitle("Reset demo setup?")
            .setMessage("This keeps seeded demo incidents but returns the application to onboarding.")
            .setNegativeButton(getString(R.string.cancel),null)
            .setPositiveButton("Reset",(d,w)->{
                AppPrefs.setOnboardingDone(this,false);
                startActivity(new Intent(this,OnboardingActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK|Intent.FLAG_ACTIVITY_NEW_TASK));
                finish();
            }).show());
        c.addView(reset);
        setContentView(screen);
    }
    private void openAppSettings(){Intent i=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);i.setData(android.net.Uri.parse("package:"+getPackageName()));startActivity(i);}
    private void privacyInfo(){Ui.info(this,"Privacy by default","• Location runs only for an active emergency or explicitly enabled safety feature.\n• Voice trigger does not retain raw audio by default.\n• Social scans use public/user-supplied information only.\n• Original evidence is not modified.\n• AI output is an indicator, never a legal verdict.\n• Account deletion may be limited by lawful case-retention requirements.");}
}
