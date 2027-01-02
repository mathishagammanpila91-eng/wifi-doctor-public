package com.vector.wifidoctor;
import android.content.*;
import org.json.*;
import java.text.*;
import java.util.*;
public final class History {
 static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("doctor",Context.MODE_PRIVATE);}
 public static JSONArray load(Context c){try{return new JSONArray(prefs(c).getString("samples","[]"));}catch(Exception e){return new JSONArray();}}
 public static synchronized void save(Context c,JSONObject o){JSONArray old=load(c),a=new JSONArray();a.put(o);for(int i=0;i<Math.min(199,old.length());i++)a.put(old.optJSONObject(i));prefs(c).edit().putString("samples",a.toString()).apply();DoctorWidget.refresh(c);}
 static String date(long t){return new SimpleDateFormat("dd MMM HH:mm",Locale.getDefault()).format(new Date(t));}
 static String num(JSONObject o,String k,String unit){double n=o.optDouble(k,Double.NaN);return Double.isFinite(n)?String.format(Locale.US,"%.1f%s",n,unit):"—";}
 static String report(Context c){JSONArray a=load(c);StringBuilder b=new StringBuilder("Wi-Fi Doctor | Network evidence pack\nHuawei EchoLife HG8245H5 • local samples\nMeasurements are small HTTP(S) transfer estimates, not certified ISP tests. HTTPS probe failures are not raw ICMP loss.\n\n");for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o==null)continue;b.append(date(o.optLong("ts"))).append("  ").append(o.optString("room")).append(" / ").append(o.optString("transport")).append("\nDown ").append(num(o,"down"," Mbps")).append("; Up ").append(num(o,"up"," Mbps")).append("; HTTPS response ").append(num(o,"latency"," ms")).append("; jitter ").append(num(o,"jitter"," ms")).append("; probe failures ").append(num(o,"failure","%")).append("; RSSI ").append(Core.signal(o.optInt("rssi"))).append("\n");}return b.toString();}
 static String csv(Context c){String[] keys={"ts","room","transport","rssi","frequency","down","up","latency","jitter","failure","gateway","dns","loaded","loadedUpload","capMB"};StringBuilder sb=new StringBuilder(String.join(",",keys)+"\n");JSONArray ar=load(c);for(int i=0;i<ar.length();i++){JSONObject o=ar.optJSONObject(i);for(int j=0;j<keys.length;j++){if(j>0)sb.append(',');String v=o.isNull(keys[j])?"":o.optString(keys[j],"");if(j==1&&v.matches("^[=+@\\-].*"))v="'"+v;sb.append('"').append(v.replace("\"","\"\"")).append('"');}sb.append('\n');}return sb.toString();}
}
