package com.cybersafety.guardian.data;
import android.content.Context;
import android.content.SharedPreferences;
import com.cybersafety.guardian.core.SecureBox;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class OfflineQueue {
    private final SharedPreferences p;
    public OfflineQueue(Context c){p=c.getApplicationContext().getSharedPreferences("offline_queue",Context.MODE_PRIVATE);}
    public synchronized String enqueue(String type,String payload){String id=UUID.randomUUID().toString();try{JSONArray a=raw();JSONObject o=new JSONObject();o.put("id",id);o.put("type",type);o.put("payloadEncrypted",SecureBox.encrypt(payload));o.put("createdAt",System.currentTimeMillis());o.put("retryCount",0);o.put("state","queued");a.put(o);p.edit().putString("items",a.toString()).apply();}catch(Exception ignored){}return id;}
    public synchronized int count(){return raw().length();}
    public synchronized List<JSONObject> items(){List<JSONObject> out=new ArrayList<>();JSONArray a=raw();for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null)out.add(o);}return out;}
    public synchronized void clear(){p.edit().remove("items").apply();}
    private JSONArray raw(){try{return new JSONArray(p.getString("items","[]"));}catch(Exception e){return new JSONArray();}}
}
