package com.cybersafety.guardian.core;
import android.app.Activity;
import android.content.Intent;
public final class Nav {
    private Nav(){}
    public static void open(Activity a,Class<?> cls){a.startActivity(new Intent(a,cls));}
    public static void openWith(Activity a,Class<?> cls,String key,String value){Intent i=new Intent(a,cls);i.putExtra(key,value);a.startActivity(i);}
}
