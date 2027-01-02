package com.vector.wifidoctor;
public class LanPathTest {
 static void check(boolean b,String name){if(!b)throw new AssertionError(name);}
 public static void main(String[] args){
  check(LanPathCore.validEndpoint("192.168.1.10","16aB90cf"),"valid private endpoint");
  check(!LanPathCore.validEndpoint("8.8.8.8","16aB90cf"),"reject public");
  check(!LanPathCore.validEndpoint("192.168.1.010","16aB90cf"),"reject ambiguous address");
  check(!LanPathCore.validEndpoint("192.168.1.10","bad"),"reject malformed token");
  check(LanPathCore.payload(1000)==16*1024*1024,"bound payload");
  check(LanPathCore.payload(-1)==2*1024*1024,"minimum payload");
  check(LanPathCore.pathHint(-82,4,15,200,0).contains("Weak Wi-Fi"),"weak signal evidence");
  check(LanPathCore.pathHint(-45,Double.NaN,15,200,0).contains("unavailable"),"missing gateway");
  check(LanPathCore.pathHint(-45,5,15,200,0).contains("upstream"),"upstream possibility");
  check(!LanPathCore.pathHint(-45,5,15,200,0).contains("ISP fault"),"no invented attribution");
  System.out.println("LanPathTest passed: 10 checks");
 }
}
