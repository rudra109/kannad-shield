package com.cybersafety.guardian.system;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.TileService;
import com.cybersafety.guardian.features.sos.SosActivity;

public class SosTileService extends TileService {
    @SuppressWarnings("StartActivityAndCollapseDeprecated")
    @Override public void onClick(){super.onClick();Intent i=new Intent(this,SosActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);i.putExtra("silent",true);i.putExtra("source","quick_settings_tile");if(Build.VERSION.SDK_INT>=34){PendingIntent pi=PendingIntent.getActivity(this,44,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);startActivityAndCollapse(pi);}else startActivityAndCollapse(i);}
}
