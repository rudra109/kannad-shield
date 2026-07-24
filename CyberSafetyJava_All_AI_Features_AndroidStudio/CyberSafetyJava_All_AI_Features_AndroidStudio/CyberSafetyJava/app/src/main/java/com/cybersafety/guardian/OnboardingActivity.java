package com.cybersafety.guardian;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import com.cybersafety.guardian.core.AppPrefs;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.data.IncidentRepository;
import com.cybersafety.guardian.data.TrustedContact;
import java.util.UUID;

public class OnboardingActivity extends BaseActivity {
    private LinearLayout content;
    private int step=0;
    private String selectedLanguage="en", fullName="", phone="";

    @Override protected void onCreate(Bundle state){super.onCreate(state);showStep();}
    private void showStep(){
        LinearLayout root=Ui.column(this);root.setBackgroundColor(Ui.SURFACE);
        LinearLayout hero=Ui.column(this);hero.setPadding(Ui.dp(this,24),Ui.dp(this,28),Ui.dp(this,24),Ui.dp(this,24));hero.setBackground(Ui.gradient(Ui.NAVY,0xFF24395B,0));
        TextView shield=Ui.text(this,"⬢",46,Color.WHITE,true);shield.setGravity(Gravity.CENTER);hero.addView(shield);
        TextView brand=Ui.text(this,"CyberShield",28,Color.WHITE,true);brand.setGravity(Gravity.CENTER);hero.addView(brand);
        TextView progress=Ui.text(this,String.format(getString(R.string.onboarding_step_title), (step+1)),13,0xFFB9C7DA,false);progress.setGravity(Gravity.CENTER);hero.addView(progress);
        root.addView(hero);
        content=Ui.column(this);content.setPadding(Ui.dp(this,22),Ui.dp(this,20),Ui.dp(this,22),Ui.dp(this,34));
        if(step==0)languageStep();else if(step==1)welcomeStep();else if(step==2)identityStep();else if(step==3)permissionStep();else contactStep();
        root.addView(Ui.scroll(this,content),new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
    }
    private void languageStep(){
        content.addView(Ui.title(this,getString(R.string.onboarding_lang_title)));content.addView(Ui.caption(this,getString(R.string.onboarding_lang_sub)));content.addView(Ui.space(this,14));
        RadioGroup g=new RadioGroup(this);String[] labels={getString(R.string.language_english),getString(R.string.language_hindi),getString(R.string.language_gujarati)};String[] values={"en","hi","gu"};
        for(int i=0;i<labels.length;i++){RadioButton r=new RadioButton(this);r.setText(labels[i]);r.setTextSize(18);r.setTextColor(Ui.TEXT);r.setPadding(8,18,8,18);r.setId(100+i);g.addView(r);if(values[i].equals(selectedLanguage))r.setChecked(true);}
        g.setOnCheckedChangeListener((x,id)->{
            int index=id-100;
            if(index>=0&&index<values.length)selectedLanguage=values[index];
        });content.addView(g);Button b=Ui.button(this,getString(R.string.continue_btn),Ui.PRIMARY);b.setOnClickListener(v->{AppPrefs.setLanguage(this,selectedLanguage);step++;showStep();});content.addView(b);
    }
    private void welcomeStep(){
        content.addView(Ui.title(this,getString(R.string.onboarding_welcome_title)));content.addView(Ui.caption(this,getString(R.string.onboarding_welcome_sub)));
        String[][] items={{getString(R.string.onboarding_sos_title),getString(R.string.onboarding_sos_sub)},{getString(R.string.onboarding_offline_title),getString(R.string.onboarding_offline_sub)},{getString(R.string.onboarding_ai_title),getString(R.string.onboarding_ai_sub)},{getString(R.string.onboarding_privacy_title),getString(R.string.onboarding_privacy_sub)}};
        for(String[] i:items)content.addView(Ui.actionCard(this,"✓",i[0],i[1],Ui.SUCCESS,null));
        Button b=Ui.button(this,getString(R.string.onboarding_understand),Ui.PRIMARY);b.setOnClickListener(v->{step++;showStep();});content.addView(b);
        TextView emergency=Ui.caption(this,getString(R.string.onboarding_emergency_note));emergency.setPadding(0,12,0,0);content.addView(emergency);
    }
    private void identityStep(){
        content.addView(Ui.title(this,getString(R.string.onboarding_id_title)));content.addView(Ui.caption(this,getString(R.string.onboarding_id_sub)));
        EditText name=Ui.input(this,getString(R.string.onboarding_name_hint));name.setText(fullName);content.addView(name);
        EditText p=Ui.input(this,getString(R.string.onboarding_phone_hint));p.setInputType(InputType.TYPE_CLASS_PHONE);p.setText(phone);content.addView(p);
        EditText pin=Ui.input(this,getString(R.string.onboarding_pin_hint));pin.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);content.addView(pin);
        Button b=Ui.button(this,getString(R.string.onboarding_verify_btn),Ui.PRIMARY);b.setOnClickListener(v->{
            fullName=name.getText().toString().trim();phone=p.getText().toString().trim();String code=pin.getText().toString().trim();
            if(fullName.isEmpty()||phone.length()<8||code.length()<4){Ui.toast(this,getString(R.string.onboarding_error_id));return;}getSharedPreferences("profile",MODE_PRIVATE).edit().putString("name",fullName).putString("phone",phone).apply();step++;showStep();});content.addView(b);
    }
    private void permissionStep(){
        content.addView(Ui.title(this,getString(R.string.onboarding_perm_title)));content.addView(Ui.caption(this,getString(R.string.onboarding_perm_sub)));
        content.addView(Ui.actionCard(this,"⌖",getString(R.string.onboarding_loc_title),getString(R.string.onboarding_loc_sub),Ui.PRIMARY,v->requestLocation()));
        content.addView(Ui.actionCard(this,"◉",getString(R.string.onboarding_notif_title),getString(R.string.onboarding_notif_sub),Ui.WARNING,v->requestNotifications()));
        content.addView(Ui.actionCard(this,"◌",getString(R.string.onboarding_mic_title),getString(R.string.onboarding_mic_sub),Ui.SUCCESS,v->Ui.info(this,getString(R.string.onboarding_context_title),getString(R.string.onboarding_context_sub))));
        Button b=Ui.button(this,getString(R.string.onboarding_setup_btn),Ui.PRIMARY);b.setOnClickListener(v->{step++;showStep();});content.addView(b);
    }
    private void contactStep(){
        content.addView(Ui.title(this,getString(R.string.onboarding_contact_title)));content.addView(Ui.caption(this,getString(R.string.onboarding_contact_sub)));
        EditText name=Ui.input(this,getString(R.string.onboarding_contact_name));EditText number=Ui.input(this,getString(R.string.onboarding_contact_phone));number.setInputType(InputType.TYPE_CLASS_PHONE);EditText relation=Ui.input(this,getString(R.string.onboarding_contact_rel));content.addView(name);content.addView(number);content.addView(relation);
        Button finish=Ui.button(this,getString(R.string.onboarding_complete_btn),Ui.SUCCESS);finish.setOnClickListener(v->{
            if(!name.getText().toString().trim().isEmpty()&&!number.getText().toString().trim().isEmpty()){
                IncidentRepository.get(this).saveContact(new TrustedContact(UUID.randomUUID().toString(),name.getText().toString().trim(),number.getText().toString().trim(),relation.getText().toString().trim(),1,"Ready"));
            }
            AppPrefs.setOnboardingDone(this,true);startActivity(new Intent(this,MainActivity.class));finish();
        });content.addView(finish);
        Button skip=Ui.outlineButton(this,getString(R.string.onboarding_skip_btn),Ui.WARNING);skip.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(getString(R.string.onboarding_skip_warn_title)).setMessage(getString(R.string.onboarding_skip_warn_sub)).setNegativeButton(getString(R.string.onboarding_go_back),null).setPositiveButton(getString(R.string.onboarding_skip),(d,w)->{AppPrefs.setOnboardingDone(this,true);startActivity(new Intent(this,MainActivity.class));finish();}).show());content.addView(skip);
    }
    private void requestLocation(){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},301);}
    private void requestNotifications(){if(Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},302);else Ui.toast(this,getString(R.string.onboarding_notif_ready));}
}
