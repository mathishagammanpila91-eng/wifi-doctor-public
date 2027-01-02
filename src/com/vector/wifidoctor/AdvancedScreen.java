package com.vector.wifidoctor;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.*;
import android.net.wifi.*;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;

final class AdvancedScreen {
 final MainActivity a;
 final Handler handler=new Handler(Looper.getMainLooper());
 final ExecutorService probes=Executors.newSingleThreadExecutor();
 final ArrayList<String> timeline=new ArrayList<>();
 final ArrayList<Double> delays=new ArrayList<>();
 boolean recording=false,probePending=false;
 long started=0,nextProbe=0; int generation=0,observed=0,validated=0,changes=0;
 String lastState="",lastAp="";
 TextView traceText,traceStatus;
 AdvancedScreen(MainActivity a){this.a=a;}
 String fmt(double d,String unit){return Double.isFinite(d)?String.format(Locale.US,"%.1f%s",d,unit):"Not measured";}
 String val(JSONObject o,String k,String unit){return o==null?"Not measured":fmt(o.optDouble(k,Double.NaN),unit);}
 void diagnostics(LinearLayout target){
  LinearLayout c=a.card(target);a.label(c,"Smart diagnosis","Ranks likely causes using the latest recorded evidence. Not a definitive fault diagnosis.");
  JSONObject o=a.last();if(o==null)a.add(c,a.text("Run a speed test first. Compare a room close to the router against the weakest room.",14,MainActivity.INK,false),-2);
  else{
   a.pill(c,o.optString("transport")+" · "+History.date(o.optLong("ts")),MainActivity.BLUE);
   a.space(c,8);
   a.add(c,a.text(AdvancedCore.cause(o.optInt("rssi"),o.optDouble("down",Double.NaN),o.optDouble("latency",Double.NaN),o.optDouble("failure",Double.NaN),a.plan(),o.optDouble("gateway",Double.NaN)),14,MainActivity.INK,false),-2);
   a.space(c,8);a.field(c,"Measured signal",Core.signal(o.optInt("rssi")));a.field(c,"Download",val(o,"down"," Mbps"));a.field(c,"HTTPS response",val(o,"latency"," ms"));a.field(c,"Gateway TCP",val(o,"gateway"," ms"));a.field(c,"Probe failure",val(o,"failure","%"));
  }
  a.btn(c,"Open guided repair",true,()->guided());
  LinearLayout service=a.card(target);a.label(service,"Service-specific check","Choose an activity. A fresh bounded transfer estimates suitability from speed, latency, variation and failures; this is not a test to a game or streaming provider.");
  for(String type:new String[]{"Browsing","Gaming","4K streaming","Video call"}){
   String status=o==null?"Not measured":profile(type,o);a.field(service,type,status);
   a.btn(service,"Test for "+type,false,()->serviceTest(type));
  }
  LinearLayout live=a.card(target);a.label(live,"Live connection timeline","Foreground observation, sampled every two seconds for up to two minutes. HTTPS response sampled about every ten seconds. No continuous background tracking.");
  traceStatus=a.text("",13,MainActivity.BLUE,true);a.add(live,traceStatus,-2);
  a.btn(live,recording?"Stop observation":"Start two-minute observation",true,()->{if(recording)stop();else start();a.render();});
  traceText=a.text("",12,MainActivity.INK,false);traceText.setTextIsSelectable(true);a.add(live,traceText,-2);refreshLive();
 }
 String profile(String type,JSONObject o){return AdvancedCore.profile(type,o.optDouble("down",Double.NaN),o.optDouble("up",Double.NaN),o.optDouble("latency",Double.NaN),o.optDouble("jitter",Double.NaN),o.optDouble("failure",Double.NaN));}
 void serviceTest(String type){
  if(a.busy){a.toast("Another speed test is running.");return;}
  new AlertDialog.Builder(a).setTitle("Test for "+type+"?").setMessage("Uses up to 12 MiB of HTTPS test payload plus probes on the current "+NetProbe.transport(a)+" connection. Suitability is a measured estimate.").setNegativeButton("Cancel",null).setPositiveButton("Run",(d,w)->{
   a.busy=true;a.render();a.worker.execute(()->{JSONObject o=NetProbe.run(a,a.selectedRoom,12,true);NetProbe.j(o,"serviceProfile",type);History.save(a,o);a.runOnUiThread(()->{a.busy=false;if(a.isFinishing()||a.isDestroyed())return;a.render();new AlertDialog.Builder(a).setTitle(type+" · "+profile(type,o)).setMessage("Download: "+val(o,"down"," Mbps")+"\nUpload: "+val(o,"up"," Mbps")+"\nHTTPS response: "+val(o,"latency"," ms")+"\nVariation: "+val(o,"jitter"," ms")+"\nProbe failures: "+val(o,"failure","%")+"\n\nEstimated suitability, not a direct provider measurement.").setPositiveButton("Close",null).show();});});
  }).show();
 }
 void start(){recording=true;generation++;started=SystemClock.elapsedRealtime();nextProbe=started;observed=validated=changes=0;lastState=lastAp="";timeline.clear();delays.clear();sample();}
 final Runnable tick=this::sample;
 void sample(){
  if(!recording)return;long now=SystemClock.elapsedRealtime();
  if(now-started>=120000){stop();return;}
  ConnectivityManager cm=NetProbe.cm(a);Network active=cm.getActiveNetwork();
  NetworkCapabilities caps=active==null?null:cm.getNetworkCapabilities(active);
  String mode=NetProbe.transport(a);boolean valid=caps!=null&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
  observed++;if(valid)validated++;
  WifiInfo wi=mode.equals("Wi-Fi")?NetProbe.info(a):null;int rss=wi==null?0:wi.getRssi();
  String ap=wi==null?"":wi.getBSSID();if(ap==null||ap.equals("02:00:00:00:00:00"))ap="";
  String state=mode+(valid?" · validated":" · not validated");
  if(!state.equals(lastState)){if(!lastState.isEmpty())changes++;addEvent(state);lastState=state;}
  if(!ap.isEmpty()&&!lastAp.isEmpty()&&!lastAp.equals(ap)){changes++;addEvent("Observed access-point change");}
  if(!ap.isEmpty())lastAp=ap;
  if(observed%5==1&&rss<0&&rss>-127)addEvent("Signal "+rss+" dBm ("+Core.signal(rss)+")");
  if(now>=nextProbe&&active!=null&&!probePending){
   nextProbe=now+10000;probePending=true;final int gen=generation;final Network n=active;
   probes.execute(()->{long ms;NetProbe.bound.set(n);try{ms=NetProbe.probe();}finally{NetProbe.bound.remove();}final long m=ms;handler.post(()->{probePending=false;if(recording&&generation==gen){if(m>=0){delays.add((double)m);addEvent("HTTPS response "+m+" ms"+(m>180?" · high delay":""));}else addEvent("HTTPS response failed (cause unknown)");refreshLive();}});});
  }
  refreshLive();handler.postDelayed(tick,2000);
 }
 void addEvent(String s){long sec=Math.max(0,(SystemClock.elapsedRealtime()-started)/1000);timeline.add(String.format(Locale.US,"%02d:%02d  %s",sec/60,sec%60,s));if(timeline.size()>80)timeline.remove(0);}
 void refreshLive(){if(traceStatus!=null)traceStatus.setText((recording?"Recording":"Stopped")+" · "+observed+" snapshots · "+changes+" observed connection changes");if(traceText!=null){StringBuilder b=new StringBuilder();for(String s:timeline)b.append(s).append('\n');if(observed>0)b.append("OS-validated snapshots: ").append(fmt(AdvancedCore.availability(validated,observed),"%")).append(" (not ISP uptime)");if(b.length()==0)b.append("No observation yet.");traceText.setText(b.toString());}}
 void stop(){if(!recording)return;recording=false;handler.removeCallbacks(tick);addEvent("Observation ended");JSONObject o=new JSONObject();NetProbe.j(o,"ts",System.currentTimeMillis());NetProbe.j(o,"observed",observed);NetProbe.j(o,"validated",validated);NetProbe.j(o,"changes",changes);NetProbe.j(o,"events",new JSONArray(timeline));NetProbe.j(o,"seconds",Math.max(0,(SystemClock.elapsedRealtime()-started)/1000));History.prefs(a).edit().putString("lastTimeline",o.toString()).apply();refreshLive();}
 void close(){stop();handler.removeCallbacksAndMessages(null);probes.shutdownNow();}
 void onPause(){stop();}
 void standards(LinearLayout target){
  LinearLayout c=a.card(target);a.label(c,"Wi-Fi 6 / 7 connection intelligence","Negotiated standard and link-rate information, not internet throughput. A Wi-Fi 6/7 capable phone can still be connected to an older router.");
  WifiInfo w=NetProbe.info(a);
  if(w==null||NetProbe.wifi(a)==null){a.add(c,a.text("Connect to Wi-Fi to see negotiated link information.",13,MainActivity.MUTED,false),-2);return;}
  a.field(c,"Standard",AdvancedCore.standard(w.getWifiStandard()));
  a.field(c,"Band",w.getFrequency()>=5925?"6 GHz":w.getFrequency()>=4900?"5 GHz":w.getFrequency()>=2400?"2.4 GHz":"Unknown");
  a.field(c,"Receive / transmit link",w.getRxLinkSpeedMbps()>0&&w.getTxLinkSpeedMbps()>0?w.getRxLinkSpeedMbps()+" / "+w.getTxLinkSpeedMbps()+" Mbps":"Unavailable");
  a.field(c,"Device supports Wi-Fi 6",a.wifi.isWifiStandardSupported(ScanResult.WIFI_STANDARD_11AX)?"Yes":"Not reported");
  if(Build.VERSION.SDK_INT>=33)a.field(c,"Device supports Wi-Fi 7",a.wifi.isWifiStandardSupported(ScanResult.WIFI_STANDARD_11BE)?"Yes":"Not reported");
  if(Build.VERSION.SDK_INT>=34&&w.getWifiStandard()==ScanResult.WIFI_STANDARD_11BE){
   java.util.List<MloLink> links=w.getAssociatedMloLinks();a.field(c,"Associated MLO links",links==null?"Unavailable":""+links.size());
   if(links!=null)for(MloLink l:links)a.field(c,"Link "+l.getLinkId()+" · ch "+l.getChannel(),l.getRssi()<0&&l.getRssi()>-127?l.getRssi()+" dBm":"Signal unavailable");
  }else a.add(c,a.text("Multi-link operation appears only on a compatible Wi-Fi 7 access point and device.",12,MainActivity.MUTED,false),-2);
 }
 String security(int t){return switch(t){case WifiInfo.SECURITY_TYPE_OPEN->"Open · unencrypted";case WifiInfo.SECURITY_TYPE_WEP->"WEP · obsolete";case WifiInfo.SECURITY_TYPE_PSK->"Personal PSK (WPA/WPA2; check router)";case WifiInfo.SECURITY_TYPE_SAE->"WPA3-Personal";case WifiInfo.SECURITY_TYPE_OWE->"Enhanced Open (OWE)";case WifiInfo.SECURITY_TYPE_EAP->"Enterprise EAP";case WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE,WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE_192_BIT->"WPA3-Enterprise";default->"Unknown / other";};}
 void router(LinearLayout target){
  LinearLayout check=a.card(target);a.label(check,"Security audit","Read-only checks. A scan may be cached or limited; this is not a vulnerability assessment.");
  WifiInfo wi=NetProbe.info(a);String secure="Unavailable";
  if(wi!=null&&NetProbe.wifi(a)!=null&&Build.VERSION.SDK_INT>=31)secure=security(wi.getCurrentSecurityType());
  a.field(check,"Connection security",secure);String wps="Not verified",caps="Not verified";
  if(a.wifiPerm()&&wi!=null)try{String b=wi.getBSSID();if(b!=null&&!b.equals("02:00:00:00:00:00"))for(ScanResult r:a.wifi.getScanResults())if(b.equalsIgnoreCase(r.BSSID)){caps=r.capabilities;wps=caps.contains("WPS")?"Advertised in scan":"Not advertised (not proof disabled)";break;}}catch(Exception ignored){}
  a.field(check,"WPS",wps);a.field(check,"AP capabilities",caps);
  a.field(check,"Guest isolation","Not verified");a.field(check,"Remote administration","Not verified");a.field(check,"Firmware patch status","Not verified");
  a.add(check,a.text("Prefer WPA2-AES/WPA3 where supported, disable unneeded WPS and remote management, and use a separate guest network for visitors. Do not change your fibre settings without provider advice.",13,MainActivity.MUTED,false),-2);
  if(!a.wifiPerm())a.btn(check,"Grant Wi-Fi reading permission",false,a::permission);
  LinearLayout telemetry=a.card(target);a.label(telemetry,"Fibre health · Huawei","Authenticated SLT router telemetry is not yet verified. Open the read-only router status page to copy readings manually; the app never invents values or requests new firmware credentials.");
  JSONObject prev;try{prev=new JSONObject(History.prefs(a).getString("optical","{}"));}catch(Exception e){prev=new JSONObject();}
  String[] labels={"Optical RX (dBm)","Optical TX (dBm)","WAN uptime (as shown)","Error counters (as shown)","Firmware version (as shown)"};
  String[] keys={"rx","tx","uptime","errors","firmware"};EditText[] edits=new EditText[keys.length];
  for(int i=0;i<keys.length;i++){a.add(telemetry,a.text(labels[i],12,MainActivity.MUTED,true),-2);edits[i]=a.input(prev.optString(keys[i]),"Unavailable unless entered",InputType.TYPE_CLASS_TEXT);a.add(telemetry,edits[i],-2);a.space(telemetry,7);}
  if(prev.has("ts"))a.field(telemetry,"Last manually recorded",History.date(prev.optLong("ts")));
  a.btn(telemetry,"Record manual read-only status",false,()->{JSONObject o=new JSONObject();for(int i=0;i<keys.length;i++){String s=edits[i].getText().toString().trim();if(s.length()>100){a.toast("Keep each status field under 100 characters.");return;}if(i<2&&!s.isEmpty())try{double x=Double.parseDouble(s);if(!Double.isFinite(x)||x< -100||x>30)throw new Exception();}catch(Exception e){a.toast("Enter a valid signed optical reading in dBm, or leave blank.");return;}NetProbe.j(o,keys[i],s);}NetProbe.j(o,"ts",System.currentTimeMillis());History.prefs(a).edit().putString("optical",o.toString()).apply();a.toast("Manually reported status saved on this phone.");a.render();});
 }
 void reliability(LinearLayout target){
  LinearLayout c=a.card(target);a.label(c,"Reliability dashboard","Observed Wi-Fi or internet checks, not continuous ISP availability. History is limited to retained samples.");
  JSONArray samples=History.load(a);int count=0,good=0,failed=0,partial=0;double peak=0,off=0;int pn=0,on=0;long min=Long.MAX_VALUE,max=0;
  Map<String,int[]> months=new TreeMap<>();
  java.text.SimpleDateFormat month=new java.text.SimpleDateFormat("yyyy MMM",Locale.US);
  Calendar cal=Calendar.getInstance();
  for(int i=0;i<samples.length();i++){JSONObject o=samples.optJSONObject(i);if(o==null||!o.has("capMB")||o.optBoolean("changed"))continue;double fail=o.optDouble("failure",Double.NaN);if(!Double.isFinite(fail))continue;long ts=o.optLong("ts");if(ts<=0)continue;min=Math.min(min,ts);max=Math.max(max,ts);count++;boolean ok=fail<100;if(ok)good++;else failed++;if(fail>0&&fail<100)partial++;int[] m=months.computeIfAbsent(month.format(new Date(ts)),k->new int[3]);m[0]++;if(ok)m[1]++;if(fail==100)m[2]++;double d=o.optDouble("down",Double.NaN);if(!Double.isFinite(d))continue;cal.setTimeInMillis(ts);int hour=cal.get(Calendar.HOUR_OF_DAY);if(hour>=18&&hour<23){peak+=d;pn++;}else{off+=d;on++;}}
  a.field(c,"Observed checks",String.valueOf(count));a.field(c,"Any HTTPS response",fmt(AdvancedCore.availability(good,count),"%"));a.field(c,"All probes failed",String.valueOf(failed));a.field(c,"Partial probe failures",String.valueOf(partial));a.field(c,"Sample window",count==0?"No samples":History.date(min)+" – "+History.date(max));a.field(c,"18:00–23:00 mean",pn==0?"Not measured":fmt(peak/pn," Mbps")+" ("+pn+")");a.field(c,"Other hours mean",on==0?"Not measured":fmt(off/on," Mbps")+" ("+on+")");
  for(Map.Entry<String,int[]> e:months.entrySet())a.field(c,e.getKey(),fmt(AdvancedCore.availability(e.getValue()[1],e.getValue()[0]),"%")+" / "+e.getValue()[0]+" checks");
  try{JSONObject timeline=new JSONObject(History.prefs(a).getString("lastTimeline","{}"));if(timeline.has("observed")){a.field(c,"Last foreground observation",timeline.optInt("seconds")+" s / "+timeline.optInt("observed")+" snapshots");a.field(c,"OS validated",fmt(AdvancedCore.availability(timeline.optInt("validated"),timeline.optInt("observed")),"%"));a.field(c,"Observed changes",timeline.optInt("changes")+"");}}catch(Exception ignored){}
  a.btn(c,"Generate redacted ISP complaint",true,this::complaint);
 }
 void guided(){
  JSONObject baseline=a.last();if(baseline==null||!Double.isFinite(baseline.optDouble("down",Double.NaN))){a.toast("Run a complete baseline test first.");return;}
  String[] fixes={"Move closer to router","Move mesh node to stronger spot","Pause large downloads","Switch Wi-Fi band manually","Test during non-peak hours"};
  new AlertDialog.Builder(a).setTitle("Choose one repair experiment").setItems(fixes,(d,i)->new AlertDialog.Builder(a).setTitle("Baseline saved · "+fixes[i]).setMessage("Baseline "+History.date(baseline.optLong("ts"))+": "+val(baseline,"down"," Mbps")+". Make that change yourself and test again in the same room/route under similar conditions. No setting is changed automatically.").setNegativeButton("Cancel",null).setPositiveButton("Ready to re-test",(x,y)->{
   if(a.busy){a.toast("Another test is running.");return;}
   if(!baseline.optString("transport").equals(NetProbe.transport(a))){a.toast("Route differs from baseline. Compare within the same route.");return;}
   a.busy=true;a.render();a.worker.execute(()->{JSONObject after=NetProbe.run(a,baseline.optString("room",a.selectedRoom),Core.clampMb(baseline.optInt("capMB",12)),true);NetProbe.j(after,"repairExperiment",fixes[i]);History.save(a,after);a.runOnUiThread(()->{a.busy=false;if(a.isFinishing()||a.isDestroyed())return;a.render();String result=after.optBoolean("changed")||!baseline.optString("transport").equals(after.optString("transport"))?"Not comparable: route changed":AdvancedCore.change(baseline.optDouble("down",Double.NaN),after.optDouble("down",Double.NaN));new AlertDialog.Builder(a).setTitle("Repair result").setMessage(fixes[i]+"\nDownload change: "+result+"\nBefore: "+val(baseline,"down"," Mbps")+" | After: "+val(after,"down"," Mbps")+"\nResponse: "+val(baseline,"latency"," ms")+" → "+val(after,"latency"," ms")+"\n\nOne sample may vary; repeat before purchasing equipment or blaming SLT.").setPositiveButton("Close",null).show();});});
  }).show()).show();
 }
 void complaint(){
  String report=complaintText();TextView v=a.text(report,13,MainActivity.INK,false);v.setTextIsSelectable(true);v.setPadding(a.dp(14),a.dp(12),a.dp(14),a.dp(12));ScrollView s=new ScrollView(a);s.addView(v);
  new AlertDialog.Builder(a).setTitle("ISP complaint · review first").setView(s).setNegativeButton("Close",null).setNeutralButton("Copy", (d,w)->{((android.content.ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Redacted Wi-Fi Doctor evidence",report));a.toast("Copied. Review before sharing.");}).setPositiveButton("Save text",(d,w)->{Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.setType("text/plain");intent.addCategory(Intent.CATEGORY_OPENABLE);intent.putExtra(Intent.EXTRA_TITLE,"WiFi-Doctor-ISP-evidence.txt");a.startActivityForResult(intent,203);}).show();
 }
 String complaintText(){
  StringBuilder b=new StringBuilder("Subject: Request to investigate broadband performance\n\nPlease review the following measured broadband samples and advise whether there is a line or service issue.\nGenerated: "+new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z",Locale.US).format(new Date())+"\n");
  if(a.plan()>0)b.append("Subscribed download reference: ").append(fmt(a.plan()," Mbps")).append('\n');
  b.append("Method: bounded HTTPS application tests; not certified line-rate or ICMP tests. Room names, SSIDs, AP identifiers, IPs and credentials omitted.\n\n");JSONArray os=History.load(a);int included=0;
  for(int i=0;i<os.length()&&included<20;i++){JSONObject o=os.optJSONObject(i);if(o==null||!o.has("capMB")||o.optBoolean("changed"))continue;included++;b.append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z",Locale.US).format(new Date(o.optLong("ts")))).append(" | ").append(o.optString("transport")).append(" | Down ").append(val(o,"down"," Mbps")).append(" | Up ").append(val(o,"up"," Mbps")).append(" | HTTPS response ").append(val(o,"latency"," ms")).append(" | Failures ").append(val(o,"failure","%")).append(" | Signal ").append(Core.signal(o.optInt("rssi"))).append('\n');}
  if(included==0)b.append("No completed test records; collect evidence before sending.\n");b.append("\nCould you confirm the line health and recommend the next diagnostic steps?");return b.toString();
 }
}
