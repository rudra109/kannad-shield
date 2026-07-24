package com.cybersafety.guardian.system;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import com.cybersafety.guardian.R;
import com.cybersafety.guardian.features.sos.SosActivity;

public class EmergencyWidgetProvider extends AppWidgetProvider {
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids){RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_sos);Intent i=new Intent(c,SosActivity.class);i.putExtra("silent",false);i.putExtra("source","home_widget");PendingIntent pi=PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);v.setOnClickPendingIntent(R.id.widget_sos_button,pi);m.updateAppWidget(id,v);}}
}
