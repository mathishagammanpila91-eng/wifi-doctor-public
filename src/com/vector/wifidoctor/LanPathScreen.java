package com.vector.wifidoctor;
import android.net.Network;
import android.os.SystemClock;
import android.text.InputType;
import android.widget.*;
import java.net.*;
import java.io.*;
import java.util.Locale;
import java.util.concurrent.*;
import org.json.JSONObject;

final class LanPathScreen {
 static final int PORT=8765;
 static String speed(double v){return Double.isFinite(v)?String.format(Locale.US,"%.2f Mbps",v):"Unavailable";}
 static void render(MainActivity a, LinearLayout target){
  LinearLayout c=a.card(target);
  a.label(c,"Local LAN speed test","Measure phone ↔ your own computer independently of SLT. Run the Wi-Fi Doctor companion PC server on a trusted home LAN, enter the displayed IP and pairing code. Test uses 8 MiB each way; no internet service involved.");
  EditText host=a.input("","PC private IPv4 (e.g. 192.168.1.20)",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  EditText token=a.input("","8-character session pairing code",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|InputType.TYPE_TEXT_VARIATION_PASSWORD);
  a.add(c,host,-2);a.space(c,6);a.add(c,token,-2);a.space(c,8);
  JSONObject previous=null;try{previous=new JSONObject(History.prefs(a).getString("lanLast","{}"));}catch(Exception ignored){}
  TextView output=a.text(previous!=null&&previous.has("ts")?"Last LAN test "+History.date(previous.optLong("ts"))+" · Down "+speed(previous.optDouble("down",Double.NaN))+" / Up "+speed(previous.optDouble("up",Double.NaN)):"No local comparison measured yet.",14,MainActivity.INK,false);
  a.add(c,output,-2);a.space(c,8);
  a.btn(c,"Start LAN transfer test",true,()->{
   String ip=host.getText().toString().trim(),key=token.getText().toString().trim();
   if(!LanPathCore.validEndpoint(ip,key)){a.toast("Enter a private IPv4 address and the 8-digit hex pairing code.");return;}
   Network wifi=NetProbe.wifi(a);if(wifi==null){a.toast("Connect to your own Wi-Fi first.");return;}
   if(a.busy){a.toast("Another test is running. Please wait.");return;}
   a.busy=true;output.setText("Testing local download and upload…");
   a.worker.execute(()->{
    String message;
    try{
     int bytes=LanPathCore.payload(8);
     double down=transfer(wifi,ip,key,bytes,true),up=transfer(wifi,ip,key,bytes,false);
     if(!wifi.equals(NetProbe.wifi(a)))throw new IOException("Wi-Fi changed");
     JSONObject saved=new JSONObject();NetProbe.j(saved,"ts",System.currentTimeMillis());NetProbe.number(saved,"down",down);NetProbe.number(saved,"up",up);NetProbe.j(saved,"room",a.selectedRoom);History.prefs(a).edit().putString("lanLast",saved.toString()).apply();
     message="LAN download: "+speed(down)+"\nLAN upload: "+speed(up)+"\nTCP payload over your own network; not internet speed. The PC's adapter and disk/CPU can affect it.";
    }catch(Exception e){message="LAN test not completed. Check the PC server, pairing code, firewall permission on your private network and Wi-Fi connection.";}
    final String result=message;
    a.runOnUiThread(()->{a.busy=false;if(!a.isDestroyed()){output.setText(result);if(!output.isAttachedToWindow())a.toast(result);}});
   });
  });
  a.add(c,a.text("Companion: tools/lan_server.py in the Wi-Fi Doctor open-source repo. Choose your PC's private address; allow private-network TCP port 8765 only and close the server after the test.",12,MainActivity.MUTED,false),-2);
  LinearLayout path=a.card(target);
  a.label(path,"Network path analyser","Measured stages from the latest Wi-Fi speed test. These are independent application probes, not traceroute hops or ICMP ping.");
  JSONObject o=a.last();
  if(o==null||!"Wi-Fi".equals(o.optString("transport"))||o.optBoolean("changed",false)){
   a.add(path,a.text("Run a Wi-Fi speed test first. There is no valid Wi-Fi evidence in the latest test.",13,MainActivity.MUTED,false),-2);return;
  }
  a.field(path,"Sample",History.date(o.optLong("ts"))+" · "+o.optString("room"));
  int rssi=o.optInt("rssi");
  a.field(path,"Phone → access point",Core.signal(rssi)+(rssi<0&&rssi>-127?" · "+rssi+" dBm":""));
  a.field(path,"Gateway TCP response",History.num(o,"gateway"," ms"));
  a.field(path,"System DNS lookup",History.num(o,"dns"," ms"));
  a.field(path,"Remote HTTPS response",History.num(o,"latency"," ms"));
  a.field(path,"Remote probe failures",History.num(o,"failure","%"));
  if(previous!=null&&previous.has("ts")){a.field(path,"Latest LAN download",speed(previous.optDouble("down",Double.NaN)));a.add(path,a.text("LAN sample: "+History.date(previous.optLong("ts"))+". Compare only similar room, route and time.",12,MainActivity.MUTED,false),-2);}
  a.add(path,a.text(LanPathCore.pathHint(rssi,o.optDouble("gateway",Double.NaN),o.optDouble("dns",Double.NaN),o.optDouble("latency",Double.NaN),o.optDouble("failure",Double.NaN)),14,MainActivity.INK,true),-2);
  a.space(path,8);a.add(path,a.text("A fast gateway does not prove the Wi-Fi is fast; a slow remote endpoint does not identify a specific ISP hop. A wired PC LAN measurement can help narrow the cause.",12,MainActivity.MUTED,false),-2);
 }
 static double transfer(Network wifi,String ip,String token,int bytes,boolean download)throws IOException {
  ScheduledExecutorService limit=Executors.newSingleThreadScheduledExecutor();
  try(Socket socket=wifi.getSocketFactory().createSocket()){
   limit.schedule(()->{try{socket.close();}catch(IOException ignored){}},20,TimeUnit.SECONDS);
   socket.connect(new InetSocketAddress(InetAddress.getByName(ip),PORT),3000);socket.setSoTimeout(4500);socket.setTcpNoDelay(true);
   InputStream in=socket.getInputStream();OutputStream out=socket.getOutputStream();
   out.write(("WFD1 "+token+" "+(download?"D":"U")+" "+bytes+"\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));out.flush();
   if(in.read()!='K')throw new IOException("Pairing rejected");
   byte[] buf=new byte[32768];long start=SystemClock.elapsedRealtimeNanos();int done=0;
   while(done<bytes){
    int n=Math.min(buf.length,bytes-done);
    if(download){n=in.read(buf,0,n);if(n<1)throw new EOFException();}
    else out.write(buf,0,n);
    done+=n;
   }
   if(!download){out.flush();if(in.read()!='K')throw new IOException("Upload not acknowledged");}
   return bytes*8000.0/(Math.max(1L,SystemClock.elapsedRealtimeNanos()-start));
  }finally{limit.shutdownNow();}
 }
}
