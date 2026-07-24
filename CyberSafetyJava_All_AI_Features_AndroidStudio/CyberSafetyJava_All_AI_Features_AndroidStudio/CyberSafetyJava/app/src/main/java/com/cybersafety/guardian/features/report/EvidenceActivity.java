package com.cybersafety.guardian.features.report;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.core.BaseActivity;
import com.cybersafety.guardian.core.Ui;
import com.cybersafety.guardian.data.EvidenceItem;
import com.cybersafety.guardian.data.IncidentRepository;
import java.util.List;

public class EvidenceActivity extends BaseActivity {
    private static final int PICK=707;private String incidentId;private LinearLayout list;
    @Override protected void onCreate(Bundle s){super.onCreate(s);incidentId=getIntent().getStringExtra("incident_id");if(incidentId==null)incidentId="DRAFT";render();}
    private void render(){LinearLayout screen=Ui.screen(this,getString(R.string.incident_evidence_vault),String.format(getString(R.string.evidence_sub), incidentId));LinearLayout c=Ui.contentOf(screen);LinearLayout notice=Ui.card(this);notice.addView(Ui.text(this,getString(R.string.evidence_rules_title),16,Ui.TEXT,true));notice.addView(Ui.caption(this,getString(R.string.evidence_rules_msg)));c.addView(notice);Button choose=Ui.button(this,getString(R.string.evidence_choose),Ui.PRIMARY);choose.setOnClickListener(v->pick());c.addView(choose);list=Ui.column(this);c.addView(list);refresh();Button done=Ui.button(this,getString(R.string.evidence_done),Ui.SUCCESS);done.setOnClickListener(v->finish());c.addView(done);setContentView(screen);}
    private void pick(){new AlertDialog.Builder(this).setTitle(getString(R.string.evidence_notice_title)).setMessage(getString(R.string.evidence_notice_msg)).setNegativeButton(getString(R.string.evidence_cancel),null).setPositiveButton(getString(R.string.evidence_choose_file),(d,w)->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/*","audio/*","text/*","application/pdf"});startActivityForResult(i,PICK);}).show();}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req!=PICK||result!=RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}String name="evidence-file",mime=getContentResolver().getType(uri);long size=0;try(Cursor cur=getContentResolver().query(uri,null,null,null,null)){if(cur!=null&&cur.moveToFirst()){int ni=cur.getColumnIndex(OpenableColumns.DISPLAY_NAME),si=cur.getColumnIndex(OpenableColumns.SIZE);if(ni>=0)name=cur.getString(ni);if(si>=0)size=cur.getLong(si);}}catch(Exception ignored){}EvidenceItem item=IncidentRepository.get(this).addEvidence(incidentId,name,uri.toString(),mime==null?"application/octet-stream":mime,size);Ui.info(this,getString(R.string.evidence_receipt_title),String.format(getString(R.string.evidence_receipt_msg), item.id, shortHash(item.fileHash), shortHash(item.chainHash)));refresh();}
    private void refresh(){list.removeAllViews();List<EvidenceItem> items=IncidentRepository.get(this).listEvidence(incidentId);if(items.isEmpty()){list.addView(Ui.caption(this,getString(R.string.evidence_no_evidence)));return;}for(EvidenceItem e:items){LinearLayout card=Ui.card(this);LinearLayout r=Ui.row(this);TextView icon=Ui.text(this,e.mimeType.startsWith("image")?"▧":"▤",25,Ui.PRIMARY,true);r.addView(icon,new LinearLayout.LayoutParams(Ui.dp(this,42),Ui.dp(this,42)));LinearLayout labels=Ui.column(this);labels.addView(Ui.text(this,e.name,14,Ui.TEXT,true));labels.addView(Ui.text(this,formatSize(e.size)+"  •  "+e.uploadState,11,Ui.MUTED,false));r.addView(labels,new LinearLayout.LayoutParams(0,-2,1));r.addView(Ui.chip(this,getString(R.string.evidence_verified),Ui.SUCCESS));card.addView(r);card.addView(Ui.keyValue(this,getString(R.string.evidence_id_key),e.id));card.addView(Ui.keyValue(this,getString(R.string.evidence_hash_key),shortHash(e.fileHash)));card.setOnClickListener(v->Ui.info(this,getString(R.string.evidence_tech_details),String.format(getString(R.string.evidence_tech_details_msg), e.uri, e.fileHash, e.chainHash, e.timestamp)));list.addView(card);}}
    private String shortHash(String h){return h==null?"—":h.substring(0,Math.min(16,h.length()))+"…";}
    private String formatSize(long b){if(b<1024)return b+" B";if(b<1024*1024)return String.format("%.1f KB",b/1024f);return String.format("%.1f MB",b/(1024f*1024f));}
}
