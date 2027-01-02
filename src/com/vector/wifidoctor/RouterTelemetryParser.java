package com.vector.wifidoctor;

import java.net.URI;
import java.util.*;
import java.util.regex.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import org.xml.sax.InputSource;
import java.io.StringReader;

/** Pure, strict read-only telemetry parser; never retains the input text. */
final class RouterTelemetryParser {
 static final int MAX_XML=131072, MAX_PASTE=16384;
 static URI sameGateway(String u,String gateway){
  if(!Core.privateIPv4(gateway)||u==null||u.length()>1024)return null;
  try{
   URI x=URI.create(u);
   if(!"http".equalsIgnoreCase(x.getScheme())&&!"https".equalsIgnoreCase(x.getScheme()))return null;
   if(!gateway.equals(x.getHost())||x.getRawUserInfo()!=null||x.getFragment()!=null||x.isOpaque()||x.getPort()>65535||x.getPort()==0)return null;
   return x;
  }catch(IllegalArgumentException e){return null;}
 }
 static URI resolve(URI base,String relative,String gateway){
  if(base==null||relative==null||relative.length()>1024)return null;
  try{return sameGateway(base.resolve(relative).toString(),gateway);}catch(Exception e){return null;}
 }
 static Map<String,String> parse(String raw){
  Map<String,String> out=new LinkedHashMap<>();
  if(raw==null||raw.length()>MAX_PASTE)return out;
  for(String line:raw.split("\\R")){
   String[] p=line.trim().split("\\s*[:=]\\s*",2);if(p.length!=2)continue;
   String key=p[0].trim().toLowerCase(Locale.US).replaceAll("[-_ ]+"," ");String val=p[1].trim();
   if(key.matches("(rx optical power|optical rx(?: power)?|receive optical power|received optical power|optical receive power)")&&power(val))out.put("Optical RX",val);
   else if(key.matches("(tx optical power|optical tx(?: power)?|transmit optical power|transmitted optical power|optical transmit power)")&&power(val))out.put("Optical TX",val);
   else if(key.matches("wan (?:connection )?uptime")&&val.matches("(?i)(?:\\d{1,6}\\s*(?:d|days?)\\s*)?\\d{1,3}:\\d{2}:\\d{2}|\\d{1,10}\\s*(?:s|sec|seconds?|min|minutes?|h|hours?|d|days?)"))out.put("WAN uptime",val);
   else if(key.matches("(firmware(?: version)?|software version)")&&val.matches("[A-Za-z0-9._-]{1,60}")&&val.matches(".*[0-9].*"))out.put("Firmware",val);
   else if(key.matches("(connected clients(?: count)?|connected devices(?: count)?|number of connected (?:clients|devices))")&&val.matches("\\d{1,4}"))out.put("Connected clients",val);
  }return out;
 }
 static boolean power(String val){
  if(!val.matches("(?i)[+-]?\\d{1,3}(?:\\.\\d{1,3})?\\s*dBm"))return false;
  try{double d=Double.parseDouble(val.replaceAll("(?i)\\s*dBm",""));return d>=-100&&d<=100;}catch(Exception e){return false;}
 }
 static Document xml(String content){
  if(content==null||content.length()>MAX_XML)return null;
  // Reject DTD/entity declarations outright, even if the platform parser has differing flags.
  String upper=content.toUpperCase(Locale.US);
  if(upper.contains("<!DOCTYPE")||upper.contains("<!ENTITY"))return null;
  try{
   DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);f.setExpandEntityReferences(false);
   try{f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);}catch(javax.xml.parsers.ParserConfigurationException e){}
   try{f.setFeature("http://xml.org/sax/features/external-general-entities",false);}catch(javax.xml.parsers.ParserConfigurationException e){}
   try{f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);}catch(javax.xml.parsers.ParserConfigurationException e){}
   javax.xml.parsers.DocumentBuilder b=f.newDocumentBuilder();b.setEntityResolver((publicId,systemId)->new InputSource(new StringReader("")));
   return b.parse(new InputSource(new StringReader(content)));
  }catch(Exception e){return null;}
 }
 static String direct(Element e,String name){
  NodeList l=e.getChildNodes();for(int i=0;i<l.getLength();i++){Node n=l.item(i);if(n instanceof Element&&(name.equals(n.getLocalName())||name.equals(n.getNodeName())))return n.getTextContent().trim();}return "";
 }
 static final class Service {
  final String urn,action;final URI control;
  Service(String urn,String action,URI control){this.urn=urn;this.action=action;this.control=control;}
 }
 static List<Service> services(String content,URI base,String gateway){
  List<Service> found=new ArrayList<>();Document d=xml(content);if(d==null)return found;
  NodeList l=d.getElementsByTagNameNS("*","service");
  for(int i=0;i<l.getLength()&&found.size()<3;i++){
   Element e=(Element)l.item(i);String urn=direct(e,"serviceType"),action;
   if(urn.matches("urn:schemas-upnp-org:service:WAN(?:IP|PPP)Connection:[12]"))action="GetStatusInfo";
   else if(urn.matches("urn:schemas-upnp-org:service:WANCommonInterfaceConfig:1"))action="GetCommonLinkProperties";
   else continue;
   URI control=resolve(base,direct(e,"controlURL"),gateway);if(control!=null&&!direct(e,"controlURL").isEmpty())found.add(new Service(urn,action,control));
  }return found;
 }
 static Map<String,String> soap(String content){
  Map<String,String> out=new LinkedHashMap<>();Document d=xml(content);if(d==null)return out;
  for(String key:new String[]{"NewUptime","NewConnectionStatus","NewLastConnectionError","NewWANAccessType","NewLayer1UpstreamMaxBitRate","NewLayer1DownstreamMaxBitRate","NewPhysicalLinkStatus"}){
   NodeList list=d.getElementsByTagNameNS("*",key);if(list.getLength()!=1)continue;
   String v=list.item(0).getTextContent().trim();
   if(key.equals("NewUptime")||key.contains("BitRate")){if(v.matches("\\d{1,12}"))out.put(key,v);}
   else if(key.equals("NewLastConnectionError")){if(v.matches("ERROR_[A-Z0-9_]{1,48}"))out.put(key,v);}
   else if(key.equals("NewConnectionStatus")){if(v.matches("Unconfigured|Connecting|Authenticating|PendingDisconnect|Disconnecting|Disconnected|Connected"))out.put(key,v);}
   else if(key.equals("NewWANAccessType")){if(v.matches("DSL|POTS|Cable|Ethernet|Other"))out.put(key,v);}
   else if(v.matches("Up|Down|Initializing|Unavailable"))out.put(key,v);
  }return out;
 }
}
