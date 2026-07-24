package com.cybersafety.guardian.core;
import android.content.Context;
import android.net.Uri;
import java.io.InputStream;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

public final class HashUtils {
    private HashUtils(){}
    public static String sha256(String value){
        try{
            MessageDigest md=MessageDigest.getInstance("SHA-256");
            byte[] digest=md.digest((value==null?"":value).getBytes(StandardCharsets.UTF_8));
            StringBuilder s=new StringBuilder();
            for(byte b:digest)s.append(String.format("%02x",b));
            return s.toString();
        }catch(Exception e){return "";}
    }
    public static String sha256(Context c,Uri uri)throws Exception{
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        try(InputStream in=c.getContentResolver().openInputStream(uri)){
            if(in==null)throw new IllegalArgumentException("Cannot open selected file");
            byte[] b=new byte[32768];
            for(int n;(n=in.read(b))>0;)md.update(b,0,n);
        }
        StringBuilder s=new StringBuilder();
        for(byte b:md.digest())s.append(String.format("%02x",b));
        return s.toString();
    }
    public static String shortHash(String v){return v==null?"Pending":v.substring(0,Math.min(18,v.length()))+"…";}
}
