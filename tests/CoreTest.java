package com.vector.wifidoctor;
public class CoreTest {
 static void check(boolean b,String n){if(!b)throw new AssertionError(n);}
 static void near(double a,double b,String n){check(Math.abs(a-b)<0.01,n);}
 public static void main(String[] args){
  check(Core.channel(2412)==1,"2.4GHz ch1");
  check(Core.channel(2484)==14,"ch14");
  check(Core.channel(5180)==36,"5GHz ch36");
  check(Core.channel(5955)==1,"6GHz ch1");
  check(Core.channel(0)==-1,"unknown channel");
  check(Core.signal(-45).equals("Excellent"),"excellent signal");
  check(Core.signal(-82).equals("Weak"),"weak signal");
  check(Core.signal(0).equals("Unavailable"),"unknown signal");
  near(Core.mbps(1_000_000,1000),8.0,"transfer rate");
  check(Double.isNaN(Core.mbps(0,1000)),"missing bytes");
  near(Core.jitter(new long[]{10,20,30}),10,"jitter");
  check(Double.isNaN(Core.jitter(new long[]{10})),"insufficient jitter samples");
  near(Core.ratio(50,100),50,"plan ratio");
  check(Double.isNaN(Core.ratio(0,0)),"unknown plan");
  check(Core.health(-82,Double.NaN,Double.NaN,Double.NaN,100)==-1,"unmeasured score");
  check(Core.health(-45,100,10,0,100)>Core.health(-82,12,140,50,100),"sort health");
  check(Core.privateIPv4("192.168.1.1"),"private address");
  check(!Core.privateIPv4("https://192.168.1.1"),"no scheme");
  check(!Core.privateIPv4("8.8.8.8"),"no public IP");
  check(!Core.privateIPv4("192.168.1.999"),"invalid IP");
  check(Core.clampMb(500)==64 && Core.clampMb(1)==2,"bounded byte budget");
  check(Core.grade(30,20,0,"4K").equals("Suitable"),"4k grade");
  check(!Core.grade(Double.NaN,20,0,"4K").equals("Suitable"),"no false grade");
  System.out.println("CoreTest passed: 21 checks");
 }
}
