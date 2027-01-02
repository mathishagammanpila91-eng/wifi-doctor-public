package com.vector.wifidoctor;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.net.wifi.WifiInfo;
import android.os.Build;
import android.widget.LinearLayout;

final class RouterConfigScreen {
 static boolean validGateway(boolean wifi,String expected,String observed){return wifi&&Core.privateIPv4(expected)&&expected.equals(observed);}
 static String band(int f){if(f>=5925&&f<=7125)return "6 GHz";if(f>=4900&&f<5925)return "5 GHz";if(f>=2400&&f<2500)return "2.4 GHz";return "Unavailable";}
 static String rate(int r){return r>0?r+" Mbps":"Unavailable";}
 static String ssid(WifiInfo w){
  String value=w.getSSID();if(value==null||value.isBlank()||"<unknown ssid>".equalsIgnoreCase(value))return "Unavailable";
  if(value.startsWith("\"")&&value.endsWith("\"")&&value.length()>1)value=value.substring(1,value.length()-1);
  return value;
 }
 static void render(MainActivity a,LinearLayout target){
  LinearLayout c=a.card(target);
  a.label(c,"Wi-Fi configuration","Current connection settings reported by your phone, not authenticated firmware settings.");
  a.pill(c,"READ-ONLY • changes require external router login",MainActivity.BLUE);a.space(c,10);
  boolean connected=NetProbe.wifi(a)!=null;
  WifiInfo w=connected?NetProbe.info(a):null;
  a.field(c,"Network (SSID)",w==null?"Unavailable":ssid(w));
  a.field(c,"Wi-Fi band / channel",w==null?"Unavailable":band(w.getFrequency())+(Core.channel(w.getFrequency())>0?" / "+Core.channel(w.getFrequency()):""));
  a.field(c,"Security",w!=null&&Build.VERSION.SDK_INT>=31?a.advanced.security(w.getCurrentSecurityType()):"Unavailable");
  a.field(c,"Link receive / transmit",w==null?"Unavailable":rate(w.getRxLinkSpeedMbps())+" / "+rate(w.getTxLinkSpeedMbps()));
  String gw=connected?NetProbe.gateway(a):"";
  a.field(c,"Detected Wi-Fi gateway",Core.privateIPv4(gw)?gw:"Unavailable");
  if(!connected)a.add(c,a.text("Connect to your home Wi-Fi to view connection details and reach your router.",12,MainActivity.MUTED,false),-2);
  else if(w==null||"Unavailable".equals(ssid(w))) {
   a.add(c,a.text("Android may hide Wi-Fi network information without permission.",12,MainActivity.MUTED,false),-2);
   a.btn(c,"Grant Wi-Fi permissions",false,a::permission);
  }
  a.space(c,7);
  a.btn(c,"Open router settings",true,()->openRouter(a));
  a.btn(c,"Refresh connection details",false,a::render);
  a.add(c,a.text("Router configuration, SSID/password edits, guest Wi-Fi, reboot and channel changes are not performed by this app. Open the actual router's local administration page with fingerprint / PIN, then sign in there. Its firmware and available options depend on your ISP.",12,MainActivity.MUTED,false),-2);
 }
 static void openRouter(MainActivity a){
  String gw=NetProbe.gateway(a);
  if(!validGateway(NetProbe.wifi(a)!=null,gw,gw)){a.toast("Connect to your home Wi-Fi. A detected private gateway is required.");return;}
  new AlertDialog.Builder(a).setTitle("Open router settings")
   .setMessage("Open local gateway "+gw+" in your browser after fingerprint / PIN. The router may use unencrypted local HTTP and require its own login. Wi-Fi Doctor cannot verify Huawei firmware or require authentication for each change made in the external browser. Only continue on your own trusted Wi-Fi.")
   .setNegativeButton("Cancel",null)
   .setPositiveButton("Authenticate",(d,i)->a.authenticate("Open router administration",()->{
     if(!validGateway(NetProbe.wifi(a)!=null,gw,NetProbe.gateway(a))){a.toast("Wi-Fi gateway changed. Reconnect and try again.");return;}
     try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("http://"+gw+"/")));}catch(Exception e){a.toast("No browser available to open the router page.");}
   })).show();
 }
}
