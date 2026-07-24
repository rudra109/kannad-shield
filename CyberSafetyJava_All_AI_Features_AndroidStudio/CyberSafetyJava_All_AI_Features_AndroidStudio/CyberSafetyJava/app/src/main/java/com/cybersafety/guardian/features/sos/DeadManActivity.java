package com.cybersafety.guardian.features.sos;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.data.Incident;
import com.cybersafety.guardian.data.IncidentRepository;
import com.cybersafety.guardian.data.OfflineQueue;

public class DeadManActivity extends BaseActivity {
    private TextView timerText,state;private CountDownTimer timer;private long interval=120000;private String incidentId;
    @Override protected void onCreate(Bundle s){super.onCreate(s);incidentId=getIntent().getStringExtra("incident_id");render();startTimer();}
    private void render(){LinearLayout screen=Ui.screen(this,getString(R.string.deadman_title),getString(R.string.deadman_sub));LinearLayout c=Ui.contentOf(screen);LinearLayout card=Ui.card(this);timerText=Ui.text(this,"02:00",54,Ui.WARNING,true);timerText.setGravity(Gravity.CENTER);card.addView(timerText);state=Ui.text(this,getString(R.string.deadman_state_default),14,Ui.MUTED,false);state.setGravity(Gravity.CENTER);card.addView(state);c.addView(card);Button safe=Ui.button(this,getString(R.string.deadman_safe_btn),Ui.SUCCESS);safe.setOnClickListener(v->{startTimer();Ui.toast(this,getString(R.string.deadman_checkin_toast));});c.addView(safe);Button escalate=Ui.button(this,getString(R.string.deadman_escalate_btn),Ui.DANGER);escalate.setOnClickListener(v->escalate());c.addView(escalate);c.addView(Ui.caption(this,getString(R.string.deadman_caption)));setContentView(screen);}
    private void startTimer(){if(timer!=null)timer.cancel();state.setText(getString(R.string.deadman_state_default));timer=new CountDownTimer(interval,1000){public void onTick(long m){long sec=m/1000;timerText.setText(String.format("%02d:%02d",sec/60,sec%60));}public void onFinish(){timerText.setText("00:00");escalate();}}.start();}
    private void escalate(){if(timer!=null)timer.cancel();Incident i=IncidentRepository.get(this).getIncident(incidentId);if(i!=null){i.status="en_route";i.severity="critical";IncidentRepository.get(this).saveIncident(i);}new OfflineQueue(this).enqueue("DEADMAN_ESCALATION","{\"incidentId\":\""+incidentId+"\"}");state.setText(getString(R.string.deadman_esc_queued));state.setTextColor(Ui.DANGER);Ui.info(this,getString(R.string.deadman_esc_title),getString(R.string.deadman_esc_msg));}
    @Override protected void onDestroy(){if(timer!=null)timer.cancel();super.onDestroy();}
}
