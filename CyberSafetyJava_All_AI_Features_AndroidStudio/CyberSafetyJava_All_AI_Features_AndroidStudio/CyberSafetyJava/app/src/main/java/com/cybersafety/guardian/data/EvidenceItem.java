package com.cybersafety.guardian.data;

import org.json.JSONException;
import org.json.JSONObject;

public final class EvidenceItem {
    public String id, incidentId, name, uri, mimeType, uploadState, fileHash, chainHash, timestamp;
    public long size;
    public EvidenceItem(String id,String incidentId,String name,String uri,String mimeType,long size,
                        String uploadState,String fileHash,String chainHash,String timestamp){
        this.id=id;this.incidentId=incidentId;this.name=name;this.uri=uri;this.mimeType=mimeType;
        this.size=size;this.uploadState=uploadState;this.fileHash=fileHash;this.chainHash=chainHash;this.timestamp=timestamp;
    }
    public JSONObject toJson() throws JSONException {JSONObject o=new JSONObject();o.put("id",id);o.put("incidentId",incidentId);o.put("name",name);o.put("uri",uri);o.put("mimeType",mimeType);o.put("size",size);o.put("uploadState",uploadState);o.put("fileHash",fileHash);o.put("chainHash",chainHash);o.put("timestamp",timestamp);return o;}
    public static EvidenceItem fromJson(JSONObject o){return new EvidenceItem(o.optString("id"),o.optString("incidentId"),o.optString("name"),o.optString("uri"),o.optString("mimeType"),o.optLong("size"),o.optString("uploadState"),o.optString("fileHash"),o.optString("chainHash"),o.optString("timestamp"));}
}
