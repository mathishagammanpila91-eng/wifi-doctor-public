package com.vector.wifidoctor;
import android.Manifest;
import android.app.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.*;
import org.json.*;

final class FaultScreen {
 static void render(MainActivity a,LinearLayout target){
  LinearLayout c=a.card(target);
  a.label(c,"Automatic fault detection","Optional approximate 30-minute checks on your chosen unmetered Wi-Fi. Three tiny HTTPS probes per check; no speed downloads. Android may delay/skip background checks, especially if the Wi-Fi identity is hidden or the network is disconnected.");
  boolean enabled=History.prefs(a).getBoolean(FaultJob.ENABLED,false);
  a.field(c,"Monitoring",enabled?"Enabled · chosen Wi-Fi only":"Off");
  a.field(c,"Notification permission",Build.VERSION.SDK_INT<33||a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED?"Allowed":"Not allowed");
  a.add(c,a.text(History.prefs(a).getString(FaultJob.NOTE,"Not configured."),13,MainActivity.MUTED,false),-2);a.space(c,8);
  JSONArray ar=FaultJob.records(a);a.field(c,"Stored check samples",ar.length()+"");a.field(c,"Trend",switch(FaultJob.verdict(ar)){case "FAILURES"->"Repeated HTTPS failures";case "LATENCY"->"Sustained latency increase";case "HEALTHY"->"No sustained fault detected";default->"Collecting baseline";});
  if(enabled){a.btn(c,"Check now",false,()->{if(a.busy){a.toast("Another test is running.");return;}a.busy=true;a.worker.execute(()->{try{FaultJob.runCheck(a,true);}finally{a.runOnUiThread(()->{a.busy=false;if(!a.isDestroyed())a.render();});}});});a.btn(c,"Disable monitoring",false,()->{FaultJob.disable(a);a.render();});}
  else a.btn(c,"Enable on this Wi-Fi",true,()->{String selected=FaultJob.currentHome(a);if(selected.isEmpty()){a.permission();a.toast("Connect to home Wi-Fi and allow Wi-Fi identity readings, then try again.");return;}new AlertDialog.Builder(a).setTitle("Enable low-data monitoring?").setMessage("Checks only the currently selected unmetered Wi-Fi, roughly every 30 minutes. Stores check results on this phone. Alerts only after repeated failures or a substantial persistent latency rise. It cannot monitor when the phone is away or asleep and Android delays the job.").setNegativeButton("Cancel",null).setPositiveButton("Enable",(d,w)->{FaultJob.enable(a,selected);if(Build.VERSION.SDK_INT>=33&&a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},102);a.render();}).show();});
  if(enabled&&Build.VERSION.SDK_INT>=33&&a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)a.btn(c,"Allow notifications",false,()->a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},102));
  a.add(c,a.text("An alert is a signal to investigate, not proof of an ISP outage. No notification for a single slow or failed check; normal results remain silent.",12,MainActivity.MUTED,false),-2);
 }
}
