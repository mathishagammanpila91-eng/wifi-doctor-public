package com.vector.wifidoctor;
import android.content.Context;
import android.net.*;
import android.net.wifi.*;
import android.os.SystemClock;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
public final class NetProbe {
 static final String HOST="https://speed.cloudflare.com";
 static final InheritableThreadLocal<Network> bound=new InheritableThreadLocal<>();
 static ConnectivityManager cm(Context c){return (ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);}
 public static WifiInfo info(Context c){try {ConnectivityManager m=cm(c);for(Network n:m.getAllNetworks()){NetworkCapabilities caps=m.getNetworkCapabilities(n);if(caps!=null&&caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)&&caps.getTransportInfo() instanceof WifiInfo){WifiInfo i=(WifiInfo)caps.getTransportInfo();if(i.getRssi()>-127)return i;}}return ((WifiManager)c.getApplicationContext().getSystemService(Context.WIFI_SERVICE)).getConnectionInfo();}catch(Exception e){return null;}}
 public static Network wifi(Context c){ConnectivityManager m=cm(c);for(Network n:m.getAllNetworks()){NetworkCapabilities caps=m.getNetworkCapabilities(n);if(caps!=null&&caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))return n;}return null;}
 public static String gateway(Context c){try{Network n=wifi(c);LinkProperties lp=cm(c).getLinkProperties(n);if(lp!=null)for(RouteInfo r:lp.getRoutes())if(r.isDefaultRoute()&&r.getGateway()!=null&&r.getGateway() instanceof Inet4Address)return r.getGateway().getHostAddress();}catch(Exception e){}return "";}
 public static String transport(Context c){NetworkCapabilities n=cm(c).getNetworkCapabilities(cm(c).getActiveNetwork());if(n==null)return "Offline";if(n.hasTransport(NetworkCapabilities.TRANSPORT_VPN))return "VPN";if(n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))return "Wi-Fi";if(n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))return "Mobile";if(n.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))return "Ethernet";return "Other";}
 static HttpURLConnection conn(String url) throws Exception {Network n=bound.get();HttpURLConnection c=(HttpURLConnection)(n==null?new URL(url).openConnection():n.openConnection(new URL(url)));c.setConnectTimeout(6500);c.setReadTimeout(6500);c.setUseCaches(false);c.setInstanceFollowRedirects(false);c.setRequestProperty("Cache-Control","no-cache");return c;}
 static long probe(){HttpURLConnection c=null;try{long start=SystemClock.elapsedRealtime();c=conn(HOST+"/__down?bytes=0&nonce="+System.nanoTime());int code=c.getResponseCode();return code>=200&&code<300?SystemClock.elapsedRealtime()-start:-1;}catch(Exception e){return -1;}finally{if(c!=null)c.disconnect();}}
 public interface Progress { void update(String phase,double rate,long completed,long total); }
 static void update(Progress p,String phase,double rate,long completed,long total){if(p!=null)try{p.update(phase,rate,completed,total);}catch(RuntimeException ignored){}}
 // Timing includes HTTP request/response setup; a buffered burst cannot define the live rate.
 static double elapsed(long startNanos){return (SystemClock.elapsedRealtimeNanos()-startNanos)/1000000.0;}
 static double download(int bytes){return download(bytes,null);}
 static double download(int bytes,Progress progress){return download(bytes,progress,-1);}
 static double download(int bytes,Progress progress,double linkMbps){
  HttpURLConnection c=null;long start=SystemClock.elapsedRealtimeNanos(),total=0;double last=-100;
  try{
   c=conn(HOST+"/__down?bytes="+bytes+"&nonce="+System.nanoTime());c.setRequestProperty("Accept-Encoding","identity");
   if(c.getResponseCode()!=200)return Double.NaN;
   try(InputStream stream=c.getInputStream()){
    byte[] buffer=new byte[32768];int n;
    while(total<bytes&&(n=stream.read(buffer,0,(int)Math.min(buffer.length,bytes-total)))!=-1){
     total+=n;double ms=elapsed(start);
     if(ms-last>=100||total==bytes){update(progress,"Download",Throughput.live(total,ms,linkMbps),total,bytes);last=ms;}
     if(Thread.currentThread().isInterrupted()||ms>25000)return Double.NaN;
    }
   }
   return Throughput.finish(total,bytes,elapsed(start),linkMbps);
  }catch(Exception e){return Double.NaN;}finally{if(c!=null)c.disconnect();}
 }
 static double upload(int bytes){return upload(bytes,null);}
 static double upload(int bytes,Progress progress){return upload(bytes,progress,-1);}
 static double upload(int bytes,Progress progress,double linkMbps){
  long start=SystemClock.elapsedRealtimeNanos();
  Throughput.Acknowledged confirmed=new Throughput.Acknowledged(bytes);
  byte[] buffer=new byte[16384];
  while(confirmed.bytes()<bytes){
   if(Thread.currentThread().isInterrupted()||elapsed(start)>25000)return Double.NaN;
   int chunk=Throughput.chunkSize(bytes-confirmed.bytes());HttpURLConnection c=null;
   try{
    c=conn(HOST+"/__up");c.setRequestMethod("POST");c.setDoOutput(true);c.setFixedLengthStreamingMode(chunk);c.setRequestProperty("Content-Type","application/octet-stream");
    try(OutputStream stream=c.getOutputStream()){
     for(int sent=0;sent<chunk;){int n=Math.min(chunk-sent,buffer.length);stream.write(buffer,0,n);sent+=n;
      if(Thread.currentThread().isInterrupted()||elapsed(start)>25000)return Double.NaN;}
    }
    // Bytes handed to OutputStream may be buffered and are NOT acknowledged.
    // Only a successful response to a complete fixed-length POST counts the chunk.
    if(!confirmed.confirm(chunk,c.getResponseCode()))return Double.NaN;
    double ms=elapsed(start);
    if(ms>25000)return Double.NaN;
    update(progress,"Upload",Throughput.live(confirmed.bytes(),ms,linkMbps),confirmed.bytes(),bytes);
   }catch(Exception e){return Double.NaN;}finally{if(c!=null)c.disconnect();}
  }
  return Throughput.finish(confirmed.bytes(),bytes,elapsed(start),linkMbps);
 }
 static long tcpGateway(Context ctx,String host){if(!Core.privateIPv4(host))return -1;Network n=wifi(ctx);if(n==null)return -1;for(int port:new int[]{80,443}){long s=SystemClock.elapsedRealtime();try(Socket socket=n.getSocketFactory().createSocket()){socket.connect(new InetSocketAddress(host,port),2000);return SystemClock.elapsedRealtime()-s;}catch(Exception ignored){}}return -1;}
 static double dns(Context ctx){try{long s=SystemClock.elapsedRealtime();Network n=cm(ctx).getActiveNetwork();if(n==null)return Double.NaN;n.getAllByName("example.com");return SystemClock.elapsedRealtime()-s;}catch(Exception e){return Double.NaN;}}
 static double doh(String url){HttpURLConnection c=null;try{long s=SystemClock.elapsedRealtime();c=conn(url);c.setRequestProperty("Accept","application/dns-json");if(c.getResponseCode()!=200)return Double.NaN;try(InputStream in=c.getInputStream()){byte[] b=new byte[2048];if(in.read(b)<0)return Double.NaN;}return SystemClock.elapsedRealtime()-s;}catch(Exception e){return Double.NaN;}finally{if(c!=null)c.disconnect();}}
 static void j(JSONObject o,String k,Object v){try{o.put(k,v==null?JSONObject.NULL:v);}catch(Exception ignored){}}
 static void number(JSONObject o,String k,double v){j(o,k,Double.isFinite(v)?v:JSONObject.NULL);}
 public static JSONObject run(Context c,String room,int capMb,boolean loaded){return run(c,room,capMb,loaded,null);}
 public static JSONObject run(Context c,String room,int capMb,boolean loaded,Progress progress){Network n=cm(c).getActiveNetwork();if(n==null){JSONObject no=new JSONObject();j(no,"ts",System.currentTimeMillis());j(no,"room",room);j(no,"transport","Offline");j(no,"capMB",Core.clampMb(capMb));j(no,"failure",100);j(no,"measurement","acknowledged-post-chunks-v2");return no;}bound.set(n);try{return runBound(c,room,capMb,loaded,progress);}finally{bound.remove();}}
 private static JSONObject runBound(Context c,String room,int capMb,boolean loaded,Progress progress){JSONObject o=new JSONObject();long start=System.currentTimeMillis();int cap=Core.clampMb(capMb)*1024*1024;int totalDown=cap*3/4,totalUp=cap-totalDown;String mode=transport(c);Network original=bound.get();j(o,"ts",start);j(o,"measurement","acknowledged-post-chunks-v2");j(o,"room",room);j(o,"transport",mode);WifiInfo w=info(c);if(w!=null&&mode.equals("Wi-Fi")){j(o,"rssi",w.getRssi());j(o,"frequency",w.getFrequency());j(o,"link",w.getLinkSpeed());String b=w.getBSSID();if(b!=null&&!b.equals("02:00:00:00:00:00"))j(o,"ap",b);}else j(o,"rssi",0);
  update(progress,"Idle latency",Double.NaN,0,5);
  ArrayList<Long> valid=new ArrayList<>();for(int i=0;i<5;i++){if(Thread.currentThread().isInterrupted())return o;long x=probe();if(x>=0)valid.add(x);update(progress,"Idle latency",Double.NaN,i+1,5);}long[] a=new long[valid.size()];double sum=0;for(int i=0;i<a.length;i++){a[i]=valid.get(i);sum+=a[i];}number(o,"latency",a.length>0?sum/a.length:Double.NaN);number(o,"jitter",Core.jitter(a));number(o,"failure",(5-a.length)*20.0);
  number(o,"dns",dns(c));long gate=tcpGateway(c,gateway(c));number(o,"gateway",gate>=0?gate:Double.NaN);
  // An active Wi-Fi 7 multi-link link-rate figure may describe only one member; do not use it as an aggregate ceiling.
  double downBound=-1,upBound=-1;
  if(w!=null&&mode.equals("Wi-Fi")&&w.getWifiStandard()!=ScanResult.WIFI_STANDARD_11BE){
   downBound=w.getRxLinkSpeedMbps();upBound=w.getTxLinkSpeedMbps();
  }
  java.util.concurrent.atomic.AtomicBoolean routeChanged=new java.util.concurrent.atomic.AtomicBoolean(!Objects.equals(original,cm(c).getActiveNetwork()));
  Progress routeProgress=(phase,rate,done,total)->{if(!Objects.equals(original,cm(c).getActiveNetwork()))routeChanged.set(true);update(progress,phase,routeChanged.get()?Double.NaN:rate,done,total);};
  double[] d=!routeChanged.get()?measureTransfer(totalDown,false,loaded,routeProgress,downBound):new double[]{Double.NaN,Double.NaN};
  if(!Objects.equals(original,cm(c).getActiveNetwork()))routeChanged.set(true);
  double[] u=!routeChanged.get()&&!Thread.currentThread().isInterrupted()?measureTransfer(totalUp,true,loaded,routeProgress,upBound):new double[]{Double.NaN,Double.NaN};
  number(o,"down",d[0]);number(o,"up",u[0]);number(o,"loaded",d[1]);number(o,"loadedUpload",u[1]);
  j(o,"capMB",Core.clampMb(capMb));j(o,"measurement","acknowledged-post-chunks-v2");
  if(routeChanged.get()||!Objects.equals(original,cm(c).getActiveNetwork())){j(o,"changed",true);j(o,"down",JSONObject.NULL);j(o,"up",JSONObject.NULL);j(o,"loaded",JSONObject.NULL);j(o,"loadedUpload",JSONObject.NULL);}
  j(o,"durationMs",System.currentTimeMillis()-start);update(progress,"Complete",Double.NaN,1,1);return o;
 }
 // A loaded response is only kept if the entire HTTPS probe was observed during a transfer.
 static double[] measureTransfer(int bytes,boolean up,boolean loaded,Progress progress,double linkMbps){
  String phase=up?"Upload":"Download";update(progress,phase,Double.NaN,0,bytes);
  if(!loaded){double speed=up?upload(bytes,progress,linkMbps):download(bytes,progress,linkMbps);if(Double.isFinite(speed))update(progress,phase,speed,bytes,bytes);return new double[]{speed,Double.NaN};}
  ExecutorService ex=Executors.newSingleThreadExecutor();double speed=Double.NaN,delay=Double.NaN;
  java.util.concurrent.atomic.AtomicBoolean transferring=new java.util.concurrent.atomic.AtomicBoolean(false);
  try{
   Future<Double> f=ex.submit(()->{try{Progress relay=(p,r,n,t)->{transferring.set(n>0&&n<t);update(progress,p,r,n,t);};return up?upload(bytes,relay,linkMbps):download(bytes,relay,linkMbps);}finally{transferring.set(false);}});
   long start=SystemClock.elapsedRealtime();
   while(!f.isDone()&&!transferring.get()&&SystemClock.elapsedRealtime()-start<3000){Thread.sleep(25);}
   if(transferring.get()){long probe=probe();if(probe>=0&&transferring.get()&&!f.isDone())delay=probe;}
   speed=f.get(32,TimeUnit.SECONDS);
  }catch(InterruptedException interrupted){Thread.currentThread().interrupt();}catch(Exception ignored){}finally{ex.shutdownNow();}
  if(Double.isFinite(speed))update(progress,phase,speed,bytes,bytes);return new double[]{speed,delay};
 }

}
