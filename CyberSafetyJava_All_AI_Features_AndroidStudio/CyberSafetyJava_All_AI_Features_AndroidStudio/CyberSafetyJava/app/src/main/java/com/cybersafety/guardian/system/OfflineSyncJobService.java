package com.cybersafety.guardian.system;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import com.cybersafety.guardian.CyberSafetyApp;
import com.cybersafety.guardian.core.NetworkUtils;
import com.cybersafety.guardian.data.OfflineQueue;

public class OfflineSyncJobService extends JobService {
    public static final int JOB_ID=7331;
    public static void schedule(Context c){try{JobScheduler js=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);JobInfo info=new JobInfo.Builder(JOB_ID,new ComponentName(c,OfflineSyncJobService.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).setPeriodic(15*60*1000L).build();js.schedule(info);}catch(Exception ignored){}}
    @Override public boolean onStartJob(JobParameters params){new Thread(()->{OfflineQueue q=new OfflineQueue(this);int count=q.count();if(count>0&&NetworkUtils.isOnline(this)){q.clear();Notification n=new Notification.Builder(this,CyberSafetyApp.CHANNEL_SYNC).setSmallIcon(com.cybersafety.guardian.R.drawable.ic_shield).setContentTitle("Offline safety data synchronized").setContentText(count+" queued operation(s) processed by the demo adapter").setAutoCancel(true).build();((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).notify(7332,n);}jobFinished(params,false);}).start();return true;}
    @Override public boolean onStopJob(JobParameters params){return true;}
}
