package com.vector.wifidoctor;
public class MultiDeviceTest{
 static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
 public static void main(String[]args){
  check(Double.isNaN(MultiDeviceCore.parse("-1",1000)),"reject negative");
  check(Double.isNaN(MultiDeviceCore.parse("NaN",1000)),"reject NaN");
  check(Double.isNaN(MultiDeviceCore.parse("1001",1000)),"reject out of range");
  check(MultiDeviceCore.parse("12.5",1000)==12.5,"decimal");
  long now=3600000;
  check(MultiDeviceCore.comparable(now-3*60000,now-5*60000,now,true),"same conditions and fresh");
  check(!MultiDeviceCore.comparable(now-3*60000,now-5*60000,now,false),"conditions not confirmed");
  check(!MultiDeviceCore.comparable(now-35*60000,now-5*60000,now,true),"stale");
  check(!MultiDeviceCore.comparable(now-1*60000,now-15*60000,now,true),"distant sample");
  check(!MultiDeviceCore.comparable(now+60000,now,now,true),"future test rejected");
  check(MultiDeviceCore.hint(10,100,true).contains("phone"),"phone slower");
  check(MultiDeviceCore.hint(100,10,true).contains("second device"),"second device slower");
  check(MultiDeviceCore.hint(10,10,false).contains("not confirmed"),"no attribution without matched conditions");
  System.out.println("MultiDeviceTest passed: 12 checks");
 }
}
