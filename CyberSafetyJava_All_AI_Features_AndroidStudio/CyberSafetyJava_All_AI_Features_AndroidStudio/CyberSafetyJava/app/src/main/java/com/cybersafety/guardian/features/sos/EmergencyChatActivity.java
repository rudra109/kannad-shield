package com.cybersafety.guardian.features.sos;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Ui;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class EmergencyChatActivity extends BaseActivity {
    private LinearLayout messages;private String incidentId;
    @Override protected void onCreate(Bundle s){super.onCreate(s);incidentId=getIntent().getStringExtra("incident_id");LinearLayout screen=Ui.screen(this,getString(R.string.chat_title),String.format(getString(R.string.chat_sub), incidentId==null?"—":incidentId));LinearLayout c=Ui.contentOf(screen);c.addView(Ui.caption(this,getString(R.string.chat_caption)));messages=Ui.column(this);addBubble(getString(R.string.chat_desk),getString(R.string.chat_desk_msg),false);c.addView(messages);LinearLayout quick=Ui.row(this);String[] options={getString(R.string.chat_quick1),getString(R.string.chat_quick2),getString(R.string.chat_quick3)};for(String x:options){Button b=Ui.outlineButton(this,x,Ui.PRIMARY);b.setTextSize(11);b.setOnClickListener(v->addBubble(getString(R.string.chat_you),x,true));quick.addView(b,new LinearLayout.LayoutParams(0,-2,1));}c.addView(quick);EditText input=Ui.multiline(this,getString(R.string.chat_input));input.setMinLines(2);c.addView(input);Button send=Ui.button(this,getString(R.string.chat_send),Ui.PRIMARY);send.setOnClickListener(v->{String m=input.getText().toString().trim();if(m.isEmpty())return;addBubble(getString(R.string.chat_you),m,true);input.setText("");Ui.toast(this,getString(R.string.chat_queued));});c.addView(send);setContentView(screen);}
    private void addBubble(String who,String message,boolean mine){LinearLayout b=Ui.card(this);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams((int)(getResources().getDisplayMetrics().widthPixels*0.82),-2);p.gravity=mine?Gravity.END:Gravity.START;p.setMargins(0,6,0,6);b.setLayoutParams(p);b.addView(Ui.text(this,who,12,mine?Ui.PRIMARY:Ui.SUCCESS,true));b.addView(Ui.text(this,message,14,Ui.TEXT,false));b.addView(Ui.text(this,String.format(getString(R.string.chat_time_queued), new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date())),10,Ui.MUTED,false));messages.addView(b);}
}
