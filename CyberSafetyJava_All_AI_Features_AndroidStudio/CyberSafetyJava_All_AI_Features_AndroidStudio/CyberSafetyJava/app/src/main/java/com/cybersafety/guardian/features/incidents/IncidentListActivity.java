package com.cybersafety.guardian.features.incidents;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Nav;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.data.Incident;
import com.cybersafety.guardian.data.IncidentRepository;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class IncidentListActivity extends BaseActivity {
    private LinearLayout list;private EditText search;
    @Override protected void onCreate(Bundle s){super.onCreate(s);LinearLayout screen=Ui.screen(this,getString(R.string.incident_list_title),getString(R.string.incident_list_sub));LinearLayout c=Ui.contentOf(screen);search=Ui.input(this,getString(R.string.search_incidents_hint));c.addView(search);search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int b,int c){refresh(s.toString());}public void afterTextChanged(android.text.Editable e){}});list=Ui.column(this);c.addView(list);setContentView(screen);refresh("");}
    @Override protected void onResume(){super.onResume();if(list!=null)refresh(search==null?"":search.getText().toString());}
    private void refresh(String q){list.removeAllViews();String query=q==null?"":q.toLowerCase(Locale.ROOT);List<Incident> all=IncidentRepository.get(this).listIncidents();int shown=0;for(Incident i:all){String hay=(i.title+" "+i.category+" "+i.id+" "+i.status).toLowerCase(Locale.ROOT);if(!query.isEmpty()&&!hay.contains(query))continue;shown++;LinearLayout card=Ui.card(this);LinearLayout row=Ui.row(this);TextView icon=Ui.text(this,i.type.equals("physical")?"!":"#",22,i.type.equals("physical")?Ui.DANGER:Ui.PRIMARY,true);row.addView(icon,new LinearLayout.LayoutParams(Ui.dp(this,40),Ui.dp(this,40)));LinearLayout labels=Ui.column(this);labels.addView(Ui.text(this,i.title,15,Ui.TEXT,true));labels.addView(Ui.text(this,i.category+" • "+new SimpleDateFormat("dd MMM yyyy",Locale.getDefault()).format(new Date(i.createdAt)),12,Ui.MUTED,false));labels.addView(Ui.text(this,i.id,10,Ui.MUTED,false));row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));row.addView(Ui.chip(this,i.statusLabel(),("closed".equals(i.status)||"resolved".equals(i.status))?Ui.SUCCESS:Ui.WARNING));card.addView(row);card.setOnClickListener(v->Nav.openWith(this,IncidentDetailActivity.class,"incident_id",i.id));list.addView(card);}if(shown==0)list.addView(Ui.caption(this,getString(R.string.no_incidents_search)));}
}
