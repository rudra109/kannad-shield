package com.cybersafety.guardian.features.report;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.AppPrefs;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Nav;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.data.Incident;
import com.cybersafety.guardian.data.IncidentRepository;
import com.cybersafety.guardian.features.incidents.IncidentDetailActivity;
import com.cybersafety.guardian.features.scan.DeepfakeScannerActivity;
import com.cybersafety.guardian.features.scan.FakeProfileScannerActivity;
import com.cybersafety.guardian.features.scan.HarassmentScannerActivity;
import com.cybersafety.guardian.features.scan.LinkScannerActivity;
import com.cybersafety.guardian.features.sos.SosActivity;
import org.json.JSONObject;

public class CyberReportActivity extends BaseActivity {
    private Spinner category,platform;private EditText title,description,account,amount,period;private CheckBox danger,declaration;private TextView draftStatus;
    private String[] getCategories() { return new String[]{getString(R.string.cat_cyberstalking),getString(R.string.cat_harassment),getString(R.string.cat_fraud),getString(R.string.cat_phishing),getString(R.string.cat_fake_profile),getString(R.string.cat_extortion),getString(R.string.cat_deepfake),getString(R.string.cat_privacy),getString(R.string.cat_threat),getString(R.string.cat_other)}; }
    private String[] getPlatforms() { return new String[]{getString(R.string.plat_whatsapp),getString(R.string.plat_instagram),getString(R.string.plat_facebook),getString(R.string.plat_telegram),getString(R.string.plat_email),getString(R.string.plat_sms),getString(R.string.plat_upi),getString(R.string.plat_website),getString(R.string.plat_other)}; }
    
