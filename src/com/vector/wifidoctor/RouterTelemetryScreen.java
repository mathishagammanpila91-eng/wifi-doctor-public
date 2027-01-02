package com.vector.wifidoctor;

import android.net.*;
import android.security.NetworkSecurityPolicy;
import android.os.SystemClock;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** No credentials, no router writes; fixed UPnP read-only status calls and optional manual status import. */
final class RouterTelemetryScreen {
 static void render(MainActivity a,LinearLayout target){
  LinearLayout c=a.card(target);
  a.label(c,"Router telemetry","Read-only WAN/link status; local Wi-Fi gateway only. No credentials or configuration changes. Local HTTP status is allowed only for the known Huawei gateway 192.168.1.1; other gateways require trusted HTTPS.");
  a.pill(c,"OPTICAL LEVELS • firmware-dependent",MainActivity.BLUE);
  a.space(c,8);
  TextView result=a.text("WAN status: not checked. Huawei SLT firmware may not expose UPnP IGD. Optical RX/TX and client counts are not standardized IGD fields.",13,MainActivity.MUTED,false);
  a.add(c,result,-2);
  TextView run=a.button("Check advertised gateway status",true,()->{});
  a.add(c,run,-2);a.space(c,8);
  run.setOnClickListener(v->{
   if(NetProbe.wifi(a)==null||!Core.privateIPv4(NetProbe.gateway(a))){result.setText("Connect to your private home Wi-Fi. No router query was sent.");return;}
   run.setEnabled(false);result.setText("Checking gateway advertisement…");
   a.worker.execute(()->{
    String message;try{message=inspect(a);}catch(Exception e){message="Router status unavailable: no compatible read-only response.";}
    final String status=message;
    a.runOnUiThread(()->{if(!a.isDestroyed()){result.setText(status);run.setEnabled(true);}});
   });
  });
  a.space(c,12);
  a.label(c,"Import router status locally","Paste only the labelled status values visible in your router's own administration page. Do not paste credentials or complete page HTML.");
  EditText input=new EditText(a);input.setTextSize(13);input.setTextColor(MainActivity.INK);input.setHint("RX Optical Power: -21.7 dBm\nTX Optical Power: 2.3 dBm\nWAN Uptime: 2 days 12:34:56\nFirmware version: V5R019C00\nConnected clients: 8");
  input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  input.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);input.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
  input.setSaveEnabled(false);input.setMinLines(3);input.setMaxLines(7);input.setGravity(android.view.Gravity.TOP|android.view.Gravity.START);input.setBackground(a.bg(MainActivity.BG,12));input.setPadding(a.dp(12),a.dp(10),a.dp(12),a.dp(10));
  input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(RouterTelemetryParser.MAX_PASTE)});a.add(c,input,-2);a.space(c,7);
  TextView pasted=a.text("No imported readings. Data is not saved or exported.",13,MainActivity.MUTED,false);
  a.btn(c,"Parse status values (not saved)",false,()->{
   Map<String,String> values=RouterTelemetryParser.parse(input.getText().toString());input.setText("");
   if(values.isEmpty()){pasted.setText("No supported labels were recognized. Nothing was retained.");return;}
   StringBuilder b=new StringBuilder("User-pasted status • not live or independently verified\n");for(String key:new String[]{"Optical RX","Optical TX","WAN uptime","Firmware","Connected clients"})b.append(key).append(": ").append(values.getOrDefault(key,"Not supplied")).append("\n");
   pasted.setText(b.toString().trim());
  });a.add(c,pasted,-2);a.btn(c,"Clear imported readings",false,()->{input.setText("");pasted.setText("No imported readings. Data is not saved or exported.");});
  a.add(c,a.text("WPS, guest isolation, optical counters, firmware version and individual router clients require verified vendor support; this check does not log in or guess Huawei endpoints.",12,MainActivity.MUTED,false),-2);
 }
 static String inspect(MainActivity a)throws Exception{
  Network wifi=NetProbe.wifi(a);String gateway=NetProbe.gateway(a);
  if(wifi==null||!Core.privateIPv4(gateway))return "No suitable private Wi-Fi gateway. No query sent.";
  URI description=discover(wifi,gateway);
  if(description==null)return "No gateway UPnP IGD advertisement received. That may be due to firmware, firewall or unicast discovery support; not proof of router malfunction.";
  if(!sameRoute(a,wifi,gateway))return "Wi-Fi route changed; results discarded.";
  if(!permitted(description))return "Gateway advertises an HTTP status service. Android's cleartext policy blocks the unencrypted endpoint in this build. Use the optional local status import below.";
  String xml=request(wifi,description,null,null);
  List<RouterTelemetryParser.Service> services=RouterTelemetryParser.services(xml,description,gateway);
  if(services.isEmpty())return "Gateway advertised a description but no supported read-only WAN status service.";
  Map<String,String> all=new LinkedHashMap<>();
  for(RouterTelemetryParser.Service s:services){
   if(!sameRoute(a,wifi,gateway))return "Wi-Fi route changed; results discarded.";
   if(!permitted(s.control))continue;
   try{all.putAll(RouterTelemetryParser.soap(request(wifi,s.control,s.urn,s.action)));}catch(Exception ignored){}
  }
  if(!sameRoute(a,wifi,gateway))return "Wi-Fi route changed; results discarded.";
  if(all.isEmpty())return "No readable WAN status values were returned by the supported services.";
  StringBuilder b=new StringBuilder("Live • gateway-advertised UPnP IGD\n");
  append(b,"WAN status",all.get("NewConnectionStatus"));
  String uptime=all.get("NewUptime");append(b,"WAN uptime",uptime==null?null:uptime+" seconds");
  append(b,"WAN access type",all.get("NewWANAccessType"));
  append(b,"Physical WAN link",all.get("NewPhysicalLinkStatus"));
  append(b,"Reported upstream maximum",mbps(all.get("NewLayer1UpstreamMaxBitRate")));
  append(b,"Reported downstream maximum",mbps(all.get("NewLayer1DownstreamMaxBitRate")));
  append(b,"Last connection error",all.get("NewLastConnectionError"));
  b.append("Optical RX/TX, firmware and connected clients: not exposed by these standard actions. Use status import for explicitly labelled values.");
  return b.toString();
 }
 static void append(StringBuilder b,String label,String value){b.append(label).append(": ").append(value==null?"Not available":value).append("\n");}
 static String mbps(String val){if(val==null)return null;try{return String.format(Locale.US,"%.1f Mbps (advertised link, not measured)",Long.parseLong(val)/1000000.0);}catch(Exception e){return null;}}
 static boolean sameRoute(MainActivity a,Network n,String g){return n.equals(NetProbe.wifi(a))&&g.equals(NetProbe.gateway(a));}
 static boolean permitted(URI uri){return "https".equalsIgnoreCase(uri.getScheme())||NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted(uri.getHost());}
 /** Unicast M-SEARCH to observed private gateway; never trusts LAN peers or untrusted locations. */
 static URI discover(Network wifi,String gateway)throws Exception{
  InetAddress addr=InetAddress.getByName(gateway);long end=SystemClock.elapsedRealtime()+2400;
  try(DatagramSocket ds=new DatagramSocket(null)){
   ds.bind(new InetSocketAddress(0));wifi.bindSocket(ds);
   for(String st:new String[]{"urn:schemas-upnp-org:device:InternetGatewayDevice:1","urn:schemas-upnp-org:device:InternetGatewayDevice:2"}){
    byte[] payload=("M-SEARCH * HTTP/1.1\r\nHOST: "+gateway+":1900\r\nMAN: \"ssdp:discover\"\r\nMX: 1\r\nST: "+st+"\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
    ds.send(new DatagramPacket(payload,payload.length,addr,1900));
   }
   byte[] data=new byte[8192];DatagramPacket packet=new DatagramPacket(data,data.length);
   while(SystemClock.elapsedRealtime()<end&&!Thread.currentThread().isInterrupted()){
    ds.setSoTimeout((int)Math.max(1,end-SystemClock.elapsedRealtime()));packet.setLength(data.length);
    try{ds.receive(packet);}catch(SocketTimeoutException e){break;}
    if(!packet.getAddress().equals(addr))continue;
    String response=new String(packet.getData(),0,packet.getLength(),StandardCharsets.US_ASCII);
    if(!response.matches("(?s)^HTTP/1\\.[01] 200(?:\\s|$).*"))continue;
    for(String l:response.split("\\r?\\n")){
     if(l.toLowerCase(Locale.US).startsWith("location:")){URI uri=RouterTelemetryParser.sameGateway(l.substring(9).trim(),gateway);if(uri!=null)return uri;}
    }
   }
  }return null;
 }
 /** No redirection, cookie token, credentials, custom URLs, or vendor-specific actions. */
 static String request(Network wifi,URI uri,String urn,String action)throws Exception{
  HttpURLConnection conn=(HttpURLConnection)wifi.openConnection(uri.toURL(),java.net.Proxy.NO_PROXY);
  conn.setConnectTimeout(2200);conn.setReadTimeout(2400);conn.setInstanceFollowRedirects(false);conn.setUseCaches(false);
  conn.setRequestProperty("Connection","close");
  try{
   if(action!=null){
    boolean status="GetStatusInfo".equals(action)&&urn.matches("urn:schemas-upnp-org:service:WAN(?:IP|PPP)Connection:[12]");
    boolean link="GetCommonLinkProperties".equals(action)&&urn.equals("urn:schemas-upnp-org:service:WANCommonInterfaceConfig:1");if(!status&&!link)throw new IOException("Unsupported action");
    byte[] payload=("<?xml version=\"1.0\"?><s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\"><s:Body><u:"+action+" xmlns:u=\""+urn+"\"></u:"+action+"></s:Body></s:Envelope>").getBytes(StandardCharsets.UTF_8);
    conn.setRequestMethod("POST");conn.setDoOutput(true);conn.setFixedLengthStreamingMode(payload.length);
    conn.setRequestProperty("Content-Type","text/xml; charset=utf-8");conn.setRequestProperty("SOAPAction","\""+urn+"#"+action+"\"");
    try(OutputStream out=conn.getOutputStream()){out.write(payload);}
   } else conn.setRequestMethod("GET");
   if(conn.getResponseCode()!=200)throw new IOException("Status unavailable");
   long declared=conn.getContentLengthLong();if(declared>RouterTelemetryParser.MAX_XML)throw new IOException("Oversize response");
   try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] b=new byte[4096];int n;long end=SystemClock.elapsedRealtime()+4500;
    while((n=in.read(b))!=-1){if(out.size()+n>RouterTelemetryParser.MAX_XML||SystemClock.elapsedRealtime()>end||Thread.currentThread().isInterrupted())throw new IOException("Response limit");out.write(b,0,n);}
    return out.toString("UTF-8");
   }
  }finally{conn.disconnect();}
 }
}
