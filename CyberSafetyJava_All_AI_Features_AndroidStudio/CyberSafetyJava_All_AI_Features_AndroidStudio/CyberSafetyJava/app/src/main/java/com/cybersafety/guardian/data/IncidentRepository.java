package com.cybersafety.guardian.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.cybersafety.guardian.core.HashUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class IncidentRepository {
    private static IncidentRepository instance;
    private final SharedPreferences store;
    private static final String INCIDENTS="incidents_json", EVIDENCE="evidence_json", CONTACTS="contacts_json";
    private IncidentRepository(Context c){store=c.getApplicationContext().getSharedPreferences("cybershield_repository",Context.MODE_PRIVATE);}
    public static synchronized IncidentRepository get(Context c){if(instance==null)instance=new IncidentRepository(c);return instance;}

    public synchronized Incident createPhysical(boolean silent,String trigger,String location,String syncState){
        String id="INC-P-"+System.currentTimeMillis();
        Incident i=new Incident(id,"physical","Emergency",silent?"Silent emergency":"Physical emergency",
                "Emergency alert initiated from the Android application.",syncState.equals("queued")?"open":"dispatched",
                "critical",silent,trigger,System.currentTimeMillis(),location,syncState);
        saveIncident(i);return i;
    }

    public synchronized Incident createCyber(String category,String title,String description,String severity){
        Incident i=new Incident("INC-C-"+System.currentTimeMillis(),"cyber",category,title,description,
                "open",severity,false,"report_form",System.currentTimeMillis(),"Not applicable","synced");
        saveIncident(i);return i;
    }

    public synchronized void saveIncident(Incident incident){
        List<Incident> all=listIncidents(); boolean replaced=false;
        for(int n=0;n<all.size();n++) if(all.get(n).id.equals(incident.id)){all.set(n,incident);replaced=true;break;}
        if(!replaced)all.add(incident);writeIncidents(all);
    }
    public synchronized Incident getIncident(String id){for(Incident i:listIncidents())if(i.id.equals(id))return i;return null;}
    public synchronized List<Incident> listIncidents(){
        List<Incident> out=new ArrayList<>();
        try{JSONArray a=new JSONArray(store.getString(INCIDENTS,"[]"));for(int x=0;x<a.length();x++)out.add(Incident.fromJson(a.getJSONObject(x)));}catch(Exception ignored){}
        Collections.sort(out,new Comparator<Incident>(){public int compare(Incident a,Incident b){return Long.compare(b.createdAt,a.createdAt);}});return out;
    }
    private void writeIncidents(List<Incident> all){try{JSONArray a=new JSONArray();for(Incident i:all)a.put(i.toJson());store.edit().putString(INCIDENTS,a.toString()).apply();}catch(Exception ignored){}}

    public synchronized EvidenceItem addEvidence(String incidentId,String name,String uri,String mime,long size){
        String previous="GENESIS";List<EvidenceItem> all=listEvidence(incidentId);if(!all.isEmpty())previous=all.get(all.size()-1).chainHash;
        String hash=HashUtils.sha256(name+"|"+uri+"|"+size+"|"+System.currentTimeMillis());
        String chain=HashUtils.sha256(previous+"|"+hash);
        EvidenceItem item=new EvidenceItem("EV-"+UUID.randomUUID().toString().substring(0,8).toUpperCase(Locale.ROOT),incidentId,name,uri,mime,size,"verified",hash,chain,new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.getDefault()).format(new java.util.Date()));
        List<EvidenceItem> every=listAllEvidence();every.add(item);writeEvidence(every);return item;
    }
    public synchronized List<EvidenceItem> listEvidence(String incidentId){List<EvidenceItem> out=new ArrayList<>();for(EvidenceItem e:listAllEvidence())if(incidentId==null||incidentId.equals(e.incidentId))out.add(e);return out;}
    private List<EvidenceItem> listAllEvidence(){List<EvidenceItem> out=new ArrayList<>();try{JSONArray a=new JSONArray(store.getString(EVIDENCE,"[]"));for(int x=0;x<a.length();x++)out.add(EvidenceItem.fromJson(a.getJSONObject(x)));}catch(Exception ignored){}return out;}
    private void writeEvidence(List<EvidenceItem> all){try{JSONArray a=new JSONArray();for(EvidenceItem e:all)a.put(e.toJson());store.edit().putString(EVIDENCE,a.toString()).apply();}catch(Exception ignored){}}

    public synchronized List<TrustedContact> listContacts(){List<TrustedContact> out=new ArrayList<>();try{JSONArray a=new JSONArray(store.getString(CONTACTS,"[]"));for(int x=0;x<a.length();x++)out.add(TrustedContact.fromJson(a.getJSONObject(x)));}catch(Exception ignored){}return out;}
    public synchronized void saveContact(TrustedContact c){List<TrustedContact> all=listContacts();boolean found=false;for(int i=0;i<all.size();i++)if(all.get(i).id.equals(c.id)){all.set(i,c);found=true;}if(!found)all.add(c);writeContacts(all);}
    public synchronized void deleteContact(String id){List<TrustedContact> all=listContacts();List<TrustedContact> keep=new ArrayList<>();for(TrustedContact c:all)if(!c.id.equals(id))keep.add(c);writeContacts(keep);}
    private void writeContacts(List<TrustedContact> all){try{JSONArray a=new JSONArray();for(TrustedContact c:all)a.put(c.toJson());store.edit().putString(CONTACTS,a.toString()).apply();}catch(Exception ignored){}}

    public synchronized void seedDemoData(){
        if(store.getBoolean("seeded",false))return;
        Incident demo=new Incident("INC-C-DEMO01","cyber","Phishing","Suspicious banking message","A suspicious verification link was received through SMS.","resolved","medium",false,"report_form",System.currentTimeMillis()-86400000L,"Not applicable","synced");
        saveIncident(demo);store.edit().putBoolean("seeded",true).apply();
    }
}
