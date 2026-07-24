package com.cybersafety.guardian.features.scan;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Ui;
import java.util.ArrayList;
import java.util.List;

public class ExposureScannerActivity extends BaseActivity {
    private final List<CheckBox> checks=new ArrayList<>();private LinearLayout result;
    private String[][] getItems() {
        return new String[][]{
            {getString(R.string.exp_t1_title),getString(R.string.exp_t1_desc)},
            {getString(R.string.exp_t2_title),getString(R.string.exp_t2_desc)},
            {getString(R.string.exp_t3_title),getString(R.string.exp_t3_desc)},
            {getString(R.string.exp_t4_title),getString(R.string.exp_t4_desc)},
            {getString(R.string.exp_t5_title),getString(R.string.exp_t5_desc)},
            {getString(R.string.exp_t6_title),getString(R.string.exp_t6_desc)},
            {getString(R.string.exp_t7_title),getString(R.string.exp_t7_desc)},
            {getString(R.string.exp_t8_title),getString(R.string.exp_t8_desc)}
        };
    }
    @Override protected void onCreate(Bundle s){super.onCreate(s);LinearLayout screen=Ui.screen(this,getString(R.string.exposure_title),getString(R.string.exposure_sub));LinearLayout c=Ui.contentOf(screen);c.addView(Ui.caption(this,getString(R.string.exposure_caption)));for(String[] i:getItems()){CheckBox b=new CheckBox(this);b.setText(i[0]);b.setTextColor(Ui.TEXT);b.setTextSize(14);b.setPadding(0,8,0,8);checks.add(b);c.addView(b);}Button score=Ui.button(this,getString(R.string.exposure_calc),Ui.PRIMARY);score.setOnClickListener(v->calculate());c.addView(score);result=Ui.column(this);c.addView(result);setContentView(screen);}
    private void calculate(){int selected=0;for(CheckBox b:checks)if(b.isChecked())selected++;int score=Math.round(selected*100f/checks.size());int color=score>=65?Ui.DANGER:score>=35?Ui.WARNING:Ui.SUCCESS;result.removeAllViews();LinearLayout card=Ui.card(this);TextView n=Ui.text(this,score+"",52,color,true);n.setGravity(Gravity.CENTER);card.addView(n);TextView l=Ui.text(this,score>=65?getString(R.string.exposure_high):score>=35?getString(R.string.exposure_mod):getString(R.string.exposure_low),15,color,true);l.setGravity(Gravity.CENTER);card.addView(l);card.addView(Ui.text(this,getString(R.string.exposure_fixes),15,Ui.TEXT,true));String[][] items = getItems();for(int i=0;i<checks.size();i++)if(checks.get(i).isChecked())card.addView(Ui.text(this,String.format(getString(R.string.exposure_bullet), items[i][1]),13,Ui.MUTED,false));if(selected==0)card.addView(Ui.caption(this,getString(R.string.exposure_empty)));result.addView(card);}
}
