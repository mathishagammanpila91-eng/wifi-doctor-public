package com.vector.wifidoctor;

import android.app.AlertDialog;
import android.text.InputType;
import android.widget.*;
import org.json.*;
import java.util.*;

final class UpgradeAdvisorScreen {
 static final String KEY="repairHistoryV2";
 static final int NUM=InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL;
 static void render(MainActivity a,LinearLayout target){investment(a,target);repairs(a,target);}
 static String f(double v,String u){return Double.isFinite(v)?String.format(Locale.US,"%,.1f%s",v,u):"Unavailable";}
 static String signed(double v){return String.format(Locale.US,"%+.1f Mbps",v);}
 static double num(EditText e){try{return Double.parseDouble(e.getText().toString());}catch(Exception ignored){return Double.NaN;}}
 static ArrayList<JSONObject> tests(MainActivity a){
  JSONArray h=History.load(a);ArrayList<JSONObject> out=new ArrayList<>();
  for(int i=0;i<h.length();i++){JSONObject o=h.optJSONObject(i);if(o==null||o.optBoolean("changed")||!Double.isFinite(o.optDouble("down",Double.NaN)))continue;out.add(o);}
  return out;
 }
 static String describe(JSONObject o){return History.date(o.optLong("ts"))+" · "+o.optString("room")+" · "+o.optString("transport")+" · "+f(o.optDouble("down",Double.NaN)," Mbps")+(o.has("repairExperiment")?" · "+o.optString("repairExperiment"):"");}
 static String[] descriptions(List<JSONObject> ss){return ss.stream().map(UpgradeAdvisorScreen::describe).toArray(String[]::new);}
 static void investment(MainActivity a,LinearLayout target){
  LinearLayout c=a.card(target);a.label(c,"Mesh investment calculator","Compare your own price and hypothetical post-upgrade speed against a measured Wi-Fi baseline. No purchase recommendation or guaranteed benefit.");
  ArrayList<JSONObject> list=tests(a);list.removeIf(o->!o.optString("transport").equals("Wi-Fi"));
  JSONObject[] selected={null};String savedRoom=History.prefs(a).getString("upgradeRoom","");
  for(JSONObject o:list)if(o.optString("room").equals(savedRoom)){selected[0]=o;break;}
  if(selected[0]==null&&!list.isEmpty())selected[0]=list.get(0);
  final TextView baseline=a.text("",13,MainActivity.INK,false),lan=a.text("",12,MainActivity.MUTED,false);a.add(c,baseline,-2);a.space(c,5);a.add(c,lan,-2);a.space(c,8);
  Runnable refresh=()->{
   JSONObject o=selected[0];baseline.setText(o==null?"Measure Wi-Fi download first.":"Measured baseline: "+describe(o));
   try{JSONObject l=new JSONObject(History.prefs(a).getString("lanLast","{}"));if(o!=null&&l.optString("room").equals(o.optString("room"))&&Double.isFinite(l.optDouble("down",Double.NaN)))lan.setText("Local LAN reference: "+f(l.optDouble("down",Double.NaN)," Mbps")+" ("+History.date(l.optLong("ts"))+"). Not internet speed; compare similar conditions.");else lan.setText("No same-room LAN reference. A phone-to-PC LAN test can help isolate the Wi-Fi bottleneck.");}catch(Exception e){lan.setText("LAN reference unavailable.");}
  };refresh.run();
  a.btn(c,"Choose measured baseline",false,()->{if(list.isEmpty()){a.toast("No completed Wi-Fi download test.");return;}new AlertDialog.Builder(a).setTitle("Choose measured Wi-Fi baseline").setItems(descriptions(list),(d,i)->{selected[0]=list.get(i);History.prefs(a).edit().putString("upgradeRoom",selected[0].optString("room")).apply();refresh.run();}).show();});
  a.field(c,"Internet package reference",a.plan()>0?f(a.plan()," Mbps"):"Not configured");
  EditText meshCost=a.input("","Mesh total installed cost (LKR)",NUM),meshSpeed=a.input("","Mesh hypothetical download Mbps",NUM),wireCost=a.input("","Ethernet + access point cost (LKR)",NUM),wireSpeed=a.input("","Wired scenario download Mbps",NUM);
  for(EditText e:new EditText[]{meshCost,meshSpeed,wireCost,wireSpeed}){a.add(c,e,-2);a.space(c,6);}
  TextView result=a.text("Enter two scenarios to compare their incremental value.",14,MainActivity.INK,false);a.add(c,result,-2);
  a.btn(c,"Compare scenarios",true,()->{
   if(selected[0]==null){a.toast("Select a measured baseline first.");return;}
   double b=selected[0].optDouble("down",Double.NaN),mc=num(meshCost),ms=num(meshSpeed),wc=num(wireCost),ws=num(wireSpeed);
   if(!valid(mc)||!valid(ms)||!valid(wc)||!valid(ws)){a.toast("Enter finite non-negative costs and speeds.");return;}
   double m=UpgradeAdvisorCore.costPerMbps(mc,b,ms),w=UpgradeAdvisorCore.costPerMbps(wc,b,ws);
   StringBuilder s=new StringBuilder("Mesh: "+signed(ms-b)+" hypothetical gain; "+(Double.isFinite(m)?f(m," LKR / added Mbps"):"no positive gain")+".\nEthernet + AP: "+signed(ws-b)+" hypothetical gain; "+(Double.isFinite(w)?f(w," LKR / added Mbps"):"no positive gain")+".\n");
   if(Double.isFinite(m)&&Double.isFinite(w))s.append(m<w?"Mesh":w<m?"Ethernet + AP":"Neither option").append(m==w?" has a cost-efficiency advantage.":" costs less per hypothetical additional Mbps.");
   else if(Double.isFinite(m)||Double.isFinite(w))s.append(Double.isFinite(m)?"Only mesh":"Only Ethernet + AP").append(" has positive assumed gain.");
   else s.append("Neither scenario assumes improved speed.");
   if(a.plan()>0&&(ms>a.plan()||ws>a.plan()))s.append("\nOne scenario exceeds your package reference. Actual internet throughput remains limited by the WAN service and network.");
   s.append("\nThis is arithmetic on your assumptions, not a forecast. Consider coverage, wired routing, installation disruption and guarantees separately.");
   result.setText(s.toString());
  });
 }
 static boolean valid(double d){return Double.isFinite(d)&&d>=0&&d<=1e10;}
 static boolean comparable(JSONObject b,JSONObject n){
  return UpgradeAdvisorCore.comparable(b.optString("room"),b.optString("transport"),b.optLong("ts"),b.optDouble("down",Double.NaN),n.optString("room"),n.optString("transport"),n.optLong("ts"),n.optDouble("down",Double.NaN),b.optBoolean("changed"),n.optBoolean("changed"))&&(!b.has("capMB")||!n.has("capMB")||b.optInt("capMB")==n.optInt("capMB"))&&(!b.has("server")||!n.has("server")||b.optString("server").equals(n.optString("server")));
 }
 static JSONArray history(MainActivity a){try{return new JSONArray(History.prefs(a).getString(KEY,"[]"));}catch(Exception ignored){return new JSONArray();}}
 static void repairs(MainActivity a,LinearLayout target){
  LinearLayout c=a.card(target);a.label(c,"Smart repair history","Record your manual intervention with confirmed before/after samples in the same room and route. Rankings are observed gains, not evidence of causation.");
  a.btn(c,"Pair tests and record a repair",true,()->pair(a));
  JSONArray h=history(a);if(h.length()==0){a.add(c,a.text("No confirmed repair pairs. Run baseline, change one thing, then rerun the same test and pair the results.",13,MainActivity.MUTED,false),-2);return;}
  Map<String,List<Double>> groups=new TreeMap<>();
  for(int i=0;i<h.length();i++){JSONObject o=h.optJSONObject(i);if(o==null)continue;groups.computeIfAbsent(o.optString("label"),k->new ArrayList<>()).add(o.optDouble("gain"));}
  ArrayList<Map.Entry<String,List<Double>>> ranked=new ArrayList<>(groups.entrySet());
  ranked.sort((x,y)->Double.compare(median(y.getValue()),median(x.getValue())));
  a.add(c,a.text("Observed download gain · median by user-labelled repair",13,MainActivity.BLUE,true),-2);a.space(c,5);
  for(Map.Entry<String,List<Double>> e:ranked)a.field(c,e.getKey(),signed(median(e.getValue()))+" · "+e.getValue().size()+" pair(s)");
  a.add(c,a.text("Repeated comparable samples give stronger evidence. Different rooms, interference and test-server load still affect results.",12,MainActivity.MUTED,false),-2);a.space(c,10);
  for(int i=0;i<Math.min(30,h.length());i++){JSONObject o=h.optJSONObject(i);if(o==null)continue;LinearLayout row=a.col();a.add(row,a.text(o.optString("label")+" · "+signed(o.optDouble("gain")),14,MainActivity.INK,true),-2);a.add(row,a.text(o.optString("room")+" / "+o.optString("route")+"\n"+History.date(o.optLong("beforeTs"))+" → "+History.date(o.optLong("afterTs"))+"\n"+f(o.optDouble("before")," Mbps")+" → "+f(o.optDouble("after")," Mbps"),12,MainActivity.MUTED,false),-2);a.add(c,row,-2);a.space(c,8);}
  a.btn(c,"Clear saved repair pairs",false,()->new AlertDialog.Builder(a).setTitle("Clear only repair comparisons?").setMessage("Original speed samples will remain.").setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->{History.prefs(a).edit().remove(KEY).apply();a.render();}).show());
 }
 static double median(List<Double> v){return UpgradeAdvisorCore.median(v.stream().mapToDouble(Double::doubleValue).toArray());}
 static void pair(MainActivity a){
  ArrayList<JSONObject> all=tests(a);
  if(all.size()<2){a.toast("Two completed samples are needed.");return;}
  new AlertDialog.Builder(a).setTitle("Choose baseline measurement").setItems(descriptions(all),(d,i)->{
   JSONObject before=all.get(i);ArrayList<JSONObject> candidates=new ArrayList<>();
   for(JSONObject n:all)if(comparable(before,n))candidates.add(n);
   if(candidates.isEmpty()){a.toast("No later comparable sample; use the same room, route, test size and server.");return;}
   new AlertDialog.Builder(a).setTitle("Choose after measurement").setItems(descriptions(candidates),(e,j)->{
    JSONObject after=candidates.get(j);
    EditText label=a.input(after.optString("repairExperiment",""),"What changed? e.g. move mesh node",InputType.TYPE_CLASS_TEXT);
    new AlertDialog.Builder(a).setTitle("Confirm repair and paired observations").setMessage(describe(before)+"\n→ "+describe(after)+"\nOnly confirm if the actual intervention happened between these measurements.").setView(label).setNegativeButton("Cancel",null).setPositiveButton("Record",(x,y)->{
     String name=label.getText().toString().strip();if(name.isEmpty()||name.length()>70){a.toast("Enter an intervention name up to 70 characters.");return;}
     JSONArray h=history(a);for(int k=0;k<h.length();k++){JSONObject old=h.optJSONObject(k);if(old!=null&&old.optLong("beforeTs")==before.optLong("ts")&&old.optLong("afterTs")==after.optLong("ts")){a.toast("That pair is already recorded.");return;}}
     JSONObject o=new JSONObject();double b=before.optDouble("down"),n=after.optDouble("down");
     NetProbe.j(o,"label",name);NetProbe.j(o,"room",before.optString("room"));NetProbe.j(o,"route",before.optString("transport"));NetProbe.j(o,"beforeTs",before.optLong("ts"));NetProbe.j(o,"afterTs",after.optLong("ts"));NetProbe.j(o,"before",b);NetProbe.j(o,"after",n);NetProbe.j(o,"gain",n-b);
     JSONArray next=new JSONArray();next.put(o);for(int k=0;k<Math.min(99,h.length());k++)next.put(h.optJSONObject(k));History.prefs(a).edit().putString(KEY,next.toString()).apply();a.render();
    }).show();
   }).show();
  }).show();
 }
}
