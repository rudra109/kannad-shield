package com.cybersafety.guardian.features.settings;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.data.IncidentRepository;
import com.cybersafety.guardian.data.TrustedContact;
import java.util.List;
import java.util.UUID;

public class ContactsActivity extends BaseActivity {
    private LinearLayout list;
    @Override protected void onCreate(Bundle s){super.onCreate(s);render();}
    private void render(){LinearLayout screen=Ui.screen(this,getString(R.string.contacts_title),getString(R.string.contacts_sub));LinearLayout c=Ui.contentOf(screen);c.addView(Ui.caption(this,getString(R.string.contacts_caption)));Button add=Ui.button(this,getString(R.string.contacts_add),Ui.PRIMARY);add.setOnClickListener(v->form(null));c.addView(add);list=Ui.column(this);c.addView(list);refresh();setContentView(screen);}
    private void refresh(){list.removeAllViews();List<TrustedContact> all=IncidentRepository.get(this).listContacts();if(all.isEmpty()){list.addView(Ui.caption(this,getString(R.string.contacts_empty)));return;}for(TrustedContact x:all){LinearLayout card=Ui.card(this);card.addView(Ui.text(this,x.name,16,Ui.TEXT,true));card.addView(Ui.text(this,x.relationship+" • "+x.phone,13,Ui.MUTED,false));card.addView(Ui.keyValue(this,getString(R.string.contacts_priority),String.valueOf(x.priority)));card.addView(Ui.keyValue(this,getString(R.string.contacts_last_test),x.lastStatus));Button test=Ui.outlineButton(this,getString(R.string.contacts_test_alert),Ui.SUCCESS);test.setOnClickListener(v->{x.lastStatus=getString(R.string.contacts_delivered);IncidentRepository.get(this).saveContact(x);Ui.toast(this,getString(R.string.contacts_test_toast));refresh();});card.addView(test);Button edit=Ui.outlineButton(this,getString(R.string.contacts_edit),Ui.PRIMARY);edit.setOnClickListener(v->form(x));card.addView(edit);Button delete=Ui.outlineButton(this,getString(R.string.contacts_remove),Ui.DANGER);delete.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(getString(R.string.contacts_remove_title)).setMessage(String.format(getString(R.string.contacts_remove_msg), x.name)).setNegativeButton(getString(R.string.contacts_cancel),null).setPositiveButton(getString(R.string.contacts_remove),(d,w)->{IncidentRepository.get(this).deleteContact(x.id);refresh();}).show());card.addView(delete);list.addView(card);}}
    private void form(TrustedContact existing){LinearLayout box=Ui.column(this);box.setPadding(24,0,24,0);EditText name=Ui.input(this,getString(R.string.contacts_name)),phone=Ui.input(this,getString(R.string.contacts_phone)),relation=Ui.input(this,getString(R.string.contacts_relationship));phone.setInputType(InputType.TYPE_CLASS_PHONE);if(existing!=null){name.setText(existing.name);phone.setText(existing.phone);relation.setText(existing.relationship);}box.addView(name);box.addView(phone);box.addView(relation);new AlertDialog.Builder(this).setTitle(existing==null?getString(R.string.contacts_add_title):getString(R.string.contacts_edit_title)).setView(box).setNegativeButton(getString(R.string.contacts_cancel),null).setPositiveButton(getString(R.string.contacts_save),(d,w)->{String n=name.getText().toString().trim(),p=phone.getText().toString().trim();if(n.isEmpty()||p.isEmpty()){Ui.toast(this,getString(R.string.contacts_req_msg));return;}IncidentRepository.get(this).saveContact(new TrustedContact(existing==null?UUID.randomUUID().toString():existing.id,n,p,relation.getText().toString().trim(),existing==null?IncidentRepository.get(this).listContacts().size()+1:existing.priority,existing==null?getString(R.string.contacts_not_tested):existing.lastStatus));refresh();}).show();}
}
