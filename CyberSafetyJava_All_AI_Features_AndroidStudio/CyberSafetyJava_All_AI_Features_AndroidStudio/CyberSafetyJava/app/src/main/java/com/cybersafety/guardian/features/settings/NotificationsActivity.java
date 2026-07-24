package com.cybersafety.guardian.features.settings;

import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Ui;

public class NotificationsActivity extends BaseActivity {
    @Override protected void onCreate(Bundle s){super.onCreate(s);LinearLayout screen=Ui.screen(this,getString(R.string.notif_title),getString(R.string.notif_sub));LinearLayout c=Ui.contentOf(screen);String[] on={getString(R.string.notif_opt1),getString(R.string.notif_opt2),getString(R.string.notif_opt3),getString(R.string.notif_opt4),getString(R.string.notif_opt5),getString(R.string.notif_opt6),getString(R.string.notif_opt7)};for(String x:on){CheckBox b=new CheckBox(this);b.setText(x);b.setTextColor(Ui.TEXT);b.setTextSize(14);b.setChecked(true);b.setPadding(0,8,0,8);c.addView(b);}CheckBox awareness=new CheckBox(this);awareness.setText(getString(R.string.notif_aware));awareness.setTextColor(Ui.TEXT);c.addView(awareness);LinearLayout privateCard=Ui.card(this);privateCard.addView(Ui.text(this,getString(R.string.notif_privacy_title),16,Ui.TEXT,true));privateCard.addView(Ui.caption(this,getString(R.string.notif_privacy_msg)));c.addView(privateCard);c.addView(Ui.actionCard(this,"✓",getString(R.string.notif_channels_title),getString(R.string.notif_channels_msg),Ui.SUCCESS,v->Ui.toast(this,getString(R.string.notif_saved))));setContentView(screen);}
}
