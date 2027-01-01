package com.vector.wifidoctor;
import android.app.job.*;
import android.content.*;
import android.net.*;
public class MonitorJob extends JobService {
 private Thread work;public static final int ID=1971;
 static void schedule(Context c,boolean enabled){JobScheduler js=(JobScheduler)c.getSystemService(JOB_SCHEDULER_SERVICE);if(!enabled){js.cancel(ID);return;}js.schedule(new JobInfo.Builder(ID,new ComponentName(c,MonitorJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED).setPeriodic(24*60*60*1000L,3*60*60*1000L).setPersisted(true).setRequiresBatteryNotLow(true).build());}
 @Override public boolean onStartJob(JobParameters p){if(!History.prefs(this).getBoolean("scheduled",false)||!NetProbe.transport(this).equals("Wi-Fi"))return false;work=new Thread(()->{org.json.JSONObject o=NetProbe.run(this,"Scheduled sample",2,false);if(!Thread.currentThread().isInterrupted()&&History.prefs(this).getBoolean("scheduled",false))History.save(this,o);jobFinished(p,false);});work.start();return true;}
 @Override public boolean onStopJob(JobParameters p){if(work!=null)work.interrupt();return false;}
}
