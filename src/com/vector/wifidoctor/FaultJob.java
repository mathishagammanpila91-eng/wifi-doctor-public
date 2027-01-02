package com.vector.wifidoctor;
import android.Manifest;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.*;
import android.net.wifi.*;
import android.os.Build;
import android.os.SystemClock;
import org.json.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

public class FaultJob extends JobService {
 static final int ID=1972, NOTIFY=1973;
 static final String CHANNEL="network_faults", ENABLED="faultEnabled", HOME="faultHome", SAMPLES="faultSamples", LAST="faultState", NOTE="faultStatusNote";
 private volatile Thread task;
 static String currentHome(Context c){
  try{Network n=NetProbe.wifi(c);if(n==null||!NetProbe.transport(c).equals("Wi-Fi"))return "";
   WifiInfo info=NetProbe.info(c);String ssid=info==null?null:info.getSSID();if(ssid==null||ssid.isBlank()||ssid.contains("<unknown ssid>")||ssid.equals("0x"))return "";
   byte[] key=MessageDigest.getInstance("SHA-256").digest(ssid.getBytes(StandardCharsets.UTF_8));StringBuilder h=new StringBuilder();for(byte b:key)h.append(String.format(Locale.ROOT,"%02x",b&255));return h.toString();
  }catch(Exception e){return "";}
 }
 static void enable(Context c,String fingerprint){History.prefs(c).edit().putString(HOME,fingerprint).putBoolean(ENABLED,true).remove(SAMPLES).remove(LAST).putString(NOTE,"Waiting for initial sample.").apply();JobScheduler js=(JobScheduler)c.getSystemService(JOB_SCHEDULER_SERVICE);js.schedule(new JobInfo.Builder(ID,new ComponentName(c,FaultJob.class)).setPeriodic(30*60*1000L,10*60*1000L).setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED).setRequiresBatteryNotLow(true).setPersisted(true).build());}
 static void disable(Context c){((JobScheduler)c.getSystemService(JOB_SCHEDULER_SERVICE)).cancel(ID);History.prefs(c).edit().putBoolean(ENABLED,false).putString(NOTE,"Monitoring is off.").apply();((NotificationManager)c.getSystemService(NOTIFICATION_SERVICE)).cancel(NOTIFY);}
 static JSONArray records(Context c){try{return new JSONArray(History.prefs(c).getString(SAMPLES,"[]"));}catch(Exception e){return new JSONArray();}}
 static List<FaultCore.Sample> samples(JSONArray a){ArrayList<FaultCore.Sample> l=new ArrayList<>();for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null)l.add(new FaultCore.Sample(o.optLong("ts"),o.optInt("successes"),o.optDouble("latency",Double.NaN)));}return l;}
 static String verdict(JSONArray a){return FaultCore.detect(samples(a));}
 static synchronized void runCheck(Context c,boolean allowNotification){
  android.content.SharedPreferences p=History.prefs(c);if(!p.getBoolean(ENABLED,false))return;
  JSONArray previousRecords=records(c);JSONObject lastSample=previousRecords.optJSONObject(0);if(lastSample!=null&&System.currentTimeMillis()-lastSample.optLong("ts")<5*60000L){p.edit().putString(NOTE,"Wait at least 5 minutes between samples.").apply();return;}
  String wanted=p.getString(HOME,""),home=currentHome(c);Network network=NetProbe.cm(c).getActiveNetwork();
  NetworkCapabilities caps=network==null?null:NetProbe.cm(c).getNetworkCapabilities(network);
  if(home.isEmpty()||!home.equals(wanted)||caps==null||!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)){p.edit().putString(NOTE,"Skipped: selected Wi-Fi unavailable, metered, or identity hidden by Android.").apply();return;}
  ArrayList<Long> observed=new ArrayList<>();NetProbe.bound.set(network);
  try{for(int i=0;i<3;i++){if(Thread.currentThread().isInterrupted())return;long v=NetProbe.probe();if(v>=0)observed.add(v);}}finally{NetProbe.bound.remove();}
  if(Thread.currentThread().isInterrupted()||!p.getBoolean(ENABLED,false)||!wanted.equals(p.getString(HOME,""))||!Objects.equals(network,NetProbe.cm(c).getActiveNetwork())||!home.equals(currentHome(c)))return;
  Collections.sort(observed);JSONObject o=new JSONObject();NetProbe.j(o,"ts",System.currentTimeMillis());NetProbe.j(o,"successes",observed.size());NetProbe.number(o,"latency",observed.isEmpty()?Double.NaN:observed.get(observed.size()/2));
  JSONArray old=records(c),next=new JSONArray();next.put(o);for(int i=0;i<Math.min(199,old.length());i++){JSONObject x=old.optJSONObject(i);if(x!=null)next.put(x);}
  String previous=p.getString(LAST,"COLLECTING"),state=verdict(next);
  // Only reset a notified episode after three fully successful samples with ordinary latency.
  String stored=state;
  if(("FAILURES".equals(previous)||"LATENCY".equals(previous))&&"COLLECTING".equals(state))stored=previous;
  if(("FAILURES".equals(previous)||"LATENCY".equals(previous))&&"HEALTHY".equals(state)){
   if(!FaultCore.recovered(previous,samples(next)))stored=previous;
  }
  p.edit().putString(SAMPLES,next.toString()).putString(LAST,stored).putString(NOTE,"Checked "+History.date(o.optLong("ts"))+" · "+observed.size()+"/3 HTTPS responses · "+state.toLowerCase(Locale.US)).apply();
  if(allowNotification&&FaultCore.shouldAlert(state,previous))notifyIssue(c,state);
 }
 static void notifyIssue(Context c,String state){
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
  NotificationManager m=(NotificationManager)c.getSystemService(NOTIFICATION_SERVICE);m.createNotificationChannel(new NotificationChannel(CHANNEL,"Network deterioration",NotificationManager.IMPORTANCE_DEFAULT));
  Intent i=new Intent(c,MainActivity.class);PendingIntent pending=PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  String text=state.equals("FAILURES")?"Three recent checks had repeated HTTPS failures. Cause unverified.":"Three recent checks had substantially elevated HTTPS response times.";
  try{m.notify(NOTIFY,new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_wifi).setContentTitle("Wi-Fi Doctor: network deterioration").setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text+" Open Wi-Fi Doctor to review.")).setContentIntent(pending).setAutoCancel(true).build());}catch(SecurityException ignored){}
 }
 @Override public boolean onStartJob(JobParameters p){
  if(!History.prefs(this).getBoolean(ENABLED,false))return false;
  Thread t=new Thread(()->{try{runCheck(this,true);}finally{if(task==Thread.currentThread()){task=null;jobFinished(p,false);}}},"wifi-fault-check");task=t;t.start();return true;
 }
 @Override public boolean onStopJob(JobParameters p){Thread t=task;task=null;if(t!=null)t.interrupt();return false;}
}
