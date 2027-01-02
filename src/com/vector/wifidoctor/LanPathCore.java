package com.vector.wifidoctor;
final class LanPathCore {
 static boolean validEndpoint(String host,String token){
  return Core.privateIPv4(host)&&host.matches("(0|[1-9][0-9]{0,2})(\\.(0|[1-9][0-9]{0,2})){3}")&&token!=null&&token.matches("[0-9a-fA-F]{8}");
 }
 static int payload(int mib){return Math.min(16,Math.max(2,mib))*1024*1024;}
 static String pathHint(int rssi,double gateway,double dns,double remote,double failure){
  if(rssi<-70&&rssi>-127)return "Weak Wi-Fi is a plausible local contributor. Repeat near the router.";
  if(!Double.isFinite(gateway))return "Local gateway response unavailable (admin TCP ports may be closed); upstream attribution is not supported.";
  if(gateway>70)return "Slow local TCP response suggests checking coverage, router load and LAN conditions first; it does not prove a fault.";
  if(!Double.isFinite(remote)||failure>=100)return "Remote endpoint not reached. Check DNS, internet and test-server availability; the cause remains uncertain.";
  if(!Double.isFinite(dns))return "DNS sample unavailable. Recheck system DNS and the remote endpoint.";
  if(dns>200)return "Slow DNS sample may affect connection setup; repeat against the same resolver.";
  if(remote>180&&gateway<30)return "A responsive gateway and slow remote endpoint suggest checking upstream routing or the test server, not proof of provider fault.";
  return "No clear bottleneck indicated by this snapshot. Compare rooms, LAN transfer and near-router samples.";
 }
}
