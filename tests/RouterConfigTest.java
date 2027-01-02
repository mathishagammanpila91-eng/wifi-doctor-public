package com.vector.wifidoctor;
public class RouterConfigTest {
 static void ok(boolean v,String name){if(!v)throw new AssertionError(name);}
 public static void main(String[] args){
  ok(RouterConfigScreen.validGateway(true,"192.168.1.1","192.168.1.1"),"same local gateway");
  ok(!RouterConfigScreen.validGateway(true,"192.168.1.1","192.168.1.2"),"switched Wi-Fi gateway");
  ok(!RouterConfigScreen.validGateway(false,"192.168.1.1","192.168.1.1"),"not connected to Wi-Fi");
  ok(!RouterConfigScreen.validGateway(true,"8.8.8.8","8.8.8.8"),"no public address");
  ok(!RouterConfigScreen.validGateway(true,"",""),"no unknown gateway");
  System.out.println("RouterConfigTest passed: 5 checks");
 }
}
