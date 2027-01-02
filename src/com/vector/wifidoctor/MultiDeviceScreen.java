package com.vector.wifidoctor;
import android.text.InputType;
import android.widget.*;
import org.json.JSONObject;
import java.util.Locale;
final class MultiDeviceScreen{
 static final int DECIMAL=InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL;
 static String format(double value){return Double.isFinite(value)?String.format(Locale.US,"%.1f",value):"—";}
 static void render(MainActivity a,LinearLayout target){
  LinearLayout card=a.card(target);
  a.label(card,"Multi-device comparison","Compare this phone's measured Wi-Fi test against a manually entered result from another phone or tablet. No companion app, computer monitor or network discovery required.");
  JSONObject current=a.last();
  if(current==null||!"Wi-Fi".equals(current.optString("transport"))||current.optBoolean("changed",false)||!Double.isFinite(current.optDouble("down",Double.NaN))){
   a.add(card,a.text("No valid latest phone Wi-Fi speed test. Run a new test first.",13,MainActivity.MUTED,false),-2);return;
  }
  long ts=current.optLong("ts");
  a.field(card,"Latest phone sample",History.date(ts)+" · "+current.optString("room"));
  a.field(card,"Download / upload",History.num(current,"down"," Mbps")+" / "+History.num(current,"up"," Mbps"));
  a.field(card,"HTTPS response",History.num(current,"latency"," ms"));
  EditText device=a.input("","Second device name",InputType.TYPE_CLASS_TEXT);
  EditText down=a.input("","Second device download (Mbps)",DECIMAL),up=a.input("","Second device upload (Mbps)",DECIMAL),lat=a.input("","Optional HTTPS latency (ms)",DECIMAL),minutes=a.input("0","Minutes ago measured",DECIMAL);
  for(EditText field:new EditText[]{device,down,up,lat,minutes}){a.add(card,field,-2);a.space(card,6);}
  CheckBox match=new CheckBox(a);match.setText("Same room, network, endpoint and comparable test method; tests run close together");match.setTextColor(MainActivity.INK);a.add(card,match,-2);
  TextView output=a.text("Enter the other result to compare. If that app reports ICMP ping or another type of latency, leave latency blank.",13,MainActivity.MUTED,false);a.space(card,8);a.add(card,output,-2);
  a.btn(card,"Compare measurements",true,()->{
    String name=device.getText().toString().trim();
    double d=MultiDeviceCore.parse(down.getText().toString(),100000),u=MultiDeviceCore.parse(up.getText().toString(),100000),l=MultiDeviceCore.parse(lat.getText().toString(),60000),age=MultiDeviceCore.parse(minutes.getText().toString(),1440);
    if(name.isEmpty()||name.length()>60||!Double.isFinite(d)||!Double.isFinite(u)||!Double.isFinite(age)||(!lat.getText().toString().trim().isEmpty()&&!Double.isFinite(l))){a.toast("Enter a device name and valid numeric results; latency is optional.");return;}
    long now=System.currentTimeMillis(),otherTs=now-Math.round(age*60000);
    boolean compare=MultiDeviceCore.comparable(ts,otherTs,now,match.isChecked());
    double pDown=current.optDouble("down",Double.NaN),pUp=current.optDouble("up",Double.NaN),pLatency=current.optDouble("latency",Double.NaN);
    StringBuilder report=new StringBuilder("MEASUREMENTS — PHONE / ").append(name).append("\nDownloaded Mbps: ").append(format(pDown)).append(" / ").append(format(d)).append("\nUploaded Mbps: ").append(format(pUp)).append(" / ").append(format(u)).append("\n");
    if(Double.isFinite(l))report.append("HTTPS response ms: ").append(format(pLatency)).append(" / ").append(format(l)).append("\n");
    report.append("Other sample: ").append(History.date(otherTs)).append("\n\n").append(MultiDeviceCore.hint(pDown,d,compare)).append("\nRepeat sequentially rather than running competing bulk tests at the same time.");
    output.setText(report.toString());
  });
 }
}
