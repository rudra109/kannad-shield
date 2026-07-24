package com.cybersafety.guardian.wear;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class WearMainActivity extends Activity {
    private TextView state;
    @Override protected void onCreate(Bundle b){super.onCreate(b);render();}
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private void render(){
        android.widget.ScrollView scroll=new android.widget.ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(12),dp(12),dp(12),dp(12));
        root.setBackgroundColor(0xFF07111F);
        TextView title=text("CyberShield",20,Color.WHITE,true);
        root.addView(title);
        state=text("Phone bridge ready for adapter",11,0xFFB9C7DA,false);
        root.addView(state);
        Button sos=button("SOS",0xFFF0445E);
        sos.setTextSize(26);
        sos.setOnClickListener(v->confirm(false));
        root.addView(sos,new LinearLayout.LayoutParams(-1,dp(60)));
        Button silent=button("Silent SOS",0xFF6C63FF);
        silent.setOnClickListener(v->confirm(true));
        root.addView(silent,new LinearLayout.LayoutParams(-1,dp(48)));
        Button safe=button("I am safe",0xFF1AA981);
        safe.setOnClickListener(v->{vibrate();state.setText("Check-in command queued (demo)");});
        root.addView(safe,new LinearLayout.LayoutParams(-1,dp(48)));
        Button call=button("Call 112",0xFF24395B);
        call.setOnClickListener(v->startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))));
        root.addView(call,new LinearLayout.LayoutParams(-1,dp(48)));
        TextView note=text("Integrate Wear Data Layer in production. Never show “sent” until phone/backend confirms.",9,0xFF8FA0B6,false);
        note.setGravity(Gravity.CENTER);
        root.addView(note);
        scroll.addView(root, new android.widget.FrameLayout.LayoutParams(-1,-2));
        setContentView(scroll);
    }
    private void confirm(boolean silent){new AlertDialog.Builder(this).setTitle(silent?"Silent SOS":"Emergency SOS").setMessage("Send command to the paired phone adapter?").setNegativeButton("Cancel",null).setPositiveButton("Send",(d,w)->{vibrate();state.setText("Pending phone/backend confirmation");}).show();}
    private void vibrate(){Vibrator v=(Vibrator)getSystemService(VIBRATOR_SERVICE);if(v!=null)v.vibrate(VibrationEffect.createOneShot(180,VibrationEffect.DEFAULT_AMPLITUDE));}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);if(bold)t.setTypeface(null,android.graphics.Typeface.BOLD);t.setPadding(4,6,4,6);return t;}
    private Button button(String s,int color){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setTextSize(15);b.setAllCaps(false);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));return b;}
}
