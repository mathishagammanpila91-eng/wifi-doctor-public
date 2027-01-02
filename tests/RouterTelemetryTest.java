package com.vector.wifidoctor;
import java.net.URI;
import java.util.Map;
public final class RouterTelemetryTest {
 static void check(boolean condition,String name){if(!condition)throw new AssertionError(name);}
 public static void main(String[] args){
  String g="192.168.1.1";
  check(RouterTelemetryParser.sameGateway("http://192.168.1.1:1900/device.xml",g)!=null,"same gateway");
  check(RouterTelemetryParser.sameGateway("http://192.168.1.2/device.xml",g)==null,"reject peer");
  check(RouterTelemetryParser.sameGateway("http://evil.example/","192.168.1.1")==null,"reject DNS");
  check(RouterTelemetryParser.sameGateway("http://user:pass@192.168.1.1/",g)==null,"reject credentials");
  check(RouterTelemetryParser.sameGateway("file:///etc/passwd",g)==null,"reject file");
  check(RouterTelemetryParser.sameGateway("http://192.168.1.1/#x",g)==null,"reject fragment");
  check(RouterTelemetryParser.sameGateway("http://192.168.1.1/","8.8.8.8")==null,"reject nonprivate");
  check(RouterTelemetryParser.resolve(URI.create("http://192.168.1.1/device.xml"),"/soap",g).getPath().equals("/soap"),"local control");
  check(RouterTelemetryParser.resolve(URI.create("http://192.168.1.1/device.xml"),"//8.8.8.8/soap",g)==null,"reject remote control");
  Map<String,String> m=RouterTelemetryParser.parse("RX Optical Power: -21.7 dBm\nTX Optical Power: 2.3 dBm\nWAN Uptime: 2 days 12:34:56\nFirmware version: V5R019C00\nConnected clients: 8\nPassword: verysecret\nUser: plain");
  check(m.size()==5,"only explicit allowed fields");
  check(m.get("Optical RX").equals("-21.7 dBm"),"rx");
  check(m.get("Optical TX").equals("2.3 dBm"),"tx");
  check(m.get("WAN uptime").equals("2 days 12:34:56"),"uptime");
  check(m.get("Connected clients").equals("8"),"clients");
  check(!m.toString().contains("verysecret"),"no credentials");
  check(RouterTelemetryParser.parse("Wan RX: 21 mbytes\nLink uptime: unknown\nFirmware version: password=secret\nConnected clients: 8 password secret").isEmpty(),"ambiguous labels or secrets ignored");
  String x="<root><device><serviceList><service><serviceType>urn:schemas-upnp-org:service:WANIPConnection:1</serviceType><controlURL>/control</controlURL></service></serviceList></device></root>";
  check(RouterTelemetryParser.services(x,URI.create("http://192.168.1.1/device.xml"),g).size()==1,"allowed service");
  check(RouterTelemetryParser.services(x.replace(">/control<",">http://8.8.8.8/control<"),URI.create("http://192.168.1.1/device.xml"),g).isEmpty(),"off-gateway service excluded");
  check(RouterTelemetryParser.services("<!DOCTYPE x [<!ENTITY p SYSTEM 'file:///etc/passwd'>]><root>&p;</root>",URI.create("http://192.168.1.1/device.xml"),g).isEmpty(),"XXE blocked");
  check(RouterTelemetryParser.soap("<s:Envelope xmlns:s='http://schemas.xmlsoap.org/soap/envelope/'><s:Body><u:GetStatusInfoResponse xmlns:u='urn:schemas-upnp-org:service:WANIPConnection:1'><NewUptime>42</NewUptime><NewConnectionStatus>Connected</NewConnectionStatus><NewLastConnectionError>ERROR_NONE</NewLastConnectionError></u:GetStatusInfoResponse></s:Body></s:Envelope>").size()==3,"only status fields");
  System.out.println("20 router telemetry checks passed");
 }
}
