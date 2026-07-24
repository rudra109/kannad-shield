package com.cybersafety.guardian.data;
import org.json.JSONException;
import org.json.JSONObject;
public final class TrustedContact {
    public String id,name,phone,relationship,lastStatus;
    public int priority;
    public TrustedContact(String id,String name,String phone,String relationship,int priority,String lastStatus){this.id=id;this.name=name;this.phone=phone;this.relationship=relationship;this.priority=priority;this.lastStatus=lastStatus;}
    public JSONObject toJson() throws JSONException {JSONObject o=new JSONObject();o.put("id",id);o.put("name",name);o.put("phone",phone);o.put("relationship",relationship);o.put("priority",priority);o.put("lastStatus",lastStatus);return o;}
    public static TrustedContact fromJson(JSONObject o){return new TrustedContact(o.optString("id"),o.optString("name"),o.optString("phone"),o.optString("relationship"),o.optInt("priority"),o.optString("lastStatus"));}
}
