package com.cybersafety.guardian.features.safety;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.LinearLayout;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Ui;

public class AwarenessActivity extends BaseActivity {
    @Override protected void onCreate(Bundle s){
        super.onCreate(s);
        final String[][] topics={
                {getString(R.string.aware_t1_title),getString(R.string.aware_t1_desc)},
                {getString(R.string.aware_t2_title),getString(R.string.aware_t2_desc)},
                {getString(R.string.aware_t3_title),getString(R.string.aware_t3_desc)},
                {getString(R.string.aware_t4_title),getString(R.string.aware_t4_desc)},
                {getString(R.string.aware_t5_title),getString(R.string.aware_t5_desc)},
                {getString(R.string.aware_t6_title),getString(R.string.aware_t6_desc)},
                {getString(R.string.aware_t7_title),getString(R.string.aware_t7_desc)},
                {getString(R.string.aware_t8_title),getString(R.string.aware_t8_desc)}
        };
        LinearLayout screen=Ui.screen(this,getString(R.string.aware_title),getString(R.string.aware_sub));
        LinearLayout c=Ui.contentOf(screen);
        c.addView(Ui.caption(this,getString(R.string.aware_caption)));
        for(String[] t:topics)c.addView(Ui.actionCard(this,"✓",t[0],shorten(t[1]),Ui.SUCCESS,v->new AlertDialog.Builder(this).setTitle(t[0]).setMessage(t[1]+"\n\n"+getString(R.string.aware_checklist)).setPositiveButton(getString(R.string.aware_mark),null).show()));
        setContentView(screen);
    }
    private String shorten(String s){return s.length()>76?s.substring(0,73)+"…":s;}
}