    @Override protected void onCreate(Bundle state){super.onCreate(state);render();restoreDraft();}
    private void render(){LinearLayout screen=Ui.screen(this,getString(R.string.report_title),getString(R.string.report_sub));LinearLayout c=Ui.contentOf(screen);c.addView(progressCard());c.addView(Ui.section(this,getString(R.string.report_sec1)));category=spinner(getCategories());c.addView(category);c.addView(Ui.section(this,getString(R.string.report_sec2)));title=Ui.input(this,getString(R.string.report_title_hint));description=Ui.multiline(this,getString(R.string.report_desc_hint));period=Ui.input(this,getString(R.string.report_period_hint));c.addView(title);c.addView(description);c.addView(period);
        c.addView(Ui.section(this,getString(R.string.report_sec3)));platform=spinner(getPlatforms());account=Ui.input(this,getString(R.string.report_account_hint));amount=Ui.input(this,getString(R.string.report_amount_hint));amount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);c.addView(platform);c.addView(account);c.addView(amount);
        danger=new CheckBox(this);danger.setText(getString(R.string.report_danger_check));danger.setTextColor(Ui.DANGER);danger.setTextSize(15);danger.setOnCheckedChangeListener((b,checked)->{if(checked)new AlertDialog.Builder(this).setTitle(getString(R.string.report_danger_alert_title)).setMessage(getString(R.string.report_danger_alert_msg)).setNegativeButton(getString(R.string.report_continue),null).setPositiveButton(getString(R.string.report_open_sos),(d,w)->{saveDraft();startActivity(new Intent(this,SosActivity.class).putExtra("silent",false).putExtra("source","cyber_report"));}).show();});c.addView(danger);
        c.addView(Ui.section(this,getString(R.string.report_sec4)));c.addView(Ui.caption(this,getString(R.string.report_scan_note)));c.addView(Ui.actionCard(this,"⌕",getString(R.string.report_scan_link),getString(R.string.report_scan_link_sub),Ui.WARNING,v->Nav.open(this,LinkScannerActivity.class)));c.addView(Ui.actionCard(this,"◎",getString(R.string.report_scan_fake),getString(R.string.report_scan_fake_sub),Ui.PRIMARY,v->Nav.open(this,FakeProfileScannerActivity.class)));c.addView(Ui.actionCard(this,"✎",getString(R.string.report_scan_harass),getString(R.string.report_scan_harass_sub),Ui.DANGER,v->Nav.open(this,HarassmentScannerActivity.class)));c.addView(Ui.actionCard(this,"◈",getString(R.string.report_scan_deepfake),getString(R.string.report_scan_deepfake_sub),Ui.SUCCESS,v->Nav.open(this,DeepfakeScannerActivity.class)));
        c.addView(Ui.section(this,getString(R.string.report_sec5)));Button evidence=Ui.button(this,getString(R.string.report_add_evidence),Ui.PRIMARY);evidence.setOnClickListener(v->{saveDraft();startActivity(new Intent(this,EvidenceActivity.class).putExtra("incident_id","DRAFT"));});c.addView(evidence);Button draft=Ui.outlineButton(this,getString(R.string.report_gen_draft),Ui.PRIMARY);draft.setOnClickListener(v->showDraft());c.addView(draft);draftStatus=Ui.caption(this,getString(R.string.report_draft_status_none));c.addView(draftStatus);
        declaration=new CheckBox(this);declaration.setText(getString(R.string.report_declare));declaration.setTextColor(Ui.TEXT);declaration.setPadding(0,12,0,8);c.addView(declaration);Button submit=Ui.button(this,getString(R.string.report_submit),Ui.SUCCESS);submit.setOnClickListener(v->submit());c.addView(submit);Button save=Ui.outlineButton(this,getString(R.string.report_save_draft),Ui.MUTED);save.setOnClickListener(v->{saveDraft();Ui.toast(this,getString(R.string.report_saved_toast));finish();});c.addView(save);setContentView(screen);}
    private View progressCard(){LinearLayout card=Ui.card(this);card.addView(Ui.text(this,getString(R.string.report_workflow),11,Ui.PRIMARY,true));card.addView(Ui.text(this,getString(R.string.report_workflow_steps),14,Ui.TEXT,true));card.addView(Ui.caption(this,getString(R.string.report_workflow_note)));return card;}
    private Spinner spinner(String[] items){Spinner s=new Spinner(this);s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,items));s.setBackground(Ui.round(0xFFFFFFFF,16,Ui.DIVIDER,1));s.setPadding(14,10,14,10);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,Ui.dp(this,56));p.setMargins(0,7,0,7);s.setLayoutParams(p);return s;}
    private void saveDraft(){try{JSONObject o=new JSONObject();o.put("category",category.getSelectedItemPosition());o.put("platform",platform.getSelectedItemPosition());o.put("title",title.getText().toString());o.put("description",description.getText().toString());o.put("period",period.getText().toString());o.put("account",account.getText().toString());o.put("amount",amount.getText().toString());AppPrefs.setDraft(this,o.toString());}catch(Exception ignored){}}
    private void restoreDraft(){String raw=AppPrefs.draft(this);if(raw==null||raw.trim().isEmpty())return;try{JSONObject o=new JSONObject(raw);category.setSelection(o.optInt("category"));platform.setSelection(o.optInt("platform"));title.setText(o.optString("title"));description.setText(o.optString("description"));period.setText(o.optString("period"));account.setText(o.optString("account"));amount.setText(o.optString("amount"));Ui.toast(this,getString(R.string.report_restored_toast));}catch(Exception ignored){}}
    private void showDraft(){String facts=description.getText().toString().trim();if(facts.isEmpty()){Ui.toast(this,getString(R.string.report_draft_error));return;}String text="COMPLAINT DRAFT — REQUIRES OFFICER REVIEW\n\nI wish to report a case of "+category.getSelectedItem()+" that occurred through "+platform.getSelectedItem()+".\n\nFacts supplied by me:\n"+facts+"\n\nSuspected account/reference:\n"+account.getText()+"\n\nRequested action:\nPlease preserve relevant digital records, review the attached original evidence and advise me on the appropriate formal process.\n\nAutomated note: suggested legal sections and final wording must be verified by an authorized officer.";new AlertDialog.Builder(this).setTitle(getString(R.string.report_draft_preview_title)).setMessage(text).setNegativeButton(getString(R.string.report_edit_facts),null).setPositiveButton(getString(R.string.report_use_structure),(d,w)->draftStatus.setText(getString(R.string.report_draft_status_generated))).show();}
    private void submit(){
        String t=title.getText().toString().trim(),d=description.getText().toString().trim();
        if(t.isEmpty()||d.length()<15){Ui.toast(this,getString(R.string.report_error_title_desc));return;}
        if(!declaration.isChecked()){Ui.toast(this,getString(R.string.report_error_declare));return;}
        String severity=danger.isChecked()?"critical":category.getSelectedItemPosition()==5||category.getSelectedItemPosition()==8?"high":"medium";
        Incident i=IncidentRepository.get(this).createCyber(String.valueOf(category.getSelectedItem()),t,d,severity);
        AppPrefs.setDraft(this,"");
        
        com.cybersafety.guardian.core.ApiClient.submitCyberReport(
            String.valueOf(category.getSelectedItem()), t, d, account.getText().toString(), amount.getText().toString(), 
            new com.cybersafety.guardian.core.ApiClient.ApiCallback() {
                @Override public void onSuccess(JSONObject response) {
                    android.util.Log.d("CyberReport", "Synced to backend successfully");
                }
                @Override public void onError(Exception e) {
                    android.util.Log.e("CyberReport", "Failed to sync cyber report", e);
                }
            }
        );

        new AlertDialog.Builder(this).setTitle(getString(R.string.report_submitted_title)).setMessage(String.format(getString(R.string.report_submitted_msg), i.id)).setCancelable(false).setPositiveButton(getString(R.string.report_track),(x,w)->{Intent in=new Intent(this,IncidentDetailActivity.class);in.putExtra("incident_id",i.id);startActivity(in);finish();}).show();
    }
    @Override protected void onPause(){super.onPause();if(title!=null)saveDraft();}
}
