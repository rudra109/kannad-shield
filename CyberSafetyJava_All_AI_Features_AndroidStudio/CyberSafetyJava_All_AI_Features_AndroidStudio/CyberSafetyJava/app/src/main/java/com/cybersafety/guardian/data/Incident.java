package com.cybersafety.guardian.data;

import org.json.JSONException;
import org.json.JSONObject;
import java.util.Locale;

public final class Incident {
    public String id;
    public String type;
    public String category;
    public String title;
    public String description;
    public String status;
    public String severity;
    public boolean silent;
    public String triggerSource;
    public long createdAt;
    public String location;
    public String syncState;

    public Incident(String id, String type, String category, String title, String description,
                    String status, String severity, boolean silent, String triggerSource,
                    long createdAt, String location, String syncState) {
        this.id=id; this.type=type; this.category=category; this.title=title; this.description=description;
        this.status=status; this.severity=severity; this.silent=silent; this.triggerSource=triggerSource;
        this.createdAt=createdAt; this.location=location; this.syncState=syncState;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o=new JSONObject();
        o.put("id",id); o.put("type",type); o.put("category",category); o.put("title",title);
        o.put("description",description); o.put("status",status); o.put("severity",severity);
        o.put("silent",silent); o.put("triggerSource",triggerSource); o.put("createdAt",createdAt);
        o.put("location",location); o.put("syncState",syncState); return o;
    }

    public static Incident fromJson(JSONObject o){
        return new Incident(o.optString("id"),o.optString("type"),o.optString("category"),
                o.optString("title"),o.optString("description"),o.optString("status","open"),
                o.optString("severity","medium"),o.optBoolean("silent"),o.optString("triggerSource"),
                o.optLong("createdAt"),o.optString("location"),o.optString("syncState","synced"));
    }

    public String shortId(){
        if(id==null) return "—";
        String compact=id.replace("INC-","");
        return compact.length()>8?compact.substring(compact.length()-8):compact;
    }

    public String statusLabel(){return status==null?"UNKNOWN":status.replace('_',' ').toUpperCase(Locale.ROOT);}
}
